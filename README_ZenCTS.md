# ZenCTS (MiCTS ASUS/Quickstep Fork)

Fork of [parallelcc/MiCTS](https://github.com/parallelcc/MiCTS) adapted for **ASUS Zenfone 8 (stock Android 13 `.296` / `AsusLauncher`)** and AOSP Quickstep devices without MIUI/HyperOS or Android 14's native `ContextualSearchManager`.

## Changes from Upstream `MiCTS`
- Added `app/src/main/java/com/parallelc/micts/hooker/AsusTouchHooker.kt`: hooks `com.android.quickstep.TouchInteractionService.onInputEvent(InputEvent)` in `com.asus.launcher` and triggers `triggerCircleToSearch` on a bottom-center pill long-press (`56dp` height, `22%–78%` width, `ViewConfiguration.getLongPressTimeout()`, cancels on >`16dp` movement).
- Wired `com.asus.launcher` into `ModuleMain.kt` and `META-INF/xposed/scope.list`.
- Enabled `KEY_GESTURE_TRIGGER` by default for `asus` in `XposedConfig.kt`.

## Vector / LSPosed Scope
Enable `com.parallelc.micts` in Vector/LSPosed with strict 4-app scope:
- `android/0`
- `com.asus.launcher/0`
- `com.google.android.googlequicksearchbox/0`
- `com.parallelc.micts/0`

## Build
```bash
ANDROID_HOME=/path/to/android-sdk ./gradlew assembleMiCTSRelease \
  -PandroidStoreFile=/path/to/keystore.jks \
  -PandroidStorePassword=... \
  -PandroidKeyAlias=... \
  -PandroidKeyPassword=...
```
