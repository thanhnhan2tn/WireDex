// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "WireDexCore",
    platforms: [
        .iOS(.v17),
        .macOS(.v13)
    ],
    products: [
        .library(name: "WireDexCore", targets: ["WireDexCore"])
    ],
    targets: [
        .target(
            name: "WireDexCore",
            path: "Sources/WireDexCore"
        ),
        .testTarget(
            name: "WireDexCoreTests",
            dependencies: ["WireDexCore"],
            path: "Tests/WireDexCoreTests"
        )
    ]
)
