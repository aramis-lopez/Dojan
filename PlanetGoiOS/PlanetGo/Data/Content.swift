import Foundation

/// Contenido educativo compartido con Android (Resources/content.json).
/// Mantener ambos archivos idénticos: ../shared/content.json es la fuente.
struct Topic: Codable, Hashable { let id: String; let title: String; let icon: String }
struct Bin: Codable, Hashable { let id: String; let title: String; let kidTitle: String; let icon: String; var desc: String = "" }
struct Habit: Codable, Hashable { var text: String = ""; var pesosMes: Int = 0; var kgMes: Double = 0 }
struct CardItem: Codable, Hashable { let text: String; let icon: String }
struct OptionItem: Codable, Hashable { let id: String; let text: String; let icon: String }
struct SortItem: Codable, Hashable { let text: String; let icon: String; let bin: String }

enum Exercise: Hashable {
    case choice(prompt: String, options: [OptionItem], answer: Int, explain: String)
    case trueFalse(prompt: String, answer: Bool, explain: String)
    case swipe(prompt: String, card: CardItem, left: String, right: String, answerLeft: Bool, explain: String)
    case sort(prompt: String, bins: [String], items: [SortItem], explain: String)
    /// Tarjeta didáctica: Brote explica el concepto antes de practicar (no se califica).
    case info(title: String, text: String, icon: String)

    var isInfo: Bool { if case .info = self { true } else { false } }

    var prompt: String {
        switch self {
        case .choice(let p, _, _, _), .trueFalse(let p, _, _), .swipe(let p, _, _, _, _, _), .sort(let p, _, _, _): p
        case .info(let t, _, _): t
        }
    }
    var explain: String {
        switch self {
        case .choice(_, _, _, let e), .trueFalse(_, _, let e), .swipe(_, _, _, _, _, let e), .sort(_, _, _, let e): e
        case .info: ""
        }
    }
}

struct Lesson: Hashable, Identifiable {
    let id: String
    var topic: String
    var audience: String
    let title: String
    let icon: String
    let habit: Habit
    let exercises: [Exercise]
    var personalized = false
    var checkpoint = false
    /// Ejercicios que sí se califican (sin tarjetas didácticas).
    var graded: Int { exercises.filter { !$0.isInfo }.count }
}

struct QuizQuestion: Hashable {
    let id: String
    let prompt: String
    let options: [OptionItem]
    let knowledge: Bool
    let answer: String?
    let explain: String?
}

struct Mission: Codable, Hashable { let id: String; let text: String; let icon: String; let topic: String; let xp: Int }
struct WasteInfo: Hashable {
    let label: String; let name: String; let icon: String; let bin: String; let points: Int
    let tip: String; let kidTip: String; let ideas: [CardItem]
}
struct Coupon: Codable, Hashable, Identifiable { let id: String; let title: String; let longTitle: String; let partner: String; let icon: String; let validDays: Int }
struct Co2Source: Hashable { let icon: String; let label: String; let text: String }
struct Co2Info { let what: String; let kidWhat: String; let footprint: String; let sources: [Co2Source] }
struct EcoEvent: Codable, Hashable, Identifiable {
    let id: String; let title: String; let date: String; let time: String; let place: String; let type: String; let description: String
}
struct Tip: Codable, Hashable { let id: String; let topic: String; let trigger: String; let title: String; let detail: String; let pesosMes: Int; let kgMes: Double }
struct Factors: Codable {
    let kgPerKwh: Double, pesosPerKwh: Double, kgPerLiterWater: Double, pesosPerM3Water: Double
    let kgPerPesoGasoline: Double, kgPerPesoGasLP: Double, kgPerTreeYear: Double, kgCarPerMonth: Double, kgBusPerMonth: Double
}

/// Capa de un avatar: trazo SVG (viewBox 100x100) con relleno o contorno.
struct AvatarLayer { let d: String; let fill: String?; let stroke: String?; let width: CGFloat; let alpha: Double }
/// Avatar de perfil. Cada tema tiene dos: uno pensado para adultos y otro para peques (cualquiera puede elegir cualquiera).
struct AvatarDef: Identifiable { let id: String; let name: String; let topic: String; let kid: Bool; let bg: String; let blurb: String; let layers: [AvatarLayer] }

final class Content {
    let topics: [Topic]
    let bins: [Bin]
    let lessons: [Lesson]
    let adultQuiz: [QuizQuestion]
    let kidQuiz: [QuizQuestion]
    let missions: [Mission]
    let waste: [WasteInfo]
    let coupons: [Coupon]
    let events: [EcoEvent]
    let tips: [Tip]
    let factors: Factors
    let co2: Co2Info
    let avatars: [AvatarDef]

