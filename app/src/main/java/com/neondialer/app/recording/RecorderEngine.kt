package com.neondialer.app.recording

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.delay

/**
 * AAC `.m4a` call recording engine with automatic source fallback chain:
 * VOICE_CALL -> VOICE_RECOGNITION -> VOICE_COMMUNICATION -> MIC.
 * Checks the first ~1 second for silence and remembers the last working source for the device.
 */
class RecorderEngine(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activeTarget: RecordingTarget? = null
    private var activeSource: Int = MediaRecorder.AudioSource.MIC
    private var startedAtMillis: Long = 0L
    private var isPaused: Boolean = false

    val isRecording: Boolean get() = recorder != null

    data class StartResult(
        val success: Boolean,
        val target: RecordingTarget? = null,
        val sourceUsed: Int = -1,
        val startedAtMillis: Long = 0L,
        val notice: String? = null
    )

    suspend fun start(labelOrNumber: String): StartResult {
        stop()
        val now = System.currentTimeMillis()
        val sources = orderedSources()

        for (source in sources) {
            val target = RecordingStorage.openTarget(context, labelOrNumber, now) ?: continue
            val created = createAndStart(source, target)
            if (created == null) {
                RecordingStorage.finalizeTarget(context, target)
                RecordingStorage.deleteUri(context, target.uriString)
                continue
            }

            // Sample first ~1 second to detect silent/blocked OEM audio sources
            val heardAudio = checkInitialAmplitude(created)
            if (!heardAudio && source != sources.last()) {
                runCatching { created.stop() }
                runCatching { created.release() }
                RecordingStorage.finalizeTarget(context, target)
                RecordingStorage.deleteUri(context, target.uriString)
                continue
            }

            recorder = created
            activeTarget = target
            activeSource = source
            startedAtMillis = now
            isPaused = false
            rememberWorkingSource(source)
            return StartResult(
                success = true,
                target = target,
                sourceUsed = source,
                startedAtMillis = now,
                notice = target.fallbackNotice
            )
        }

        return StartResult(
            success = false,
            notice = "Call recording failed on this device."
        )
    }

    fun pause() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && recorder != null && !isPaused) {
            runCatching {
                recorder?.pause()
                isPaused = true
            }
        }
    }

    fun resume() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && recorder != null && isPaused) {
            runCatching {
                recorder?.resume()
                isPaused = false
            }
        }
    }

    fun stop(): RecordingEntry? {
        val rec = recorder ?: return null
        val target = activeTarget
        val started = startedAtMillis
        val source = activeSource

        recorder = null
        activeTarget = null
        isPaused = false

        runCatching { rec.stop() }
        runCatching { rec.release() }

        if (target != null) {
            RecordingStorage.finalizeTarget(context, target)
            val duration = ((System.currentTimeMillis() - started) / 1000L).coerceAtLeast(1L)
            return RecordingEntry(
                id = "${started}_${target.fileName.hashCode()}",
                uriString = target.uriString,
                fileName = target.fileName,
                number = "",
                displayName = "",
                startedAtMillis = started,
                durationSeconds = duration,
                sourceUsed = source
            )
        }
        return null
    }

    private fun createAndStart(source: Int, target: RecordingTarget): MediaRecorder? {
        return runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(source)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44_100)
            mr.setAudioEncodingBitRate(128_000)
            mr.setOutputFile(target.fileDescriptor.fileDescriptor)
            mr.prepare()
            mr.start()
            mr
        }.getOrNull()
    }

    private suspend fun checkInitialAmplitude(mr: MediaRecorder): Boolean {
        var maxAmp = 0
        repeat(5) {
            delay(200L)
            val amp = runCatching { mr.maxAmplitude }.getOrDefault(0)
            if (amp > maxAmp) maxAmp = amp
        }
        return maxAmp > 25
    }

    private fun orderedSources(): List<Int> {
        val chain = listOf(
            MediaRecorder.AudioSource.VOICE_CALL,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.MIC
        )
        val preferred = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_LAST_SOURCE, -1)
        return if (preferred in chain) {
            listOf(preferred) + chain.filterNot { it == preferred }
        } else {
            chain
        }
    }

    private fun rememberWorkingSource(source: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LAST_SOURCE, source)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "neondialer_recorder_prefs"
        private const val KEY_LAST_SOURCE = "last_working_source"

        fun sourceLabel(source: Int): String = when (source) {
            MediaRecorder.AudioSource.VOICE_CALL -> "VOICE_CALL"
            MediaRecorder.AudioSource.VOICE_RECOGNITION -> "VOICE_RECOGNITION"
            MediaRecorder.AudioSource.VOICE_COMMUNICATION -> "VOICE_COMMUNICATION"
            MediaRecorder.AudioSource.MIC -> "MIC"
            else -> "AUTO"
        }
    }
}
