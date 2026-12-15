@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.nizance

import android.app.Activity
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Velocity
import java.io.File
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// =====================================================================
//  App shell: 3 swipeable pages (Menu · State Desk · Style),
//  transparent bottom bar, floating + button, editor overlay
// =====================================================================
@Composable
fun App(vm: VM) {
    val cs = MaterialTheme.colorScheme
    val folders by vm.folders.collectAsState()
    val notes by vm.notes.collectAsState()
    val scope = rememberCoroutineScope()
    var editor by remember { mutableStateOf<EditorReq?>(null) }
    var more by remember { mutableStateOf(false) }
    var dlg by remember { mutableStateOf<FolderDlg?>(null) }
    var plus by remember { mutableStateOf(false) }
    val pager = rememberPagerState(pageCount = { 3 })
    val page = pager.currentPage
    val deskFolder = folders.firstOrNull { it.id == vm.deskFolder } ?: folders.firstOrNull()
    val glow = Presets[vm.themeIdx.coerceIn(0, Presets.lastIndex)].glow
    val ctx = LocalContext.current
    var confirmDel by remember { mutableStateOf(false) }
    var moveSel by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<Pair<Set<Long>, Set<Long>>?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val pe = pendingExport
        if (uri != null && pe != null) {
            vm.exportTo(uri, pe.first, pe.second) { msg ->
                Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                vm.clearSel()
            }
        }
        pendingExport = null
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFrom(uri) { msg -> Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show() }
    }
    fun startExport(f: Set<Long>, n: Set<Long>) {
        pendingExport = f to n
        exportLauncher.launch("Nizance-export.zip")
    }
    val sel = SelCtl(vm.selNotes.toList(), vm.selFolders.toList(), { vm.toggleNoteSel(it) }, { vm.toggleFolderSel(it) })

    // Whole app is fullscreen: status bar hidden everywhere (swipe from the top edge to peek).
    val view = LocalView.current
    LaunchedEffect(page, editor == null, more) {
        val w = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val c = WindowCompat.getInsetsController(w, view)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.statusBars())
    }

    val deskSubF = folders.firstOrNull { it.id == vm.deskSub && it.parentId == deskFolder?.id }
    val target = if (page == 1) (deskSubF?.id ?: deskFolder?.id) else null

    fun openNote(n: Note) {
        val f = folders.firstOrNull { it.id == n.folderId }
        if (f != null) {
            val topic = f.parentId ?: f.id
            val sub = if (f.parentId != null) f.id else -1L
            if (topic != vm.deskFolder || sub != vm.deskSub) vm.setDesk(folder = topic, sub = sub, tag = null)
        }
        editor = EditorReq(n.id, n.folderId, false, n.isList)
    }
    fun newNote(list: Boolean) { editor = EditorReq(0L, target, false, list) }
    fun quickNote() { editor = EditorReq(0L, target, true, false) }
    fun openLast() { notes.firstOrNull { it.id == vm.lastNoteId }?.let { openNote(it) } }
    fun go(i: Int) { scope.launch { pager.animateScrollToPage(i) } }

    BackHandler(enabled = editor == null && page != 0) { go(0) }
    BackHandler(enabled = editor == null && vm.selecting) { vm.clearSel() }
    BackHandler(enabled = editor == null && page == 1 && vm.pro && !vm.selecting) { vm.pro = false }

    CompositionLocalProvider(LocalSel provides sel) {
    Surface(Modifier.fillMaxSize(), color = cs.background, contentColor = cs.onBackground) {
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(glow.copy(alpha = .10f), Color.Transparent),
                        center = Offset(size.width * .9f, 0f), radius = size.width * 1.1f
                    )
                )
            }
        ) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { p ->
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val o = abs((pager.currentPage - p) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        scaleX = 1f - o * .04f
                        scaleY = 1f - o * .04f
                    }
                ) {
                    when (p) {
                        0 -> MenuPane(
                            vm, folders, notes, notes.any { it.id == vm.lastNoteId },
                            onLast = { openLast() }, onMore = { more = true }, onSettings = { go(2) },
                            onNote = { openNote(it) }, onDesk = { f -> vm.setDesk(folder = f.parentId ?: f.id, sub = if (f.parentId != null) f.id else -1L, tag = null); go(1) }
                        )
                        1 -> DeskPane(vm, folders, notes, deskFolder) { openNote(it) }
                        else -> SettingsPane(
                            vm, folders, notes,
                            onImport = { importLauncher.launch(arrayOf("*/*")) },
                            onExportAll = { startExport(folders.map { it.id }.toSet(), notes.map { it.id }.toSet()) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = vm.selecting, modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(140)) + slideInVertically(tween(180)) { -it / 2 },
                exit = fadeOut(tween(120))
            ) {
                SelectionBar(
                    count = vm.selNotes.size + vm.selFolders.size, canMove = vm.selNotes.isNotEmpty(),
                    onClose = { vm.clearSel() }, onAll = { vm.selectAllInContext() }, onMove = { moveSel = true },
                    onExport = { startExport(vm.selFolders.toSet(), vm.selNotes.toSet()) }, onDelete = { confirmDel = true }
                )
            }

            // transparent bottom bar (soft fade so labels stay readable over scrolling content)
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, cs.background.copy(alpha = .9f))))
                    .padding(top = 26.dp)
            ) { BottomBar(page) { go(it) } }

            // floating + : tap = menu · double-tap = quick note · swipe left = last note
            if (!vm.selecting) Fab(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 74.dp),
                onTap = { plus = true },
                onSwipeUp = { plus = false; if (page == 1 && vm.pro) vm.addTask(deskFolder?.id ?: 0L, "PRIOR") else quickNote() },
                onSwipeLeft = { plus = false; openLast() }
            ) {
                DropdownMenu(expanded = plus, onDismissRequest = { plus = false }) {
                    if (page == 1 && vm.pro) {
                        DropdownMenuItem(
                            text = { Text("New Prior") }, leadingIcon = { Icon(Icons.Filled.CheckBox, null) },
                            onClick = { plus = false; vm.addTask(deskFolder?.id ?: 0L, "PRIOR") }
                        )
                        DropdownMenuItem(
                            text = { Text("New Pro-ier") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { plus = false; vm.addTask(deskFolder?.id ?: 0L, "PROIER") }
                        )
                    } else {
                    DropdownMenuItem(
                        text = { Text("New note") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { plus = false; newNote(false) }
                    )
                    DropdownMenuItem(
                        text = { Text("New checklist") }, leadingIcon = { Icon(Icons.Filled.CheckBox, null) },
                        onClick = { plus = false; newNote(true) }
                    )
                    if (page == 1 && deskFolder != null && deskSubF == null) {
                        DropdownMenuItem(
                            text = { Text("New folder") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { plus = false; dlg = FolderDlg(null, deskFolder.id) }
                        )
                    }
                    }
                }
            }

            Crossfade(targetState = editor, animationSpec = tween(180), label = "editor") { req ->
                if (req != null) {
                    Editor(vm, req, notes.firstOrNull { it.id == req.id }, folders) { editor = null }
                }
            }
        }
    }
    }

    if (more) {
        MoreSheet(
            folders, notes, vm, onDismiss = { more = false },
            onNew = { p -> dlg = FolderDlg(null, p) }, onEdit = { f -> dlg = FolderDlg(f, f.parentId) },
            onExport = { f, n -> more = false; startExport(f, n) },
            onImport = { more = false; importLauncher.launch(arrayOf("*/*")) }
        )
    }
    dlg?.let { d ->
        FolderDialog(d, { dlg = null }) { name ->
            val f = d.folder
            if (f == null) vm.addFolder(name, d.parent) else vm.updateFolder(f.copy(name = name))
            dlg = null
        }
    }
    if (confirmDel) {
        AlertDialog(
            onDismissRequest = { confirmDel = false },
            title = { Text("Delete " + (vm.selNotes.size + vm.selFolders.size) + " selected?") },
            text = {
                Text(
                    if (vm.selFolders.isNotEmpty()) "Selected folders are removed. Notes inside them that you didn't select move to the Inbox."
                    else "This can't be undone."
                )
            },
            confirmButton = { TextButton(onClick = { confirmDel = false; vm.deleteSelected() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDel = false }) { Text("Cancel") } }
        )
    }
    if (moveSel) {
        MoveDialog(folders, { id -> vm.moveNotes(vm.selNotes.toList(), id); vm.clearSel(); moveSel = false }, { moveSel = false })
    }
}

