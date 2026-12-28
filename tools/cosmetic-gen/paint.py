"""Materialien: Funktionen Ctx -> (h, w, 3|4) in 0..255. Sie kennen die 3D-Position jedes Texels, dadurch
laufen Maserung, Verläufe und Muster sauber über Kanten hinweg."""
import math

import numpy as np
from PIL import Image, ImageDraw

SS = 4      # Supersampling für gezeichnete Bilder


# ------------------------------------------------------------------ Farben und Rauschen
def rgb(h):
    if isinstance(h, str):
        h = h.lstrip('#')
        return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], np.float64)
    return np.asarray(h, np.float64)


def ramp(cols, t):
    """Farbverlauf durch mehrere Stützfarben (dunkel -> hell), t in 0..1."""
    c = np.array([rgb(x) for x in cols])
    t = np.clip(t, 0, 1) * (len(c) - 1)
    i = np.clip(t.astype(int), 0, len(c) - 2)
    f = (t - i)[..., None]
    return c[i] * (1 - f) + c[i + 1] * f


def steps(t, n, i=None, j=None):
    """In n Stufen teilen, auf Wunsch mit feinem Schachbrett-Dithering (Pixel-Art)."""
    if i is not None:
        bay = np.array([[0, 2], [3, 1]]) / 4.0 + 0.125
        t = t + (bay[j % 2, i % 2] - 0.5) / n * 0.7
    return np.clip(np.floor(t * n) / (n - 1), 0, 1)


def _h(a, b, c=0, seed=0):
    a, b, c = (np.asarray(v).astype(np.int64) for v in (a, b, c))
    x = (a * 374761393 + b * 668265263 + c * 2147483647 + seed * 1274126177) & 0xFFFFFFFF
    x = ((x ^ (x >> 13)) * 1274126177) & 0xFFFFFFFF
    x = ((x ^ (x >> 16)) * 2246822519) & 0xFFFFFFFF
    return ((x ^ (x >> 15)) & 0xFFFFFF) / float(0xFFFFFF)


def rnd(i, j, seed=0):
    return _h(i, j, 0, seed)


def vnoise(P, freq, seed=0):
    """Weiches 3D-Rauschen 0..1 an Position P (Pixel)."""
    q = np.asarray(P) * freq + 1000.0
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    r = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[..., 0] if dx else 1 - f[..., 0]) * (f[..., 1] if dy else 1 - f[..., 1]) \
                    * (f[..., 2] if dz else 1 - f[..., 2])
                r = r + w * _h(i[..., 0] + dx, i[..., 1] + dy, i[..., 2] + dz, seed)
    return r


def fbm(P, freq, seed=0, oct=3):
    s, a, n = 0, 1.0, 0
    for k in range(oct):
        s = s + vnoise(P, freq * 2 ** k, seed + k * 17) * a
        n += a
        a *= 0.5
    return s / n


def bevel(x, k=0.12):
    """Kanten von Quaderflächen: oben/links heller, unten/rechts dunkler."""
    b = np.zeros((x.h, x.w))
    if x.face in 'nsewud' and k:
        if x.h > 2:
            b[0] += k
            b[-1] -= k
        if x.w > 2:
            b[:, 0] += k * 0.5
            b[:, -1] -= k * 0.5
    return b


def lift(c, k):
    return np.clip(rgb(c) * k, 0, 255)


# ------------------------------------------------------------------ Grundmaterialien
def flat(c):
    c = rgb(c)
    return lambda x: np.broadcast_to(c, (x.h, x.w, 3)).copy()


def solid(c, var=0.07, grain=0.04, edge=0.12, vg=0.0, freq=0.45, seed=0):
    """Einfarbige Fläche, aber lebendig: leichte Flecken, Korn, Kantenlicht, Verlauf nach unten (vg)."""
    c = rgb(c)

    def f(x):
        k = 1 + (vnoise(x.P, freq, seed) - 0.5) * 2 * var + (rnd(x.i, x.j, seed + 7) - 0.5) * 2 * grain
        k = k + bevel(x, edge) + vg * (0.5 - x.v)
        return c * k[..., None]
    return f


