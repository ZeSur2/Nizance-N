package com.nizance

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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
import kotlinx.coroutines.withContext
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
    val created: Long = System.currentTimeMillis(),
    val updated: Long = System.currentTimeMillis()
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
    title.isBlank() && shortTitle.isBlank() && images.isBlank() &&
        (if (isList) body.toItems().all { it.text.isBlank() } else body.isBlank())

@Dao
interface NoteDao {
    @Query("SELECT * FROM folders ORDER BY sort, id") fun folders(): Flow<List<Folder>>
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updated DESC") fun notes(): Flow<List<Note>>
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

fun thumbOf(p: String): String {
    val t = p.removeSuffix(".jpg") + "_t.jpg"
    return if (File(t).exists()) t else p
}

@Database(entities = [Folder::class, Note::class], version = 2, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun dao(): NoteDao

    companion object {
        @Volatile private var inst: Db? = null
        fun get(c: Context): Db = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "nizance.db").addMigrations(MIG_1_2).build().also { inst = it }
        }
    }
}

class VM(app: Application) : AndroidViewModel(app) {
    private val dao = Db.get(app).dao()
    private val prefs = app.getSharedPreferences("nz", Context.MODE_PRIVATE)

    val folders = dao.folders().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notes = dao.notes().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
        prefs.edit().putLong("deskF", folder).putLong("deskS", sub).putBoolean("deskShow", show).putString("deskTag", tag).apply()
    }

    // ---- Menu: which topic sections are expanded ----
    val openSections = mutableStateListOf<Long>()
    fun toggleSection(id: Long) { if (!openSections.remove(id)) openSections.add(id) }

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
            n.imageList.forEach { File(it).delete(); File(it.removeSuffix(".jpg") + "_t.jpg").delete() }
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

    /** Copies picked photos into app storage, downscaled (max ~2400px) + JPEG 85 so notes stay light. */
    suspend fun importImages(uris: List<Uri>): List<String> =
        withContext(Dispatchers.IO) { uris.mapNotNull { compress(it) } }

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
