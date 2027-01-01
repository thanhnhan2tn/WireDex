import Foundation
import CoreGraphics

public enum AppletKind: String, Codable, CaseIterable, Identifiable {
    case browser
    case files
    case notes
    case media
    case calculator

    public var id: String { rawValue }

    public var displayName: String {
        switch self {
        case .browser: return "Browser"
        case .files: return "Files"
        case .notes: return "Notes"
        case .media: return "Media & PDF"
        case .calculator: return "Calculator"
        }
    }

    public var systemImage: String {
        switch self {
        case .browser: return "globe"
        case .files: return "folder.fill"
        case .notes: return "note.text"
        case .media: return "doc.richtext.fill"
        case .calculator: return "plus.forwardslash.minus"
        }
    }

    public var defaultSize: CGSize {
        switch self {
        case .browser: return CGSize(width: 980, height: 640)
        case .files: return CGSize(width: 780, height: 520)
        case .notes: return CGSize(width: 680, height: 500)
        case .media: return CGSize(width: 820, height: 580)
        case .calculator: return CGSize(width: 320, height: 460)
        }
    }
}

public enum WindowSnapMode: String, Codable {
    case none
    case leftHalf
    case rightHalf
    case maximized
}

public struct DesktopWindow: Identifiable, Equatable {
    public let id: UUID
    public var title: String
    public let kind: AppletKind
    public var desktopIndex: Int
    public var frame: CGRect
    public var restoreFrame: CGRect
    public var zIndex: Int
    public var isMinimized: Bool
    public var snapMode: WindowSnapMode
    public var urlString: String?

    public init(
        id: UUID = UUID(),
        title: String,
        kind: AppletKind,
        desktopIndex: Int,
        frame: CGRect,
        zIndex: Int,
        isMinimized: Bool = false,
        snapMode: WindowSnapMode = .none,
        urlString: String? = nil
    ) {
        self.id = id
        self.title = title
        self.kind = kind
        self.desktopIndex = desktopIndex
        self.frame = frame
        self.restoreFrame = frame
        self.zIndex = zIndex
        self.isMinimized = isMinimized
        self.snapMode = snapMode
        self.urlString = urlString
    }
}

public final class WindowManager: ObservableObject {
    @Published public private(set) var windows: [DesktopWindow] = []
    @Published public var focusedWindowID: UUID?

    public var canvasSize: CGSize
    public var topBarHeight: CGFloat
    public var dockHeight: CGFloat
    public var minWindowSize: CGSize = CGSize(width: 280, height: 220)

    private var nextZIndex: Int = 1

    public init(
        canvasSize: CGSize = CGSize(width: 1920, height: 1080),
        topBarHeight: CGFloat = 34,
        dockHeight: CGFloat = 68
    ) {
        self.canvasSize = canvasSize
        self.topBarHeight = topBarHeight
        self.dockHeight = dockHeight
    }

    public var usableFrame: CGRect {
        let padding: CGFloat = 8
        let y = topBarHeight + padding
        let height = max(240, canvasSize.height - topBarHeight - dockHeight - padding * 2)
        return CGRect(
            x: padding,
            y: y,
            width: max(320, canvasSize.width - padding * 2),
            height: height
        )
    }

    @discardableResult
    public func openWindow(
        kind: AppletKind,
        title: String? = nil,
        desktopIndex: Int,
        urlString: String? = nil
    ) -> DesktopWindow {
        let preferred = kind.defaultSize
        let bounds = usableFrame
        let width = min(preferred.width, bounds.width)
        let height = min(preferred.height, bounds.height)
        let cascade = CGFloat(windows.count % 6) * 28
        let originX = min(bounds.maxX - width, bounds.minX + 120 + cascade)
        let originY = min(bounds.maxY - height, bounds.minY + 32 + cascade)
        let frame = CGRect(x: max(bounds.minX, originX), y: max(bounds.minY, originY), width: width, height: height)

        let window = DesktopWindow(
            title: title ?? kind.displayName,
            kind: kind,
            desktopIndex: desktopIndex,
            frame: frame,
            zIndex: allocateZIndex(),
            urlString: urlString
        )
        windows.append(window)
        focusedWindowID = window.id
        return window
    }

