import Foundation
import UIKit
import FirebaseAI

/// Contexto que Brote recibe en cada conversación para responder de forma personal.
struct BroteContext {
    let profileName: String
    let kid: Bool
    let familyName: String
    let quiz: [String: String]
    let footprintSummary: String
    let events: [EcoEvent]
    let premium: Bool
}

/// Recomendación: qué hacer, por qué aplica a esta casa y cómo hacerlo.
struct AiTip: Hashable { let title: String; let detail: String; let pesosMes: Int; let kgMes: Double; var why: String = "" }
struct AiAnalysis { let summary: String; let tips: [AiTip]; var highlights: [String] = [] }
struct AiReceipt { let type: String; let amount: Double; let quantity: Double; let bimonthly: Bool; let month: String? }

/// Brote, el amigo virtual. Usa Gemini mediante Firebase AI Logic (sin API keys en la app).
/// Activa "Firebase AI Logic" con la Gemini Developer API en la consola de Firebase.
/// Si la IA no está disponible, responde con conocimiento local para que la demo nunca se quede muda.
enum BroteAI {
    /// Se prueban en orden; el primero que responda se recuerda.
    private static let models = ["gemini-3.6-flash", "gemini-3.5-flash", "gemini-2.5-flash"]
    private static var workingModel: String?

    private static func persona(_ c: BroteContext) -> String {
        var s = "Eres Brote, un arbolito verde, alegre y amable, mascota de la app PlanetGo (ODS 13: Acción por el clima). "
        s += "Hablas español de México, con frases cortas y cálidas. Nunca asustas ni culpas: motivas con pasos pequeños y positivos. "
        if c.kid {
            s += "Hablas con \(c.profileName), un niño o niña. Usa palabras muy sencillas, máximo 3 frases, ejemplos de juego y algún emoji. "
            s += "No pidas datos personales, no menciones dinero ni temas de adultos. Si preguntan algo fuera de cuidar el planeta, redirige con cariño. "
        } else {
            s += "Hablas con \(c.profileName), adulto de la familia \(c.familyName). Da consejos prácticos con ahorro en pesos y CO₂ evitado. Máximo 5 frases. "
        }
        s += "Temas: separar residuos (botes: orgánicos verde, reciclables azul, no reciclables gris, manejo especial naranja), segundos usos de residuos, "
        s += "ahorro de luz, agua y gas, transporte, campañas de reciclaje y puntos de acopio. "
        if !c.quiz.isEmpty { s += "Rutina de la familia: \(c.quiz.map { "\($0.key)=\($0.value)" }.joined(separator: ", ")). " }
        if !c.footprintSummary.isEmpty { s += "Huella del hogar: \(c.footprintSummary). " }
        if !c.events.isEmpty {
            s += "Eventos y campañas cercanas en PlanetGo: " + c.events.prefix(6).map { "\($0.title) el \(Day.pretty($0.date)) a las \($0.time) en \($0.place)" }.joined(separator: "; ")
            s += ". Si preguntan dónde llevar residuos, recomienda estos eventos o centros de acopio de su municipio. "
        }
        return s + "No inventes direcciones exactas."
    }

    private static func model(_ system: String, json: Bool, name: String) -> GenerativeModel {
        FirebaseAI.firebaseAI(backend: .googleAI()).generativeModel(
            modelName: name,
            generationConfig: GenerationConfig(temperature: 0.7, responseMIMEType: json ? "application/json" : nil),
            systemInstruction: ModelContent(role: "system", parts: system)
        )
    }

    private static func withModel<T>(_ system: String, json: Bool, _ block: (GenerativeModel) async throws -> T) async throws -> T {
        guard FirebaseSetup.available else { throw NSError(domain: "PlanetGo", code: 10) }
        let candidates = workingModel.map { w in [w] + models.filter { $0 != w } } ?? models
        var last: Error = NSError(domain: "PlanetGo", code: 11)
        for name in candidates {
            do {
                let r = try await block(model(system, json: json, name: name))
                workingModel = name
                return r
            } catch { last = error }
        }
        throw last
    }

    static func reply(_ c: BroteContext, history: [ChatMessage], message: String) async -> String {
        do {
            let text = try await withModel(persona(c), json: false) { m in
                let chat = m.startChat(history: history.suffix(12).map { ModelContent(role: $0.fromUser ? "user" : "model", parts: $0.text) })
                return try await chat.sendMessage(message).text ?? ""
            }
            let t = text.trimmingCharacters(in: .whitespacesAndNewlines)
            return t.isEmpty ? fallbackReply(message, c) : t
        } catch {
            return fallbackReply(message, c)
        }
    }

