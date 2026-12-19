package com.neondialer.app.compat

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.neondialer.app.data.BlurMode
import java.util.Locale

object BlurPolicy {
    private val knownBuggyGpuKeywords = listOf(
        "swiftshader",
        "llvmpipe",
        "mali-400",
        "mali-450",
        "mali-t720",
        "powervr rogue ge8",
        "adreno 30",
        "adreno 32",
        "adreno 33"
    )

    fun supportsLiveBlur(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) return false
        val board = Build.BOARD.lowercase(Locale.ROOT)
        val hardware = Build.HARDWARE.lowercase(Locale.ROOT)
        val model = Build.MODEL.lowercase(Locale.ROOT)
        val fingerprint = "$board $hardware $model"
        if (knownBuggyGpuKeywords.any { fingerprint.contains(it) }) return false
        return true
    }

    fun isLiveBlurEnabled(context: Context, mode: BlurMode): Boolean = when (mode) {
        BlurMode.OFF -> false
        BlurMode.AUTO -> supportsLiveBlur(context)
    }

    fun supportsAgslShaders(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}
