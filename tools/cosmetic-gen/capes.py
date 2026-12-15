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
    'K': ['101', '110', '100', '110', '101'], 'H': ['101', '101', '111', '101', '101'],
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
