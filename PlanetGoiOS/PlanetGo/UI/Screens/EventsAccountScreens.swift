import SwiftUI
import CoreImage.CIFilterBuiltins

private func eventColors(_ type: String) -> (Color, Color) {
    switch type {
    case "acopio": (PG.waterDark, PG.waterLight)
    case "reforestacion": (PG.leafDark, PG.leafLight)
    case "taller": (PG.soilDark, PG.soilLight)
    default: (PG.airDark, PG.airLight)
    }
}
private func eventIcon(_ type: String) -> String {
    switch type { case "acopio": "recycle"; case "reforestacion": "tree"; case "taller": "plant"; default: "trash" }
}
private let esMX = Locale(identifier: "es_MX")
private func fmt(_ iso: String, _ pattern: String) -> String {
    guard let d = Day.date(iso) else { return "" }
    let f = DateFormatter(); f.locale = esMX; f.dateFormat = pattern; return f.string(from: d)
}

struct EventsScreen: View {
    @Environment(AppModel.self) private var model
    @State private var open: EcoEvent?
    @State private var redeem: Coupon?

    var body: some View {
        if let f = model.family {
            let kid = model.profile?.isKid == true
            let upcoming = model.repo.events.filter { $0.date >= model.today }
            let active = f.coupons.filter { $0.expiresAt > nowMs() }
            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    Text("Eventos").pgTitle(30).padding(.top, 16).padding(.bottom, 2)
                    if upcoming.isEmpty { Text("Pronto habrá nuevos eventos cerca de ti 🌱").pgBody(16, color: PG.inkSoft) }
                    ForEach(upcoming) { e in
                        let (fg, bg) = eventColors(e.type)
                        Button { open = e } label: {
                            HStack(spacing: 14) {
                                VStack(spacing: 0) {
                                    Text(fmt(e.date, "dd")).pgTitle(20, color: fg)
                                    Text(fmt(e.date, "MMM").uppercased().prefix(3)).pgCaption(11, color: fg)
                                }
                                .frame(width: 56, height: 56).background(RoundedRectangle(cornerRadius: 14).fill(bg))
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(e.title).font(PGFont.semi(17)).foregroundStyle(PG.ink)
                                    Text("\(fmt(e.date, "EEE").capitalized) · \(e.time) · \(e.place)").pgCaption().lineLimit(1)
                                }
                                Spacer()
                                if f.rsvp.contains(e.id) { Image(systemName: "checkmark.circle.fill").foregroundStyle(PG.leaf) }
                            }
                            .padding(16).background(RoundedRectangle(cornerRadius: 20).fill(.white))
                        }
                        .buttonStyle(PressableStyle())
                    }
                    if !kid {
                        SectionTitle(text: "Cupones") { Pill(text: "Premium", color: PG.ink, bg: PG.sun, icon: "crown.fill") }
                        Text(f.premium ? "Incluidos en tu plan: activa cualquiera, uno de cada tipo a la vez" : "Incluidos con Premium: descuentos en comercios aliados").pgCaption()
                        LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
                            ForEach(model.content.coupons) { c in
                                Button {
                                    if !f.premium { model.path.append(.premium) }
                                    else { redeem = c }
                                } label: {
                                    VStack(alignment: .leading, spacing: 10) {
                                        HStack(spacing: 6) {
                                            Image(systemName: pgSymbol(c.icon)).foregroundStyle(PG.sunDark)
                                            Text(c.title).font(PGFont.semi(17)).foregroundStyle(PG.ink)
                                            Spacer()
                                            if !f.premium { Image(systemName: "lock.fill").font(.system(size: 13)).foregroundStyle(PG.sunDark) }
                                        }
                                        Pill(text: f.premium ? "Incluido" : "Premium", color: PG.sunDark, bg: .white, icon: "star.fill")
                                    }
                                    .padding(16).background(RoundedRectangle(cornerRadius: 20).fill(PG.sunLight))
                                }
                                .buttonStyle(PressableStyle())
                            }
                        }
                        if !active.isEmpty {
                            SectionTitle("Mis cupones")
                            ForEach(active) { r in
                                if let c = model.content.coupons.first(where: { $0.id == r.couponId }) {
                                    Button { model.openedCoupon = r; model.path.append(.coupon) } label: {
                                        HStack(spacing: 10) {
                                            Image(systemName: "qrcode").foregroundStyle(PG.ink)
                                            VStack(alignment: .leading) { Text(c.longTitle).pgBold(); Text(c.partner).pgCaption() }
                                            Spacer()
                                            Text("Ver QR").pgCaption(13, color: PG.leafDark)
                                        }
                                        .padding(16).background(RoundedRectangle(cornerRadius: 20).fill(.white))
                                    }
                                }
                            }
                        }
                    }
                    Spacer().frame(height: 24)
                }
                .padding(.horizontal, 20)
            }
            .background(PG.background)
            .sheet(item: $open) { e in EventDetail(event: e, going: f.rsvp.contains(e.id)) }
            .alert("Activar cupón", isPresented: Binding(get: { redeem != nil }, set: { if !$0 { redeem = nil } }), presenting: redeem) { c in
                Button("Activar") { if model.redeem(c) != nil { model.path.append(.coupon) } }
                Button("Cancelar", role: .cancel) {}
            } message: { c in Text("\(c.longTitle) está incluido en tu plan Premium. Muestra el QR en \(c.partner.lowercased()) antes de que venza.") }
        }
    }
}

