import Foundation
import AVFoundation

@MainActor
class VideoViewModel: ObservableObject {
    @Published var videos: [Video] = []
    @Published var comments: [Comment] = []
    @Published var progress: VideoProgress?
    @Published var isLoading = false
    @Published var errorMessage: String?

    func loadVideos(courseId: Int64) async {
        isLoading = true
        defer { isLoading = false }
        do {
            videos = try await APIService.shared.getVideos(courseId: courseId)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func loadComments(videoId: Int64) async {
        do {
            comments = try await APIService.shared.getComments(videoId: videoId)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func addComment(videoId: Int64, content: String) async {
        do {
            let comment = try await APIService.shared.addComment(videoId: videoId, content: content)
            comments.append(comment)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func loadProgress(videoId: Int64) async {
        do {
            progress = try await APIService.shared.getProgress(videoId: videoId)
        } catch {
            // Progress might not exist yet — that's fine
        }
    }

    func updateProgress(videoId: Int64, watchedSeconds: Int64, completed: Bool) async {
        do {
            progress = try await APIService.shared.updateProgress(
                videoId: videoId,
                watchedSeconds: watchedSeconds,
                completed: completed
            )
        } catch { }
    }
}
