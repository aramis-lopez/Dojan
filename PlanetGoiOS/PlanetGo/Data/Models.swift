import Foundation

/*
 Modelo de datos en Firestore (idéntico a Android):
  families/{uid}                 -> Family (perfiles, ajustes, aprobaciones, cupones)
  families/{uid}/receipts/{id}   -> Receipt
  devices/{deviceCode}           -> lecturas de los medidores (escritas por el simulador web)
  events/{id}                    -> eventos públicos (opcional)
*/

func nowMs() -> Int64 { Int64(Date().timeIntervalSince1970 * 1000) }
func shortId(_ n: Int = 8) -> String { String(UUID().uuidString.replacingOccurrences(of: "-", with: "").lowercased().prefix(n)) }

enum Day {
    static let fmt: DateFormatter = { let f = DateFormatter(); f.calendar = Calendar(identifier: .gregorian); f.locale = Locale(identifier: "en_US_POSIX"); f.dateFormat = "yyyy-MM-dd"; return f }()
    static let monthFmt: DateFormatter = { let f = DateFormatter(); f.calendar = Calendar(identifier: .gregorian); f.locale = Locale(identifier: "en_US_POSIX"); f.dateFormat = "yyyy-MM"; return f }()
    static var today: String { fmt.string(from: Date()) }
    static func string(_ d: Date) -> String { fmt.string(from: d) }
    static func date(_ s: String) -> Date? { fmt.date(from: s) }
    static func offset(_ days: Int, from: Date = Date()) -> Date { Calendar.current.date(byAdding: .day, value: days, to: from)! }
    static func month(_ offset: Int = 0) -> String { monthFmt.string(from: Calendar.current.date(byAdding: .month, value: offset, to: Date())!) }
    static func monthName(_ ym: String) -> String {
        guard let d = monthFmt.date(from: ym) else { return ym }
        let f = DateFormatter(); f.locale = Locale(identifier: "es_MX"); f.dateFormat = "LLLL"; return f.string(from: d)
    }
    static func pretty(_ iso: String, weekday: Bool = true) -> String {
        guard let d = date(iso) else { return iso }
        let f = DateFormatter(); f.locale = Locale(identifier: "es_MX"); f.dateFormat = weekday ? "EEEE d 'de' MMMM" : "d 'de' MMMM"; return f.string(from: d)
    }
}

struct Profile: Identifiable, Hashable {
    static let parentRole = "parent", kidRole = "kid"
    var id: String = shortId()
    var name: String
    var role: String = Profile.kidRole
    var colorIndex = 0
    var age = 0
    var xp = 0
    var stars = 0
    var streak = 0
    var lastActiveDay = ""
    var progress: [String: Int] = [:]
    var quizDone = false
    var favoriteTopic = ""
    var lessonsDone = 0
    var scans = 0
    var missionDay = ""
    var createdAt: Int64 = nowMs()
    /// Id del avatar (ver "avatars" en content.json); vacío = inicial con color.
    var avatar = ""

    var isKid: Bool { role == Profile.kidRole }

    /// Racha visible: si no jugó ayer ni hoy se muestra en 0 (sin castigos ni mensajes negativos).
    var visibleStreak: Int {
        lastActiveDay == Day.today || lastActiveDay == Day.string(Day.offset(-1)) ? streak : 0
    }

    var map: [String: Any] {
        ["id": id, "name": name, "role": role, "colorIndex": colorIndex, "age": age, "xp": xp, "stars": stars, "streak": streak,
         "lastActiveDay": lastActiveDay, "progress": progress, "quizDone": quizDone, "favoriteTopic": favoriteTopic,
         "lessonsDone": lessonsDone, "scans": scans, "missionDay": missionDay, "createdAt": createdAt, "avatar": avatar]
    }

    init(name: String, role: String = Profile.kidRole, colorIndex: Int = 0, age: Int = 0, quizDone: Bool = false, createdAt: Int64 = nowMs()) {
        self.name = name; self.role = role; self.colorIndex = colorIndex; self.age = age; self.quizDone = quizDone; self.createdAt = createdAt
    }

