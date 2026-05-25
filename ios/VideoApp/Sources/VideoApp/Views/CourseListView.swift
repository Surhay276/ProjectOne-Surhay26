import SwiftUI

struct CourseListView: View {
    @StateObject private var viewModel = CourseViewModel()
    @ObservedObject private var session = SessionManager.shared
    @State private var showAddCourse = false

    var body: some View {
        NavigationStack {
            ZStack {
                Color(red: 0.07, green: 0.07, blue: 0.07).ignoresSafeArea()

                if viewModel.isLoading {
                    ProgressView().tint(.purple)
                } else if viewModel.courses.isEmpty {
                    VStack(spacing: 12) {
                        Image(systemName: "books.vertical")
                            .font(.system(size: 48))
                            .foregroundColor(.gray)
                        Text("Noch keine Kurse vorhanden")
                            .foregroundColor(.gray)
                    }
                } else {
                    List(viewModel.courses) { course in
                        NavigationLink(destination: VideoListView(course: course)) {
                            CourseCardView(course: course)
                        }
                        .listRowBackground(Color(white: 0.12))
                        .listRowSeparatorTint(Color(white: 0.2))
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                }
            }
            .navigationTitle("Meine Kurse")
            .navigationBarTitleDisplayMode(.large)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Menu {
                        if session.isAdmin {
                            Button("Kurs hinzufügen", systemImage: "plus") {
                                showAddCourse = true
                            }
                        }
                        Button("Abmelden", systemImage: "arrow.right.square", role: .destructive) {
                            session.logout()
                        }
                    } label: {
                        Image(systemName: "ellipsis.circle")
                            .foregroundColor(.purple)
                    }
                }
                if session.isAdmin {
                    ToolbarItem(placement: .navigationBarLeading) {
                        NavigationLink(destination: AdminView()) {
                            Image(systemName: "gear")
                                .foregroundColor(.purple)
                        }
                    }
                }
            }
            .refreshable {
                await viewModel.loadCourses()
            }
            .sheet(isPresented: $showAddCourse) {
                AddCourseSheet(viewModel: viewModel, isPresented: $showAddCourse)
            }
        }
        .task {
            await viewModel.loadCourses()
        }
        .preferredColorScheme(.dark)
    }
}

struct CourseCardView: View {
    let course: Course

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(course.title)
                .font(.headline)
                .foregroundColor(.white)
            if let desc = course.description, !desc.isEmpty {
                Text(desc)
                    .font(.subheadline)
                    .foregroundColor(.gray)
                    .lineLimit(2)
            }
            HStack {
                Image(systemName: "play.rectangle.fill")
                    .foregroundColor(.purple)
                    .font(.caption)
                Text("\(course.videoCount) Videos")
                    .font(.caption)
                    .foregroundColor(.purple)
            }
        }
        .padding(.vertical, 4)
    }
}

struct AddCourseSheet: View {
    @ObservedObject var viewModel: CourseViewModel
    @Binding var isPresented: Bool
    @State private var title = ""
    @State private var description = ""
    @State private var isLoading = false

    var body: some View {
        NavigationStack {
            Form {
                Section("Kursdetails") {
                    TextField("Titel", text: $title)
                    TextField("Beschreibung", text: $description)
                }
            }
            .navigationTitle("Neuer Kurs")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") { isPresented = false }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Erstellen") {
                        Task {
                            isLoading = true
                            await viewModel.createCourse(title: title, description: description)
                            isPresented = false
                        }
                    }
                    .disabled(title.isEmpty || isLoading)
                }
            }
        }
        .preferredColorScheme(.dark)
    }
}
