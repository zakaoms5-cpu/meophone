package com.neondialer.app.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import com.neondialer.app.logic.PhoneFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ExternalCallApp(val displayName: String, val packages: List<String>) {
    WHATSAPP("WhatsApp", listOf("com.whatsapp")),
    WHATSAPP_BUSINESS("WhatsApp Business", listOf("com.whatsapp.w4b")),
    TELEGRAM("Telegram", listOf("org.telegram.messenger")),
    SIGNAL("Signal", listOf("org.thoughtcrime.securesms")),
    GOOGLE_MEET("Google Meet", listOf("com.google.android.apps.tachyon", "com.google.android.apps.meetings")),
    VIBER("Viber", listOf("com.viber.voip")),
    BOTIM("Botim", listOf("im.thebot.messenger")),
    IMO("imo", listOf("com.imo.android.imoim")),
    SKYPE("Skype", listOf("com.skype.raider")),
    CARRIER_VIDEO("Carrier Video", emptyList())
}

data class VideoCallAction(
    val app: ExternalCallApp,
    val label: String,
    val intent: Intent
)

object ContactApps {

    private val videoMimeKeywords = listOf(
        "whatsapp" to ExternalCallApp.WHATSAPP,
        "whatsapp.w4b" to ExternalCallApp.WHATSAPP_BUSINESS,
        "telegram" to ExternalCallApp.TELEGRAM,
        "securesms" to ExternalCallApp.SIGNAL,
        "tachyon" to ExternalCallApp.GOOGLE_MEET,
        "meetings" to ExternalCallApp.GOOGLE_MEET,
        "viber" to ExternalCallApp.VIBER,
        "thebot" to ExternalCallApp.BOTIM,
        "imo" to ExternalCallApp.IMO,
        "skype" to ExternalCallApp.SKYPE
    )

    suspend fun discoverVideoActions(
        context: Context,
        contactId: Long?,
        phoneNumber: String
    ): List<VideoCallAction> = withContext(Dispatchers.IO) {
        val discovered = LinkedHashMap<ExternalCallApp, VideoCallAction>()

        // 1. Inspect ContactsContract.Data for app-registered video call rows
        if (contactId != null && contactId > 0L) {
            runCatching {
                val projection = arrayOf(
                    ContactsContract.Data._ID,
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.Data.DATA3
                )
                context.contentResolver.query(
                    ContactsContract.Data.CONTENT_URI,
                    projection,
                    "${ContactsContract.Data.CONTACT_ID} = ?",
                    arrayOf(contactId.toString()),
                    null
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(ContactsContract.Data._ID)
                    val mimeIdx = cursor.getColumnIndex(ContactsContract.Data.MIMETYPE)
                    val descIdx = cursor.getColumnIndex(ContactsContract.Data.DATA3)
                    while (cursor.moveToNext()) {
                        val dataId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty().lowercase() else continue
                        val desc = if (descIdx >= 0) cursor.getString(descIdx).orEmpty() else ""

                        val matchedApp = videoMimeKeywords.firstOrNull { (key, _) -> mime.contains(key) }?.second
                        if (matchedApp != null && (mime.contains("video") || desc.contains("video", ignoreCase = true) || mime.contains("voip"))) {
                            val dataUri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId)
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(dataUri, mime)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            if (canResolve(context, intent)) {
                                discovered.putIfAbsent(
                                    matchedApp,
                                    VideoCallAction(
                                        app = matchedApp,
                                        label = desc.ifBlank { "${matchedApp.displayName} video" },
                                        intent = intent
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Fallback discovery for installed messaging/video apps
        val intlDigits = PhoneFormatter.digitsForInternationalUrl(phoneNumber)
        if (intlDigits.isNotEmpty()) {
            val installedApps = listOf(
                ExternalCallApp.WHATSAPP to "https://wa.me/$intlDigits",
                ExternalCallApp.WHATSAPP_BUSINESS to "https://wa.me/$intlDigits",
                ExternalCallApp.TELEGRAM to "tg://resolve?phone=+$intlDigits",
                ExternalCallApp.SIGNAL to "sgnl://signal.me/#p/+$intlDigits",
                ExternalCallApp.VIBER to "viber://chat?number=+$intlDigits",
                ExternalCallApp.SKYPE to "skype:+$intlDigits?call&video=true",
                ExternalCallApp.IMO to "imo://",
                ExternalCallApp.BOTIM to "botim://"
            )
            for ((app, uriStr) in installedApps) {
                if (discovered.containsKey(app)) continue
                val pkg = app.packages.firstOrNull { isInstalled(context, it) } ?: continue
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (canResolve(context, intent)) {
                    discovered[app] = VideoCallAction(app, app.displayName, intent)
                } else {
                    context.packageManager.getLaunchIntentForPackage(pkg)?.let { launch ->
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        discovered[app] = VideoCallAction(app, app.displayName, launch)
                    }
                }
            }
            // Google Meet launcher entry if installed
            if (!discovered.containsKey(ExternalCallApp.GOOGLE_MEET)) {
                val meetPkg = ExternalCallApp.GOOGLE_MEET.packages.firstOrNull { isInstalled(context, it) }
                if (meetPkg != null) {
                    context.packageManager.getLaunchIntentForPackage(meetPkg)?.let { launch ->
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        discovered[ExternalCallApp.GOOGLE_MEET] = VideoCallAction(
                            ExternalCallApp.GOOGLE_MEET,
                            ExternalCallApp.GOOGLE_MEET.displayName,
                            launch
                        )
                    }
                }
            }
        }

        // 3. Carrier video call entry
        val carrierIntent = Intent("android.intent.action.CALL").apply {
            data = Uri.parse("tel:${Uri.encode(phoneNumber)}")
            putExtra("android.telecom.extra.START_CALL_WITH_VIDEO_STATE", 3)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        discovered[ExternalCallApp.CARRIER_VIDEO] = VideoCallAction(
            app = ExternalCallApp.CARRIER_VIDEO,
            label = ExternalCallApp.CARRIER_VIDEO.displayName,
            intent = carrierIntent
        )

        discovered.values.toList()
    }

    /** Launches WhatsApp chat directly using app package if installed, otherwise https://wa.me/<digits>. */
    fun openWhatsAppChat(context: Context, phoneNumber: String): Boolean {
        val digits = PhoneFormatter.digitsForInternationalUrl(phoneNumber)
        if (digits.isEmpty()) return false
        val uri = Uri.parse("https://wa.me/$digits")
        val targetPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { isInstalled(context, it) }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                if (targetPkg != null) setPackage(targetPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openSms(context: Context, phoneNumber: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchAction(context: Context, action: VideoCallAction): Boolean {
        return runCatching {
            context.startActivity(action.intent)
            true
        }.getOrDefault(false)
    }

    private fun isInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun canResolve(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
        }.getOrDefault(false)
    }
}
