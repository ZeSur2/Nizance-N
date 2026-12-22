package com.nizance

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Springy press feedback; optional long-press (used for multi-select). */
@Composable
fun Modifier.bounceClick(onLong: (() -> Unit)? = null, onClick: () -> Unit): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (pressed) .955f else 1f, spring(dampingRatio = .55f, stiffness = 700f), label = "press")
    val cb by rememberUpdatedState(onClick)
    val lg by rememberUpdatedState(onLong)
    val hap = LocalHapticFeedback.current
    return this.graphicsLayer { scaleX = sc; scaleY = sc }.pointerInput(Unit) {
        detectTapGestures(
            onPress = { pressed = true; tryAwaitRelease(); pressed = false },
            onLongPress = { if (lg != null) { hap.performHapticFeedback(HapticFeedbackType.LongPress); lg?.invoke() } },
            onTap = { cb() }
        )
    }
}

/** Top padding: only ~30% of the camera-cutout/status inset so top bars sit high on a notched screen. */
@Composable
fun Modifier.topInset(): Modifier {
    val d = LocalDensity.current
    val raw = with(d) { WindowInsets.statusBars.union(WindowInsets.displayCutout).getTop(d).toDp() }
    return this.padding(top = raw * 0.3f + 2.dp)
}

class SelCtl(val notes: List<Long>, val folders: List<Long>, val toggleNote: (Long) -> Unit, val toggleFolder: (Long) -> Unit) {
    val active: Boolean get() = notes.isNotEmpty() || folders.isNotEmpty()
}

val LocalSel = compositionLocalOf { SelCtl(emptyList(), emptyList(), {}, {}) }

private val dateFmt = SimpleDateFormat("d MMM", Locale.getDefault())
fun fmt(ms: Long): String = dateFmt.format(Date(ms))

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.bounceClick(onClick = onClick).clip(shape)
            .background(if (selected) cs.primary.copy(alpha = .20f) else cs.surface.copy(alpha = .7f))
            .border(1.dp, if (selected) cs.primary.copy(alpha = .6f) else cs.outline.copy(alpha = .3f), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = if (selected) cs.primary else cs.onSurface, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
fun Empty(msg: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun Field(
    value: String, onChange: (String) -> Unit, hint: String, style: TextStyle,
    modifier: Modifier = Modifier, singleLine: Boolean = false, vt: VisualTransformation = VisualTransformation.None
) {
    val cs = MaterialTheme.colorScheme
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, textStyle = style,
        cursorBrush = SolidColor(cs.primary), modifier = modifier, visualTransformation = vt,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, style = style.copy(color = cs.onSurfaceVariant.copy(alpha = .6f)))
                inner()
            }
        }
    )
}

// ---------- Photo collage: shrinks neatly as more photos are added ----------

private fun plan(n: Int, mode: Int): List<Int> {
    if (n <= 0) return emptyList()
    return when {
        mode == 2 -> listOf(n)                                   // strip
        mode == 3 -> if (n == 1) listOf(1) else listOf(1, n - 1) // hero + strip
        mode == 0 && n == 3 -> listOf(1, 2)                      // auto: big + two
        else -> {
            val c = kotlin.math.ceil(kotlin.math.sqrt(n.toDouble())).toInt()
            List((n + c - 1) / c) { r -> minOf(c, n - r * c) }
        }
    }
}

@Composable
private fun Pic(p: String, m: Modifier, extra: Int, useThumb: Boolean) {
    val src = remember(p, useThumb) { if (useThumb) thumbOf(p) else p }
    Box(m.background(MaterialTheme.colorScheme.surfaceVariant)) {
        AsyncImage(
            model = File(src), contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
        )
        if (isVideoPath(p)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = .5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, "Video", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (extra > 0) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)), contentAlignment = Alignment.Center) {
                Text("+$extra", color = Color.White, fontSize = 20.sp)
            }
        }
    }
}

/** Give it a fixed height from the caller. mode: 0 auto, 1 grid, 2 strip, 3 hero. */
@Composable
fun Collage(
    paths: List<String>, mode: Int, cap: Int, modifier: Modifier = Modifier,
    useThumb: Boolean = true, onPick: ((Int) -> Unit)? = null
) {
    if (paths.isEmpty()) return
    val shown = paths.take(cap)
    val extra = paths.size - shown.size
    val rows = plan(shown.size, mode)
    Column(modifier.clip(RoundedCornerShape(14.dp)), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        var i = 0
        rows.forEach { k ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (c in 0 until k) {
                    val idx = i + c
                    Pic(
                        shown[idx],
                        Modifier.weight(1f).fillMaxHeight().then(if (onPick != null) Modifier.clickable { onPick(idx) } else Modifier),
                        if (idx == shown.lastIndex) extra else 0, useThumb
                    )
                }
            }
            i += k
        }
    }
}

