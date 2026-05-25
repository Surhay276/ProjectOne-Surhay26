import SwiftUI

@main
struct VideoAppApp: App {
    @ObservedObject private var session = SessionManager.shared

    var body: some Scene {
        WindowGroup {
            Group {
                if session.isLoggedIn {
                    CourseListView()
                } else {
                    LoginView()
                }
            }
            .preferredColorScheme(.dark)
        }
    }
}
