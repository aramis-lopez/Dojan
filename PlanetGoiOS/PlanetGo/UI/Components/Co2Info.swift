import SwiftUI

/// Botón pequeño "¿Qué es el CO₂?"
struct Co2Link: View {
    var text = "¿Qué significa?"
    var color: Color = PG.waterDark
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Label(text, systemImage: "info.circle").font(PGFont.caption()).foregroundStyle(color)
        }
        .padding(.vertical, 4)
    }
}

/// Explicación completa del CO₂ y de cómo calcula PlanetGo la huella.
struct Co2Sheet: View {
    let info: Co2Info
    let kid: Bool
    let kg: Double?
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack { Brote(size: 72, mood: .talk); Text("¿Qué es el CO₂?").pgTitle(26) }
                Text(kid ? info.kidWhat : info.what).pgBody()
                if !kid { Text(info.footprint).pgBody(16, color: PG.inkSoft) }
                if let kg, kg > 0 {
                    Text("\(Footprint.kg(kg)) kg de CO₂ equivalen a…").pgTitle(20).padding(.top, 8)
                    Equivalence(symbol: "car.fill", fg: PG.waterDark, bg: PG.waterLight, text: "Manejar \(Co2Words.n(Co2Words.km(kg))) km en un auto de gasolina")
                    Equivalence(symbol: "tree.fill", fg: PG.leafDark, bg: PG.leafLight, text: "Lo que absorben \(Co2Words.n(Co2Words.trees(kg))) árboles en un año, si esto se repite cada mes")
                    Equivalence(symbol: "cloud.fill", fg: PG.airDark, bg: PG.airLight, text: "Gas suficiente para llenar unos \(Co2Words.n(Co2Words.garrafones(kg))) garrafones de 20 litros")
                }
                if !kid {
                    Text("Cómo lo calculamos").pgTitle(20).padding(.top, 8)
                    ForEach(info.sources, id: \.label) { s in
                        HStack(spacing: 10) {
                            IconBubble(symbol: pgSymbol(s.icon), tint: PG.inkSoft, bg: .white, size: 36, iconSize: 17)
                            VStack(alignment: .leading) { Text(s.label).pgBold(14); Text(s.text).pgCaption() }
                        }
                    }
                    Text("Si no has subido recibos, usamos tus respuestas del registro para estimar. Con recibos o medidores el cálculo usa tu consumo real.").pgCaption().padding(.top, 4)
                }
            }
            .padding(20)
        }
        .background(PG.background)
        .presentationDetents([.large])
    }
}

private struct Equivalence: View {
    let symbol: String, fg: Color, bg: Color, text: String
    var body: some View {
        HStack(spacing: 12) {
            IconBubble(symbol: symbol, tint: fg, bg: bg, size: 38, iconSize: 18)
            Text(text).pgBody(15)
            Spacer(minLength: 0)
        }
        .padding(12).background(RoundedRectangle(cornerRadius: 16).fill(.white))
    }
}

/// Envuelve un valor opcional para usarlo con `.sheet(item:)`.
struct SheetValue: Identifiable { let id = UUID(); let value: Double }
