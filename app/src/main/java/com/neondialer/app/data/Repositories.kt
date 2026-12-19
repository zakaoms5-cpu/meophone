package com.neondialer.app.data

import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.provider.BlockedNumberContract
import android.provider.CallLog
import android.provider.ContactsContract
import com.neondialer.app.logic.CallDirection
import com.neondialer.app.logic.CallRecord
import com.neondialer.app.logic.PhoneFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactEntry(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val primaryNumber: String,
    val numbers: List<ContactPhone>,
    val photoUri: String?,
    val starred: Boolean
) {
    val sectionLetter: String
        get() {
            val first = displayName.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (first.isLetter()) first.toString() else "#"
        }
}

data class ContactPhone(
    val number: String,
    val label: String,
    val type: Int
)

data class BlockedEntry(
    val id: Long,
    val originalNumber: String,
    val e164Number: String?
)

class ContactsRepository(private val context: Context) {

    suspend fun loadContacts(): List<ContactEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.LABEL,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED
            )
            val byId = LinkedHashMap<Long, MutableContactBuilder>()
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val keyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else continue
                    if (number.isEmpty()) continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().ifBlank { number } else number
                    val lookup = if (keyIdx >= 0) cursor.getString(keyIdx).orEmpty() else ""
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    val customLabel = if (labelIdx >= 0) cursor.getString(labelIdx) else null
                    val label = ContactsContract.CommonDataKinds.Phone
                        .getTypeLabel(context.resources, type, customLabel)
                        .toString()
                    val photo = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                    val starred = starIdx >= 0 && cursor.getInt(starIdx) == 1

                    val builder = byId.getOrPut(id) {
                        MutableContactBuilder(id, lookup, name, photo, starred)
                    }
                    val exists = builder.numbers.any { PhoneFormatter.areEquivalent(it.number, number) }
                    if (!exists) {
                        builder.numbers.add(ContactPhone(number = number, label = label, type = type))
                    }
                }
            }
            byId.values.mapNotNull { it.build() }
        }.getOrDefault(emptyList())
    }

    suspend fun findByNumber(number: String): ContactEntry? = withContext(Dispatchers.IO) {
        if (number.isBlank()) return@withContext null
        runCatching {
            val all = loadContacts()
            all.firstOrNull { entry ->
                entry.numbers.any { PhoneFormatter.areEquivalent(it.number, number) }
            }
        }.getOrNull()
    }

    suspend fun toggleStarred(contactId: Long, starred: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply {
                put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
            }
            val uri = ContactsContract.Contacts.CONTENT_URI.buildUpon()
                .appendPath(contactId.toString())
                .build()
            context.contentResolver.update(uri, values, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun createContact(name: String, phone: String): Boolean = withContext(Dispatchers.IO) {
        if (name.isBlank() || phone.isBlank()) return@withContext false
        runCatching {
            val ops = arrayListOf(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build(),
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                    .build(),
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.trim())
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                    .build()
            )
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        }.getOrDefault(false)
    }

    suspend fun deleteContact(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = ContactsContract.RawContacts.CONTENT_URI
            val deleted = context.contentResolver.delete(
                uri,
                "${ContactsContract.RawContacts.CONTACT_ID} = ?",
                arrayOf(contactId.toString())
            )
            deleted > 0
        }.getOrDefault(false)
    }

    private class MutableContactBuilder(
        val id: Long,
        val lookupKey: String,
        val displayName: String,
        val photoUri: String?,
        val starred: Boolean
    ) {
        val numbers = ArrayList<ContactPhone>()
        fun build(): ContactEntry? {
            val primary = numbers.firstOrNull()?.number ?: return null
            return ContactEntry(
                id = id,
                lookupKey = lookupKey,
                displayName = displayName,
                primaryNumber = primary,
                numbers = numbers,
                photoUri = photoUri,
                starred = starred
            )
        }
    }
}

class CallLogRepository(private val context: Context) {

