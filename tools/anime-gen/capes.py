"""Cape artwork v2: nach Fanart-Referenzen (Pinterest-Fanart-Moodboard).
HxH = Jajanken goldene Aura + weisse Swooshes + tuerkis Blitze (Killua)
JJK = Hollow Purple mit konvergierenden Rot/Blau-Stroemen + Stadt-Silhouette
OP  = Gear 5 mit Burst-Strahlen + Sonne + Cartoon-Wolken + Bolzen
Sakura = Bluetenregen (unveraendert, approved)
"""
import math
from kit import Cv, C, mix


# ---------------------------------------------------------------- HxH: Jajanken (Fanart-Stil)
def cape_hxh(f):
    ph = f / 6.0
    cv = Cv(40, 64)
    # dunkler Teal-Navy Hintergrund wie in der Fanart
    cv.vgrad([(0, C('06141E')), (0.45, C('0A2230')), (0.8, C('0D2E3C')), (1, C('0A2532'))])
    cx, cy = 20, 31
    r = 8 + 1.6 * math.sin(2 * math.pi * ph)
    # weisse Aura-Swooshes (gebogene Streifen um die Kugel)
    for k in range(3):
        a0 = 2 * math.pi * (ph + k / 3.0)
        for s in range(16):
            t = s / 16.0
            a = a0 + t * 1.5
            rr = r + 5 + t * 4 + k * 1.5
            alpha = int(200 * (1 - t) * (0.5 + 0.5 * math.sin(2 * math.pi * ph + k)))
            cv.px(cx + math.cos(a) * rr, cy + math.sin(a) * rr * 0.9, C('F2FBFF', max(30, alpha)))
            if s % 3 == 0:
                cv.px(cx + math.cos(a) * (rr - 1), cy + math.sin(a) * (rr - 1) * 0.9, C('D8EEF8', max(20, alpha - 60)))
    # jagige Burst-Strahlen (Dreiecke) gold-orange wie im Jajanken
    n = 12
    for i in range(n):
        a = 2 * math.pi * i / n + 2 * math.pi * ph * 0.25
        long = i % 2 == 0
        ln = (r + 3 + (7 if long else 3.5) * (0.75 + 0.25 * math.sin(2 * math.pi * ph + i)))
        tipx, tipy = cx + math.cos(a) * ln, cy + math.sin(a) * ln * 0.95
        per = a + math.pi / 2
        b1 = (cx + math.cos(a) * (r - 1) + math.cos(per) * 1.6, cy + math.sin(a) * (r - 1) * 0.95 + math.sin(per) * 1.6)
        b2 = (cx + math.cos(a) * (r - 1) - math.cos(per) * 1.6, cy + math.sin(a) * (r - 1) * 0.95 - math.sin(per) * 1.6)
        col = C('FF7A1E', 235) if long else C('FFB84A', 210)
        cv.d.polygon([(tipx, tipy), b1, b2], fill=col)
        if long:  # weisser Kern in langen Strahlen
            mx_, my_ = (b1[0] + tipx) / 2, (b1[1] + tipy) / 2
            cv.line(mx_, my_, cx + math.cos(a) * (r + 1), cy + math.sin(a) * (r + 1), C('FFE9B8', 200), 1)
    # Kugel: weiss-gold -> gelb -> orange
    cv.halo(cx, cy, r + 4, C('FF9A2E', 70))
    cv.disc_soft(cx, cy, r, C('FFD858'), C('FF9A2E'))
    cv.disc_soft(cx, cy, r * 0.55, C('FFFCE8'), C('FFD858'))
    # Faust-Silhouette (Jajanken-Faust) im Kern
    fy = cy
    for y in range(-3, 4):
        for x in range(-3, 4):
            if abs(x) == 3 and abs(y) == 3:
                continue
            cv.px(cx + x, fy + y, C('FFF3D0'))
    cv.px(cx + 3, fy - 2, C('D89A3A')); cv.px(cx + 3, fy - 1, C('D89A3A'))
    cv.px(cx + 3, fy, C('D89A3A')); cv.px(cx + 3, fy + 1, C('D89A3A'))
    cv.px(cx - 1, fy - 3, C('D89A3A')); cv.px(cx, fy - 3, C('D89A3A'))
    # tuerkis Godspeed-Blitze (Killua) in den Ecken
    bolts = [
        [(4, 8), (8, 12), (6, 14), (10, 18)],
        [(36, 46), (32, 50), (34, 52), (30, 56)],
    ]
    for b in bolts:
        cv.bolt(b, C('17A0AC', 220), C('BFFFF2'))
    # aufsteigende weisse Funken
    for i in range(5):
        x = (7, 14, 22, 30, 35)[i]
        yy = (50 - (ph * 36 + i * 8)) % 50 + 6
        cv.px(x, yy, C('F2FBFF', 220))
        cv.px(x, yy - 1, C('D8EEF8', 150))
    # dunkle Hem-Welle
    for x in range(40):
        y1 = 58 + int(round(2.0 * math.sin(2 * math.pi * (x / 40.0) * 1.3 + ph * 2 * math.pi)))
        for y in range(y1, 64):
            cv.px(x, y, C('05121B'))
        cv.px(x, y1, C('0A2532'))
    return cv.img


