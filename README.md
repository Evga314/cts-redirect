# CTS Redirect

[English](README.md) | [Русский](README_RU.md)

Minimalist LSPosed module that intercepts the native Android gesture bar hold (Circle to Search) directly inside `system_server` and redirects it to a custom action — without overlay touch zones, background daemons, or network permissions.

**Note.** This module was originally built with AI assistance (Gemini Neon) for personal use and published in case someone else finds it useful. Core functionality has been tested on my device, though edge cases on other ROMs may exist.

## Requirements

* **Android 15+** with the standard AOSP `ContextualSearchManagerService`
* **LSPosed** (API 93+ with `xposedsharedprefs` support)
* System **Circle to Search** (hold gesture bar) **enabled** in navigation settings

> **Compatibility note:** Works on stock/AOSP-based ROMs where holding the gesture bar triggers `ContextualSearchManagerService`. Does not work on Android 14 or older, or on ROMs that bypass AOSP Contextual Search with a proprietary assistant trigger.

## Features

* **Toggle interception** on/off anytime without rebooting (returns to native Circle to Search when disabled).
* **4 action modes:**
  1. **Default assistant** — launches the system default digital assistant.
  2. **Broadcast (Intent)** — sends an explicit or implicit broadcast directly from `system_server` (no root required).
  3. **App / Activity** — launches any installed package or `package/activity` component.
  4. **Shell command** — executes a command via `sh`, or via `su` when the optional root checkbox is enabled (15s timeout).
* **Security & footprint:**
  * No `INTERNET` permission.
  * No persistent background service.
  * Root is only needed if you explicitly enable `Run as root (su)` in Shell mode.
  * Internal shell trigger receiver is protected by `android.permission.INTERNAL_SYSTEM_WINDOW` and reads commands strictly from local preferences (not from Intent extras).

## Installation

1. Download and install the APK from **Releases**.
2. Open **LSPosed**, enable **CTS Redirect** for **System Framework (`android`)**, and reboot.
3. Make sure **Circle to Search** (hold gesture bar) is turned **on** in system navigation settings.
4. Open **CTS Redirect** (from launcher or LSPosed module settings), pick an action, and tap **Save**. Changes take effect immediately.

### Example: Launch TextGrab (offline OCR)

* Mode: **Broadcast (Intent)**
* Action: `com.arslan.textgrab.action.CAPTURE`
* Package: `com.arslan.textgrab`

## Troubleshooting

If holding the gesture bar still opens Google after rebooting, check whether your ROM uses `contextual_search` and whether the hook attached:

```sh
su -c "service check contextual_search"
su -c "logcat -d | grep -i CTSRedirect"
```

Expected output: `Service contextual_search: found` and `CTSRedirect: hooked methods = 1` (or higher).

## Building from source

No Gradle or Android Studio required — builds directly on-device in Termux or on Linux.

1. Install tools: `openjdk-17` (or newer), `aapt2`, `d8`, `apksigner`, `zip`, and optionally `zipalign`.
2. Place `android.jar` (API 35/36) and `xposed-api-82.jar` into `libs/`:
   ```sh
   mkdir -p libs
   curl -fSL -o libs/android.jar [https://raw.githubusercontent.com/Sable/android-platforms/master/android-36/android.jar](https://raw.githubusercontent.com/Sable/android-platforms/master/android-36/android.jar)
   curl -fSL -o libs/xposed-api-82.jar [https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar)
   ```
3. Run `./build.sh`. If `release.keystore` is not present, the script automatically generates a local `debug.keystore`.

## License

[MIT](LICENSE)
