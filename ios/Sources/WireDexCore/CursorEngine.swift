import Foundation
import CoreGraphics

public final class CursorEngine: ObservableObject {
    @Published public private(set) var position: CGPoint
    @Published public var isVisible: Bool = true
    @Published public var isPressed: Bool = false

    public var bounds: CGSize
    public var sensitivity: CGFloat

    public init(
        bounds: CGSize = CGSize(width: 1920, height: 1080),
        sensitivity: CGFloat = 1.25
    ) {
        self.bounds = bounds
        self.sensitivity = sensitivity
        self.position = CGPoint(x: bounds.width / 2, y: bounds.height / 2)
    }

    public func updateBounds(_ newBounds: CGSize) {
        guard newBounds.width > 0, newBounds.height > 0 else { return }
        bounds = newBounds
        position = clamp(position)
    }

    public func move(deltaX: CGFloat, deltaY: CGFloat) {
        let speed = hypot(deltaX, deltaY)
        let accel = speed > 18 ? 1.35 : (speed > 8 ? 1.12 : 1.0)
        let next = CGPoint(
            x: position.x + deltaX * sensitivity * accel,
            y: position.y + deltaY * sensitivity * accel
        )
        position = clamp(next)
    }

    public func setPosition(_ point: CGPoint) {
        position = clamp(point)
    }

    public func hitTest(point: CGPoint? = nil, in windows: [DesktopWindow]) -> DesktopWindow? {
        let target = point ?? position
        return windows
            .filter { !$0.isMinimized }
            .sorted { $0.zIndex > $1.zIndex }
            .first { $0.frame.contains(target) }
    }

    private func clamp(_ point: CGPoint) -> CGPoint {
        CGPoint(
            x: max(0, min(point.x, max(0, bounds.width - 1))),
            y: max(0, min(point.y, max(0, bounds.height - 1)))
        )
    }
}
