import SwiftUI
import WireDexCore

struct FloatingWindowView: View {
    let window: DesktopWindow
    @ObservedObject var state: DesktopState
    @ObservedObject var windowManager: WindowManager

    @State private var dragStart: CGSize = .zero
    @State private var resizeStart: CGSize = .zero

    private var isFocused: Bool {
        windowManager.focusedWindowID == window.id
    }

    var body: some View {
        VStack(spacing: 0) {
            titleBar
            Divider().background(Color.white.opacity(0.1))
            contentBody
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color(hex: "#0F1A1D"))
        }
        .frame(width: window.frame.width, height: window.frame.height)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(isFocused ? Color(hex: "#F2CB8D").opacity(0.65) : Color.white.opacity(0.16), lineWidth: 1)
        )
        .overlay(alignment: .bottomTrailing) {
            Image(systemName: "arrow.up.left.and.arrow.down.right")
                .font(.system(size: 9))
                .foregroundColor(Color.white.opacity(0.45))
                .padding(6)
                .gesture(
                    DragGesture()
                        .onChanged { value in
                            if resizeStart == .zero {
                                resizeStart = window.frame.size
                            }
                            windowManager.resizeWindow(
                                id: window.id,
                                to: CGSize(
                                    width: resizeStart.width + value.translation.width,
                                    height: resizeStart.height + value.translation.height
                                )
                            )
                        }
                        .onEnded { _ in resizeStart = .zero }
                )
        }
        .shadow(color: .black.opacity(isFocused ? 0.5 : 0.25), radius: isFocused ? 18 : 8, x: 0, y: 8)
        .position(x: window.frame.midX, y: window.frame.midY)
        .zIndex(Double(window.zIndex))
        .onTapGesture {
            windowManager.focusWindow(id: window.id)
        }
    }

    private var titleBar: some View {
        HStack(spacing: 8) {
            Image(systemName: window.kind.systemImage)
                .font(.system(size: 12))
                .foregroundColor(Color(hex: "#F2CB8D"))
            Text(window.title)
                .font(.system(size: 12, weight: .semibold))
                .foregroundColor(Color(hex: "#F8F0E3"))
                .lineLimit(1)

            Spacer()

            windowControl("rectangle.lefthalf.filled") {
                windowManager.setSnap(id: window.id, mode: .leftHalf)
            }
            windowControl("rectangle.righthalf.filled") {
                windowManager.setSnap(id: window.id, mode: .rightHalf)
            }
            windowControl("minus") {
                windowManager.toggleMinimize(id: window.id)
            }
            windowControl(window.snapMode == .maximized ? "arrow.down.right.and.arrow.up.left" : "arrow.up.left.and.arrow.down.right") {
                windowManager.toggleMaximize(id: window.id)
            }
            Button {
                windowManager.closeWindow(id: window.id)
            } label: {
                Image(systemName: "xmark")
                    .font(.system(size: 10, weight: .bold))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                    .frame(width: 24, height: 24)
                    .background(Color.red.opacity(0.65))
                    .clipShape(Circle())
            }
        }
        .padding(.horizontal, 10)
        .frame(height: 36)
        .background(Color(hex: "#162629"))
        .contentShape(Rectangle())
        .gesture(
            DragGesture()
                .onChanged { value in
                    windowManager.focusWindow(id: window.id)
                    let dx = value.translation.width - dragStart.width
                    let dy = value.translation.height - dragStart.height
                    dragStart = value.translation
                    windowManager.moveWindow(id: window.id, by: CGSize(width: dx, height: dy))
                }
                .onEnded { _ in dragStart = .zero }
        )
    }

    private func windowControl(_ icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 10, weight: .semibold))
                .foregroundColor(Color(hex: "#D4D6CB"))
                .frame(width: 24, height: 24)
                .background(Color.white.opacity(0.08))
                .clipShape(Circle())
        }
    }

    @ViewBuilder
    private var contentBody: some View {
        switch window.kind {
        case .browser:
            DesktopBrowserView(initialURL: window.urlString ?? "https://www.apple.com")
        case .files:
            FilesAppletView()
        case .notes:
            NotesEditorView(text: $state.notesText)
        case .media:
            MediaPdfViewerView()
        case .calculator:
            CalculatorWidgetView()
        }
    }
}
