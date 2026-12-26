package com.browser.tinywear

import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.dynamicColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.HorizontalPageIndicator
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.TimeTextDefaults
import androidx.wear.compose.material3.ScrollIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import com.browser.tinywear.data.BrowserRecord
import com.browser.tinywear.data.RecordsState
import com.browser.tinywear.data.rememberRecords
import com.browser.tinywear.engine.EngineFactory
import com.browser.tinywear.engine.EngineType
import com.browser.tinywear.engine.DownloadRequest
import com.browser.tinywear.settings.EngineSettingsState
import com.browser.tinywear.settings.rememberEngineSettings
import com.browser.tinywear.ui.BookmarksScreen
import com.browser.tinywear.ui.BrowserOverlay
import com.browser.tinywear.ui.BrowserMenuPanel
import com.browser.tinywear.ui.DownloadConfirmDialog
import com.browser.tinywear.ui.DownloadsScreen
import com.browser.tinywear.ui.enqueueDownload
import com.browser.tinywear.ui.HistoryScreen
import com.browser.tinywear.ui.MenuAction
import com.browser.tinywear.ui.MenuOverlay
import com.browser.tinywear.ui.SettingsScreen

private val URL_REGEX = Regex("^(https?://)?(www\\.)?[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+(/\\S*)?$")

private data class SearchEngine(
    val name: String,
    val homeUrl: String,
    val searchUrl: String,
    val icon: ImageVector
)

private val SEARCH_ENGINES = listOf(
    SearchEngine("Bing", "https://cn.bing.com", "https://cn.bing.com/search?q=", Icons.Filled.Public),
    SearchEngine("百度", "https://www.baidu.com", "https://www.baidu.com/s?wd=", Icons.Filled.Search),
    SearchEngine("神马", "https://m.sm.cn", "https://m.sm.cn/s?q=", Icons.Filled.Explore)
)

private data class MenuEntry(
    val label: String,
    val icon: ImageVector,
    val overlay: MenuOverlay?
)

private val MENU_ENTRIES = listOf(
    MenuEntry("设置", Icons.Filled.Settings, null),
    MenuEntry("浏览记录", Icons.Filled.History, MenuOverlay.History),
    MenuEntry("书签", Icons.Filled.Bookmark, MenuOverlay.Bookmarks),
    MenuEntry("收藏夹", Icons.Filled.Favorite, MenuOverlay.Favorites),
    MenuEntry("下载", Icons.Filled.Download, MenuOverlay.Downloads)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicColorScheme(context) ?: fallbackDarkScheme()
            } else {
                fallbackDarkScheme()
            }
            MaterialTheme(colorScheme = colors) {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val settings = rememberEngineSettings()
    val records = rememberRecords()
    val pagerState = rememberPagerState(pageCount = { 2 })
    var query by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf<String?>(null) }
    var engineIndex by remember { mutableStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showEnginePicker by remember { mutableStateOf(false) }
    var menuOverlay by remember { mutableStateOf<MenuOverlay?>(null) }
    val engine = SEARCH_ENGINES[engineIndex]

    fun submitSearch(raw: String) {
        val trimmed = raw.trim()
        webUrl = when {
            trimmed.isEmpty() -> engine.homeUrl
            URL_REGEX.matches(trimmed) -> if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
            else -> engine.searchUrl + Uri.encode(trimmed)
        }
    }

    fun openUrl(url: String) {
        webUrl = url
        menuOverlay = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        webUrl?.let { url ->
            // 进入页面时快照当前内核选择；设置页后续改动不会热替换当前页面。
            BrowserScreen(
                url = url,
                requestedType = settings.engine,
                settings = settings,
                records = records,
                onBack = { webUrl = null },
                onHome = { webUrl = null },
                onOpenUrl = { webUrl = it }
            )
        } ?: HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { currentPage ->
            if (currentPage == 0) {
                HomeScreen(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = { submitSearch(query) },
                    engine = engine,
                    onOpenEnginePicker = { showEnginePicker = true },
                    pagerState = pagerState
                )
            } else {
                MenuScreen(
                    records = records,
                    pagerState = pagerState,
                    onOpenSettings = { showSettings = true },
                    onOpenOverlay = { menuOverlay = it }
                )
            }
        }

        if (showSettings) {
            SettingsScreen(settings = settings, onBack = { showSettings = false })
        }

        when (menuOverlay) {
            MenuOverlay.History -> HistoryScreen(
                records = records.history,
                onOpen = ::openUrl,
                onBack = { menuOverlay = null }
            )
            MenuOverlay.Bookmarks -> BookmarksScreen(
                records = records.bookmarks,
                onOpen = ::openUrl,
                onDelete = { url -> records.removeBookmark(url) },
                onBack = { menuOverlay = null }
            )
            MenuOverlay.Favorites -> BookmarksScreen(
                records = records.bookmarks,
                onOpen = ::openUrl,
                onDelete = { url -> records.removeBookmark(url) },
                onBack = { menuOverlay = null }
            )
            MenuOverlay.Downloads -> DownloadsScreen(
                records = records.downloads,
                onRename = { record, name -> records.renameDownload(record, name) },
                onDelete = { record -> records.removeDownload(record.url) },
                onBack = { menuOverlay = null }
            )
            null -> Unit
        }

        if (showEnginePicker) {
            EnginePicker(
                engines = SEARCH_ENGINES,
                currentIndex = engineIndex,
                onSelect = { index ->
                    engineIndex = index
                    showEnginePicker = false
                },
                onDismiss = { showEnginePicker = false }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    engine: SearchEngine,
    onOpenEnginePicker: () -> Unit,
    pagerState: PagerState
) {
    val configuration = LocalConfiguration.current
    val diameter = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TimeText(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 8.dp),
                timeSource = TimeTextDefaults.rememberTimeSource(TimeTextDefaults.timeFormat())
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TitleText(Modifier.width(diameter * 0.82f), diameter)
                    Spacer(Modifier.height(diameter * 0.10f))
                    SearchPill(diameter, query, onQueryChange, onSearch, engine, onOpenEnginePicker)
                }
            }
            Dock(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                diameter = diameter,
                pagerState = pagerState,
                onSearch = onSearch
            )
        }
    }
}

