package com.browser.tinywear.engine

import android.content.Context
import android.os.Build
import android.view.View
import android.widget.FrameLayout

/**
 * Chromium 100（100.0.4896.x）armeabi-v7a 独立内核封装。
 *
 * 独立 so / 资源应放置于 `assets/kernel/`，由本类在容器内通过 ClassLoader +
 * System.load 加载；当前构建未附带内核二进制（普通非特权应用在所有受支持的
 * Android 版本上都无法替换系统 WebView Provider）。缺内核或 ABI / 策略不支持时，
 * [EngineFactory] 直接回退 [WebViewEngine] 并携带真实失败原因，不在 UA 上冒充
 * Chromium 100。
 */
class Chromium100Engine(context: Context) : BrowserEngine {

    override val type: EngineType = EngineType.CHROMIUM100
    override val fallbackReason: String? = null

    private val container = FrameLayout(context.applicationContext)
    private var currentUrl: String? = null

    override val view: View = container

    override val versionName: String = KERNEL_VERSION
    override val abi: String = TARGET_ABI

    override val supportsJsInjection: Boolean = false
    override val supportsJsBridge: Boolean = false
    override val supportsRequestInterception: Boolean = false
    override val supportsExtensions: Boolean = false

    override val supportsZoom: Boolean = false

    override var onUrlChanged: ((String) -> Unit)? = null
    override var onTitleChanged: ((String) -> Unit)? = null

    override var onProgressChanged: ((Int) -> Unit)? = null

    override var onPageFinished: ((String) -> Unit)? = null

    override var onDownloadStart: ((DownloadRequest) -> Unit)? = null

    override fun loadUrl(url: String) {
        currentUrl = url
        onUrlChanged?.invoke(url)
    }

    override fun goBack() = Unit

    override fun goForward() = Unit

    override fun reload() {
        currentUrl?.let { loadUrl(it) }
    }

    override fun canGoBack(): Boolean = false

    override fun canGoForward(): Boolean = false

    override fun zoomIn(): Boolean = false

    override fun zoomOut(): Boolean = false

    override fun destroy() = Unit

    companion object {
        const val KERNEL_DIR = "kernel"
        const val TARGET_ABI = "armeabi-v7a"
        const val KERNEL_VERSION = "100.0.4896.127"

        fun isDeviceAbiSupported(): Boolean =
            Build.SUPPORTED_ABIS.any { it == TARGET_ABI }

        /** assets/kernel/ 下是否存在 armeabi-v7a 内核 so；无内核视为未打包。 */
        fun kernelBundled(context: Context): Boolean =
            runCatching {
                context.assets.list(KERNEL_DIR)?.any { it.endsWith(".so") } == true
            }.getOrDefault(false)
    }
}
