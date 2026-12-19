package com.neondialer.app.ui.main

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.ui.theme.LocalNeonPalette

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadKeyButton(
    digit: String,
    subLabel: String,
    skin: KeypadSkin,
    keySize: Dp,
    fontFamily: FontFamily,
    isThinFont: Boolean,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    val palette = LocalNeonPalette.current
    val isDark = palette.isDark

    val shape: Shape = when (skin) {
        KeypadSkin.IOS, KeypadSkin.PREMIUM_GLASS -> CircleShape
        KeypadSkin.PIXEL -> RoundedCornerShape(keySize * 0.38f)
        KeypadSkin.HUAWEI -> RoundedCornerShape(18.dp)
        KeypadSkin.NOTHING -> CircleShape
        KeypadSkin.CLASSIC -> RoundedCornerShape(14.dp)
    }

    val backgroundBrush: Brush = when (skin) {
        KeypadSkin.IOS -> {
            val c = if (isDark) Color(0x38FFFFFF) else Color(0xB8FFFFFF)
            Brush.verticalGradient(listOf(c, c.copy(alpha = c.alpha * 0.85f)))
        }
        KeypadSkin.PIXEL -> {
            val c = if (isDark) Color(0xFF202A3A) else Color(0xFFE7EFFD)
            Brush.verticalGradient(listOf(c, c))
        }
        KeypadSkin.HUAWEI -> {
            val c = if (isDark) Color(0x1CFFFFFF) else Color(0x70FFFFFF)
            Brush.verticalGradient(listOf(c, c))
        }
        KeypadSkin.NOTHING -> {
            val c = if (isDark) Color(0xFF151618) else Color(0xFFEDEEF0)
            Brush.verticalGradient(listOf(c, c))
        }
        KeypadSkin.CLASSIC -> {
            if (isDark) Brush.verticalGradient(listOf(Color(0xFF2A3242), Color(0xFF1B212E)))
            else Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6ECF5)))
        }
        KeypadSkin.PREMIUM_GLASS -> {
            if (isDark) Brush.verticalGradient(listOf(Color(0x52FFFFFF), Color(0x14FFFFFF), Color(0x28FFFFFF)))
            else Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0x9EFFFFFF), Color(0xD8F2F7FF)))
        }
    }

    val borderBrush: Brush? = when (skin) {
        KeypadSkin.IOS -> Brush.linearGradient(
            if (isDark) listOf(Color(0x55FFFFFF), Color(0x12FFFFFF))
            else listOf(Color(0xEEFFFFFF), Color(0x24000000))
        )
        KeypadSkin.PIXEL -> null
        KeypadSkin.HUAWEI -> Brush.linearGradient(
            if (isDark) listOf(Color(0x28FFFFFF), Color(0x28FFFFFF))
            else listOf(Color(0x22000000), Color(0x22000000))
        )
        KeypadSkin.NOTHING -> Brush.linearGradient(
            if (isDark) listOf(Color(0x40FFFFFF), Color(0x20FFFFFF))
            else listOf(Color(0x30000000), Color(0x18000000))
        )
        KeypadSkin.CLASSIC -> Brush.verticalGradient(
            if (isDark) listOf(Color(0x44FFFFFF), Color(0x11000000))
            else listOf(Color(0xFFFFFFFF), Color(0x22000000))
        )
        KeypadSkin.PREMIUM_GLASS -> Brush.linearGradient(
            if (isDark) listOf(Color(0x88FFFFFF), Color(0x16FFFFFF), palette.accent.copy(alpha = 0.45f))
            else listOf(Color(0xFFFFFFFF), Color(0x44FFFFFF), palette.accent.copy(alpha = 0.28f))
        )
    }

    val digitColor = when (skin) {
        KeypadSkin.PIXEL -> if (isDark) Color(0xFFE4ECFF) else Color(0xFF15294A)
        else -> palette.textPrimary
    }

    val elevation = when (skin) {
        KeypadSkin.CLASSIC, KeypadSkin.PREMIUM_GLASS -> if (isDark) 6.dp else 4.dp
        KeypadSkin.IOS -> if (isDark) 2.dp else 2.dp
        else -> 0.dp
    }

    val weight = when {
        isThinFont -> FontWeight.Thin
        skin == KeypadSkin.IOS || skin == KeypadSkin.HUAWEI -> FontWeight.Light
        skin == KeypadSkin.CLASSIC -> FontWeight.Medium
        else -> FontWeight.Normal
    }

    val digitSp = (keySize.value * 0.44f).coerceIn(24f, 38f).sp
    val subSp = (keySize.value * 0.125f).coerceIn(8.5f, 11.5f).sp

    Box(
        modifier = Modifier
            .size(keySize)
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.35f else 0.10f)
            )
            .clip(shape)
            .background(backgroundBrush)
            .then(
                if (borderBrush != null) {
                    Modifier.border(
                        width = if (skin == KeypadSkin.PREMIUM_GLASS) 1.1.dp else 0.75.dp,
                        brush = borderBrush,
                        shape = shape
                    )
                } else Modifier
            )
            .testTag("keypad_key_$digit")
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit,
                color = digitColor,
                fontFamily = fontFamily,
                fontWeight = weight,
                fontSize = digitSp,
                lineHeight = digitSp
            )
            if (subLabel.isNotEmpty()) {
                Text(
                    text = subLabel,
                    color = if (skin == KeypadSkin.NOTHING) palette.accent else palette.textSecondary,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = subSp,
                    lineHeight = subSp,
                    letterSpacing = if (subLabel.length <= 4) 1.2.sp else 0.sp,
                    maxLines = 1
                )
            }
        }
    }
}
