// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "VideoApp",
    platforms: [.iOS(.v16)],
    targets: [
        .executableTarget(
            name: "VideoApp",
            path: "Sources/VideoApp",
            swiftSettings: [.enableUpcomingFeature("StrictConcurrency")]
        )
    ]
)
