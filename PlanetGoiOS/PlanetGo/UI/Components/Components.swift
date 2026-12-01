import SwiftUI

/// Vocabulario de íconos usado por content.json (mismo mapa en Android con Material Icons).
func pgSymbol(_ key: String) -> String {
    switch key {
    case "plug": "powerplug.fill"
    case "bulb": "lightbulb"
    case "sun": "sun.max.fill"
    case "tv": "tv.fill"
    case "fridge": "refrigerator.fill"
    case "washer": "washer.fill"
    case "fan": "fan.fill"
    case "bolt": "bolt.fill"
    case "drop": "drop.fill"
    case "shower": "shower.fill"
    case "faucet": "spigot.fill"
    case "toilet": "toilet.fill"
    case "bucket": "drop.circle.fill"
    case "car": "car.fill"
    case "bus": "bus.fill"
    case "bike": "bicycle"
    case "walk": "figure.walk"
    case "tree": "tree.fill"
    case "leaf": "leaf.fill"
    case "wind": "wind"
    case "smoke": "smoke.fill"
    case "cloud": "cloud.fill"
    case "fire": "flame.fill"
    case "factory": "building.2.fill"
    case "trash": "trash.fill"
    case "recycle": "arrow.3.trianglepath"
    case "battery": "battery.100percent.bolt"
    case "bottle": "waterbottle.fill"
    case "box": "shippingbox.fill"
    case "paper": "doc.text.fill"
    case "apple": "carrot.fill"
    case "can": "cylinder.fill"
    case "glass": "wineglass.fill"
    case "shirt": "tshirt.fill"
    case "shoe": "shoe.fill"
    case "bag": "bag.fill"
    case "cup": "cup.and.saucer.fill"
    case "seed": "laurel.leading"
    case "worm": "ladybug.fill"
    case "fish": "fish.fill"
    case "bear": "pawprint.fill"
    case "money": "dollarsign.circle.fill"
    case "clock": "clock.fill"
    case "home": "house.fill"
    case "plant": "camera.macro"
    case "pizza", "meat", "beans": "fork.knife"
    case "sprout": "leaf.arrow.triangle.circlepath"
    case "earth": "globe.americas.fill"
    case "ice": "snowflake"
    case "star": "star.fill"
    case "check": "checkmark"
    case "heart": "heart.fill"
    case "tools": "wrench.and.screwdriver.fill"
    case "store": "storefront.fill"
    case "phone": "phone.fill"
    default: "leaf.fill"
    }
}

enum GameStyle { case primary, secondary, premium, danger, water }

/// Botón con borde inferior 3D estilo juego. Se "hunde" al presionarlo.
struct GameButton: View {
    let title: String
    var style: GameStyle = .primary
    var enabled = true
    var icon: String? = nil
    let action: () -> Void

    init(_ title: String, style: GameStyle = .primary, enabled: Bool = true, icon: String? = nil, action: @escaping () -> Void) {
        self.title = title; self.style = style; self.enabled = enabled; self.icon = icon; self.action = action
    }

    var body: some View {
        Button(action: {
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
            action()
        }) {
            HStack(spacing: 8) {
                if let icon { Image(systemName: icon).font(.system(size: 18, weight: .bold)) }
                Text(title.uppercased()).font(PGFont.title(17)).tracking(0.6)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(Game3DStyle(colors: colors))
        .disabled(!enabled)
    }

    private var colors: (face: Color, edge: Color, text: Color, border: Color) {
        if !enabled { return (PG.locked, PG.lockedDark, PG.muted, .clear) }
        switch style {
        case .primary: return (PG.leaf, PG.leafDark, .white, .clear)
        case .secondary: return (.white, PG.line, PG.leafDark, PG.line)
        case .premium: return (PG.sun, PG.sunDark, PG.ink, .clear)
        case .water: return (PG.water, PG.waterDark, .white, .clear)
        case .danger: return (PG.coral, PG.coralDark, .white, .clear)
        }
    }
}

struct Game3DStyle: ButtonStyle {
    let colors: (face: Color, edge: Color, text: Color, border: Color)
    func makeBody(configuration: Configuration) -> some View {
        let pressed = configuration.isPressed
        configuration.label
            .foregroundStyle(colors.text)
            .frame(height: 56)
            .background(RoundedRectangle(cornerRadius: 16).fill(colors.face))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(colors.border, lineWidth: 2))
            .offset(y: pressed ? 4 : 0)
            .background(RoundedRectangle(cornerRadius: 16).fill(colors.edge).offset(y: 4))
            .padding(.bottom, 4)
            .animation(.easeOut(duration: 0.06), value: pressed)
    }
}

/// Estilo de "presionar y encoger" para tarjetas.
struct PressableStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.6), value: configuration.isPressed)
    }
}

