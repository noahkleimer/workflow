"""Levora Cape-Texturen: 80x128, 6 Frames, Stofffalten-Schattierung und Saum.
"""
import math
from kit import Cv, C, mix

W, H = 80, 128


# ---------------------------------------------------------------- Helfer
def finish(cv, f, trim=C('C9A24B'), edge=C('1A1418'), folds=0.14):
    """Stofffalten (wandernde vertikale Schatten), dunkler Rand, Zierlinie und Saum."""
    ph = f / 6.0
    px = cv.img.load()
    for y in range(H):
        for x in range(W):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            k = 1.0 - folds * (0.5 + 0.5 * math.sin(2 * math.pi * (x / 22.0 + ph * 0.5) + y * 0.025))
            k *= 1.0 - 0.18 * (abs(x - W / 2) / (W / 2)) ** 3          # Seiten dunkler (Rundung)
            k *= 1.0 - 0.10 * (y / H) ** 2                              # unten etwas dunkler
            px[x, y] = (int(r * k), int(g * k), int(b * k), a)
    for y in range(H):
        for x in (0, W - 1):
            cv.px(x, y, edge)
        for x in (2, W - 3):
            cv.px(x, y, mix(trim, cv.get(x, y) or trim, 0.35))
    for x in range(W):
        cv.px(x, 0, edge)
        cv.px(x, 1, mix(trim, edge, 0.3))
        cv.px(x, H - 1, edge)
        cv.px(x, H - 3, trim)
        cv.px(x, H - 2, mix(trim, edge, 0.5))
    return cv.img


def cloud(cv, cx, cy, s, fill, line, inner=None):
    """Akatsuki-artige Wolke: drei Buckel mit Kontur."""
    blobs = [(-s * 0.9, s * 0.15, s * 0.62), (0, -s * 0.2, s * 0.8), (s * 0.95, s * 0.12, s * 0.6),
             (-s * 0.35, s * 0.35, s * 0.6), (s * 0.4, s * 0.38, s * 0.6)]
    for dx, dy, r in blobs:
        cv.disc(cx + dx, cy + dy, r + 1.4, line)
    for dx, dy, r in blobs:
        cv.disc(cx + dx, cy + dy, r, fill)
    if inner:
        cv.line(cx - s * 0.5, cy + s * 0.2, cx + s * 0.4, cy + s * 0.25, inner, 1)


FONT = {  # 3x5 Pixel-Schrift
    'A': ['010', '101', '111', '101', '101'], 'D': ['110', '101', '101', '101', '110'],
    'E': ['111', '100', '110', '100', '111'], 'N': ['101', '111', '111', '111', '101'],
    'T': ['111', '010', '010', '010', '010'], 'W': ['101', '101', '111', '111', '101'],
    'B': ['110', '101', '110', '101', '110'], 'R': ['110', '101', '110', '101', '101'],
    'Y': ['101', '101', '010', '010', '010'], 'O': ['111', '101', '101', '101', '111'],
    'L': ['100', '100', '100', '100', '111'], 'I': ['111', '010', '010', '010', '111'],
    'V': ['101', '101', '101', '101', '010'], 'S': ['111', '100', '111', '001', '111'],
    'U': ['101', '101', '101', '101', '111'], 'C': ['111', '100', '100', '100', '111'],
    'J': ['001', '001', '001', '101', '111'], 'M': ['101', '111', '111', '101', '101'],
    'K': ['101', '101', '110', '101', '101'], 'H': ['101', '101', '111', '101', '101'],
    'G': ['111', '100', '101', '101', '111'], 'P': ['110', '101', '110', '100', '100'],
    'F': ['111', '100', '110', '100', '100'],
    '0': ['111', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
    '3': ['111', '001', '111', '001', '111'], '5': ['111', '100', '111', '001', '111'],
    '8': ['111', '101', '111', '101', '111'], ',': ['000', '000', '000', '010', '100'],
    '-': ['000', '000', '111', '000', '000'], ' ': ['000', '000', '000', '000', '000'],
}


def text(cv, s, x, y, col, scale=1):
    for ch in s:
        g = FONT.get(ch, FONT[' '])
        for j, row in enumerate(g):
            for i, b in enumerate(row):
                if b == '1':
                    for a in range(scale):
                        for bb in range(scale):
                            cv.px(x + i * scale + a, y + j * scale + bb, col)
        x += 4 * scale


def text_w(s, scale=1):
    return len(s) * 4 * scale - scale


def flames(cv, f, base_y, cols, n=11, height=34, seed=0):
    """Aufsteigende Flammenzungen von base_y nach oben (cols: aussen -> innen)."""
    ph = f / 6.0
    for i in range(n):
        x = (i + 0.5) * W / n + math.sin(i * 2.3 + seed) * 3
        h = height * (0.6 + 0.4 * math.sin(2 * math.pi * ph + i * 1.7 + seed))
        for layer, col in enumerate(cols):
            sc = 1 - layer * 0.28
            hw = (W / n) * 0.75 * sc
            top = base_y - h * sc
            sway = math.sin(2 * math.pi * ph + i) * 3 * sc
            pts = [(x - hw, base_y + 2), (x + hw, base_y + 2), (x + hw * 0.5 + sway * 0.5, base_y - h * 0.5 * sc),
                   (x + sway, top), (x - hw * 0.5 + sway * 0.5, base_y - h * 0.5 * sc)]
            cv.d.polygon(pts, fill=col)
    cv.d.rectangle([0, base_y, W, H], fill=cols[0])


def bolt_path(x0, y0, x1, y1, n, seed, jit=5):
    pts = [(x0, y0)]
    for k in range(1, n):
        t = k / n
        j = math.sin(seed * 12.9898 + k * 78.233) * 43758.5453
        j = (j - math.floor(j)) * 2 - 1
        pts.append((x0 + (x1 - x0) * t + j * jit, y0 + (y1 - y0) * t))
    pts.append((x1, y1))
    return pts


def stars(cv, f, n, cols, seed=1):
    for i in range(n):
        x = int((math.sin(i * 12.3 + seed) * 0.5 + 0.5) * (W - 6)) + 3
        y = int((math.sin(i * 7.7 + seed * 3) * 0.5 + 0.5) * (H - 10)) + 4
        tw = (i + f) % 4
        c = cols[i % len(cols)]
        if tw == 0:
            cv.sparkle(x, y, c, C('FFFFFF'), 2)
        else:
            cv.px(x, y, c)




def TAU():
    return 2 * math.pi


# ================================================================ Levora Classic (gratis)
def cape_levora(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('3A1D6E')), (0.6, C('241248')), (1, C('160A30'))])
    # Glanz, der nach unten wandert
    for y in range(H):
        k = math.sin(y / 10 - TAU() * ph)
        if k > 0.92:
            for x in range(4, W - 4):
                cv.px(x, y, mix(cv.get(x, y), C('6A4AB0'), 0.35))
    cx, cy = 40, 52
    cv.d.polygon([(cx, cy - 26), (cx + 22, cy), (cx, cy + 26), (cx - 22, cy)], fill=C('C9A24B'))
    cv.d.polygon([(cx, cy - 22), (cx + 18, cy), (cx, cy + 22), (cx - 18, cy)], fill=C('2A1450'))
    cv.d.rectangle([cx - 7, cy - 12, cx - 2, cy + 10], fill=C('F5D77A'))
    cv.d.rectangle([cx - 7, cy + 5, cx + 9, cy + 10], fill=C('F5D77A'))
    cv.sparkle(cx + 12, cy - 12 + (f % 3), C('FFE9A8'), C('FFFFFF'))
    return finish(cv, f, trim=C('C9A24B'), edge=C('0C0518'))


