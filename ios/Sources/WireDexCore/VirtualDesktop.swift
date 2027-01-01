import Foundation

public struct VirtualDesktop: Identifiable, Equatable {
    public let id: Int
    public var name: String

    public init(id: Int, name: String) {
        self.id = id
        self.name = name
    }
}

public final class VirtualDesktopManager: ObservableObject {
    @Published public private(set) var desktops: [VirtualDesktop]
    @Published public var activeIndex: Int

    public init(count: Int = 2) {
        let safeCount = max(1, count)
        self.desktops = (0..<safeCount).map { VirtualDesktop(id: $0, name: "Desktop \($0 + 1)") }
        self.activeIndex = 0
    }

    public func switchTo(index: Int) {
        guard desktops.indices.contains(index) else { return }
        activeIndex = index
    }

    public func nextDesktop() {
        switchTo(index: (activeIndex + 1) % desktops.count)
    }

    public func previousDesktop() {
        switchTo(index: (activeIndex - 1 + desktops.count) % desktops.count)
    }

    @discardableResult
    public func addDesktop() -> VirtualDesktop {
        let nextID = (desktops.map(\.id).max() ?? -1) + 1
        let desktop = VirtualDesktop(id: nextID, name: "Desktop \(desktops.count + 1)")
        desktops.append(desktop)
        return desktop
    }
}