    static let shared: Content = {
        let url = Bundle.main.url(forResource: "content", withExtension: "json")!
        let json = try! JSONSerialization.jsonObject(with: Data(contentsOf: url)) as! [String: Any]
        return Content(json: json)
    }()

    init(json: [String: Any]) {
        func arr(_ k: String) -> [[String: Any]] { json[k] as? [[String: Any]] ?? [] }
        topics = arr("topics").map { Topic(id: $0.s("id"), title: $0.s("title"), icon: $0.s("icon")) }
        bins = arr("bins").map { Bin(id: $0.s("id"), title: $0.s("title"), kidTitle: $0.s("kidTitle"), icon: $0.s("icon"), desc: $0.s("desc")) }
        lessons = arr("lessons").compactMap { Content.parseLesson($0) }
        adultQuiz = arr("adultQuiz").map(Content.parseQuiz)
        kidQuiz = arr("kidQuiz").map(Content.parseQuiz)
        missions = arr("missions").map { Mission(id: $0.s("id"), text: $0.s("text"), icon: $0.s("icon"), topic: $0.s("topic"), xp: $0.i("xp")) }
        waste = arr("waste").map {
            WasteInfo(label: $0.s("label"), name: $0.s("name"), icon: $0.s("icon"), bin: $0.s("bin"), points: $0.i("points"),
                      tip: $0.s("tip"), kidTip: $0.s("kidTip"),
                      ideas: ($0["ideas"] as? [[String: Any]] ?? []).map { CardItem(text: $0.s("title"), icon: $0.s("icon")) })
        }
        coupons = arr("coupons").map { Coupon(id: $0.s("id"), title: $0.s("title"), longTitle: $0.s("longTitle"), partner: $0.s("partner"), icon: $0.s("icon"), validDays: $0.i("validDays")) }
        events = arr("events").map(Content.parseEvent)
        tips = arr("tips").map { Tip(id: $0.s("id"), topic: $0.s("topic"), trigger: $0.s("trigger"), title: $0.s("title"), detail: $0.s("detail"), pesosMes: $0.i("pesosMes"), kgMes: $0.d("kgMes")) }
        let f = json["factors"] as? [String: Any] ?? [:]
        factors = Factors(kgPerKwh: f.d("kgPerKwh"), pesosPerKwh: f.d("pesosPerKwh"), kgPerLiterWater: f.d("kgPerLiterWater"),
                          pesosPerM3Water: f.d("pesosPerM3Water"), kgPerPesoGasoline: f.d("kgPerPesoGasoline"), kgPerPesoGasLP: f.d("kgPerPesoGasLP"),
                          kgPerTreeYear: f.d("kgPerTreeYear"), kgCarPerMonth: f.d("kgCarPerMonth"), kgBusPerMonth: f.d("kgBusPerMonth"))
        avatars = arr("avatars").map { a in
            AvatarDef(id: a.s("id"), name: a.s("name"), topic: a.s("topic"), kid: a.b("kid"), bg: a.s("bg", "#E3F5E9"), blurb: a.s("blurb"),
                      layers: (a["layers"] as? [[String: Any]] ?? []).map { l in
                          AvatarLayer(d: l.s("d"), fill: l["fill"] as? String, stroke: l["stroke"] as? String,
                                      width: CGFloat((l["w"] as? NSNumber)?.doubleValue ?? 3), alpha: (l["a"] as? NSNumber)?.doubleValue ?? 1)
                      })
        }
        let c = json["co2"] as? [String: Any] ?? [:]
        co2 = Co2Info(what: c.s("what"), kidWhat: c.s("kidWhat"), footprint: c.s("footprint"),
                      sources: (c["sources"] as? [[String: Any]] ?? []).map { Co2Source(icon: $0.s("icon"), label: $0.s("label"), text: $0.s("text")) })
    }

    func lessonsFor(_ topic: String, kid: Bool) -> [Lesson] { lessons.filter { $0.topic == topic && $0.audience == (kid ? "kid" : "adult") } }
    func bin(_ id: String) -> Bin { bins.first { $0.id == id } ?? bins[0] }
    func waste(_ label: String) -> WasteInfo? { waste.first { $0.label.lowercased() == label.lowercased() } }
    func topic(_ id: String) -> Topic { topics.first { $0.id == id } ?? topics[0] }
    func avatar(_ id: String) -> AvatarDef? { avatars.first { $0.id == id } }

