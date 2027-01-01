import SwiftUI
import WireDexCore

struct DesktopRootView: View {
    @ObservedObject var state: DesktopState
    @ObservedObject var windowManager: WindowManager
    @ObservedObject var desktops: VirtualDesktopManager
    @ObservedObject var cursor: CursorEngine

    init(state: DesktopState) {
        self.state = state
        self.windowManager = state.windowManager
        self.desktops = state.desktops
        self.cursor = state.cursor
    }

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .topLeading) {
                wallpaperLayer
                desktopIconsLayer
                    .padding(.top, 52)
                    .padding(.leading, 18)

                if state.showAnalogClock {
                    AnalogClockCard(lightMode: state.lightMode)
                        .frame(width: 132, height: 132)
                        .position(x: geo.size.width - 90, y: 120)
                }

                // Floating multi-window layer
                ForEach(windowManager.visibleWindows(on: desktops.activeIndex)) { win in
                    FloatingWindowView(window: win, state: state, windowManager: windowManager)
                }

                // Overlays
                if state.isMissionControlOpen {
                    missionControlOverlay(size: geo.size)
                }
                if state.isLaunchpadOpen {
                    launchpadOverlay(size: geo.size)
                }
                if state.isControlCenterOpen {
                    controlCenterOverlay(size: geo.size)
                }

                // Top Menu Bar
                topMenuBar
                    .frame(width: geo.size.width, height: 34)
                    .position(x: geo.size.width / 2, y: 17)

                // Floating Bottom Dock
                bottomDock
                    .padding(.horizontal, 16)
                    .padding(.bottom, 10)
                    .frame(width: geo.size.width, alignment: .bottom)
                    .position(x: geo.size.width / 2, y: geo.size.height - 34)

                // Software 60fps cursor
                if cursor.isVisible {
                    SoftwareCursorView(pressed: cursor.isPressed)
                        .position(cursor.position)
                        .allowsHitTesting(false)
                }
            }
            .onAppear {
                windowManager.canvasSize = geo.size
                cursor.updateBounds(geo.size)
            }
            .onChange(of: geo.size) { _, newSize in
                windowManager.canvasSize = newSize
                cursor.updateBounds(newSize)
            }
        }
        .ignoresSafeArea()
    }

    @ViewBuilder
    private var wallpaperLayer: some View {
        if state.lightMode {
            Color(hex: "#102023").ignoresSafeArea()
        } else {
            Image("DesktopWallpaper")
                .resizable()
                .scaledToFill()
                .overlay(
                    LinearGradient(
                        colors: [Color.black.opacity(0.42), Color.black.opacity(0.1), Color.black.opacity(0.48)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
                .ignoresSafeArea()
        }
    }

    private var topMenuBar: some View {
        HStack(spacing: 12) {
            Text("WireDex")
                .font(.system(size: 13, weight: .semibold))
                .foregroundColor(Color(hex: "#F8F0E3"))

            ForEach(desktops.desktops) { space in
                Button {
                    desktops.switchTo(index: space.id)
                } label: {
                    Text(space.name)
                        .font(.system(size: 11, weight: desktops.activeIndex == space.id ? .semibold : .regular))
                        .foregroundColor(desktops.activeIndex == space.id ? Color(hex: "#231E14") : Color(hex: "#D4D6CB"))
                        .padding(.horizontal, 9)
                        .padding(.vertical, 3)
                        .background(desktops.activeIndex == space.id ? Color(hex: "#F2CB8D") : Color.white.opacity(0.08))
                        .clipShape(Capsule())
                }
            }

            Button {
                desktops.addDesktop()
            } label: {
                Image(systemName: "plus")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundColor(Color(hex: "#D4D6CB"))
                    .padding(5)
                    .background(Color.white.opacity(0.08))
                    .clipShape(Circle())
            }

            Spacer()

            Button {
                state.toggleMissionControl()
            } label: {
                Label("Spaces", systemImage: "rectangle.3.group")
                    .font(.system(size: 11, weight: .medium))
                    .foregroundColor(Color(hex: "#F8F0E3"))
            }

            HStack(spacing: 5) {
                Image(systemName: state.isCharging ? "battery.100.bolt" : "battery.100")
                    .font(.system(size: 11))
                Text("\(state.batteryPercent)%")
                    .font(.system(size: 11, weight: .medium).monospacedDigit())
            }
            .foregroundColor(Color(hex: "#F8F0E3"))

            Text(Date.now, format: .dateTime.hour().minute())
                .font(.system(size: 12, weight: .semibold).monospacedDigit())
                .foregroundColor(Color(hex: "#F8F0E3"))
        }
        .padding(.horizontal, 16)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(hex: "#142224").opacity(state.lightMode ? 1.0 : 0.85))
    }

    private var desktopIconsLayer: some View {
        VStack(alignment: .leading, spacing: 14) {
            ForEach(AppletKind.allCases) { kind in
                Button {
                    state.openApplet(kind)
                } label: {
                    VStack(spacing: 6) {
                        Image(systemName: kind.systemImage)
                            .font(.system(size: 22))
                            .foregroundColor(Color(hex: "#231E14"))
                            .frame(width: 48, height: 48)
                            .background(Color(hex: "#F2CB8D").opacity(0.92))
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        Text(kind.displayName)
                            .font(.system(size: 11, weight: .medium))
                            .foregroundColor(Color(hex: "#F8F0E3"))
                            .shadow(color: .black.opacity(0.75), radius: 3, x: 0, y: 1)
                    }
                    .frame(width: 82)
                }
            }
        }
    }

    private var bottomDock: some View {
        HStack(spacing: 10) {
            Button {
                state.toggleLaunchpad()
            } label: {
                Image(systemName: "square.grid.2x2.fill")
                    .font(.system(size: 18))
                    .foregroundColor(Color(hex: "#231E14"))
                    .frame(width: 42, height: 42)
                    .background(Color(hex: "#F2CB8D"))
                    .clipShape(RoundedRectangle(cornerRadius: 13, style: .continuous))
            }

            Divider().frame(height: 28).background(Color.white.opacity(0.18))

            ForEach(AppletKind.allCases) { kind in
                let isOpen = windowManager.allWindows(on: desktops.activeIndex).contains { $0.kind == kind }
                Button {
                    if let existing = windowManager.allWindows(on: desktops.activeIndex).first(where: { $0.kind == kind }) {
                        windowManager.focusWindow(id: existing.id)
                    } else {
                        state.openApplet(kind)
                    }
                } label: {
                    VStack(spacing: 3) {
                        Image(systemName: kind.systemImage)
                            .font(.system(size: 18))
                            .foregroundColor(Color(hex: "#F8F0E3"))
                            .frame(width: 38, height: 38)
                            .background(Color.white.opacity(isOpen ? 0.16 : 0.08))
                            .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))
                        Circle()
                            .fill(isOpen ? Color(hex: "#F2CB8D") : Color.clear)
                            .frame(width: 4, height: 4)
                    }
                }
            }

            Spacer()

            Button {
                state.toggleControlCenter()
            } label: {
                Image(systemName: "gearshape.fill")
                    .font(.system(size: 16))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                    .frame(width: 38, height: 38)
                    .background(Color.white.opacity(0.1))
                    .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))
            }

            VStack(alignment: .trailing, spacing: 0) {
                Text(Date.now, format: .dateTime.hour().minute())
                    .font(.system(size: 12, weight: .semibold).monospacedDigit())
                    .foregroundColor(Color(hex: "#F8F0E3"))
                Text(Date.now, format: .dateTime.weekday(.abbreviated).month(.abbreviated).day())
                    .font(.system(size: 10))
                    .foregroundColor(Color(hex: "#D4D6CB"))
            }
            .padding(.trailing, 4)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(Color(hex: "#142224").opacity(state.lightMode ? 1.0 : 0.88))
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .stroke(Color(hex: "#D4CAB0").opacity(0.32), lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }

    private func launchpadOverlay(size: CGSize) -> some View {
        let filteredWebApps = WebAppCatalog.defaults.filter {
            state.launchpadQuery.isEmpty || $0.name.localizedCaseInsensitiveContains(state.launchpadQuery)
        }

        return VStack(alignment: .leading, spacing: 14) {
            TextField("Search apps & web apps", text: $state.launchpadQuery)
                .textFieldStyle(.plain)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(Color(hex: "#223537"))
                .foregroundColor(Color(hex: "#F8F0E3"))
                .clipShape(Capsule())

            Text("Built-in Applets")
                .font(.caption.weight(.semibold))
                .foregroundColor(Color(hex: "#F2CB8D"))

            HStack(spacing: 12) {
                ForEach(AppletKind.allCases) { kind in
                    Button {
                        state.openApplet(kind)
                    } label: {
                        VStack(spacing: 6) {
                            Image(systemName: kind.systemImage)
                                .font(.system(size: 20))
                                .foregroundColor(Color(hex: "#231E14"))
                                .frame(width: 44, height: 44)
                                .background(Color(hex: "#F2CB8D"))
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                            Text(kind.displayName)
                                .font(.caption2)
                                .foregroundColor(Color(hex: "#F8F0E3"))
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
            }

            Text("Desktop Web Apps")
                .font(.caption.weight(.semibold))
                .foregroundColor(Color(hex: "#F2CB8D"))

            LazyVGrid(columns: [GridItem(.adaptive(minimum: 84), spacing: 10)], spacing: 10) {
                ForEach(filteredWebApps) { item in
                    Button {
                        state.openWebApp(item)
                    } label: {
                        VStack(spacing: 6) {
                            Image(systemName: item.systemImage)
                                .font(.system(size: 18))
                                .foregroundColor(Color(hex: item.accentHex))
                                .frame(width: 42, height: 42)
                                .background(Color.white.opacity(0.08))
                                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                            Text(item.name)
                                .font(.caption2)
                                .foregroundColor(Color(hex: "#F8F0E3"))
                        }
                    }
                }
            }
        }
        .padding(18)
        .frame(width: min(680, size.width - 48))
        .background(Color(hex: "#152528").opacity(state.lightMode ? 1.0 : 0.94))
        .overlay(
            RoundedRectangle(cornerRadius: 22, style: .continuous)
                .stroke(Color(hex: "#D4CAB0").opacity(0.32), lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        .position(x: size.width / 2, y: size.height - 260)
    }

    private func missionControlOverlay(size: CGSize) -> some View {
        let open = windowManager.allWindows(on: desktops.activeIndex)
        return VStack(spacing: 16) {
            Text("Mission Control · \(desktops.desktops[desktops.activeIndex].name)")
                .font(.headline)
                .foregroundColor(Color(hex: "#F8F0E3"))
            if open.isEmpty {
                Text("No open windows on this desktop.")
                    .font(.callout)
                    .foregroundColor(Color(hex: "#D4D6CB"))
            } else {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 180), spacing: 14)], spacing: 14) {
                    ForEach(open) { win in
                        Button {
                            windowManager.focusWindow(id: win.id)
                            state.isMissionControlOpen = false
                        } label: {
                            VStack(spacing: 8) {
                                Image(systemName: win.kind.systemImage)
                                    .font(.system(size: 28))
                                    .foregroundColor(Color(hex: "#F2CB8D"))
                                Text(win.title)
                                    .font(.subheadline.weight(.medium))
                                    .foregroundColor(Color(hex: "#F8F0E3"))
                                if win.isMinimized {
                                    Text("Minimized")
                                        .font(.caption2)
                                        .foregroundColor(Color(hex: "#D4D6CB"))
                                }
                            }
                            .frame(maxWidth: .infinity, minHeight: 110)
                            .background(Color(hex: "#223537"))
                            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                        }
                    }
                }
            }
        }
        .padding(24)
        .frame(width: min(760, size.width - 60))
        .background(Color(hex: "#102023").opacity(0.95))
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        .position(x: size.width / 2, y: size.height / 2)
    }

    private func controlCenterOverlay(size: CGSize) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("Control Center")
                .font(.subheadline.weight(.semibold))
                .foregroundColor(Color(hex: "#F8F0E3"))

            Toggle("Analog clock", isOn: $state.showAnalogClock)
                .tint(Color(hex: "#F2CB8D"))
                .foregroundColor(Color(hex: "#F8F0E3"))

            Toggle("Light solid mode", isOn: $state.lightMode)
                .tint(Color(hex: "#F2CB8D"))
                .foregroundColor(Color(hex: "#F8F0E3"))

            Divider().background(Color.white.opacity(0.16))

            Text("Display: \(state.externalDisplayResolution)")
                .font(.caption)
                .foregroundColor(Color(hex: "#D4D6CB"))

            Text("Battery: \(state.batteryPercent)%")
                .font(.caption)
                .foregroundColor(Color(hex: "#D4D6CB"))
        }
        .padding(16)
        .frame(width: 280)
        .background(Color(hex: "#152528").opacity(state.lightMode ? 1.0 : 0.94))
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .stroke(Color(hex: "#D4CAB0").opacity(0.32), lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .position(x: size.width - 160, y: size.height - 178)
    }
}

