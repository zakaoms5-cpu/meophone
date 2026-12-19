package com.neondialer.app.ui.incall

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.AnswerStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val AnswerGreen = Color(0xFF30D158)
private val DeclineRed = Color(0xFFFF453A)

@Composable
fun IncomingAnswerControls(
    style: AnswerStyle,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (style) {
        AnswerStyle.IOS -> IosSlideAnswer(onAnswer, onDecline, modifier)
        AnswerStyle.PIXEL -> PixelVerticalSwipeAnswer(onAnswer, onDecline, modifier)
        AnswerStyle.HUAWEI -> HuaweiCenterSlideAnswer(onAnswer, onDecline, modifier)
        AnswerStyle.ASUS -> AsusPulseButtons(onAnswer, onDecline, modifier)
        AnswerStyle.HONOR -> HonorCapsuleSlideAnswer(onAnswer, onDecline, modifier)
        AnswerStyle.NOTHING -> NothingMatrixAnswer(onAnswer, onDecline, modifier)
    }
}

@Composable
private fun IosSlideAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dirSign = if (isRtl) -1f else 1f
    val offsetX = remember { Animatable(0f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Decline circular button above track
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(DeclineRed)
                        .testTag("answer_decline_button")
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDecline()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CallEnd, "Decline", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text("Decline", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            }
        }

        // Slide-to-answer glass pill
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Color(0x38FFFFFF), Color(0x22FFFFFF))))
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .padding(6.dp)
        ) {
            val thumbSizePx = with(density) { 62.dp.toPx() }
            val maxDragPx = (constraints.maxWidth - thumbSizePx).coerceAtLeast(1f)
            val progress = (offsetX.value * dirSign / maxDragPx).coerceIn(0f, 1f)

            Text(
                text = "slide to answer",
                color = Color.White.copy(alpha = (1f - progress * 1.6f).coerceIn(0f, 0.9f)),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Light),
                modifier = Modifier.align(Alignment.Center)
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .testTag("answer_slide_thumb")
                    .pointerInput(isRtl, maxDragPx) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (offsetX.value * dirSign > maxDragPx * 0.72f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAnswer()
                                    } else {
                                        offsetX.animateTo(0f, spring(dampingRatio = 0.65f))
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { offsetX.animateTo(0f, spring()) }
                            }
                        ) { _, dragAmount ->
                            scope.launch {
                                val next = (offsetX.value + dragAmount).let {
                                    if (isRtl) it.coerceIn(-maxDragPx, 0f) else it.coerceIn(0f, maxDragPx)
                                }
                                offsetX.snapTo(next)
                            }
                        }
                    }
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAnswer()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Call, "Slide to answer", tint = AnswerGreen, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun PixelVerticalSwipeAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 84.dp.toPx() }
    val offsetY = remember { Animatable(0f) }

    val pulse by rememberInfiniteTransition(label = "pixel_pulse").animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pixel_bounce"
    )

    Column(
        modifier = modifier.fillMaxWidth().height(230.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = AnswerGreen.copy(alpha = 0.85f),
            modifier = Modifier.offset(y = pulse.dp).size(28.dp)
        )
        Text("Swipe up to answer", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .size(76.dp)
                .clip(CircleShape)
                .background(
                    when {
                        offsetY.value < -24f -> AnswerGreen
                        offsetY.value > 24f -> DeclineRed
                        else -> Color.White
                    }
                )
                .testTag("answer_pixel_handle")
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetY.value < -thresholdPx -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAnswer()
                                    }
                                    offsetY.value > thresholdPx -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDecline()
                                    }
                                    else -> offsetY.animateTo(0f, spring(dampingRatio = 0.65f))
                                }
                            }
                        },
                        onDragCancel = { scope.launch { offsetY.animateTo(0f, spring()) } }
                    ) { _, drag ->
                        scope.launch {
                            offsetY.snapTo((offsetY.value + drag).coerceIn(-thresholdPx * 1.4f, thresholdPx * 1.4f))
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (offsetY.value > 24f) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                contentDescription = "Swipe up to answer or down to decline",
                tint = if (offsetY.value < -24f || offsetY.value > 24f) Color.White else Color(0xFF132030),
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(Modifier.height(14.dp))
        Text("Swipe down to decline", color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp)
        Icon(
            Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = DeclineRed.copy(alpha = 0.78f),
            modifier = Modifier.offset(y = (-pulse).dp).size(26.dp)
        )
    }
}

