package com.browser.tinywear.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.recordsDataStore by preferencesDataStore(name = "browser_records")

/**
 * 浏览历史、书签与下载记录持久化（DataStore Preferences）。
 *
 * - 历史按 URL 去重，最新在前，最多保留 [HISTORY_LIMIT] 条；
 * - 书签按 URL 去重，重复访问不重复添加，可按 URL 删除；
 * - 下载记录按 URL + 文件名去重，可按 URL 删除；
 * - 三类记录使用同一套数据模型，供悬浮菜单、双击收藏与列表页共享。
 */
object RecordsRepository {

    private val KEY_HISTORY = stringPreferencesKey("history")
    private val KEY_BOOKMARKS = stringPreferencesKey("bookmarks")
    private val KEY_DOWNLOADS = stringPreferencesKey("downloads")

    private const val HISTORY_LIMIT = 200

    suspend fun loadHistory(context: Context): List<BrowserRecord> =
        readRecords(context, KEY_HISTORY)

    suspend fun loadBookmarks(context: Context): List<BrowserRecord> =
        readRecords(context, KEY_BOOKMARKS)

    suspend fun loadDownloads(context: Context): List<DownloadRecord> =
        readDownloads(context, KEY_DOWNLOADS)

    suspend fun addHistory(context: Context, record: BrowserRecord): List<BrowserRecord> {
        val existing = readRecords(context, KEY_HISTORY).filterNot { it.url == record.url }
        val updated = (listOf(record) + existing).take(HISTORY_LIMIT)
        writeRecords(context, KEY_HISTORY, updated)
        return updated
    }

    suspend fun addBookmark(context: Context, record: BrowserRecord): List<BrowserRecord> {
        val existing = readRecords(context, KEY_BOOKMARKS)
        if (existing.any { it.url == record.url }) return existing
        val updated = listOf(record) + existing
        writeRecords(context, KEY_BOOKMARKS, updated)
        return updated
    }

    suspend fun removeBookmark(context: Context, url: String): List<BrowserRecord> {
        val updated = readRecords(context, KEY_BOOKMARKS).filterNot { it.url == url }
        writeRecords(context, KEY_BOOKMARKS, updated)
        return updated
    }

    suspend fun addDownload(context: Context, record: DownloadRecord): List<DownloadRecord> {
        val existing = readDownloads(context, KEY_DOWNLOADS)
        val updated = listOf(record) + existing.filterNot {
            it.url == record.url && it.fileName == record.fileName
        }
        writeDownloads(context, KEY_DOWNLOADS, updated)
        return updated
    }

    suspend fun removeDownload(context: Context, url: String): List<DownloadRecord> {
        val updated = readDownloads(context, KEY_DOWNLOADS).filterNot { it.url == url }
        writeDownloads(context, KEY_DOWNLOADS, updated)
        return updated
    }

    suspend fun renameDownload(
        context: Context,
        record: DownloadRecord,
        newName: String
    ): List<DownloadRecord> {
        val updated = readDownloads(context, KEY_DOWNLOADS).map {
            if (it.url == record.url && it.fileName == record.fileName) {
                it.copy(fileName = newName)
            } else {
                it
            }
        }
        writeDownloads(context, KEY_DOWNLOADS, updated)
        return updated
    }

    // ---- 浏览记录 / 书签 ----

    private suspend fun readRecords(context: Context, key: Preferences.Key<String>): List<BrowserRecord> {
        val prefs = context.recordsDataStore.data.first()
        val raw = prefs[key]
        return decodeRecords(raw)
    }

    private suspend fun writeRecords(context: Context, key: Preferences.Key<String>, records: List<BrowserRecord>) {
        context.recordsDataStore.edit { prefs ->
            prefs[key] = encodeRecords(records)
        }
    }

    private fun encodeRecords(records: List<BrowserRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("title", record.title)
                    put("url", record.url)
                    put("timestamp", record.timestamp)
                }
            )
        }
        return array.toString()
    }

    private fun decodeRecords(raw: String?): List<BrowserRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        BrowserRecord(
                            title = obj.optString("title"),
                            url = obj.optString("url"),
                            timestamp = obj.optLong("timestamp")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // ---- 下载记录 ----

    private suspend fun readDownloads(context: Context, key: Preferences.Key<String>): List<DownloadRecord> {
        val prefs = context.recordsDataStore.data.first()
        val raw = prefs[key]
        return decodeDownloads(raw)
    }

    private suspend fun writeDownloads(context: Context, key: Preferences.Key<String>, records: List<DownloadRecord>) {
        context.recordsDataStore.edit { prefs ->
            prefs[key] = encodeDownloads(records)
        }
    }

    private fun encodeDownloads(records: List<DownloadRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("fileName", record.fileName)
                    put("url", record.url)
                    put("timestamp", record.timestamp)
                    put("status", record.status)
                    put("sizeBytes", record.sizeBytes)
                    put("mimeType", record.mimeType)
                }
            )
        }
        return array.toString()
    }

    private fun decodeDownloads(raw: String?): List<DownloadRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        DownloadRecord(
                            fileName = obj.optString("fileName"),
                            url = obj.optString("url"),
                            timestamp = obj.optLong("timestamp"),
                            status = obj.optString("status"),
                            sizeBytes = obj.optLong("sizeBytes"),
                            mimeType = obj.optString("mimeType")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
