import SwiftUI
import PhotosUI

private func categoryColors(_ key: String) -> (Color, Color) {
    switch key {
    case Receipt.luz: (PG.sunDark, PG.sunLight)
    case Receipt.agua, Receipt.transporte: (PG.waterDark, PG.waterLight)
    case Receipt.gas: (PG.coral, PG.coralLight)
    default: (PG.soilDark, PG.soilLight)
    }
}

/// Nivel de consumo (clasificación disponible también en la cuenta gratuita).
private func consumptionLevel(_ r: Receipt) -> (String, Color) {
    let (low, high): (Double, Double) = switch r.type {
    case Receipt.luz: (45, 110)
    case Receipt.agua: (4, 10)
    case Receipt.gas: (30, 70)
    default: (40, 120)
    }
    return r.kg < low ? ("Bajo", PG.leafDark) : r.kg < high ? ("Medio", PG.sunDark) : ("Alto", PG.coral)
}

struct ConsumptionScreen: View {
    @Environment(AppModel.self) private var model
    @State private var adding = false
    @State private var co2 = false

    var body: some View {
        if let f = model.family {
            let receipts = model.repo.receipts
            let month = Day.month()
            let fp = Footprint.forMonth(month, receipts: receipts, quiz: f.quiz, f: model.content.factors)
            let prev = Footprint.forMonth(Day.month(-1), receipts: receipts, quiz: f.quiz, f: model.content.factors, estimateMissing: false)
            let change: Int? = {
                guard !prev.parts.isEmpty, fp.hasReal else { return nil }
                let keys = Set(prev.parts.map(\.key))
                let cur = fp.parts.filter { keys.contains($0.key) && !$0.estimated }.reduce(0) { $0 + $1.kg }
                return prev.total > 0 && cur > 0 ? Int(((cur - prev.total) / prev.total * 100).rounded()) : nil
            }()
            let realCount = fp.parts.filter { !$0.estimated }.count
            let top = fp.parts.max { $0.kg < $1.kg }
            let prevName = Day.monthName(Day.month(-1))
            VStack(spacing: 0) {
                TopBar(onBack: { model.path.removeLast() }, title: "Tu casa este mes")
                ScrollView {
                    VStack(alignment: .leading, spacing: 12) {
                        // 1. El número principal, en palabras
                        VStack(alignment: .leading, spacing: 6) {
                            Text("En \(Day.monthName(month)), tu casa genera unos").pgBody(16, color: PG.inkSoft)
                            HStack(alignment: .lastTextBaseline, spacing: 6) {
                                Text(Footprint.kg(fp.total)).pgTitle(48)
                                Text("kg de CO₂").pgTitle(20, color: PG.inkSoft)
                            }
                            Text("Es como manejar \(Co2Words.n(Co2Words.km(fp.total))) km en auto. Para absorberlo se necesitarían \(Co2Words.n(Co2Words.trees(fp.total))) árboles creciendo todo un año.").pgBody(15)
                            Co2Link(text: "¿Qué es el CO₂ y cómo lo calculan?") { co2 = true }
                            Text(realCount == 0 ? "Por ahora es una estimación con tus respuestas del registro. Sube tus recibos para usar tu consumo real."
                                 : realCount < fp.parts.count ? "Usa tus recibos en \(realCount) de \(fp.parts.count) categorías; el resto lo estimamos con tus respuestas."
                                 : "Calculado con tus recibos reales.")
                                .pgCaption(13, color: realCount > 0 ? PG.leafDark : PG.inkSoft)
                                .padding(10).frame(maxWidth: .infinity, alignment: .leading)
                                .background(RoundedRectangle(cornerRadius: 12).fill(realCount > 0 ? PG.leafLight : PG.grayLight))
                        }
                        .padding(16).background(RoundedRectangle(cornerRadius: 20).fill(.white))

                        // 2. Comparación con el mes anterior
                        let compare: String = {
                            guard let change else {
                                return prev.parts.isEmpty ? "Todavía no hay recibos de \(prevName) para comparar. Cuando subas recibos de dos meses te diremos si vas mejorando."
                                    : "Sube los recibos de este mes para compararlos con \(prevName)."
                            }
                            if change <= -3 { return "¡Bajaste \(-change)% respecto a \(prevName)! Lo que estás haciendo funciona." }
                            if change < 3 { return "Estás igual que en \(prevName). Un hábito nuevo de tus lecciones puede hacer la diferencia." }
                            return "Subiste \(change)% respecto a \(prevName). Suele pasar por calor, visitas o un aparato nuevo; revisa abajo qué pesa más."
                        }()
                        HStack(spacing: 10) {
                            Image(systemName: (change ?? 0) <= 0 ? "arrow.down.right" : "arrow.up.right")
                                .foregroundStyle(change == nil ? PG.muted : ((change ?? 0) <= 0 ? PG.leafDark : PG.sunDark))
                            Text(compare).pgBody(14)
                        }
                        .padding(14).frame(maxWidth: .infinity, alignment: .leading).background(RoundedRectangle(cornerRadius: 16).fill(.white))

                        // 3. De dónde viene
                        Text("¿De dónde viene?").pgTitle(20).padding(.top, 6)
                        ForEach(fp.parts.sorted { $0.kg > $1.kg }, id: \.key) { part in
                            let (fg, bg) = categoryColors(part.key)
                            let pct = fp.total > 0 ? Int((part.kg / fp.total * 100).rounded()) : 0
                            VStack(alignment: .leading, spacing: 8) {
                                HStack(spacing: 10) {
                                    IconBubble(symbol: pgSymbol(part.icon), tint: fg, bg: bg, size: 36, iconSize: 17)
                                    Text(part.label).pgBold()
                                    Spacer()
                                    Text("\(Footprint.kg(part.kg)) kg · \(pct)%").pgBold(15, color: fg)
                                }
                                GeometryReader { g in
                                    ZStack(alignment: .leading) {
                                        Capsule().fill(PG.line)
                                        Capsule().fill(fg).frame(width: g.size.width * Double(pct) / 100)
                                    }
                                }
                                .frame(height: 8)
                                Text(Explain.partWhy(part, quiz: f.quiz, receipts: receipts, month: month, f: model.content.factors)).pgCaption()
                            }
                            .padding(14).background(RoundedRectangle(cornerRadius: 16).fill(.white))
                        }

                        // 4. Por dónde empezar
                        if let top {
                            let tip = model.content.tips.first { $0.trigger == Explain.triggerFor(top.key) }
                            VStack(alignment: .leading, spacing: 6) {
                                Text("Por dónde empezar").pgCaption(13, color: PG.sunDark)
                                Text("\(top.label) es lo que más pesa en tu casa (\(Int((top.kg / max(fp.total, 0.01) * 100).rounded()))%).").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                                if let tip {
                                    Text("Prueba: \(tip.title). \(tip.detail)").pgBody(14)
                                    Text(impactSentence(kid: false, pesos: tip.pesosMes, kg: tip.kgMes)).pgCaption(13, color: PG.ink)
                                }
                                Text("En Inicio, el tema «\(model.content.topic(Explain.topicFor(top.key)).title)» te enseña cómo bajarlo.").pgCaption()
                            }
                            .padding(16).frame(maxWidth: .infinity, alignment: .leading)
                            .background(RoundedRectangle(cornerRadius: 20).fill(PG.sunLight))
                        }

                        if f.premium {
                            Button { model.path.append(.week) } label: {
                                HStack(spacing: 10) {
                                    Image(systemName: "crown.fill").foregroundStyle(PG.airDark)
                                    VStack(alignment: .leading) {
                                        Text("Tu semana con medidores").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                                        Text("Agua y luz de cada día, días raros y un plan de ahorro de Brote").pgCaption()
                                    }
                                    Spacer()
                                    Image(systemName: "chevron.right").foregroundStyle(PG.airDark)
                                }
                                .padding(16).background(RoundedRectangle(cornerRadius: 20).fill(PG.airLight))
                            }
                            .buttonStyle(PressableStyle())
                        }

                        // 5. Recibos
                        if !receipts.isEmpty {
                            Text("Tus recibos").pgTitle(20).padding(.top, 6)
                            ForEach(receipts.prefix(12)) { r in
                                let (fg, bg) = categoryColors(r.type)
                                let (level, lc) = consumptionLevel(r)
                                HStack(spacing: 10) {
                                    IconBubble(symbol: pgSymbol(Receipt.icon(r.type)), tint: fg, bg: bg, size: 38, iconSize: 18)
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text("\(Receipt.label(r.type)) · \(Day.monthName(r.month))\(r.bimonthly ? " (bimestral)" : "")").pgBold(14)
                                        Text("Pagaste \(Footprint.pesos(r.amount)) → \(Footprint.kg(r.kg)) kg de CO₂ al mes").pgCaption()
                                        Text("Consumo \(level): \(Explain.levelMeaning(level))").pgCaption(13, color: lc)
                                    }
                                    Spacer()
                                    Button { model.deleteReceipt(r) } label: { Image(systemName: "trash").foregroundStyle(PG.muted) }.accessibilityLabel("Borrar")
                                }
                                .padding(12).background(RoundedRectangle(cornerRadius: 16).fill(.white))
                            }
                        }
                    }
                    .padding(.horizontal, 20).padding(.bottom, 16)
                }
                VStack(spacing: 12) {
                    GameButton("Subir mi recibo") { adding = true }
                    if !f.premium {
                        Button { model.path.append(.premium) } label: {
                            Label("Premium: medidores, lectura de recibos y plan de ahorro", systemImage: "lock.fill").font(PGFont.caption()).foregroundStyle(PG.sunDark)
                        }
                    }
                }
                .padding(20)
            }
            .background(PG.background)
            .sheet(isPresented: $adding) { AddReceiptSheet(premium: f.premium) { adding = false; model.path.append(.premium) } }
            .sheet(isPresented: $co2) { Co2Sheet(info: model.content.co2, kid: false, kg: fp.total) }
        }
    }
}

