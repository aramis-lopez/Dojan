import SwiftUI

private let cheers = ["¡Vas increíble! 🌟", "¡Así se hace! 💪", "¡Eres un crack del planeta! 🌍", "¡Brote está orgulloso! 🌳"]
private let encourage = ["¡Tranqui! Se aprende intentando 💪", "¡Casi! La próxima te sale 🌱", "Equivocarse también es aprender ✨"]

struct LessonScreen: View {
    @Environment(AppModel.self) private var model
    let topic: String
    let node: Int
    @State private var lesson: Lesson?
    @State private var failed = false
    @State private var attempt = 0

    var body: some View {
        let practice = node == AppModel.practice
        Group {
            if let lesson { LessonPlayer(lesson: lesson, node: node) }
            else if failed {
                // La práctica con IA es opcional: si Brote no puede conectarse lo decimos claro (sin repetir otras lecciones).
                VStack(spacing: 12) {
                    Spacer()
                    Brote(size: 150, mood: .think)
                    Text("Brote no pudo preparar tu práctica").pgTitle(22).multilineTextAlignment(.center)
                    Text("La práctica personalizada necesita internet y la IA de Brote. Tus lecciones del camino siguen disponibles sin conexión.")
                        .pgBody(16, color: PG.inkSoft).multilineTextAlignment(.center)
                    Spacer()
                    GameButton("Intentar de nuevo") { failed = false; attempt += 1 }
                    GameButton("Volver al camino", style: .secondary) { model.path.removeLast() }
                }
                .padding(24).frame(maxWidth: .infinity, maxHeight: .infinity).background(PG.background)
            } else {
                let kid = model.profile?.isKid == true
                VStack(spacing: 16) {
                    Brote(size: 150, mood: .think)
                    Text(practice ? "Brote está preparando una práctica solo para ti…" : (model.nodeTitles(topic, kid: kid)[safe: node] ?? ""))
                        .pgTitle(20).multilineTextAlignment(.center)
                    TypingDots(color: PG.leaf)
                }
                .padding(24).frame(maxWidth: .infinity, maxHeight: .infinity).background(PG.background)
            }
        }
        .task(id: attempt) {
            guard lesson == nil else { return }
            lesson = await model.prepareLesson(topic, index: node)
            if lesson == nil { if practice { failed = true } else { model.path.removeLast() } }
        }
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
                    if !ex.isInfo {
                        Text(ex.prompt).pgTitle(isTrueFalse(ex) ? 22 : 26)
                            .frame(maxWidth: .infinity, alignment: isSwipe(ex) ? .center : .leading)
                            .multilineTextAlignment(isSwipe(ex) ? .center : .leading)
                            .padding(.top, 8).padding(.bottom, 20)
                    }
                    exerciseView(ex, kid: kid)
                    Spacer()
                }
                .padding(.horizontal, 20)
                .id(index)
                .transition(.asymmetric(insertion: .move(edge: .trailing).combined(with: .opacity), removal: .move(edge: .leading).combined(with: .opacity)))
                if ex.isInfo {
                    GameButton(kid ? "¡Entendido!" : "Entendido, a practicar") { next() }.padding(20)
                } else if !checked, !isSort(ex) {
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
        .onAppear {
            if lesson.personalized { coach = kid ? "¡Hice esta práctica para ti! ✨" : "Armé esta práctica con tu rutina ✨" }
            model.say(speech(for: lesson.exercises[index], kid: kid))
        }
        // Brote lee cada tarjeta (y su mensaje de ánimo si aparece) y luego la retroalimentación
        .onChange(of: index) { _, i in model.say([coach, speech(for: lesson.exercises[i], kid: kid)].compactMap { $0 }.joined(separator: ". ")) }
        .onChange(of: checked) { _, isChecked in
            guard isChecked else { return }
            let e = lesson.exercises[index]
            model.say(feedbackTitle + ". " + (correct ? e.explain : correctText(e) + e.explain))
        }
        .onDisappear { model.voice.stop() }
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
        case .info(let title, let text, let icon):
            InfoCardView(title: title, text: text, icon: icon, topic: lesson.topic, kid: kid)
        }
    }

    /// Lo que Brote dice en voz alta para cada tipo de tarjeta (incluye las opciones para quien aún no lee).
    private func speech(for e: Exercise, kid: Bool) -> String {
        switch e {
        case .info(let t, let text, _): "\(t). \(text)"
        case .choice(let p, let options, _, _): p + " " + options.map(\.text).joined(separator: ", ") + "."
        case .trueFalse(let p, _, _): p + (kid ? " ¿Es cierto?" : " ¿Verdadero o falso?")
        case .swipe(let p, let card, _, _, _, _): "\(p) \(card.text)."
        case .sort(let p, _, let items, _): p + ": " + items.map(\.text).joined(separator: ", ") + "."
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
        let wasInfo = lesson.exercises[index].isInfo
        let wasCorrect = correct || wasInfo
        correct = false
        if index + 1 >= lesson.exercises.count {
            model.completeLesson(lesson, correct: correctCount, node: node)
            model.path.removeLast()
            model.path.append(.reward)
            return
        }
        checked = false; choice = nil; bool = nil
        withAnimation(.easeInOut(duration: 0.3)) { index += 1 }
        if wasInfo { return }
        if !wasCorrect { coach = encourage.randomElement() }
        else if index == lesson.exercises.count / 2 || (index == lesson.exercises.count - 1 && correctCount == index) { coach = cheers.randomElement() }
    }

    private func hasAnswer(_ ex: Exercise) -> Bool {
        switch ex { case .choice: choice != nil; case .trueFalse, .swipe: bool != nil; case .sort, .info: false }
    }
    private func isCorrect(_ ex: Exercise) -> Bool {
        switch ex {
        case .choice(_, _, let a, _): choice == a
        case .trueFalse(_, let a, _): bool == a
        case .swipe(_, _, _, _, let l, _): bool == l
        case .sort, .info: false
        }
    }
    private func correctText(_ ex: Exercise) -> String {
        switch ex {
        case .choice(_, let o, let a, _): "Respuesta: \(o[safe: a]?.text ?? ""). "
        case .trueFalse(_, let a, _): a ? "Es verdadero. " : "Es falso. "
        case .swipe(_, _, let l, let r, let al, _): "Era \"\(al ? l : r)\". "
        case .sort, .info: ""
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

/// Tarjeta didáctica: Brote explica el concepto antes de las preguntas.
private struct InfoCardView: View {
    let title: String, text: String, icon: String, topic: String, kid: Bool
    var body: some View {
        let c = topicColors(topic)
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                HStack { Brote(size: 96, mood: .talk); Text(kid ? "¡Aprende con Brote!" : "Antes de practicar").font(PGFont.semi(17)).foregroundStyle(PG.inkSoft) }
                VStack(alignment: .leading, spacing: 12) {
                    IconBubble(symbol: pgSymbol(icon), tint: c.dark, bg: c.light, size: 60, iconSize: 30)
                    Text(title).pgTitle(24)
                    Text(text).pgBody(kid ? 18 : 17).lineSpacing(4)
                }
                .padding(20).frame(maxWidth: .infinity, alignment: .leading)
                .background(RoundedRectangle(cornerRadius: 24).fill(.white))
            }
            .padding(.top, 8)
        }
    }
}

// MARK: Lección completada

/// Cierre de lección: qué lograste, tu reto para la semana (con su impacto explicado) y qué sigue.
struct RewardScreen: View {
    @Environment(AppModel.self) private var model
    @State private var appear = false
    @State private var co2 = false
    var body: some View {
        if let r = model.lastReward {
            let c = topicColors(r.topic)
            ZStack {
                PG.leafLight.ignoresSafeArea()
                Confetti().ignoresSafeArea()
                VStack(spacing: 0) {
                    ScrollView {
                        VStack(spacing: 12) {
                            Brote(size: 150, mood: .cheer)
                            Text(r.topicDone ? "¡Tema completado!" : (r.practice ? "¡Práctica terminada!" : "¡Lección completada!")).pgTitle(30, color: PG.leafDark).multilineTextAlignment(.center)
                            Text("Terminaste «\(r.lessonTitle)»").pgBody(16, color: PG.inkSoft).multilineTextAlignment(.center)
                            HStack(spacing: 10) {
                                RewardStat(symbol: "checkmark.circle.fill", color: PG.leafDark, value: "\(r.correct) de \(r.total)", label: "respuestas bien")
                                RewardStat(symbol: "star.fill", color: PG.sunDark, value: "+\(r.xp)", label: "estrellas")
                                RewardStat(symbol: "flame.fill", color: PG.coral, value: "\(r.streak)", label: r.streak == 1 ? "día de racha" : "días de racha")
                            }
                            VStack(alignment: .leading, spacing: 8) {
                                Label(r.kid ? "Tu misión en casa" : "Tu reto para esta semana", systemImage: "flag.fill").font(PGFont.caption()).foregroundStyle(c.dark)
                                Text(r.habit).pgTitle(20)
                                Text(impactSentence(kid: r.kid, pesos: r.pesosMes, kg: r.kgMes)).pgBody(15, color: PG.inkSoft)
                                if r.kgMes > 0 { Co2Link(text: "¿Qué es el CO₂?") { co2 = true } }
                            }
                            .padding(18).frame(maxWidth: .infinity, alignment: .leading)
                            .background(RoundedRectangle(cornerRadius: 22).fill(.white))
                            .scaleEffect(appear ? 1 : 0.6).opacity(appear ? 1 : 0)
                            let next: String? = r.topicDone ? "Terminaste todo el tema. Puedes repetir lecciones, practicar con Brote o empezar otro tema."
                                : r.nextTitle.map { "Siguiente lección: «\($0)»" }
                            if let next {
                                HStack(spacing: 8) {
                                    Image(systemName: "arrow.right").foregroundStyle(c.dark)
                                    Text(next).pgBold(14)
                                    Spacer(minLength: 0)
                                }
                                .padding(14).background(RoundedRectangle(cornerRadius: 16).fill(c.light))
                            }
                        }
                        .padding(.top, 12)
                    }
                    GameButton("Continuar") { model.path.removeLast() }.padding(.vertical, 16)
                }
                .padding(.horizontal, 20)
            }
            .onAppear {
                withAnimation(.spring(response: 0.5, dampingFraction: 0.6).delay(0.25)) { appear = true }
                let title = r.topicDone ? "¡Tema completado!" : (r.practice ? "¡Práctica terminada!" : "¡Lección completada!")
                model.say("\(title) Respondiste \(r.correct) de \(r.total) bien. " + (r.kid ? "Tu misión en casa: " : "Tu reto para esta semana: ") + r.habit + ". " + impactSentence(kid: r.kid, pesos: r.pesosMes, kg: r.kgMes))
            }
            .onDisappear { model.voice.stop() }
            .sheet(isPresented: $co2) { Co2Sheet(info: model.content.co2, kid: r.kid, kg: r.kgMes) }
        }
    }
}

private struct RewardStat: View {
    let symbol: String, color: Color, value: String, label: String
    var body: some View {
        VStack(spacing: 4) {
            Image(systemName: symbol).font(.system(size: 20, weight: .bold)).foregroundStyle(color)
            Text(value).pgTitle(18, color: color)
            Text(label).pgCaption(12).multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity).padding(.vertical, 12).padding(.horizontal, 4)
        .background(RoundedRectangle(cornerRadius: 18).fill(.white))
    }
}

extension Array {
    subscript(safe i: Int) -> Element? { indices.contains(i) ? self[i] : nil }
}
