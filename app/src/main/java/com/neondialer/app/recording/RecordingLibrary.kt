package com.neondialer.app.recording

import android.content.Context
import com.neondialer.app.logic.CallRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lightweight private index stored in `filesDir/recordings_index.tsv` linking recordings
 * to calls by normalized number and timestamp without requiring a database.
 */
object RecordingLibrary {
    private const val INDEX_FILE = "recordings_index.tsv"
    private const val DELIM = "\t"

    private fun indexFile(context: Context): File = File(context.filesDir, INDEX_FILE)

    suspend fun loadAll(context: Context): List<RecordingEntry> = withContext(Dispatchers.IO) {
        val file = indexFile(context)
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            file.readLines()
                .mapNotNull { decodeLine(it) }
                .sortedByDescending { it.startedAtMillis }
        }.getOrDefault(emptyList())
    }

    suspend fun addEntry(context: Context, entry: RecordingEntry) = withContext(Dispatchers.IO) {
        runCatching {
            val file = indexFile(context)
            file.appendText(encodeLine(entry) + "\n")
        }
    }

    suspend fun deleteEntry(context: Context, id: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val all = loadAll(context)
            val removed = all.firstOrNull { it.id == id }
            if (removed != null) {
                RecordingStorage.deleteUri(context, removed.uriString)
            }
            val remaining = all.filterNot { it.id == id }
            val text = remaining.joinToString("\n") { encodeLine(it) } +
                if (remaining.isNotEmpty()) "\n" else ""
            indexFile(context).writeText(text)
            removed != null
        }.getOrDefault(false)
    }

    suspend fun findForCall(context: Context, call: CallRecord): RecordingEntry? {
        val all = loadAll(context)
        return RecordingMatch.findMatchForCall(call, all)
    }

    private fun encodeLine(entry: RecordingEntry): String = listOf(
        clean(entry.id),
        clean(entry.uriString),
        clean(entry.fileName),
        clean(entry.number),
        clean(entry.displayName),
        entry.startedAtMillis.toString(),
        entry.durationSeconds.toString(),
        entry.sourceUsed.toString()
    ).joinToString(DELIM)

    private fun decodeLine(line: String): RecordingEntry? {
        if (line.isBlank()) return null
        val parts = line.split(DELIM)
        if (parts.size < 8) return null
        return RecordingEntry(
            id = parts[0],
            uriString = parts[1],
            fileName = parts[2],
            number = parts[3],
            displayName = parts[4],
            startedAtMillis = parts[5].toLongOrNull() ?: return null,
            durationSeconds = parts[6].toLongOrNull() ?: 0L,
            sourceUsed = parts[7].toIntOrNull() ?: 0
        )
    }

    private fun clean(value: String): String =
        value.replace(DELIM, " ").replace("\n", " ").replace("\r", " ")
}