@Composable
fun SelectionBar(
    count: Int, canMove: Boolean, onClose: () -> Unit, onAll: () -> Unit,
    onMove: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(cs.background).topInset().height(60.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Cancel") }
        Text("$count selected", fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        IconButton(onClick = onAll) { Icon(Icons.Filled.SelectAll, "Select all") }
        if (canMove) IconButton(onClick = onMove) { Icon(Icons.Filled.Folder, "Move to…") }
        IconButton(onClick = onExport) { Icon(Icons.Filled.Share, "Export") }
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete") }
    }
}

// ---------------------------------------------------------------------
@Composable
fun BottomBar(sel: Int, onSel: (Int) -> Unit) {
    val items = listOf(Icons.Filled.Home to "Menu", Icons.Filled.CenterFocusStrong to "State Desk", Icons.Filled.Settings to "Settings")
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().height(62.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        items.forEachIndexed { i, it ->
            val on = i == sel
            val cs = MaterialTheme.colorScheme
            val c by animateColorAsState(if (on) cs.onBackground else cs.onSurfaceVariant, tween(220), label = "bc")
            val sc by animateFloatAsState(if (on) 1.14f else 1f, spring(dampingRatio = .5f, stiffness = 400f), label = "bs")
            Column(
                Modifier.widthIn(min = 72.dp).bounceClick { onSel(i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(it.first, it.second, tint = c, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = sc; scaleY = sc })
                Text(it.second, fontSize = 11.sp, color = c, maxLines = 1)
            }
        }
    }
}

@Composable
fun Fab(modifier: Modifier, onTap: () -> Unit, onSwipeUp: () -> Unit, onSwipeLeft: () -> Unit, menu: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val offX = remember { Animatable(0f) }
    val offY = remember { Animatable(0f) }
    val tap by rememberUpdatedState(onTap)
    val up by rememberUpdatedState(onSwipeUp)
    val left by rememberUpdatedState(onSwipeLeft)
    val thresh = with(LocalDensity.current) { 40.dp.toPx() }
    Box(modifier) {
        Box(
            Modifier.offset { IntOffset(offX.value.roundToInt(), offY.value.roundToInt()) }.size(54.dp)
                .shadow(8.dp, CircleShape).clip(CircleShape).background(cs.primary)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        var dx = 0f
                        var dy = 0f
                        do {
                            val ev = awaitPointerEvent()
                            val pc = ev.changes[0].positionChange()
                            dx += pc.x
                            dy += pc.y
                            val vertical = abs(dy) > abs(dx)
                            val tx = if (!vertical && dx < 0f) maxOf(dx, -110f) else 0f
                            val ty = if (vertical && dy < 0f) maxOf(dy, -110f) else 0f
                            scope.launch { offX.snapTo(tx); offY.snapTo(ty) }
                        } while (ev.changes.any { it.pressed })
                        scope.launch {
                            launch { offX.animateTo(0f, spring(dampingRatio = .55f, stiffness = 450f)) }
                            offY.animateTo(0f, spring(dampingRatio = .55f, stiffness = 450f))
                        }
                        if (abs(dy) > abs(dx) && dy < -thresh) up()
                        else if (abs(dx) >= abs(dy) && dx < -thresh) left()
                        else if (abs(dx) < thresh / 2 && abs(dy) < thresh / 2) tap()
                    }
                },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Add, "New note (swipe up = quick note, swipe left = last note)", tint = cs.onPrimary, modifier = Modifier.size(28.dp)) }
        menu()
    }
}

