import SwiftUI

struct SoftwareCursorView: View {
    let pressed: Bool

    var body: some View {
        Image(systemName: "cursorarrow")
            .font(.system(size: pressed ? 19 : 21, weight: .medium))
            .foregroundStyle(.white, .black)
            .shadow(color: .black.opacity(0.65), radius: 2, x: 1, y: 1)
            .offset(x: 6, y: 8)
    }
}
