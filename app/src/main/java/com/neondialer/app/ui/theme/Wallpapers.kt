package com.neondialer.app.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.neondialer.app.data.ListBg

@Composable
fun NeonBackground(
    listBg: ListBg,
    isDark: Boolean,
    accent: Color,
    wallpaper: Bitmap? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val baseColors = when (listBg) {
        ListBg.DEFAULT -> if (isDark) listOf(Color(0xFF0A0D14), Color(0xFF101521))
        else listOf(Color(0xFFF6F8FC), Color(0xFFEDF2FA))
        ListBg.LIGHT_GREY -> if (isDark) listOf(Color(0xFF1C1E22), Color(0xFF14161A))
        else listOf(Color(0xFFECEDF0), Color(0xFFE3E5E9))
        ListBg.BEIGE -> if (isDark) listOf(Color(0xFF211C17), Color(0xFF16130F))
        else listOf(Color(0xFFF7F1E8), Color(0xFFEFE5D6))
        ListBg.MINT -> if (isDark) listOf(Color(0xFF11201C), Color(0xFF0B1613))
        else listOf(Color(0xFFE5F6EF), Color(0xFFD6EFE6))
        ListBg.SKY -> if (isDark) listOf(Color(0xFF101B29), Color(0xFF0A131E))
        else listOf(Color(0xFFE4F1FF), Color(0xFFD3E7FF))
        ListBg.LAVENDER -> if (isDark) listOf(Color(0xFF1B1528), Color(0xFF120D1C))
        else listOf(Color(0xFFF1EBFF), Color(0xFFE5DCFF))
        ListBg.PINK -> if (isDark) listOf(Color(0xFF26131D), Color(0xFF180C12))
        else listOf(Color(0xFFFFEBF1), Color(0xFFFFDCE8))
        ListBg.GRAPHITE -> listOf(Color(0xFF20242B), Color(0xFF13161B))
        ListBg.AMOLED -> listOf(Color(0xFF000000), Color(0xFF000000))
        ListBg.GLASS -> if (isDark) listOf(Color(0xFF0B1220), Color(0xFF131B2E))
        else listOf(Color(0xFFEBF3FF), Color(0xFFF7F2FF))
        ListBg.PREMIUM_GLASS -> if (isDark) listOf(Color(0xFF0A0E18), Color(0xFF0F1322))
        else listOf(Color(0xFFF4F7FD), Color(0xFFECF1FB))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(baseColors))
    ) {
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) Color(0x88080C14) else Color(0x66FFFFFF)
                    )
            )
        } else if (listBg == ListBg.PREMIUM_GLASS || listBg == ListBg.GLASS) {
            val isPremium = listBg == ListBg.PREMIUM_GLASS
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val alphaScale = if (isPremium) 1f else 0.55f

                // Soft radial color blobs under a frosted veil
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = (if (isDark) 0.34f else 0.24f) * alphaScale),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.16f, h * 0.14f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.16f, h * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFAF52DE).copy(alpha = (if (isDark) 0.28f else 0.18f) * alphaScale),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.36f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.88f, h * 0.36f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF52E5FF).copy(alpha = (if (isDark) 0.24f else 0.20f) * alphaScale),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.22f, h * 0.78f),
                        radius = w * 0.74f
                    ),
                    radius = w * 0.74f,
                    center = Offset(w * 0.22f, h * 0.78f)
                )
                if (isPremium) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF4FD8).copy(alpha = if (isDark) 0.18f else 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.80f, h * 0.88f),
                            radius = w * 0.60f
                        ),
                        radius = w * 0.60f,
                        center = Offset(w * 0.80f, h * 0.88f)
                    )
                }
            }
            // Frosted veil over blobs for calm legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) Color(0x36080C16) else Color(0x58FFFFFF)
                    )
            )
        }
        content()
    }
}
