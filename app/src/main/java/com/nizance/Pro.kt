@file:OptIn(ExperimentalMaterial3Api::class)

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dayFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

/** Pro-ier mode: dedicated Prior (to-do) lists and Pro-ier (long-term goal) lists for the desk topic. */
@Composable
fun ProPane(vm: VM, topic: Long, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val list = vm.tasks.filter { it.topic == topic }
    val prior = list.filter { it.kind == "PRIOR" }
    val goals = list.filter { it.kind == "PROIER" }
    if (list.isEmpty()) {
        Box(modifier.padding(24.dp), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(look.radius)
            Column(
                Modifier.fillMaxWidth().clip(shape).background(cs.surface.copy(alpha = look.glass))
                    .border(1.dp, cs.outline.copy(alpha = .3f), shape).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Create a Prior or Pro-ier", fontFamily = look.font, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Prior: a to-do checklist.\nPro-ier: a long-term goal built from minor goals.",
                    fontSize = 13.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Prior", false) { vm.addTask(topic, "PRIOR") }
                    Pill("Pro-ier", false) { vm.addTask(topic, "PROIER") }
                }
            }
        }
    } else {
        LazyColumn(
            modifier, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (prior.isNotEmpty()) item(key = "label-prior") { TaskLabel("PRIOR") }
            items(prior, key = { it.id }) { TaskCard(vm, it) }
            if (goals.isNotEmpty()) item(key = "label-proier") { TaskLabel("PRO-IER") }
            items(goals, key = { it.id }) { TaskCard(vm, it) }
        }
    }
}

@Composable
private fun TaskLabel(t: String) {
    Text(t, fontSize = 12.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
}

@Composable
fun TaskCard(vm: VM, t: TaskList) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    var menu by remember { mutableStateOf(false) }
    var datePick by remember { mutableStateOf(false) }
    val real = t.items.filter { it.text.isNotBlank() }
    val done = real.count { it.done }
    val goal = t.kind == "PROIER"
    Column(
        Modifier.fillMaxWidth().clip(shape).background(cs.surface.copy(alpha = look.glass))
            .border(1.dp, cs.outline.copy(alpha = .28f), shape)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Field(
                t.title, { vm.updateTask(t.copy(title = it)) }, if (goal) "Goal" else "Prior list",
                TextStyle(color = cs.onSurface, fontSize = 18.sp, fontFamily = look.font, fontWeight = FontWeight.Medium),
                Modifier.weight(1f), singleLine = true
            )
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, null, tint = cs.onSurfaceVariant) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; vm.deleteTask(t.id) })
                }
            }
        }
        if (goal) {
            val dl = ((t.target - System.currentTimeMillis()) / 86_400_000L).toInt()
            val label = if (t.target > 0) {
                "Target: " + dayFmt.format(Date(t.target)) + "  ·  " + (if (dl > 0) "$dl days left" else if (dl == 0) "today" else "overdue")
            } else "Set a target date"
            Row(Modifier.padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.bounceClick { datePick = true }.padding(vertical = 6.dp))
                Spacer(Modifier.weight(1f))
                Text("$done / ${real.size}", fontSize = 13.sp, color = cs.onSurfaceVariant)
            }
            LinearProgressIndicator(
                progress = { if (real.isEmpty()) 0f else done.toFloat() / real.size },
                modifier = Modifier.fillMaxWidth().padding(end = 10.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = cs.primary, trackColor = cs.onSurface.copy(alpha = .12f)
            )
            Spacer(Modifier.height(6.dp))
        } else if (real.isNotEmpty()) {
            Text("$done / ${real.size}", fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }
        Checklist(t.items.toBody()) { b -> vm.updateTask(t.copy(items = b.toItems())) }
    }
    if (datePick) {
        val st = rememberDatePickerState(initialSelectedDateMillis = if (t.target > 0) t.target else null)
        DatePickerDialog(
            onDismissRequest = { datePick = false },
            confirmButton = { TextButton(onClick = { vm.updateTask(t.copy(target = st.selectedDateMillis ?: 0L)); datePick = false }) { Text("Set") } },
            dismissButton = { TextButton(onClick = { vm.updateTask(t.copy(target = 0L)); datePick = false }) { Text("Clear") } }
        ) { DatePicker(state = st) }
    }
}
