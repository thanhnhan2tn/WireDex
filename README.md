<div align="center">

# WireDex

**Turn your Android phone or Nintendo Switch into a clean desktop over USB-C.**

100% Offline · No Ads · No Root · Zero Dependencies

<br />

[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/thanhnhan2tn/WireDex)
[![iOS](https://img.shields.io/badge/iOS-17%2B%20%7C%20iPhone%2015%2B-000000?style=for-the-badge&logo=apple&logoColor=white)](https://github.com/thanhnhan2tn/WireDex)
[![Release](https://img.shields.io/github/v/release/thanhnhan2tn/WireDex?style=for-the-badge&color=0EA5E9)](https://github.com/thanhnhan2tn/WireDex/releases/latest)
[![Offline](https://img.shields.io/badge/100%25-Offline-22C55E?style=for-the-badge)](https://github.com/thanhnhan2tn/WireDex)
[![Ko-fi](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/nhanthai)

<br />

<img src="assets/wiredex-4k.png" alt="WireDex 4K Desktop" width="100%" />

</div>

---

Plug in an external monitor via USB-C or HDMI and **WireDex** gives you a fast, distraction-free desktop workspace on the big screen — while keeping your phone free to use.

- **Clean Desktop Launcher:** Pinned shortcuts, **Recent apps**, and instant search (`Ctrl+F`, `Esc`). Scales cleanly up to **4K**.
- **Built-in Touchpad (Android 11+):** Use your phone screen as a simple touchpad (1-finger move/tap, 2-finger scroll/long-press).
- **Nintendo Switch Ready:** Automatically enables lightweight solid panels and dock display shortcuts on Switch (LineageOS 18.1).
- **100% Private & Lightweight:** Zero third-party libraries, zero permissions beyond optional Accessibility, no `INTERNET` access, and closes cleanly when you unplug.

| Wallpaper Home | App Drawer |
| :---: | :---: |
| <img src="assets/wiredex-home.png" alt="WireDex Wallpaper Home" width="100%" /> | <img src="assets/wiredex-apps.png" alt="WireDex App Drawer" width="100%" /> |

---

## Quick Start

1. **Connect** a monitor with a video-capable USB-C cable or HDMI/DP adapter (requires Android 10+ with native wired video output).
2. **Open WireDex** and select your connected monitor.
3. **Launch apps** using your Bluetooth/USB mouse and keyboard — or enable **WireDex control** in Accessibility for auto-open on reconnect and the built-in touchpad.

> **Pin apps:** Press & hold (or right-click) any app icon.
> **Auto-open:** Turn on *Open automatically on reconnect* in Accessibility settings.

<details>
<summary><strong>Nintendo Switch (Android 11) Notes</strong></summary>

- Use the stock HDMI output and open **WireDex** manually (avoid forced desktop or freeform developer overrides on Switch).
- **Light mode** stays on automatically for stability; touchpad and auto-open are disabled on Switch Android 10/11 due to a known NVIDIA graphics driver crash.
- Open **Switch dock display settings** from the app to pick an output mode (start with **1280 × 720 @ 60 Hz** for lower load).

</details>

<details>
<summary><strong>WireDex for iOS (iPhone 15+ / iOS 17+)</strong></summary>

Because iOS sandboxing blocks third-party apps from launching other apps onto an external screen, **WireDex for iOS** provides a complete built-in desktop workspace over USB-C (`UIWindowScene` external display):

- **OLED Trackpad on iPhone** (`#000000` background, keeps display awake while docked)
- **Hardware Mouse & Keyboard** (`GameController` `GCMouse` + `GCKeyboard`, shortcuts: `Cmd+Space`, `Cmd+W`, `Cmd+N`, `Cmd+Tab`, `Esc`)
- **Multi-Window Manager & Virtual Desktops** (drag, resize, snap left/right, minimize/maximize, Mission Control)
- **Built-in Applets:** Desktop Browser (`WKWebView` with Desktop UA & web apps like Notion, Docs, VS Code Web, GitHub, ChatGPT), Files (local / iCloud / USB-C), Notes, PDF & Image Viewer, Calculator.

| Feature | Android | iOS |
| :--- | :---: | :---: |
| External USB-C / HDMI desktop | Yes | Yes (iPhone 15+ / iPad) |
| Launch third-party installed apps | Yes | Blocked by iOS sandbox |
| Floating multi-window & snapping | ROM-dependent | Built-in workspace |
| Phone screen trackpad | Accessibility | Pure-black OLED trackpad |

**Install unsigned `.ipa`:** Download `WireDex-iOS-*-unsigned.ipa` from [Releases](https://github.com/thanhnhan2tn/WireDex/releases) and sideload using **AltStore**, **SideStore**, **Sideloadly**, or **TrollStore**.

**Build iOS locally (macOS + Xcode + XcodeGen):**
```bash
cd ios
swift test
xcodegen generate
open WireDex.xcodeproj
```

</details>

<details>
<summary><strong>Build Android from Source</strong></summary>

Requires **JDK 17** and Android SDK (`platform 36`, `build-tools 36.0.0`). Pure SDK build — no Gradle or external dependencies:

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./build.sh              # builds build/Wired-Desktop.apk
./build.sh --dock-test  # side-by-side test package
```

</details>

---

## Support WireDex

WireDex is free, offline, and ad-free — built in my spare time for the Android & Switch community.
If it turned your pocket device into a useful desktop, **buy me a coffee** to support real-hardware testing and new updates!

<div align="center">

<a href="https://ko-fi.com/nhanthai" target="_blank">
  <img src="https://img.shields.io/badge/Ko--fi-Support%20WireDex-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=FFFFFF" alt="Support on Ko-fi" />
</a>
&nbsp;
<a href="https://paypal.me/thanhnhan2tn" target="_blank">
  <img src="https://img.shields.io/badge/PayPal-Donate%20via%20PayPal.me-00457C?style=for-the-badge&logo=paypal&logoColor=FFFFFF" alt="Donate via PayPal" />
</a>

<br />

<sub>Thank you for helping keep WireDex fast, private, and free for everyone!</sub>

</div>