@Composable
private fun HuaweiCenterSlideAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dirSign = if (isRtl) -1f else 1f
    val offsetX = remember { Animatable(0f) }
    val thresholdPx = with(density) { 104.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(CircleShape)
            .background(Color(0x28FFFFFF))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.CallEnd, "Decline", tint = DeclineRed, modifier = Modifier.size(28.dp).clickable { onDecline() })
            Icon(Icons.Rounded.Call, "Answer", tint = AnswerGreen, modifier = Modifier.size(28.dp).clickable { onAnswer() })
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(66.dp)
                .clip(CircleShape)
                .background(
                    when {
                        offsetX.value * dirSign > 26f -> AnswerGreen
                        offsetX.value * dirSign < -26f -> DeclineRed
                        else -> Color.White
                    }
                )
                .testTag("answer_huawei_handle")
                .pointerInput(isRtl) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value * dirSign > thresholdPx -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAnswer()
                                    }
                                    offsetX.value * dirSign < -thresholdPx -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDecline()
                                    }
                                    else -> offsetX.animateTo(0f, spring(dampingRatio = 0.7f))
                                }
                            }
                        }
                    ) { _, drag ->
                        scope.launch {
                            offsetX.snapTo((offsetX.value + drag).coerceIn(-thresholdPx * 1.25f, thresholdPx * 1.25f))
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Call,
                contentDescription = "Drag to answer or decline",
                tint = if (kotlin.math.abs(offsetX.value) > 26f) Color.White else Color(0xFF101828),
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun AsusPulseButtons(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier
) {
    val haptics = LocalHapticFeedback.current
    val pulse by rememberInfiniteTransition(label = "asus_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "asus_scale"
    )
    val ringAlpha by rememberInfiniteTransition(label = "asus_alpha").animateFloat(
        initialValue = 0.48f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "asus_ring_alpha"
    )

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulse)
                        .alpha(ringAlpha)
                        .clip(CircleShape)
                        .background(DeclineRed)
                )
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(DeclineRed)
                        .testTag("answer_decline_button")
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDecline()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CallEnd, "Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Decline", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulse)
                        .alpha(ringAlpha)
                        .clip(CircleShape)
                        .background(AnswerGreen)
                )
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(AnswerGreen)
                        .testTag("answer_accept_button")
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAnswer()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Call, "Answer", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Answer", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun HonorCapsuleSlideAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0x2DFFFFFF))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(28.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(DeclineRed)
                .testTag("answer_decline_button")
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDecline()
                },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Text("Decline", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(62.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(AnswerGreen)
                .testTag("answer_accept_button")
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAnswer()
                },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Text("Answer", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun NothingMatrixAnswer(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .clip(CircleShape)
                .background(Color(0xFF141517))
                .border(1.2.dp, DeclineRed.copy(alpha = 0.85f), CircleShape)
                .testTag("answer_decline_button")
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDecline()
                },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CallEnd, "Decline", tint = DeclineRed, modifier = Modifier.size(24.dp))
                Text("DECLINE", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .clip(CircleShape)
                .background(Color.White)
                .testTag("answer_accept_button")
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAnswer()
                },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Call, "Answer", tint = Color.Black, modifier = Modifier.size(24.dp))
                Text("ANSWER", color = Color.Black, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, fontSize = 13.sp)
            }
        }
    }
}
