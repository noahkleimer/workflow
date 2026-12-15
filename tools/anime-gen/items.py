"""Wings, bandana emblem plates, shoes, pets for the 4 anime series."""
import math
from PIL import Image
from kit import Cv, C, mix


# ==================================================================== WINGS (128x128 atlas, art in 0..100 x 0..76)
def _wing_out(img):
    """Auf den genutzten Bereich beschneiden, horizontal spiegeln (Wurzel links,
    wie bei den eingebauten Fluegel-Atlanten) und oben links einsetzen."""
    box = img.split()[3].getbbox()
    art = img.crop(box).transpose(Image.FLIP_LEFT_RIGHT)
    atlas = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    atlas.paste(art, (2, 1), art)
    return atlas


def _wing_base(pal):
    cv = Cv(128, 128)
    # feather rows fanned from a root at bottom-right of the art region
    root = (88, 54)
    rows = [
        # (count, t0, t1, spread, length0, length1, width)
        (6, 0.05, 0.75, -1.35, 26, 12, 7.5),
        (5, 0.10, 0.70, -0.95, 19, 9, 6.0),
        (3, 0.18, 0.62, -0.55, 12, 7, 5.0),
    ]
    # spine: root sweeping up-left
    spine = [(root[0], root[1]), (58, 44), (18, 12)]
    def spine_at(t):
        t0, p0 = 0, spine[0]
        p1, p2 = spine[1], spine[2]
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1]
        dx = 2 * (1 - t) * (p1[0] - p0[0]) + 2 * t * (p2[0] - p1[0])
        dy = 2 * (1 - t) * (p1[1] - p0[1]) + 2 * t * (p2[1] - p1[1])
        return x, y, math.atan2(dy, dx)
    for row_i, (n, t0, t1, spread, l0, l1, wd) in enumerate(rows):
        for i in range(n):
            t = t0 + (t1 - t0) * (i / max(1, n - 1))
            x, y, ang = spine_at(t)
            ln = l0 + (l1 - l0) * (i / max(1, n - 1))
            fa = ang + spread + row_i * 0.22
            dark = pal['dark'] if row_i == 0 else (pal['mid'] if row_i == 1 else pal['light'])
            cv.rot_ellipse(x + math.cos(fa) * ln * 0.42, y + math.sin(fa) * ln * 0.42,
                           ln * 0.52, wd * 0.5, fa, dark, pal['outline'])
            # highlight stripe
            hl = mix(dark, pal['tip'], 0.55)
            cv.rot_ellipse(x + math.cos(fa) * ln * 0.46, y + math.sin(fa) * ln * 0.46,
                           ln * 0.30, wd * 0.22, fa, hl)
            # bright tip dot
            tx, ty = x + math.cos(fa) * ln * 0.86, y + math.sin(fa) * ln * 0.86
            cv.disc(tx, ty, wd * 0.24, pal['tip'])
    # root cover
    cv.disc(root[0] + 2, root[1], 7, pal['dark'])
    cv.disc(root[0] + 1, root[1] - 2, 5, pal['mid'])
    cv.outline(pal['outline'])
    return cv


def wings_hxh():
    # Godspeed: tuerkis-weisse Federn + weisse Blitze (Killua-Fanart)
    pal = dict(outline=C('0A2430'), dark=C('0E5E6B'), mid=C('17A0AC'),
               light=C('5EE8E0'), tip=C('F2FFFF'))
    cv = _wing_base(pal)
    bolts = [
        [(70, 46), (62, 38), (66, 34), (56, 26)],
        [(52, 38), (46, 30), (50, 27), (40, 18)],
        [(36, 26), (30, 20), (33, 17), (24, 10)],
    ]
    for b in bolts:
        cv.bolt(b, C('3EE8C8', 220), C('F2FFFF'))
    for (sx, sy) in ((78, 40), (44, 22), (30, 34), (62, 52)):
        cv.sparkle(sx, sy, C('BFFFF2'), C('FFFFFF'), 2)
    return _wing_out(cv.img)


def wings_jjk():
    pal = dict(outline=C('160409'), dark=C('4A0A14'), mid=C('8C1226'),
               light=C('C8203E'), tip=C('E86A80'))
    cv = _wing_base(pal)
    # cursed violet glow + black crack lines
    for (sx, sy) in ((74, 38), (46, 24), (28, 30), (60, 50)):
        cv.halo(sx, sy, 3.5, C('9B5CF0', 150))
        cv.sparkle(sx, sy, C('C9A0FF'), C('F2E8FF'), 2)
    for pts in ([(70, 48), (64, 44), (66, 40)], [(48, 34), (42, 32), (44, 28)],
                [(34, 22), (28, 20), (30, 16)]):
        for i in range(len(pts) - 1):
            cv.line(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], C('160409'), 2)
    return _wing_out(cv.img)


