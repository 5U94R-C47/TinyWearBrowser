package com.browser.tinywear.engine

import android.content.Context

/**
 * 内核工厂：根据 [EngineType] 创建 [BrowserEngine]。
 *
 * - 请求 Chromium 100 独立内核时，先校验设备 ABI 与 assets/kernel 内核 so；
 *   ABI 不匹配、内核未打包或初始化抛出任何异常时，自动回退系统 WebView，
 *   并在 [BrowserEngine.fallbackReason] 中携带真实失败原因。
 * - 业务层只调用 [create]，不直接 new 具体内核实现；禁止通过修改 UA 冒充
 *   Chromium 100。
 */
object EngineFactory {

    fun create(context: Context, requested: EngineType): BrowserEngine {
        return when (requested) {
            EngineType.WEBVIEW -> WebViewEngine(context)

            EngineType.CHROMIUM100 -> createChromium100(context)

            EngineType.CHROMIUM93 -> createChromium93(context)
        }
    }

    private fun createChromium100(context: Context): BrowserEngine {
        if (!Chromium100Engine.isDeviceAbiSupported()) {
            return WebViewEngine(
                context,
                fallbackReason = "设备运行 ABI 不含 armeabi-v7a，Chromium 100 独立内核不可用，已回退系统 WebView（网页正常加载）"
            )
        }

        if (!Chromium100Engine.kernelBundled(context)) {
            return WebViewEngine(
                context,
                fallbackReason = "未打包 Chromium 100.0.4896.x armeabi-v7a 内核 so；普通非特权应用无法替换系统 WebView Provider，已回退系统 WebView（网页正常加载）"
            )
        }

        return try {
            Chromium100Engine(context)
        } catch (t: Throwable) {
            WebViewEngine(
                context,
                fallbackReason = "Chromium 100 内核初始化失败（${t.javaClass.simpleName}），已回退系统 WebView（网页正常加载）"
            )
        }
    }

    private fun createChromium93(context: Context): BrowserEngine {
        if (!Chromium100Engine.isDeviceAbiSupported()) {
            return WebViewEngine(
                context,
                fallbackReason = "设备运行 ABI 不含 armeabi-v7a，Chromium 93 独立内核不可用，已回退系统 WebView（网页正常加载）"
            )
        }
        return try {
            Chromium93Engine(context)
        } catch (t: Throwable) {
            WebViewEngine(
                context,
                fallbackReason = "Chromium 93 内核初始化失败（${t.javaClass.simpleName}：${t.message ?: "无详情"}），已回退系统 WebView（网页正常加载）"
            )
        }
    }
}