private struct EventDetail: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    let event: EcoEvent
    let going: Bool
    var body: some View {
        let (fg, bg) = eventColors(event.type)
        VStack(alignment: .leading, spacing: 10) {
            IconBubble(symbol: pgSymbol(eventIcon(event.type)), tint: fg, bg: bg, size: 56, iconSize: 28)
            Text(event.title).pgTitle(26)
            Text("\(Day.pretty(event.date).capitalized) · \(event.time)").pgBold(16, color: fg)
            Label(event.place, systemImage: "mappin.and.ellipse").font(PGFont.body()).foregroundStyle(PG.inkSoft)
            Text(event.description).pgBody().padding(.top, 4)
            Spacer()
            GameButton(going ? "Ya no podré ir" : "¡Asistiré!", style: going ? .secondary : .primary) {
                model.toggleRsvp(event.id)
                if !going { model.show("¡Te esperamos! 🎉") }
                dismiss()
            }
            GameButton("Cómo llegar", style: .secondary, icon: "mappin") {
                let q = event.place.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ""
                if let url = URL(string: "http://maps.apple.com/?q=\(q)") { openURL(url) }
            }
        }
        .padding(24)
        .background(PG.background)
        .presentationDetents([.medium, .large])
    }
}

/// Cupón canjeado: QR con fecha de vencimiento para mostrar en el comercio aliado.
struct CouponScreen: View {
    @Environment(AppModel.self) private var model
    var body: some View {
        if let r = model.openedCoupon, let c = model.content.coupons.first(where: { $0.id == r.couponId }) {
            let expires: String = {
                let f = DateFormatter(); f.locale = esMX; f.dateFormat = "d 'de' MMMM"
                return f.string(from: Date(timeIntervalSince1970: TimeInterval(r.expiresAt) / 1000))
            }()
            VStack(spacing: 0) {
                TopBar(onBack: { model.path.removeLast() })
                VStack(spacing: 8) {
                    Text(c.longTitle).pgTitle(24)
                    Text(c.partner).pgCaption()
                    if let qr = qrImage("PLANETGO|\(r.couponId)|\(r.code)|\(r.expiresAt)") {
                        Image(uiImage: qr).interpolation(.none).resizable().frame(width: 230, height: 230).padding(.top, 8)
                            .accessibilityLabel("Código QR del cupón")
                    }
                    Text(r.code).pgBold(16, color: PG.inkSoft).tracking(2)
                    Pill(text: "Vence el \(expires)", color: PG.coral, bg: PG.coralLight).padding(.top, 4)
                }
                .padding(20).frame(maxWidth: .infinity)
                .background(RoundedRectangle(cornerRadius: 20).fill(.white))
                .padding(20)
                Spacer()
                GameButton("Listo") { model.path.removeLast() }.padding(20)
            }
            .background(PG.sunLight)
        }
    }

    private func qrImage(_ text: String) -> UIImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(text.utf8)
        filter.correctionLevel = "M"
        guard let out = filter.outputImage else { return nil }
        let colored = out.applyingFilter("CIFalseColor", parameters: [
            "inputColor0": CIColor(red: 0x17 / 255, green: 0x3A / 255, blue: 0x2A / 255), "inputColor1": CIColor.white,
        ]).transformed(by: CGAffineTransform(scaleX: 10, y: 10))
        guard let cg = CIContext().createCGImage(colored, from: colored.extent) else { return nil }
        return UIImage(cgImage: cg)
    }
}

// MARK: Cuenta

struct AccountScreen: View {
    @Environment(AppModel.self) private var model
    var body: some View {
        if let p = model.profile {
            if p.isKid { KidAccount(p: p) } else { ParentAccount(p: p) }
        }
    }
}

