package com.nizance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val calDow = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val calDayFmt = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())
private val calGreen = Color(0xFF8CCB8F)
private val calAmber = Color(0xFFE8B464)

@Composable
fun CalendarPane(
    vm: VM,
    folders: List<Folder>,
    notes: List<Note>,
    selectedDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    onNote: (Note) -> Unit,
    onOpenHabits: () -> Unit,
    onOpenTask: (Long) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val today = LocalDate.now()
    var monthOffset by remember { mutableIntStateOf(0) }
    var filter by remember { mutableIntStateOf(0) } // 0 All, 1 Habits, 2 Tasks, 3 Notes

    val ym = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val title = ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + ym.year
    val zone = ZoneId.systemDefault()
    val folderNames = remember(folders) { folders.associate { it.id to it.name } }
    val habitsList = vm.habits.toList()
    val tasksList = vm.tasks.toList()

    val notesByDay = remember(notes) {
        notes.groupBy { Instant.ofEpochMilli(it.created).atZone(zone).toLocalDate() }
    }
    val tasksByDay = remember(tasksList) {
        tasksList.filter { it.target > 0L }.groupBy {
            Instant.ofEpochMilli(it.target).atZone(ZoneOffset.UTC).toLocalDate()
        }
    }
    val doneDatesByHabit = remember(habitsList) {
        habitsList.filter { it.mode != "RELAPSE" }.associate { h ->
            h.id to h.done.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        }
    }
    val relDatesByHabit = remember(habitsList) {
        habitsList.filter { it.mode == "RELAPSE" }.associate { h ->
            h.id to relapseDates(h).toSet()
        }
    }

    val doneDays = remember(doneDatesByHabit) {
        HashSet<LocalDate>().apply { doneDatesByHabit.values.forEach { addAll(it) } }
    }
    val relDays = remember(relDatesByHabit) {
        HashSet<LocalDate>().apply { relDatesByHabit.values.forEach { addAll(it) } }
    }

    // Month summary counts
    val monthDoneCount = remember(doneDatesByHabit, ym) {
        doneDatesByHabit.values.sumOf { set -> set.count { YearMonth.from(it) == ym } }
    }
    val monthRelCount = remember(relDatesByHabit, ym) {
        relDatesByHabit.values.sumOf { set -> set.count { YearMonth.from(it) == ym } }
    }
    val monthTaskCount = remember(tasksByDay, ym) {
        tasksByDay.entries.filter { YearMonth.from(it.key) == ym }.sumOf { it.value.size }
    }
    val monthNoteCount = remember(notesByDay, ym) {
        notesByDay.entries.filter { YearMonth.from(it.key) == ym }.sumOf { it.value.size }
    }

    // Monday = 0 ... Sunday = 6
    val lead = ym.atDay(1).dayOfWeek.value - 1
    val rawCells: List<LocalDate?> = List(lead) { null } + List(ym.lengthOfMonth()) { ym.atDay(it + 1) }
    val pad = (7 - (rawCells.size % 7)) % 7
    val cells = rawCells + List(pad) { null }

    // Entries for the selected day
    val dayNotes = notesByDay[selectedDay].orEmpty()
    val dayTasks = tasksByDay[selectedDay].orEmpty()
    val dayNormalHabits = habitsList.filter { h ->
        h.mode != "RELAPSE" && (h.scheduled(selectedDay) || doneDatesByHabit[h.id]?.contains(selectedDay) == true)
    }
    val dayRelHabits = habitsList.filter { h ->
        h.mode == "RELAPSE" && relDatesByHabit[h.id]?.contains(selectedDay) == true
    }

    val showHabits = filter == 0 || filter == 1
    val showTasks = filter == 0 || filter == 2
    val showNotes = filter == 0 || filter == 3
    val hasAny = (showHabits && (dayNormalHabits.isNotEmpty() || dayRelHabits.isNotEmpty())) ||
        (showTasks && dayTasks.isNotEmpty()) ||
        (showNotes && dayNotes.isNotEmpty())

    val cardShape = RoundedCornerShape(look.radius)
    val rowShape = RoundedCornerShape(14.dp)

    Column(Modifier.fillMaxSize().topInset()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Calendar", Modifier.weight(1f), fontFamily = titleFont(), fontSize = 26.sp, fontWeight = FontWeight.Medium)
            if (selectedDay != today || monthOffset != 0) {
                Pill("Today", false) {
                    monthOffset = 0
                    onSelectDay(today)
                }
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "grid") {
                Column(
                    Modifier.fillMaxWidth()
                        .clip(cardShape)
                        .background(cs.surface.copy(alpha = look.glass))
                        .border(1.dp, cs.outline.copy(alpha = .28f), cardShape)
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { monthOffset -= 1 }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = cs.onSurfaceVariant)
                        }
                        Text(
                            title,
                            Modifier.weight(1f),
                            fontFamily = look.font,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onBackground,
                            textAlign = TextAlign.Center
                        )
                        IconButton(onClick = { monthOffset += 1 }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month", tint = cs.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                        calDow.forEach { lbl ->
                            Text(
                                lbl,
                                Modifier.weight(1f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurfaceVariant.copy(alpha = .75f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        cells.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                week.forEach { dt ->
                                    if (dt == null) {
                                        Spacer(Modifier.weight(1f).height(46.dp))
                                    } else {
                                        val isToday = dt == today
                                        val isSel = dt == selectedDay
                                        val hasDone = doneDays.contains(dt)
                                        val hasRel = relDays.contains(dt)
                                        val hasTask = tasksByDay.containsKey(dt)
                                        val hasNote = notesByDay.containsKey(dt)
                                        val cellShape = RoundedCornerShape(12.dp)
                                        Box(
                                            Modifier.weight(1f).height(46.dp)
                                                .clip(cellShape)
                                                .background(if (isSel) cs.primary.copy(alpha = .24f) else Color.Transparent)
                                                .then(
                                                    when {
                                                        isSel -> Modifier.border(1.5.dp, cs.primary, cellShape)
                                                        isToday -> Modifier.border(1.dp, cs.outline, cellShape)
                                                        else -> Modifier
                                                    }
                                                )
                                                .bounceClick { onSelectDay(dt) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                            ) {
                                                Text(
                                                    dt.dayOfMonth.toString(),
                                                    fontSize = 14.sp,
                                                    lineHeight = 16.sp,
                                                    fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                                    color = when {
                                                        isSel || isToday -> cs.onBackground
                                                        dt.isAfter(today) -> cs.onSurfaceVariant.copy(alpha = .65f)
                                                        else -> cs.onSurface
                                                    },
                                                    maxLines = 1
                                                )
                                                Row(
                                                    Modifier.height(6.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (hasDone) Box(Modifier.size(5.dp).clip(CircleShape).background(cs.primary))
                                                    if (hasRel) Box(Modifier.size(5.dp).clip(CircleShape).background(calGreen))
                                                    if (hasTask) Box(Modifier.size(5.dp).clip(CircleShape).background(calAmber))
                                                    if (hasNote) Box(Modifier.size(5.dp).clip(CircleShape).background(cs.onSurfaceVariant))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "$monthDoneCount done  ·  $monthRelCount relapses  ·  $monthTaskCount tasks  ·  $monthNoteCount notes",
                        fontSize = 11.sp,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "legend") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalDotLegend(cs.primary, "Habit")
                    CalDotLegend(calGreen, "Relapse")
                    CalDotLegend(calAmber, "Task")
                    CalDotLegend(cs.onSurfaceVariant, "Note")
                }
            }

            item(key = "filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val opts = listOf("All", "Habits", "Tasks", "Notes")
                    items(opts.size) { idx ->
                        Pill(opts[idx], filter == idx) { filter = idx }
                    }
                }
            }

            item(key = "dayHead") {
                Text(
                    calDayFmt.format(selectedDay),
                    fontFamily = look.font,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onBackground,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }

            if (!hasAny) {
                item(key = "empty") {
                    Box(
                        Modifier.fillMaxWidth().clip(rowShape)
                            .background(cs.surface.copy(alpha = look.glass * .7f))
                            .border(1.dp, cs.outline.copy(alpha = .2f), rowShape)
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Nothing logged for this day.",
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            if (showHabits && dayNormalHabits.isNotEmpty()) {
                item(key = "hLabel") {
                    Text("HABITS", fontSize = 11.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                }
                items(dayNormalHabits, key = { "hn_${it.id}" }) { h ->
                    val iso = selectedDay.toString()
                    val done = doneDatesByHabit[h.id]?.contains(selectedDay) == true
                    val future = selectedDay.isAfter(today)
                    Row(
                        Modifier.fillMaxWidth().clip(rowShape)
                            .background(cs.surface.copy(alpha = look.glass))
                            .border(1.dp, cs.outline.copy(alpha = .24f), rowShape)
                            .then(if (!future) Modifier.bounceClick { vm.toggleHabitDay(h.id, iso) } else Modifier)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                                .background(if (done) cs.primary else Color.Transparent)
                                .border(1.5.dp, cs.primary.copy(alpha = if (future) .35f else 1f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) Icon(Icons.Filled.Check, "Done", tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(h.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                buildString {
                                    if (h.tag.isNotBlank()) append(h.tag).append(" · ")
                                    append(if (done) "Done" else if (future) "Scheduled" else "Tap to mark done")
                                },
                                fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (showHabits && dayRelHabits.isNotEmpty()) {
                if (dayNormalHabits.isEmpty()) {
                    item(key = "hrLabel") {
                        Text("HABITS", fontSize = 11.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                    }
                }
                items(dayRelHabits, key = { "hr_${it.id}" }) { h ->
                    val isStart = relapseDates(h).firstOrNull() == selectedDay
                    Row(
                        Modifier.fillMaxWidth().clip(rowShape)
                            .background(calGreen.copy(alpha = .12f))
                            .border(1.dp, calGreen.copy(alpha = .5f), rowShape)
                            .bounceClick { onOpenHabits() }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Flag, null, tint = calGreen, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(h.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (isStart) "Tracking started" else "Relapse logged · tap to open Habits",
                                fontSize = 12.sp, color = calGreen, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (showTasks && dayTasks.isNotEmpty()) {
                item(key = "tLabel") {
                    Text("TASKS", fontSize = 11.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                }
                items(dayTasks, key = { "tk_${it.id}" }) { t ->
                    val doneC = t.items.count { it.done && it.text.isNotBlank() }
                    val totC = t.items.count { it.text.isNotBlank() }
                    val topicName = folderNames[t.topic]
                    Row(
                        Modifier.fillMaxWidth().clip(rowShape)
                            .background(cs.surface.copy(alpha = look.glass))
                            .border(1.dp, calAmber.copy(alpha = .45f), rowShape)
                            .bounceClick { onOpenTask(t.topic) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.CheckBox, null, tint = calAmber, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                t.title.ifBlank { if (t.kind == "PROIER") "Untitled Pro-ier" else "Untitled Prior" },
                                fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildString {
                                    append(if (t.kind == "PROIER") "Pro-ier" else "Prior")
                                    if (topicName != null) append(" · ").append(topicName)
                                    if (totC > 0) append(" · ").append(doneC).append("/").append(totC).append(" done")
                                },
                                fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (showNotes && dayNotes.isNotEmpty()) {
                item(key = "nLabel") {
                    Text("NOTES", fontSize = 11.sp, letterSpacing = .8.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                }
                items(dayNotes, key = { "nt_${it.id}" }) { n ->
                    val folderName = n.folderId?.let { folderNames[it] }
                    val snippet = if (n.isList) {
                        n.body.toItems().firstOrNull { it.text.isNotBlank() }?.text.orEmpty()
                    } else {
                        (n.sectionList() + n.body).firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(rowShape)
                            .background(cs.surface.copy(alpha = look.glass))
                            .border(1.dp, cs.outline.copy(alpha = .24f), rowShape)
                            .bounceClick { onNote(n) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Description, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                n.title.ifBlank { snippet.ifBlank { "Untitled" } },
                                fontFamily = look.font,
                                fontSize = 15.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildString {
                                    if (folderName != null) append(folderName)
                                    if (n.title.isNotBlank() && snippet.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(snippet.replace('\n', ' ').take(60))
                                    }
                                    if (isEmpty()) append("Note")
                                },
                                fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalDotLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
