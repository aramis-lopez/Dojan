import SwiftUI

// MARK: Bienvenida

struct WelcomeScreen: View {
    @Environment(AppModel.self) private var model
    @State private var loading = false
    @State private var error: String?
    @State private var pop = false

    var body: some View {
        VStack(spacing: 0) {
            Spacer()
            Brote(size: 200, mood: loading ? .think : .wave)
                .scaleEffect(pop ? 1 : 0.4)
            Text("PlanetGo").pgTitle(40, color: PG.leafDark).padding(.top, 24)
            Text("Cuida el planeta en familia, jugando").pgBody(16, color: PG.inkSoft).padding(.top, 8)
            Spacer().frame(maxHeight: 140)
            Spacer()
            if let error { Text(error).pgCaption(color: PG.coral).multilineTextAlignment(.center).padding(.bottom, 12) }
            if loading { ProgressView().tint(PG.leaf).padding(.bottom, 16) }
            GameButton("Empezar con Google", enabled: !loading) { signIn() }
            GameButton("Ya tengo cuenta", style: .secondary, enabled: !loading) { signIn() }.padding(.top, 8)
            Button("Explorar sin cuenta (modo demo)") { model.startDemo() }
                .font(PGFont.caption()).foregroundStyle(PG.leafDark).padding(.top, 14).disabled(loading)
            Text("Al continuar aceptas el aviso de privacidad").pgCaption(11, color: PG.muted).padding(.top, 6)
        }
        .padding(.horizontal, 24).padding(.vertical, 16)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(PG.leafLight)
        .onAppear { withAnimation(.spring(response: 0.6, dampingFraction: 0.55)) { pop = true } }
    }

    private func signIn() {
        loading = true; error = nil
        Task {
            do { try await model.signInWithGoogle() }
            catch {
                let ns = error as NSError
                print("PlanetGoAuth: \(ns.domain) \(ns.code) \(ns.localizedDescription)")
                if ns.domain == "com.google.GIDSignIn" && ns.code == -5 {
                    // El usuario canceló: sin mensaje
                } else if !FirebaseSetup.available {
                    self.error = "Falta GoogleService-Info.plist en el proyecto. Usa el modo demo por ahora."
                } else if ns.domain == "FIRAuthErrorDomain" && ns.code == 17006 {
                    self.error = "El inicio con Google no está activado en Firebase (Authentication > Método de acceso > Google)."
                } else if ns.code == NSURLErrorNotConnectedToInternet || ns.domain == NSURLErrorDomain {
                    self.error = "Sin conexión. Revisa tu internet o prueba el modo demo."
                } else {
                    self.error = "No pudimos iniciar sesión con Google. Detalle: \(ns.localizedDescription.prefix(140))"
                }
            }
            loading = false
        }
    }
}

// MARK: Registro familiar

/// Presentación de Brote → nombre → familia → quiz de rutina y conciencia → plan.
struct OnboardingScreen: View {
    @Environment(AppModel.self) private var model
    @State private var step = 0
    @State private var name = ""
    @State private var kids: [AppModel.NewKid] = []
    @State private var answers: [String: String] = [:]
    @State private var askCancel = false

    var body: some View {
        let quiz = model.content.adultQuiz
        let total = 3 + quiz.count + 1
        VStack(spacing: 0) {
            TopBar(onBack: { if step > 0 { withAnimation { step -= 1 } } else { askCancel = true } }, progress: Double(step + 1) / Double(total)) {
                Button("Salir") { askCancel = true }.font(PGFont.bold(15)).foregroundStyle(PG.inkSoft)
            }
            ZStack {
                Group {
                    if step == 0 { IntroStep { next() } }
                    else if step == 1 { NameStep(name: $name) { next() } }
                    else if step == 2 { FamilyStep(parentName: name, kids: $kids) { next() } }
                    else if step < 3 + quiz.count {
                        let q = quiz[step - 3]
                        QuizStep(q: q, initial: answers[q.id]) { answers[q.id] = $0; next() }.id(q.id)
                    } else {
                        PlanStep(answers: answers) { model.createFamily(parentName: name, kids: kids, quiz: answers) }
                    }
                }
                .transition(.asymmetric(insertion: .move(edge: .trailing).combined(with: .opacity), removal: .move(edge: .leading).combined(with: .opacity)))
            }
            .frame(maxHeight: .infinity)
        }
        .background(PG.background)
        .onAppear { if name.isEmpty { name = model.displayNameHint } }
        .alert("¿Cancelar el registro?", isPresented: $askCancel) {
            Button("Seguir con el registro", role: .cancel) {}
            Button("Cancelar registro", role: .destructive) { model.signOut() }
        } message: { Text("No se guardará nada y volverás a la pantalla de inicio. Puedes registrarte cuando quieras.") }
    }

