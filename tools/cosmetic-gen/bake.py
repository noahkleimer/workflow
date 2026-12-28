"""Umgebungsverdeckung (Ambient Occlusion) per Raytracing: dunkelt Ecken, Ritzen und Überlappungen ab."""
import math

import numpy as np
from numba import njit, prange

RAYS = 56


def _dirs(n):
    """Cosinus-gewichtete, gleichmäßig verteilte Richtungen über der Halbkugel (z = Normale)."""
    out = []
    g = math.pi * (3 - math.sqrt(5))
    for i in range(n):
        r = math.sqrt((i + 0.5) / n) * 0.985
        a = i * g
        out.append((r * math.cos(a), r * math.sin(a), math.sqrt(max(0.0, 1 - r * r))))
    return np.array(out)


@njit(parallel=True, fastmath=True, cache=True)
def _run(P, N, two, V0, E1, E2, UV, mask, D, R):
    n = P.shape[0]
    m = V0.shape[0]
    k = D.shape[0]
    H, W = mask.shape
    out = np.ones(n)
    for i in prange(n):
        nx, ny, nz = N[i, 0], N[i, 1], N[i, 2]
        # Tangenten
        if abs(nx) < 0.8:
            tx, ty, tz = 1.0, 0.0, 0.0
        else:
            tx, ty, tz = 0.0, 1.0, 0.0
        bx, by, bz = ny * tz - nz * ty, nz * tx - nx * tz, nx * ty - ny * tx
        l = 1.0 / math.sqrt(bx * bx + by * by + bz * bz)
        bx, by, bz = bx * l, by * l, bz * l
        tx, ty, tz = by * nz - bz * ny, bz * nx - bx * nz, bx * ny - by * nx
        best = 0.0
        for s in range(2 if two[i] else 1):
            sg = 1.0 if s == 0 else -1.0
            ox = P[i, 0] + nx * sg * 0.06
            oy = P[i, 1] + ny * sg * 0.06
            oz = P[i, 2] + nz * sg * 0.06
            occ = 0.0
            for r in range(k):
                a, b, c = D[r, 0], D[r, 1], D[r, 2] * sg
                dx = tx * a + bx * b + nx * c
                dy = ty * a + by * b + ny * c
                dz = tz * a + bz * b + nz * c
                tmin = R
                for q in range(m):
                    px = dy * E2[q, 2] - dz * E2[q, 1]
                    py = dz * E2[q, 0] - dx * E2[q, 2]
                    pz = dx * E2[q, 1] - dy * E2[q, 0]
                    det = E1[q, 0] * px + E1[q, 1] * py + E1[q, 2] * pz
                    if abs(det) < 1e-9:
                        continue
                    inv = 1.0 / det
                    sx, sy, sz = ox - V0[q, 0], oy - V0[q, 1], oz - V0[q, 2]
                    u = (sx * px + sy * py + sz * pz) * inv
                    if u < 0.0 or u > 1.0:
                        continue
                    qx = sy * E1[q, 2] - sz * E1[q, 1]
                    qy = sz * E1[q, 0] - sx * E1[q, 2]
                    qz = sx * E1[q, 1] - sy * E1[q, 0]
                    v = (dx * qx + dy * qy + dz * qz) * inv
                    if v < 0.0 or u + v > 1.0:
                        continue
                    t = (E2[q, 0] * qx + E2[q, 1] * qy + E2[q, 2] * qz) * inv
                    if t <= 0.0 or t >= tmin:
                        continue
                    if UV[q, 0, 0] >= 0.0:      # Loch in der Textur?
                        tu = UV[q, 0, 0] * (1 - u - v) + UV[q, 1, 0] * u + UV[q, 2, 0] * v
                        tv = UV[q, 0, 1] * (1 - u - v) + UV[q, 1, 1] * u + UV[q, 2, 1] * v
                        iu = min(W - 1, max(0, int(tu)))
                        iv = min(H - 1, max(0, int(tv)))
                        if not mask[iv, iu]:
                            continue
                    tmin = t
                if tmin < R:
                    f = 1.0 - tmin / R
                    occ += f * f * 0.35 + f * 0.65
            best = max(best, 1.0 - occ / k)
        out[i] = best
    return out


def occlusion(P, N, two, tris, uv, mask, radius):
    V0 = tris[:, 0]
    return _run(P.astype(np.float64), N.astype(np.float64), two, V0, tris[:, 1] - V0, tris[:, 2] - V0, uv,
                mask, _dirs(RAYS), float(radius))