def wings_op():
    pal = dict(outline=C('0A3A46'), dark=C('0C7C8C'), mid=C('14B4C4'),
               light=C('52E8DC'), tip=C('EAFFFA'))
    cv = _wing_base(pal)
    # golden rim + flame tongues at tips
    for i in range(101):
        pass
    for (fx, fy) in ((28, 8), (18, 14), (40, 12), (56, 20), (72, 32), (84, 44)):
        cv.halo(fx, fy, 3, C('FFD23F', 120))
        cv.petal(fx, fy - 2, 2.6, -math.pi / 2, C('FFD23F'), C('FFF2B0'))
        cv.px(fx, fy - 4, C('FFFFFF'))
    for (sx, sy) in ((66, 28), (36, 18), (50, 40)):
        cv.sparkle(sx, sy, C('BFF8F2'), C('FFFFFF'), 2)
    return _wing_out(cv.img)


def wings_sakura():
    pal = dict(outline=C('8C4A66'), dark=C('E878A8'), mid=C('F7A8C6'),
               light=C('FFD9E6'), tip=C('FFFFFF'))
    cv = _wing_base(pal)
    # blossoms at shoulder joint + drifting petals + gold sparkles
    cv.blossom(78, 50, 3.2, C('FFD3E2'), C('F79DBE'), C('FFD870'))
    cv.blossom(58, 34, 2.4, C('FFE1EB'), C('F79DBE'), C('FFD870'))
    cv.blossom(36, 18, 2.0, C('FFE1EB'), C('F79DBE'), C('FFD870'))
    for (px_, py_) in ((48, 44), (26, 26), (68, 22)):
        cv.petal(px_, py_, 2.2, 0.7, C('FFB1CB'), C('FFE1EB'))
    for (sx, sy) in ((44, 12), (70, 40), (20, 36)):
        cv.sparkle(sx, sy, C('FFE9A0'), C('FFFFFF'), 2)
    return _wing_out(cv.img)


def wings_naruto():
    pal = dict(outline=C('5A1A06'), dark=C('C8400A'), mid=C('F07A1E'),
               light=C('FFB060'), tip=C('FFF2B0'))
    cv = _wing_base(pal)
    for (fx, fy) in ((28, 8), (18, 14), (40, 12), (56, 20), (72, 32), (84, 44)):
        cv.halo(fx, fy, 3.5, C('FF7A1A', 140))
        cv.petal(fx, fy - 2, 2.8, -math.pi / 2, C('FFB060'), C('FFF2B0'))
    for (sx, sy) in ((66, 28), (36, 18), (50, 40)):
        cv.sparkle(sx, sy, C('FFD34A'), C('FFFFFF'), 2)
    return _wing_out(cv.img)


def wings_slayer():
    pal = dict(outline=C('3A0A04'), dark=C('A81A10'), mid=C('E8461A'),
               light=C('FFA020'), tip=C('FFF0A0'))
    cv = _wing_base(pal)
    for (fx, fy) in ((24, 10), (44, 14), (64, 26), (80, 40), (34, 30), (56, 44)):
        cv.halo(fx, fy, 4, C('FFB020', 130))
        cv.petal(fx, fy - 2, 3.0, -math.pi / 2, C('FF7A1A'), C('FFE080'))
    return _wing_out(cv.img)


def wings_db():
    pal = dict(outline=C('5A3A04'), dark=C('C88A0A'), mid=C('FFC83A'),
               light=C('FFE88A'), tip=C('FFFFFF'))
    cv = _wing_base(pal)
    bolts = [[(70, 46), (62, 38), (66, 34), (56, 26)], [(40, 30), (34, 22), (38, 19), (28, 10)]]
    for b in bolts:
        cv.bolt(b, C('39C8FF', 220), C('EAFBFF'))
    for (sx, sy) in ((78, 40), (44, 22), (30, 34)):
        cv.sparkle(sx, sy, C('FFF4B0'), C('FFFFFF'), 2)
    return _wing_out(cv.img)


WINGS = {
    'wings_naruto_chakra': wings_naruto,
    'wings_slayer_flame': wings_slayer,
    'wings_db_ki': wings_db,
    'wings_hxh_godspeed': wings_hxh,
    'wings_jjk_crimson': wings_jjk,
    'wings_op_phoenix': wings_op,
    'wings_sakura_petals': wings_sakura,
}


