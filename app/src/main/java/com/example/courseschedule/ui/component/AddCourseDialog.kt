package com.example.courseschedule.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courseschedule.util.DateUtils
import com.example.courseschedule.util.toggleWeekPattern
import com.example.courseschedule.util.weeksForSpan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.abs

internal data class CourseDraft(
    val name: String,
    val teacher: String,
    val room: String,
    val day: Int,
    val weeks: Set<Int>,
    val startPeriod: Int,
    val endPeriod: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddCourseDialog(
    dayOfWeek: Int,
    period: Int,
    currentWeek: Int,
    totalWeeks: Int,
    periodCount: Int = 12,
    weekDays: Int = 5,
    initial: CourseDraft? = null,
    checkConflicts: suspend (dayOfWeek: Int, weeks: Set<Int>, startPeriod: Int, endPeriod: Int) -> List<Pair<String, Int>> = { _, _, _, _ -> emptyList() },
    onDismiss: () -> Unit,
    onConfirm: suspend (draft: CourseDraft, addAnother: Boolean) -> Unit,
) {
    val dayNames = if (weekDays == 7) DateUtils.DAY_NAMES_7 else DateUtils.DAY_NAMES_5
    var selectedDay by remember { mutableIntStateOf((initial?.day ?: dayOfWeek).coerceIn(1, dayNames.size)) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var nameError by remember { mutableStateOf(false) }
    var teacher by remember { mutableStateOf(initial?.teacher.orEmpty()) }
    var room by remember { mutableStateOf(initial?.room.orEmpty()) }
    var selectedWeeks by remember {
        mutableStateOf(initial?.weeks ?: (currentWeek.coerceIn(1, totalWeeks)..totalWeeks).toSet())
    }
    var weeksError by remember { mutableStateOf(false) }
    var startPeriod by remember { mutableStateOf((initial?.startPeriod ?: period).toString()) }
    var endPeriod by remember { mutableStateOf((initial?.endPeriod ?: minOf(period + 1, periodCount)).toString()) }
    var conflicts by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }
    var continuationDraft by remember { mutableStateOf<CourseDraft?>(null) }
    var pending by remember { mutableStateOf<Pair<CourseDraft, Boolean>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val spVal = startPeriod.toIntOrNull()
    val epVal = endPeriod.toIntOrNull()
    val periodError = (spVal != null && (spVal < 1 || spVal > periodCount)) ||
            (epVal != null && (epVal < 1 || epVal > periodCount)) ||
            (spVal != null && epVal != null && spVal > epVal)
    val displayStart = spVal ?: period
    val displayEnd = epVal ?: period
    val periodLabel = if (displayStart == displayEnd) "\u7b2c${displayStart}\u8282"
    else "\u7b2c${displayStart}-${displayEnd}\u8282"

    fun runSubmission(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        saveError = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                saveError = e.message ?: "保存课程失败，请重试"
            } catch (_: Exception) {
                saveError = "保存课程失败，请重试"
            } finally {
                busy = false
            }
        }
    }

    fun checkAndSave(draft: CourseDraft, addAnother: Boolean) {
        runSubmission {
            conflicts = checkConflicts(draft.day, draft.weeks, draft.startPeriod, draft.endPeriod)
            if (conflicts.isEmpty()) onConfirm(draft, addAnother)
            else pending = draft to addAnother
        }
    }

    fun submit(addAnother: Boolean) {
        nameError = name.isBlank()
        weeksError = selectedWeeks.isEmpty()
        if (busy || nameError || weeksError || periodError) return
        val draft = CourseDraft(name.trim(), teacher.trim(), room.trim(), selectedDay, selectedWeeks, displayStart, displayEnd)
        if (initial != null && draft.copy(room = initial.room) == initial) {
            saveError = "请先调整星期、节次或周次"
            return
        }
        if (addAnother) continuationDraft = draft
        else checkAndSave(draft, addAnother = false)
    }

    pending?.let { (draft, addAnother) ->
        ConflictWarningDialog(
            conflicts = conflicts,
            confirmLabel = "\u7ee7\u7eed\u6dfb\u52a0",
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                runSubmission { onConfirm(draft, addAnother) }
            }
        )
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            val title = if (initial == null) "添加课程" else "添加其他时段"
            Column {
                Text("$title - ${dayNames.getOrElse(selectedDay - 1) { "?" }} $periodLabel")
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 从右下角 FAB 进来时不知道放周几，这里可以直接改
                DaySelectorRow(
                    dayNames = dayNames,
                    selectedDay = selectedDay,
                    onSelect = { if (!busy) selectedDay = it }
                )
                OutlinedTextField(
                    value = name, onValueChange = { name = it; nameError = false },
                    enabled = !busy,
                    label = { Text("\u8bfe\u7a0b\u540d\u79f0") },
                    singleLine = true, isError = nameError, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = teacher, onValueChange = { teacher = it },
                    enabled = !busy,
                    label = { Text("\u6559\u5e08") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = room, onValueChange = { room = it },
                    enabled = !busy,
                    label = { Text("\u6559\u5ba4") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PeriodField(
                        label = "起节",
                        valueText = startPeriod,
                        onValueTextChange = { if (!busy) startPeriod = it },
                        periodCount = periodCount,
                        isError = spVal != null && (spVal < 1 || spVal > periodCount),
                        modifier = Modifier.weight(1f)
                    )
                    PeriodField(
                        label = "正节",
                        valueText = endPeriod,
                        onValueTextChange = { if (!busy) endPeriod = it },
                        periodCount = periodCount,
                        isError = epVal != null && (epVal < 1 || epVal > periodCount),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (spVal != null && epVal != null && spVal > epVal) {
                    Text(
                        "\u8d77\u8282\u4e0d\u80fd\u5927\u4e8e\u6b63\u8282",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                WeekSelectionSection(
                    totalWeeks = totalWeeks,
                    selectedWeeks = selectedWeeks,
                    weeksError = weeksError,
                    onSelectionChange = { if (!busy) { selectedWeeks = it; weeksError = false } }
                )
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = { submit(addAnother = false) }) { Text("确定") }
        },
        dismissButton = {
            Row {
                TextButton(enabled = !busy, onClick = { submit(addAnother = true) }) { Text("添加其他时段") }
                TextButton(enabled = !busy, onClick = onDismiss) { Text("取消") }
            }
        }
    )

    continuationDraft?.let { draft ->
        AlertDialog(
            onDismissRequest = { continuationDraft = null },
            title = { Text("保存并添加其他时段？") },
            text = { Text("保存当前时段后，下一份表单会带入已填的课程信息和排课时间。") },
            confirmButton = {
                TextButton(onClick = {
                    continuationDraft = null
                    checkAndSave(draft, addAnother = true)
                }) { Text("保存并继续") }
            },
            dismissButton = {
                TextButton(onClick = { continuationDraft = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun DaySelectorRow(
    dayNames: List<String>,
    selectedDay: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "\u661f\u671f",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            dayNames.forEachIndexed { index, label ->
                val day = index + 1
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { onSelect(day) },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }
    }
}

@Composable
private fun ConflictWarningDialog(
    conflicts: List<Pair<String, Int>>,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("\u65f6\u95f4\u51b2\u7a81\u63d0\u793a") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("\u4ee5\u4e0b\u8bfe\u7a0b\u4e0e\u5f53\u524d\u8bfe\u7a0b\u65f6\u95f4\u91cd\u53e0:")
                Spacer(modifier = Modifier.height(8.dp))
                conflicts.forEach { (courseName, period) ->
                    Text(
                        "  \u2022 $courseName (\u7b2c${period}\u8282)",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("\u662f\u5426\u7ee7\u7eed\u4fdd\u5b58?", fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("\u53d6\u6d88") } }
    )
}

@Composable
private fun WeekSquareSelector(
    totalWeeks: Int,
    selectedWeeks: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
) {
    if (totalWeeks <= 0) return
    val columns = minOf(totalWeeks, 5)
    val gap = 4.dp
    val minCellSize = 32.dp
    val maxCellSize = 42.dp
    val rows = (totalWeeks + columns - 1) / columns
    val shape = RoundedCornerShape(6.dp)
    val latestSelected by rememberUpdatedState(selectedWeeks)
    val latestOnChange by rememberUpdatedState(onSelectionChange)

    BoxWithConstraints {
        val availableWidth = if (maxWidth.value.isFinite()) {
            maxWidth
        } else {
            maxCellSize * columns + gap * (columns - 1)
        }
        val cellSize = ((availableWidth - gap * (columns - 1)) / columns)
            .coerceIn(minCellSize, maxCellSize)
        val width = cellSize * columns + gap * (columns - 1)
        val density = LocalDensity.current
        val cellPx = with(density) { cellSize.toPx() }
        val stepPx = with(density) { (cellSize + gap).toPx() }

        fun indexAt(position: Offset): Int? {
            if (position.x < 0f || position.y < 0f) return null
            val col = (position.x / stepPx).toInt()
            val row = (position.y / stepPx).toInt()
            if (col !in 0 until columns || row !in 0 until rows) return null
            if (position.x - col * stepPx > cellPx || position.y - row * stepPx > cellPx) return null
            return (row * columns + col).takeIf { it < totalWeeks }?.plus(1)
        }

        Column(
            modifier = Modifier
                .width(width)
                .pointerInput(totalWeeks, columns, cellPx, stepPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startWeek = indexAt(down.position) ?: return@awaitEachGesture
                        val selecting = startWeek !in latestSelected
                        val working = latestSelected.toMutableSet()
                        var lastWeek = startWeek
                        var dragging = false

                        fun paint(week: Int) {
                            if (selecting) working.add(week) else working.remove(week)
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!dragging) {
                                if (!change.pressed) {
                                    if (startWeek in working) working.remove(startWeek) else working.add(startWeek)
                                    latestOnChange(working.toSet())
                                    break
                                }
                                val dx = abs(change.position.x - down.position.x)
                                val dy = abs(change.position.y - down.position.y)
                                if (dx < viewConfiguration.touchSlop && dy < viewConfiguration.touchSlop) continue
                                dragging = true
                                paint(startWeek)
                                latestOnChange(working.toSet())
                            }
                            if (dragging) {
                                change.consume()
                                val week = indexAt(change.position)
                                if (week != null && week != lastWeek) {
                                    val range = if (week > lastWeek) (lastWeek + 1)..week else week..(lastWeek - 1)
                                    range.forEach(::paint)
                                    lastWeek = week
                                    latestOnChange(working.toSet())
                                }
                                if (!change.pressed) break
                            }
                        }
                    }
                },
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            for (row in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (col in 0 until columns) {
                        val week = row * columns + col + 1
                        if (week > totalWeeks) continue
                        val selected = week in selectedWeeks
                        Box(
                            modifier = Modifier
                                .size(cellSize)
                                .clip(shape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    shape
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "\u7b2c${week}\u5468"
                                    stateDescription = if (selected) "\u5df2\u9009" else "\u672a\u9009"
                                    role = Role.Checkbox
                                    onClick(
                                        label = if (selected) "\u53d6\u6d88\u9009\u62e9\u7b2c${week}\u5468"
                                        else "\u9009\u62e9\u7b2c${week}\u5468"
                                    ) {
                                        val next = selectedWeeks.toMutableSet()
                                        if (selected) next.remove(week) else next.add(week)
                                        onSelectionChange(next)
                                        true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$week",
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekSelectionSection(
    totalWeeks: Int,
    selectedWeeks: Set<Int>,
    weeksError: Boolean,
    onSelectionChange: (Set<Int>) -> Unit,
) {
    Text("\u4e0a\u8bfe\u5468\u6b21", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        WeekSquareSelector(
            totalWeeks = totalWeeks,
            selectedWeeks = selectedWeeks,
            onSelectionChange = onSelectionChange
        )
    }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        WeekQuickActions(
            totalWeeks = totalWeeks,
            selectedWeeks = selectedWeeks,
            onSelectionChange = onSelectionChange
        )
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "\u5df2\u9009 ${selectedWeeks.size} \u5468",
            fontSize = 12.sp,
            color = if (weeksError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            "\u70b9\u6309\u6216\u62d6\u52a8\u9009\u62e9",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (weeksError) {
        Text(
            "\u81f3\u5c11\u9009\u62e9\u4e00\u5468",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekQuickActions(
    totalWeeks: Int,
    selectedWeeks: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
) {
    val allWeeks = remember(totalWeeks) { (1..totalWeeks).toSet() }
    val oddWeeks = remember(totalWeeks) { allWeeks.filter { it % 2 == 1 }.toSet() }
    val evenWeeks = remember(totalWeeks) { allWeeks.filter { it % 2 == 0 }.toSet() }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        WeekPatternChip("\u5168\u5468", allWeeks, selectedWeeks) {
            onSelectionChange(toggleWeekPattern(selectedWeeks, allWeeks))
        }
        WeekPatternChip("\u5355\u5468", oddWeeks, selectedWeeks) {
            onSelectionChange(toggleWeekPattern(selectedWeeks, oddWeeks))
        }
        WeekPatternChip("\u53cc\u5468", evenWeeks, selectedWeeks) {
            onSelectionChange(toggleWeekPattern(selectedWeeks, evenWeeks))
        }
    }
}

@Composable
private fun WeekPatternChip(
    label: String,
    pattern: Set<Int>,
    selectedWeeks: Set<Int>,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = pattern.isNotEmpty() && selectedWeeks.containsAll(pattern),
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCourseDialog(
    courseName: String,
    courseTeacher: String,
    courseRoom: String,
    dayOfWeek: Int,
    startPeriod: Int,
    endPeriod: Int,
    startWeek: Int,
    endWeek: Int,
    weekType: Int,
    totalWeeks: Int,
    periodCount: Int = 12,
    weekDays: Int = 5,
    initialWeeks: Set<Int>? = null,
    editCourseInfo: Boolean = true,
    checkConflicts: suspend (day: Int, weeks: Set<Int>, startPeriod: Int, endPeriod: Int) -> List<Pair<String, Int>>,
    onDismiss: () -> Unit,
    onConfirm: suspend (name: String, teacher: String, room: String, dayOfWeek: Int, weeks: Set<Int>, startPeriod: Int, endPeriod: Int) -> Unit,
    onDelete: (suspend () -> Unit)? = null
) {
    val dayNames = if (weekDays == 7 || dayOfWeek > 5) DateUtils.DAY_NAMES_7 else DateUtils.DAY_NAMES_5
    var selectedDay by remember { mutableIntStateOf(dayOfWeek) }
    var name by remember { mutableStateOf(courseName) }
    var nameError by remember { mutableStateOf(false) }
    var teacher by remember { mutableStateOf(courseTeacher) }
    var room by remember { mutableStateOf(courseRoom) }
    var selectedWeeks by remember {
        mutableStateOf((initialWeeks ?: weeksForSpan(startWeek, endWeek, weekType)).filter { it in 1..totalWeeks }.toSet())
    }
    var weeksError by remember { mutableStateOf(false) }
    var sPeriod by remember { mutableStateOf(startPeriod.toString()) }
    var ePeriod by remember { mutableStateOf(endPeriod.toString()) }
    var conflicts by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }
    var pending by remember { mutableStateOf<CourseDraft?>(null) }
    var busy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val first = sPeriod.toIntOrNull() ?: startPeriod
    val last = ePeriod.toIntOrNull() ?: endPeriod
    val periodError = sPeriod.toIntOrNull() == null || ePeriod.toIntOrNull() == null ||
        first !in 1..last || last > periodCount
    val periodLabel = if (first == last) "第${first}节" else "第${first}–${last}节"

    fun perform(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        saveError = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                saveError = e.message ?: "排课信息有误"
            } catch (_: Exception) {
                saveError = "操作失败，请重试"
            } finally {
                busy = false
            }
        }
    }

    suspend fun save(draft: CourseDraft) {
        onConfirm(draft.name, draft.teacher, draft.room, draft.day, draft.weeks, draft.startPeriod, draft.endPeriod)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Column {
                val title = if (onDelete == null) "新增排课" else "编辑排课"
                Text("$title · ${dayNames.getOrElse(selectedDay - 1) { "?" }} $periodLabel")
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editCourseInfo) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it; nameError = false }, enabled = !busy,
                        label = { Text("课程名称") }, singleLine = true, isError = nameError, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = teacher, onValueChange = { teacher = it }, enabled = !busy,
                        label = { Text("教师") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                DaySelectorRow(dayNames, selectedDay, onSelect = { if (!busy) selectedDay = it })
                OutlinedTextField(
                    value = room, onValueChange = { room = it }, enabled = !busy,
                    label = { Text("教室") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PeriodField(
                        label = "起节", valueText = sPeriod, onValueTextChange = { if (!busy) sPeriod = it },
                        periodCount = periodCount, isError = first !in 1..periodCount, modifier = Modifier.weight(1f)
                    )
                    PeriodField(
                        label = "止节", valueText = ePeriod, onValueTextChange = { if (!busy) ePeriod = it },
                        periodCount = periodCount, isError = last !in 1..periodCount, modifier = Modifier.weight(1f)
                    )
                }
                if (periodError) {
                    Text("请检查起止节次", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
                WeekSelectionSection(
                    totalWeeks = totalWeeks,
                    selectedWeeks = selectedWeeks,
                    weeksError = weeksError,
                    onSelectionChange = { if (!busy) { selectedWeeks = it; weeksError = false } }
                )
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                nameError = editCourseInfo && name.isBlank()
                weeksError = selectedWeeks.isEmpty()
                if (!nameError && !weeksError && !periodError) {
                    val draft = CourseDraft(name.trim(), teacher.trim(), room.trim(), selectedDay, selectedWeeks, first, last)
                    perform {
                        conflicts = checkConflicts(draft.day, draft.weeks, draft.startPeriod, draft.endPeriod)
                        if (conflicts.isEmpty()) save(draft) else pending = draft
                    }
                }
            }) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(enabled = !busy, onClick = { showDeleteConfirm = true }) {
                        Text("移除时段", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(enabled = !busy, onClick = onDismiss) { Text("取消") }
            }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("移除这个排课时段？") },
            text = {
                val effect = if (editCourseInfo) "若这是最后一个时段，课程和关联考试也会删除。"
                    else "课程和关联考试将保留。"
                Text("将移除「$courseName」在这个时段的全部周次。$effect")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    perform { onDelete(); onDismiss() }
                }) { Text("移除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") } }
        )
    }
    pending?.let { draft ->
        ConflictWarningDialog(
            conflicts = conflicts,
            confirmLabel = "继续保存",
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                perform { save(draft) }
            }
        )
    }
}
