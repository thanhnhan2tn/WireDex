import SwiftUI

struct NotesEditorView: View {
    @Binding var text: String

    var body: some View {
        TextEditor(text: $text)
            .font(.system(size: 14, design: .monospaced))
            .foregroundColor(Color(hex: "#F8F0E3"))
            .scrollContentBackground(.hidden)
            .padding(12)
            .background(Color(hex: "#0F1A1D"))
    }
}
