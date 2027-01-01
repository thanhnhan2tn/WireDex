import XCTest
import CoreGraphics
@testable import WireDexCore

final class WireDexCoreTests: XCTestCase {
    func testOpenAndFocusWindowZOrder() {
        let manager = WindowManager(canvasSize: CGSize(width: 1920, height: 1080))
        let first = manager.openWindow(kind: .browser, desktopIndex: 0)
        let second = manager.openWindow(kind: .notes, desktopIndex: 0)

        XCTAssertEqual(manager.focusedWindowID, second.id)
        XCTAssertGreaterThan(second.zIndex, first.zIndex)

        manager.focusWindow(id: first.id)
        XCTAssertEqual(manager.focusedWindowID, first.id)
        let visible = manager.visibleWindows(on: 0)
        XCTAssertEqual(visible.last?.id, first.id)
    }

    func testSnapLeftRightAndMaximizeRestore() {
        let manager = WindowManager(canvasSize: CGSize(width: 1920, height: 1080))
        let win = manager.openWindow(kind: .notes, desktopIndex: 0)
        let originalFrame = win.frame

        manager.setSnap(id: win.id, mode: .leftHalf)
        let leftFrame = manager.windows[0].frame
        XCTAssertEqual(leftFrame.minX, manager.usableFrame.minX, accuracy: 0.5)
        XCTAssertEqual(leftFrame.width, manager.usableFrame.width / 2 - 4, accuracy: 0.5)

        manager.setSnap(id: win.id, mode: .rightHalf)
        let rightFrame = manager.windows[0].frame
        XCTAssertGreaterThan(rightFrame.minX, manager.usableFrame.midX)

        manager.toggleMaximize(id: win.id)
        XCTAssertEqual(manager.windows[0].frame, manager.usableFrame)

        manager.toggleMaximize(id: win.id)
        XCTAssertEqual(manager.windows[0].snapMode, .none)
        XCTAssertEqual(manager.windows[0].frame.size, originalFrame.size)
    }

    func testMinimizeAndCloseUpdateFocus() {
        let manager = WindowManager(canvasSize: CGSize(width: 1920, height: 1080))
        let a = manager.openWindow(kind: .files, desktopIndex: 0)
        let b = manager.openWindow(kind: .calculator, desktopIndex: 0)

        manager.toggleMinimize(id: b.id)
        XCTAssertEqual(manager.focusedWindowID, a.id)
        XCTAssertEqual(manager.visibleWindows(on: 0).count, 1)

        manager.toggleMinimize(id: b.id)
        XCTAssertEqual(manager.focusedWindowID, b.id)

        manager.closeWindow(id: b.id)
        XCTAssertEqual(manager.windows.count, 1)
        XCTAssertEqual(manager.focusedWindowID, a.id)
    }

    func testMoveAndResizeStayWithinBounds() {
        let manager = WindowManager(canvasSize: CGSize(width: 1280, height: 720))
        let win = manager.openWindow(kind: .calculator, desktopIndex: 0)

        manager.moveWindow(id: win.id, by: CGSize(width: -5000, height: -5000))
        XCTAssertGreaterThanOrEqual(manager.windows[0].frame.minY, manager.usableFrame.minY)

        manager.resizeWindow(id: win.id, to: CGSize(width: 50, height: 50))
        XCTAssertEqual(manager.windows[0].frame.width, manager.minWindowSize.width)
        XCTAssertEqual(manager.windows[0].frame.height, manager.minWindowSize.height)
    }

    func testVirtualDesktopSwitchingAndCreation() {
        let spaces = VirtualDesktopManager(count: 2)
        XCTAssertEqual(spaces.activeIndex, 0)
        spaces.nextDesktop()
        XCTAssertEqual(spaces.activeIndex, 1)
        spaces.nextDesktop()
        XCTAssertEqual(spaces.activeIndex, 0)
        let added = spaces.addDesktop()
        XCTAssertEqual(spaces.desktops.count, 3)
        XCTAssertEqual(added.id, 2)
    }

    func testCursorClampingAndHitTesting() {
        let cursor = CursorEngine(bounds: CGSize(width: 1920, height: 1080), sensitivity: 1.0)
        cursor.move(deltaX: 5000, deltaY: -5000)
        XCTAssertEqual(cursor.position.x, 1919)
        XCTAssertEqual(cursor.position.y, 0)

        let manager = WindowManager(canvasSize: CGSize(width: 1920, height: 1080))
        let win = manager.openWindow(kind: .notes, desktopIndex: 0)
        let center = CGPoint(x: win.frame.midX, y: win.frame.midY)
        XCTAssertEqual(cursor.hitTest(point: center, in: manager.windows)?.id, win.id)
    }

    func testWebAppCatalogHasDefaults() {
        XCTAssertFalse(WebAppCatalog.defaults.isEmpty)
        XCTAssertTrue(WebAppCatalog.desktopUserAgent.contains("Macintosh"))
    }
}
