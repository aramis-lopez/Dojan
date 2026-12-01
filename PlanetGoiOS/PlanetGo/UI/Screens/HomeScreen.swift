import SwiftUI

struct HomeScreen: View {
    @Environment(AppModel.self) private var model
    var body: some View {
        if let p = model.profile {
            if p.isKid { KidHome(p: p) } else { AdultHome(p: p) }
        }
    }
}

private struct HomeHeader: View {
    @Environment(AppModel.self) private var model
    let p: Profile
    var body: some View {
        HStack {
            Button { model.forceWhoPlays = true } label: {
                HStack(spacing: 4) {
                    Avatar(name: p.name, colorIndex: p.colorIndex, size: 40, avatar: p.avatar)
                    Text(p.name).pgBold().lineLimit(2).multilineTextAlignment(.leading).padding(.leading, 4)
                    Image(systemName: "arrow.left.arrow.right").font(.system(size: 13, weight: .bold)).foregroundStyle(PG.muted)
                }
            }
            .accessibilityLabel("Cambiar de perfil")
            Spacer()
            StreakStars(streak: p.visibleStreak, stars: p.stars)
        }
        .padding(.horizontal, 20).padding(.vertical, 12)
    }
}

private struct Tool<Icon: View>: View {
    let label: String
    let bg: Color
    let action: () -> Void
    @ViewBuilder var icon: () -> Icon
    var body: some View {
        Button(action: action) {
            VStack(spacing: 6) {
                icon().frame(width: 58, height: 58).background(Circle().fill(bg))
                Text(label).pgCaption()
            }
            .padding(8)
        }
        .buttonStyle(PressableStyle())
    }
}

private struct AdultHome: View {
    @Environment(AppModel.self) private var model
    let p: Profile
    @State private var topic: String?
    @State private var picker = false

    var body: some View {
        let order = model.topicOrder(p)
        let current = topic ?? order.first ?? "energia"
        let c = topicColors(current)
        let titles = model.nodeTitles(current, kid: false)
        let approvals = model.family?.approvals ?? []
        ScrollView {
            VStack(spacing: 0) {
                HomeHeader(p: p)
                HStack {
                    Tool(label: "Escanear", bg: PG.leafLight, action: { model.path.append(.scanner) }) {
                        Image(systemName: "qrcode.viewfinder").font(.system(size: 26, weight: .semibold)).foregroundStyle(PG.leafDark)
                    }
                    Spacer()
                    Tool(label: "Brote", bg: PG.airLight, action: { model.path.append(.chat("")) }) { Brote(size: 52) }
                    Spacer()
                    Tool(label: "Consumos", bg: PG.waterLight, action: { model.path.append(.consumos) }) {
                        Image(systemName: "chart.bar.fill").font(.system(size: 24, weight: .semibold)).foregroundStyle(PG.waterDark)
                    }
                }
                .padding(.horizontal, 24)
                if let a = approvals.first {
                    HStack(spacing: 10) {
                        Image(systemName: "party.popper.fill").foregroundStyle(PG.coral)
                        Text("\(a.profileName) completó una misión. Revísala en Cuenta.").pgBold(14)
                        Spacer()
                    }
                    .padding(14).background(RoundedRectangle(cornerRadius: 20).fill(PG.coralLight)).padding(.horizontal, 20).padding(.vertical, 6)
                }
                Button { picker = true } label: {
                    HStack(spacing: 8) {
                        Image(systemName: pgSymbol(model.content.topic(current).icon)).font(.system(size: 20, weight: .semibold))
                        VStack(alignment: .leading, spacing: 0) {
                            Text(model.content.topic(current).title).pgTitle(19)
                            Text("\(min(p.progress[current] ?? 0, titles.count)) de \(titles.count) lecciones" + (current == order.first ? " · Recomendado para ti" : ""))
                                .pgCaption(13, color: PG.ink.opacity(0.7))
                        }
                        Spacer()
                        Image(systemName: "chevron.right").font(.system(size: 16, weight: .bold))
                    }
                    .foregroundStyle(PG.ink)
                    .padding(.horizontal, 16).padding(.vertical, 14)
                    .background(RoundedRectangle(cornerRadius: 16).fill(c.main))
                }
                .buttonStyle(PressableStyle())
                .padding(.horizontal, 20).padding(.top, 8)
                LearningPath(topic: current, titles: titles, profile: p, onPractice: { model.path.append(.lesson(current, AppModel.practice)) }) { i in model.path.append(.lesson(current, i)) }
                Spacer().frame(height: 24)
            }
        }
        .background(PG.background)
        .sheet(isPresented: $picker) {
            VStack(alignment: .leading, spacing: 12) {
                Text("Elige un tema").pgTitle(20)
                TopicGrid(p: p, order: order) { topic = $0; picker = false }
            }
            .padding(20)
            .presentationDetents([.medium])
            .presentationBackground(PG.background)
        }
    }
}

