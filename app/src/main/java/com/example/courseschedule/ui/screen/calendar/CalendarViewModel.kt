package com.example.courseschedule.ui.screen.calendar

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Exam
import com.example.courseschedule.data.db.entity.Schedule
import com.example.courseschedule.data.db.entity.ScheduleChange
import com.example.courseschedule.data.db.entity.Semester
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.util.DateUtils
import com.example.courseschedule.util.NotificationPrefs
import com.example.courseschedule.worker.ExamReminderWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: CourseRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    @Immutable
    data class CalendarUiState(
        val semester: Semester? = null,
        val currentWeek: Int = 1,
        val currentDayOfWeek: Int = 1,
        val todayMillis: Long = System.currentTimeMillis(),
        val exams: List<Exam> = emptyList(),
        val scheduleChanges: List<ScheduleChange> = emptyList(),
        val schedules: List<Schedule> = emptyList(),
        val rooms: Map<Long, String> = emptyMap(),
        val courses: List<Course> = emptyList(),
        val notificationsEnabled: Boolean = true
    )

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.getCurrentSemester(),
        NotificationPrefs.enabled
    ) { semester, enabled -> semester to enabled }
    .flatMapLatest { (semester, enabled) ->
        if (semester == null) {
            flowOf(CalendarUiState(notificationsEnabled = enabled))
        } else {
            combine(
                repository.getExamsBySemester(semester.id),
                repository.getCoursesBySemester(semester.id),
                repository.getScheduleChanges(semester.id),
                repository.getSchedulesBySemester(semester.id),
                repository.getAllRooms()
            ) { exams, courses, scheduleChanges, schedules, rooms ->
                val now = System.currentTimeMillis()
                val week = DateUtils.getWeekNumber(now, semester.startDate)
                val dow = DateUtils.getDayOfWeek(now)
                CalendarUiState(
                    semester = semester,
                    currentWeek = week,
                    currentDayOfWeek = dow,
                    todayMillis = now,
                    exams = exams,
                    scheduleChanges = scheduleChanges,
                    schedules = schedules,
                    rooms = rooms.associate { it.id to it.name },
                    courses = courses,
                    notificationsEnabled = enabled
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    fun setNotificationsEnabled(enabled: Boolean) {
        NotificationPrefs.setEnabled(enabled)
        if (enabled) {
            viewModelScope.launch {
                ExamReminderWorker.rescheduleAll(appContext, repository.getExamDao())
            }
        } else {
            // 关闭时取消所有已排定的考试提醒
            ExamReminderWorker.cancelAll(appContext)
        }
    }

    suspend fun addClass(course: Course, date: LocalDate, start: Int, end: Int, room: String, allowConflict: Boolean) =
        repository.scheduleCourseOnDate(course.semesterId, course.id, date, start, end, room, allowConflict)

    suspend fun addExam(courseId: Long, examDate: Long, reminderHours: Int, notes: String?): Long {
        val examId = repository.insertExam(
            Exam(courseId = courseId, examDate = examDate, reminderHours = reminderHours, notes = notes)
        )
        if (NotificationPrefs.isEnabled()) {
            ExamReminderWorker.schedule(appContext, notes ?: "\u8003\u8bd5", examDate, reminderHours, examId)
        }
        return examId
    }

    fun updateExam(exam: Exam) {
        viewModelScope.launch {
            repository.updateExam(exam)
            if (NotificationPrefs.isEnabled()) {
                ExamReminderWorker.schedule(appContext, exam.notes ?: "\u8003\u8bd5", exam.examDate, exam.reminderHours, exam.id)
            }
        }
    }

    suspend fun findExam(id: Long): Exam? = repository.getExamDao().getById(id)
}
