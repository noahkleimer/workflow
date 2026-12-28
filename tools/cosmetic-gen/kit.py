"""Modell-Baukasten: Meshes aus Flächen mit eigener Textur, Bones (Gelenken) und gebackenem Schatten.

Koordinaten wie im Spielermodell, in Pixeln: x+ = linke Körperseite, y+ = unten, z- = vorne (Gesicht).
Kopf: x -4..4, y -8..0, z -4..4. Körper: x -4..4, y 0..12, z -2..2. Boden: y = 24.

Jede Fläche (Quad) besteht aus vier Ecken [oben-links, oben-rechts, unten-rechts, unten-links], so wie man
sie von außen sieht. Ecken dürfen an verschiedenen Bones hängen (weiche Verformung ohne Spalten).

Ablauf: Formen anlegen -> Materialien malen die Texturen (mit 3D-Position jedes Texels) -> Atlas packen ->
Umgebungsverdeckung (Ambient Occlusion) per Raytracing einbacken -> .lcm + PNG schreiben.
"""
import math
import os
import struct

import numpy as np
from PIL import Image

import bake

ATTACH = {'HEAD': 0, 'BODY': 1, 'RIGHT_ARM': 2, 'LEFT_ARM': 3, 'RIGHT_LEG': 4, 'LEFT_LEG': 5, 'ROOT': 6}
GLOW, DOUBLE = 1, 2
# Ruhelage der Körperteile (nur für den eingebackenen Schatten)
REST = {'HEAD': (0, 0, 0), 'BODY': (0, 0, 0), 'RIGHT_ARM': (-5, 2, 0), 'LEFT_ARM': (5, 2, 0),
        'RIGHT_LEG': (-1.9, 12, 0), 'LEFT_LEG': (1.9, 12, 0), 'ROOT': (0, 0, 0)}

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.normpath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'levoracosmetics'))


# ------------------------------------------------------------------ kleine Mathe-Helfer
def V(*a):
    return np.array(a, np.float64)


def norm(v):
    n = np.linalg.norm(v)
    return v / n if n > 1e-9 else v


def rot_zyx(rx, ry, rz):
    """Drehmatrix wie im Spiel: Rz * Ry * Rx (Radiant)."""
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


def bezier(p0, p1, p2, p3, n):
    t = np.linspace(0, 1, n)[:, None]
    p0, p1, p2, p3 = map(lambda p: np.array(p, np.float64), (p0, p1, p2, p3))
    return (1 - t) ** 3 * p0 + 3 * (1 - t) ** 2 * t * p1 + 3 * (1 - t) * t ** 2 * p2 + t ** 3 * p3


def catmull(points, n):
    """Glatte Kurve durch alle Punkte (n Stützstellen, gleichmäßig nach Länge)."""
    p = np.array(points, np.float64)
    q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out = []
    for i in range(1, len(q) - 2):
        for t in np.linspace(0, 1, 24, endpoint=False):
            a, b, c, d = q[i - 1], q[i], q[i + 1], q[i + 2]
            out.append(0.5 * ((2 * b) + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t * t
                              + (-a + 3 * b - 3 * c + d) * t ** 3))
    out.append(p[-1])
    out = np.array(out)
    seg = np.r_[0, np.cumsum(np.linalg.norm(np.diff(out, axis=0), axis=1))]
    s = np.linspace(0, seg[-1], n)
    return np.stack([np.interp(s, seg, out[:, k]) for k in range(p.shape[1])], 1)


# ------------------------------------------------------------------ Textur-Region
class Tex:
    """Rechteckige Textur-Region (h x w Texel) samt 3D-Position und Normale jedes Texels."""

    def __init__(self, w, h):
        self.w, self.h = int(max(1, w)), int(max(1, h))
        self.pos = np.zeros((self.h, self.w, 3))
        self.nrm = np.zeros((self.h, self.w, 3))
        self.cov = np.zeros((self.h, self.w), bool)
        self.bone = np.zeros((self.h, self.w), np.int32)
        self.imgs = []          # je Frame (h, w, 4) float 0..255
        self.ao = 1.0           # Stärke der eingebackenen Verdeckung
        self.two = False
        self.x = self.y = 0


