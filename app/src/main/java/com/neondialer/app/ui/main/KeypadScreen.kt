package com.neondialer.app.ui.main

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.AppLanguage
import com.neondialer.app.data.ContactEntry
import com.neondialer.app.data.KeypadFont
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.logic.T9Search
import com.neondialer.app.telecom.SimAccount
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.NeonFonts
import com.neondialer.app.ui.theme.liquidGlass

private val KeypadRows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("*", "0", "#")
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    digits: String,
    contacts: List<ContactEntry>,
    availableSims: List<SimAccount>,
    skin: KeypadSkin,
    scale: Float,
    font: KeypadFont,
    customFontPath: String?,
    language: AppLanguage,
    hapticsEnabled: Boolean,
    tonesEnabled: Boolean,
    onDigitsChange: (String) -> Unit,
    onCall: (String, SimAccount?) -> Unit,
    onAddNumber: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonPalette.current
    val haptics = LocalHapticFeedback.current
    var selectedSimIndex by remember { mutableIntStateOf(0) }

    val fontFamily = remember(font, language, customFontPath) {
        NeonFonts.forKeypad(font, language, customFontPath)
    }
    val includeArabicSub = language.isRtl

    val toneGenerator = remember(tonesEnabled) {
        if (tonesEnabled) runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 65) }.getOrNull()
        else null
    }
    DisposableEffect(toneGenerator) {
        onDispose { runCatching { toneGenerator?.release() } }
    }

    val t9Matches by remember(digits, contacts) {
        derivedStateOf {
            if (digits.isBlank()) emptyList()
            else contacts
                .mapNotNull { c ->
                    val m = T9Search.matchContact(c.displayName, c.primaryNumber, digits)
                    if (m.matched) c to m.score else null
                }
                .sortedByDescending { it.second }
                .take(8)
                .map { it.first }
        }
    }

    // Stable callback so KeypadGrid never recomposes all 12 keys when `digits` updates
    val currentDigits = remember { mutableListOf(digits) }
    currentDigits[0] = digits
    val onDigitPressed = remember(toneGenerator, hapticsEnabled, tonesEnabled) {
        { key: String ->
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (tonesEnabled) playDtmfBeep(toneGenerator, key)
            onDigitsChange(currentDigits[0] + key)
        }
    }
    val onZeroLongPressed = remember(hapticsEnabled) {
        {
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onDigitsChange(currentDigits[0] + "+")
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 104.dp)
    ) {
        // Clamp key size cleanly to available height & width across 0.8x-1.3x
        val maxKeyFromWidth = (maxWidth - 48.dp) / 3f
        val maxKeyFromHeight = ((maxHeight - 230.dp) / 5.2f).coerceAtLeast(52.dp)
        val baseKey = minOf(maxKeyFromWidth, maxKeyFromHeight, 82.dp)
        val keySize = (baseKey * scale.coerceIn(0.8f, 1.3f)).coerceIn(50.dp, minOf(maxKeyFromWidth, 92.dp))
        val rowGap = (keySize * 0.16f).coerceIn(8.dp, 18.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            // Live T9 matches strip
            if (t9Matches.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(t9Matches, key = { it.id }) { match ->
                        Column(
                            modifier = Modifier
                                .liquidGlass(shape = RoundedCornerShape(16.dp), elevated = false, blurRadius = 14.dp)
                                .clickable { onDigitsChange(match.primaryNumber) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("t9_match_${match.id}")
                        ) {
                            Text(
                                text = match.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = PhoneFormatter.formatDisplay(match.primaryNumber),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Dialed number readout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (digits.isEmpty()) "" else PhoneFormatter.formatDisplay(digits),
                        color = palette.textPrimary,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = if (digits.length > 13) 26.sp else 36.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().testTag("keypad_display")
                    )
                    if (digits.isNotEmpty()) {
                        Text(
                            text = "Add to contacts",
                            color = palette.accent,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAddNumber(digits) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("keypad_add_contact")
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Isolated 12-key grid (prevents unnecessary redraws when digits change)
            KeypadGrid(
                skin = skin,
                keySize = keySize,
                rowGap = rowGap,
                fontFamily = fontFamily,
                isThinFont = font == KeypadFont.THIN,
                includeArabicSub = includeArabicSub,
                onDigit = onDigitPressed,
                onZeroLongPress = onZeroLongPressed
            )

            Spacer(Modifier.height(rowGap + 2.dp))

            // Action row: Dual-SIM picker / Call / Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (availableSims.size > 1) {
                    val currentSim = availableSims.getOrNull(selectedSimIndex % availableSims.size)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .liquidGlass(shape = CircleShape, elevated = false)
                            .clickable { selectedSimIndex = (selectedSimIndex + 1) % availableSims.size }
                            .testTag("keypad_sim_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.SimCard, "Switch SIM", tint = palette.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "S${(currentSim?.slotIndex ?: 0) + 1}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = { if (digits.isNotEmpty()) onAddNumber(digits) },
                        enabled = digits.isNotEmpty(),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PersonAdd,
                            "Save number",
                            tint = if (digits.isNotEmpty()) palette.textSecondary else Color.Transparent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                val callBtnColor = if (skin == KeypadSkin.NOTHING) palette.danger else palette.success
                Box(
                    modifier = Modifier
                        .size(keySize)
                        .shadow(10.dp, CircleShape, ambientColor = callBtnColor.copy(alpha = 0.4f))
                        .clip(CircleShape)
                        .background(callBtnColor)
                        .testTag("keypad_call_button")
                        .clickable {
                            val sim = if (availableSims.size > 1) availableSims[selectedSimIndex % availableSims.size] else null
                            onCall(digits, sim)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = {
                                if (digits.isNotEmpty()) onDigitsChange(digits.dropLast(1))
                            },
                            onLongClick = { onDigitsChange("") }
                        )
                        .testTag("keypad_backspace_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (digits.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Delete digit",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadGrid(
    skin: KeypadSkin,
    keySize: Dp,
    rowGap: Dp,
    fontFamily: FontFamily,
    isThinFont: Boolean,
    includeArabicSub: Boolean,
    onDigit: (String) -> Unit,
    onZeroLongPress: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(rowGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KeypadRows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(rowGap + 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { digit ->
                    val sub = remember(digit, includeArabicSub) {
                        T9Search.subLabelForDigit(digit, includeArabicSub)
                    }
                    KeypadKeyButton(
                        digit = digit,
                        subLabel = sub,
                        skin = skin,
                        keySize = keySize,
                        fontFamily = fontFamily,
                        isThinFont = isThinFont,
                        onTap = { onDigit(digit) },
                        onLongPress = if (digit == "0") onZeroLongPress else null
                    )
                }
            }
        }
    }
}

private fun playDtmfBeep(tg: ToneGenerator?, key: String) {
    val tone = when (key) {
        "0" -> ToneGenerator.TONE_DTMF_0
        "1" -> ToneGenerator.TONE_DTMF_1
        "2" -> ToneGenerator.TONE_DTMF_2
        "3" -> ToneGenerator.TONE_DTMF_3
        "4" -> ToneGenerator.TONE_DTMF_4
        "5" -> ToneGenerator.TONE_DTMF_5
        "6" -> ToneGenerator.TONE_DTMF_6
        "7" -> ToneGenerator.TONE_DTMF_7
        "8" -> ToneGenerator.TONE_DTMF_8
        "9" -> ToneGenerator.TONE_DTMF_9
        "*" -> ToneGenerator.TONE_DTMF_S
        "#" -> ToneGenerator.TONE_DTMF_P
        else -> return
    }
    runCatching { tg?.startTone(tone, 85) }
}