private struct AddReceiptSheet: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    let premium: Bool
    let onPremium: () -> Void
    @State private var type = Receipt.luz
    @State private var amount = ""
    @State private var quantity = ""
    @State private var bimonthly = true
    @State private var prevMonth = false
    @State private var reading = false
    @State private var fromAi = false
    @State private var photo: PhotosPickerItem?

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text("Nuevo recibo").pgTitle(22)
                // Lectura con IA (Premium)
                VStack(alignment: .leading, spacing: 10) {
                    HStack(spacing: 10) {
                        Image(systemName: premium ? "sparkles" : "lock.fill").foregroundStyle(premium ? PG.airDark : PG.sunDark)
                        VStack(alignment: .leading) {
                            Text("Brote lee tu recibo").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                            Text(premium ? "Elige una foto y llenamos todo por ti" : "Disponible con Premium").pgCaption()
                        }
                        Spacer()
                        if reading { ProgressView().tint(PG.airDark) }
                    }
                    if premium && !reading {
                        PhotosPicker(selection: $photo, matching: .images) {
                            Label("Elegir foto del recibo", systemImage: "photo").font(PGFont.caption()).foregroundStyle(PG.airDark)
                                .padding(.horizontal, 12).padding(.vertical, 8).background(Capsule().fill(.white))
                        }
                    }
                }
                .padding(16).frame(maxWidth: .infinity, alignment: .leading)
                .background(RoundedRectangle(cornerRadius: 20).fill(premium ? PG.airLight : .white))
                .onTapGesture { if !premium { dismiss(); onPremium() } }

                Text("¿De qué es?").pgCaption()
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(Receipt.types, id: \.self) { t in
                            let sel = t == type
                            let (fg, bg) = categoryColors(t)
                            Button { type = t; bimonthly = t == Receipt.luz || t == Receipt.agua } label: {
                                Label(Receipt.label(t), systemImage: pgSymbol(Receipt.icon(t))).font(PGFont.bold(14)).foregroundStyle(sel ? fg : PG.inkSoft)
                                    .padding(.horizontal, 14).padding(.vertical, 10)
                                    .background(RoundedRectangle(cornerRadius: 14).fill(sel ? bg : .white))
                            }
                        }
                    }
                }
                PGTextField(placeholder: type == Receipt.transporte ? "¿Cuánto gastaste en gasolina? ($)" : "Total a pagar ($)", text: $amount, keyboard: .decimalPad)
                PGTextField(placeholder: "Consumo en \(Receipt.unit(type)) (opcional)", text: $quantity, keyboard: .decimalPad)
                Toggle("Es bimestral", isOn: $bimonthly).font(PGFont.body()).foregroundStyle(PG.ink).tint(PG.leaf)
                HStack(spacing: 8) {
                    ForEach([false, true], id: \.self) { prev in
                        let sel = prevMonth == prev
                        Button { prevMonth = prev } label: {
                            Text(Day.monthName(Day.month(prev ? -1 : 0)).capitalized).font(PGFont.bold(14)).foregroundStyle(sel ? PG.leafDark : PG.inkSoft)
                                .padding(.horizontal, 14).padding(.vertical, 8)
                                .background(RoundedRectangle(cornerRadius: 12).fill(sel ? PG.leafLight : .white))
                        }
                    }
                }
                GameButton("Guardar", enabled: (Double(amount) ?? 0) > 0 || (Double(quantity) ?? 0) > 0) {
                    let r = Receipt(type: type, month: Day.month(prevMonth ? -1 : 0), amount: Double(amount) ?? 0, quantity: Double(quantity) ?? 0, bimonthly: bimonthly, fromAi: fromAi)
                    model.addReceipt(r)
                    model.show("Guardado: \(Footprint.kg(Footprint.receiptKg(r, model.content.factors))) kg de CO₂ al mes")
                    dismiss()
                }
                .padding(.top, 4)
                GameButton("Cancelar", style: .secondary) { dismiss() }
            }
            .padding(20)
        }
        .background(PG.background)
        .onChange(of: photo) { _, item in
            guard let item else { return }
            reading = true
            Task {
                defer { reading = false; photo = nil }
                guard let data = try? await item.loadTransferable(type: Data.self), let img = UIImage(data: data),
                      let r = await model.readReceiptWithAi(img) else { model.show("No pude leer el recibo. Escríbelo a mano 🙂"); return }
                type = Receipt.types.contains(r.type) ? r.type : Receipt.luz
                if r.amount > 0 { amount = "\(Int(r.amount.rounded()))" }
                if r.quantity > 0 { quantity = "\(Int(r.quantity.rounded()))" }
                bimonthly = r.bimonthly
                if let m = r.month { prevMonth = m == Day.month(-1) }
                fromAi = true
                model.show("¡Listo! Revisa que los datos estén bien")
            }
        }
    }
}