struct AnalogClockCard: View {
    let lightMode: Bool

    var body: some View {
        TimelineView(.periodic(from: .now, by: 60)) { context in
            let comps = Calendar.current.dateComponents([.hour, .minute], from: context.date)
            let hour = Double(comps.hour ?? 0).truncatingRemainder(dividingBy: 12)
            let minute = Double(comps.minute ?? 0)
            let hourAngle = Angle.degrees((hour + minute / 60.0) * 30.0)
            let minuteAngle = Angle.degrees(minute * 6.0)

            ZStack {
                Circle()
                    .fill(lightMode ? Color(hex: "#172627") : Color(hex: "#142326").opacity(0.88))
                    .overlay(Circle().stroke(Color(hex: "#F2CB8D").opacity(0.55), lineWidth: 1.5))

                ForEach(0..<12, id: \.self) { tick in
                    Rectangle()
                        .fill(tick % 3 == 0 ? Color(hex: "#F8F0E3") : Color(hex: "#D4D6CB").opacity(0.55))
                        .frame(width: tick % 3 == 0 ? 2 : 1, height: tick % 3 == 0 ? 10 : 6)
                        .offset(y: -52)
                        .rotationEffect(.degrees(Double(tick) * 30))
                }

                Capsule()
                    .fill(Color(hex: "#F8F0E3"))
                    .frame(width: 4, height: 34)
                    .offset(y: -17)
                    .rotationEffect(hourAngle)

                Capsule()
                    .fill(Color(hex: "#F2CB8D"))
                    .frame(width: 2.5, height: 48)
                    .offset(y: -24)
                    .rotationEffect(minuteAngle)

                Circle()
                    .fill(Color(hex: "#F2CB8D"))
                    .frame(width: 8, height: 8)
            }
        }
    }
}
