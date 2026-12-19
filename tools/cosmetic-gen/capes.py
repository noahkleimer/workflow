"""Cape-Texturen: je Frame 160x128 Pixel, links das Motiv (Außenseite, 80x128), rechts das Futter.

Formen werden in 4-facher Auflösung gezeichnet und herunterskaliert (saubere Kanten), danach kommen
Stoffstruktur, Falten-Schatten, Kantenband mit Naht und ein Kragenstreifen (oberste Zeilen) dazu.
6 Frames pro Cape für kleine Animationen (Glanz, Flammen, Glitch, Wellen).
"""
import math
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 80, 128
S = 4  # Supersampling


def C(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def base(col_top, col_bot):
    """Grundfläche mit senkrechtem Verlauf (float-Array HxWx3)."""
    a = np.zeros((H, W, 3), np.float32)
    t = np.linspace(0, 1, H)[:, None]
    for i in range(3):
        a[:, :, i] = col_top[i] + (col_bot[i] - col_top[i]) * t
    return a


def canvas():
    im = Image.new('RGBA', (W * S, H * S), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im)


def paste(arr, im, blur=0.0):
    """RGBA-Ebene (4x) herunterskalieren und auf das Array legen."""
    small = im.resize((W, H), Image.LANCZOS)
    if blur:
        small = small.filter(ImageFilter.GaussianBlur(blur))
    s = np.asarray(small).astype(np.float32)
    al = s[:, :, 3:4] / 255.0
    arr[:] = arr * (1 - al) + s[:, :, :3] * al


def glow(arr, im, radius=3.0, strength=0.8):
    """Weicher Leucht-Hof einer Ebene (additiv)."""
    small = im.resize((W, H), Image.LANCZOS).filter(ImageFilter.GaussianBlur(radius))
    s = np.asarray(small).astype(np.float32)
    arr[:] = arr + s[:, :, :3] * (s[:, :, 3:4] / 255.0) * strength


def fabric(arr, seed, k=7.0, weave=4.0):
    """Gewebe: feines Köpermuster (diagonal) und leichtes Rauschen."""
    rng = np.random.default_rng(seed)
    y, x = np.mgrid[0:H, 0:W]
    twill = ((x + y) % 4 < 2).astype(np.float32) * 2 - 1
    noise = rng.normal(0, 1, (H, W)).astype(np.float32)
    arr += (twill * weave + noise * k * 0.5)[:, :, None]


def folds(arr, phase=0.0, k=0.12, period=19.0):
    """Senkrechte Falten: helle Kämme und dunkle Täler, nach unten etwas stärker."""
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    w = np.sin((x + np.sin(y / 23.0 + phase * 6.283) * 2.0) / period * 6.283)
    depth = 0.5 + 0.5 * (y / H)
    arr *= (1.0 + w * k * depth)[:, :, None]


def sheen(arr, phase, k=0.16, width=16.0):
    """Wandernder Glanzstreifen (diagonal)."""
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    pos = -40 + phase * 200
    d = (x * 0.9 + y * 0.45) - pos
    arr += (np.exp(-(d / width) ** 2) * 255 * k)[:, :, None]


def trim(arr, col, dark, width=3, stitch=None, bottom=True):
    """Kantenband links, rechts, unten (und Kragenstreifen oben) mit Naht."""
    c = np.array(col, np.float32)
    d = np.array(dark, np.float32)
    arr[:, :width] = c
    arr[:, W - width:] = c
    arr[:, width] = d
    arr[:, W - width - 1] = d
    if bottom:
        arr[H - width:, :] = c
        arr[H - width - 1, width:W - width] = d
    arr[0:3, :] = d
    arr[3, :] = c
    if stitch is not None:
        s = np.array(stitch, np.float32)
        for yy in range(6, H - width - 2, 4):
            arr[yy:yy + 2, width + 2] = s
            arr[yy:yy + 2, W - width - 3] = s
        if bottom:
            for xx in range(width + 4, W - width - 4, 4):
                arr[H - width - 3, xx:xx + 2] = s


def finish(arr):
    return np.clip(arr, 0, 255).astype(np.uint8)


def frame(motif, lining):
    im = Image.new('RGBA', (W * 2, H), (0, 0, 0, 255))
    im.paste(Image.fromarray(finish(motif), 'RGB'), (0, 0))
    im.paste(Image.fromarray(finish(lining), 'RGB'), (W, 0))
    return im


def quilt(col, line, seed, cell=12):
    """Futter: Satin mit Steppmuster (Rauten)."""
    a = base(col, tuple(int(v * 0.8) for v in col))
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    u = ((x + y) % cell)
    v = ((x - y) % cell)
    m = ((u < 1) | (v < 1)).astype(np.float32)
    a = a * (1 - m[:, :, None] * 0.35) + np.array(line, np.float32) * m[:, :, None] * 0.35
    sat = np.sin(x / W * 3.14159) * 22
    a += sat[:, :, None]
    fabric(a, seed, k=4, weave=1.5)
    return a


def P(pts):
    return [(x * S, y * S) for x, y in pts]


# ================================================================ 3x5-Pixelschrift
FONT5 = {
    'A': ["XXX", "X.X", "XXX", "X.X", "X.X"], 'E': ["XXX", "X..", "XX.", "X..", "XXX"],
    'L': ["X..", "X..", "X..", "X..", "XXX"], 'O': ["XXX", "X.X", "X.X", "X.X", "XXX"],
    'P': ["XXX", "X.X", "XXX", "X..", "X.."], 'R': ["XX.", "X.X", "XX.", "X.X", "X.X"],
    'S': ["XXX", "X..", "XXX", "..X", "XXX"], 'T': ["XXX", ".X.", ".X.", ".X.", ".X."],
    'U': ["X.X", "X.X", "X.X", "X.X", "XXX"], 'V': ["X.X", "X.X", "X.X", "X.X", ".X."],
    '0': ["XXX", "X.X", "X.X", "X.X", "XXX"], '1': [".X.", "XX.", ".X.", ".X.", "XXX"],
    'G': ["XXX", "X..", "X.X", "X.X", "XXX"], 'M': ["X.X", "XXX", "XXX", "X.X", "X.X"],
    'K': ["X.X", "X.X", "XX.", "X.X", "X.X"], 'I': ["XXX", ".X.", ".X.", ".X.", "XXX"],
    'N': ["XX.", "X.X", "X.X", "X.X", "X.X"], 'D': ["XX.", "X.X", "X.X", "X.X", "XX."],
    'C': ["XXX", "X..", "X..", "X..", "XXX"], '5': ["XXX", "X..", "XXX", "..X", "XXX"],
    ' ': ["...", "...", "...", "...", "..."],
}


def text5(d, text, x, y, cell, col):
    for ch in text:
        g = FONT5[ch]
        for r, row in enumerate(g):
            for c, v in enumerate(row):
                if v == 'X':
                    d.rectangle([(x + c * cell) * S, (y + r * cell) * S,
                                 (x + (c + 1) * cell) * S - 1, (y + (r + 1) * cell) * S - 1], fill=col)
        x += 4 * cell


def text5_width(text, cell):
    return (len(text) * 4 - 1) * cell


def sprite(d, rows, x, y, cell, cols):
    """Pixel-Sprite: Zeichen -> Farbe aus cols."""
    for r, row in enumerate(rows):
        for c, v in enumerate(row):
            if v in cols:
                d.rectangle([(x + c * cell) * S, (y + r * cell) * S,
                             (x + (c + 1) * cell) * S - 1, (y + (r + 1) * cell) * S - 1], fill=cols[v])


# ================================================================ One Piece: Piratenflagge
def cape_pirate(f):
    ph = f / 6.0
    a = base(C('1E1C20'), C('121014'))
    fabric(a, 21, k=8, weave=3)
    # verwitterte Flecken
    rng = np.random.default_rng(5)
    blot = Image.fromarray((rng.random((16, 10)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC)
    a += ((np.asarray(blot).astype(np.float32) / 255 - 0.5) * 16)[:, :, None]
    im, d = canvas()
    cx, cy = 40, 56
    # gekreuzte Knochen
    for sgn in (-1, 1):
        x0, y0, x1, y1 = cx - 26 * sgn, cy - 14, cx + 26 * sgn, cy + 30
        d.line([(x0 * S, y0 * S), (x1 * S, y1 * S)], fill=(238, 232, 216, 255), width=7 * S)
        for (bx, by) in ((x0, y0), (x1, y1)):
            for dx, dy in ((-3, -2), (2, 3)):
                d.ellipse([(bx + dx - 4) * S, (by + dy - 4) * S, (bx + dx + 4) * S, (by + dy + 4) * S],
                          fill=(238, 232, 216, 255))
    # Schädel
    d.ellipse([(cx - 17) * S, (cy - 20) * S, (cx + 17) * S, (cy + 12) * S], fill=(246, 242, 230, 255))
    d.rounded_rectangle([(cx - 11) * S, (cy + 4) * S, (cx + 11) * S, (cy + 20) * S], radius=4 * S,
                        fill=(246, 242, 230, 255))
    d.ellipse([(cx - 12) * S, (cy - 6) * S, (cx - 2) * S, (cy + 5) * S], fill=(20, 18, 22, 255))
    d.ellipse([(cx + 2) * S, (cy - 6) * S, (cx + 12) * S, (cy + 5) * S], fill=(20, 18, 22, 255))
    d.polygon(P([(cx, cy + 6), (cx - 3, cy + 11), (cx + 3, cy + 11)]), fill=(20, 18, 22, 255))
    for i in range(5):
        xx = cx - 9 + i * 4.2
        d.line([(xx * S, (cy + 14) * S), (xx * S, (cy + 20) * S)], fill=(60, 56, 60, 255), width=S)
    # Strohhut mit rotem Band
    d.ellipse([(cx - 30) * S, (cy - 24) * S, (cx + 30) * S, (cy - 12) * S], fill=(222, 182, 92, 255),
              outline=(160, 118, 44, 255), width=S)
    d.chord([(cx - 18) * S, (cy - 44) * S, (cx + 18) * S, (cy - 8) * S], 180, 360, fill=(233, 196, 106, 255),
            outline=(160, 118, 44, 255), width=S)
    d.rectangle([(cx - 18) * S, (cy - 26) * S, (cx + 18) * S, (cy - 20) * S], fill=(214, 40, 40, 255))
    for i in range(7):  # Flechtlinien
        yy = cy - 42 + i * 3
        d.line([((cx - 14) * S, yy * S), ((cx + 14) * S, yy * S)], fill=(200, 160, 74, 255), width=S // 2)
    paste(a, im)
    # Ausgefranste untere Kante (dunkler, gezackt)
    rng = random.Random(3)
    for xx in range(W):
        ln = 4 + int(4 * abs(math.sin(xx * 0.9))) + rng.randrange(0, 3)
        a[H - ln:, xx] *= 0.55
    folds(a, ph, k=0.14)
    sheen(a, ph, k=0.07, width=22)
    trim(a, C('E9C46A'), C('8A6A20'), width=3, stitch=C('F7E2A0'), bottom=False)
    lining = quilt(C('6E1418'), C('2C0608'), 22, cell=14)
    trim(lining, C('C99A3E'), C('6A4E18'), width=2)
    return frame(a, lining)


# ================================================================ One Piece: Drei Schwerter
def katana(d, cx, cy, ang, length, wrap):
    """Katana als gedrehtes Polygon: Griff mit Wicklung, Stichblatt, leicht gebogene Klinge."""
    ca, sa = math.cos(ang), math.sin(ang)

    def T(pts):
        return [((cx + x * ca - y * sa) * S, (cy + x * sa + y * ca) * S) for x, y in pts]

    L = length
    top = -L * 0.5
    d.polygon(T([(-2.4, top), (2.4, top), (2.4, top + 18), (-2.4, top + 18)]), fill=wrap)
    for k in range(6):
        yy = top + 2 + k * 2.7
        d.polygon(T([(-2.5, yy), (2.5, yy + 1.4), (2.5, yy + 2.0), (-2.5, yy + 0.6)]), fill=(20, 20, 24, 255))
    d.polygon(T([(-2.6, top - 1.5), (2.6, top - 1.5), (2.6, top), (-2.6, top)]), fill=(214, 170, 60, 255))
    d.polygon(T([(-6, top + 18), (6, top + 18), (6, top + 21), (-6, top + 21)]), fill=(214, 170, 60, 255))
    blade = []
    n = 10
    for k in range(n + 1):
        t = k / n
        bend = 2.5 * t * t
        blade.append((2.0 + bend - t * 0.8, top + 21 + t * (L - 25)))
    blade.append((0.5 + 2.5, L * 0.5))
    for k in range(n, -1, -1):
        t = k / n
        bend = 2.5 * t * t
        blade.append((-2.0 + bend + t * 0.6, top + 21 + t * (L - 25)))
    d.polygon(T(blade), fill=(214, 222, 232, 255))
    d.line(T([(0.6, top + 22), (2.6, L * 0.5 - 5)]), fill=(255, 255, 255, 255), width=S)


def cape_swords(f):
    ph = f / 6.0
    a = base(C('2F6B3A'), C('1A3E22'))
    fabric(a, 61, k=6, weave=2.5)
    # Haramaki-Streifen unten
    for yy in range(96, 118):
        if (yy // 4) % 2 == 0:
            a[yy, :] = a[yy, :] * 0.6 + np.array(C('5DB86A'), np.float32) * 0.4
    im, d = canvas()
    # Wirbelnde Windstreifen (bewegen sich)
    for k in range(4):
        y0 = 16 + k * 20 + (ph * 20) % 20
        d.arc([(-20) * S, (y0 - 10) * S, (100) * S, (y0 + 10) * S], 200, 340, fill=(200, 255, 210, 70), width=S)
    paste(a, im, blur=0.6)
    sw, sd = canvas()
    katana(sd, 40, 52, -0.6, 64, (244, 240, 228, 255))
    katana(sd, 40, 52, 0.6, 64, (26, 26, 30, 255))
    katana(sd, 40, 52, 0.0, 66, (176, 24, 42, 255))
    sh, shd = canvas()
    shd.ellipse([18 * S, 30 * S, 62 * S, 74 * S], fill=(0, 0, 0, 110))
    paste(a, sh, blur=3)
    glow(a, sw, radius=2.5, strength=0.25)
    paste(a, sw)
    # Glanz über die Klingen
    folds(a, ph, k=0.10)
    sheen(a, ph, k=0.10)
    trim(a, C('1A1A1E'), C('0A0A0C'), width=3, stitch=C('5DB86A'))
    lining = quilt(C('1E1E24'), C('3E8E4A'), 62, cell=12)
    trim(lining, C('2F6B3A'), C('1A3E22'), width=2)
    return frame(a, lining)


# ================================================================ One Piece: Feuerfaust
def cape_fire(f):
    ph = f / 6.0
    a = base(C('1A0A06'), C('3A1204'))
    fabric(a, 71, k=5, weave=2.0)
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    # Animierte Flammen von unten: Rauschfeld nach oben verschoben
    rng = np.random.default_rng(7)
    noise = rng.random((14, 9)).astype(np.float32)
    big = np.asarray(Image.fromarray((noise * 255).astype(np.uint8)).resize((W, H * 2), Image.BICUBIC)).astype(np.float32) / 255
    off = int(ph * H) % H
    n = big[off:off + H]
    height = (y / H) + (n - 0.5) * 0.7 + 0.1 * np.sin(x / 5 + ph * 6.283)
    t = np.clip((height - 0.35) / 0.55, 0, 1)
    col = np.zeros((H, W, 3), np.float32)
    stops = [(0.0, C('3A1204')), (0.25, C('B8300A')), (0.5, C('F06414')), (0.75, C('FFB030')), (1.0, C('FFF2B0'))]
    for c in range(3):
        col[:, :, c] = np.interp(t, [s_[0] for s_ in stops], [s_[1][c] for s_ in stops])
    m = (t > 0.02)[:, :, None]
    a[:] = np.where(m, a * 0.2 + col * 0.8 + (t[:, :, None] > 0.7) * 30, a)
    # Funken
    im, d = canvas()
    rnd = random.Random(11)
    for k in range(18):
        sx = rnd.randrange(6, 74)
        sy = (rnd.randrange(0, H) - f * 7) % H
        d.rectangle([sx * S, sy * S, (sx + 1) * S - 1, (sy + 1) * S - 1], fill=(255, 220, 120, 255))
    glow(a, im, radius=1.5, strength=0.8)
    paste(a, im)
    # Feuer-Faust-Emblem oben: Kreis mit Flammenkranz
    em, ed = canvas()
    cx, cy = 40, 30
    for k in range(12):
        ang = k * math.pi / 6 + ph * 0.5
        r1, r2 = 13, 18 + 2 * math.sin(k * 1.7 + ph * 6.283)
        ed.polygon(P([(cx + math.cos(ang - 0.22) * r1, cy + math.sin(ang - 0.22) * r1),
                      (cx + math.cos(ang) * r2, cy + math.sin(ang) * r2),
                      (cx + math.cos(ang + 0.22) * r1, cy + math.sin(ang + 0.22) * r1)]), fill=(255, 140, 30, 255))
    ed.ellipse([(cx - 13) * S, (cy - 13) * S, (cx + 13) * S, (cy + 13) * S], fill=(255, 200, 70, 255))
    ed.ellipse([(cx - 10) * S, (cy - 10) * S, (cx + 10) * S, (cy + 10) * S], fill=(40, 14, 6, 255))
    # Faust (vereinfacht): vier Fingerknöchel + Daumen
    for k in range(4):
        ed.rounded_rectangle([(cx - 7 + k * 3.6) * S, (cy - 6) * S, (cx - 4 + k * 3.6) * S, (cy - 1) * S], radius=S,
                             fill=(255, 176, 48, 255))
    ed.rounded_rectangle([(cx - 7) * S, (cy - 2) * S, (cx + 7) * S, (cy + 6) * S], radius=2 * S, fill=(255, 176, 48, 255))
    ed.rounded_rectangle([(cx - 8) * S, (cy + 1) * S, (cx - 3) * S, (cy + 4) * S], radius=S, fill=(240, 140, 30, 255))
    glow(a, em, radius=3, strength=0.5)
    paste(a, em)
    folds(a, ph, k=0.10)
    trim(a, C('F08A24'), C('8A420A'), width=3, stitch=C('FFD070'))
    lining = quilt(C('8A1E0A'), C('F08A24'), 72, cell=12)
    trim(lining, C('1A0A06'), C('0A0402'), width=2)
    return frame(a, lining)


# ================================================================ Blue Lock: Ego-Trikot
def cape_egoist(f):
    ph = f / 6.0
    a = base(C('121A3A'), C('080C1E'))
    # Trainingsanzug: Kompressions-Struktur (feine Diagonalen)
    y, x = np.mgrid[0:H, 0:W]
    a += (((x - y) % 5) == 0)[:, :, None] * 8.0
    fabric(a, 81, k=3, weave=1.0)
    im, d = canvas()
    # Blaue Seitenpaneele mit Kante
    d.polygon(P([(0, 20), (14, 30), (10, H), (0, H)]), fill=(30, 79, 216, 255))
    d.polygon(P([(W, 20), (W - 14, 30), (W - 10, H), (W, H)]), fill=(30, 79, 216, 255))
    d.line(P([(14, 30), (10, H)]), fill=(92, 168, 255, 255), width=S)
    d.line(P([(W - 14, 30), (W - 10, H)]), fill=(92, 168, 255, 255), width=S)
    # Schultern
    d.rectangle([0, 4 * S, W * S, 12 * S], fill=(30, 79, 216, 255))
    d.rectangle([0, 12 * S, W * S, 13 * S], fill=(92, 168, 255, 255))
    # EGO-Schriftzug und große Nummer 11
    w = text5_width('EGO', 2.5)
    text5(d, 'EGO', (W - w) / 2 + 0.8, 20.8, 2.5, (4, 8, 30, 255))
    text5(d, 'EGO', (W - w) / 2, 20, 2.5, (255, 255, 255, 255))
    w = text5_width('11', 7)
    text5(d, '11', (W - w) / 2 + 1.4, 41.4, 7, (4, 8, 30, 255))
    text5(d, '11', (W - w) / 2 - 0.7, 39.3, 7, (30, 79, 216, 255))
    text5(d, '11', (W - w) / 2, 40, 7, (255, 255, 255, 255))
    paste(a, im)
    # Blaue Ego-Flammen von unten (animiert)
    fl, fd = canvas()
    for k in range(9):
        x0 = 6 + k * 8.5
        hgt = 18 + 8 * math.sin(k * 1.9 + ph * 6.283) + (k % 3) * 4
        fd.polygon(P([(x0 - 5, H - 4), (x0 + 1 * math.sin(ph * 6.283 + k), H - 4 - hgt), (x0 + 5, H - 4)]),
                   fill=(60, 140, 255, 200))
        fd.polygon(P([(x0 - 2.5, H - 4), (x0, H - 4 - hgt * 0.55), (x0 + 2.5, H - 4)]), fill=(200, 235, 255, 230))
    glow(a, fl, radius=3, strength=0.7)
    paste(a, fl)
    # Puzzleteil-Emblem
    pz, pd = canvas()
    pd.rectangle([35 * S, 84 * S, 45 * S, 94 * S], fill=(245, 197, 66, 255))
    pd.ellipse([38 * S, 81 * S, 42 * S, 85 * S], fill=(245, 197, 66, 255))
    pd.ellipse([44 * S, 87 * S, 48 * S, 91 * S], fill=(245, 197, 66, 255))
    pd.ellipse([32.5 * S, 87 * S, 36.5 * S, 91 * S], fill=(18, 26, 58, 255))
    paste(a, pz)
    folds(a, ph, k=0.08, period=15.0)
    sheen(a, ph, k=0.10)
    trim(a, C('1E4FD8'), C('0C2266'), width=3, stitch=C('5CA8FF'))
    lining = base(C('0C1440'), C('070C28'))
    fabric(lining, 82, k=3, weave=1.0)
    trim(lining, C('5CA8FF'), C('1E4FD8'), width=2)
    return frame(a, lining)


# ================================================================ Blue Lock: Monster
def cape_monster(f):
    ph = f / 6.0
    a = base(C('17141E'), C('0A080E'))
    fabric(a, 91, k=6, weave=2.0)
    im, d = canvas()
    cx = 40
    # Schatten-Wolke als Kopf
    for (ox, oy, r) in [(-18, 40, 16), (18, 40, 16), (0, 30, 20), (-8, 58, 18), (10, 58, 18)]:
        d.ellipse([(cx + ox - r) * S, (oy - r) * S, (cx + ox + r) * S, (oy + r) * S], fill=(40, 32, 54, 255))
    # Hörner
    d.polygon(P([(cx - 22, 26), (cx - 30, 4), (cx - 14, 20)]), fill=(52, 44, 70, 255))
    d.polygon(P([(cx + 22, 26), (cx + 30, 4), (cx + 14, 20)]), fill=(52, 44, 70, 255))
    paste(a, im, blur=0.8)
    face, fd = canvas()
    blink = f == 3
    for sx in (-1, 1):
        ex = cx + sx * 12
        if blink:
            fd.rectangle([(ex - 7) * S, 39 * S, (ex + 7) * S, 41 * S], fill=(242, 194, 30, 255))
        else:
            fd.polygon(P([(ex - 8, 36 - sx * 2), (ex + 8, 36 + sx * 2), (ex + 6, 46), (ex - 6, 46)]), fill=(242, 194, 30, 255))
            fd.rectangle([(ex - 1) * S, 37 * S, (ex + 1) * S, 46 * S], fill=(10, 10, 10, 255))
    # Grinsen mit Zähnen
    fd.chord([(cx - 22) * S, 44 * S, (cx + 22) * S, 74 * S], 0, 180, fill=(64, 10, 18, 255))
    for k in range(9):
        tx = cx - 19 + k * 4.75
        fd.polygon(P([(tx - 2.2, 59), (tx + 2.2, 59), (tx, 64)]), fill=(244, 240, 228, 255))
    for k in range(7):
        tx = cx - 14 + k * 4.75
        fd.polygon(P([(tx - 2, 73.5), (tx + 2, 73.5), (tx, 69.5)]), fill=(244, 240, 228, 255))
    glow(a, face, radius=2.5, strength=0.35)
    paste(a, face)
    # Fetzen unten und gelbe Kratzspuren
    sc, sdd = canvas()
    for k in range(3):
        x0 = 18 + k * 18
        sdd.line(P([(x0, 86), (x0 + 10, 112)]), fill=(242, 194, 30, 255), width=2 * S)
    paste(a, sc)
    rng = random.Random(4)
    for xx in range(W):
        ln = 3 + int(6 * abs(math.sin(xx * 0.7 + ph * 2))) + rng.randrange(0, 3)
        a[H - ln:, xx] *= 0.45
    folds(a, ph, k=0.12)
    trim(a, C('F2C21E'), C('8A6A08'), width=3, stitch=C('17141E'), bottom=False)
    lining = quilt(C('2A2236'), C('F2C21E'), 92, cell=12)
    trim(lining, C('17141E'), C('0A080E'), width=2)
    return frame(a, lining)


GENERATORS = {
    'cape_pirate': cape_pirate,
    'cape_swords': cape_swords,
    'cape_fire': cape_fire,
    'cape_egoist': cape_egoist,
    'cape_monster': cape_monster,
}