private struct KidAccount: View {
    @Environment(AppModel.self) private var model
    let p: Profile
    @State private var picking = false
    var body: some View {
        ScrollView {
            VStack(spacing: 10) {
                EditableAvatar(name: p.name, colorIndex: p.colorIndex, avatar: p.avatar, size: 96) { picking = true }.padding(.top, 16)
                Text(p.name).pgTitle(26)
                Text("Guardián del Planeta").pgCaption()
                HStack(spacing: 10) {
                    KidStat(symbol: "flame.fill", value: "\(p.visibleStreak)", label: "días", color: PG.coral)
                    KidStat(symbol: "star.fill", value: "\(p.stars)", label: "estrellas", color: PG.sunDark)
                    KidStat(symbol: "checkmark.seal.fill", value: "\(p.lessonsDone)", label: "lecciones", color: PG.leafDark)
                }
                .padding(.top, 10)
                Brote(size: 130, mood: .happy).padding(.top, 16)
                Text("¡Cada día cuidas más el planeta!").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                GameButton("Cambiar de perfil", style: .secondary, icon: "arrow.left.arrow.right") { model.forceWhoPlays = true }.padding(.top, 16)
            }
            .padding(20)
        }
        .background(PG.airLight)
        .sheet(isPresented: $picking) { AvatarPickerSheet(title: "Elige tu compañero", current: p.avatar) { model.setAvatar(p.id, $0) } }
    }
}

private struct KidStat: View {
    let symbol: String, value: String, label: String, color: Color
    var body: some View {
        VStack(spacing: 2) {
            Image(systemName: symbol).foregroundStyle(color)
            Text(value).pgTitle(20, color: color)
            Text(label).pgCaption()
        }
        .frame(maxWidth: .infinity).padding(.vertical, 14)
        .background(RoundedRectangle(cornerRadius: 20).fill(.white))
    }
}

private struct ParentAccount: View {
    @Environment(AppModel.self) private var model
    let p: Profile
    @State private var adding = false
    @State private var editing: Profile?
    @State private var editingSelf = false
    @State private var settingPin = false
    @State private var askDelete = false
    @State private var askLogout = false

