import Foundation

/// Frases en lenguaje sencillo para que cada número de la app diga algo: de dónde sale, qué significa y qué hacer.
enum Explain {
    private static func personas(_ q: [String: String]) -> String {
        switch q["personas"] { case "2": "1 a 2 personas"; case "6": "5 o más personas"; default: "3 a 4 personas" }
    }
    private static func luzRango(_ q: [String: String]) -> String {
        switch q["luz"] { case "300": "menos de $300"; case "800": "entre $300 y $800"; case "1500": "entre $800 y $1,500"; case "2500": "más de $1,500"; default: "unos $800" }
    }

    /// Explica de dónde sale el número de cada categoría de la huella.
    static func partWhy(_ part: FootprintPart, quiz q: [String: String], receipts: [Receipt], month: String, f: Factors) -> String {
        let rs = Footprint.receiptsFor(part.key, month: month, receipts: receipts)
        if !part.estimated, let r = rs.first {
            let per = r.bimonthly ? " (tu recibo es bimestral, lo dividimos entre 2)" : ""
            switch part.key {
            case Receipt.luz:
                let kwh = (r.quantity > 0 ? r.quantity : r.amount / f.pesosPerKwh) * (r.bimonthly ? 0.5 : 1)
                return "De tu recibo de \(Footprint.pesos(r.amount)): unos \(Int(kwh.rounded())) kWh al mes × 0.44 kg por kWh\(per)."
            case Receipt.transporte: return "De tu gasto en gasolina de \(Footprint.pesos(r.amount)): cada litro quemado suelta unos 2.3 kg de CO₂\(per)."
            case Receipt.agua: return "De tu recibo de agua de \(Footprint.pesos(r.amount)): la energía para bombearla y tratarla\(per)."
            case Receipt.gas: return "De tu gas LP de \(Footprint.pesos(r.amount)): cada litro quemado suelta unos 1.6 kg de CO₂\(per)."
            default: return "Calculado con tus recibos."
            }
        }
        switch part.key {
        case Receipt.luz: return "Estimado: dijiste que pagas \(luzRango(q)) de luz al bimestre. Sube tu recibo para usar tus kWh reales."
        case Receipt.transporte:
            switch q["transporte"] {
            case "auto": return "Estimado: te mueves casi siempre en auto (calculamos unos 20 km al día). Sube tus tickets de gasolina para afinarlo."
            case "camion": return "Estimado: te mueves en camión o metro; al ir muchas personas juntas, tu parte es pequeña."
            default: return "Te mueves en bici o a pie: casi no generas CO₂ al transportarte. ¡Excelente!"
            }
        case Receipt.agua: return "Estimado: duchas de unos \(q["ducha"] ?? "10") minutos para \(personas(q)), más el agua de cocina y escusado."
        case "basura":
            switch q["basura"] {
            case "siempre": return "Estimado: separan siempre, así que poca comida llega al relleno sanitario. ¡Bien hecho!"
            case "aveces": return "Estimado: separan a veces. Los restos de comida en el relleno sueltan metano, que calienta mucho."
            default: return "Estimado: aún no separan. Los restos de comida en el relleno sueltan metano; compostarlos baja este número."
            }
        default: return "Estimado con tus respuestas del registro."
        }
    }

    static func topicFor(_ key: String) -> String {
        switch key { case Receipt.luz, Receipt.gas: "energia"; case Receipt.transporte: "aire"; case Receipt.agua: "agua"; default: "suelo" }
    }
    static func triggerFor(_ key: String) -> String {
        switch key { case Receipt.luz, Receipt.gas: "luz"; case Receipt.agua: "agua"; case Receipt.transporte: "auto"; default: "basura" }
    }
    static func levelMeaning(_ level: String) -> String {
        switch level { case "Bajo": "menos que una casa típica"; case "Medio": "parecido a una casa típica"; default: "más que una casa típica: aquí hay buen ahorro posible" }
    }
}

/// Traduce kilos de CO₂ a cosas que se entienden.
enum Co2Words {
    static func km(_ kg: Double) -> Int { Int((kg / 0.19).rounded()) }
    static func trees(_ kgPerMonth: Double) -> Int { max(1, Int((kgPerMonth * 12 / 22).rounded())) }
    static func garrafones(_ kg: Double) -> Int { Int((kg * 500 / 20).rounded()) }
    static func n(_ v: Int) -> String {
        let f = NumberFormatter(); f.numberStyle = .decimal; f.locale = Locale(identifier: "es_MX"); return f.string(from: NSNumber(value: v)) ?? "\(v)"
    }
    static func likeDriving(_ kg: Double) -> String { "como manejar \(n(km(kg))) km en auto" }
    static func forKids(_ kg: Double) -> String { "llenaría unos \(n(garrafones(kg))) garrafones de humo invisible" }
}

/// "Si lo haces durante un mes ahorras unos $40 y evitas 4.5 kg de CO₂, como manejar 24 km en auto menos."
func impactSentence(kid: Bool, pesos: Int, kg: Double) -> String {
    if kid { return kg > 0 ? "¡Si lo haces, ayudas a que el aire esté más limpio! Evitas \(Footprint.kg(kg)) kg de CO₂ al mes, que \(Co2Words.forKids(kg))." : "¡Si lo haces, ayudas a cuidar el planeta todos los días!" }
    if pesos > 0 && kg > 0 { return "Si lo haces durante un mes ahorras unos $\(pesos) y evitas \(Footprint.kg(kg)) kg de CO₂, \(Co2Words.likeDriving(kg)) menos." }
    if kg > 0 { return "Si lo haces durante un mes evitas \(Footprint.kg(kg)) kg de CO₂, \(Co2Words.likeDriving(kg)) menos." }
    if pesos > 0 { return "Si lo haces durante un mes ahorras unos $\(pesos)." }
    return "Es un paso pequeño que prepara a tu familia para ahorrar más."
}
