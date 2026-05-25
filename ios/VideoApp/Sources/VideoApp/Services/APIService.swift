import Foundation

enum APIError: Error, LocalizedError {
    case networkError(Error)
    case decodingError(Error)
    case serverError(Int, String)
    case unauthorized

    var errorDescription: String? {
        switch self {
        case .networkError(let e): return e.localizedDescription
        case .decodingError(let e): return "Datenfehler: \(e.localizedDescription)"
        case .serverError(_, let msg): return msg
        case .unauthorized: return "Nicht autorisiert. Bitte neu anmelden."
        }
    }
}

class APIService {
    static let shared = APIService()
    private let baseURL: String

    private init() {
        baseURL = UserDefaults.standard.string(forKey: "baseURL") ?? "http://localhost:8080/api"
    }

    private func makeRequest(path: String, method: String = "GET", body: Data? = nil) -> URLRequest {
        var request = URLRequest(url: URL(string: "\(baseURL)\(path)")!)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if let token = SessionManager.shared.token {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        request.httpBody = body
        return request
    }

    private func perform<T: Decodable>(_ request: URLRequest) async throws -> T {
        let (data, response) = try await URLSession.shared.data(for: request)
        guard let httpResponse = response as? HTTPURLResponse else {
            throw APIError.networkError(URLError(.badServerResponse))
        }
        if httpResponse.statusCode == 401 {
            throw APIError.unauthorized
        }
        if httpResponse.statusCode >= 400 {
            let msg = String(data: data, encoding: .utf8) ?? "Serverfehler"
            throw APIError.serverError(httpResponse.statusCode, msg)
        }
        do {
            return try JSONDecoder().decode(T.self, from: data)
        } catch {
            throw APIError.decodingError(error)
        }
    }

    // MARK: - Auth

    func login(username: String, password: String) async throws -> LoginResponse {
        let body = try JSONEncoder().encode(LoginRequest(username: username, password: password))
        let req = makeRequest(path: "/auth/login", method: "POST", body: body)
        return try await perform(req)
    }

    // MARK: - Courses

    func getCourses() async throws -> [Course] {
        return try await perform(makeRequest(path: "/courses"))
    }

    func createCourse(title: String, description: String) async throws -> Course {
        let body = try JSONEncoder().encode(CourseRequest(title: title, description: description))
        return try await perform(makeRequest(path: "/courses", method: "POST", body: body))
    }

    func getVideos(courseId: Int64) async throws -> [Video] {
        return try await perform(makeRequest(path: "/courses/\(courseId)/videos"))
    }

    // MARK: - Videos

    func getVideo(id: Int64) async throws -> Video {
        return try await perform(makeRequest(path: "/videos/\(id)"))
    }

    func getComments(videoId: Int64) async throws -> [Comment] {
        return try await perform(makeRequest(path: "/videos/\(videoId)/comments"))
    }

    func addComment(videoId: Int64, content: String) async throws -> Comment {
        let body = try JSONEncoder().encode(CommentRequest(content: content))
        return try await perform(makeRequest(path: "/videos/\(videoId)/comments", method: "POST", body: body))
    }

    func getProgress(videoId: Int64) async throws -> VideoProgress {
        return try await perform(makeRequest(path: "/videos/\(videoId)/progress"))
    }

    func updateProgress(videoId: Int64, watchedSeconds: Int64, completed: Bool) async throws -> VideoProgress {
        let body = try JSONEncoder().encode(VideoProgress(watchedSeconds: watchedSeconds, completed: completed))
        return try await perform(makeRequest(path: "/videos/\(videoId)/progress", method: "PUT", body: body))
    }

    func streamURL(videoId: Int64) -> URL {
        return URL(string: "\(baseURL)/videos/\(videoId)/stream")!
    }

    // MARK: - Admin

    func getUsers() async throws -> [AppUser] {
        return try await perform(makeRequest(path: "/admin/users"))
    }

    func createUser(username: String, email: String, password: String, role: String) async throws -> AppUser {
        let body = try JSONEncoder().encode(CreateUserRequest(username: username, email: email, password: password, role: role))
        return try await perform(makeRequest(path: "/admin/users", method: "POST", body: body))
    }

    func deleteUser(id: Int64) async throws {
        let req = makeRequest(path: "/admin/users/\(id)", method: "DELETE")
        let (_, response) = try await URLSession.shared.data(for: req)
        guard let httpResponse = response as? HTTPURLResponse, httpResponse.statusCode < 400 else {
            throw APIError.serverError(500, "Fehler beim Löschen")
        }
    }

    func uploadVideo(courseId: Int64, title: String, description: String, videoData: Data, filename: String) async throws -> Video {
        let boundary = UUID().uuidString
        var req = URLRequest(url: URL(string: "\(baseURL)/videos")!)
        req.httpMethod = "POST"
        req.setValue("multipart/form-data; boundary=\(boundary)", forHTTPHeaderField: "Content-Type")
        if let token = SessionManager.shared.token {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }

        var body = Data()
        func append(_ string: String) { body.append(string.data(using: .utf8)!) }

        append("--\(boundary)\r\n")
        append("Content-Disposition: form-data; name=\"title\"\r\n\r\n")
        append("\(title)\r\n")

        append("--\(boundary)\r\n")
        append("Content-Disposition: form-data; name=\"description\"\r\n\r\n")
        append("\(description)\r\n")

        append("--\(boundary)\r\n")
        append("Content-Disposition: form-data; name=\"courseId\"\r\n\r\n")
        append("\(courseId)\r\n")

        append("--\(boundary)\r\n")
        append("Content-Disposition: form-data; name=\"file\"; filename=\"\(filename)\"\r\n")
        append("Content-Type: video/mp4\r\n\r\n")
        body.append(videoData)
        append("\r\n--\(boundary)--\r\n")

        req.httpBody = body
        return try await perform(req)
    }
}