# ================================================================ One Piece
def cape_pirate(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('17171E')), (1, C('0C0C12'))])
    for y in range(H):
        for x in range(W):
            if math.sin(x * 0.12 + y * 0.05 - TAU() * ph) > 0.88:
                cv.px(x, y, C('262632'))
    cx, cy = 40, 52 + int(round(math.sin(TAU() * ph) * 1.5))
    bone = C('F2F0E6')
    for s in (-1, 1):
        x0, y0, x1, y1 = cx - 24, cy + 10 - s * 18, cx + 24, cy + 10 + s * 18
        cv.line(x0, y0, x1, y1, bone, 5)
        for ex, ey in ((x0, y0), (x1, y1)):
            cv.disc(ex - 2, ey - 2, 3, bone)
            cv.disc(ex + 2, ey + 2, 3, bone)
    cv.disc(cx, cy, 15, bone)
    cv.d.rectangle([cx - 9, cy + 8, cx + 9, cy + 18], fill=bone)
    for ex in (cx - 6, cx + 6):
        cv.disc(ex, cy + 2, 4, C('17171E'))
    cv.d.polygon([(cx - 2, cy + 10), (cx + 2, cy + 10), (cx, cy + 7)], fill=C('17171E'))
    for i in range(4):
        cv.d.line([cx - 6 + i * 4, cy + 14, cx - 6 + i * 4, cy + 18], fill=C('17171E'))
    # Strohhut
    cv.d.ellipse([cx - 25, cy - 12, cx + 25, cy - 3], fill=C('E9C46A'), outline=C('8A6A2A'))
    cv.d.chord([cx - 14, cy - 27, cx + 14, cy - 1], 180, 360, fill=C('E9C46A'), outline=C('8A6A2A'))
    cv.d.rectangle([cx - 14, cy - 11, cx + 14, cy - 8], fill=C('D62828'))
    for i in range(-12, 13, 4):
        cv.px(cx + i, cy - 19, C('C99A3E'))
    # Wellen unten
    for x in range(W):
        y1 = 110 + int(round(3 * math.sin(x / 9 + TAU() * ph)))
        for y in range(y1, H):
            cv.px(x, y, mix(C('1E5AA0'), C('0E2E5E'), (y - y1) / 16))
        cv.px(x, y1, C('EAF6FF'))
        if (x + f * 3) % 13 == 0:
            cv.px(x, y1 + 3, C('BFE4FF'))
    return finish(cv, f, trim=C('C9A24B'))


def cape_phoenix(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('0A1A3A')), (1, C('07102A'))])
    flames(cv, f, 100, [C('0E6BD8'), C('3FB8FF'), C('C8F4FF')], n=9, height=46, seed=2)
    # Phönix-Silhouette (gold)
    cx, cy = 40, 44 + math.sin(TAU() * ph) * 1.5
    g, gl = C('F5C542'), C('FFE9A0')
    for s in (-1, 1):
        for k in range(6):
            a = 0.35 + k * 0.18
            r = 26 - k * 2
            cv.line(cx, cy, cx + s * math.cos(a) * r, cy - math.sin(a) * r + k * 4 - 6, g if k % 2 else gl, 3)
    cv.d.polygon([(cx - 3, cy - 4), (cx + 3, cy - 4), (cx + 4, cy + 14), (cx, cy + 22), (cx - 4, cy + 14)], fill=g)
    cv.disc(cx, cy - 8, 4, gl)
    cv.d.polygon([(cx - 1, cy - 9), (cx + 1, cy - 9), (cx, cy - 15)], fill=C('FF8A2A'))
    for k in range(3):
        x = cx - 6 + k * 6
        cv.line(cx, cy + 20, x, cy + 34 + (k % 2) * 4, C('3FB8FF'), 2)
    return finish(cv, f, trim=C('F5C542'), edge=C('040A18'))


# ================================================================ Naruto
def cape_ninja(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('17171D')), (1, C('0A0A0E'))])
    pos = [(22, 24, 10), (58, 48, 11), (24, 80, 11), (60, 106, 9)]
    for i, (x, y, s) in enumerate(pos):
        dx = math.sin(TAU() * ph + i) * 2
        cloud(cv, x + dx, y, s, C('C8102E'), C('F2F2F2'), C('8C0A1E'))
    cv.d.rectangle([0, H - 10, W, H], fill=C('8C0A1E'))
    return finish(cv, f, trim=C('C8102E'), edge=C('000000'), folds=0.16)


