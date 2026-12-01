"""Genera los avatares de perfil (viewBox 100x100) solo con comandos M/L/C/Q/Z para que ambos parsers los lean.
Salida: avatars.json (para content.json) y preview.html.

Uso: python3 make_avatars.py <carpeta_salida>
Después pega avatars.json en la clave "avatars" de shared/content.json y copia ese archivo a
PlanetGoAndroid/app/src/main/assets/ y PlanetGoiOS/PlanetGo/Resources/."""
import json, math, sys

K = 0.5523
INK = "#173A2A"


def f(n):
    s = ("%.2f" % n).rstrip("0").rstrip(".")
    return "0" if s == "-0" else s


def pt(p):
    return f"{f(p[0])} {f(p[1])}"


def ellipse(cx, cy, rx, ry, rot=0.0):
    a = math.radians(rot)
    def tr(x, y):
        dx, dy = x - cx, y - cy
        return (cx + dx * math.cos(a) - dy * math.sin(a), cy + dx * math.sin(a) + dy * math.cos(a))
    P = [(cx - rx, cy), (cx - rx, cy - K * ry), (cx - K * rx, cy - ry), (cx, cy - ry),
         (cx + K * rx, cy - ry), (cx + rx, cy - K * ry), (cx + rx, cy),
         (cx + rx, cy + K * ry), (cx + K * rx, cy + ry), (cx, cy + ry),
         (cx - K * rx, cy + ry), (cx - rx, cy + K * ry), (cx - rx, cy)]
    P = [tr(*p) for p in P]
    d = "M" + pt(P[0])
    for i in range(1, 13, 3):
        d += "C" + pt(P[i]) + " " + pt(P[i + 1]) + " " + pt(P[i + 2])
    return d + "Z"


def circle(cx, cy, r):
    return ellipse(cx, cy, r, r)


def poly(points, closed=True):
    d = "M" + pt(points[0]) + "".join("L" + pt(p) for p in points[1:])
    return d + ("Z" if closed else "")


def smooth(points):
    """Curva cerrada suave (Catmull-Rom → Bézier)."""
    n = len(points)
    d = "M" + pt(points[0])
    for i in range(n):
        p0, p1, p2, p3 = points[i - 1], points[i], points[(i + 1) % n], points[(i + 2) % n]
        c1 = (p1[0] + (p2[0] - p0[0]) / 6, p1[1] + (p2[1] - p0[1]) / 6)
        c2 = (p2[0] - (p3[0] - p1[0]) / 6, p2[1] - (p3[1] - p1[1]) / 6)
        d += "C" + pt(c1) + " " + pt(c2) + " " + pt(p2)
    return d + "Z"


def L(d, fill=None, stroke=None, w=None, a=None):
    o = {"d": d}
    if fill: o["fill"] = fill
    if stroke: o["stroke"] = stroke; o["w"] = w or 3
    if a is not None: o["a"] = a
    return o


def face(cx, cy, gap, r, mw, mouth_dy=None, cheeks="#FF8FA3", cheek_a=0.55, eyes="round"):
    """Cara al estilo de Brote: ojos con contorno, pupila con brillo, sonrisa con lengua y cachetes."""
    out = []
    my = cy + (mouth_dy if mouth_dy is not None else r * 1.45)
    for sx in (-1, 1):
        ex = cx + sx * gap
        out.append(L(ellipse(ex, cy, r + 1.2, r * 1.15 + 1.2), INK))
        out.append(L(ellipse(ex, cy, r, r * 1.15), "#FFFFFF"))
        out.append(L(circle(ex + 0.15 * r, cy + 0.18 * r, r * 0.64), INK))
        out.append(L(circle(ex - 0.12 * r, cy - 0.12 * r, r * 0.25), "#FFFFFF"))
    if cheeks:
        for sx in (-1, 1):
            out.append(L(ellipse(cx + sx * (gap + r * 0.55), cy + r * 1.55, r * 0.8, r * 0.48), cheeks, a=cheek_a))
    w = mw
    mouth = (f"M{pt((cx - w, my))}C{pt((cx - w * 0.6, my + w * 1.25))} {pt((cx + w * 0.6, my + w * 1.25))} {pt((cx + w, my))}"
             f"C{pt((cx + w * 0.5, my + w * 0.28))} {pt((cx - w * 0.5, my + w * 0.28))} {pt((cx - w, my))}Z")
    out.append(L(mouth, INK))
    out.append(L(ellipse(cx, my + w * 0.66, w * 0.4, w * 0.2), "#FF7A8A"))
    return out


A = []

# 1 · Girasol (energía)
g = []
for i in range(12):
    ang = i * 30 + 15
    a = math.radians(ang)
    g.append(L(ellipse(50 + 27 * math.cos(a), 44 + 27 * math.sin(a), 8.5, 14, ang + 90), "#F5A623"))
