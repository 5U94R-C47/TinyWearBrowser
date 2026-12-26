package com.browser.tinywear.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

/** 基于系统 Chromium WebView 的 [BrowserEngine] 实现。 */
class WebViewEngine(
    context: Context,
    override val fallbackReason: String? = null
) : BrowserEngine {

    override val type: EngineType = EngineType.WEBVIEW

    @SuppressLint("SetJavaScriptEnabled")
    private val webView = WebView(context.applicationContext)

    override val view: View = webView

    override val versionName: String =
        runCatching { WebView.getCurrentWebViewPackage()?.versionName }.getOrNull() ?: "系统 WebView"

    override val abi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "armeabi-v7a"

    override val supportsJsInjection: Boolean = true
    override val supportsJsBridge: Boolean = true
    override val supportsRequestInterception: Boolean = true
    override val supportsExtensions: Boolean = true

    override val supportsZoom: Boolean = true

    override var onUrlChanged: ((String) -> Unit)? = null

    override var onTitleChanged: ((String) -> Unit)? = null

    override var onProgressChanged: ((Int) -> Unit)? = null

    override var onPageFinished: ((String) -> Unit)? = null

    override var onDownloadStart: ((DownloadRequest) -> Unit)? = null

    init {
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                url?.let { onUrlChanged?.invoke(it) }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                url?.let { onPageFinished?.invoke(it) }
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView?, title: String?) {
                title?.takeIf { it.isNotBlank() }?.let { onTitleChanged?.invoke(it) }
            }

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged?.invoke(newProgress)
            }
        }
        webView.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            onDownloadStart?.invoke(
                DownloadRequest(
                    url = url,
                    userAgent = userAgent.orEmpty(),
                    contentDisposition = contentDisposition.orEmpty(),
                    mimeType = mimeType.orEmpty(),
                    contentLength = contentLength
                )
            )
        })
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
        }
    }

    override fun loadUrl(url: String) {
        webView.loadUrl(url)
    }

    override fun goBack() {
        webView.goBack()
    }

    override fun goForward() {
        webView.goForward()
    }

    override fun reload() {
        webView.reload()
    }

    override fun canGoBack(): Boolean = webView.canGoBack()

    override fun canGoForward(): Boolean = webView.canGoForward()

    override fun zoomIn(): Boolean = webView.zoomIn()

    override fun zoomOut(): Boolean = webView.zoomOut()

    override fun destroy() {
        webView.destroy()
    }
}