    /// Avatar según el perfil que salió del registro: el tema con el que empieza su plan (adultos) o su tema favorito (peques).
    /// Prefiere el del mismo tipo (adulto/peque) y evita repetir uno que ya use alguien de la familia.
    func pickAvatar(topic: String, kid: Bool, taken: [String] = []) -> String {
        let same = avatars.filter { $0.topic == topic }.sorted { ($0.kid == kid ? 0 : 1) < ($1.kid == kid ? 0 : 1) }
        return (same.first { !taken.contains($0.id) } ?? same.first ?? avatars.first { !taken.contains($0.id) } ?? avatars.first)?.id ?? ""
    }

    static func parseEvent(_ o: [String: Any]) -> EcoEvent {
        EcoEvent(id: o.s("id"), title: o.s("title"), date: o.s("date"), time: o.s("time"), place: o.s("place"), type: o.s("type", "acopio"), description: o.s("description"))
    }

    static func parseLesson(_ o: [String: Any]) -> Lesson? {
        guard let id = o["id"] as? String, let title = o["title"] as? String else { return nil }
        let h = o["habit"] as? [String: Any] ?? [:]
        return Lesson(
            id: id, topic: o.s("topic"), audience: o.s("audience", "adult"), title: title, icon: o.s("icon", "leaf"),
            habit: Habit(text: h.s("text"), pesosMes: h.i("pesosMes"), kgMes: h.d("kgMes")),
            exercises: (o["exercises"] as? [[String: Any]] ?? []).compactMap(parseExercise),
            checkpoint: o.b("checkpoint")
        )
    }

    static func parseExercise(_ o: [String: Any]) -> Exercise? {
        let explain = o.s("explain")
        switch o["type"] as? String {
        case "choice":
            let opts = (o["options"] as? [[String: Any]] ?? []).enumerated().map { OptionItem(id: "\($0.offset)", text: $0.element.s("text"), icon: $0.element.s("icon", "leaf")) }
            guard !opts.isEmpty else { return nil }
            // Se barajan las opciones para que la respuesta correcta no esté siempre en el mismo lugar.
            let correct = opts[min(o.i("answer"), opts.count - 1)]
            let shuffled = opts.shuffled()
            return .choice(prompt: o.s("prompt"), options: shuffled, answer: shuffled.firstIndex(of: correct) ?? 0, explain: explain)
        case "info":
            return .info(title: o.s("title"), text: o.s("text"), icon: o.s("icon", "leaf"))
        case "truefalse":
            return .trueFalse(prompt: o.s("prompt"), answer: o["answer"] as? Bool ?? true, explain: explain)
        case "swipe":
            let c = o["card"] as? [String: Any] ?? [:]
            return .swipe(prompt: o.s("prompt"), card: CardItem(text: c.s("text"), icon: c.s("icon", "leaf")),
                          left: o.s("left", "Ahorra"), right: o.s("right", "Gasta"), answerLeft: o.s("answer") == "left", explain: explain)
        case "sort":
            let items = (o["items"] as? [[String: Any]] ?? []).map { SortItem(text: $0.s("text"), icon: $0.s("icon", "trash"), bin: $0.s("bin")) }
            return .sort(prompt: o.s("prompt"), bins: o["bins"] as? [String] ?? [], items: items, explain: explain)
        default: return nil
        }
    }

    static func parseQuiz(_ o: [String: Any]) -> QuizQuestion {
        QuizQuestion(id: o.s("id"), prompt: o.s("prompt"),
                     options: (o["options"] as? [[String: Any]] ?? []).map { OptionItem(id: $0.s("id"), text: $0.s("text"), icon: $0.s("icon", "leaf")) },
                     knowledge: o["knowledge"] as? Bool ?? false, answer: o["answer"] as? String, explain: o["explain"] as? String)
    }
}

extension Dictionary where Key == String, Value == Any {
    func s(_ k: String, _ def: String = "") -> String { (self[k] as? String) ?? (self[k].map { "\($0)" } ?? def) }
    func i(_ k: String, _ def: Int = 0) -> Int { (self[k] as? NSNumber)?.intValue ?? (self[k] as? Int) ?? def }
    func d(_ k: String, _ def: Double = 0) -> Double { (self[k] as? NSNumber)?.doubleValue ?? (self[k] as? Double) ?? def }
    func b(_ k: String, _ def: Bool = false) -> Bool { (self[k] as? Bool) ?? (self[k] as? NSNumber)?.boolValue ?? def }
    func l(_ k: String) -> Int64 { (self[k] as? NSNumber)?.int64Value ?? 0 }
}
