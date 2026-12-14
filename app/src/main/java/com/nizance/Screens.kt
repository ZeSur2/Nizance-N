@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.nizance

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class EditorReq(val id: Long, val folderId: Long?, val quick: Boolean, val list: Boolean)
data class TabSpec(val emoji: String?, val label: String)
data class FolderDlg(val folder: Folder?, val kind: String)

// =====================================================================
//  App shell: top bar, swipeable tabs, bottom bar, overlays
// =====================================================================
@Composable
fun App(vm: VM) {
    val cs = MaterialTheme.colorScheme
    val folders by vm.folders.collectAsState()
    val notes by vm.notes.collectAsState()
    val scope = rememberCoroutineScope()

    var editor by remember { mutableStateOf<EditorReq?>(null) }
    var openId by remember { mutableStateOf<Long?>(null) }
    var more by remember { mutableStateOf(false) }
    var dlg by remember { mutableStateOf<FolderDlg?>(null) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var plus by remember { mutableStateOf(false) }

    val tabs = folders.filter { it.tabbed }
    val pager = rememberPagerState(pageCount = { 1 + tabs.size })
    val open = folders.firstOrNull { it.id == openId }
    val current = open ?: tabs.getOrNull(pager.currentPage - 1)
    val q = query.trim()
    val results = if (q.isEmpty()) emptyList() else notes.filter {
        it.title.contains(q, true) || it.body.contains(q, true) || it.shortTitle.contains(q, true)
    }

    fun openNote(n: Note) { editor = EditorReq(n.id, n.folderId, false, n.isList) }
    fun newNote(list: Boolean) { editor = EditorReq(0L, current?.id, false, list) }
    fun quickNote() { editor = EditorReq(0L, current?.id, true, false) }
    fun select(i: Int) {
        openId = null; searching = false; query = ""
        scope.launch { pager.animateScrollToPage(i) }
    }
    fun openFolder(f: Folder) {
        val i = tabs.indexOfFirst { it.id == f.id }
        if (i >= 0) select(i + 1) else openId = f.id
    }

    BackHandler(enabled = editor == null && (searching || open != null || pager.currentPage != 0)) {
        if (searching) { searching = false; query = "" }
        else if (open != null) { openId = null }
        else { scope.launch { pager.animateScrollToPage(0) } }
    }

    Surface(Modifier.fillMaxSize(), color = cs.background, contentColor = cs.onBackground) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Accent.copy(alpha = .09f), Color.Transparent),
                        center = Offset(size.width * .9f, 0f), radius = size.width * 1.1f
                    )
                )
            }
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                TopBar(
                    title = current?.let { it.emoji + " " + it.name } ?: "Nizance",
                    back = if (open != null) ({ openId = null }) else null,
                    searching = searching, query = query, onQuery = { query = it },
                    onSearch = { searching = !searching; if (!searching) query = "" },
                    canLast = notes.any { it.id == vm.lastNoteId },
                    onLast = { notes.firstOrNull { it.id == vm.lastNoteId }?.let { openNote(it) } },
                    onMore = { more = true }
                )
                Box(Modifier.weight(1f)) {
                    if (searching && q.isNotEmpty()) {
                        if (results.isEmpty()) Empty("Nothing found.") else NoteGrid(results, "MOSAIC") { openNote(it) }
                    } else if (open != null) {
                        FolderPane(open, notes, vm) { openNote(it) }
                    } else {
                        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { p ->
                            if (p == 0) {
                                HomePane(folders, notes, { openFolder(it) }, { openNote(it) })
                            } else {
                                val f = tabs.getOrNull(p - 1)
                                if (f != null) FolderPane(f, notes, vm) { openNote(it) }
                            }
                        }
                    }
                }
            }

            Box(Modifier.align(Alignment.BottomCenter)) {
                BottomBar(
                    tabs = listOf(TabSpec(null, "Menu")) + tabs.map { TabSpec(it.emoji, it.name) },
                    sel = pager.currentPage, onSel = { select(it) },
                    onTap = { plus = true }, onDouble = { plus = false; quickNote() }
                ) {
                    DropdownMenu(expanded = plus, onDismissRequest = { plus = false }) {
                        DropdownMenuItem(
                            text = { Text("New note") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                            onClick = { plus = false; newNote(false) }
                        )
                        DropdownMenuItem(
                            text = { Text("New checklist") }, leadingIcon = { Icon(Icons.Filled.CheckBox, null) },
                            onClick = { plus = false; newNote(true) }
                        )
                        DropdownMenuItem(
                            text = { Text("New project") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { plus = false; dlg = FolderDlg(null, "PROJECT") }
                        )
                    }
                }
            }

            Crossfade(targetState = editor, animationSpec = tween(160), label = "editor") { req ->
                if (req != null) {
                    Editor(vm, req, notes.firstOrNull { it.id == req.id }, folders) { editor = null }
                }
            }
        }
    }

    if (more) {
        MoreSheet(
            folders, notes, vm, onDismiss = { more = false },
            onNew = { k -> dlg = FolderDlg(null, k) }, onEdit = { f -> dlg = FolderDlg(f, f.kind) }
        )
    }
    dlg?.let { d ->
        FolderDialog(d, { dlg = null }) { name, emoji ->
            val f = d.folder
            if (f == null) vm.addFolder(name, emoji, d.kind)
            else vm.updateFolder(f.copy(name = name, emoji = emoji.ifBlank { f.emoji }))
            dlg = null
        }
    }
}

