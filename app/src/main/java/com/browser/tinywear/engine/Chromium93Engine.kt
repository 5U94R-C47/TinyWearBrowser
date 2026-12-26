package com.browser.tinywear.engine

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import org.chromium.android_webview.AwBrowserContext
import org.chromium.android_webview.AwBrowserProcess
import org.chromium.android_webview.AwContents
import org.chromium.android_webview.AwSettings
import org.chromium.android_webview.shell.AwShellResourceProvider
import org.chromium.android_webview.test.AwTestContainerView
import org.chromium.android_webview.test.NullContentsClient
import org.chromium.base.CommandLine
import org.chromium.base.ContextUtils

/**
 * ridi/chromium-aw 93.0.4577.82-1 独立可嵌入 Chromium WebView（armeabi-v7a）。
 *
 * 进程内直接加载 libstandalonelibwebviewchromium.so，通过 AwBrowserProcess + AwContents
 * 渲染，不替换系统 WebView Provider，普通非特权应用可用。初始化与创建流程对照
 * chromium-aw demo（com.ridi.awdemo.WebView）。
 *
 * 初始化失败、原生库加载失败或设备 ABI 不支持时，由 [EngineFactory] 捕获并回退
 * [WebViewEngine]，本类不伪造版本或 UA。
 */
class Chromium93Engine(context: Context) : BrowserEngine {

    override val type: EngineType = EngineType.CHROMIUM93
    override val fallbackReason: String? = null

    private val container: AwTestContainerView
    private val awBrowserContext: AwBrowserContext
    private val awContents: AwContents
    private var currentUrl: String? = null

    override val view: View get() = container

    override val versionName: String = VERSION
    override val abi: String = TARGET_ABI

    override val supportsJsInjection: Boolean = true
    override val supportsJsBridge: Boolean = true
    override val supportsRequestInterception: Boolean = false
    override val supportsExtensions: Boolean = false

    override val supportsZoom: Boolean = true

    override var onUrlChanged: ((String) -> Unit)? = null
    override var onTitleChanged: ((String) -> Unit)? = null

    override var onProgressChanged: ((Int) -> Unit)? = null

    override var onPageFinished: ((String) -> Unit)? = null

    override var onDownloadStart: ((DownloadRequest) -> Unit)? = null

    init {
        ensureInitialized(context.applicationContext)

        AwTestContainerView.installDrawFnFunctionTable(false)
        container = AwTestContainerView(context, true)

        val sharedPreferences =
            context.getSharedPreferences("chromium93", Context.MODE_PRIVATE)
        val nativePointer = AwBrowserContext.getDefault().nativePointer
        awBrowserContext = AwBrowserContext(sharedPreferences, nativePointer, true)

        val settings = AwSettings(context, true, false, false, false, false).apply {
            javaScriptEnabled = true
            domStorageEnabled = true
        }

        awContents = AwContents(
            awBrowserContext,
            container,
            container.context,
            container.internalAccessDelegate,
            container.nativeDrawFunctorFactory,
            object : NullContentsClient() {
                override fun onPageFinished(url: String?) {
                    url?.let {
                        onUrlChanged?.invoke(it)
                        onPageFinished?.invoke(it)
                    }
                }

                override fun onProgressChanged(newProgress: Int) {
                    onProgressChanged?.invoke(newProgress)
                }

                override fun onDownloadStart(
                    url: String?,
                    userAgent: String?,
                    contentDisposition: String?,
                    mimeType: String?,
                    contentLength: Long
                ) {
                    onDownloadStart?.invoke(
                        DownloadRequest(
                            url = url.orEmpty(),
                            userAgent = userAgent.orEmpty(),
                            contentDisposition = contentDisposition.orEmpty(),
                            mimeType = mimeType.orEmpty(),
                            contentLength = contentLength
                        )
                    )
                }
            },
            settings
        )
        container.initialize(awContents)
        container.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
    }

    override fun loadUrl(url: String) {
        currentUrl = url
        awContents.loadUrl(url)
        onUrlChanged?.invoke(url)
    }

    override fun goBack() = awContents.goBack()

    override fun goForward() = awContents.goForward()

    override fun reload() = awContents.reload()

    override fun canGoBack(): Boolean = awContents.canGoBack()

    override fun canGoForward(): Boolean = awContents.canGoForward()

    override fun zoomIn(): Boolean = awContents.zoomIn()

    override fun zoomOut(): Boolean = awContents.zoomOut()

    override fun destroy() {
        runCatching { awContents.destroy() }
    }

    companion object {
        const val VERSION = "93.0.4577.82"
        const val TARGET_ABI = "armeabi-v7a"

        @Volatile
        private var initialized = false

        /** 进程内只初始化一次；必须在任何系统 WebView 访问之前完成。 */
        fun ensureInitialized(app: Context) {
            if (initialized) return
            synchronized(this) {
                if (initialized) return
                AwShellResourceProvider.registerResources(app)
                CommandLine.init(arrayOf(""))
                ContextUtils.initApplicationContext(app)
                AwBrowserProcess.loadLibrary("AwDemo")
                AwBrowserProcess.start()
                initialized = true
            }
        }
    }
}
