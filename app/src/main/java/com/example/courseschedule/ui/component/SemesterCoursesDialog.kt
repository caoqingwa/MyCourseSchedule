package com.example.courseschedule.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Schedule
import com.example.courseschedule.data.db.entity.Semester
import com.example.courseschedule.ui.screen.week.WeekViewModel
import com.example.courseschedule.util.DateUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SemesterCoursesDialog(
    snackbarHost: @Composable () -> Unit,
    semester: Semester,
    courses: List<Course>,
    schedules: List<Schedule>,
    rooms: Map<Long, String>,
    viewModel: WeekViewModel,
    onDismiss: () -> Unit
) {
    val byCourse = remember(schedules) { schedules.groupBy { it.courseId } }
    var showRegistration by remember { mutableStateOf(false) }
    var selectedCourseId by remember { mutableStateOf<Long?>(null) }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId }
    val listState = rememberLazyListState()
    val goBack = { if (selectedCourse != null) selectedCourseId = null else onDismiss() }

    Dialog(onDismissRequest = goBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            snackbarHost = snackbarHost,
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(if (selectedCourse == null) "学期课程" else "课程设置") },
                    navigationIcon = {
                        IconButton(onClick = goBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        if (selectedCourse == null) TextButton(onClick = { showRegistration = true }) { Text("添加课程") }
                    }
                )
            }
        ) { padding ->
            if (selectedCourse != null) {
                key(selectedCourse.id) {
                    SemesterCourseSettings(
                        course = selectedCourse,
                        semester = semester,
                        schedules = byCourse[selectedCourse.id].orEmpty(),
                        rooms = rooms,
                        viewModel = viewModel,
                        modifier = Modifier.padding(padding)
                    )
                }
            } else LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(semester.name, style = MaterialTheme.typography.titleLarge)
                    val unscheduled = courses.count { it.id !in byCourse }
                    Text("${courses.size} 门课程 · $unscheduled 门未排课", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (courses.isEmpty()) {
                    item { Text("本学期还没有课程，可先添加一门课程。") }
                }
                items(courses, key = { it.id }) { course ->
                    val slots = byCourse[course.id].orEmpty()
                    val times = slots.sortedWith(compareBy({ it.dayOfWeek }, { it.startPeriod })).map { slot ->
                        val day = DateUtils.DAY_NAMES_7.getOrNull(slot.dayOfWeek - 1).orEmpty()
                        val periods = if (slot.startPeriod == slot.endPeriod) "${slot.startPeriod}" else "${slot.startPeriod}–${slot.endPeriod}"
                        "$day 第 $periods 节"
                    }.distinct()
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(course.name, style = MaterialTheme.typography.titleMedium)
                                if (course.teacher.isNotBlank()) {
                                    Text(course.teacher, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    times.joinToString(" · ").ifEmpty { "未排课" },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(onClick = { selectedCourseId = course.id }) { Text("设置") }
                        }
                    }
                }
            }
        }
    }

    if (showRegistration) {
        SemesterCourseInfoDialog(
            onSave = { name, teacher, short -> viewModel.registerCourse(semester.id, name, teacher, short) },
            onDismiss = { showRegistration = false }
        )
    }
}

@Composable
internal fun SemesterCourseInfoDialog(course: Course? = null, onSave: suspend (String, String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(course?.name.orEmpty()) }
    var shortName by remember { mutableStateOf(course?.shortName.orEmpty()) }
    var teacher by remember { mutableStateOf(course?.teacher.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (course == null) "添加课程" else "编辑课程信息") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, enabled = !saving, singleLine = true, label = { Text("课程名称") })
                OutlinedTextField(shortName, { shortName = it }, enabled = !saving, singleLine = true,
                    label = { Text("周课表简称（选填）") })
                OutlinedTextField(teacher, { teacher = it }, enabled = !saving, singleLine = true, label = { Text("教师（选填）") })
                message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && !saving, onClick = {
                if (!saving) {
                    saving = true
                    message = null
                    scope.launch {
                        try {
                            onSave(name, teacher, shortName)
                            onDismiss()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: IllegalArgumentException) {
                            message = e.message ?: "课程信息有误"
                        } catch (_: Exception) {
                            message = "保存失败，请重试"
                        } finally {
                            saving = false
                        }
                    }
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
internal fun AddSemesterCourseSlotDialog(
    courseName: String,
    semester: Semester,
    initialRoom: String,
    initialDate: LocalDate = LocalDate.now(),
    onSave: suspend (LocalDate, Int, Int, String, Boolean) -> List<String>,
    onDismiss: () -> Unit
) {
    val dates = remember(semester.startDate, semester.totalWeeks) {
        val start = Instant.ofEpochMilli(semester.startDate).atZone(ZoneId.systemDefault()).toLocalDate()
        val monday = start.minusDays((start.dayOfWeek.value - 1).toLong())
        monday..monday.plusWeeks(semester.totalWeeks.toLong()).minusDays(1)
    }
    var date by remember { mutableStateOf(initialDate.coerceIn(dates.start, dates.endInclusive)) }
    var startPeriod by remember { mutableStateOf("1") }
    var endPeriod by remember { mutableStateOf("1") }
    var room by remember { mutableStateOf(initialRoom) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var conflicts by remember { mutableStateOf(emptyList<String>()) }
    val scope = rememberCoroutineScope()

    fun save(allowConflict: Boolean) {
        if (saving) return
        val start = startPeriod.toIntOrNull()
        val end = endPeriod.toIntOrNull()
        if (start == null || end == null || start !in 1..end || end > semester.periodCount) {
            message = "请输入有效的起止节次（1–${semester.periodCount}）"
            return
        }
        saving = true
        message = null
        scope.launch {
            try {
                conflicts = onSave(date, start, end, room, allowConflict)
                if (conflicts.isEmpty()) onDismiss()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                message = e.message ?: "排课信息有误"
            } catch (_: Exception) {
                message = "保存失败，请重试"
            } finally {
                saving = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("加一堂课") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(courseName, style = MaterialTheme.typography.titleMedium)
                ScheduleDateButton("加课日期", date, dates, !saving, onDateChanged = { date = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
                    OutlinedTextField(startPeriod, { startPeriod = it }, Modifier.weight(1f), enabled = !saving,
                        singleLine = true, label = { Text("开始节次") }, keyboardOptions = keyboard)
                    OutlinedTextField(endPeriod, { endPeriod = it }, Modifier.weight(1f), enabled = !saving,
                        singleLine = true, label = { Text("结束节次") }, keyboardOptions = keyboard)
                }
                OutlinedTextField(room, { room = it }, enabled = !saving, singleLine = true, label = { Text("教室（选填）") })
                message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = !saving, onClick = { save(false) }) { Text("保存") } },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("取消") } }
    )
    if (conflicts.isNotEmpty()) {
        ScheduleConflictDialog(conflicts, onDismiss = { conflicts = emptyList() }, onConfirm = {
            conflicts = emptyList()
            save(true)
        })
    }
}
