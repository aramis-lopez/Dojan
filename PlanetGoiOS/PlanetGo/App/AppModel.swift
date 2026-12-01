import SwiftUI
import CryptoKit

/// Resultado al terminar una lección (pantalla "¡Bien hecho!").
/// Resultado al terminar una lección (pantalla final).
struct LessonReward: Hashable {
    let xp: Int; let pesosMes: Int; let kgMes: Double; let streak: Int; let streakUp: Bool; let topicDone: Bool; let kid: Bool
    var lessonTitle = ""; var topic = ""; var habit = ""; var correct = 0; var total = 0
    var checkpoint = false; var practice = false; var nextTitle: String? = nil
}
struct ScanResult { let predictions: [Prediction]; let photo: UIImage? }

enum Route: Hashable {
    case path(String), lesson(String, Int), reward, scanner, scanResult, chat(String), consumos, premium, week, coupon
}

/// Estado y lógica de la app (equivalente al AppViewModel de Android).
@Observable
final class AppModel {
    let content = Content.shared
    let repo: Repository

    var profileId: String?
    var chat: [ChatMessage] = []
    var typing = false
    var toast: String?
    var path: [Route] = []
    var forceWhoPlays = false

    /// La voz de Brote (lee tarjetas y mensajes).
    let voice = BroteVoice()
    @ObservationIgnored private var spokenOnce = Set<String>()
    /// Brote dice `text` en voz alta (más lento para peques).
    func say(_ text: String) { voice.speak(text, kid: profile?.isKid == true) }
    /// Habla solo la primera vez por sesión (por ejemplo, el saludo de la misión del día).
    func sayOnce(_ key: String, _ text: String) { if spokenOnce.insert(key).inserted { say(text) } }

    // Estado transitorio de pantallas
    var activeLesson: Lesson?
    var lastReward: LessonReward?
    var lastScan: ScanResult?
    var openedCoupon: RedeemedCoupon?

    init() {
        repo = Repository(content: Content.shared)
        profileId = repo.savedProfileId
    }

    var family: Family? { repo.family }
    var profile: Profile? { repo.family?.profile(profileId) }
    var today: String { Day.today }

    func show(_ message: String) {
        toast = message
        Task { try? await Task.sleep(for: .seconds(2.6)); if toast == message { toast = nil } }
    }

    // MARK: Sesión

    func signInWithGoogle() async throws { try await repo.signInWithGoogle() }
    func startDemo() { repo.startDemo() }
    func signOut() { profileId = nil; chat = []; path = []; repo.signOut() }

    func selectProfile(_ id: String) {
        profileId = id
        repo.savedProfileId = id
        chat = []
        path = []
    }

    var displayNameHint: String {
        if case .signedIn(_, let name, _, _) = repo.auth { return name.components(separatedBy: " ").first ?? "" }
        return ""
    }

    // MARK: Registro

    struct NewKid: Hashable { let name: String; let age: Int }

    /// Avatar para quien termina el registro de adulto: el del tema con el que empieza su plan.
    func parentAvatar(for quiz: [String: String]) -> String {
        content.pickAvatar(topic: Footprint.topicPriority(quiz, content.factors).first ?? "energia", kid: false)
    }

    /// Avatar para un peque al terminar su juego de bienvenida: el de su tema favorito, sin repetir el de otro integrante.
    func kidAvatar(for profileId: String, favorite: String) -> String {
        if let a = family?.profile(profileId)?.avatar, !a.isEmpty { return a }
        let taken = family?.profiles.filter { $0.id != profileId }.map(\.avatar) ?? []
        return content.pickAvatar(topic: favorite, kid: true, taken: taken)
    }

    func setAvatar(_ profileId: String, _ avatar: String) { repo.updateProfile(profileId) { $0.avatar = avatar } }

    func createFamily(parentName: String, kids: [NewKid], quiz: [String: String]) {
        guard case .signedIn(let uid, _, _, _) = repo.auth else { return }
        let now = nowMs()
        var parent = Profile(name: parentName.trimmingCharacters(in: .whitespaces).isEmpty ? "Yo" : parentName, role: Profile.parentRole, colorIndex: 0, quizDone: true, createdAt: now)
        parent.avatar = parentAvatar(for: quiz)
        let kidProfiles = kids.filter { !$0.name.isEmpty }.enumerated().map { i, k in
            Profile(name: k.name, role: Profile.kidRole, colorIndex: i + 1, age: k.age, createdAt: now + Int64(i) + 1)
        }
        var f = Family(id: uid)
        f.name = "Familia de \(parent.name)"
        f.profiles = [parent] + kidProfiles
        f.quiz = quiz
        f.onboarded = true
        repo.save(f)
        selectProfile(parent.id)
    }

