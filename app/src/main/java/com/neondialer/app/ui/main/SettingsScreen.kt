package com.neondialer.app.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.neondialer.app.compat.DeviceCompat
import com.neondialer.app.data.AccentPalette
import com.neondialer.app.data.AnswerStyle
import com.neondialer.app.data.AppLanguage
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.AppSettingsStore
import com.neondialer.app.data.BlurMode
import com.neondialer.app.data.ButtonFill
import com.neondialer.app.data.ButtonShape
import com.neondialer.app.data.CalendarMode
import com.neondialer.app.data.CallBackground
import com.neondialer.app.data.CallButtonStyle
import com.neondialer.app.data.DefaultTabPref
import com.neondialer.app.data.KeypadFont
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.data.LauncherIcon
import com.neondialer.app.data.ListBg
import com.neondialer.app.data.SwipeAction
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.data.WallpaperStore
import com.neondialer.app.recording.RecordingHelperService
import com.neondialer.app.recording.RecordingStorage
import com.neondialer.app.telecom.CallNotifier
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.NeonBackground
import com.neondialer.app.ui.theme.liquidGlass
import kotlinx.coroutines.launch

private enum class SettingsPage(val title: String) {
    ROOT("Settings"),
    DISPLAY("Display & Icons"),
    CALLS("Calls & In-Call UI"),
    RECORDING("Call Recording"),
    LANGUAGE("Language & System")
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalNeonPalette.current
    var page by remember { mutableStateOf(SettingsPage.ROOT) }
    var showRecordingConsent by remember { mutableStateOf(false) }

    BackHandler {
        if (page == SettingsPage.ROOT) onClose() else page = SettingsPage.ROOT
    }

    fun update(block: (AppSettings) -> AppSettings) {
        scope.launch { AppSettingsStore.update(context, block) }
    }

