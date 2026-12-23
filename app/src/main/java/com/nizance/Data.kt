package com.nizance

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.io.File
import java.io.FileOutputStream

/** kind = PROJECT | LIFE.  grid = MOSAIC | TILES | LIST | COMPACT. tabbed = pinned as a bottom tab. */
@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "📁",
    val kind: String = "PROJECT",
    val tabbed: Boolean = false,
    val grid: String = "MOSAIC",
    val sort: Int = 0,
    val parentId: Long? = null   // null = topic, otherwise a folder inside that topic
)

/** images = file paths joined by \n.  photoMode: 0 auto, 1 grid, 2 strip, 3 hero. */
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val title: String = "",
    val shortTitle: String = "",
    val body: String = "",
    val isList: Boolean = false,
    val pinned: Boolean = false,
    val colorIdx: Int = 0,
    val images: String = "",
    val photoMode: Int = 0,
    val sections: String? = null,   // JSON array of boxed "sectionized" texts
    val created: Long = System.currentTimeMillis(),
    val updated: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val deletedAt: Long = 0,   // >0 = in Recently Deleted
    @ColumnInfo(defaultValue = "0") val secMode: Int = 0       // sections view: 0 normal, 1 custom, 2 new->old
)

val Note.imageList: List<String> get() = images.split('\n').filter { it.isNotBlank() }

data class CItem(val done: Boolean, val text: String)

fun String.toItems(): List<CItem> = split('\n').map {
    when {
        it.startsWith("[x] ") -> CItem(true, it.drop(4))
        it.startsWith("[ ] ") -> CItem(false, it.drop(4))
        else -> CItem(false, it)
    }
}

fun List<CItem>.toBody(): String = joinToString("\n") { (if (it.done) "[x] " else "[ ] ") + it.text }

fun Note.isBlankNote(): Boolean =
    title.isBlank() && shortTitle.isBlank() && images.isBlank() && sectionList().isEmpty() &&
        (if (isList) body.toItems().all { it.text.isBlank() } else body.isBlank())

@Dao
interface NoteDao {
    @Query("SELECT * FROM folders ORDER BY sort, id") fun folders(): Flow<List<Folder>>
    @Query("SELECT * FROM notes WHERE deletedAt = 0 ORDER BY pinned DESC, updated DESC") fun notes(): Flow<List<Note>>
    @Query("SELECT * FROM notes WHERE deletedAt > 0 ORDER BY deletedAt DESC") fun bin(): Flow<List<Note>>
    @Query("SELECT * FROM notes WHERE deletedAt > 0 ORDER BY deletedAt DESC") suspend fun binList(): List<Note>
    @Insert suspend fun insertFolder(f: Folder): Long
    @Update suspend fun updateFolder(f: Folder)
    @Delete suspend fun deleteFolder(f: Folder)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertNote(n: Note): Long
    @Delete suspend fun deleteNote(n: Note)
    @Query("UPDATE notes SET folderId = NULL WHERE folderId = :id") suspend fun orphan(id: Long)
}

val MIG_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE folders ADD COLUMN parentId INTEGER")
    }
}

val MIG_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN sections TEXT")
    }
}

val MIG_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0")
    }
}

val MIG_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN secMode INTEGER NOT NULL DEFAULT 0")
    }
}

/** A habit: period WEEK (days 1..7 = Mon..Sun) or MONTH (days = dates 1..31). done = ISO dates. */
data class Habit(
    val id: Long, val name: String, val period: String, val days: List<Int>, val done: List<String>,
    val tag: String = "", val mode: String = "NORMAL", val relapses: List<String> = emptyList(),
    val noteId: Long = 0L, val pinned: Boolean = false
)

/** A boxed "sectionized" block inside a note. */
data class Sec(val name: String, val text: String, val created: Long, val id: Long = 0L, val plain: Boolean = false)

fun Note.secs(): List<Sec> = try {
    val a = JSONArray(sections ?: "[]")
    List(a.length()) { i ->
        val o = a.get(i)
        if (o is JSONObject) {
            val c = o.optLong("c")
            Sec(o.optString("n"), o.optString("t"), c, o.optLong("i", if (c != 0L) c else -(i + 1L)), o.optBoolean("p"))
        } else Sec("", o.toString(), 0L, -(i + 1L), false)
    }
} catch (e: Exception) {
    emptyList()
}

fun Note.sectionList(): List<String> = secs().map { it.text }

fun List<Sec>.toSectionJson(): String? {
    if (isEmpty()) return null
    val a = JSONArray()
    forEach { a.put(JSONObject().put("n", it.name).put("t", it.text).put("c", it.created).put("i", it.id).put("p", it.plain)) }
    return a.toString()
}

/** Pro mode tasks. kind = PRIOR (to-do list) | PROIER (long-term goal with minor goals). */
/** A small note typed straight into a task (with optional photos). */
data class TNote(val id: Long, val text: String, val images: List<String>)