# ================================================================ Dragon Ball
def cape_saiyan(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('132A6E')), (0.55, C('1C3D8C')), (1, C('0E1E50'))])
    flames(cv, f, 104, [C('FF8A00'), C('FFC928'), C('FFF6B0')], n=10, height=60, seed=4)
    # Ki-Funken
    for i in range(14):
        x = (i * 23 + f * 4) % W
        y = 100 - ((i * 37 + f * 9) % 80)
        cv.px(x, y, C('FFF6B0'))
        if i % 3 == 0:
            cv.sparkle(x, y, C('FFE04A'), C('FFFFFF'))
    # Dragonball-Emblem
    cx, cy = 40, 40
    cv.halo(cx, cy, 20, C('FFE04A', 120))
    cv.disc(cx, cy, 13, C('E86A00'))
    cv.disc_soft(cx - 1, cy - 1, 12, C('FFC46A'), C('F08A10'))
    cv.disc(cx - 5, cy - 6, 2, C('FFF3D6'))
    for sx, sy in ((-4, -2), (4, -2), (-4, 6), (4, 6)):
        x, y = cx + sx, cy + sy
        cv.d.polygon([(x, y - 3), (x + 1, y - 1), (x + 3, y - 1), (x + 1, y + 1), (x + 2, y + 3), (x, y + 2),
                      (x - 2, y + 3), (x - 1, y + 1), (x - 3, y - 1), (x - 1, y - 1)], fill=C('D61F1F'))
    return finish(cv, f, trim=C('FFC928'), edge=C('08102E'))


# ================================================================ Jujutsu Kaisen
def cape_domain(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('05030E')), (0.5, C('0E0A26')), (1, C('05030E'))])
    cx, cy = 40, 58
    for arm in range(3):
        for s in range(140):
            t = s / 140
            a = arm * TAU() / 3 + t * 5 + TAU() * ph / 3
            r = 3 + t * 38
            x, y = cx + math.cos(a) * r, cy + math.sin(a) * r * 0.8
            col = mix(C('F2E8FF'), C('6A31D9'), t)
            cv.px(x, y, col)
            if s % 3 == 0:
                cv.px(x + 1, y, mix(col, C('2E6ED8'), 0.5))
    stars(cv, f, 34, [C('FFFFFF'), C('C9A0FF'), C('9FD0FF')], seed=3)
    cv.halo(cx, cy, 15, C('8FD3FF', 130))
    cv.d.ellipse([cx - 11, cy - 5, cx + 11, cy + 5], fill=C('F2F8FF'))
    cv.disc_soft(cx, cy, 4.5, C('BFF0FF'), C('2E8AD8'))
    cv.disc(cx, cy, 1.5, C('0A0A1A'))
    cv.px(cx - 2, cy - 2, C('FFFFFF'))
    return finish(cv, f, trim=C('9B5CF0'), edge=C('000000'))


# ================================================================ Demon Slayer
def cape_haori(f):
    ph = f / 6.0
    cv = Cv(W, H)
    s = 10
    for y in range(H):
        for x in range(W):
            cv.px(x, y, C('1F8A5B') if ((x // s) + (y // s)) % 2 == 0 else C('15151A'))
    # Wasserwellen unten
    for k in range(2):
        base = 96 + k * 12
        for x in range(W):
            y1 = base + math.sin(x / 7 + TAU() * ph + k * 1.7) * 4
            for y in range(int(y1), H):
                cv.px(x, y, mix(C('2E7AD8'), C('123E8C'), min(1, (y - y1) / 14)))
            cv.px(x, int(y1), C('EAF6FF'))
            cv.px(x, int(y1) + 1, C('9FD0FF'))
        for i in range(5):
            x = (i * 17 + f * 3 + k * 8) % W
            y = base + math.sin(x / 7 + TAU() * ph + k * 1.7) * 4 - 3
            cv.disc(x, y, 1.6, C('FFFFFF'))
    return finish(cv, f, trim=C('C0272D'), edge=C('0A0A0E'), folds=0.12)


# ================================================================ Hunter x Hunter
def cape_godspeed(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('06101E')), (1, C('0C2238'))])
    for b in range(5):
        x0 = 8 + b * 16 + math.sin(f + b) * 3
        pts = bolt_path(x0, 2, x0 + math.sin(b * 2.1 + f) * 10, H - 6, 10, f * 5 + b * 3, jit=7)
        if (b + f) % 2 == 0:
            cv.bolt(pts, C('2E9CFF', 230), C('F2FBFF'))
        else:
            cv.bolt(pts, C('124A8C', 180), C('6EC8FF'))
    cv.halo(40, 56, 16, C('6EC8FF', 120))
    for i in range(8):
        a = i * TAU() / 8 + f * 0.3
        cv.line(40, 56, 40 + math.cos(a) * 12, 56 + math.sin(a) * 12, C('BDE6FF'), 1)
    cv.disc(40, 56, 6, C('EAF6FF'))
    cv.disc(40, 56, 3, C('6EC8FF'))
    return finish(cv, f, trim=C('6EC8FF'), edge=C('020814'))


# ================================================================ Himmlisch
def cape_heaven(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('FFFFFF')), (0.6, C('F4F1EA')), (1, C('E9E3D6'))])
    cx, cy = 40, 34
    for i in range(16):
        a = i * TAU() / 16 + TAU() * ph / 16
        for r in range(12, 46):
            x, y = cx + math.cos(a) * r, cy + math.sin(a) * r
            if i % 2 == 0:
                cv.px(x, y, mix(C('FFE7A0'), cv.get(x, y) or C('FFFFFF'), r / 46))
    cv.halo(cx, cy, 14, C('FFE27A', 200))
    cv.disc(cx, cy, 8, C('FFF3C4'))
    for x in range(W):
        cv.px(x, H - 14, C('E0B84A'))
        cv.px(x, H - 12, C('E0B84A'))
    for i in range(0, W, 8):
        cv.d.polygon([(i, H - 11), (i + 4, H - 7), (i + 8, H - 11)], fill=C('E0B84A'))
    return finish(cv, f, trim=C('E0B84A'), edge=C('B8932E'), folds=0.10)