/// Plan Premium ($143.03/mes). En la demo se activa sin cobro.
struct PremiumScreen: View {
    @Environment(AppModel.self) private var model
    @State private var confirm = false

    var body: some View {
        let premium = model.family?.premium == true
        VStack(spacing: 0) {
            HStack { Spacer(); Button { model.path.removeLast() } label: { Image(systemName: "xmark").font(.system(size: 24, weight: .semibold)).foregroundStyle(PG.muted) }.accessibilityLabel("Cerrar") }
            ScrollView {
                VStack(spacing: 12) {
                    Brote(size: 150, mood: premium ? .cheer : .happy, crown: true)
                    Text(premium ? "¡Ya eres Premium!" : "Ahorra más con Premium").pgTitle(30).multilineTextAlignment(.center)
                    VStack(spacing: 16) {
                        Benefit(symbol: "sparkles", title: "Brote analiza tu rutina", text: "Lee tus recibos y te dice cómo ahorrar cada mes")
                        Benefit(symbol: "sensor.fill", title: "Medidores de agua y luz", text: "Te enviamos 2 sensores para ver tu consumo en vivo")
                        Benefit(symbol: "chart.bar.fill", title: "Tu semana en gráficas", text: "Detecta días raros y fugas antes de que lleguen al recibo")
                        Benefit(symbol: "ticket.fill", title: "Descuentos en tiendas cercanas", text: "Canjea tus estrellas por cupones de comercios aliados")
                    }
                    .padding(.top, 16)
                }
            }
            if premium {
                GameButton("Ver mi semana", style: .premium) { model.path.removeLast(); model.path.append(.week) }
            } else {
                HStack(alignment: .lastTextBaseline, spacing: 4) { Text("$143.03").pgTitle(26); Text("/ al mes").pgBody(16, color: PG.inkSoft) }.padding(.bottom, 12)
                GameButton("Quiero Premium", style: .premium) { confirm = true }
                Button("Ahora no, gracias") { model.path.removeLast() }.font(PGFont.bold()).foregroundStyle(PG.inkSoft).padding(14)
            }
        }
        .padding(20)
        .background(PG.sunLight)
        .alert("Activar Premium", isPresented: $confirm) {
            Button("Activar") {
                model.activatePremium()
                model.show("¡Bienvenido a Premium! 👑")
                model.path.removeLast(); model.path.append(.week)
            }
            Button("Cancelar", role: .cancel) {}
        } message: { Text("Esta es una demostración: activaremos Premium sin ningún cargo para que pruebes todo.") }
    }
}

