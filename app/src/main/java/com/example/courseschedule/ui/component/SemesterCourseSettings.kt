package com.example.courseschedule.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Exam
import com.example.courseschedule.data.db.entity.Schedule
import com.example.courseschedule.data.db.entity.Semester
import com.example.courseschedule.ui.screen.calendar.CalendarViewModel
import com.example.courseschedule.ui.screen.week.WeekViewModel
import com.example.courseschedule.util.DateUtils
import com.example.courseschedule.util.weeksForSpan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun SemesterCourseSettings(
    course: Course,
    semester: Semester,
    schedules: List<Schedule>,
    rooms: Map<Long, String>,
    viewModel: WeekViewModel,
    modifier: Modifier,
    calendarViewModel: CalendarViewModel = hiltViewModel()
) {
    val calendar by calendarViewModel.uiState.collectAsStateWithLifecycle()
    val exams = calendar.exams.filter { it.courseId == course.id }.sortedBy { it.examDate }
    val dateFormat = remember { SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.getDefault()) }
    val times = remember(semester) { semester.getPeriodTimes() }
    val groups = remember(schedules) {
        schedules.sortedWith(compareBy({ it.dayOfWeek }, { it.startPeriod }, { it.startWeek }))
            .groupBy { listOf(it.dayOfWeek, it.startPeriod, it.endPeriod, it.roomId) }.values.toList()
    }
    val defaultRoom = schedules.firstNotNullOfOrNull { rooms[it.roomId] }.orEmpty()
    var editInfo by remember { mutableStateOf(false) }
    var addOnce by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<List<Schedule>?>(null) }
    var showExam by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<Exam?>(null) }
    var deletingExam by remember { mutableStateOf<Exam?>(null) }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            val info = listOfNotNull(course.teacher.takeIf { it.isNotBlank() }, course.shortName?.let { "简称 · $it" })
            CourseSettingRow(course.name, info.joinToString("  ").ifEmpty { "课程信息" }) { editInfo = true }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("上课安排", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { editingGroup = emptyList() }) { Text("新增排课") }
                FilledTonalButton(onClick = { addOnce = true }) { Text("加课") }
            }
        }
        if (groups.isEmpty()) item { Text("未排课", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(groups) { group ->
            val slot = group.first()
            val day = DateUtils.DAY_NAMES_7.getOrNull(slot.dayOfWeek - 1).orEmpty()
            val period = if (slot.startPeriod == slot.endPeriod) "${slot.startPeriod}" else "${slot.startPeriod}–${slot.endPeriod}"
            val clock = DateUtils.getPeriodTimeRange(slot.startPeriod, slot.endPeriod, times)
            val weeks = group.joinToString("、") {
                val range = if (it.startWeek == it.endWeek) "${it.startWeek}" else "${it.startWeek}–${it.endWeek}"
                range + when (it.weekType) {
                    1 -> "周（单）"
                    2 -> "周（双）"
                    else -> "周"
                }
            }
            CourseSettingRow("$day 第 $period 节 · $clock", listOfNotNull(weeks, rooms[slot.roomId]).joinToString(" · ")) {
                editingGroup = group
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("考试", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { editingExam = null; showExam = true }) { Text("添加考试") }
            }
        }
        if (exams.isEmpty()) item { Text("暂无考试", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(exams, key = { it.id }) { exam ->
            val reminder = if (calendar.notificationsEnabled) "提前 ${exam.reminderHours} 小时提醒" else "提醒已关闭"
            val details = listOfNotNull(exam.notes, reminder).joinToString(" · ")
            CourseSettingRow(dateFormat.format(Date(exam.examDate)), details) {
                editingExam = exam
                showExam = true
            }
        }
    }
    if (editInfo) SemesterCourseInfoDialog(
        course = course,
        onSave = { name, teacher, short -> viewModel.updateCourseInfo(course.id, name, teacher, short) },
        onDismiss = { editInfo = false }
    )
    if (addOnce) AddSemesterCourseSlotDialog(
        course.name, semester, defaultRoom,
        onSave = { date, start, end, room, allowConflict ->
            viewModel.scheduleCourseOnDate(semester.id, course.id, date, start, end, room, allowConflict)
        },
        onDismiss = { addOnce = false }
    )
    editingGroup?.let { group ->
        val slot = group.firstOrNull()
        val remove: (suspend () -> Unit)? = if (slot == null) null else {
            { viewModel.deleteSchedule(slot.id, keepCourse = true) }
        }
        EditCourseDialog(
            courseName = course.name, courseTeacher = course.teacher,
            courseRoom = if (slot == null) defaultRoom else rooms[slot.roomId].orEmpty(),
            dayOfWeek = slot?.dayOfWeek ?: 1,
            startPeriod = slot?.startPeriod ?: 1, endPeriod = slot?.endPeriod ?: 1,
            startWeek = 1, endWeek = semester.totalWeeks, weekType = 0,
            totalWeeks = semester.totalWeeks, periodCount = semester.periodCount, weekDays = semester.weekDays,
            initialWeeks = if (slot == null) null else group.flatMap {
                weeksForSpan(it.startWeek, it.endWeek, it.weekType)
            }.toSet(),
            editCourseInfo = false,
            checkConflicts = { day, weeks, start, end ->
                viewModel.checkConflict(day, start, end, weeks, group.map { it.id }.toSet())
                    .map { it.courseName to it.period }
            },
            onDismiss = { editingGroup = null },
            onConfirm = { name, teacher, room, day, weeks, start, end ->
                if (slot == null) viewModel.addSchedulesToCourse(course.id, day, weeks, start, end, room)
                else viewModel.updateCourseAndSchedule(course.id, slot.id, name, teacher, room, day, weeks,
                    start, end, updateCourseInfo = false)
            },
            onDelete = remove
        )
    }
    if (showExam) {
        val exam = editingExam
        val scope = rememberCoroutineScope()
        var saving by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        AddExamDialog(
            courses = listOf(course), initialDateMillis = System.currentTimeMillis(),
            editingExam = exam, saving = saving, saveError = error,
            onDismiss = { showExam = false },
            onDelete = { deletingExam = exam },
            onConfirm = { id, date, hours, notes ->
                if (!saving) {
                    saving = true
                    scope.launch {
                        try {
                            if (exam == null) calendarViewModel.addExam(id, date, hours, notes)
                            else calendarViewModel.updateExam(exam.copy(examDate = date, reminderHours = hours, notes = notes))
                            showExam = false
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            error = "考试保存失败，请重试"
                        } finally {
                            saving = false
                        }
                    }
                }
            }
        )
    }
    deletingExam?.let { exam ->
        AlertDialog(
            onDismissRequest = { deletingExam = null },
            title = { Text("删除这场考试？") },
            text = { Text("${course.name} · ${dateFormat.format(Date(exam.examDate))}") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteExam(exam); deletingExam = null }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deletingExam = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun CourseSettingRow(title: String, detail: String, onEdit: () -> Unit) {
    Card(
        onClick = onEdit,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("编辑", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
