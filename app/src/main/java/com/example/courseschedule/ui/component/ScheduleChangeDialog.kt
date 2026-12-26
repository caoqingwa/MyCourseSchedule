package com.example.courseschedule.ui.component

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.courseschedule.data.db.entity.ScheduleChange
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class AdjustmentMode(val label: String, val effect: String) {
    Reschedule("改期", "把这堂课移到选定时间。"),
    AddExtra("加一堂", "原课照常，额外安排一次补课。"),
    Stop("停课", "取消这一次课，其他周照常。")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleChangeDialog(
    initial: ScheduleChange,
    existing: Boolean,
    courseName: String,
    semesterDays: ClosedRange<LocalDate>?,
    onSave: suspend (ScheduleChange, Boolean) -> List<String>,
    onUndo: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember { mutableStateOf(LocalDate.ofEpochDay(initial.targetDay ?: initial.originalDay)) }
    var start by remember { mutableStateOf(initial.startPeriod.toString()) }
    var end by remember { mutableStateOf(initial.endPeriod.toString()) }
    var room by remember { mutableStateOf(initial.roomName.orEmpty()) }
    var mode by remember {
        mutableStateOf(when {
            initial.targetDay == null -> AdjustmentMode.Stop
            initial.keepOriginal -> AdjustmentMode.AddExtra
            else -> AdjustmentMode.Reschedule
        })
    }
    val stopped = mode == AdjustmentMode.Stop
    var saved by remember { mutableStateOf(existing) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var conflict by remember { mutableStateOf<Pair<ScheduleChange, List<String>>?>(null) }
    val scope = rememberCoroutineScope()

    fun submit(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "操作失败"
            } finally {
                busy = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("调课 / 补课") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("$courseName · 原课 ${LocalDate.ofEpochDay(initial.originalDay)}", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdjustmentMode.entries.forEach { option ->
                        FilterChip(
                            selected = mode == option,
                            onClick = { mode = option },
                            label = { Text(option.label) },
                            enabled = !busy
                        )
                    }
                }
                Text(mode.effect, style = MaterialTheme.typography.bodySmall)
                if (!stopped) {
                    ScheduleDateButton(
                        label = if (mode == AdjustmentMode.AddExtra) "补课日期" else "调整后日期",
                        date = date,
                        allowedDates = semesterDays,
                        enabled = !busy,
                        onDateChanged = { date = it }
                    )
                    OutlinedTextField(start, { start = it }, label = { Text("开始节次") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(end, { end = it }, label = { Text("结束节次") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(room, { room = it }, label = { Text("教室") }, singleLine = true)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                submit {
                    val updated = initial.copy(
                        targetDay = if (stopped) null else date.toEpochDay(),
                        startPeriod = if (stopped) initial.startPeriod else start.toIntOrNull() ?: error("请输入开始节次"),
                        endPeriod = if (stopped) initial.endPeriod else end.toIntOrNull() ?: error("请输入结束节次"),
                        roomName = room.trim().ifEmpty { null },
                        keepOriginal = mode == AdjustmentMode.AddExtra
                    )
                    val conflicts = onSave(updated, false)
                    if (conflicts.isEmpty()) {
                        if (stopped) saved = true else onDismiss()
                    } else conflict = updated to conflicts
                }
            }) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (saved) TextButton(enabled = !busy, onClick = { submit { onUndo(); onDismiss() } }) { Text("撤销调整") }
                TextButton(enabled = !busy, onClick = onDismiss) { Text("关闭") }
            }
        }
    )
    conflict?.let { (change, names) ->
        ScheduleConflictDialog(names, onDismiss = { conflict = null }, onConfirm = {
            conflict = null
            submit { onSave(change, true); onDismiss() }
        })
    }
}

@Composable
internal fun ScheduleDateButton(
    label: String,
    date: LocalDate,
    allowedDates: ClosedRange<LocalDate>?,
    enabled: Boolean,
    onDateChanged: (LocalDate) -> Unit
) {
    val context = LocalContext.current
    OutlinedButton(enabled = enabled, onClick = {
        val zone = ZoneId.systemDefault()
        DatePickerDialog(
            context,
            { _, year, month, day -> onDateChanged(LocalDate.of(year, month + 1, day)) },
            date.year, date.monthValue - 1, date.dayOfMonth
        ).apply {
            allowedDates?.let {
                datePicker.minDate = it.start.atStartOfDay(zone).toInstant().toEpochMilli()
                datePicker.maxDate = it.endInclusive.atStartOfDay(zone).toInstant().toEpochMilli()
            }
        }.show()
    }) { Text("$label · $date") }
}

@Composable
internal fun ScheduleConflictDialog(names: List<String>, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("目标节次有冲突") },
        text = { Text(names.joinToString("、")) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("仍然保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("返回修改") } }
    )
}
