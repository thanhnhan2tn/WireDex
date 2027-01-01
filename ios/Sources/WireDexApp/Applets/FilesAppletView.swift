import SwiftUI
import UniformTypeIdentifiers

struct FilesAppletView: View {
    @State private var pickedFiles: [URL] = []
    @State private var showPicker = false

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Local / iCloud / USB-C Files")
                    .font(.subheadline.weight(.semibold))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                Spacer()
                Button("Open File…") {
                    showPicker = true
                }
                .font(.caption.weight(.semibold))
                .foregroundColor(Color(hex: "#231E14"))
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(Color(hex: "#F2CB8D"))
                .clipShape(Capsule())
            }

            if pickedFiles.isEmpty {
                VStack(spacing: 8) {
                    Image(systemName: "externaldrive.connected.to.line.below")
                        .font(.system(size: 32))
                        .foregroundColor(Color(hex: "#F2CB8D").opacity(0.75))
                    Text("Access documents from Files, iCloud Drive, or USB-C drives.")
                        .font(.caption)
                        .foregroundColor(Color(hex: "#D4D6CB"))
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                List(pickedFiles, id: \.self) { url in
                    HStack {
                        Image(systemName: "doc.fill")
                            .foregroundColor(Color(hex: "#F2CB8D"))
                        Text(url.lastPathComponent)
                            .foregroundColor(Color(hex: "#F8F0E3"))
                    }
                    .listRowBackground(Color(hex: "#162629"))
                }
                .scrollContentBackground(.hidden)
            }
        }
        .padding(14)
        .sheet(isPresented: $showPicker) {
            DocumentPickerView { urls in
                pickedFiles.append(contentsOf: urls)
            }
        }
    }
}

struct DocumentPickerView: UIViewControllerRepresentable {
    let onPick: ([URL]) -> Void

    func makeUIViewController(context: Context) -> UIDocumentPickerViewController {
        let picker = UIDocumentPickerViewController(forOpeningContentTypes: [.item], asCopy: true)
        picker.allowsMultipleSelection = true
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIDocumentPickerViewController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(onPick: onPick)
    }

    final class Coordinator: NSObject, UIDocumentPickerDelegate {
        let onPick: ([URL]) -> Void
        init(onPick: @escaping ([URL]) -> Void) { self.onPick = onPick }

        func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
            onPick(urls)
        }
    }
}