struct PGCard<Content: View>: View {
    var color: Color = .white
    var padding: CGFloat = 16
    @ViewBuilder var content: () -> Content
    var body: some View {
        VStack(alignment: .leading, spacing: 0, content: content)
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 20).fill(color))
    }
}

struct IconBubble: View {
    let symbol: String
    var tint: Color
    var bg: Color
    var size: CGFloat = 44
    var iconSize: CGFloat = 22
    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: iconSize, weight: .semibold))
            .foregroundStyle(tint)
            .frame(width: size, height: size)
            .background(Circle().fill(bg))
    }
}

struct Avatar: View {
    let name: String
    let colorIndex: Int
    var size: CGFloat = 40
    var avatar: String = ""
    var body: some View {
        if !avatar.isEmpty, let def = Content.shared.avatar(avatar) {
            AvatarArt(def: def, size: size)
        } else {
            initial
        }
    }
    private var initial: some View {
        Text(String(name.trimmingCharacters(in: .whitespaces).prefix(1)).uppercased())
            .font(PGFont.title(size * 0.42))
            .foregroundStyle(.white)
            .frame(width: size, height: size)
            .background(Circle().fill(avatarColor(colorIndex)))
    }
}

struct ProgressPill: View {
    let progress: Double
    var color: Color = PG.leaf
    var body: some View {
        GeometryReader { g in
            ZStack(alignment: .leading) {
                Capsule().fill(PG.line)
                Capsule().fill(color).frame(width: max(14, g.size.width * min(max(progress, 0), 1)))
                    .overlay(alignment: .top) {
                        Capsule().fill(.white.opacity(0.3)).frame(height: 4).padding(.horizontal, 8).padding(.top, 3)
                    }
            }
        }
        .frame(height: 14)
        .animation(.spring(response: 0.5, dampingFraction: 0.7), value: progress)
    }
}

/// Encabezado con atrás/cerrar y barra de progreso o título.
struct TopBar<Trailing: View>: View {
    var onBack: (() -> Void)?
    var title: String? = nil
    var close = false
    var progress: Double? = nil
    @ViewBuilder var trailing: () -> Trailing

    var body: some View {
        HStack(spacing: 8) {
            if let onBack {
                Button(action: onBack) {
                    Image(systemName: close ? "xmark" : "chevron.left")
                        .font(.system(size: 22, weight: .semibold)).foregroundStyle(PG.muted)
                        .frame(width: 44, height: 44)
                }
                .accessibilityLabel(close ? "Cerrar" : "Atrás")
            }
            if let progress {
                ProgressPill(progress: progress).padding(.horizontal, 6)
            } else if let title {
                Text(title).pgTitle(24).lineLimit(1)
                Spacer()
            } else { Spacer() }
            trailing()
        }
        .padding(.horizontal, 12).padding(.vertical, 6)
    }
}

extension TopBar where Trailing == EmptyView {
    init(onBack: (() -> Void)?, title: String? = nil, close: Bool = false, progress: Double? = nil) {
        self.init(onBack: onBack, title: title, close: close, progress: progress) { EmptyView() }
    }
}

