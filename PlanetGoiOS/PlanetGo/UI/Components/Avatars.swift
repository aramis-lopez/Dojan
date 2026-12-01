import SwiftUI

/// Trazos ya convertidos de cada avatar (se leen una sola vez).
@MainActor
private enum AvatarCache {
    static var paths: [String: [Path]] = [:]
    static func of(_ def: AvatarDef) -> [Path] {
        if let p = paths[def.id] { return p }
        let p = def.layers.map { svg($0.d) }
        paths[def.id] = p
        return p
    }
}

private func hexColor(_ s: String) -> Color { Color(hex: UInt32(s.dropFirst(), radix: 16) ?? 0xE3F5E9) }

/// Dibuja un avatar (ilustración vectorial de content.json) dentro de un círculo.
struct AvatarArt: View {
    let def: AvatarDef
    var size: CGFloat = 56
    var body: some View {
        let ps = AvatarCache.of(def)
        let layers = def.layers
        Canvas { ctx, sz in
            ctx.clip(to: Path(ellipseIn: CGRect(origin: .zero, size: sz)))
            ctx.fill(Path(CGRect(origin: .zero, size: sz)), with: .color(hexColor(def.bg)))
            ctx.scaleBy(x: sz.width / 100, y: sz.height / 100)
            for (i, l) in layers.enumerated() {
                var c = ctx
                c.opacity = l.alpha
                if let s = l.stroke {
                    c.stroke(ps[i], with: .color(hexColor(s)), style: StrokeStyle(lineWidth: l.width, lineCap: .round, lineJoin: .round))
                } else if let f = l.fill {
                    c.fill(ps[i], with: .color(hexColor(f)))
                }
            }
        }
        .frame(width: size, height: size)
        .accessibilityLabel("Avatar: \(def.name)")
    }
}

/// Avatar grande con un lápiz: al tocarlo se abre el selector.
struct EditableAvatar: View {
    let name: String, colorIndex: Int, avatar: String
    var size: CGFloat = 96
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Avatar(name: name, colorIndex: colorIndex, size: size, avatar: avatar)
                .overlay(alignment: .bottomTrailing) {
                    Image(systemName: "pencil").font(.system(size: size * 0.15, weight: .bold)).foregroundStyle(PG.ink)
                        .frame(width: size * 0.3, height: size * 0.3)
                        .background(Circle().fill(.white)).overlay(Circle().stroke(PG.line, lineWidth: 2))
                }
        }
        .buttonStyle(.plain)
        .accessibilityLabel("Cambiar avatar")
    }
}

/// Cuadrícula para elegir avatar (4 por fila).
struct AvatarGrid: View {
    @Binding var selected: String
    var body: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 4), spacing: 10) {
            ForEach(Content.shared.avatars) { a in
                let sel = a.id == selected
                Button { selected = a.id } label: {
                    VStack(spacing: 4) {
                        AvatarArt(def: a, size: 56)
                            .overlay(Circle().stroke(sel ? PG.leaf : .clear, lineWidth: 3))
                            .overlay(alignment: .topTrailing) {
                                if sel {
                                    Image(systemName: "checkmark").font(.system(size: 10, weight: .heavy)).foregroundStyle(.white)
                                        .frame(width: 20, height: 20).background(Circle().fill(PG.leaf))
                                }
                            }
                        Text(a.name).font(PGFont.caption(12)).foregroundStyle(sel ? PG.leafDark : PG.inkSoft).lineLimit(1)
                    }
                    .padding(4)
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(sel ? .isSelected : [])
            }
        }
    }
}

/// Hoja para cambiar de avatar.
struct AvatarPickerSheet: View {
    var title = "Elige tu avatar"
    let current: String
    let onSave: (String) -> Void
    @State private var sel = ""
    @Environment(\.dismiss) private var dismiss
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title).pgTitle(22)
            if let d = Content.shared.avatar(sel) { Text("\(d.name): \(d.blurb)").pgCaption() }
            AvatarGrid(selected: $sel)
            Spacer()
            GameButton("Guardar", enabled: !sel.isEmpty) { onSave(sel); dismiss() }
        }
        .padding(24)
        .background(PG.background)
        .onAppear { sel = current }
        .presentationDetents([.medium, .large])
    }
}
