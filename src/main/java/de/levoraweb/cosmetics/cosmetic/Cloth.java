package de.levoraweb.cosmetics.cosmetic;

/**
 * Cape als Stoffnetz: Die Winkel aus der Physik ({@link Motion#cape}) biegen die Mittellinie, dazu kommen
 * Längsfalten, wandernde Wellen im Fahrtwind und flatternde Ecken. Außenseite und Futter liegen in einer
 * Textur nebeneinander (links Motiv, rechts Futter).
 */
public final class Cloth {
	private static final int NX = 10, NY = 20;
	private static final float PI = (float) Math.PI;

	public final String texture;
	public final int frames;
	public final float fps;
	/** Ausgefranster Rand (Fell): beide Seiten sichtbar, keine Saumkante. */
	private final boolean shaggy;
	private final float top, bottom, len, fold, thick;

	/**
	 * @param top,bottom Breite oben und am Saum (Pixel)
	 * @param fold       Tiefe der Längsfalten (Pixel)
	 */
	Cloth(String texture, int frames, float fps, boolean shaggy, float top, float bottom, float len, float fold, float thick) {
		this.texture = texture;
		this.frames = frames;
		this.fps = fps;
		this.shaggy = shaggy;
		this.top = top;
		this.bottom = bottom;
		this.len = len;
		this.fold = fold;
		this.thick = thick;
	}

	public String texture(float t) {
		return frames <= 1 ? texture : texture + "_" + Math.floorMod((int) (t * fps), frames);
	}

	private static float sin(float a) {
		return (float) Math.sin(a);
	}

	public void emit(Motion m, float[][] parts, Emitter.Sink s) {
		float[] body = Mat.part(parts[Attach.BODY.ordinal()]);
		int w = NX + 1, h = NY + 1;
		float[] in = new float[w * h * 3], out = new float[w * h * 3], nr = new float[w * h * 3];
		float t = m.t, z0 = 2.42f + (m.chest ? 0.95f : 0f);
		float speed = (float) Math.sqrt(m.fwd * m.fwd + m.side * m.side) + Math.max(0f, -m.vy) * 0.8f;
		float gust = Math.min(1f, speed / 6f);
		float cx = 0f, cy = 0.15f, cz = z0, step = len / NY;
		for (int j = 0; j < h; j++) {
			float v = j / (float) NY;
			// Winkel zwischen den Physik-Segmenten weich überblenden
			float q = v * (Motion.CAPE_SEGS - 1);
			int k = Math.min(Motion.CAPE_SEGS - 2, (int) q);
			float th = m.cape[k] + (m.cape[k + 1] - m.cape[k]) * (q - k);
			float sd = m.capeSide * v;
			float ct = (float) Math.cos(th), st = sin(th), cs = (float) Math.cos(sd), ss = sin(sd);
			if (j > 0) {
				cx -= step * ct * ss;
				cy += step * ct * cs;
				cz += step * st;
			}
			float wide = top + (bottom - top) * (float) Math.pow(v, 0.75);
			float room = Math.max(0.05f, cz - 2.3f); // Abstand zum Rücken: Falten nie in den Körper
			for (int i = 0; i < w; i++) {
				float u = i / (float) NX, e = 2f * u - 1f;
				float d = fold * (0.12f + 0.88f * v) * (float) Math.cos(2f * PI * 2.5f * u + 0.5f * sin(t * 0.8f) + v * 0.9f);
				d += (0.10f + 0.75f * gust) * v * sin(t * (2.6f + gust * 6.5f) - v * 5.2f + u * 2.4f);
				d += (0.12f + 0.55f * gust) * v * v * v * e * e * sin(t * (3.4f + gust * 8f) + (u < 0.5f ? 0f : 2.1f));
				d -= (0.75f - 0.45f * v) * e * e; // liegt um die Schultern
				if (d < -room && Math.abs(e) < 0.8f) d = -room;
				float x = e * wide * 0.5f;
				int o = (j * w + i) * 3;
				in[o] = cx + cs * x;
				in[o + 1] = cy + ss * x - st * d;
				in[o + 2] = cz + ct * d;
			}
		}
		// weiche Normalen aus dem Netz, Außenseite um die Stoffdicke versetzt
		for (int j = 0; j < h; j++) {
			for (int i = 0; i < w; i++) {
				int a = (j * w + Math.max(0, i - 1)) * 3, b = (j * w + Math.min(NX, i + 1)) * 3;
				int c = (Math.max(0, j - 1) * w + i) * 3, d = (Math.min(NY, j + 1) * w + i) * 3;
				float ux = in[b] - in[a], uy = in[b + 1] - in[a + 1], uz = in[b + 2] - in[a + 2];
				float vx = in[d] - in[c], vy = in[d + 1] - in[c + 1], vz = in[d + 2] - in[c + 2];
				float x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx;
				float l = (float) Math.sqrt(x * x + y * y + z * z);
				int o = (j * w + i) * 3;
				nr[o] = x / l;
				nr[o + 1] = y / l;
				nr[o + 2] = z / l;
				for (int r = 0; r < 3; r++) out[o + r] = in[o + r] + nr[o + r] * thick;
			}
		}
		transform(body, in, true);
		transform(body, out, true);
		transform(body, nr, false);

		float hx = 0.5f / 160f, hy = 0.5f / 128f;
		float[] q = new float[20], n = new float[12];
		for (int j = 0; j < NY; j++) {
			float v0 = hy + (1f - 2f * hy) * j / NY, v1 = hy + (1f - 2f * hy) * (j + 1) / NY;
			for (int i = 0; i < NX; i++) {
				int a = j * w + i, b = a + 1, c = a + w, d = c + 1;
				// Außenseite: von hinten gesehen ist +x links
				float u0 = 0.5f - hx - (0.5f - 2f * hx) * i / NX, u1 = 0.5f - hx - (0.5f - 2f * hx) * (i + 1) / NX;
				set(q, n, 0, out, nr, a, 1f, u0, v0);
				set(q, n, 1, out, nr, b, 1f, u1, v0);
				set(q, n, 2, out, nr, d, 1f, u1, v1);
				set(q, n, 3, out, nr, c, 1f, u0, v1);
				if (shaggy) Emitter.back(q, n, false, s);
				s.quad(q, n, false);
				// Futter
				float w0 = 0.5f + hx + (0.5f - 2f * hx) * i / NX, w1 = 0.5f + hx + (0.5f - 2f * hx) * (i + 1) / NX;
				set(q, n, 0, in, nr, b, -1f, w1, v0);
				set(q, n, 1, in, nr, a, -1f, w0, v0);
				set(q, n, 2, in, nr, c, -1f, w0, v1);
				set(q, n, 3, in, nr, d, -1f, w1, v1);
				if (shaggy) Emitter.back(q, n, false, s);
				s.quad(q, n, false);
			}
		}
		if (shaggy) return;
		// Saum: seitlich und unten zwischen Außenstoff und Futter
		for (int j = 0; j < NY; j++) {
			float v0 = hy + (1f - 2f * hy) * j / NY, v1 = hy + (1f - 2f * hy) * (j + 1) / NY;
			int a = j * w, c = a + w, b = a + NX, d = c + NX;
			edge(q, n, s, in, out, a, c, false, 0.5f - 2f * hx, v0, v1);
			edge(q, n, s, in, out, b, d, true, 2f * hx, v0, v1);
		}
		int r = NY * w;
		for (int i = 0; i < NX; i++) {
			float u0 = 0.5f - hx - (0.5f - 2f * hx) * i / NX, u1 = 0.5f - hx - (0.5f - 2f * hx) * (i + 1) / NX;
			put(q, 0, in, r + i + 1, u1, 1f - hy);
			put(q, 1, in, r + i, u0, 1f - hy);
			put(q, 2, out, r + i, u0, 1f - hy);
			put(q, 3, out, r + i + 1, u1, 1f - hy);
			face(q, n);
			s.quad(q, n, false);
		}
	}

