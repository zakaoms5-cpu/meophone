package com.neondialer.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.neondialer.app.compat.BlurPolicy
import com.neondialer.app.data.AppLanguage
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.KeypadFont
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import java.io.File

@Immutable
data class NeonPalette(
    val uiStyle: UiStyle,
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val pillSurface: Color
)

val LocalNeonPalette = staticCompositionLocalOf {
    NeonPalette(
        uiStyle = UiStyle.GLASS,
        isDark = false,
        accent = Color(0xFF007AFF),
        onAccent = Color.White,
        textPrimary = Color(0xFF0D1420),
        textSecondary = Color(0xFF566073),
        textTertiary = Color(0xFF8B95A7),
        divider = Color(0x1A000000),
        danger = Color(0xFFFF3B30),
        success = Color(0xFF28CD41),
        warning = Color(0xFFFF9500),
        pillSurface = Color(0xAAFFFFFF)
    )
}

object NeonFonts {
    val Vazirmatn = FontFamily(Font(R.font.vazirmatn, FontWeight.Normal))
    val Inter = FontFamily(Font(R.font.inter, FontWeight.Normal))
    val Nunito = FontFamily(Font(R.font.nunito, FontWeight.Normal))
    val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
    val DotGothic = FontFamily(Font(R.font.dotgothic16, FontWeight.Normal))

    fun forKeypad(font: KeypadFont, language: AppLanguage, customPath: String?): FontFamily = when (font) {
        KeypadFont.AUTO -> if (language.isRtl) Vazirmatn else Inter
        KeypadFont.VAZIRMATN -> Vazirmatn
        KeypadFont.SYSTEM -> FontFamily.SansSerif
        KeypadFont.ROUNDED -> Nunito
        KeypadFont.THIN -> Inter
        KeypadFont.MONO -> JetBrainsMono
        KeypadFont.DOT -> DotGothic
        KeypadFont.CUSTOM -> {
            if (!customPath.isNullOrBlank()) {
                val f = File(customPath)
                if (f.exists()) {
                    runCatching { FontFamily(Font(f)) }.getOrDefault(Inter)
                } else Inter
            } else Inter
        }
    }
}

private val NeonShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NeonDialerTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val accentColor = Color(if (isDark) settings.accent.darkHex else settings.accent.lightHex)
    val onAccentColor = if (accentColor.red * 0.299f + accentColor.green * 0.587f + accentColor.blue * 0.114f > 0.62f) {
        Color(0xFF0A0D14)
    } else {
        Color.White
    }

    val palette = remember(settings.uiStyle, isDark, accentColor, onAccentColor) {
        NeonPalette(
            uiStyle = settings.uiStyle,
            isDark = isDark,
            accent = accentColor,
            onAccent = onAccentColor,
            textPrimary = if (isDark) Color(0xFFF3F6FC) else Color(0xFF0F1724),
            textSecondary = if (isDark) Color(0xFF9AA8BE) else Color(0xFF536075),
            textTertiary = if (isDark) Color(0xFF6B778E) else Color(0xFF8390A3),
            divider = if (isDark) Color(0x1FFFFFFF) else Color(0x170D1420),
            danger = if (isDark) Color(0xFFFF453A) else Color(0xFFFF3B30),
            success = if (isDark) Color(0xFF30D158) else Color(0xFF1FA346),
            warning = if (isDark) Color(0xFFFF9F0A) else Color(0xFFE67E00),
            pillSurface = if (isDark) Color(0x8A1A2232) else Color(0xC2FFFFFF)
        )
    }

    val colorScheme: ColorScheme = remember(isDark, palette) {
        if (isDark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                secondary = palette.accent.copy(alpha = 0.8f),
                background = Color(0xFF0A0D14),
                onBackground = palette.textPrimary,
                surface = Color(0xFF131926),
                onSurface = palette.textPrimary,
                surfaceVariant = Color(0xFF1C2435),
                onSurfaceVariant = palette.textSecondary,
                error = palette.danger,
                outline = palette.divider
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                secondary = palette.accent.copy(alpha = 0.85f),
                background = Color(0xFFF4F7FD),
                onBackground = palette.textPrimary,
                surface = Color(0xFFFFFFFF),
                onSurface = palette.textPrimary,
                surfaceVariant = Color(0xFFEAF0F9),
                onSurfaceVariant = palette.textSecondary,
                error = palette.danger,
                outline = palette.divider
            )
        }
    }

    val baseFont = if (settings.language.isRtl) NeonFonts.Vazirmatn else NeonFonts.Inter
    val typography = remember(baseFont) {
        Typography(
            displayLarge = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Light, fontSize = 48.sp, lineHeight = 52.sp),
            headlineLarge = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
            headlineMedium = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
            titleLarge = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
            titleMedium = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
            bodyLarge = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
            bodyMedium = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
            bodySmall = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
            labelLarge = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
            labelMedium = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
            labelSmall = TextStyle(fontFamily = baseFont, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp)
        )
    }

    val liveBlur = remember(settings.blurMode) { BlurPolicy.isLiveBlurEnabled(context, settings.blurMode) }
    val layoutDirection = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalNeonPalette provides palette,
        LocalLiveBlurEnabled provides liveBlur,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NeonShapes,
            content = content
        )
    }
}