# ================================================================ Levora-Extras
def cape_galaxy(f):
    ph = f / 6.0
    cv = Cv(W, H)
    for y in range(H):
        for x in range(W):
            n = math.sin(x * 0.09 + y * 0.04) + math.sin(x * 0.05 - y * 0.07 + 1.3) + math.sin((x + y) * 0.03 + TAU() * ph * 0.2)
            t = (n + 3) / 6
            c = mix(C('120A2E'), C('5A2A9C'), t)
            if t > 0.62:
                c = mix(c, C('E05AB8'), (t - 0.62) * 2.2)
            if t < 0.3:
                c = mix(c, C('0E2E6E'), (0.3 - t) * 2.5)
            cv.px(x, y, c)
    stars(cv, f, 46, [C('FFFFFF'), C('FFD6F4'), C('BFE4FF')], seed=7)
    cv.halo(52, 38, 10, C('FFD6F4', 150))
    return finish(cv, f, trim=C('C9A0FF'), edge=C('05030E'))


def cape_sakura(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('FFE3EE')), (1, C('F7A8C6'))])
    # Ast oben
    br = C('5A3A2A')
    cv.line(0, 14, 30, 22, br, 3)
    cv.line(30, 22, 62, 12, br, 2)
    cv.line(30, 22, 44, 34, br, 2)
    for x, y in ((12, 16), (26, 20), (40, 16), (56, 12), (44, 32), (34, 26)):
        cv.blossom(x, y, 4, C('FFFFFF'), C('F48FB1'), C('FFC94A'))
    for i in range(22):
        x = (i * 29 + f * 3 + math.sin(i) * 6) % W
        y = (i * 41 + f * 6) % (H - 20) + 18
        cv.petal(x, y, 2.4, i + f * 0.4, C('FFFFFF') if i % 3 == 0 else C('F48FB1'))
    return finish(cv, f, trim=C('C2185B'), edge=C('8A1040'), folds=0.10)


def cape_dragon(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('8E0E12')), (1, C('5A060A'))])
    for i in range(4):
        cloud(cv, 14 + (i % 2) * 52, 18 + i * 30, 6, C('B3141A'), C('D4A43A'))
    g, gd = C('F5C542'), C('B8860B')
    pts = []
    for k in range(60):
        t = k / 59
        y = 18 + t * 96
        x = 40 + math.sin(t * 9 + TAU() * ph) * 20 * (1 - t * 0.3)
        pts.append((x, y))
    for k, (x, y) in enumerate(pts):
        r = 6.5 - k * 0.07
        cv.disc(x, y, r + 1, gd)
    for k, (x, y) in enumerate(pts):
        r = 6.5 - k * 0.07
        cv.disc(x, y, r, g)
        if k % 3 == 0:
            cv.px(x, y, gd)
    hx, hy = pts[0]
    cv.disc(hx, hy - 2, 8, g)
    cv.d.polygon([(hx - 6, hy - 6), (hx - 12, hy - 16), (hx - 3, hy - 9)], fill=gd)
    cv.d.polygon([(hx + 6, hy - 6), (hx + 12, hy - 16), (hx + 3, hy - 9)], fill=gd)
    cv.disc(hx - 3, hy - 3, 1.5, C('D61F1F'))
    cv.disc(hx + 3, hy - 3, 1.5, C('D61F1F'))
    cv.line(hx - 4, hy + 3, hx - 14, hy + 6, gd)
    cv.line(hx + 4, hy + 3, hx + 14, hy + 6, gd)
    return finish(cv, f, trim=C('F5C542'), edge=C('2A0204'))


GENERATORS = {
    'cape_levora': cape_levora,
    'cape_pirate': cape_pirate,
    'cape_ninja': cape_ninja,
    'cape_saiyan': cape_saiyan,
    'cape_domain': cape_domain,
    'cape_haori': cape_haori,
    'cape_godspeed': cape_godspeed,
    'cape_heaven': cape_heaven,
    'cape_phoenix': cape_phoenix,
    'cape_galaxy': cape_galaxy,
    'cape_sakura': cape_sakura,
    'cape_dragon': cape_dragon,
}


# ================================================================ Attack on Titan
def wings_emblem(cv, cx, cy, s, f):
    """Flügel der Freiheit: links weißer, rechts blauer Flügel in einem Wappenschild."""
    cv.d.polygon([(cx - s * 1.2, cy - s * 0.9), (cx + s * 1.2, cy - s * 0.9), (cx + s * 1.15, cy + s * 0.5),
                  (cx, cy + s * 1.25), (cx - s * 1.15, cy + s * 0.5)], fill=C('E9E2CC'), outline=C('5A4A2A'))
    cv.d.polygon([(cx - s * 1.05, cy - s * 0.78), (cx + s * 1.05, cy - s * 0.78), (cx + s * 1.0, cy + s * 0.45),
                  (cx, cy + s * 1.1), (cx - s * 1.0, cy + s * 0.45)], fill=C('D9CFB0'))
    for side, col, dark, edge in ((-1, C('FFFFFF'), C('C9D0DC'), C('7A8494')), (1, C('2F5FB3'), C('1C3E80'), C('0E2250'))):
        for k in range(4):
            y0 = cy - s * 0.45 + k * s * 0.3
            ln = s * (0.95 - k * 0.17)
            x0 = cx + side * s * 0.06
            tip_x = x0 + side * ln
            tip_y = y0 - s * (0.35 - k * 0.06)
            pts = [(x0, y0), (tip_x, tip_y), (tip_x - side * s * 0.1, tip_y + s * 0.2), (x0, y0 + s * 0.3)]
            cv.d.polygon(pts, fill=col if k % 2 == 0 else dark, outline=edge)


