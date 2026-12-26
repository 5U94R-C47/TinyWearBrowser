package com.browser.tinywear.engine

import android.view.View

/** 一条待下载资源的描述信息，由内核下载回调透传到 UI 层。 */
data class DownloadRequest(
    val url: String,
    val userAgent: String,
    val contentDisposition: String,
    val mimeType: String,
    val contentLength: Long
)

/**
 * 统一浏览器内核抽象。WebView 与 Chromium 嵌入内核封装各自实现该接口，业务层（UI/页面）
 * 只依赖此接口，禁止直接持有平台内核实现。
 */
interface BrowserEngine {

    /** 实际运行的内核类型；发生回退时为 [EngineType.WEBVIEW]。 */
    val type: EngineType

    /** 非空表示请求的内核不可用、已自动回退到 WebView，并附带原因说明。 */
    val fallbackReason: String?

    /** 嵌入 Compose 的平台视图。 */
    val view: View

    /** 内核版本号（系统 WebView 取系统 WebView 包版本；独立内核取打包版本）。 */
    val versionName: String

    /** 内核原生 ABI；本工程目标为 armeabi-v7a。 */
    val abi: String

    fun loadUrl(url: String)
    fun goBack()
    fun goForward()
    fun reload()
    fun canGoBack(): Boolean
    fun canGoForward(): Boolean
    fun destroy()

    /** 内核是否提供页面缩放能力；不支持时 UI 隐藏或禁用缩放按钮并给出降级提示。 */
    val supportsZoom: Boolean

    /** 放大网页；返回本次是否成功应用缩放。 */
    fun zoomIn(): Boolean

    /** 缩小网页；返回本次是否成功应用缩放。 */
    fun zoomOut(): Boolean

    // ---- WebView 专属能力；独立内核不支持，统一在此暴露以便 UI 做降级标注 ----

    /** 注入 JavaScript 脚本（WebView evaluateJavascript / loadUrl("javascript:")）。 */
    val supportsJsInjection: Boolean

    /** JavaScript 桥接对象（WebView addJavascriptInterface）。 */
    val supportsJsBridge: Boolean

    /** 原生请求拦截（WebView shouldInterceptRequest / WebViewClient 资源拦截）。 */
    val supportsRequestInterception: Boolean

    /** 浏览器扩展支持。 */
    val supportsExtensions: Boolean

    /** 页面 URL 变化回调（可选）。 */
    var onUrlChanged: ((String) -> Unit)?

    /** 页面标题变化回调（可选）。 */
    var onTitleChanged: ((String) -> Unit)?

    /** 加载进度回调（可选）；取值 0..100，用于确定性环形进度条。 */
    var onProgressChanged: ((Int) -> Unit)?

    /** 页面加载完成回调（可选）；用于隐藏加载进度条。 */
    var onPageFinished: ((String) -> Unit)?

    /** 下载任务回调（可选）；内核提供下载监听时由 UI 层挂载确认与下载逻辑。 */
    var onDownloadStart: ((DownloadRequest) -> Unit)?
}
