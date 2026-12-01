import SwiftUI

private let cheers = ["¡Vas increíble! 🌟", "¡Así se hace! 💪", "¡Eres un crack del planeta! 🌍", "¡Brote está orgulloso! 🌳"]
private let encourage = ["¡Tranqui! Se aprende intentando 💪", "¡Casi! La próxima te sale 🌱", "Equivocarse también es aprender ✨"]

struct LessonScreen: View {
    @Environment(AppModel.self) private var model
    let topic: String
    let node: Int
    @State private var lesson: Lesson?

    var body: some View {
        Group {
            if let lesson { LessonPlayer(lesson: lesson, node: node) }
            else {
                let kid = model.profile?.isKid == true
                VStack(spacing: 16) {
                    Brote(size: 150, mood: .think)
                    Text(node == model.nodeCount(topic, kid: kid) - 2 ? "Brote está preparando una lección solo para ti…" : (model.nodeTitles(topic, kid: kid)[safe: node] ?? ""))
                        .pgTitle(20).multilineTextAlignment(.center)
                    TypingDots(color: PG.leaf)
                }
                .padding(24).frame(maxWidth: .infinity, maxHeight: .infinity).background(PG.background)
            }
        }
        .task { if lesson == nil { lesson = await model.prepareLesson(topic, index: node) } }
    }
}

private struct LessonPlayer: View {
    @Environment(AppModel.self) private var model
    let lesson: Lesson
    let node: Int
    @State private var index = 0
    @State private var checked = false
    @State private var correct = false
    @State private var correctCount = 0
    @State private var choice: Int?
    @State private var bool: Bool?
    @State private var coach: String?
    @State private var askExit = false
    @State private var feedbackTitle = ""

