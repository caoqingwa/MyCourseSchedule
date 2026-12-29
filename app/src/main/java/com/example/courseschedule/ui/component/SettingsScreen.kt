package com.example.courseschedule.ui.component

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.courseschedule.util.AppUpdater
import com.example.courseschedule.data.db.ScheduleBackup
import java.io.OutputStream
import com.example.courseschedule.util.SettingsPrefs
import com.example.courseschedule.util.VersionChecker
import java.io.File

private sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class Result(val latest: String, val hasUpdate: Boolean) : UpdateCheckState
    /** 正在下载 {latest} 的 APK */
    data class Downloading(val latest: String) : UpdateCheckState
    data class DownloadFailed(val latest: String) : UpdateCheckState
    /** 已下载完成，等待用户点击安装 */
    data class ReadyToInstall(val latest: String, val file: File) : UpdateCheckState
    /** 系统未授予"安装未知应用"，需先跳授权页 */
    data class PermissionNeeded(val latest: String, val file: File) : UpdateCheckState
    data object Failed : UpdateCheckState
}

/**
 * 全局设置页面：字体大小、学期管理、清理课程数据、检查更新。
 * 通过 onOpenSemester/onClearAll 回调与宿主交互。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    snackbarHost: @Composable () -> Unit,
    versionName: String,
    onBack: () -> Unit,
    onOpenSemesterSetup: () -> Unit,
    captureBackup: suspend () -> ScheduleBackup,
    restoreBackup: suspend (ScheduleBackup) -> Unit,
    hasRestoreSnapshot: suspend () -> Boolean,
    undoRestore: suspend () -> Unit,
    exportSemester: suspend (OutputStream) -> Unit,
    onImport: () -> Unit,
    onClearAll: () -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    var showData by rememberSaveable { mutableStateOf(false) }
    val settingsScrollState = rememberScrollState()
    BackHandler(enabled = showGuide) { showGuide = false }
    var checkState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // 外观：手动主题模式 + 是否跟随壁纸取色
    val themeMode by SettingsPrefs.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by SettingsPrefs.dynamicColor.collectAsStateWithLifecycle()
    val weekListView by SettingsPrefs.weekListView.collectAsStateWithLifecycle()

    // 下载 {tag} 对应 APK：成功且已授权则直接唤起安装器，否则转入待授权
    val startDownload: (String) -> Unit = { tag ->
        checkState = UpdateCheckState.Downloading(tag)
        scope.launch {
            val file = withContext(Dispatchers.IO) { AppUpdater.downloadApk(context, tag) }
            checkState = when {
                file == null -> UpdateCheckState.DownloadFailed(tag)
                !AppUpdater.canRequestInstalls(context) -> UpdateCheckState.PermissionNeeded(tag, file)
                AppUpdater.launchInstaller(context, file) -> UpdateCheckState.Idle
                else -> UpdateCheckState.DownloadFailed(tag)
            }
        }
    }

    // 用户主动点安装：权限已授予则唤起安装器，否则跳授权页
    val installApk: (String, File) -> Unit = { tag, file ->
        checkState = when {
            !AppUpdater.canRequestInstalls(context) -> UpdateCheckState.PermissionNeeded(tag, file)
            AppUpdater.launchInstaller(context, file) -> UpdateCheckState.Idle
            else -> UpdateCheckState.DownloadFailed(tag)
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("\u6e05\u9664\u6240\u6709\u8bfe\u7a0b") },
            text = { Text("将清除所有学期的课程、排课、考试和教室，保留学期设置。清除后可在提示消失前撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    onClearAll()
                }) { Text("\u6e05\u9664", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("\u53d6\u6d88") }
            }
        )
    }

    Scaffold(
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = { Text(if (showGuide) "使用指南" else "设置", fontSize = 20.sp, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { if (showGuide) showGuide = false else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "\u8fd4\u56de")
                    }
                },
                actions = {
                    if (!showGuide) {
                        IconButton(onClick = { showGuide = true }) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "使用指南")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (showGuide) {
            SettingsGuide(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(settingsScrollState)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FontSizeCard()

            // ── 外观 ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("\u5916\u89c2", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            SettingsPrefs.THEME_SYSTEM to "\u8ddf\u968f\u7cfb\u7edf",
                            SettingsPrefs.THEME_LIGHT to "\u6d45\u8272",
                            SettingsPrefs.THEME_DARK to "\u6df1\u8272"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { SettingsPrefs.setThemeMode(mode) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("\u4f7f\u7528\u58c1\u7eb8\u53d6\u8272", fontSize = 14.sp)
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                Text("需要 Android 12 或更高版本", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Switch(
                            checked = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            onCheckedChange = { SettingsPrefs.setDynamicColor(it) }
                        )
                    }
                    Text("周课表视图", fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !weekListView,
                            onClick = { SettingsPrefs.setWeekListView(false) },
                            label = { Text("网格") }
                        )
                        FilterChip(
                            selected = weekListView,
                            onClick = { SettingsPrefs.setWeekListView(true) },
                            label = { Text("列表") }
                        )
                    }
                }
            }

            // ── 学期管理 ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSemesterSetup).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("\u5b66\u671f\u7ba1\u7406", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    Modifier.fillMaxWidth().clickable(
                        onClickLabel = if (showData) "收起数据管理" else "展开数据管理"
                    ) { showData = !showData }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Storage, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("导入、导出与备份", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Icon(if (showData) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
                }
                if (showData) {
                    BackupSettings(captureBackup, restoreBackup, hasRestoreSnapshot, undoRestore, exportSemester, onImport)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    TextButton(onClick = { showClearConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("清除所有课程信息", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // ── 检查更新 + 版本号 ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("\u7248\u672c", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.weight(1f))
                        Text("v$versionName", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            checkState = UpdateCheckState.Checking
                            scope.launch {
                                val latest = withContext(Dispatchers.IO) {
                                    VersionChecker.fetchLatestVersion()
                                }
                                checkState = if (latest == null) {
                                    UpdateCheckState.Failed
                                } else {
                                    UpdateCheckState.Result(latest, VersionChecker.isNewer(latest, versionName))
                                }
                            }
                        },
                        enabled = checkState !is UpdateCheckState.Checking && checkState !is UpdateCheckState.Downloading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (checkState is UpdateCheckState.Checking) "\u68c0\u67e5\u4e2d..." else "\u68c0\u67e5\u66f4\u65b0", fontSize = 14.sp)
                    }
                    when (val s = checkState) {
                        is UpdateCheckState.Result -> if (s.hasUpdate) {
                            Text(
                                "发现新版本 ${s.latest}，可直接下载安装",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = { startDownload(s.latest) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("下载并安装", fontSize = 14.sp)
                            }
                        } else {
                            Text(
                                "当前已是最新版本",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is UpdateCheckState.Downloading -> Text(
                            "正在下载 ${s.latest} APK，请稍候…",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        is UpdateCheckState.DownloadFailed -> {
                            Text(
                                "下载或安装失败，请检查网络后重试",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = { startDownload(s.latest) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("重试", fontSize = 14.sp)
                            }
                        }
                        is UpdateCheckState.ReadyToInstall -> {
                            Text(
                                "新版本 ${s.latest} 已下载完成",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { installApk(s.latest, s.file) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("立即安装", fontSize = 14.sp)
                                }
                                TextButton(onClick = { checkState = UpdateCheckState.Idle }) { Text("取消") }
                            }
                        }
                        is UpdateCheckState.PermissionNeeded -> {
                            Text(
                                "安装前需要允许「安装未知应用」，请先完成授权",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { AppUpdater.openInstallPermissionSettings(context) }) { Text("去授权") }
                                OutlinedButton(
                                    onClick = { installApk(s.latest, s.file) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("我已授权，安装", fontSize = 14.sp)
                                }
                                TextButton(
                                    onClick = { checkState = UpdateCheckState.ReadyToInstall(s.latest, s.file) }
                                ) { Text("稍后") }
                            }
                        }
                        UpdateCheckState.Failed -> Text(
                            "检查失败，请检查网络",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> {}
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FontSizeCard() {
    val followSystem by SettingsPrefs.followSystemFont.collectAsStateWithLifecycle()
    val stored by SettingsPrefs.fontScale.collectAsStateWithLifecycle()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.TextFields, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("字体大小", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                    value = followSystem, role = Role.Switch, onValueChange = SettingsPrefs::setFollowSystemFont
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("跟随系统", Modifier.weight(1f), fontSize = 14.sp)
                Switch(checked = followSystem, onCheckedChange = null)
            }
            if (!followSystem) {
                var preview by remember(stored) { mutableFloatStateOf(stored) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("自定义字号", Modifier.weight(1f), fontSize = 14.sp)
                    Text("${(preview * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    modifier = Modifier.semantics { contentDescription = "自定义字号" },
                    value = preview,
                    onValueChange = { preview = it },
                    onValueChangeFinished = { SettingsPrefs.setFontScale(preview) },
                    valueRange = 0.8f..1.4f,
                    steps = 5
                )
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, preview)) {
                        Text("周一 · 第 1–2 节", fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGuide(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        GuideSection(
            "日历快捷操作",
            "有考试或单次课程调整的日期会显示一个小圆点。仅有普通课程的日期不显示圆点。点击日期可查看当天安排，长按可添加考试、加课或调整当天的课程。"
        )
        GuideSection(
            "周课表和教室",
            "点周数可按日期范围跳周。在学期课程总览的课程设置中可填写周课表简称，其他页面仍显示全名。点课程详情里的本次教室可复制。"
        )
        GuideSection(
            "外观",
            "关闭壁纸取色后使用绿色强调色。关闭字体大小的「跟随系统」后，可以独立调整字号。"
        )
        GuideSection(
            "课程设置",
            "在学期管理的课程总览中点「设置」，可修改课程名称、教师和考试。用「新增排课」选择星期、周次和节次，用「加课」只安排指定日期的一堂课。每节课的起止时间跟随学期作息。"
        )
        GuideSection(
            "Excel 导入与导出",
            "展开设置中的「导入、导出与备份」可下载 Excel 模板。上课时间可填「星期一第1-2节{1-16周}」，留空时课程会登记到学期课程总览。导出 Excel 会保存当前学期的周期课表，可在 Excel 中打开或重新导入。"
        )
        GuideSection(
            "撤销删除",
            "删除时段、课程、考试或学期后，点提示中的「撤销」可恢复最近一次删除。清除全部课程也可撤销。"
        )
        GuideSection(
            "JSON 备份与恢复",
            "换机时，先在旧手机导出 JSON 备份，再在新手机选择「从文件恢复」。备份包含各学期的课表、课程简称、考试和单次调课。恢复会替换本机课表数据，设置中可以撤销上一次恢复。"
        )
    }
}

@Composable
private fun GuideSection(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Text(description, style = MaterialTheme.typography.bodyMedium)
    }
}
