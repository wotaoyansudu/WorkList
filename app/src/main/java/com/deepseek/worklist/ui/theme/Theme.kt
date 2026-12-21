package com.deepseek.worklist.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.deepseek.worklist.data.Settings

/*
 * 柔光通透（Soft Aurora）双空间配色体系：
 * - 工作空间：清透鼠尾草青灰，冷静专注；
 * - 生活空间：暖雾杏桃浅金，松弛温暖；
 * 切换空间时整页主题色与顶部弥散光晕同步过渡。
 */

private val WorkLightColors = lightColorScheme(
    primary = Color(0xFF256B5B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2ECE4),
    onPrimaryContainer = Color(0xFF0D3027),
    inversePrimary = Color(0xFF7CD4BA),

    secondary = Color(0xFFC86C42),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE5D9),
    onSecondaryContainer = Color(0xFF4A200E),

    tertiary = Color(0xFF5D6F6A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE1ECE8),
    onTertiaryContainer = Color(0xFF1E2D29),

    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF16201D),
    surface = Color(0xFFF4F7F6),
    onSurface = Color(0xFF16201D),
    surfaceVariant = Color(0xFFE7EEEC),
    onSurfaceVariant = Color(0xFF60706A),
    surfaceTint = Color(0xFF256B5B),
    inverseSurface = Color(0xFF25302D),
    inverseOnSurface = Color(0xFFEFF5F3),

    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD6DFDC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFDFC),
    surfaceContainer = Color(0xFFECF2F0),
    surfaceContainerHigh = Color(0xFFE4ECE9),
    surfaceContainerHighest = Color(0xFFDCE5E2),

    outline = Color(0xFF8EA19B),
    outlineVariant = Color(0xFFDDE7E4),
    scrim = Color(0xFF000000),

    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

private val LifeLightColors = lightColorScheme(
    primary = Color(0xFFB45B37),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBE2D5),
    onPrimaryContainer = Color(0xFF441B0B),
    inversePrimary = Color(0xFFEDAC88),

    secondary = Color(0xFF256B5B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2ECE4),
    onSecondaryContainer = Color(0xFF0D3027),

    tertiary = Color(0xFF7A6356),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2E6DF),
    onTertiaryContainer = Color(0xFF33251D),

    background = Color(0xFFFBF7F4),
    onBackground = Color(0xFF261B16),
    surface = Color(0xFFFBF7F4),
    onSurface = Color(0xFF261B16),
    surfaceVariant = Color(0xFFF2E9E3),
    onSurfaceVariant = Color(0xFF7B695F),
    surfaceTint = Color(0xFFB45B37),
    inverseSurface = Color(0xFF332620),
    inverseOnSurface = Color(0xFFFAF3EE),

    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE4D8D1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFCFA),
    surfaceContainer = Color(0xFFF5ECE6),
    surfaceContainerHigh = Color(0xFFEEE3DC),
    surfaceContainerHighest = Color(0xFFE7D9D0),

    outline = Color(0xFFA6948A),
    outlineVariant = Color(0xFFEADED6),
    scrim = Color(0xFF000000),

    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