    val recordAudioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            update { it.copy(recordingEnabled = true, recordingConsentAccepted = true) }
        }
    }

    val listWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = WallpaperStore.saveListWallpaper(context, uri)
                if (path != null) update { it.copy(wallpaperPath = path) }
            }
        }
    }

    val inCallWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = WallpaperStore.saveInCallWallpaper(context, uri)
                if (path != null) update { it.copy(inCallWallpaperPath = path, callBackground = CallBackground.WALLPAPER) }
            }
        }
    }

    val safFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) RecordingStorage.setCustomFolderUri(context, uri)
    }

    NeonBackground(
        listBg = settings.listBg,
        isDark = palette.isDark,
        accent = palette.accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Floating glass top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .liquidGlass(shape = CircleShape, blurRadius = 22.dp)
                        .clickable {
                            if (page == SettingsPage.ROOT) onClose() else page = SettingsPage.ROOT
                        }
                        .testTag("settings_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.textPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState != SettingsPage.ROOT
                    (slideInHorizontally { if (forward) it / 4 else -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it / 4 else it / 4 } + fadeOut())
                },
                label = "settings_subpage"
            ) { currentPage ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 42.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentPage) {
                        SettingsPage.ROOT -> {
                            item {
                                GlassSection {
                                    SettingsNavRow(Icons.Rounded.Palette, "Display & Icons", "Style, blur, wallpaper, keypad, 7 app icons", "settings_nav_display") {
                                        page = SettingsPage.DISPLAY
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsNavRow(Icons.Rounded.Call, "Calls & In-Call UI", "Incoming mode, answer style, buttons, gestures", "settings_nav_calls") {
                                        page = SettingsPage.CALLS
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsNavRow(
                                        Icons.Rounded.FiberManualRecord,
                                        "Call Recording",
                                        if (settings.recordingEnabled) "Enabled (off-device sync disabled)" else "Off by default",
                                        "settings_nav_recording"
                                    ) {
                                        page = SettingsPage.RECORDING
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsNavRow(Icons.Rounded.Language, "Language & System", "${settings.language.displayName} • Privacy & OEM tips", "settings_nav_language") {
                                        page = SettingsPage.LANGUAGE
                                    }
                                }
                            }
                            item {
                                GlassSection {
                                    SettingsToggleRow(
                                        title = "Live glass blur",
                                        subtitle = if (settings.blurMode == BlurMode.AUTO) "Auto (hardware-safe)" else "Off (tint + rim only)",
                                        checked = settings.blurMode == BlurMode.AUTO,
                                        testTag = "settings_quick_blur_toggle"
                                    ) { on ->
                                        update { it.copy(blurMode = if (on) BlurMode.AUTO else BlurMode.OFF) }
                                    }
                                }
                            }
                            item {
                                Text(
                                    text = "Privacy: Zero internet permission, zero analytics, zero GMS. All data stays strictly on this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                        }

                        SettingsPage.DISPLAY -> {
                            item {
                                SectionLabel("Appearance")
                                GlassSection {
                                    ChipChoiceRow("UI Style", UiStyle.entries, settings.uiStyle, { it.name }) { v ->
                                        update { it.copy(uiStyle = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Theme", ThemeMode.entries, settings.themeMode, { it.name }) { v ->
                                        update { it.copy(themeMode = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsToggleRow(
                                        title = "Glass blur (Auto / Off)",
                                        subtitle = "Applies immediately across dock & pills",
                                        checked = settings.blurMode == BlurMode.AUTO,
                                        testTag = "settings_blur_toggle"
                                    ) { on -> update { it.copy(blurMode = if (on) BlurMode.AUTO else BlurMode.OFF) } }
                                    HorizontalDivider(color = palette.divider)
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Accent color", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            AccentPalette.entries.forEach { acc ->
                                                val c = Color(if (palette.isDark) acc.darkHex else acc.lightHex)
                                                val selected = settings.accent == acc
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(c)
                                                        .border(
                                                            width = if (selected) 3.dp else 1.dp,
                                                            color = if (selected) palette.textPrimary else Color.White.copy(alpha = 0.5f),
                                                            shape = CircleShape
                                                        )
                                                        .clickable { update { it.copy(accent = acc) } }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                SectionLabel("List Background & Wallpaper")
                                GlassSection {
                                    ChipChoiceRow("Background", ListBg.entries, settings.listBg, { it.name.replace('_', ' ') }) { v ->
                                        update { it.copy(listBg = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        TextButton(
                                            onClick = { listWallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                        ) {
                                            Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Pick wallpaper")
                                        }
                                        if (settings.wallpaperPath != null) {
                                            TextButton(
                                                onClick = {
                                                    scope.launch {
                                                        WallpaperStore.clearListWallpaper(context)
                                                        update { it.copy(wallpaperPath = null) }
                                                    }
                                                }
                                            ) { Text("Clear", color = palette.danger) }
                                        }
                                    }
                                }
                            }

                            item {
                                SectionLabel("Keypad & Font")
                                GlassSection {
                                    ChipChoiceRow("Keypad skin", KeypadSkin.entries, settings.keypadSkin, { it.name.replace('_', ' ') }) { v ->
                                        update { it.copy(keypadSkin = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Keypad font", KeypadFont.entries, settings.keypadFont, { it.name }) { v ->
                                        update { it.copy(keypadFont = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("Keypad scale (${"%.2f".format(settings.keypadScale)}x)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Slider(
                                            value = settings.keypadScale,
                                            onValueChange = { s -> update { it.copy(keypadScale = s) } },
                                            valueRange = 0.8f..1.3f,
                                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                                        )
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsToggleRow("Keypad haptics", "Tactile vibration on press", settings.keypadHaptics) { on ->
                                        update { it.copy(keypadHaptics = on) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsToggleRow("DTMF dial tones", "Play tones while tapping keys", settings.keypadTones) { on ->
                                        update { it.copy(keypadTones = on) }
                                    }
                                }
                            }

                            item {
                                SectionLabel("App Icon (7 styles)")
                                GlassSection {
                                    ChipChoiceRow("Launcher icon", LauncherIcon.entries, settings.launcherIcon, { it.name.replace('_', ' ') }) { icon ->
                                        update { it.copy(launcherIcon = icon) }
                                        DeviceCompat.applyLauncherIcon(context, icon)
                                    }
                                }
                            }
                        }

                        SettingsPage.CALLS -> {
                            item {
                                SectionLabel("Incoming Call Style")
                                GlassSection {
                                    ChipChoiceRow("Display mode", com.neondialer.app.data.IncomingStyle.entries, settings.incomingStyle, { it.name.replace('_', ' ') }) { v ->
                                        update { it.copy(incomingStyle = v) }
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !CallNotifier.canUseFullScreenIntent(context)) {
                                        HorizontalDivider(color = palette.divider)
                                        SettingsNavRow(Icons.Rounded.Apps, "Allow full-screen calls", "Required on Android 14+ for lock-screen calls") {
                                            DeviceCompat.openOverlaySettings(context)
                                        }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Answer style", AnswerStyle.entries, settings.answerStyle, { it.name }) { v ->
                                        update { it.copy(answerStyle = v) }
                                    }
                                }
                            }

                            item {
                                SectionLabel("In-Call Screen")
                                GlassSection {
                                    ChipChoiceRow("Button style", CallButtonStyle.entries, settings.callButtonStyle, { it.name }) { v ->
                                        update { it.copy(callButtonStyle = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Button shape", ButtonShape.entries, settings.buttonShape, { it.name }) { v ->
                                        update { it.copy(buttonShape = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Button fill", ButtonFill.entries, settings.buttonFill, { it.name }) { v ->
                                        update { it.copy(buttonFill = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Call background", CallBackground.entries, settings.callBackground, { it.name.replace('_', ' ') }) { v ->
                                        update { it.copy(callBackground = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("Call background blur (${settings.callBlur.toInt()} dp)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Slider(
                                            value = settings.callBlur,
                                            onValueChange = { b -> update { it.copy(callBlur = b) } },
                                            valueRange = 0f..48f
                                        )
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    TextButton(
                                        onClick = { inCallWallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pick custom call wallpaper")
                                    }
                                }
                            }

                            item {
                                SectionLabel("Behavior & Gestures")
                                GlassSection {
                                    SettingsToggleRow("Flash alert", "Blink camera flash while ringing", settings.flashAlert) { on ->
                                        update { it.copy(flashAlert = on) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Default tab", DefaultTabPref.entries, settings.defaultTab, { it.name }) { v ->
                                        update { it.copy(defaultTab = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Swipe right", SwipeAction.entries, settings.swipeStart, { it.name }) { v ->
                                        update { it.copy(swipeStart = v) }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    ChipChoiceRow("Swipe left", SwipeAction.entries, settings.swipeEnd, { it.name }) { v ->
                                        update { it.copy(swipeEnd = v) }
                                    }
                                }
                            }
                        }

                        SettingsPage.RECORDING -> {
                            item {
                                GlassSection {
                                    SettingsToggleRow(
                                        title = "Enable call recording",
                                        subtitle = "Optional, OFF by default. Saved locally as AAC .m4a.",
                                        checked = settings.recordingEnabled,
                                        testTag = "settings_recording_toggle"
                                    ) { enable ->
                                        if (!enable) {
                                            update { it.copy(recordingEnabled = false, autoRecord = false) }
                                        } else if (!settings.recordingConsentAccepted) {
                                            showRecordingConsent = true
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) update { it.copy(recordingEnabled = true) }
                                            else recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsToggleRow(
                                        title = "Auto-record calls",
                                        subtitle = "Start recording automatically when answered",
                                        checked = settings.autoRecord && settings.recordingEnabled
                                    ) { on ->
                                        if (settings.recordingEnabled) update { it.copy(autoRecord = on) }
                                    }
                                }
                            }
                            item {
                                SectionLabel("Storage Folder")
                                GlassSection {
                                    SettingsNavRow(
                                        Icons.Rounded.FolderOpen,
                                        "Choose recording folder",
                                        RecordingStorage.getCustomFolderUri(context)?.let { "Custom folder selected" }
                                            ?: "Default: ${RecordingStorage.defaultFolderLabel()}"
                                    ) { safFolderPicker.launch(null) }
                                    if (RecordingStorage.getCustomFolderUri(context) != null) {
                                        HorizontalDivider(color = palette.divider)
                                        TextButton(
                                            onClick = { RecordingStorage.setCustomFolderUri(context, null) },
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) { Text("Reset to default folder") }
                                    }
                                }
                            }
                            item {
                                SectionLabel("Compatibility Helper")
                                GlassSection {
                                    val helperOn = RecordingHelperService.isEnabled(context)
                                    SettingsNavRow(
                                        Icons.Rounded.AccessibilityNew,
                                        "Recording helper service",
                                        if (helperOn) "Enabled (reads no screen content)" else "Optional — tap to open Accessibility settings"
                                    ) {
                                        DeviceCompat.openAccessibilitySettings(context)
                                    }
                                }
                            }
                        }

                        SettingsPage.LANGUAGE -> {
                            item {
                                SectionLabel("Language (11 languages)")
                                GlassSection {
                                    AppLanguage.entries.forEachIndexed { idx, lang ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { update { it.copy(language = lang) } }
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                .testTag("lang_option_${lang.tag}"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = if (settings.language == lang) palette.accent else palette.textPrimary,
                                                fontWeight = if (settings.language == lang) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            if (settings.language == lang) {
                                                Text("Selected", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                            }
                                        }
                                        if (idx < AppLanguage.entries.lastIndex) HorizontalDivider(color = palette.divider)
                                    }
                                }
                            }
                            item {
                                SectionLabel("Calendar")
                                GlassSection {
                                    ChipChoiceRow("Calendar dates", CalendarMode.entries, settings.calendarMode, { it.name }) { v ->
                                        update { it.copy(calendarMode = v) }
                                    }
                                }
                            }
                            item {
                                SectionLabel("OEM Reliability")
                                GlassSection {
                                    SettingsNavRow(
                                        Icons.Rounded.BatterySaver,
                                        DeviceCompat.oemAutoStartLabel(),
                                        "Prevent system killers from stopping incoming call UI"
                                    ) { DeviceCompat.openOemAutoLaunch(context) }
                                    HorizontalDivider(color = palette.divider)
                                    SettingsNavRow(
                                        Icons.Rounded.BatterySaver,
                                        "Ignore battery optimizations",
                                        if (DeviceCompat.isIgnoringBatteryOptimizations(context)) "Already unrestricted" else "Recommended for reliable ringing"
                                    ) { DeviceCompat.openBatteryOptimizationSettings(context) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecordingConsent) {
        AlertDialog(
            onDismissRequest = { showRecordingConsent = false },
            title = { Text("Call recording notice") },
            text = {
                Text("Call recording legality varies by country and region. You are responsible for informing participants where required. Recordings stay 100% locally on your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRecordingConsent = false
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            update { it.copy(recordingEnabled = true, recordingConsentAccepted = true) }
                        } else {
                            recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                ) { Text("I understand") }
            },
            dismissButton = {
                TextButton(onClick = { showRecordingConsent = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalNeonPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
    )
}

@Composable
private fun GlassSection(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(24.dp), blurRadius = 18.dp, elevated = false)
    ) { content() }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String = "",
    onClick: () -> Unit
) {
    val palette = LocalNeonPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = palette.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.textTertiary)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String = "",
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalNeonPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun <T> ChipChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    val palette = LocalNeonPalette.current
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { item ->
                val isSelected = item == selected
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isSelected) palette.accent
                            else if (palette.isDark) Color(0x28FFFFFF) else Color(0x14000000)
                        )
                        .clickable { onSelect(item) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label(item),
                        color = if (isSelected) palette.onAccent else palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