# ---------------------------------------------------------------- JJK: Hollow Purple (konvergierende Stroeme)
def cape_jjk(f):
    ph = f / 6.0
    cv = Cv(40, 64)
    cv.vgrad([(0, C('080612')), (0.4, C('100D24')), (0.75, C('161131')), (1, C('1A1436'))])
    cx, cy = 20, 28
    r = 9 + 1.8 * math.sin(2 * math.pi * ph)
    # BLAUER Strom: spiralt von oben-links in die Kugel (Hollow Purple = Blau + Rot)
    for s in range(26):
        t = s / 26.0
        a = -2.4 + t * 3.4 + ph * 2 * math.pi * 0.5
        rr = 20 - t * (20 - r + 1)
        x, y = cx + math.cos(a) * rr * 0.85, cy + math.sin(a) * rr * 0.8 - 6 * (1 - t)
        col = C('2E6ED8', int(90 + 165 * t)) if s < 20 else C('7EB8FF', 230)
        cv.px(x, y, col)
        if s % 2 == 0:
            cv.px(x, y + 1, C('1E4EA8', int(70 + 130 * t)))
    # ROTER Strom: spiralt von unten-rechts in die Kugel
    for s in range(26):
        t = s / 26.0
        a = 0.8 - t * 3.4 - ph * 2 * math.pi * 0.5
        rr = 22 - t * (22 - r + 1)
        x, y = cx + math.cos(a) * rr * 0.85, cy + math.sin(a) * rr * 0.8 + 6 * (1 - t)
        col = C('C8102E', int(90 + 165 * t)) if s < 20 else C('FF4E6E', 230)
        cv.px(x, y, col)
        if s % 2 == 0:
            cv.px(x, y - 1, C('A81030', int(70 + 130 * t)))
    # Kugel
    cv.halo(cx, cy, r + 6, C('6A31D9', 70))
    cv.disc_soft(cx, cy, r + 2, C('3E1870'), C('2A1148'))
    cv.disc_soft(cx, cy, r, C('8B4FE0'), C('5A2BB8'))
    cv.disc_soft(cx, cy, r * 0.6, C('C9A0FF'), C('8B4FE0'))
    cv.disc_soft(cx, cy, r * 0.3, C('F2E8FF'), C('C9A0FF'))
    # Rotations-Arcs
    for k in range(3):
        a0 = 2 * math.pi * (ph + k / 3.0)
        for s in range(12):
            t = s / 12.0
            a = a0 + t * 2.2
            rr = r + 2 + t * 3.5
            cv.px(cx + math.cos(a) * rr, cy + math.sin(a) * rr * 0.85, C('3E1870', 200))
    # Fluch-Glyphen (flackern)
    if f % 2 == 0:
        for (gx, gy) in ((5, 10), (34, 16), (6, 44)):
            col = C('6A2AAA', 210)
            cv.px(gx, gy, col); cv.px(gx - 1, gy, col); cv.px(gx + 1, gy, col)
            cv.px(gx, gy - 1, col); cv.px(gx, gy + 1, col)
            cv.px(gx, gy, C('B98AF0', 230))
    # Stadt-Silhouette am Hemd (Malevolent-Shrine-City-Vibe)
    base = 64
    heights = [4, 7, 5, 9, 6, 8, 4, 7, 10, 6, 8, 5, 7, 9, 4, 6, 8, 5, 7, 4]
    for i, h in enumerate(heights):
        x0 = i * 2
        for y in range(base - h, base):
            cv.px(x0, y, C('0B0818')); cv.px(x0 + 1, y, C('0B0818'))
        # beleuchtete Fenster
        for wy in range(base - h + 1, base - 1, 2):
            if (x0 * 3 + wy * 7) % 5 == 0:
                cv.px(x0, wy, C('9B5CF0', 180)); cv.px(x0 + 1, wy, C('6A2AAA', 140))
    return cv.img


