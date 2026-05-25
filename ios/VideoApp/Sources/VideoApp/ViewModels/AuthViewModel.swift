import Foundation
import Combine

@MainActor
class AuthViewModel: ObservableObject {
    @Published var isLoading = false
    @Published var errorMessage: String?

    func login(username: String, password: String) async -> Bool {
        isLoading = true
        errorMessage = nil
        defer { isLoading = false }
        do {
            let response = try await APIService.shared.login(username: username, password: password)
            SessionManager.shared.save(response: response)
            return true
        } catch {
            errorMessage = error.localizedDescription
            return false
        }
    }
}