    private func next() { withAnimation(.easeInOut(duration: 0.3)) { step += 1 } }
}

private struct IntroStep: View {
    @Environment(AppModel.self) private var model
    let onNext: () -> Void
    var body: some View {
        VStack(alignment: .leading) {
            Spacer()
            HStack(spacing: 0) {
                Brote(size: 130, mood: .talk)
                SpeechBubble(text: "¡Hola! Soy Brote 🌱 Voy a acompañar a tu familia a cuidar el planeta… ¡y a ahorrar!")
            }
            Text("Te haré unas preguntas rápidas para armar un plan a tu medida. Toma menos de 1 minuto.").pgBody(16, color: PG.inkSoft).padding(.top, 24)
            Spacer(); Spacer()
            GameButton("Continuar", action: onNext)
        }
        .padding(.horizontal, 20).padding(.bottom, 8)
        .onAppear { model.say("¡Hola! Soy Brote. Voy a acompañar a tu familia a cuidar el planeta, ¡y a ahorrar! Te haré unas preguntas rápidas para armar un plan a tu medida.") }
    }
}

private struct NameStep: View {
    @Binding var name: String
    let onNext: () -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("¿Cómo te llamas?").pgTitle(26)
            PGTextField(placeholder: "Tu nombre", text: $name)
            Text("Así te saludará Brote. Tú serás quien administre la familia.").pgCaption()
            Spacer()
            GameButton("Continuar", enabled: !name.trimmingCharacters(in: .whitespaces).isEmpty, action: onNext)
        }
        .padding(.horizontal, 20).padding(.bottom, 8)
    }
}

private struct FamilyStep: View {
    let parentName: String
    @Binding var kids: [AppModel.NewKid]
    let onNext: () -> Void
    @State private var adding = false
    @State private var kidName = ""
    @State private var kidAge = 7

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("Tu familia").pgTitle(26)
            Text("Agrega a tus peques: cada quien tendrá su propio camino.").pgCaption().padding(.top, 4).padding(.bottom, 16)
            ScrollView {
                VStack(spacing: 10) {
                    FamilyRow(name: parentName.isEmpty ? "Tú" : parentName, color: 0, subtitle: "Administra")
                    ForEach(Array(kids.enumerated()), id: \.offset) { i, k in
                        FamilyRow(name: k.name, color: i + 1, subtitle: "\(k.age) años") { kids.remove(at: i) }
                    }
                    if adding {
                        PGCard {
                            PGTextField(placeholder: "Nombre del peque", text: $kidName, container: PG.background)
                            Text("Edad").pgCaption().padding(.top, 12)
                            AgeChips(age: $kidAge).padding(.top, 6)
                            GameButton("Añadir", enabled: !kidName.trimmingCharacters(in: .whitespaces).isEmpty) {
                                kids.append(.init(name: kidName.trimmingCharacters(in: .whitespaces), age: kidAge)); kidName = ""; adding = false
                            }.padding(.top, 12)
                        }
                    } else {
                        Button { withAnimation { adding = true } } label: {
                            Label("Añadir peque", systemImage: "plus").font(PGFont.bold()).foregroundStyle(PG.leafDark)
                                .frame(maxWidth: .infinity, alignment: .leading).padding(8)
                        }
                    }
                }
            }
            GameButton(kids.isEmpty ? "Solo yo por ahora" : "Continuar", action: onNext)
        }
        .padding(.horizontal, 20).padding(.bottom, 8)
    }
}