// =====================================================================
//  Menu page
// =====================================================================
@Composable
fun MenuPane(
    vm: VM, folders: List<Folder>, notes: List<Note>, canLast: Boolean,
    onLast: () -> Unit, onMore: () -> Unit, onSettings: () -> Unit, onNote: (Note) -> Unit, onDesk: (Folder) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var view by rememberSaveable { mutableIntStateOf(0) }   // 0 topics · 1 inbox · 2 all
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var topMenu by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }
    LaunchedEffect(searching) { if (searching) fr.requestFocus() }
    BackHandler(enabled = searching) { searching = false; query = "" }
    val q = query.trim()
    val topics = folders.filter { it.parentId == null }

    Column(Modifier.fillMaxSize().topInset()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(10.dp))
            if (searching) {
                Field(
                    query, { query = it }, "Search notes…", TextStyle(color = cs.onBackground, fontSize = 18.sp),
                    Modifier.weight(1f).focusRequester(fr), singleLine = true
                )
            } else {
                Text(
                    "Nizance", Modifier.weight(1f), fontFamily = titleFont(), fontSize = 26.sp, fontWeight = FontWeight.Medium,
                    color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onLast, enabled = canLast) {
                Icon(Icons.Filled.History, "Back to last note", tint = if (canLast) cs.onBackground else cs.onSurfaceVariant.copy(alpha = .4f))
            }
            IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                Icon(if (searching) Icons.Filled.Close else Icons.Filled.Search, "Search")
            }
            Box {
                IconButton(onClick = { topMenu = true }) { Icon(Icons.Filled.MoreVert, "Menu") }
                DropdownMenu(expanded = topMenu, onDismissRequest = { topMenu = false }) {
                    DropdownMenuItem(text = { Text("Topics & folders") }, onClick = { topMenu = false; onMore() })
                    DropdownMenuItem(text = { Text("Settings") }, onClick = { topMenu = false; onSettings() })
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Inbox", view == 1) { view = if (view == 1) 0 else 1 }
            Pill("All", view == 2) { view = if (view == 2) 0 else 2 }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f)) {
            val results = if (q.isEmpty()) emptyList() else notes.filter {
                it.title.contains(q, true) || it.body.contains(q, true) || it.shortTitle.contains(q, true) || (it.sections ?: "").contains(q, true)
            }
            when {
                searching && q.isNotEmpty() ->
                    if (results.isEmpty()) Empty("Nothing found.") else NoteGrid(results, "MOSAIC", onNote)
                view == 1 -> NoteGrid(notes.filter { it.folderId == null }, "MOSAIC", onNote)
                view == 2 -> NoteGrid(notes, "MOSAIC", onNote)
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 150.dp)) {
                    if (topics.isEmpty()) {
                        item { Box(Modifier.fillMaxWidth().padding(32.dp)) { Text("No topics yet. Open ⋮ and add one.", color = cs.onSurfaceVariant) } }
                    }
                    items(topics, key = { it.id }) { f ->
                        val list = notes.filter { it.folderId == f.id }
                        val kids = folders.filter { it.parentId == f.id }
                        val total = list.size + kids.sumOf { k -> notes.count { it.folderId == k.id } }
                        val open = vm.openSections.contains(f.id)
                        val rot by animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = .8f, stiffness = 500f), label = "rot")
                        Column {
                            Row(
                                Modifier.fillMaxWidth()
                                    .combinedClickable(onClick = { vm.toggleSection(f.id) }, onLongClick = { onDesk(f) })
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(f.name.uppercase(), fontSize = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = .6.sp, color = cs.onBackground)
                                if (total > 0) Text("  (" + total + ")", fontSize = 16.sp, color = cs.onSurfaceVariant)
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Filled.KeyboardArrowDown, null, tint = cs.onSurfaceVariant, modifier = Modifier.rotate(rot))
                            }
                            AnimatedVisibility(
                                visible = open,
                                enter = expandVertically(tween(240)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(200)) + fadeOut(tween(120))
                            ) {
                                Column {
                                    FolderGrid(kids, notes, onDesk)
                                    NoteFlow(list, f.grid, onNote)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
//  State Desk: fullscreen focus on one topic. Remembers where you were.
// =====================================================================
@Composable
fun DeskPane(vm: VM, folders: List<Folder>, notes: List<Note>, f: Folder?, onNote: (Note) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var pick by remember { mutableStateOf(false) }
    var opt by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val topics = folders.filter { it.parentId == null }
    val listState = rememberLazyListState()
    // "Hold bar": only a pull that STARTS while the list is already at the top toggles it.
    // Scrolling back up from deep in the list just stops at the top. Open = locked open; pull again to close.
    val nested = remember {
        object : NestedScrollConnection {
            var started = false
            var atTop = false
            var fired = false
            var pull = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!started) {
                    started = true
                    fired = false
                    pull = 0f
                    atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (atTop && !fired && available.y > 0f) {
                    pull += available.y
                    if (pull > 90f) { fired = true; expanded = !expanded }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                started = false
                return Velocity.Zero
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().topInset()) {
            AnimatedVisibility(
                visible = !vm.pro,
                enter = expandVertically(tween(260)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(260)) + fadeOut(tween(160))
            ) {
                Column {
                    Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp)) {
                        Box(Modifier.align(Alignment.Center)) {
                            Row(
                                Modifier.clip(RoundedCornerShape(22.dp)).bounceClick { pick = true }.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(f?.name ?: "Pick a topic", fontFamily = titleFont(), fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Icon(Icons.Filled.ArrowDropDown, null)
                            }
                            DropdownMenu(expanded = pick, onDismissRequest = { pick = false }) {
                                topics.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t.name) },
                                        leadingIcon = if (t.id == f?.id) ({ Icon(Icons.Filled.Check, null) }) else null,
                                        onClick = { vm.setDesk(folder = t.id, sub = -1L, tag = null); pick = false }
                                    )
                                }
                            }
                        }
                        Box(Modifier.align(Alignment.CenterEnd)) {
                            IconButton(onClick = { opt = true }) { Icon(Icons.Filled.FilterList, "Options") }
                            DropdownMenu(expanded = opt, onDismissRequest = { opt = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (vm.deskShow) "Hide notes" else "Show notes") },
                                    onClick = { vm.setDesk(show = !vm.deskShow); opt = false }
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(spring(dampingRatio = .9f, stiffness = 420f)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(240)) + fadeOut(tween(140))
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.Top) {
                            FlowRow(
                                Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                topics.forEach { t ->
                                    val on = t.id == f?.id
                                    Text(
                                        t.name, fontSize = 15.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (on) cs.onBackground else cs.onSurfaceVariant, maxLines = 1,
                                        modifier = Modifier.bounceClick { vm.setDesk(folder = t.id, sub = -1L, tag = null); expanded = false }
                                            .padding(vertical = 6.dp)
                                    )
                                }
                            }
                            Row(
                                Modifier.bounceClick { vm.setDesk(show = !vm.deskShow) }.padding(start = 14.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.FilterList, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (vm.deskShow) "Hide notes" else "Show notes", fontSize = 13.sp, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Crossfade(targetState = vm.pro, modifier = Modifier.weight(1f), animationSpec = tween(220), label = "pro") { pro ->
                if (pro) ProPane(vm, f?.id ?: 0L, Modifier.fillMaxSize())
                else DeskBody(vm, folders, notes, f, onNote, listState, nested)
            }
        }
        // swipe up at the very bottom enters Pro-ier mode; a swipe there again leaves it
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(110.dp).pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onVerticalDrag = { c, d -> dy += d; c.consume() },
                    onDragEnd = {
                        if (dy < -100f && !vm.pro) vm.pro = true
                        else if (kotlin.math.abs(dy) > 100f && vm.pro) vm.pro = false
                    },
                    onDragCancel = {}
                )
            }
        )
    }
}

@Composable
private fun DeskBody(
    vm: VM, folders: List<Folder>, notes: List<Note>, f: Folder?, onNote: (Note) -> Unit,
    listState: LazyListState, nested: NestedScrollConnection
) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    if (f == null) {
        Empty("No topics yet.\nAdd one from Menu → ⋮.")
        return
    }
    val kids = folders.filter { it.parentId == f.id }
    val sub = kids.firstOrNull { it.id == vm.deskSub }
    val box = sub ?: f
    val ids = listOf(f.id) + kids.map { it.id }
    val showNotes = sub != null || vm.deskShow
    val mine = notes.filter { it.folderId == box.id }
    val tags = mine.map { it.shortTitle.trim() }.filter { it.isNotEmpty() }.distinct()
    val tag = vm.deskTag?.takeIf { tags.contains(it) }
    val shown = if (tag != null) mine.filter { it.shortTitle.trim() == tag } else mine
    val last = notes.firstOrNull { it.id == vm.lastNoteId && ids.contains(it.folderId ?: -1L) }
    Column(Modifier.fillMaxSize()) {
        if (last != null) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(look.radius)).background(cs.surface.copy(alpha = look.glass))
                    .bounceClick { onNote(last) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("↩ Continue", fontSize = 12.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Text(
                    last.title.ifBlank { last.body.trim().lineSequence().firstOrNull().orEmpty().ifBlank { "Untitled" } },
                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp
                )
            }
        }
        if (sub != null) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { Pill("‹  " + sub.name, false) { vm.setDesk(sub = -1L, tag = null) } }
        }
        if (showNotes && tags.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Pill("All", tag == null) { vm.setDesk(tag = null) } }
                items(tags) { t -> Pill(t, tag == t) { vm.setDesk(tag = t) } }
            }
        }
        val tiles = if (sub == null) kids else emptyList()
        Box(Modifier.weight(1f).nestedScroll(nested)) {
            if (tiles.isEmpty() && (!showNotes || shown.isEmpty())) {
                Empty(if (showNotes) "Nothing here yet.\nSwipe up on + to jot something down." else "No folders in this topic yet.\nPull down for Show notes.")
            } else {
                NoteGrid(
                    if (showNotes) shown else emptyList(), box.grid, onNote, state = listState,
                    tiles = tiles, tileCount = { k -> notes.count { it.folderId == k.id } },
                    onTile = { k -> vm.setDesk(sub = k.id, tag = null) }
                )
            }
        }
    }
}