@Composable
private fun MenuScreen(
    records: RecordsState,
    pagerState: PagerState,
    onOpenSettings: () -> Unit,
    onOpenOverlay: (MenuOverlay) -> Unit
) {
    val configuration = LocalConfiguration.current
    val diameter = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "菜单",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (diameter.value * 0.055f).sp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 16.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                val menuState = rememberScalingLazyListState()
                ScalingLazyColumn(
                    state = menuState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(MENU_ENTRIES) { entry ->
                        val count = when (entry.overlay) {
                            MenuOverlay.History -> records.history.size
                            MenuOverlay.Bookmarks, MenuOverlay.Favorites -> records.bookmarks.size
                            MenuOverlay.Downloads -> records.downloads.size
                            null -> 0
                        }
                        Button(
                            onClick = {
                                if (entry.overlay == null) onOpenSettings()
                                else onOpenOverlay(entry.overlay)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = entry.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(if (count > 0) "${entry.label}（$count）" else entry.label)
                            }
                        }
                        Spacer(Modifier.height(diameter * 0.045f))
                    }
                }
                ScrollIndicator(
                    state = menuState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPageIndicator(pagerState = pagerState)
            }
        }
    }
}

@Composable
private fun TitleText(modifier: Modifier, diameter: Dp) {
    var sizeSp by remember { mutableStateOf(diameter.value * 0.062f) }
    Text(
        text = "TinyWearBrowser",
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.ExtraBold,
        fontSize = sizeSp.sp,
        maxLines = 1,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout ->
            if (layout.hasVisualOverflow) {
                sizeSp = (sizeSp - 2f).coerceAtLeast(diameter.value * 0.04f)
            }
        }
    )
}

@Composable
private fun SearchPill(
    diameter: Dp,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    engine: SearchEngine,
    onOpenEnginePicker: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(diameter * 0.82f)
            .height(diameter * 0.125f)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.padding(horizontal = diameter * 0.04f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenEnginePicker,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.size(diameter * 0.07f)
            ) {
                Icon(
                    imageVector = engine.icon,
                    contentDescription = engine.name,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(diameter * 0.055f)
                )
            }
            Spacer(Modifier.width(diameter * 0.03f))
            Box(modifier = Modifier.weight(1f)) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        fontSize = (diameter.value * 0.038f).sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth()
                )
                if (query.isEmpty()) {
                    Text(
                        text = "搜点什么",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        fontSize = (diameter.value * 0.038f).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun Dock(
    modifier: Modifier = Modifier,
    diameter: Dp,
    pagerState: PagerState,
    onSearch: () -> Unit
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onSearch,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFADFDD),
                contentColor = Color(0xFF3A3433)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "搜索",
                tint = Color(0xFF3A3433)
            )
        }
        Spacer(Modifier.height(diameter * 0.025f))
        HorizontalPageIndicator(pagerState = pagerState)
    }
}