struct StreakStars: View {
    let streak: Int
    let stars: Int
    var body: some View {
        HStack(spacing: 14) {
            Label("\(streak)", systemImage: "flame.fill").foregroundStyle(PG.coral)
            Label("\(stars)", systemImage: "star.fill").foregroundStyle(PG.sunDark)
        }
        .font(PGFont.bold(17))
        .labelStyle(TightLabel())
    }
}

struct TightLabel: LabelStyle {
    func makeBody(configuration: Configuration) -> some View { HStack(spacing: 4) { configuration.icon; configuration.title } }
}

struct Pill: View {
    let text: String
    var color: Color
    var bg: Color
    var icon: String? = nil
    var body: some View {
        HStack(spacing: 6) {
            if let icon { Image(systemName: icon).font(.system(size: 13, weight: .bold)) }
            Text(text).font(PGFont.caption())
        }
        .foregroundStyle(color)
        .padding(.horizontal, 12).padding(.vertical, 6)
        .background(Capsule().fill(bg))
    }
}

enum TileState { case normal, correct, wrong }

/// Opción grande seleccionable (quiz, "¿Cómo te mueves?").
struct OptionTile: View {
    let text: String
    let symbol: String
    let selected: Bool
    var accent: Color = PG.water
    var accentLight: Color = PG.waterLight
    var state: TileState = .normal
    let action: () -> Void

    var body: some View {
        let (bg, border, fg): (Color, Color, Color) = switch state {
        case .correct: (PG.leafLight, PG.leaf, PG.leafDark)
        case .wrong: (PG.coralLight, PG.coral, PG.coral)
        case .normal: selected ? (accentLight, accent, accent) : (.white, .white, PG.ink)
        }
        Button(action: action) {
            VStack(spacing: 8) {
                Image(systemName: symbol).font(.system(size: 28, weight: .semibold)).frame(height: 34)
                Text(text).font(PGFont.bold(15)).multilineTextAlignment(.center)
            }
            .foregroundStyle(fg)
            .frame(maxWidth: .infinity, minHeight: 100)
            .padding(.horizontal, 8)
            .background(RoundedRectangle(cornerRadius: 18).fill(bg))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(border, lineWidth: 2))
        }
        .buttonStyle(PressableStyle())
        .scaleEffect(selected ? 1.03 : 1)
        .animation(.spring(response: 0.3, dampingFraction: 0.5), value: selected)
    }
}

/// Globo de diálogo con colita hacia la izquierda (para Brote).
struct SpeechBubble: View {
    let text: String
    var color: Color = .white
    var body: some View {
        HStack(spacing: 0) {
            Triangle().fill(color).frame(width: 12, height: 18)
            Text(text).pgBody(15)
                .padding(.horizontal, 14).padding(.vertical, 10)
                .background(RoundedRectangle(cornerRadius: 18).fill(color))
        }
    }
}

struct Triangle: Shape {
    func path(in r: CGRect) -> Path {
        Path { p in p.move(to: CGPoint(x: r.maxX, y: r.minY)); p.addLine(to: CGPoint(x: r.minX, y: r.midY)); p.addLine(to: CGPoint(x: r.maxX, y: r.maxY)); p.closeSubpath() }
    }
}

/// Panel inferior tras COMPROBAR. Los errores usan coral suave y un mensaje amable.
struct FeedbackPanel: View {
    let correct: Bool
    let title: String
    let explain: String
    let onContinue: () -> Void
    var body: some View {
        let fg = correct ? PG.leafDark : Color(hex: 0xD9592B)
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 10) {
                Image(systemName: correct ? "checkmark" : "lightbulb.fill").font(.system(size: 17, weight: .bold)).foregroundStyle(fg)
                    .frame(width: 36, height: 36).background(Circle().fill(.white))
                Text(title).pgTitle(20, color: fg)
            }
            if !explain.isEmpty { Text(explain).pgBody(16, color: fg) }
            GameButton("Continuar", style: correct ? .primary : .danger, action: onContinue).padding(.top, 8)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(UnevenRoundedRectangle(topLeadingRadius: 24, topTrailingRadius: 24).fill(correct ? PG.leafLight : PG.coralLight).ignoresSafeArea(edges: .bottom))
        .transition(.move(edge: .bottom).combined(with: .opacity))
    }
}

