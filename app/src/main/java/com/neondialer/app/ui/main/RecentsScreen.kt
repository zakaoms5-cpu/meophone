package com.neondialer.app.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.SwipeAction
import com.neondialer.app.logic.CallDayGroup
import com.neondialer.app.logic.CallDirection
import com.neondialer.app.logic.CallFilter
import com.neondialer.app.logic.GroupedCallItem
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.recording.RecordingEntry
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.liquidGlass
import dev.chrisbanes.haze.hazeSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsScreen(
    dayGroups: List<CallDayGroup>,
    recordingByCallId: Map<Long, RecordingEntry>,
    filter: CallFilter,
    searchQuery: String,
    swipeStart: SwipeAction,
    swipeEnd: SwipeAction,
    hasCallLogPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onFilterChange: (CallFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCallNumber: (String) -> Unit,
    onOpenInfo: (GroupedCallItem) -> Unit,
    onSwipeAction: (SwipeAction, GroupedCallItem) -> Unit,
    onClearLog: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    val hazeState = LocalHazeState.current
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var expandedPlayerCallId by remember { mutableStateOf<Long?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // Scrolling list feeds HazeSource underneath floating top controls and bottom dock
        val sourceMod = if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier

        LazyColumn(
            modifier = sourceMod.fillMaxSize(),
            contentPadding = PaddingValues(top = 108.dp, bottom = 112.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!hasCallLogPermission) {
                item(key = "perm_card") {
                    PermissionBannerCard(
                        title = "Call log access needed",
                        body = "Allow Call Log & Phone permissions to show recent calls directly in NeonDialer.",
                        actionLabel = "Grant access",
                        onClick = onRequestPermissions
                    )
                }
            }

            if (dayGroups.isEmpty()) {
                item(key = "empty_recents") {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = if (filter == CallFilter.MISSED) "No missed calls" else "No recent calls",
                        subtitle = if (searchQuery.isNotBlank()) "No calls match \"$searchQuery\"" else "Your call history stays 100% on this device."
                    )
                }
            } else {
                dayGroups.forEach { group ->
                    item(key = "header_${group.date}") {
                        Text(
                            text = group.header,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(
                        items = group.items,
                        key = { "${it.primary.id}_${group.date}" }
                    ) { item ->
                        val recording = remember(item.primary.id, recordingByCallId) {
                            recordingByCallId[item.primary.id]
                        }
                        val isPlayerOpen = expandedPlayerCallId == item.primary.id

                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                when (value) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        if (swipeStart != SwipeAction.NONE) {
                                            onSwipeAction(swipeStart, item)
                                        }
                                        false
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        if (swipeEnd != SwipeAction.NONE) {
                                            onSwipeAction(swipeEnd, item)
                                        }
                                        false
                                    }
                                    SwipeToDismissBoxValue.Settled -> false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = swipeStart != SwipeAction.NONE,
                            enableDismissFromEndToStart = swipeEnd != SwipeAction.NONE,
                            backgroundContent = {
                                val direction = dismissState.dismissDirection
                                val action = when (direction) {
                                    SwipeToDismissBoxValue.StartToEnd -> swipeStart
                                    SwipeToDismissBoxValue.EndToStart -> swipeEnd
                                    else -> SwipeAction.NONE
                                }
                                if (action != SwipeAction.NONE) {
                                    val (bg, icon, align) = swipeVisuals(action, palette.accent, palette.danger, palette.success, direction)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(bg)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = align
                                    ) {
                                        Icon(icon, contentDescription = action.name, tint = Color.White)
                                    }
                                }
                            }
                        ) {
                            RecentCallRow(
                                item = item,
                                recording = recording,
                                isPlayerExpanded = isPlayerOpen,
                                onTapRow = { onCallNumber(item.primary.number) },
                                onTogglePlayer = {
                                    expandedPlayerCallId = if (isPlayerOpen) null else item.primary.id
                                },
                                onOpenInfo = { onOpenInfo(item) }
                            )
                        }
                    }
                }
            }
        }

        // Single floating glass top control row (NO heavy title bar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            AnimatedContent(
                targetState = searchExpanded,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "recents_top_bar"
            ) { expanded ->
                if (expanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.padding(start = 8.dp).size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search name or number…",
                                    color = palette.textTertiary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recents_search_input")
                            )
                        }
                        IconButton(
                            onClick = {
                                onSearchQueryChange("")
                                searchExpanded = false
                            },
                            modifier = Modifier.testTag("recents_search_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = palette.textSecondary)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Round glass search button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                                .testTag("recents_search_button")
                                .clickable { searchExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search calls",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // Center All / Missed segmented glass pill
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(CallFilter.ALL to "All", CallFilter.MISSED to "Missed").forEach { (f, label) ->
                                val selected = filter == f
                                Box(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) {
                                                if (palette.isDark) Color(0x38FFFFFF) else Color(0xEEFFFFFF)
                                            } else Color.Transparent
                                        )
                                        .testTag("recents_filter_${f.name.lowercase()}")
                                        .clickable { onFilterChange(f) }
                                        .padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) palette.accent else palette.textSecondary
                                    )
                                }
                            }
                        }

                        // Right glass pill: Clear Log + Settings
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .liquidGlass(shape = CircleShape, blurRadius = 22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.testTag("recents_clear_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = "Clear call log",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("recents_settings_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear call history?") },
            text = { Text("This removes all call log entries on your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearLog()
                    },
                    modifier = Modifier.testTag("confirm_clear_log_button")
                ) {
                    Text("Clear", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RecentCallRow(
    item: GroupedCallItem,
    recording: RecordingEntry?,
    isPlayerExpanded: Boolean,
    onTapRow: () -> Unit,
    onTogglePlayer: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val palette = LocalNeonPalette.current
    val record = item.primary
    val isMissed = record.direction == CallDirection.MISSED || record.direction == CallDirection.REJECTED
    val displayTitle = buildString {
        append(record.displayName?.takeIf { it.isNotBlank() } ?: PhoneFormatter.formatDisplay(record.number))
        if (item.mergedCount > 1) append(" (${item.mergedCount})")
    }
    val timeText = remember(record.timestampMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(record.timestampMillis))
    }

    val dirIcon = when (record.direction) {
        CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
        CallDirection.MISSED, CallDirection.REJECTED -> Icons.AutoMirrored.Rounded.CallMissed
        CallDirection.BLOCKED -> Icons.Rounded.Block
        CallDirection.VOICEMAIL -> Icons.Rounded.Voicemail
        CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(22.dp), blurRadius = 16.dp, elevated = false)
            .clickable(onClick = onTapRow)
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            .testTag("recent_call_row_${record.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isMissed) palette.danger.copy(alpha = 0.14f)
                        else palette.accent.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                val initial = displayTitle.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                Text(
                    text = initial,
                    color = if (isMissed) palette.danger else palette.accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isMissed) palette.danger else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (recording != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accent.copy(alpha = 0.15f))
                                .clickable(onClick = onTogglePlayer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("recording_badge_${record.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = "Has recording",
                                    tint = palette.accent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "REC",
                                    color = palette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = dirIcon,
                        contentDescription = null,
                        tint = if (isMissed) palette.danger else palette.textTertiary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (!record.displayName.isNullOrBlank()) PhoneFormatter.formatDisplay(record.number) else timeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary
                )
            }

            IconButton(
                onClick = onOpenInfo,
                modifier = Modifier.testTag("recent_info_${record.id}")
            ) {
                Icon(
                    Icons.Rounded.Info,
                    contentDescription = "Call details",
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isPlayerExpanded && recording != null,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (recording != null) {
                RecordingPlayer(
                    entry = recording,
                    modifier = Modifier.padding(top = 8.dp, end = 6.dp)
                )
            }
        }
    }
}

@Composable
internal fun PermissionBannerCard(
    title: String,
    body: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val palette = LocalNeonPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(24.dp), blurRadius = 18.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        TextButton(
            onClick = onClick,
            modifier = Modifier.align(Alignment.End).testTag("grant_permission_button")
        ) {
            Text(actionLabel, color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val palette = LocalNeonPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 56.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .liquidGlass(shape = CircleShape, elevated = false),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(34.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}

private fun swipeVisuals(
    action: SwipeAction,
    accent: Color,
    danger: Color,
    success: Color,
    direction: SwipeToDismissBoxValue
): Triple<Color, androidx.compose.ui.graphics.vector.ImageVector, Alignment> {
    val align = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
    return when (action) {
        SwipeAction.CALL -> Triple(success, Icons.Rounded.Call, align)
        SwipeAction.MESSAGE, SwipeAction.WHATSAPP -> Triple(accent, Icons.Rounded.ChatBubbleOutline, align)
        SwipeAction.DELETE -> Triple(danger, Icons.Rounded.DeleteOutline, align)
        SwipeAction.BLOCK -> Triple(Color(0xFF4A4A4F), Icons.Rounded.Block, align)
        SwipeAction.NONE -> Triple(Color.Transparent, Icons.Rounded.Call, align)
    }
}