struct TopicGrid: View {
    @Environment(AppModel.self) private var model
    let p: Profile
    let order: [String]
    let onPick: (String) -> Void
    var body: some View {
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
            ForEach(order, id: \.self) { t in
                let c = topicColors(t)
                let total = model.nodeCount(t, kid: p.isKid)
                let done = min(p.progress[t] ?? 0, total)
                Button { onPick(t) } label: {
                    VStack(spacing: 4) {
                        ZStack {
                            Circle().stroke(c.light, lineWidth: 5)
                            Circle().trim(from: 0, to: Double(done) / Double(total)).stroke(c.main, style: StrokeStyle(lineWidth: 5, lineCap: .round)).rotationEffect(.degrees(-90))
                            IconBubble(symbol: pgSymbol(model.content.topic(t).icon), tint: c.dark, bg: c.light, size: 48, iconSize: 24)
                        }
                        .frame(width: 64, height: 64)
                        Text(model.content.topic(t).title).pgBold().padding(.top, 4)
                        Text("\(done)/\(total)").pgCaption()
                    }
                    .frame(maxWidth: .infinity).padding(16)
                    .background(RoundedRectangle(cornerRadius: 20).fill(.white))
                }
                .buttonStyle(PressableStyle())
            }
        }
    }
}

private struct KidHome: View {
    @Environment(AppModel.self) private var model
    let p: Profile
    @State private var greet = true

    var body: some View {
        let mission = model.missionOfDay
        let pending = model.family?.approvals.contains { $0.profileId == p.id } == true
        let doneToday = p.missionDay == model.today
        let chatEnabled = model.family?.kidsChatEnabled != false
        let greeting = "¡Hola, \(p.name)! Tu misión de hoy es: \(mission.text). Cuando la hagas, toca ¡Lo hice!"
        ScrollView {
            VStack(spacing: 0) {
                HomeHeader(p: p)
                HStack(spacing: 0) {
                    Brote(size: 96, mood: greet ? .wave : .happy)
                    if greet { Text("¡Hola, \(p.name)!").pgTitle(26).padding(.leading, 8) }
                    else { SpeechBubble(text: "¡Hoy vamos a salvar el planeta juntos! 🌍") }
                    Spacer()
                }
                .padding(.horizontal, 16)
                .contentShape(Rectangle())
                .onTapGesture { withAnimation(.spring) { greet.toggle() } }

                // Misión del día (la confirma un adulto)
                VStack(spacing: 12) {
                    Text("Misión de hoy").pgCaption()
                    HStack(spacing: 10) {
                        let c = topicColors(mission.topic)
                        IconBubble(symbol: pgSymbol(mission.icon), tint: c.dark, bg: c.light, size: 40, iconSize: 20)
                        Text(mission.text).pgTitle(19)
                    }
                    if pending {
                        Label("¡Bien! Un adulto lo va a confirmar", systemImage: "hourglass").font(PGFont.bold(14)).foregroundStyle(PG.sunDark)
                            .frame(maxWidth: .infinity).padding(14).background(RoundedRectangle(cornerRadius: 14).fill(PG.sunLight))
                    } else if doneToday {
                        Label("¡Misión cumplida! +\(mission.xp) ⭐", systemImage: "checkmark.circle.fill").font(PGFont.bold(14)).foregroundStyle(PG.leafDark)
                            .frame(maxWidth: .infinity).padding(14).background(RoundedRectangle(cornerRadius: 14).fill(PG.leafLight))
                    } else {
                        GameButton("¡Lo hice!") { model.submitMission(); model.show("¡Genial! Le avisamos a tu familia 🎉") }
                    }
                }
                .padding(16).frame(maxWidth: .infinity)
                .background(RoundedRectangle(cornerRadius: 20).fill(.white))
                .padding(.horizontal, 20).padding(.vertical, 8)

                HStack(spacing: 40) {
                    Tool(label: "Escanear", bg: .white, action: { model.path.append(.scanner) }) {
                        Image(systemName: "qrcode.viewfinder").font(.system(size: 26, weight: .semibold)).foregroundStyle(PG.leafDark)
                    }
                    if chatEnabled { Tool(label: "Brote", bg: .white, action: { model.path.append(.chat("")) }) { Brote(size: 52) } }
                }
                TopicGrid(p: p, order: model.topicOrder(p)) { model.path.append(.path($0)) }
                    .padding(.horizontal, 20).padding(.top, 4)
                Spacer().frame(height: 16)
            }
        }
        .background(PG.airLight)
        // Brote saluda y lee la misión del día (una vez por sesión) para quien aún no lee
        .onAppear { model.sayOnce("kidhome-\(p.id)", greeting) }
    }
}

/// Camino de un tema (lo usan los peques desde su cuadrícula de temas).
struct PathScreen: View {
    @Environment(AppModel.self) private var model
    let topic: String
    var body: some View {
        if let p = model.profile {
            VStack(spacing: 0) {
                TopBar(onBack: { model.path.removeLast() }, title: model.content.topic(topic).title)
                ScrollView {
                    LearningPath(topic: topic, titles: model.nodeTitles(topic, kid: p.isKid), profile: p, onPractice: { model.path.append(.lesson(topic, AppModel.practice)) }) { model.path.append(.lesson(topic, $0)) }
                    Spacer().frame(height: 24)
                }
            }
            .background(topicColors(topic).light)
        }
    }
}