# ==================================================================== BANDANA EMBLEMS (64x64 atlas, plate 6..57 x 8..31)
PLATE = (6, 8, 57, 31)


def _anchor(cv):
    """Weißer Mittelpixel (32,32): wird von Teilen ohne UV gesampelt (Stoff-Ringe etc.)."""
    cv.px(32, 32, C('FFFFFF'))


def _plate_bg(cv, bg, border, stitches=None):
    x0, y0, x1, y1 = PLATE
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            on_edge = x in (x0, x1) or y in (y0, y1)
            c = border if on_edge else bg
            if stitches and not on_edge and (y == y0 + 2 or y == y1 - 2) and (x % 4 < 2):
                c = stitches
            cv.px(x, y, c)
    # corner screws
    for sx, sy in ((x0 + 2, y0 + 2), (x1 - 2, y0 + 2), (x0 + 2, y1 - 2), (x1 - 2, y1 - 2)):
        cv.px(sx, sy, C('FFD54F')); cv.px(sx + 1, sy, C('B98A3A'))


def emblem_hxh():
    cv = Cv(64, 64)
    _plate_bg(cv, C('0F3A22'), C('FFD54F'))
    # 4-point compass star (hunter badge)
    cx, cy = 32, 18
    star = [(cx, cy - 8), (cx + 2, cy - 2), (cx + 8, cy), (cx + 2, cy + 2),
            (cx, cy + 8), (cx - 2, cy + 2), (cx - 8, cy), (cx - 2, cy - 2)]
    cv.d.polygon(star, fill=C('F5FBE8'), outline=C('7EC8F8'))
    cv.disc(cx, cy, 1.6, C('FFD54F'))
    # fishing-hook motif below
    for (x, y) in ((28, 26), (29, 27), (30, 27), (31, 26), (31, 25)):
        cv.px(x, y, C('E8C878'))
    cv.px(27, 26, C('E8C878')); cv.px(27, 25, C('E8C878'))
    cv.px(26, 24, C('B98A3A'))
    cv.outline(C('0A2415'))
    _anchor(cv)
    return cv.img


def emblem_jjk():
    # Gojo-Blindfold-Stil: schwarzes Stoffband mit weissen Stichen + roter Fluch-Spirale
    cv = Cv(64, 64)
    _plate_bg(cv, C('17171B'), C('26262C'), stitches=C('E8E8E0'))
    # versilberte Schnalle oben
    for x in range(24, 41):
        for y in (10, 11):
            cv.px(x, y, C('9AA3B5'))
    cv.px(27, 10, C('6B7688')); cv.px(36, 11, C('6B7688'))
    # rote Fluch-Spirale
    cx, cy = 32, 20
    for s in range(46):
        t = s / 46.0
        a = t * 3.6 * math.pi
        rr = 1.3 + t * 5.5
        x, y = cx + math.cos(a) * rr, cy + math.sin(a) * rr
        cv.px(x, y, C('C8102E'))
        cv.px(x, y - 1, C('FF556E'))
    cv.disc(cx, cy, 1.3, C('FF556E'))
    cv.outline(C('08080C'))
    _anchor(cv)
    return cv.img


def emblem_op():
    cv = Cv(64, 64)
    _plate_bg(cv, C('C8102E'), C('7A0A1B'))
    # white round badge with skull + straw hat
    cv.disc(32, 19, 8.5, C('FFF8EC'))
    cv.disc(32, 19, 8.5, C('FFF8EC'))
    # skull
    cv.disc(32, 20, 4.2, C('20242C'))
    cv.d.rectangle([29, 23, 35, 26], fill=C('20242C'))
    cv.px(30, 19, C('FFF8EC')); cv.px(34, 19, C('FFF8EC'))
    cv.px(30, 24, C('FFF8EC')); cv.px(34, 24, C('FFF8EC'))
    # straw hat over skull
    cv.d.ellipse([25, 12, 39, 18], fill=C('E8C878'), outline=C('B98A3A'))
    cv.d.rectangle([28, 14, 36, 16], fill=C('E4342E'))
    # crossbones
    cv.line(25, 28, 39, 24, C('20242C'), 2)
    cv.line(25, 24, 39, 28, C('20242C'), 2)
    cv.outline(C('3E0A12'))
    _anchor(cv)
    return cv.img