    var body: some View {
        let kid = lesson.audience == "kid"
        let ex = lesson.exercises[index]
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: { askExit = true }, close: true, progress: (Double(index) + (checked ? 1 : 0)) / Double(lesson.exercises.count))
                VStack(alignment: .leading, spacing: 0) {
                    Text(ex.prompt).pgTitle(isTrueFalse(ex) ? 22 : 26)
                        .frame(maxWidth: .infinity, alignment: isSwipe(ex) ? .center : .leading)
                        .multilineTextAlignment(isSwipe(ex) ? .center : .leading)
                        .padding(.top, 8).padding(.bottom, 20)
                    exerciseView(ex, kid: kid)
                    Spacer()
                }
                .padding(.horizontal, 20)
                .id(index)
                .transition(.asymmetric(insertion: .move(edge: .trailing).combined(with: .opacity), removal: .move(edge: .leading).combined(with: .opacity)))
                if !checked, !isSort(ex) {
                    GameButton("Comprobar", enabled: hasAnswer(ex)) { check(isCorrect(ex)) }.padding(20)
                }
            }
            if let coach {
                BroteCoach(text: coach).frame(maxWidth: .infinity, alignment: .leading).padding(.bottom, 96)
            }
            if checked {
                FeedbackPanel(correct: correct, title: feedbackTitle, explain: correct ? ex.explain : correctText(ex) + ex.explain) { next() }
            }
        }
        .background(PG.background)
        .animation(.spring(response: 0.4, dampingFraction: 0.8), value: checked)
        .animation(.spring(response: 0.5, dampingFraction: 0.7), value: coach)
        .alert("¿Salir de la lección?", isPresented: $askExit) {
            Button("Seguir aprendiendo", role: .cancel) {}
            Button("Salir") { model.path.removeLast() }
        } message: { Text("Si sales ahora, esta lección no se guardará. ¡Te faltan poquitas preguntas!") }
        .task(id: coach) {
            guard coach != nil else { return }
            try? await Task.sleep(for: .seconds(2.3))
            coach = nil
        }
        .onAppear { if lesson.personalized { coach = kid ? "¡Hice este reto para ti! ✨" : "Esta lección la armé con tu rutina ✨" } }
    }

    @ViewBuilder private func exerciseView(_ ex: Exercise, kid: Bool) -> some View {
        switch ex {
        case .choice(_, let options, let answer, _):
            ChoiceView(options: options, answer: answer, selected: choice, checked: checked) { if !checked { choice = $0 } }
        case .trueFalse(_, let answer, _):
            TrueFalseView(answer: answer, selected: bool, checked: checked, kid: kid) { if !checked { bool = $0 } }
        case .swipe(_, let card, let left, let right, let answerLeft, _):
            SwipeView(card: card, left: left, right: right, selected: bool, checked: checked) { isLeft, auto in
                guard !checked else { return }
                bool = isLeft
                if auto { check(isLeft == answerLeft) }
            }
        case .sort(_, let bins, let items, _):
            SortView(bins: bins, items: items) { mistakes in if !checked { check(mistakes == 0) } }
        }
    }

    private func check(_ ok: Bool) {
        correct = ok
        feedbackTitle = ok ? ["¡Excelente!", "¡Correcto!", "¡Muy bien!"].randomElement()! : "¡Buen intento!"
        if ok { correctCount += 1 }
        UINotificationFeedbackGenerator().notificationOccurred(ok ? .success : .warning)
        checked = true
    }

    private func next() {
        let wasCorrect = correct
        if index + 1 >= lesson.exercises.count {
            model.completeLesson(lesson, correct: correctCount, node: node)
            model.path.removeLast()
            model.path.append(.reward)
            return
        }
        checked = false; choice = nil; bool = nil
        withAnimation(.easeInOut(duration: 0.3)) { index += 1 }
        if !wasCorrect { coach = encourage.randomElement() }
        else if index == lesson.exercises.count / 2 || (index == lesson.exercises.count - 1 && correctCount == index) { coach = cheers.randomElement() }
    }

    private func hasAnswer(_ ex: Exercise) -> Bool {
        switch ex { case .choice: choice != nil; case .trueFalse, .swipe: bool != nil; case .sort: false }
    }
    private func isCorrect(_ ex: Exercise) -> Bool {
        switch ex {
        case .choice(_, _, let a, _): choice == a
        case .trueFalse(_, let a, _): bool == a
        case .swipe(_, _, _, _, let l, _): bool == l
        case .sort: false
        }
    }
    private func correctText(_ ex: Exercise) -> String {
        switch ex {
        case .choice(_, let o, let a, _): "Respuesta: \(o[safe: a]?.text ?? ""). "
        case .trueFalse(_, let a, _): a ? "Es verdadero. " : "Es falso. "
        case .swipe(_, _, let l, let r, let al, _): "Era \"\(al ? l : r)\". "
        case .sort: ""
        }
    }
    private func isSwipe(_ e: Exercise) -> Bool { if case .swipe = e { true } else { false } }
    private func isSort(_ e: Exercise) -> Bool { if case .sort = e { true } else { false } }
    private func isTrueFalse(_ e: Exercise) -> Bool { if case .trueFalse = e { true } else { false } }
}

private struct ChoiceView: View {
    let options: [OptionItem]
    let answer: Int
    let selected: Int?
    let checked: Bool
    let onSelect: (Int) -> Void
    var body: some View {
        VStack(spacing: 12) {
            ForEach(Array(options.enumerated()), id: \.offset) { i, o in
                let isSel = selected == i
                let (bg, border): (Color, Color) = checked && i == answer ? (PG.leafLight, PG.leaf) : checked && isSel ? (PG.coralLight, PG.coral) : isSel ? (PG.waterLight, PG.water) : (.white, PG.line)
                Button { onSelect(i) } label: {
                    HStack(spacing: 14) {
                        IconBubble(symbol: pgSymbol(o.icon), tint: isSel ? PG.waterDark : PG.inkSoft, bg: isSel ? .white : PG.background)
                        Text(o.text).pgBold().multilineTextAlignment(.leading)
                        Spacer()
                    }
                    .padding(14)
                    .background(RoundedRectangle(cornerRadius: 18).fill(bg))
                    .overlay(RoundedRectangle(cornerRadius: 18).stroke(border, lineWidth: 2))
                }
                .buttonStyle(PressableStyle())
            }
        }
    }
}