// MARK: Camino de niveles

private let zigzag: [CGFloat] = [0, -56, -84, -56, 0, 56, 84, 56]
private let funFacts = [
    "¿Sabías que un foco LED dura unos 15 años? 💡", "Una llave que gotea tira 30 litros al día 💧",
    "Reciclar una lata ahorra la energía de 3 horas de tele 📺", "Un árbol limpia unos 22 kg de CO₂ al año 🌳",
    "Las pilas nunca van a la basura 🔋", "¡Tú puedes! Una lección al día hace la diferencia ✨",
]

/// Camino de niveles estilo juego, con Brote junto a la lección actual.
struct LearningPath: View {
    let topic: String
    let titles: [String]
    let profile: Profile
    var onPractice: (() -> Void)? = nil
    let onStart: (Int) -> Void
    @State private var fact: String?

    var body: some View {
        let c = topicColors(topic)
        let done = profile.progress[topic] ?? 0
        VStack(spacing: 0) {
            ForEach(Array(titles.enumerated()), id: \.offset) { i, title in
                let state: NodeState = i < done ? .done : (i == done ? .current : .locked)
                let x = zigzag[i % zigzag.count]
                let side: CGFloat = x <= 0 ? 1 : -1
                ZStack(alignment: .bottom) {
                    PathNode(state: state, main: c.main, dark: c.dark,
                             icon: i == titles.count - 1 ? "trophy.fill" : "star.fill",
                             label: state == .current ? title : nil) { if state != .locked { onStart(i) } }
                        .offset(x: x)
                    if state == .current {
                        Brote(size: 84, mood: fact != nil ? .talk : .idle, lookX: -side * 0.6)
                            .offset(x: x + side * 110, y: 6)
                            .onTapGesture { withAnimation(.spring) { fact = funFacts.randomElement() } }
                        if let fact {
                            SpeechBubble(text: fact).frame(maxWidth: 280)
                                .padding(.horizontal, 16)
                                .offset(y: -96)
                                .transition(.scale.combined(with: .opacity))
                        }
                    }
                }
                .frame(maxWidth: .infinity)
                .frame(height: state == .current ? 132 : 96, alignment: .bottom)
            }
            if done >= titles.count {
                Text("¡Tema completado! Puedes repetir cualquier lección.").pgCaption(color: c.dark).padding(.top, 16)
            }
            if let onPractice {
                Button(action: onPractice) {
                    HStack(spacing: 12) {
                        Image(systemName: "sparkles").font(.system(size: 22, weight: .semibold)).foregroundStyle(c.dark)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Práctica con Brote").pgBold()
                            Text("Opcional · preguntas nuevas hechas por IA según tu rutina").pgCaption()
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(14).background(RoundedRectangle(cornerRadius: 20).fill(.white))
                }
                .buttonStyle(PressableStyle())
                .padding(.horizontal, 20).padding(.top, 20)
            }
        }
        .padding(.vertical, 12)
        .task(id: fact) {
            guard fact != nil else { return }
            try? await Task.sleep(for: .seconds(3.5))
            withAnimation { fact = nil }
        }
    }
}

private enum NodeState { case done, current, locked }

private struct PathNode: View {
    let state: NodeState
    let main: Color
    let dark: Color
    let icon: String
    let label: String?
    let action: () -> Void
    @State private var animate = false

    var body: some View {
        let size: CGFloat = state == .current ? 76 : 62
        let face = state == .locked ? PG.locked : main
        let edge = state == .locked ? PG.lockedDark : dark
        VStack(spacing: 8) {
            if let label {
                Text("EMPEZAR · \(label)").font(PGFont.caption(12)).foregroundStyle(dark)
                    .multilineTextAlignment(.center).lineLimit(2).frame(maxWidth: 190)
                    .padding(.horizontal, 12).padding(.vertical, 6)
                    .background(RoundedRectangle(cornerRadius: 12).fill(.white))
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(PG.line, lineWidth: 2))
                    .offset(y: animate ? -6 : 0)
            }
            Button(action: action) {
                ZStack {
                    if state == .current {
                        Circle().fill(main.opacity(0.35)).frame(width: size, height: size)
                            .scaleEffect(animate ? 1.25 : 1).opacity(animate ? 0 : 0.8)
                    }
                    Circle().fill(edge).frame(width: size, height: size).offset(y: 5)
                    Circle().fill(face).frame(width: size, height: size)
                    Image(systemName: state == .locked ? "lock.fill" : (state == .done ? "checkmark" : icon))
                        .font(.system(size: size * 0.38, weight: .bold))
                        .foregroundStyle(state == .locked ? PG.lockedDark : .white)
                }
            }
            .buttonStyle(PressableStyle())
            .accessibilityLabel(state == .locked ? "Lección bloqueada" : (label ?? "Lección"))
        }
        .onAppear {
            guard state == .current else { return }
            withAnimation(.easeInOut(duration: 0.8).repeatForever(autoreverses: true)) { animate = true }
        }
    }
}
