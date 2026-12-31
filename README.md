# WireDex

WireDex opens a desktop with pinned shortcuts on an external monitor. Select **Apps** in the bottom taskbar to browse or search the centered app drawer. **Recent apps** shows up to 12 launch requests accepted from WireDex, in most-recent-first order. Press and hold an app or use its context menu to pin or unpin it. From the desktop, Ctrl+F opens search and Esc or Back closes the drawer. Select **Exit desktop** to end the workspace.

## Switch performance and fullscreen

**Light mode for Switch** is on by default on Switch devices. It uses a solid background and opaque panels, loads the app list and icons in the background, and redraws the touchpad pointer at most once per display frame. You can use **Switch dock display settings** to choose an output mode offered by Switch Configuration. Start with 1280 × 720 at 60 Hz when reducing dock load is the priority.

**Switch dock display settings** is also available from the desktop header when Switch Configuration is installed. The Switch system settings own the option to turn off the built-in panel while docked. WireDex keeps the native wired display path and scales its own controls on large screens.

The workspace requests immersive fullscreen on the monitor. Apps are launched with a fullscreen windowing hint for that display. On Android 10 and 11 the launcher requests a separate task to avoid foregrounding a copy already running on the built-in screen. Android and the app still decide whether a particular activity can run independently or render without letterboxing.

## Try it

1. Connect a monitor with a video-capable USB-C cable or a USB-C video adapter. The phone needs Android 10 or later and native wired video output, typically DisplayPort Alt Mode.
2. If your device offers a desktop or extended-display mode, enable it. On Switch with Android 11, use the stock HDMI path and open WireDex manually. Avoid forced desktop and freeform developer overrides on this device because of prior display-service failures.
3. Open Wired Desktop on the phone and choose the monitor you connected by cable. Use a mouse and keyboard connected to the phone by Bluetooth or a USB-C dock.

Android and the device firmware control window management, pointer routing and whether a particular app can open on the monitor. The public presentation display list can also contain wireless or system-created displays. Select the cabled monitor by name. The app uses Android's existing display session, and the monitor receives the video signal directly.

## Automatic opening and touchpad

Enable **Wired Desktop control** in Android Accessibility settings, activate **Open automatically on reconnect**, and choose your wired monitor once. The service opens the workspace on reconnection when it finds a unique match for the saved monitor and the device is unlocked.

On Android 11 and later, open **Touchpad** on the built-in screen. Move and tap with one finger. Swipe with two fingers to scroll or tap with two fingers to touch and hold on the external monitor. The service sends gestures only while the touchpad is active and does not read window contents.

For a native right click and mouse-wheel scrolling, start [Shizuku](https://shizuku.rikka.app/guide/setup/) on the Android device, open the touchpad, choose **Mouse via Shizuku**, and grant access. The workspace and touch gestures can be used independently of Shizuku.

## Build

Set `JAVA_HOME` to JDK 17 if it is not on your PATH. Set `ANDROID_HOME` to an Android SDK with platform 36 and build-tools 36.0.0. On macOS or Linux, run `./build.sh` from this directory. The script uses standard SDK tools and writes a development-signed APK to `build/Wired-Desktop.apk`.

The installed package is `io.github.thanhnhan2tn.wireddesktop`. The workspace is in a separate Android task and closes when the target disappears. The Shizuku API 13.1.5 libraries in `lib/` are distributed under their included MIT license.

When testing on a device that has WireDex signed with a different key, run `./build.sh --dock-test`. Install `build/WireDex-Dock-Test.apk` alongside the existing app. The two packages keep separate settings and pinned apps.
