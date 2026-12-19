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


# ================================================================ Pixel-Schrift (KLM)
FONT = {
    'K': ["X..X", "X.X.", "XX..", "XX..", "X.X.", "X..X"],
    'L': ["X...", "X...", "X...", "X...", "X...", "XXXX"],
    'M': ["X...X", "XX.XX", "X.X.X", "X...X", "X...X", "X...X"],
}


def pixel_text(d, text, x, y, cell, col):
    for ch in text:
        g = FONT[ch]
        for r, row in enumerate(g):
            for c, v in enumerate(row):
                if v == 'X':
                    d.rectangle([(x + c * cell) * S, (y + r * cell) * S,
                                 (x + (c + 1) * cell) * S - 1, (y + (r + 1) * cell) * S - 1], fill=col)
        x += (len(g[0]) + 1) * cell


# ================================================================ KLM
def cape_klm(f):
    ph = f / 6.0
    a = base(C('1B1B21'), C('0B0B0E'))
    fabric(a, 11, k=5, weave=2.5)
    # Diagonale Satin-Streifen
    y, x = np.mgrid[0:H, 0:W]
    a += (((x + y) // 6) % 2 == 0)[:, :, None] * 5.0
    # Rote Scanlines unten, nach oben auslaufend
    for yy in range(70, H, 3):
        k = (yy - 70) / (H - 70)
        a[yy, :] = a[yy, :] * (1 - 0.5 * k) + np.array(C('B0101F'), np.float32) * 0.5 * k
    # Pixel-Brille als Emblem
    im, d = canvas()
    glasses = ["XXXXXXXXXXXXXXXX", ".XXXXXX..XXXXXX.", "..XXXX....XXXX.."]
    for r, row in enumerate(glasses):
        for c, v in enumerate(row):
            if v == 'X':
                d.rectangle([(16 + c * 3) * S, (14 + r * 3) * S, (19 + c * 3) * S - 1, (17 + r * 3) * S - 1],
                            fill=(12, 12, 14, 255))
    d.rectangle([(22) * S, (17) * S, (25) * S - 1, (20) * S - 1], fill=(255, 255, 255, 255))
    d.rectangle([(46) * S, (17) * S, (49) * S - 1, (20) * S - 1], fill=(255, 255, 255, 255))
    d.rectangle([(28) * S, (20) * S, (31) * S - 1, (23) * S - 1], fill=(255, 42, 58, 255))
    d.rectangle([(52) * S, (20) * S, (55) * S - 1, (23) * S - 1], fill=(255, 42, 58, 255))
    # Rote Plakette hinter der Brille
    pl, pd = canvas()
    pd.rounded_rectangle([12 * S, 9 * S, 68 * S, 27 * S], radius=3 * S, fill=(232, 24, 46, 255))
    pd.rounded_rectangle([12 * S, 9 * S, 68 * S, 27 * S], radius=3 * S, outline=(255, 120, 130, 255), width=S)
    glow(a, pl, radius=3, strength=0.35)
    paste(a, pl)
    paste(a, im)
    # KLM: Schatten, Glühen, Buchstaben, Glitch
    txt, td = canvas()
    pixel_text(td, 'KLM', 10, 40, 4.0, (232, 24, 46, 255))
    sh, sd = canvas()
    pixel_text(sd, 'KLM', 11.5, 41.5, 4.0, (90, 8, 18, 255))
    paste(a, sh)
    glow(a, txt, radius=3.5, strength=0.55 + 0.15 * math.sin(ph * 6.283))
    paste(a, txt)
    hi, hd = canvas()
    pixel_text(hd, 'KLM', 10, 40, 4.0, (255, 120, 130, 255))
    hi_arr = np.zeros((H, W, 3), np.float32)
    small = np.asarray(hi.resize((W, H), Image.LANCZOS)).astype(np.float32)
    # obere Kante der Buchstaben heller
    m = small[:, :, 3] > 128
    top = m & ~np.roll(m, 1, axis=0)
    a[top] = a[top] * 0.4 + np.array(C('FF8A96'), np.float32) * 0.6
    # Glitch: pro Frame andere Zeilen verschoben, mit Farbversatz
    rng = random.Random(100 + f)
    for _ in range(2):
        yy = rng.randrange(38, 66)
        hgt = rng.randrange(1, 3)
        sh_x = rng.choice([-2, 2, 3])
        a[yy:yy + hgt] = np.roll(a[yy:yy + hgt], sh_x, axis=1)
        a[yy:yy + hgt, :, 2] += 40
    # Pixel-Tropfen unten
    rng = random.Random(7)
    for i in range(14):
        xx = 5 + i * 5 + rng.randrange(0, 2)
        ln = rng.randrange(6, 22)
        y0 = H - 4 - ln
        a[y0:H - 4, xx:xx + 2] = a[y0:H - 4, xx:xx + 2] * 0.3 + np.array(C('E8182E'), np.float32) * 0.7
    folds(a, ph, k=0.10)
    sheen(a, ph, k=0.10)
    trim(a, C('E8182E'), C('7A0A16'), width=3, stitch=C('1A1A1E'))
    lining = quilt(C('A0101E'), C('2A0408'), 12)
    trim(lining, C('1A1A1E'), C('0A0A0C'), width=2)
    return frame(a, lining)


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


# ================================================================ Neon Gamer: Schaltkreis
def cape_circuit(f):
    ph = f / 6.0
    a = base(C('0E1426'), C('060912'))
    fabric(a, 21, k=4, weave=1.5)
    # feines Raster
    y, x = np.mgrid[0:H, 0:W]
    a += (((x % 8) == 0) | ((y % 8) == 0))[:, :, None] * 6.0
    rng = random.Random(42)
    lines, ld = canvas()
    pulses, pd = canvas()
    nodes = []
    cols = [(42, 245, 255, 255), (255, 43, 214, 255)]
    # Leiterbahnen: von oben nach unten mit 45°-Knicken
    for i in range(9):
        xx = 8 + i * 8 + rng.randrange(-2, 3)
        yy = 6
        col = cols[i % 3 == 1]
        pts = [(xx, yy)]
        while yy < H - 10:
            step = rng.randrange(8, 20)
            yy = min(H - 10, yy + step)
            pts.append((xx, yy))
            if yy < H - 14 and rng.random() < 0.6:
                dx = rng.choice([-6, 6])
                if 6 < xx + dx < W - 6:
                    xx += dx
                    yy += 6
                    pts.append((xx, yy))
        ld.line(P(pts), fill=(col[0], col[1], col[2], 150), width=S)
        nodes.append((pts[-1], col))
        nodes.append((pts[len(pts) // 2], col))
        # Lauflicht entlang der Bahn
        seg_len = [math.dist(pts[k], pts[k + 1]) for k in range(len(pts) - 1)]
        total = sum(seg_len)
        pos = ((ph + i * 0.37) % 1.0) * total
        for k, L in enumerate(seg_len):
            if pos <= L:
                t = pos / max(L, 1e-3)
                px = pts[k][0] + (pts[k + 1][0] - pts[k][0]) * t
                py = pts[k][1] + (pts[k + 1][1] - pts[k][1]) * t
                pd.ellipse([(px - 1.3) * S, (py - 1.3) * S, (px + 1.3) * S, (py + 1.3) * S], fill=(255, 255, 255, 255))
                break
            pos -= L
    for (nx, ny), col in nodes:
        ld.rectangle([(nx - 1.5) * S, (ny - 1.5) * S, (nx + 1.5) * S, (ny + 1.5) * S], fill=col)
        ld.rectangle([(nx - 0.5) * S, (ny - 0.5) * S, (nx + 0.5) * S, (ny + 0.5) * S], fill=(10, 14, 28, 255))
    glow(a, lines, radius=2.0, strength=0.55)
    paste(a, lines)
    glow(a, pulses, radius=2.5, strength=1.0)
    paste(a, pulses)
    # Chip in der Mitte
    chip, cd = canvas()
    cd.rectangle([26 * S, 30 * S, 54 * S, 58 * S], fill=(18, 22, 40, 255), outline=(42, 245, 255, 255), width=S)
    for k in range(6):
        for side in (0, 1):
            xx = 29 + k * 4
            cd.rectangle([xx * S, (27 if side == 0 else 58) * S, (xx + 2) * S - 1, (30 if side == 0 else 61) * S - 1],
                         fill=(160, 170, 190, 255))
            cd.rectangle([(23 if side == 0 else 54) * S, xx * S, (26 if side == 0 else 57) * S - 1, (xx + 2) * S - 1],
                         fill=(160, 170, 190, 255))
    a_s = 0.6 + 0.4 * math.sin(ph * 6.283)
    cd.rectangle([33 * S, 37 * S, 47 * S, 51 * S], fill=(int(255 * a_s), 43, 214, 255))
    text5(cd, 'GG', 34.5, 41.5, 1.5, (255, 255, 255, 255))
    glow(a, chip, radius=3, strength=0.35)
    paste(a, chip)
    folds(a, ph, k=0.08)
    sheen(a, ph, k=0.06)
    trim(a, C('2AF5FF'), C('0B5560'), width=3, stitch=C('FF2BD6'))
    lining = quilt(C('1A1030'), C('FF2BD6'), 22, cell=10)
    trim(lining, C('0E1426'), C('060912'), width=2)
    return frame(a, lining)


# ================================================================ Street King: Graffiti
def cape_graffiti(f):
    ph = f / 6.0
    a = base(C('3A3A3E'), C('26262A'))
    fabric(a, 31, k=9, weave=2.0)
    # Betonflecken
    rng = np.random.default_rng(5)
    blot = Image.fromarray((rng.random((H // 4, W // 4)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC)
    a += ((np.asarray(blot).astype(np.float32) - 128) * 0.12)[:, :, None]
    rnd = random.Random(9)
    sp, sd = canvas()
    # Sprühnebel-Flecken
    for col in [(255, 43, 214), (42, 200, 255), (255, 210, 60), (90, 255, 120)]:
        for _ in range(2):
            cx, cy, r = rnd.randrange(8, 72), rnd.randrange(50, 120), rnd.randrange(6, 12)
            sd.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=col + (90,))
    paste(a, sp, blur=2.5)
    # Großes Bubble-Tag "LV" mit Outline, Schatten und Tropfen
    tag, td = canvas()
    out, od = canvas()

    word, cell = 'DRIP', 4.5
    x0 = (W - text5_width(word, cell)) / 2
    for dx in range(-2, 3):
        for dy in range(-2, 3):
            text5(od, word, x0 + dx * 0.6 + 1.2, 40 + dy * 0.6 + 1.2, cell, (0, 0, 0, 255))
    for dx in range(-2, 3):
        for dy in range(-2, 3):
            if abs(dx) + abs(dy) <= 3:
                text5(od, word, x0 + dx * 0.6, 40 + dy * 0.6, cell, (255, 255, 255, 255))
    text5(td, word, x0, 40, cell, (255, 43, 214, 255))
    paste(a, out)
    paste(a, tag)
    # Farbverlauf im Tag (oben pink, unten orange) + Glanzpunkte
    m = np.asarray(tag.resize((W, H), Image.LANCZOS))[:, :, 3] > 128
    yy, xx = np.mgrid[0:H, 0:W]
    grad = ((yy - 40) / 22.5).clip(0, 1)[:, :, None]
    colmix = np.array(C('FF2BD6'), np.float32) * (1 - grad) + np.array(C('FF9A1F'), np.float32) * grad
    a[m] = colmix[m]
    hl, hd = canvas()
    for (hx, hy) in [(7.5, 41), (25.5, 41), (43.5, 41), (52.5, 41)]:
        hd.rectangle([hx * S, hy * S, (hx + 2) * S, (hy + 1) * S], fill=(255, 255, 255, 230))
    paste(a, hl)
    # Tropfen (wachsen über die Frames ein wenig)
    dr, dd = canvas()
    for k, (x0, y0, ln) in enumerate([(9, 62, 10), (24, 62, 6), (44, 62, 14), (63, 62, 8), (35, 62, 4)]):
        L = ln + 2 * math.sin(ph * 6.283 + k)
        dd.rectangle([x0 * S, y0 * S, (x0 + 1.6) * S, (y0 + L) * S], fill=(255, 140, 40, 255))
        dd.ellipse([(x0 - 0.5) * S, (y0 + L - 1) * S, (x0 + 2.1) * S, (y0 + L + 1.6) * S], fill=(255, 140, 40, 255))
    paste(a, dr)
    # Krone über dem Tag, Sterne, kleine Tags
    cr, cd = canvas()
    cd.polygon(P([(28, 34), (30, 24), (35, 30), (40, 20), (45, 30), (50, 24), (52, 34)]), fill=(255, 210, 60, 255),
               outline=(0, 0, 0, 255))
    cd.line(P([(28, 34), (52, 34)]), fill=(0, 0, 0, 255), width=S)
    for (sx, sy, r) in [(12, 18, 4), (66, 22, 3), (70, 96, 3.5), (10, 100, 2.5)]:
        pts = []
        for q in range(10):
            ang = -math.pi / 2 + q * math.pi / 5
            rr = r if q % 2 == 0 else r * 0.45
            pts.append((sx + math.cos(ang) * rr, sy + math.sin(ang) * rr))
        cd.polygon(P(pts), fill=(255, 255, 255, 255))
    text5(cd, 'STREET', 16, 96, 2, (42, 200, 255, 255))
    text5(cd, 'KING', 24, 108, 2, (90, 255, 120, 255))
    paste(a, cr)
    folds(a, ph, k=0.11)
    trim(a, C('F2C14E'), C('8A6208'), width=3, stitch=C('1A1A1E'))
    lining = quilt(C('C99A2E'), C('6A4A08'), 32, cell=14)
    trim(lining, C('1A1A1F'), C('0A0A0C'), width=2)
    return frame(a, lining)


# ================================================================ Pixel Arcade
def cape_arcade(f):
    ph = f / 6.0
    a = base(C('2A1260'), C('12062E'))
    fabric(a, 41, k=3, weave=1.0)
    y, x = np.mgrid[0:H, 0:W]
    # Pixel-Raster und Scanlines
    a += (((x % 4) == 0) | ((y % 4) == 0))[:, :, None] * -6.0
    im, d = canvas()
    # Sterne (blinken)
    rnd = random.Random(3)
    for k in range(26):
        sx, sy = rnd.randrange(5, 75), rnd.randrange(6, 124)
        if (k + f) % 3 != 0:
            d.rectangle([sx * S, sy * S, (sx + 1) * S - 1, (sy + 1) * S - 1], fill=(255, 255, 255, 200))
    text5(d, '1UP', 6, 7, 1.5, (255, 60, 80, 255))
    text5(d, '00500', 44, 7, 1.5, (255, 255, 255, 255))
    # Pixel-Aliens (eigene Designs), wippen pro Frame
    # Einäugige Blob-Monster mit Antenne (eigenes Design)
    alien_a = [".....O.....", ".....X.....", "...XXXXX...", "..XXWWWXX..", ".XXWWPWWXX.", ".XXXWWWXXX.",
               "XXXXXXXXXXX", "X.X.X.X.X.X"]
    alien_b = [".....O.....", ".....X.....", "...XXXXX...", "..XXWWWXX..", ".XXWPWWWXX.", ".XXXWWWXXX.",
               "XXXXXXXXXXX", ".X.X.X.X.X."]
    spr = alien_a if f % 2 == 0 else alien_b
    off = (f % 3) - 1
    for row, (col, y0) in enumerate([((90, 255, 120, 255), 20), ((42, 200, 255, 255), 32)]):
        for k in range(3):
            sprite(d, spr, 10 + k * 22 + off, y0, 1.5, {'X': col, 'W': (255, 255, 255, 255), 'P': (20, 10, 40, 255), 'O': (255, 210, 60, 255)})
    # Spieler-Schiff unten mit Schuss
    ship = ["....X....", "...XXX...", "...XWX...", "..XXXXX..", ".XXXXXXX.", "XX.XXX.XX", "X..FFF..X", "....F...."]
    sprite(d, ship, 33.25, 96, 1.5, {'X': (235, 235, 245, 255), 'W': (42, 200, 255, 255),
                                      'F': (255, 140 + 40 * (f % 2), 40, 255)})
    shot_y = 92 - (f * 9) % 46
    d.rectangle([39 * S, shot_y * S, 40 * S - 1, (shot_y + 4) * S - 1], fill=(255, 255, 255, 255))
    # Herzen (Leben)
    heart = [".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."]
    for k in range(3):
        sprite(d, heart, 7 + k * 9, 112, 1.0, {'X': (255, 60, 80, 255)})
    # PRESS START blinkt
    if f % 2 == 0:
        w = text5_width('PRESS START', 1.2)
        text5(d, 'PRESS START', (W - w) / 2, 62, 1.2, (255, 255, 255, 255))
    else:
        w = text5_width('PRESS START', 1.2)
        text5(d, 'PRESS START', (W - w) / 2, 62, 1.2, (255, 210, 60, 255))
    # Arcade-Logo-Band
    d.rectangle([4 * S, 72 * S, 76 * S, 86 * S], fill=(255, 43, 214, 255))
    d.rectangle([4 * S, 73 * S, 76 * S, 74 * S], fill=(255, 160, 235, 255))
    w = text5_width('ARCADE', 2)
    text5(d, 'ARCADE', (W - w) / 2 + 0.8, 75.8, 2, (60, 0, 50, 255))
    text5(d, 'ARCADE', (W - w) / 2, 75, 2, (255, 255, 255, 255))
    glow(a, im, radius=2.0, strength=0.45)
    paste(a, im)
    # CRT-Scanlines über allem
    a[::2] *= 0.9
    folds(a, ph, k=0.07)
    trim(a, C('FFD34D'), C('8A6208'), width=3, stitch=C('2A1260'))
    lining = quilt(C('3A1A80'), C('FFD34D'), 42, cell=8)
    trim(lining, C('12062E'), C('080214'), width=2)
    return frame(a, lining)


# ================================================================ Esports Pro: Trikot
def cape_jersey(f):
    ph = f / 6.0
    a = base(C('1E5BFF'), C('0F2E99'))
    # Mesh-Struktur (Lochmuster)
    y, x = np.mgrid[0:H, 0:W]
    mesh = (((x % 3) == 1) & ((y % 3) == 1)).astype(np.float32)
    a -= mesh[:, :, None] * 18
    fabric(a, 51, k=3, weave=1.0)
    im, d = canvas()
    # Diagonale Seitenstreifen
    for k in range(3):
        o = k * 5
        d.polygon(P([(0, 88 + o), (0, 91 + o), (W, 46 + o), (W, 43 + o)]), fill=(255, 255, 255, 60))
    # Schulterpasse
    d.rectangle([0, 4 * S, W * S, 14 * S], fill=(12, 20, 60, 255))
    d.rectangle([0, 14 * S, W * S, 16 * S], fill=(42, 216, 255, 255))
    # Name und Nummer (von hinten lesbar)
    name = 'LEVORA'
    w = text5_width(name, 2)
    text5(d, name, (W - w) / 2 + 0.6, 22.6, 2, (8, 20, 70, 255))
    text5(d, name, (W - w) / 2, 22, 2, (255, 255, 255, 255))
    num = '01'
    w = text5_width(num, 7)
    text5(d, num, (W - w) / 2 + 1.5, 39.5, 7, (8, 20, 70, 255))
    text5(d, num, (W - w) / 2 - 0.8, 37.2, 7, (42, 216, 255, 255))
    text5(d, num, (W - w) / 2, 38, 7, (255, 255, 255, 255))
    # Kleines Team-Wappen und Sponsor-Leiste
    d.polygon(P([(36, 82), (44, 82), (44, 88), (40, 92), (36, 88)]), fill=(255, 210, 60, 255), outline=(8, 20, 70, 255))
    text5(d, 'GG', 37, 84, 1, (8, 20, 70, 255))
    d.rectangle([8 * S, 100 * S, 72 * S, 110 * S], fill=(8, 20, 70, 255))
    w = text5_width('PRO TEAM', 1.5)
    text5(d, 'PRO TEAM', (W - w) / 2, 101.5, 1.5, (42, 216, 255, 255))
    paste(a, im)
    folds(a, ph, k=0.09, period=15.0)
    sheen(a, ph, k=0.12)
    trim(a, C('FFFFFF'), C('8FA8D8'), width=3, stitch=C('2AD8FF'))
    lining = base(C('0C1440'), C('070C28'))
    y, x = np.mgrid[0:H, 0:W]
    lining -= ((((x % 3) == 1) & ((y % 3) == 1)).astype(np.float32) * 10)[:, :, None]
    fabric(lining, 52, k=3, weave=1.0)
    trim(lining, C('2AD8FF'), C('0B5560'), width=2)
    return frame(a, lining)


GENERATORS = {
    'cape_klm': cape_klm,
    'cape_circuit': cape_circuit,
    'cape_graffiti': cape_graffiti,
    'cape_arcade': cape_arcade,
    'cape_jersey': cape_jersey,
}
