"""Ketten und Flügel."""
import math
import sys

import numpy as np

import kit
from cloaks import TWO
from paint import *

BRAID = lambda x: np.where((((x.i + x.j) // 2) % 2)[..., None] == 0, rgb('#F1F6FA'), rgb('#2F7BBB')) * (0.88 + 0.12 * np.cos(x.u * TWO))[..., None]


def chain_water():
    """Schwertstichblatt mit Goldrand an geflochtener Kordel."""
    m = kit.Model('chain_water', 'BODY', occluders=[kit.BODY_BOX])
    half = [(0, -0.35, 2.55), (2.7, -0.4, 2.25), (3.45, -0.45, 0.2), (3.15, 0.0, -2.2), (2.1, 1.7, -2.72), (0, 3.0, -2.85)]
    m.loft(kit.catmull(half + [(-x, y, z) for x, y, z in half[-2::-1]], 27), [0.27] * 27, BRAID, sides=6)
    m.bone('pend', (0, 2.9, -2.9))
    p = Pic(28, 28)
    p.disc(14, 14, 13.8, '#8A5A16').disc(14, 14, 13.2, '#F2C652').disc(14, 14, 11.6, '#9A6A1E').disc(14, 14, 11.0, '#23262E')
    for a in range(4):
        q = a * math.pi / 2 + 0.5
        cx, cy = 14 + math.cos(q) * 6.9, 14 + math.sin(q) * 6.9
        p.disc(cx, cy, 3.3, '#4A505E').disc(cx, cy, 2.5, '#2F7BBB').disc(cx + 0.7, cy + 0.6, 1.6, '#143F78').disc(cx - 0.8, cy - 0.9, 0.8, '#E8F6FD')
    p.disc(14, 14, 3.6, '#F2C652').poly([(14, 10.6), (15.7, 14), (14, 17.4), (12.3, 14)], '#101218')
    p.arc(14, 14, 12.4, 200, 290, '#FFF2BE', 0.9)
    m.sprite(p.arr(), (-2.3, 3.2, -3.1), (4.6, 0, 0), (0, 4.6, 0), depth=0.55)
    m.ball((0, 3.0, -3.0), 0.55, metal(['#7A4E12', '#C98F2A', '#FFE28A']), n=8, rings=5)
    m.bone('tassel', (0, 7.7, -3.1), 'pend')
    m.loft([(0, 7.6, -3.1), (0, 8.2, -3.1), (0, 10.2, -3.1)], [0.35, 0.42, 0.62], hair(['#1B4F8F', '#3E94D0', '#BFE4F5']), sides=6, caps='1')
    m.build()


def wings_water():
    """Vier Wasserzungen je Seite, die sich am Ende zur Welle einrollen; Wasser fließt sichtbar nach außen."""
    m = kit.Model('wings_water', 'BODY', frames=8, fps=12, occluders=[kit.BODY_BOX])

    @anim
    def water(x):
        a = np.ones((x.h, x.w))
        for s in (0, 2):
            k = x.side == s
            i0, i1 = x.i[k].min(), x.i[k].max() + 1
            l = (x.i - i0 + 0.5) / (i1 - i0)
            a = np.where(k, l if s == 0 else 1 - l, a)
        fl = x.v * x.L * 0.13 - x.ph * 1.0
        wob = 0.035 * np.sin(fl * TWO) + 0.02 * np.sin(fl * 2 * TWO + 1)
        c = ramp(['#0C2C60', '#17569C', '#2F86C8', '#6FC0E6'], a * 0.9 + wob)
        ln = (a * 4.6 + 0.22 * np.sin(fl * TWO + a * 2)) % 1.0
        c = np.where((ln < 0.16)[..., None], c * 0.45 + rgb('#D9F1FB') * 0.55, c)
        c = np.where((ln > 0.90)[..., None], c * 0.62, c)
        foam = a > 0.83 + wob * 1.6
        c = np.where(foam[..., None], rgb('#F4FBFE'), c)
        return np.where((a < 0.07)[..., None], rgb('#0B2148'), c)

    T = [[(0.9, 2.2, 2.7), (6, -4.2, 4.2), (12, -10, 4.8), (17.6, -12.4, 4.2), (21.0, -9.6, 3.5), (19.8, -6.8, 3.2), (17.6, -7.6, 3.2)],
         [(0.9, 3.2, 2.9), (7, -0.4, 4.6), (13, -3.8, 5.0), (18, -3.8, 4.4), (20.4, -0.9, 3.7), (18.7, 1.4, 3.4), (16.8, 0.2, 3.4)],
         [(0.9, 4.4, 2.9), (6.5, 3.4, 4.5), (12, 1.9, 4.8), (16.0, 3.0, 4.2), (17.0, 5.8, 3.6), (15.0, 7.0, 3.4), (13.6, 5.6, 3.4)],
         [(0.9, 5.6, 2.8), (5, 6.8, 4.1), (9, 7.0, 4.4), (12.0, 8.8, 3.9), (11.8, 11.4, 3.5), (9.8, 11.4, 3.4), (9.2, 10.0, 3.4)]]
    names = []
    foamy = solid('#F4FBFE', 0.05, 0.03, 0.05)
    n = 17
    for i, pts in enumerate(T):
        c = kit.catmull(pts, n)
        k1, k2 = 6, 11
        for nm, k, par in ((f'L_a{i}', 0, None), (f'L_b{i}', k1, f'L_a{i}'), (f'L_c{i}', k2, f'L_b{i}')):
            m.bone(nm, c[k], par)
            names.append(nm)
        w = (3.7, 3.4, 2.8, 2.2)[i]
        prof = [w * (0.14 + 0.86 * math.sin(math.pi * min(1, (q / (n - 1)) ** 1.12)) ** 1.25) for q in range(n)]
        m.loft(c, [(a, 0.32) for a in prof], water, up=(0, 0, -1), bones=[f'L_{"a" if q < k1 else "b" if q < k2 else "c"}{i}' for q in range(n)], caps='01', cap_mat=foamy)
        for q in range(7, 16):      # Schaumkrallen: spitz, nach außen und in Laufrichtung gebogen
            t = kit.norm(c[q] - c[q - 1])
            o = np.cross((0, 0, -1), t)
            b = c[q] + o * prof[q] * 0.82
            L = (1.5 + 0.9 * math.sin(math.pi * (q - 6) / 10)) * (1.0 if q % 2 else 0.68) * (1.15 - i * 0.12)
            m.on(f'L_{"b" if q < k2 else "c"}{i}').loft([b, b + (o * 0.62 + t * 0.35) * L, b + (o * 0.72 + t * 1.15) * L], [(0.62, 0.36), (0.46, 0.27), (0.03, 0.03)], foamy, up=(0, 0, -1))
    m.mirror(names, 'L_', 'R_')
    m.build()


if __name__ == '__main__':
    for f in sys.argv[1:] or ('chain_water', 'wings_water'):
        globals()[f]()