	private static void edge(float[] q, float[] n, Emitter.Sink s, float[] in, float[] out, int a, int c, boolean right,
							 float u, float v0, float v1) {
		put(q, 0, right ? out : in, a, u, v0);
		put(q, 1, right ? in : out, a, u, v0);
		put(q, 2, right ? in : out, c, u, v1);
		put(q, 3, right ? out : in, c, u, v1);
		face(q, n);
		s.quad(q, n, false);
	}

	private static void put(float[] q, int k, float[] p, int i, float u, float v) {
		System.arraycopy(p, i * 3, q, k * 5, 3);
		q[k * 5 + 3] = u;
		q[k * 5 + 4] = v;
	}

	private static void set(float[] q, float[] n, int k, float[] p, float[] nr, int i, float sign, float u, float v) {
		put(q, k, p, i, u, v);
		for (int a = 0; a < 3; a++) n[k * 3 + a] = nr[i * 3 + a] * sign;
	}

	private static void face(float[] v, float[] n) {
		float ax = v[10] - v[0], ay = v[11] - v[1], az = v[12] - v[2];
		float bx = v[15] - v[5], by = v[16] - v[6], bz = v[17] - v[7];
		float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
		float l = Math.max(1e-6f, (float) Math.sqrt(x * x + y * y + z * z));
		for (int k = 0; k < 12; k += 3) {
			n[k] = x / l;
			n[k + 1] = y / l;
			n[k + 2] = z / l;
		}
	}

	private static void transform(float[] m, float[] p, boolean point) {
		float w = point ? 1f : 0f;
		for (int i = 0; i < p.length; i += 3) {
			float x = p[i], y = p[i + 1], z = p[i + 2];
			p[i] = m[0] * x + m[1] * y + m[2] * z + m[3] * w;
			p[i + 1] = m[4] * x + m[5] * y + m[6] * z + m[7] * w;
			p[i + 2] = m[8] * x + m[9] * y + m[10] * z + m[11] * w;
		}
	}
}
