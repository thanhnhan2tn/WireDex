import SwiftUI
import PDFKit
import UniformTypeIdentifiers

struct MediaPdfViewerView: View {
    @State private var selectedURL: URL?
    @State private var showPicker = false

    var body: some View {
        VStack(spacing: 10) {
            HStack {
                Text(selectedURL?.lastPathComponent ?? "PDF & Image Viewer")
                    .font(.caption.weight(.semibold))
                    .foregroundColor(Color(hex: "#F8F0E3"))
                Spacer()
                Button("Choose…") { showPicker = true }
                    .font(.caption.weight(.semibold))
                    .foregroundColor(Color(hex: "#231E14"))
                    .padding(.horizontal, 12)
                    .padding(.vertical, 5)
                    .background(Color(hex: "#F2CB8D"))
                    .clipShape(Capsule())
            }
            .padding(.horizontal, 12)
            .padding(.top, 10)

            if let url = selectedURL {
                if url.pathExtension.lowercased() == "pdf" {
                    PDFKitRepresentable(url: url)
                } else if let data = try? Data(contentsOf: url), let image = UIImage(data: data) {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFit()
                        .padding(12)
                } else {
                    Spacer()
                    Text("Preview not available for this file type.")
                        .foregroundColor(Color(hex: "#D4D6CB"))
                    Spacer()
                }
            } else {
                Spacer()
                Image(systemName: "doc.richtext")
                    .font(.system(size: 36))
                    .foregroundColor(Color(hex: "#F2CB8D").opacity(0.7))
                Text("Open a PDF or image to view it in a floating window.")
                    .font(.caption)
                    .foregroundColor(Color(hex: "#D4D6CB"))
                Spacer()
            }
        }
        .sheet(isPresented: $showPicker) {
            DocumentPickerView { urls in
                selectedURL = urls.first
            }
        }
    }
}

struct PDFKitRepresentable: UIViewRepresentable {
    let url: URL

    func makeUIView(context: Context) -> PDFView {
        let view = PDFView()
        view.autoScales = true
        view.document = PDFDocument(url: url)
        return view
    }

    func updateUIView(_ uiView: PDFView, context: Context) {
        uiView.document = PDFDocument(url: url)
    }
}