private struct Benefit: View {
    let symbol: String, title: String, text: String
    var body: some View {
        HStack(spacing: 14) {
            Image(systemName: symbol).foregroundStyle(PG.sunDark).frame(width: 48, height: 48).background(Circle().fill(.white))
            VStack(alignment: .leading, spacing: 2) { Text(title).font(PGFont.semi(17)).foregroundStyle(PG.ink); Text(text).pgCaption() }
            Spacer()
        }
    }
}

/// "Tu semana" Premium: medidores en vivo explicados, días atípicos y un plan de ahorro con el porqué de cada consejo.
struct WeekScreen: View {
    @Environment(AppModel.self) private var model
    @State private var showWater = false
    @State private var analysis: AiAnalysis?
    @State private var analyzing = false
    @State private var co2: SheetValue?

    var body: some View {
        if let f = model.family {
            let sensors = model.repo.sensors
            let factors = model.content.factors
            TimelineView(.periodic(from: .now, by: 5)) { _ in
                let live = sensors.live
                let days = lastSevenDays(sensors)
                VStack(spacing: 0) {
                    TopBar(onBack: { model.path.removeLast() }, title: "Tu semana") { Pill(text: "Premium", color: PG.ink, bg: PG.sun, icon: "crown.fill") }
                    ScrollView {
                        VStack(alignment: .leading, spacing: 12) {
                            Text("Aquí ves lo que miden los sensores de agua y luz de tu casa, día por día, y qué puedes hacer con esa información.").pgBody(14, color: PG.inkSoft)
                            if !sensors.connected {
                                ConnectCard(code: f.deviceCode, requested: f.sensorsRequested) { model.requestSensors(); model.show("¡Listo! Tus medidores van en camino 📦") }
                            } else {
                                HStack(spacing: 8) {
                                    Circle().fill(live ? PG.leaf : PG.muted).frame(width: 10, height: 10)
                                    Text(live ? "Medidores conectados · datos en vivo" : "Medidores conectados · esperando datos nuevos").pgBold(14)
                                }
                            }
                            let kwh = sensors.powerTodayKwh, liters = sensors.waterTodayL
                            if sensors.connected {
                            MeterCard(symbol: "lightbulb.fill", fg: PG.sunDark, bg: PG.sunLight, title: "Luz de hoy", value: String(format: "%.1f kWh", kwh),
                                      meaning: "Cuesta unos \(Footprint.pesos(kwh * factors.pesosPerKwh)) y genera \(Footprint.kg(kwh * factors.kgPerKwh)) kg de CO₂.",
                                      live: live && sensors.watts > 1 ? "Ahora mismo tu casa usa \(Int(sensors.watts)) W (\(applianceHint(sensors.watts)))." : nil,
                                      onCo2: { co2 = SheetValue(value: kwh * factors.kgPerKwh) })
                            MeterCard(symbol: "drop.fill", fg: PG.waterDark, bg: PG.waterLight, title: "Agua de hoy", value: "\(Int(liters.rounded())) litros",
                                      meaning: "Son unas \(Int((liters / 20).rounded())) cubetas de 20 L y cuestan unos \(Footprint.pesos(liters / 1000 * factors.pesosPerM3Water)).",
                                      live: live && sensors.flowLpm > 0.1 ? "Ahora mismo corre agua: \(String(format: "%.1f", sensors.flowLpm)) litros por minuto\(sensors.flowLpm < 1 ? " (¿una fuga?)" : "")." : nil,
                                      onCo2: nil)
                            }
                            chartCard(days)
                            Text("Tu plan de ahorro").pgTitle(20).padding(.top, 6)
                            Text("Recomendaciones opcionales según tus datos. Elige las que se acomoden a tu rutina.").pgCaption()
                            if analyzing {
                                PGCard {
                                    HStack { Brote(size: 64, mood: .think); VStack(alignment: .leading, spacing: 6) { Text("Brote está revisando tus recibos y medidores…").pgBold(); TypingDots(color: PG.leaf) } }
                                }
                            } else if let analysis {
                                PGCard(color: PG.airLight) {
                                    HStack(alignment: .top) { Brote(size: 60, mood: .talk); Text(analysis.summary).pgBody(15) }
                                    if !analysis.highlights.isEmpty {
                                        Text("Lo que encontré").pgCaption(13, color: PG.airDark).padding(.top, 10)
                                        ForEach(analysis.highlights, id: \.self) { h in
                                            HStack(alignment: .top, spacing: 6) { Image(systemName: "magnifyingglass").font(.system(size: 13)).foregroundStyle(PG.airDark).padding(.top, 3); Text(h).pgBody(14) }
                                                .padding(.top, 6)
                                        }
                                    }
                                }
                                ForEach(analysis.tips, id: \.self) { TipCard(tip: $0) }
                            } else {
                                ForEach(defaultTips(f), id: \.self) { TipCard(tip: $0) }
                            }
                        }
                        .padding(.horizontal, 20).padding(.bottom, 16)
                    }
                    GameButton(analysis == nil ? "Analizar mis datos con Brote" : "Analizar de nuevo", style: .premium, enabled: !analyzing, icon: "sparkles") {
                        analyzing = true
                        Task {
                            analysis = await model.analyzeMonth()
                            analyzing = false
                            if analysis == nil { model.show("Brote no pudo conectarse. Te dejamos el plan con tus datos actuales 🌱") }
                        }
                    }
                    .padding(20)
                }
                .background(PG.background)
            }
            .sheet(item: $co2) { Co2Sheet(info: model.content.co2, kid: false, kg: $0.value) }
        }
    }

