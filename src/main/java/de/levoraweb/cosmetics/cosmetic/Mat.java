package de.levoraweb.cosmetics.cosmetic;

/** Affine 3x4-Matrix als float[12] (zeilenweise); Operationen multiplizieren von rechts wie im PoseStack. */
final class Mat {
	static float[] identity() {
		return new float[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
	}

	static void set(float[] d, float[] s) {
		System.arraycopy(s, 0, d, 0, 12);
	}

	static void translate(float[] m, float x, float y, float z) {
		m[3] += m[0] * x + m[1] * y + m[2] * z;
		m[7] += m[4] * x + m[5] * y + m[6] * z;
		m[11] += m[8] * x + m[9] * y + m[10] * z;
	}

	static void scale(float[] m, float x, float y, float z) {
		for (int r = 0; r < 12; r += 4) {
			m[r] *= x;
			m[r + 1] *= y;
			m[r + 2] *= z;
		}
	}

	/** Wie JOML rotateZYX: m = m · Rz · Ry · Rx. */
	static void rotate(float[] m, float rx, float ry, float rz) {
		if (rz != 0f) turn(m, 0, 1, rz);
		if (ry != 0f) turn(m, 2, 0, ry);
		if (rx != 0f) turn(m, 1, 2, rx);
	}

	/** Drehung in der Ebene der Spalten a -> b. */
	private static void turn(float[] m, int a, int b, float w) {
		float c = (float) Math.cos(w), s = (float) Math.sin(w);
		for (int r = 0; r < 12; r += 4) {
			float p = m[r + a], q = m[r + b];
			m[r + a] = p * c + q * s;
			m[r + b] = q * c - p * s;
		}
	}

	/** out = a · b */
	static void mul(float[] out, float[] a, float[] b) {
		for (int r = 0; r < 12; r += 4) {
			float x = a[r], y = a[r + 1], z = a[r + 2], w = a[r + 3];
			out[r] = x * b[0] + y * b[4] + z * b[8];
			out[r + 1] = x * b[1] + y * b[5] + z * b[9];
			out[r + 2] = x * b[2] + y * b[6] + z * b[10];
			out[r + 3] = x * b[3] + y * b[7] + z * b[11] + w;
		}
	}

	/** Matrix eines Körperteils: x, y, z, xRot, yRot, zRot (Modell-Pixel, Radiant). */
	static float[] part(float[] p) {
		float[] m = identity();
		m[3] = p[0];
		m[7] = p[1];
		m[11] = p[2];
		rotate(m, p[3], p[4], p[5]);
		return m;
	}

	private Mat() {
	}
}