g.append(L("M50 64C49 76 50 90 51 104", stroke="#2FA35A", w=7))
g.append(L(smooth([(52, 84), (64, 74), (80, 72), (74, 86), (58, 90)]), "#3DBE6B"))
g.append(L(smooth([(48, 92), (36, 82), (22, 82), (28, 94), (42, 98)]), "#3DBE6B"))
for i in range(12):
    ang = i * 30
    a = math.radians(ang)
    g.append(L(ellipse(50 + 26 * math.cos(a), 44 + 26 * math.sin(a), 8, 13.5, ang + 90), "#FFC23D"))
g.append(L(circle(50, 44, 21.5), "#8A4F25"))
g.append(L(circle(50, 44, 18.5), "#A8653A"))
g += face(50, 42, 7.5, 4.3, 5.5, cheeks="#FF9A7A")
A.append(dict(id="girasol", name="Girasol", topic="energia", kid=False, bg="#CDEBFF",
              blurb="Aprovecha la luz del sol y cuida cada watt.", layers=g))

# 2 · Chispa la luciérnaga (energía)
g = []
g.append(L(circle(50, 78, 30), "#FFE27A", a=0.22))
g.append(L(circle(50, 78, 21), "#FFE27A", a=0.35))
g.append(L(ellipse(29, 34, 11, 18, -35), "#DDF3FF", a=0.9))
g.append(L(ellipse(71, 34, 11, 18, 35), "#DDF3FF", a=0.9))
g.append(L(ellipse(50, 77, 15, 13), "#FFE066"))
g.append(L(ellipse(46, 73, 5, 3.5, -20), "#FFFFFF", a=0.7))
g.append(L("M43 26Q38 13 30 10", stroke="#3B2F7A", w=2.6))
g.append(L("M57 26Q62 13 70 10", stroke="#3B2F7A", w=2.6))
g.append(L(circle(30, 10, 4), "#FFE066"))
g.append(L(circle(70, 10, 4), "#FFE066"))
g.append(L(circle(50, 45, 22), "#7C6CF0"))
g.append(L(ellipse(41, 33, 7, 4, -25), "#FFFFFF", a=0.3))
g += face(50, 45, 8, 5, 6)
A.append(dict(id="chispa", name="Chispa", topic="energia", kid=True, bg="#2E3A6B",
              blurb="Una luciérnaga que brilla sin gastar energía.", layers=g))

# 3 · Gota (agua)
g = []
drop = "M50 8C58 24 80 38 80 60C80 77 66 91 50 91C34 91 20 77 20 60C20 38 42 24 50 8Z"
g.append(L(drop, "#3DA8F5"))
g.append(L("M50 91C66 91 80 77 80 60C80 56 79 53 78 50C76 72 62 84 44 86C46 88 48 91 50 91Z", "#2186D2", a=0.45))
g.append(L(ellipse(34, 50, 4.5, 10, 25), "#FFFFFF", a=0.6))
g.append(L(circle(37, 36, 2.5), "#FFFFFF", a=0.6))
g += face(50, 60, 9, 5.2, 7)
A.append(dict(id="gota", name="Gota", topic="agua", kid=False, bg="#CFE8FB",
              blurb="Sabe que cada gota cuenta.", layers=g))

# 4 · Ajolote (agua)
g = []
g.append(L(ellipse(50, 90, 21, 13), "#FF97BE"))
for sx in (-1, 1):
    for (dx, dy, rot) in ((31, -14, 35), (35, -2, 0), (31, 10, -35)):
        g.append(L(ellipse(50 + sx * dx, 54 + dy, 11, 4.6, sx * rot), "#F0609E"))
        g.append(L(ellipse(50 + sx * (dx + 3), 54 + dy, 5, 2, sx * rot), "#FF8CBB"))
g.append(L(ellipse(50, 56, 31, 24), "#FFA7C8"))
g.append(L(ellipse(40, 42, 9, 4, -15), "#FFFFFF", a=0.35))
g += face(50, 52, 14, 4.4, 8, mouth_dy=8, cheeks="#FF6FA5", cheek_a=0.5)
A.append(dict(id="ajolote", name="Ajolote", topic="agua", kid=True, bg="#BFE6F7",
              blurb="Cuida el agua de los lagos y de tu casa.", layers=g))

# 5 · Colibrí (aire)
g = []
g.append(L(poly([(34, 74), (18, 96), (32, 91), (38, 99), (44, 80)]), "#1C8F6D"))
g.append(L(ellipse(30, 44, 8, 22, -38), "#B9AEFC"))
g.append(L(ellipse(44, 62, 16, 24, 35), "#22B58A"))
g.append(L(ellipse(48, 64, 8, 15, 35), "#8EE3C1"))
g.append(L(poly([(70, 37), (97, 33), (70, 43)]), "#3B3B3B"))
g.append(L(circle(57, 41, 17), "#22B58A"))
g.append(L(ellipse(57, 54, 9, 5), "#FF5E7E"))
g.append(L(ellipse(38, 40, 7, 19, -28), "#9B8AFB"))
g += face(56, 39, 6.5, 3.8, 4, mouth_dy=6.5)
A.append(dict(id="colibri", name="Colibrí", topic="aire", kid=False, bg="#D9F4E6",
              blurb="Vuela ligero y respira aire limpio.", layers=g))

