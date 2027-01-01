import SwiftUI
import Combine
import WireDexCore

@MainActor
final class DesktopState: ObservableObject {
    static let shared = DesktopState()

    let windowManager = WindowManager()
    let desktops = VirtualDesktopManager(count: 2)
    let cursor = CursorEngine()

    @Published var isExternalDisplayConnected: Bool = false
    @Published var externalDisplayResolution: String = "Disconnected"
    @Published var isLaunchpadOpen: Bool = false
    @Published var isMissionControlOpen: Bool = false
    @Published var isControlCenterOpen: Bool = false
    @Published var showAnalogClock: Bool = true
    @Published var lightMode: Bool = false
    @Published var launchpadQuery: String = ""
    @Published var notesText: String = "# WireDex Notes\n\nWrite Markdown notes, snippets, or meeting minutes here.\n"
    @Published var pendingScrollDelta: CGSize = .zero
    @Published var lastActionLabel: String = "Ready"
    @Published var batteryPercent: Int = 100
    @Published var isCharging: Bool = false

    private init() {
        #if os(iOS)
        UIDevice.current.isBatteryMonitoringEnabled = true
        refreshBattery()
        NotificationCenter.default.addObserver(
            forName: UIDevice.batteryLevelDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in self?.refreshBattery() }
        }
        NotificationCenter.default.addObserver(
            forName: UIDevice.batteryStateDidChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in self?.refreshBattery() }
        }
        #endif
    }

    func refreshBattery() {
        #if os(iOS)
        let level = UIDevice.current.batteryLevel
        if level >= 0 {
            batteryPercent = Int((level * 100).rounded())
        }
        let state = UIDevice.current.batteryState
        isCharging = state == .charging || state == .full
        #endif
    }

    func setExternalConnected(_ connected: Bool, size: CGSize) {
        isExternalDisplayConnected = connected
        if connected && size.width > 0 && size.height > 0 {
            externalDisplayResolution = "\(Int(size.width)) × \(Int(size.height))"
            windowManager.canvasSize = size
            cursor.updateBounds(size)
            #if os(iOS)
            UIApplication.shared.isIdleTimerDisabled = true
            #endif
        } else {
            externalDisplayResolution = "Disconnected"
            #if os(iOS)
            UIApplication.shared.isIdleTimerDisabled = false
            #endif
        }
    }

    func openApplet(_ kind: AppletKind, title: String? = nil, urlString: String? = nil) {
        windowManager.openWindow(
            kind: kind,
            title: title,
            desktopIndex: desktops.activeIndex,
            urlString: urlString
        )
        isLaunchpadOpen = false
        isMissionControlOpen = false
        isControlCenterOpen = false
        lastActionLabel = "Opened \(title ?? kind.displayName)"
    }

    func openWebApp(_ item: WebAppItem) {
        openApplet(.browser, title: item.name, urlString: item.urlString)
    }

    func toggleLaunchpad() {
        isLaunchpadOpen.toggle()
        if isLaunchpadOpen {
            isMissionControlOpen = false
            isControlCenterOpen = false
        }
    }

    func toggleMissionControl() {
        isMissionControlOpen.toggle()
        if isMissionControlOpen {
            isLaunchpadOpen = false
            isControlCenterOpen = false
        }
    }

    func toggleControlCenter() {
        isControlCenterOpen.toggle()
        if isControlCenterOpen {
            isLaunchpadOpen = false
            isMissionControlOpen = false
        }
    }

    func closeFocusedWindow() {
        if let id = windowManager.focusedWindowID {
            windowManager.closeWindow(id: id)
        }
    }

    func handleCursorClick() {
        let activeWindows = windowManager.allWindows(on: desktops.activeIndex)
        if let hit = cursor.hitTest(in: activeWindows) {
            windowManager.focusWindow(id: hit.id)
            lastActionLabel = "Focused \(hit.title)"
        }
    }

    func handleCursorRightClick() {
        isControlCenterOpen = false
        isMissionControlOpen = false
        isLaunchpadOpen.toggle()
    }
}
