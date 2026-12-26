# Chromium 93 独立内核集成说明（2026-12-23）

## 改动
- 新增 `engine/Chromium93Engine.kt`：按 ridi/chromium-aw demo 流程，进程内
  `AwBrowserProcess.loadLibrary("AwDemo")` + `AwBrowserProcess.start()`，
  用 `AwContents` 渲染，不替换系统 WebView Provider。
- `EngineType` 新增 `CHROMIUM93`；`EngineFactory` 路由到 `Chromium93Engine`，
  初始化失败/ABI 不支持时回退系统 WebView 并携带真实原因。
- 设置页新增「Chromium 93 独立内核」单选项；系统 WebView 保留。
- `app/build.gradle` 引入 `libs/chromium-aw-release.aar`，并加
  `aaptOptions { noCompress "bin","dat","pak" }`。

## 依赖
- AAR：`chromium-aw-release.aar`（93.0.4577.82-1，181MB，含 4 ABI），
  从 https://github.com/ridi/chromium-aw/releases/download/93.0.4577.82-1/chromium-aw-release.aar
  下载后放到 `app/libs/`。打包时 `abiFilters 'armeabi-v7a'` 只保留 v7a 原生库。

## 已验证
- `assembleDebug` 编译通过（JDK17 / Gradle 8.7）。
- APK 93.57MB，`native-code: armeabi-v7a`，无 arm64/x86；
  `lib/armeabi-v7a/libstandalonelibwebviewchromium.so`（66.7MB）与 pak/dat/bin 资源已打包。
- minSdk 26 / targetSdk 34，包名 com.browser.tinywear。

## 未验证
- 未在 Android 9 真机运行；93 内核初始化、页面渲染与回退路径需真机实测。
- 若 `AwBrowserProcess.start()` 在同进程已用过系统 WebView 后失败，会自动回退系统 WebView。
