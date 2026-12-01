import SwiftUI

private enum Stage: Hashable { case splash, welcome, onboarding, whoPlays, kidQuiz, app }

enum Tab: String, CaseIterable { case inicio = "Inicio", eventos = "Eventos", cuenta = "Cuenta" }

/// Decide la etapa (bienvenida, registro, quién juega, app) y aloja la navegación principal.
struct RootView: View {
    @Environment(AppModel.self) private var model

    private var stage: Stage {
        let repo = model.repo
        switch repo.auth {
        case .loading: return .splash
        case .signedOut: return .welcome
        case .signedIn:
            if !repo.familyLoaded { return .splash }
            guard let f = repo.family, f.onboarded else { return .onboarding }
            guard let p = model.profile, !model.forceWhoPlays else { return .whoPlays }
            if p.isKid && !p.quizDone { return .kidQuiz }
            return .app
        }
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch stage {
                case .splash: Splash()
                case .welcome: WelcomeScreen()
                case .onboarding: OnboardingScreen()
                case .whoPlays: WhoPlaysScreen()
                case .kidQuiz: KidQuizScreen()
                case .app: MainNav()
                }
            }
            .transition(.asymmetric(insertion: .opacity.combined(with: .move(edge: .trailing)), removal: .opacity))
            .animation(.easeInOut(duration: 0.3), value: stage)

            if let t = model.toast {
                ToastView(text: t).padding(.bottom, 96)
            }
        }
        .animation(.spring(response: 0.35), value: model.toast)
    }
}

private struct Splash: View {
    var body: some View {
        VStack {
            Brote(size: 150, mood: .wave)
            Text("PlanetGo").pgTitle(32, color: PG.leafDark)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(PG.background)
    }
}

struct MainNav: View {
    @Environment(AppModel.self) private var model
    @State private var tab: Tab = .inicio

    var body: some View {
        @Bindable var model = model
        NavigationStack(path: $model.path) {
            VStack(spacing: 0) {
                Group {
                    switch tab {
                    case .inicio: HomeScreen()
                    case .eventos: EventsScreen()
                    case .cuenta: AccountScreen()
                    }
                }
                .frame(maxHeight: .infinity)
                BottomBar(selected: $tab)
            }
            .background(PG.background)
            .toolbar(.hidden, for: .navigationBar)
            .navigationDestination(for: Route.self) { route in
                Group {
                    switch route {
                    case .path(let t): PathScreen(topic: t)
                    case .lesson(let t, let i): LessonScreen(topic: t, node: i)
                    case .reward: RewardScreen()
                    case .scanner: ScannerScreen()
                    case .scanResult: ScanResultScreen()
                    case .chat(let q): ChatScreen(initialQuestion: q)
                    case .consumos: ConsumptionScreen()
                    case .premium: PremiumScreen()
                    case .week: WeekScreen()
                    case .coupon: CouponScreen()
                    }
                }
                .toolbar(.hidden, for: .navigationBar)
            }
        }
    }
}

struct BottomBar: View {
    @Binding var selected: Tab
    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(PG.line).frame(height: 2)
            HStack {
                ForEach(Tab.allCases, id: \.self) { tab in
                    let sel = tab == selected
                    Button { withAnimation(.easeOut(duration: 0.2)) { selected = tab } } label: {
                        VStack(spacing: 2) {
                            Image(systemName: icon(tab)).font(.system(size: 22, weight: .medium))
                            Text(tab.rawValue).font(PGFont.caption(12))
                        }
                        .foregroundStyle(sel ? PG.leafDark : PG.inkSoft)
                        .padding(.horizontal, 18).padding(.vertical, 6)
                        .background(RoundedRectangle(cornerRadius: 14).fill(sel ? PG.leafLight : .clear))
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .padding(.horizontal, 16).padding(.top, 8).padding(.bottom, 4)
        }
        .background(PG.background)
    }

    private func icon(_ t: Tab) -> String {
        switch t { case .inicio: "house"; case .eventos: "calendar"; case .cuenta: "person" }
    }
}
