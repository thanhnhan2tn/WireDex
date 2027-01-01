import UIKit
import SwiftUI

final class ExternalSceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(
        _ scene: UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIScene.ConnectionOptions
    ) {
        guard let windowScene = scene as? UIWindowScene else { return }
        let bounds = windowScene.coordinateSpace.bounds
        let state = DesktopState.shared
        state.setExternalConnected(true, size: bounds.size)

        let rootView = DesktopRootView(state: state)
        let hosting = UIHostingController(rootView: rootView)
        hosting.view.backgroundColor = UIColor(red: 0.06, green: 0.12, blue: 0.14, alpha: 1.0)

        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = hosting
        window.overrideUserInterfaceStyle = .dark
        window.makeKeyAndVisible()
        self.window = window
    }

    func sceneDidDisconnect(_ scene: UIScene) {
        Task { @MainActor in
            DesktopState.shared.setExternalConnected(false, size: .zero)
        }
    }
}
