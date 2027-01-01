import Foundation

public struct WebAppItem: Identifiable, Equatable, Codable {
    public let id: String
    public let name: String
    public let urlString: String
    public let systemImage: String
    public let accentHex: String

    public init(id: String, name: String, urlString: String, systemImage: String, accentHex: String) {
        self.id = id
        self.name = name
        self.urlString = urlString
        self.systemImage = systemImage
        self.accentHex = accentHex
    }
}

public enum WebAppCatalog {
    public static let desktopUserAgent =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"

    public static let defaults: [WebAppItem] = [
        WebAppItem(id: "notion", name: "Notion", urlString: "https://www.notion.so", systemImage: "doc.text.fill", accentHex: "#E8E8E8"),
        WebAppItem(id: "docs", name: "Google Docs", urlString: "https://docs.google.com", systemImage: "doc.plaintext.fill", accentHex: "#4285F4"),
        WebAppItem(id: "vscode", name: "VS Code", urlString: "https://vscode.dev", systemImage: "chevron.left.forwardslash.chevron.right", accentHex: "#007ACC"),
        WebAppItem(id: "github", name: "GitHub", urlString: "https://github.com", systemImage: "terminal.fill", accentHex: "#F0F6FC"),
        WebAppItem(id: "chatgpt", name: "ChatGPT", urlString: "https://chatgpt.com", systemImage: "sparkles", accentHex: "#10A37F"),
        WebAppItem(id: "figma", name: "Figma", urlString: "https://www.figma.com", systemImage: "paintpalette.fill", accentHex: "#A259FF"),
        WebAppItem(id: "youtube", name: "YouTube", urlString: "https://www.youtube.com", systemImage: "play.rectangle.fill", accentHex: "#FF0000")
    ]
}
