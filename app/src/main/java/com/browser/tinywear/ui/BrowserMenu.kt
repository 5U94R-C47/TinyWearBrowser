package com.browser.tinywear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text

/** 浏览菜单可打开的二级页面：设置为真实页面，其余为历史 / 书签 / 下载入口。 */
enum class BrowserOverlay { Settings, Downloads, History, Bookmarks }

/** 主页（菜单页）可打开的二级页面，复用同一 RecordsState 数据源。 */
enum class MenuOverlay { History, Bookmarks, Favorites, Downloads }

/** 网格功能按钮定义。[enabled] 为 false 时按钮灰化禁用。 */
data class MenuAction(
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/** 浏览态悬浮菜单面板：标题胶囊 + 官方 ScalingLazyColumn 三列功能网格 + ScrollIndicator。 */
@Composable
fun BrowserMenuPanel(
    title: String,
    hostInitial: String,
    actions: List<MenuAction>,
    listState: ScalingLazyListState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrowserTitleCapsule(title = title, hostInitial = hostInitial)
        Box(modifier = Modifier.fillMaxSize()) {
            ScalingLazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 10.dp,
                    vertical = 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.chunked(3).forEach { rowActions ->
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowActions.forEach { action ->
                                ActionButton(action)
                            }
                            if (rowActions.size < 3) {
                                repeat(3 - rowActions.size) { Spacer(Modifier.size(64.dp)) }
                            }
                        }
                    }
                }
            }
            ScrollIndicator(
                state = listState,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

/** 独立标题胶囊：左侧 favicon（默认地球 / 域名首字母），右侧真实页面标题单行省略。 */
@Composable
fun BrowserTitleCapsule(title: String, hostInitial: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xFF2A2A2E))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (hostInitial.isBlank()) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = Color(0xFFF2E8E8),
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = hostInitial,
                    color = Color(0xFFF2E8E8),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionButton(action: MenuAction) {
    val container = if (action.enabled) Color(0xFFFCE4E4) else Color(0x66A0A0A5)
    val content = if (action.enabled) Color(0xFF2A2020) else Color(0x99FFFFFF)
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(container)
            .clickable(enabled = action.enabled, onClick = action.onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = action.label,
            tint = content,
            modifier = Modifier.size(25.dp)
        )
    }
}

/** 占位页面：保留入口，附灰色说明。 */
@Composable
fun PlaceholderScreen(title: String, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
            Spacer(Modifier.size(10.dp))
            Text(
                text = "功能暂未开放，入口已保留",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Spacer(Modifier.size(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("返回", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
