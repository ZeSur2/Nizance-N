@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.nizance

import android.app.Activity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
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
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
    var settingsOpen by remember { mutableStateOf(false) }
    var newHabit by remember { mutableStateOf(false) }
    var editHabit by remember { mutableStateOf<Habit?>(null) }
    var pickHabit by remember { mutableStateOf<Habit?>(null) }
    var attachDay by remember { mutableStateOf<String?>(null) }
    var historyOpen by remember { mutableStateOf(false) }
    var calDay by remember { mutableStateOf(LocalDate.now()) }
    val pager = rememberPagerState(initialPage = vm.page.coerceIn(0, 3), pageCount = { 4 })
    val page = pager.currentPage
    LaunchedEffect(page) { vm.updatePage(page) }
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

    fun openNote(n: Note, hl: List<String> = emptyList()) {
        val ph = pickHabit
        if (ph != null) {   // choosing a note to attach to a habit
            vm.attachHabitNote(ph.id, n.id)
            pickHabit = null
            scope.launch { pager.animateScrollToPage(2) }
            return
        }
        val ad = attachDay
        if (ad != null) {   // multi-select picker for a calendar date
            vm.toggleNoteSel(n.id)
            return
        }
        val f = folders.firstOrNull { it.id == n.folderId }
        if (f != null) {
            val topic = f.parentId ?: f.id
            val sub = if (f.parentId != null) f.id else -1L
            if (topic != vm.deskFolder || sub != vm.deskSub) vm.setDesk(folder = topic, sub = sub, tag = null)
        }
        vm.markLast(n.id)
        editor = EditorReq(n.id, n.folderId, false, n.isList, hl, openSeq = System.nanoTime())
    }
    fun newNote(list: Boolean) { editor = EditorReq(0L, target, false, list, openSeq = System.nanoTime()) }
    fun quickNote() { editor = EditorReq(0L, target, true, false, openSeq = System.nanoTime()) }
    // last visited note; if none since a fresh start, the most recently created one
    fun openLast() {
        val n = notes.firstOrNull { it.id == vm.lastNoteId } ?: notes.maxByOrNull { it.created }
        if (n != null) openNote(n)
    }
    fun go(i: Int) { scope.launch { pager.animateScrollToPage(i) } }
    fun hitClick(h: Hit, q: String) {
        when (h.kind) {
            "NOTE" -> notes.firstOrNull { it.id == h.noteId }?.let { openNote(it, h.terms) }
            "TASK" -> { vm.switchTopic(h.topic); vm.updatePro(true); go(1) }
            "HABIT" -> go(2)
            else -> folders.firstOrNull { it.id == h.topic }?.let { f ->
                vm.setDesk(folder = f.parentId ?: f.id, sub = if (f.parentId != null) f.id else -1L, tag = null)
                go(1)
            }
        }
    }

    // if the app was closed while inside a note, come back to that note
    val startEditing = remember { vm.editingId }
    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(notes) {
        if (!restored && notes.isNotEmpty()) {
            restored = true
            val n = notes.firstOrNull { it.id == startEditing }
            if (startEditing > 0L && n != null) openNote(n)
        }
    }

    BackHandler(enabled = attachDay != null && editor == null) { attachDay = null; vm.clearSel(); go(3) }
    BackHandler(enabled = editor == null && page == 1 && !vm.pro && !vm.selecting && !settingsOpen && pickHabit == null && vm.deskSub != -1L) {
        vm.setDesk(sub = -1L, tag = null)
    }
    BackHandler(enabled = editor == null && page != 0) { go(0) }
    BackHandler(enabled = editor == null && vm.selecting) { vm.clearSel() }
    BackHandler(enabled = editor == null && page == 1 && vm.pro && !vm.selecting) { vm.updatePro(false) }
    BackHandler(enabled = settingsOpen && editor == null) { settingsOpen = false }
    BackHandler(enabled = pickHabit != null && editor == null) { pickHabit = null }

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
                            vm, folders, notes, notes.isNotEmpty(),
                            onLast = { openLast() }, onMore = { more = true }, onSettings = { settingsOpen = true },
                            onNote = { openNote(it) }, onHit = { h, q -> hitClick(h, q) }, onDesk = { f -> vm.setDesk(folder = f.parentId ?: f.id, sub = if (f.parentId != null) f.id else -1L, tag = null); go(1) }
                        )
                        1 -> DeskPane(vm, folders, notes, deskFolder) { openNote(it) }
                        2 -> HabitsPane(
                            vm, notes, onEdit = { editHabit = it }, onNote = { openNote(it) },
                            onAttach = { h -> pickHabit = h; go(0) }, onHistory = { historyOpen = true }
                        )
                        else -> CalendarPane(
                            vm, folders, notes, selectedDay = calDay, onSelectDay = { calDay = it },
                            onNote = { openNote(it) }, onOpenHabits = { go(2) },
                            onOpenTask = { topic -> vm.switchTopic(topic); vm.updatePro(true); go(1) },
                            onCreateForDay = { date ->
                                val iso = date.toString()
                                editor = EditorReq(0L, null, false, false, attachDay = iso, openSeq = System.nanoTime())
                            },
                            onAttachForDay = { date ->
                                attachDay = date.toString()
                                vm.clearSel()
                                go(0)
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = vm.selecting || attachDay != null, modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(140)) + slideInVertically(tween(180)) { -it / 2 },
                exit = fadeOut(tween(120))
            ) {
                val ad = attachDay
                if (ad != null) {
                    AttachDayBar(
                        date = ad,
                        count = vm.selNotes.size,
                        onCancel = { attachDay = null; vm.clearSel(); go(3) },
                        onDone = {
                            vm.attachDayNotes(ad, vm.selNotes.toList())
                            attachDay = null; vm.clearSel(); go(3)
                        }
                    )
                } else {
                    SelectionBar(
                        count = vm.selNotes.size + vm.selFolders.size, canMove = vm.selNotes.isNotEmpty(),
                        onClose = { vm.clearSel() }, onAll = { vm.selectAllInContext() }, onMove = { moveSel = true },
                        onExport = { startExport(vm.selFolders.toSet(), vm.selNotes.toSet()) }, onDelete = { confirmDel = true }
                    )
                }
            }

            // transparent bottom bar (soft fade so labels stay readable over scrolling content)
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, cs.background.copy(alpha = .9f))))
                    .padding(top = 26.dp)
            ) {
                BottomBar(
                    page, onSel = { go(it) },
                    onDeskSwipeUp = { if (vm.pro) vm.updatePro(false) else { vm.updatePro(true); if (page != 1) go(1) } }
                )
            }

            // floating + : tap = menu · double-tap = quick note · swipe left = last note
            if (!vm.selecting) Fab(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 74.dp),
                onTap = { plus = true },
                onSwipeUp = { plus = false; if (page == 1 && vm.pro) vm.addTask(deskFolder?.id ?: 0L, "PRIOR") else if (page == 2) { newHabit = true } else if (page == 3) { vm.addTask(deskFolder?.id ?: 0L, "PRIOR", calDay.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()) } else quickNote() },
                onSwipeLeft = { plus = false; openLast() }
            ) {
                DropdownMenu(expanded = plus, onDismissRequest = { plus = false }) {
                    if (page == 2) {
                        DropdownMenuItem(
                            text = { Text("New habit") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { plus = false; newHabit = true }
                        )
                    } else if (page == 3) {
                        val dayMs = calDay.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                        DropdownMenuItem(
                            text = { Text("New task (Prior)") }, leadingIcon = { Icon(Icons.Filled.CheckBox, null) },
                            onClick = { plus = false; vm.addTask(deskFolder?.id ?: 0L, "PRIOR", dayMs) }
                        )
                        DropdownMenuItem(
                            text = { Text("New task (Pro-ier)") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                            onClick = { plus = false; vm.addTask(deskFolder?.id ?: 0L, "PROIER", dayMs) }
                        )
                        DropdownMenuItem(
                            text = { Text("New note") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                            onClick = { plus = false; newNote(false) }
                        )
                        DropdownMenuItem(
                            text = { Text("New checklist") }, leadingIcon = { Icon(Icons.Filled.CheckBox, null) },
                            onClick = { plus = false; newNote(true) }
                        )
                    } else if (page == 1 && vm.pro) {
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

            AnimatedVisibility(
                visible = settingsOpen,
                enter = slideInHorizontally(tween(240)) { it } + fadeIn(tween(160)),
                exit = slideOutHorizontally(tween(200)) { it } + fadeOut(tween(120))
            ) {
                Column(Modifier.fillMaxSize().background(cs.background)) {
                    Row(
                        Modifier.fillMaxWidth().topInset().height(56.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { settingsOpen = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                        Text("Settings", fontFamily = titleFont(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                    SettingsPane(
                        vm, folders, notes,
                        onImport = { importLauncher.launch(arrayOf("*/*")) },
                        onExportAll = { startExport(folders.map { it.id }.toSet(), notes.map { it.id }.toSet()) }
                    )
                }
            }

            AnimatedVisibility(
                visible = historyOpen,
                enter = slideInHorizontally(tween(240)) { it } + fadeIn(tween(160)),
                exit = slideOutHorizontally(tween(200)) { it } + fadeOut(tween(120))
            ) { HabitHistory(vm) { historyOpen = false } }

            AnimatedVisibility(
                visible = pickHabit != null, modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(140)) + slideInVertically(tween(180)) { -it / 2 },
                exit = fadeOut(tween(120))
            ) {
                PickBar(
                    pickHabit?.name ?: "",
                    onDone = {
                        val ph = pickHabit
                        pickHabit = null
                        if (ph != null) editor = EditorReq(0L, null, false, false, emptyList(), ph.id)
                    },
                    onCancel = { pickHabit = null }
                )
            }

            androidx.compose.animation.AnimatedContent(
                targetState = editor,
                transitionSpec = {
                    val enter = androidx.compose.animation.fadeIn(tween(180)) + androidx.compose.animation.scaleIn(tween(180), initialScale = 0.93f)
                    val exit = androidx.compose.animation.fadeOut(tween(150)) + androidx.compose.animation.scaleOut(tween(150), targetScale = 0.93f)
                    enter togetherWith exit
                },
                contentKey = { it?.openSeq ?: 0L },
                label = "editor"
            ) { req ->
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
    if (newHabit || editHabit != null) {
        HabitDialog(editHabit, { newHabit = false; editHabit = null }) { h ->
            vm.saveHabit(h)
            newHabit = false
            editHabit = null
        }
    }
    // if the app crashed last time, show the error so it can be copied and sent
    var crashText by remember { mutableStateOf(runCatching { File(ctx.filesDir, "crash.txt").takeIf { it.exists() }?.readText() }.getOrNull()) }
    val crashClip = LocalClipboardManager.current
    val ct = crashText
    if (ct != null) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Nizance closed unexpectedly") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(ct.take(1800), fontSize = 10.sp, fontFamily = FontFamily.Monospace) } },
            confirmButton = { TextButton(onClick = { crashClip.setText(AnnotatedString(ct)) }) { Text("Copy error") } },
            dismissButton = { TextButton(onClick = { File(ctx.filesDir, "crash.txt").delete(); crashText = null }) { Text("Dismiss") } }
        )
    }
}


@Composable
fun AttachDayBar(date: String, count: Int, onCancel: () -> Unit, onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(cs.background).topInset().height(60.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, "Cancel") }
        Text(
            "Attach to $date · $count selected",
            fontSize = 16.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onDone) { Text("Done") }
    }
}

@Composable
fun PickBar(name: String, onDone: () -> Unit, onCancel: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(cs.background).topInset().height(60.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, "Cancel") }
        Text(
            "Pick a note for " + name, fontSize = 16.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onDone) { Text("Done") }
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
/** Tap = select; swipe up starting on the item = onSwipeUp (used by State Desk -> Pro-ier mode). */
@Composable
fun Modifier.tabGesture(onSwipeUp: (() -> Unit)?, onClick: () -> Unit): Modifier {
    val tap by rememberUpdatedState(onClick)
    val up by rememberUpdatedState(onSwipeUp)
    val th = with(LocalDensity.current) { 32.dp.toPx() }
    return this.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown()
            var dx = 0f
            var dy = 0f
            do {
                val ev = awaitPointerEvent()
                val pc = ev.changes[0].positionChange()
                dx += pc.x
                dy += pc.y
            } while (ev.changes.any { it.pressed })
            if (dy < -th && abs(dy) > abs(dx)) up?.invoke()
            else if (abs(dx) < th && abs(dy) < th) tap()
        }
    }
}

@Composable
fun BottomBar(sel: Int, onSel: (Int) -> Unit, onDeskSwipeUp: () -> Unit) {
    val items = listOf(
        Icons.Filled.Home to "Menu",
        Icons.Filled.CenterFocusStrong to "State Desk",
        Icons.Filled.CalendarToday to "Habits",
        Icons.Filled.CalendarMonth to "Calendar"
    )
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().height(62.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { i, it ->
            val on = i == sel
            val cs = MaterialTheme.colorScheme
            val c by animateColorAsState(if (on) cs.onBackground else cs.onSurfaceVariant, tween(220), label = "bc")
            val sc by animateFloatAsState(if (on) 1.14f else 1f, spring(dampingRatio = .5f, stiffness = 400f), label = "bs")
            Column(
                Modifier.weight(1f).tabGesture(if (i == 1) onDeskSwipeUp else null) { onSel(i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(it.first, it.second, tint = c, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = sc; scaleY = sc })
                Text(it.second, fontSize = 11.sp, color = c, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    onLast: () -> Unit, onMore: () -> Unit, onSettings: () -> Unit, onNote: (Note) -> Unit, onDesk: (Folder) -> Unit, onHit: (Hit, String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var view by remember { mutableIntStateOf(vm.menuView) }
    LaunchedEffect(view) { vm.updateMenuView(view) }   // 0 topics · 1 inbox · 2 all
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
            IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                Icon(if (searching) Icons.Filled.Close else Icons.Filled.Search, "Search")
            }
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings") }
            IconButton(onClick = onMore) { Icon(Icons.Filled.MoreVert, "Topics & folders") }
        }
        val lastN = notes.firstOrNull { it.id == vm.lastNoteId } ?: notes.maxByOrNull { it.created }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Pill("Inbox", view == 1) { view = if (view == 1) 0 else 1 }
            Pill("All", view == 2) { view = if (view == 2) 0 else 2 }
            if (lastN != null) {
                val lbl = lastN.title.ifBlank { (lastN.sectionList() + lastN.body).joinToString(" ").trim().ifBlank { "Untitled" } }
                Pill("↩ " + (if (lbl.length > 14) lbl.take(13) + "…" else lbl), false) { onLast() }
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f)) {
            val hits = if (q.isEmpty()) emptyList() else runSearch(q, notes, folders, vm.tasks.toList(), vm.habits.toList())
            val toks = searchTokens(q)
            when {
                searching && q.isNotEmpty() ->
                    if (hits.isEmpty()) Empty("Nothing found.") else LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(hits.size) { i -> HitRow(hits[i]) { onHit(hits[i], q) } }
                    }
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
                        val rot by animateFloatAsState(if (open) 180f else 0f, spring(dampingRatio = .82f, stiffness = 360f), label = "rot")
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
                                enter = expandVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(220, easing = FastOutSlowInEasing)),
                                exit = shrinkVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) + fadeOut(tween(150, easing = FastOutLinearInEasing))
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
    val scope = rememberCoroutineScope()
    var pick by remember { mutableStateOf(false) }
    var opt by remember { mutableStateOf(false) }
    val panel = remember { Animatable(if (vm.deskPanel) 1f else 0f) }
    var panelPx by remember { mutableFloatStateOf(1f) }
    val topics = folders.filter { it.parentId == null }
    val kids = if (f != null) folders.filter { it.parentId == f.id } else emptyList()
    val sub = kids.firstOrNull { it.id == vm.deskSub }
    val box: Folder? = sub ?: f
    val layouts = listOf("MOSAIC" to "Mosaic", "TILES" to "Tiles", "LIST" to "List", "COMPACT" to "Compact")
    val listState = rememberLazyListState()
    val slop = with(LocalDensity.current) { 8.dp.toPx() }
    // the stretchy panel stays open (even across topic changes / app restarts) until pulled closed
    fun setLocked(v: Boolean) {
        vm.updatePanel(v)
        scope.launch { panel.animateTo(if (v) 1f else 0f, spring(dampingRatio = .8f, stiffness = 380f)) }
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().topInset().pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (vm.pro) return@awaitEachGesture
                    val startTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                    val startLocked = vm.deskPanel
                    var dx = 0f
                    var dy = 0f
                    var engaged = false
                    var rejected = false
                    var lastV = if (startLocked) 1f else 0f
                    do {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (ev.changes.isEmpty()) break
                        val ch = ev.changes[0]
                        val pc = ch.positionChange()
                        dx += pc.x
                        dy += pc.y
                        if (!rejected && !engaged && abs(dy) > slop) {
                            if (abs(dy) > abs(dx) * 1.5f) {
                                if (!startLocked && dy > 0f && startTop) engaged = true
                                else if (startLocked && (startTop || dy < 0f)) engaged = true
                                else rejected = true
                            }
                        }
                        if (engaged) {
                            ch.consume()
                            val h = if (panelPx < 1f) 1f else panelPx
                            lastV = if (!startLocked) (dy * .8f / h).coerceIn(0f, 1.15f)
                            else if (dy < 0f) (1f + dy / h).coerceIn(0f, 1f)
                            else (1f + dy * .15f / h).coerceAtMost(1.10f)
                            val v = lastV
                            scope.launch { panel.snapTo(v) }
                        }
                    } while (ev.changes.any { it.pressed })
                    if (engaged) {
                        val keep: Boolean = if (!startLocked) lastV >= .75f
                        else if (dy < 0f) lastV > .65f
                        else true
                        setLocked(keep)
                    }
                }
            }
        ) {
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
                                Text(
                                    f?.name ?: "Pick a topic",
                                    fontFamily = FontFamily.SansSerif, fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Filled.ArrowDropDown, null)
                            }
                            DropdownMenu(expanded = pick, onDismissRequest = { pick = false }) {
                                topics.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t.name) },
                                        leadingIcon = if (t.id == f?.id) ({ Icon(Icons.Filled.Check, null) }) else null,
                                        onClick = { vm.switchTopic(t.id); pick = false }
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
                                if (box != null) {
                                    layouts.forEach { g ->
                                        DropdownMenuItem(
                                            text = { Text((if (box.grid == g.first) "✓ " else "") + "Layout: " + g.second) },
                                            onClick = { vm.updateFolder(box.copy(grid = g.first)); opt = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // the stretchy panel: compact topic names (no boxes) + Show/Hide notes + layouts
                    Box(
                        Modifier.fillMaxWidth().clipToBounds().layout { m, c ->
                            val p = m.measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                            val h = (p.height * panel.value.coerceIn(0f, 1.15f)).roundToInt()
                            layout(p.width, h) { p.place(0, 0) }
                        }.graphicsLayer { alpha = panel.value.coerceIn(0f, 1f) }
                    ) {
                        Row(
                            Modifier.fillMaxWidth().onSizeChanged { panelPx = it.height.toFloat() }
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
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
                                        modifier = Modifier.bounceClick { vm.switchTopic(t.id) }.padding(vertical = 6.dp)
                                    )
                                }
                            }
                            Column(Modifier.padding(start = 14.dp)) {
                                Row(
                                    Modifier.bounceClick { vm.setDesk(show = !vm.deskShow) }.padding(top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.FilterList, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (vm.deskShow) "Hide notes" else "Show notes", fontSize = 13.sp, color = cs.onSurfaceVariant)
                                }
                                // layout selectors live in the top-right FilterList menu
                            }
                        }
                    }
                }
            }
            Crossfade(targetState = vm.pro, modifier = Modifier.weight(1f), animationSpec = tween(220), label = "pro") { pro ->
                if (pro) ProPane(vm, f?.id ?: 0L, Modifier.fillMaxSize(), notes, onNote)
                else DeskBody(vm, folders, notes, f, onNote, listState)
            }
        }
    }
}