@Composable
private fun EnginePicker(
    engines: List<SearchEngine>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val configuration = LocalConfiguration.current
    val diameter = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "选择搜索引擎",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (diameter.value * 0.055f).sp,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
            val pickerState = rememberScalingLazyListState()
            ScalingLazyColumn(
                state = pickerState,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(engines) { index, engine ->
                    val selected = index == currentIndex
                    val container = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val content = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    Button(
                        onClick = { onSelect(index) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = container,
                            contentColor = content
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = engine.icon,
                                    contentDescription = null,
                                    tint = content,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(engine.name)
                        }
                    }
                    Spacer(Modifier.height(diameter * 0.045f))
                }
            }
        }
    }
}

@Composable
private fun BrowserScreen(
    url: String,
    requestedType: EngineType,
    settings: EngineSettingsState,
    records: RecordsState,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val engine = remember(requestedType) { EngineFactory.create(context, requestedType) }

    DisposableEffect(engine) {
        onDispose { engine.destroy() }
    }

    var currentTitle by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf(url) }

    LaunchedEffect(engine) {
        engine.onUrlChanged = { changedUrl ->
            currentUrl = changedUrl
            records.addHistory(
                BrowserRecord(
                    title = currentTitle,
                    url = changedUrl,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        engine.onTitleChanged = { title ->
            currentTitle = title
            if (currentUrl.isNotBlank()) {
                records.addHistory(
                    BrowserRecord(
                        title = title,
                        url = currentUrl,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    LaunchedEffect(engine, url) {
        engine.loadUrl(url)
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var squareViewport by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<BrowserOverlay?>(null) }
    var pendingDownload by remember { mutableStateOf<DownloadRequest?>(null) }
    var progress by remember { mutableStateOf(-1) }
    val listState = rememberScalingLazyListState()

    LaunchedEffect(engine) {
        engine.onDownloadStart = { pendingDownload = it }
        engine.onProgressChanged = { newProgress -> progress = newProgress }
        engine.onPageFinished = { progress = -1 }
    }

    BackHandler {
        when {
            overlay != null -> overlay = null
            menuExpanded -> menuExpanded = false
            engine.canGoBack() -> engine.goBack()
            else -> onBack()
        }
    }

    val actions = listOf(
        MenuAction(Icons.AutoMirrored.Filled.ArrowBack, "后退", engine.canGoBack()) { engine.goBack() },
        MenuAction(Icons.AutoMirrored.Filled.ArrowForward, "前进", engine.canGoForward()) { engine.goForward() },
        MenuAction(Icons.Filled.Refresh, "刷新") { engine.reload() },
        MenuAction(Icons.Filled.Home, "主页") { onHome() },
        MenuAction(Icons.Filled.ZoomIn, "放大", engine.supportsZoom) { engine.zoomIn() },
        MenuAction(Icons.Filled.ZoomOut, "缩小", engine.supportsZoom) { engine.zoomOut() },
        MenuAction(Icons.Filled.Tab, "标签页", enabled = false) { },
        MenuAction(Icons.Filled.Add, "新建标签", enabled = false) { },
        MenuAction(Icons.Filled.History, "历史") { overlay = BrowserOverlay.History },
        MenuAction(Icons.Filled.Bookmark, "书签") { overlay = BrowserOverlay.Bookmarks },
        MenuAction(Icons.Filled.Favorite, "收藏") { overlay = BrowserOverlay.Bookmarks },
        MenuAction(Icons.Filled.Download, "下载") { overlay = BrowserOverlay.Downloads },
        MenuAction(Icons.Filled.Settings, "设置") { overlay = BrowserOverlay.Settings },
        MenuAction(Icons.Filled.CropSquare, "正方形视口") { squareViewport = !squareViewport }
    )

    /** 记录直达：先关闭记录页 overlay，再进入对应 URL 的浏览界面。 */
    val openFromRecord: (String) -> Unit = { target ->
        overlay = null
        onOpenUrl(target)
    }

    val host = hostFromUrl(currentUrl)
    val titleText = currentTitle.ifBlank { host }
    val hostInitial = host.trimStart { !it.isLetterOrDigit() }.take(1).uppercase()

    val squareProgress = remember { Animatable(0f) }
    LaunchedEffect(squareViewport) {
        squareProgress.animateTo(
            if (squareViewport) 1f else 0f,
            spring(dampingRatio = 0.65f, stiffness = 450f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 确定性环形进度条：官方 CircularProgressIndicator(progress = Float)，贴表盘边缘，
        // 顶部 12 点保留缺口；进度 0..99 显示，100% 或 onPageFinished 后隐藏。
        if (progress in 0..99) {
            CircularProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 网页容器：默认全屏铺满，不缩小、不裁切、不加圆角；点击切换后收为圆屏内接正方形
        // （边长 = 直径 / √2，圆心居中）。AndroidView 全程保持挂载，引擎与会话不重建。
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val diameter = minOf(maxWidth, maxHeight)
            val squareSide = diameter / 1.41421356f
            val p = squareProgress.value
            // 默认模式网页铺满整个容器；仅圆屏模式收为内切中央正方形，切换不重建内核与页面。
            val webWidth = maxWidth + (squareSide - maxWidth) * p
            val webHeight = maxHeight + (squareSide - maxHeight) * p
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(webWidth, webHeight)
            ) {
                AndroidView(
                    factory = { engine.view },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 展开遮罩：仅深色半透明压暗，不截图、不模糊、不泛白；中心 #99000000，边缘 #E6000000 径向渐变。
        if (menuExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x99000000), Color(0xE6000000))
                        )
                    )
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount > 40f) menuExpanded = false
                        }
                    }
                    .clickable { menuExpanded = false }
            )

            BrowserMenuPanel(
                title = titleText,
                hostInitial = hostInitial,
                actions = actions,
                listState = listState,
                modifier = Modifier.fillMaxSize()
            )
        }

        val currentRecord = {
            BrowserRecord(
                title = currentTitle.ifBlank { host },
                url = currentUrl,
                timestamp = System.currentTimeMillis()
            )
        }

        // 独立顶部手柄：48dp 宽、26dp 高，深灰半透明底加细描边；单击展开/收起，长按回主页，双击收藏。
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 4.dp)
                .size(width = 48.dp, height = 26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0x4D2A2A2E))
                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(13.dp))
                .combinedClickable(
                    onClick = { menuExpanded = !menuExpanded },
                    onLongClick = { onHome() },
                    onDoubleClick = { records.addBookmark(currentRecord()) }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (menuExpanded) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                contentDescription = if (menuExpanded) "收起菜单" else "打开菜单",
                tint = Color.White
            )
        }

        when (overlay) {
            BrowserOverlay.Settings -> SettingsScreen(
                settings = settings,
                onBack = { overlay = null }
            )
            BrowserOverlay.Downloads -> DownloadsScreen(
                records = records.downloads,
                onRename = { record, name -> records.renameDownload(record, name) },
                onDelete = { record -> records.removeDownload(record.url) },
                onBack = { overlay = null }
            )
            BrowserOverlay.History -> HistoryScreen(
                records = records.history,
                onOpen = openFromRecord,
                onBack = { overlay = null }
            )
            BrowserOverlay.Bookmarks -> BookmarksScreen(
                records = records.bookmarks,
                onOpen = openFromRecord,
                onDelete = { url -> records.removeBookmark(url) },
                onBack = { overlay = null }
            )
            null -> Unit
        }

        pendingDownload?.let { request ->
            DownloadConfirmDialog(
                request = request,
                onConfirm = {
                    val record = enqueueDownload(context, request)
                    records.addDownload(record)
                    pendingDownload = null
                },
                onDismiss = { pendingDownload = null }
            )
        }
    }
}

private fun hostFromUrl(url: String): String =
    runCatching { Uri.parse(url).host ?: url }.getOrDefault(url)

private fun fallbackDarkScheme(): ColorScheme = ColorScheme(
    primary = Color(0xFFD1BBFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFFFADFDD),
    onPrimaryContainer = Color(0xFF3A3433),
    secondaryContainer = Color(0xFFE8DFF0),
    onSecondaryContainer = Color(0xFF2A2432),
    background = Color.Black,
    onBackground = Color.White,
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color(0xFF2E2A2B),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFC9C3C5)
)
