package com.neondialer.app

import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

object CrashLog {
    private const val FILE_NAME = "last_crash.log"
    private const val FLAG_NAME = "pending_crash.flag"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                writeCrash(appContext, thread, throwable)
            }
            if (isFatalCrashLoop(appContext)) {
                runCatching {
                    val intent = Intent(appContext, CrashReportActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK or
                                Intent.FLAG_ACTIVITY_NO_ANIMATION
                        )
                    }
                    appContext.startActivity(intent)
                }
                exitProcess(10)
            } else {
                previousHandler?.uncaughtException(thread, throwable) ?: exitProcess(10)
            }
        }
    }

    private fun logFile(context: Context): File = File(context.filesDir, FILE_NAME)
    private fun flagFile(context: Context): File = File(context.filesDir, FLAG_NAME)

    private fun writeCrash(context: Context, thread: Thread, throwable: Throwable) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val report = buildString {
            appendLine("=== NeonDialer Crash Report ===")
            appendLine("Time: $timestamp")
            appendLine("Thread: ${thread.name}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine()
            appendLine(sw.toString())
        }
        logFile(context).writeText(report)
        flagFile(context).writeText(System.currentTimeMillis().toString())
    }

    private fun isFatalCrashLoop(context: Context): Boolean {
        val flag = flagFile(context)
        if (!flag.exists()) return false
        val savedAt = flag.readText().toLongOrNull() ?: return true
        return (System.currentTimeMillis() - savedAt) < 15_000L
    }

    fun hasPendingCrash(context: Context): Boolean = flagFile(context).exists() && logFile(context).exists()

    fun readLastCrash(context: Context): String? {
        val file = logFile(context)
        return if (file.exists()) runCatching { file.readText() }.getOrNull() else null
    }

    fun clearPendingFlag(context: Context) {
        runCatching { flagFile(context).delete() }
    }

    fun clearAll(context: Context) {
        runCatching {
            flagFile(context).delete()
            logFile(context).delete()
        }
    }

    fun consumeAndOpenIfNeeded(context: Context): Boolean {
        if (!hasPendingCrash(context)) return false
        val intent = Intent(context, CrashReportActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
        return true
    }
}
