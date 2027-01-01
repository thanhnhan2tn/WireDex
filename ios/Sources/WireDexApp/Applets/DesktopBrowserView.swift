import SwiftUI
import WebKit
import WireDexCore

struct DesktopBrowserView: View {
    @State private var urlText: String
    @State private var loadedURL: URL?

    init(initialURL: String) {
        _urlText = State(initialValue: initialURL)
        _loadedURL = State(initialValue: URL(string: initialURL))
    }

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 8) {
                TextField("https://", text: $urlText)
                    .textFieldStyle(.plain)
                    .font(.system(size: 13))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(Color(hex: "#223537"))
                    .clipShape(Capsule())
                    .onSubmit(navigate)
                Button("Go", action: navigate)
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundColor(Color(hex: "#231E14"))
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(Color(hex: "#F2CB8D"))
                    .clipShape(Capsule())
            }
            .padding(8)
            .background(Color(hex: "#132022"))

            if let url = loadedURL {
                DesktopWebViewRepresentable(url: url)
            } else {
                Spacer()
                Text("Enter a URL to browse in Desktop mode.")
                    .foregroundColor(Color(hex: "#D4D6CB"))
                Spacer()
            }
        }
    }

    private func navigate() {
        var candidate = urlText.trimmingCharacters(in: .whitespacesAndNewlines)
        if !candidate.hasPrefix("http://") && !candidate.hasPrefix("https://") {
            candidate = "https://\(candidate)"
        }
        urlText = candidate
        loadedURL = URL(string: candidate)
    }
}

struct DesktopWebViewRepresentable: UIViewRepresentable {
    let url: URL

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        let webView = WKWebView(frame: .zero, configuration: config)
        webView.customUserAgent = WebAppCatalog.desktopUserAgent
        webView.load(URLRequest(url: url))
        return webView
    }

    func updateUIView(_ uiView: WKWebView, context: Context) {
        if uiView.url != url {
            uiView.load(URLRequest(url: url))
        }
    }
}