private struct TrueFalseView: View {
    let answer: Bool
    let selected: Bool?
    let checked: Bool
    let kid: Bool
    let onSelect: (Bool) -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 24) {
            HStack { Brote(size: 90, mood: .think); Text(kid ? "¿Es cierto?" : "¿Verdadero o falso?").font(PGFont.semi(17)).foregroundStyle(PG.inkSoft) }
            HStack(spacing: 14) {
                ForEach([true, false], id: \.self) { v in
                    let isSel = selected == v
                    let (bg, fg): (Color, Color) = checked && v == answer ? (PG.leafLight, PG.leafDark) : checked && isSel ? (PG.coralLight, PG.coral)
                        : isSel ? (v ? PG.leafLight : PG.coralLight, v ? PG.leafDark : PG.coral) : (.white, PG.inkSoft)
                    Button { onSelect(v) } label: {
                        VStack(spacing: 8) {
                            Image(systemName: v ? "checkmark" : "xmark").font(.system(size: 36, weight: .bold)).foregroundStyle(isSel || checked ? fg : (v ? PG.leaf : PG.coral))
                            Text(v ? "Verdadero" : "Falso").pgTitle(20, color: fg)
                        }
                        .frame(maxWidth: .infinity, minHeight: 140)
                        .background(RoundedRectangle(cornerRadius: 20).fill(bg))
                        .overlay(RoundedRectangle(cornerRadius: 20).stroke(isSel ? fg : .clear, lineWidth: 2))
                    }
                    .buttonStyle(PressableStyle())
                }
            }
        }
    }
}

/// Tarjeta que se arrastra a la izquierda (Ahorra/Ayuda) o a la derecha (Gasta/Daña).
private struct SwipeView: View {
    let card: CardItem
    let left: String
    let right: String
    let selected: Bool?
    let checked: Bool
    let onSelect: (Bool, Bool) -> Void
    @State private var dx: CGFloat = 0

    var body: some View {
        VStack(spacing: 16) {
            VStack(spacing: 14) {
                IconBubble(symbol: pgSymbol(card.icon), tint: PG.sunDark, bg: PG.sunLight, size: 76, iconSize: 36)
                Text(card.text).font(PGFont.semi(17)).foregroundStyle(PG.ink).multilineTextAlignment(.center)
            }
            .padding(20)
            .frame(width: 210, height: 210)
            .background(RoundedRectangle(cornerRadius: 24).fill(.white).shadow(color: .black.opacity(0.12), radius: 12, y: 6))
            .rotationEffect(.degrees(4 + dx / 25))
            .offset(x: dx)
            .gesture(DragGesture()
                .onChanged { if !checked { dx = $0.translation.width } }
                .onEnded { v in
                    guard !checked else { return }
                    if abs(v.translation.width) > 120 {
                        let isLeft = v.translation.width < 0
                        withAnimation(.easeIn(duration: 0.2)) { dx = isLeft ? -600 : 600 }
                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.22) {
                            onSelect(isLeft, true)
                            withAnimation(.spring(response: 0.4, dampingFraction: 0.7)) { dx = 0 }
                        }
                    } else { withAnimation(.spring(response: 0.4, dampingFraction: 0.5)) { dx = 0 } }
                })
            .frame(maxWidth: .infinity).frame(height: 240)
            Text("Desliza la tarjeta o elige una opción").pgCaption(color: PG.muted)
            HStack(spacing: 14) {
                ForEach([true, false], id: \.self) { isLeft in
                    let isSel = selected == isLeft
                    let (bg, fg) = isLeft ? (PG.leafLight, PG.leafDark) : (PG.coralLight, PG.coral)
                    Button { onSelect(isLeft, false) } label: {
                        VStack(spacing: 6) {
                            Image(systemName: isLeft ? "checkmark" : "xmark").font(.system(size: 18, weight: .bold))
                            Text(isLeft ? left : right).pgBold(16, color: fg)
                        }
                        .foregroundStyle(fg)
                        .frame(maxWidth: .infinity, minHeight: 100)
                        .background(RoundedRectangle(cornerRadius: 20).fill(bg))
                        .overlay(RoundedRectangle(cornerRadius: 20).stroke(isSel ? fg : .clear, lineWidth: 3))
                    }
                    .buttonStyle(PressableStyle())
                    .disabled(checked)
                }
            }
        }
    }
}