    var body: some View {
        if let f = model.family {
            let email: String = { if case .signedIn(_, _, let e, let demo) = model.repo.auth { return demo ? "Modo demo (sin cuenta)" : e }; return "" }()
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Button { editingSelf = true } label: {
                        HStack(spacing: 14) {
                            Avatar(name: p.name, colorIndex: p.colorIndex, size: 64, avatar: p.avatar)
                            VStack(alignment: .leading) { Text(p.name).pgTitle(26); Text("Administra la familia · \(email)").pgCaption().lineLimit(1) }
                        }
                    }
                    .padding(.top, 16)
                    // Misiones de peques por aprobar
                    ForEach(f.approvals) { a in
                        HStack(spacing: 10) {
                            Avatar(name: a.profileName, colorIndex: f.profile(a.profileId)?.colorIndex ?? 1, size: 34, avatar: f.profile(a.profileId)?.avatar ?? "")
                            VStack(alignment: .leading) { Text(a.text).pgBold(14); Text("+\(a.xp) ⭐ si lo confirmas").pgCaption() }
                            Spacer()
                            Button { model.resolveApproval(a, accept: false) } label: { Image(systemName: "xmark").foregroundStyle(PG.coral).frame(width: 38, height: 38).background(Circle().fill(.white)) }
                                .accessibilityLabel("Todavía no")
                            Button { model.resolveApproval(a, accept: true); model.show("¡\(a.profileName) ganó \(a.xp) ⭐!") } label: {
                                Image(systemName: "checkmark").foregroundStyle(.white).frame(width: 38, height: 38).background(Circle().fill(PG.leaf))
                            }
                            .accessibilityLabel("Confirmar")
                        }
                        .padding(12).background(RoundedRectangle(cornerRadius: 18).fill(PG.coralLight))
                    }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 16) {
                            ForEach(f.kids) { k in
                                Button { editing = k } label: {
                                    VStack(spacing: 2) { Avatar(name: k.name, colorIndex: k.colorIndex, size: 56, avatar: k.avatar); Text(k.name).pgCaption(13, color: PG.ink).multilineTextAlignment(.center).lineLimit(2).frame(maxWidth: 90); Text("\(k.stars) ⭐").pgCaption(11) }
                                }
                            }
                            Button { adding = true } label: {
                                VStack(spacing: 2) { Image(systemName: "plus").foregroundStyle(PG.muted).frame(width: 56, height: 56).background(Circle().fill(.white)); Text("Añadir").pgCaption() }
                            }
                        }
                    }
                    VStack(spacing: 0) {
                        SettingRow(symbol: "speaker.wave.2", text: !model.voice.active && model.voice.mutedToday ? "Voz de Brote · silenciada hoy" : "Voz de Brote") {
                            Toggle("", isOn: Binding(get: { model.voice.active }, set: { model.voice.setEnabled($0) })).labelsHidden().tint(PG.leaf)
                        }
                        Divider().overlay(PG.line)
                        SettingRow(symbol: "bubble.left", text: "Amigo Brote para peques") {
                            Toggle("", isOn: Binding(get: { f.kidsChatEnabled }, set: { model.setKidsChat($0) })).labelsHidden().tint(PG.leaf)
                        }
                        Divider().overlay(PG.line)
                        SettingRow(symbol: "lock", text: model.hasPin ? "PIN de adulto · activo" : "PIN de adulto", action: { settingPin = true }) { Chevron() }
                        Divider().overlay(PG.line)
                        SettingRow(symbol: "crown.fill", text: f.premium ? "Premium · activo" : "Premium", tint: PG.sunDark, action: { model.path.append(.premium) }) { Chevron() }
                        if f.premium {
                            Divider().overlay(PG.line)
                            SettingRow(symbol: "sensor.fill", text: "Mis medidores · \(f.deviceCode)", action: { model.path.append(.week) }) { Chevron() }
                        }
                        Divider().overlay(PG.line)
                        SettingRow(symbol: "arrow.left.arrow.right", text: "Cambiar de perfil", action: { model.forceWhoPlays = true }) { Chevron() }
                        Divider().overlay(PG.line)
                        SettingRow(symbol: "rectangle.portrait.and.arrow.right", text: "Cerrar sesión", action: { askLogout = true }) { Chevron() }
                        Divider().overlay(PG.line)
                        SettingRow(symbol: "trash", text: "Borrar mis datos", tint: PG.coral, textColor: PG.coral, action: { askDelete = true }) { EmptyView() }
                    }
                    .background(RoundedRectangle(cornerRadius: 20).fill(.white))
                    if f.premium {
                        Button("Cancelar Premium (demo)") { model.cancelPremium() }.font(PGFont.caption()).foregroundStyle(PG.muted).padding(6)
                    }
                    Spacer().frame(height: 24)
                }
                .padding(.horizontal, 20)
            }
            .background(PG.background)
            .sheet(isPresented: $adding) { KidSheet { n, a, _ in model.addKid(n, age: a) } }
            .sheet(item: $editing) { k in
                KidSheet(title: "Editar a \(k.name)", initialName: k.name, askAge: false, onDelete: { model.removeKid(k.id) }, initialAvatar: k.avatar) { n, _, av in
                    model.renameProfile(k.id, n); if !av.isEmpty { model.setAvatar(k.id, av) }
                }
            }
            .sheet(isPresented: $editingSelf) {
                KidSheet(title: "Tu perfil", initialName: p.name, askAge: false, initialAvatar: p.avatar) { n, _, av in
                    model.renameProfile(p.id, n); if !av.isEmpty { model.setAvatar(p.id, av) }
                }
            }
            .sheet(isPresented: $settingPin) {
                PinPad(title: "Nuevo PIN", subtitle: "Los peques lo necesitarán para entrar a tu perfil") { pin in model.setPin(pin); model.show("PIN guardado 🔒"); return true }
            }
            .alert("¿Cerrar sesión?", isPresented: $askLogout) {
                Button("Cerrar sesión") { model.signOut() }
                Button("Cancelar", role: .cancel) {}
            } message: { Text("Tus datos quedan guardados en tu cuenta.") }
            .alert("¿Borrar todos tus datos?", isPresented: $askDelete) {
                Button("Sí, borrar todo", role: .destructive) { Task { await model.deleteAllData() } }
                Button("Cancelar", role: .cancel) {}
            } message: { Text("Se eliminarán tu familia, perfiles, progreso, recibos y lecturas de medidores. Esta acción no se puede deshacer.") }
        }
    }
}

private struct SettingRow<Trailing: View>: View {
    let symbol: String
    let text: String
    var tint: Color = PG.inkSoft
    var textColor: Color = PG.ink
    var action: (() -> Void)? = nil
    @ViewBuilder var trailing: () -> Trailing
    var body: some View {
        let row = HStack(spacing: 14) {
            Image(systemName: symbol).font(.system(size: 18)).foregroundStyle(tint).frame(width: 24)
            Text(text).pgBold(16, color: textColor)
            Spacer()
            trailing()
        }
        .padding(.horizontal, 16).padding(.vertical, 14)
        .contentShape(Rectangle())
        if let action { Button(action: action) { row } } else { row }
    }
}

private struct Chevron: View {
    var body: some View { Image(systemName: "chevron.right").font(.system(size: 14, weight: .semibold)).foregroundStyle(PG.muted) }
}
