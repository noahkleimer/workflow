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


# ================================================================ One Piece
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


# ================================================================ Naruto
def red_cloud(d, cx, cy, s):
    """Rote Wolke mit weißem Rand (aus überlappenden Kreisen)."""
    blobs = [(-1.0, 0.25, 0.62), (-0.35, -0.2, 0.75), (0.45, -0.1, 0.7), (1.05, 0.3, 0.55), (0.1, 0.38, 0.6)]
    for ox, oy, r in blobs:
        d.ellipse([(cx + (ox - r - 0.13) * s) * S, (cy + (oy - r - 0.13) * s) * S,
                   (cx + (ox + r + 0.13) * s) * S, (cy + (oy + r + 0.13) * s) * S], fill=(250, 250, 250, 255))
    for ox, oy, r in blobs:
        d.ellipse([(cx + (ox - r) * s) * S, (cy + (oy - r) * s) * S,
                   (cx + (ox + r) * s) * S, (cy + (oy + r) * s) * S], fill=(196, 22, 30, 255))
    # Innenlinie
    d.arc([(cx - 0.6 * s) * S, (cy - 0.25 * s) * S, (cx + 0.5 * s) * S, (cy + 0.55 * s) * S], 200, 340,
          fill=(250, 250, 250, 255), width=max(1, int(0.12 * s * S)))


def cape_ninja(f):
    ph = f / 6.0
    a = base(C('17161B'), C('0C0B0F'))
    fabric(a, 31, k=6, weave=2.5)
    im, d = canvas()
    drift = math.sin(ph * 6.283) * 1.2
    red_cloud(d, 22 + drift, 30, 9.5)
    red_cloud(d, 58 - drift, 62, 10.5)
    red_cloud(d, 24 + drift, 96, 9.0)
    red_cloud(d, 70, 104, 6.5)
    red_cloud(d, 6, 66, 6.0)
    paste(a, im)
    # Schatten unter den Wolken
    folds(a, ph, k=0.15)
    sheen(a, ph, k=0.06, width=24)
    trim(a, C('2A2830'), C('060608'), width=3, stitch=C('B0101C'))
    lining = quilt(C('9C1018'), C('3A0408'), 32)
    trim(lining, C('1A181E'), C('060608'), width=2)
    return frame(a, lining)


# ================================================================ Dragon Ball
def cape_saiyan(f):
    ph = f / 6.0
    a = base(C('F2861E'), C('D8620E'))
    fabric(a, 41, k=6, weave=3)
    # Blaues Band oben und Gürtel-Streifen
    a[4:13] = np.array(C('1E4FA8'), np.float32)
    a[13] = np.array(C('12306A'), np.float32)
    im, d = canvas()
    # Emblem: weißer Kreis mit schwarzem Rand und Symbol
    cx, cy, r = 40, 42, 15
    d.ellipse([(cx - r - 1.5) * S, (cy - r - 1.5) * S, (cx + r + 1.5) * S, (cy + r + 1.5) * S], fill=(20, 20, 24, 255))
    d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=(250, 248, 240, 255))
    # Ki-Flamme als Symbol
    k = (20, 20, 24, 255)
    flame = [(cx, cy - 11), (cx + 4, cy - 4), (cx + 3, cy - 7), (cx + 8, cy + 1), (cx + 7, cy + 7), (cx + 2, cy + 11),
             (cx - 2, cy + 11), (cx - 7, cy + 7), (cx - 8, cy + 1), (cx - 4, cy - 5), (cx - 3, cy - 1)]
    d.polygon(P(flame), fill=k)
    d.polygon(P([(cx, cy - 1), (cx + 3, cy + 4), (cx + 2, cy + 8), (cx - 2, cy + 8), (cx - 3, cy + 4)]),
              fill=(242, 134, 30, 255))
    paste(a, im)
    # Ki-Aura unten: goldene Flammen, flackern pro Frame
    fl, fd = canvas()
    rng = random.Random(9)
    for i in range(11):
        x0 = 2 + i * 7.5
        hgt = 26 + rng.randrange(0, 18) + 7 * math.sin(ph * 6.283 + i * 1.3)
        sway = 3 * math.sin(ph * 6.283 * 2 + i)
        pts = [(x0 - 6, H), (x0 + sway, H - hgt), (x0 + 6, H)]
        fd.polygon(P(pts), fill=(255, 214, 58, 230))
        pts2 = [(x0 - 3, H), (x0 + sway * 0.6, H - hgt * 0.6), (x0 + 3, H)]
        fd.polygon(P(pts2), fill=(255, 250, 210, 255))
    glow(a, fl, radius=3, strength=0.5)
    paste(a, fl)
    folds(a, ph, k=0.12)
    sheen(a, ph, k=0.08)
    trim(a, C('1E4FA8'), C('0E2A60'), width=3, stitch=C('F5C542'))
    lining = quilt(C('1C3F8A'), C('0A1A40'), 42)
    trim(lining, C('F2861E'), C('9A4A08'), width=2)
    return frame(a, lining)


# ================================================================ Demon Slayer
def cape_haori(f):
    ph = f / 6.0
    G, K = np.array(C('2F8C5E'), np.float32), np.array(C('17171B'), np.float32)
    a = np.zeros((H, W, 3), np.float32)
    cell = 10
    y, x = np.mgrid[0:H, 0:W]
    chk = ((x // cell + y // cell) % 2 == 0)[:, :, None]
    a[:] = np.where(chk, G, K)
    # leichte Schattierung innerhalb der Felder (Stoffbausch)
    a *= (1 - 0.06 * ((x % cell) / cell))[:, :, None]
    fabric(a, 51, k=6, weave=3)
    # Wasser-Wellen unten (Wasseratmung), bewegen sich pro Frame
    im, d = canvas()
    for row in range(3):
        base_y = H - 10 - row * 9
        for i in range(-1, 8):
            x0 = i * 12 + (ph * 12 if row % 2 == 0 else -ph * 12) + row * 6
            d.arc([x0 * S, (base_y - 6) * S, (x0 + 12) * S, (base_y + 6) * S], 180, 360,
                  fill=(120, 200, 245, 230), width=int(1.6 * S))
            d.arc([(x0 + 2) * S, (base_y - 3) * S, (x0 + 10) * S, (base_y + 5) * S], 180, 360,
                  fill=(240, 250, 255, 230), width=S)
    paste(a, im)
    # Helle Kante (Kragen) und dunkler Saum
    folds(a, ph, k=0.13)
    sheen(a, ph, k=0.05, width=26)
    trim(a, C('E8E2D0'), C('8A8270'), width=3, stitch=C('5A5446'))
    lining = quilt(C('1E5A4A'), C('0A2A22'), 52)
    trim(lining, C('E8E2D0'), C('8A8270'), width=2)
    return frame(a, lining)


GENERATORS = {
    'cape_klm': cape_klm,
    'cape_pirate': cape_pirate,
    'cape_ninja': cape_ninja,
    'cape_saiyan': cape_saiyan,
    'cape_haori': cape_haori,
}