data class TaskList(
    val id: Long, val topic: Long, val kind: String, val title: String, val items: List<CItem>, val target: Long,
    val notes: List<TNote> = emptyList(), val linked: List<Long> = emptyList()
)

fun thumbOf(p: String): String {
    val dot = p.lastIndexOf('.')
    val slash = p.lastIndexOf('/')
    val t = if (dot > slash) p.substring(0, dot) + "_t.jpg" else p + "_t.jpg"
    return if (File(t).exists()) t else p
}

val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "3gp", "m4v", "mov", "avi")

fun isVideoPath(p: String): Boolean {
    val dot = p.lastIndexOf('.')
    val slash = p.lastIndexOf('/')
    if (dot <= slash) return false
    return p.substring(dot + 1).lowercase() in VIDEO_EXTS
}

fun stemOf(p: String): String {
    val dot = p.lastIndexOf('.')
    val slash = p.lastIndexOf('/')
    return if (dot > slash) p.substring(0, dot) else p
}

@Database(entities = [Folder::class, Note::class], version = 5, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun dao(): NoteDao

    companion object {
        @Volatile private var inst: Db? = null
        fun get(c: Context): Db = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "nizance.db").addMigrations(MIG_1_2, MIG_2_3, MIG_3_4, MIG_4_5).build().also { inst = it }
        }
    }
}

class VM(app: Application) : AndroidViewModel(app) {
    private val dao = Db.get(app).dao()
    private val prefs = app.getSharedPreferences("nz", Context.MODE_PRIVATE)

    val folders = dao.folders().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notes = dao.notes().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val bin = dao.bin().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The last note you opened/edited — powers the "back to last note" icon. */
    var lastNoteId by mutableLongStateOf(prefs.getLong("last", -1L))
        private set

    // ---- look & feel (persisted) ----
    var themeIdx by mutableIntStateOf(prefs.getInt("theme", 0))
        private set
    var accentIdx by mutableIntStateOf(prefs.getInt("accent", 0))
        private set
    var serifTitles by mutableStateOf(prefs.getBoolean("serif", true))
        private set
    var glass by mutableFloatStateOf(prefs.getFloat("glass", .8f))
        private set
    var corner by mutableIntStateOf(prefs.getInt("corner", 1))
        private set

    fun setLook(theme: Int = themeIdx, accent: Int = accentIdx, serif: Boolean = serifTitles, glass: Float = this.glass, corner: Int = this.corner) {
        themeIdx = theme; accentIdx = accent; serifTitles = serif; this.glass = glass; this.corner = corner
        prefs.edit().putInt("theme", theme).putInt("accent", accent).putBoolean("serif", serif)
            .putFloat("glass", glass).putInt("corner", corner).apply()
    }

    // ---- State Desk memory ----
    var deskFolder by mutableLongStateOf(prefs.getLong("deskF", -1L))
        private set
    var deskSub by mutableLongStateOf(prefs.getLong("deskS", -1L))
        private set
    var deskShow by mutableStateOf(prefs.getBoolean("deskShow", false))
        private set
    var deskTag by mutableStateOf(prefs.getString("deskTag", null))
        private set

    fun setDesk(folder: Long = deskFolder, sub: Long = deskSub, show: Boolean = deskShow, tag: String? = deskTag) {
        deskFolder = folder; deskSub = sub; deskShow = show; deskTag = tag
        topicMem[folder] = sub to tag
        persistMem()
        prefs.edit().putLong("deskF", folder).putLong("deskS", sub).putBoolean("deskShow", show).putString("deskTag", tag).apply()
    }

