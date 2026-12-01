import SwiftUI

/// Estados de ánimo de Brote. Ninguno es triste: Brote siempre anima.
enum BroteMood { case idle, happy, wave, talk, think, cheer }

/// Trazos de la ilustración original (viewBox 200x200), separados por partes para animarlas.
private enum BrotePaths {
    static let trunk = svg("M87.5 120.833C90 140.833 89.1667 158.333 82.5 172.5C80.8333 176.389 82.5 178.611 87.5 179.167H112.5C117.5 178.611 118.889 176.389 116.667 172.5C110 158.333 110 140 112.5 120.833H87.5Z")
    static let trunkLight = svg("M94.1667 135.833H100.833C100 150 100 162.5 103.333 173.333H92.5C95.8333 160.833 95.8333 148.333 94.1667 135.833Z")
    static let trunkLine = svg("M107.5 154.167C105.278 157.5 105 161.389 106.667 165.833")
    static let armL = svg("M46.6665 110.833C33.3332 113.056 25.8332 106.111 24.1665 90")
    static let leafL = svg("M24.1667 94.1666C10.8334 90 10 73.3333 15 61.6666C27.5 65.8333 37.5 81.6666 24.1667 94.1666Z")
    static let veinL = svg("M24.1667 90C21.3889 83.3333 19.1667 77.5 17.5 72.5")
    static let armR = svg("M152.5 110.833C166.944 113.055 175 105.555 176.667 88.3333")
    static let leafR = svg("M175.833 93.3333C163.333 81.6666 172.5 66.6666 185.833 61.6666C190.833 74.1666 189.166 88.3333 175.833 93.3333Z")
    static let veinR = svg("M176.667 89.1667C178.889 83.0556 181.111 77.5 183.333 72.5")
    static let canopyBack = svg("M58.3333 36.6667C65 20.8334 85 15.8334 100 23.3334C115.833 15 136.667 21.6667 143.333 36.6667C161.667 40 172.5 57.5 168.333 74.1667C178.333 89.1667 170 110.833 157.5 118.333C153.333 135.833 133.333 145 116.667 140C105.833 150 85 149.167 73.3333 139.167C55 144.167 35.8333 131.667 35 115C21.6666 104.167 22.5 85 30.8333 73.3334C25.8333 55.8334 39.1666 39.1667 58.3333 36.6667Z")
    static let canopyFront = svg("M58.3334 36.6667C65 20.8334 85 15.8334 100 23.3334C115.833 15 136.667 21.6667 143.333 36.6667C161.667 40 172.5 57.5 168.333 74.1667C172.5 85 165 102.5 154.167 105.833C150 122.5 132.5 130 117.5 125.833C105 136.667 88.3334 135 76.6667 126.667C59.1667 131.667 42.5 120 41.6667 105.833C29.1667 96.6667 28.3334 83.3334 35 71.6667C30 56.6667 42.5 40.8334 58.3334 36.6667Z")
    static let shine1 = svg("M50.8335 56.6667C52.5002 45 65.0002 38.3334 76.6668 40C81.6668 40.8334 80.8335 45 75.8335 46.6667C66.6668 49.1667 60.8335 52.5 57.5002 59.1667C54.1668 64.1667 49.1668 62.5 50.8335 56.6667Z")
    static let shine2 = svg("M84.9997 36.6667C88.3331 33.3334 94.1664 33.3334 95.8331 36.6667C97.4997 40.0001 93.3331 42.5001 89.1664 41.6667C85.8331 41.6667 83.3331 39.1667 84.9997 36.6667Z")
    static let eyeL = svg("M74.167 100.833C82.4513 100.833 89.167 92.2521 89.167 81.6667C89.167 71.0812 82.4513 62.5 74.167 62.5C65.8827 62.5 59.167 71.0812 59.167 81.6667C59.167 92.2521 65.8827 100.833 74.167 100.833Z")
    static let pupilL = svg("M76.6668 95.8333C81.2692 95.8333 85.0002 90.61 85.0002 84.1667C85.0002 77.7233 81.2692 72.5 76.6668 72.5C72.0645 72.5 68.3335 77.7233 68.3335 84.1667C68.3335 90.61 72.0645 95.8333 76.6668 95.8333Z")
    static let glintL1 = svg("M73.7503 83.3333C75.5913 83.3333 77.0837 81.4679 77.0837 79.1667C77.0837 76.8655 75.5913 75 73.7503 75C71.9094 75 70.417 76.8655 70.417 79.1667C70.417 81.4679 71.9094 83.3333 73.7503 83.3333Z")
    static let glintL2 = svg("M80.0002 90.8333C80.9206 90.8333 81.6668 90.0871 81.6668 89.1667C81.6668 88.2462 80.9206 87.5 80.0002 87.5C79.0797 87.5 78.3335 88.2462 78.3335 89.1667C78.3335 90.0871 79.0797 90.8333 80.0002 90.8333Z")
    static let eyeR = svg("M125.833 100.833C134.118 100.833 140.833 92.2521 140.833 81.6667C140.833 71.0812 134.118 62.5 125.833 62.5C117.549 62.5 110.833 71.0812 110.833 81.6667C110.833 92.2521 117.549 100.833 125.833 100.833Z")
    static let pupilR = svg("M123.333 95.8333C127.936 95.8333 131.667 90.61 131.667 84.1667C131.667 77.7233 127.936 72.5 123.333 72.5C118.731 72.5 115 77.7233 115 84.1667C115 90.61 118.731 95.8333 123.333 95.8333Z")
    static let glintR1 = svg("M120.417 83.3333C122.258 83.3333 123.75 81.4679 123.75 79.1667C123.75 76.8655 122.258 75 120.417 75C118.576 75 117.083 76.8655 117.083 79.1667C117.083 81.4679 118.576 83.3333 120.417 83.3333Z")
    static let glintR2 = svg("M126.667 90.8333C127.587 90.8333 128.333 90.0871 128.333 89.1667C128.333 88.2462 127.587 87.5 126.667 87.5C125.746 87.5 125 88.2462 125 89.1667C125 90.0871 125.746 90.8333 126.667 90.8333Z")
    static let cheekL = svg("M56.6668 106.667C61.2692 106.667 65.0002 104.428 65.0002 101.667C65.0002 98.9052 61.2692 96.6666 56.6668 96.6666C52.0645 96.6666 48.3335 98.9052 48.3335 101.667C48.3335 104.428 52.0645 106.667 56.6668 106.667Z")
    static let cheekR = svg("M143.333 106.667C147.936 106.667 151.667 104.428 151.667 101.667C151.667 98.9052 147.936 96.6666 143.333 96.6666C138.731 96.6666 135 98.9052 135 101.667C135 104.428 138.731 106.667 143.333 106.667Z")
    static let mouth = svg("M85 105.833C95 110.278 105 110.278 115 105.833C113.333 125.833 87.5 125.833 85 105.833Z")
    static let tongue = svg("M91.667 116.667C97.2225 112.778 102.778 112.778 108.334 116.667C102.778 121.111 97.2225 121.111 91.667 116.667Z")
    static let crown = svg("M78 30 L84 6 L94 20 L100 2 L106 20 L116 6 L122 30 Z")
}

