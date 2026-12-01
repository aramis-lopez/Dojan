import SwiftUI
import CoreText

/// Paleta del sistema visual "Mi Huella Verde" (Figma · 00 Sistema visual).
enum PG {
    static let leaf = Color(hex: 0x35C46B)
    static let leafDark = Color(hex: 0x23964F)
    static let leafLight = Color(hex: 0xE3F5E9)
    static let sun = Color(hex: 0xFFC23D)
    static let sunDark = Color(hex: 0xDFA21D)
    static let sunLight = Color(hex: 0xFEF3D6)
    static let water = Color(hex: 0x3DA8F5)
    static let waterDark = Color(hex: 0x2186D2)
    static let waterLight = Color(hex: 0xE0EFFB)
    static let air = Color(hex: 0x9B8AFB)
    static let airDark = Color(hex: 0x7B69E3)
    static let airLight = Color(hex: 0xEDEAFD)
    static let soil = Color(hex: 0xC98A4B)
    static let soilDark = Color(hex: 0xA86D33)
    static let soilLight = Color(hex: 0xF4E8DB)
    static let coral = Color(hex: 0xFF7B4A)
    static let coralDark = Color(hex: 0xE0612F)
    static let coralLight = Color(hex: 0xFDE8E0)

    static let background = Color(hex: 0xF3F8F1)
    static let card = Color.white
    static let ink = Color(hex: 0x173A2A)
    static let inkSoft = Color(hex: 0x5E7268)
    static let muted = Color(hex: 0x9AA8A0)
    static let line = Color(hex: 0xE3EBE4)
    static let locked = Color(hex: 0xDDE5DE)
    static let lockedDark = Color(hex: 0xC3CEC5)
    static let scannerBg = Color(hex: 0x163A2B)
    static let gray = Color(hex: 0x8C9A92)
    static let grayDark = Color(hex: 0x6E7C74)
    static let grayLight = Color(hex: 0xEDF1EE)
}

struct TopicColors { let main: Color; let dark: Color; let light: Color }

func topicColors(_ topic: String) -> TopicColors {
    switch topic {
    case "energia": TopicColors(main: PG.sun, dark: PG.sunDark, light: PG.sunLight)
    case "agua": TopicColors(main: PG.water, dark: PG.waterDark, light: PG.waterLight)
    case "aire": TopicColors(main: PG.air, dark: PG.airDark, light: PG.airLight)
    case "suelo": TopicColors(main: PG.soil, dark: PG.soilDark, light: PG.soilLight)
    default: TopicColors(main: PG.leaf, dark: PG.leafDark, light: PG.leafLight)
    }
}

/// Colores de los botes de basura (NOM / CDMX).
func binColors(_ bin: String) -> TopicColors {
    switch bin {
    case "organico": TopicColors(main: PG.leaf, dark: PG.leafDark, light: PG.leafLight)
    case "reciclable": TopicColors(main: PG.water, dark: PG.waterDark, light: PG.waterLight)
    case "especial": TopicColors(main: PG.coral, dark: PG.coralDark, light: PG.coralLight)
    case "donar": TopicColors(main: PG.air, dark: PG.airDark, light: PG.airLight)
    default: TopicColors(main: PG.gray, dark: PG.grayDark, light: PG.grayLight)
    }
}

let avatarPalette: [Color] = [PG.leaf, PG.air, PG.water, PG.coral, PG.sun, PG.soil]
func avatarColor(_ index: Int) -> Color { avatarPalette[((index % avatarPalette.count) + avatarPalette.count) % avatarPalette.count] }

extension Color {
    init(hex: UInt32) {
        self.init(.sRGB, red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

/// Tipografía: títulos en Fredoka Bold, texto en Nunito.
enum PGFont {
    static func title(_ size: CGFloat) -> Font { .custom("Fredoka-Bold", size: size) }
    static func semi(_ size: CGFloat) -> Font { .custom("Fredoka-SemiBold", size: size) }
    static func body(_ size: CGFloat = 16) -> Font { .custom("Nunito-SemiBold", size: size) }
    static func bold(_ size: CGFloat = 16) -> Font { .custom("Nunito-ExtraBold", size: size) }
    static func caption(_ size: CGFloat = 13) -> Font { .custom("Nunito-Bold", size: size) }

    /// Registra las fuentes incluidas en Resources/Fonts (no requiere UIAppFonts en Info.plist).
    static func register() {
        for name in ["Fredoka-Bold", "Fredoka-SemiBold", "Nunito-Regular", "Nunito-SemiBold", "Nunito-Bold", "Nunito-ExtraBold"] {
            guard let url = Bundle.main.url(forResource: name, withExtension: "ttf") else { continue }
            CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
        }
    }
}

extension View {
    func pgTitle(_ size: CGFloat = 26, color: Color = PG.ink) -> some View { font(PGFont.title(size)).foregroundStyle(color) }
    func pgBody(_ size: CGFloat = 16, color: Color = PG.ink) -> some View { font(PGFont.body(size)).foregroundStyle(color) }
    func pgBold(_ size: CGFloat = 16, color: Color = PG.ink) -> some View { font(PGFont.bold(size)).foregroundStyle(color) }
    func pgCaption(_ size: CGFloat = 13, color: Color = PG.inkSoft) -> some View { font(PGFont.caption(size)).foregroundStyle(color) }
}