    // ---- Menu: which topic sections are expanded ----
    val openSections = mutableStateListOf<Long>().also { l ->
        (prefs.getString("open", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }.forEach { l.add(it) }
    }

    fun toggleSection(id: Long) {
        if (!openSections.remove(id)) openSections.add(id)
        prefs.edit().putString("open", openSections.joinToString(",")).apply()
    }

    init {
        if (!prefs.getBoolean("seeded", false)) {
            viewModelScope.launch {
                listOf("🌿" to "Life", "🧠" to "Philosophies", "📚" to "Learnings", "🔁" to "Habits")
                    .forEachIndexed { i, p -> dao.insertFolder(Folder(name = p.second, emoji = p.first, kind = "LIFE", sort = i)) }
                prefs.edit().putBoolean("seeded", true).apply()
            }
        }
    }

    fun markLast(id: Long) {
        lastNoteId = id
        prefs.edit().putLong("last", id).apply()
    }

    suspend fun save(n: Note): Long {
        val id = dao.upsertNote(n.copy(updated = System.currentTimeMillis()))
        markLast(id)
        return id
    }

    fun delete(n: Note) {
        viewModelScope.launch {
            dao.deleteNote(n)
            n.imageList.forEach { File(it).delete(); File(stemOf(it) + "_t.jpg").delete() }
            pruneDayLinksFor(setOf(n.id))
            if (lastNoteId == n.id) markLast(-1L)
        }
    }

    fun addFolder(name: String, parent: Long?) {
        viewModelScope.launch {
            dao.insertFolder(
                Folder(name = name.trim(), emoji = "", kind = "TOPIC", parentId = parent,
                    sort = folders.value.count { it.parentId == parent })
            )
        }
    }

    fun updateFolder(f: Folder) { viewModelScope.launch { dao.updateFolder(f) } }

    fun deleteFolder(f: Folder) {
        viewModelScope.launch {
            val all = folders.value.filter { it.parentId == f.id } + f
            all.forEach { dao.orphan(it.id); dao.deleteFolder(it) }
        }
    }

    fun move(f: Folder, delta: Int) {
        viewModelScope.launch {
            val l = folders.value.filter { it.parentId == f.parentId }.toMutableList()
            val i = l.indexOfFirst { it.id == f.id }
            val j = i + delta
            if (i < 0 || j !in l.indices) return@launch
            l.add(j, l.removeAt(i))
            l.forEachIndexed { k, x -> if (x.sort != k) dao.updateFolder(x.copy(sort = k)) }
        }
    }

    // ---------- Recently Deleted (keeps the 10 newest) ----------
    private fun wipeFiles(n: Note) {
        n.imageList.forEach { File(it).delete(); File(stemOf(it) + "_t.jpg").delete() }
        pruneDayLinksFor(setOf(n.id))
    }

    fun trash(ids: Collection<Long>) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            notes.value.filter { ids.contains(it.id) }.forEach {
                dao.upsertNote(it.copy(deletedAt = now))
                if (lastNoteId == it.id) markLast(-1L)
            }
            val b = dao.binList()
            if (b.size > 10) b.drop(10).forEach { wipeFiles(it); dao.deleteNote(it) }
        }
    }

    fun restore(ids: Collection<Long>) {
        viewModelScope.launch {
            bin.value.filter { ids.contains(it.id) }.forEach { n ->
                val f = n.folderId
                val ok = f == null || folders.value.any { it.id == f }
                dao.upsertNote(n.copy(deletedAt = 0L, folderId = if (ok) f else null))
            }
        }
    }

    fun purge(ids: Collection<Long>) {
        viewModelScope.launch {
            bin.value.filter { ids.contains(it.id) }.forEach { wipeFiles(it); dao.deleteNote(it) }
        }
    }

    // ---------- Pro mode tasks (kept in prefs as JSON) ----------
    val tasks = mutableStateListOf<TaskList>()
    var pro by mutableStateOf(prefs.getBoolean("pro", false))
        private set

    fun updatePro(v: Boolean) {
        pro = v
        prefs.edit().putBoolean("pro", v).apply()
    }

    init {
        try {
            val a = JSONArray(prefs.getString("tasks", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val ia = o.getJSONArray("items")
                val its = List(ia.length()) { k -> val x = ia.getJSONObject(k); CItem(x.getBoolean("d"), x.getString("t")) }
                val na = o.optJSONArray("notes")
                val tnotes = ArrayList<TNote>()
                if (na != null) {
                    for (k in 0 until na.length()) {
                        val x = na.getJSONObject(k)
                        val ima = x.optJSONArray("images")
                        val imgs = ArrayList<String>()
                        if (ima != null) { for (m in 0 until ima.length()) { imgs.add(ima.getString(m)) } }
                        tnotes.add(TNote(x.getLong("id"), x.optString("text"), imgs))
                    }
                }
                val la = o.optJSONArray("linked")
                val links = ArrayList<Long>()
                if (la != null) { for (k in 0 until la.length()) { links.add(la.getLong(k)) } }
                tasks.add(TaskList(o.getLong("id"), o.getLong("topic"), o.getString("kind"), o.getString("title"), its, o.optLong("target"), tnotes, links))
            }
        } catch (e: Exception) {
        }
    }

    private fun persistTasks() {
        val a = JSONArray()
        tasks.forEach { t ->
            val ia = JSONArray()
            t.items.forEach { ia.put(JSONObject().put("t", it.text).put("d", it.done)) }
            val nja = JSONArray()
            t.notes.forEach { tn -> nja.put(JSONObject().put("id", tn.id).put("text", tn.text).put("images", JSONArray(tn.images))) }
            a.put(JSONObject().put("id", t.id).put("topic", t.topic).put("kind", t.kind).put("title", t.title).put("target", t.target).put("items", ia).put("notes", nja).put("linked", JSONArray(t.linked)))
        }
        prefs.edit().putString("tasks", a.toString()).apply()
    }

    fun addTask(topic: Long, kind: String, target: Long = 0L) {
        tasks.add(TaskList(System.currentTimeMillis(), topic, kind, "", listOf(CItem(false, "")), target))
        persistTasks()
    }

    fun updateTask(t: TaskList) {
        val i = tasks.indexOfFirst { it.id == t.id }
        if (i >= 0) { tasks[i] = t; persistTasks() }
    }

    /** Apply a change to the CURRENT version of a task (safe to call from async callbacks). */
    fun editTask(id: Long, f: (TaskList) -> TaskList) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) { tasks[i] = f(tasks[i]); persistTasks() }
    }

    fun deleteTask(id: Long) {
        tasks.removeAll { it.id == id }
        persistTasks()
    }

    // ---------- folder tiles look (Settings) ----------
    var folderCols by mutableIntStateOf(prefs.getInt("fcols", 2))
        private set
    var tileScale by mutableFloatStateOf(prefs.getFloat("tscale", 1f))
        private set
    var iconScale by mutableFloatStateOf(prefs.getFloat("iscale", 1f))
        private set

    fun updateFolderLook(cols: Int = folderCols, tile: Float = tileScale, icon: Float = iconScale) {
        folderCols = cols; tileScale = tile; iconScale = icon
        prefs.edit().putInt("fcols", cols).putFloat("tscale", tile).putFloat("iscale", icon).apply()
    }

    // ---------- State Desk: stretchy top panel + per-topic memory ----------
    var deskPanel by mutableStateOf(prefs.getBoolean("deskPanel", false))
        private set

    fun updatePanel(v: Boolean) {
        deskPanel = v
        prefs.edit().putBoolean("deskPanel", v).apply()
    }

    private val topicMem = HashMap<Long, Pair<Long, String?>>().also { m ->
        try {
            val o = JSONObject(prefs.getString("topicMem", "{}") ?: "{}")
            o.keys().forEach { k ->
                val x = o.getJSONObject(k)
                m[k.toLong()] = x.optLong("s", -1L) to (if (x.has("t") && !x.isNull("t")) x.getString("t") else null)
            }
        } catch (e: Exception) {
        }
    }

    private fun persistMem() {
        val o = JSONObject()
        topicMem.forEach { (k, v) -> o.put(k.toString(), JSONObject().put("s", v.first).put("t", v.second ?: JSONObject.NULL)) }
        prefs.edit().putString("topicMem", o.toString()).apply()
    }

    /** Switch topic but come back to where you were in it (folder + tag). */
    fun switchTopic(id: Long) {
        val m = topicMem[id]
        setDesk(folder = id, sub = m?.first ?: -1L, tag = m?.second)
    }

    // ---------- remembered UI state ----------
    var page by mutableIntStateOf(prefs.getInt("page", 0).coerceIn(0, 3))
        private set
    var menuView by mutableIntStateOf(prefs.getInt("menuView", 0))
        private set
    val editingId: Long = prefs.getLong("editing", 0L)

    fun updatePage(p: Int) { page = p; prefs.edit().putInt("page", p).apply() }
    fun updateMenuView(v: Int) { menuView = v; prefs.edit().putInt("menuView", v).apply() }
    fun setEditing(id: Long) { prefs.edit().putLong("editing", id).apply() }
    fun clearEditing(id: Long) { if (prefs.getLong("editing", 0L) == id) prefs.edit().putLong("editing", 0L).apply() }

    private val saveLock = Mutex()

    /** Serialised, exception-proof save used by autosave: a DB hiccup can never crash the editor. */
    suspend fun saveSafe(n: Note): Long = saveLock.withLock {
        try {
            save(n)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            n.id
        }
    }

    // ---------- calendar day links + featured note (persisted, pruned only on hard delete) ----------
    var dayLinksVer by mutableIntStateOf(0)
        private set
    private val dayLinksMap = HashMap<String, MutableList<Long>>().also { m ->
        try {
            val o = JSONObject(prefs.getString("dayLinks", "{}") ?: "{}")
            o.keys().forEach { k ->
                val a = o.optJSONArray(k) ?: return@forEach
                val l = ArrayList<Long>()
                for (i in 0 until a.length()) l.add(a.getLong(i))
                if (l.isNotEmpty()) m[k] = l
            }
        } catch (e: Exception) {
        }
    }

    private fun persistDayLinks() {
        val o = JSONObject()
        dayLinksMap.forEach { (k, v) -> o.put(k, JSONArray(v)) }
        prefs.edit().putString("dayLinks", o.toString()).apply()
        dayLinksVer++
    }

    fun dayLinksOf(date: String): List<Long> {
        dayLinksVer
        return dayLinksMap[date]?.toList() ?: emptyList()
    }

    fun attachDayNotes(date: String, ids: Collection<Long>) {
        if (ids.isEmpty()) return
        val l = dayLinksMap.getOrPut(date) { ArrayList() }
        ids.forEach { if (!l.contains(it)) l.add(it) }
        persistDayLinks()
    }

    fun detachDayNote(date: String, id: Long) {
        val l = dayLinksMap[date] ?: return
        l.remove(id)
        if (l.isEmpty()) dayLinksMap.remove(date)
        persistDayLinks()
    }

    fun pruneDayLinksFor(ids: Set<Long>) {
        if (ids.isEmpty()) return
        var changed = false
        val it = dayLinksMap.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            val before = e.value.size
            e.value.removeAll { ids.contains(it) }
            if (e.value.size != before) changed = true
            if (e.value.isEmpty()) it.remove()
        }
        var featChanged = false
        val fit = dayFeatureMap.entries.iterator()
        while (fit.hasNext()) {
            val e = fit.next()
            if (ids.contains(e.value)) { fit.remove(); featChanged = true }
        }
        if (changed) persistDayLinks()
        if (featChanged) persistDayFeature()
    }

    private val dayFeatureMap = HashMap<String, Long>().also { m ->
        try {
            val o = JSONObject(prefs.getString("dayFeature", "{}") ?: "{}")
            o.keys().forEach { k -> m[k] = o.getLong(k) }
        } catch (e: Exception) {
        }
    }

    private fun persistDayFeature() {
        val o = JSONObject()
        dayFeatureMap.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("dayFeature", o.toString()).apply()
        dayLinksVer++
    }

    fun dayFeatureOf(date: String): Long {
        dayLinksVer
        return dayFeatureMap[date] ?: 0L
    }

    fun setDayFeature(date: String, id: Long) {
        if (id <= 0L) dayFeatureMap.remove(date) else dayFeatureMap[date] = id
        persistDayFeature()
    }

    // ---------- calendar / summarizer layout prefs ----------
    var calRowH by mutableIntStateOf(prefs.getInt("calRowH", 46))
        private set
    var sumH by mutableIntStateOf(prefs.getInt("sumH", 0))
        private set
    var sumSplit by mutableFloatStateOf(prefs.getFloat("sumSplit", 0.55f))
        private set
    var calGrid by mutableStateOf(prefs.getString("calGrid", "MOSAIC") ?: "MOSAIC")
        private set

    fun updateCalRowH(px: Int) {
        calRowH = px.coerceIn(28, 72)
        prefs.edit().putInt("calRowH", calRowH).apply()
    }

    fun updateSumH(px: Int) {
        sumH = px.coerceAtLeast(0)
        prefs.edit().putInt("sumH", sumH).apply()
    }

    fun updateSumSplit(r: Float) {
        sumSplit = r.coerceIn(0.28f, 0.72f)
        prefs.edit().putFloat("sumSplit", sumSplit).apply()
    }

    fun updateCalGrid(mode: String) {
        calGrid = mode
        prefs.edit().putString("calGrid", mode).apply()
    }

    // ---------- video import (copied as-is into filesDir/img/<nanoTime>.<ext>) ----------
    suspend fun importVideos(uris: List<Uri>): List<String> =
        withContext(Dispatchers.IO) {
            uris.mapNotNull { copyVideo(it) }
        }

    private fun copyVideo(uri: Uri): String? {
        return try {
        val app = getApplication<Application>()
        val cr = app.contentResolver
        val ext = runCatching {
            cr.getType(uri)?.substringAfter('/', "")?.lowercase()
        }.getOrNull().orEmpty().let { if (it == "quicktime") "mov" else if (it == "matroska") "mkv" else it }
            .ifBlank { "mp4" }
            .let { if (it in VIDEO_EXTS) it else "mp4" }
        val dir = File(app.filesDir, "img").apply { mkdirs() }
        val name = System.nanoTime().toString()
        val f = File(dir, "$name.$ext")
        cr.openInputStream(uri)?.use { ins -> FileOutputStream(f).use { o -> ins.copyTo(o) } } ?: return null
        makeVideoThumb(f)
        f.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    private fun makeVideoThumb(f: File) {
        try {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(f.absolutePath)
                val bmp = mmr.getFrameAtTime(0L) ?: return
                FileOutputStream(File(f.parentFile, f.name.substringBeforeLast('.') + "_t.jpg")).use {
                    scaled(bmp, 640).compress(Bitmap.CompressFormat.JPEG, 80, it)
                }
            } finally {
                runCatching { mmr.release() }
            }
        } catch (e: Exception) {
        }
    }

    // ---------- where you stopped writing in each note ----------
    private val carets = HashMap<Long, Int>().also { m ->
        try {
            val o = JSONObject(prefs.getString("carets", "{}") ?: "{}")
            o.keys().forEach { k -> m[k.toLong()] = o.getInt(k) }
        } catch (e: Exception) {
        }
    }

    fun caretOf(noteId: Long): Int? = carets[noteId]

    fun rememberCaret(noteId: Long, offset: Int) {
        carets[noteId] = offset
        val o = JSONObject()
        carets.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs.edit().putString("carets", o.toString()).apply()
    }

    // ---------- habits (kept in prefs as JSON) ----------
    val habits = mutableStateListOf<Habit>()

    init {
        try {
            val a = JSONArray(prefs.getString("habits", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val da = o.getJSONArray("days")
                val dn = o.getJSONArray("done")
                val ra = o.optJSONArray("relapses")
                val rl = ArrayList<String>()
                if (ra != null) { for (k in 0 until ra.length()) { rl.add(ra.getString(k)) } }
                habits.add(
                    Habit(
                        o.getLong("id"), o.getString("name"), o.getString("period"),
                        List(da.length()) { da.getInt(it) }, List(dn.length()) { dn.getString(it) },
                        o.optString("tag"), o.optString("mode", "NORMAL"), rl, o.optLong("note", 0L),
                        o.optBoolean("pinned", false)
                    )
                )
            }
        } catch (e: Exception) {
        }
    }

    private fun persistHabits() {
        val a = JSONArray()
        habits.forEach { h ->
            a.put(
                JSONObject().put("id", h.id).put("name", h.name).put("period", h.period)
                    .put("days", JSONArray(h.days)).put("done", JSONArray(h.done))
                    .put("tag", h.tag).put("mode", h.mode).put("relapses", JSONArray(h.relapses)).put("note", h.noteId)
                    .put("pinned", h.pinned)
            )
        }
        prefs.edit().putString("habits", a.toString()).apply()
    }

    fun saveHabit(h: Habit) {
        val i = habits.indexOfFirst { it.id == h.id }
        if (i >= 0) habits[i] = h else habits.add(h)
        persistHabits()
    }

    fun deleteHabit(id: Long) {
        habits.removeAll { it.id == id }
        persistHabits()
    }

    fun attachHabitNote(id: Long, noteId: Long) {
        val i = habits.indexOfFirst { it.id == id }
        if (i < 0) return
        habits[i] = habits[i].copy(noteId = noteId)
        persistHabits()
    }

    fun toggleHabitPinned(id: Long) {
        val i = habits.indexOfFirst { it.id == id }
        if (i < 0) return
        habits[i] = habits[i].copy(pinned = !habits[i].pinned)
        persistHabits()
    }

    fun toggleRelapse(id: Long, date: String) {
        val i = habits.indexOfFirst { it.id == id }
        if (i < 0) return
        val h = habits[i]
        val l = h.relapses.toMutableList()
        // the start day is the anchor of the whole habit: tapping it does nothing
        if (l.isNotEmpty() && l.sorted().first() == date) return
        if (!l.remove(date)) l.add(date)
        habits[i] = h.copy(relapses = l.sorted())
        persistHabits()
    }

    fun toggleHabitDay(id: Long, date: String) {
        val i = habits.indexOfFirst { it.id == id }
        if (i < 0) return
        val h = habits[i]
        habits[i] = h.copy(done = if (h.done.contains(date)) h.done - date else h.done + date)
        persistHabits()
    }

    // ---------- multi-select ----------
    val selNotes = mutableStateListOf<Long>()
    val selFolders = mutableStateListOf<Long>()
    val selecting: Boolean get() = selNotes.isNotEmpty() || selFolders.isNotEmpty()

    fun toggleNoteSel(id: Long) { if (!selNotes.remove(id)) selNotes.add(id) }
    fun toggleFolderSel(id: Long) { if (!selFolders.remove(id)) selFolders.add(id) }
    fun clearSel() { selNotes.clear(); selFolders.clear() }

    /** Select everything that sits in the same topic/folder as the last item you selected. */
    fun selectAllInContext() {
        val fl = folders.value
        val nl = notes.value
        val container: Long? = if (selNotes.isNotEmpty()) {
            nl.firstOrNull { it.id == selNotes.last() }?.folderId
        } else {
            fl.firstOrNull { it.id == selFolders.last() }?.parentId
        }
        nl.filter { it.folderId == container }.forEach { if (!selNotes.contains(it.id)) selNotes.add(it.id) }
        if (container != null) fl.filter { it.parentId == container }.forEach { if (!selFolders.contains(it.id)) selFolders.add(it.id) }
    }

    fun deleteSelected() {
        val ns = selNotes.toList()
        val fs = selFolders.toList()
        clearSel()
        trash(ns)
        viewModelScope.launch {
            fs.forEach { fid ->
                val f = folders.value.firstOrNull { it.id == fid }
                if (f != null) (folders.value.filter { it.parentId == fid } + f).forEach { dao.orphan(it.id); dao.deleteFolder(it) }
            }
        }
    }

    fun moveNotes(ids: List<Long>, folderId: Long?) {
        viewModelScope.launch {
            notes.value.filter { ids.contains(it.id) }.forEach { dao.upsertNote(it.copy(folderId = folderId)) }
        }
    }

    // ---------- export / import (zip = data.json + images/) ----------
    fun exportTo(uri: Uri, fSel: Set<Long>, nSel: Set<Long>, done: (String) -> Unit) {
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try { buildExport(uri, fSel, nSel) } catch (e: Exception) { "Export failed: " + (e.message ?: "unknown error") }
            }
            done(msg)
        }
    }

    private fun buildExport(uri: Uri, fSel: Set<Long>, nSel: Set<Long>): String {
        val allF = folders.value
        val allN = notes.value
        val fin = HashSet<Long>()
        fSel.forEach { id -> fin.add(id); allF.filter { it.parentId == id }.forEach { k -> fin.add(k.id) } }
        val nin = HashSet<Long>(nSel)
        allN.forEach { n -> val fid = n.folderId; if (fid != null && fin.contains(fid)) nin.add(n.id) }
        allN.filter { nin.contains(it.id) }.forEach { n -> val fid = n.folderId; if (fid != null) fin.add(fid) }
        allF.filter { fin.contains(it.id) }.forEach { f -> val p = f.parentId; if (p != null) fin.add(p) }

        val files = LinkedHashMap<String, File>()
        fun noteJson(n: Note): JSONObject {
            val imgs = JSONArray()
            n.imageList.forEach { p ->
                val f = File(p)
                if (f.exists()) { val name = "images/" + f.name; files[name] = f; imgs.put(name) }
            }
            return JSONObject().put("title", n.title).put("shortTitle", n.shortTitle).put("body", n.body)
                .put("isList", n.isList).put("pinned", n.pinned).put("color", n.colorIdx).put("photoMode", n.photoMode)
                .put("created", n.created).put("updated", n.updated).put("secMode", n.secMode)
                .put("sections", JSONArray(n.sections ?: "[]")).put("images", imgs)
        }
        fun notesIn(fid: Long?): JSONArray {
            val a = JSONArray()
            allN.filter { it.folderId == fid && nin.contains(it.id) }.sortedBy { it.created }.forEach { a.put(noteJson(it)) }
            return a
        }
        val topics = JSONArray()
        allF.filter { it.parentId == null && fin.contains(it.id) }.forEach { t ->
            val fo = JSONArray()
            allF.filter { it.parentId == t.id && fin.contains(it.id) }.forEach { k ->
                fo.put(JSONObject().put("name", k.name).put("grid", k.grid).put("notes", notesIn(k.id)))
            }
            topics.put(JSONObject().put("name", t.name).put("grid", t.grid).put("folders", fo).put("notes", notesIn(t.id)))
        }
        val root = JSONObject().put("app", "nizance").put("format", 1).put("topics", topics).put("inbox", notesIn(null))

        getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
            ZipOutputStream(os.buffered()).use { z ->
                z.putNextEntry(ZipEntry("data.json"))
                z.write(root.toString(2).toByteArray(Charsets.UTF_8))
                z.closeEntry()
                files.forEach { (name, f) ->
                    z.putNextEntry(ZipEntry(name))
                    f.inputStream().use { it.copyTo(z) }
                    z.closeEntry()
                }
            }
        }
        return "Exported " + nin.size + " notes in " + fin.size + " topics/folders"
    }

    fun importFrom(uri: Uri, done: (String) -> Unit) {
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try { readImport(uri) } catch (e: Exception) { "Import failed: " + (e.message ?: "unknown error") }
            }
            done(msg)
        }
    }

    private fun makeThumb(f: File) {
        try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, o)
            var s = 1
            while (maxOf(o.outWidth, o.outHeight) / s > 1280) s *= 2
            val sample = s
            val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return
            FileOutputStream(File(f.parentFile, f.name.removeSuffix(".jpg") + "_t.jpg")).use {
                scaled(b, 640).compress(Bitmap.CompressFormat.JPEG, 80, it)
            }
        } catch (e: Exception) {
        }
    }

    private suspend fun readImport(uri: Uri): String {
        val app = getApplication<Application>()
        val dir = File(app.filesDir, "img").apply { mkdirs() }
        var json: String? = null
        val imgMap = HashMap<String, String>()
        app.contentResolver.openInputStream(uri)?.use { ins ->
            ZipInputStream(ins.buffered()).use { z ->
                var e = z.nextEntry
                while (e != null) {
                    val name = e.name
                    if (name == "data.json") {
                        json = z.readBytes().toString(Charsets.UTF_8)
                    } else if (name.startsWith("images/") && !e.isDirectory) {
                        val dot = name.lastIndexOf('.')
                        val ext = if (dot > name.lastIndexOf('/')) name.substring(dot + 1).lowercase() else "jpg"
                        val safe = if (ext in VIDEO_EXTS) ext else "jpg"
                        val f = File(dir, System.nanoTime().toString() + "." + safe)
                        FileOutputStream(f).use { o -> z.copyTo(o) }
                        if (safe in VIDEO_EXTS) makeVideoThumb(f) else makeThumb(f)
                        imgMap[name] = f.absolutePath
                    }
                    e = z.nextEntry
                }
            }
        }
        val text = json ?: return "Not a Nizance export (no data.json found)"
        val root = JSONObject(text)
        if (root.optString("app") != "nizance") return "Not a Nizance export"

        val created = ArrayList<Folder>()
        val existing = notes.value
        var addedN = 0
        var addedF = 0

        suspend fun ensureFolder(name: String, parent: Long?, grid: String): Long {
            val all = folders.value + created
            val ex = all.firstOrNull { it.name == name && it.parentId == parent }
            if (ex != null) return ex.id
            val sort = all.count { it.parentId == parent }
            val f = Folder(name = name, emoji = "", kind = "TOPIC", grid = grid, parentId = parent, sort = sort)
            val id = dao.insertFolder(f)
            created.add(f.copy(id = id))
            addedF++
            return id
        }

        suspend fun addNotes(arr: JSONArray?, fid: Long?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val title = o.optString("title")
                val body = o.optString("body")
                val cr = o.optLong("created", System.currentTimeMillis())
                if (existing.any { it.created == cr && it.title == title && it.body == body && it.folderId == fid }) continue
                val paths = ArrayList<String>()
                val im = o.optJSONArray("images")
                if (im != null) {
                    for (k in 0 until im.length()) { imgMap[im.getString(k)]?.let { paths.add(it) } }
                }
                val sec = ArrayList<Sec>()
                val sa = o.optJSONArray("sections")
                if (sa != null) {
                    for (k in 0 until sa.length()) { val so = sa.get(k); sec.add(if (so is JSONObject) Sec(so.optString("n"), so.optString("t"), so.optLong("c")) else Sec("", so.toString(), 0L)) }
                }
                dao.upsertNote(
                    Note(
                        folderId = fid, title = title, shortTitle = o.optString("shortTitle"), body = body,
                        isList = o.optBoolean("isList"), pinned = o.optBoolean("pinned"), colorIdx = o.optInt("color"),
                        images = paths.joinToString("\n"), photoMode = o.optInt("photoMode"), sections = sec.toSectionJson(), secMode = o.optInt("secMode"),
                        created = cr, updated = o.optLong("updated", cr)
                    )
                )
                addedN++
            }
        }

        val topics = root.optJSONArray("topics")
        for (i in 0 until (topics?.length() ?: 0)) {
            if (topics == null) break
            val t = topics.getJSONObject(i)
            val tid = ensureFolder(t.optString("name"), null, t.optString("grid", "MOSAIC"))
            addNotes(t.optJSONArray("notes"), tid)
            val fo = t.optJSONArray("folders")
            for (j in 0 until (fo?.length() ?: 0)) {
                if (fo == null) break
                val k = fo.getJSONObject(j)
                val kid = ensureFolder(k.optString("name"), tid, k.optString("grid", "MOSAIC"))
                addNotes(k.optJSONArray("notes"), kid)
            }
        }
        addNotes(root.optJSONArray("inbox"), null)
        return "Imported " + addedN + " notes, " + addedF + " new topics/folders"
    }

    /** Copies picked photos into app storage, downscaled (max ~2400px) + JPEG 85 so notes stay light. */
    suspend fun importImages(uris: List<Uri>): List<String> =
        withContext(Dispatchers.IO) { uris.mapNotNull { compress(it) } }

    /** Copies picked photos AND videos: photos go through compress(), videos are copied as-is with a thumb. */
    suspend fun importMedia(uris: List<Uri>): List<String> =
        withContext(Dispatchers.IO) {
            uris.mapNotNull { u ->
                val type = runCatching { getApplication<Application>().contentResolver.getType(u) }.getOrNull().orEmpty()
                if (type.startsWith("video/")) copyVideo(u) else compress(u)
            }
        }

    private fun scaled(b: Bitmap, max: Int): Bitmap {
        val m = maxOf(b.width, b.height)
        if (m <= max) return b
        val r = max.toFloat() / m
        return Bitmap.createScaledBitmap(b, (b.width * r).toInt().coerceAtLeast(1), (b.height * r).toInt().coerceAtLeast(1), true)
    }

    private fun compress(uri: Uri): String? = try {
        val app = getApplication<Application>()
        val cr = app.contentResolver
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, b) }
        var s = 1
        while (maxOf(b.outWidth, b.outHeight) / s > 2400) s *= 2
        val sample = s
        val bmp = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        if (bmp == null) null else {
            val rot = runCatching {
                cr.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
            }.getOrNull() ?: 1
            val deg = when (rot) {
                6 -> 90f
                3 -> 180f
                8 -> 270f
                else -> 0f
            }
            val out = if (deg != 0f) {
                Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true)
            } else bmp
            val dir = File(app.filesDir, "img").apply { mkdirs() }
            val name = System.nanoTime().toString()
            val f = File(dir, "$name.jpg")
            FileOutputStream(f).use { scaled(out, 1920).compress(Bitmap.CompressFormat.JPEG, 85, it) }
            FileOutputStream(File(dir, name + "_t.jpg")).use { scaled(out, 640).compress(Bitmap.CompressFormat.JPEG, 80, it) }
            f.absolutePath
        }
    } catch (e: Exception) {
        null
    }
}
