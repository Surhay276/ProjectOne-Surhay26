import SwiftUI

struct AdminView: View {
    @StateObject private var viewModel = AdminViewModel()
    @State private var showCreateStudent = false

    var body: some View {
        ZStack {
            Color(red: 0.07, green: 0.07, blue: 0.07).ignoresSafeArea()

            List {
                Section {
                    HStack {
                        StatCard(
                            title: "Schueler",
                            value: "\(viewModel.users.filter { $0.role == "STUDENT" }.count)",
                            icon: "person.2"
                        )
                        StatCard(
                            title: "Admin",
                            value: "\(viewModel.users.filter { $0.role == "ADMIN" }.count)",
                            icon: "shield"
                        )
                    }
                    .listRowBackground(Color.clear)
                }

                Section("Schueler") {
                    ForEach(viewModel.users.filter { $0.role == "STUDENT" }) { user in
                        UserRow(user: user) {
                            Task { await viewModel.deleteUser(id: user.id) }
                        }
                    }
                    .onDelete { indexSet in
                        let students = viewModel.users.filter { $0.role == "STUDENT" }
                        for i in indexSet {
                            let user = students[i]
                            Task { await viewModel.deleteUser(id: user.id) }
                        }
                    }
                }
            }
            .listStyle(.insetGrouped)
            .scrollContentBackground(.hidden)
        }
        .navigationTitle("Admin Dashboard")
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                Button(action: { showCreateStudent = true }) {
                    Image(systemName: "person.badge.plus")
                        .foregroundColor(.purple)
                }
            }
        }
        .sheet(isPresented: $showCreateStudent, onDismiss: {
            Task { await viewModel.loadUsers() }
        }) {
            CreateStudentSheet()
        }
        .task {
            await viewModel.loadUsers()
        }
    }
}

struct StatCard: View {
    let title: String
    let value: String
    let icon: String

    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: icon)
                .font(.title2)
                .foregroundColor(.purple)
            Text(value)
                .font(.title)
                .fontWeight(.bold)
                .foregroundColor(.white)
            Text(title)
                .font(.caption)
                .foregroundColor(.gray)
        }
        .frame(maxWidth: .infinity)
        .padding()
        .background(Color(white: 0.12))
        .cornerRadius(12)
    }
}

struct UserRow: View {
    let user: AppUser
    let onDelete: () -> Void

    var body: some View {
        HStack {
            Image(systemName: "person.circle")
                .foregroundColor(.purple)
            VStack(alignment: .leading) {
                Text(user.username)
                    .foregroundColor(.white)
                Text(user.email)
                    .font(.caption)
                    .foregroundColor(.gray)
            }
            Spacer()
            Button(action: onDelete) {
                Image(systemName: "trash")
                    .foregroundColor(.red)
                    .font(.caption)
            }
        }
    }
}

struct CreateStudentSheet: View {
    @Environment(\.dismiss) var dismiss
    @State private var username = ""
    @State private var email = ""
    @State private var password = ""
    @State private var confirmPassword = ""
    @State private var isLoading = false
    @State private var errorMsg: String?

    var body: some View {
        NavigationStack {
            Form {
                Section("Kontodaten") {
                    TextField("Benutzername", text: $username)
                        .autocapitalization(.none)
                        .autocorrectionDisabled()
                    TextField("E-Mail", text: $email)
                        .keyboardType(.emailAddress)
                        .autocapitalization(.none)
                    SecureField("Passwort", text: $password)
                    SecureField("Passwort wiederholen", text: $confirmPassword)
                }
                if let err = errorMsg {
                    Section {
                        Text(err).foregroundColor(.red).font(.caption)
                    }
                }
            }
            .navigationTitle("Schueler hinzufuegen")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Abbrechen") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    if isLoading {
                        ProgressView().tint(.purple)
                    } else {
                        Button("Erstellen") {
                            Task { await createStudent() }
                        }
                        .disabled(username.isEmpty || email.isEmpty || password.isEmpty)
                    }
                }
            }
        }
        .preferredColorScheme(.dark)
    }

    private func createStudent() async {
        guard password == confirmPassword else {
            errorMsg = "Passwoerter stimmen nicht ueberein"
            return
        }
        isLoading = true
        do {
            _ = try await APIService.shared.createUser(
                username: username,
                email: email,
                password: password,
                role: "STUDENT"
            )
            dismiss()
        } catch {
            errorMsg = error.localizedDescription
        }
        isLoading = false
    }
}

@MainActor
class AdminViewModel: ObservableObject {
    @Published var users: [AppUser] = []
    @Published var errorMessage: String?

    func loadUsers() async {
        do {
            users = try await APIService.shared.getUsers()
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func deleteUser(id: Int64) async {
        do {
            try await APIService.shared.deleteUser(id: id)
            users.removeAll { $0.id == id }
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