# 6 · Nube (aire)
g = []
g.append(L("M12 24Q22 19 30 24", stroke="#FFFFFF", w=3, a=0.7))
g.append(L("M70 18Q80 13 90 18", stroke="#FFFFFF", w=3, a=0.7))
for (cx, cy, r) in ((32, 62, 16), (50, 50, 20), (68, 60, 16)):
    g.append(L(circle(cx, cy + 3, r), "#DCD5FF"))
g.append(L(ellipse(50, 72, 32, 12), "#DCD5FF"))
for (cx, cy, r) in ((32, 60, 16), (50, 48, 20), (68, 58, 16)):
    g.append(L(circle(cx, cy, r), "#FFFFFF"))
g.append(L(ellipse(50, 69, 32, 12), "#FFFFFF"))
g += face(50, 59, 9, 4.6, 6, cheeks="#FFA3C4")
A.append(dict(id="nube", name="Nube", topic="aire", kid=True, bg="#9B8AFB",
              blurb="Mantiene el cielo limpio y azul.", layers=g))

# 7 · Nopal (suelo)
g = []
g.append(L(ellipse(77, 30, 9, 13, 30), "#3FA45C"))
g.append(L(ellipse(23, 36, 8, 12, -30), "#3FA45C"))
g.append(L(ellipse(50, 47, 23, 30), "#4CB86B"))
g.append(L(ellipse(41, 32, 6, 10, 15), "#FFFFFF", a=0.18))
for (x, y) in ((36, 26), (62, 24), (31, 52), (69, 50), (44, 70), (58, 72), (77, 27), (22, 38)):
    g.append(L(f"M{f(x)} {f(y)}L{f(x + 2.5)} {f(y - 2.5)}", stroke=INK, w=1.6, a=0.45))
for i in range(5):
    a = math.radians(i * 72 - 90)
    g.append(L(circle(50 + 4.6 * math.cos(a), 15 + 4.6 * math.sin(a), 4.2), "#FF7BA9"))
g.append(L(circle(50, 15, 2.8), "#FFD54A"))
g.append(L(poly([(32, 78), (68, 78), (64, 99), (36, 99)]), "#D9733F"))
g.append(L(poly([(28, 72), (72, 72), (72, 81), (28, 81)]), "#C4612F"))
g += face(50, 48, 8, 4.6, 6)
A.append(dict(id="nopal", name="Nopal", topic="suelo", kid=False, bg="#FBE3CF",
              blurb="Resiste, ahorra agua y cuida la tierra.", layers=g))

# 8 · Hongo (suelo)
g = []
g.append(L("M18 99Q20 88 16 82", stroke="#3DBE6B", w=3))
g.append(L("M84 99Q82 88 87 82", stroke="#3DBE6B", w=3))
g.append(L(smooth([(36, 50), (64, 50), (68, 78), (62, 95), (38, 95), (32, 78)]), "#FBEBD3"))
g.append(L("M10 50C10 24 30 10 50 10C70 10 90 24 90 50C90 59 10 59 10 50Z", "#F0603E"))
g.append(L("M10 50C10 59 90 59 90 50C90 53 80 55 50 55C20 55 10 53 10 50Z", "#C9462A", a=0.6))
for (cx, cy, r) in ((30, 32, 6), (55, 21, 5), (73, 37, 6.5), (47, 41, 4)):
    g.append(L(circle(cx, cy, r), "#FFFFFF"))
g += face(50, 71, 7, 4.2, 5.5)
A.append(dict(id="hongo", name="Hongo", topic="suelo", kid=True, bg="#DDF0D2",
              blurb="Convierte lo orgánico en tierra nueva.", layers=g))

out = sys.argv[1]
json.dump(A, open(out + "/avatars.json", "w"), ensure_ascii=False)

def svg(av, size=160):
    body = []
    for l in av["layers"]:
        op = f' opacity="{l["a"]}"' if "a" in l else ""
        if "stroke" in l:
            body.append(f'<path d="{l["d"]}" fill="none" stroke="{l["stroke"]}" stroke-width="{l["w"]}" stroke-linecap="round"{op}/>')
        else:
            body.append(f'<path d="{l["d"]}" fill="{l["fill"]}"{op}/>')
    cid = "c" + av["id"]
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 100 100"><defs><clipPath id="{cid}"><circle cx="50" cy="50" r="50"/></clipPath></defs>'
            f'<g clip-path="url(#{cid})"><circle cx="50" cy="50" r="50" fill="{av["bg"]}"/>{"".join(body)}</g></svg>')

html = "<html><body style='background:#F6F8F5;font-family:sans-serif;display:flex;flex-wrap:wrap;gap:24px;padding:24px'>"
for av in A:
    html += f"<div style='text-align:center'>{svg(av)}<div>{av['name']} · {av['topic']}</div><div style='display:flex;gap:8px;justify-content:center;margin-top:6px'>{svg(av, 40)}{svg(av, 64)}</div></div>"
open(out + "/preview.html", "w").write(html + "</body></html>")
print(len(A), "avatars,", sum(len(a["layers"]) for a in A), "layers,", len(json.dumps(A)) // 1024, "KB")
