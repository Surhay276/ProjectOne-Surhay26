import Foundation

@MainActor
class CourseViewModel: ObservableObject {
    @Published var courses: [Course] = []
    @Published var isLoading = false
    @Published var errorMessage: String?

    func loadCourses() async {
        isLoading = true
        defer { isLoading = false }
        do {
            courses = try await APIService.shared.getCourses()
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func createCourse(title: String, description: String) async {
        do {
            let course = try await APIService.shared.createCourse(title: title, description: description)
            courses.append(course)
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
