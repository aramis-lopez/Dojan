import Foundation
import UIKit
import FirebaseCore
import FirebaseAuth
import FirebaseFirestore
import GoogleSignIn

enum AuthState: Equatable {
    case loading, signedOut
    case signedIn(uid: String, name: String, email: String, demo: Bool)
}

enum FirebaseSetup {
    /// La app arranca aunque falte GoogleService-Info.plist (solo modo demo).
    static var available = false
    static func configure() {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        FirebaseApp.configure()
        available = true
    }
}

/// Fuente de datos única: Firebase Auth + Firestore, con modo demo local.
/// Las escrituras se aplican primero en memoria (UI instantánea) y luego se sincronizan.
@Observable
final class Repository {
    private(set) var auth: AuthState = .loading
    private(set) var family: Family?
    private(set) var familyLoaded = false
    private(set) var receipts: [Receipt] = []
    private(set) var sensors = SensorState()
    private(set) var events: [EcoEvent]

    @ObservationIgnored private let content: Content
    @ObservationIgnored private let defaults = UserDefaults.standard
    @ObservationIgnored private var familyReg: ListenerRegistration?
    @ObservationIgnored private var receiptsReg: ListenerRegistration?
    @ObservationIgnored private var deviceReg: ListenerRegistration?
    @ObservationIgnored private var eventsReg: ListenerRegistration?
    @ObservationIgnored private var listenedDevice = ""

    private var db: Firestore? { FirebaseSetup.available ? Firestore.firestore() : nil }
    private var isDemo: Bool { if case .signedIn(_, _, _, true) = auth { true } else { false } }
    private var uid: String? { if case .signedIn(let u, _, _, _) = auth { u } else { nil } }

    init(content: Content) {
        self.content = content
        events = content.events
        if defaults.bool(forKey: "demo") {
            startDemo()
        } else if FirebaseSetup.available, let user = Auth.auth().currentUser {
            onSignedIn(uid: user.uid, name: user.displayName ?? "", email: user.email ?? "")
        } else {
            auth = .signedOut
        }
        listenEvents()
    }

    // MARK: Autenticación

    func signInWithGoogle() async throws {
        guard FirebaseSetup.available, let clientID = FirebaseApp.app()?.options.clientID else {
            throw NSError(domain: "PlanetGo", code: 1, userInfo: [NSLocalizedDescriptionKey: "Falta GoogleService-Info.plist"])
        }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        guard let root = UIApplication.shared.connectedScenes.compactMap({ ($0 as? UIWindowScene)?.keyWindow?.rootViewController }).first else { return }
        let result = try await GIDSignIn.sharedInstance.signIn(withPresenting: root.topMost)
        guard let idToken = result.user.idToken?.tokenString else { throw NSError(domain: "PlanetGo", code: 2) }
        let credential = GoogleAuthProvider.credential(withIDToken: idToken, accessToken: result.user.accessToken.tokenString)
        let user = try await Auth.auth().signIn(with: credential).user
        defaults.set(false, forKey: "demo")
        onSignedIn(uid: user.uid, name: user.displayName ?? result.user.profile?.name ?? "", email: user.email ?? "")
    }