@Composable
fun TagTile(name: String, count: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    Column(
        Modifier.fillMaxWidth().bounceClick(onClick = onClick).clip(shape).background(cs.surface.copy(alpha = look.glass))
            .border(1.dp, cs.outline.copy(alpha = .28f), shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(name, fontFamily = look.font, fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = cs.onSurface)
        Text("$count note" + (if (count == 1) "" else "s"), fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

// =====================================================================
//  Settings page: appearance · import/export · recently deleted · diagnostics
// =====================================================================
@Composable
fun SettingsPane(vm: VM, folders: List<Folder>, notes: List<Note>, onImport: () -> Unit, onExportAll: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    @Composable
    fun Label(t: String) = Text(
        t.uppercase(), fontSize = 12.sp, letterSpacing = 1.sp, color = cs.onSurfaceVariant,
        modifier = Modifier.padding(top = 26.dp, bottom = 10.dp)
    )
    Column(
        Modifier.fillMaxSize().topInset().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 160.dp)
    ) {
        Text("Settings", fontFamily = titleFont(), fontSize = 26.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 16.dp))

        Label("Theme")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Presets.forEachIndexed { i, p ->
                val on = vm.themeIdx == i
                Column(Modifier.bounceClick { vm.setLook(theme = i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(width = 72.dp, height = 92.dp).clip(RoundedCornerShape(18.dp)).background(p.bg)
                            .border(if (on) 2.dp else 1.dp, if (on) cs.onBackground else cs.outline.copy(alpha = .4f), RoundedCornerShape(18.dp))
                            .padding(10.dp)
                    ) {
                        Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp)).background(p.surface))
                        Box(Modifier.align(Alignment.BottomEnd).size(16.dp).clip(CircleShape).background(p.glow))
                    }
                    Text(p.name, fontSize = 12.sp, color = if (on) cs.onBackground else cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }

        Label("Accent")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Accents.forEachIndexed { i, a ->
                val on = vm.accentIdx == i
                val col = if (a.second == Color.Unspecified) cs.onBackground else a.second
                Box(
                    Modifier.size(38.dp).bounceClick { vm.setLook(accent = i) }.clip(CircleShape).background(col)
                        .then(if (on) Modifier.border(2.dp, cs.onBackground, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) { if (on) Icon(Icons.Filled.Check, null, tint = cs.background, modifier = Modifier.size(18.dp)) }
            }
        }

        Label("Titles")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Serif", vm.serifTitles) { vm.setLook(serif = true) }
            Pill("Sans", !vm.serifTitles) { vm.setLook(serif = false) }
        }

        Label("Corners")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Sharp", "Soft", "Round").forEachIndexed { i, l -> Pill(l, vm.corner == i) { vm.setLook(corner = i) } }
        }

        Label("Card glass")
        Slider(value = vm.glass, onValueChange = { vm.setLook(glass = it) }, valueRange = .35f..1f)

        Label("Data")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Import notes", false) { onImport() }
            Pill("Export all", false) { onExportAll() }
        }

        Label("Recently deleted · keeps the last 10")
        val bin by vm.bin.collectAsState()
        val chosen = remember { mutableStateListOf<Long>() }
        var confirmBin by remember { mutableIntStateOf(0) }
        if (bin.isEmpty()) {
            Text("Nothing here. Deleted notes wait here until 10 newer ones push them out.", fontSize = 13.sp, color = cs.onSurfaceVariant)
        } else {
            bin.forEach { n ->
                val on = chosen.contains(n.id)
                Row(
                    Modifier.fillMaxWidth().bounceClick { if (on) chosen.remove(n.id) else chosen.add(n.id) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (on) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank, null, tint = if (on) cs.primary else cs.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            n.title.ifBlank { (n.sectionList() + n.body).joinToString(" ").trim().take(60).ifBlank { "Untitled" } },
                            maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp
                        )
                        Text("Deleted " + fmt(n.deletedAt), fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Keep (restore)", false) { if (chosen.isNotEmpty()) { vm.restore(chosen.toList()); chosen.clear() } }
                Pill("Delete forever", false) { if (chosen.isNotEmpty()) confirmBin = 1 }
                Pill("Clear bin", false) { confirmBin = 2 }
            }
        }
        if (confirmBin != 0) {
            AlertDialog(
                onDismissRequest = { confirmBin = 0 },
                title = { Text(if (confirmBin == 1) "Delete " + chosen.size + " forever?" else "Clear the whole bin?") },
                text = { Text("This can't be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        if (confirmBin == 1) vm.purge(chosen.toList()) else vm.purge(bin.map { it.id })
                        chosen.clear()
                        confirmBin = 0
                    }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmBin = 0 }) { Text("Cancel") } }
            )
        }

        val ctx = LocalContext.current
        var crash by remember { mutableStateOf(runCatching { File(ctx.filesDir, "crash.txt").takeIf { it.exists() }?.readText() }.getOrNull()) }
        val clipboard = LocalClipboardManager.current
        val cr = crash
        if (cr != null) {
            Label("Last crash")
            Text(cr.take(1500), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = cs.onSurfaceVariant)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Copy", false) { clipboard.setText(AnnotatedString(cr)) }
                Pill("Clear", false) { File(ctx.filesDir, "crash.txt").delete(); crash = null }
            }
        }

        Text("Nizance 0.5", fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 30.dp))
    }
}
