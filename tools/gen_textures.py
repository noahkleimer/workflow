#!/usr/bin/env python3
"""Erzeugt die Pixel-Art-Texturen der drei Bundles.

Capes: 40x64 (oben = Teil A, unten = Teil B, je 4 px pro Blockeinheit).
Flügel: Atlas 128x128, das Flügel-Sprite liegt im Bereich 96x64 links oben (rechte Seite wird gespiegelt).
Ausführen: python3 tools/gen_textures.py
"""
import math
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "levoracosmetics", "textures")


def rgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def put(px, x, y, col, w, h):
    if 0 <= x < w and 0 <= y < h:
        px[x, y] = col + (255,)


def disk(px, cx, cy, r, col, w, h):
    for y in range(int(cy - r) - 1, int(cy + r) + 2):
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                put(px, x, y, col, w, h)


def cape(name, top, bottom, motif):
    W, H = 40, 64
    im = Image.new("RGBA", (W, H))
    px = im.load()
    for y in range(H):
        for x in range(W):
            px[x, y] = mix(top, bottom, y / (H - 1)) + (255,)
    motif(px, W, H)
    im.save(os.path.join(OUT, name + ".png"))


def op_motif(px, W, H):
    red, cream, gold = rgb(0xD62828), rgb(0xF5F0E1), rgb(0xE9C46A)
    # Streifen im unteren Teil
    for y in range(32, H):
        for x in range(W):
            if ((x + y) // 4) % 4 == 0:
                put(px, x, y, red, W, H)
    # Emblem: Strohhut mit rotem Band auf cremefarbenem Kreis
    disk(px, 20, 16, 8, cream, W, H)
    disk(px, 20, 16, 6, rgb(0x1B3A6B), W, H)
    disk(px, 20, 15, 3.2, gold, W, H)
    for x in range(14, 27):
        put(px, x, 13, red, W, H)


def jjk_motif(px, W, H):
    purple, light, ink = rgb(0xB388FF), rgb(0xE8DDFF), rgb(0x2B1B4A)
    # dezente Risse im Hintergrund
    for y in range(H):
        for x in range(W):
            if (x * 3 + y * 5) % 17 == 0:
                put(px, x, y, ink, W, H)
    # Siegel: Raute mit Innenpunkt
    for y in range(H // 2):
        for x in range(W):
            d = abs(x - 20) + abs(y - 16)
            if d in (9, 10):
                put(px, x, y, purple, W, H)
    disk(px, 20, 16, 2, light, W, H)
    # Talisman-Streifen unten
    for cx in (7, 31):
        for y in range(40, 54):
            for x in range(cx - 2, cx + 3):
                put(px, x, y, light, W, H)
        for y in range(42, 52):
            put(px, cx, y, ink, W, H)


def hxh_motif(px, W, H):
    gold, green, dark = rgb(0xF2D16B), rgb(0x3BCB6A), rgb(0x0E2A16)
    # Kompassrose
    for y in range(H // 2):
        for x in range(W):
            dx, dy = x - 20, y - 16
            star = (abs(dx) <= 1 and abs(dy) <= 9) or (abs(dy) <= 1 and abs(dx) <= 9) \
                or (abs(dx) == abs(dy) and abs(dx) <= 5)
            if star:
                put(px, x, y, gold, W, H)
            if abs(math.hypot(dx, dy) - 11) < 0.7:
                put(px, x, y, green, W, H)
    # gestrichelte Linien unten
    for y in (38, 46, 54):
        for x in range(W):
            if (x // 3) % 2 == 0:
                put(px, x, y, green, W, H)
            else:
                put(px, x, y, dark, W, H)


def wings(name, base_c, tip_c, glow_c):
    atlas = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    px = atlas.load()
    bx, by = 6.0, 60.0
    edge = rgb(0xFFFFFF) if name != "hxh_wings" else rgb(0xF2D16B)
    for i in range(4, -1, -1):  # hinten zuerst
        ang = math.radians(-80 + i * 17)
        L = 56 - i * 5
        W = 8.5 - i * 0.6
        dx, dy = math.cos(ang), math.sin(ang)
        nx, ny = -dy, dx
        for y in range(64):
            for x in range(96):
                rx, ry = x + 0.5 - bx, y + 0.5 - by
                u = rx * dx + ry * dy
                v = rx * nx + ry * ny
                if 0 <= u <= L:
                    half = W * max(0.0, math.sin(math.pi * (u / L) ** 0.75)) ** 0.6
                    if abs(v) <= half:
                        col = mix(base_c, tip_c, u / L)
                        if abs(v) >= half - 0.9:
                            col = mix(col, edge, 0.7)
                        elif abs(v) < 0.6:
                            col = mix(col, (0, 0, 0), 0.25)
                        px[x, y] = col + (255,)
    # Leuchtpunkte
    seed = sum(ord(c) for c in name)
    for k in range(40):
        seed = (seed * 1103515245 + 12345) & 0x7FFFFFFF
        x, y = seed % 96, (seed // 96) % 64
        if px[x, y][3] == 255:
            px[x, y] = glow_c + (255,)
    atlas.save(os.path.join(OUT, name + ".png"))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    cape("op_cape", rgb(0x1B3A6B), rgb(0x0B1E3C), op_motif)
    cape("jjk_cape", rgb(0x2B1B4A), rgb(0x0A0612), jjk_motif)
    cape("hxh_cape", rgb(0x1E5631), rgb(0x0A2414), hxh_motif)
    wings("op_wings", rgb(0x2E86DE), rgb(0xBFE6FF), rgb(0xFFFFFF))
    wings("jjk_wings", rgb(0x2B1B4A), rgb(0xA55EEA), rgb(0x7EE8FA))
    wings("hxh_wings", rgb(0x1B5E20), rgb(0x9CCC65), rgb(0xF2D16B))
    print("Texturen geschrieben nach", os.path.abspath(OUT))