private let trunkFill = Color(hex: 0xA86D33), trunkStroke = Color(hex: 0x885326), trunkLight = Color(hex: 0xC78A48)
private let leafDark = Color(hex: 0x23964F), leafMid = Color(hex: 0x34C26B), leafShine = Color(hex: 0x70DD91)
private let eyeLine = Color(hex: 0x18783F), pupil = Color(hex: 0x244C36), cheek = Color(hex: 0x91E5A2), tongue = Color(hex: 0xF38C94)

/// Brote animado: respira, parpadea, mueve sus ramitas y reacciona según `mood`.
struct Brote: View {
    var size: CGFloat = 120
    var mood: BroteMood = .idle
    var crown = false
    var lookX: CGFloat = 0
    var lookY: CGFloat = 0
    /// Apertura de la boca (0 cerrada … 1 abierta) según el instante, para sincronizarla con la voz; nil = según el ánimo.
    var mouth: ((Double) -> Double)? = nil
    @State private var seed = Double.random(in: 0...10)

    var body: some View {
        TimelineView(.animation) { tl in
            let now = tl.date.timeIntervalSinceReferenceDate
            let t = now + seed
            let m = mouth?(now)
            Canvas { ctx, sz in draw(&ctx, sz, t, m) }
        }
        .frame(width: size, height: size)
        .accessibilityLabel("Brote, la mascota de PlanetGo")
    }