@Composable
fun TopBar(
    title: String, back: (() -> Unit)?, searching: Boolean, query: String, onQuery: (String) -> Unit,
    onSearch: () -> Unit, canLast: Boolean, onLast: () -> Unit, onMore: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fr = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching) fr.requestFocus() }
    Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        else Spacer(Modifier.width(10.dp))
        if (searching) {
            Field(
                query, onQuery, "Search notes…", TextStyle(color = cs.onBackground, fontSize = 18.sp),
                Modifier.weight(1f).focusRequester(fr), singleLine = true
            )
        } else {
            Text(
                title, Modifier.weight(1f), fontFamily = Serif, fontSize = 26.sp, fontWeight = FontWeight.Medium,
                color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onLast, enabled = canLast) {
            Icon(Icons.Filled.History, "Back to last note", tint = if (canLast) cs.onBackground else cs.onSurfaceVariant.copy(alpha = .4f))
        }
        IconButton(onClick = onSearch) { Icon(if (searching) Icons.Filled.Close else Icons.Filled.Search, "Search") }
        IconButton(onClick = onMore) { Icon(Icons.Filled.MoreVert, "Projects & folders") }
    }
}

@Composable
fun BottomBar(
    tabs: List<TabSpec>, sel: Int, onSel: (Int) -> Unit, onTap: () -> Unit, onDouble: () -> Unit,
    menu: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val st = rememberLazyListState()
    val s = sel.coerceIn(0, tabs.lastIndex)
    LaunchedEffect(s, tabs.size) { st.animateScrollToItem(s) }
    val tap by rememberUpdatedState(onTap)
    val dbl by rememberUpdatedState(onDouble)
    val pill = RoundedCornerShape(33.dp)
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            state = st,
            modifier = Modifier.weight(1f).height(66.dp).clip(pill)
                .background(cs.surface.copy(alpha = .94f)).border(1.dp, cs.outline.copy(alpha = .3f), pill),
            contentPadding = PaddingValues(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(tabs) { i, t ->
                val on = i == s
                Column(
                    Modifier.widthIn(min = 64.dp).clip(RoundedCornerShape(22.dp))
                        .background(if (on) cs.primary.copy(alpha = .18f) else Color.Transparent)
                        .clickable { onSel(i) }.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (t.emoji == null) {
                        Icon(Icons.Filled.Home, null, tint = if (on) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(24.dp))
                    } else Text(t.emoji, fontSize = 20.sp)
                    Text(t.label, fontSize = 11.sp, maxLines = 1, color = if (on) cs.primary else cs.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        // + : tap = menu, double-tap = instant quick note
        Box {
            Box(
                Modifier.size(66.dp).clip(CircleShape).background(cs.primary)
                    .pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onDoubleTap = { dbl() }) },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, "New note (double-tap = quick note)", tint = cs.onPrimary, modifier = Modifier.size(32.dp)) }
            menu()
        }
    }
}

