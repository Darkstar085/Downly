package com.sipun.downly.data

import android.content.Context
import com.sipun.downly.utils.decodeText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object HistoryStore {
    private const val PREFS_NAME = "downly-history"
    private const val KEY_RECORDS = "records"
    private const val KEY_RECORDS_JSON = "records_json"
    private const val KEY_DUPLICATE_PROMPT = "duplicate_prompt"
    private const val KEY_DUPLICATE_PROMPT_JSON = "duplicate_prompt_json"

    private val lock = Any()
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeRecordsJson(records: List<DownloadRecord>): String =
        json.encodeToString(records)

    fun decodeRecordsJson(raw: String): List<DownloadRecord> =
        runCatching { json.decodeFromString<List<DownloadRecord>>(raw) }.getOrDefault(emptyList())

    fun readHistory(context: Context, markActiveFailed: Boolean = false): List<DownloadRecord> {
        val records = synchronized(lock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_RECORDS_JSON, null)
                ?.let(::decodeRecordsJson)
                ?: prefs.getString(KEY_RECORDS, null)
                    ?.let(::readLegacyHistory)
                ?: emptyList()
        }
        if (!markActiveFailed) return records
        return records.map { record ->
            if (record.status == DownloadStatus.DOWNLOADING || record.status == DownloadStatus.QUEUED) {
                record.copy(status = DownloadStatus.FAILED)
            } else {
                record
            }
        }
    }

    fun writeHistory(context: Context, records: List<DownloadRecord>, commit: Boolean = false) {
        synchronized(lock) {
            val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_RECORDS_JSON, encodeRecordsJson(records))
                .remove(KEY_RECORDS)
            if (commit) editor.commit() else editor.apply()
        }
    }

    fun updateRecordStatus(
        context: Context,
        id: String,
        status: DownloadStatus,
        detail: String
    ) {
        if (id.isBlank()) return
        synchronized(lock) {
            val current = readHistory(context, markActiveFailed = false)
            if (current.none { it.id == id }) return
            val updated = current.map { record ->
                if (record.id == id) record.copy(status = status, detail = detail) else record
            }
            writeHistory(context, updated, commit = true)
        }
    }

    fun removeRecordById(context: Context, id: String) {
        if (id.isBlank()) return
        synchronized(lock) {
            val current = readHistory(context, markActiveFailed = false)
            val updated = current.filterNot { it.id == id }
            writeHistory(context, updated, commit = true)
            val prompt = readDuplicatePrompt(context)
            if (prompt != null && (prompt.recordId == id || updated.none { it.id == prompt.recordId })) {
                clearDuplicatePrompt(context)
            }
        }
    }

    fun mergeWorkerRecord(context: Context, id: String, workerRecord: DownloadRecord?) {
        synchronized(lock) {
            val stored = readHistory(context, markActiveFailed = false)
            val merged = if (workerRecord != null) {
                if (stored.any { it.id == id }) {
                    stored.map { if (it.id == id) workerRecord else it }
                } else {
                    stored + workerRecord
                }
            } else {
                stored
            }
            writeHistory(context, merged, commit = true)
        }
    }

    fun readDuplicatePrompt(context: Context): DuplicateDownloadPrompt? = synchronized(lock) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(KEY_DUPLICATE_PROMPT_JSON, null)?.let { raw ->
            return@synchronized runCatching { json.decodeFromString<DuplicateDownloadPrompt>(raw) }.getOrNull()
        }
        val legacy = prefs.getString(KEY_DUPLICATE_PROMPT, null) ?: return@synchronized null
        val parts = legacy.split('|')
        if (parts.size != 6) return@synchronized null
        runCatching {
            DuplicateDownloadPrompt(
                recordId = decodeText(parts[0]),
                sourcePath = decodeText(parts[1]),
                existingUri = decodeText(parts[2]),
                existingPath = decodeText(parts[3]),
                mode = MediaMode.valueOf(decodeText(parts[4])),
                fileName = decodeText(parts[5])
            )
        }.getOrNull()
    }

    fun writeDuplicatePrompt(context: Context, prompt: DuplicateDownloadPrompt) {
        synchronized(lock) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_DUPLICATE_PROMPT_JSON, json.encodeToString(prompt))
                .remove(KEY_DUPLICATE_PROMPT)
                .commit()
        }
    }

    fun clearDuplicatePrompt(context: Context) {
        synchronized(lock) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .remove(KEY_DUPLICATE_PROMPT_JSON)
                .remove(KEY_DUPLICATE_PROMPT)
                .commit()
        }
    }

    private fun readLegacyHistory(stored: String): List<DownloadRecord> =
        stored.lineSequence().mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 8) return@mapNotNull null
            runCatching {
                DownloadRecord(
                    id = p[0],
                    url = decodeText(p[1]),
                    title = decodeText(p[2]),
                    status = DownloadStatus.valueOf(p[3]),
                    progress = p[4].toFloatOrNull() ?: 0f,
                    detail = decodeText(p[5]),
                    filePath = p[6].takeIf { it != "-" }?.let(::decodeText),
                    timestamp = p[7].toLongOrNull() ?: System.currentTimeMillis(),
                    mode = p.getOrNull(8)?.let { runCatching { MediaMode.valueOf(it) }.getOrNull() }
                        ?: MediaMode.VIDEO,
                    quality = p.getOrNull(9)?.let(::decodeText) ?: "Best"
                )
            }.getOrNull()
        }.toList()
}
