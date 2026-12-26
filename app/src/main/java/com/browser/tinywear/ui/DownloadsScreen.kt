package com.browser.tinywear.ui

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import com.browser.tinywear.data.DownloadRecord
import com.browser.tinywear.engine.DownloadRequest
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 下载列表：官方 ScalingLazyColumn；单击打开已下载文件，长按弹出操作菜单。 */
@Composable
fun DownloadsScreen(
    records: List<DownloadRecord>,
    onRename: (DownloadRecord, String) -> Unit,
    onDelete: (DownloadRecord) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val configuration = LocalConfiguration.current
    val diameter = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp
    val context = LocalContext.current
    val listState = rememberScalingLazyListState()

    var activeRecord by remember { mutableStateOf<DownloadRecord?>(null) }
    var renameTarget by remember { mutableStateOf<DownloadRecord?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "下载列表",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (diameter.value * 0.055f).sp,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
            if (records.isEmpty()) {
                EmptyDownloadBody("暂无下载记录")
            } else {
                ScalingLazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(records) { record ->
                        DownloadRow(
                            record = record,
                            onOpen = { openDownloadedFile(context, record) },
                            onLongClick = { activeRecord = record },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(diameter * 0.04f))
                    }
                }
            }
        }
        ScrollIndicator(
            state = listState,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }

    activeRecord?.let { record ->
        DownloadActionMenu(
            record = record,
            onDismiss = { activeRecord = null },
            onOpen = {
                openDownloadedFile(context, record)
                activeRecord = null
            },
            onRename = {
                renameTarget = record
                activeRecord = null
            },
            onDelete = {
                deleteDownloadedFile(record)
                onDelete(record)
                activeRecord = null
            }
        )
    }

    renameTarget?.let { record ->
        RenameDownloadDialog(
            record = record,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameLocalFile(record, newName)
                onRename(record, newName)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun DownloadRow(
    record: DownloadRecord,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick)
    ) {
        Button(
            onClick = onOpen,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.fileName.ifBlank { record.url },
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTime(record.timestamp)} · ${record.status}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatSize(record.sizeBytes)} · ${hostOf(record.url)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** 长按操作菜单：官方 AlertDialog 承载重命名、删除、选择打开方式。 */
@Composable
private fun DownloadActionMenu(
    record: DownloadRecord,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = record.fileName.ifBlank { record.url },
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MenuActionRow(Icons.AutoMirrored.Filled.OpenInNew, "打开文件", onOpen)
                MenuActionRow(Icons.Filled.Edit, "重命名记录", onRename)
                MenuActionRow(Icons.Filled.Delete, "删除记录与文件", onDelete)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun MenuActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label)
        }
    }
}

@Composable
private fun RenameDownloadDialog(
    record: DownloadRecord,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(record.fileName) }
    AlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "重命名",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        },
        text = {
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onConfirm(name.trim()) }) { Text("确定") }
        },
        dismissButton = {
            Button(onClick = onDismiss) { Text("取消") }
        }
    )
}

/** 由下载请求解析落地文件名。 */
fun fileNameOf(request: DownloadRequest): String =
    URLUtil.guessFileName(request.url, request.contentDisposition, request.mimeType)
        .ifBlank { "download-${System.currentTimeMillis()}" }

fun hostOf(url: String): String =
    runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "大小未知"
    val kb = bytes / 1024.0
    return when {
        kb < 1024 -> "${"%.1f".format(kb)} KB"
        else -> "${"%.2f".format(kb / 1024.0)} MB"
    }
}

private fun formatTime(timestamp: Long): String {
    if (timestamp <= 0) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@Composable
private fun EmptyDownloadBody(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

/** 下载确认对话框：官方 Wear AlertDialog + Button，展示文件名、大小、来源域名与确认/取消。 */
@Composable
fun DownloadConfirmDialog(
    request: DownloadRequest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val fileName = fileNameOf(request)
    AlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "下载文件",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = fileName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatSize(request.contentLength)} · ${hostOf(request.url)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("下载")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

/** 公共 Download 目录下的本地文件（Android 10+ 作用域存储内应用下载集合）。 */
private fun downloadFile(record: DownloadRecord): File =
    File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        record.fileName
    )

private fun openDownloadedFile(context: Context, record: DownloadRecord) {
    val file = downloadFile(record)
    if (!file.exists()) return
    val uri: Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val mime = record.mimeType.ifBlank { "application/octet-stream" }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "打开文件"))
    }
}

private fun deleteDownloadedFile(record: DownloadRecord) {
    runCatching { downloadFile(record).delete() }
}

private fun renameLocalFile(record: DownloadRecord, newName: String) {
    runCatching {
        val oldFile = downloadFile(record)
        if (oldFile.exists()) {
            oldFile.renameTo(File(oldFile.parentFile, newName))
        }
    }
}

/** 通过系统 DownloadManager 把请求加入下载队列，落地手机公共 Download 根目录。 */
fun enqueueDownload(context: Context, request: DownloadRequest): DownloadRecord {
    val fileName = fileNameOf(request)
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val downloadRequest = DownloadManager.Request(Uri.parse(request.url))
        .setMimeType(request.mimeType.ifBlank { "application/octet-stream" })
        .addRequestHeader("User-Agent", request.userAgent)
        .setTitle(fileName)
        .setDescription(hostOf(request.url))
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
    manager.enqueue(downloadRequest)
    return DownloadRecord(
        fileName = fileName,
        url = request.url,
        timestamp = System.currentTimeMillis(),
        status = "已加入下载队列",
        sizeBytes = request.contentLength,
        mimeType = request.mimeType
    )
}