    init(map m: [String: Any]) {
        id = m.s("id", shortId()); name = m.s("name"); role = m.s("role", Profile.kidRole); colorIndex = m.i("colorIndex"); age = m.i("age")
        xp = m.i("xp"); stars = m.i("stars"); streak = m.i("streak"); lastActiveDay = m.s("lastActiveDay")
        progress = (m["progress"] as? [String: Any] ?? [:]).mapValues { ($0 as? NSNumber)?.intValue ?? 0 }
        quizDone = m.b("quizDone"); favoriteTopic = m.s("favoriteTopic"); lessonsDone = m.i("lessonsDone"); scans = m.i("scans")
        missionDay = m.s("missionDay"); createdAt = m.l("createdAt"); avatar = m.s("avatar")
    }
}

struct Approval: Identifiable, Hashable {
    var id = shortId()
    var profileId: String
    var profileName: String
    var text: String
    var xp: Int
    var createdAt = nowMs()
    var map: [String: Any] { ["id": id, "profileId": profileId, "profileName": profileName, "text": text, "xp": xp, "createdAt": createdAt] }
    init(profileId: String, profileName: String, text: String, xp: Int) { self.profileId = profileId; self.profileName = profileName; self.text = text; self.xp = xp }
    init(map m: [String: Any]) { id = m.s("id"); profileId = m.s("profileId"); profileName = m.s("profileName"); text = m.s("text"); xp = m.i("xp", 10); createdAt = m.l("createdAt") }
}

struct RedeemedCoupon: Identifiable, Hashable {
    var id = shortId()
    var couponId: String
    var code: String
    var redeemedAt: Int64
    var expiresAt: Int64
    var map: [String: Any] { ["id": id, "couponId": couponId, "code": code, "redeemedAt": redeemedAt, "expiresAt": expiresAt] }
    init(couponId: String, code: String, redeemedAt: Int64, expiresAt: Int64) { self.couponId = couponId; self.code = code; self.redeemedAt = redeemedAt; self.expiresAt = expiresAt }
    init(map m: [String: Any]) { id = m.s("id"); couponId = m.s("couponId"); code = m.s("code"); redeemedAt = m.l("redeemedAt"); expiresAt = m.l("expiresAt") }
}

struct Family: Hashable {
    var id: String
    var name = ""
    var profiles: [Profile] = []
    var quiz: [String: String] = [:]
    var onboarded = false
    var premium = false
    var premiumSince: Int64 = 0
    var deviceCode = ""
    var sensorsRequested = false
    var kidsChatEnabled = true
    var pinHash = ""
    var approvals: [Approval] = []
    var coupons: [RedeemedCoupon] = []
    var spentStars = 0
    var rsvp: [String] = []
    var updatedAt: Int64 = nowMs()

    var parent: Profile? { profiles.first { !$0.isKid } }
    var kids: [Profile] { profiles.filter(\.isKid) }
    var familyStars: Int { max(0, profiles.reduce(0) { $0 + $1.stars } - spentStars) }
    func profile(_ id: String?) -> Profile? { profiles.first { $0.id == id } }

    init(id: String) { self.id = id }

    var map: [String: Any] {
        ["name": name, "profiles": Dictionary(uniqueKeysWithValues: profiles.map { ($0.id, $0.map) }), "quiz": quiz, "onboarded": onboarded,
         "premium": premium, "premiumSince": premiumSince, "deviceCode": deviceCode, "sensorsRequested": sensorsRequested,
         "kidsChatEnabled": kidsChatEnabled, "pinHash": pinHash, "approvals": approvals.map(\.map), "coupons": coupons.map(\.map),
         "spentStars": spentStars, "rsvp": rsvp, "updatedAt": nowMs()]
    }

