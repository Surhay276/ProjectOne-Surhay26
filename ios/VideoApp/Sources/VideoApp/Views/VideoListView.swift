import SwiftUI
import UniformTypeIdentifiers
import PhotosUI

struct VideoListView: View {
    let course: Course
    @StateObject private var viewModel = VideoViewModel()
    @ObservedObject private var session = SessionManager.shared
    @State private var showUpload = false

    var body: some View {
        ZStack {
            Color(red: 0.07, green: 0.07, blue: 0.07).ignoresSafeArea()

            if viewModel.isLoading {
                ProgressView().tint(.purple)
            } else if viewModel.videos.isEmpty {
                VStack(spacing: 12) {
                    Image(systemName: "video.slash")
                        .font(.system(size: 48))
                        .foregroundColor(.gray)
                    Text("Noch keine Videos in diesem Kurs")
                        .foregroundColor(.gray)
                }
            } else {
                List(viewModel.videos) { video in
                    NavigationLink(destination: VideoPlayerView(video: video)) {
                        VideoCardView(video: video)
                    }
                    .listRowBackground(Color(white: 0.12))
                    .listRowSeparatorTint(Color(white: 0.2))
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
            }
        }
        .navigationTitle(course.title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if session.isAdmin {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(action: { showUpload = true }) {
                        Image(systemName: "plus.circle.fill")
                            .foregroundColor(.purple)
                    }
                }
            }
        }
        .sheet(isPresented: $showUpload) {
            UploadVideoSheet(courseId: course.id, viewModel: viewModel, isPresented: $showUpload)
        }
        .task {
            await viewModel.loadVideos(courseId: course.id)
        }
    }
}

struct VideoCardView: View {
    let video: Video

    var fileSizeFormatted: String {
        guard let size = video.fileSize else { return "" }
        let mb = Double(size) / 1_000_000
        if mb < 1000 { return String(format: "%.1f MB", mb) }
        return String(format: "%.1f GB", mb / 1000)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Image(systemName: "play.fill")
                    .foregroundColor(.purple)
                    .font(.caption)
                Text(video.title)
                    .font(.headline)
                    .foregroundColor(.white)
            }
            if let desc = video.description, !desc.isEmpty {
                Text(desc)
                    .font(.subheadline)
                    .foregroundColor(.gray)
                    .lineLimit(2)
            }
            if video.fileSize != nil {
                Text(fileSizeFormatted)
                    .font(.caption)
                    .foregroundColor(.gray)
            }
        }
        .padding(.vertical, 4)
    }
}

struct UploadVideoSheet: View {
    let courseId: Int64
    @ObservedObject var viewModel: VideoViewModel
    @Binding var isPresented: Bool
    @State private var title = ""
    @State private var description = ""
    @State private var selectedItem: PhotosPickerItem?
    @State private var isUploading = false
    @State private var errorMsg: String?

    var body: some View {
        NavigationStack {
            Form {
                Section("Videodetails") {
                    TextField("Titel", text: $title)
                    TextField("Beschreibung (optional)", text: $description)
                }
                Section("Video auswählen") {
                    PhotosPicker(selection: $selectedItem, matching: .videos) {
                        Label(
                            selectedItem == nil ? "Video aus Bibliothek" : "Video ausgewaehlt",
                            systemImage: "video.badge.plus"
                        )
                        .foregroundColor(.purple)
                    }
                }
                if let err = errorMsg {
                    Section {
                        Text(err).foregroundColor(.red).font(.caption)
                    }
                }
            }
            .navigationTitle("Video hochladen")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") { isPresented = false }
                }
                ToolbarItem(placement: .confirmationAction) {
                    if isUploading {
                        ProgressView().tint(.purple)
                    } else {
                        Button("Hochladen") {
                            Task { await upload() }
                        }
                        .disabled(title.isEmpty || selectedItem == nil)
                    }
                }
            }
        }
        .preferredColorScheme(.dark)
    }

    private func upload() async {
        guard let item = selectedItem else { return }
        isUploading = true
        errorMsg = nil
        do {
            guard let data = try await item.loadTransferable(type: Data.self) else {
                errorMsg = "Video konnte nicht geladen werden"
                isUploading = false
                return
            }
            _ = try await APIService.shared.uploadVideo(
                courseId: courseId,
                title: title,
                description: description,
                videoData: data,
                filename: "\(title).mp4"
            )
            await viewModel.loadVideos(courseId: courseId)
            isPresented = false
        } catch {
            errorMsg = error.localizedDescription
        }
        isUploading = false
    }
}