    private func draw(_ ctx: inout GraphicsContext, _ sz: CGSize, _ t: Double, _ mouthOverride: Double? = nil) {
        // La ilustración mide 200 unidades, pero con saltos, corona y ramitas abiertas necesita ~240.
        let s = min(sz.width, sz.height) / 240
        let breath = sin(t * 2 * .pi / 1.8)
        let fast = sin(t * 2 * .pi / 0.56)
        let fastPhase = (t / 0.56).truncatingRemainder(dividingBy: 1)
        let jumping = mood == .happy || mood == .cheer
        let jump = jumping ? -abs(sin(fastPhase * .pi)) * 22 : 0
        let squash = jumping ? 1 + (1 - abs(sin(fastPhase * .pi))) * 0.07 : 1 + breath * 0.012
        let bob = breath * 2.4

        // Ramitas: negativo (izq.) y positivo (der.) las abre hacia afuera para que siempre se vean.
        let armL: Double = switch mood {
        case .happy: -12 - abs(fast) * 18
        case .cheer: -4 - fast * 16
        case .talk: -4 + breath * 6
        default: breath * 5
        }
        let armR: Double = switch mood {
        case .wave: 8 + fast * 18
        case .happy: 12 + abs(fast) * 18
        case .cheer: 4 + fast * 16
        case .talk: 4 - breath * 6
        default: -breath * 5
        }
        let mouthOpen: Double = if let mouthOverride { 0.3 + mouthOverride * 0.95 } else { switch mood {
        case .talk: 0.8 + 0.35 * sin(t * 2 * .pi / 0.34)
        case .happy, .cheer: 1.2
        case .think: 0.55
        default: 1
        } }
        // Parpadeo pseudoaleatorio cada ~3 s
        let cycle = (t / 3.1).truncatingRemainder(dividingBy: 1)
        let blink = cycle > 0.955 ? 0.08 : 1.0
        let lx = mood == .think ? -0.7 : lookX
        let ly = mood == .think ? -0.8 : lookY
        let tilt = mood == .think ? -5.0 : 0

        ctx.scaleBy(x: s, y: s)
        ctx.translateBy(x: 20, y: 32 + jump)
        ctx.rotate(around: CGPoint(x: 100, y: 178), degrees: tilt)

        var trunk = ctx
        trunk.scale(around: CGPoint(x: 100, y: 179), x: 1 / squash, y: squash)
        trunk.fill(BrotePaths.trunk, with: .color(trunkFill))
        trunk.stroke(BrotePaths.trunk, with: .color(trunkStroke), style: StrokeStyle(lineWidth: 3.33, lineJoin: .round))
        trunk.fill(BrotePaths.trunkLight, with: .color(trunkLight))
        trunk.stroke(BrotePaths.trunkLine, with: .color(trunkStroke), style: StrokeStyle(lineWidth: 2.5, lineCap: .round))

        var body = ctx
        body.translateBy(x: 0, y: bob)
        var l = body; l.rotate(around: CGPoint(x: 47, y: 111), degrees: armL)
        drawArm(&l, BrotePaths.armL, BrotePaths.leafL, BrotePaths.veinL)
        var r = body; r.rotate(around: CGPoint(x: 152, y: 111), degrees: armR)
        drawArm(&r, BrotePaths.armR, BrotePaths.leafR, BrotePaths.veinR)

        var head = body
        head.scale(around: CGPoint(x: 100, y: 140), x: 1 / squash, y: squash)
        head.fill(BrotePaths.canopyBack, with: .color(leafDark))
        head.stroke(BrotePaths.canopyBack, with: .color(leafDark), style: StrokeStyle(lineWidth: 3.33, lineJoin: .round))
        head.fill(BrotePaths.canopyFront, with: .color(leafMid))
        head.fill(BrotePaths.shine1, with: .color(leafShine))
        head.fill(BrotePaths.shine2, with: .color(leafShine))
        if crown {
            var c = head
            c.rotate(around: CGPoint(x: 100, y: 30), degrees: fast * 3)
            c.translateBy(x: 0, y: -10)
            c.fill(BrotePaths.crown, with: .color(PG.sun))
            c.stroke(BrotePaths.crown, with: .color(PG.sunDark), style: StrokeStyle(lineWidth: 3, lineJoin: .round))
        }
        drawEye(&head, BrotePaths.eyeL, BrotePaths.pupilL, BrotePaths.glintL1, BrotePaths.glintL2, CGPoint(x: 74.2, y: 81.7), blink, lx, ly)
        drawEye(&head, BrotePaths.eyeR, BrotePaths.pupilR, BrotePaths.glintR1, BrotePaths.glintR2, CGPoint(x: 125.8, y: 81.7), blink, lx, ly)
        head.fill(BrotePaths.cheekL, with: .color(cheek))
        head.fill(BrotePaths.cheekR, with: .color(cheek))
        var m = head
        m.scale(around: CGPoint(x: 100, y: 107), x: 1, y: mouthOpen)
        m.fill(BrotePaths.mouth, with: .color(pupil))
        m.stroke(BrotePaths.mouth, with: .color(pupil), style: StrokeStyle(lineWidth: 2.5, lineJoin: .round))
        m.fill(BrotePaths.tongue, with: .color(tongue))
    }

