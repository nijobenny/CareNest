import SwiftUI
// Firebase on iOS (optional):
// 1. In Xcode, add the Swift package https://github.com/firebase/firebase-ios-sdk
//    (FirebaseAuth, FirebaseFirestore).
// 2. Drop your GoogleService-Info.plist into iosApp/iosApp.
// 3. Uncomment the import and FirebaseApp.configure() below.
// Without it the app uses its built-in offline store.
// import FirebaseCore

@main
struct iOSApp: App {
    init() {
        // FirebaseApp.configure()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
