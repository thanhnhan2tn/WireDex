# Implementation Plan: WireDex for iOS (iPhone 15+ / iOS 26–27)

Tài liệu thiết kế & kế hoạch triển khai phiên bản **WireDex iOS (`ios/`)** chạy song song, tách biệt hoàn toàn với bản Android (`app/` + `build.sh`) trong cùng repository [`thanhnhan2tn/WireDex`](https://github.com/thanhnhan2tn/WireDex).

Giữ đúng triết lý của WireDex: **Nhẹ, Không quảng cáo, Không cần Jailbreak, Zero third-party dependencies (100% Apple native frameworks)**.

---

## 1. Kiến trúc Repository (Mở rộng trực tiếp trên `WireDex`)

Giữ nguyên 100% code Android hiện có (`app/`, `build.sh`), bổ sung thư mục `ios/` độc lập và mở rộng CI + `README.md`:

```text
WireDex/
├── app/                               # [Giữ nguyên] Bản Android hiện tại (Pure SDK, no Gradle)
├── build.sh                           # [Giữ nguyên] Script build Android APK
├── assets/                            # Ảnh chụp màn hình (bổ sung screenshot bản iOS)
├── ios/                               # [MỚI] Ứng dụng WireDex iOS Native (SwiftUI + UIKit, 0 deps)
│   ├── project.yml                    # Cấu hình XcodeGen (tự sinh WireDex.xcodeproj trên CI & local)
│   ├── Package.swift                  # Swift Package cho WireDexCore (chạy `swift test` trực tiếp)
│   ├── Sources/
│   │   ├── WireDexCore/               # Logic thuần Swift (testable):
│   │   │   ├── WindowManager.swift    # Quản lý nhiều cửa sổ nổi, z-order, snap trái/phải, minimize/maximize
│   │   │   ├── VirtualDesktop.swift   # Đa màn hình ảo (Spaces / Mission Control)
│   │   │   ├── CursorEngine.swift     # Tọa độ con trỏ 60fps, gia tốc, biên màn hình, hit-testing
│   │   │   └── WebAppCatalog.swift    # Danh sách Web App chuẩn Desktop (Notion, Docs, VS Code Web, ChatGPT...)
│   │   └── WireDexApp/
│   │       ├── App/
│   │       │   ├── WireDexApp.swift
│   │       │   ├── MainSceneDelegate.swift      # Màn hình iPhone (OLED Trackpad / Controls / Settings)
│   │       │   └── ExternalSceneDelegate.swift  # Màn hình ngoài (.windowExternalDisplayNonInteractive, 4K@60Hz)
│   │       ├── Input/
│   │       │   ├── HardwareInputManager.swift   # GameController: GCMouse (di chuột, cuộn, click trái/phải) + GCKeyboard
│   │       │   └── OledTrackpadView.swift       # Trackpad đa điểm nền đen tuyền OLED (tiết kiệm pin, giữ máy không sleep)
│   │       ├── Desktop/
│   │       │   ├── DesktopRootView.swift        # Wallpaper, Menu Bar, Dock, Launchpad, Mission Control
│   │       │   ├── FloatingWindowView.swift     # Khung cửa sổ kéo thả, resize 4 góc/cạnh, thanh tiêu đề
│   │       │   └── SoftwareCursorView.swift     # Con trỏ chuột 60fps vẽ trực tiếp trên màn ngoài
│   │       └── Applets/
│   │           ├── DesktopBrowserView.swift     # WKWebView Desktop User-Agent, đa cửa sổ, thanh địa chỉ/bookmark
│   │           ├── FilesAppletView.swift        # Quản lý file (iCloud Drive / Local / USB-C drive qua UIDocumentPicker)
│   │           ├── NotesEditorView.swift        # Soạn thảo ghi chú / Markdown / Code
│   │           ├── MediaPdfViewerView.swift     # Xem PDF, ảnh, video trong cửa sổ nổi
│   │           └── CalculatorWidgetView.swift   # Tiện ích & widget Desktop (Đồng hồ, Pin)
│   └── Tests/WireDexCoreTests/        # Unit tests cho WindowManager, snapping, virtual desktops, cursor
├── .github/workflows/
│   ├── release.yml                    # [Cập nhật] Thêm job build-ios song song với job Android, gộp .apk + .ipa vào Release
│   └── ci-ios.yml                     # [MỚI] Auto CI cho PR/push vào `ios/`: chạy `swift test` + build unsigned `.ipa`
└── README.md                          # [Cập nhật] Thêm mục WireDex for iOS (tính năng, so sánh iOS/Android, hướng dẫn cài .ipa)
```

---

## 2. Phân tích Kỹ thuật iOS 26/27 trên iPhone 15+ (Tham khảo InfiniteX2P Pro)

### Phần cứng & giới hạn nền tảng
- **Xuất hình USB-C DP Alt Mode:** iPhone 15 trở lên xuất trực tiếp **4K@60Hz HDR** sang màn hình USB-C (Dell UltraSharp, màn di động, Lapdock) chỉ qua 1 sợi cáp USB-C.
- **API hiển thị độc lập:** Sử dụng `UIWindowScene` với role `.windowExternalDisplayNonInteractive` để dựng canvas 16:9 full-screen trên màn ngoài (bỏ hoàn toàn viền đen của Screen Mirroring mặc định).
- **Giới hạn Sandbox (không Jailbreak):** iOS không cho phép app thứ 3 mở hoặc nhúng cửa sổ của app iOS khác (Zalo, Facebook, game...). Do đó, tương tự **InfiniteX2P Pro**, WireDex iOS tập trung vào một **Desktop Workspace tích hợp toàn diện** (Trình duyệt Desktop đa cửa sổ + Files + Editor + PDF/Media).
- **Màn hình không tự tắt:** Nếu khóa máy, iOS sẽ tạm dừng app. Giải pháp: chuyển màn hình iPhone thành **OLED Trackpad nền đen tuyền `#000000`** (tắt điểm ảnh OLED tiết kiệm pin, bật `isIdleTimerDisabled = true` khi có màn ngoài).

### Bộ tính năng cốt lõi (tương đương InfiniteX2P)
1. **Desktop Shell chuẩn máy tính:**
   - Top Menu Bar (đồng hồ, pin, trạng thái sạc/mạng, chuyển Virtual Desktop).
   - Bottom Dock (ghim app, hiển thị chấm báo app đang mở, thu nhỏ/khôi phục cửa sổ).
   - Launchpad / App Drawer tìm kiếm nhanh (`Cmd+Space`).
   - Mission Control xem tổng quan toàn bộ cửa sổ đang mở & chuyển Desktop ảo.
2. **Multi-Window Manager:**
   - Mở đồng thời nhiều cửa sổ nổi, kéo thả tự do, resize từ cạnh/góc.
   - Nút Đóng / Thu nhỏ / Phóng to, Snap nửa trái / nửa phải màn hình, quản lý Z-order khi click.
3. **Chuột & Bàn phím vật lý + OLED Trackpad:**
   - Bắt chuột Bluetooth / USB qua **`GameController.GCMouse`** (delta X/Y, scroll wheel, click trái/phải) và tự vẽ con trỏ 60fps lên màn ngoài.
   - Bắt bàn phím qua **`GameController.GCKeyboard`** + phím tắt (`Cmd+Space`, `Cmd+W`, `Cmd+N`, `Cmd+Tab`, `Esc`).
   - Trackpad đa điểm trên iPhone (1 ngón di chuột, chạm = click, 2 ngón = cuộn / chuột phải).
4. **Bộ Applets tích hợp (100% Native Apple Frameworks):**
   - **Desktop Web Browser (`WKWebView`)**: Desktop User-Agent, mở nhiều cửa sổ web độc lập (Google Workspace, Notion, VS Code Web, GitHub, ChatGPT, Figma, YouTube).
   - **Files Manager**: Truy cập Local / iCloud Drive / ổ cứng USB-C qua `UIDocumentPickerViewController` + security-scoped bookmarks.
   - **Notes / Markdown & Code Editor**.
   - **PDF / Image / Video Viewer**.
   - **Desktop Widgets**: Đồng hồ, Pin/Trạng thái kết nối màn hình.

---

## 3. Kế hoạch Auto CI (GitHub Actions)

### `.github/workflows/ci-ios.yml` (chạy tự động khi push/PR vào `ios/`)
- Runner: `macos-15` (có sẵn Xcode).
- Steps:
  1. `cd ios && swift test` (verify toàn bộ logic `WireDexCore`).
  2. `brew install xcodegen && cd ios && xcodegen generate`.
  3. `xcodebuild -project ios/WireDex.xcodeproj -scheme WireDex -sdk iphoneos -configuration Release CODE_SIGNING_ALLOWED=NO build`.
  4. Đóng gói `Payload/WireDex.app` → `dist/WireDex-iOS-unsigned.ipa` (cài trực tiếp qua **AltStore / SideStore / Sideloadly / TrollStore** hoặc mở Xcode tự ký bằng Apple ID miễn phí).
  5. Upload artifact `WireDex-iOS-IPA`.

### Cập nhật `.github/workflows/release.yml`
- Giữ nguyên job Android (`release-android`), thêm job song song `release-ios` trên `macos-15`, và job tổng hợp tạo GitHub Release đính kèm cả **`.apk`** lẫn **`WireDex-iOS-${VERSION}-unsigned.ipa`**.

---

## 4. Cập nhật `README.md` (WireDex)
- Bổ sung badge **iOS 17+ / iOS 27 (iPhone 15+ USB-C)**.
- Bảng so sánh tính năng **Android vs iOS**.
- Hướng dẫn cài đặt `.ipa` cho iPhone (AltStore / SideStore / Sideloadly / Xcode) và cắm cáp USB-C sang màn hình ngoài (Dell UltraSharp, Lapdock).
- Bảng phím tắt & thao tác Trackpad OLED.
- Hướng dẫn build từ source cho cả Android (`./build.sh`) và iOS (`xcodegen` + `xcodebuild`).