def cape_scout(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('2F5A33')), (0.7, C('244A2A')), (1, C('1A3820'))])
    for y in range(H):
        for x in range(W):
            if (x * 3 + y * 5) % 17 == 0:
                cv.px(x, y, C('3A6A3E'))
    wings_emblem(cv, 40, 50 + math.sin(TAU() * ph) * 1.2, 22, f)
    return finish(cv, f, trim=C('8A6A3A'), edge=C('10220F'), folds=0.18)


# ================================================================ Bleach
def cape_shinigami(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('FAFAF6')), (1, C('E6E4DC'))])
    # Rauten-Saum unten (Kapitäns-Haori)
    for i in range(0, W, 10):
        cv.d.polygon([(i, H - 22), (i + 5, H - 12), (i + 10, H - 22), (i + 5, H - 32)], fill=C('15151A'))
    cv.d.rectangle([0, H - 12, W, H], fill=C('15151A'))
    # Kanji-artige Zahl als Pixelzeichen (stilisiert)
    cx, cy = 40, 46
    k = C('15151A')
    cv.d.rectangle([cx - 14, cy - 3, cx + 14, cy + 1], fill=k)
    cv.d.rectangle([cx - 2, cy - 18, cx + 2, cy + 20], fill=k)
    cv.d.polygon([(cx - 3, cy + 2), (cx - 14, cy + 16), (cx - 10, cy + 18), (cx, cy + 6)], fill=k)
    cv.d.polygon([(cx + 3, cy + 2), (cx + 14, cy + 16), (cx + 10, cy + 18), (cx, cy + 6)], fill=k)
    # schwarze Höllenfalter
    for i in range(3):
        x = 16 + i * 24 + math.sin(TAU() * ph + i) * 3
        y = 82 + math.cos(TAU() * ph + i * 2) * 3
        for s in (-1, 1):
            cv.rot_ellipse(x + s * 2.5, y - 1, 3, 2, s * 0.5, C('1A1A22'))
            cv.rot_ellipse(x + s * 2, y + 2, 2, 1.5, -s * 0.4, C('2A2A36'))
    return finish(cv, f, trim=C('15151A'), edge=C('8A8A86'), folds=0.10)


# ================================================================ Chainsaw Man
def cape_devil(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('2A0A0C')), (1, C('120405'))])
    # Blutspritzer
    for i in range(16):
        x = (math.sin(i * 9.1) * 0.5 + 0.5) * W
        y = (math.sin(i * 4.3 + 1) * 0.5 + 0.5) * H
        cv.disc(x, y, 1 + (i % 3), C('8E0E12'))
    # Kettensäge diagonal
    cx, cy = 40, 56
    blade = C('B8BEC8')
    cv.d.polygon([(cx - 26, cy + 22), (cx + 18, cy - 22), (cx + 24, cy - 16), (cx - 20, cy + 28)], fill=blade)
    for k in range(12):
        t = k / 11
        x = cx - 26 + t * 44 + (f % 2) * 1.5
        y = cy + 22 - t * 44
        cv.d.polygon([(x, y), (x + 3, y - 4), (x + 5, y)], fill=C('E8ECF4'))
        cv.d.polygon([(x + 6, y + 6), (x + 10, y + 5), (x + 8, y + 9)], fill=C('E8ECF4'))
    cv.d.rectangle([cx - 34, cy + 22, cx - 18, cy + 36], fill=C('F27A1A'))
    cv.d.rectangle([cx - 32, cy + 24, cx - 20, cy + 26], fill=C('FFB066'))
    cv.disc(cx - 26, cy + 31, 2, C('1A1A1A'))
    # Zähne-Grinsen unten
    for i in range(0, W, 6):
        cv.d.polygon([(i, 104), (i + 3, 112 + (i // 6 + f) % 2 * 2), (i + 6, 104)], fill=C('F2F0E6'))
    cv.d.rectangle([0, 100, W, 104], fill=C('5A0608'))
    return finish(cv, f, trim=C('F27A1A'), edge=C('060102'))


# ================================================================ Memes
def cape_stonks(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('0B1A3A')), (1, C('06102A'))])
    for x in range(0, W, 10):
        for y in range(H):
            cv.px(x, y, C('15284E'))
    for y in range(0, H, 10):
        for x in range(W):
            cv.px(x, y, C('15284E'))
    # Kerzen-Chart
    vals = [96, 90, 94, 80, 84, 70, 64, 68, 50, 42, 46, 30]
    for i, v in enumerate(vals):
        x = 6 + i * 6
        up = i == 0 or v < vals[i - 1]
        col = C('2BD66A') if up else C('E5394A')
        cv.d.rectangle([x, v - 3, x + 3, v + 6], fill=col)
        cv.line(x + 1.5, v - 7, x + 1.5, v + 10, col)
    # Pfeil nach oben, pulsiert
    g = C('2BD66A') if f % 2 == 0 else C('5CFF97')
    pts = [(8, 104)]
    for i, v in enumerate(vals):
        pts.append((8 + i * 6, v - 12))
    for a, b in zip(pts, pts[1:]):
        cv.line(a[0], a[1], b[0], b[1], g, 3)
    tx, ty = pts[-1]
    cv.d.polygon([(tx + 10, ty - 10), (tx - 2, ty - 8), (tx + 6, ty + 2)], fill=g)
    text(cv, 'STONKS', 40 - text_w('STONKS', 2) // 2, 108, C('FFFFFF'), 2)
    return finish(cv, f, trim=C('2BD66A'), edge=C('020814'))


# ================================================================ Levora: Schönes
def cape_aurora(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('020A1E')), (1, C('0A1E3A'))])
    stars(cv, f, 30, [C('FFFFFF'), C('BFE4FF')], seed=11)
    for band, (c1, c2) in enumerate(((C('2BFFB0'), C('0E8A6A')), (C('5AA0FF'), C('2A3AB8')), (C('D46AFF'), C('6A2AB8')))):
        for x in range(W):
            yc = 30 + band * 16 + math.sin(x / 11 + TAU() * ph + band * 1.3) * 8
            for k in range(26):
                y = yc + k
                t = k / 26
                base = cv.get(x, y)
                if base:
                    cv.px(x, y, mix(base, mix(c1, c2, t), (1 - t) * 0.75))
    # Bergsilhouette
    for x in range(W):
        y1 = 100 + abs(math.sin(x / 13)) * -14 + math.sin(x / 5) * 2
        for y in range(int(y1), H):
            cv.px(x, y, C('050A14'))
    return finish(cv, f, trim=C('2BFFB0'), edge=C('01040C'))


def cape_neon(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('12021E')), (0.55, C('3A0640')), (1, C('0A0218'))])
    # Retro-Sonne
    cx, cy = 40, 58
    for y in range(cy - 22, cy + 1):
        t = (y - cy + 22) / 22
        if (y - cy) % 5 in (0, 1) and t > 0.4:
            continue
        hw = math.sqrt(max(0, 22 ** 2 - (y - cy) ** 2))
        for x in range(int(cx - hw), int(cx + hw) + 1):
            cv.px(x, y, mix(C('FFE04A'), C('FF2A8A'), t))
    # Gitterboden mit Perspektive
    hor = 60
    for y in range(hor, H):
        cv.d.line([0, y, W, y], fill=C('140320'))
    for i in range(-10, 11):
        cv.line(cx + i * 3, hor, cx + i * 18, H, C('FF2AE0'), 1)
    for k in range(8):
        t = ((k + ph) / 8) ** 2
        y = hor + t * (H - hor)
        cv.d.line([0, y, W, y], fill=C('22D3FF'))
    return finish(cv, f, trim=C('22D3FF'), edge=C('050008'))