private struct FamilyRow: View {
    let name: String
    let color: Int
    let subtitle: String
    var onRemove: (() -> Void)? = nil
    var body: some View {
        HStack(spacing: 12) {
            Avatar(name: name, colorIndex: color, size: 36)
            VStack(alignment: .leading) { Text(name).pgBold(); Text(subtitle).pgCaption() }
            Spacer()
            if let onRemove { Button(action: onRemove) { Image(systemName: "xmark").foregroundStyle(PG.muted) }.accessibilityLabel("Quitar") }
        }
        .padding(.horizontal, 14).padding(.vertical, 12)
        .background(RoundedRectangle(cornerRadius: 20).fill(.white))
    }
}

struct QuizStep: View {
    @Environment(AppModel.self) private var model
    let q: QuizQuestion
    let initial: String?
    var accent: Color = PG.water
    var accentLight: Color = PG.waterLight
    let onAnswer: (String) -> Void
    @State private var selected: String?
    @State private var checked = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(alignment: .leading, spacing: 0) {
                Text(q.prompt).pgTitle(26).padding(.bottom, 20)
                LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 12) {
                    ForEach(q.options, id: \.id) { o in
                        OptionTile(text: o.text, symbol: pgSymbol(o.icon), selected: selected == o.id, accent: accent, accentLight: accentLight, state: tileState(o)) {
                            if !checked { selected = o.id }
                        }
                    }
                }
                Spacer()
                if !checked {
                    GameButton(q.knowledge ? "Comprobar" : "Siguiente", enabled: selected != nil) {
                        if q.knowledge { withAnimation(.spring) { checked = true } } else { onAnswer(selected!) }
                    }
                }
            }
            .padding(.horizontal, 20).padding(.bottom, 8)
            if q.knowledge && checked {
                let ok = selected == q.answer
                FeedbackPanel(correct: ok, title: ok ? "¡Exacto!" : "¡Buen intento!", explain: q.explain ?? "") { onAnswer(selected!) }
            }
        }
        .onAppear {
            selected = initial
            model.say(q.prompt + " " + q.options.map(\.text).joined(separator: ", ") + ".")
        }
        .onChange(of: checked) { _, c in if c { model.say((selected == q.answer ? "¡Exacto! " : "¡Buen intento! ") + (q.explain ?? "")) } }
    }

    private func tileState(_ o: OptionItem) -> TileState {
        guard checked, q.knowledge else { return .normal }
        if o.id == q.answer { return .correct }
        return o.id == selected ? .wrong : .normal
    }
}