    func addKid(_ name: String, age: Int) {
        repo.update { f in
            let idx = (f.profiles.map(\.colorIndex).max() ?? 0) + 1
            f.profiles.append(Profile(name: name.trimmingCharacters(in: .whitespaces), role: Profile.kidRole, colorIndex: idx, age: age))
        }
    }

    func renameProfile(_ id: String, _ name: String) { repo.updateProfile(id) { $0.name = name.trimmingCharacters(in: .whitespaces) } }
    func removeKid(_ id: String) { repo.update { f in f.profiles.removeAll { $0.id == id }; f.approvals.removeAll { $0.profileId == id } } }

    func completeKidQuiz(_ id: String, answers: [String: String]) {
        let fav = answers["k3"] ?? "energia"
        let avatar = kidAvatar(for: id, favorite: fav)
        repo.updateProfile(id) { p in p.quizDone = true; p.favoriteTopic = fav; p.stars += 10; p.xp += 10; p.avatar = avatar }
    }

    // MARK: Aprendizaje

    func topicOrder(_ p: Profile?) -> [String] {
        let base = content.topics.map(\.id)
        guard let f = family else { return base }
        if p?.isKid == true {
            if let fav = p?.favoriteTopic, base.contains(fav) { return [fav] + base.filter { $0 != fav } }
            return base
        }
        return Footprint.topicPriority(f.quiz, content.factors)
    }

    /// Índice de la práctica opcional creada por la IA (no es un nodo del camino).
    static let practice = -1

    /// El camino de cada tema son sus lecciones escritas a mano: 6 lecciones + un reto final.
    func nodeTitles(_ topic: String, kid: Bool) -> [String] { content.lessonsFor(topic, kid: kid).map(\.title) }
    func nodeCount(_ topic: String, kid: Bool) -> Int { content.lessonsFor(topic, kid: kid).count }

    /// Prepara la lección del nodo [index]. La práctica con IA regresa nil si Brote no responde (nunca se repiten preguntas).
    func prepareLesson(_ topic: String, index: Int) async -> Lesson? {
        let kid = profile?.isKid == true
        let lesson: Lesson?
        if index == AppModel.practice {
            lesson = await BroteAI.personalLesson(broteContext(), topic: topic, topicTitle: content.topic(topic).title)
        } else {
            lesson = content.lessonsFor(topic, kid: kid)[safe: index]
        }
        activeLesson = lesson
        return lesson
    }

    @discardableResult
    func completeLesson(_ lesson: Lesson, correct: Int, node: Int) -> LessonReward {
        guard let p = profile else { return LessonReward(xp: 0, pesosMes: 0, kgMes: 0, streak: 0, streakUp: false, topicDone: false, kid: false) }
        let xp = 10 + correct * 2
        let yesterday = Day.string(Day.offset(-1))
        let newStreak = p.lastActiveDay == today ? max(p.streak, 1) : p.lastActiveDay == yesterday ? p.streak + 1 : 1
        let count = nodeCount(lesson.topic, kid: p.isKid)
        let prev = p.progress[lesson.topic] ?? 0
        let newProgress = node >= prev ? min(node + 1, count) : prev
        repo.updateProfile(p.id) { q in
            q.xp += xp; q.stars += xp; q.streak = newStreak; q.lastActiveDay = self.today
            q.progress[lesson.topic] = newProgress; q.lessonsDone += 1
        }
        let r = LessonReward(xp: xp, pesosMes: lesson.habit.pesosMes, kgMes: lesson.habit.kgMes, streak: newStreak,
                             streakUp: p.lastActiveDay != today, topicDone: newProgress == count && prev < count, kid: p.isKid,
                             lessonTitle: lesson.title, topic: lesson.topic, habit: lesson.habit.text, correct: correct, total: lesson.graded,
                             checkpoint: lesson.checkpoint, practice: node == AppModel.practice,
                             nextTitle: node >= 0 ? content.lessonsFor(lesson.topic, kid: p.isKid)[safe: node + 1]?.title : nil)
        lastReward = r
        return r
    }

