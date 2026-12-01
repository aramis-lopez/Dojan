import Foundation

struct FootprintPart: Hashable { let key: String; let label: String; let icon: String; let kg: Double; let estimated: Bool }

struct MonthFootprint {
    let month: String
    let parts: [FootprintPart]
    var total: Double { parts.reduce(0) { $0 + $1.kg } }
    var hasReal: Bool { parts.contains { !$0.estimated } }
    var trees: Double { total * 12 / 22 }
}

/// Cálculo de la huella de carbono del hogar (mismos factores que Android).
/// Usa los recibos capturados; si falta alguno, lo estima con las respuestas del quiz inicial.
enum Footprint {
    static func receiptKg(_ r: Receipt, _ f: Factors) -> Double {
        let monthly = r.bimonthly ? 0.5 : 1.0
        let kg: Double
        switch r.type {
        case Receipt.luz: kg = (r.quantity > 0 ? r.quantity : r.amount / f.pesosPerKwh) * f.kgPerKwh
        case Receipt.agua: kg = (r.quantity > 0 ? r.quantity : r.amount / f.pesosPerM3Water) * 1000 * f.kgPerLiterWater
        case Receipt.gas: kg = r.quantity > 0 ? r.quantity * 1.6 : r.amount * f.kgPerPesoGasLP
        case Receipt.transporte: kg = r.quantity > 0 ? r.quantity * 2.31 : r.amount * f.kgPerPesoGasoline
        default: kg = 0
        }
        return kg * monthly
    }

    private static func persons(_ q: [String: String]) -> Double { Double(q["personas"] ?? "") ?? 3 }

    static func estimate(_ key: String, _ q: [String: String], _ f: Factors) -> Double {
        switch key {
        case Receipt.luz:
            let bimestral = Double(q["luz"] ?? "") ?? 800
            return bimestral * 0.55 / 2 / f.pesosPerKwh * f.kgPerKwh
        case Receipt.transporte:
            return q["transporte"] == "auto" ? f.kgCarPerMonth : q["transporte"] == "camion" ? f.kgBusPerMonth : 0
        case Receipt.agua:
            let minutes = Double(q["ducha"] ?? "") ?? 10
            return (minutes * 10 + 60) * 30 * persons(q) * f.kgPerLiterWater
        case "basura":
            let factor = q["basura"] == "siempre" ? 0.25 : q["basura"] == "aveces" ? 0.4 : 0.6
            return persons(q) * 0.9 * 30 * factor / 2.5
        default: return 0
        }
    }

    static func forMonth(_ month: String, receipts: [Receipt], quiz: [String: String], f: Factors, estimateMissing: Bool = true) -> MonthFootprint {
        func part(_ key: String, _ label: String, _ icon: String) -> FootprintPart? {
            let rs = receiptsFor(key, month: month, receipts: receipts)
            if !rs.isEmpty { return FootprintPart(key: key, label: label, icon: icon, kg: rs.reduce(0) { $0 + receiptKg($1, f) }, estimated: false) }
            return estimateMissing ? FootprintPart(key: key, label: label, icon: icon, kg: estimate(key, quiz, f), estimated: true) : nil
        }
        var parts: [FootprintPart?] = [part(Receipt.luz, "Luz", "bulb"), part(Receipt.transporte, "Coche", "car"), part(Receipt.agua, "Agua", "drop")]
        if !receiptsFor(Receipt.gas, month: month, receipts: receipts).isEmpty { parts.append(part(Receipt.gas, "Gas", "fire")) }
        if estimateMissing { parts.append(FootprintPart(key: "basura", label: "Basura", icon: "trash", kg: estimate("basura", quiz, f), estimated: true)) }
        return MonthFootprint(month: month, parts: parts.compactMap { $0 }.filter { $0.kg > 0.05 || !$0.estimated })
    }

    /// Recibos de un tipo que cuentan para el mes: los del propio mes; si no hay, el bimestral del mes anterior
    /// (un recibo de CFE cubre dos meses). Así nunca se suman dos recibos para el mismo periodo.
    static func receiptsFor(_ type: String, month: String, receipts: [Receipt]) -> [Receipt] {
        let own = receipts.filter { $0.type == type && $0.month == month }
        if !own.isEmpty { return own }
        let prev = previousMonth(month)
        return receipts.filter { $0.type == type && $0.bimonthly && $0.month == prev }
    }

    static func previousMonth(_ ym: String) -> String {
        guard let d = Day.monthFmt.date(from: ym), let p = Calendar.current.date(byAdding: .month, value: -1, to: d) else { return ym }
        return Day.monthFmt.string(from: p)
    }

    /// Orden recomendado de temas según lo que más pesa en su huella.
    static func topicPriority(_ q: [String: String], _ f: Factors) -> [String] {
        let scores: [(String, Double)] = [
            ("energia", estimate(Receipt.luz, q, f) + 5), ("aire", estimate(Receipt.transporte, q, f)),
            ("agua", estimate(Receipt.agua, q, f) * 8), ("suelo", estimate("basura", q, f)),
        ]
        return scores.sorted { $0.1 > $1.1 }.map(\.0)
    }

    static func kg(_ v: Double) -> String { v >= 10 ? "\(Int(v.rounded()))" : String(format: "%.1f", v) }
    static func pesos(_ v: Double) -> String {
        let f = NumberFormatter(); f.numberStyle = .decimal; f.maximumFractionDigits = 0; f.locale = Locale(identifier: "es_MX")
        return "$" + (f.string(from: NSNumber(value: v.rounded())) ?? "\(Int(v))")
    }
}
