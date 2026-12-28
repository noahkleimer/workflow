"""Hüte und Haare."""
import math

import numpy as np

import kit
from paint import *


def strand(m, pts, w, t, mat, up=(0, 0, -1), n=5, bones=None):
    """Haarsträhne: läuft durch pts, wird zur Spitze hin schmal."""
    c = kit.catmull(pts, n)
    prof = [min(1.0, 0.80 + 0.8 * k / (n - 1)) * (1 - (k / (n - 1)) ** 1.7) + 0.03 for k in range(n)]
    m.loft(c, [(w * p / 2, t * p / 2) for p in prof], mat, sides=4, up=up, bones=bones)


def mannequin():
    m = kit.Model('mannequin', 'HEAD')
    skin, shirt, pants, shoe = '#E2B48F', '#5E7FA8', '#3A4260', '#2A2A33'
    s = solid(skin, 0.05, 0.02, 0.05)
    face = Pic(32, 32)
    face.rect(6, 15, 6, 5, '#FFFFFF').rect(20, 15, 6, 5, '#FFFFFF').rect(9, 15, 3, 5, '#3B5E8C').rect(20, 15, 3, 5, '#3B5E8C')
    face.rect(5, 12, 8, 2, '#4A3226').rect(19, 12, 8, 2, '#4A3226').rect(13, 25, 6, 1, '#A8694F').rect(15, 20, 2, 2, '#CF9C78')
    f = lambda x: np.where((face.arr()[..., 3:4] > 0), face.arr()[..., :3], s(x))
    hr = hair(['#2E1D14', '#4A3023', '#6B4733'], seed=3)
    top = lambda x: np.where((x.P[..., 1:2] < -6.2 + 0.5 * (rnd(x.i // 2, 0, 4) - 0.5)[..., None]), hr(x), s(x))
    side = lambda x: np.where((x.P[..., 1:2] < -4.2 + np.clip(x.P[..., 2:3], -4, 1) * -0.45), hr(x), s(x))
    m.box(-4, -8, -4, 8, 8, 8, {'n': lambda x: np.where((x.P[..., 1:2] < -6.4 + (rnd(x.i // 3, 0, 4) - 0.5)[..., None]), hr(x), f(x)), 's': hr, 'u': hr, 'e': side, 'w': side, 'd': s})
    m.bone('body', (0, 0, 0), attach='BODY').box(-4, 0, -2, 8, 12, 4, cloth(shirt, fold=0.03))
    for n, a, x in (('ra', 'RIGHT_ARM', -3), ('la', 'LEFT_ARM', -1)):
        m.bone(n, (0, 0, 0), attach=a).box(x, -2, -2, 4, 5, 4, cloth(shirt)).box(x, 3, -2, 4, 7, 4, s, skip='u')
    for n, a in (('rl', 'RIGHT_LEG'), ('ll', 'LEFT_LEG')):
        m.bone(n, (0, 0, 0), attach=a).box(-2, 0, -2, 4, 10, 4, cloth(pants)).box(-2, 10, -2, 4, 2, 4, solid(shoe), skip='u')
    m.build()


def hat_water():
    """Zurückgestrichene burgunderrote Mähne, Stirnmal, Karten-Ohrringe."""
    m = kit.Model('hat_water', 'HEAD', occluders=[kit.HEAD_BOX])
    cols = ['#17070B', '#351016', '#5C1A21', '#8E2F33']
    H = hair(cols, tip=['#4A1518', '#8C2A28', '#C24A3C'], tip_at=0.74, seed=5)
    cap = hair(cols, shine=0.4, seed=8)
    m.box(-4.65, -8.7, -4.0, 9.3, 5.4, 8.7, cap, skip='nd')
    m.box(-4.65, -3.3, 0.6, 9.3, 2.6, 4.1, cap, skip='nd')
    m.box(-4.65, -8.7, -4.64, 9.3, 1.3, 0.7, cap, skip='s')
    r = np.random.RandomState(11)

    def spike(root, nrm, sweep, L, w, lift=0.45):
        """Strähne aus der Kopfhaut: erst nach außen, dann in Strichrichtung, Spitze leicht versetzt."""
        root, nrm, sweep = (np.array(q, float) for q in (root, nrm, sweep))
        jit = r.uniform(-0.28, 0.28, 3)
        a = root - nrm * 0.5
        b = root + (nrm * 0.62 + sweep * 0.42 + jit * 0.3) * L * 0.5
        c = root + (nrm * lift + sweep * 0.92 + jit) * L
        strand(m, [a, b, c], w, w * 0.55, H, up=nrm, n=5)

    # Ansatz über der Stirn: Büschel nach oben und hinten, unterschiedlich lang
    for k, x in enumerate((-4.0, -2.7, -1.5, -0.3, 0.9, 2.2, 3.4, 4.2)):
        spike((x, -7.9, -4.3), (x * 0.05, -0.80, -0.60), (x * 0.07, -0.42, 0.90), (3.6, 4.9, 4.1, 5.6, 4.4, 5.2, 3.9, 3.4)[k], (1.9, 2.3, 1.8, 2.4, 2.0, 2.3, 1.9, 1.7)[k], 0.62)
    # Oberkopf
    for z in (-2.2, 0.2, 2.6):
        for x in (-3.9, -2.0, 0.0, 2.0, 3.9):
            spike((x + r.uniform(-0.5, 0.5), -8.5, z + r.uniform(-0.5, 0.5)), (x * 0.09, -1, 0.05), (x * 0.09, 0.02, 1), r.uniform(3.4, 5.6), r.uniform(1.9, 2.7), 0.5)
    # Hinterkopf: nach hinten unten auslaufend, unten im Nacken kürzer
    for y, L in ((-7.4, 4.8), (-5.2, 4.2), (-3.0, 3.4), (-1.4, 2.5)):
        for x in (-3.8, -1.9, 0.0, 1.9, 3.8):
            spike((x + r.uniform(-0.4, 0.4), y, 4.5), (x * 0.06, 0.0, 1), (x * 0.09, 0.86, 0.35), L * r.uniform(0.75, 1.2), r.uniform(1.8, 2.5), 0.42)
    # Seiten: über den Ohren nach hinten gestrichen
    for q in (-1, 1):
        for z, y in ((-3.6, -7.2), (-1.8, -6.9), (0.4, -6.8), (2.6, -6.6), (-2.9, -5.4), (-0.8, -4.9), (1.4, -4.6), (3.2, -4.0), (2.6, -2.2)):
            spike((q * 4.55, y, z), (q, -0.12, 0), (q * 0.12, 0.45, 0.85), r.uniform(2.6, 3.9), r.uniform(1.6, 2.2), 0.30)
    # Stirnmal
    p = Pic(14, 12)
    p.poly([(1, 10), (3, 4), (5, 6), (7, 1), (9, 5), (12, 2), (11, 8), (8, 11), (4, 11)], '#7E1F22').poly([(4, 9), (6, 6), (8, 5), (9, 8), (7, 10)], '#B2403A')
    m.sprite(p.arr(), (0.7, -7.0, -4.58), (2.6, 0, 0), (0, 2.0, 0))
    # Karten-Ohrringe (pendeln)
    card = Pic(16, 28)
    card.rect(0, 0, 16, 28, '#E9E2D0').rect(1, 1, 14, 26, '#FBF7EA').disc(8, 9, 4.6, '#C8302C').line([(1, 17), (5, 15.5), (10, 18), (15, 16)], '#2F6F5E', 1.3).line([(1, 21), (5, 19.5), (10, 22), (15, 20)], '#2F6F5E', 1.3).line([(1, 25), (5, 23.5), (10, 26), (15, 24)], '#2B2B33', 1.1)
    for s, n in ((1, 'ear_l'), (-1, 'ear_r')):
        m.bone(n, (s * 4.85, -2.6, -0.4))
        m.ball((s * 4.85, -2.35, -0.4), 0.34, solid('#B02A2A'), n=6, rings=4)
        m.box(s * 4.85 - 0.12, -2.1, -1.4, 0.24, 3.4, 2.0, {'e': pic_mat(card.arr()), 'w': pic_mat(card.arr()), '*': solid('#D8CFB8')})
    m.build()


if __name__ == '__main__':
    import sys
    for f in sys.argv[1:] or ('mannequin', 'hat_water'):
        globals()[f]()
