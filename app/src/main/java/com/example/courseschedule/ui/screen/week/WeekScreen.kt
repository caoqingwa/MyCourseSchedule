package com.example.courseschedule.ui.screen.week

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Schedule
import com.example.courseschedule.data.db.entity.Semester
import com.example.courseschedule.ui.component.AddCourseDialog
import com.example.courseschedule.ui.component.CourseDraft
import com.example.courseschedule.ui.component.CourseScheduleTopBar
import com.example.courseschedule.ui.component.EditCourseDialog
import com.example.courseschedule.ui.component.WeekBadge
import com.example.courseschedule.ui.component.WeekGrid
import com.example.courseschedule.ui.navigation.NavigationState
import com.example.courseschedule.util.DateUtils
import com.example.courseschedule.util.SettingsPrefs
import com.example.courseschedule.util.scheduleOccurrences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.example.courseschedule.util.weeksForSpan
import kotlinx.coroutines.flow.collect
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
fun WeekScreen(
    onCourseClick: (courseId: Long, scheduleId: Long, room: String?) -> Unit,
    onOpenSettings: () -> Unit = {},
    autoAddCourse: Boolean = false,
    onAutoAddConsumed: () -> Unit = {},
    viewModel: WeekViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listView by SettingsPrefs.weekListView.collectAsStateWithLifecycle()

    // Observe NavigationState changes (set by calendar click)
    val navTargetWeek = NavigationState.targetWeek
    val navTargetDay = NavigationState.targetDayOfWeek
    LaunchedEffect(navTargetWeek, navTargetDay) {
        viewModel.consumeTargetWeek()
    }

    // Auto-clear highlight after 2 seconds
    LaunchedEffect(state.highlightDayOfWeek) {
        if (state.highlightDayOfWeek > 0) {
            kotlinx.coroutines.delay(2000L)
            viewModel.clearHighlight()
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var nextCourse by remember { mutableStateOf<Pair<Long, CourseDraft>?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var longPressDay by remember { mutableIntStateOf(1) }
    var longPressPeriod by remember { mutableIntStateOf(1) }
    var editCourse by remember { mutableStateOf<Course?>(null) }
    var editSchedule by remember { mutableStateOf<Schedule?>(null) }

    /** 打开「添加课程」：优先用传入的星期/节次，其次用今天/当前节次，保证 FAB 也有合理默认值 */
    fun openAddDialogFor(day: Int = 0, period: Int = 0) {
        val weekDays = state.semester?.weekDays ?: 5
        val periodCount = state.semester?.periodCount ?: 12
        val today = state.currentDayOfWeek
        longPressDay = when {
            day in 1..weekDays -> day
            today in 1..weekDays -> today
            else -> 1
        }
        val nowPeriod = DateUtils.getCurrentPeriod(state.semester)
        longPressPeriod = when {
            period in 1..periodCount -> period
            nowPeriod in 1..periodCount -> nowPeriod
            else -> 1
        }
        nextCourse = null
        showAddDialog = true
    }

    // 今日页的「添加课程」按钮：跳到这里后直接弹窗
    LaunchedEffect(autoAddCourse, state.semester) {
        if (autoAddCourse && state.semester != null) {
            onAutoAddConsumed()
            openAddDialogFor()
        }
    }

    // 每周一页的官方 Pager：拖动时相邻两周始终并排可见，彻底消除单页滑动方案的空背景黑屏
    val pagerState = rememberPagerState(
        initialPage = (state.selectedWeek - 1).coerceAtLeast(0)
    ) { state.totalWeeks.coerceAtLeast(1) }
    // 首次真实学期数据就位前不做跳页动画，避免首屏横跳
    var pagerReady by remember { mutableStateOf(false) }
    val animateWeek = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor != 0f

    // selectedWeek（VM）是唯一事实源：日历跳转/"本周"/周导航按钮经 selectWeek 驱动 Pager 滚动
    var suppressPagerSync by remember { mutableStateOf(false) }
    LaunchedEffect(state.selectedWeek, state.totalWeeks, state.semester) {
        if (state.semester == null || state.totalWeeks < 1) return@LaunchedEffect
        val target = (state.selectedWeek - 1).coerceIn(0, state.totalWeeks - 1)
        if (pagerState.currentPage != target) {
            suppressPagerSync = true
            try {
                if (animateWeek && pagerReady && kotlin.math.abs(pagerState.currentPage - target) == 1) {
                    pagerState.animateScrollToPage(target)
                } else {
                    pagerState.scrollToPage(target)
                }
            } finally {
                suppressPagerSync = false
            }
        }
        pagerReady = true
    }

    // 等手势翻页停稳后再回写，避免拖过中点时导航逻辑抢占手势。
    // 跳过首次组合的初始页回调：外层 Pager 只保留当前页后周页面每次进入都会重建，
    // 首次回调用的是基于旧 selectedWeek 的初始页，会把日历跳转刚设好的目标周覆盖掉。
    var pagerWriteBackReady by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.settledPage) {
        if (!pagerWriteBackReady) {
            pagerWriteBackReady = true
            return@LaunchedEffect
        }
        if (!suppressPagerSync && state.semester != null) {
            viewModel.selectWeek(pagerState.settledPage + 1)
        }
    }

    fun switchToWeek(target: Int) {
        val clamped = target.coerceIn(1, state.totalWeeks)
        if (clamped != state.selectedWeek) viewModel.selectWeek(clamped)
    }

    val semester = state.semester
    val start = remember(semester?.startDate) {
        semester?.let { Instant.ofEpochMilli(it.startDate).atZone(ZoneId.systemDefault()).toLocalDate() }
    }
    val firstMonday = start?.minusDays((start.dayOfWeek.value - 1).toLong())
    Scaffold(
        topBar = {
            Column {
                CourseScheduleTopBar(onSettingsClick = onOpenSettings)
                val page = pagerState.settledPage
                WeekNavigationBar(
                    week = page + 1,
                    currentWeek = state.currentWeek,
                    totalWeeks = state.totalWeeks,
                    monday = firstMonday?.plusWeeks(page.toLong()),
                    onChooseWeek = ::switchToWeek,
                    onPrevWeek = { switchToWeek(page) },
                    onNextWeek = { switchToWeek(page + 2) },
                    onBackToCurrent = { switchToWeek(state.currentWeek) }
                )
            }
        },
        floatingActionButton = {
            if (state.semester != null) {
                FloatingActionButton(
                    onClick = { openAddDialogFor() },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Icon(Icons.Default.Add, contentDescription = "\u6dfb\u52a0\u8bfe\u7a0b")
                }
            }
        },
        content = { innerPadding ->
            val gridScrollPosition = rememberSaveable { mutableIntStateOf(0) }
            val periodTimes = remember(semester) {
                semester?.getPeriodTimes() ?: Semester.defaultPeriodTimes()
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                beyondViewportPageCount = 1
            ) { pageIndex ->
                val week = pageIndex + 1
                val isSettledPage = pageIndex == pagerState.settledPage
                val monday = firstMonday?.plusWeeks(pageIndex.toLong())
                val occurrences = remember(monday, semester, state.allSchedules, state.scheduleChanges) {
                    if (semester == null || start == null || monday == null) emptyList() else {
                        val first = monday.toEpochDay()
                        val days = first until first + 7
                        val changes = state.scheduleChanges.filter {
                            it.originalDay in days || it.targetDay?.let(days::contains) == true
                        }
                        (0L..6L).flatMap { offset ->
                            scheduleOccurrences(
                                monday.plusDays(offset), start, semester.totalWeeks,
                                state.allSchedules, changes
                            )
                        }
                    }
                }
                val stopped = remember(monday, state.scheduleChanges) {
                    if (monday == null) emptyList() else {
                        val first = monday.toEpochDay()
                        state.scheduleChanges.filter { it.targetDay == null && it.originalDay in first until first + 7 }
                            .sortedBy { it.originalDay }
                    }
                }
                Column(Modifier.fillMaxSize()) {
                    if (listView) {
                        val grouped = remember(occurrences) { occurrences.groupBy { it.schedule.dayOfWeek } }
                        val today = LocalDate.now()
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            userScrollEnabled = isSettledPage,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp)
                        ) {
                            grouped.forEach { (day, classes) ->
                                item(key = "day_$day") {
                                    val date = monday?.plusDays((day - 1).toLong())
                                    val isToday = date == today
                                    val colors = MaterialTheme.colorScheme
                                    Text(
                                        "${DateUtils.DAY_NAMES_7[day - 1]} · ${date?.monthValue}/${date?.dayOfMonth}",
                                        modifier = Modifier.padding(vertical = 6.dp)
                                            .background(
                                                if (isToday) colors.primaryContainer else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .semantics { if (isToday) stateDescription = "今天" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isToday) colors.onPrimaryContainer else Color.Unspecified,
                                        fontWeight = if (isToday) FontWeight.Bold else null
                                    )
                                }
                                items(classes, key = { "${it.schedule.id}:${it.originalDay}:${it.change != null}" }) { occurrence ->
                                    val schedule = occurrence.schedule
                                    val course = state.allCourseMap[schedule.courseId]
                                    if (course != null) {
                                        val room = if (occurrence.change != null) occurrence.change.roomName
                                            else schedule.roomId?.let { state.roomMap[it] }
                                        val time = DateUtils.getPeriodTimeRange(schedule.startPeriod, schedule.endPeriod, periodTimes)
                                        Card(
                                            onClick = { onCourseClick(course.id, schedule.id, room) },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                        ) {
                                            Column(Modifier.padding(12.dp)) {
                                                Text(course.shortName ?: course.name, style = MaterialTheme.typography.titleMedium)
                                                Text("第 ${schedule.startPeriod}–${schedule.endPeriod} 节 · $time")
                                                room?.takeIf { it.isNotBlank() }?.let { Text(it) }
                                                if (occurrence.change != null) Text("调课")
                                            }
                                        }
                                    }
                                }
                            }
                            items(stopped, key = { "stopped:${it.scheduleId}:${it.originalDay}" }) { entry ->
                                val schedule = state.allSchedules.firstOrNull { it.id == entry.scheduleId }
                                val name = schedule?.let { state.allCourseMap[it.courseId]?.run { shortName ?: name } } ?: "课程"
                                Text("${LocalDate.ofEpochDay(entry.originalDay)} · $name 停课", modifier = Modifier.padding(vertical = 8.dp))
                            }
                            if (occurrences.isEmpty() && stopped.isEmpty()) {
                                item { Text("本周没有课程", modifier = Modifier.padding(vertical = 16.dp)) }
                            }
                        }
                    } else {
                        val active = remember(occurrences) {
                            occurrences.mapIndexed { index, occurrence ->
                                if (occurrence.change == null) occurrence.schedule
                                else occurrence.schedule.copy(roomId = -1L - index)
                            }
                        }
                        val rooms = remember(occurrences, state.roomMap) {
                            val changedRooms = buildMap {
                                occurrences.forEachIndexed { index, occurrence ->
                                    occurrence.change?.roomName?.let { put(-1L - index, it) }
                                }
                            }
                            if (changedRooms.isEmpty()) state.roomMap else state.roomMap + changedRooms
                        }
                        val courses = remember(week, active, state.allCourseMap) {
                            active.mapNotNull { state.allCourseMap[it.courseId] }.associateBy { it.id }
                        }
                        val gridScroll = rememberScrollState()
                        // 各页独立测量滚动范围，共享当前页的滚动位置。
                        LaunchedEffect(gridScroll, isSettledPage) {
                            if (isSettledPage) {
                                gridScroll.scrollTo(gridScrollPosition.intValue)
                                snapshotFlow { gridScroll.value }.collect { gridScrollPosition.intValue = it }
                            } else {
                                snapshotFlow { gridScrollPosition.intValue }.collect { gridScroll.scrollTo(it) }
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().weight(1f)
                                .graphicsLayer {
                                    val distance = if (!animateWeek) 0f else abs(
                                        (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                                    ).coerceAtMost(1f)
                                    val scale = 1f - 0.06f * distance
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = 1f - 0.25f * distance
                                }
                                .verticalScroll(gridScroll, enabled = isSettledPage)
                        ) {
                            WeekGrid(
                                schedules = active,
                                courses = courses,
                                roomMap = rooms,
                                semester = semester,
                                periodTimes = periodTimes,
                                showWeekend = occurrences.any { it.schedule.dayOfWeek > 5 },
                                highlightDayOfWeek = when {
                                    isSettledPage && week == state.selectedWeek && state.highlightDayOfWeek > 0 ->
                                        state.highlightDayOfWeek
                                    week == state.currentWeek -> state.currentDayOfWeek
                                    else -> 0
                                },
                                showNowIndicator = week == state.currentWeek,
                                weekStart = monday,
                                modifier = Modifier.fillMaxWidth(),
                                onCellClick = { course, schedule -> onCourseClick(course.id, schedule.id, rooms[schedule.roomId]) },
                                onCellLongClick = { day, period -> openAddDialogFor(day, period) },
                                onCourseLongClick = { course, schedule ->
                                    state.allSchedules.firstOrNull { it.id == schedule.id }?.let { original ->
                                        editCourse = course; editSchedule = original; showEditDialog = true
                                    }
                                }
                            )
                            if (stopped.isNotEmpty()) {
                                Text("本周停课", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                                val namesBySchedule = remember(state.allSchedules, state.allCourseMap) {
                                    state.allSchedules.associate { it.id to state.allCourseMap[it.courseId]?.run { shortName ?: name } }
                                }
                                for (entry in stopped) {
                                    val name = namesBySchedule[entry.scheduleId] ?: "课程"
                                    Text(
                                        "${LocalDate.ofEpochDay(entry.originalDay)} · $name",
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            if (active.isEmpty() && stopped.isEmpty()) {
                                Text(
                                    "\u957f\u6309\u7a7a\u767d\u683c\u5b50\u6dfb\u52a0\u8bfe\u7a0b\uff0c\u4e5f\u53ef\u4ee5\u70b9\u53f3\u4e0b\u89d2\u7684 +",
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    )

    if (showAddDialog) {
        val previous = nextCourse
        key(previous) {
            AddCourseDialog(
                dayOfWeek = longPressDay, period = longPressPeriod,
                currentWeek = state.selectedWeek, totalWeeks = state.totalWeeks,
                periodCount = state.semester?.periodCount ?: 12,
                weekDays = state.semester?.weekDays ?: 5,
                initial = previous?.second,
                checkConflicts = { day, weeks, startPeriod, endPeriod ->
                    viewModel.checkConflict(
                        dayOfWeek = day, startPeriod = startPeriod,
                        endPeriod = endPeriod, weeks = weeks
                    ).map { it.courseName to it.period }
                },
                onDismiss = { showAddDialog = false },
                onConfirm = { draft, addAnother ->
                    val courseId = viewModel.addCourse(
                        draft.day, draft.name, draft.teacher, draft.room, draft.weeks,
                        draft.startPeriod, draft.endPeriod, existingCourseId = previous?.first
                    )
                    if (addAnother) nextCourse = courseId to draft
                    else showAddDialog = false
                }
            )
        }
    }

    val curEditCourse = editCourse
    val curEditSchedule = editSchedule
    if (showEditDialog && curEditCourse != null && curEditSchedule != null) {
        val course = curEditCourse
        val sched = curEditSchedule
        val groupSchedules = state.allSchedules.filter {
            it.courseId == course.id && it.dayOfWeek == sched.dayOfWeek &&
                it.startPeriod == sched.startPeriod && it.endPeriod == sched.endPeriod &&
                it.roomId == sched.roomId
        }
        val groupWeeks = groupSchedules.flatMap { weeksForSpan(it.startWeek, it.endWeek, it.weekType) }.toSet()
        val initialWeeks = if (groupWeeks.isEmpty()) {
            weeksForSpan(sched.startWeek, sched.endWeek, sched.weekType)
        } else groupWeeks
        val excludedIds = groupSchedules.map { it.id }.toSet().ifEmpty { setOf(sched.id) }
        EditCourseDialog(
            courseName = course.name,
            courseTeacher = course.teacher,
            courseRoom = sched.roomId?.let { state.roomMap[it] } ?: "",
            dayOfWeek = sched.dayOfWeek,
            startPeriod = sched.startPeriod,
            endPeriod = sched.endPeriod,
            startWeek = sched.startWeek,
            endWeek = sched.endWeek,
            weekType = sched.weekType,
            totalWeeks = state.totalWeeks,
            periodCount = state.semester?.periodCount ?: 12,
            weekDays = state.semester?.weekDays ?: 5,
            initialWeeks = initialWeeks,
            checkConflicts = { day, weeks, startPeriod, endPeriod ->
                viewModel.checkConflict(
                    dayOfWeek = day, startPeriod = startPeriod,
                    endPeriod = endPeriod, weeks = weeks, excludeScheduleIds = excludedIds
                ).map { it.courseName to it.period }
            },
            onDismiss = { showEditDialog = false; editCourse = null; editSchedule = null },
            onConfirm = { name, teacher, room, dayOfWeek, weeks, startPeriod, endPeriod ->
                viewModel.updateCourseAndSchedule(
                    courseId = course.id, scheduleId = sched.id,
                    name = name, teacher = teacher, room = room, dayOfWeek = dayOfWeek, weeks = weeks,
                    startPeriod = startPeriod, endPeriod = endPeriod
                )
            },
            onDelete = {
                viewModel.deleteSchedule(sched.id)
            }
        )
    }
}

private val WeekStartFormat = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val WeekEndFormat = DateTimeFormatter.ofPattern("MM.dd")

@Composable
private fun WeekNavigationBar(
    week: Int,
    currentWeek: Int,
    totalWeeks: Int,
    monday: LocalDate?,
    onChooseWeek: (Int) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onBackToCurrent: () -> Unit
) {
    var choosing by remember { mutableStateOf(false) }
    if (choosing && monday != null && totalWeeks > 0) {
        val list = rememberLazyListState(initialFirstVisibleItemIndex = (week - 3).coerceIn(0, totalWeeks - 1))
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("选择周次") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp), state = list) {
                    items(totalWeeks) { index ->
                        val number = index + 1
                        val from = monday.plusWeeks((number - week).toLong())
                        val to = from.plusDays(6)
                        Surface(
                            selected = number == week,
                            onClick = { choosing = false; onChooseWeek(number) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (number == week) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("第${number}周" + if (number == currentWeek) " · 本周" else "",
                                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                Text("${from.monthValue}/${from.dayOfMonth} – ${to.monthValue}/${to.dayOfMonth}",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text("取消") } }
        )
    }
    val largeText = LocalDensity.current.fontScale > 1.15f
    val weekRange = remember(monday) {
        monday?.let { "${it.format(WeekStartFormat)} ~ ${it.plusDays(6).format(WeekEndFormat)}" }.orEmpty()
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevWeek,
            enabled = week > 1,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "上一周", modifier = Modifier.size(22.dp))
        }
        Box(
            Modifier.heightIn(min = 40.dp).clickable(
                enabled = monday != null && totalWeeks > 0,
                role = Role.Button, onClickLabel = "选择周次"
            ) { choosing = true },
            contentAlignment = Alignment.Center
        ) {
            WeekBadge(week, isCurrentWeek = week == currentWeek, totalWeeks = totalWeeks)
        }
        Text(
            if (largeText && monday != null)
                "${monday.format(WeekEndFormat)} – ${monday.plusDays(6).format(WeekEndFormat)}"
            else weekRange,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (largeText) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
        if (week != currentWeek) {
            FilledTonalButton(
                onClick = onBackToCurrent,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = if (largeText) Modifier.heightIn(min = 32.dp) else Modifier.height(26.dp)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(11.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("本周", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        IconButton(
            onClick = onNextWeek,
            enabled = week < totalWeeks,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(Icons.Default.ChevronRight, contentDescription = "下一周", modifier = Modifier.size(22.dp))
        }
    }
}
