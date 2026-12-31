<div align="center">

# WireDex

**Lightweight, 100% Offline Wired Desktop Workspace for Android External Monitors**

[![Platform](https://img.shields.io/badge/Platform-Android%2010%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/thanhnhan2tn/WireDex)
[![Version](https://img.shields.io/badge/Version-0.4.3-0EA5E9?style=for-the-badge)](https://github.com/thanhnhan2tn/WireDex)
[![Privacy](https://img.shields.io/badge/Privacy-100%25%20Offline-22C55E?style=for-the-badge)](https://github.com/thanhnhan2tn/WireDex)
[![Shizuku](https://img.shields.io/badge/Mouse-Optional%20Shizuku-7C3AED?style=for-the-badge)](https://shizuku.rikka.app/)

<br />

<img src="assets/wiredex-4k.png" alt="WireDex 4K Light Mode Desktop" width="100%" />

</div>

---

**WireDex** opens a clean desktop launcher with pinned shortcuts, recent apps, and searchable app drawer on an external monitor connected via USB-C video output (DisplayPort Alt Mode / HDMI adapter / dock).

It uses Android's native multi-display APIs, requires **no cloud**, **no internet permission**, and **no root**.

## Features

- **Native Wired Multi-Display Workspace:** Opens in its own Android task on the selected external monitor and closes automatically if the monitor disconnects.
- **Pinned Shortcuts & Recent Apps:** Press and hold (or right-click) any app to pin or unpin it from the desktop. **Recent apps** lists up to 12 most-recent launches from WireDex.
- **Fast Search & Keyboard Shortcuts:** Press `Ctrl+F` to focus the app search box and `Esc` or `Back` to close the drawer.
- **Responsive Scaling & 4K Layout:** Scales cleanly on large monitors (including 3840 × 2160) with a bottom taskbar and centered/adaptive app drawer.
- **Light Mode for Nintendo Switch:** Automatically enabled on Switch devices—uses a solid background and opaque panels, loads apps and icons in the background, and caps pointer updates to once per display frame.
- **Built-in Touchpad (Android 11+):** Use the phone's screen as a touchpad for the external monitor (1-finger move/tap, 2-finger scroll/long-press).
- **Optional Shizuku Mouse Support:** Connect [Shizuku](https://shizuku.rikka.app/guide/setup/) to enable native right-click and mouse-wheel scrolling on the external monitor.
- **Bilingual UI:** English and Vietnamese (`values/` and `values-vi/`).
- **Privacy First:** Zero `INTERNET` permission. The optional Accessibility service never retrieves window contents.

## Screenshots

| Wallpaper Mode (Home) | Wallpaper Mode (App Drawer) |
| :---: | :---: |
| <img src="assets/wiredex-home.png" alt="WireDex Wallpaper Home" width="100%" /> | <img src="assets/wiredex-apps.png" alt="WireDex Wallpaper App Drawer" width="100%" /> |

> **4K Light Mode (Switch-friendly)** is shown at the top of this page.

---

## Try It

1. Connect a monitor with a video-capable USB-C cable or a USB-C video adapter (HDMI / DisplayPort). Your device needs **Android 10+** and native wired video output (typically DisplayPort Alt Mode).
2. If your device offers a desktop or extended-display mode, enable it.
3. Open **WireDex** on the device and select your connected monitor by name. Use a Bluetooth or USB-C dock mouse and keyboard, or the built-in touchpad.

### Nintendo Switch (Android 11 / LineageOS 18.1) Notes

- Use the stock HDMI path and open **WireDex** manually. Avoid forced desktop and freeform developer overrides on this device because of prior display-service failures.
- **Light mode for Switch** is enabled by default for stability and performance.
- **Touchpad** and **auto-open on reconnect** are automatically disabled on Switch with Android 10/11 due to a known NVIDIA graphics driver crash.
- **Switch dock display settings** is available from both the main screen and the desktop header when Switch Configuration (`org.lineageos.settings.device`) is installed. Start with **1280 × 720 at 60 Hz** if reducing dock load is the priority.
- The Switch system settings own the option to turn off the built-in console panel while docked.

### Compatibility

Android and device firmware control window management, pointer routing, and whether a specific app can open on the external monitor.

- **Public presentation displays:** The display picker may include wireless or system-created displays—select your cabled monitor by name.
- **Fullscreen hints:** WireDex requests immersive fullscreen on the monitor and launches apps with a fullscreen windowing hint. On Android 10/11 it requests a separate task (`FLAG_ACTIVITY_MULTIPLE_TASK`) to avoid pulling forward a copy already running on the built-in screen.

---

## Automatic Opening & Touchpad

1. Enable **Wired Desktop control** in Android Accessibility settings.
2. Turn on **Open automatically on reconnect** and choose your wired monitor once. When reconnected (and the device is unlocked), WireDex opens the workspace if it finds a unique match for the saved monitor.
3. On **Android 11+**, open **Touchpad** on the built-in screen:
   - **One finger:** move pointer or tap to open.
   - **Two fingers:** swipe to scroll, or tap to touch and hold (or right-click with Shizuku).
4. For native **right-click** and **mouse-wheel scrolling**, install and start [Shizuku](https://shizuku.rikka.app/guide/setup/), open the touchpad, tap **Mouse via Shizuku**, and grant permission.

---

## Project Structure

```text
WireDex/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── aidl/                      # IExternalMouse AIDL for optional Shizuku user service
│   ├── java/io/github/thanhnhan2tn/wireddesktop/
│   │   ├── MainActivity.java      # Display picker & settings
│   │   ├── WorkspaceActivity.java # External monitor desktop, pins, recents & app drawer
│   │   ├── TouchpadActivity.java  # Built-in screen touchpad
│   │   ├── DesktopControlService.java # Accessibility service for auto-open & gestures
│   │   ├── DisplayCursor.java     # Frame-paced pointer overlay
│   │   ├── ExternalMouseService.java  # Optional Shizuku mouse injection
│   │   ├── MouseConnection.java   # Shizuku binder lifecycle
│   │   ├── MonitorSettings.java   # Saved monitor, light mode & Switch detection
│   │   ├── SecondaryDisplays.java # Multi-display launch helpers
│   │   └── Screen.java            # Shared UI helpers & insets
│   └── res/                       # Drawables, wallpaper, EN & VI strings, XML config
├── assets/                        # README screenshots
├── lib/                           # Shizuku API 13.1.5 JARs (MIT License)
└── build.sh                       # Pure Android SDK build script (no Gradle required)
```

## Build

Requires **JDK 17** and an Android SDK with **platform 36** and **build-tools 36.0.0**.

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./build.sh
```

The script writes a development-signed APK to `build/Wired-Desktop.apk` (package: `io.github.thanhnhan2tn.wireddesktop`).

### Side-by-Side Test Build

When testing on a device that already has WireDex signed with a different key:

```bash
./build.sh --dock-test
```

This outputs `build/WireDex-Dock-Test.apk` with package `io.github.thanhnhan2tn.wireddesktop.docktest`, keeping separate settings and pinned apps.

---

## Support WireDex

WireDex is an independent, 100% offline, ad-free project built for the community. If WireDex helped you get more out of your Android device or Nintendo Switch on an external monitor, consider buying me a coffee to support ongoing development and hardware testing!

<div align="center">

<a href="https://ko-fi.com/nhanthai" target="_blank">
  <img src="https://img.shields.io/badge/Ko--fi-Support%20WireDex-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=FFFFFF" alt="Support on Ko-fi" />
</a>
&nbsp;
<a href="https://paypal.me/thanhnhan2tn" target="_blank">
  <img src="https://img.shields.io/badge/PayPal-Donate%20via%20PayPal.me-00457C?style=for-the-badge&logo=paypal&logoColor=FFFFFF" alt="Donate via PayPal" />
</a>

</div>

---

## Third-Party Credits

- **Shizuku API 13.1.5** (`lib/`) — distributed under the included MIT License ([`lib/SHIZUKU-LICENSE.txt`](lib/SHIZUKU-LICENSE.txt)).