/// Brote se asoma desde un lado con un mensaje (como Duo entre lecciones).
struct BroteCoach: View {
    let text: String
    var mood: BroteMood = .cheer
    var body: some View {
        HStack(spacing: 0) {
            Brote(size: 110, mood: mood)
            SpeechBubble(text: text).frame(maxWidth: 230, alignment: .leading)
        }
        .padding(8)
        .transition(.move(edge: .leading).combined(with: .opacity))
    }
}

struct PGTextField: View {
    let placeholder: String
    @Binding var text: String
    var keyboard: UIKeyboardType = .default
    var container: Color = .white
    @FocusState private var focused: Bool
    var body: some View {
        TextField("", text: $text, prompt: Text(placeholder).foregroundStyle(PG.muted))
            .font(PGFont.body())
            .foregroundStyle(PG.ink)
            .keyboardType(keyboard)
            .focused($focused)
            .padding(.horizontal, 16).frame(height: 54)
            .background(RoundedRectangle(cornerRadius: 16).fill(container))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(focused ? PG.leaf : .clear, lineWidth: 2))
            .contentShape(RoundedRectangle(cornerRadius: 16))
            .onTapGesture { focused = true }
    }
}

/// Confeti de hojitas para celebrar.
struct Confetti: View {
    private let pieces = (0..<40).map { _ in (x: Double.random(in: 0...1), speed: Double.random(in: 0.4...1), color: [PG.leaf, PG.sun, PG.water, PG.air, PG.coral].randomElement()!) }
    var body: some View {
        TimelineView(.animation) { tl in
            let t = tl.date.timeIntervalSinceReferenceDate / 3.2
            Canvas { ctx, size in
                for (i, p) in pieces.enumerated() {
                    let prog = (t * p.speed + Double(i) / 40).truncatingRemainder(dividingBy: 1)
                    let y = prog * size.height * 1.1 - 40
                    let x = p.x * size.width + sin((prog * 6 + Double(i)) * 1.3) * 30
                    var c = ctx
                    c.translateBy(x: x, y: y)
                    c.rotate(by: .degrees(prog * 360 * (i % 2 == 0 ? 1 : -1)))
                    let rect = i % 3 == 0 ? CGRect(x: -4, y: -4, width: 8, height: 8) : CGRect(x: -8, y: -3, width: 16, height: 7)
                    c.fill(i % 3 == 0 ? Path(ellipseIn: rect) : Path(roundedRect: rect, cornerRadius: 3), with: .color(p.color))
                }
            }
        }
        .allowsHitTesting(false)
    }
}

/// Puntos animados de "Brote está escribiendo".
struct TypingDots: View {
    var color: Color = PG.muted
    var body: some View {
        TimelineView(.animation) { tl in
            let t = tl.date.timeIntervalSinceReferenceDate
            HStack(spacing: 5) {
                ForEach(0..<3) { i in
                    Circle().fill(color.opacity(0.35 + 0.65 * (sin(t * 7 - Double(i) * 0.8) + 1) / 2)).frame(width: 8, height: 8)
                }
            }
        }
    }
}

struct SectionTitle<Trailing: View>: View {
    let text: String
    @ViewBuilder var trailing: () -> Trailing
    var body: some View {
        HStack(spacing: 8) { Text(text).pgTitle(20); trailing(); Spacer() }.padding(.top, 8).padding(.bottom, 10)
    }
}

extension SectionTitle where Trailing == EmptyView {
    init(_ text: String) { self.init(text: text) { EmptyView() } }
}

