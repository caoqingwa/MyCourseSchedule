package com.example.courseschedule.data

import android.content.ContextWrapper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.courseschedule.data.db.AppDatabase
import com.example.courseschedule.data.db.ScheduleBackup
import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Exam
import com.example.courseschedule.data.db.entity.Room as CourseRoom
import com.example.courseschedule.data.db.entity.Schedule
import com.example.courseschedule.data.db.entity.ScheduleChange
import com.example.courseschedule.data.db.entity.Semester
import com.example.courseschedule.data.importer.ImportedCourse
import com.example.courseschedule.data.importer.ImportedSchedule
import com.example.courseschedule.data.importer.ParsedCourseImport
import com.example.courseschedule.data.importer.XlsxCourseParser
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.ui.screen.week.WeekViewModel
import com.example.courseschedule.util.SettingsPrefs
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class CourseTransferTest {
    @Test
    fun shortNameSurvivesBackupAndLegacyRowsDefaultToFullName() = runBlocking {
        withRepository { repository, _ ->
            val repo = repository()
            val term = repo.insertSemester(Semester(name = "春季", startDate = 0, totalWeeks = 18))
            repo.registerCourse(term, "计算机组成原理", "李老师", " 计组 ")
            val course = repo.getCoursesBySemester(term).first().single()
            assertEquals("计组", course.shortName)
            val backup = repo.captureBackup().encode()
            val old = JSONObject(backup.toString(Charsets.UTF_8))
            assertEquals(1, old.getInt("format"))
            assertEquals(6, old.getJSONObject("tables").getJSONArray("courses").getJSONArray(0).length())
            old.getJSONObject("tables").remove("courseShortNames")
            repo.restoreBackup(ScheduleBackup.read(old.toString().byteInputStream()))
            assertEquals(course.copy(shortName = null), repo.getCourseById(course.id))
            repo.restoreBackup(ScheduleBackup.read(backup.inputStream()))
            assertEquals(course, repo.getCourseById(course.id))
        }
    }

    @Test
    fun undoRestoresDependentRecordsAndKeepsOtherChanges() = runBlocking {
        withRepository { repository, _ ->
            val repo = repository()
            val term = repo.insertSemester(Semester(name = "秋季", startDate = 0, totalWeeks = 18))
            val course = Course(semesterId = term, name = "高等数学", teacher = "", color = "0", shortName = "高数")
            val slot = Schedule(courseId = 0, dayOfWeek = 1, startPeriod = 1, endPeriod = 2, startWeek = 1, endWeek = 3)
            val id = repo.insertCourseWithSchedules(course, listOf(slot, slot.copy(startWeek = 6, endWeek = 8)), "A101")
            val original = repo.getSchedulesByCourse(id).sortedBy { it.id }
            val change = ScheduleChange(original.first().id, 4, 5, 3, 4, "B202")
            repo.saveScheduleChange(change)
            val examId = repo.insertExam(Exam(courseId = id, examDate = 1_800_000_000_000L))

            val removed = repo.deleteScheduleWithCourseIfOrphan(original.first().id)
            assertEquals(null, repo.getCourseById(id))
            assertEquals(null, repo.getExamDao().getById(examId))
            repo.registerCourse(term, "体育", "")
            repo.undoDeletion(removed)
            assertEquals(2, repo.getCoursesBySemester(term).first().size)
            assertEquals(course.copy(id = id), repo.getCourseById(id))
            assertEquals(original, repo.getSchedulesByCourse(id).sortedBy { it.id })
            assertEquals(change, repo.getScheduleChanges(term).first().single())
            val exam = checkNotNull(repo.getExamDao().getById(examId))
            repo.undoDeletion(repo.deleteExam(exam))
            assertEquals(exam, repo.getExamDao().getById(examId))

            repo.undoDeletion(repo.deleteSemester(checkNotNull(repo.getSemesterById(term))))
            assertEquals(change, repo.getScheduleChanges(term).first().single())
            repo.undoDeletion(repo.clearAllCourseData())
            assertEquals(exam, repo.getExamDao().getById(examId))
            assertEquals("A101", repo.getAllRoomsOnce().single().name)
        }
    }

    @Test
    fun undoRejectsRecreatedSlotWithoutChangingNewData() = runBlocking {
        withRepository { repository, _ ->
            val repo = repository()
            val term = repo.insertSemester(Semester(name = "秋季", startDate = 0, totalWeeks = 18))
            val course = Course(semesterId = term, name = "化学", teacher = "", color = "0")
            val slot = Schedule(courseId = 0, dayOfWeek = 1, startPeriod = 1, endPeriod = 2, startWeek = 1, endWeek = 3)
            val courseId = repo.insertCourseWithSchedules(course, listOf(slot), "A101")
            val removed = repo.deleteScheduleWithCourseIfOrphan(repo.getSchedulesByCourse(courseId).single().id, true)
            repo.appendCourseSchedules(courseId, listOf(slot.copy(courseId = courseId)), "B202")
            assertTrue(runCatching { repo.undoDeletion(removed) }.isFailure)
            assertEquals("B202", repo.getAllRoomsOnce().single().name)
            assertEquals(1, repo.getSchedulesByCourse(courseId).size)
        }
    }

    @Test
    fun editingAndRemovingLastSlotKeepsCourseAndExam() = runBlocking {
        withRepository { repository, context ->
            val repo = repository()
            val vm = WeekViewModel(repo, context)
            try {
                val semesterId = repo.insertSemester(Semester(name = "学期", startDate = 0, totalWeeks = 20))
                repo.registerCourse(semesterId, "实习", "")
                val id = repo.getCoursesBySemester(semesterId).first().single().id
                val examId = repo.insertExam(Exam(courseId = id, examDate = 1_800_000_000_000L))
                vm.addSchedulesToCourse(id, 2, setOf(1, 3, 5), 1, 2, "A101")
                vm.updateCourseInfo(id, "生产实习", "王老师")
                val slot = repo.getSchedulesByCourse(id).single()
                vm.updateCourseAndSchedule(id, slot.id, "实习", "", "B202", 3, setOf(2, 4, 7), 3, 4,
                    updateCourseInfo = false)
                val updated = repo.getSchedulesByCourse(id)
                assertEquals(setOf(2, 4, 7), updated.map { it.startWeek }.toSet())
                vm.deleteSchedule(updated.first().id, keepCourse = true)
                assertTrue(repo.getSchedulesByCourse(id).isEmpty())
                assertEquals("生产实习", repo.getCourseById(id)?.name)
                assertEquals("王老师", repo.getCourseById(id)?.teacher)
                assertEquals(id, repo.getExamDao().getById(examId)?.courseId)
            } finally {
                vm.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun importingACatalogCourseDoesNotCreateASlotOrDuplicateTheCourse() = runBlocking {
        withRepository { repository, context ->
            val repo = repository()
            val viewModel = WeekViewModel(repo, context)
            try {
                val semesterId = repo.insertSemester(Semester(name = "学期", startDate = 0, totalWeeks = 20))
                SettingsPrefs.selectSemester(semesterId)
                val workbook = ParsedCourseImport(listOf(ImportedCourse("生产实习", "教师", emptyList(), 2)), emptyList())
                val preview = viewModel.previewImport(workbook)
                assertEquals(0, preview.scheduleCount)
                assertEquals(1, preview.registrationsWithoutConflicts.size)
                val result = viewModel.importParsedCourses(semesterId, preview.registrationsWithoutConflicts, emptyList())
                assertEquals(1, result.registeredCount)
                val course = repo.getCoursesBySemester(semesterId).first().single()
                assertEquals("生产实习", course.name)
                assertEquals("教师", course.teacher)
                assertTrue(repo.getSchedulesByCourse(course.id).isEmpty())
                assertTrue(viewModel.previewImport(workbook).registrations.isEmpty())
                assertEquals(0, viewModel.importParsedCourses(semesterId, preview.registrations, emptyList()).registeredCount)
                assertEquals(1, repo.getCoursesBySemester(semesterId).first().size)
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
    }

    @Test
    fun registeredCourseCanAddOneDateAfterItsRegularClassesEnd() = runBlocking {
        withRepository { repository, _ ->
            val repo = repository()
            val start = LocalDate.of(2026, 9, 9)
            val semesterId = repo.insertSemester(Semester(
                name = "学期", startDate = start.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), totalWeeks = 4
            ))
            repo.registerCourse(semesterId, " 实习 ", "")
            val course = repo.getCoursesBySemester(semesterId).first().single()
            assertEquals("实习", course.name)
            assertTrue(repo.getSchedulesByCourse(course.id).isEmpty())

            val original = Schedule(courseId = course.id, dayOfWeek = 3, startPeriod = 1, endPeriod = 2, startWeek = 1, endWeek = 1)
            val originalId = repo.insertSchedule(original)
            val target = LocalDate.of(2026, 9, 26)
            assertTrue(repo.scheduleCourseOnDate(semesterId, course.id, target, 4, 4, "实训室", false).isEmpty())
            val slots = repo.getSchedulesByCourse(course.id)
            assertEquals(original.copy(id = originalId), slots.single { it.id == originalId })
            val extra = slots.single { it.id != originalId }
            assertEquals(6, extra.dayOfWeek)
            assertEquals(3, extra.startWeek)
            assertEquals(3, extra.endWeek)
            assertEquals(4, extra.startPeriod)
            assertEquals("实训室", extra.roomId?.let { repo.getRoomById(it)?.name })
            assertTrue(runCatching {
                repo.scheduleCourseOnDate(semesterId, course.id, target, 4, 4, "另一间", true)
            }.isFailure)
            assertEquals(1, repo.getCoursesBySemester(semesterId).first().size)
            assertEquals(2, repo.getSchedulesByCourse(course.id).size)
        }
    }

    @Test
    fun addingAnotherSlotKeepsOneCourseAndSeparateRooms() = runBlocking {
        withRepository { repository, _ ->
            val repo = repository()
            val semesterId = repo.insertSemester(Semester(name = "学期", startDate = 0, totalWeeks = 20))
            val course = Course(semesterId = semesterId, name = "数学", teacher = "教师", color = "0")
            val first = Schedule(courseId = 0, dayOfWeek = 1, startPeriod = 1, endPeriod = 2, startWeek = 1, endWeek = 16)
            val second = first.copy(startPeriod = 4, endPeriod = 5)
            val courseId = repo.insertCourseWithSchedules(course, listOf(first), "教室 A")
            assertEquals(courseId, repo.insertCourseWithSchedules(course, listOf(second), "教室 B", courseId))
            assertTrue(runCatching { repo.insertCourseWithSchedules(course, listOf(second), "教室 C", courseId) }.isFailure)

            assertEquals(1, repo.getCoursesBySemester(semesterId).first().size)
            val slots = repo.getSchedulesByCourse(courseId).sortedBy { it.startPeriod }
            assertEquals(listOf(1, 4), slots.map { it.startPeriod })
            val rooms = repo.getAllRoomsOnce().associate { it.id to it.name }
            assertEquals(listOf("教室 A", "教室 B"), slots.map { slot -> slot.roomId?.let(rooms::get) })
            assertFalse("教室 C" in rooms.values)
        }
    }

    @Test
    fun unsuccessfulRestoreLeavesPreviousUndoAvailableAfterRepositoryRecreation() = runBlocking {
        withRepository { repository, _ ->
            val repo = repository()
            val semester = Semester(name = "原学期", startDate = 0, totalWeeks = 20)
            val semesterId = repo.insertSemester(semester)
            val courseId = repo.insertCourse(Course(semesterId = semesterId, name = "原课程", teacher = "", color = "0"))
            val scheduleId = repo.insertSchedule(Schedule(
                courseId = courseId, dayOfWeek = 1, startPeriod = 1, endPeriod = 2, startWeek = 1, endWeek = 16
            ))
            val examId = repo.insertExam(Exam(courseId = courseId, examDate = 1_800_000_000_000L, notes = "原考试"))
            repo.saveScheduleChange(ScheduleChange(scheduleId, 4, 5, 1, 2, "新教室"))
            SettingsPrefs.selectSemester(semesterId)
            val before = JSONObject(repo.captureBackup().encode().toString(Charsets.UTF_8))

            val incoming = JSONObject(before.toString()).apply {
                getJSONObject("tables").getJSONArray("semesters").getJSONArray(0).put(1, "恢复后的学期")
                getJSONObject("tables").getJSONArray("courses").getJSONArray(0).put(2, "恢复后的课程")
                remove("createdAt")
                remove("selectedSemesterId")
            }
            fun decode(data: JSONObject) = ScheduleBackup.read(data.toString().byteInputStream())
            repo.restoreBackup(decode(incoming))
            assertEquals("恢复后的课程", repo.getCourseById(courseId)?.name)

            val broken = JSONObject(incoming.toString()).apply {
                getJSONObject("tables").getJSONArray("schedules").getJSONArray(0).put(1, courseId + 100)
            }
            val invalidBackup = decode(broken)
            assertTrue(runCatching { repo.restoreBackup(invalidBackup) }.isFailure)
            assertEquals("恢复后的课程", repo.getCourseById(courseId)?.name)

            val reopened = repository()
            assertTrue(reopened.hasRestoreSnapshot())
            reopened.undoRestore()
            assertEquals("原学期", reopened.getSemesterById(semesterId)?.name)
            assertEquals("原课程", reopened.getCourseById(courseId)?.name)
            assertEquals("原考试", reopened.getExamDao().getById(examId)?.notes)
            assertEquals("新教室", reopened.getScheduleChanges(semesterId).first().single().roomName)
            assertEquals(semesterId, SettingsPrefs.selectedSemesterId.value)
            assertFalse(reopened.hasRestoreSnapshot())
        }
    }

    @Test
    fun reimportAppliesOnlyConfirmedChangesAndExportsSelectedSemester() = runBlocking {
        withRepository { repository, context ->
            val repo = repository()
            val vm = WeekViewModel(repo, context)
            try {
                val semester = Semester(name = "当前学期", startDate = 0, totalWeeks = 20)
                val semesterId = repo.insertSemester(semester)
                val otherSemesterId = repo.insertSemester(semester.copy(name = "另一学期", startDate = 1_000_000_000))
                SettingsPrefs.selectSemester(semesterId)
                val courseId = repo.insertCourse(Course(
                    semesterId = semesterId, name = "数学", teacher = "原教师", color = "0"
                ))
                val roomId = repo.insertRoom(CourseRoom(name = "原教室"))
                val scheduleId = repo.insertSchedule(Schedule(
                    courseId = courseId, dayOfWeek = 1, startPeriod = 1, endPeriod = 2,
                    startWeek = 1, endWeek = 16, roomId = roomId
                ))
                val otherCourseId = repo.insertCourse(Course(
                    semesterId = otherSemesterId, name = "另一学期的课程", teacher = "", color = "0"
                ))
                repo.insertSchedule(Schedule(
                    courseId = otherCourseId, dayOfWeek = 3, startPeriod = 1, endPeriod = 2,
                    startWeek = 1, endWeek = 16
                ))
                repo.saveScheduleChange(ScheduleChange(scheduleId, 4, 5, 1, 2, "临时教室"))
                val slot = ImportedSchedule(1, 1, 2, 1, 16, 0, "新教室")
                val file = ParsedCourseImport(
                    listOf(
                        ImportedCourse("数学", "新教师", listOf(slot), 2),
                        ImportedCourse("英语", "第二位教师", listOf(slot.copy(dayOfWeek = 2)), 3)
                    ),
                    emptyList()
                )

                val initial = vm.previewImport(file)
                assertEquals(2, initial.updates.size)
                assertEquals(listOf("英语"), initial.courses.map { it.name })
                vm.importParsedCourses(semesterId, initial.courses, emptyList())
                assertEquals("原教师", repo.getCourseById(courseId)?.teacher)
                assertEquals(roomId, repo.getSchedulesByCourse(courseId).single().roomId)

                val pending = vm.previewImport(file)
                assertEquals(1, pending.duplicates)
                assertTrue(pending.courses.isEmpty())
                val applied = vm.importParsedCourses(semesterId, emptyList(), pending.updates)
                assertEquals(2, applied.updateCount)
                val unchanged = vm.previewImport(file)
                assertEquals(2, unchanged.duplicates)
                assertTrue(unchanged.updates.isEmpty())
                assertEquals(scheduleId, repo.getScheduleChanges(semesterId).first().single().scheduleId)

                val exported = ByteArrayOutputStream().also { repo.exportSemester(it) }
                val courses = XlsxCourseParser.parse(exported.toByteArray().inputStream()).single().data.courses
                assertEquals(setOf("数学", "英语"), courses.map { it.name }.toSet())
                val math = courses.single { it.name == "数学" }
                assertEquals("新教师", math.teacher)
                assertEquals(slot, math.schedules.single())
            } finally {
                vm.viewModelScope.cancel()
            }
        }
    }

    private suspend fun withRepository(
        test: suspend (() -> CourseRepository, ContextWrapper) -> Unit
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val testContext = instrumentation.context
        val directory = Files.createTempDirectory(testContext.cacheDir.toPath(), "transfer-test").toFile()
        val context = object : ContextWrapper(testContext) {
            override fun getNoBackupFilesDir() = directory
        }
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        SettingsPrefs.init(context)
        try {
            test({
                CourseRepository(
                    database, database.semesterDao(), database.courseDao(), database.scheduleDao(),
                    database.roomDao(), database.examDao(), context
                )
            }, context)
        } finally {
            SettingsPrefs.init(instrumentation.targetContext)
            database.close()
            directory.deleteRecursively()
        }
    }
}
