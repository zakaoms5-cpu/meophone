package com.neondialer.app.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.UiStyle
import com.neondialer.app.ui.theme.LocalLiveBlurEnabled
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.liquidGlass

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FAVORITES("Favorites", Icons.Rounded.Star, Icons.Outlined.StarOutline, "dock_tab_favorites"),
    RECENTS("Recents", Icons.Rounded.History, Icons.Outlined.History, "dock_tab_recents"),
    CONTACTS("Contacts", Icons.Rounded.Contacts, Icons.Outlined.Contacts, "dock_tab_contacts"),
    KEYPAD("Keypad", Icons.Rounded.Dialpad, Icons.Outlined.Dialpad, "dock_tab_keypad")
}

@Composable
fun LiquidDock(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    tabLabels: Map<MainTab, String> = emptyMap()
) {
    val palette = LocalNeonPalette.current
    val liveBlur = LocalLiveBlurEnabled.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dockShape = RoundedCornerShape(34.dp)
    val lensShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(66.dp)
                .liquidGlass(
                    shape = dockShape,
                    liveBlur = liveBlur,
                    blurRadius = 26.dp,
                    elevated = true,
                    tintOverride = when {
                        palette.uiStyle == UiStyle.NEON && palette.isDark -> Color(0xCC0D1322)
                        palette.isDark -> Color(0xA61A2230)
                        else -> Color(0xC8FFFFFF)
                    }
                )
                .padding(5.dp)
        ) {
            val tabCount = MainTab.entries.size
            val slotWidth = maxWidth / tabCount
            val selectedIndex = MainTab.entries.indexOf(selectedTab).coerceAtLeast(0)
            val visualIndex = if (isRtl) (tabCount - 1 - selectedIndex) else selectedIndex

            val lensOffsetX by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dock_lens_offset"
            )

            // Smooth sliding glass lens indicator (auto-mirrors via LayoutDirection)
            val lensFill = when (palette.uiStyle) {
                UiStyle.NEON -> Brush.verticalGradient(
                    listOf(
                        palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.18f),
                        palette.accent.copy(alpha = if (palette.isDark) 0.12f else 0.08f)
                    )
                )
                else -> Brush.verticalGradient(
                    if (palette.isDark) {
                        listOf(Color(0x40FFFFFF), Color(0x1CFFFFFF))
                    } else {
                        listOf(Color(0xF0FFFFFF), Color(0xB8F0F5FF))
                    }
                )
            }
            val lensBorder = Brush.linearGradient(
                if (palette.uiStyle == UiStyle.NEON) {
                    listOf(palette.accent.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f))
                } else if (palette.isDark) {
                    listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f))
                } else {
                    listOf(Color.White.copy(alpha = 0.96f), palette.accent.copy(alpha = 0.16f))
                }
            )

            Box(
                modifier = Modifier
                    .offset(x = lensOffsetX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .dockLensEffect(enabled = liveBlur && visualIndex >= 0, isDark = palette.isDark)
                    .clip(lensShape)
                    .background(lensFill)
                    .border(width = 1.dp, brush = lensBorder, shape = lensShape)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) palette.accent else palette.textSecondary,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "dock_tint_${tab.name}"
                    )
                    val label = tabLabels[tab] ?: tab.label

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(lensShape)
                            .testTag(tab.testTag)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTabSelected(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
