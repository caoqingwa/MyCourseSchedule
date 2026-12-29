package com.example.courseschedule.ui.screen.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courseschedule.data.db.entity.Course
import com.example.courseschedule.data.db.entity.Schedule

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailSheet(
    course: Course,
    schedules: List<Schedule>,
    scheduleRooms: Map<Long, String>,
    roomName: String?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAdjustOccurrence: (() -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(course.name, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 16.dp))

            val context = LocalContext.current
            val copyRoom: (() -> Unit)? = if (roomName.isNullOrBlank()) null else ({
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("教室", roomName))
                if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, "已复制教室", Toast.LENGTH_SHORT).show()
            })
            DetailRow("📍", "本次教室", roomName?.takeIf { it.isNotBlank() } ?: "待分配", copyRoom)
            DetailRow(icon = "\ud83d\udc64", label = "\u6559\u5e08", value = course.teacher)

            val weekTypes = mapOf(0 to "\u5168\u5468", 1 to "\u5355\u5468", 2 to "\u53cc\u5468")
            val weekInfo = schedules.sortedBy { it.startWeek }.map {
                val range = if (it.startWeek == it.endWeek) {
                    "\u7b2c" + it.startWeek + "\u5468"
                } else {
                    "\u7b2c" + it.startWeek + "-" + it.endWeek + "\u5468"
                }
                range + (weekTypes[it.weekType] ?: "")
            }.distinct().joinToString("\u3001").ifEmpty { "\u5f85\u914d\u7f6e" }
            DetailRow(icon = "\ud83d\udcc5", label = "\u8bfe\u7a0b\u5468\u6570", value = weekInfo)

            val dayNames = listOf("\u5468\u4e00", "\u5468\u4e8c", "\u5468\u4e09", "\u5468\u56db", "\u5468\u4e94", "\u5468\u516d", "\u5468\u65e5")
            val scheduleInfo = schedules.distinctBy {
                listOf(it.dayOfWeek, it.startPeriod, it.endPeriod, scheduleRooms[it.id])
            }.sortedWith(compareBy<Schedule> { it.dayOfWeek }.thenBy { it.startPeriod }).joinToString(", ") {
                val room = scheduleRooms[it.id]
                val day = dayNames.getOrElse(it.dayOfWeek - 1) { "?" }
                day + " " + it.startPeriod + "-" + it.endPeriod + "\u8282" + (if (!room.isNullOrBlank()) " @" + room else "")
            }
            DetailRow(icon = "\u23f0", label = "\u65f6\u95f4\u5b89\u6392", value = scheduleInfo.ifEmpty { "\u5f85\u914d\u7f6e" })

            Spacer(modifier = Modifier.height(20.dp))
            onAdjustOccurrence?.let { action ->
                FilledTonalButton(onClick = action, modifier = Modifier.fillMaxWidth()) { Text("调整本次") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("\u5173\u95ed") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onEdit) { Text("\u7f16\u8f91") }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailRow(icon: String, label: String, value: String, onCopy: (() -> Unit)? = null) {
    val copy = if (onCopy == null) Modifier else Modifier.clickable(onClickLabel = "复制教室", onClick = onCopy)
    Row(modifier = Modifier.fillMaxWidth().then(copy).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 14.sp, modifier = Modifier.width(32.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        }
        if (onCopy != null) Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