/// Arrastra cada residuo a su bote (o toca el residuo y luego el bote).
private struct SortView: View {
    @Environment(AppModel.self) private var model
    let bins: [String]
    let items: [SortItem]
    let onDone: (Int) -> Void
    @State private var placed: [Int: String] = [:]
    @State private var binFrames: [String: CGRect] = [:]
    @State private var picked: Int?
    @State private var mistakes = 0
    @State private var hint: String?
    @State private var shake: Int?

    var body: some View {
        VStack(spacing: 12) {
            HStack(spacing: 10) {
                ForEach(Array(items.enumerated()), id: \.offset) { i, item in
                    if placed[i] == nil {
                        DraggableItem(item: item, selected: picked == i, shake: shake == i,
                                      onTap: { picked = picked == i ? nil : i },
                                      onDrop: { point in
                                          guard let bin = binFrames.first(where: { $0.value.contains(point) })?.key else { return false }
                                          return drop(i, bin)
                                      })
                    }
                }
            }
            Text(hint ?? (placed.isEmpty ? "Arrastra cada cosa hasta su bote" : "¡Bien! Sigue así")).pgCaption(color: hint != nil ? PG.coral : PG.muted)
            Spacer()
            HStack(spacing: 10) {
                ForEach(bins, id: \.self) { b in
                    let bin = model.content.bin(b)
                    let c = binColors(b)
                    let count = placed.values.filter { $0 == b }.count
                    let shape = UnevenRoundedRectangle(topLeadingRadius: 12, bottomLeadingRadius: 22, bottomTrailingRadius: 22, topTrailingRadius: 12)
                    VStack(spacing: 6) {
                        IconBubble(symbol: pgSymbol(bin.icon), tint: .white, bg: c.main, size: 46, iconSize: 22)
                        Text(bin.title).pgCaption(12, color: c.dark).multilineTextAlignment(.center)
                        if count > 0 { Text("✓ \(count)").pgBold(14, color: c.dark) }
                    }
                    .frame(maxWidth: .infinity, minHeight: 150)
                    .background(shape.fill(c.light))
                    .overlay(shape.stroke(c.main, lineWidth: 3))
                    .background(GeometryReader { g in Color.clear.onAppear { binFrames[b] = g.frame(in: .global) }.onChange(of: g.frame(in: .global)) { _, f in binFrames[b] = f } })
                    .onTapGesture { if let p = picked { _ = drop(p, b) } }
                }
            }
            .padding(.bottom, 24)
        }
    }

    private func drop(_ i: Int, _ bin: String) -> Bool {
        if items[i].bin == bin {
            withAnimation(.spring) { placed[i] = bin }
            picked = nil; hint = nil
            UIImpactFeedbackGenerator(style: .medium).impactOccurred()
            if placed.count == items.count { onDone(mistakes) }
            return true
        }
        mistakes += 1
        hint = "Ese va en otro bote. ¡Intenta de nuevo!"
        shake = i
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { shake = nil }
        return false
    }
}

private struct DraggableItem: View {
    let item: SortItem
    let selected: Bool
    let shake: Bool
    let onTap: () -> Void
    let onDrop: (CGPoint) -> Bool
    @State private var offset: CGSize = .zero
    @State private var dragging = false

