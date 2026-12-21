package com.deepseek.worklist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deepseek.worklist.data.Settings
import com.deepseek.worklist.data.spaceName
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 「工作 | 生活」圆角分段胶囊，右边跟一枚纯星标图标圆钮（切换默认启动界面）。
 */
@Composable
fun SpaceSwitcher(
    space: Int,
    isDefault: Boolean,
    onSelect: (Int) -> Unit,
    onToggleDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpaceTab(
                    label = spaceName(Settings.SPACE_WORK),
                    selected = space == Settings.SPACE_WORK,
                    onClick = { onSelect(Settings.SPACE_WORK) },
                )
                SpaceTab(
                    label = spaceName(Settings.SPACE_LIFE),
                    selected = space == Settings.SPACE_LIFE,
                    onClick = { onSelect(Settings.SPACE_LIFE) },
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        DefaultStarButton(
            spaceLabel = spaceName(space),
            isDefault = isDefault,
            onClick = onToggleDefault,
        )
    }
}

@Composable
private fun SpaceTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .semantics {
                this.role = Role.Tab
                this.selected = selected
            }
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
        )
    }
}

/** 纯星标图标圆钮：实心主题色=默认启动界面，空心柔和灰=非默认；触控热区 36dp，零文字防窄屏挤压。 */
@Composable
private fun DefaultStarButton(
    spaceLabel: String,
    isDefault: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val bg = if (isDefault) primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
    val border = if (isDefault) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    val starPath = remember { Path() }

    Surface(
        shape = CircleShape,
        color = bg,
        border = border,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .semantics {
                role = Role.Checkbox
                selected = isDefault
                contentDescription = if (isDefault) {
                    "已将" + spaceLabel + "设为默认界面，点击取消"
                } else {
                    "将" + spaceLabel + "设为默认界面"
                }
            }
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension * 0.46f
                val innerR = outerR * 0.44f
                starPath.reset()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                if (isDefault) {
                    drawPath(path = starPath, color = primary, style = Fill)
                } else {
                    drawPath(
                        path = starPath,
                        color = muted,
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
    }
}
