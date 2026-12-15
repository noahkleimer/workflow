"""Cape artwork v3: doppelte Aufloesung (80x128), 6 Frames, Stofffalten-Schattierung und Saum.
Eigene Fanart-Hommagen an One Piece, Naruto, Dragon Ball, Jujutsu Kaisen, Hunter x Hunter, Daemonenjaeger.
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


# ================================================================ One Piece
def cape_op_flag(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('15151C')), (1, C('0B0B10'))])
    # Wellenglanz
    for y in range(H):
        for x in range(W):
            k = math.sin(x * 0.12 + y * 0.05 - 2 * math.pi * ph)
            if k > 0.85:
                cv.px(x, y, C('2A2A36'))
    cx, cy = 40, 50 + int(round(math.sin(2 * math.pi * ph) * 1.5))
    # gekreuzte Knochen
    for s in (-1, 1):
        cv.line(cx - 22, cy + 18 * s * -1 + 10, cx + 22, cy - 18 * s * -1 + 10, C('F2F2E8'), 5)
        for ex, ey in ((cx - 22, cy + 18 * -s + 10), (cx + 22, cy - 18 * -s + 10)):
            cv.disc(ex - 2, ey - 2, 3, C('F2F2E8'))
            cv.disc(ex + 2, ey + 2, 3, C('F2F2E8'))
    # Schaedel
    cv.disc(cx, cy, 15, C('F2F2E8'))
    cv.d.rectangle([cx - 9, cy + 8, cx + 9, cy + 18], fill=C('F2F2E8'))
    for ex in (cx - 6, cx + 6):
        cv.disc(ex, cy + 2, 4, C('15151C'))
    cv.d.polygon([(cx - 2, cy + 10), (cx + 2, cy + 10), (cx, cy + 7)], fill=C('15151C'))
    for i in range(4):
        cv.d.line([cx - 6 + i * 4, cy + 14, cx - 6 + i * 4, cy + 18], fill=C('15151C'))
    # Strohhut
    cv.d.ellipse([cx - 24, cy - 12, cx + 24, cy - 4], fill=C('E8C878'), outline=C('8A6A2A'))
    cv.d.chord([cx - 14, cy - 26, cx + 14, cy - 2], 180, 360, fill=C('E8C878'), outline=C('8A6A2A'))
    cv.d.rectangle([cx - 14, cy - 11, cx + 14, cy - 8], fill=C('D32F2F'))
    for i in range(-12, 13, 4):
        cv.px(cx + i, cy - 18, C('C9A24B'))
    # Seil oben, Wellen unten
    for x in range(0, W, 2):
        cv.px(x, 4 + (x // 2 + f) % 2, C('B98A3A'))
    for x in range(W):
        y1 = 112 + int(round(3 * math.sin(x / 9 + 2 * math.pi * ph)))
        for y in range(y1, H):
            cv.px(x, y, mix(C('1E4E8C'), C('0E2E5E'), (y - y1) / 16))
        cv.px(x, y1, C('EAF6FF'))
    return finish(cv, f, trim=C('C9A24B'))


def cape_op_wanted(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('E8D6A8')), (1, C('D2B880'))])
    # Papier-Flecken
    for i in range(40):
        x = int((math.sin(i * 3.1) * 0.5 + 0.5) * W)
        y = int((math.sin(i * 5.7 + 1) * 0.5 + 0.5) * H)
        cv.px(x, y, C('BFA06A'))
    cv.d.rectangle([5, 5, W - 6, H - 6], outline=C('6A4A2A'))
    text(cv, 'WANTED', (W - text_w('WANTED', 2)) // 2, 10, C('3A2414'), 2)
    # Bild
    cv.d.rectangle([12, 26, W - 13, 82], fill=C('C9B486'), outline=C('3A2414'))
    cv.d.rectangle([13, 27, W - 14, 81], outline=C('8A6A3A'))
    # Silhouette mit Strohhut, grinsend
    cx = 40
    cv.disc(cx, 58, 13, C('F2C9A0'))
    cv.d.rectangle([cx - 18, 72, cx + 18, 81], fill=C('C8102E'))
    cv.d.ellipse([cx - 22, 40, cx + 22, 48], fill=C('E8C878'), outline=C('6A4A2A'))
    cv.d.chord([cx - 12, 30, cx + 12, 50], 180, 360, fill=C('E8C878'), outline=C('6A4A2A'))
    cv.d.rectangle([cx - 12, 41, cx + 12, 43], fill=C('D32F2F'))
    for ex in (cx - 5, cx + 5):
        cv.d.line([ex - 2, 55, ex + 2, 55], fill=C('2A1A10'))
    cv.d.chord([cx - 9, 56, cx + 9, 70], 0, 180, fill=C('FFFFFF'), outline=C('2A1A10'))
    cv.d.line([cx + 3, 60, cx + 6, 60], fill=C('8A2A2A'))
    text(cv, 'DEAD OR ALIVE', (W - text_w('DEAD OR ALIVE')) // 2, 88, C('3A2414'))
    text(cv, 'B 3,000,000,000', (W - text_w('B 3,000,000,000')) // 2, 98, C('3A2414'))
    text(cv, 'MARINE', (W - text_w('MARINE')) // 2, 112, C('6A4A2A'))
    # flatternde Ecke
    if f in (1, 2, 3):
        cv.d.polygon([(W - 6, H - 6), (W - 16, H - 6), (W - 6, H - 16)], fill=C('BFA06A'))
    return finish(cv, f, trim=C('6A4A2A'), edge=C('3A2414'), folds=0.08)


def cape_op_marine(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('FAFAF6')), (1, C('E8E8E2'))])
    # blaue Schulterstreifen + goldene Epauletten
    cv.d.rectangle([0, 0, W, 12], fill=C('1C2E5E'))
    for x in range(0, W, 3):
        cv.d.line([x, 12, x, 14 + (x // 3 + f) % 3], fill=C('E8B83A'))
    # Anker-Emblem
    cx, cy = 40, 56
    cv.disc(cx, cy - 18, 5, C('1C2E5E'))
    cv.disc(cx, cy - 18, 2.5, C('FAFAF6'))
    cv.d.rectangle([cx - 2, cy - 13, cx + 2, cy + 20], fill=C('1C2E5E'))
    cv.d.rectangle([cx - 12, cy - 8, cx + 12, cy - 5], fill=C('1C2E5E'))
    cv.d.arc([cx - 18, cy - 4, cx + 18, cy + 24], 20, 160, fill=C('1C2E5E'), width=4)
    cv.d.polygon([(cx - 19, cy + 8), (cx - 13, cy + 4), (cx - 14, cy + 12)], fill=C('1C2E5E'))
    cv.d.polygon([(cx + 19, cy + 8), (cx + 13, cy + 4), (cx + 14, cy + 12)], fill=C('1C2E5E'))
    # Moewen
    for i in range(2):
        gx = int((20 + i * 30 + ph * 40) % 80)
        gy = 26 + i * 6
        cv.line(gx - 3, gy, gx, gy + 2, C('4F8CFF'))
        cv.line(gx, gy + 2, gx + 3, gy, C('4F8CFF'))
    text(cv, 'JUSTICE', (W - text_w('JUSTICE', 2)) // 2, 92, C('1C2E5E'), 2)
    for x in range(W):
        y1 = 118 + int(round(2 * math.sin(x / 8 + 2 * math.pi * ph)))
        for y in range(y1, H):
            cv.px(x, y, C('1C2E5E'))
    return finish(cv, f, trim=C('E8B83A'), edge=C('1C2E5E'), folds=0.10)


# ================================================================ Naruto
def cape_naruto_clouds(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('16161C')), (1, C('0A0A0E'))])
    pos = [(22, 22, 9), (58, 44, 10), (24, 74, 10), (60, 98, 9), (30, 112, 7)]
    for i, (x, y, s) in enumerate(pos):
        dx = math.sin(2 * math.pi * ph + i) * 2
        cloud(cv, x + dx, y, s, C('C8102E'), C('F2F2F2'), C('8C0A1E'))
    return finish(cv, f, trim=C('8C0A1E'), edge=C('000000'), folds=0.16)


def cape_naruto_hokage(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('FAFAF6')), (1, C('EDEDE6'))])
    flames(cv, f, 104, [C('C8261A'), C('F05A1A'), C('FFB020')], n=9, height=40)
    # Schriftzug-Feld (eigene Glyphen)
    for i, y in enumerate(range(22, 58, 12)):
        cv.d.rectangle([34, y, 46, y + 8], outline=C('C8102E'))
        cv.d.line([36, y + 4, 44, y + 4], fill=C('C8102E'))
        cv.d.line([40, y + 1, 40, y + 7], fill=C('C8102E'))
    return finish(cv, f, trim=C('C8261A'), edge=C('8C1A10'), folds=0.10)


def cape_naruto_fox(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('2A0A04')), (0.5, C('5A1A06')), (1, C('2A0A04'))])
    flames(cv, f, 128, [C('C8400A', 200), C('F07A1E'), C('FFB060')], n=8, height=110, seed=2)
    # Fuchsaugen
    for s in (-1, 1):
        ex = 40 + s * 14
        cv.d.polygon([(ex - 9, 46), (ex + 9, 46 - s * 4), (ex, 54)], fill=C('FFF2B0'))
        cv.d.polygon([(ex - 6, 47), (ex + 6, 47 - s * 3), (ex, 52)], fill=C('E21B1B'))
        cv.d.line([ex, 45, ex, 53], fill=C('1A0A0A'), width=2)
    cv.d.arc([24, 60, 56, 80], 20, 160, fill=C('1A0A0A'), width=2)
    for i in range(6):
        cv.d.polygon([(28 + i * 5, 74), (31 + i * 5, 74), (29.5 + i * 5, 79)], fill=C('FFF2B0'))
    stars(cv, f, 16, [C('FFD34A'), C('FF7A1A')], seed=4)
    return finish(cv, f, trim=C('FFB020'), edge=C('1A0A04'), folds=0.10)


# ================================================================ Dragon Ball
def cape_db_kamehameha(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('06102A')), (1, C('0E2A5E'))])
    stars(cv, f, 22, [C('9FD0FF'), C('FFFFFF')], seed=2)
    cx, cy = 40, 46
    r = 13 + 2 * math.sin(2 * math.pi * ph)
    # Strahl nach unten
    for y in range(cy, H):
        w = 10 + 2 * math.sin(y * 0.3 + 2 * math.pi * ph)
        for x in range(int(cx - w), int(cx + w) + 1):
            d = abs(x - cx) / w
            cv.px(x, y, mix(C('FFFFFF'), C('39C8FF'), d ** 0.7))
    cv.halo(cx, cy, r + 10, C('39C8FF', 120))
    cv.disc_soft(cx, cy, r, C('FFFFFF'), C('39C8FF'))
    for k in range(10):
        a = 2 * math.pi * (k / 10 + ph)
        cv.line(cx + math.cos(a) * (r + 2), cy + math.sin(a) * (r + 2),
                cx + math.cos(a) * (r + 9), cy + math.sin(a) * (r + 9), C('9FE6FF'), 1)
    for b in range(2):
        pts = bolt_path(cx - 30 + b * 60, 10, cx - 18 + b * 36, 40, 5, f + b * 7)
        cv.bolt(pts, C('39C8FF', 220), C('FFFFFF'))
    return finish(cv, f, trim=C('FF9A1E'), edge=C('040A1E'))


def cape_db_balls(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('0A1E14')), (1, C('06120C'))])
    stars(cv, f, 18, [C('FFE9A0'), C('9FFFC0')], seed=5)
    # Drache (Schlange)
    for i in range(60):
        t = i / 60
        x = 40 + math.sin(t * 9 + 2 * math.pi * ph) * 22 * (1 - t * 0.4)
        y = 118 - t * 98
        cv.disc(x, y, 5 - t * 2, C('2E9A4A'))
        if i % 3 == 0:
            cv.px(x, y + 2, C('F2D27A'))
    hx, hy = 40 + math.sin(9 + 2 * math.pi * ph) * 13, 16
    cv.disc(hx, hy, 6, C('2E9A4A'))
    cv.px(hx - 2, hy - 1, C('FF2A2A')); cv.px(hx + 2, hy - 1, C('FF2A2A'))
    cv.line(hx - 4, hy + 3, hx - 14, hy + 8, C('E8DCC0'))
    cv.line(hx + 4, hy + 3, hx + 14, hy + 8, C('E8DCC0'))
    # sieben Kugeln im Kreis
    for i in range(7):
        a = 2 * math.pi * (i / 7 + ph / 7)
        bx, by = 40 + math.cos(a) * 26, 64 + math.sin(a) * 26
        cv.halo(bx, by, 7, C('FF9A1E', 110))
        cv.disc_soft(bx, by, 4.5, C('FFD9A0'), C('FF8A1E'))
        for s in range(i + 1):
            sa = 2 * math.pi * s / (i + 1)
            rr = 0 if i == 0 else 1.8
            cv.px(bx + math.cos(sa) * rr, by + math.sin(sa) * rr, C('E21B1B'))
    return finish(cv, f, trim=C('FF9A1E'), edge=C('020A06'))


def cape_db_saiyan(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('1A1404')), (1, C('3A2A04'))])
    flames(cv, f, 128, [C('C88A0A', 220), C('FFD23F'), C('FFF4B0')], n=7, height=118, seed=1)
    for b in range(3):
        x0 = 12 + b * 28
        pts = bolt_path(x0, 8 + (f * 13 + b * 31) % 40, x0 + 6, 50 + (f * 7 + b * 11) % 50, 6, f * 3 + b)
        cv.bolt(pts, C('39C8FF', 230), C('EAFBFF'))
    stars(cv, f, 14, [C('FFFFFF'), C('FFF4B0')], seed=8)
    return finish(cv, f, trim=C('FFB020'), edge=C('1A1404'), folds=0.08)


# ================================================================ Jujutsu Kaisen
def cape_jjk_void(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('05030E')), (0.5, C('0E0A26')), (1, C('05030E'))])
    cx, cy = 40, 58
    # Galaxie-Spirale
    for arm in range(3):
        for s in range(120):
            t = s / 120
            a = arm * 2 * math.pi / 3 + t * 5 + 2 * math.pi * ph * 0.3
            r = 3 + t * 36
            x, y = cx + math.cos(a) * r, cy + math.sin(a) * r * 0.75
            col = mix(C('F2E8FF'), C('6A31D9'), t)
            cv.px(x, y, col)
            if s % 4 == 0:
                cv.px(x + 1, y, mix(col, C('2E6ED8'), 0.5))
    stars(cv, f, 30, [C('FFFFFF'), C('C9A0FF'), C('9FD0FF')], seed=3)
    # Auge
    cv.halo(cx, cy, 14, C('8FD3FF', 120))
    cv.d.ellipse([cx - 11, cy - 5, cx + 11, cy + 5], fill=C('F2F8FF'))
    cv.disc_soft(cx, cy, 4.5, C('BFF0FF'), C('2E8AD8'))
    cv.disc(cx, cy, 1.5, C('0A0A1A'))
    cv.px(cx - 2, cy - 2, C('FFFFFF'))
    for s in (-1, 1):
        cv.line(cx - 12, cy, cx, cy + s * 6, C('F2F8FF'))
        cv.line(cx + 12, cy, cx, cy + s * 6, C('F2F8FF'))
    return finish(cv, f, trim=C('9B5CF0'), edge=C('000000'))


def cape_jjk_shrine(f):
    ph = f / 6.0
    cv = Cv(W, H)
    cv.vgrad([(0, C('2A0408')), (0.6, C('4A0810')), (1, C('1A0204'))])
    # roter Mond
    cv.halo(40, 30, 18, C('FF4E3E', 100))
    cv.disc(40, 30, 11, C('E21B1B'))
    # Schrein-Silhouette
    S = C('0A0204')
    cv.d.polygon([(10, 70), (70, 70), (60, 62), (20, 62)], fill=S)
    cv.d.rectangle([22, 70, 58, 100], fill=S)
    cv.d.polygon([(16, 84), (64, 84), (56, 78), (24, 78)], fill=S)
    for x in (26, 36, 44, 54):
        cv.d.rectangle([x, 86, x + 1, 100], fill=C('8C1A20'))
    # Rippenboegen / Hoerner
    for s in (-1, 1):
        cv.d.arc([40 - 34 + s * 0, 50, 40 + 34, 120], 200 if s < 0 else 270, 270 if s < 0 else 340, fill=S, width=3)
    # Schnitte (animiert)
    for k in range(3):
        y0 = (20 + k * 33 + f * 9) % 120
        cv.line(4, y0, 76, y0 + 14, C('FFB3C1', 220), 1)
        cv.line(4, y0 + 1, 76, y0 + 15, C('FF4E6E', 160), 1)
    for x in range(W):
        y1 = 108 + int(round(2 * math.sin(x / 7 + 2 * math.pi * ph)))
        for y in range(y1, H):
            cv.px(x, y, C('6A0A10'))
    return finish(cv, f, trim=C('C8102E'), edge=C('000000'))


# ================================================================ Hunter x Hunter
def cape_hxh_godspeed(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('04121A')), (1, C('0A2432'))])
    for b in range(5):
        x0 = 8 + b * 16 + math.sin(f + b) * 3
        pts = bolt_path(x0, 2, x0 + math.sin(b * 2.1 + f) * 10, H - 6, 9, f * 5 + b * 3, jit=7)
        if (b + f) % 2 == 0:
            cv.bolt(pts, C('17A0AC', 230), C('EAFFFF'))
        else:
            cv.bolt(pts, C('0E5E6B', 180), C('57E8FF'))
    # Yo-Yo
    cv.halo(40, 60, 12, C('57E8FF', 100))
    cv.disc(40, 60, 8, C('9AA3B5'))
    cv.disc(40, 60, 5, C('57E8FF'))
    cv.disc(40, 60, 2, C('EAFFFF'))
    return finish(cv, f, trim=C('57E8FF'), edge=C('020A10'))


# ================================================================ Daemonenjaeger
def cape_slayer_flame(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('FAFAF6')), (1, C('EDEAE2'))])
    flames(cv, f, 96, [C('C8261A'), C('FF7A1A'), C('FFD23F')], n=8, height=48, seed=5)
    return finish(cv, f, trim=C('C8261A'), edge=C('7A1A10'), folds=0.12)


def cape_slayer_thunder(f):
    cv = Cv(W, H)
    cv.vgrad([(0, C('FFB020')), (0.6, C('F59A10')), (1, C('E8820A'))])
    # weisse Dreiecks-Reihen
    for row in range(0, H, 16):
        for col in range(0, W + 16, 16):
            off = 8 if (row // 16) % 2 else 0
            x = col - off
            cv.d.polygon([(x, row + 15), (x + 16, row + 15), (x + 8, row + 2)], fill=C('FFF8EC'))
    # Blitze (flackern)
    for b in range(2):
        if (f + b) % 3 != 2:
            x0 = 18 + b * 44
            pts = bolt_path(x0, 4, x0 - 6 + b * 12, H - 8, 8, f * 7 + b, jit=8)
            cv.bolt(pts, C('FFE04A', 230), C('FFFFFF'))
    return finish(cv, f, trim=C('8A5A0A'), edge=C('6A3A04'), folds=0.12)


def cape_slayer_water(f):
    ph = f / 6.0
    cv = Cv(W, H)
    # links Weinrot, rechts Schildpatt-Muster
    cv.vgrad([(0, C('6A1A24')), (1, C('4A1018'))])
    for y in range(H):
        for x in range(W // 2, W):
            hx = (x - W // 2) % 12
            hy = (y + (6 if ((x - W // 2) // 12) % 2 else 0)) % 12
            edge = hx in (0, 11) or hy in (0, 11) or abs(hx - 6) + abs(hy - 6) == 7
            cv.px(x, y, C('E8C030') if (hx + hy) % 12 < 6 else C('2E7D5A'))
            if edge:
                cv.px(x, y, C('1C1C24'))
    # Wasserwellen (Hokusai-Stil) quer
    for k in range(3):
        cy = 40 + k * 34
        for x in range(W):
            y = cy + math.sin(x / 8 + 2 * math.pi * ph + k) * 5
            cv.d.ellipse([x - 1, y - 2, x + 1, y + 2], fill=C('3E7AD8'))
            cv.px(x, y - 3, C('EAF6FF'))
        for i in range(5):
            x = (i * 18 + ph * 18 + k * 7) % 80
            y = cy + math.sin(x / 8 + 2 * math.pi * ph + k) * 5 - 4
            cv.disc(x, y, 2, C('FFFFFF'))
    return finish(cv, f, trim=C('C9A24B'), edge=C('1A0A0C'), folds=0.12)


GENERATORS = {
    'cape_op_flag2': cape_op_flag,
    'cape_op_wanted': cape_op_wanted,
    'cape_op_marine': cape_op_marine,
    'cape_naruto_clouds': cape_naruto_clouds,
    'cape_naruto_hokage': cape_naruto_hokage,
    'cape_naruto_fox': cape_naruto_fox,
    'cape_db_kamehameha': cape_db_kamehameha,
    'cape_db_balls': cape_db_balls,
    'cape_db_saiyan': cape_db_saiyan,
    'cape_jjk_void': cape_jjk_void,
    'cape_jjk_shrine': cape_jjk_shrine,
    'cape_hxh_godspeed': cape_hxh_godspeed,
    'cape_slayer_flame': cape_slayer_flame,
    'cape_slayer_thunder': cape_slayer_thunder,
    'cape_slayer_water': cape_slayer_water,
}