def grad(cols, axis='v', var=0.04, grain=0.03, edge=0.08, lo=None, hi=None, n=0, seed=0):
    """Verlauf entlang der Fläche ('v'/'u') oder einer Achse im Raum ('x','y','z' von lo bis hi)."""
    def f(x):
        if axis in 'uv':
            t = x.v if axis == 'v' else x.u
        else:
            t = (x.P[..., 'xyz'.index(axis)] - lo) / (hi - lo)
        t = t + (vnoise(x.P, 0.8, seed) - 0.5) * 0.12
        if n:
            t = steps(np.clip(t, 0, 0.999), n, x.i, x.j)
        k = 1 + (vnoise(x.P, 0.5, seed + 3) - 0.5) * 2 * var + (rnd(x.i, x.j, seed + 7) - 0.5) * 2 * grain + bevel(x, edge)
        return ramp(cols, t) * k[..., None]
    return f


def hair(cols, tip=None, tip_at=0.62, shine=0.38, shine_w=0.13, streak=0.22, seed=0):
    """Haarsträhne (Loft): Längsstreifen, dunkle Wurzel, Glanzband, auf Wunsch andersfarbige Spitze."""
    def f(x):
        col = x.i + x.side * 31 if x.side is not None else x.i
        s = rnd(col, 0, seed) - 0.5
        s2 = rnd(col // 2, 1, seed + 5) - 0.5
        wob = (rnd(col, 2, seed + 9) - 0.5) * 0.10
        v = x.v + wob
        t = 0.30 + 0.34 * np.clip(v / 0.30, 0, 1) + s * streak + s2 * streak * 0.8
        t = t + 0.42 * np.exp(-((v - shine) / shine_w) ** 2) * (0.6 + s)
        t = t - 0.12 * np.clip((v - 0.75) / 0.25, 0, 1)
        c = ramp(cols, t)
        if tip is not None:
            k = np.clip((v - tip_at + s * 0.18) / 0.14, 0, 1)[..., None]
            c = c * (1 - k) + ramp(tip, t + 0.1) * k
        return c
    return f


def fur(cols, length=5, contrast=0.55, seed=0, axis='v', belly=None, belly_y=None):
    """Fell: kurze versetzte Haarbüschel, Spitzen heller."""
    def f(x):
        a, b = (x.i, x.j) if axis == 'v' else (x.j, x.i)
        off = (rnd(a, 0, seed) * length).astype(int)
        cell = (b + off) // length
        frac = ((b + off) % length) / max(1, length - 1)
        r = rnd(a, cell, seed + 3)
        r2 = rnd(a // 2, cell, seed + 4)
        t = 0.45 + (r - 0.5) * contrast + (r2 - 0.5) * contrast * 0.6 + (frac - 0.5) * 0.30
        t = t + (vnoise(x.P, 0.35, seed + 11) - 0.5) * 0.45
        c = ramp(cols, t)
        if belly is not None:
            k = np.clip((x.P[..., 1] - belly_y + (r - 0.5) * 1.2) / 0.8, 0, 1)[..., None]
            c = c * (1 - k) + ramp(belly, t) * k
        return c
    return f


def metal(cols, n=0, scratch=0.05, edge=0.22, seed=0, bands=None, rough=0.10):
    """Metall: gebackene Spiegelung (Bänder), feine Kratzer, blanke Kanten."""
    def f(x):
        if x.face == 'side' and x.side is not None:        # rund: Glanz läuft um den Körper
            t = 0.5 + 0.34 * np.cos((x.u - 0.12) * 2 * math.pi) + 0.20 * np.cos((x.u - 0.3) * 6 * math.pi)
        else:
            d = (x.u * 0.75 + x.v * 0.65)
            t = 0.52 + 0.20 * np.cos(d * 5.2 + 0.6) + 0.13 * (0.5 - x.v)
        if bands is not None:
            t = t + bands(x)
        t = t + (vnoise(x.P, 0.7, seed) - 0.5) * 2 * rough + (rnd(x.i, x.j, seed + 1) - 0.5) * scratch
        t = t + bevel(x, edge)
        if n:
            t = steps(np.clip(t, 0, 0.999), n, x.i, x.j)
        return ramp(cols, t)
    return f


def wood(cols, freq=1.3, axis='y', seed=0, edge=0.12):
    """Holz: Maserung entlang einer Achse mit Wellen und Ästen."""
    ax = 'xyz'.index(axis)

    def f(x):
        q = x.P.copy()
        q[..., ax] *= 0.12
        g = fbm(q, freq, seed)
        t = 0.5 + 0.5 * np.sin(g * 26) * 0.55 + (rnd(x.i, x.j, seed) - 0.5) * 0.10
        return ramp(cols, t * 0.8 + 0.1 + bevel(x, edge))
    return f


def leather(c, seed=0, edge=0.14):
    c = rgb(c)

    def f(x):
        n = vnoise(x.P, 2.6, seed)
        cr = np.abs(vnoise(x.P, 1.1, seed + 5) - 0.5)
        k = 0.92 + n * 0.20 - (cr < 0.035) * 0.16 + (rnd(x.i, x.j, seed) - 0.5) * 0.06 + bevel(x, edge)
        return c * k[..., None]
    return f


def cloth(c, weave=0.05, seed=0, edge=0.10, fold=0.0):
    c = rgb(c)

    def f(x):
        tw = ((x.i + x.j) % 3 == 0) * weave
        k = 1 - tw + (vnoise(x.P, 0.5, seed) - 0.5) * 0.12 + bevel(x, edge)
        if fold:
            k = k + np.sin(x.u * x.W * 2.2 + vnoise(x.P, 0.4, seed) * 4) * fold
        return c * k[..., None]
    return f


# ------------------------------------------------------------------ Kombinieren
def mul(mat, fn):
    """Material mit einer Helligkeits-Funktion multiplizieren."""
    def f(x):
        a = np.array(mat(x), np.float64)
        a[..., :3] *= np.asarray(fn(x))[..., None]
        return a
    f.animated = getattr(mat, 'animated', False) or getattr(fn, 'animated', False)
    return f


def mixm(a, b, fn):
    """Zwei Materialien nach Maske fn(x) 0..1 mischen."""
    def f(x):
        A, B = np.asarray(a(x), np.float64), np.asarray(b(x), np.float64)
        k = np.asarray(fn(x), np.float64)[..., None]
        return A[..., :3] * (1 - k) + B[..., :3] * k
    f.animated = any(getattr(q, 'animated', False) for q in (a, b, fn))
    return f


def anim(fn):
    fn.animated = True
    return fn


def over(mat, draw):
    """Auf ein Material zeichnen: draw(d, x, S) mit PIL-ImageDraw in Texeln x S (geglättet)."""
    def f(x):
        a = np.array(mat(x), np.float64)
        if a.shape[2] == 3:
            a = np.dstack([a, np.full(a.shape[:2], 255.0)])
        im = Image.new('RGBA', (x.w * SS, x.h * SS), (0, 0, 0, 0))
        draw(ImageDraw.Draw(im), x, SS)
        s = premul_down(im, x.w, x.h)
        k = s[..., 3:4] / 255.0
        a[..., :3] = a[..., :3] * (1 - k) + s[..., :3] * k
        return a
    f.animated = getattr(mat, 'animated', False) or getattr(draw, 'animated', False)
    return f


def premul_down(im, w, h):
    """RGBA-Bild sauber verkleinern (Farben mit Alpha gewichtet, keine dunklen Säume)."""
    a = np.asarray(im, np.float64)
    sy, sx = a.shape[0] // h, a.shape[1] // w
    al = a[..., 3:4] / 255.0
    p = (a[..., :3] * al).reshape(h, sy, w, sx, 3).mean((1, 3))
    q = al.reshape(h, sy, w, sx, 1).mean((1, 3))
    return np.dstack([p / np.maximum(q, 1e-6), q * 255.0])


def picture(rows, pal):
    """Pixelbild aus Zeichen; '.' = durchsichtig. Ergebnis (h, w, 4)."""
    h, w = len(rows), max(len(r) for r in rows)
    a = np.zeros((h, w, 4))
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch in pal:
                a[j, i, :3] = rgb(pal[ch])
                a[j, i, 3] = 255
    return a


def stamp(mat, img, u0, v0, scale=1):
    """Pixelbild (h, w, 4) auf ein Material setzen; Ecke in Texeln."""
    def f(x):
        a = np.array(mat(x), np.float64)
        im = np.repeat(np.repeat(img, scale, 0), scale, 1)
        x0 = int(round(u0 if u0 >= 0 else (x.w - im.shape[1]) / 2))
        y0 = int(round(v0 if v0 >= 0 else (x.h - im.shape[0]) / 2))
        for j in range(im.shape[0]):
            for i in range(im.shape[1]):
                if im[j, i, 3] > 0 and 0 <= y0 + j < x.h and 0 <= x0 + i < x.w:
                    a[y0 + j, x0 + i, :3] = im[j, i, :3]
        return a
    f.animated = getattr(mat, 'animated', False)
    return f


# ------------------------------------------------------------------ Bild-Leinwand (4x geglättet)
class Pic:
    """Zeichenfläche in Texel-Koordinaten mit Kantenglättung; .arr() liefert (h, w, 4)."""

    def __init__(self, w, h, ss=6):
        self.w, self.h, self.s = w, h, ss
        self.im = Image.new('RGBA', (w * ss, h * ss), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)

    def _p(self, pts):
        return [(x * self.s, y * self.s) for x, y in pts]

    @staticmethod
    def _c(c, a=255):
        r = rgb(c)
        return (int(r[0]), int(r[1]), int(r[2]), int(a))

    def poly(self, pts, c, a=255):
        self.d.polygon(self._p(pts), fill=self._c(c, a))
        return self

    def line(self, pts, c, w=1.0, a=255, round_=True):
        p = self._p(pts)
        ww = max(1, int(round(w * self.s)))
        self.d.line(p, fill=self._c(c, a), width=ww, joint='curve')
        if round_:
            r = ww / 2
            for q in (p[0], p[-1]):
                self.d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=self._c(c, a))
        return self

    def disc(self, x, y, r, c, a=255, ry=None):
        ry = r if ry is None else ry
        self.d.ellipse([(x - r) * self.s, (y - ry) * self.s, (x + r) * self.s, (y + ry) * self.s], fill=self._c(c, a))
        return self

    def circle(self, x, y, r, c, w=1.0, a=255):
        s = self.s
        self.d.ellipse([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], outline=self._c(c, a),
                       width=max(1, int(round(w * s))))
        return self

    def rect(self, x, y, w, h, c, a=255):
        s = self.s
        self.d.rectangle([x * s, y * s, (x + w) * s - 1, (y + h) * s - 1], fill=self._c(c, a))
        return self

    def arc(self, x, y, r, a0, a1, c, w=1.0, a=255):
        s = self.s
        self.d.arc([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], a0, a1, fill=self._c(c, a),
                   width=max(1, int(round(w * s))))
        return self

    def arr(self, hard=True):
        a = premul_down(self.im, self.w, self.h)
        if hard:
            a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        return a


def pic_mat(img):
    """Fertiges Bild (oder Liste je Frame) als Material; wird auf die Flächengröße gebracht."""
    fr = img if isinstance(img, list) else [img]

    def f(x):
        a = fr[x.f % len(fr)]
        if a.shape[:2] != (x.h, x.w):
            yy = np.clip(((np.arange(x.h) + 0.5) / x.h * a.shape[0]).astype(int), 0, a.shape[0] - 1)
            xx = np.clip(((np.arange(x.w) + 0.5) / x.w * a.shape[1]).astype(int), 0, a.shape[1] - 1)
            a = a[yy][:, xx]
        return a
    f.animated = len(fr) > 1
    return f
