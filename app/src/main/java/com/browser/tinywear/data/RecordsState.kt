package com.browser.tinywear.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/** 历史 / 书签 / 下载内存状态；变更同时写回 DataStore，供页面与列表共享同一数据源。 */
class RecordsState(
    val history: List<BrowserRecord>,
    val bookmarks: List<BrowserRecord>,
    val downloads: List<DownloadRecord>,
    val addHistory: (BrowserRecord) -> Unit,
    val addBookmark: (BrowserRecord) -> Unit,
    val removeBookmark: (String) -> Unit,
    val addDownload: (DownloadRecord) -> Unit,
    val removeDownload: (String) -> Unit,
    val renameDownload: (DownloadRecord, String) -> Unit
)

@Composable
fun rememberRecords(): RecordsState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val history = remember { mutableStateListOf<BrowserRecord>() }
    val bookmarks = remember { mutableStateListOf<BrowserRecord>() }
    val downloads = remember { mutableStateListOf<DownloadRecord>() }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        history.addAll(RecordsRepository.loadHistory(context))
        bookmarks.addAll(RecordsRepository.loadBookmarks(context))
        downloads.addAll(RecordsRepository.loadDownloads(context))
    }

    return remember(history, bookmarks, downloads, scope) {
        RecordsState(
            history = history,
            bookmarks = bookmarks,
            downloads = downloads,
            addHistory = { record ->
                history.removeAll { it.url == record.url }
                history.add(0, record)
                scope.launch { RecordsRepository.addHistory(context, record) }
            },
            addBookmark = { record ->
                if (bookmarks.none { it.url == record.url }) {
                    bookmarks.add(0, record)
                }
                scope.launch { RecordsRepository.addBookmark(context, record) }
            },
            removeBookmark = { url ->
                bookmarks.removeAll { it.url == url }
                scope.launch { RecordsRepository.removeBookmark(context, url) }
            },
            addDownload = { record ->
                downloads.removeAll { it.url == record.url && it.fileName == record.fileName }
                downloads.add(0, record)
                scope.launch { RecordsRepository.addDownload(context, record) }
            },
            removeDownload = { url ->
                downloads.removeAll { it.url == url }
                scope.launch { RecordsRepository.removeDownload(context, url) }
            },
            renameDownload = { record, newName ->
                val index = downloads.indexOfFirst { it.url == record.url && it.fileName == record.fileName }
                if (index >= 0) {
                    downloads[index] = record.copy(fileName = newName)
                }
                scope.launch { RecordsRepository.renameDownload(context, record, newName) }
            }
        )
    }
}
