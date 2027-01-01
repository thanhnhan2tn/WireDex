import UIKit
import SwiftUI

final class MainSceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(
        _ scene: UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIScene.ConnectionOptions
    ) {
        guard let windowScene = scene as? UIWindowScene else { return }
        let rootView = OledTrackpadView(state: DesktopState.shared)
        let hosting = UIHostingController(rootView: rootView)
        hosting.view.backgroundColor = .black

        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = hosting
        window.overrideUserInterfaceStyle = .dark
        window.makeKeyAndVisible()
        self.window = window
    }
}
