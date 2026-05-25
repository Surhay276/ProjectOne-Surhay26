import Foundation

class SessionManager: ObservableObject {
    static let shared = SessionManager()

    @Published var isLoggedIn: Bool = false
    @Published var isAdmin: Bool = false
    @Published var username: String = ""

    private let defaults = UserDefaults.standard

    private init() {
        isLoggedIn = token != nil
        isAdmin = role == "ADMIN"
        username = defaults.string(forKey: "username") ?? ""
    }

    var token: String? {
        get { defaults.string(forKey: "token") }
        set {
            defaults.set(newValue, forKey: "token")
            isLoggedIn = newValue != nil
        }
    }

    var role: String? {
        get { defaults.string(forKey: "role") }
        set {
            defaults.set(newValue, forKey: "role")
            isAdmin = newValue == "ADMIN"
        }
    }

    var userId: Int64 {
        get { Int64(defaults.integer(forKey: "userId")) }
        set { defaults.set(newValue, forKey: "userId") }
    }

    func save(response: LoginResponse) {
        token = response.token
        role = response.role
        userId = response.userId
        defaults.set(response.username, forKey: "username")
        username = response.username
        isLoggedIn = true
        isAdmin = response.role == "ADMIN"
    }

    func logout() {
        token = nil
        role = nil
        userId = 0
        defaults.removeObject(forKey: "username")
        username = ""
        isLoggedIn = false
        isAdmin = false
    }
}
