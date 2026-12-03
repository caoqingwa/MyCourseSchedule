package com.example.courseschedule.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseScheduleTopBar(
    selectedWeek: Int? = null,
    currentWeek: Int? = selectedWeek,
    onSettingsClick: () -> Unit,
    showSettings: Boolean = true,
    title: String = "\u8bfe\u7a0b\u8868"
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                if (selectedWeek != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedContent(
                        targetState = selectedWeek to currentWeek,
                        transitionSpec = {
                            (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 3 })
                                .togetherWith(fadeOut(tween(100)) + slideOutVertically(tween(100)) { -it / 3 })
                        },
                        label = "weekChip"
                    ) { (week, cur) ->
                        WeekBadge(week, isCurrentWeek = week == cur)
                    }
                }
            }
        },
        actions = {
            if (showSettings) {
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Default.Settings, contentDescription = "\u5b66\u671f\u8bbe\u7f6e")
                }
            }
        }
    )
}

@Composable
internal fun WeekBadge(week: Int, isCurrentWeek: Boolean, totalWeeks: Int? = null) {
    val colors = MaterialTheme.colorScheme
    val textColor = if (isCurrentWeek) colors.onPrimaryContainer else colors.error
    val label = "第${week}周"
    val padding = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
    Surface(color = colors.primaryContainer, shape = MaterialTheme.shapes.small) {
        if (totalWeeks == null) {
            Text(label, modifier = padding, fontSize = 12.sp, color = textColor)
        } else {
            Row(
                modifier = padding.clearAndSetSemantics { text = AnnotatedString(label) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("第", fontSize = 12.sp, color = textColor)
                val numberStyle = LocalTextStyle.current.copy(fontSize = 12.sp, fontFeatureSettings = "tnum")
                Box {
                    // 为学期内最多的位数留出固定宽度，跨位数时日期位置也保持一致。
                    Text("0".repeat(totalWeeks.toString().length), color = Color.Transparent, style = numberStyle)
                    AnimatedContent(
                        targetState = week,
                        modifier = Modifier.matchParentSize().clipToBounds(),
                        contentAlignment = Alignment.Center,
                        transitionSpec = {
                            val direction = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(150)) + slideInVertically(tween(150)) { direction * it / 2 })
                                .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(120)) { -direction * it / 2 })
                        },
                        label = "weekNumber"
                    ) { number ->
                        Text(number.toString(), color = textColor, style = numberStyle, maxLines = 1)
                    }
                }
                Text("周", fontSize = 12.sp, color = textColor)
            }
        }
    }
}
