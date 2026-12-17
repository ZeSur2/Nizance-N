@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.nizance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

private val longFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
private val shortFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val dowLetters = listOf("M", "T", "W", "T", "F", "S", "S")
private val dowNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val Green = Color(0xFF8CCB8F)

private fun Habit.scheduled(d: LocalDate): Boolean =
    if (period == "WEEK") days.contains(d.dayOfWeek.value) else days.contains(d.dayOfMonth)

@Composable
fun HabitsPane(vm: VM, onEdit: (Habit) -> Unit) {
    Column(Modifier.fillMaxSize().topInset()) {
        Text(
            "Habits", fontFamily = titleFont(), fontSize = 26.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
        if (vm.habits.isEmpty()) {
            Empty("No habits yet.\nTap + to add one\n(e.g. Vitamin D3 · weekly).")
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 150.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(vm.habits.toList(), key = { it.id }) { h -> HabitCard(vm, h, onEdit) }
            }
        }
    }
}

@Composable
fun HabitCard(vm: VM, h: Habit, onEdit: (Habit) -> Unit) {
    if (h.mode == "RELAPSE") RelapseCard(vm, h, onEdit) else NormalHabitCard(vm, h, onEdit)
}

/** Small tag label (like a note's short title) + name + menu. */
@Composable
private fun HabitTop(h: Habit, vm: VM, onEdit: (Habit) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    var menu by remember { mutableStateOf(false) }
    Column {
        if (h.tag.isNotBlank()) {
            Text(h.tag.uppercase(), fontSize = 10.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(h.name, fontFamily = look.font, fontSize = 19.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, modifier = Modifier.weight(1f))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, null, tint = cs.onSurfaceVariant) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; onEdit(h) })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; vm.deleteHabit(h.id) })
                }
            }
        }
    }
}

@Composable
private fun NormalHabitCard(vm: VM, h: Habit, onEdit: (Habit) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    var offset by remember { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val weekly = h.period == "WEEK"

    val dates: List<LocalDate>
    val title: String
    if (weekly) {
        val start = today.minusDays((today.dayOfWeek.value - 1).toLong()).plusWeeks(offset.toLong())
        dates = List(7) { start.plusDays(it.toLong()) }
        title = shortFmt.format(dates.first()) + " – " + shortFmt.format(dates.last())
    } else {
        val ym = YearMonth.from(today).plusMonths(offset.toLong())
        dates = List(ym.lengthOfMonth()) { ym.atDay(it + 1) }
        title = ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) + " " + ym.year
    }

    val last = h.done.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.maxByOrNull { it.toEpochDay() }
    val next = (0..400).map { today.plusDays(it.toLong()) }.firstOrNull { h.scheduled(it) && !h.done.contains(it.toString()) }
    val lastText = if (last == null) "Not done yet" else {
        val ago = ChronoUnit.DAYS.between(last, today)
        "Last: " + longFmt.format(last) + "  ·  " + (if (ago <= 0L) "today" else if (ago == 1L) "yesterday" else "$ago days ago")
    }
    val dueToday = next != null && next == today
    val nextText = if (next == null) "" else if (dueToday) "Due today" else "Next: " + dowNames[next.dayOfWeek.value - 1] + " " + shortFmt.format(next)

    val bw = if (weekly) 42.dp else 46.dp
    val sc = rememberScrollState()
    val stepPx = with(LocalDensity.current) { (bw + 6.dp).toPx() }
    LaunchedEffect(offset, h.period) {
        if (!weekly && offset == 0) sc.scrollTo(((today.dayOfMonth - 3).coerceAtLeast(0) * stepPx).roundToInt())
    }

    Column(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface.copy(alpha = look.glass))
            .border(1.dp, cs.outline.copy(alpha = .28f), shape)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 14.dp)
    ) {
        HabitTop(h, vm, onEdit)
        Text(lastText, fontSize = 13.sp, color = cs.onSurfaceVariant)
        if (nextText.isNotEmpty()) {
            Text(
                nextText, fontSize = 13.sp, fontWeight = if (dueToday) FontWeight.SemiBold else FontWeight.Normal,
                color = if (dueToday) cs.onBackground else cs.onSurfaceVariant
            )
        }
        Row(Modifier.padding(top = 6.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { offset -= 1 }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous", tint = cs.onSurfaceVariant)
            }
            Text(title, Modifier.weight(1f), fontSize = 14.sp, color = cs.onBackground, textAlign = TextAlign.Center)
            IconButton(onClick = { offset += 1 }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next", tint = cs.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(sc), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dates.forEach { dt ->
                val sched = h.scheduled(dt)
                val iso = dt.toString()
                val done = h.done.contains(iso)
                val future = dt.isAfter(today)
                val isToday = dt == today
                Column(Modifier.width(bw), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(
                        Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (sched) cs.primary.copy(alpha = .22f) else Color.Transparent)
                            .then(
                                if (sched) Modifier.border(1.5.dp, cs.primary, RoundedCornerShape(12.dp))
                                else if (isToday) Modifier.border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                                else Modifier
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        Text(dowLetters[dt.dayOfWeek.value - 1], fontSize = 10.sp, color = cs.onSurfaceVariant)
                        Text(
                            dt.dayOfMonth.toString(), fontSize = 17.sp,
                            fontWeight = if (sched || isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (sched || isToday) cs.onBackground else cs.onSurfaceVariant
                        )
                    }
                    if (sched) {
                        val box = RoundedCornerShape(10.dp)
                        Box(
                            Modifier.fillMaxWidth().height(44.dp).clip(box)
                                .background(if (done) cs.primary else Color.Transparent)
                                .border(1.5.dp, cs.primary.copy(alpha = if (future) .3f else 1f), box)
                                .then(if (!future) Modifier.bounceClick { vm.toggleHabitDay(h.id, iso) } else Modifier),
                            contentAlignment = Alignment.Center
                        ) { if (done) Icon(Icons.Filled.Check, "Done", tint = cs.onPrimary) }
                    } else {
                        Spacer(Modifier.height(44.dp))
                    }
                }
            }
        }
    }
}

