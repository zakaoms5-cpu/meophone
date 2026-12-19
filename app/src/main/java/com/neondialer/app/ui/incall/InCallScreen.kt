package com.neondialer.app.ui.incall

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.CallBackground
import com.neondialer.app.data.CallControlButton
import com.neondialer.app.data.ContactApps
import com.neondialer.app.data.WallpaperStore
import com.neondialer.app.logic.CallGrouping
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.recording.RecordingService
import com.neondialer.app.telecom.AudioRoute
import com.neondialer.app.telecom.CallManager
import com.neondialer.app.telecom.CallUiState
import com.neondialer.app.telecom.ManagedCallState
import com.neondialer.app.ui.theme.LocalNeonPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun InCallScreen(
    settings: AppSettings,
    callState: CallUiState,
    onRequestAddCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalNeonPalette.current
    val call = callState.primaryCall

    var showKeypad by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var dtmfBuffer by remember { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var recElapsed by remember { mutableLongStateOf(0L) }

    LaunchedEffect(call?.photoUri) {
        val uri = call?.photoUri
        photoBitmap = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }.getOrNull()
        }
    }

    LaunchedEffect(settings.inCallWallpaperPath, settings.wallpaperPath) {
        wallpaperBitmap = WallpaperStore.loadBitmap(settings.inCallWallpaperPath ?: settings.wallpaperPath)
    }

    LaunchedEffect(callState.isRecording, callState.recordingPaused) {
        if (!callState.isRecording) {
            recElapsed = 0L
        } else {
            while (callState.isRecording) {
                delay(1000L)
                if (!callState.recordingPaused) recElapsed += 1L
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Background layer: MATTE / BLURRED_PHOTO / WALLPAPER with adjustable callBlur
        InCallBackgroundLayer(
            mode = settings.callBackground,
            blurDp = settings.callBlur,
            accent = palette.accent,
            photo = photoBitmap,
            wallpaper = wallpaperBitmap
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top caller identity + optional secondary call/conference bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (callState.secondaryCall != null) {
                    val second = callState.secondaryCall
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x33FFFFFF))
                            .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = second.displayName,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (second.state == ManagedCallState.HOLDING) "On hold" else second.state.name.lowercase(),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { CallManager.swapCalls() },
                                modifier = Modifier.testTag("incall_swap_button")
                            ) {
                                Icon(Icons.Rounded.SwapCalls, "Swap calls", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { CallManager.mergeConference() },
                                modifier = Modifier.testTag("incall_merge_button")
                            ) {
                                Icon(Icons.Rounded.CallMerge, "Merge calls", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                } else {
                    Spacer(Modifier.height(22.dp))
                }

                // Dual-SIM badge
                if (!call?.simLabel.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.SimCard, null, tint = palette.accent, modifier = Modifier.size(13.dp))
                        Text(call?.simLabel.orEmpty(), color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Contact photo / avatar circle
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color(0x2EFFFFFF))
                        .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap!!.asImageBitmap(),
                            contentDescription = call?.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val initial = call?.displayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                        Text(initial, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = call?.displayName ?: "Call ending…",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                val subtitle = when (call?.state) {
                    ManagedCallState.RINGING -> "Incoming call"
                    ManagedCallState.DIALING -> "Calling…"
                    ManagedCallState.HOLDING -> "On hold"
                    ManagedCallState.ACTIVE -> CallGrouping.formatDuration(callState.elapsedSeconds)
                    ManagedCallState.DISCONNECTING, ManagedCallState.DISCONNECTED -> "Call ended"
                    else -> ""
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.80f),
                    style = MaterialTheme.typography.titleMedium
                )
                if (!call?.number.isNullOrBlank() && call?.displayName != PhoneFormatter.formatDisplay(call?.number.orEmpty())) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = PhoneFormatter.formatDisplay(call?.number.orEmpty()),
                        color = Color.White.copy(alpha = 0.62f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Recording active/paused status pill
                if (callState.isRecording) {
                    Spacer(Modifier.height(10.dp))
                    val blink by rememberInfiniteTransition(label = "rec_blink").animateFloat(
                        initialValue = 1f,
                        targetValue = if (callState.recordingPaused) 0.55f else 0.2f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "rec_alpha"
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x55FF3B30))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FiberManualRecord,
                            contentDescription = null,
                            tint = if (callState.recordingPaused) Color(0xFFFFD60A) else Color(0xFFFF453A),
                            modifier = Modifier.size(11.dp).alpha(blink)
                        )
                        Text(
                            text = if (callState.recordingPaused) "REC PAUSED" else "REC ${CallGrouping.formatDuration(recElapsed)}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom action area
            if (call?.state == ManagedCallState.RINGING) {
                IncomingAnswerControls(
                    style = settings.answerStyle,
                    onAnswer = { CallManager.answer() },
                    onDecline = { CallManager.reject() },
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Configurable button grid + optional Record button
                    val buttons = remember(settings.callButtons, settings.recordingEnabled) {
                        buildList {
                            addAll(settings.callButtons.take(6))
                        }
                    }

                    buttons.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowItems.forEach { control ->
                                when (control) {
                                    CallControlButton.MUTE -> InCallActionButton(
                                        icon = if (callState.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        label = "Mute",
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = callState.isMuted,
                                        accent = palette.accent,
                                        onClick = { CallManager.toggleMute() }
                                    )
                                    CallControlButton.KEYPAD -> InCallActionButton(
                                        icon = Icons.Rounded.Dialpad,
                                        label = "Keypad",
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = showKeypad,
                                        accent = palette.accent,
                                        onClick = { showKeypad = !showKeypad }
                                    )
                                    CallControlButton.AUDIO -> InCallActionButton(
                                        icon = when (callState.audioRoute) {
                                            AudioRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                                            AudioRoute.WIRED_HEADSET -> Icons.Rounded.Headset
                                            AudioRoute.SPEAKER -> Icons.Rounded.VolumeUp
                                            AudioRoute.EARPIECE -> Icons.Rounded.PhoneInTalk
                                        },
                                        label = when (callState.audioRoute) {
                                            AudioRoute.BLUETOOTH -> "Bluetooth"
                                            AudioRoute.WIRED_HEADSET -> "Headset"
                                            else -> "Speaker"
                                        },
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = callState.audioRoute != AudioRoute.EARPIECE,
                                        accent = palette.accent,
                                        onClick = {
                                            if (callState.supportedRoutes.size > 2) showAudioDialog = true
                                            else CallManager.toggleSpeaker()
                                        }
                                    )
                                    CallControlButton.HOLD -> InCallActionButton(
                                        icon = Icons.Rounded.Pause,
                                        label = "Hold",
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = call?.state == ManagedCallState.HOLDING,
                                        enabled = call?.canHold != false,
                                        accent = palette.accent,
                                        onClick = { CallManager.toggleHold() }
                                    )
                                    CallControlButton.ADD_CALL -> InCallActionButton(
                                        icon = Icons.Rounded.AddIcCall,
                                        label = "Add call",
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = false,
                                        accent = palette.accent,
                                        onClick = onRequestAddCall
                                    )
                                    CallControlButton.MERGE -> InCallActionButton(
                                        icon = Icons.Rounded.CallMerge,
                                        label = "Merge",
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = call?.isConference == true,
                                        enabled = call?.canMerge == true,
                                        accent = palette.accent,
                                        onClick = { CallManager.mergeConference() }
                                    )
                                    CallControlButton.MESSAGE -> InCallActionButton(
                                        icon = Icons.Rounded.ChatBubbleOutline,
                                        label = "Message",
                                        style = settings.callButtonStyle,
                                        buttonShape = settings.buttonShape,
                                        buttonFill = settings.buttonFill,
                                        active = false,
                                        accent = palette.accent,
                                        onClick = {
                                            val num = call?.number.orEmpty()
                                            if (num.isNotBlank()) ContactApps.openSms(context, num)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Bottom row: optional Record button + End Call button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.recordingEnabled) {
                            InCallActionButton(
                                icon = Icons.Rounded.FiberManualRecord,
                                label = if (callState.isRecording) "Stop rec" else "Record",
                                subLabel = if (callState.isRecording) {
                                    if (callState.recordingPaused) "Paused" else CallGrouping.formatDuration(recElapsed)
                                } else null,
                                style = settings.callButtonStyle,
                                buttonShape = settings.buttonShape,
                                buttonFill = settings.buttonFill,
                                active = callState.isRecording,
                                activeColorOverride = Color(0xFFFF3B30),
                                accent = palette.accent,
                                testTag = "incall_record_button",
                                onClick = {
                                    if (callState.isRecording) {
                                        RecordingService.stopIfActive(context)
                                    } else {
                                        RecordingService.start(
                                            context = context,
                                            number = call?.number.orEmpty(),
                                            displayName = call?.displayName.orEmpty()
                                        )
                                    }
                                }
                            )
                        } else {
                            Spacer(Modifier.size(68.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30))
                                .testTag("incall_end_button")
                                .clickable { CallManager.disconnect() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End call",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(Modifier.size(68.dp))
                    }
                }
            }
        }

        // Slide-up DTMF Keypad overlay
        AnimatedVisibility(
            visible = showKeypad && call?.state != ManagedCallState.RINGING,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            DtmfOverlay(
                typed = dtmfBuffer,
                onDigit = { ch ->
                    dtmfBuffer += ch
                    CallManager.playDtmf(ch)
                },
                onClose = { showKeypad = false }
            )
        }
    }

    if (showAudioDialog) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            title = { Text("Audio output") },
            text = {
                Column {
                    callState.supportedRoutes.forEach { route ->
                        val label = when (route) {
                            AudioRoute.EARPIECE -> "Earpiece"
                            AudioRoute.SPEAKER -> "Speaker"
                            AudioRoute.BLUETOOTH -> "Bluetooth"
                            AudioRoute.WIRED_HEADSET -> "Wired headset"
                        }
                        TextButton(
                            onClick = {
                                CallManager.setAudioRoute(route)
                                showAudioDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (callState.audioRoute == route) "$label (Active)" else label,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun InCallBackgroundLayer(
    mode: CallBackground,
    blurDp: Float,
    accent: Color,
    photo: Bitmap?,
    wallpaper: Bitmap?
) {
    val activeBitmap = when (mode) {
        CallBackground.BLURRED_PHOTO -> photo ?: wallpaper
        CallBackground.WALLPAPER -> wallpaper ?: photo
        CallBackground.MATTE -> null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141D2E), Color(0xFF0A0E17), Color(0xFF05070C))
                )
            )
    ) {
        if (activeBitmap != null) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0f) {
                Modifier.blur(blurDp.dp)
            } else {
                Modifier
            }
            Image(
                bitmap = activeBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(blurMod)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88070B14))
            )
        } else {
            // Soft atmospheric matte tint
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                            radius = 900f
                        )
                    )
            )
        }
    }
}

@Composable
private fun DtmfOverlay(
    typed: String,
    onDigit: (Char) -> Unit,
    onClose: () -> Unit
) {
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf('*', '0', '#'))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(Color(0xEE101725))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.width(40.dp))
            Text(
                text = typed.ifEmpty { "Keypad" },
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("dtmf_close_button")) {
                Icon(Icons.Rounded.Close, "Close keypad", tint = Color.White)
            }
        }
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                row.forEach { ch ->
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(0x28FFFFFF))
                            .clickable { onDigit(ch) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ch.toString(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}