@Composable
private fun DeskBody(
    vm: VM, folders: List<Folder>, notes: List<Note>, f: Folder?, onNote: (Note) -> Unit,
    listState: LazyListState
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
        if (sub != null || (showNotes && tags.isNotEmpty())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (sub != null) {
                    Text(
                        "‹ " + sub.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = cs.onBackground, maxLines = 1,
                        modifier = Modifier.bounceClick { vm.setDesk(sub = -1L, tag = null) }.padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
                if (showNotes && tags.isNotEmpty()) {
                    LazyRow(
                        Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp)
                    ) {
                        item { TagText("All", tag == null) { vm.setDesk(tag = null) } }
                        items(tags) { t -> TagText(t, tag == t) { vm.setDesk(tag = t) } }
                    }
                }
            }
        }
        val tiles = if (sub == null) kids else emptyList()
        Box(Modifier.weight(1f)) {
            androidx.compose.animation.AnimatedContent(
                targetState = sub?.id ?: -1L,
                transitionSpec = {
                    val enter = androidx.compose.animation.fadeIn(tween(180)) + androidx.compose.animation.scaleIn(tween(180), initialScale = 0.94f)
                    val exit = androidx.compose.animation.fadeOut(tween(130)) + androidx.compose.animation.scaleOut(tween(130), targetScale = 1.03f)
                    enter togetherWith exit
                },
                label = "desk-sub"
            ) { _ ->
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 160.dp)
    ) {
        Spacer(Modifier.height(4.dp))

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

        Label("Folders")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 3, 4).forEach { c -> Pill(c.toString() + "×" + c, vm.folderCols == c) { vm.updateFolderLook(cols = c) } }
        }
        Text("Tile size", fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
        Slider(value = vm.tileScale, onValueChange = { vm.updateFolderLook(tile = it) }, valueRange = .6f..1.2f)
        Text("Folder icon size", fontSize = 13.sp, color = cs.onSurfaceVariant)
        Slider(value = vm.iconScale, onValueChange = { vm.updateFolderLook(icon = it) }, valueRange = .5f..1.6f)
        val tileW = ((LocalConfiguration.current.screenWidthDp - 72 - (vm.folderCols - 1) * 10) / vm.folderCols).coerceAtLeast(60)
        Box(Modifier.padding(top = 6.dp).width(tileW.dp)) { FolderTile(Folder(id = -1L, name = "Preview"), 3) { } }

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

        Text("Nizance 0.9.5", fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 30.dp))
    }
}
