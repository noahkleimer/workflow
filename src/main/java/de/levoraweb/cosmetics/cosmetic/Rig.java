package de.levoraweb.cosmetics.cosmetic;

/**
 * Wiederverwendbare Bewegungen für Cosmetic-Teile auf Basis von {@link Motion}: Bänder aus mehreren
 * Segmenten, die im Fahrtwind wehen, Pendel (Quasten, Anhänger) und kleine Helfer.
 * Ein Band besteht aus Segmenten mit gemeinsamem Basis-Pivot; jedes Segment hängt am Ende des vorigen.
 */
final class Rig {
	static final float PI = (float) Math.PI;

	static float speed(Motion m) {
		return (float) Math.sqrt(m.fwd * m.fwd + m.side * m.side);
	}

	/** Wie stark der Fahrtwind über den Ruhewert hinaus zieht (0 im Stand). */
	static float wind(Motion m) {
		return Math.max(0f, m.trail - 0.18f);
	}

	/** Winkel (rx, + = nach hinten) von Band-Segment j: Fahrtwind, Wellenbewegung, Schleichen. */
	static float ribbonAngle(Motion m, int j, float phase, float rest, float windK) {
		float sp = speed(m);
		float wave = (float) Math.sin(m.t * (4.2f + sp * 2.6f) - j * 0.95f + phase)
				* (0.045f + sp * 0.05f) * (0.6f + 0.55f * j);
		float idle = (float) Math.sin(m.t * 1.7f + phase * 0.7f - j * 0.6f) * 0.03f * (1 + j);
		return rest + wind(m) * windK * (0.85f + 0.35f * j) + wave + idle + (m.sneak ? 0.22f : 0f);
	}

	/** Seitliches Ausschwingen (rz) von Segment j. */
	static float ribbonSide(Motion m, int j, float phase) {
		return (m.capeSide * 1.3f + m.swingZ * 0.35f) * (0.6f + 0.4f * j)
				+ (float) Math.sin(m.t * 2.9f + phase - j * 0.7f) * 0.025f * (1 + j);
	}

	/**
	 * Band-Segment {@code seg} einer Kette aus gleich langen Segmenten (Länge {@code len}) an der
	 * Basis-Pivot-Position des Pieces.
	 */
	static void ribbon(Cosmetic.Piece p, Motion m, int seg, float len, float phase, float rest, float windK) {
		float x = 0f, y = 0f, z = 0f;
		for (int j = 0; j < seg; j++) {
			float a = ribbonAngle(m, j, phase, rest, windK);
			float sd = ribbonSide(m, j, phase);
			float c = (float) Math.cos(a);
			y += len * c * (float) Math.cos(sd);
			z += len * (float) Math.sin(a);
			x -= len * c * (float) Math.sin(sd);
		}
		p.px = p.baseX + x;
		p.py = p.baseY + y;
		p.pz = p.baseZ + z;
		p.rx = p.baseRx + ribbonAngle(m, seg, phase, rest, windK);
		p.rz = p.baseRz + ribbonSide(m, seg, phase);
	}

	/** Pendel um den Pivot (Quaste, Anhänger): k = wie stark es dem Körper-Pendel folgt. */
	static void pendulum(Cosmetic.Piece p, Motion m, float k) {
		p.rx = p.baseRx + m.swingX * k;
		p.rz = p.baseRz + m.swingZ * k;
	}

	/** Index aus einer Ziffer im Tag (z. B. "r12" -> charAt(2) = 2). */
	static int digit(String tag, int i) {
		return tag.length() > i ? tag.charAt(i) - '0' : 0;
	}

	/** Pseudo-Zufall 0..1, deterministisch. */
	static float hash(float a, float b) {
		float h = (float) Math.sin(a * 127.1f + b * 311.7f) * 43758.547f;
		return h - (float) Math.floor(h);
	}

	private Rig() {
	}
}