# ---------------------------------------------------------------- One Piece: Gear 5 (Burst-Strahlen)
def cape_op(f):
    ph = f / 6.0
    cv = Cv(40, 64)
    bounce = (0, -1, 0, 1, 0, -1)[f]
    cv.vgrad([(0, C('FDFDF9')), (0.55, C('F5F5EF')), (1, C('EFEFE7'))])
    cx, cy = 20, 15 + bounce
    r = 7
    # radiierender Burst hinter der Sonne (pink/rot/gelb wie im Gear-5-Fanart)
    n = 14
    for i in range(n):
        a = 2 * math.pi * i / n + 2 * math.pi * ph * 0.2
        ln = 10 + (4 if i % 2 == 0 else 0) + 2 * math.sin(2 * math.pi * ph + i * 1.1)
        tipx, tipy = cx + math.cos(a) * ln, cy + math.sin(a) * ln
        per = a + math.pi / 2
        b1 = (cx + math.cos(a) * (r + 1) + math.cos(per) * 1.3, cy + math.sin(a) * (r + 1) + math.sin(per) * 1.3)
        b2 = (cx + math.cos(a) * (r + 1) - math.cos(per) * 1.3, cy + math.sin(a) * (r + 1) - math.sin(per) * 1.3)
        col = (C('FF5AA0', 200), C('FFD23F', 190), C('E4202A', 170))[i % 3]
        cv.d.polygon([(tipx, tipy), b1, b2], fill=col)
    # Halbtoene oben (Manga)
    for y in range(3, 12):
        for x in range(40):
            if (x < 8 or x > 32) and (x + y) % 4 == 0 and (y % 4 == 0):
                cv.px(x, y + bounce, C('D8D8CE'))
    # welliger Sonne
    for i in range(10):
        a = 2 * math.pi * i / 10
        ln = 5 + (3 if i % 2 == 0 else 0) * (0.6 + 0.4 * math.sin(2 * math.pi * ph + i * 1.3))
        col = C('FF4E3E') if i % 2 == 0 else C('FFD23F')
        cv.line(cx + math.cos(a) * (r + 1), cy + math.sin(a) * (r + 1),
                cx + math.cos(a) * (r + ln), cy + math.sin(a) * (r + ln), col, w=2)
    cv.disc(cx, cy, r, C('FF4E3E'))
    cv.disc(cx, cy, r - 2, C('FFD23F'))
    cv.disc(cx, cy, 2, C('FFF2B0'))
    cv.px(cx - 2, cy - 2, C('FFFFFF'))
    # Cartoon-Wolken mit schwarzer Kontur (springend)
    def cloud(ccx, ccy, s):
        col = C('FFFFFF')
        for dx, dy, rr in ((-s, 1, s * 0.9), (0, -1, s * 1.1), (s, 1, s * 0.9)):
            cv.disc(ccx + dx, ccy + dy + bounce, rr, col)
        for x in range(int(ccx - s * 1.6), int(ccx + s * 1.6)):
            yy = ccy + bounce + s + 1
            if cv.get(x, yy) is not None:
                cv.px(x, yy, C('2A2A2A'))
    cloud(10, 24, 3.2)
    cloud(31, 28, 2.6)
    cloud(16, 44, 3.6)
    cloud(33, 47, 2.8)
    # Rot-Pink Bolzen (Gear-5-Blitz)
    bolts = [
        [(5, 30), (9, 34), (6, 36), (11, 41)],
        [(35, 33), (31, 37), (34, 39), (29, 45)],
        [(7, 52), (11, 55), (8, 57), (13, 62)],
        [(34, 53), (30, 56), (33, 58), (28, 63)],
        [(14, 34), (18, 38), (15, 40), (20, 46)],
        [(28, 30), (24, 34), (27, 36), (22, 42)],
    ]
    cv.bolt(bolts[f], C('E4202A', 235), C('FF8AB8'))
    # Schaum-Welle unten
    for x in range(40):
        y1 = 57 + int(round(2.4 * math.sin(2 * math.pi * (x / 40.0) * 1.4 + ph * 2 * math.pi)))
        for y in range(y1, 64):
            cv.px(x, y, C('FFFFFF'))
        cv.px(x, y1, C('2A2A2A'))
    for x in range(0, 40, 7):
        yy = 61 + (f % 2)
        cv.px(x, yy, C('E4202A')); cv.px(x + 1, yy, C('E4202A'))
    return cv.img


