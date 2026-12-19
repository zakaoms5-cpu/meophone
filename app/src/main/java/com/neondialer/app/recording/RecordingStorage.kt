package com.neondialer.app.recording

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RecordingTarget(
    val uriString: String,
    val fileName: String,
    val fileDescriptor: ParcelFileDescriptor,
    val mediaStoreUri: Uri? = null,
    val fallbackUsed: Boolean = false,
    val fallbackNotice: String? = null
)

object RecordingStorage {
    private const val PREFS_NAME = "neondialer_recording_storage"
    private const val KEY_SAF_TREE = "saf_tree_uri"
    const val FOLDER_DISPLAY_NAME = "Neon Dialer"

    fun getCustomFolderUri(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAF_TREE, null)

    fun setCustomFolderUri(context: Context, uri: Uri?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (uri == null) {
            prefs.remove(KEY_SAF_TREE)
        } else {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            prefs.putString(KEY_SAF_TREE, uri.toString())
        }
        prefs.apply()
    }

    fun buildFileName(labelOrNumber: String, timestampMillis: Long = System.currentTimeMillis()): String {
        val safeLabel = labelOrNumber
            .trim()
            .replace(Regex("[^a-zA-Z0-9+\\u0600-\\u06FF_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "call" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
        return "NeonDialer_${safeLabel}_${stamp}.m4a"
    }

    /**
     * Opens a writable target descriptor for a new `.m4a` call recording.
     * Priority: user-picked SAF folder -> `Recordings/Neon Dialer` (API 31+) -> `Music/Neon Dialer` (API 24-30) -> app-private filesDir.
     */
    fun openTarget(context: Context, labelOrNumber: String, timestampMillis: Long): RecordingTarget? {
        val fileName = buildFileName(labelOrNumber, timestampMillis)
        val safUriStr = getCustomFolderUri(context)
        var fallbackNotice: String? = null

        if (!safUriStr.isNullOrBlank()) {
            val safTarget = openSafTarget(context, Uri.parse(safUriStr), fileName)
            if (safTarget != null) return safTarget
            fallbackNotice = "Selected folder unavailable — saved to default Neon Dialer folder."
        }

        val mediaTarget = openDefaultMediaStoreTarget(context, fileName, fallbackNotice)
        if (mediaTarget != null) return mediaTarget

        // Final guaranteed offline fallback in app-private storage
        return openPrivateTarget(context, fileName, fallbackNotice ?: "Saved to private app storage.")
    }

    private fun openSafTarget(context: Context, treeUri: Uri, fileName: String): RecordingTarget? {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                "audio/mp4",
                fileName
            ) ?: return null
            val pfd = context.contentResolver.openFileDescriptor(createdUri, "rw") ?: return null
            RecordingTarget(
                uriString = createdUri.toString(),
                fileName = fileName,
                fileDescriptor = pfd,
                mediaStoreUri = createdUri
            )
        }.getOrNull()
    }

    private fun openDefaultMediaStoreTarget(
        context: Context,
        fileName: String,
        fallbackNotice: String?
    ): RecordingTarget? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    "${Environment.DIRECTORY_RECORDINGS}/$FOLDER_DISPLAY_NAME"
                } else {
                    "${Environment.DIRECTORY_MUSIC}/$FOLDER_DISPLAY_NAME"
                }
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val itemUri = context.contentResolver.insert(collection, values) ?: return null
                val pfd = context.contentResolver.openFileDescriptor(itemUri, "rw") ?: return null
                RecordingTarget(
                    uriString = itemUri.toString(),
                    fileName = fileName,
                    fileDescriptor = pfd,
                    mediaStoreUri = itemUri,
                    fallbackUsed = fallbackNotice != null,
                    fallbackNotice = fallbackNotice
                )
            } else {
                @Suppress("DEPRECATION")
                val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val folder = File(base, FOLDER_DISPLAY_NAME).apply { mkdirs() }
                val file = File(folder, fileName)
                val pfd = ParcelFileDescriptor.open(
                    file,
                    ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_READ_WRITE or
                        ParcelFileDescriptor.MODE_TRUNCATE
                )
                RecordingTarget(
                    uriString = Uri.fromFile(file).toString(),
                    fileName = fileName,
                    fileDescriptor = pfd,
                    fallbackUsed = fallbackNotice != null,
                    fallbackNotice = fallbackNotice
                )
            }
        }.getOrNull()
    }

    private fun openPrivateTarget(
        context: Context,
        fileName: String,
        notice: String
    ): RecordingTarget? {
        return runCatching {
            val folder = File(context.filesDir, "recordings").apply { mkdirs() }
            val file = File(folder, fileName)
            val pfd = ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_CREATE or
                    ParcelFileDescriptor.MODE_READ_WRITE or
                    ParcelFileDescriptor.MODE_TRUNCATE
            )
            RecordingTarget(
                uriString = Uri.fromFile(file).toString(),
                fileName = fileName,
                fileDescriptor = pfd,
                fallbackUsed = true,
                fallbackNotice = notice
            )
        }.getOrNull()
    }

    fun finalizeTarget(context: Context, target: RecordingTarget) {
        runCatching { target.fileDescriptor.close() }
        val uri = target.mediaStoreUri ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri.authority == MediaStore.AUTHORITY) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(uri, values, null, null)
            }
        }
    }

    fun deleteUri(context: Context, uriString: String): Boolean = runCatching {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            uri.path?.let { File(it).delete() } ?: false
        } else {
            context.contentResolver.delete(uri, null, null) > 0
        }
    }.getOrDefault(false)

    fun defaultFolderLabel(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        "Recordings/$FOLDER_DISPLAY_NAME"
    } else {
        "Music/$FOLDER_DISPLAY_NAME"
    }
}
