package com.neondialer.app.ui.incall

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.ButtonFill
import com.neondialer.app.data.ButtonShape
import com.neondialer.app.data.CallButtonStyle

/**
 * Renders an in-call control button across all 5 styles (IOS26, CLASSIC, HARMONY, NOTHING, PREMIUM_GLASS)
 * honoring user-selected [ButtonShape] (ROUND, SQUIRCLE) and [ButtonFill] (GLASS, SOLID).
 */
@Composable
fun InCallActionButton(
    icon: ImageVector,
    label: String,
    style: CallButtonStyle,
    buttonShape: ButtonShape,
    buttonFill: ButtonFill,
    active: Boolean,
    accent: Color,
    enabled: Boolean = true,
    activeColorOverride: Color? = null,
    subLabel: String? = null,
    testTag: String = "incall_btn_${label.lowercase()}",
    onClick: () -> Unit
) {
    val size = when (style) {
        CallButtonStyle.IOS26, CallButtonStyle.PREMIUM_GLASS -> 68.dp
        CallButtonStyle.HARMONY -> 64.dp
        CallButtonStyle.NOTHING -> 66.dp
        CallButtonStyle.CLASSIC -> 62.dp
    }

    val shape: Shape = when (buttonShape) {
        ButtonShape.ROUND -> CircleShape
        ButtonShape.SQUIRCLE -> RoundedCornerShape(size * 0.34f)
    }

    val effectiveActiveColor = activeColorOverride ?: when (style) {
        CallButtonStyle.IOS26, CallButtonStyle.PREMIUM_GLASS -> Color.White
        CallButtonStyle.HARMONY -> accent
        CallButtonStyle.NOTHING -> Color.White
        CallButtonStyle.CLASSIC -> accent
    }

    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.32f)
            active && activeColorOverride != null -> Color.White
            active && (style == CallButtonStyle.IOS26 || style == CallButtonStyle.PREMIUM_GLASS || style == CallButtonStyle.NOTHING) -> Color(0xFF0A0F18)
            active -> Color.White
            else -> Color.White
        },
        label = "incall_icon_tint"
    )

    val bgBrush = when {
        active -> Brush.verticalGradient(
            listOf(effectiveActiveColor, effectiveActiveColor.copy(alpha = 0.88f))
        )
        buttonFill == ButtonFill.SOLID -> when (style) {
            CallButtonStyle.NOTHING -> Brush.verticalGradient(listOf(Color(0xFF1A1B1E), Color(0xFF121316)))
            CallButtonStyle.CLASSIC -> Brush.verticalGradient(listOf(Color(0xFF283244), Color(0xFF1B2331)))
            else -> Brush.verticalGradient(listOf(Color(0xFF2A3447), Color(0xFF1F2736)))
        }
        else -> when (style) {
            CallButtonStyle.IOS26 -> Brush.verticalGradient(listOf(Color(0x3DFFFFFF), Color(0x1EFFFFFF)))
            CallButtonStyle.PREMIUM_GLASS -> Brush.verticalGradient(listOf(Color(0x52FFFFFF), Color(0x14FFFFFF), Color(0x2EFFFFFF)))
            CallButtonStyle.HARMONY -> Brush.verticalGradient(listOf(Color(0x28FFFFFF), Color(0x14FFFFFF)))
            CallButtonStyle.NOTHING -> Brush.verticalGradient(listOf(Color(0x1AFFFFFF), Color(0x12FFFFFF)))
            CallButtonStyle.CLASSIC -> Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x22FFFFFF)))
        }
    }

    val borderBrush: Brush? = when {
        active && activeColorOverride != null -> Brush.linearGradient(listOf(activeColorOverride, Color.White.copy(alpha = 0.6f)))
        style == CallButtonStyle.PREMIUM_GLASS -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.14f), accent.copy(alpha = 0.50f))
        )
        style == CallButtonStyle.IOS26 && buttonFill == ButtonFill.GLASS -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.12f))
        )
        style == CallButtonStyle.NOTHING -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.22f))
        )
        style == CallButtonStyle.HARMONY -> Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f))
        )
        else -> null
    }

    val elevation = when (style) {
        CallButtonStyle.PREMIUM_GLASS, CallButtonStyle.CLASSIC -> 6.dp
        else -> 0.dp
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(elevation, shape, ambientColor = Color.Black.copy(alpha = 0.35f))
                .clip(shape)
                .background(bgBrush)
                .then(
                    if (borderBrush != null) {
                        Modifier.border(
                            width = if (style == CallButtonStyle.PREMIUM_GLASS) 1.15.dp else 0.85.dp,
                            brush = borderBrush,
                            shape = shape
                        )
                    } else Modifier
                )
                .testTag(testTag)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (enabled) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.38f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                fontSize = 10.sp,
                color = activeColorOverride ?: accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