// =====================================================================
//  Home ("Menu") — music-app style chips: Projects / Life / Inbox / All
// =====================================================================
@Composable
fun HomePane(folders: List<Folder>, notes: List<Note>, onFolder: (Folder) -> Unit, onNote: (Note) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(-1) }
    val cur = if (tab >= 0) tab else if (folders.any { it.kind == "PROJECT" }) 0 else 1
    val labels = listOf("Projects", "Life", "Inbox", "All")
    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) { itemsIndexed(labels) { i, l -> Pill(l, cur == i) { tab = i } } }
        Spacer(Modifier.height(8.dp))
        when (cur) {
            0, 1 -> {
                val kind = if (cur == 0) "PROJECT" else "LIFE"
                val list = folders.filter { it.kind == kind }
                if (list.isEmpty()) {
                    Empty(if (cur == 0) "No projects yet.\nOpen ⋮ at the top and add one." else "No life folders yet.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 130.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list.size) { idx ->
                            val f = list[idx]
                            FolderTile(f, notes.count { it.folderId == f.id }) { onFolder(f) }
                        }
                    }
                }
            }
            2 -> NoteGrid(notes.filter { it.folderId == null }, "MOSAIC") { onNote(it) }
            else -> NoteGrid(notes, "MOSAIC") { onNote(it) }
        }
    }
}

@Composable
fun FolderTile(f: Folder, count: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface.copy(alpha = .8f))
            .border(1.dp, cs.outline.copy(alpha = .28f), shape).clickable(onClick = onClick).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(f.emoji, fontSize = 30.sp)
            Spacer(Modifier.weight(1f))
            if (f.tabbed) Icon(Icons.Filled.PushPin, null, tint = cs.primary, modifier = Modifier.size(16.dp))
        }
        Text(f.name, fontFamily = Serif, fontSize = 18.sp, maxLines = 1, color = cs.onSurface)
        Text("$count note" + (if (count == 1) "" else "s"), fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

// =====================================================================
//  Folder / project view: tag bar (short titles) + grid mode switcher
// =====================================================================
@Composable
fun FolderPane(f: Folder, all: List<Note>, vm: VM, onOpen: (Note) -> Unit) {
    val mine = all.filter { it.folderId == f.id }
    var tag by rememberSaveable(f.id) { mutableStateOf<String?>(null) }
    var gm by remember { mutableStateOf(false) }
    val tags = mine.map { it.shortTitle.trim() }.filter { it.isNotEmpty() }.distinct()
    val t = tag
    val shown = if (t != null && tags.contains(t)) mine.filter { it.shortTitle.trim() == t } else mine
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tags.isNotEmpty()) item { Pill("All", t == null) { tag = null } }
                items(tags.size) { i -> val x = tags[i]; Pill(x, t == x) { tag = x } }
            }
            Box {
                IconButton(onClick = { gm = true }) { Icon(Icons.Filled.GridView, "Layout") }
                DropdownMenu(expanded = gm, onDismissRequest = { gm = false }) {
                    listOf("MOSAIC" to "Mosaic", "TILES" to "Tiles", "LIST" to "List", "COMPACT" to "Compact").forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.second) },
                            leadingIcon = if (f.grid == p.first) ({ Icon(Icons.Filled.Check, null) }) else null,
                            onClick = { vm.updateFolder(f.copy(grid = p.first)); gm = false }
                        )
                    }
                }
            }
        }
        if (shown.isEmpty()) Empty("Nothing here yet.\nTap + to write, or double-tap + for a quick note.")
        else NoteGrid(shown, f.grid, onOpen)
    }
}