    @ViewBuilder private func chartCard(_ days: [DayReading]) -> some View {
        let values = days.map { showWater ? $0.liters : $0.kwh }
        let nonZero = values.filter { $0 > 0 }
        let avg = nonZero.isEmpty ? 0 : nonZero.reduce(0, +) / Double(nonZero.count)
        let peak = values.indices.max { values[$0] < values[$1] } ?? -1
        let anomaly = peak >= 0 && avg > 0 && values[peak] > avg * 1.25
        let unit = showWater ? "litros" : "kWh"
        let fmt: (Double) -> String = { showWater ? "\(Int($0.rounded()))" : String(format: "%.1f", $0) }
        PGCard {
            HStack {
                Text(showWater ? "Agua de los últimos 7 días" : "Luz de los últimos 7 días").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                Spacer()
                HStack(spacing: 0) {
                    ForEach([false, true], id: \.self) { w in
                        Button { withAnimation { showWater = w } } label: {
                            Text(w ? "Agua" : "Luz").pgCaption(13, color: showWater == w ? .white : PG.inkSoft)
                                .padding(.horizontal, 12).padding(.vertical, 6)
                                .background(Capsule().fill(showWater == w ? (w ? PG.water : PG.sunDark) : .clear))
                        }
                    }
                }
                .padding(3).background(Capsule().fill(PG.background))
            }
            let maxV = max(values.max() ?? 0, 0.001)
            HStack(alignment: .bottom) {
                ForEach(Array(days.enumerated()), id: \.offset) { i, d in
                    VStack(spacing: 6) {
                        Spacer(minLength: 0)
                        RoundedRectangle(cornerRadius: 8)
                            .fill(i == peak && anomaly ? PG.coral : (i == days.count - 1 ? (showWater ? PG.water : PG.sun) : (showWater ? PG.water : PG.sun).opacity(0.35)))
                            .frame(width: 26, height: max(6, 120 * values[i] / maxV))
                        Text(i == days.count - 1 ? "Hoy" : dayLetter(d.day)).pgCaption(12)
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .frame(height: 150).padding(.top, 14)
            .animation(.easeOut(duration: 0.6), value: showWater)
            Group {
                if nonZero.isEmpty {
                    Text("Cuando conectes los medidores, aquí verás cuánto usa tu casa cada día.")
                } else if anomaly {
                    let pct = Int(((values[peak] / avg - 1) * 100).rounded())
                    Text("En promedio usas \(fmt(avg)) \(unit) al día. El \(weekday(days[peak].day)) usaste \(fmt(values[peak])) \(unit), \(pct)% más de lo normal. " +
                         (showWater ? "¿Lavaron ropa, regaron o hubo una fuga ese día?" : "¿Ese día se usó lavadora, plancha, horno o aire acondicionado por más tiempo?"))
                } else {
                    Text("En promedio usas \(fmt(avg)) \(unit) al día y ningún día se disparó. ¡Tu consumo es parejo!")
                }
            }
            .pgBody(14).padding(.top, 10)
            if anomaly { Pill(text: "Barra naranja = día fuera de lo normal", color: PG.coral, bg: PG.coralLight).padding(.top, 6) }
        }
    }

    private func applianceHint(_ w: Double) -> String {
        if w < 200 { return "como el refri y unos focos" }
        if w < 800 { return "como tele, refri y lavadora juntos" }
        if w < 1500 { return "algo grande está encendido: horno, plancha o aire acondicionado" }
        return "varios aparatos grandes a la vez"
    }

    private func lastSevenDays(_ s: SensorState) -> [DayReading] {
        let byDay = Dictionary(s.history.map { ($0.day, $0) }, uniquingKeysWith: { a, _ in a })
        return (0..<7).reversed().map { back in
            let d = Day.string(Day.offset(-back))
            if back == 0 && s.connected { return DayReading(day: d, kwh: s.powerTodayKwh, liters: s.waterTodayL) }
            return byDay[d] ?? DayReading(day: d, kwh: 0, liters: 0)
        }
    }

    private func dayLetter(_ iso: String) -> String {
        guard let d = Day.date(iso) else { return "" }
        return ["D", "L", "M", "M", "J", "V", "S"][Calendar.current.component(.weekday, from: d) - 1]
    }
    private func weekday(_ iso: String) -> String {
        guard let d = Day.date(iso) else { return "" }
        let f = DateFormatter(); f.locale = Locale(identifier: "es_MX"); f.dateFormat = "EEEE"; return f.string(from: d)
    }

    /// Consejos locales (sin IA) con el porqué basado en la huella de la casa.
    private func defaultTips(_ f: Family) -> [AiTip] {
        let fp = Footprint.forMonth(Day.month(), receipts: model.repo.receipts, quiz: f.quiz, f: model.content.factors)
        var seen = Set<String>()
        return fp.parts.sorted { $0.kg > $1.kg }.flatMap { part -> [AiTip] in
            let pct = fp.total > 0 ? Int((part.kg / fp.total * 100).rounded()) : 0
            return model.content.tips.filter { $0.trigger == Explain.triggerFor(part.key) }.map {
                AiTip(title: $0.title, detail: $0.detail, pesosMes: $0.pesosMes, kgMes: $0.kgMes, why: "\(part.label) es el \(pct)% de tu huella (\(Footprint.kg(part.kg)) kg al mes).")
            }
        }.filter { seen.insert($0.title).inserted }.prefix(3).map { $0 }
    }
}

private struct TipCard: View {
    let tip: AiTip
    var body: some View {
        PGCard {
            Text(tip.title).font(PGFont.semi(17)).foregroundStyle(PG.ink)
            if !tip.why.isEmpty { Text("Por qué a ti: \(tip.why)").pgBody(14, color: PG.inkSoft).padding(.top, 6) }
            if !tip.detail.isEmpty { Text("Cómo: \(tip.detail)").pgBody(14).padding(.top, 4) }
            Text(impactSentence(kid: false, pesos: tip.pesosMes, kg: tip.kgMes)).pgCaption(13, color: PG.leafDark).padding(.top, 8)
        }
    }
}

private struct MeterCard: View {
    let symbol: String, fg: Color, bg: Color, title: String, value: String, meaning: String
    let live: String?
    let onCo2: (() -> Void)?
    var body: some View {
        PGCard {
            HStack(spacing: 12) {
                IconBubble(symbol: symbol, tint: fg, bg: bg, size: 40, iconSize: 20)
                VStack(alignment: .leading, spacing: 0) { Text(title).pgCaption(); Text(value).pgTitle(24) }
            }
            Text(meaning).pgBody(14).padding(.top, 6)
            if let live { Text(live).pgCaption(13, color: fg).padding(.top, 4) }
            if let onCo2 { Co2Link(text: "¿Qué significa el CO₂?", action: onCo2) }
        }
    }
}

private struct ConnectCard: View {
    let code: String
    let requested: Bool
    let onRequest: () -> Void
    var body: some View {
        PGCard {
            HStack(spacing: 12) {
                IconBubble(symbol: "shippingbox.fill", tint: PG.waterDark, bg: PG.waterLight)
                VStack(alignment: .leading) {
                    Text(requested ? "Tus medidores van en camino" : "Pide tus medidores").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                    Text("Un sensor en la tubería mide el agua y otro en el centro de carga mide la luz.").pgCaption()
                }
            }
            Text("Código de tu casa").pgCaption().padding(.top, 14)
            Text(code.isEmpty ? "------" : code).font(PGFont.title(34)).tracking(6).foregroundStyle(PG.waterDark)
            Text("Para la demostración, escribe este código en el simulador web planetgo-sensores.vercel.app y verás aquí tu consumo en vivo.").pgCaption()
            if !requested { GameButton("Pedir mis medidores", style: .water, action: onRequest).padding(.top, 12) }
        }
    }
}
