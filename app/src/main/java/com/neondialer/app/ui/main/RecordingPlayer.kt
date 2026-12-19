package com.neondialer.app.ui.main

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.neondialer.app.logic.CallGrouping
import com.neondialer.app.recording.RecordingEntry
import com.neondialer.app.ui.theme.LocalNeonPalette
import com.neondialer.app.ui.theme.liquidGlass
import kotlinx.coroutines.delay

@Composable
fun RecordingPlayer(
    entry: RecordingEntry,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalNeonPalette.current

    var player by remember(entry.uriString) { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(entry.uriString) { mutableStateOf(false) }
    var isUnavailable by remember(entry.uriString) { mutableStateOf(false) }
    var positionMs by remember(entry.uriString) { mutableIntStateOf(0) }
    var durationMs by remember(entry.uriString) {
        mutableIntStateOf((entry.durationSeconds * 1000L).toInt().coerceAtLeast(1000))
    }

    DisposableEffect(entry.uriString) {
        val created = runCatching {
            val mp = MediaPlayer()
            mp.setDataSource(context, Uri.parse(entry.uriString))
            mp.prepare()
            mp.setOnCompletionListener {
                isPlaying = false
                positionMs = 0
                runCatching { mp.seekTo(0) }
            }
            durationMs = mp.duration.coerceAtLeast(1000)
            mp
        }.onFailure {
            isUnavailable = true
        }.getOrNull()
        player = created

        onDispose {
            runCatching { created?.stop() }
            runCatching { created?.release() }
            player = null
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            positionMs = runCatching { player?.currentPosition ?: positionMs }.getOrDefault(positionMs)
            delay(200L)
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(
                shape = RoundedCornerShape(18.dp),
                elevated = false,
                blurRadius = 14.dp
            )
    ) {
        if (isUnavailable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = palette.danger,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Recording file is missing or unavailable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val mp = player ?: return@IconButton
                        runCatching {
                            if (mp.isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        }.onFailure { isUnavailable = true }
                    },
                    modifier = Modifier.testTag("recording_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause recording" else "Play recording",
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { next ->
                            positionMs = next.toInt()
                            runCatching { player?.seekTo(positionMs) }
                        },
                        valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.divider
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = CallGrouping.formatDuration((positionMs / 1000L)),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = CallGrouping.formatDuration((durationMs / 1000L)),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary
                        )
                    }
                }
            }
        }
    }
}
