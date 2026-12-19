package com.neondialer.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WallpaperStore {
    private const val DIR_NAME = "wallpapers"
    private const val LIST_FILE = "list_wallpaper.jpg"
    private const val INCALL_FILE = "incall_wallpaper.jpg"
    private const val MAX_DIMENSION = 1600

    private fun dir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    suspend fun saveListWallpaper(context: Context, uri: Uri): String? =
        saveScaledBitmap(context, uri, File(dir(context), LIST_FILE))

    suspend fun saveInCallWallpaper(context: Context, uri: Uri): String? =
        saveScaledBitmap(context, uri, File(dir(context), INCALL_FILE))

    suspend fun clearListWallpaper(context: Context) = withContext(Dispatchers.IO) {
        runCatching { File(dir(context), LIST_FILE).delete() }
    }

    suspend fun clearInCallWallpaper(context: Context) = withContext(Dispatchers.IO) {
        runCatching { File(dir(context), INCALL_FILE).delete() }
    }

    suspend fun loadBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private suspend fun saveScaledBitmap(context: Context, uri: Uri, dest: File): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, decodeOpts)
                } ?: return@runCatching null

                FileOutputStream(dest).use { out ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                decoded.recycle()
                dest.absolutePath
            }.getOrNull()
        }

    private fun calculateSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (w > maxDim * 2 || h > maxDim * 2) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }
}