def cape_ocean(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('BDEBFF')), (0.35, C('3FA9E0')), (1, C('0A2E6E'))])
    for k in range(5):
        base = 34 + k * 20
        for x in range(W):
            y1 = base + math.sin(x / 8 + TAU() * ph + k) * 4 + math.sin(x / 3 + k) * 1
            for y in range(int(y1), min(H, int(y1) + 10)):
                cv.px(x, y, mix(C('2E8ADB'), C('103E8C'), (y - y1) / 10 * 0.6 + k * 0.08))
            cv.px(x, int(y1), C('FFFFFF'))
            if (x + k * 5) % 9 < 3:
                cv.px(x, int(y1) + 1, C('D6F2FF'))
    # Sonne / Möwen
    cv.halo(60, 14, 8, C('FFF6B0', 200))
    cv.disc(60, 14, 5, C('FFF6CF'))
    for i in range(2):
        x, y = 16 + i * 14, 14 + i * 4 + (f % 2)
        cv.line(x - 3, y, x, y + 2, C('2A3A4A'))
        cv.line(x, y + 2, x + 3, y, C('2A3A4A'))
    return finish(cv, f, trim=C('F2F4F8'), edge=C('062048'))


# ================================================================ KLM (gratis)
def cape_klm(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('16161A')), (1, C('0A0A0C'))])
    red, dark = C('E8182E'), C('5A0610')
    # rote Pixel-Diagonalen im Hintergrund
    for y in range(H):
        for x in range(W):
            if (x + y * 2 + f * 3) % 23 == 0:
                cv.px(x, y, dark)
    # Glitch-Balken, die pro Frame springen
    for i in range(5):
        y = (i * 29 + f * 17) % (H - 8) + 4
        x0 = (i * 37 + f * 11) % 40
        cv.d.rectangle([x0, y, x0 + 18 + (i * 7) % 22, y + 1], fill=red if i % 2 == 0 else C('FFFFFF'))
    # großes KLM mit Schatten und Glitch-Versatz
    s = 4
    tw = text_w('KLM', s)
    x, y = 40 - tw // 2, 40
    text(cv, 'KLM', x + 2, y + 2, dark, s)
    text(cv, 'KLM', x + (1 if f % 3 == 0 else 0), y, red, s)
    if f % 3 == 1:
        text(cv, 'KLM', x - 1, y, C('FFFFFF', 140), s)
    cv.halo(40, 50, 26, C('E8182E', 60))
    # Pixel-Brille unter dem Schriftzug
    bx, by = 24, 76
    k = C('050506')
    cv.d.rectangle([bx, by, bx + 32, by + 2], fill=k)
    cv.d.rectangle([bx + 2, by + 3, bx + 14, by + 5], fill=k)
    cv.d.rectangle([bx + 4, by + 6, bx + 12, by + 8], fill=k)
    cv.d.rectangle([bx + 18, by + 3, bx + 30, by + 5], fill=k)
    cv.d.rectangle([bx + 20, by + 6, bx + 28, by + 8], fill=k)
    for px_, py_ in ((bx + 4, by + 3), (bx + 6, by + 5), (bx + 20, by + 3), (bx + 22, by + 5)):
        cv.d.rectangle([px_, py_, px_ + 1, py_ + 1], fill=red)
    # Bandana-Muster unten
    cv.d.rectangle([0, 104, W, 116], fill=C('D3162B'))
    for i in range(0, W, 8):
        cv.d.rectangle([i + 2, 108, i + 4, 110], fill=k)
        cv.px(i + 6, 106, C('F2F2F2'))
    return finish(cv, f, trim=C('E8182E'), edge=C('000000'))


GENERATORS.update({
    'cape_klm': cape_klm,
    'cape_scout': cape_scout,
    'cape_shinigami': cape_shinigami,
    'cape_devil': cape_devil,
    'cape_stonks': cape_stonks,
    'cape_aurora': cape_aurora,
    'cape_neon': cape_neon,
    'cape_ocean': cape_ocean,
})


# ================================================================ Update: Winter, Gamer, Weltraum, Anime
def tree(cv, x, base, h, col, snow):
    for k in range(int(h)):
        hw = (k / h) * h * 0.38
        y = base - h + k
        cv.d.line([x - hw, y, x + hw, y], fill=col)
        if k % 6 == 0 and k > 0:
            cv.d.line([x - hw, y, x + hw * 0.4, y], fill=snow)
    cv.d.rectangle([x - 1, base, x + 1, base + 3], fill=C('4A2E1A'))