private struct PlanStep: View {
    @Environment(AppModel.self) private var model
    let answers: [String: String]
    let onDone: () -> Void
    @State private var co2 = false
    var body: some View {
        let f = model.content.factors
        let fp = Footprint.forMonth(Day.month(), receipts: [], quiz: answers, f: f)
        let order = Footprint.topicPriority(answers, f)
        VStack(spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    HStack { Brote(size: 110, mood: .happy); Text("¡Tu plan está listo!").pgTitle(26) }
                    PGCard {
                        Text("Tu huella estimada").pgCaption()
                        HStack(alignment: .lastTextBaseline, spacing: 6) {
                            Text(Footprint.kg(fp.total)).pgTitle(44)
                            Text("kg de CO₂ al mes").pgBold(16, color: PG.inkSoft)
                        }
                        Text("Son los kilos de CO₂ (el gas invisible que calienta el planeta) que generan al mes la luz, el transporte, el agua y la basura de tu casa. Es como manejar \(Co2Words.n(Co2Words.km(fp.total))) km en auto.").pgBody(14)
                        Text("Lo calculamos con tus respuestas; cuando subas recibos usaremos tu consumo real. Con pasos pequeños puedes bajarla y ahorrar dinero.").pgCaption().padding(.top, 4)
                        Co2Link(text: "¿Qué es el CO₂?") { co2 = true }
                    }
                    Text("Empezaremos por aquí").pgTitle(20).padding(.top, 4)
                    ForEach(Array(order.enumerated()), id: \.element) { i, t in
                        let c = topicColors(t)
                        HStack(spacing: 12) {
                            IconBubble(symbol: pgSymbol(model.content.topic(t).icon), tint: c.dark, bg: c.light, size: 40, iconSize: 20)
                            Text(model.content.topic(t).title).pgBold()
                            Spacer()
                            if i == 0 { Text("Recomendado").pgCaption(color: c.dark) }
                        }
                        .padding(12).background(RoundedRectangle(cornerRadius: 16).fill(.white))
                    }
                    Text("Tu plan se ajusta solo cuando subes recibos o conectas los medidores.").pgCaption()
                    // Avatar según el perfil: el del tema con el que empieza su plan
                    if let av = model.content.avatar(model.parentAvatar(for: answers)) {
                        HStack(spacing: 14) {
                            AvatarArt(def: av, size: 72)
                            VStack(alignment: .leading, spacing: 3) {
                                Text("Tu avatar: \(av.name)").pgTitle(18)
                                Text("Te tocó porque tu plan empieza por \(model.content.topic(order.first ?? "energia").title). \(av.blurb)").pgBody(14)
                                Text("Puedes cambiarlo cuando quieras en Cuenta.").pgCaption()
                            }
                            Spacer(minLength: 0)
                        }
                        .padding(14).background(RoundedRectangle(cornerRadius: 20).fill(.white))
                        .padding(.top, 8)
                    }
                }
            }
            GameButton("¡Vamos!", action: onDone)
        }
        .padding(.horizontal, 20).padding(.bottom, 8)
        .sheet(isPresented: $co2) { Co2Sheet(info: model.content.co2, kid: false, kg: fp.total) }
    }
}

// MARK: ¿Quién juega?

struct WhoPlaysScreen: View {
    @Environment(AppModel.self) private var model
    @State private var pinTarget: Profile?
    @State private var pinForAdd = false
    @State private var adding = false
    @State private var appeared = false

    var body: some View {
        let profiles = model.family?.profiles ?? []
        VStack {
            Text("¿Quién juega?").pgTitle(26).padding(.top, 40)
            ScrollView {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 24) {
                    ForEach(Array(profiles.enumerated()), id: \.element.id) { i, p in
                        Button { pick(p) } label: {
                            VStack(spacing: 8) { Avatar(name: p.name, colorIndex: p.colorIndex, size: 96, avatar: p.avatar); Text(p.name).pgBold().multilineTextAlignment(.center).lineLimit(3).frame(maxWidth: 150) }
                        }
                        .buttonStyle(PressableStyle())
                        .scaleEffect(appeared ? 1 : 0.1)
                        .animation(.spring(response: 0.5, dampingFraction: 0.55).delay(Double(i) * 0.07), value: appeared)
                    }
                    Button { if model.hasPin && model.profile?.isKid == true { pinForAdd = true } else { adding = true } } label: {
                        VStack(spacing: 8) {
                            Image(systemName: "plus").font(.system(size: 36)).foregroundStyle(PG.muted)
                                .frame(width: 96, height: 96).background(Circle().fill(.white)).overlay(Circle().stroke(PG.line, lineWidth: 2))
                            Text("Añadir").pgBold(16, color: PG.muted)
                        }
                    }
                    .buttonStyle(PressableStyle())
                }
                .padding(.top, 32)
            }
            Brote(size: 90, mood: .wave)
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(PG.background)
        .onAppear { appeared = true }
        .sheet(item: $pinTarget) { target in
            PinPad(title: "PIN de adulto", subtitle: "Para entrar al perfil de \(target.name)") { pin in
                let ok = model.checkPin(pin)
                if ok { model.selectProfile(target.id); model.forceWhoPlays = false }
                return ok
            }
        }
        .sheet(isPresented: $pinForAdd) {
            PinPad(title: "PIN de adulto", subtitle: "Para añadir a alguien a la familia") { pin in
                let ok = model.checkPin(pin)
                if ok { DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { adding = true } }
                return ok
            }
        }
        .sheet(isPresented: $adding) { KidSheet { n, a, _ in model.addKid(n, age: a) } }
    }