/** Addiction / bad-habit mode: days since the last relapse, drawn as a connected streak line. */
@Composable
private fun RelapseCard(vm: VM, h: Habit, onEdit: (Habit) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    var offset by remember { mutableIntStateOf(0) }
    val today = LocalDate.now()
    val rel = h.relapses.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sortedBy { it.toEpochDay() }
    val relSet = rel.toSet()
    val last = rel.lastOrNull()
    val cur = if (last == null) 0 else ChronoUnit.DAYS.between(last, today).toInt().coerceAtLeast(0)
    var best = cur
    for (k in 1 until rel.size) best = maxOf(best, ChronoUnit.DAYS.between(rel[k - 1], rel[k]).toInt())

    val ym = YearMonth.from(today).plusMonths(offset.toLong())
    val mStart = ym.atDay(1)
    val mEnd = ym.atEndOfMonth()
    val endDisp = if (offset == 0) today else mEnd
    val dates: List<LocalDate> = run {
        val anyBefore = rel.any { !it.isAfter(endDisp) }
        if (!anyBefore || offset > 0) emptyList() else {
            val firstInMonth = rel.firstOrNull { !it.isBefore(mStart) && !it.isAfter(endDisp) }
            val start = firstInMonth ?: mStart            // streak flowing in from an earlier month -> from day 1
            var end = endDisp
            if (ChronoUnit.DAYS.between(start, end) < 6) {  // always show at least 7 days
                val cap = start.plusDays(6)
                end = if (cap.isAfter(mEnd)) mEnd else cap
            }
            List((ChronoUnit.DAYS.between(start, end) + 1).toInt()) { start.plusDays(it.toLong()) }
        }
    }
    val title = ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) + " " + ym.year

    Column(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface.copy(alpha = look.glass))
            .border(1.dp, cs.outline.copy(alpha = .28f), shape)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 14.dp)
    ) {
        HabitTop(h, vm, onEdit)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(cur.toString(), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = cs.onBackground)
            Text(if (cur == 1) "  day" else "  days", fontSize = 14.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp))
        }
        Text(
            "Best " + best + (if (best == 1) " day" else " days") + "  ·  Relapses " + rel.size +
                (if (last != null) "  ·  Last " + longFmt.format(last) else ""),
            fontSize = 12.sp, color = cs.onSurfaceVariant
        )
        Row(Modifier.padding(top = 6.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { offset -= 1 }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = cs.onSurfaceVariant)
            }
            Text(title, Modifier.weight(1f), fontSize = 14.sp, color = cs.onBackground, textAlign = TextAlign.Center)
            IconButton(onClick = { offset += 1 }, enabled = offset < 0, modifier = Modifier.size(36.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month", tint = cs.onSurfaceVariant.copy(alpha = if (offset < 0) 1f else .3f))
            }
        }
        Spacer(Modifier.height(6.dp))
        if (dates.isEmpty()) {
            Text("Nothing logged in this month.", fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            Column(Modifier.padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dates.chunked(7).forEach { row ->
                    Row {
                        row.forEach { dt ->
                            val iso = dt.toString()
                            val isRel = relSet.contains(dt)
                            val future = dt.isAfter(today)
                            val isToday = dt == today
                            val prev = rel.lastOrNull { !it.isAfter(dt) }
                            val showLine = rel.isNotEmpty() && !dt.isBefore(rel.first()) && !future
                            val activeStreak = prev != null && prev == last
                            val box = RoundedCornerShape(10.dp)
                            Column(Modifier.weight(1f)) {
                                Box(
                                    Modifier.padding(horizontal = 3.dp).fillMaxWidth().height(46.dp).clip(box)
                                        .background(if (isRel) Green.copy(alpha = .14f) else Color.Transparent)
                                        .then(
                                            if (isRel) Modifier.border(1.5.dp, Green.copy(alpha = .75f), box)
                                            else if (isToday) Modifier.border(1.dp, cs.outline, box)
                                            else Modifier
                                        )
                                        .then(if (!future) Modifier.bounceClick { vm.toggleRelapse(h.id, iso) } else Modifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(dowLetters[dt.dayOfWeek.value - 1], fontSize = 9.sp, color = cs.onSurfaceVariant)
                                        Text(
                                            dt.dayOfMonth.toString(), fontSize = 16.sp,
                                            fontWeight = if (isRel || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (future) cs.onSurfaceVariant.copy(alpha = .5f) else cs.onBackground
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                // the line runs under consecutive boxes, so a streak reads as one connected bar
                                Box(
                                    Modifier.fillMaxWidth().height(3.dp)
                                        .background(if (showLine) Green.copy(alpha = if (activeStreak) .75f else .35f) else Color.Transparent)
                                )
                            }
                        }
                        repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Text(
                "Tap a day to log a relapse · tap it again to undo", fontSize = 11.sp,
                color = cs.onSurfaceVariant.copy(alpha = .7f), modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun DayChip(label: String, on: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.bounceClick(onClick = onClick).clip(shape)
            .background(if (on) cs.primary.copy(alpha = .25f) else cs.surface)
            .border(1.dp, if (on) cs.primary else cs.outline.copy(alpha = .4f), shape)
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) { Text(label, fontSize = 14.sp, color = if (on) cs.onBackground else cs.onSurfaceVariant) }
}

@Composable
fun HabitDialog(initial: Habit?, onDismiss: () -> Unit, onSave: (Habit) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var tag by remember { mutableStateOf(initial?.tag ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var period by remember { mutableStateOf(initial?.period ?: "WEEK") }
    var days by remember { mutableStateOf(initial?.days ?: emptyList<Int>()) }
    var startDate by remember { mutableStateOf<LocalDate?>(null) }
    var picking by remember { mutableStateOf(false) }
    val tagKey = tag.trim().lowercase()
    val relapse = tagKey == "addiction" || tagKey == "bad habit"
    val existingRelapse = initial?.mode == "RELAPSE" && relapse
    val suggestions = if (tagKey.isEmpty()) emptyList() else listOf("Addiction", "Bad habit").filter { it.lowercase().startsWith(tagKey) && it.lowercase() != tagKey }
    val todayD = LocalDate.now()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New habit" else "Edit habit") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(
                    tag, { tag = it }, "Short title · tag",
                    TextStyle(color = cs.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                    Modifier.fillMaxWidth(), singleLine = true
                )
                if (suggestions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { s -> DayChip(s, false) { tag = s } }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit name") }, singleLine = true)
                if (relapse) {
                    if (!existingRelapse) {
                        Text("When was the last relapse?", fontSize = 13.sp, color = cs.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("Today", startDate == todayD) { startDate = todayD }
                            val picked = startDate != null && startDate != todayD
                            Pill(startDate?.let { sd -> if (picked) shortFmt.format(sd) else null } ?: "Pick a date", picked) { picking = true }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("Weekly", period == "WEEK") { if (period != "WEEK") { period = "WEEK"; days = emptyList() } }
                        Pill("Monthly", period == "MONTH") { if (period != "MONTH") { period = "MONTH"; days = emptyList() } }
                    }
                    Text(
                        if (period == "WEEK") "On which days of the week?" else "On which dates of the month?",
                        fontSize = 13.sp, color = cs.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val opts = if (period == "WEEK") (1..7).toList() else (1..31).toList()
                        opts.forEach { v ->
                            DayChip(if (period == "WEEK") dowNames[v - 1] else v.toString(), days.contains(v)) {
                                days = if (days.contains(v)) days - v else (days + v).sorted()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val canSave = name.isNotBlank() && (if (relapse) (existingRelapse || startDate != null) else days.isNotEmpty())
            TextButton(
                enabled = canSave,
                onClick = {
                    val rl: List<String> = if (relapse) {
                        if (existingRelapse) (initial?.relapses ?: emptyList()) else listOf((startDate ?: todayD).toString())
                    } else emptyList()
                    onSave(
                        Habit(
                            initial?.id ?: System.currentTimeMillis(), name.trim(), if (relapse) "WEEK" else period,
                            if (relapse) emptyList() else days, initial?.done ?: emptyList(),
                            tag.trim(), if (relapse) "RELAPSE" else "NORMAL", rl
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
    if (picking) {
        val nowUtc = todayD.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val yr = todayD.year
        val st = rememberDatePickerState(
            initialSelectedDateMillis = nowUtc,
            yearRange = (yr - 6)..yr,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= nowUtc
                override fun isSelectableYear(year: Int): Boolean = year <= yr
            }
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    val ms = st.selectedDateMillis
                    if (ms != null) startDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }
}