def emblem_sakura():
    # Sakura x Ninja: silberne Metallplatte (Ninja-Stirnband) mit graviertem Sakura-Emblem
    cv = Cv(64, 64)
    x0, y0, x1, y1 = PLATE
    # gebürstetes Silber
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t = (y - y0) / max(1, y1 - y0)
            base = mix(C('EEF1F6'), C('C4CBD6'), t)
            if (x * 7 + y * 13) % 11 == 0:
                base = mix(base, C('F8FAFD'), 0.6)
            if (x * 5 + y * 3) % 13 == 0:
                base = mix(base, C('B2BAC8'), 0.4)
            cv.px(x, y, base)
    # dunkler Rand
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if x in (x0, x1) or y in (y0, y1):
                cv.px(x, y, C('7E8694'))
                if x in (x0, x1) and y in (y0, y1):
                    cv.px(x, y, C('9AA3B5'))
    # gravierte Sakura-Blüte (dunkle Gravur-Linien, kein Fill)
    cx, cy = 32, 19
    for i in range(5):
        a = 2 * math.pi * i / 5 - math.pi / 2
        px_, py_ = cx + math.cos(a) * 4.6, cy + math.sin(a) * 4.6
        cv.rot_ellipse(px_, py_, 2.9, 2.9, a, C('C4CBD6'), C('39404E'))
    cv.d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], outline=C('39404E'))
    cv.px(cx, cy, C('39404E'))
    # kleine Gravur-Petale seitlich
    for ex, ey, ea in ((19, 24, 0.8), (45, 24, 2.4)):
        cv.petal(ex, ey, 2.0, ea, C('C4CBD6'), C('39404E'))
    cv.outline(C('5E6672'))
    _anchor(cv)
    return cv.img


def emblem_naruto():
    # Blatt-Stirnband: blaues Tuch, Metallplatte mit eingraviertem Blatt-Wirbel
    cv = Cv(64, 64)
    x0, y0, x1, y1 = PLATE
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            t = (y - y0) / max(1, y1 - y0)
            base = mix(C('EEF1F6'), C('B8C0CE'), t)
            if (x * 7 + y * 13) % 11 == 0:
                base = mix(base, C('F8FAFD'), 0.6)
            cv.px(x, y, base)
            if x in (x0, x1) or y in (y0, y1):
                cv.px(x, y, C('6E7684'))
    cx, cy = 32, 19
    G = C('39404E')
    for s in range(40):
        t = s / 40.0
        a = -math.pi / 2 + t * 3.4 * math.pi
        r = 1 + t * 6
        cv.px(cx + math.cos(a) * r, cy + math.sin(a) * r * 0.9, G)
    cv.line(cx + 6, cy + 2, cx + 9, cy + 8, G)
    cv.line(cx + 6, cy + 2, cx + 1, cy + 9, G)
    cv.line(cx + 1, cy + 9, cx + 9, cy + 8, G)
    cv.line(cx - 4, cy - 6, cx + 6, cy - 8, G)
    for sx, sy in ((x0 + 2, y0 + 2), (x1 - 2, y0 + 2), (x0 + 2, y1 - 2), (x1 - 2, y1 - 2)):
        cv.px(sx, sy, C('8A93A6'))
    _anchor(cv)
    return cv.img


EMBLEMS = {
    'bandana_naruto': emblem_naruto,
    'bandana_hxh': emblem_hxh,
    'bandana_jjk': emblem_jjk,
    'bandana_op': emblem_op,
    'bandana_sakura': emblem_sakura,
}