    private func pick(_ p: Profile) {
        if !p.isKid && model.profile?.isKid == true && model.hasPin { pinTarget = p; return }
        model.selectProfile(p.id)
        model.forceWhoPlays = false
    }
}

// MARK: Primer juego de un peque

struct KidQuizScreen: View {
    @Environment(AppModel.self) private var model
    @State private var step = 0
    @State private var answers: [String: String] = [:]

    var body: some View {
        if let p = model.profile {
            let quiz = model.content.kidQuiz
            VStack(spacing: 0) {
                TopBar(onBack: { if step > 0 { withAnimation { step -= 1 } } else { model.forceWhoPlays = true } }, progress: Double(step + 1) / Double(quiz.count + 2)) {
                    Button("Cambiar perfil") { model.forceWhoPlays = true }.font(PGFont.bold(14)).foregroundStyle(PG.inkSoft)
                }
                Group {
                    if step == 0 {
                        VStack {
                            Spacer()
                            HStack(spacing: 0) { Brote(size: 130, mood: .wave); SpeechBubble(text: "¡Hola, \(p.name)! Soy Brote 🌳 ¿Jugamos a cuidar el planeta?") }
                            Spacer(); Spacer()
                            GameButton("¡Sí, vamos!") { withAnimation { step += 1 } }
                        }
                        .padding(.horizontal, 20).padding(.bottom, 8)
                    } else if step <= quiz.count {
                        let q = quiz[step - 1]
                        QuizStep(q: q, initial: answers[q.id], accent: PG.airDark, accentLight: PG.airLight.opacity(0.6)) {
                            answers[q.id] = $0; withAnimation { step += 1 }
                        }.id(q.id)
                    } else {
                        VStack(spacing: 12) {
                            Spacer()
                            let fav = answers["k3"] ?? "energia"
                            let av = model.content.avatar(model.kidAvatar(for: p.id, favorite: fav))
                            ZStack(alignment: .bottomTrailing) {
                                Brote(size: 150, mood: .cheer)
                                if let av {
                                    AvatarArt(def: av, size: 96).overlay(Circle().stroke(.white, lineWidth: 4)).offset(x: 46)
                                }
                            }
                            Text("¡Eres un Guardián del Planeta!").pgTitle(26).multilineTextAlignment(.center)
                            if let av {
                                Text("Tu compañero es \(av.name), porque te encanta \(model.content.topic(fav).title.lowercased()). \(av.blurb)")
                                    .pgBody(16).multilineTextAlignment(.center)
                            }
                            Text("Ganaste tus primeras 10 ⭐").pgBody(16, color: PG.inkSoft)
                            Spacer(); Spacer()
                            GameButton("Empezar") { model.completeKidQuiz(p.id, answers: answers) }
                        }
                        .padding(.horizontal, 20).padding(.bottom, 8)
                    }
                }
                .frame(maxHeight: .infinity)
                .transition(.move(edge: .trailing).combined(with: .opacity))
            }
            .background(PG.airLight)
            .onAppear { model.say("¡Hola, \(p.name)! Soy Brote. ¿Jugamos a cuidar el planeta?") }
            .onChange(of: step) { _, st in
                if st == 0 { model.say("¡Hola, \(p.name)! Soy Brote. ¿Jugamos a cuidar el planeta?") }
                if st > quiz.count {
                    let av = model.content.avatar(model.kidAvatar(for: p.id, favorite: answers["k3"] ?? "energia"))
                    model.say("¡Eres un Guardián del Planeta! " + (av.map { "Tu compañero es \($0.name). " } ?? "") + "Ganaste tus primeras 10 estrellas.")
                }
            }
        }
    }
}
