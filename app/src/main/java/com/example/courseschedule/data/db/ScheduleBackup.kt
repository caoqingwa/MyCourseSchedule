package com.example.courseschedule.data.db

import android.database.Cursor
import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalTime

class ScheduleBackup private constructor(
    private val tables: JSONObject,
    val createdAt: Long?,
    val selectedSemesterId: Long
) {
    val semesterNames: List<String>
        get() = tables.getJSONArray("semesters").let { rows ->
            (0 until rows.length()).map { rows.getJSONArray(it).getString(1) }
        }
    val courseCount: Int get() = tables.getJSONArray("courses").length()
    val scheduleCount: Int get() = tables.getJSONArray("schedules").length()
    val examCount: Int get() = tables.getJSONArray("exams").length()
    val changeCount: Int get() = tables.getJSONArray("schedule_changes").length()

    fun encode(): ByteArray = JSONObject()
        .put("format", 1)
        .put("tables", tables)
        .put("createdAt", createdAt)
        .put("selectedSemesterId", selectedSemesterId)
        .toString().toByteArray(Charsets.UTF_8)
        .also { require(it.size <= MAX_BYTES) { "备份文件超过 8 MB" } }

    suspend fun restore(database: AppDatabase) = database.withTransaction {
        val sqlite = database.openHelper.writableDatabase
        for (table in columns.keys.reversed()) sqlite.execSQL("DELETE FROM $table")
        for ((table, fields) in columns) {
            val rows = tables.getJSONArray(table)
            val placeholders = fields.joinToString(",") { "?" }
            val insert = "INSERT INTO $table (${fields.joinToString(",")}) VALUES ($placeholders)"
            for (i in 0 until rows.length()) {
                val row = rows.getJSONArray(i)
                val args = Array<Any?>(fields.size) { index -> row.get(index).takeUnless { it == JSONObject.NULL } }
                sqlite.execSQL(insert, args)
            }
        }
        tables.optJSONObject(SHORT_NAMES)?.let { names ->
            for (key in names.keys()) {
                sqlite.execSQL("UPDATE courses SET shortName = ? WHERE id = ?", arrayOf(names.getString(key), key.toLong()))
            }
        }
        sqlite.query("PRAGMA foreign_key_check").use {
            require(!it.moveToFirst()) { "备份中的数据关联不完整" }
        }
        sqlite.query(
            """SELECT 1 FROM schedules s
                LEFT JOIN rooms r ON r.id = s.roomId
                WHERE s.roomId IS NOT NULL AND r.id IS NULL LIMIT 1"""
        ).use {
            require(!it.moveToFirst()) { "备份中的排课引用了不存在的教室" }
        }
    }

    companion object {
        private val columns = linkedMapOf(
            "semesters" to listOf("id", "name", "startDate", "totalWeeks", "periodCount", "weekDays", "periodTimesJson"),
            "rooms" to listOf("id", "name", "building"),
            "courses" to listOf("id", "semesterId", "name", "teacher", "color", "roomId"),
            "schedules" to listOf("id", "courseId", "dayOfWeek", "startPeriod", "endPeriod", "startWeek", "endWeek", "weekType", "roomId"),
            "exams" to listOf("id", "courseId", "examDate", "reminderHours", "notes"),
            "schedule_changes" to listOf("scheduleId", "originalDay", "targetDay", "startPeriod", "endPeriod", "roomName", "keepOriginal")
        )
        // v2.5.0 按固定列数读取课程。简称单独存放，旧版恢复时会忽略这项。
        private const val SHORT_NAMES = "courseShortNames"
        private const val MAX_BYTES = 8 * 1024 * 1024
        private val textFields = setOf("name", "periodTimesJson", "building", "teacher", "color", "notes", "roomName")
        private val nullableFields = setOf("building", "roomId", "notes", "targetDay", "roomName")

        fun read(input: InputStream, allowEmpty: Boolean = false): ScheduleBackup {
            val bytes = input.readNBytesCompat()
            val root = JSONObject(bytes.toString(Charsets.UTF_8))
            require(root.getInt("format") == 1) { "不支持此备份格式" }
            val tables = root.getJSONObject("tables")
            for ((table, fields) in columns) {
                val rows = tables.getJSONArray(table)
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONArray(i)
                    require(row.length() == fields.size) { "备份字段不完整" }
                    for (index in fields.indices) {
                        val field = fields[index]
                        val value = row.get(index)
                        val valid = when {
                            value == JSONObject.NULL -> field in nullableFields
                            field in textFields -> value is String
                            else -> value is Int || value is Long
                        }
                        require(valid) { "备份字段无效：$table.$field" }
                    }
                    validateRow(table, row)
                }
            }
            if (tables.has(SHORT_NAMES)) {
                val names = tables.getJSONObject(SHORT_NAMES)
                for (key in names.keys()) {
                    require(key.toLongOrNull() != null && names.get(key) is String && names.getString(key).isNotBlank()) {
                        "备份中的课程简称无效"
                    }
                }
            }
            require(allowEmpty || tables.getJSONArray("semesters").length() > 0) { "备份中没有学期" }
            return ScheduleBackup(
                tables,
                root.optLong("createdAt").takeIf { it > 0 },
                root.optLong("selectedSemesterId")
            )
        }

        private fun validateRow(table: String, row: JSONArray) {
            when (table) {
                "semesters" -> {
                    require(row.getLong(3) in 1L..30L && row.getLong(4) in 1L..24L &&
                        row.getLong(5) in setOf(5L, 7L)) { "备份中的学期设置无效" }
                    val times = JSONArray(row.getString(6))
                    for (index in 0 until times.length()) {
                        val period = times.getJSONObject(index)
                        LocalTime.parse(period.getString("start"))
                        LocalTime.parse(period.getString("end"))
                    }
                }
                "schedules" -> require(
                    row.getLong(2) in 1L..7L && row.getLong(3) in 1L..24L &&
                        row.getLong(4) in row.getLong(3)..24L &&
                        row.getLong(5) in 1L..30L && row.getLong(6) in row.getLong(5)..30L &&
                        row.getLong(7) in 0L..2L
                ) { "备份中的排课范围无效" }
                "exams" -> require(row.getLong(3) in 0L..Int.MAX_VALUE.toLong()) {
                    "备份中的考试提前提醒时间无效"
                }
                "schedule_changes" -> {
                    LocalDate.ofEpochDay(row.getLong(1))
                    if (!row.isNull(2)) LocalDate.ofEpochDay(row.getLong(2))
                    require(row.getLong(3) in 1L..24L && row.getLong(4) in row.getLong(3)..24L &&
                        row.getLong(6) in 0L..1L) { "备份中的单次调课无效" }
                }
            }
        }

        private fun InputStream.readNBytesCompat(): ByteArray {
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = read(buffer)
                if (count < 0) break
                require(output.size() + count <= MAX_BYTES) { "备份文件超过 8 MB" }
                output.write(buffer, 0, count)
            }
            return output.toByteArray()
        }

        suspend fun capture(database: AppDatabase, selectedSemesterId: Long): ScheduleBackup = database.withTransaction {
            val tables = JSONObject()
            for ((table, fields) in columns) {
                val rows = JSONArray()
                database.query(SimpleSQLiteQuery("SELECT ${fields.joinToString(",")} FROM $table")).use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = JSONArray()
                        for (index in fields.indices) {
                            row.put(when (cursor.getType(index)) {
                                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                                else -> cursor.getString(index)
                            })
                        }
                        rows.put(row)
                    }
                }
                tables.put(table, rows)
            }
            val names = JSONObject()
            database.query(SimpleSQLiteQuery("SELECT id, shortName FROM courses WHERE shortName IS NOT NULL")).use { cursor ->
                while (cursor.moveToNext()) names.put(cursor.getLong(0).toString(), cursor.getString(1))
            }
            if (names.length() > 0) tables.put(SHORT_NAMES, names)
            ScheduleBackup(tables, System.currentTimeMillis(), selectedSemesterId)
        }
    }
}
