package com.neondialer.app.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.ContactApps
import com.neondialer.app.data.ContactEntry
import com.neondialer.app.data.VideoCallAction
import com.neondialer.app.logic.CallDirection
import com.neondialer.app.logic.CallGrouping
import com.neondialer.app.logic.CallRecord
import com.neondialer.app.logic.JalaliCalendar
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.recording.RecordingEntry
import com.neondialer.app.recording.RecordingLibrary
import com.neondialer.app.recording.RecordingMatch
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.liquidGlass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactProfileSheet(
    displayName: String,
    phoneNumber: String,
    contact: ContactEntry?,
    isBlocked: Boolean,
    onDismiss: () -> Unit,
    onCall: (String) -> Unit,
    onMessage: (String) -> Unit,
    onWhatsApp: (String) -> Unit,
    onOpenVideoSheet: (Long?, String) -> Unit,
    onOpenFullHistory: (String, String) -> Unit,
    onToggleFavorite: (ContactEntry) -> Unit,
    onToggleBlock: (String) -> Unit,
    onShare: (String, String) -> Unit
) {
    val palette = LocalNeonPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    val hasWhatsApp = remember(phoneNumber) {
        val validDigits = PhoneFormatter.digitsForInternationalUrl(phoneNumber)
        validDigits.length >= 7 && (
            runCatching { context.packageManager.getPackageInfo("com.whatsapp", 0); true }.getOrDefault(false) ||
                runCatching { context.packageManager.getPackageInfo("com.whatsapp.w4b", 0); true }.getOrDefault(false)
            )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) Color(0xFF141B29) else Color(0xFFF6F8FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "#",
                    color = palette.accent,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = PhoneFormatter.formatDisplay(phoneNumber),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }

            // Primary action pills row: Call, Message, Video call (ALWAYS shown), WhatsApp (when installed)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ProfileActionPill(
                    icon = Icons.Rounded.Call,
                    label = "Call",
                    tint = palette.success,
                    testTag = "profile_call_button",
                    onClick = { onCall(phoneNumber) }
                )
                ProfileActionPill(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = "SMS",
                    tint = palette.accent,
                    testTag = "profile_sms_button",
                    onClick = { onMessage(phoneNumber) }
                )
                ProfileActionPill(
                    icon = Icons.Rounded.Videocam,
                    label = "Video call",
                    tint = palette.accent,
                    testTag = "profile_video_button",
                    onClick = { onOpenVideoSheet(contact?.id, phoneNumber) }
                )
                if (hasWhatsApp) {
                    ProfileActionPill(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "WhatsApp",
                        tint = Color(0xFF25D366),
                        testTag = "profile_whatsapp_button",
                        onClick = { onWhatsApp(phoneNumber) }
                    )
                }
            }

            // Phone numbers card
            val numbers = contact?.numbers?.takeIf { it.isNotEmpty() }
            if (numbers != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = false)
                        .padding(vertical = 6.dp)
                ) {
                    numbers.forEachIndexed { idx, phone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCall(phone.number) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(phone.label, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                Text(
                                    PhoneFormatter.formatDisplay(phone.number),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textPrimary
                                )
                            }
                            Icon(Icons.Rounded.Call, "Call", tint = palette.success, modifier = Modifier.size(20.dp))
                        }
                        if (idx < numbers.lastIndex) HorizontalDivider(color = palette.divider)
                    }
                }
            }

            // Secondary actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = false)
            ) {
                SheetMenuRow(
                    icon = Icons.Rounded.History,
                    label = "View full history",
                    tint = palette.accent,
                    testTag = "profile_full_history_button",
                    onClick = { onOpenFullHistory(displayName, phoneNumber) }
                )
                HorizontalDivider(color = palette.divider)
                if (contact != null) {
                    SheetMenuRow(
                        icon = if (contact.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        label = if (contact.starred) "Remove from favorites" else "Add to favorites",
                        tint = palette.warning,
                        onClick = { onToggleFavorite(contact) }
                    )
                    HorizontalDivider(color = palette.divider)
                }
                SheetMenuRow(
                    icon = Icons.Rounded.Share,
                    label = "Share number",
                    tint = palette.textPrimary,
                    onClick = { onShare(displayName, phoneNumber) }
                )
                HorizontalDivider(color = palette.divider)
                SheetMenuRow(
                    icon = Icons.Rounded.Block,
                    label = if (isBlocked) "Unblock number" else "Block number",
                    tint = palette.danger,
                    onClick = { onToggleBlock(phoneNumber) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCallAppsSheet(
    contactId: Long?,
    phoneNumber: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalNeonPalette.current
    var actions by remember(contactId, phoneNumber) { mutableStateOf<List<VideoCallAction>?>(null) }

    LaunchedEffect(contactId, phoneNumber) {
        actions = ContactApps.discoverVideoActions(context, contactId, phoneNumber)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) Color(0xFF141B29) else Color(0xFFF6F8FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Video call",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = PhoneFormatter.formatDisplay(phoneNumber),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            val list = actions
            when {
                list == null -> Text("Checking available video apps…", color = palette.textSecondary)
                list.isEmpty() -> Text(
                    "No compatible video-calling apps found on this device.",
                    color = palette.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = false)
                    ) {
                        list.forEachIndexed { idx, action ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        ContactApps.launchAction(context, action)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("video_app_${action.app.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Videocam, null, tint = palette.accent, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(action.app.displayName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    if (action.label != action.app.displayName) {
                                        Text(action.label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    }
                                }
                            }
                            if (idx < list.lastIndex) HorizontalDivider(color = palette.divider)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullCallHistorySheet(
    displayName: String,
    phoneNumber: String,
    history: List<CallRecord>,
    useJalali: Boolean,
    onDismiss: () -> Unit,
    onCall: (String) -> Unit,
    onDeleteAllHistory: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalNeonPalette.current
    var recordings by remember { mutableStateOf<List<RecordingEntry>>(emptyList()) }
    var expandedCallId by remember { mutableStateOf<Long?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        recordings = RecordingLibrary.loadAll(context)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (palette.isDark) Color(0xFF141B29) else Color(0xFFF6F8FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${PhoneFormatter.formatDisplay(phoneNumber)} • ${history.size} calls", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                IconButton(onClick = { onCall(phoneNumber) }) {
                    Icon(Icons.Rounded.Call, "Call", tint = palette.success)
                }
                IconButton(
                    onClick = { confirmDelete = true },
                    enabled = history.isNotEmpty(),
                    modifier = Modifier.testTag("history_delete_all_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteForever,
                        "Delete this number's history",
                        tint = if (history.isNotEmpty()) palette.danger else palette.textTertiary
                    )
                }
            }

            if (history.isEmpty()) {
                Text("No calls recorded for this number.", color = palette.textSecondary, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(history, key = { it.id }) { call ->
                        val rec = remember(call.id, recordings) { RecordingMatch.findMatchForCall(call, recordings) }
                        val isMissed = call.direction == CallDirection.MISSED || call.direction == CallDirection.REJECTED
                        val dirIcon = when (call.direction) {
                            CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
                            CallDirection.MISSED, CallDirection.REJECTED -> Icons.AutoMirrored.Rounded.CallMissed
                            else -> Icons.AutoMirrored.Rounded.CallReceived
                        }
                        val timeText = remember(call.timestampMillis, useJalali) {
                            val clock = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(call.timestampMillis))
                            if (useJalali) {
                                "${JalaliCalendar.formatLong(JalaliCalendar.fromEpochMillis(call.timestampMillis))} • $clock"
                            } else {
                                SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(call.timestampMillis))
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(shape = RoundedCornerShape(18.dp), elevated = false)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    dirIcon,
                                    contentDescription = call.direction.name,
                                    tint = if (isMissed) palette.danger else palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = call.direction.name.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isMissed) palette.danger else palette.textPrimary
                                    )
                                    Text(timeText, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                                if (!call.simLabel.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(end = 8.dp)
                                    ) {
                                        Icon(Icons.Rounded.SimCard, null, tint = palette.textTertiary, modifier = Modifier.size(13.dp))
                                        Text(call.simLabel, fontSize = 10.sp, color = palette.textTertiary)
                                    }
                                }
                                if (call.durationSeconds > 0) {
                                    Text(
                                        CallGrouping.formatDuration(call.durationSeconds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (rec != null) {
                                    IconButton(
                                        onClick = { expandedCallId = if (expandedCallId == call.id) null else call.id }
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, "Play recording", tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            AnimatedVisibility(visible = expandedCallId == call.id && rec != null) {
                                if (rec != null) {
                                    RecordingPlayer(entry = rec, modifier = Modifier.padding(top = 8.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this number's history?") },
            text = { Text("All calls matching ${PhoneFormatter.formatDisplay(phoneNumber)} will be removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteAllHistory(phoneNumber)
                        onDismiss()
                    }
                ) {
                    Text("Delete all", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalNeonPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
    }
}

@Composable
private fun SheetMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String = "",
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