    var missionOfDay: Mission {
        let day = Calendar.current.ordinality(of: .day, in: .year, for: Date()) ?? 1
        return content.missions[day % content.missions.count]
    }

    func submitMission() {
        guard let p = profile else { return }
        let m = missionOfDay
        repo.update { f in
            f.approvals.append(Approval(profileId: p.id, profileName: p.name, text: "\(p.name): \(m.text.prefix(1).lowercased() + m.text.dropFirst())", xp: m.xp))
            if let i = f.profiles.firstIndex(where: { $0.id == p.id }) { f.profiles[i].missionDay = today }
        }
    }

    func resolveApproval(_ a: Approval, accept: Bool) {
        let yesterday = Day.string(Day.offset(-1))
        repo.update { f in
            f.approvals.removeAll { $0.id == a.id }
            if accept, let i = f.profiles.firstIndex(where: { $0.id == a.profileId }) {
                var k = f.profiles[i]
                k.xp += a.xp; k.stars += a.xp
                k.streak = k.lastActiveDay == today ? k.streak : (k.lastActiveDay == yesterday ? k.streak + 1 : 1)
                k.lastActiveDay = today
                f.profiles[i] = k
            }
        }
    }

    // MARK: Escáner

    func classify(_ image: UIImage) async -> [Prediction] { await WasteClassifierService.shared.classify(image) }

    func rewardScan(_ label: String) {
        guard let p = profile else { return }
        let pts = content.waste(label)?.points ?? 5
        repo.updateProfile(p.id) { $0.stars += pts; $0.xp += pts; $0.scans += 1 }
    }

    // MARK: Brote (chat)

    func broteContext() -> BroteContext {
        let f = family, p = profile
        let fp = f.map { Footprint.forMonth(Day.month(), receipts: repo.receipts, quiz: $0.quiz, f: content.factors) }
        let summary = fp.map { m in "total \(Footprint.kg(m.total)) kg CO₂ este mes (" + m.parts.map { "\($0.label) \(Footprint.kg($0.kg)) kg" }.joined(separator: ", ") + ")" } ?? ""
        return BroteContext(profileName: p?.name ?? "amigo", kid: p?.isKid == true, familyName: f?.name ?? "",
                            quiz: p?.isKid == true ? [:] : (f?.quiz ?? [:]), footprintSummary: summary,
                            events: repo.events.filter { $0.date >= today }, premium: f?.premium == true)
    }

    func greetIfEmpty() {
        guard chat.isEmpty else { return }
        let p = profile
        let hello = p?.isKid == true ? "¡Hola, \(p!.name)! 🌳 Soy Brote. Pregúntame lo que quieras sobre cuidar el planeta."
            : "¡Hola\(p.map { ", \($0.name)" } ?? "")! Soy Brote 🌳. Puedo darte ideas para reusar tus residuos, decirte dónde llevarlos o ayudarte a ahorrar."
        chat = [ChatMessage(fromUser: false, text: hello)]
        say(hello)
    }

    func send(_ text: String) {
        let msg = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !msg.isEmpty, !typing else { return }
        let history = Array(chat.dropFirst())
        chat.append(ChatMessage(fromUser: true, text: msg))
        typing = true
        Task {
            let reply = await BroteAI.reply(broteContext(), history: history, message: msg)
            chat.append(ChatMessage(fromUser: false, text: reply))
            say(reply)
            typing = false
        }
    }

    // MARK: Consumos y Premium

    func addReceipt(_ r: Receipt) { repo.addReceipt(r) }
    func deleteReceipt(_ r: Receipt) { repo.deleteReceipt(r) }
    func readReceiptWithAi(_ photo: UIImage) async -> AiReceipt? { await BroteAI.readReceipt(broteContext(), photo: photo) }