    var body: some View {
        VStack(spacing: 4) {
            Image(systemName: pgSymbol(item.icon)).font(.system(size: 28)).foregroundStyle(PG.ink)
            Text(item.text).pgCaption(12, color: PG.ink).multilineTextAlignment(.center)
        }
        .padding(.horizontal, 12).padding(.vertical, 10)
        .background(RoundedRectangle(cornerRadius: 18).fill(selected ? PG.waterLight : .white))
        .overlay(RoundedRectangle(cornerRadius: 18).stroke(selected ? PG.water : PG.line, lineWidth: 2))
        .scaleEffect(dragging || selected ? 1.1 : 1)
        .offset(x: offset.width + (shake ? 10 : 0), y: offset.height)
        .animation(shake ? .default.repeatCount(3, autoreverses: true).speed(4) : .default, value: shake)
        .zIndex(dragging ? 10 : 0)
        .onTapGesture(perform: onTap)
        .gesture(DragGesture(coordinateSpace: .global)
            .onChanged { v in dragging = true; offset = v.translation }
            .onEnded { v in
                dragging = false
                if !onDrop(v.location) { withAnimation(.spring(response: 0.4, dampingFraction: 0.5)) { offset = .zero } }
            })
    }
}

// MARK: ¡Bien hecho!

/// Doble resultado: pesos ahorrados (adultos) y CO₂ evitado.
struct RewardScreen: View {
    @Environment(AppModel.self) private var model
    @State private var appear = false
    var body: some View {
        let r = model.lastReward
        ZStack {
            PG.leafLight.ignoresSafeArea()
            Confetti().ignoresSafeArea()
            VStack(spacing: 0) {
                Spacer()
                Brote(size: 200, mood: .cheer)
                Text(r?.topicDone == true ? "¡Tema completado!" : "¡Bien hecho!").pgTitle(32, color: PG.leafDark).padding(.top, 16)
                if let r, r.streakUp, r.streak > 1 {
                    Label("¡\(r.streak) días seguidos!", systemImage: "flame.fill").font(PGFont.bold()).foregroundStyle(PG.coral).padding(.top, 8)
                }
                if let r {
                    HStack(spacing: 10) {
                        RewardCard(symbol: "star.fill", text: "+\(r.xp) XP", color: PG.sunDark, order: 0, appear: appear)
                        if r.kid { RewardCard(symbol: "leaf.fill", text: "+1 hoja", color: PG.leafDark, order: 1, appear: appear) }
                        else { RewardCard(symbol: "dollarsign", text: "$\(r.pesosMes)/mes", color: PG.leafDark, order: 1, appear: appear) }
                        RewardCard(symbol: "cloud.fill", text: "\(Footprint.kg(r.kgMes)) kg", color: PG.waterDark, order: 2, appear: appear)
                    }
                    .padding(.top, 24)
                    Text(r.kid ? "¡Si lo haces en casa, el aire queda más limpio!" : "Si aplicas este hábito: ahorras dinero y evitas CO₂ cada mes.")
                        .pgCaption().multilineTextAlignment(.center).padding(.top, 12)
                }
                Spacer(); Spacer()
                GameButton("Continuar") { model.path.removeLast() }
            }
            .padding(20)
        }
        .onAppear { appear = true }
    }
}

private struct RewardCard: View {
    let symbol: String
    let text: String
    let color: Color
    let order: Int
    let appear: Bool
    var body: some View {
        VStack(spacing: 6) {
            Image(systemName: symbol).font(.system(size: 22, weight: .bold)).foregroundStyle(color)
            Text(text).pgBold(15, color: color)
        }
        .frame(maxWidth: .infinity).padding(.vertical, 16)
        .background(RoundedRectangle(cornerRadius: 18).fill(.white))
        .scaleEffect(appear ? 1 : 0)
        .animation(.spring(response: 0.5, dampingFraction: 0.55).delay(0.3 + Double(order) * 0.18), value: appear)
    }
}

extension Array {
    subscript(safe i: Int) -> Element? { indices.contains(i) ? self[i] : nil }
}