private val WorkDarkColors = darkColorScheme(
    primary = Color(0xFF7CD4BA),
    onPrimary = Color(0xFF09241D),
    primaryContainer = Color(0xFF1F4D41),
    onPrimaryContainer = Color(0xFFC5F2E4),
    inversePrimary = Color(0xFF256B5B),

    secondary = Color(0xFFF0A67F),
    onSecondary = Color(0xFF331508),
    secondaryContainer = Color(0xFF4D2B1B),
    onSecondaryContainer = Color(0xFFFCE0D1),

    tertiary = Color(0xFFA3BDB5),
    onTertiary = Color(0xFF182924),
    tertiaryContainer = Color(0xFF2D3F3A),
    onTertiaryContainer = Color(0xFFD8EBE5),

    background = Color(0xFF101514),
    onBackground = Color(0xFFEAF1EE),
    surface = Color(0xFF101514),
    onSurface = Color(0xFFEAF1EE),
    surfaceVariant = Color(0xFF1E2725),
    onSurfaceVariant = Color(0xFF8FA39C),
    surfaceTint = Color(0xFF7CD4BA),
    inverseSurface = Color(0xFFEAF1EE),
    inverseOnSurface = Color(0xFF16201D),

    surfaceBright = Color(0xFF333F3C),
    surfaceDim = Color(0xFF101514),
    surfaceContainerLowest = Color(0xFF18201E),
    surfaceContainerLow = Color(0xFF151C1A),
    surfaceContainer = Color(0xFF1C2422),
    surfaceContainerHigh = Color(0xFF242E2B),
    surfaceContainerHighest = Color(0xFF2D3835),

    outline = Color(0xFF5D706A),
    outlineVariant = Color(0xFF283431),
    scrim = Color(0xFF000000),

    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

private val LifeDarkColors = darkColorScheme(
    primary = Color(0xFFEDAC88),
    onPrimary = Color(0xFF2D1409),
    primaryContainer = Color(0xFF542C1B),
    onPrimaryContainer = Color(0xFFFDE0D0),
    inversePrimary = Color(0xFFB45B37),

    secondary = Color(0xFF7CD4BA),
    onSecondary = Color(0xFF09241D),
    secondaryContainer = Color(0xFF1F4D41),
    onSecondaryContainer = Color(0xFFC5F2E4),

    tertiary = Color(0xFFC7B0A3),
    onTertiary = Color(0xFF2B1F18),
    tertiaryContainer = Color(0xFF423229),
    onTertiaryContainer = Color(0xFFF0E2DA),

    background = Color(0xFF171210),
    onBackground = Color(0xFFF4ECE7),
    surface = Color(0xFF171210),
    onSurface = Color(0xFFF4ECE7),
    surfaceVariant = Color(0xFF2A211D),
    onSurfaceVariant = Color(0xFFA9958B),
    surfaceTint = Color(0xFFEDAC88),
    inverseSurface = Color(0xFFF4ECE7),
    inverseOnSurface = Color(0xFF261B16),

    surfaceBright = Color(0xFF40342E),
    surfaceDim = Color(0xFF171210),
    surfaceContainerLowest = Color(0xFF221A17),
    surfaceContainerLow = Color(0xFF1E1714),
    surfaceContainer = Color(0xFF261E1B),
    surfaceContainerHigh = Color(0xFF302622),
    surfaceContainerHighest = Color(0xFF3A2F2A),

    outline = Color(0xFF75635A),
    outlineVariant = Color(0xFF362B26),
    scrim = Color(0xFF000000),

    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

@Composable
fun WorkListTheme(
    space: Int = Settings.SPACE_WORK,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val isLife = space == Settings.SPACE_LIFE
    val colorScheme = when {
        darkTheme && isLife -> LifeDarkColors
        darkTheme -> WorkDarkColors
        isLife -> LifeLightColors
        else -> WorkLightColors
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

/** 顶部柔和双色弥散光晕（工作=清透鼠尾草青，生活=暖雾杏桃金），切换空间时丝滑渐变且底部完全平滑消隐无硬边。 */
@Composable
fun AuroraGlowBackdrop(
    space: Int,
    darkTheme: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier,
) {
    val isLife = space == Settings.SPACE_LIFE
    val leftTarget = when {
        darkTheme && isLife -> Color(0x42A45837)
        darkTheme -> Color(0x4230806B)
        isLife -> Color(0x48F0B38A)
        else -> Color(0x4274C6AD)
    }
    val rightTarget = when {
        darkTheme && isLife -> Color(0x36693E2E)
        darkTheme -> Color(0x36224E48)
        isLife -> Color(0x40F6D6B6)
        else -> Color(0x3ABEE0D2)
    }
    val leftColor by animateColorAsState(leftTarget, animationSpec = tween(360), label = "aurora-left")
    val rightColor by animateColorAsState(rightTarget, animationSpec = tween(360), label = "aurora-right")

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(420.dp),
    ) {
        // 半径严格小于画布底部剩余距离，并用多段缓动 colorStops 平滑归零，彻底杜绝任何水平分界线
        val leftCenter = Offset(size.width * 0.14f, size.height * 0.04f)
        val leftRadius = (size.height - leftCenter.y) * 0.92f
        drawRect(
            brush = Brush.radialGradient(
                0f to leftColor,
                0.38f to leftColor.copy(alpha = leftColor.alpha * 0.52f),
                0.72f to leftColor.copy(alpha = leftColor.alpha * 0.14f),
                1f to Color.Transparent,
                center = leftCenter,
                radius = leftRadius,
            ),
        )
        val rightCenter = Offset(size.width * 0.88f, size.height * 0.10f)
        val rightRadius = (size.height - rightCenter.y) * 0.88f
        drawRect(
            brush = Brush.radialGradient(
                0f to rightColor,
                0.40f to rightColor.copy(alpha = rightColor.alpha * 0.48f),
                0.74f to rightColor.copy(alpha = rightColor.alpha * 0.12f),
                1f to Color.Transparent,
                center = rightCenter,
                radius = rightRadius,
            ),
        )
    }
}
