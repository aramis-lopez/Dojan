import Foundation

/// Contenido educativo compartido con Android (Resources/content.json).
/// Mantener ambos archivos idénticos: ../shared/content.json es la fuente.
struct Topic: Codable, Hashable { let id: String; let title: String; let icon: String }
struct Bin: Codable, Hashable { let id: String; let title: String; let kidTitle: String; let icon: String }
struct Habit: Codable, Hashable { var text: String = ""; var pesosMes: Int = 0; var kgMes: Double = 0 }
struct CardItem: Codable, Hashable { let text: String; let icon: String }
struct OptionItem: Codable, Hashable { let id: String; let text: String; let icon: String }
struct SortItem: Codable, Hashable { let text: String; let icon: String; let bin: String }

enum Exercise: Hashable {
    case choice(prompt: String, options: [OptionItem], answer: Int, explain: String)
    case trueFalse(prompt: String, answer: Bool, explain: String)
    case swipe(prompt: String, card: CardItem, left: String, right: String, answerLeft: Bool, explain: String)
    case sort(prompt: String, bins: [String], items: [SortItem], explain: String)

    var prompt: String {
        switch self {
        case .choice(let p, _, _, _), .trueFalse(let p, _, _), .swipe(let p, _, _, _, _, _), .sort(let p, _, _, _): p
        }
    }
    var explain: String {
        switch self {
        case .choice(_, _, _, let e), .trueFalse(_, _, let e), .swipe(_, _, _, _, _, let e), .sort(_, _, _, let e): e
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
struct Coupon: Codable, Hashable, Identifiable { let id: String; let title: String; let longTitle: String; let partner: String; let cost: Int; let icon: String; let validDays: Int }
struct EcoEvent: Codable, Hashable, Identifiable {
    let id: String; let title: String; let date: String; let time: String; let place: String; let type: String; let description: String
}
struct Tip: Codable, Hashable { let id: String; let topic: String; let trigger: String; let title: String; let detail: String; let pesosMes: Int; let kgMes: Double }
struct Factors: Codable {
    let kgPerKwh: Double, pesosPerKwh: Double, kgPerLiterWater: Double, pesosPerM3Water: Double
    let kgPerPesoGasoline: Double, kgPerPesoGasLP: Double, kgPerTreeYear: Double, kgCarPerMonth: Double, kgBusPerMonth: Double
}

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

    static let shared: Content = {
        let url = Bundle.main.url(forResource: "content", withExtension: "json")!
        let json = try! JSONSerialization.jsonObject(with: Data(contentsOf: url)) as! [String: Any]
        return Content(json: json)
    }()

    init(json: [String: Any]) {
        func arr(_ k: String) -> [[String: Any]] { json[k] as? [[String: Any]] ?? [] }
        topics = arr("topics").map { Topic(id: $0.s("id"), title: $0.s("title"), icon: $0.s("icon")) }
        bins = arr("bins").map { Bin(id: $0.s("id"), title: $0.s("title"), kidTitle: $0.s("kidTitle"), icon: $0.s("icon")) }
        lessons = arr("lessons").compactMap { Content.parseLesson($0) }
        adultQuiz = arr("adultQuiz").map(Content.parseQuiz)
        kidQuiz = arr("kidQuiz").map(Content.parseQuiz)
        missions = arr("missions").map { Mission(id: $0.s("id"), text: $0.s("text"), icon: $0.s("icon"), topic: $0.s("topic"), xp: $0.i("xp")) }
        waste = arr("waste").map {
            WasteInfo(label: $0.s("label"), name: $0.s("name"), icon: $0.s("icon"), bin: $0.s("bin"), points: $0.i("points"),
                      tip: $0.s("tip"), kidTip: $0.s("kidTip"),
                      ideas: ($0["ideas"] as? [[String: Any]] ?? []).map { CardItem(text: $0.s("title"), icon: $0.s("icon")) })
        }
        coupons = arr("coupons").map { Coupon(id: $0.s("id"), title: $0.s("title"), longTitle: $0.s("longTitle"), partner: $0.s("partner"), cost: $0.i("cost"), icon: $0.s("icon"), validDays: $0.i("validDays")) }
        events = arr("events").map(Content.parseEvent)
        tips = arr("tips").map { Tip(id: $0.s("id"), topic: $0.s("topic"), trigger: $0.s("trigger"), title: $0.s("title"), detail: $0.s("detail"), pesosMes: $0.i("pesosMes"), kgMes: $0.d("kgMes")) }
        let f = json["factors"] as? [String: Any] ?? [:]
        factors = Factors(kgPerKwh: f.d("kgPerKwh"), pesosPerKwh: f.d("pesosPerKwh"), kgPerLiterWater: f.d("kgPerLiterWater"),
                          pesosPerM3Water: f.d("pesosPerM3Water"), kgPerPesoGasoline: f.d("kgPerPesoGasoline"), kgPerPesoGasLP: f.d("kgPerPesoGasLP"),
                          kgPerTreeYear: f.d("kgPerTreeYear"), kgCarPerMonth: f.d("kgCarPerMonth"), kgBusPerMonth: f.d("kgBusPerMonth"))
    }

    func lessonsFor(_ topic: String, kid: Bool) -> [Lesson] { lessons.filter { $0.topic == topic && $0.audience == (kid ? "kid" : "adult") } }
    func bin(_ id: String) -> Bin { bins.first { $0.id == id } ?? bins[0] }
    func waste(_ label: String) -> WasteInfo? { waste.first { $0.label.lowercased() == label.lowercased() } }
    func topic(_ id: String) -> Topic { topics.first { $0.id == id } ?? topics[0] }

    static func parseEvent(_ o: [String: Any]) -> EcoEvent {
        EcoEvent(id: o.s("id"), title: o.s("title"), date: o.s("date"), time: o.s("time"), place: o.s("place"), type: o.s("type", "acopio"), description: o.s("description"))
    }

    static func parseLesson(_ o: [String: Any]) -> Lesson? {
        guard let id = o["id"] as? String, let title = o["title"] as? String else { return nil }
        let h = o["habit"] as? [String: Any] ?? [:]
        return Lesson(
            id: id, topic: o.s("topic"), audience: o.s("audience", "adult"), title: title, icon: o.s("icon", "leaf"),
            habit: Habit(text: h.s("text"), pesosMes: h.i("pesosMes"), kgMes: h.d("kgMes")),
            exercises: (o["exercises"] as? [[String: Any]] ?? []).compactMap(parseExercise)
        )
    }

    static func parseExercise(_ o: [String: Any]) -> Exercise? {
        let explain = o.s("explain")
        switch o["type"] as? String {
        case "choice":
            let opts = (o["options"] as? [[String: Any]] ?? []).enumerated().map { OptionItem(id: "\($0.offset)", text: $0.element.s("text"), icon: $0.element.s("icon", "leaf")) }
            guard !opts.isEmpty else { return nil }
            return .choice(prompt: o.s("prompt"), options: opts, answer: min(o.i("answer"), opts.count - 1), explain: explain)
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