# ---------------------------------------------------------------- Sakura: Bluetenregen (approved, unveraendert)
def cape_sakura(f):
    ph = f / 6.0
    cv = Cv(40, 64)
    cv.vgrad([(0, C('B7A3DC')), (0.25, C('D8A9CC')), (0.5, C('F2C3D8')),
              (0.78, C('FBE4EC')), (1, C('FFF7FA'))])
    cv.halo(29, 10, 8, C('FFF2D0', 90))
    cv.disc(29, 10, 4, C('FFF6DC'))
    cv.disc(27, 9, 1, C('FFFBEE'))
    branch_pts = [(-2, 5), (5, 7), (11, 10), (16, 14), (20, 18), (23, 22)]
    for i in range(len(branch_pts) - 1):
        cv.line(branch_pts[i][0], branch_pts[i][1], branch_pts[i + 1][0], branch_pts[i + 1][1], C('5C3B4E'), w=2)
    cv.line(11, 10, 14, 6, C('5C3B4E'), w=1)
    cv.line(16, 14, 12, 17, C('5C3B4E'), w=1)
    cv.line(20, 18, 24, 15, C('5C3B4E'), w=1)
    cv.blossom(8, 7, 2.2, C('FFD3E2'), C('F79DBE'), C('FFD870'))
    cv.blossom(14, 12, 2.6, C('FFD3E2'), C('F79DBE'), C('FFD870'))
    cv.blossom(21, 17, 2.2, C('FFD3E2'), C('F79DBE'), C('FFD870'))
    cv.blossom(13, 6, 1.7, C('FFE1EB'), C('F79DBE'), C('FFD870'))
    cv.px(24, 20, C('F79DBE')); cv.px(25, 21, C('F79DBE'))
    shades = [C('FFC9DB'), C('FFB1CB'), C('F79DBE'), C('FFE1EB')]
    for i in range(11):
        seed = i * 0.618
        yy = ((ph * 52 + seed * 60) % 62)
        xx = (i * 4.2 + 3 + math.sin(2 * math.pi * (ph + seed)) * 3.5) % 40
        ang = 2 * math.pi * (ph + seed) * 1.5
        col = shades[i % 4]
        sz = 1.8 if i % 3 else 2.4
        cv.petal(xx, yy, sz, ang, col, mix(col, C('FFFFFF'), 0.25))
    sp = [(8, 30), (30, 26), (14, 46), (33, 40), (5, 56), (25, 55)]
    for i, (sx, sy) in enumerate(sp):
        j = (i + f) % 6
        if j in (0, 1, 2):
            cv.sparkle(sx, sy + (1 if j == 1 else 0), C('FFFFFF'), C('FFFDF2'), 2)
    for x in range(40):
        y1 = 58 + int(round(2.0 * math.sin(2 * math.pi * (x / 40.0) * 1.2 + ph * 2 * math.pi)))
        for y in range(y1, 64):
            cv.px(x, y, C('F9D9E6'))
        cv.px(x, y1, C('FDCFE0'))
    for i in range(4):
        yy = 59 + ((ph * 12 + i * 4) % 4)
        xx = (6 + i * 10 + ph * 8) % 40
        cv.petal(xx, yy, 1.8, 0.8, C('FFFFFF'), None)
    return cv.img


GENERATORS = {
    'cape_hxh_jajanken': cape_hxh,
    'cape_jjk_hollowpurple': cape_jjk,
    'cape_op_gear5': cape_op,
    'cape_sakura_blossomstorm': cape_sakura,
}
