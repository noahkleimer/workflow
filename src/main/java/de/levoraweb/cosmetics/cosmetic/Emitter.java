package de.levoraweb.cosmetics.cosmetic;

/**
 * Gibt die Flächen eines Cosmetics in Modell-Koordinaten (Pixel) aus. Spiel ({@link CosmeticGeometry}) und
 * Vorschau-Werkzeug (tools/cosmetic-gen/preview) benutzen denselben Weg, sehen also immer gleich aus.
 */
public final class Emitter {
	/** Empfänger der Flächen. */
	public interface Sink {
		/**
		 * @param v    4 Ecken je x, y, z, u, v – von außen gesehen gegen den Uhrzeigersinn (wie Vanilla)
		 * @param n    4 Normalen je x, y, z
		 * @param glow leuchtet unabhängig vom Licht
		 */
		void quad(float[] v, float[] n, boolean glow);
	}

	/** Beide Ebenen eines Cosmetics: Stoff (nur Capes) und Modell. */
	public static void model(Cosmetic c, Pose pose, Motion m, float[][] parts, Sink s) {
		Model md = c.model;
		if (md == null || md.quads == 0) return;
		pose.reset();
		if (c.anim != null) c.anim.apply(pose, m);
		pose.compute(parts, fit(c.slot, m));
		float[] v = new float[20], n = new float[12];
		for (int q = 0; q < md.quads; q++) {
			boolean off = false;
			for (int k = 0; k < 4; k++) {
				int i = q * 4 + k;
				Pose.B b = pose.b[md.bone[i]];
				if (b.off) {
					off = true;
					break;
				}
				float[] a = b.m;
				float x = md.pos[i * 3], y = md.pos[i * 3 + 1], z = md.pos[i * 3 + 2];
				v[k * 5] = a[0] * x + a[1] * y + a[2] * z + a[3];
				v[k * 5 + 1] = a[4] * x + a[5] * y + a[6] * z + a[7];
				v[k * 5 + 2] = a[8] * x + a[9] * y + a[10] * z + a[11];
				v[k * 5 + 3] = md.uv[i * 2];
				v[k * 5 + 4] = md.uv[i * 2 + 1];
			}
			if (off || !normal(v, n)) continue;
			boolean glow = (md.flags[q] & Model.GLOW) != 0;
			if ((md.flags[q] & Model.DOUBLE) != 0) back(v, n, glow, s);
			s.quad(v, n, glow);
		}
	}

	/** Normale aus den Diagonalen (auch für zu Dreiecken entartete Vierecke). */
	private static boolean normal(float[] v, float[] n) {
		float ax = v[10] - v[0], ay = v[11] - v[1], az = v[12] - v[2];
		float bx = v[15] - v[5], by = v[16] - v[6], bz = v[17] - v[7];
		float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
		float l = (float) Math.sqrt(x * x + y * y + z * z);
		if (l < 1e-6f) return false;
		for (int k = 0; k < 12; k += 3) {
			n[k] = x / l;
			n[k + 1] = y / l;
			n[k + 2] = z / l;
		}
		return true;
	}

	/** Rückseite einer Fläche: Ecken in umgekehrter Reihenfolge, Normale gedreht. */
	static void back(float[] v, float[] n, boolean glow, Sink s) {
		float[] w = new float[20], o = new float[12];
		for (int k = 0; k < 4; k++) {
			System.arraycopy(v, (3 - k) * 5, w, k * 5, 5);
			for (int a = 0; a < 3; a++) o[k * 3 + a] = -n[(3 - k) * 3 + a];
		}
		s.quad(w, o, glow);
	}

	/** Platz für Rüstung: Hüte sitzen über dem Helm, Ketten, Capes und Flügel auf dem Brustpanzer. */
	private static float[] fit(Slot slot, Motion m) {
		float[] f = Mat.identity();
		if (slot == Slot.HAT && m.helmet) {
			Mat.translate(f, 0f, -4f, 0f);
			Mat.scale(f, 1.13f, 1.13f, 1.13f);
			Mat.translate(f, 0f, 4f, 0f);
		} else if (slot == Slot.CHAIN && m.chest) {
			Mat.scale(f, 1.1f, 1f, 1f);
			Mat.translate(f, 0f, 0f, -1.0f);
		} else if ((slot == Slot.BACK || slot == Slot.WINGS) && m.chest) {
			Mat.translate(f, 0f, 0f, 0.95f);
		} else {
			return null;
		}
		return f;
	}

	private Emitter() {
	}
}
