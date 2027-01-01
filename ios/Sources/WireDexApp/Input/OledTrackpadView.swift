import SwiftUI
import WireDexCore

struct OledTrackpadView: View {
    @ObservedObject var state: DesktopState
    @State private var lastDrag: CGPoint?
    @State private var showPreview = false

    var body: some View {
        ZStack {
            // Pure black background saves OLED battery while keeping iPhone awake
            Color.black.ignoresSafeArea()

            VStack(spacing: 14) {
                headerBar

                if showPreview || !state.isExternalDisplayConnected {
                    statusBanner
                }

                // Multi-touch OLED trackpad area
                GeometryReader { _ in
                    RoundedRectangle(cornerRadius: 26, style: .continuous)
                        .fill(Color(white: 0.04))
                        .overlay(
                            RoundedRectangle(cornerRadius: 26, style: .continuous)
                                .stroke(Color(hex: "#F2CB8D").opacity(0.28), lineWidth: 1)
                        )
                        .overlay(
                            VStack(spacing: 8) {
                                Image(systemName: "cursorarrow.motionlines")
                                    .font(.system(size: 26, weight: .light))
                                    .foregroundColor(Color(hex: "#F2CB8D").opacity(0.55))
                                Text("OLED Trackpad")
                                    .font(.callout.weight(.medium))
                                    .foregroundColor(Color(white: 0.55))
                                Text("1 finger: move / tap · 2 fingers: scroll / right-click")
                                    .font(.caption2)
                                    .foregroundColor(Color(white: 0.36))
                            }
                            .allowsHitTesting(false)
                        )
                        .contentShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
                        .gesture(
                            DragGesture(minimumDistance: 0)
                                .onChanged { value in
                                    state.cursor.isVisible = true
                                    if let last = lastDrag {
                                        state.cursor.move(
                                            deltaX: value.location.x - last.x,
                                            deltaY: value.location.y - last.y
                                        )
                                    }
                                    lastDrag = value.location
                                }
                                .onEnded { value in
                                    let dist = hypot(value.translation.width, value.translation.height)
                                    if dist < 6 {
                                        state.handleCursorClick()
                                    }
                                    lastDrag = nil
                                }
                        )
                        .simultaneousGesture(
                            TapGesture(count: 2).onEnded {
                                state.handleCursorRightClick()
                            }
                        )
                }

                quickBar
            }
            .padding(16)
        }
        .statusBarHidden(state.isExternalDisplayConnected)
    }

    private var headerBar: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text("WireDex")
                    .font(.headline.weight(.semibold))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                HStack(spacing: 6) {
                    Circle()
                        .fill(state.isExternalDisplayConnected ? Color.green : Color(hex: "#F2CB8D"))
                        .frame(width: 7, height: 7)
                    Text(state.isExternalDisplayConnected
                         ? "External Display · \(state.externalDisplayResolution)"
                         : "Connect USB-C Monitor (iPhone 15+)")
                        .font(.caption)
                        .foregroundColor(Color(white: 0.65))
                }
            }
            Spacer()
            Button {
                showPreview.toggle()
            } label: {
                Image(systemName: showPreview ? "rectangle.fill" : "rectangle.on.rectangle")
                    .font(.system(size: 15, weight: .medium))
                    .foregroundColor(Color(hex: "#F2CB8D"))
                    .frame(width: 36, height: 36)
                    .background(Color(white: 0.12))
                    .clipShape(Circle())
            }
        }
    }

    private var statusBanner: some View {
        HStack(spacing: 12) {
            Image(systemName: "cable.connector")
                .foregroundColor(Color(hex: "#F2CB8D"))
            VStack(alignment: .leading, spacing: 2) {
                Text(state.isExternalDisplayConnected ? "Desktop Active" : "Ready for USB-C Display")
                    .font(.subheadline.weight(.medium))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                Text(state.lastActionLabel)
                    .font(.caption)
                    .foregroundColor(Color(white: 0.6))
            }
            Spacer()
            Text("\(state.batteryPercent)%")
                .font(.caption.monospacedDigit().weight(.medium))
                .foregroundColor(Color(hex: "#F2CB8D"))
        }
        .padding(12)
        .background(Color(white: 0.09))
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }

    private var quickBar: some View {
        HStack(spacing: 10) {
            quickButton("square.grid.2x2.fill", "Apps") { state.toggleLaunchpad() }
            quickButton("globe", "Browser") { state.openApplet(.browser) }
            quickButton("note.text", "Notes") { state.openApplet(.notes) }
            quickButton("folder.fill", "Files") { state.openApplet(.files) }
            quickButton("rectangle.3.group", "Spaces") { state.toggleMissionControl() }
            quickButton("slider.horizontal.3", "Controls") { state.toggleControlCenter() }
        }
    }

    private func quickButton(_ icon: String, _ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 4) {
                Image(systemName: icon)
                    .font(.system(size: 16))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                Text(title)
                    .font(.system(size: 10, weight: .medium))
                    .foregroundColor(Color(white: 0.62))
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(Color(white: 0.1))
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
    }
}

extension Color {
    init(hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var int: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&int)
        let r = Double((int >> 16) & 0xFF) / 255.0
        let g = Double((int >> 8) & 0xFF) / 255.0
        let b = Double(int & 0xFF) / 255.0
        self.init(red: r, green: g, blue: b)
    }
}
