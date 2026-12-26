package com.browser.tinywear.data

/** 一条浏览记录或书签：页面标题、URL 与记录时间（毫秒时间戳）。 */
data class BrowserRecord(
    val title: String,
    val url: String,
    val timestamp: Long
)

/** 一条下载记录：文件名、来源 URL、时间、状态、大小与 MIME 类型。 */
data class DownloadRecord(
    val fileName: String,
    val url: String,
    val timestamp: Long,
    val status: String,
    val sizeBytes: Long,
    val mimeType: String
)
