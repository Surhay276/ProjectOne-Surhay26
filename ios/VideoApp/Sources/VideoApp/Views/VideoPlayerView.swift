import SwiftUI
import AVKit

struct VideoPlayerView: View {
    let video: Video
    @StateObject private var viewModel = VideoViewModel()
    @State private var player: AVPlayer?
    @State private var newComment = ""
    @State private var progressValue: Double = 0
    @State private var progressTimer: Timer?

    var body: some View {
        ZStack {
            Color(red: 0.07, green: 0.07, blue: 0.07).ignoresSafeArea()

            ScrollView {
                VStack(alignment: .leading, spacing: 0) {

                    // Video Player
                    if let player = player {
                        VideoPlayer(player: player)
                            .frame(height: 220)
                            .onDisappear { player.pause() }
                    } else {
                        Rectangle()
                            .fill(Color.black)
                            .frame(height: 220)
                            .overlay(ProgressView().tint(.purple))
                    }

                    // Progress bar
                    VStack(alignment: .leading, spacing: 4) {
                        ProgressView(value: progressValue, total: 1.0)
                            .tint(.purple)
                            .padding(.horizontal)

                        if let prog = viewModel.progress, prog.completed {
                            Label("Abgeschlossen", systemImage: "checkmark.circle.fill")
                                .foregroundColor(.green)
                                .font(.caption)
                                .padding(.horizontal)
                        }
                    }
                    .padding(.top, 8)

                    // Video info
                    VStack(alignment: .leading, spacing: 8) {
                        Text(video.title)
                            .font(.headline)
                            .foregroundColor(.white)
                        if let desc = video.description, !desc.isEmpty {
                            Text(desc)
                                .font(.subheadline)
                                .foregroundColor(.gray)
                        }
                    }
                    .padding()

                    Divider().background(Color(white: 0.2))

                    // Comments section
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Kommentare (\(viewModel.comments.count))")
                            .font(.headline)
                            .foregroundColor(.white)
                            .padding(.horizontal)
                            .padding(.top, 12)

                        ForEach(viewModel.comments) { comment in
                            CommentRow(comment: comment)
                        }

                        // Add comment input
                        HStack(spacing: 8) {
                            TextField("", text: $newComment)
                                .placeholder(when: newComment.isEmpty) {
                                    Text("Kommentar schreiben...").foregroundColor(.gray)
                                }
                                .padding(10)
                                .background(Color(white: 0.15))
                                .cornerRadius(20)
                                .foregroundColor(.white)

                            Button(action: {
                                Task {
                                    guard !newComment.isEmpty else { return }
                                    await viewModel.addComment(videoId: video.id, content: newComment)
                                    newComment = ""
                                }
                            }) {
                                Image(systemName: "paperplane.fill")
                                    .foregroundColor(.purple)
                                    .padding(10)
                                    .background(Color(white: 0.15))
                                    .clipShape(Circle())
                            }
                        }
                        .padding()
                    }
                }
            }
        }
        .navigationTitle(video.title)
        .navigationBarTitleDisplayMode(.inline)
        .task {
            await setupPlayer()
            await viewModel.loadComments(videoId: video.id)
            await viewModel.loadProgress(videoId: video.id)
            startProgressTracking()
        }
        .onDisappear {
            progressTimer?.invalidate()
            player?.pause()
        }
    }

    private func setupPlayer() async {
        guard let token = SessionManager.shared.token else { return }
        let streamURL = APIService.shared.streamURL(videoId: video.id)

        let headers = ["Authorization": "Bearer \(token)"]
        let asset = AVURLAsset(url: streamURL, options: ["AVURLAssetHTTPHeaderFieldsKey": headers])
        let item = AVPlayerItem(asset: asset)

        await MainActor.run {
            self.player = AVPlayer(playerItem: item)

            if let prog = viewModel.progress, prog.watchedSeconds > 0 {
                let seekTime = CMTime(seconds: Double(prog.watchedSeconds), preferredTimescale: 1)
                self.player?.seek(to: seekTime)
                self.progressValue = prog.completed
                    ? 1.0
                    : Double(prog.watchedSeconds) / max(1, Double(prog.watchedSeconds + 60))
            }

            self.player?.play()
        }
    }

    private func startProgressTracking() {
        progressTimer = Timer.scheduledTimer(withTimeInterval: 5.0, repeats: true) { _ in
            Task { await trackProgress() }
        }
    }

    private func trackProgress() async {
        guard let player = player,
              let item = player.currentItem,
              item.duration.isValid,
              !item.duration.isIndefinite else { return }

        let current = player.currentTime().seconds
        let total = item.duration.seconds
        let completed = total > 0 && current / total > 0.9

        await MainActor.run {
            progressValue = total > 0 ? current / total : 0
        }

        await viewModel.updateProgress(
            videoId: video.id,
            watchedSeconds: Int64(current),
            completed: completed
        )
    }
}

struct CommentRow: View {
    let comment: Comment

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(comment.username)
                .font(.caption)
                .fontWeight(.bold)
                .foregroundColor(.purple)
            Text(comment.content)
                .font(.subheadline)
                .foregroundColor(.white)
            Text(comment.createdAt.prefix(10))
                .font(.caption2)
                .foregroundColor(.gray)
        }
        .padding(.horizontal)
        .padding(.vertical, 6)
    }
}
