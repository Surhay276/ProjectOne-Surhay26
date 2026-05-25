import Foundation

struct LoginRequest: Codable {
    let username: String
    let password: String
}

struct LoginResponse: Codable {
    let token: String
    let role: String
    let userId: Int64
    let username: String
}

struct Course: Codable, Identifiable {
    let id: Int64
    let title: String
    let description: String?
    let videoCount: Int
    let createdAt: String?
}

struct Video: Codable, Identifiable {
    let id: Int64
    let title: String
    let description: String?
    let courseId: Int64
    let courseName: String?
    let fileSize: Int64?
    let contentType: String?
    let uploadedAt: String?
}

struct Comment: Codable, Identifiable {
    let id: Int64
    let content: String
    let username: String
    let createdAt: String
}

struct VideoProgress: Codable {
    var watchedSeconds: Int64
    var completed: Bool
}

struct AppUser: Codable, Identifiable {
    let id: Int64
    let username: String
    let email: String
    let role: String
    let createdAt: String?
}

struct CourseRequest: Codable {
    let title: String
    let description: String
}

struct CommentRequest: Codable {
    let content: String
}

struct CreateUserRequest: Codable {
    let username: String
    let email: String
    let password: String
    let role: String
}