class Ctx:
    """Was ein Material über seine Fläche weiß."""
    __slots__ = ('w', 'h', 'i', 'j', 'u', 'v', 'P', 'N', 'face', 'W', 'L', 'f', 'ph', 'side', 'ring', 'D')


class Quad:
    __slots__ = ('p', 'b', 'tex', 'uv', 'flags', 'ao')

    def __init__(self, p, b, tex, uv, flags):
        self.p, self.b, self.tex, self.uv, self.flags = p, b, tex, uv, flags


class Bone:
    def __init__(self, idx, name, parent, pivot, rot, attach):
        self.idx, self.name, self.parent = idx, name, parent
        self.pivot, self.rot, self.attach = np.array(pivot, np.float64), rot, attach


class Model:
    def __init__(self, id, attach, density=4, frames=1, fps=10, ao=0.62, ao_radius=5.0, occluders=()):
        self.id, self.attach, self.D = id, attach, density
        self.frames, self.fps = frames, fps
        self.ao, self.ao_radius = ao, ao_radius
        self.bones, self.by_name = [], {}
        self.quads, self.texs = [], []
        self.occ = list(occluders)
        self.cur = None
        self.flags = 0
        self.ao_k = 1.0
        self.xf = [np.eye(4)]
        self.bone('root', (0, 0, 0))

    # -------------------------------------------------------------- Bones und Zustand
    def bone(self, name, pivot, parent=None, rot=(0, 0, 0), attach=None):
        """Neues Gelenk; Drehpunkt absolut (vor allen Drehungen). Wird gleich zum aktuellen Bone."""
        assert name not in self.by_name, name
        if parent is None and self.bones and attach is None:
            parent = 'root'
        par = None if parent is None else self.by_name[parent]
        b = Bone(len(self.bones), name, par, pivot, rot, attach or (par.attach if par else self.attach))
        self.bones.append(b)
        self.by_name[name] = b
        self.cur = b
        return self

    def on(self, name):
        self.cur = self.by_name[name]
        return self

    def glow(self, on=True):
        self.flags = (self.flags | GLOW) if on else (self.flags & ~GLOW)
        return self

    def double(self, on=True):
        self.flags = (self.flags | DOUBLE) if on else (self.flags & ~DOUBLE)
        return self

    def shade(self, k):
        """Stärke der eingebackenen Schatten für die folgenden Formen (0 = aus)."""
        self.ao_k = k
        return self

    def push(self, at=(0, 0, 0), rx=0, ry=0, rz=0, scale=1.0, about=None):
        """Folgende Formen verschieben/drehen (Grad!) / skalieren; um den Punkt about (Standard: Ursprung)."""
        M = np.eye(4)
        R = rot_zyx(math.radians(rx), math.radians(ry), math.radians(rz)) * scale
        o = np.array(about if about is not None else (0, 0, 0), np.float64)
        M[:3, :3] = R
        M[:3, 3] = np.array(at, np.float64) + o - R @ o
        self.xf.append(self.xf[-1] @ M)
        return self

    def pop(self):
        self.xf.pop()
        return self

    def _t(self, p):
        M = self.xf[-1]
        return M[:3, :3] @ np.asarray(p, np.float64) + M[:3, 3]

    # -------------------------------------------------------------- Texturen malen
    def _new(self, w, h):
        t = Tex(w, h)
        t.ao = self.ao_k * (0.0 if self.flags & GLOW else 1.0)
        t.two = bool(self.flags & DOUBLE)
        self.texs.append(t)
        return t

    def _add(self, p, tex, rect, bones=None, flags=None, bake_=True, flipu=False):
        """Quad mit axis-parallelem Texel-Rechteck rect = (u0, v0, u1, v1) anlegen."""
        u0, v0, u1, v1 = rect
        p = [self._t(q) for q in p]
        b = [self.cur.idx] * 4 if bones is None else bones
        uv = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
        q = Quad(np.array(p), b, tex, uv, self.flags if flags is None else flags)
        self.quads.append(q)
        if bake_:
            iu0, iu1 = int(round(min(u0, u1))), int(round(max(u0, u1)))
            iv0, iv1 = int(round(min(v0, v1))), int(round(max(v0, v1)))
            nu, nv = iu1 - iu0, iv1 - iv0
            if nu > 0 and nv > 0:
                a = ((np.arange(nu) + 0.5) / nu)[None, :, None]
                c = ((np.arange(nv) + 0.5) / nv)[:, None, None]
                P = (q.p[0] * (1 - a) + q.p[1] * a) * (1 - c) + (q.p[3] * (1 - a) + q.p[2] * a) * c
                n = norm(np.cross(q.p[3] - q.p[1], q.p[2] - q.p[0]))
                if u1 < u0:
                    P = P[:, ::-1]
                if v1 < v0:
                    P = P[::-1]
                s = (slice(iv0, iv1), slice(iu0, iu1))
                tex.pos[s] = P
                tex.nrm[s] = n
                tex.cov[s] = True
                tex.bone[s] = b[0]
        return q

    def _paint(self, tex, mat, face, W, L, extra=None):
        h, w = tex.h, tex.w
        j, i = np.mgrid[0:h, 0:w]
        n = self.frames if getattr(mat, 'animated', False) else 1
        for f in range(n):
            x = Ctx()
            x.w, x.h, x.i, x.j = w, h, i, j
            x.u, x.v = (i + 0.5) / w, (j + 0.5) / h
            x.P, x.N, x.face, x.W, x.L = tex.pos, tex.nrm, face, W, L
            x.f, x.ph, x.D = f, f / max(1, self.frames), self.D
            x.side = extra.get('side') if extra else None
            x.ring = extra.get('ring') if extra else None
            a = np.asarray(mat(x), np.float64)
            if a.ndim == 1:
                a = np.broadcast_to(a, (h, w, a.shape[0])).copy()
            if a.shape[2] == 3:
                a = np.dstack([a, np.full((h, w), 255.0)])
            assert a.shape[:2] == (h, w), (a.shape, (h, w), face)
            tex.imgs.append(np.clip(a, 0, 255))

    def _n(self, length):
        return max(1, int(round(length * self.D)))

    # -------------------------------------------------------------- Formen
    def quad(self, tl, tr, br, bl, mat, face='q', bones=None):
        """Einzelne Fläche."""
        tl, tr, br, bl = (np.array(p, np.float64) for p in (tl, tr, br, bl))
        W = max(np.linalg.norm(tr - tl), np.linalg.norm(br - bl))
        L = max(np.linalg.norm(bl - tl), np.linalg.norm(br - tr))
        t = self._new(self._n(W), self._n(L))
        self._add([tl, tr, br, bl], t, (0, 0, t.w, t.h), bones)
        self._paint(t, mat, face, W, L)
        return self

    def box(self, x, y, z, w, h, d, mat, skip='', faces=None):
        """Quader. mat = Material oder Dict je Seite (n vorne, s hinten, e links (+x), w rechts, u oben, d unten)."""
        x1, y1, z1 = x + w, y + h, z + d
        F = {
            'n': ([(x, y, z), (x1, y, z), (x1, y1, z), (x, y1, z)], w, h),
            's': ([(x1, y, z1), (x, y, z1), (x, y1, z1), (x1, y1, z1)], w, h),
            'e': ([(x1, y, z), (x1, y, z1), (x1, y1, z1), (x1, y1, z)], d, h),
            'w': ([(x, y, z1), (x, y, z), (x, y1, z), (x, y1, z1)], d, h),
            'u': ([(x, y, z1), (x1, y, z1), (x1, y, z), (x, y, z)], w, d),
            'd': ([(x, y1, z), (x1, y1, z), (x1, y1, z1), (x, y1, z1)], w, d),
        }
        for k, (p, W, L) in F.items():
            if k in skip or (faces and k not in faces) or W < 1e-6 or L < 1e-6:
                continue
            m = mat.get(k, mat.get('*')) if isinstance(mat, dict) else mat
            if m is None:
                continue
            t = self._new(self._n(W), self._n(L))
            self._add(p, t, (0, 0, t.w, t.h))
            self._paint(t, m, k, W, L)
        return self

    def plane(self, x, y, z, w, h, mat, face='n'):
        """Aufrechte Fläche in der XY-Ebene (n = Blick nach vorne, s = nach hinten)."""
        if face == 'n':
            p = [(x, y, z), (x + w, y, z), (x + w, y + h, z), (x, y + h, z)]
        else:
            p = [(x + w, y, z), (x, y, z), (x, y + h, z), (x + w, y + h, z)]
        return self.quad(*p, mat, face)

    def loft(self, centers, sizes, mat, sides=4, up=(0, 0, -1), bones=None, caps='', cap_mat=None, twist=0.0,
             phase=None):
        """
        Schlauch entlang einer Kurve: Zentren (K x 3), Halbmaße je Ring (a, b) quer / in up-Richtung.
        sides = 4: Rechteck-Querschnitt, sonst n-Eck. bones = Bone-Name je Ring (weiche Biegung).
        caps: '0' Anfang, '1' Ende schließen. Textur läuft einmal rundherum (u) und der Länge nach (v).
        """
        C = np.array(centers, np.float64)
        K = len(C)
        sz = [(s, s) if np.isscalar(s) else tuple(s) for s in sizes]
        assert len(sz) == K
        T = np.zeros_like(C)
        T[1:-1] = C[2:] - C[:-2]
        T[0], T[-1] = C[1] - C[0], C[-1] - C[-2]
        T = np.array([norm(t) for t in T])
        U = np.array(up, np.float64)
        frames = []
        for k in range(K):
            U = norm(U - T[k] * np.dot(U, T[k]))
            S_ = norm(np.cross(U, T[k]))
            frames.append((S_, U.copy()))
        rings = []
        ph = phase if phase is not None else (0.0 if sides != 4 else 0.0)
        for k in range(K):
            S_, U_ = frames[k]
            a, b = sz[k]
            if twist:
                c, s = math.cos(twist * k), math.sin(twist * k)
                S_, U_ = S_ * c + U_ * s, U_ * c - S_ * s
            if sides == 4:
                pts = [C[k] + S_ * sx * a + U_ * sy * b for sx, sy in ((-1, 1), (1, 1), (1, -1), (-1, -1))]
            else:
                pts = [C[k] + S_ * math.sin(q) * a + U_ * math.cos(q) * b
                       for q in (ph + 2 * math.pi * i / sides for i in range(sides))]
            rings.append(np.array(pts))
        R = np.array(rings)  # K x n x 3
        n = R.shape[1]
        seg = np.r_[0, np.cumsum(np.linalg.norm(np.diff(C, axis=0), axis=1))]
        side_w = [max(np.linalg.norm(R[k][(i + 1) % n] - R[k][i]) for k in range(K)) for i in range(n)]
        cu = np.r_[0, np.cumsum([self._n(s) for s in side_w])].astype(int)
        cv = np.round(seg * self.D).astype(int)
        for k in range(1, K):
            cv[k] = max(cv[k], cv[k - 1] + 1)
        t = self._new(cu[-1], cv[-1])
        side = np.zeros((t.h, t.w), int)
        ring = np.zeros((t.h, t.w), int)
        bi = [self.cur.idx] * K if bones is None else [self.by_name[b].idx for b in bones]
        # Umlaufsinn so wählen, dass die Normale nach außen zeigt
        mid = R[0].mean(0)
        a0, a1, b0 = R[0][0], R[0][1 % n], R[1][0]
        nn = np.cross(b0 - a1, (R[1][1 % n]) - a0)
        out = (a0 + a1) / 2 - mid
        if np.linalg.norm(out) < 1e-6:
            out = (R[1][0] + R[1][1 % n]) / 2 - R[1].mean(0)
        flip = np.dot(nn, out) < 0
        for i in range(n):
            i2 = (i + 1) % n
            for k in range(K - 1):
                rect = (cu[i], cv[k], cu[i + 1], cv[k + 1])
                p = [R[k][i], R[k][i2], R[k + 1][i2], R[k + 1][i]]
                bb = [bi[k], bi[k], bi[k + 1], bi[k + 1]]
                if flip:
                    p = [p[1], p[0], p[3], p[2]]
                    bb = [bb[1], bb[0], bb[3], bb[2]]
                    rect = (rect[2], rect[1], rect[0], rect[3])
                self._add(p, t, rect, bb)
                side[cv[k]:cv[k + 1], cu[i]:cu[i + 1]] = i
                ring[cv[k]:cv[k + 1], cu[i]:cu[i + 1]] = k
        self._paint(t, mat, 'side', float(sum(side_w)), float(seg[-1]), {'side': side, 'ring': ring})
        for c in caps:
            k = 0 if c == '0' else K - 1
            cb = [bi[k]] * 4
            self._cap(R[k], C[k], -T[k] if c == '0' else T[k], cap_mat or mat, cb)
        return self

    def _cap(self, pts, c, nrm_, mat, bones=None):
        """Deckel aus Vierecken (Fächer), Textur flach projiziert."""
        n = len(pts)
        S_ = norm(pts[0] - c) if np.linalg.norm(pts[0] - c) > 1e-6 else V(1, 0, 0)
        U_ = norm(np.cross(nrm_, S_))
        uu = [(np.dot(p - c, S_), np.dot(p - c, U_)) for p in pts]
        mx = max(max(abs(a), abs(b)) for a, b in uu) or 0.1
        sz = self._n(2 * mx)
        t = self._new(sz, sz)
        a = ((np.arange(sz) + 0.5) / sz * 2 - 1) * mx
        X, Y = np.meshgrid(a, a)
        t.pos[:] = np.array([self._t(c)])[None] + (X[..., None] * (self.xf[-1][:3, :3] @ S_)
                                                   + Y[..., None] * (self.xf[-1][:3, :3] @ U_))
        t.nrm[:] = norm(self.xf[-1][:3, :3] @ nrm_)
        t.cov[:] = True
        b = [self.cur.idx] * 4 if bones is None else bones
        t.bone[:] = b[0]

        def uvp(p):
            return ((np.dot(p - c, S_) / mx + 1) / 2 * sz, (np.dot(p - c, U_) / mx + 1) / 2 * sz)

        i = 1
        while i < n - 1:
            idx = [0, i, i + 1, min(i + 2, n - 1)]
            q = [pts[k] for k in idx]
            uv = [uvp(p) for p in q]
            nn = np.cross(q[3] - q[1], q[2] - q[0])
            if np.dot(nn, nrm_) < 0:
                q, uv = [q[1], q[0], q[3], q[2]], [uv[1], uv[0], uv[3], uv[2]]
            Q = Quad(np.array([self._t(p) for p in q]), b, t, uv, self.flags)
            self.quads.append(Q)
            i += 2
        self._paint(t, mat, 'cap', 2 * mx, 2 * mx)

    def lathe(self, cx, cz, profile, mat, n=12, caps='', cap_mat=None, squash=1.0, phase=None, bones=None):
        """Drehkörper um die Hochachse; profile = [(radius, y), ...] von oben nach unten."""
        C = [(cx, y, cz) for _, y in profile]
        return self.loft(C, [(max(r, 0.02), max(r, 0.02) * squash) for r, _ in profile], mat, sides=n,
                         up=(0, 0, -1), caps=caps, cap_mat=cap_mat,
                         phase=math.pi / n if phase is None else phase, bones=bones)

    def ball(self, c, r, mat, n=10, rings=6, bones=None, top=0.0, bottom=1.0):
        """Ellipsoid (rx, ry, rz) als Drehkörper."""
        rx, ry, rz = (r, r, r) if np.isscalar(r) else r
        prof = []
        for k in range(rings + 1):
            a = math.pi * (top + (bottom - top) * k / rings)
            prof.append((max(0.02, math.sin(a)), -math.cos(a)))
        C = [(c[0], c[1] + y * ry, c[2]) for _, y in prof]
        return self.loft(C, [(s * rx, s * rz) for s, _ in prof], mat, sides=n, up=(0, 0, -1), phase=math.pi / n,
                         bones=bones)

    def sprite(self, img, origin, right, down, depth=0.0, extrude=True, cell=None, bones=None, lift=None):
        """
        Ausgeschnittenes Bild (h x w x 4, 0..255 oder Liste je Frame) als Platte im Raum.
        origin = Ecke oben-links (von vorne gesehen), right/down = Kantenvektoren in Pixeln für das ganze Bild.
        depth = Dicke; extrude = Kanten entlang der Silhouette schließen (wie bei Items im Spiel).
        """
        frames = img if isinstance(img, list) else [img]
        frames = [np.asarray(f, np.float64) for f in frames]
        h, w = frames[0].shape[:2]
        o, r, d = (np.array(p, np.float64) for p in (origin, right, down))
        nrm_ = norm(np.cross(r, d))      # zeigt vom Betrachter weg (y nach unten)
        t = self._new(w, h)
        t.two = depth <= 1e-6
        a, b = o - nrm_ * depth / 2, o + nrm_ * depth / 2
        fl = self.flags | (DOUBLE if depth <= 1e-6 else 0)
        bb = bones
        self._add([a, a + r, a + r + d, a + d], t, (0, 0, w, h), bb, fl)
        if depth > 1e-6:
            bk = None if bb is None else [bb[1], bb[0], bb[3], bb[2]]
            self._add([b + r, b, b + d, b + r + d], t, (w, 0, 0, h), bk, self.flags, bake_=False)
            if extrude:
                m = frames[0][:, :, 3] > 40
                pu, pv = r / w, d / h
                Z = np.pad(m, 1)
                for yy in range(h + 1):       # waagerechte Kanten
                    up_, dn = Z[yy, 1:-1], Z[yy + 1, 1:-1]
                    for kind, e in (('t', dn & ~up_), ('b', up_ & ~dn)):
                        x0 = None
                        for xx in range(w + 1):
                            on = xx < w and e[xx]
                            if on and x0 is None:
                                x0 = xx
                            if not on and x0 is not None:
                                A, B = a + pu * x0 + pv * yy, a + pu * xx + pv * yy
                                tv = yy if kind == 't' else yy - 1
                                off = nrm_ * depth
                                if kind == 't':
                                    self._add([A + off, B + off, B, A], t, (x0, tv, xx, tv + 1), None, self.flags, False)
                                else:
                                    self._add([A, B, B + off, A + off], t, (x0, tv, xx, tv + 1), None, self.flags, False)
                                x0 = None
                for xx in range(w + 1):       # senkrechte Kanten
                    lf, rt = Z[1:-1, xx], Z[1:-1, xx + 1]
                    for kind, e in (('l', rt & ~lf), ('r', lf & ~rt)):
                        y0 = None
                        for yy in range(h + 1):
                            on = yy < h and e[yy]
                            if on and y0 is None:
                                y0 = yy
                            if not on and y0 is not None:
                                A, B = a + pu * xx + pv * y0, a + pu * xx + pv * yy
                                tu = xx if kind == 'l' else xx - 1
                                off = nrm_ * depth
                                if kind == 'l':
                                    self._add([A + off, A, B, B + off], t, (tu, y0, tu + 1, yy), None, self.flags, False)
                                else:
                                    self._add([A, A + off, B + off, B], t, (tu, y0, tu + 1, yy), None, self.flags, False)
                                y0 = None
        for f in (range(self.frames) if len(frames) > 1 else [0]):
            t.imgs.append(np.clip(frames[f % len(frames)], 0, 255))
        return self

    def mirror(self, names, frm, to):
        """Bones (mit allen Flächen) an x = 0 spiegeln; Name: frm -> to ersetzt. Teilt sich die Texturen."""
        idx = {}
        for nme in names:
            b = self.by_name[nme]
            new = nme.replace(frm, to)
            par = b.parent.name if b.parent else None
            par = par.replace(frm, to) if par in names else par
            rx, ry, rz = b.rot
            pv = b.pivot * V(-1, 1, 1)
            swap = {'RIGHT_ARM': 'LEFT_ARM', 'LEFT_ARM': 'RIGHT_ARM', 'RIGHT_LEG': 'LEFT_LEG',
                    'LEFT_LEG': 'RIGHT_LEG'}
            self.bone(new, pv, par, (rx, -ry, -rz), swap.get(b.attach, b.attach))
            idx[b.idx] = self.by_name[new].idx
        for q in list(self.quads):
            if any(b in idx for b in q.b):
                p = q.p * V(-1, 1, 1)
                self.quads.append(Quad(p[[1, 0, 3, 2]], [idx.get(q.b[k], q.b[k]) for k in (1, 0, 3, 2)], q.tex,
                                       [q.uv[k] for k in (1, 0, 3, 2)], q.flags))
        return self

    # -------------------------------------------------------------- Ruhepose
    def _rest(self):
        mats = []
        for b in self.bones:
            M = np.eye(4)
            R = rot_zyx(*b.rot)
            off = b.pivot - (b.parent.pivot if b.parent else 0) + (0 if b.parent else np.array(REST[b.attach]))
            M[:3, :3], M[:3, 3] = R, off
            mats.append((mats[b.parent.idx] @ M) if b.parent else M)
        full = []
        for b, M in zip(self.bones, mats):
            T = np.eye(4)
            T[:3, 3] = -b.pivot
            full.append(M @ T)
        return full

    # -------------------------------------------------------------- Atlas, Schatten, Export
    def _pack(self):
        items = sorted(self.texs, key=lambda t: (-t.h, -t.w))
        area = sum((t.w + 2) * (t.h + 2) for t in items)
        mw = max(t.w + 2 for t in items)
        W = 32
        while W < mw or W * W * 0.9 < area:
            W *= 2
        while True:
            sky = np.zeros(W, int)
            ok = True
            for t in items:
                w, h = t.w + 2, t.h + 2
                best = None
                x = 0
                while x + w <= W:
                    y = sky[x:x + w].max()
                    if best is None or y < best[1]:
                        best = (x, y)
                    x += 1 if w < 6 else 2
                if best is None:
                    ok = False
                    break
                t.x, t.y = best[0] + 1, best[1] + 1
                sky[best[0]:best[0] + w] = best[1] + h
            H = int(sky.max()) if ok else 0
            if ok and H <= W * 2:
                HH = 16
                while HH < H:
                    HH *= 2
                if HH > W and W < 1024:
                    W *= 2
                    continue
                # Höhe auf Vielfaches von 16 statt Zweierpotenz (spart Platz)
                return W, max(16, (H + 15) // 16 * 16)
            W *= 2

    def build(self, out=None, quiet=False):
        W, H = self._pack()
        nf = self.frames
        alb = np.zeros((nf, H, W, 4))
        cov = np.zeros((H, W), bool)
        pos, nrm_ = np.zeros((H, W, 3)), np.zeros((H, W, 3))
        ao_k, two = np.zeros((H, W)), np.zeros((H, W), bool)
        full = self._rest()
        for t in self.texs:
            s = (slice(t.y, t.y + t.h), slice(t.x, t.x + t.w))
            for f in range(nf):
                alb[(f,) + s] = t.imgs[f % len(t.imgs)]
            P, N = t.pos.copy(), t.nrm.copy()
            for bi in np.unique(t.bone):
                k = t.bone == bi
                M = full[bi]
                P[k] = P[k] @ M[:3, :3].T + M[:3, 3]
                N[k] = N[k] @ M[:3, :3].T
            pos[s], nrm_[s] = P, N
            cov[s] = t.cov
            ao_k[s] = t.ao
            two[s] = t.two
        # Dreiecke für das Raytracing (Ruhepose)
        tris, tuv = [], []
        for q in self.quads:
            if q.flags & GLOW:
                continue
            P = np.array([full[b][:3, :3] @ p + full[b][:3, 3] for p, b in zip(q.p, q.b)])
            uv = [(u + q.tex.x, v + q.tex.y) for u, v in q.uv]
            for a, b, c in ((0, 1, 2), (0, 2, 3)):
                tris.append(P[[a, b, c]])
                tuv.append([uv[a], uv[b], uv[c]])
        for (x, y, z, w, h, d) in self.occ:     # Körper des Spielers als Schattenwerfer
            c = np.array([[x + (k & 1) * w, y + (k >> 1 & 1) * h, z + (k >> 2 & 1) * d] for k in range(8)])
            for f in ((0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)):
                for a, b, e in ((0, 1, 2), (0, 2, 3)):
                    tris.append(c[[f[a], f[b], f[e]]])
                    tuv.append([(-1, -1)] * 3)
        need = cov & (ao_k > 0) & (alb[0, :, :, 3] > 40)
        ao = np.ones((H, W))
        if self.ao > 0 and need.any() and tris:
            ys, xs = np.nonzero(need)
            val = bake.occlusion(pos[ys, xs], nrm_[ys, xs], two[ys, xs], np.array(tris), np.array(tuv, np.float64),
                                 (alb[0, :, :, 3] > 40), self.ao_radius)
            ao[ys, xs] = val
        k = (1 - ao) * self.ao * ao_k
        # Schatten leicht ins Violette statt ins Graue
        tint = np.stack([1 - k * 1.0, 1 - k * 1.03, 1 - k * 0.88], -1)
        out_imgs = []
        for f in range(nf):
            a = alb[f].copy()
            a[:, :, :3] *= tint
            a[:, :, 3] = np.where(a[:, :, 3] > 40, 255, 0)
            self._dilate(a)
            out_imgs.append(np.clip(a + 0.5, 0, 255).astype(np.uint8))
        self._write(out or ASSETS, W, H, out_imgs)
        if not quiet:
            print(f'{self.id:22s} quads={len(self.quads):5d} bones={len(self.bones):3d} atlas={W}x{H} frames={nf}')
        return self

    def _dilate(self, a):
        """Rand jeder Region um einen Texel verlängern (keine fremden Farben an den Kanten)."""
        for t in self.texs:
            x0, y0, x1, y1 = t.x, t.y, t.x + t.w, t.y + t.h
            a[y0 - 1, x0:x1] = a[y0, x0:x1]
            a[y1:y1 + 1, x0:x1] = a[y1 - 1, x0:x1]
            a[y0 - 1:y1 + 1, x0 - 1] = a[y0 - 1:y1 + 1, x0]
            a[y0 - 1:y1 + 1, x1:x1 + 1] = a[y0 - 1:y1 + 1, x1 - 1:x1]

    def _write(self, out, W, H, imgs):
        os.makedirs(os.path.join(out, 'models'), exist_ok=True)
        td = os.path.join(out, 'textures', 'cosmetic')
        os.makedirs(td, exist_ok=True)
        for f, im in enumerate(imgs):
            name = self.id if self.frames == 1 else f'{self.id}_{f}'
            Image.fromarray(im, 'RGBA').save(os.path.join(td, name + '.png'), optimize=True)
        b = bytearray(b'LCM1')
        b += struct.pack('>BBHHB', self.frames, self.fps, W, H, len(self.bones))
        for bn in self.bones:
            nm = bn.name.encode('ascii')
            off = bn.pivot - (bn.parent.pivot if bn.parent else 0)
            b += struct.pack('>B', len(nm)) + nm
            b += struct.pack('>bB6f', bn.parent.idx if bn.parent else -1, ATTACH[bn.attach], *off, *bn.rot)
        ok = []
        for q in self.quads:
            n = np.cross(q.p[3] - q.p[1], q.p[2] - q.p[0])
            if np.linalg.norm(n) > 1e-7:
                ok.append(q)
        b += struct.pack('>H', len(ok))
        for q in ok:
            b += struct.pack('>B', q.flags)
            for k in (1, 0, 3, 2):       # Reihenfolge wie im Spiel: von außen gegen den Uhrzeigersinn
                p = q.p[k] - self.bones[q.b[k]].pivot
                u, v = q.uv[k][0] + q.tex.x, q.uv[k][1] + q.tex.y
                xi = [int(round(c * 256)) for c in p]
                assert all(-32768 <= c <= 32767 for c in xi), (self.id, self.bones[q.b[k]].name, p)
                b += struct.pack('>BhhhHH', q.b[k], *xi, int(round(u * 32)), int(round(v * 32)))
        with open(os.path.join(out, 'models', self.id + '.lcm'), 'wb') as fh:
            fh.write(b)


HEAD_BOX = (-4, -8, -4, 8, 8, 8)
BODY_BOX = (-4, 0, -2, 8, 12, 4)