    init(id: String, map m: [String: Any]) {
        self.id = id
        name = m.s("name")
        profiles = ((m["profiles"] as? [String: Any])?.values.compactMap { ($0 as? [String: Any]).map(Profile.init(map:)) } ?? [])
            .sorted { ($0.isKid ? 1 : 0, $0.createdAt) < ($1.isKid ? 1 : 0, $1.createdAt) }
        quiz = (m["quiz"] as? [String: Any] ?? [:]).mapValues { "\($0)" }
        onboarded = m.b("onboarded"); premium = m.b("premium"); premiumSince = m.l("premiumSince"); deviceCode = m.s("deviceCode")
        sensorsRequested = m.b("sensorsRequested"); kidsChatEnabled = m.b("kidsChatEnabled", true); pinHash = m.s("pinHash")
        approvals = (m["approvals"] as? [[String: Any]] ?? []).map(Approval.init(map:))
        coupons = (m["coupons"] as? [[String: Any]] ?? []).map(RedeemedCoupon.init(map:))
        spentStars = m.i("spentStars"); rsvp = m["rsvp"] as? [String] ?? []; updatedAt = m.l("updatedAt")
    }
}

/// Recibo capturado: luz, agua, gas o transporte.
struct Receipt: Identifiable, Hashable {
    static let luz = "luz", agua = "agua", gas = "gas", transporte = "transporte"
    static let types = [luz, agua, gas, transporte]

    var id = shortId(10)
    var type: String
    var month = Day.month()
    var amount: Double = 0
    var quantity: Double = 0
    var bimonthly = false
    var kg: Double = 0
    var note = ""
    var fromAi = false
    var createdAt = nowMs()

    var map: [String: Any] {
        ["id": id, "type": type, "month": month, "amount": amount, "quantity": quantity, "bimonthly": bimonthly, "kg": kg, "note": note, "fromAi": fromAi, "createdAt": createdAt]
    }

    init(type: String, month: String = Day.month(), amount: Double = 0, quantity: Double = 0, bimonthly: Bool = false, fromAi: Bool = false) {
        self.type = type; self.month = month; self.amount = amount; self.quantity = quantity; self.bimonthly = bimonthly; self.fromAi = fromAi
    }
    init(map m: [String: Any]) {
        id = m.s("id"); type = m.s("type", Receipt.luz); month = m.s("month", Day.month()); amount = m.d("amount"); quantity = m.d("quantity")
        bimonthly = m.b("bimonthly"); kg = m.d("kg"); note = m.s("note"); fromAi = m.b("fromAi"); createdAt = m.l("createdAt")
    }

    static func label(_ t: String) -> String { ["luz": "Luz", "agua": "Agua", "gas": "Gas", "transporte": "Transporte"][t] ?? t }
    static func icon(_ t: String) -> String { ["luz": "bulb", "agua": "drop", "gas": "fire", "transporte": "car"][t] ?? "leaf" }
    static func unit(_ t: String) -> String { ["luz": "kWh", "agua": "m³", "gas": "litros", "transporte": "litros"][t] ?? "" }
}

struct DayReading: Hashable { let day: String; let kwh: Double; let liters: Double }

/// Lecturas de los medidores IoT (simulador web en Vercel).
struct SensorState: Hashable {
    var connected = false
    var waterTodayL: Double = 0
    var flowLpm: Double = 0
    var powerTodayKwh: Double = 0
    var watts: Double = 0
    var history: [DayReading] = []
    var updatedAt: Int64 = 0

    /// El simulador manda latidos cada pocos segundos.
    var live: Bool { connected && nowMs() - updatedAt < 30_000 }

    init() {}
    init(map m: [String: Any]) {
        let water = m["water"] as? [String: Any] ?? [:]
        let power = m["power"] as? [String: Any] ?? [:]
        connected = true
        waterTodayL = water.d("todayLiters"); flowLpm = water.d("flowLpm")
        powerTodayKwh = power.d("todayKwh"); watts = power.d("watts")
        history = (m["history"] as? [String: Any] ?? [:]).compactMap { day, v in
            guard let d = v as? [String: Any] else { return nil }
            return DayReading(day: day, kwh: d.d("kwh"), liters: d.d("liters"))
        }.sorted { $0.day < $1.day }
        updatedAt = m.l("updatedAt")
    }
}

struct ChatMessage: Identifiable, Hashable { var id = UUID(); let fromUser: Bool; let text: String }
