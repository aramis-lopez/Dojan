//
//  PlanetGoApp.swift
//  PlanetGo
//

import SwiftUI
import GoogleSignIn

@main
struct PlanetGoApp: App {
    @State private var model: AppModel

    init() {
        FirebaseSetup.configure()
        PGFont.register()
        _model = State(initialValue: AppModel())
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .onOpenURL { GIDSignIn.sharedInstance.handle($0) }
                .preferredColorScheme(.light)
        }
    }
}
