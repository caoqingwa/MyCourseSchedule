package com.example.courseschedule.data.repository

import android.content.Context
import android.util.AtomicFile
import androidx.room.withTransaction
import com.example.courseschedule.data.db.AppDatabase
import com.example.courseschedule.data.db.ScheduleBackup
import com.example.courseschedule.data.db.dao.*
import com.example.courseschedule.data.db.entity.*
import com.example.courseschedule.data.importer.XlsxCourseWriter
import com.example.courseschedule.data.importer.CourseImportResult
import com.example.courseschedule.data.importer.ImportUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import com.example.courseschedule.util.SettingsPrefs
import com.example.courseschedule.util.DateUtils
import com.example.courseschedule.util.scheduleOccurrences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CourseRepository @Inject constructor(
    private val database: AppDatabase,
    private val semesterDao: SemesterDao,
    private val courseDao: CourseDao,
    private val scheduleDao: ScheduleDao,
    private val roomDao: RoomDao,
    private val examDao: ExamDao,
    @ApplicationContext context: Context
) {
    private val restoreSnapshot = AtomicFile(File(context.noBackupFilesDir, "before-restore.json"))
    private val restoreLock = Mutex()

    fun getCurrentSemester(): Flow<Semester?> = combine(semesterDao.getAll(), SettingsPrefs.selectedSemesterId) { semesters, id ->
        semesters.firstOrNull { it.id == id } ?: semesters.firstOrNull()
    }.distinctUntilChanged()
    suspend fun captureBackup(): ScheduleBackup =
        ScheduleBackup.capture(database, SettingsPrefs.selectedSemesterId.value)

    suspend fun exportSemester(output: OutputStream) {
        val (courses, schedules, rooms) = database.withTransaction {
            val semester = getCurrentSemester().first() ?: error("请先选择学期")
            Triple(
                courseDao.getBySemester(semester.id).first(),
                scheduleDao.getBySemester(semester.id).first(),
                roomDao.getAllOnce().associate { it.id to it.name }
            )
        }
        XlsxCourseWriter.write(output, courses, schedules, rooms)
    }

    suspend fun hasRestoreSnapshot(): Boolean = withContext(Dispatchers.IO) {
        restoreSnapshot.baseFile.exists()
    }

    suspend fun restoreBackup(backup: ScheduleBackup) = withContext(Dispatchers.IO) {
        restoreLock.withLock {
            database.withTransaction {
                val previous = captureBackup().encode()
                backup.restore(database)
                val output = restoreSnapshot.startWrite()
                try {
                    output.write(previous)
                    output.fd.sync()
                    restoreSnapshot.finishWrite(output)
                } catch (e: Exception) {
                    restoreSnapshot.failWrite(output)
                    throw e
                }
                check(restoreSnapshot.openRead().use { it.readBytes().contentEquals(previous) }) {
                    "无法保存恢复前的快照"
                }
            }
            SettingsPrefs.selectSemester(backup.selectedSemesterId)
        }
    }

    suspend fun undoRestore() = withContext(Dispatchers.IO) {
        restoreLock.withLock {
            val backup = restoreSnapshot.openRead().use { ScheduleBackup.read(it, allowEmpty = true) }
            backup.restore(database)
            restoreSnapshot.delete()
            SettingsPrefs.selectSemester(backup.selectedSemesterId)
        }
    }
    fun getScheduleChanges(semesterId: Long): Flow<List<ScheduleChange>> =
        database.scheduleChangeDao().observeBySemester(semesterId)

    suspend fun saveScheduleChange(change: ScheduleChange) = database.scheduleChangeDao().save(change)

    suspend fun removeScheduleChange(scheduleId: Long, originalDay: Long) =
        database.scheduleChangeDao().remove(scheduleId, originalDay)
    fun getAllSemesters(): Flow<List<Semester>> = semesterDao.getAll()
    suspend fun getSemesterById(id: Long): Semester? = semesterDao.getById(id)
    suspend fun insertSemester(semester: Semester): Long = semesterDao.insert(semester)
    suspend fun updateSemester(semester: Semester) = semesterDao.update(semester)
    suspend fun deleteSemester(semester: Semester) = database.withTransaction {
        check(semesterDao.getById(semester.id) == semester)
        val removed = captureCourses(listOf(semester), deleteSemester = true)
        semesterDao.delete(semester)
        roomDao.deleteUnused()
        removed
    }

    suspend fun saveSemesterCurrent(
        name: String, startDateMillis: Long, totalWeeks: Int,
        periodCount: Int, weekDays: Int, periodTimesJson: String
    ) {
        val current = getCurrentSemester().first()
        if (current != null) {
            updateSemester(current.copy(
                name = name, startDate = startDateMillis, totalWeeks = totalWeeks,
                periodCount = periodCount, weekDays = weekDays, periodTimesJson = periodTimesJson
            ))
        } else {
            insertSemester(Semester(
                name = name, startDate = startDateMillis, totalWeeks = totalWeeks,
                periodCount = periodCount, weekDays = weekDays, periodTimesJson = periodTimesJson
            ))
        }
    }

    suspend fun initDefaultSemester(): Long? {
        val existing = semesterDao.getAll().first()
        if (existing.isNotEmpty()) return existing.first().id
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return semesterDao.insert(
            Semester(name = "2025-2026 \u7b2c\u4e00\u5b66\u671f", startDate = cal.timeInMillis, totalWeeks = 20)
        )
    }

    fun getCoursesBySemester(semesterId: Long): Flow<List<Course>> = courseDao.getBySemester(semesterId)
    suspend fun getCourseById(id: Long): Course? = courseDao.getById(id)
    suspend fun insertCourse(course: Course): Long = courseDao.insert(course)

    suspend fun registerCourse(semesterId: Long, name: String, teacher: String, shortName: String = "") = database.withTransaction {
        val courseName = name.trim()
        val teacherName = teacher.trim()
        require(courseName.isNotEmpty()) { "请输入课程名称" }
        require(semesterDao.getById(semesterId) != null) { "学期已不存在" }
        require(courseDao.getBySemester(semesterId).first().none { it.name == courseName && it.teacher == teacherName }) {
            "本学期已有这门课程"
        }
        courseDao.insert(Course(semesterId = semesterId, name = courseName, teacher = teacherName, color = "0",
            shortName = shortName.trim().ifEmpty { null }))
        Unit
    }
    suspend fun updateCourse(course: Course) = courseDao.update(course)

    suspend fun updateCourseInfo(courseId: Long, name: String, teacher: String, shortName: String = "") = database.withTransaction {
        val course = requireNotNull(courseDao.getById(courseId)) { "课程已不存在" }
        val courseName = name.trim()
        val teacherName = teacher.trim()
        require(courseName.isNotEmpty()) { "请输入课程名称" }
        require(courseDao.getBySemester(course.semesterId).first().none {
            it.id != courseId && it.name == courseName && it.teacher == teacherName
        }) { "本学期已有这门课程" }
        courseDao.update(course.copy(name = courseName, teacher = teacherName, shortName = shortName.trim().ifEmpty { null }))
    }
    suspend fun deleteCourse(course: Course) = courseDao.delete(course)

    fun getSchedulesBySemester(semesterId: Long): Flow<List<Schedule>> = scheduleDao.getBySemester(semesterId)
    suspend fun getSchedulesByCourse(courseId: Long): List<Schedule> = scheduleDao.getByCourse(courseId)
    suspend fun insertSchedule(schedule: Schedule): Long = scheduleDao.insert(schedule)
    suspend fun updateSchedule(schedule: Schedule) = scheduleDao.update(schedule)
    suspend fun deleteSchedule(schedule: Schedule) = scheduleDao.delete(schedule)
    suspend fun deleteSchedulesByCourseId(courseId: Long) = scheduleDao.deleteByCourseId(courseId)

    /** 同名教室复用；并发/重复插入由唯一索引兜底（IGNORE 后回查） */
    suspend fun insertRoom(room: Room): Long {
        roomDao.getByName(room.name)?.let { return it.id }
        val id = roomDao.insert(room)
        return if (id != -1L) id else roomDao.getByName(room.name)?.id ?: -1L
    }
    fun getAllRooms(): Flow<List<Room>> = roomDao.getAll()
    suspend fun getAllRoomsOnce(): List<Room> = roomDao.getAllOnce()
    suspend fun getRoomById(id: Long): Room? = roomDao.getById(id)

    fun getExamsBySemester(semesterId: Long): Flow<List<Exam>> = examDao.getBySemester(semesterId)
    fun getExamDao(): ExamDao = examDao
    suspend fun insertExam(exam: Exam): Long = examDao.insert(exam)
    suspend fun updateExam(exam: Exam) = examDao.update(exam)
    suspend fun deleteExam(exam: Exam) = database.withTransaction {
        check(examDao.getById(exam.id) == exam)
        val owner = checkNotNull(courseDao.getById(exam.courseId))
        examDao.delete(exam)
        DeletedItems(exams = listOf(exam), owner = owner)
    }
    suspend fun deleteExpiredExams(beforeMillis: Long) = examDao.deleteExpired(beforeMillis)

    data class DeletedItems internal constructor(
        val semester: Semester? = null,
        val courses: List<Course> = emptyList(),
        val schedules: List<Schedule> = emptyList(),
        val rooms: List<Room> = emptyList(),
        val exams: List<Exam> = emptyList(),
        val changes: List<ScheduleChange> = emptyList(),
        // 只删除考试或部分时段时，撤销必须仍指向原课程。
        val owner: Course? = null
    )

    suspend fun deleteScheduleWithCourseIfOrphan(scheduleId: Long, keepCourse: Boolean = false) = database.withTransaction {
        val schedule = requireNotNull(scheduleDao.getById(scheduleId)) { "时段已不存在" }
        val course = checkNotNull(courseDao.getById(schedule.courseId))
        val all = scheduleDao.getByCourse(course.id)
        val group = all.filter {
            it.dayOfWeek == schedule.dayOfWeek && it.startPeriod == schedule.startPeriod &&
                it.endPeriod == schedule.endPeriod && it.roomId == schedule.roomId
        }
        val deleteCourse = !keepCourse && group.size == all.size
        val removed = DeletedItems(
            courses = if (deleteCourse) listOf(course) else emptyList(),
            owner = if (deleteCourse) null else course,
            schedules = group,
            rooms = listOfNotNull(schedule.roomId?.let { roomDao.getById(it) }),
            exams = if (deleteCourse) examDao.getByCourse(course.id) else emptyList(),
            changes = database.scheduleChangeDao().getBySchedules(group.map { it.id })
        )
        group.forEach { scheduleDao.delete(it) }
        if (deleteCourse) courseDao.delete(course)
        roomDao.deleteUnused()
        removed
    }

    private suspend fun captureCourses(semesters: List<Semester>, deleteSemester: Boolean): DeletedItems {
        val schedules = semesters.flatMap { scheduleDao.getBySemester(it.id).first() }
        val roomIds = schedules.mapNotNull { it.roomId }.toSet()
        return DeletedItems(
            semester = if (deleteSemester) semesters.single() else null,
            courses = semesters.flatMap { courseDao.getBySemester(it.id).first() },
            schedules = schedules,
            rooms = roomDao.getAllOnce().filter { !deleteSemester || it.id in roomIds },
            exams = semesters.flatMap { examDao.getBySemester(it.id).first() },
            changes = semesters.flatMap { getScheduleChanges(it.id).first() }
        )
    }

    suspend fun undoDeletion(removed: DeletedItems) = database.withTransaction {
        removed.owner?.let { check(courseDao.getById(it.id) == it) }
        removed.semester?.let { semesterDao.insert(it) }
        for ((semesterId, courses) in removed.courses.groupBy { it.semesterId }) {
            val existing = courseDao.getBySemester(semesterId).first().map { it.name to it.teacher }.toSet()
            for (course in courses) {
                check((course.name to course.teacher) !in existing)
                courseDao.insert(course)
            }
        }
        val rooms = removed.rooms.associate { room ->
            val id = roomDao.getByName(room.name)?.id ?: roomDao.insert(room)
            check(id > 0)
            room.id to id
        }
        // 仅校验保留下来的课程，避免批量恢复时把原有的重叠排课当成新冲突。
        if (removed.owner != null) {
            for (slot in removed.schedules) {
                check(scheduleDao.findDuplicate(slot.courseId, slot.dayOfWeek, slot.startPeriod, slot.endPeriod,
                    slot.startWeek, slot.endWeek, slot.weekType) == null)
            }
        }
        for (slot in removed.schedules) {
            scheduleDao.insert(slot.copy(roomId = slot.roomId?.let(rooms::getValue)))
        }
        removed.exams.forEach { examDao.insert(it) }
        removed.changes.forEach { database.scheduleChangeDao().save(it) }
    }

    /** 回收不再被任何时段引用的教室（编辑清空教室后调用） */
    suspend fun deleteUnusedRooms() = roomDao.deleteUnused()

    suspend fun insertCourseWithSchedules(
        course: Course,
        schedules: List<Schedule>,
        roomName: String,
        existingCourseId: Long? = null
    ): Long = database.withTransaction {
        val existing = existingCourseId?.let { courseDao.getById(it) }?.takeIf {
            it.semesterId == course.semesterId && it.name == course.name && it.teacher == course.teacher
        }
        val pending = if (existing == null) schedules else schedules.filterNot { schedule ->
            scheduleDao.findDuplicate(
                existing.id, schedule.dayOfWeek, schedule.startPeriod, schedule.endPeriod,
                schedule.startWeek, schedule.endWeek, schedule.weekType
            ) != null
        }
        require(pending.isNotEmpty()) { "该课程已有这一时段，请调整星期、节次或周次" }
        val roomId = roomName.takeIf { it.isNotBlank() }?.let {
            insertRoom(Room(name = it)).also { id -> check(id > 0) { "无法保存教室" } }
        }
        val courseId = existing?.id ?: courseDao.insert(course)
        for (schedule in pending) {
            scheduleDao.insert(schedule.copy(courseId = courseId, roomId = roomId))
        }
        courseId
    }

    suspend fun appendCourseSchedules(courseId: Long, schedules: List<Schedule>, room: String) = database.withTransaction {
        val course = requireNotNull(courseDao.getById(courseId)) { "课程已不存在" }
        insertCourseWithSchedules(course, schedules, room, courseId)
    }

    suspend fun scheduleCourseOnDate(
        semesterId: Long,
        courseId: Long,
        date: LocalDate,
        startPeriod: Int,
        endPeriod: Int,
        roomName: String,
        allowConflict: Boolean
    ): List<String> = database.withTransaction {
        val semester = requireNotNull(semesterDao.getById(semesterId)) { "学期已不存在" }
        val course = requireNotNull(courseDao.getById(courseId)?.takeIf { it.semesterId == semesterId }) {
            "这门课程已不在当前学期"
        }
        require(startPeriod in 1..endPeriod && endPeriod <= semester.periodCount) { "请检查起止节次" }
        val start = Instant.ofEpochMilli(semester.startDate).atZone(ZoneId.systemDefault()).toLocalDate()
        val offset = date.toEpochDay() - start.toEpochDay() + start.dayOfWeek.value - 1
        require(offset in 0L until semester.totalWeeks.toLong() * 7) { "请选择学期内的日期" }
        val overlapping = scheduleOccurrences(
            date, start, semester.totalWeeks, getSchedulesBySemester(semesterId).first(),
            getScheduleChanges(semesterId).first()
        ).map { it.schedule }.filter { it.startPeriod <= endPeriod && it.endPeriod >= startPeriod }
        require(overlapping.none { it.courseId == courseId && it.startPeriod == startPeriod && it.endPeriod == endPeriod }) {
            "这门课当天已经安排了相同节次"
        }
        if (overlapping.isNotEmpty() && !allowConflict) {
            val names = getCoursesBySemester(semesterId).first().associate { it.id to it.name }
            return@withTransaction overlapping.map { names[it.courseId] ?: "课程" }.distinct()
        }
        val week = (offset / 7).toInt() + 1
        val slot = Schedule(
            courseId = courseId, dayOfWeek = date.dayOfWeek.value,
            startPeriod = startPeriod, endPeriod = endPeriod, startWeek = week, endWeek = week
        )
        insertCourseWithSchedules(course, listOf(slot), roomName.trim(), courseId)
        emptyList()
    }

    suspend fun replaceSchedules(
        course: Course,
        oldSchedules: List<Schedule>,
        newSchedules: List<Schedule>,
        roomName: String,
        updateCourseInfo: Boolean = true
    ) = database.withTransaction {
        val semester = semesterDao.getById(course.semesterId) ?: return@withTransaction
        val start = Instant.ofEpochMilli(semester.startDate).atZone(ZoneId.systemDefault()).toLocalDate()
        val firstDay = start.toEpochDay() - start.dayOfWeek.value + 1
        val changesDao = database.scheduleChangeDao()
        val changes = changesDao.getBySchedules(oldSchedules.map { it.id })
        val roomId = roomName.trim().takeIf { it.isNotEmpty() }?.let {
            insertRoom(Room(name = it)).also { id -> check(id > 0) { "无法保存教室" } }
        }
        if (updateCourseInfo) courseDao.update(course)
        oldSchedules.forEach { scheduleDao.delete(it) }
        val replacements = newSchedules.map {
            it to scheduleDao.insert(it.copy(courseId = course.id, roomId = roomId))
        }
        for (change in changes) {
            val offset = change.originalDay - firstDay
            if (offset !in 0L until semester.totalWeeks.toLong() * 7) continue
            val week = (offset / 7).toInt() + 1
            val (replacement, id) = replacements.firstOrNull { (schedule, _) ->
                DateUtils.isScheduleActive(schedule.startWeek, schedule.endWeek, schedule.weekType, week)
            } ?: continue
            val originalDay = firstDay + (week - 1) * 7L + replacement.dayOfWeek - 1
            changesDao.save(change.copy(scheduleId = id, originalDay = originalDay))
        }
        roomDao.deleteUnused()
    }

    /** 清除所有课程相关数据（课程/课表/考试/教室），保留学期设置 */
    suspend fun clearAllCourseData() = database.withTransaction {
        val removed = captureCourses(semesterDao.getAll().first(), deleteSemester = false)
        scheduleDao.deleteAll()
        examDao.deleteAll()
        courseDao.deleteAll()
        roomDao.deleteAll()
        removed
    }

    /** 批量导入（幂等）：学期内同名课程复用，已存在的同课程同时段跳过；每时段独立解析并复用同名教室 */
    suspend fun importCourses(
        semesterId: Long,
        courses: List<Triple<String, String, List<Pair<Schedule, String?>>>>,
        updates: List<ImportUpdate>
    ): CourseImportResult = database.withTransaction {
        for (update in updates) {
            when (update) {
                is ImportUpdate.Teacher -> {
                    val course = courseDao.getById(update.course.id)
                    check(course != null && course.semesterId == semesterId &&
                        course.name == update.course.name && course.teacher == update.course.teacher) {
                        "课程已变更，请重新预览后再导入"
                    }
                    courseDao.update(course.copy(teacher = update.newName))
                }
                is ImportUpdate.Room -> {
                    val course = courseDao.getById(update.course.id)
                    val schedule = scheduleDao.getById(update.schedule.id)
                    val roomName = schedule?.roomId?.let { roomDao.getById(it)?.name }.orEmpty()
                    check(course != null && course.semesterId == semesterId && course.name == update.course.name &&
                        schedule == update.schedule && roomName == update.oldName) {
                        "排课或教室已变更，请重新预览后再导入"
                    }
                    val roomId = insertRoom(Room(name = update.newName))
                    check(roomId > 0) { "无法保存教室" }
                    scheduleDao.update(update.schedule.copy(roomId = roomId))
                }
            }
        }
        val importedNames = mutableSetOf<String>()
        var schedulesImported = 0
        val (scheduled, catalogOnly) = courses.partition { it.third.isNotEmpty() }
        for ((name, teacher, schedules) in scheduled) {
            val added = importCourseWithSchedules(semesterId, name, teacher, schedules)
            if (added > 0) importedNames.add(name)
            schedulesImported += added
        }
        var registered = 0
        for ((name, teacher) in catalogOnly) {
            if (courseDao.getByNameInSemester(semesterId, name) == null) {
                courseDao.insert(Course(semesterId = semesterId, name = name, teacher = teacher, color = "0"))
                registered++
            }
        }
        CourseImportResult(importedNames.size, schedulesImported, updates.size, registered)
    }

    private suspend fun importCourseWithSchedules(
        semesterId: Long,
        name: String,
        teacher: String,
        schedules: List<Pair<Schedule, String?>>
    ): Int {
        val courseId = courseDao.getByNameInSemester(semesterId, name)?.id
            ?: courseDao.insert(Course(semesterId = semesterId, name = name, teacher = teacher, color = "0"))
        var added = 0
        for ((sched, roomName) in schedules) {
            val duplicate = scheduleDao.findDuplicate(
                courseId = courseId, dayOfWeek = sched.dayOfWeek,
                startPeriod = sched.startPeriod, endPeriod = sched.endPeriod,
                startWeek = sched.startWeek, endWeek = sched.endWeek, weekType = sched.weekType
            )
            if (duplicate != null) continue
            val roomId = roomName?.takeIf { it.isNotBlank() }?.let { insertRoom(Room(name = it)) }
            scheduleDao.insert(sched.copy(courseId = courseId, roomId = roomId))
            added++
        }
        return added
    }
}
