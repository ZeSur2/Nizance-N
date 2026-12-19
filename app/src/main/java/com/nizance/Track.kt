@file:OptIn(ExperimentalLayoutApi::class)

package com.nizance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val dFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
private val letters = listOf("M", "T", "W", "T", "F", "S", "S")
private val Clean = Color(0xFF8CCB8F)

/** One run between relapses. to == null means it is still going. */
data class Streak(val from: LocalDate, val to: LocalDate?, val days: Int)

fun relapseDates(h: Habit): List<LocalDate> =
    h.relapses.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sortedBy { it.toEpochDay() }

/** Most recent first (the first entry is the current streak). */
fun streaksOf(h: Habit, today: LocalDate): List<Streak> {
    val rel = relapseDates(h)
    val out = ArrayList<Streak>()
    for (i in rel.indices) {
        val from = rel[i]
        if (i + 1 < rel.size) {
            out.add(Streak(from, rel[i + 1].minusDays(1), ChronoUnit.DAYS.between(from, rel[i + 1]).toInt()))
        } else {
            out.add(Streak(from, null, ChronoUnit.DAYS.between(from, today).toInt().coerceAtLeast(0)))
        }
    }
    return out.reversed()
}

@Composable
fun HabitHistory(vm: VM, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var detail by remember { mutableStateOf<Pair<Habit, Streak>?>(null) }
    BackHandler { if (detail != null) detail = null else onClose() }
    Column(Modifier.fillMaxSize().background(cs.background).topInset()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (detail != null) detail = null else onClose() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(if (detail != null) "Streak" else "History", fontFamily = titleFont(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
        val d = detail
        if (d != null) {
            StreakDetail(d.first, d.second)
        } else if (vm.habits.isEmpty()) {
            Empty("No habits to track yet.")
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(vm.habits.toList(), key = { it.id }) { h -> HistoryCard(h) { hh, s -> detail = hh to s } }
            }
        }
    }
}

@Composable
private fun HistoryCard(h: Habit, onStreak: (Habit, Streak) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    var all by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val relapse = h.mode == "RELAPSE"
    val streaks = if (relapse) streaksOf(h, today) else emptyList()
    val past = streaks.filter { it.to != null }
    val big = if (relapse) (streaks.firstOrNull()?.days ?: 0) else h.done.size
    val ym = YearMonth.from(today)
    val monthDone = h.done.count { s -> runCatching { YearMonth.from(LocalDate.parse(s)) == ym }.getOrDefault(false) }
    val lastDone = h.done.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.maxByOrNull { it.toEpochDay() }
    Column(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface.copy(alpha = look.glass))
            .border(1.dp, cs.outline.copy(alpha = .28f), shape).padding(16.dp)
    ) {
        if (h.tag.isNotBlank()) Text(h.tag.uppercase(), fontSize = 10.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
        Text(h.name, fontFamily = look.font, fontSize = 17.sp, color = cs.onSurface)
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
            Text(big.toString(), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
            Text(
                if (relapse) (if (big == 1) "  day since last relapse" else "  days since last relapse") else (if (big == 1) "  time done" else "  times done"),
                fontSize = 14.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        if (relapse) {
            if (past.isEmpty()) {
                Text("No relapses logged yet. Keep going.", fontSize = 13.sp, color = cs.onSurfaceVariant)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Earlier streaks", fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (past.size > 4) {
                        IconButton(onClick = { all = !all }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, "More streaks", tint = cs.onSurfaceVariant, modifier = Modifier.rotate(if (all) 180f else 0f))
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (if (all) past else past.take(4)).forEach { s ->
                        Text(
                            s.days.toString() + (if (s.days == 1) " day" else " days"), fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold, color = cs.onBackground,
                            modifier = Modifier.bounceClick { onStreak(h, s) }.padding(vertical = 6.dp)
                        )
                    }
                }
                Text("Current streak: tap a number to see its dates", fontSize = 11.sp, color = cs.onSurfaceVariant.copy(alpha = .7f))
            }
        } else {
            Text(
                "This month " + monthDone + (if (lastDone != null) "  ·  Last " + dFmt.format(lastDone) else ""),
                fontSize = 13.sp, color = cs.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        HistoryGraph(h)
        Spacer(Modifier.height(12.dp))
        MiniMonth(h)
    }
}

/** Visual graph inside History: streak bars for relapse habits, 12-week Mon-Sun heatmap for normal habits. */
@Composable
private fun HistoryGraph(h: Habit) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    if (h.mode == "RELAPSE") {
        val streaks = streaksOf(h, today).take(6)
        if (streaks.isEmpty()) return
        val maxD = streaks.maxOf { it.days }.coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Streak graph", fontSize = 12.sp, color = cs.onSurfaceVariant)
            streaks.forEach { s ->
                val cur = s.to == null
                val frac = (s.days.toFloat() / maxD.toFloat()).coerceIn(0.05f, 1f)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(cs.outline.copy(alpha = .16f))) {
                        Box(
                            Modifier.fillMaxWidth(frac).height(10.dp).clip(RoundedCornerShape(5.dp))
                                .background(if (cur) Clean else Clean.copy(alpha = .45f))
                        )
                    }
                    Text(
                        "${s.days}d",
                        fontSize = 11.sp,
                        fontWeight = if (cur) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (cur) Clean else cs.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
        }
    } else {
        val doneSet = remember(h.done) {
            h.done.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        }
        val thisMon = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val startMon = thisMon.minusWeeks(11)
        val last30Start = today.minusDays(29)
        val last30Done = doneSet.count { !it.isBefore(last30Start) && !it.isAfter(today) }
        val last30Sched = (0..29).count { h.scheduled(last30Start.plusDays(it.toLong())) }
        val rateText = if (last30Sched > 0) "Last 30 days: $last30Done / $last30Sched" else "Last 30 days: $last30Done done"
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("12-week graph", fontSize = 12.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(rateText, fontSize = 11.sp, color = cs.onSurfaceVariant.copy(alpha = .85f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(end = 2.dp)) {
                    letters.forEach { ch ->
                        Box(Modifier.height(10.dp), contentAlignment = Alignment.Center) {
                            Text(ch, fontSize = 7.sp, lineHeight = 8.sp, color = cs.onSurfaceVariant.copy(alpha = .65f))
                        }
                    }
                }
                for (w in 0 until 12) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (d in 0 until 7) {
                            val dt = startMon.plusDays((w * 7 + d).toLong())
                            val future = dt.isAfter(today)
                            val done = doneSet.contains(dt)
                            val sched = h.scheduled(dt)
                            val c = when {
                                future -> Color.Transparent
                                done -> cs.primary
                                sched -> cs.outline.copy(alpha = .28f)
                                else -> cs.outline.copy(alpha = .12f)
                            }
                            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
                        }
                    }
                }
            }
        }
    }
}

/** Small, box-less month preview: shows what was done (normal) or the clean run (addiction). */
@Composable
private fun MiniMonth(h: Habit) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val lead = ym.atDay(1).dayOfWeek.value - 1
    val cells: List<LocalDate?> = List(lead) { null } + List(ym.lengthOfMonth()) { ym.atDay(it + 1) }
    val rel = relapseDates(h)
    val relSet = rel.toSet()
    val relapse = h.mode == "RELAPSE"
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) + " " + ym.year,
            fontSize = 12.sp, color = cs.onSurfaceVariant
        )
        Row { letters.forEach { Text(it, Modifier.weight(1f), fontSize = 9.sp, color = cs.onSurfaceVariant.copy(alpha = .7f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        cells.chunked(7).forEach { row ->
            Row {
                row.forEach { dt ->
                    Box(Modifier.weight(1f).height(26.dp), contentAlignment = Alignment.Center) {
                        if (dt != null) {
                            val iso = dt.toString()
                            val future = dt.isAfter(today)
                            if (relapse) {
                                val isRel = relSet.contains(dt)
                                val clean = rel.isNotEmpty() && !dt.isBefore(rel.first()) && !future && !isRel
                                Box(
                                    Modifier.size(22.dp).then(if (isRel) Modifier.border(1.5.dp, Clean.copy(alpha = .8f), CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        dt.dayOfMonth.toString(), fontSize = 10.sp,
                                        fontWeight = if (isRel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (clean) Clean else if (future) cs.onSurfaceVariant.copy(alpha = .4f) else cs.onBackground
                                    )
                                }
                            } else {
                                val done = h.done.contains(iso)
                                val sched = h.scheduled(dt)
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape)
                                        .background(if (done) cs.primary else Color.Transparent)
                                        .then(if (sched && !done && !future) Modifier.border(1.dp, cs.outline, CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        dt.dayOfMonth.toString(), fontSize = 10.sp,
                                        color = if (done) cs.onPrimary else if (future) cs.onSurfaceVariant.copy(alpha = .4f) else cs.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
                repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StreakDetail(h: Habit, s: Streak) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val today = LocalDate.now()
    val end = s.to ?: today
    val rows = ArrayList<Pair<String, Long>>()
    val startYm = YearMonth.from(s.from)
    val endYm = YearMonth.from(end)
    var cur = startYm
    while (!cur.isAfter(endYm)) {
        val st = if (cur == startYm) s.from else cur.atDay(1)
        val en = if (cur == endYm) end else cur.atEndOfMonth()
        rows.add(cur.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) + " " + cur.year to (ChronoUnit.DAYS.between(st, en) + 1))
        cur = cur.plusMonths(1)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(h.name, fontFamily = look.font, fontSize = 17.sp, color = cs.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(s.days.toString(), fontSize = 56.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
            Text(if (s.days == 1) "  day" else "  days", fontSize = 16.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
        }
        Text("From  " + dFmt.format(s.from), fontSize = 16.sp, color = cs.onBackground)
        Text(if (s.to != null) "To  " + dFmt.format(s.to) else "Still going  ·  until today, " + dFmt.format(today), fontSize = 16.sp, color = cs.onBackground)
        Spacer(Modifier.height(14.dp))
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(r.first, Modifier.weight(1f), fontSize = 15.sp, color = cs.onSurfaceVariant)
                Text(r.second.toString() + (if (r.second == 1L) " day" else " days"), fontSize = 15.sp, color = cs.onBackground)
            }
        }
    }
}
