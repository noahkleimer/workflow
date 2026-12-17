package de.levoraweb.cosmetics.cosmetic;

/** Bausteine für Modelle aus Quadern (Scheiben, Ringe, Stacheln). Koordinaten in Modell-Pixeln. */
final class Shapes {
	static final float PI = (float) Math.PI;

	/** Gefüllte Scheibe in der XZ-Ebene (Streifen in z-Richtung), oben bei y, Höhe h. */
	static void disc(PieceBuilder b, String tag, float cx, float y, float cz, float r, float h, float step) {
		for (float z = -r; z < r - 1e-3f; z += step) {
			float zm = z + step / 2f;
			float half = (float) Math.sqrt(Math.max(0f, r * r - zm * zm));
			if (half < 0.05f) continue;
			b.box(tag, cx - half, y, cz + z, 2f * half, h, step);
		}
	}

	/** Ring aus Segmenten (Kreis in der XZ-Ebene), drehbar über den gemeinsamen Pivot. */
	static void ring(PieceBuilder b, String tag, float cx, float y, float cz, float r, float thick, float h, int n) {
		float seg = 2f * PI * r / n * 1.08f;
		for (int i = 0; i < n; i++) {
			float a = i * 2f * PI / n;
			b.boxRot(tag, cx, y, cz, 0, a, 0, -seg / 2f, -h / 2f, r - thick / 2f, seg, h, thick);
		}
	}

	/** Ring in der XY-Ebene (stehend, z. B. Kettenglied von vorne). */
	static void ringXY(PieceBuilder b, String tag, float cx, float cy, float z, float r, float thick, float d, int n) {
		float seg = 2f * PI * r / n * 1.1f;
		for (int i = 0; i < n; i++) {
			float a = i * 2f * PI / n;
			b.boxRot(tag, cx, cy, z, 0, 0, a, -seg / 2f, r - thick / 2f, -d / 2f, seg, thick, d);
		}
	}

	/** Spitz zulaufender Stachel ab Pivot, zeigt nach oben (-y) und wird um rx/rz gekippt. */
	static void spike(PieceBuilder b, String tag, float px, float py, float pz, float rx, float rz,
					  float len, float w, int c1, int c2) {
		int n = 3;
		for (int i = 0; i < n; i++) {
			float k = 1f - i / (float) n;
			float ww = w * k;
			b.color(i == n - 1 ? c2 : c1);
			b.boxRot(tag, px, py, pz, rx, 0, rz, -ww / 2f, -len * (i + 1) / n, -ww / 2f, ww, len / n + 0.05f, ww);
		}
	}

	/**
	 * Abgerundeter Körper (Ellipsoid) aus Schichten: je Schicht ein Kreuz aus zwei Quadern, dadurch
	 * achteckiger Querschnitt statt Würfel-Optik.
	 */
	static void blob(PieceBuilder b, String tag, float cx, float cy, float cz, float rx, float ry, float rz, int n) {
		for (int i = 0; i < n; i++) {
			float yy = -ry + (i + 0.5f) * 2f * ry / n;
			float k = (float) Math.sqrt(Math.max(0.08f, 1f - (yy / ry) * (yy / ry)));
			float h = 2f * ry / n + 0.02f;
			float y = cy + yy - ry / n;
			b.box(tag, cx - rx * k, y, cz - rz * k * 0.72f, 2f * rx * k, h, 2f * rz * k * 0.72f);
			b.box(tag, cx - rx * k * 0.72f, y, cz - rz * k, 2f * rx * k * 0.72f, h, 2f * rz * k);
		}
	}

	/** Kegel (spitz nach oben), Schichten mit wechselnden Farben möglich. */
	static void cone(PieceBuilder b, String tag, float cx, float baseY, float cz, float r, float height, int n,
					 int[] cols) {
		for (int i = 0; i < n; i++) {
			float k = 1f - i / (float) n;
			float rr = r * k;
			float h = height / n + 0.02f;
			b.color(cols[i % cols.length]);
			b.box(tag, cx - rr, baseY - (i + 1) * height / n, cz - rr * 0.72f, 2f * rr, h, 2f * rr * 0.72f);
			b.box(tag, cx - rr * 0.72f, baseY - (i + 1) * height / n, cz - rr, 2f * rr * 0.72f, h, 2f * rr);
		}
	}

	/** Haar-Kappe, die den Kopf oben, seitlich und hinten bedeckt. */
	static void hairCap(PieceBuilder b, int col, int dark) {
		b.color(col);
		b.box("hc", -4.3f, -8.6f, -4.3f, 8.6f, 1.6f, 8.6f);
		b.box("hc", -4.35f, -7.2f, 3.9f, 8.7f, 5.6f, 0.45f);
		b.box("hc", -4.35f, -7.2f, -2.2f, 0.45f, 3.4f, 6.4f);
		b.box("hc", 3.9f, -7.2f, -2.2f, 0.45f, 3.4f, 6.4f);
		b.color(dark);
		b.box("hc", -4.35f, -7.2f, -4.35f, 8.7f, 1.0f, 0.45f);
		// Pony-Strähnen
		b.color(col);
		for (int i = 0; i < 5; i++) {
			float x = -3.9f + i * 1.7f;
			float len = 1.4f + (i % 2) * 0.9f;
			b.box("hc", x, -6.3f, -4.45f, 1.3f, len, 0.5f);
		}
	}

	private Shapes() {
	}
}