    /// Lección hecha a la medida (mismo esquema JSON que content.json).
    static func personalLesson(_ c: BroteContext, topic: String, topicTitle: String) async -> Lesson? {
        let audience = c.kid ? "kid" : "adult"
        let prompt = """
        Crea una micro-lección de 1 a 2 minutos sobre "\(topicTitle)" para \(c.kid ? "un niño de primaria (lenguaje muy sencillo)" : "un adulto en México (incluye ahorro en pesos)").
        Personalízala con su rutina. Empieza con una tarjeta que enseñe un concepto nuevo (no repitas lo obvio) y luego 4 ejercicios para practicarlo.
        Responde SOLO JSON con este esquema:
        {"id":"ai-\(topic)","topic":"\(topic)","audience":"\(audience)","title":"(máx 4 palabras)","icon":"leaf",
         "habit":{"text":"hábito concreto","pesosMes":entero,"kgMes":número},
         "exercises":[ {"type":"info","title":"(máx 5 palabras)","text":"explicación clara de 2 o 3 frases con un dato concreto","icon":"..."},
           y después 4 ejercicios mezclando estos tipos:
           {"type":"choice","prompt":"...","options":[{"text":"...","icon":"..."},{"text":"...","icon":"..."},{"text":"...","icon":"..."}],"answer":0,"explain":"..."},
           {"type":"truefalse","prompt":"...","answer":true,"explain":"..."},
           {"type":"swipe","prompt":"¿Ahorra o gasta?","card":{"text":"...","icon":"..."},"left":"Ahorra","right":"Gasta","answer":"left","explain":"..."}
         ]}
        Íconos permitidos: plug,bulb,sun,tv,fridge,washer,fan,bolt,drop,shower,faucet,toilet,bucket,car,bus,bike,walk,tree,leaf,wind,smoke,cloud,fire,factory,trash,recycle,battery,bottle,box,paper,apple,can,glass,shirt,shoe,bag,cup,seed,worm,fish,money,clock,home,plant,earth,heart,tools,store,phone.
        Varía la posición de la respuesta correcta. Explicaciones positivas de máximo 15 palabras.
        """
        guard let text = try? await withModel(persona(c), json: true, { try await $0.generateContent(prompt).text ?? "" }),
              let o = jsonObject(text), var lesson = Content.parseLesson(o), lesson.graded >= 3 else { return nil }
        lesson.topic = topic; lesson.audience = audience; lesson.personalized = true
        return lesson
    }

