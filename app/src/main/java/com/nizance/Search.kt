package com.nizance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val HitColor = Color(0xFFD9B26F)

fun normalizeQuery(q: String): String = q.trim().lowercase().replace(Regex("\\s+"), " ")

fun searchTokens(q: String): List<String> = normalizeQuery(q).split(' ').filter { it.isNotEmpty() }

/** Text with every searched word highlighted (case-insensitive, exact substring). */
fun highlighted(text: String, toks: List<String>, alpha: Float = 1f): AnnotatedString {
    if (toks.isEmpty() || text.isEmpty() || alpha <= 0f) return AnnotatedString(text)
    val lower = text.lowercase()
    val low = if (lower.length == text.length) lower else text
    val marks = BooleanArray(text.length)
    for (t in toks) {
        var i = low.indexOf(t)
        while (i >= 0) {
            for (k in i until minOf(text.length, i + t.length)) marks[k] = true
            i = low.indexOf(t, i + 1)
        }
    }
    return buildAnnotatedString {
        append(text)
        var s = -1
        for (k in 0..text.length) {
            val m = k < text.length && marks[k]
            if (m && s < 0) s = k
            if (!m && s >= 0) {
                addStyle(SpanStyle(background = HitColor.copy(alpha = .5f * alpha)), s, k)
                s = -1
            }
        }
    }
}

fun highlightTransform(toks: List<String>, alpha: Float = 1f): VisualTransformation =
    if (toks.isEmpty() || alpha <= 0f) VisualTransformation.None
    else VisualTransformation { t -> TransformedText(highlighted(t.text, toks, alpha), OffsetMapping.Identity) }

fun snippetOf(text: String, toks: List<String>, radius: Int = 48): String? {
    val lower = text.lowercase()
    if (lower.length != text.length) return null
    var best = -1
    for (t in toks) {
        val i = lower.indexOf(t)
        if (i >= 0 && (best < 0 || i < best)) best = i
    }
    if (best < 0) return null
    val s = (best - radius).coerceAtLeast(0)
    val e = (best + radius).coerceAtMost(text.length)
    return (if (s > 0) "…" else "") + text.substring(s, e).replace('\n', ' ') + (if (e < text.length) "…" else "")
}

/** kind: NOTE | TASK | HABIT | FOLDER. `topic` holds the topic (TASK) or folder id (FOLDER). */
data class Hit(
    val kind: String, val title: String, val snippet: String, val where: String,
    val noteId: Long = 0L, val topic: Long = 0L, val score: Int = 0, val terms: List<String> = emptyList(), val mode: Int = 0
)

/**
 * Understands what you typed as a whole: exact phrase first ("hue bugle"), then all words anywhere,
 * and only if nothing matches, notes that have at least one of the words.
 */
fun runSearch(q: String, notes: List<Note>, folders: List<Folder>, tasks: List<TaskList>, habits: List<Habit>): List<Hit> {
    val phrase = normalizeQuery(q)
    if (phrase.isEmpty()) return emptyList()
    val toks = phrase.split(' ').filter { it.isNotEmpty() }
    val hits = ArrayList<Hit>()
    val ws = Regex("\\s+")
    fun path(fid: Long?): String {
        val f = folders.firstOrNull { it.id == fid } ?: return "Inbox"
        val p = folders.firstOrNull { it.id == f.parentId }
        return if (p != null) p.name + " › " + f.name else f.name
    }
    /** 0 = exact phrase, 1 = all words, 2 = some words, -1 = no match */
    fun classify(hay: String): Int {
        val h = hay.lowercase().replace(ws, " ")
        return when {
            h.contains(phrase) -> 0
            toks.all { h.contains(it) } -> 1
            toks.any { h.contains(it) } -> 2
            else -> -1
        }
    }
    fun termsFor(m: Int): List<String> = if (m == 0) listOf(phrase) else toks
    notes.forEach { n ->
        val bodyText = if (n.isList) n.body.toItems().joinToString("\n") { it.text } else n.body
        val secText = n.secs().joinToString("\n") { it.name + " " + it.text }
        val all = n.title + "\n" + n.shortTitle + "\n" + secText + "\n" + bodyText
        val m = classify(all)
        if (m >= 0) {
            val terms = termsFor(m)
            val titleHits = terms.count { n.title.lowercase().contains(it) }
            val content = (secText + "\n" + bodyText).trim()
            val sn = snippetOf(content, terms) ?: snippetOf(n.title, terms) ?: content.take(90).replace('\n', ' ')
            val title = n.title.ifBlank { content.lineSequence().firstOrNull().orEmpty().take(40).ifBlank { "Untitled" } }
            hits.add(Hit("NOTE", title, sn, path(n.folderId), noteId = n.id, score = (2 - m) * 10 + titleHits * 3, terms = terms, mode = m))
        }
    }
    tasks.forEach { t ->
        val text = t.title + "\n" + t.items.joinToString("\n") { it.text } + "\n" + t.notes.joinToString("\n") { it.text }
        val m = classify(text)
        if (m >= 0) {
            val terms = termsFor(m)
            val sn = snippetOf(text, terms) ?: text.take(90).replace('\n', ' ')
            val topicName = folders.firstOrNull { it.id == t.topic }?.name ?: "Tasks"
            hits.add(Hit("TASK", t.title.ifBlank { if (t.kind == "PROIER") "Pro-ier goal" else "Prior list" }, sn, topicName, topic = t.topic, score = (2 - m) * 10, terms = terms, mode = m))
        }
    }
    habits.forEach { h ->
        val m = classify(h.name + " " + h.tag)
        if (m >= 0) hits.add(Hit("HABIT", h.name, h.tag, "Habits", score = (2 - m) * 10, terms = termsFor(m), mode = m))
    }
    folders.forEach { f ->
        val m = classify(f.name)
        if (m >= 0) hits.add(Hit("FOLDER", f.name, "", path(f.id), topic = f.id, score = (2 - m) * 10 + 5, terms = termsFor(m), mode = m))
    }
    // "some words" matches are only a fallback when nothing matched the whole phrase / all the words
    val strong = hits.filter { it.mode <= 1 }
    return (if (strong.isNotEmpty()) strong else hits).sortedByDescending { it.score }
}

