package com.nizance

import androidx.compose.animation.core.animateFloatAsState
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

/** Springy press feedback — makes every tap feel physical and instant (no double-tap delay). */
@Composable
fun Modifier.bounceClick(onClick: () -> Unit): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (pressed) .955f else 1f, spring(dampingRatio = .55f, stiffness = 700f), label = "press")
    val cb by rememberUpdatedState(onClick)
    return this.graphicsLayer { scaleX = sc; scaleY = sc }.pointerInput(Unit) {
        detectTapGestures(onPress = { pressed = true; tryAwaitRelease(); pressed = false }, onTap = { cb() })
    }
}

private val dateFmt = SimpleDateFormat("d MMM", Locale.getDefault())
fun fmt(ms: Long): String = dateFmt.format(Date(ms))

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.bounceClick(onClick).clip(shape)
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
    modifier: Modifier = Modifier, singleLine: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = singleLine, textStyle = style,
        cursorBrush = SolidColor(cs.primary), modifier = modifier,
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
    else n.body.trim().take(400)

@Composable
fun NoteCard(n: Note, mode: String, big: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tint = NoteTints[n.colorIdx.coerceIn(0, NoteTints.lastIndex)]
    val base = if (n.colorIdx == 0) cs.surface.copy(alpha = LocalLook.current.glass) else tint.copy(alpha = .17f).compositeOver(cs.surface)
    val shape = RoundedCornerShape(LocalLook.current.radius)
    val imgs = n.imageList
    val compact = mode == "COMPACT"
    val tiles = mode == "TILES" && !big
    Column(
        Modifier.fillMaxWidth().bounceClick(onClick)
            .then(if (tiles) Modifier.height(190.dp) else Modifier)
            .clip(shape).background(base)
            .border(1.dp, (if (n.colorIdx == 0) cs.outline else tint).copy(alpha = .28f), shape)
    ) {
        if (imgs.isNotEmpty() && !compact) {
            val h = if (big) 150.dp else if (tiles) 100.dp else if (mode == "LIST") 110.dp else 130.dp
            Collage(imgs, n.photoMode, 4, Modifier.fillMaxWidth().height(h).padding(6.dp))
        }
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (n.shortTitle.isNotBlank()) {
                    Text(
                        n.shortTitle.uppercase(), color = cs.primary, fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = .8.sp, maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                } else androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                if (n.pinned) Icon(Icons.Filled.PushPin, null, tint = cs.primary, modifier = Modifier.size(14.dp))
            }
            if (n.title.isNotBlank()) {
                Text(
                    n.title, fontFamily = titleFont(), fontWeight = FontWeight.Medium, color = cs.onSurface,
                    fontSize = if (big) 20.sp else if (compact) 14.sp else 17.sp,
                    maxLines = if (big) 2 else if (tiles) 1 else 2, overflow = TextOverflow.Ellipsis
                )
            }
            val pv = preview(n)
            if (pv.isNotBlank() && !compact && !(tiles && imgs.isNotEmpty())) {
                Text(
                    pv, color = cs.onSurfaceVariant, fontSize = 13.sp,
                    maxLines = if (big) 3 else if (tiles) 4 else 6, overflow = TextOverflow.Ellipsis
                )
            }
            if (!compact) Text(fmt(n.updated), fontSize = 11.sp, color = cs.onSurfaceVariant.copy(alpha = .7f))
        }
    }
}

/** Pinned notes go full-width + big at the top; the rest flow as a mosaic. */
@Composable
fun NoteGrid(notes: List<Note>, mode: String, onOpen: (Note) -> Unit) {
    val cols = when (mode) {
        "LIST" -> 1
        "COMPACT" -> 3
        else -> 2
    }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(cols),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 130.dp),
        verticalItemSpacing = 10.dp,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            items = notes,
            key = { it.id },
            span = { if (it.pinned && cols == 2) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane }
        ) { n ->
            NoteCard(n, mode, n.pinned && cols == 2) { onOpen(n) }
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