    /// Premium: lee la foto de un recibo y extrae los datos.
    static func readReceipt(_ c: BroteContext, photo: UIImage) async -> AiReceipt? {
        let prompt = """
        Analiza esta foto de un recibo mexicano (CFE luz, agua, gas LP o ticket de gasolina).
        Responde SOLO JSON: {"type":"luz|agua|gas|transporte","amount":total en pesos,"quantity":consumo (kWh, m3 o litros, 0 si no aparece),"bimonthly":true si el periodo es bimestral,"month":"AAAA-MM del fin del periodo o null"}
        """
        guard let text = try? await withModel(persona(c), json: true, { try await $0.generateContent(photo, prompt).text ?? "" }),
              let o = jsonObject(text) else { return nil }
        let month = o["month"] as? String
        return AiReceipt(type: o.s("type", "luz"), amount: o.d("amount"), quantity: o.d("quantity"), bimonthly: o.b("bimonthly"),
                         month: month?.range(of: #"^\d{4}-\d{2}$"#, options: .regularExpression) != nil ? month : nil)
    }

    /// Premium: análisis de rutina y consumo con recomendaciones de doble resultado ($ y CO₂).
    static func analyzeMonth(_ c: BroteContext, data: String) async -> AiAnalysis? {
        let prompt = """
        Datos reales de este hogar: \(data)
        Haz un análisis CONCRETO y fácil de entender para una familia sin conocimientos técnicos:
        - "summary": 2 frases que digan cuál es su mayor fuente de CO₂ y qué significa, usando sus números (kg, pesos, días). Tono positivo, sin culpas.
        - "highlights": 3 hallazgos cortos y específicos con números (ej. "El martes usaron 11.8 kWh, casi el doble de su promedio de 6.4").
        - "tips": 3 recomendaciones opcionales; cada una con "title" (acción concreta, máx 7 palabras), "why" (por qué aplica a ESTE hogar citando sus datos),
          "detail" (cómo hacerlo paso a paso, máx 25 palabras), "pesosMes" (ahorro mensual estimado, entero) y "kgMes" (CO₂ evitado al mes).
        No inventes datos que no estén arriba; si faltan, dilo y sugiere subir recibos o conectar medidores.
        Responde SOLO JSON: {"summary":"...","highlights":["..."],"tips":[{"title":"...","why":"...","detail":"...","pesosMes":0,"kgMes":0}]}
        """
        guard let text = try? await withModel(persona(c), json: true, { try await $0.generateContent(prompt).text ?? "" }),
              let o = jsonObject(text) else { return nil }
        let tips = (o["tips"] as? [[String: Any]] ?? []).map { AiTip(title: $0.s("title"), detail: $0.s("detail"), pesosMes: $0.i("pesosMes"), kgMes: $0.d("kgMes"), why: $0.s("why")) }
        let summary = o.s("summary")
        return summary.isEmpty ? nil : AiAnalysis(summary: summary, tips: tips, highlights: o["highlights"] as? [String] ?? [])
    }

    private static func jsonObject(_ s: String) -> [String: Any]? {
        guard let a = s.firstIndex(of: "{"), let b = s.lastIndex(of: "}"), a < b else { return nil }
        return (try? JSONSerialization.jsonObject(with: Data(s[a...b].utf8))) as? [String: Any]
    }

    /// Respuestas locales cuando no hay conexión con la IA.
    static func fallbackReply(_ message: String, _ c: BroteContext) -> String {
        let m = message.lowercased()
        let next = c.events.first
        func has(_ words: String...) -> Bool { words.contains { m.contains($0) } }
        if has("pila", "bater") {
            return c.kid ? "¡Las pilas nunca van a la basura! 🔋 Pídele a un adulto que las guarde en un frasco y las lleven a un punto de acopio."
                : "Nunca a la basura: guárdalas en un frasco con tapa y llévalas a un punto de acopio." + (next.map { " Por cierto, hay \"\($0.title)\" el \(Day.pretty($0.date)) en \($0.place)." } ?? "")
        }
        if has("campa", "evento", "dónde", "donde", "acopio") {
            if let e = next { return "¡Hay campañas cerca! La próxima es \"\(e.title)\" el \(Day.pretty(e.date)) a las \(e.time) en \(e.place). Revisa la pestaña Eventos para ver todas. 🌱" }
            return "Revisa la pestaña Eventos: ahí aparecen las campañas de reciclaje y acopio cercanas."
        }
        if has("botella", "pet", "plást", "plast") { return "Con una botella PET puedes hacer una maceta, un comedero para aves o un regador. Si no la vas a reusar: vacía, aplastada y al bote de reciclables. ♻️" }
        if has("cart", "caja") { return "El cartón sirve para organizadores, casitas o semilleros. Si lo reciclas, aplánalo y que esté seco. 📦" }
        if has("ropa", "zapato") { return "Si aún sirve, dónala o intercámbiala. Si no, conviértela en trapos o bolsas de tela. 👕" }
        if has("vidrio", "frasco") { return "Los frascos son geniales para guardar semillas, especias o hacer floreros. El vidrio se recicla infinitas veces. 🫙" }
        if has("lata", "metal") { return "Las latas pueden ser portalápices o macetas. Para reciclarlas, enjuágalas y aplástalas. 🥫" }
        if has("idea", "reus", "recicl") { return "Algunas ideas: botellas → macetas, frascos → organizadores, cartón → juguetes, cáscaras → composta. ¿Qué residuo tienes a la mano? Escanéalo y te digo más. 🌿" }
        if has("luz", "energ", "cfe") {
            return c.kid ? "¡Apaga la luz al salir y desconecta cargadores! Así cazas fantasmas de energía. 👻💡"
                : "Tres pasos rápidos: focos LED, multicontacto apagado de noche y lavadora con carga completa. Pueden ahorrarte más de $150 al mes."
        }
        if has("agua", "ducha", "fuga") {
            return c.kid ? "Cierra la llave al cepillarte y báñate lo que dura una canción. 🎵💧" : "Duchas de 5 minutos y revisar fugas del escusado pueden ahorrarte unos $90 al mes y miles de litros."
        }
        if has("compost", "orgán", "organ") { return "Para empezar una composta: un bote con tapa, capas de cáscaras y hojas secas, y moverla cada semana. Nada de carne ni lácteos. 🪱" }
        if has("hola", "hey") { return "¡Hola, \(c.profileName)! 🌳 Pregúntame sobre reciclaje, ahorro o campañas cerca de ti." }
        return c.kid ? "¡Qué buena pregunta! 🌱 Te puedo ayudar a separar basura, ahorrar agua y luz. ¿Probamos con el escáner?"
            : "Te puedo ayudar con reciclaje, segundos usos, ahorro de luz y agua, o campañas cercanas. ¿Sobre qué quieres saber?"
    }
}