// ---------- Note cards + mosaic grid ----------

private fun preview(n: Note): String =
    if (n.isList) n.body.toItems().filter { it.text.isNotBlank() }.take(8)
        .joinToString("\n") { (if (it.done) "☑ " else "☐ ") + it.text }
    else (n.sectionList() + n.body).joinToString("\n").trim().take(400)

@Composable
fun NoteCard(n: Note, mode: String, big: Boolean, onClick: () -> Unit) {
    val sel = LocalSel.current
    val on = sel.notes.contains(n.id)
    Box(Modifier.fillMaxWidth()) {
        NoteCardInner(n, mode, big, on, { if (sel.active) sel.toggleNote(n.id) else onClick() }, { sel.toggleNote(n.id) })
        if (on) SelBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

@Composable
fun SelBadge(modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.size(22.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Check, null, tint = cs.onPrimary, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun NoteCardInner(n: Note, mode: String, big: Boolean, selected: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val tint = NoteTints[n.colorIdx.coerceIn(0, NoteTints.lastIndex)]
    val base = if (n.colorIdx == 0) cs.surface.copy(alpha = look.glass) else tint.copy(alpha = .17f).compositeOver(cs.surface)
    val shape = RoundedCornerShape(look.radius)
    val imgs = n.imageList
    val compact = mode == "COMPACT"
    val tiles = mode == "TILES" && !big
    val edge = if (selected) cs.primary else (if (n.colorIdx == 0) cs.outline else tint).copy(alpha = .28f)
    Column(
        Modifier.fillMaxWidth().bounceClick(onLong = onLong, onClick = onClick)
            .then(if (tiles) Modifier.height(190.dp) else Modifier)
            .clip(shape).background(base)
            .border(if (selected) 2.dp else 1.dp, edge, shape)
    ) {
        if (imgs.isNotEmpty() && !compact) {
            val h = if (big) 80.dp else if (tiles) 100.dp else if (mode == "LIST") 110.dp else 130.dp
            Collage(imgs, n.photoMode, 4, Modifier.fillMaxWidth().height(h).padding(6.dp))
        }
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = if (big) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (big) 3.dp else 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (n.shortTitle.isNotBlank()) {
                    Text(
                        n.shortTitle.uppercase(), color = cs.primary, fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = .8.sp, maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                } else Spacer(Modifier.weight(1f))
                if (n.pinned) Icon(Icons.Filled.PushPin, null, tint = cs.primary, modifier = Modifier.size(14.dp))
            }
            if (n.title.isNotBlank()) {
                Text(
                    n.title, fontFamily = titleFont(), fontWeight = FontWeight.Medium, color = cs.onSurface,
                    fontSize = if (big) 17.sp else if (compact) 14.sp else 17.sp,
                    maxLines = if (big || tiles) 1 else 2, overflow = TextOverflow.Ellipsis
                )
            }
            val pv = preview(n)
            if (pv.isNotBlank() && !compact && !(tiles && imgs.isNotEmpty())) {
                Text(
                    pv, color = cs.onSurfaceVariant, fontSize = 13.sp,
                    maxLines = if (big) 2 else if (tiles) 4 else 6, overflow = TextOverflow.Ellipsis
                )
            }
            if (!compact && !big) Text(fmt(n.updated), fontSize = 11.sp, color = cs.onSurfaceVariant.copy(alpha = .7f))
        }
    }
}

// ---------- folder look ----------

/** Clean drawn folder: dim back panel with tab + lighter front flap. */
@Composable
fun FolderGlyph(modifier: Modifier, tint: Color) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val r = h * .16f
        val tab = Path().apply { addRoundRect(RoundRect(0f, 0f, w * .44f, h * .42f, CornerRadius(r))) }
        val panel = Path().apply { addRoundRect(RoundRect(0f, h * .14f, w, h, CornerRadius(r))) }
        drawPath(Path.combine(PathOperation.Union, tab, panel), tint.copy(alpha = .42f))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(tint.copy(alpha = .96f), tint.copy(alpha = .72f))),
            topLeft = Offset(0f, h * .36f), size = Size(w, h * .64f), cornerRadius = CornerRadius(r)
        )
    }
}