    public func closeWindow(id: UUID) {
        windows.removeAll { $0.id == id }
        if focusedWindowID == id {
            focusedWindowID = windows
                .filter { !$0.isMinimized }
                .max(by: { $0.zIndex < $1.zIndex })?.id
        }
    }

    public func focusWindow(id: UUID) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        windows[index].zIndex = allocateZIndex()
        windows[index].isMinimized = false
        focusedWindowID = id
    }

    public func toggleMinimize(id: UUID) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        windows[index].isMinimized.toggle()
        if windows[index].isMinimized {
            if focusedWindowID == id {
                focusedWindowID = windows
                    .filter { !$0.isMinimized }
                    .max(by: { $0.zIndex < $1.zIndex })?.id
            }
        } else {
            windows[index].zIndex = allocateZIndex()
            focusedWindowID = id
        }
    }

    public func setSnap(id: UUID, mode: WindowSnapMode) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        let bounds = usableFrame
        var window = windows[index]
        if window.snapMode == .none && mode != .none {
            window.restoreFrame = window.frame
        }
        switch mode {
        case .none:
            window.frame = clampFrame(window.restoreFrame)
        case .leftHalf:
            window.frame = CGRect(x: bounds.minX, y: bounds.minY, width: bounds.width / 2 - 4, height: bounds.height)
        case .rightHalf:
            let half = bounds.width / 2 - 4
            window.frame = CGRect(x: bounds.midX + 4, y: bounds.minY, width: half, height: bounds.height)
        case .maximized:
            window.frame = bounds
        }
        window.snapMode = mode
        window.isMinimized = false
        window.zIndex = allocateZIndex()
        windows[index] = window
        focusedWindowID = id
    }

    public func toggleMaximize(id: UUID) {
        guard let window = windows.first(where: { $0.id == id }) else { return }
        setSnap(id: id, mode: window.snapMode == .maximized ? .none : .maximized)
    }

    public func moveWindow(id: UUID, by delta: CGSize) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        var frame = windows[index].frame
        frame.origin.x += delta.width
        frame.origin.y += delta.height
        windows[index].snapMode = .none
        windows[index].frame = clampOrigin(frame)
    }

    public func resizeWindow(id: UUID, to size: CGSize) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        var frame = windows[index].frame
        frame.size.width = max(minWindowSize.width, min(size.width, usableFrame.width))
        frame.size.height = max(minWindowSize.height, min(size.height, usableFrame.height))
        windows[index].snapMode = .none
        windows[index].frame = clampOrigin(frame)
    }

    public func updateTitle(id: UUID, title: String) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        windows[index].title = title
    }

    public func updateURL(id: UUID, urlString: String) {
        guard let index = windows.firstIndex(where: { $0.id == id }) else { return }
        windows[index].urlString = urlString
    }

    public func visibleWindows(on desktopIndex: Int) -> [DesktopWindow] {
        windows
            .filter { $0.desktopIndex == desktopIndex && !$0.isMinimized }
            .sorted { $0.zIndex < $1.zIndex }
    }

    public func allWindows(on desktopIndex: Int) -> [DesktopWindow] {
        windows
            .filter { $0.desktopIndex == desktopIndex }
            .sorted { $0.zIndex < $1.zIndex }
    }

    public func cycleFocus(on desktopIndex: Int) {
        let open = allWindows(on: desktopIndex)
        guard !open.isEmpty else { return }
        guard let currentID = focusedWindowID,
              let idx = open.firstIndex(where: { $0.id == currentID }) else {
            focusWindow(id: open[0].id)
            return
        }
        let next = open[(idx + 1) % open.count]
        focusWindow(id: next.id)
    }

    private func allocateZIndex() -> Int {
        defer { nextZIndex += 1 }
        return nextZIndex
    }

    private func clampFrame(_ frame: CGRect) -> CGRect {
        let bounds = usableFrame
        var result = frame
        result.size.width = max(minWindowSize.width, min(result.size.width, bounds.width))
        result.size.height = max(minWindowSize.height, min(result.size.height, bounds.height))
        return clampOrigin(result)
    }

    private func clampOrigin(_ frame: CGRect) -> CGRect {
        let bounds = usableFrame
        var result = frame
        result.origin.x = max(bounds.minX - result.width + 80, min(result.origin.x, bounds.maxX - 80))
        result.origin.y = max(bounds.minY, min(result.origin.y, bounds.maxY - 40))
        return result
    }
}
