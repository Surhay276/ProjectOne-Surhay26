# VideoApp – iOS Setup Guide

## Requirements

- Xcode 15 or later
- iOS 16+ simulator or real device
- Spring Boot backend running (default: `http://localhost:8080/api`)

---

## Option A: Open as Xcode Project (recommended)

1. Open Xcode
2. Go to **File > New > Project**
3. Choose **iOS > App**, click Next
4. Set:
   - Product Name: `VideoApp`
   - Interface: **SwiftUI**
   - Language: **Swift**
   - Minimum Deployments: **iOS 16.0**
5. Save to a location of your choice
6. In Finder, copy all `.swift` files from `ios/VideoApp/Sources/VideoApp/` into the corresponding groups in your Xcode project (Models, Services, ViewModels, Views)
7. Delete the default `ContentView.swift` that Xcode generated
8. Make sure `VideoAppApp.swift` is set as the app entry point
9. Add the **PhotosUI** framework if it is not linked automatically (Project Settings > Target > Frameworks)

---

## Option B: Swift Package Manager (SPM)

1. Open Xcode
2. Go to **File > Open**
3. Select the `ios/VideoApp` folder (the one containing `Package.swift`)
4. Xcode will resolve the package automatically
5. Select the `VideoApp` scheme and a simulator target, then press **Run**

---

## Connecting to the Backend

### Simulator (iOS Simulator on the same Mac)

The default base URL `http://localhost:8080/api` works as-is.

### Real Device

Replace `localhost` with your Mac's local IP address:

1. On your Mac, open **System Preferences > Network** and note your IP (e.g. `192.168.1.42`)
2. In `APIService.swift`, the fallback URL is read from `UserDefaults` key `"baseURL"`.
   You can change the hard-coded default in `APIService.init()`:
   ```swift
   baseURL = UserDefaults.standard.string(forKey: "baseURL") ?? "http://192.168.1.42:8080/api"
   ```
3. Make sure both the Mac and the iPhone are on the **same Wi-Fi network**
4. Allow HTTP (non-HTTPS) traffic by adding `NSAppTransportSecurity` exceptions in `Info.plist` if needed:
   ```xml
   <key>NSAppTransportSecurity</key>
   <dict>
       <key>NSAllowsArbitraryLoads</key>
       <true/>
   </dict>
   ```

---

## Roles & Permissions

| Role    | Capabilities                                              |
|---------|-----------------------------------------------------------|
| ADMIN   | View courses/videos, upload videos, create courses, manage users |
| STUDENT | View courses/videos, post comments, track progress        |

---

## File Structure

```
ios/VideoApp/
├── Package.swift
└── Sources/VideoApp/
    ├── VideoAppApp.swift          # App entry point
    ├── Models/
    │   └── Models.swift           # All data models (Codable)
    ├── Services/
    │   ├── APIService.swift       # Async/await networking layer
    │   └── SessionManager.swift   # Auth state + UserDefaults persistence
    ├── ViewModels/
    │   ├── AuthViewModel.swift
    │   ├── CourseViewModel.swift
    │   └── VideoViewModel.swift
    ├── Views/
    │   ├── LoginView.swift
    │   ├── CourseListView.swift
    │   ├── VideoListView.swift
    │   ├── VideoPlayerView.swift
    │   └── AdminView.swift
    └── Utils/                     # Reserved for future helpers
```