def cape_winter(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('0E1E44')), (0.6, C('2A4A8A')), (1, C('8AB4E8'))])
    cv.halo(58, 22, 9, C('FFF6D0', 160))
    cv.disc(58, 22, 6, C('FFF8E0'))
    cv.disc(61, 20, 5, C('22407A'))
    for x in range(W):
        y1 = 92 + math.sin(x / 9) * 4
        for y in range(int(y1), H):
            cv.px(x, y, mix(C('FFFFFF'), C('C8DCF4'), (y - y1) / 40))
    tree(cv, 14, 98, 30, C('1E5A3A'), C('E8F4FF'))
    tree(cv, 34, 94, 22, C('2A6A44'), C('E8F4FF'))
    tree(cv, 66, 100, 34, C('1A4E34'), C('E8F4FF'))
    for i in range(60):
        x = (i * 37 + math.sin(i) * 5 + f * (1 + i % 3)) % W
        y = (i * 23 + f * (3 + i % 4) * 2) % H
        cv.px(x, y, C('FFFFFF'))
        if i % 4 == 0:
            cv.px(x + 1, y, C('DDEEFF'))
    return finish(cv, f, trim=C('E8F4FF'), edge=C('06102A'))


def cape_matrix(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('020A04')), (1, C('010402'))])
    for col in range(0, W, 4):
        speed = 6 + (col * 7) % 9
        head = ((col * 13) + f * speed * 2) % (H + 40) - 20
        length = 18 + (col * 5) % 22
        for k in range(length):
            y = int(head - k * 2)
            if 0 <= y < H:
                t = k / length
                c = C('D8FFD8') if k == 0 else mix(C('39FF6A'), C('053A12'), t)
                pat = (col * 3 + y // 2) % 5
                if pat != 2:
                    cv.d.rectangle([col, y, col + 2, y + 1], fill=c)
    return finish(cv, f, trim=C('39FF6A'), edge=C('000000'), folds=0.10)


def cape_rgb(f):
    ph = f / 6.0
    cv = Cv(W, H)
    import colorsys
    for y in range(H):
        for x in range(W):
            h = (x / W * 0.5 + y / H * 0.5 + ph) % 1.0
            r, g, b = colorsys.hsv_to_rgb(h, 0.85, 0.95)
            cv.px(x, y, (int(r * 255), int(g * 255), int(b * 255), 255))
    # dunkles Gaming-Panel mit Logo
    cv.d.rectangle([12, 34, 67, 90], fill=C('101016'))
    cv.d.rectangle([14, 36, 65, 88], fill=C('16161E'))
    s = 3
    tw = text_w('GG', s)
    text(cv, 'GG', 40 - tw // 2, 50, C('FFFFFF'), s)
    for i in range(6):
        cv.d.rectangle([18 + i * 8, 80, 22 + i * 8, 82], fill=C('39FF88') if (i + f) % 3 else C('FF2BD6'))
    return finish(cv, f, trim=C('FFFFFF'), edge=C('050508'), folds=0.08)


def cape_lava(f):
    ph = f / 6.0
    cv = Cv(W, H)
    for y in range(H):
        for x in range(W):
            n = math.sin(x * 0.15 + y * 0.05 + TAU() * ph) + math.sin(x * 0.07 - y * 0.12 + 1.1) + math.sin((x - y) * 0.09 - TAU() * ph * 0.5)
            t = (n + 3) / 6
            if t > 0.58:
                c = mix(C('FF5A0A'), C('FFE04A'), (t - 0.58) * 3)
            elif t > 0.45:
                c = mix(C('8A1A06'), C('FF5A0A'), (t - 0.45) * 7)
            else:
                c = mix(C('1A0A08'), C('3A1410'), t * 2)
            cv.px(x, y, c)
    flames(cv, f, 122, [C('C8300A'), C('FF7A1A'), C('FFD84A')], n=9, height=22, seed=3)
    return finish(cv, f, trim=C('FF9A1F'), edge=C('140402'))


def cape_space(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('03030E')), (1, C('0A0A28'))])
    stars(cv, f, 50, [C('FFFFFF'), C('BFE4FF'), C('FFE6A0')], seed=21)
    # Planet mit Ring
    cv.disc(30, 40, 15, C('E8804A'))
    for y in range(26, 56):
        for x in range(16, 46):
            if (x - 30) ** 2 + (y - 40) ** 2 <= 225 and (y // 4) % 2 == 0:
                cv.px(x, y, C('C8603A'))
    cv.disc(24, 34, 4, C('F4A070'))
    cv.rot_ellipse(30, 42, 25, 5, -0.25, C('FFD08A'), C('B8863A'))
    cv.disc(30, 40, 14, C('E8804A')) if False else None
    # Rakete mit Abgasstrahl
    rx, ry = 56, 92 - (f % 6) * 2
    cv.d.polygon([(rx, ry - 14), (rx - 5, ry - 4), (rx + 5, ry - 4)], fill=C('E53935'))
    cv.d.rectangle([rx - 5, ry - 4, rx + 5, ry + 10], fill=C('F2F4F8'))
    cv.disc(rx, ry + 1, 2.5, C('5AC8FF'))
    cv.d.polygon([(rx - 5, ry + 4), (rx - 10, ry + 12), (rx - 5, ry + 10)], fill=C('E53935'))
    cv.d.polygon([(rx + 5, ry + 4), (rx + 10, ry + 12), (rx + 5, ry + 10)], fill=C('E53935'))
    for k in range(8):
        cv.disc(rx + math.sin(k + f) * 1.2, ry + 13 + k * 2.2, 3.5 - k * 0.35, mix(C('FFE04A'), C('FF5A1A'), k / 8))
    return finish(cv, f, trim=C('BFE4FF'), edge=C('010108'))


def cape_moon(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('1A1040')), (0.7, C('3A2470')), (1, C('6A3A8A'))])
    stars(cv, f, 34, [C('FFFFFF'), C('FFE6A0')], seed=5)
    cv.halo(40, 44, 22, C('FFF0C0', 120))
    cv.disc(40, 44, 17, C('FFF4D6'))
    for (x, y, r) in ((34, 38, 3), (46, 50, 4), (44, 36, 2), (32, 52, 2)):
        cv.disc(x, y, r, C('E8DCB8'))
    # Wolken
    for i, y in enumerate((70, 84)):
        x0 = ((i * 30 + f * 2) % 100) - 20
        for k in range(5):
            cv.disc(x0 + k * 7, y + (k % 2) * 2, 6, C('5A4A8A'))
            cv.disc(x0 + k * 7, y - 1 + (k % 2) * 2, 5, C('7A6AAA'))
    # Silhouette: Dächer
    for x in range(W):
        top = 104 + (6 if (x // 12) % 2 else 0) - (4 if x % 12 in (5, 6) else 0)
        for y in range(top, H):
            cv.px(x, y, C('0C0820'))
    for x in (8, 30, 52, 70):
        cv.d.rectangle([x, 110, x + 2, 112], fill=C('FFD84A'))
    return finish(cv, f, trim=C('FFE6A0'), edge=C('06041A'))


def cape_checker(f):
    cv = Cv(W, H)
    for y in range(H):
        for x in range(W):
            wave = math.sin(y / 14 + f / 6 * TAU()) * 3
            cx = int((x + wave) // 10)
            cy = y // 10
            cv.px(x, y, C('F4F4F4') if (cx + cy) % 2 == 0 else C('141418'))
    cv.d.rectangle([0, 56, W, 70], fill=C('E53935'))
    s = 2
    tw = text_w('GO', s)
    text(cv, 'GO', 40 - tw // 2, 58, C('FFFFFF'), s)
    return finish(cv, f, trim=C('E53935'), edge=C('000000'), folds=0.12)


def cape_thunder(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('10141E')), (1, C('2A3448'))])
    for i in range(4):
        x0 = 6 + i * 22
        for k in range(5):
            cv.disc(x0 + k * 5, 12 + (k % 2) * 3, 7, C('3A4458'))
            cv.disc(x0 + k * 5, 10 + (k % 2) * 3, 6, C('4E5A72'))
    flash = f % 3 == 0
    if flash:
        cv.d.rectangle([0, 20, W, H], fill=C('2A3A5A'))
    for j in range(3):
        pts = bolt_path(14 + j * 26, 18, 10 + j * 26 + (f % 2) * 4, 118, 9, j + f * 0.37, jit=7)
        cv.bolt(pts, C('6EC8FF'), C('FFFFFF'))
    for i in range(40):
        x = (i * 19 + f * 3) % W
        y = (i * 31 + f * 9) % H
        cv.line(x, y, x - 1, y + 4, C('8A9AB8'))
    return finish(cv, f, trim=C('6EC8FF'), edge=C('050810'))


def cape_camo(f):
    cv = Cv(W, H)
    cols = [C('4A5A30'), C('6A7A42'), C('2E3A1E'), C('8A8A5A')]
    for y in range(H):
        for x in range(W):
            n = math.sin(x * 0.21 + y * 0.07) + math.sin(x * 0.09 - y * 0.17 + 2.1) + math.sin((x + y) * 0.13 + 0.7)
            i = int((n + 3) / 6 * 3.999)
            cv.px(x, y, cols[max(0, min(3, i))])
    cv.d.rectangle([22, 48, 57, 62], fill=C('1E2614'))
    s = 2
    tw = text_w('ARMY', s)
    text(cv, 'ARMY', 40 - tw // 2, 51, C('D8D0A0'), s)
    return finish(cv, f, trim=C('C8B870'), edge=C('141A0A'), folds=0.12)


def cape_ink(f):
    """Tusche-Drache auf Reispapier (Anime/Japan)."""
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('F4ECD8')), (1, C('E6D8B8'))])
    cv.halo(58, 22, 13, C('E53935', 200))
    cv.disc(58, 22, 10, C('D32F2F'))
    ink = C('1A1614')
    pts = []
    for k in range(70):
        t = k / 69
        pts.append((40 + math.sin(t * 8 + TAU() * ph * 0.5) * 22 * (1 - t * 0.4), 30 + t * 86))
    for k, (x, y) in enumerate(pts):
        r = 4.5 - k * 0.05
        cv.disc(x, y, r, ink)
        if k % 4 == 0:
            cv.disc(x + 2, y - 1, 1, C('4A4440'))
    hx, hy = pts[0]
    cv.disc(hx, hy - 3, 6, ink)
    cv.line(hx - 4, hy - 6, hx - 12, hy - 14, ink, 2)
    cv.line(hx + 4, hy - 6, hx + 10, hy - 15, ink, 2)
    cv.px(hx - 2, hy - 4, C('E53935'))
    cv.px(hx + 2, hy - 4, C('E53935'))
    cv.line(hx - 5, hy, hx - 16, hy + 4, ink)
    cv.line(hx + 5, hy, hx + 16, hy + 4, ink)
    # Stempel
    cv.d.rectangle([8, 100, 18, 112], fill=C('C62828'))
    cv.d.rectangle([10, 102, 16, 110], fill=C('F4ECD8'))
    cv.d.rectangle([11, 103, 15, 109], fill=C('C62828'))
    return finish(cv, f, trim=C('1A1614'), edge=C('3A2A1A'), folds=0.10)


GENERATORS.update({
    'cape_winter': cape_winter,
    'cape_matrix': cape_matrix,
    'cape_rgb': cape_rgb,
    'cape_lava': cape_lava,
    'cape_space': cape_space,
    'cape_moon': cape_moon,
    'cape_checker': cape_checker,
    'cape_thunder': cape_thunder,
    'cape_camo': cape_camo,
    'cape_ink': cape_ink,
})