// =====================================================================
//  ⋮ sheet: projects & folders manager (kept out of sight until needed)
// =====================================================================
@Composable
fun MoreSheet(
    folders: List<Folder>, notes: List<Note>, vm: VM,
    onDismiss: () -> Unit, onNew: (String) -> Unit, onEdit: (Folder) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var del by remember { mutableStateOf<Folder?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            Text("Projects & folders", fontFamily = Serif, fontSize = 22.sp)
            Text("Pin one (📌) to give it a bottom tab you can swipe to.", fontSize = 13.sp, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(folders.size) { idx ->
                    val f = folders[idx]
                    var m by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f.emoji, fontSize = 24.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, fontSize = 16.sp, maxLines = 1)
                            Text(
                                (if (f.kind == "LIFE") "Life folder" else "Project") + " · " + notes.count { it.folderId == f.id } + " notes",
                                fontSize = 12.sp, color = cs.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { vm.updateFolder(f.copy(tabbed = !f.tabbed)) }) {
                            Icon(
                                if (f.tabbed) Icons.Filled.PushPin else Icons.Outlined.PushPin, "Bottom tab",
                                tint = if (f.tabbed) cs.primary else cs.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(onClick = { m = true }) { Icon(Icons.Filled.MoreVert, null) }
                            DropdownMenu(expanded = m, onDismissRequest = { m = false }) {
                                DropdownMenuItem(text = { Text("Move up") }, onClick = { vm.move(f, -1); m = false })
                                DropdownMenuItem(text = { Text("Move down") }, onClick = { vm.move(f, 1); m = false })
                                DropdownMenuItem(text = { Text("Rename") }, onClick = { m = false; onEdit(f) })
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { m = false; del = f })
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onNew("PROJECT") }) { Text("+ Project") }
                OutlinedButton(onClick = { onNew("LIFE") }) { Text("+ Life folder") }
            }
        }
    }
    del?.let { f ->
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("Delete \u201C" + f.name + "\u201D?") },
            text = { Text("Its notes are kept and move to the Inbox.") },
            confirmButton = { TextButton(onClick = { vm.deleteFolder(f); del = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FolderDialog(d: FolderDlg, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(d.folder?.name ?: "") }
    var emoji by remember { mutableStateOf(d.folder?.emoji ?: if (d.kind == "LIFE") "🌿" else "📁") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (d.folder != null) "Rename" else if (d.kind == "LIFE") "New life folder" else "New project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(8) }, label = { Text("Emoji") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim(), emoji.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// =====================================================================
//  Editor (autosaves, quick mode, photos, checklist, folder assign)
// =====================================================================
private fun toggleList(n: Note): Note =
    if (!n.isList) {
        val items = n.body.split('\n').filter { it.isNotBlank() }.map { CItem(false, it) }
        n.copy(isList = true, body = items.ifEmpty { listOf(CItem(false, "")) }.toBody())
    } else {
        n.copy(isList = false, body = n.body.toItems().joinToString("\n") { (if (it.done) "✓ " else "") + it.text })
    }

@Composable
fun Editor(vm: VM, req: EditorReq, existing: Note?, folders: List<Folder>, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val init = remember { existing ?: Note(folderId = req.folderId, isList = req.list, body = if (req.list) "[ ] " else "") }
    var d by remember { mutableStateOf(init) }
    var saved by remember { mutableStateOf(init) }
    var id by remember { mutableLongStateOf(init.id) }
    val titleFr = remember { FocusRequester() }
    val bodyFr = remember { FocusRequester() }
    var fm by remember { mutableStateOf(false) }
    var mm by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    // Autosave 450ms after the last change.
    LaunchedEffect(d) {
        if (d == saved || d.isBlankNote()) return@LaunchedEffect
        delay(450)
        val snap = d
        id = withContext(NonCancellable) { vm.save(snap.copy(id = id)) }
        saved = snap
    }
    LaunchedEffect(Unit) {
        if (existing == null && !req.list) { if (req.quick) bodyFr.requestFocus() else titleFr.requestFocus() }
    }
    fun close() {
        scope.launch {
            if (d.isBlankNote()) { if (id != 0L) vm.delete(d.copy(id = id)) }
            else if (d != saved) vm.save(d.copy(id = id))
            onClose()
        }
    }
    BackHandler { close() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val added = vm.importImages(uris)
            d = d.copy(images = (d.imageList + added).joinToString("\n"))
        }
    }

    val bg = if (d.colorIdx == 0) cs.background else NoteTints[d.colorIdx].copy(alpha = .10f).compositeOver(cs.background)
    val folderLabel = (folders.firstOrNull { it.id == d.folderId }?.let { it.emoji + " " + it.name } ?: "📥 Inbox") + " ▾"

    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { close() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            Box {
                Pill(folderLabel, false) { fm = true }
                DropdownMenu(expanded = fm, onDismissRequest = { fm = false }) {
                    DropdownMenuItem(text = { Text("📥 Inbox") }, onClick = { d = d.copy(folderId = null); fm = false })
                    folders.forEach { f ->
                        DropdownMenuItem(text = { Text(f.emoji + " " + f.name) }, onClick = { d = d.copy(folderId = f.id); fm = false })
                    }
                }
            }
            IconButton(onClick = { d = d.copy(pinned = !d.pinned) }) {
                Icon(if (d.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin, "Pin", tint = if (d.pinned) cs.primary else cs.onBackground)
            }
            Box {
                IconButton(onClick = { mm = true }) { Icon(Icons.Filled.MoreVert, "More") }
                DropdownMenu(expanded = mm, onDismissRequest = { mm = false }) {
                    DropdownMenuItem(
                        text = { Text("Delete note") }, leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = { mm = false; confirm = true }
                    )
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val imgs = d.imageList
            if (imgs.isNotEmpty()) {
                val h = if (d.photoMode == 2) 120.dp else if (imgs.size == 1) 260.dp else 230.dp
                Collage(imgs, d.photoMode, 12, Modifier.fillMaxWidth().height(h))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Auto", "Grid", "Strip", "Hero").forEachIndexed { i, l -> Pill(l, d.photoMode == i) { d = d.copy(photoMode = i) } }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    imgs.forEach { p ->
                        Box(Modifier.size(64.dp)) {
                            AsyncImage(
                                model = File(p), contentDescription = null, contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                            )
                            Box(
                                Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = .6f))
                                    .clickable { d = d.copy(images = imgs.filter { it != p }.joinToString("\n")) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.Close, "Remove photo", tint = Color.White, modifier = Modifier.size(14.dp)) }
                        }
                    }
                }
            }
            if (!req.quick) {
                Field(
                    d.shortTitle, { d = d.copy(shortTitle = it) }, "Short title · tag",
                    TextStyle(color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                    Modifier.fillMaxWidth(), singleLine = true
                )
                Field(
                    d.title, { d = d.copy(title = it) }, "Title",
                    TextStyle(color = cs.onBackground, fontSize = 28.sp, fontFamily = Serif, fontWeight = FontWeight.Medium, lineHeight = 34.sp),
                    Modifier.fillMaxWidth().focusRequester(titleFr)
                )
            }
            if (d.isList) {
                Checklist(d.body) { d = d.copy(body = it) }
            } else {
                Field(
                    d.body, { d = d.copy(body = it) }, "Write…",
                    TextStyle(color = cs.onBackground, fontSize = 17.sp, lineHeight = 26.sp),
                    Modifier.fillMaxWidth().heightIn(min = 320.dp).focusRequester(bodyFr)
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Filled.AddPhotoAlternate, "Add photos")
            }
            IconButton(onClick = { d = d.copy(colorIdx = (d.colorIdx + 1) % NoteTints.size) }) {
                Icon(Icons.Filled.Palette, "Color", tint = if (d.colorIdx == 0) cs.onBackground else NoteTints[d.colorIdx])
            }
            IconButton(onClick = { d = toggleList(d) }) {
                Icon(Icons.Filled.CheckBox, "Checklist", tint = if (d.isList) cs.primary else cs.onBackground)
            }
            Spacer(Modifier.weight(1f))
            Text("Edited " + fmt(d.updated), fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete this note?") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    scope.launch { if (id != 0L) vm.delete(d.copy(id = id)); onClose() }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun Checklist(body: String, onBody: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val items = body.toItems()
    var focus by remember { mutableIntStateOf(-1) }
    Column {
        items.forEachIndexed { i, item ->
            key(i) {
                val fr = remember { FocusRequester() }
                LaunchedEffect(focus) { if (focus == i) { fr.requestFocus(); focus = -1 } }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = item.done,
                        onCheckedChange = { c -> onBody(items.toMutableList().also { it[i] = item.copy(done = c) }.toBody()) }
                    )
                    BasicTextField(
                        value = item.text,
                        onValueChange = { t -> onBody(items.toMutableList().also { it[i] = item.copy(text = t.replace("\n", "")) }.toBody()) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = if (item.done) cs.onSurfaceVariant else cs.onBackground, fontSize = 17.sp,
                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        cursorBrush = SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = {
                            onBody((items.take(i + 1) + CItem(false, "") + items.drop(i + 1)).toBody())
                            focus = i + 1
                        }),
                        modifier = Modifier.weight(1f).focusRequester(fr)
                    )
                    IconButton(onClick = {
                        val rest = items.filterIndexed { k, _ -> k != i }
                        onBody((if (rest.isEmpty()) listOf(CItem(false, "")) else rest).toBody())
                    }) { Icon(Icons.Filled.Close, "Remove item", tint = cs.onSurfaceVariant) }
                }
            }
        }
        TextButton(onClick = { onBody((items + CItem(false, "")).toBody()); focus = items.size }) { Text("+ Add item") }
    }
}
