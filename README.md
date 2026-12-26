# TinyWearBrowser

## Overview
Wear OS browser homepage and menu built on official Compose for Wear OS M3E components,
with two selectable browser kernels behind a unified engine abstraction.

- minSdk 26, targetSdk 34, compileSdk 35
- Wear Compose foundation, material3, navigation, ui-tooling 1.5.0
- Dynamic color on Android 12+, dark fallback below
- Official HorizontalPager, HorizontalPageIndicator, ScalingLazyColumn, SplitRadioButton, Button, Text, Icon

## Browser engines

Business code only talks to the `BrowserEngine` interface
(`engine/BrowserEngine.kt`); it never references `android.webkit.WebView` or
`org.mozilla.geckoview.GeckoView` directly. `EngineFactory(EngineType)` constructs
the requested kernel and falls back to WebView when GeckoView cannot be initialized
or the device ABI is unsupported.

| EngineType | Kernel | Implementation |
|---|---|---|
| `WEBVIEW` | System Chromium WebView | `WebViewEngine` |
| `GECKOVIEW` | Firefox GeckoView Lite | `GeckoViewEngine` |

### GeckoView Lite integration

- Maven repository: `https://maven.mozilla.org/maven2/` (registered in `settings.gradle`).
- Lite artifact: `org.mozilla.geckoview:geckoview-armeabi-v7a:135.0.20250216192613`
  (per-ABI non-Omni AAR, armeabi-v7a only; AAR minSdk 21, compatible with minSdk 26).
  Kotlin 1.9.24 / androidx.core 1.15.0 / lifecycle 2.8.7 transitive deps match
  Kotlin 1.9.22, compileSdk 35, AGP 8.6.1.
- Lite vs Omni on Maven: the default `geckoview` / `geckoview-armeabi-v7a`
  coordinate is the Lite build (produced by Mozilla's `--enable-geckoview-lite`
  flag; no `glean-native` capability). The `geckoview-omni` /
  `geckoview-omni-armeabi-v7a` coordinates are the Omni build that adds Glean;
  there is no separate artifact whose name contains `lite`.
- ABI: `abiFilters 'armeabi-v7a'` only; `arm64-v8a`, `x86`, `x86_64` are excluded.
  `EngineFactory` whitelists `armeabi-v7a` before initializing GeckoView; an
  unsupported device falls back to WebView instead of crashing.
- `buildConfigField GECKOVIEW_LITE=true` records the Lite build variant; swapping
  to another Lite AAR keeps the `BrowserEngine` interface unchanged.

### Settings and fallback

- The selected engine is persisted with Jetpack DataStore Preferences
  (`settings/EngineSettingsRepository.kt`).
- Switching does not hot-swap the current page: the choice applies to the next new
  page or after a restart; the settings screen shows this note in small grey text.
- If GeckoView initialization throws or the ABI does not match, `EngineFactory`
  returns a WebView engine with a `fallbackReason`; the app never crashes.
- WebView-only capabilities (JS injection, `addJavascriptInterface`, request
  interception, extensions) are unsupported on GeckoView; the settings screen lists
  them as degraded features in small grey text.
- GeckoView is embedded through `AndroidView` (no circular clip or scrim over the
  web content; only status/navigation safe-area padding is kept); the settings list
  keeps the official `ScalingLazyColumn` and dynamic coloring.

## Build
```bash
export JAVA_HOME=/home/user/jdk17
export ANDROID_HOME=/home/user/android-sdk
export PATH=/home/user/gradle/gradle-8.7/bin:$PATH
gradle assembleDebug --no-daemon
```

## Remaining phases
1. WebView shell extras: title/favicon, error page, permissions, rotary scroll.
2. Menu destinations: favorites, downloads, history, bookmarks.
3. M3E shape polish, state layer, ripple and edge-button refinement.