# ==================================================================== SHOES (64x64 atlas, L at 4..29 x 8..23, R at 34..59 x 8..23)
def _shoe(cv, x0, y0, pal, mirror=False, motif=None):
    """26x16 Sneaker-Seitenansicht (Spitze rechts, bei mirror links), Pixel fuer Pixel gezeichnet."""
    from PIL import Image, ImageDraw
    W, H = 26, 16
    def mx(x):
        return x0 + (25 - (x - x0)) if mirror else x
    def put(lx, ly, col):
        if 0 <= lx < W and 0 <= ly < H:
            cv.px(mx(x0 + lx), y0 + ly, col)
    def mask(poly):
        m = Image.new('L', (W, H), 0)
        ImageDraw.Draw(m).polygon(poly, fill=255)
        return [(x, y) for y in range(H) for x in range(W) if m.getpixel((x, y))]
    out, body, toe, sole, strap = pal['outline'], pal['body'], pal['toe'], pal['sole'], pal['strap']
    light, dark = mix(body, C('FFFFFF'), 0.35), mix(body, out, 0.35)
    upper = mask([(1, 12), (1, 5), (3, 2), (10, 2), (12, 5), (18, 7), (23, 9), (25, 12)])
    for (x, y) in upper:
        col = body
        if y <= 3 or (y == 4 and x < 9): col = light
        if y >= 11: col = dark
        if x <= 4: col = toe                      # Fersenkappe
        if x >= 20 and y >= 8: col = toe          # Zehenkappe
        put(x, y, col)
    # Kragen (gepolsterter Rand)
    for x in range(3, 11): put(x, 2, mix(toe, out, 0.2))
    # Zunge
    for x, y in ((10, 3), (11, 3), (11, 4), (12, 4)): put(x, y, light)
    # Schnuersenkel: drei diagonale Paare
    for i in range(3):
        lx, ly = 11 + i * 3, 4 + i
        put(lx, ly, C('FFFFFF')); put(lx + 1, ly, strap); put(lx, ly + 1, strap)
    # Naht
    for x in range(5, 20): put(x, 10 if x < 14 else 9 + (x - 14) // 3, mix(body, out, 0.55))
    # Sohle: Zwischensohle hell + Laufsohle + leicht hochgezogene Spitze
    for x in range(0, 26):
        top = 12 - (1 if x >= 24 else 0)
        for y in range(top, 16):
            col = sole if y < 14 else mix(sole, out, 0.45)
            if y == top: col = mix(sole, C('FFFFFF'), 0.5)
            put(x, y, col)
    # Profil-Rillen
    for x in range(2, 24, 3): put(x, 15, out)
    # Kontur um alles
    mm = {}
    for y in range(H):
        for x in range(W):
            pass
    cv.outline(out)
    if motif:
        motif(cv, x0, y0, mx)


def _motif_hxh(cv, x0, y0, mx):
    cv.bolt([(mx(x0 + 10), y0 + 8), (mx(x0 + 13), y0 + 9), (mx(x0 + 11), y0 + 10), (mx(x0 + 15), y0 + 11)],
            C('2E74C8', 220), C('EAF6FF'))
    cv.px(mx(x0 + 6), y0 + 12, C('57E8FF')); cv.px(mx(x0 + 7), y0 + 12, C('57E8FF'))


def _motif_jjk(cv, x0, y0, mx):
    cv.px(mx(x0 + 12), y0 + 9, C('9B5CF0')); cv.px(mx(x0 + 13), y0 + 9, C('9B5CF0'))
    cv.px(mx(x0 + 13), y0 + 10, C('C9A0FF'))
    cv.px(mx(x0 + 6), y0 + 9, C('C8102E'))


def _motif_op(cv, x0, y0, mx):
    cv.px(mx(x0 + 9), y0 + 7, C('E4342E')); cv.px(mx(x0 + 10), y0 + 7, C('E4342E'))
    cv.px(mx(x0 + 10), y0 + 8, C('FFB0A8'))


def _motif_sakura(cv, x0, y0, mx):
    # Mini-Shuriken (Sakura x Ninja)
    cxm, cym = mx(x0 + 12), y0 + 8
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1),
                   (1, 1), (-1, -1), (1, -1), (-1, 1)):
        cv.px(cxm + dx, cym + dy, C('E878A8'))
    cv.px(cxm, cym, C('FFFFFF'))
    cv.petal(mx(x0 + 6), y0 + 12, 1.4, 0.6, C('FFB1CB'), None)


def _motif_naruto(cv, x0, y0, mx):
    for dx in range(3):
        cv.px(mx(x0 + 10 + dx), y0 + 8, C('F07A1E'))
    cv.px(mx(x0 + 11), y0 + 9, C('FFB060'))


def _motif_db(cv, x0, y0, mx):
    cv.px(mx(x0 + 11), y0 + 8, C('FF9A1E')); cv.px(mx(x0 + 12), y0 + 8, C('FF9A1E'))
    cv.px(mx(x0 + 11), y0 + 9, C('FF9A1E')); cv.px(mx(x0 + 12), y0 + 9, C('E21B1B'))


def _motif_slayer(cv, x0, y0, mx):
    for dx in range(0, 12, 3):
        cv.px(mx(x0 + 6 + dx), y0 + 9, C('2E7D5A'))
        cv.px(mx(x0 + 7 + dx), y0 + 9, C('1C1C24'))