    func startDemo() {
        defaults.set(true, forKey: "demo")
        auth = .signedIn(uid: "demo", name: "", email: "", demo: true)
        if let data = defaults.data(forKey: "demo_family"), let m = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            family = Family(id: "demo", map: m)
            listenDevice(family?.deviceCode ?? "")
        }
        if let data = defaults.data(forKey: "demo_receipts"), let a = try? JSONSerialization.jsonObject(with: data) as? [[String: Any]] {
            receipts = a.map(Receipt.init(map:)).sorted { $0.createdAt > $1.createdAt }
        }
        familyLoaded = true
    }

    func signOut() {
        detach()
        if FirebaseSetup.available { try? Auth.auth().signOut(); GIDSignIn.sharedInstance.signOut() }
        defaults.set(false, forKey: "demo"); defaults.removeObject(forKey: "profile")
        family = nil; receipts = []; sensors = SensorState(); familyLoaded = false
        auth = .signedOut
    }

    private func onSignedIn(uid: String, name: String, email: String) {
        auth = .signedIn(uid: uid, name: name, email: email, demo: false)
        familyLoaded = false
        guard let db else { familyLoaded = true; return }
        familyReg?.remove()
        familyReg = db.collection("families").document(uid).addSnapshotListener { [weak self] snap, err in
            guard let self else { return }
            if err != nil { self.familyLoaded = true; return }
            if let data = snap?.data() {
                let fam = Family(id: uid, map: data)
                if let local = self.family, fam.updatedAt < local.updatedAt - 1 { } else { self.family = fam }
                self.listenDevice(fam.deviceCode)
            } else if snap?.metadata.isFromCache == true {
                return // caché vacía: esperamos al servidor
            } else {
                self.family = nil
            }
            self.familyLoaded = true
        }
        receiptsReg?.remove()
        receiptsReg = db.collection("families").document(uid).collection("receipts").addSnapshotListener { [weak self] snap, _ in
            self?.receipts = (snap?.documents.map { Receipt(map: $0.data()) } ?? []).sorted { $0.createdAt > $1.createdAt }
        }
    }

    private func detach() {
        familyReg?.remove(); receiptsReg?.remove(); deviceReg?.remove()
        familyReg = nil; receiptsReg = nil; deviceReg = nil; listenedDevice = ""
    }

    // MARK: Familia

    func save(_ f: Family) {
        var updated = f
        updated.updatedAt = nowMs()
        family = updated
        listenDevice(updated.deviceCode)
        if isDemo {
            defaults.set(try? JSONSerialization.data(withJSONObject: updated.map), forKey: "demo_family")
            return
        }
        guard let uid else { return }
        db?.collection("families").document(uid).setData(updated.map)
    }

    func update(_ block: (inout Family) -> Void) {
        guard var f = family else { return }
        block(&f)
        save(f)
    }

    func updateProfile(_ id: String, _ block: (inout Profile) -> Void) {
        update { f in
            if let i = f.profiles.firstIndex(where: { $0.id == id }) { block(&f.profiles[i]) }
        }
    }

    func addReceipt(_ r: Receipt) {
        var withKg = r
        withKg.kg = Footprint.receiptKg(r, content.factors)
        receipts = ([withKg] + receipts.filter { $0.id != r.id }).sorted { $0.createdAt > $1.createdAt }
        if isDemo { persistDemoReceipts(); return }
        guard let uid else { return }
        db?.collection("families").document(uid).collection("receipts").document(withKg.id).setData(withKg.map, merge: true)
    }

    func deleteReceipt(_ r: Receipt) {
        receipts.removeAll { $0.id == r.id }
        if isDemo { persistDemoReceipts(); return }
        guard let uid else { return }
        db?.collection("families").document(uid).collection("receipts").document(r.id).delete()
    }

    private func persistDemoReceipts() {
        defaults.set(try? JSONSerialization.data(withJSONObject: receipts.map(\.map)), forKey: "demo_receipts")
    }

    /// Borra todos los datos de la familia (y la cuenta si es posible).
    func deleteAllData() async {
        if isDemo {
            ["demo", "demo_family", "demo_receipts", "profile"].forEach { defaults.removeObject(forKey: $0) }
        } else if let uid, let db {
            let ref = db.collection("families").document(uid)
            if let docs = try? await ref.collection("receipts").getDocuments() {
                for d in docs.documents { try? await d.reference.delete() }
            }
            if let code = family?.deviceCode, !code.isEmpty { try? await db.collection("devices").document(code).delete() }
            try? await ref.delete()
            try? await Auth.auth().currentUser?.delete()
        }
        signOut()
    }

    // MARK: Medidores y eventos

    private func listenDevice(_ code: String) {
        guard code != listenedDevice else { return }
        deviceReg?.remove(); deviceReg = nil
        listenedDevice = code
        guard !code.isEmpty, let db else { sensors = SensorState(); return }
        deviceReg = db.collection("devices").document(code).addSnapshotListener { [weak self] snap, _ in
            if let data = snap?.data(), snap?.exists == true { self?.sensors = SensorState(map: data) } else { self?.sensors = SensorState() }
        }
    }

    /// Registra el código de medidores para que el simulador web pueda escribir en él.
    func registerDevice(_ code: String) {
        guard let uid, !isDemo else { return }
        db?.collection("devices").document(code).setData(["familyId": uid, "createdAt": nowMs()], merge: true)
    }

    private func listenEvents() {
        guard let db else { return }
        eventsReg = db.collection("events").addSnapshotListener { [weak self] snap, _ in
            guard let self else { return }
            let remote = snap?.documents.map { d -> EcoEvent in var m = d.data(); m["id"] = d.documentID; return Content.parseEvent(m) } ?? []
            var merged = Dictionary(uniqueKeysWithValues: self.content.events.map { ($0.id, $0) })
            for e in remote { merged[e.id] = e }
            self.events = merged.values.sorted { $0.date + $0.time < $1.date + $1.time }
        }
    }

    var savedProfileId: String? {
        get { defaults.string(forKey: "profile") }
        set { defaults.set(newValue, forKey: "profile") }
    }
}

extension UIViewController {
    var topMost: UIViewController { presentedViewController?.topMost ?? self }
}
