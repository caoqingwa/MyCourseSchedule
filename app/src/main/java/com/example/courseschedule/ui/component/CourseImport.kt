package com.example.courseschedule.ui.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.courseschedule.data.importer.CourseImportResult
import com.example.courseschedule.data.importer.ImportedCourse
import com.example.courseschedule.data.importer.ImportUpdate
import com.example.courseschedule.data.importer.ImportWorksheet
import com.example.courseschedule.data.importer.ParsedCourseImport
import com.example.courseschedule.data.importer.XlsxCourseParser
import com.example.courseschedule.data.importer.XlsxCourseWriter
import com.example.courseschedule.ui.screen.week.WeekViewModel.ImportPreview
import com.example.courseschedule.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CourseImportFlow(
    requestKey: Int,
    onRequestHandled: () -> Unit,
    previewImport: suspend (ParsedCourseImport) -> ImportPreview,
    importCourses: suspend (Long, List<ImportedCourse>, List<ImportUpdate>) -> CourseImportResult,
) {
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    var progress by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CourseImportResult?>(null) }
    var worksheets by remember { mutableStateOf(emptyList<ImportWorksheet>()) }
    var preview by remember { mutableStateOf<ImportPreview?>(null) }

    fun perform(label: String, action: suspend () -> Unit) {
        if (progress != null) return
        progress = label
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "无法导入课表"
            } finally {
                progress = null
            }
        }
    }

    suspend fun prepare(sheet: ImportWorksheet) {
        require(sheet.data.courses.isNotEmpty() || sheet.data.issues.isNotEmpty()) {
            "「${sheet.name}」没有课程。请填写模板后重新导入。"
        }
        preview = withContext(Dispatchers.Default) { previewImport(sheet.data) }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) perform("正在读取课表") {
            val sheets = withContext(Dispatchers.IO) {
                resolver.openInputStream(uri)?.use(XlsxCourseParser::parse)
                    ?: error("无法读取课表文件")
            }
            if (sheets.size == 1) prepare(sheets.single()) else worksheets = sheets
        }
    }

    LaunchedEffect(requestKey) {
        if (requestKey > 0) {
            onRequestHandled()
            importLauncher.launch(arrayOf(XlsxCourseWriter.MIME_TYPE, "application/octet-stream", "*/*"))
        }
    }

    if (worksheets.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { worksheets = emptyList() },
            title = { Text("选择课表工作表") },
            text = {
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(worksheets) { sheet ->
                        ListItem(
                            headlineContent = { Text(sheet.name) },
                            supportingContent = { Text("${sheet.data.courses.size} 条课程记录") },
                            modifier = Modifier.clickable {
                                worksheets = emptyList()
                                perform("正在准备导入预览") { prepare(sheet) }
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { worksheets = emptyList() }) { Text("取消") } }
        )
    }

    preview?.let { plan ->
        var applyUpdates by remember(plan) { mutableStateOf(false) }
        var includeConflicts by remember(plan) { mutableStateOf(false) }
        var showCourses by remember(plan) { mutableStateOf(false) }
        var showUpdates by remember(plan) { mutableStateOf(false) }
        var showIssues by remember(plan) { mutableStateOf(false) }
        var showConflicts by remember(plan) { mutableStateOf(false) }
        val conflictCount = plan.scheduleCount - plan.scheduleCountWithoutConflicts
        val courses = if (includeConflicts) plan.courses else plan.coursesWithoutConflicts
        val registrations = if (includeConflicts) plan.registrations else plan.registrationsWithoutConflicts
        val count = if (includeConflicts) plan.scheduleCount else plan.scheduleCountWithoutConflicts
        val updates = if (applyUpdates) plan.updates else emptyList()
        val hasOptions = plan.scheduleCount > 0 || plan.catalogCourses.isNotEmpty() || plan.updates.isNotEmpty()
        val hasSelection = count > 0 || registrations.isNotEmpty() || updates.isNotEmpty()
        val busy = progress != null

        fun save() {
            perform("正在保存课表") {
                result = importCourses(plan.semesterId, courses + registrations, updates)
                preview = null
            }
        }

        AlertDialog(
            onDismissRequest = { if (!busy) preview = null },
            title = { Text("导入预览") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("导入到 ${plan.semesterName}", style = MaterialTheme.typography.bodyMedium)
                                val outcome = buildList {
                                    if (count > 0) add("新增 $count 个时段")
                                    if (registrations.isNotEmpty()) add("登记 ${registrations.size} 门未排课课程")
                                    if (updates.isNotEmpty()) add("更新 ${updates.size} 项已有信息")
                                }.joinToString("，").ifEmpty {
                                    when {
                                        conflictCount > 0 -> "跳过冲突后没有可导入的时段"
                                        plan.updates.isNotEmpty() -> "本次仅有已有信息变更"
                                        else -> "没有待导入的课程或时段"
                                    }
                                }
                                Text(outcome, style = MaterialTheme.typography.titleMedium)
                                if (plan.duplicates > 0) {
                                    Text("自动跳过 ${plan.duplicates} 个重复时段", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (conflictCount > 0) {
                        item {
                            val label = if (includeConflicts) "将导入 $conflictCount 个冲突时段" else "跳过 $conflictCount 个冲突时段"
                            ImportDetailsHeader(label, showConflicts) { showConflicts = !showConflicts }
                            ImportOption("也导入冲突时段", includeConflicts, enabled = !busy) { includeConflicts = it }
                            if (includeConflicts) {
                                Text("导入后这些课程会在课表上重叠。", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (showConflicts) items(plan.conflicts) {
                            val slot = it.schedule
                            val day = DateUtils.DAY_NAMES_7[slot.dayOfWeek - 1]
                            ImportDetail("第 ${it.sourceRow} 行 · ${it.importedCourseName} 与 ${it.existingName}\n" +
                                "$day 第 ${slot.startPeriod}–${slot.endPeriod} 节")
                        }
                    }
                    if (plan.updates.isNotEmpty()) {
                        item {
                            ImportDetailsHeader("教师或教室变更（${plan.updates.size} 项）", showUpdates) { showUpdates = !showUpdates }
                            ImportOption("应用变更", applyUpdates, enabled = !busy) { applyUpdates = it }
                        }
                        if (showUpdates) items(plan.updates) { ImportDetail(it.description) }
                    }
                    if (courses.isNotEmpty() || registrations.isNotEmpty()) {
                        item { ImportDetailsHeader("待导入课程", showCourses) { showCourses = !showCourses } }
                        if (showCourses) {
                            items(courses) { ImportDetail("${it.name} · ${it.schedules.size} 个时段") }
                            items(registrations) { ImportDetail("${it.name} · 未排课") }
                        }
                    }
                    if (plan.issues.isNotEmpty()) {
                        item {
                            ImportDetailsHeader("跳过项（${plan.issues.size}）", showIssues) { showIssues = !showIssues }
                        }
                        if (showIssues) items(plan.issues) { ImportDetail("第 ${it.row} 行 · ${it.reason}") }
                    }
                }
            },
            confirmButton = {
                if (hasOptions) {
                    Button(enabled = hasSelection && !busy, onClick = ::save) {
                        Text(when {
                            count > 0 && registrations.isNotEmpty() -> "确认导入"
                            count > 0 -> "导入 $count 个时段"
                            registrations.isNotEmpty() -> "导入 ${registrations.size} 门课程"
                            updates.isNotEmpty() -> "更新 ${updates.size} 项"
                            else -> "导入"
                        })
                    }
                } else {
                    TextButton(onClick = { preview = null }) { Text("关闭") }
                }
            },
            dismissButton = {
                if (hasOptions) TextButton(enabled = !busy, onClick = { preview = null }) { Text("取消") }
            }
        )
    }

    progress?.let { label ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(label) },
            text = { CircularProgressIndicator() },
            confirmButton = {}
        )
    }
    result?.let {
        val summary = buildList {
            if (it.scheduleCount > 0) add("为 ${it.courseCount} 门课程新增 ${it.scheduleCount} 个时段")
            if (it.registeredCount > 0) add("已登记 ${it.registeredCount} 门未排课课程，可在学期课程总览查看")
            if (it.updateCount > 0) add("更新 ${it.updateCount} 项已有信息")
        }.joinToString("\n")
        AlertDialog(
            onDismissRequest = { result = null },
            title = { Text("导入完成") },
            text = { Text(summary.ifEmpty { "课表没有变化。" }) },
            confirmButton = { TextButton(onClick = { result = null }) { Text("确定") } }
        )
    }
    error?.let {
        AlertDialog(
            onDismissRequest = { error = null },
            title = { Text("导入失败") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { error = null }) { Text("确定") } }
        )
    }
}

@Composable
private fun ImportDetailsHeader(label: String, expanded: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = if (expanded) "已展开" else "已收起" }.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
    }
}

@Composable
private fun ImportOption(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(
            value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange
        ).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ImportDetail(text: String) {
    Text(text, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}
