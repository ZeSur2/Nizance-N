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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.input.VisualTransformation
import kotlin.math.abs
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class EditorReq(
    val id: Long, val folderId: Long?, val quick: Boolean, val list: Boolean,
    val hl: List<String> = emptyList(), val attachHabit: Long = 0L,
    val attachDay: String? = null, val openSeq: Long = 0L
)
data class TabSpec(val emoji: String?, val label: String)
data class FolderDlg(val folder: Folder?, val parent: Long?)

// =====================================================================
//  ⋮ sheet: projects & folders manager (kept out of sight until needed)
// =====================================================================
@Composable
fun MoreSheet(
    folders: List<Folder>, notes: List<Note>, vm: VM,
    onDismiss: () -> Unit, onNew: (Long?) -> Unit, onEdit: (Folder) -> Unit,
    onExport: (Set<Long>, Set<Long>) -> Unit, onImport: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var del by remember { mutableStateOf<Folder?>(null) }
    val rows = folders.filter { it.parentId == null }.flatMap { t -> listOf(t) + folders.filter { it.parentId == t.id } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding()) {
            Text("Topics & folders", fontFamily = titleFont(), fontSize = 22.sp)
            Text("Topics hold folders and notes. Folders keep a topic tidy.", fontSize = 13.sp, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(rows.size) { idx ->
                    val f = rows[idx]
                    val sub = f.parentId != null
                    var m by remember { mutableStateOf(false) }
                    val n = notes.count { it.folderId == f.id || (!sub && folders.any { k -> k.parentId == f.id && k.id == it.folderId }) }
                    Row(
                        Modifier.fillMaxWidth().padding(start = if (sub) 28.dp else 0.dp).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(f.name, fontSize = if (sub) 15.sp else 17.sp, maxLines = 1)
                            Text((if (sub) "Folder" else "Topic") + " · " + n + " notes", fontSize = 12.sp, color = cs.onSurfaceVariant)
                        }
                        Box {
                            IconButton(onClick = { m = true }) { Icon(Icons.Filled.MoreVert, null) }
                            DropdownMenu(expanded = m, onDismissRequest = { m = false }) {
                                DropdownMenuItem(text = { Text("Move up") }, onClick = { vm.move(f, -1); m = false })
                                DropdownMenuItem(text = { Text("Move down") }, onClick = { vm.move(f, 1); m = false })
                                DropdownMenuItem(text = { Text("Rename") }, onClick = { m = false; onEdit(f) })
                                DropdownMenuItem(text = { Text("Export") }, onClick = { m = false; onExport(setOf(f.id), emptySet()) })
                                if (!sub) DropdownMenuItem(text = { Text("Add folder inside") }, onClick = { m = false; onNew(f.id) })
                                listOf("MOSAIC" to "Mosaic", "TILES" to "Tiles", "LIST" to "List", "COMPACT" to "Compact").forEach { g ->
                                    DropdownMenuItem(
                                        text = { Text((if (f.grid == g.first) "✓ " else "") + "Layout: " + g.second) },
                                        onClick = { vm.updateFolder(f.copy(grid = g.first)); m = false }
                                    )
                                }
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { m = false; del = f })
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onNew(null) }) { Text("+ Topic") }
                OutlinedButton(onClick = onImport) { Text("Import") }
                OutlinedButton(onClick = { onExport(folders.map { it.id }.toSet(), notes.map { it.id }.toSet()) }) { Text("Export all") }
            }
        }
    }
    del?.let { f ->
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("Delete \u201C" + f.name + "\u201D?") },
            text = { Text(if (f.parentId == null) "Its folders are removed too. All notes are kept and move to the Inbox." else "Its notes are kept and move to the Inbox.") },
            confirmButton = { TextButton(onClick = { vm.deleteFolder(f); del = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FolderDialog(d: FolderDlg, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(d.folder?.name ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (d.folder != null) "Rename" else if (d.parent != null) "New folder" else "New topic") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Full-screen photo preview: swipe between photos, pinch or double-tap to zoom. */
@Composable
fun PhotoViewer(paths: List<String>, start: Int, onClose: () -> Unit) {
    val pager = rememberPagerState(initialPage = start.coerceIn(0, (paths.size - 1).coerceAtLeast(0)), pageCount = { paths.size })
    var zoomed by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed, beyondViewportPageCount = 0) { i ->
                val p = paths[i]
                if (isVideoPath(p)) {
                    VideoPage(p)
                } else {
                    var scale by remember { mutableStateOf(1f) }
                    var off by remember { mutableStateOf(Offset.Zero) }
                    AsyncImage(
                        model = File(p), contentDescription = null, contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(onDoubleTap = {
                                    if (scale > 1f) { scale = 1f; off = Offset.Zero } else scale = 2.5f
                                    zoomed = scale > 1f
                                })
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val ev = awaitPointerEvent()
                                        if (ev.changes.size >= 2 || scale > 1f) {
                                            val z = ev.calculateZoom()
                                            val pan = ev.calculatePan()
                                            scale = (scale * z).coerceIn(1f, 5f)
                                            off = if (scale > 1f) off + pan else Offset.Zero
                                            zoomed = scale > 1f
                                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                        }
                                    } while (ev.changes.any { it.pressed })
                                }
                            }
                            .graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y }
                    )
                }
            }
            Row(Modifier.fillMaxWidth().topInset().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", tint = Color.White) }
                Spacer(Modifier.weight(1f))
                Text("${pager.currentPage + 1} / ${paths.size}", color = Color.White, modifier = Modifier.padding(end = 12.dp))
            }
        }
    }
}

