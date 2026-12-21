package com.deepseek.worklist.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 手绘风格的勾选圆圈：未完成是细描边空心圈，完成后主题色实心 + 高对比度对勾，
 * 中间用 180ms 过渡让点击有回弹感（比切换图片更轻）。
 */
@Composable
fun CheckMark(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val outline = MaterialTheme.colorScheme.outline
    val checkPath = remember { Path() }

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "check-progress",
    )

    Canvas(modifier = modifier.size(22.dp)) {
        val radius = size.minDimension / 2f
        drawCircle(color = primary.copy(alpha = progress), radius = radius)
        drawCircle(
            color = outline.copy(alpha = 1f - progress * 0.85f),
            radius = radius - 0.9f.dp.toPx(),
            style = Stroke(width = 1.6f.dp.toPx()),
        )
        if (progress > 0f) {
            val w = size.width
            val h = size.height
            checkPath.reset()
            checkPath.moveTo(w * 0.28f, h * 0.52f)
            checkPath.lineTo(w * 0.44f, h * 0.68f)
            checkPath.lineTo(w * 0.73f, h * 0.35f)
            drawPath(
                path = checkPath,
                color = onPrimary.copy(alpha = progress),
                style = Stroke(
                    width = 2f.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