SHOE_PALS = {
    'shoes_naruto': dict(outline=C('10183A'), body=C('2E4AA8'), toe=C('1F3F8C'),
                         sole=C('E8DCC0'), strap=C('1C2E5E'), motif=_motif_naruto),
    'shoes_db': dict(outline=C('0A1030'), body=C('1F3A8C'), toe=C('E8C030'),
                     sole=C('C8261A'), strap=C('E8C030'), motif=_motif_db),
    'shoes_slayer': dict(outline=C('2A2418'), body=C('F2F0E8'), toe=C('1C1C24'),
                         sole=C('C9A45E'), strap=C('2E7D5A'), motif=_motif_slayer),
    'shoes_hxh': dict(outline=C('10243A'), body=C('F2F6FA'), toe=C('2E74C8'),
                      sole=C('57E8FF'), strap=C('1E4E8C'), motif=_motif_hxh),
    'shoes_jjk': dict(outline=C('08080C'), body=C('1A1A22'), toe=C('26262E'),
                      sole=C('17101F'), strap=C('9B5CF0'), motif=_motif_jjk),
    'shoes_op': dict(outline=C('3E2408'), body=C('C89058'), toe=C('A8683C'),
                     sole=C('E4342E'), strap=C('8C5A2E'), motif=_motif_op),
    # Ninja-Tabi: dunkler Schuh mit rosa Sohle und Shuriken-Emblem
    'shoes_sakura': dict(outline=C('3A2536'), body=C('26243A'), toe=C('1C1A2E'),
                         sole=C('F7A8C6'), strap=C('F7A8C6'), motif=_motif_sakura),
}


def shoes(name):
    pal = SHOE_PALS[name]
    cv = Cv(64, 64)
    # Im Spiel: aeussere Seitenflaeche des linken Schuhs ry=+90 (nutzt rechte Atlas-Region),
    # des rechten Schuhs ry=-90 (linke Atlas-Region) -> Spitzen zeigen nach vorne
    _shoe(cv, 4, 8, pal, mirror=True, motif=pal['motif'])
    _shoe(cv, 34, 8, pal, mirror=False, motif=pal['motif'])
    # Deckendes Weiss als Hintergrund: Teile ohne UV sampeln den Mittelpixel (32,32)
    from PIL import Image
    bg = Image.new('RGBA', (64, 64), (255, 255, 255, 255))
    bg.alpha_composite(cv.img)
    return bg


# ==================================================================== PETS (64x64 sprites, 6 frames)
BOB = (0, -1, -2, -2, -1, 0)


def pet_hxh(f):
    """Nen-Frosch: green frog pup with orbiting aura sparks."""
    cv = Cv(64, 64)
    by = BOB[f]
    ph = f / 6.0
    squash = -1 if f in (1, 4) else 0
    cv.halo(32, 46, 10, C('6EDB3A', 40))
    # feet
    cv.rot_ellipse(26, 48 + by, 3.4, 2, 0, C('3E9A38'), C('2E7A28'))
    cv.rot_ellipse(38, 48 + by, 3.4, 2, 0, C('3E9A38'), C('2E7A28'))
    # body
    cv.rot_ellipse(32, 39 + by, 11, 8 + squash, 0, C('5BC24E'), C('2E7A28'))
    cv.rot_ellipse(32, 42 + by, 7.5, 4.4, 0, C('D6F2AC'))
    # eyes
    for ex in (26, 38):
        cv.disc(ex, 30 + by, 4, C('FFFFFF'))
        cv.d.ellipse([ex - 4, 26 + by, ex + 4, 34 + by], outline=C('2E7A28'))
        cv.disc(ex + (-0.8 if ex == 26 else 0.8), 31 + by, 2, C('1E3A1E'))
        cv.px(ex - 1, 29 + by, C('FFFFFF'))
    # cheeks + smile
    cv.px(24, 37 + by, C('F7A8C0')); cv.px(23, 37 + by, C('F7A8C0'))
    cv.px(40, 37 + by, C('F7A8C0')); cv.px(41, 37 + by, C('F7A8C0'))
    cv.px(30, 40 + by, C('2E7A28')); cv.px(31, 41 + by, C('2E7A28'))
    cv.px(32, 41 + by, C('2E7A28')); cv.px(33, 40 + by, C('2E7A28'))
    # orbitierende gold-weiße Nen-Aura (Jajanken-Fanart)
    for k in range(2):
        a = 2 * math.pi * (ph + k * 0.5)
        sx = 32 + math.cos(a) * 17
        sy = 38 + math.sin(a) * 11
        cv.sparkle(int(sx), int(sy), C('FFD858'), C('FFFCE8'), 2)
    return cv.img