@Composable
fun HitRow(h: Hit, onClick: () -> Unit) {
    val toks = h.terms
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    Column(
        Modifier.fillMaxWidth().bounceClick(onClick = onClick).clip(shape)
            .background(cs.surface.copy(alpha = look.glass)).border(1.dp, cs.outline.copy(alpha = .28f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(h.kind, fontSize = 10.sp, letterSpacing = .8.sp, color = cs.primary, fontWeight = FontWeight.SemiBold)
            Text("  ·  " + h.where, fontSize = 11.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(highlighted(h.title, toks), fontFamily = look.font, fontSize = 17.sp, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (h.snippet.isNotBlank()) {
            Text(highlighted(h.snippet, toks), fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ------------------------------------------------------------------
//  Smart text selection (double tap = link / sentence, triple tap = paragraph)
// ------------------------------------------------------------------
private fun isWordCh(c: Char) = c.isLetterOrDigit() || c == '_' || c == '\'' || c == '-'

fun wordRange(t: String, o0: Int): TextRange? {
    if (t.isEmpty()) return null
    var o = o0.coerceIn(0, t.length)
    if (o == t.length || !isWordCh(t[o])) {
        if (o > 0 && isWordCh(t[o - 1])) o -= 1 else return null
    }
    var s = o
    var e = o + 1
    while (s > 0 && isWordCh(t[s - 1])) s--
    while (e < t.length && isWordCh(t[e])) e++
    return TextRange(s, e)
}

private val urlRegex = Regex("""^(https?://\S+|www\.\S+|[A-Za-z0-9][A-Za-z0-9.-]*\.[A-Za-z]{2,}(/\S*)?)$""")

fun urlRange(t: String, o0: Int): TextRange? {
    if (t.isEmpty()) return null
    val o = o0.coerceIn(0, t.length - 1)
    if (t[o].isWhitespace()) return null
    var s = o
    var e = o + 1
    while (s > 0 && !t[s - 1].isWhitespace()) s--
    while (e < t.length && !t[e].isWhitespace()) e++
    while (e > s && ".,;:!?)]}'\"".indexOf(t[e - 1]) >= 0) e--
    while (s < e && "([{'\"".indexOf(t[s]) >= 0) s++
    if (e <= s) return null
    return if (urlRegex.matches(t.substring(s, e))) TextRange(s, e) else null
}

private fun isBoundary(t: String, i: Int): Boolean {
    val c = t[i]
    if (c == '\n') return true
    if (c == '.' || c == '!' || c == '?') return i + 1 >= t.length || t[i + 1].isWhitespace()
    return false
}

fun sentenceRange(t: String, o0: Int): TextRange {
    if (t.isEmpty()) return TextRange(0, 0)
    val o = o0.coerceIn(0, t.length)
    var s = o
    while (s > 0 && !isBoundary(t, s - 1)) s--
    var e = o
    while (e < t.length && !isBoundary(t, e)) e++
    if (e < t.length && t[e] != '\n') e++
    while (s < e && t[s].isWhitespace()) s++
    while (e > s && t[e - 1].isWhitespace()) e--
    return TextRange(s, e)
}

fun paragraphRange(t: String, o0: Int): TextRange {
    if (t.isEmpty()) return TextRange(0, 0)
    val o = o0.coerceIn(0, t.length)
    var s = o
    while (s > 0 && !(t[s - 1] == '\n' && (s - 2 < 0 || t[s - 2] == '\n'))) s--
    var e = o
    while (e < t.length && !(t[e] == '\n' && (e + 1 >= t.length || t[e + 1] == '\n'))) e++
    while (s < e && t[s].isWhitespace()) s++
    while (e > s && t[e - 1].isWhitespace()) e--
    return TextRange(s, e)
}