@Composable
private fun VideoPage(path: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val exo = remember(path) {
        androidx.media3.exoplayer.ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(File(path).toURI().toString()))
            prepare()
            playWhenReady = true
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
        }
    }
    androidx.compose.runtime.DisposableEffect(path) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            if (ev == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) exo.pause()
            else if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) exo.play()
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            exo.release()
        }
    }
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { c ->
            androidx.media3.ui.PlayerView(c).apply {
                player = exo
                useController = true
            }
        },
        update = { it.player = exo },
        modifier = Modifier.fillMaxSize()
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
    var pm by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Int?>(null) }
    var mv by remember { mutableStateOf(false) }
    val off = remember { Animatable(0f) }
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { dx ->
        dragTotal = (dragTotal + dx).coerceAtLeast(0f)
        scope.launch { off.snapTo(dragTotal) }
    }
    val secMode = d.secMode
    var dragI by remember { mutableIntStateOf(-1) }
    var dragOff by remember { mutableFloatStateOf(0f) }
    val stepPx = with(LocalDensity.current) { (48.dp + 10.dp).toPx() }
    val wpx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val biv = remember { BringIntoViewRequester() }
    var tfv by remember { mutableStateOf(TextFieldValue(init.body)) }
    var lay by remember { mutableStateOf<TextLayoutResult?>(null) }
    var bodyFocus by remember { mutableStateOf(false) }
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val clipboard = LocalClipboardManager.current
    val hlToks = req.hl
    var flash by remember { mutableIntStateOf(if (hlToks.isEmpty()) 0 else 20) }
    val hlTf = remember(hlToks, flash) { highlightTransform(hlToks, flash / 20f) }
    var scrolledToHit by remember { mutableStateOf(false) }
    var bodyRootY by remember { mutableFloatStateOf(0f) }
    val expanded = remember { mutableStateListOf<Long>() }
    var smartRange by remember { mutableStateOf<TextRange?>(null) }
    fun applySel(r: TextRange) {
        scope.launch {
            delay(35)
            tfv = tfv.copy(selection = r)
        }
    }
    var manage by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    var viewportH by remember { mutableIntStateOf(0) }
    val caret = remember { CaretCtl(scroll) }
    val idNow by rememberUpdatedState(id)
    LaunchedEffect(id) {
        if (id > 0L) {
            vm.setEditing(id)
            if (req.attachHabit != 0L) vm.attachHabitNote(req.attachHabit, id)   // note created from a habit
        }
    }
    DisposableEffect(Unit) { onDispose { vm.clearEditing(idNow) } }

    // Autosave 450ms after the last change.
    LaunchedEffect(d) {
        if (d == saved || d.isBlankNote()) return@LaunchedEffect
        delay(450)
        val snap = d
        try {
            val nid = withContext(NonCancellable) { vm.saveSafe(snap.copy(id = id)) }
            if (nid > 0L) id = nid
            if (req.attachDay != null && nid > 0L) vm.attachDayNotes(req.attachDay, listOf(nid))
            saved = snap
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }
    LaunchedEffect(Unit) {
        if (existing == null && !req.list) { delay(230); if (req.quick) bodyFr.requestFocus() else titleFr.requestFocus() }
    }
    // keep the text field in sync when the body changes from outside (sectionize / unsection)
    LaunchedEffect(d.body) { if (tfv.text != d.body) tfv = TextFieldValue(d.body, TextRange(d.body.length)) }
    // keep the caret above the keyboard. It follows the caret of whichever field you are typing in,
    // and only reacts to real caret/text changes (never to a stale caret when a field is first tapped).
    LaunchedEffect(tfv.selection, tfv.text, lay, caret.height) {
        try {
            val l = lay ?: return@LaunchedEffect
            if (!bodyFocus || !tfv.selection.collapsed) return@LaunchedEffect
            val end = tfv.selection.end
            if (end < 0 || end > l.layoutInput.text.length) return@LaunchedEffect
            delay(60)
            val r = l.getCursorRect(end)
            caret.follow(bodyRootY, r.top, r.bottom)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }
    // remember where you stopped writing (survives closing the app)
    LaunchedEffect(tfv.selection) {
        if (bodyFocus && id > 0L && tfv.selection.collapsed) {
            delay(500)
            vm.rememberCaret(id, tfv.selection.end)
        }
    }
    // arriving from search: hold the highlight, then fade it out over ~2 seconds
    LaunchedEffect(hlToks) {
        if (hlToks.isNotEmpty()) {
            delay(900)
            for (st in 19 downTo 0) { flash = st; delay(70) }
        }
    }
    // ...and glide to the first match
    LaunchedEffect(hlToks, lay) {
        val l = lay ?: return@LaunchedEffect
        if (hlToks.isEmpty() || scrolledToHit) return@LaunchedEffect
        scrolledToHit = true
        val low = d.body.lowercase()
        if (low.length != d.body.length) return@LaunchedEffect
        var best = -1
        for (t in hlToks) {
            val i = low.indexOf(t)
            if (i >= 0 && (best < 0 || i < best)) best = i
        }
        if (best < 0) return@LaunchedEffect
        delay(350)
        try {
            val r = l.getBoundingBox(best.coerceAtMost(l.layoutInput.text.length - 1).coerceAtLeast(0))
            scroll.animateScrollBy(bodyRootY + r.top - (caret.topRoot + 140f))
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }
    fun close() {
        scope.launch {
            if (d.isBlankNote()) { if (id != 0L) vm.delete(d.copy(id = id)) }
            else if (d != saved) vm.saveSafe(d.copy(id = id))
            onClose()
        }
    }
    fun slideClose() { scope.launch { off.animateTo(wpx, tween(220)); close() } }
    fun sectionize() {
        if (d.isList || d.body.isBlank()) return
        val now = System.currentTimeMillis()
        d = d.copy(sections = (d.secs() + Sec("", d.body.trim('\n'), now, now)).toSectionJson(), body = "")
    }
    BackHandler { slideClose() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val added = vm.importMedia(uris)
            d = d.copy(images = (d.imageList + added).joinToString("\n"))
        }
    }

    val bg = if (d.colorIdx == 0) cs.background else NoteTints[d.colorIdx].copy(alpha = .10f).compositeOver(cs.background)
    val folderLabel = (folders.firstOrNull { it.id == d.folderId }?.let { f -> if (f.parentId == null) f.name else (folders.firstOrNull { it.id == f.parentId }?.name ?: "") + " › " + f.name } ?: "Inbox") + " ▾"

    Column(
        Modifier.fillMaxSize()
            .offset { IntOffset(off.value.roundToInt(), 0) }
            .draggable(
                orientation = Orientation.Horizontal, state = dragState,
                onDragStopped = { v ->
                    val far = dragTotal > wpx * .15f || v > 700f
                    dragTotal = 0f
                    if (far) slideClose() else off.animateTo(0f, spring(dampingRatio = .7f, stiffness = 500f))
                }
            )
            .background(bg).topInset().navigationBarsPadding().imePadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { slideClose() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { d = d.copy(pinned = !d.pinned) }) {
                Icon(if (d.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin, "Pin", tint = if (d.pinned) cs.primary else cs.onBackground)
            }
            Box {
                IconButton(onClick = { mm = true }) { Icon(Icons.Filled.MoreVert, "More") }
                DropdownMenu(expanded = mm, onDismissRequest = { mm = false }) {
                    DropdownMenuItem(text = { Text("Move to…") }, onClick = { mm = false; mv = true })
                    DropdownMenuItem(
                        text = { Text("Delete note") }, leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = { mm = false; confirm = true }
                    )
                }
            }
        }

        Box(Modifier.weight(1f)) {
        CompositionLocalProvider(LocalCaret provides caret) {
        Column(
            Modifier.fillMaxSize()
                .onSizeChanged { viewportH = it.height; caret.height = it.height }
                .onGloballyPositioned { caret.topRoot = it.positionInRoot().y }
                .verticalScroll(scroll).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val imgs = d.imageList
            if (imgs.isNotEmpty()) {
                val h = if (d.photoMode == 2) 120.dp else if (imgs.size == 1) 260.dp else 230.dp
                Collage(imgs, d.photoMode, 12, Modifier.fillMaxWidth().height(h), useThumb = false, onPick = { viewer = it })
                if (manage) {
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
            }
            if (!req.quick) {
                Field(
                    d.shortTitle, { d = d.copy(shortTitle = it) }, "Short title · tag",
                    TextStyle(color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                    Modifier.fillMaxWidth(), singleLine = true
                )
                Field(
                    d.title, { d = d.copy(title = it) }, "Title",
                    TextStyle(color = cs.onBackground, fontSize = 28.sp, fontFamily = titleFont(), fontWeight = FontWeight.Medium, lineHeight = 34.sp),
                    Modifier.fillMaxWidth().focusRequester(titleFr), vt = hlTf
                )
            }
            if (d.isList) {
                Checklist(d.body) { d = d.copy(body = it) }
            } else {
                val secs = d.secs()
                val sn = secs.size
                val order = if (secMode == 2) secs.indices.sortedByDescending { secs[it].created } else secs.indices.toList()
                val tgt = if (dragI >= 0 && sn > 0) (dragI + (dragOff / stepPx).roundToInt()).coerceIn(0, sn - 1) else -1
                order.forEach { i ->
                    val sc = secs[i]
                    val shift = if (dragI < 0 || secMode != 1 || i == dragI) 0 else if (i > dragI && i <= tgt) -1 else if (i < dragI && i >= tgt) 1 else 0
                    key(sc.id) {
                        if (sc.plain && secMode != 1) {
                            PlainBlock(
                                sc, hlTf,
                                onText = { t -> d = d.copy(sections = secs.mapIndexed { k, x -> if (k == i) x.copy(text = t) else x }.toSectionJson()) },
                                onSection = { d = d.copy(sections = secs.mapIndexed { k, x -> if (k == i) x.copy(plain = false) else x }.toSectionJson()) }
                            )
                        } else {
                            SectionBox(
                                sc, i, secMode, shift, stepPx, dragI == i, dragOff,
                                expanded.contains(sc.id), expanded.isEmpty(), hlToks,
                                onName = { nm -> d = d.copy(sections = secs.mapIndexed { k, x -> if (k == i) x.copy(name = nm) else x }.toSectionJson()) },
                                onCopy = { clipboard.setText(AnnotatedString(sc.text)) },
                                // unsection / make-section flips this block in place, so it keeps its position
                                onUnsection = { d = d.copy(sections = secs.mapIndexed { k, x -> if (k == i) x.copy(plain = !x.plain) else x }.toSectionJson()) },
                                onDelete = { d = d.copy(sections = secs.filterIndexed { k, _ -> k != i }.toSectionJson()) },
                                onMode = { m -> d = d.copy(secMode = m) },
                                onToggle = { if (!expanded.remove(sc.id)) expanded.add(sc.id) },
                                onText = { t -> d = d.copy(sections = secs.mapIndexed { k, x -> if (k == i) x.copy(text = t) else x }.toSectionJson()) },
                                onDragStart = { dragI = i; dragOff = 0f },
                                onDrag = { dy -> dragOff += dy },
                                onDragEnd = {
                                    val to = tgt
                                    if (to >= 0 && to != i) {
                                        val m = secs.toMutableList()
                                        val moved = m.removeAt(i)
                                        m.add(to, moved)
                                        d = d.copy(sections = m.toSectionJson())
                                    }
                                    dragI = -1
                                    dragOff = 0f
                                }
                            )
                        }
                    }
                }
                val st = TextStyle(color = cs.onBackground, fontSize = 17.sp, lineHeight = 26.sp)
                BasicTextField(
                    value = tfv,
                    onValueChange = { tfv = it; if (it.text != d.body) d = d.copy(body = it.text) },
                    textStyle = st, cursorBrush = SolidColor(cs.primary),
                    onTextLayout = { lay = it },
                    visualTransformation = hlTf,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp)
                        .pointerInput(Unit) {
                            // double tap = link or sentence, triple tap = paragraph,
                            // tap one word inside a smart selection = just that word
                            var lastT = 0L
                            var lastX = 0f
                            var lastY = 0f
                            var count = 0
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null) {
                                    val now = System.currentTimeMillis()
                                    val p = up.position
                                    val close = now - lastT < 320 && abs(p.x - lastX) < 70f && abs(p.y - lastY) < 70f
                                    count = if (close) count + 1 else 1
                                    lastT = now
                                    lastX = p.x
                                    lastY = p.y
                                    val l = lay
                                    if (l != null) {
                                        val t = tfv.text
                                        val o = l.getOffsetForPosition(p).coerceIn(0, t.length)
                                        if (count == 2) {
                                            val r = urlRange(t, o) ?: sentenceRange(t, o)
                                            if (r.length > 0) { smartRange = r; applySel(r) }
                                        } else if (count >= 3) {
                                            smartRange = null
                                            applySel(paragraphRange(t, o))
                                        } else {
                                            val sr = smartRange
                                            if (sr != null && o >= sr.min && o <= sr.max) {
                                                val w = wordRange(t, o)
                                                smartRange = null
                                                if (w != null) applySel(w)
                                            } else {
                                                smartRange = null
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .focusRequester(bodyFr).onGloballyPositioned { bodyRootY = it.positionInRoot().y }
                        .onFocusChanged { bodyFocus = it.isFocused },
                    decorationBox = { inner ->
                        Box {
                            if (tfv.text.isEmpty()) Text(
                                if (secs.isEmpty()) "Write…" else "Continue…",
                                style = st.copy(color = cs.onSurfaceVariant.copy(alpha = .6f))
                            )
                            inner()
                        }
                    }
                )
            }
        }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = scroll.canScrollForward && !imeOpen,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp),
            enter = fadeIn(tween(160)), exit = fadeOut(tween(120))
        ) {
            Box(
                Modifier.size(44.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(cs.surface)
                    .border(1.dp, cs.outline.copy(alpha = .4f), CircleShape)
                    .bounceClick(onLong = { scope.launch { scroll.animateScrollTo(scroll.maxValue) } }) {
                        // tap: back to exactly where you stopped writing, keyboard open. Hold: all the way down.
                        scope.launch {
                            if (d.isList) {
                                scroll.animateScrollTo(scroll.maxValue)
                            } else {
                                try {
                                    val len = tfv.text.length
                                    val c = (vm.caretOf(id) ?: len).coerceIn(0, len)
                                    tfv = tfv.copy(selection = TextRange(c))
                                    bodyFr.requestFocus()
                                    delay(280)
                                    val l = lay
                                    if (l != null) {
                                        val r = l.getCursorRect(c.coerceAtMost(l.layoutInput.text.length))
                                        caret.follow(bodyRootY, r.top, r.bottom)
                                    }
                                } catch (e: Exception) {
                                    if (e is kotlinx.coroutines.CancellationException) throw e
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.KeyboardDoubleArrowDown, "Back to where you stopped (hold for bottom)") }
        }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }) {
                Icon(Icons.Filled.AddPhotoAlternate, "Add photos")
            }
            IconButton(onClick = { d = d.copy(colorIdx = (d.colorIdx + 1) % NoteTints.size) }) {
                Icon(Icons.Filled.Palette, "Color", tint = if (d.colorIdx == 0) cs.onBackground else NoteTints[d.colorIdx])
            }
            IconButton(onClick = { d = toggleList(d) }) {
                Icon(Icons.Filled.CheckBox, "Checklist", tint = if (d.isList) cs.primary else cs.onBackground)
            }
            if (!d.isList) {
                IconButton(onClick = { sectionize() }, enabled = d.body.isNotBlank()) {
                    Icon(
                        Icons.Filled.ViewAgenda, "Sectionize",
                        tint = if (d.body.isNotBlank()) cs.onBackground else cs.onSurfaceVariant.copy(alpha = .4f)
                    )
                }
            }
            if (d.imageList.isNotEmpty()) {
                Box {
                    IconButton(onClick = { pm = true }) { Icon(Icons.Filled.GridView, "Photo layout") }
                    DropdownMenu(expanded = pm, onDismissRequest = { pm = false }) {
                        listOf("Auto", "Grid", "Strip", "Hero").forEachIndexed { i, l ->
                            DropdownMenuItem(
                                text = { Text((if (d.photoMode == i) "✓ " else "") + "Photos: " + l) },
                                onClick = { d = d.copy(photoMode = i); pm = false }
                            )
                        }
                        DropdownMenuItem(text = { Text(if (manage) "Done removing" else "Remove photos") }, onClick = { manage = !manage; pm = false })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(fmt(d.updated), fontSize = 11.sp, maxLines = 1, softWrap = false, color = cs.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
        }
    }

    if (mv) MoveDialog(folders, { id -> d = d.copy(folderId = id); mv = false }, { mv = false })
    viewer?.let { v -> PhotoViewer(d.imageList, v) { viewer = null } }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete this note?") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    scope.launch { if (id != 0L) vm.trash(listOf(id)); onClose() }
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


// =====================================================================
//  Sectionized box · Move dialog
// =====================================================================
/** Lets any field inside the editor's scroll area keep its caret visible above the keyboard. */
class CaretCtl(val scroll: ScrollState) {
    var topRoot by mutableFloatStateOf(0f)
    var height by mutableIntStateOf(0)

    suspend fun follow(fieldRootY: Float, caretTop: Float, caretBottom: Float) {
        val top = fieldRootY + caretTop
        val bottom = fieldRootY + caretBottom
        val viewBottom = topRoot + height
        val margin = 72f
        val delta = if (bottom + margin > viewBottom) bottom + margin - viewBottom
        else if (top - margin < topRoot) top - margin - topRoot
        else 0f
        if (delta != 0f) scroll.animateScrollBy(delta)
    }
}

val LocalCaret = compositionLocalOf<CaretCtl?> { null }

/** Text field (for sections / plain blocks) that follows its caret like the main note field does. */
@Composable
fun EditField(
    value: String, onChange: (String) -> Unit, hint: String, style: TextStyle,
    modifier: Modifier = Modifier, vt: VisualTransformation = VisualTransformation.None
) {
    val cs = MaterialTheme.colorScheme
    val caret = LocalCaret.current
    var tfv by remember { mutableStateOf(TextFieldValue(value)) }
    var lay by remember { mutableStateOf<TextLayoutResult?>(null) }
    var rootY by remember { mutableFloatStateOf(0f) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value) { if (tfv.text != value) tfv = TextFieldValue(value, TextRange(value.length)) }
    LaunchedEffect(tfv.selection, tfv.text, lay, caret?.height) {
        try {
            val c = caret ?: return@LaunchedEffect
            val l = lay ?: return@LaunchedEffect
            if (!focused || !tfv.selection.collapsed) return@LaunchedEffect
            val end = tfv.selection.end
            if (end < 0 || end > l.layoutInput.text.length) return@LaunchedEffect
            delay(60)
            val r = l.getCursorRect(end)
            c.follow(rootY, r.top, r.bottom)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
        }
    }
    BasicTextField(
        value = tfv,
        onValueChange = { tfv = it; if (it.text != value) onChange(it.text) },
        textStyle = style, cursorBrush = SolidColor(cs.primary),
        onTextLayout = { lay = it }, visualTransformation = vt,
        modifier = modifier.onGloballyPositioned { rootY = it.positionInRoot().y }.onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box {
                if (tfv.text.isEmpty()) Text(hint, style = style.copy(color = cs.onSurfaceVariant.copy(alpha = .6f)))
                inner()
            }
        }
    )
}

@Composable
fun PlainBlock(s: Sec, vt: VisualTransformation, onText: (String) -> Unit, onSection: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        EditField(
            s.text, onText, "Write…", TextStyle(color = cs.onBackground, fontSize = 17.sp, lineHeight = 26.sp),
            Modifier.weight(1f).heightIn(min = 40.dp), vt = vt
        )
        IconButton(onClick = onSection, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.ViewAgenda, "Make section", tint = cs.onSurfaceVariant.copy(alpha = .7f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun SectionBox(
    s: Sec, index: Int, mode: Int, shift: Int, stepPx: Float, dragging: Boolean, dragOff: Float,
    expanded: Boolean, canDrag: Boolean, hl: List<String>,
    onName: (String) -> Unit, onCopy: () -> Unit, onUnsection: () -> Unit, onDelete: () -> Unit,
    onMode: (Int) -> Unit, onToggle: () -> Unit, onText: (String) -> Unit,
    onDragStart: () -> Unit, onDrag: (Float) -> Unit, onDragEnd: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var m by remember { mutableStateOf(false) }
    val sh by animateFloatAsState(shift * stepPx, spring(stiffness = 600f), label = "shift")
    val rot by animateFloatAsState(if (expanded) 180f else 0f, spring(stiffness = 500f), label = "rot")
    val ds by rememberUpdatedState(onDragStart)
    val dr by rememberUpdatedState(onDrag)
    val de by rememberUpdatedState(onDragEnd)
    val hap = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)
    val mini = mode == 1
    val nameStyle = TextStyle(color = cs.onBackground, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    val bodyStyle = TextStyle(color = cs.onBackground, fontSize = 17.sp, lineHeight = 26.sp)
    Column(
        Modifier.fillMaxWidth()
            .offset { IntOffset(0, (if (dragging) dragOff else sh).roundToInt()) }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { val k = if (dragging) 1.02f else 1f; scaleX = k; scaleY = k }
            .then(if (mini && !expanded) Modifier.height(48.dp) else Modifier)
            .clip(shape).background(cs.onBackground.copy(alpha = if (dragging) .16f else .08f))
            .border(1.dp, cs.outline.copy(alpha = .8f), shape)
            .padding(start = 14.dp, end = 4.dp, top = if (mini) 0.dp else 2.dp, bottom = if (mini) 0.dp else 12.dp),
        verticalArrangement = if (mini && !expanded) Arrangement.Center else Arrangement.Top
    ) {
        Row(Modifier.then(if (mini) Modifier.height(46.dp) else Modifier), verticalAlignment = Alignment.CenterVertically) {
            EditNameField(s.name, onName, if (s.plain) "Text" else "Section " + (index + 1), nameStyle, Modifier.weight(1f))
            if (mini) {
                IconButton(onClick = onToggle) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Open here", tint = cs.onBackground, modifier = Modifier.size(22.dp).rotate(rot))
                }
            } else {
                IconButton(onClick = onCopy) {
                    Icon(Icons.Filled.ContentCopy, "Copy section", tint = cs.onBackground, modifier = Modifier.size(18.dp))
                }
            }
            // the same five options in every mode
            Box {
                IconButton(onClick = { m = true }) {
                    Icon(Icons.Filled.MoreVert, "Section options", tint = cs.onBackground, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = m, onDismissRequest = { m = false }) {
                    DropdownMenuItem(text = { Text("Copy") }, onClick = { m = false; onCopy() })
                    DropdownMenuItem(text = { Text(if (s.plain) "Make section" else "Edit / Unsection") }, onClick = { m = false; onUnsection() })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { m = false; onDelete() })
                    DropdownMenuItem(text = { Text(if (mini) "Expand" else "Compact") }, onClick = { m = false; onMode(if (mini) 0 else 1) })
                    DropdownMenuItem(text = { Text((if (mode == 2) "✓ " else "") + "New ↓") }, onClick = { m = false; onMode(if (mode == 2) 0 else 2) })
                }
            }
            if (mini) {
                // touch the handle and move: no long-press needed
                Box(
                    Modifier.size(48.dp).then(
                        if (canDrag) Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { hap.performHapticFeedback(HapticFeedbackType.LongPress); ds() },
                                onDrag = { change, amount -> change.consume(); dr(amount.y) },
                                onDragEnd = { de() },
                                onDragCancel = { de() }
                            )
                        } else Modifier
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.DragHandle, "Drag to move", tint = cs.onBackground.copy(alpha = if (canDrag) 1f else .3f))
                }
            }
        }
        if (mini) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(120))
            ) {
                EditField(s.text, onText, "Text", bodyStyle, Modifier.fillMaxWidth().padding(end = 10.dp, top = 2.dp, bottom = 12.dp))
            }
        } else {
            SelectionContainer {
                Text(highlighted(s.text, hl), fontSize = 17.sp, lineHeight = 26.sp, color = cs.onBackground, modifier = Modifier.padding(end = 10.dp))
            }
        }
    }
}

@Composable
private fun EditNameField(value: String, onChange: (String) -> Unit, hint: String, style: TextStyle, modifier: Modifier) {
    Field(value, onChange, hint, style, modifier, singleLine = true)
}

@Composable
fun MoveDialog(folders: List<Folder>, onPick: (Long?) -> Unit, onDismiss: () -> Unit) {
    val rows = folders.filter { it.parentId == null }.flatMap { t -> listOf(t) + folders.filter { it.parentId == t.id } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to") },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                item { Text("Inbox", Modifier.fillMaxWidth().clickable { onPick(null) }.padding(vertical = 12.dp), fontSize = 16.sp) }
                items(rows.size) { i ->
                    val f = rows[i]
                    Text(
                        f.name,
                        Modifier.fillMaxWidth().clickable { onPick(f.id) }
                            .padding(start = if (f.parentId != null) 20.dp else 0.dp, top = 12.dp, bottom = 12.dp),
                        fontSize = 16.sp, fontWeight = if (f.parentId == null) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
