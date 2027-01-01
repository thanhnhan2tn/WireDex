import Foundation
import GameController

final class HardwareInputManager {
    static let shared = HardwareInputManager()

    private var started = false

    private init() {}

    func start() {
        guard !started else { return }
        started = true

        NotificationCenter.default.addObserver(
            self,
            selector: #selector(mouseDidConnect(_:)),
            name: .GCMouseDidConnect,
            object: nil
        )
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(keyboardDidConnect(_:)),
            name: .GCKeyboardDidConnect,
            object: nil
        )

        for mouse in GCMouse.mice() {
            attach(mouse: mouse)
        }
        if let keyboard = GCKeyboard.coalesced {
            attach(keyboard: keyboard)
        }
    }

    @objc private func mouseDidConnect(_ notification: Notification) {
        if let mouse = notification.object as? GCMouse {
            attach(mouse: mouse)
        }
    }

    @objc private func keyboardDidConnect(_ notification: Notification) {
        if let keyboard = notification.object as? GCKeyboard {
            attach(keyboard: keyboard)
        }
    }

    private func attach(mouse: GCMouse) {
        guard let input = mouse.mouseInput else { return }
        input.mouseMovedHandler = { _, deltaX, deltaY in
            Task { @MainActor in
                DesktopState.shared.cursor.isVisible = true
                DesktopState.shared.cursor.move(deltaX: CGFloat(deltaX), deltaY: CGFloat(-deltaY))
            }
        }
        input.leftButton.pressedChangedHandler = { _, _, pressed in
            Task { @MainActor in
                DesktopState.shared.cursor.isPressed = pressed
                if pressed {
                    DesktopState.shared.handleCursorClick()
                }
            }
        }
        input.rightButton?.pressedChangedHandler = { _, _, pressed in
            if pressed {
                Task { @MainActor in
                    DesktopState.shared.handleCursorRightClick()
                }
            }
        }
        input.scroll.valueChangedHandler = { _, xValue, yValue in
            Task { @MainActor in
                DesktopState.shared.pendingScrollDelta = CGSize(
                    width: CGFloat(xValue) * 18,
                    height: CGFloat(yValue) * 18
                )
            }
        }
    }

    private func attach(keyboard: GCKeyboard) {
        guard let input = keyboard.keyboardInput else { return }
        input.keyChangedHandler = { kb, _, keyCode, pressed in
            guard pressed else { return }
            let cmd = kb.button(forKeyCode: .leftGUI)?.isPressed == true
                || kb.button(forKeyCode: .rightGUI)?.isPressed == true

            Task { @MainActor in
                let state = DesktopState.shared
                if cmd && keyCode == .spacebar {
                    state.toggleLaunchpad()
                } else if cmd && keyCode == .keyW {
                    state.closeFocusedWindow()
                } else if cmd && keyCode == .keyN {
                    state.openApplet(.notes)
                } else if cmd && keyCode == .tab {
                    state.windowManager.cycleFocus(on: state.desktops.activeIndex)
                } else if keyCode == .escape {
                    state.isLaunchpadOpen = false
                    state.isMissionControlOpen = false
                    state.isControlCenterOpen = false
                }
            }
        }
    }
}
