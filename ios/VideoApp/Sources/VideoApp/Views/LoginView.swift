import SwiftUI

struct LoginView: View {
    @StateObject private var viewModel = AuthViewModel()
    @State private var username = ""
    @State private var password = ""

    var body: some View {
        ZStack {
            Color(red: 0.07, green: 0.07, blue: 0.07).ignoresSafeArea()

            VStack(spacing: 32) {
                Spacer()

                VStack(spacing: 8) {
                    Image(systemName: "play.circle.fill")
                        .font(.system(size: 72))
                        .foregroundColor(Color(red: 0.73, green: 0.53, blue: 0.99))
                    Text("VideoApp")
                        .font(.system(size: 32, weight: .bold))
                        .foregroundColor(.white)
                    Text("Lernvideos für deinen Erfolg")
                        .font(.subheadline)
                        .foregroundColor(.gray)
                }

                VStack(spacing: 16) {
                    TextField("", text: $username)
                        .placeholder(when: username.isEmpty) {
                            Text("Benutzername").foregroundColor(.gray)
                        }
                        .padding()
                        .background(Color(white: 0.15))
                        .cornerRadius(12)
                        .foregroundColor(.white)
                        .autocapitalization(.none)
                        .autocorrectionDisabled()

                    SecureField("", text: $password)
                        .placeholder(when: password.isEmpty) {
                            Text("Passwort").foregroundColor(.gray)
                        }
                        .padding()
                        .background(Color(white: 0.15))
                        .cornerRadius(12)
                        .foregroundColor(.white)
                }
                .padding(.horizontal, 24)

                if let error = viewModel.errorMessage {
                    Text(error)
                        .foregroundColor(Color(red: 0.81, green: 0.4, blue: 0.47))
                        .font(.caption)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal)
                }

                Button(action: {
                    Task {
                        await viewModel.login(username: username, password: password)
                    }
                }) {
                    ZStack {
                        if viewModel.isLoading {
                            ProgressView().tint(.white)
                        } else {
                            Text("Anmelden")
                                .fontWeight(.semibold)
                                .foregroundColor(.white)
                        }
                    }
                    .frame(maxWidth: .infinity)
                    .padding()
                    .background(Color(red: 0.73, green: 0.53, blue: 0.99))
                    .cornerRadius(12)
                }
                .padding(.horizontal, 24)
                .disabled(viewModel.isLoading || username.isEmpty || password.isEmpty)

                Spacer()
            }
        }
    }
}

extension View {
    func placeholder<Content: View>(
        when shouldShow: Bool,
        @ViewBuilder placeholder: () -> Content
    ) -> some View {
        ZStack(alignment: .leading) {
            placeholder().padding(.horizontal, 4).opacity(shouldShow ? 1 : 0)
            self
        }
    }
}
