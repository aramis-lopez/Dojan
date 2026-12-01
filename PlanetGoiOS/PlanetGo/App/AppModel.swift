import SwiftUI
import CryptoKit

/// Resultado al terminar una lección (pantalla "¡Bien hecho!").
struct LessonReward: Hashable { let xp: Int; let pesosMes: Int; let kgMes: Double; let streak: Int; let streakUp: Bool; let topicDone: Bool; let kid: Bool }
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

    func createFamily(parentName: String, kids: [NewKid], quiz: [String: String]) {
        guard case .signedIn(let uid, _, _, _) = repo.auth else { return }
        let now = nowMs()
        let parent = Profile(name: parentName.trimmingCharacters(in: .whitespaces).isEmpty ? "Yo" : parentName, role: Profile.parentRole, colorIndex: 0, quizDone: true, createdAt: now)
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
        repo.updateProfile(id) { p in p.quizDone = true; p.favoriteTopic = answers["k3"] ?? "energia"; p.stars += 10; p.xp += 10 }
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

    func nodeTitles(_ topic: String, kid: Bool) -> [String] {
        content.lessonsFor(topic, kid: kid).map(\.title) + [kid ? "Reto de Brote" : "Hecha para ti", "Repaso"]
    }

    func nodeCount(_ topic: String, kid: Bool) -> Int { content.lessonsFor(topic, kid: kid).count + 2 }

    /// Prepara la lección del nodo [index]. El nodo de IA se genera con Gemini.
    func prepareLesson(_ topic: String, index: Int) async -> Lesson {
        let kid = profile?.isKid == true
        let statics = content.lessonsFor(topic, kid: kid)
        let lesson: Lesson
        if index < statics.count {
            lesson = statics[index]
        } else if index == statics.count {
            lesson = await BroteAI.personalLesson(broteContext(), topic: topic, topicTitle: content.topic(topic).title) ?? mixLesson(topic, kid: kid, title: "Hecha para ti", personalized: true)
        } else {
            lesson = mixLesson(topic, kid: kid, title: "Repaso", personalized: false)
        }
        activeLesson = lesson
        return lesson
    }

    private func mixLesson(_ topic: String, kid: Bool, title: String, personalized: Bool) -> Lesson {
        let statics = content.lessonsFor(topic, kid: kid)
        let ex = Array(statics.flatMap(\.exercises).shuffled().prefix(5))
        let habit = statics.max { $0.habit.kgMes < $1.habit.kgMes }?.habit ?? Habit()
        return Lesson(id: "\(topic)-mix", topic: topic, audience: kid ? "kid" : "adult", title: title, icon: personalized ? "star" : "check", habit: habit, exercises: ex, personalized: personalized)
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
                             streakUp: p.lastActiveDay != today, topicDone: newProgress == count && prev < count, kid: p.isKid)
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
        var s = "Este mes: " + now.parts.map { "\($0.label) \(Footprint.kg($0.kg)) kg\($0.estimated ? " (estimado)" : "")" }.joined(separator: ", ") + ". "
        if !prev.parts.isEmpty { s += "Mes anterior: " + prev.parts.map { "\($0.label) \(Footprint.kg($0.kg)) kg" }.joined(separator: ", ") + ". " }
        let h = repo.sensors.history.suffix(7)
        if !h.isEmpty { s += "Medidores últimos días: " + h.map { "\($0.day): \(String(format: "%.1f", $0.kwh)) kWh, \(Int($0.liters)) L" }.joined(separator: ", ") + ". " }
        s += "Rutina: \(f.quiz)."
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

    func redeem(_ c: Coupon) -> RedeemedCoupon? {
        guard let f = family, f.premium, f.familyStars >= c.cost else { return nil }
        let now = nowMs()
        let code = "PG-" + String((0..<8).map { _ in Array("0123456789ABCDEF").randomElement()! })
        let r = RedeemedCoupon(couponId: c.id, code: code, redeemedAt: now, expiresAt: now + Int64(c.validDays) * 86_400_000)
        repo.update { $0.coupons.append(r); $0.spentStars += c.cost }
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
