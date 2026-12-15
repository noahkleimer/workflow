"""Pixel-art toolkit: small helpers used by the Levora anime texture generator."""
import math
from PIL import Image, ImageDraw


def C(hexstr, a=255):
    hexstr = hexstr.lstrip('#')
    return (int(hexstr[0:2], 16), int(hexstr[2:4], 16), int(hexstr[4:6], 16), a)


def mix(c1, c2, t):
    return tuple(max(0, min(255, int(round(c1[i] + (c2[i] - c1[i]) * t)))) for i in range(len(c1)))


class Cv:
    """Simple RGBA canvas with direct pixel access."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)

    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.img.putpixel((int(x), int(y)), c)

    def get(self, x, y):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.img.getpixel((x, y))
        return None

    def vgrad(self, stops):
        """Vertical gradient. stops = [(y_frac, color), ...] sorted."""
        for y in range(self.h):
            t = y / max(1, self.h - 1)
            c = stops[0][1]
            for i in range(len(stops) - 1):
                t0, c0 = stops[i]
                t1, c1 = stops[i + 1]
                if t0 <= t <= t1:
                    c = mix(c0, c1, (t - t0) / max(1e-6, (t1 - t0)))
                    break
            else:
                c = stops[-1][1]
            for x in range(self.w):
                self.img.putpixel((x, y), c)

    def vgrad_region(self, x0, x1, y0, y1, stops):
        for y in range(y0, y1 + 1):
            t = (y - y0) / max(1, y1 - y0)
            c = stops[0][1]
            for i in range(len(stops) - 1):
                t0, c0 = stops[i]
                t1, c1 = stops[i + 1]
                if t0 <= t <= t1:
                    c = mix(c0, c1, (t - t0) / max(1e-6, (t1 - t0)))
                    break
            else:
                c = stops[-1][1]
            for x in range(x0, x1 + 1):
                self.px(x, y, c)

    def disc(self, cx, cy, r, col):
        self.d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)

    def disc_soft(self, cx, cy, r, core, edge):
        """Radial blended disc."""
        ri = int(math.ceil(r))
        for dy in range(-ri, ri + 1):
            for dx in range(-ri, ri + 1):
                dist = math.hypot(dx, dy)
                if dist <= r:
                    t = (dist / r) ** 1.4 if r > 0 else 0
                    self.px(cx + dx, cy + dy, mix(core, edge, t))

    def halo(self, cx, cy, r, col):
        """Soft translucent halo disc (single alpha ring blend)."""
        ri = int(math.ceil(r))
        for dy in range(-ri, ri + 1):
            for dx in range(-ri, ri + 1):
                dist = math.hypot(dx, dy)
                if dist <= r:
                    a = (1 - dist / r) ** 2
                    c = (col[0], col[1], col[2], int(col[3] * a))
                    x, y = int(cx + dx), int(cy + dy)
                    old = self.get(x, y)
                    if old is None:
                        self.px(x, y, c)
                    else:
                        na = c[3] / 255 + old[3] / 255 * (1 - c[3] / 255)
                        if na <= 0:
                            continue
                        out = [0, 0, 0, int(na * 255)]
                        for i in range(3):
                            out[i] = int((c[i] * (c[3] / 255) + old[i] * (old[3] / 255) * (1 - c[3] / 255)) / na)
                        self.px(x, y, tuple(out))

    def line(self, x0, y0, x1, y1, col, w=1):
        steps = max(1, int(math.hypot(x1 - x0, y1 - y0) * 2))
        for i in range(steps + 1):
            t = i / steps
            x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            if w <= 1:
                self.px(x, y, col)
            else:
                r = (w - 1) / 2.0
                self.disc(x, y, r, col)

    def sparkle(self, x, y, col, core, r=2):
        """4-armed star sparkle."""
        self.px(x, y, core)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            self.px(x + dx, y + dy, col)
        if r >= 2:
            for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                self.px(x + dx, y + dy, (col[0], col[1], col[2], 140))

    def outline(self, col):
        """Add 1px outline around opaque pixels (onto transparent neighbours)."""
        img = self.img
        w, h = img.size
        src = img.load()
        add = []
        for y in range(h):
            for x in range(w):
                if src[x, y][3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] > 40:
                            add.append((x, y))
                            break
        for x, y in add:
            src[x, y] = col

    def rot_ellipse(self, cx, cy, rx, ry, ang, col, outline_col=None):
        """Rotated ellipse polygon, optionally outlined."""
        pts = []
        n = 20
        ca, sa = math.cos(ang), math.sin(ang)
        for i in range(n):
            a = 2 * math.pi * i / n
            ex, ey = rx * math.cos(a), ry * math.sin(a)
            pts.append((cx + ex * ca - ey * sa, cy + ex * sa + ey * ca))
        if outline_col:
            self.d.polygon(pts, fill=col, outline=outline_col)
        else:
            self.d.polygon(pts, fill=col)

    def petal(self, cx, cy, size, ang, col, edge=None):
        """Small teardrop petal pointing along ang."""
        pts = []
        n = 10
        ca, sa = math.cos(ang), math.sin(ang)
        for i in range(n):
            a = 2 * math.pi * i / n
            ex, ey = size * math.cos(a), size * 0.72 * math.sin(a)
            pts.append((cx + ex * ca - ey * sa, cy + ex * sa + ey * ca))
        if edge:
            self.d.polygon(pts, fill=col, outline=edge)
        else:
            self.d.polygon(pts, fill=col)

    def blossom(self, cx, cy, r, petal_col, petal_edge, center_col):
        for i in range(5):
            a = 2 * math.pi * i / 5 - math.pi / 2
            px_, py_ = cx + math.cos(a) * r, cy + math.sin(a) * r
            self.rot_ellipse(px_, py_, r * 0.62, r * 0.62, a, petal_col, petal_edge)
        self.disc(cx, cy, r * 0.34, center_col)

    def bolt(self, pts, col, core):
        """Lightning bolt along polyline pts: outer color then bright core."""
        for i in range(len(pts) - 1):
            self.line(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], col, w=3)
        for i in range(len(pts) - 1):
            self.line(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], core, w=1)

    def bez(self, p0, p1, p2, t):
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1]
        return x, y


def upscale(im, k):
    return im.resize((im.width * k, im.height * k), Image.NEAREST)