    func analyzeMonth() async -> AiAnalysis? {
        guard let f = family else { return nil }
        let now = Footprint.forMonth(Day.month(), receipts: repo.receipts, quiz: f.quiz, f: content.factors)
        let prev = Footprint.forMonth(Day.month(-1), receipts: repo.receipts, quiz: f.quiz, f: content.factors, estimateMissing: false)
        // Resumen de datos reales del hogar en texto (para que la IA dé respuestas concretas)
        var s = "Huella de este mes: \(Footprint.kg(now.total)) kg CO2. Desglose: "
        s += now.parts.map { "\($0.label) \(Footprint.kg($0.kg)) kg (\(Int($0.kg / max(now.total, 0.01) * 100))%, \($0.estimated ? "estimado con el quiz" : "de recibos reales"))" }.joined(separator: ", ") + ". "
        if let top = now.parts.max(by: { $0.kg < $1.kg }) { s += "La mayor fuente es \(top.label). " }
        if !prev.parts.isEmpty { s += "Mes anterior con recibos: \(Footprint.kg(prev.total)) kg. " }
        for r in repo.receipts.prefix(6) {
            s += "Recibo \(Receipt.label(r.type)) \(r.month): \(Footprint.pesos(r.amount))\(r.quantity > 0 ? ", \(r.quantity) \(Receipt.unit(r.type))" : "")\(r.bimonthly ? " (bimestral)" : ""). "
        }
        let h = Array(repo.sensors.history.suffix(7))
        if !h.isEmpty, let maxK = h.max(by: { $0.kwh < $1.kwh }), let maxL = h.max(by: { $0.liters < $1.liters }) {
            let avgK = h.map(\.kwh).reduce(0, +) / Double(h.count), avgL = h.map(\.liters).reduce(0, +) / Double(h.count)
            s += "Medidores (últimos \(h.count) días): luz promedio \(String(format: "%.1f", avgK)) kWh por día, máximo \(String(format: "%.1f", maxK.kwh)) kWh el \(maxK.day); "
            s += "agua promedio \(Int(avgL)) litros por día, máximo \(Int(maxL.liters)) litros el \(maxL.day). "
        }
        s += "Rutina declarada: transporte=\(f.quiz["transporte"] ?? "?"), personas=\(f.quiz["personas"] ?? "?"), recibo de luz bimestral aprox. \(f.quiz["luz"] ?? "?") pesos, ducha=\(f.quiz["ducha"] ?? "?") min, separa basura=\(f.quiz["basura"] ?? "?")."
        return await BroteAI.analyzeMonth(broteContext(), data: s)
    }

    /// Modo demostración: activa Premium sin cobro y genera el código de los medidores.
    func activatePremium() {
        let code = family?.deviceCode.isEmpty == false ? family!.deviceCode : newDeviceCode()
        repo.update { $0.premium = true; $0.premiumSince = nowMs(); $0.deviceCode = code }
        repo.registerDevice(code)
    }

    func cancelPremium() { repo.update { $0.premium = false } }
    func requestSensors() { repo.update { $0.sensorsRequested = true } }

    private func newDeviceCode() -> String {
        let chars = Array("ABCDEFGHJKMNPQRSTUVWXYZ23456789")
        return String((0..<6).map { _ in chars.randomElement()! })
    }

    /// Los cupones vienen incluidos con Premium: uno activo por cupón; si ya hay uno vigente se reabre.
    func redeem(_ c: Coupon) -> RedeemedCoupon? {
        guard let f = family, f.premium else { return nil }
        let now = nowMs()
        if let active = f.coupons.first(where: { $0.couponId == c.id && $0.expiresAt > now }) { openedCoupon = active; return active }
        let code = "PG-" + String((0..<8).map { _ in Array("0123456789ABCDEF").randomElement()! })
        let r = RedeemedCoupon(couponId: c.id, code: code, redeemedAt: now, expiresAt: now + Int64(c.validDays) * 86_400_000)
        repo.update { $0.coupons.append(r) }
        openedCoupon = r
        return r
    }

    func toggleRsvp(_ id: String) {
        repo.update { f in if f.rsvp.contains(id) { f.rsvp.removeAll { $0 == id } } else { f.rsvp.append(id) } }
    }

    // MARK: Cuenta

    private func hash(_ pin: String, _ fam: String) -> String {
        SHA256.hash(data: Data("\(fam):\(pin)".utf8)).map { String(format: "%02x", $0) }.joined()
    }
    func setPin(_ pin: String) { repo.update { $0.pinHash = pin.isEmpty ? "" : hash(pin, $0.id) } }
    func checkPin(_ pin: String) -> Bool { guard let f = family else { return true }; return f.pinHash.isEmpty || f.pinHash == hash(pin, f.id) }
    var hasPin: Bool { family?.pinHash.isEmpty == false }
    func setKidsChat(_ on: Bool) { repo.update { $0.kidsChatEnabled = on } }

    func deleteAllData() async {
        await repo.deleteAllData()
        profileId = nil
        path = []
    }
}
