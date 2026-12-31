<div align="center">

# WireDex

**Turn any Android phone or Nintendo Switch into a clean desktop over USB-C.**

100% Offline · No Ads · No Root · Zero Bloat

<br />

[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/thanhnhan2tn/WireDex)
[![Version](https://img.shields.io/badge/Version-0.4.3-0EA5E9?style=for-the-badge)](https://github.com/thanhnhan2tn/WireDex)
[![Offline](https://img.shields.io/badge/100%25-Offline-22C55E?style=for-the-badge)](https://github.com/thanhnhan2tn/WireDex)
[![Ko-fi](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white)](https://ko-fi.com/nhanthai)

<br />

<img src="assets/wiredex-4k.png" alt="WireDex 4K Desktop" width="100%" />

</div>

---

Plug in an external monitor via USB-C / HDMI and **WireDex** gives you a fast, distraction-free desktop launcher on the big screen — while keeping your phone free to use.

- **Instant Desktop:** Pinned shortcuts, **Recent apps**, and a searchable app drawer (`Ctrl+F`, `Esc`). Scales cleanly up to **4K**.
- **Built-in Touchpad (Android 11+):** Use your phone screen as a touchpad. Add [Shizuku](https://shizuku.rikka.app/guide/setup/) for native **right-click & wheel scrolling**.
- **Nintendo Switch Friendly:** Auto-enables lightweight solid panels and dock display shortcuts on Switch (LineageOS 18.1).
- **100% Private:** No `INTERNET` permission. No tracking. Auto-closes cleanly when you unplug.
- **Bilingual:** English & Vietnamese built in.

| Wallpaper Home | App Drawer |
| :---: | :---: |
| <img src="assets/wiredex-home.png" alt="WireDex Wallpaper Home" width="100%" /> | <img src="assets/wiredex-apps.png" alt="WireDex App Drawer" width="100%" /> |

---

## Quick Start

1. **Connect** a monitor with a video-capable USB-C cable or HDMI/DP adapter (requires Android 10+ with native video output).
2. **Open WireDex** and pick your connected monitor by name.
3. **Launch apps** with a Bluetooth/USB mouse & keyboard, or enable **Wired Desktop control** in Accessibility to use your phone as a touchpad.

> **Pin apps:** Press & hold (or right-click) any app icon.
> **Auto-open:** Turn on *Open automatically on reconnect* in Accessibility settings.

<details>
<summary><strong>Nintendo Switch (Android 11) Notes</strong></summary>

- Use the stock HDMI output and open **WireDex** manually (avoid forced desktop/freeform developer overrides on Switch).
- **Light mode** stays on automatically for stability; touchpad & auto-open are disabled on Switch Android 10/11 due to a known NVIDIA graphics driver crash.
- Use **Switch dock display settings** inside the app to switch output modes (start with **1280 × 720 @ 60 Hz** for lower load).

</details>

<details>
<summary><strong>Build from Source</strong></summary>

Requires **JDK 17** and Android SDK (`platform 36`, `build-tools 36.0.0`). Zero Gradle needed:

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./build.sh              # builds build/Wired-Desktop.apk
./build.sh --dock-test  # side-by-side test package
```

</details>

---

## Support WireDex

WireDex is free, open, offline, and ad-free — built in my spare time for the Android & Switch community.
If it turned your pocket device into a useful desktop, **buy me a coffee** to help fund real-hardware testing and new features!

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

---

<sub>Includes Shizuku API 13.1.5 under the MIT License (<a href="lib/SHIZUKU-LICENSE.txt">license</a>).</sub>
