package com.browser.tinywear.engine

/**
 * 浏览器内核类型。业务层只通过 [BrowserEngine] 与 [EngineFactory] 访问内核，
 * 不直接持有平台 WebView 或第三方内核实现。
 */
enum class EngineType {
    /** 系统自带 Chromium WebView（android.webkit.WebView）。 */
    WEBVIEW,

    /** Chromium 100（100.0.4896.x）armeabi-v7a 独立内核；未打包或不可用时回退系统 WebView。 */
    CHROMIUM100,

    /** ridi/chromium-aw 93.0.4577.82-1 独立可嵌入 Chromium，进程内加载，不替换系统 Provider。 */
    CHROMIUM93;

    val displayName: String
        get() = when (this) {
            WEBVIEW -> "系统 WebView（Chromium）"
            CHROMIUM100 -> "Chromium 100 独立内核"
            CHROMIUM93 -> "Chromium 93 独立内核"
        }

    val description: String
        get() = when (this) {
            WEBVIEW -> "系统内置 Chromium 内核，功能完整"
            CHROMIUM100 -> "Chromium 100.0.4896.x，armeabi-v7a 独立 so 容器加载"
            CHROMIUM93 -> "Chromium 93.0.4577.82，armeabi-v7a 进程内独立加载"
        }
}