    suspend fun loadRecentCalls(limit: Int = 400): List<CallRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.CACHED_PHOTO_URI,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            )
            val result = ArrayList<CallRecord>()
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val photoIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_PHOTO_URI)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)

                while (cursor.moveToNext() && result.size < limit) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } else null
                    val photo = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                    val rawType = if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                    val duration = if (durIdx >= 0) cursor.getLong(durIdx) else 0L

                    result.add(
                        CallRecord(
                            id = id,
                            number = number.ifEmpty { "Unknown" },
                            displayName = name,
                            photoUri = photo,
                            direction = mapDirection(rawType),
                            timestampMillis = date,
                            durationSeconds = duration
                        )
                    )
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    /** Returns full call history matching any equivalent normalized form of [number]. */
    suspend fun loadHistoryForNumber(number: String, limit: Int = 500): List<CallRecord> =
        withContext(Dispatchers.IO) {
            if (number.isBlank()) return@withContext emptyList()
            runCatching {
                loadRecentCalls(limit = limit * 2)
                    .filter { PhoneFormatter.areEquivalent(it.number, number) }
                    .take(limit)
            }.getOrDefault(emptyList())
        }

    suspend fun deleteByIds(ids: List<Long>): Int = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext 0
        runCatching {
            val placeholders = ids.joinToString(",") { "?" }
            val args = ids.map { it.toString() }.toTypedArray()
            context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} IN ($placeholders)",
                args
            )
        }.getOrDefault(0)
    }

    /** Deletes every call log entry whose normalized number matches [number]. */
    suspend fun deleteAllForNumber(number: String): Int = withContext(Dispatchers.IO) {
        if (number.isBlank()) return@withContext 0
        runCatching {
            val matchingIds = loadHistoryForNumber(number, limit = 2_000).map { it.id }
            deleteByIds(matchingIds)
        }.getOrDefault(0)
    }

    suspend fun clearAll(): Int = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null)
        }.getOrDefault(0)
    }

    private fun mapDirection(type: Int): CallDirection = when (type) {
        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
        CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
        CallLog.Calls.BLOCKED_TYPE -> CallDirection.BLOCKED
        CallLog.Calls.VOICEMAIL_TYPE -> CallDirection.VOICEMAIL
        else -> CallDirection.INCOMING
    }
}

class BlockedNumbersRepository(private val context: Context) {

    fun canUseSystemBlockList(): Boolean = runCatching {
        BlockedNumberContract.canCurrentUserBlockNumbers(context)
    }.getOrDefault(false)

    suspend fun loadBlockedNumbers(): List<BlockedEntry> = withContext(Dispatchers.IO) {
        if (!canUseSystemBlockList()) return@withContext emptyList()
        runCatching {
            val list = ArrayList<BlockedEntry>()
            val projection = arrayOf(
                BlockedNumberContract.BlockedNumbers.COLUMN_ID,
                BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER,
                BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER
            )
            context.contentResolver.query(
                BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_ID)
                val origIdx = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER)
                val e164Idx = cursor.getColumnIndex(BlockedNumberContract.BlockedNumbers.COLUMN_E164_NUMBER)
                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val orig = if (origIdx >= 0) cursor.getString(origIdx).orEmpty() else continue
                    val e164 = if (e164Idx >= 0) cursor.getString(e164Idx) else null
                    list.add(BlockedEntry(id = id, originalNumber = orig, e164Number = e164))
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    suspend fun isBlocked(number: String): Boolean = withContext(Dispatchers.IO) {
        if (number.isBlank() || !canUseSystemBlockList()) return@withContext false
        runCatching {
            BlockedNumberContract.isBlocked(context, number)
        }.getOrDefault(false)
    }

    suspend fun block(number: String): Boolean = withContext(Dispatchers.IO) {
        if (number.isBlank() || !canUseSystemBlockList()) return@withContext false
        runCatching {
            val values = ContentValues().apply {
                put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number.trim())
            }
            context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values) != null
        }.getOrDefault(false)
    }

    suspend fun unblock(number: String): Boolean = withContext(Dispatchers.IO) {
        if (number.isBlank() || !canUseSystemBlockList()) return@withContext false
        runCatching {
            BlockedNumberContract.unblock(context, number.trim()) > 0
        }.getOrDefault(false)
    }
}
