"""Capes: Stofftextur (links Motiv, rechts Futter, 160 x 128) und Kragen-Modell."""
import math
import os

import numpy as np
from PIL import Image

import kit
from paint import *

TWO = 2 * math.pi


def fabric(a, seed=0, fold=0.05):
    """Webstruktur und weiche Längsschatten auf ein fertiges Bild (h, w, 3)."""
    h, w = a.shape[:2]
    j, i = np.mgrid[0:h, 0:w]
    k = 1 - ((i + j) % 3 == 0) * 0.045 + (rnd(i, j, seed) - 0.5) * 0.05
    k = k + np.sin(i / w * TWO * 2.5 + j * 0.012) * fold - (j / h) * 0.05
    return np.clip(a * k[..., None], 0, 255)


def save(id, fronts, lining):
    d = os.path.join(kit.ASSETS, 'textures', 'cosmetic')
    os.makedirs(d, exist_ok=True)
    for f, a in enumerate(fronts):
        im = np.dstack([np.hstack([a[..., :3], lining[..., :3]]), np.full((128, 160), 255.0)])
        n = f'{id}_cloth' + (f'_{f}' if len(fronts) > 1 else '')
        Image.fromarray(im.astype(np.uint8), 'RGBA').save(os.path.join(d, n + '.png'), optimize=True)


def checker(c0, c1, n=8):
    j, i = np.mgrid[0:128, 0:80]
    k = ((i // (80 // n) + j // (80 // n)) % 2)[..., None]
    return fabric(rgb(c0) * (1 - k) + rgb(c1) * k, 3)


def cape_water():
    N, WL = 8, 42.0
    rows = [(50, 8, '#1A4C8C', '#5FA6D8'), (66, 9, '#2F7BBB', '#9BD0EC'), (82, 9, '#143F78', '#4E97CE'),
            (98, 10, '#3A8AC6', '#B4DDF1'), (114, 10, '#0F3166', '#4389C4'), (129, 8, '#2A70B0', '#8CC6E6')]
    r = np.random.RandomState(2)
    spray = [(r.uniform(-6, 7), r.uniform(-9, -2), r.uniform(0.45, 1.0)) for _ in range(9)]
    fronts = []
    for f in range(N):
        p = Pic(80, 128, 5)
        for y in range(128):
            p.rect(0, y, 80, 1, ramp(['#0A1733', '#10294F', '#1B4A80'], np.array(y / 70.0)))
        p.disc(55, 25, 13.5, '#16335F').disc(55, 25, 11.5, '#F4EBD2').disc(52, 22, 3, '#E6D8B4').disc(59, 29, 2, '#E6D8B4')
        for y, x0, x1 in ((19, 34, 58), (24, 40, 76), (30, 28, 52)):      # Wolkenbänder
            o = math.sin(TWO * f / N + y) * 1.2
            p.line([(x0 + o, y), (x1 + o, y)], '#0D2247', 2.6).line([(x0 + 3 + o, y - 0.4), (x1 - 4 + o, y - 0.4)], '#C9DDEB', 0.8)
        for k, (y0, A, c, hi) in enumerate(rows):
            ph = TWO * f / N * (1 if k % 2 else -1) + k * 2.1
            Y = lambda x: y0 - A * (1 - 1.7 * abs(math.sin((TWO * x / WL + ph) / 2)) ** 0.85)
            xs = np.arange(-3, 84, 0.5)
            p.poly([(x, Y(x)) for x in xs] + [(84, 134), (-3, 134)], c)
            for q, (o, w) in enumerate(((3.6, 1.3), (6.6, 1.0), (9.8, 0.8), (13.2, 0.7))):
                p.line([(x, Y(x) + o) for x in xs], ramp([c, hi], np.array(0.85 - q * 0.2)), w, round_=False)
            p.line([(x, Y(x) + 1.2) for x in xs], '#0B2148', 1.0, round_=False)
            p.line([(x, Y(x)) for x in xs], '#F3FAFD', 1.9, round_=False)
            for n in range(-1, 4):                                       # Schaumkrallen auf den Kämmen
                x = (n * TWO - ph) / TWO * WL
                x = (x + 21) % (WL * 3) - 21
                y = y0 - A
                for a, b, s in ((-6.5, 5.6, 1.0), (-4.6, 2.6, 1.2), (-2.4, 0.6, 1.5), (0.4, -0.6, 1.9), (3.0, 1.2, 1.4), (5.2, 3.8, 1.0)):
                    p.disc(x + a, y + b, s + 0.55, '#0B2148')
                for a, b, s in ((-6.5, 5.6, 1.0), (-4.6, 2.6, 1.2), (-2.4, 0.6, 1.5), (0.4, -0.6, 1.9), (3.0, 1.2, 1.4), (5.2, 3.8, 1.0)):
                    p.disc(x + a, y + b, s, '#F6FBFE')
                    p.line([(x + a, y + b), (x + a - 1.8, y + b + 2.3)], '#F6FBFE', 0.8)
                for a, b, s in spray:
                    p.disc(x + a, y + b - 0.6 * math.sin(TWO * f / N + a), s, '#E6F4FB')
        for x in (0, 78.4):
            p.rect(x, 0, 1.6, 128, '#E8F3F9')
        p.rect(0, 125.6, 80, 2.4, '#E8F3F9').rect(1.6, 124.6, 76.8, 1, '#0B2148')
        fronts.append(fabric(p.arr(False)[..., :3]))
    save('cape_water', fronts, checker('#1E7355', '#15181C'))

    m = kit.Model('cape_water', 'BODY', occluders=[kit.BODY_BOX, kit.HEAD_BOX])
    path = [(-3.5, 0.7, -2.55), (-4.15, -0.25, -1.3), (-4.1, -0.55, 0.9), (-2.7, -0.5, 2.75), (0, -0.45, 3.05),
            (2.7, -0.5, 2.75), (4.1, -0.55, 0.9), (4.15, -0.25, -1.3), (3.5, 0.7, -2.55)]
    col = kit.catmull(path, 17)
    m.loft(col, [(0.34, 0.85)] * 17, over(cloth('#1B4F8F', 0.07), lambda d, x, S: d.rectangle([0, 0, x.w * S, S - 1], fill=(233, 243, 249, 255))), up=(0, -1, 0), caps='01')
    braid = lambda x: np.where((((x.i + x.j) // 2) % 2)[..., None] == 0, rgb('#F1F6FA'), rgb('#2F7BBB')) * (0.9 + 0.1 * np.cos(x.u * TWO))[..., None]
    m.loft(kit.catmull([(-3.5, 0.9, -2.75), (-1.8, 1.75, -2.95), (0, 2.05, -3.0), (1.8, 1.75, -2.95), (3.5, 0.9, -2.75)], 11), [0.3] * 11, braid, sides=6)
    for s, n in ((-1, 'tassel_r'), (1, 'tassel_l')):
        m.bone(n, (s * 0.55, 2.1, -3.0))
        m.loft([(s * 0.55, 2.0, -3.0), (s * 0.7, 3.4, -3.0)], [0.2, 0.2], braid, sides=6)
        m.loft([(s * 0.7, 3.3, -3.0), (s * 0.72, 3.9, -3.0), (s * 0.78, 5.0, -3.0)], [0.34, 0.42, 0.55], hair(['#C9DCE8', '#EAF3F8', '#FFFFFF']), sides=6, caps='1')
    m.on('root').ball((0, 2.1, -3.05), (0.75, 0.62, 0.5), braid, n=8, rings=5)
    m.build()


if __name__ == '__main__':
    cape_water()