/// Toast inferior.
struct ToastView: View {
    let text: String
    var body: some View {
        Text(text).pgBody(15, color: .white)
            .padding(.horizontal, 18).padding(.vertical, 12)
            .background(Capsule().fill(PG.ink))
            .padding(.horizontal, 24)
            .transition(.move(edge: .bottom).combined(with: .opacity))
    }
}

/// Teclado de PIN de 4 dígitos (control parental).
struct PinPad: View {
    let title: String
    let subtitle: String
    let onComplete: (String) -> Bool
    @State private var pin = ""
    @State private var error = false
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        VStack(spacing: 16) {
            Text(title).pgTitle(20)
            Text(subtitle).pgCaption().multilineTextAlignment(.center)
            HStack(spacing: 14) {
                ForEach(0..<4) { i in Circle().fill(i < pin.count ? (error ? PG.coral : PG.leaf) : PG.line).frame(width: 18, height: 18) }
            }
            if error { Text("Ese no es. Intenta de nuevo.").pgCaption(color: PG.coral) }
            let keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "<"]
            LazyVGrid(columns: Array(repeating: GridItem(.fixed(76)), count: 3), spacing: 10) {
                ForEach(keys, id: \.self) { k in
                    Button {
                        error = false
                        if k == "<" { pin = String(pin.dropLast()) }
                        else if pin.count < 4 {
                            pin += k
                            if pin.count == 4 {
                                if onComplete(pin) { dismiss() } else { error = true; pin = "" }
                            }
                        }
                    } label: {
                        Group {
                            if k == "<" { Image(systemName: "delete.left").foregroundStyle(PG.inkSoft) } else { Text(k).pgTitle(24) }
                        }
                        .frame(width: 66, height: 66)
                        .background(Circle().fill(k.isEmpty ? .clear : .white))
                    }
                    .disabled(k.isEmpty)
                }
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(PG.background)
        .presentationDetents([.medium, .large])
    }
}

/// Añadir o editar un peque.
struct KidSheet: View {
    var title = "Añadir peque"
    var initialName = ""
    var askAge = true
    var onDelete: (() -> Void)? = nil
    /// nil = sin selector de avatar (al añadir un peque, su avatar se asigna al terminar su juego de bienvenida).
    var initialAvatar: String? = nil
    let onSave: (String, Int, String) -> Void
    @State private var name = ""
    @State private var age = 7
    @State private var avatar = ""
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text(title).pgTitle(22)
            PGTextField(placeholder: "Nombre", text: $name)
            if askAge {
                Text("Edad").pgCaption()
                AgeChips(age: $age, bg: .white)
            }
            if initialAvatar != nil {
                Text("Avatar").pgCaption()
                AvatarGrid(selected: $avatar)
            }
            Spacer()
            GameButton("Guardar", enabled: !name.trimmingCharacters(in: .whitespaces).isEmpty) { onSave(name, age, avatar); dismiss() }
            if let onDelete { GameButton("Quitar de la familia", style: .secondary) { onDelete(); dismiss() } }
        }
        .padding(24)
        .background(PG.background)
        .onAppear { name = initialName; avatar = initialAvatar ?? "" }
        .presentationDetents(initialAvatar != nil ? [.large] : [.medium])
    }
}

struct AgeChips: View {
    @Binding var age: Int
    var bg: Color = PG.background
    var body: some View {
        HStack(spacing: 8) {
            ForEach([(4, "3-5"), (7, "6-8"), (10, "9-11"), (13, "12+")], id: \.0) { a, label in
                Button { age = a } label: {
                    Text(label).font(PGFont.bold(14)).foregroundStyle(age == a ? PG.airDark : PG.inkSoft)
                        .padding(.horizontal, 14).padding(.vertical, 8)
                        .background(RoundedRectangle(cornerRadius: 12).fill(age == a ? PG.airLight : bg))
                }
            }
        }
    }
}