    private func drawArm(_ c: inout GraphicsContext, _ arm: Path, _ leaf: Path, _ vein: Path) {
        c.stroke(arm, with: .color(leafDark), style: StrokeStyle(lineWidth: 5.83, lineCap: .round))
        c.fill(leaf, with: .color(leafMid))
        c.stroke(leaf, with: .color(leafDark), style: StrokeStyle(lineWidth: 2.92, lineJoin: .round))
        c.stroke(vein, with: .color(leafDark), style: StrokeStyle(lineWidth: 2.08, lineCap: .round))
    }

    private func drawEye(_ c: inout GraphicsContext, _ eye: Path, _ pup: Path, _ g1: Path, _ g2: Path, _ center: CGPoint, _ blink: Double, _ lx: CGFloat, _ ly: CGFloat) {
        var e = c
        e.scale(around: center, x: 1, y: blink)
        e.fill(eye, with: .color(.white))
        e.stroke(eye, with: .color(eyeLine), lineWidth: 2.5)
        e.translateBy(x: lx * 4, y: ly * 4)
        e.fill(pup, with: .color(pupil))
        e.fill(g1, with: .color(.white))
        e.fill(g2, with: .color(.white))
    }
}

extension GraphicsContext {
    mutating func rotate(around p: CGPoint, degrees: Double) {
        translateBy(x: p.x, y: p.y); rotate(by: .degrees(degrees)); translateBy(x: -p.x, y: -p.y)
    }
    mutating func scale(around p: CGPoint, x: Double, y: Double) {
        translateBy(x: p.x, y: p.y); scaleBy(x: x, y: y); translateBy(x: -p.x, y: -p.y)
    }
}

/// Parser mínimo de trazos SVG (M, L, H, V, C, Q, Z, absolutos y relativos).
func svg(_ d: String) -> Path {
    var path = Path()
    var tokens: [String] = []
    var current = ""
    for ch in d {
        if ch.isLetter && ch != "e" {
            if !current.isEmpty { tokens.append(current); current = "" }
            tokens.append(String(ch))
        } else if ch == " " || ch == "," {
            if !current.isEmpty { tokens.append(current); current = "" }
        } else if ch == "-" && !current.isEmpty && current.last != "e" {
            tokens.append(current); current = "-"
        } else {
            current.append(ch)
        }
    }
    if !current.isEmpty { tokens.append(current) }

    var i = 0, cmd: Character = "M"
    var pt = CGPoint.zero, start = CGPoint.zero
    func num() -> CGFloat { defer { i += 1 }; return CGFloat(Double(tokens[i]) ?? 0) }
    while i < tokens.count {
        if let c = tokens[i].first, c.isLetter { cmd = c; i += 1; if c == "Z" || c == "z" { path.closeSubpath(); pt = start; continue } }
        let rel = cmd.isLowercase
        let base = rel ? pt : .zero
        switch cmd.uppercased() {
        case "M":
            pt = CGPoint(x: base.x + num(), y: base.y + num()); start = pt; path.move(to: pt); cmd = rel ? "l" : "L"
        case "L":
            pt = CGPoint(x: base.x + num(), y: base.y + num()); path.addLine(to: pt)
        case "H":
            pt = CGPoint(x: (rel ? pt.x : 0) + num(), y: pt.y); path.addLine(to: pt)
        case "V":
            pt = CGPoint(x: pt.x, y: (rel ? pt.y : 0) + num()); path.addLine(to: pt)
        case "C":
            let c1 = CGPoint(x: base.x + num(), y: base.y + num()), c2 = CGPoint(x: base.x + num(), y: base.y + num())
            pt = CGPoint(x: base.x + num(), y: base.y + num()); path.addCurve(to: pt, control1: c1, control2: c2)
        case "Q":
            let c1 = CGPoint(x: base.x + num(), y: base.y + num())
            pt = CGPoint(x: base.x + num(), y: base.y + num()); path.addQuadCurve(to: pt, control: c1)
        default:
            i += 1
        }
    }
    return path
}
