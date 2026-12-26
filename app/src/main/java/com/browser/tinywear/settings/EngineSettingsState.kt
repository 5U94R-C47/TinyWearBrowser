package com.browser.tinywear.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.browser.tinywear.engine.EngineType
import kotlinx.coroutines.launch

/** 设置页状态持有者：当前内核选择 + 选择回调。 */
class EngineSettingsState(
    val engine: EngineType,
    val onSelect: (EngineType) -> Unit
)

@Composable
fun rememberEngineSettings(): EngineSettingsState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine by EngineSettingsRepository.engineTypeFlow(context)
        .collectAsState(initial = EngineType.WEBVIEW)

    return remember(engine) {
        EngineSettingsState(engine) { selected ->
            scope.launch {
                EngineSettingsRepository.setEngine(context, selected)
            }
        }
    }
}
