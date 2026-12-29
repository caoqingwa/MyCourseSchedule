package com.example.courseschedule.ui.component

import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CourseHintTest {
    private val course = Course(semesterId = 1, name = "计算机网络", teacher = "", color = "0", shortName = "计网")
    private val first = CourseWithSchedule(course, Schedule(
        courseId = 1, dayOfWeek = 2, startPeriod = 1, endPeriod = 2, startWeek = 1, endWeek = 12
    ), roomName = "A101")
    private val next = first.copy(schedule = first.schedule.copy(startPeriod = 3, endPeriod = 4))
    private val label = "下一节 · 计算机网络 第3–4节"

    @Test
    fun usesActualRoomAndFullCourseName() {
        assertEquals("$label · 同一教室", nextCourseHint(first, next.copy(roomName = " A101 ")))
        assertEquals("$label · 换到 B202", nextCourseHint(first, next.copy(roomName = "B202")))
    }

    @Test
    fun avoidsGuessingWhenRoomsAreUnknownOrPeriodsOverlap() {
        assertNull(nextCourseHint(first, null))
        assertEquals(label, nextCourseHint(first, next.copy(roomName = "")))
        assertEquals("$label · A101", nextCourseHint(first.copy(roomName = null), next))
        assertEquals("$label · 时间重叠", nextCourseHint(first.copy(schedule = first.schedule.copy(endPeriod = 3)), next))
    }
}