def pet_jjk(f):
    """Goettlicher Hund: white wolf pup with cursed swirl."""
    cv = Cv(64, 64)
    by = BOB[f]
    ph = f / 6.0
    # cursed swirl beneath
    for k in range(3):
        a0 = 2 * math.pi * (ph + k / 3.0)
        for s in range(10):
            t = s / 10.0
            a = a0 + t * 2.0
            rr = 4 + t * 5
            cv.px(32 + math.cos(a) * rr, 52 + math.sin(a) * rr * 0.45,
                  C('9B5CF0', 190 - int(t * 120)))
    # tail (wag)
    wag = math.sin(2 * math.pi * ph) * 0.7
    cv.rot_ellipse(42 + wag * 2.5, 39 + by - wag * 1.5, 5.5, 2.6, -0.5 + wag, C('F2F4F8'), C('6B7688'))
    # body + head
    cv.rot_ellipse(32, 40 + by, 10.5, 7, 0, C('F2F4F8'), C('6B7688'))
    cv.rot_ellipse(32, 36.5 + by, 8.5, 4, 0, C('C9D2E0'))
    # ears
    ear_f = 1 if f in (2, 5) else 0
    for ex, s in ((27, -1), (37, 1)):
        pts = [(ex - 3 + ear_f * s, 26 + by), (ex + 3 + ear_f * s, 26 + by), (ex + ear_f * s, 20 + by)]
        cv.d.polygon(pts, fill=C('F2F4F8'), outline=C('6B7688'))
        cv.px(ex + ear_f * s, 22 + by, C('3A4254'))
        cv.px(ex + ear_f * s - s, 22 + by, C('3A4254'))
    cv.disc(32, 30 + by, 6.4, C('F2F4F8'))
    cv.rot_ellipse(32, 33 + by, 3.2, 2.2, 0, C('E8ECF4'))
    cv.disc(32, 32 + by, 1.2, C('2A3140'))
    # eyes (cyan glint)
    for ex in (29, 35):
        cv.px(ex, 30 + by, C('1E2430'))
        cv.px(ex, 29 + by, C('57E8FF'))
    # collar
    for x in range(28, 37):
        cv.px(x, 35 + by, C('C8102E'))
    # paws
    cv.rot_ellipse(27, 46 + by, 3, 1.8, 0, C('F2F4F8'), C('6B7688'))
    cv.rot_ellipse(37, 46 + by, 3, 1.8, 0, C('F2F4F8'), C('6B7688'))
    return cv.img


def pet_op(f):
    """Piraten-Rentier: plush reindeer with hat, waving hoof."""
    cv = Cv(64, 64)
    by = BOB[f]
    ph = f / 6.0
    # antlers (wiggle)
    aw = 1 if f in (1, 4) else 0
    for ax, s in ((28, -1), (36, 1)):
        cv.line(ax, 23 + by, ax + s * 1, 18 + by - aw, C('6E4826'), 1)
        cv.line(ax + s * 1, 20 + by - aw, ax + s * 3, 17 + by, C('6E4826'), 1)
        cv.line(ax + s * 1, 21 + by - aw, ax + s * 4, 19 + by, C('6E4826'), 1)
    # tail
    cv.disc(43, 42 + by, 2.2, C('C89A64'))
    # body
    cv.rot_ellipse(32, 41 + by, 9.5, 6.5, 0, C('B07A44'), C('6E4826'))
    cv.rot_ellipse(32, 44 + by, 6, 3, 0, C('E3B57C'))
    # hooves (right one waves on frames 2-4)
    cv.rot_ellipse(27, 47 + by, 2.8, 1.8, 0, C('6E4826'))
    if f in (2, 3, 4):
        cv.rot_ellipse(39, 40 + by, 2.4, 1.8, -0.8, C('B07A44'), C('6E4826'))
    else:
        cv.rot_ellipse(37, 47 + by, 2.8, 1.8, 0, C('6E4826'))
    # head
    cv.disc(32, 30 + by, 6.2, C('B07A44'))
    cv.rot_ellipse(32, 33 + by, 3.6, 2.6, 0, C('E3B57C'))
    cv.disc(32, 32.5 + by, 1.5, C('F77E9E'))
    # eyes
    for ex in (29, 35):
        cv.px(ex, 29 + by, C('2E2415'))
        cv.px(ex, 30 + by, C('2E2415'))
    cv.px(26, 33 + by, C('F7A8C0')); cv.px(38, 33 + by, C('F7A8C0'))
    # hat: blue brim + red cone + white pompom
    cv.d.rectangle([26, 24 + by, 38, 26 + by], fill=C('3E6ED8'), outline=C('2A4AA0'))
    hat = [(27, 24 + by), (37, 24 + by), (33, 15 + by), (31, 15 + by)]
    cv.d.polygon(hat, fill=C('E4342E'), outline=C('A8241E'))
    cv.disc(32, 14 + by, 1.8, C('FFFFFF'))
    cv.px(32, 25 + by, C('FFFFFF')); cv.px(33, 25 + by, C('FFFFFF'))
    # sparkles
    for k in range(2):
        a = 2 * math.pi * (ph + k * 0.5)
        cv.sparkle(int(32 + math.cos(a) * 16), int(34 + math.sin(a) * 10),
                   C('FFD23F'), C('FFF6D8'), 2)
    return cv.img


