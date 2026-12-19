package com.neondialer.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.neondialer.app.data.UiStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

val LocalHazeState = compositionLocalOf<HazeState?> { null }
val LocalLiveBlurEnabled = compositionLocalOf { false }

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    hazeState: HazeState? = LocalHazeState.current,
    liveBlur: Boolean = LocalLiveBlurEnabled.current,
    isDark: Boolean = LocalNeonPalette.current.isDark,
    blurRadius: Dp = 22.dp,
    elevated: Boolean = true,
    tintOverride: Color? = null,
    borderWidth: Dp = 0.85.dp
): Modifier {
    val palette = LocalNeonPalette.current
    val baseTint = tintOverride ?: when (palette.uiStyle) {
        UiStyle.GLASS ->
            if (isDark) Color(0x99192232) else Color(0xCCFFFFFF)
        UiStyle.NEON ->
            if (isDark) Color(0xB80E1526) else Color(0xD8F2FAFF)
        UiStyle.EXPRESSIVE ->
            if (isDark) Color(0xE01A2029) else Color(0xEBFFFFFF)
    }

    val specularBrush = when (palette.uiStyle) {
        UiStyle.NEON -> Brush.linearGradient(
            listOf(
                palette.accent.copy(alpha = if (isDark) 0.65f else 0.45f),
                Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
                palette.accent.copy(alpha = if (isDark) 0.25f else 0.18f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.34f else 0.90f),
                Color.White.copy(alpha = if (isDark) 0.08f else 0.35f),
                Color.White.copy(alpha = if (isDark) 0.18f else 0.65f)
            )
        )
    }

    val shadowMod = if (elevated) {
        this.shadow(
            elevation = if (isDark) 10.dp else 8.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.10f),
            spotColor = if (palette.uiStyle == UiStyle.NEON) {
                palette.accent.copy(alpha = 0.24f)
            } else {
                Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f)
            }
        )
    } else {
        this
    }

    val blurMod = if (liveBlur && hazeState != null) {
        val blurStyle = remember(blurRadius) {
            HazeBlurStyle {
                blurRadius(blurRadius)
            }
        }
        shadowMod
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = blurStyle
            )
            .background(baseTint.copy(alpha = if (isDark) 0.44f else 0.58f))
    } else {
        shadowMod
            .clip(shape)
            .background(baseTint)
    }

    return blurMod.border(width = borderWidth, brush = specularBrush, shape = shape)
}
