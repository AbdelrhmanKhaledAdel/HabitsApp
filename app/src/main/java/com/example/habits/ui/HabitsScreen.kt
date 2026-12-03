package com.example.habits.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.habits.HabitUi
import com.example.habits.HabitsViewModel
import com.example.habits.data.Habit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(vm: HabitsViewModel) {
    val items by vm.items.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Habit?>(null) }
    val doneCount = items.count { it.done }

    Scaffold(
        topBar = { TopAppBar(title = { Text("عاداتي 🌱", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, null) }, text = { Text("عادة جديدة") })
        }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("إنجاز النهاردة: $doneCount من ${items.size}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { if (items.isEmpty()) 0f else doneCount / items.size.toFloat() },
                            modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            items(items, key = { it.habit.id }) { HabitCard(it, vm::change) { toDelete = it.habit } }
        }
    }

    if (showAdd) AddHabitDialog(onDismiss = { showAdd = false }) { vm.add(it); showAdd = false }

    toDelete?.let { h ->
        AlertDialog(onDismissRequest = { toDelete = null },
            title = { Text("حذف \"${h.name}\"؟") },
            text = { Text("هيتم حذف العادة وكل سجلها.") },
            confirmButton = { TextButton(onClick = { vm.delete(h); toDelete = null }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("إلغاء") } })
    }
}

@Composable
private fun HabitCard(ui: HabitUi, onChange: (Habit, Int) -> Unit, onDelete: () -> Unit) {
    val h = ui.habit
    Card(Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (ui.done) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(h.emoji, fontSize = 30.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("${ui.todayCount}/${h.targetPerDay} ${h.unit}" +
                    if (ui.streak > 0) "  •  🔥 ${ui.streak} يوم" else "",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (h.targetPerDay > 1)
                IconButton(onClick = { onChange(h, -1) }) { Icon(Icons.Default.Remove, "نقص") }
            if (h.targetPerDay == 1) {
                Checkbox(checked = ui.done, onCheckedChange = { onChange(h, if (it) 1 else -1) })
            } else {
                IconButton(onClick = { onChange(h, 1) }) { Icon(Icons.Default.Add, "زود") }
            }
            if (!h.isDefault)
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "حذف") }
        }
    }
}

@Composable
private fun AddHabitDialog(onDismiss: () -> Unit, onSave: (Habit) -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("⭐") }
    var target by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("مرة") }
    var time by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عادة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم العادة") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(emoji, { emoji = it.take(4) }, label = { Text("أيقونة") },
                        modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(target, { target = it.filter(Char::isDigit).take(3) },
                        label = { Text("الهدف يوميًا") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(unit, { unit = it }, label = { Text("الوحدة (كوب، دقيقة...)") }, singleLine = true)
                OutlinedButton(onClick = {
                    TimePickerDialog(ctx, { _, h, m -> time = h to m }, 9, 0, false).show()
                }) {
                    Icon(Icons.Default.Alarm, null); Spacer(Modifier.width(6.dp))
                    Text(time?.let { "تذكير: %02d:%02d".format(it.first, it.second) } ?: "إضافة تذكير (اختياري)")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave(Habit(name = name.trim(), emoji = emoji.ifBlank { "⭐" }, category = "مخصصة",
                    targetPerDay = target.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    unit = unit.ifBlank { "مرة" },
                    reminderHour = time?.first, reminderMinute = time?.second))
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