@Composable
fun FolderTile(k: Folder, count: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val sel = LocalSel.current
    val on = sel.folders.contains(k.id)
    val shape = RoundedCornerShape(look.radius)
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth()
                .bounceClick(onLong = { sel.toggleFolder(k.id) }, onClick = { if (sel.active) sel.toggleFolder(k.id) else onClick() })
                .clip(shape).background(cs.surface.copy(alpha = look.glass))
                .border(if (on) 2.dp else 1.dp, if (on) cs.primary else cs.outline.copy(alpha = .28f), shape)
                .padding((10f * look.tileScale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((4f * look.tileScale).dp)
        ) {
            FolderGlyph(Modifier.size(width = (46f * look.iconScale).dp, height = (38f * look.iconScale).dp), cs.primary)
            Text(k.name, fontFamily = look.font, fontSize = (16f * look.tileScale).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSurface)
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "$count note" + (if (count == 1) "" else "s"),
                    fontSize = (10.5f * look.tileScale).sp,
                    color = cs.onSurfaceVariant.copy(alpha = .55f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
            }
        }
        if (on) SelBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

/** Two-column folder tiles (used inside an expanded topic in Menu). */
@Composable
fun FolderGrid(kids: List<Folder>, notes: List<Note>, onOpen: (Folder) -> Unit) {
    if (kids.isEmpty()) return
    val fc = LocalLook.current.folderCols
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        kids.chunked(fc).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k -> Box(Modifier.weight(1f)) { FolderTile(k, notes.count { it.folderId == k.id }) { onOpen(k) } } }
                repeat(fc - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun BigTile(text: String, selected: Boolean, modifier: Modifier, filter: Boolean = false, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    Box(
        modifier.bounceClick(onClick = onClick).clip(shape)
            .background(if (selected) cs.primary.copy(alpha = .18f) else cs.surface.copy(alpha = look.glass))
            .border(if (selected) 1.5.dp else 1.dp, if (selected) cs.primary else cs.outline.copy(alpha = .28f), shape)
            .padding(12.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        if (filter) Icon(Icons.Filled.FilterList, null, tint = cs.onSurfaceVariant, modifier = Modifier.align(Alignment.TopStart).size(20.dp))
        Text(text, fontFamily = look.font, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Mosaic list. Pinned notes first (full width, short), then notes dealt into columns.
 * Built on LazyColumn (the staggered grid was crash-prone when notes re-sorted after an autosave).
 */
@Composable
fun NoteGrid(
    notes: List<Note>, mode: String, onOpen: (Note) -> Unit, modifier: Modifier = Modifier.fillMaxSize(),
    state: LazyListState = rememberLazyListState(),
    tiles: List<Folder> = emptyList(), tileCount: (Folder) -> Int = { 0 }, onTile: (Folder) -> Unit = {}
) {
    val cols = colsFor(mode)
    val big = if (cols == 2) notes.filter { it.pinned } else emptyList()
    val rest = notes.filter { n -> big.none { it.id == n.id } }
    val chunks = rest.chunked(cols * 3)
    val fcols = LocalLook.current.folderCols
    val rows = tiles.chunked(fcols)
    LazyColumn(
        modifier, state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(rows.size, key = { "t$it" }) { ri ->
            val row = rows[ri]
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k -> Box(Modifier.weight(1f)) { FolderTile(k, tileCount(k)) { onTile(k) } } }
                repeat(fcols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        items(big.size, key = { "p" + big[it].id }) { i -> NoteCard(big[i], mode, true) { onOpen(big[i]) } }
        items(chunks.size, key = { "c$it" }) { ci ->
            val ch = chunks[ci]
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(cols) { c ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ch.filterIndexed { i, _ -> i % cols == c }.forEach { n -> key(n.id) { NoteCard(n, mode, false) { onOpen(n) } } }
                    }
                }
            }
        }
    }
}

fun colsFor(mode: String) = when (mode) { "LIST" -> 1; "COMPACT" -> 3; else -> 2 }

/** Non-lazy mosaic for use inside expanding sections. Pinned notes first, full width. */
@Composable
fun NoteFlow(notes: List<Note>, mode: String, onOpen: (Note) -> Unit) {
    val cols = colsFor(mode)
    val big = if (cols == 2) notes.filter { it.pinned } else emptyList()
    val rest = notes.filter { it !in big }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        big.forEach { n -> NoteCard(n, mode, true) { onOpen(n) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(cols) { c ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rest.filterIndexed { i, _ -> i % cols == c }.forEach { n -> NoteCard(n, mode, false) { onOpen(n) } }
                }
            }
        }
    }
}

/** Borderless, thin tag label used in the State Desk tag line. */
@Composable
fun TagText(text: String, on: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Text(
        text, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        color = if (on) cs.onBackground else cs.onSurfaceVariant, maxLines = 1,
        modifier = Modifier.bounceClick(onClick = onClick).padding(horizontal = 4.dp, vertical = 6.dp)
    )
}
