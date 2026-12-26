Chromium 100 standalone kernel (armeabi-v7a) — expected layout
============================================================

Target kernel:     Chromium 100.0.4896.x WebView, armeabi-v7a only.
Application ABI:   armeabi-v7a (packaged native target; see ndk abiFilters).
System WebView ABI: reported separately at runtime from the device supported
                    ABIs. On an arm64 device the system WebView may run
                    arm64-v8a; that does NOT mean the app's armeabi-v7a
                    standalone kernel target is incompatible.

Place extracted native libraries and resources under this directory, e.g.:

  kernel/lib/armeabi-v7a/libwebview.so
  kernel/lib/armeabi-v7a/libchrome.so
  kernel/resources/...

Verification before packaging:
  unzip -l <kernel.apk-or-zip> | grep lib/  -> must contain only lib/armeabi-v7a
  sha256sum <each .so>
  record version, file size and sha256 in the delivery notes.

Current build status:
  No kernel binary is bundled (no .so in this directory).

Real blocking reason:
  No Chromium 100 WebView AAR or loadable .so that can be instantiated by an
  ordinary, non-privileged distributed app was available in this sandbox. A
  regular app cannot replace the system WebView Provider on any supported
  Android version (this is a platform permission limit, not an Android 14+ /
  Wear 6-only restriction). When the kernel .so is absent, ABI/strategy is
  unsupported, or container loading is blocked, EngineFactory falls back to
  the system WebView and reports the real failure reason in
  BrowserEngine.fallbackReason. The fallback WebView still loads pages
  normally; the reason is a status hint only and does not block browsing.

Impersonation policy:
  The User-Agent is NOT modified to impersonate Chromium 100. No unrelated
  APK is bundled as a substitute kernel.
