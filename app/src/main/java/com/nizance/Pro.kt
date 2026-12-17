@file:OptIn(ExperimentalMaterial3Api::class)

package com.nizance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dayFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

private fun noteLabel(n: Note): String =
    n.title.ifBlank { (n.sectionList() + n.body).joinToString(" ").trim().take(40).ifBlank { "Untitled" } }

/** Pro-ier mode: dedicated Prior (to-do) lists and Pro-ier (long-term goal) lists for the desk topic. */
@Composable
fun ProPane(vm: VM, topic: Long, modifier: Modifier, notes: List<Note>, onNote: (Note) -> Unit) {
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
            items(prior, key = { it.id }) { TaskCard(vm, it, notes, onNote) }
            if (goals.isNotEmpty()) item(key = "label-proier") { TaskLabel("PRO-IER") }
            items(goals, key = { it.id }) { TaskCard(vm, it, notes, onNote) }
        }
    }
}

@Composable
private fun TaskLabel(t: String) {
    Text(t, fontSize = 12.sp, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
}

@Composable
fun TaskCard(vm: VM, t: TaskList, notes: List<Note>, onNote: (Note) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.radius)
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var addMenu by remember { mutableStateOf(false) }
    var attach by remember { mutableStateOf(false) }
    var datePick by remember { mutableStateOf(false) }
    var pickFor by remember { mutableStateOf(0L) }
    var viewer by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        val nid = pickFor
        if (uris.isNotEmpty() && nid != 0L) {
            scope.launch {
                val added = vm.importImages(uris)
                vm.editTask(t.id) { cur -> cur.copy(notes = cur.notes.map { if (it.id == nid) it.copy(images = it.images + added) else it }) }
            }
        }
    }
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
            // small, quiet "+": type a note right here, or attach one you already have
            Box {
                IconButton(onClick = { addMenu = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.Add, "Attach a note", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Write a note") },
                        onClick = {
                            addMenu = false
                            vm.editTask(t.id) { cur -> cur.copy(notes = cur.notes + TNote(System.currentTimeMillis(), "", emptyList())) }
                        }
                    )
                    DropdownMenuItem(text = { Text("Attach an existing note…") }, onClick = { addMenu = false; attach = true })
                }
            }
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

        // notes typed straight into the task (with tiny photo previews)
        t.notes.forEach { tn ->
            key(tn.id) {
                Column(Modifier.padding(top = 6.dp, end = 10.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 9.dp, end = 8.dp).size(5.dp).clip(CircleShape).background(cs.onSurfaceVariant.copy(alpha = .6f)))
                        Field(
                            tn.text,
                            { v -> vm.editTask(t.id) { cur -> cur.copy(notes = cur.notes.map { if (it.id == tn.id) it.copy(text = v) else it }) } },
                            "Note…", TextStyle(color = cs.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp), Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { pickFor = tn.id; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.size(28.dp)
                        ) { Icon(Icons.Filled.AddPhotoAlternate, "Add photo", tint = cs.onSurfaceVariant.copy(alpha = .7f), modifier = Modifier.size(16.dp)) }
                        IconButton(
                            onClick = {
                                tn.images.forEach { File(it).delete(); File(it.removeSuffix(".jpg") + "_t.jpg").delete() }
                                vm.editTask(t.id) { cur -> cur.copy(notes = cur.notes.filter { it.id != tn.id }) }
                            },
                            modifier = Modifier.size(28.dp)
                        ) { Icon(Icons.Filled.Close, "Remove note", tint = cs.onSurfaceVariant.copy(alpha = .7f), modifier = Modifier.size(16.dp)) }
                    }
                    if (tn.images.isNotEmpty()) {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()).padding(start = 13.dp, top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            tn.images.forEachIndexed { idx, p ->
                                AsyncImage(
                                    model = File(thumbOf(p)), contentDescription = null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).clickable { viewer = tn.images to idx }
                                )
                            }
                        }
                    }
                }
            }
        }
        // existing notes attached to this task
        t.linked.forEach { lid ->
            val ln = notes.firstOrNull { it.id == lid }
            if (ln != null) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp, end = 4.dp).bounceClick { onNote(ln) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val img = ln.imageList.firstOrNull()
                    if (img != null) {
                        AsyncImage(
                            model = File(thumbOf(img)), contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(
                        noteLabel(ln), Modifier.weight(1f), fontSize = 14.sp, color = cs.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = { vm.editTask(t.id) { cur -> cur.copy(linked = cur.linked.filter { it != lid }) } },
                        modifier = Modifier.size(28.dp)
                    ) { Icon(Icons.Filled.Close, "Detach", tint = cs.onSurfaceVariant.copy(alpha = .7f), modifier = Modifier.size(16.dp)) }
                }
            }
        }
    }
    viewer?.let { v -> PhotoViewer(v.first, v.second) { viewer = null } }
    if (attach) {
        val avail = notes.filter { !t.linked.contains(it.id) }.take(40)
        AlertDialog(
            onDismissRequest = { attach = false },
            title = { Text("Attach a note") },
            text = {
                if (avail.isEmpty()) {
                    Text("No notes to attach yet.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(avail, key = { it.id }) { n ->
                            Text(
                                noteLabel(n),
                                Modifier.fillMaxWidth()
                                    .clickable { vm.editTask(t.id) { cur -> cur.copy(linked = cur.linked + n.id) }; attach = false }
                                    .padding(vertical = 12.dp),
                                fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { attach = false }) { Text("Cancel") } }
        )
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