def pet_sakura(f):
    """Bluetenfuchs: sakura spirit fox with petal tail."""
    cv = Cv(64, 64)
    by = BOB[f]
    ph = f / 6.0
    sway = math.sin(2 * math.pi * ph)
    # orbiting petals + gold stars
    for k in range(3):
        a = 2 * math.pi * (ph + k / 3.0)
        sx = 32 + math.cos(a) * 18
        sy = 36 + math.sin(a) * 12
        if k == 2:
            cv.sparkle(int(sx), int(sy), C('FFE9A0'), C('FFFFFF'), 2)
        else:
            cv.petal(sx, sy, 2.0, a + math.pi / 2, C('FFB1CB'), C('FFE1EB'))
    # fluffy tail (3 segments, sway)
    t1 = (42 + sway, 40 + by)
    t2 = (47 + sway * 1.6, 34 + by)
    t3 = (51 + sway * 2.0, 28 + by - 1)
    cv.rot_ellipse(t1[0], t1[1], 5.0, 3.8, -0.4 + sway * 0.25, C('FFF6F8'), C('B86A8C'))
    cv.rot_ellipse(t2[0], t2[1], 4.6, 3.6, -0.6 + sway * 0.25, C('FFF6F8'), C('B86A8C'))
    cv.rot_ellipse(t3[0], t3[1], 4.0, 3.4, -0.8 + sway * 0.25, C('FFD9E6'), C('B86A8C'))
    cv.blossom(t3[0] + sway, t3[1] - 3, 1.4, C('F7A8C6'), C('E878A8'), C('FFD870'))
    # body + head
    cv.rot_ellipse(31, 41 + by, 9.5, 6, 0, C('FFF6F8'), C('B86A8C'))
    cv.rot_ellipse(31, 44 + by, 5.5, 2.6, 0, C('FFE1EB'))
    # ears
    ef = 1 if f in (2, 5) else 0
    for ex, s in ((27, -1), (35, 1)):
        pts = [(ex - 2.6 + ef * s, 26 + by), (ex + 2.6 + ef * s, 26 + by), (ex + ef * s, 20.5 + by)]
        cv.d.polygon(pts, fill=C('FFF6F8'), outline=C('B86A8C'))
        cv.px(ex + ef * s, 23 + by, C('F7A8C6'))
    cv.disc(31, 30 + by, 6.0, C('FFF6F8'))
    # muzzle + nose
    cv.rot_ellipse(31, 33 + by, 3.0, 2.0, 0, C('FFE1EB'))
    cv.px(31, 32 + by, C('C86A8C'))
    # happy closed eyes + blush
    for ex in (28, 34):
        cv.px(ex, 29 + by, C('8C4A66'))
        cv.px(ex + 1, 30 + by, C('8C4A66'))
        cv.px(ex - 1, 30 + by, C('8C4A66'))
    cv.px(25, 32 + by, C('F7B8CC')); cv.px(24, 32 + by, C('F7B8CC'))
    cv.px(37, 32 + by, C('F7B8CC')); cv.px(38, 32 + by, C('F7B8CC'))
    # paws
    cv.rot_ellipse(27, 46 + by, 2.6, 1.7, 0, C('FFF6F8'), C('B86A8C'))
    cv.rot_ellipse(35, 46 + by, 2.6, 1.7, 0, C('FFF6F8'), C('B86A8C'))
    return cv.img


PETS = {
    'pet_hxh_frog': pet_hxh,
    'pet_jjk_divinedog': pet_jjk,
    'pet_op_reindeer': pet_op,
    'pet_sakura_kitsune': pet_sakura,
}
