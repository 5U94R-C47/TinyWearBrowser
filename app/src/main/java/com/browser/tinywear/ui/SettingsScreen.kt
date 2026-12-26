package com.browser.tinywear.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButtonDefaults
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SplitRadioButton
import androidx.wear.compose.material3.Text
import com.browser.tinywear.engine.Chromium100Engine
import com.browser.tinywear.engine.Chromium93Engine
import com.browser.tinywear.engine.EngineType
import com.browser.tinywear.settings.EngineSettingsState

/**
 * 内核选择设置页。使用官方 Wear Compose [ScalingLazyColumn] 与 M3E [SplitRadioButton]，
 * 保留动态取色；列表项与主页面风格一致。
 */
@Composable
fun SettingsScreen(
    settings: EngineSettingsState,
    onBack: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val diameter = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp
    val context = LocalContext.current
    val kernelBundled = Chromium100Engine.kernelBundled(context)
    val selectedVersion = when (settings.engine) {
        EngineType.WEBVIEW -> "系统 WebView 包版本（运行时读取）"
        EngineType.CHROMIUM100 -> Chromium100Engine.KERNEL_VERSION
        EngineType.CHROMIUM93 -> Chromium93Engine.VERSION
    }
    val appTargetAbi = Chromium100Engine.TARGET_ABI
    val systemWebViewAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "未知"
    val selectedStatus = when (settings.engine) {
        EngineType.WEBVIEW -> "运行状态：使用系统 WebView"
        EngineType.CHROMIUM100 -> if (kernelBundled) {
            "运行状态：待启动校验内核 so 加载结果"
        } else {
            "运行状态：内核 so 未打包，启动时回退系统 WebView"
        }
        EngineType.CHROMIUM93 -> "运行状态：进程内加载 93 独立内核，失败时回退系统 WebView"
    }

    BackHandler(onBack = onBack)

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
                text = "设置",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (diameter.value * 0.055f).sp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 16.dp)
            )

            Box(modifier = Modifier.weight(1f)) {
                val radioColors = RadioButtonDefaults.splitRadioButtonColors(
                    unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedSecondaryContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val settingsState = rememberScalingLazyListState()
                ScalingLazyColumn(
                    state = settingsState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SplitRadioButton(
                            selected = settings.engine == EngineType.WEBVIEW,
                            onSelectionClick = { settings.onSelect(EngineType.WEBVIEW) },
                            selectionContentDescription = "系统 WebView",
                            onContainerClick = { settings.onSelect(EngineType.WEBVIEW) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = radioColors,
                            label = { Text("系统 WebView") },
                            secondaryLabel = { Text("Chromium 内核，功能完整") }
                        )
                    }
                    item { Spacer(Modifier.height(diameter * 0.04f)) }
                    item {
                        SplitRadioButton(
                            selected = settings.engine == EngineType.CHROMIUM93,
                            onSelectionClick = { settings.onSelect(EngineType.CHROMIUM93) },
                            selectionContentDescription = "Chromium 93 独立内核",
                            onContainerClick = { settings.onSelect(EngineType.CHROMIUM93) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = radioColors,
                            label = { Text("Chromium 93 独立内核") },
                            secondaryLabel = { Text("93.0.4577.82 · armeabi-v7a · 进程内加载") }
                        )
                    }
                    item { Spacer(Modifier.height(diameter * 0.05f)) }
                    item {
                        NoteText(
                            "切换不会影响当前已打开页面，将在下次新建页面或重启应用后生效。",
                            diameter
                        )
                    }
                    item { Spacer(Modifier.height(diameter * 0.03f)) }
                    item {
                        NoteText(
                            "内核：${settings.engine.displayName}\n版本：$selectedVersion\n应用目标 ABI：$appTargetAbi\n系统 WebView ABI：$systemWebViewAbi\n$selectedStatus",
                            diameter
                        )
                    }
                    item {
                        NoteText(
                            "Chromium 93 为进程内独立加载，不替换系统 WebView Provider；初始化或原生库加载失败时自动回退系统 WebView，失败原因仅作状态提示，网页仍正常加载。切换后需重新进入页面或重启应用生效。",
                            diameter
                        )
                    }
                }
                ScrollIndicator(
                    state = settingsState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "返回菜单",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun NoteText(text: String, diameter: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = (diameter.value * 0.032f).sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    )
}
