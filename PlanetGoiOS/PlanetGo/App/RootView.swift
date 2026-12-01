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

            VoiceBubble {
                model.voice.muteToday()
                model.show("Brote no hablará hasta mañana. Puedes activarlo en Cuenta.")
            }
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

/// Burbuja flotante con la cara de Brote mientras habla: mueve la boca con cada palabra.
/// Se puede arrastrar y se pega al borde más cercano (izquierda, derecha, arriba o abajo); recuerda dónde la dejaste.
/// Al tocarla aparece "Silenciar hoy".
struct VoiceBubble: View {
    @Environment(AppModel.self) private var model
    let onMuteToday: () -> Void

    @AppStorage("bubbleEdge") private var edge = 1   // 0 izq. · 1 der. · 2 arriba · 3 abajo
    @AppStorage("bubbleFrac") private var frac = 0.22
    @State private var dragStart: CGPoint?
    @State private var drag: CGPoint?
    @State private var menu = false
    @State private var chip: CGSize = .zero
    private let b: CGFloat = 62, m: CGFloat = 10, gap: CGFloat = 8

    private func spot(_ e: Int, _ f: Double, _ w: CGFloat, _ h: CGFloat) -> CGPoint {
        let fx = m + f * (w - b - 2 * m), fy = m + f * (h - b - 2 * m)
        switch e {
        case 0: return CGPoint(x: m, y: fy)
        case 1: return CGPoint(x: w - b - m, y: fy)
        case 2: return CGPoint(x: fx, y: m)
        default: return CGPoint(x: fx, y: h - b - m)
        }
    }

    var body: some View {
        GeometryReader { g in
            let w = g.size.width, h = g.size.height
            let p = drag ?? spot(edge, frac, w, h)
            let visible = model.voice.speaking || menu || drag != nil
            ZStack(alignment: .topLeading) {
                if visible && menu {
                    Button {
                        menu = false; onMuteToday()
                    } label: {
                        Label("Silenciar hoy", systemImage: "speaker.slash.fill")
                            .font(PGFont.bold(14)).foregroundStyle(.white).lineLimit(1).fixedSize()
                            .padding(.horizontal, 14).padding(.vertical, 10)
                            .background(Capsule().fill(PG.ink).shadow(color: .black.opacity(0.2), radius: 8, y: 3))
                    }
                    .onGeometryChange(for: CGSize.self) { $0.size } action: { chip = $0 }
                    .offset(chipOffset(p, w))
                    .transition(.scale(scale: 0.8).combined(with: .opacity))
                    .accessibilityLabel("Silenciar a Brote por hoy")
                }
                if visible {
                    face
                        .offset(x: p.x, y: p.y)
                        .gesture(
                            DragGesture(minimumDistance: 4)
                                .onChanged { v in
                                    menu = false
                                    let s = dragStart ?? p
                                    dragStart = s
                                    drag = CGPoint(x: min(max(s.x + v.translation.width, 0), w - b),
                                                   y: min(max(s.y + v.translation.height, 0), h - b))
                                }
                                .onEnded { _ in snap(w, h) }
                        )
                        .onTapGesture { withAnimation(.spring(response: 0.3)) { menu.toggle() } }
                        .transition(.scale(scale: 0.5).combined(with: .opacity))
                        .accessibilityLabel("Brote está hablando. Toca para silenciarlo.")
                        .accessibilityAddTraits(.isButton)
                }
            }
            .frame(width: w, height: h, alignment: .topLeading)
            .animation(.spring(response: 0.35), value: visible)
        }
        .task(id: menu) {
            guard menu else { return }
            try? await Task.sleep(for: .seconds(4.5))
            withAnimation { menu = false }
        }
    }

    private var face: some View {
        ZStack {
            Circle().fill(PG.leafLight)
            // Acercamos a Brote para que la copa (con la cara) llene el círculo
            Brote(size: b * 1.55, mouth: { model.voice.mouth(at: $0) }).offset(y: -b * 0.01)
        }
        .frame(width: b, height: b)
        .clipShape(Circle())
        .overlay(Circle().stroke(.white, lineWidth: 3))
        .shadow(color: .black.opacity(0.22), radius: 8, y: 3)
        .overlay(alignment: .bottomTrailing) {
            Image(systemName: "speaker.slash.fill").font(.system(size: 9, weight: .bold)).foregroundStyle(PG.ink)
                .frame(width: 20, height: 20).background(Circle().fill(.white)).overlay(Circle().stroke(PG.line, lineWidth: 1.5)).offset(x: 3, y: 3)
        }
        .frame(width: b, height: b)
        .contentShape(Circle())
    }

    /// La opción de silenciar aparece del lado de la pantalla con más espacio.
    private func chipOffset(_ p: CGPoint, _ w: CGFloat) -> CGSize {
        switch edge {
        case 0: return CGSize(width: p.x + b + gap, height: p.y + (b - chip.height) / 2)
        case 1: return CGSize(width: p.x - gap - chip.width, height: p.y + (b - chip.height) / 2)
        case 2: return CGSize(width: min(max(p.x + b / 2 - chip.width / 2, m), w - chip.width - m), height: p.y + b + gap)
        default: return CGSize(width: min(max(p.x + b / 2 - chip.width / 2, m), w - chip.width - m), height: p.y - gap - chip.height)
        }
    }

    private func snap(_ w: CGFloat, _ h: CGFloat) {
        guard let p = drag else { return }
        let d = [p.x - m, w - b - m - p.x, p.y - m, h - b - m - p.y]
        let e = d.indices.min { d[$0] < d[$1] } ?? 1
        let f = e < 2 ? (p.y - m) / (h - b - 2 * m) : (p.x - m) / (w - b - 2 * m)
        withAnimation(.spring(response: 0.4, dampingFraction: 0.65)) {
            edge = e; frac = min(max(Double(f), 0), 1); drag = nil
        }
        dragStart = nil
    }
}
