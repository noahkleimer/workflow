package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

import static de.levoraweb.cosmetics.cosmetic.Shapes.*;

/**
 * Ketten und Anhänger (am Körper; Brust vorne bei z = -2, Hals bei y = 0).
 * Der Anhänger hängt wie ein Pendel am Hals ({@link Motion#swingX}/{@link Motion#swingZ}): Beim
 * Laufen hüpft er, in Kurven schwingt er seitlich, beim Schleichen hängt er von der Brust weg.
 * Die Kettenglieder folgen ihm, je tiefer desto stärker.
 */
final class Chains {
	/** Ruhe-Pivot des Anhängers (unteres Ende der Kette). */
	private static final float PX = 0f, PY = 4.6f, PZ = -2.55f;
	/** Pendellänge vom Hals bis zum Anhänger. */
	private static final float LEN = 4.0f;

	private static void chain(String id, String name, String theme, int price, Consumer<PieceBuilder> d) {
		Cosmetics.add(new Cosmetic(id, name, Slot.CHAIN, Attach.BODY, d, Chains::anim), price, theme);
	}

	static void anim(Cosmetic.Piece p, Motion m) {
		char g = p.tag.charAt(0);
		float sx = m.swingX, sz = m.swingZ;
		// Anhänger-Position am Pendel: Hals N = (PX, PY - LEN, PZ), Drehung Rz·Rx auf (0, LEN, 0)
		float cx = (float) Math.cos(sx), snx = (float) Math.sin(sx);
		float y1 = LEN * cx, z1 = LEN * snx;
		float cz = (float) Math.cos(sz), snz = (float) Math.sin(sz);
		float bx = -y1 * snz, by = y1 * cz;
		float dX = bx, dY = by - LEN, dZ = z1;
		if (g == 'p' || g == 'g') {
			// Teile mit eigenem Pivot drehen mit dem Anhänger mit
			float ox = p.baseX - PX, oy = p.baseY - PY, oz = p.baseZ - PZ;
			float oy1 = oy * cx - oz * snx, oz1 = oy * snx + oz * cx;
			float ox2 = ox * cz - oy1 * snz, oy2 = ox * snz + oy1 * cz;
			p.px = PX + dX + ox2;
			p.py = PY + dY + oy2;
			p.pz = PZ + dZ + oz1;
			p.rx = p.baseRx + sx;
			p.rz = p.baseRz + sz;
			if (g == 'g') p.ry = p.baseRy + m.t * 1.2f;
		} else if (g == 'k') { // Kettenglieder folgen, je tiefer desto mehr
			float u = Math.max(0f, Math.min(1f, (p.baseY - 0.1f) / (PY - 0.1f)));
			float k = (float) Math.pow(u, 1.6f);
			p.px = p.baseX + dX * k;
			p.py = p.baseY + dY * k;
			p.pz = p.baseZ + dZ * k;
			p.rz = p.baseRz + sz * k * 0.6f;
		}
	}

	/** V-förmige Kette über die Schultern bis zum Anhänger-Pivot (Glieder abwechselnd gedreht). */
	static void vChain(PieceBuilder b, int c1, int c2, float size, int links) {
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i < links; i++) {
				float u = (i + 0.5f) / links;
				float x = s * 3.5f * (1f - u);
				float y = 0.1f + (PY - 0.55f) * (float) Math.pow(u, 0.9f);
				b.color(i % 2 == 0 ? c1 : c2);
				b.cube("k", x, y, -2.32f - u * 0.2f, size, (i % 2 == 0) ? s * 0.5f : PI / 4f);
			}
		}
		// Nacken: über die Schultern und hinten herum
		b.color(c1);
		b.box("k", -3.9f, -0.35f, -2.4f, 0.65f, 0.55f, 4.8f);
		b.box("k", 3.25f, -0.35f, -2.4f, 0.65f, 0.55f, 4.8f);
		b.box("k", -3.9f, -0.35f, 2.0f, 7.8f, 0.55f, 0.6f);
		b.color(c2);
		for (int i = 0; i < 5; i++) {
			b.box("k", -3.95f, -0.38f, -1.8f + i * 0.9f, 0.75f, 0.2f, 0.35f);
			b.box("k", 3.2f, -0.38f, -1.8f + i * 0.9f, 0.75f, 0.2f, 0.35f);
		}
	}

	private static void p(PieceBuilder b, String tag, float x, float y, float z, float w, float h, float d) {
		b.boxRot(tag, PX, PY, PZ, 0, 0, 0, x, y, z, w, h, d);
	}

	/** Kreisscheibe in der XY-Ebene (Münze), Mitte (0, cy) unter dem Pivot. */
	private static void coin(PieceBuilder b, String tag, float cy, float r, float z, float d, float step) {
		for (float y = -r; y < r - 1e-3f; y += step) {
			float ym = y + step / 2f;
			float half = (float) Math.sqrt(Math.max(0f, r * r - ym * ym));
			if (half < 0.05f) continue;
			p(b, tag, -half, cy + y, z, 2f * half, step + 0.01f, d);
		}
	}

	/** Pixelbild ('X') zentriert unter dem Pivot. */
	private static void pix(PieceBuilder b, String tag, float y0, float z, float cell, float d, String... rows) {
		int w = 0;
		for (String r : rows) w = Math.max(w, r.length());
		float x0 = -w * cell / 2f;
		for (int ry = 0; ry < rows.length; ry++) {
			String r = rows[ry];
			int start = -1;
			for (int c = 0; c <= r.length(); c++) {
				boolean on = c < r.length() && r.charAt(c) == 'X';
				if (on && start < 0) start = c;
				if (!on && start >= 0) {
					p(b, tag, x0 + start * cell, y0 + ry * cell, z, (c - start) * cell, cell, d);
					start = -1;
				}
			}
		}
	}

	/** Öse oben am Anhänger. */
	private static void bail(PieceBuilder b, String tag, int c, int dark) {
		b.color(c);
		p(b, tag, -0.45f, -0.15f, -0.35f, 0.9f, 0.3f, 0.5f);
		p(b, tag, -0.45f, -0.15f, -0.35f, 0.25f, 0.85f, 0.5f);
		p(b, tag, 0.2f, -0.15f, -0.35f, 0.25f, 0.85f, 0.5f);
		b.color(dark);
		p(b, tag, -0.55f, 0.55f, -0.4f, 1.1f, 0.3f, 0.6f);
	}

	// ================================================================== Anhänger

	private static void klm(PieceBuilder b) {
		int K = 0x18181C, K2 = 0x2A2A32, KH = 0x3C3C46, R = 0xE8182E, RD = 0x8E0E1C;
		vChain(b, K, R, 0.55f, 11);
		bail(b, "p", 0xB8BCC6, 0x6A7080);
		// Plakette mit Fase
		b.color(K);
		p(b, "p", -1.9f, 0.85f, -0.45f, 3.8f, 2.5f, 0.5f);
		p(b, "p", -1.7f, 0.65f, -0.45f, 3.4f, 2.9f, 0.5f);
		b.color(KH);
		p(b, "p", -1.7f, 0.65f, -0.5f, 3.4f, 0.2f, 0.1f);
		b.color(K2);
		p(b, "p", -1.7f, 3.35f, -0.5f, 3.4f, 0.2f, 0.1f);
		// Leuchtender Rand
		b.color(R).glow(true);
		p(b, "p", -1.75f, 0.95f, -0.56f, 3.5f, 0.14f, 0.1f);
		p(b, "p", -1.75f, 3.06f, -0.56f, 3.5f, 0.14f, 0.1f);
		p(b, "p", -1.75f, 0.95f, -0.56f, 0.14f, 2.25f, 0.1f);
		p(b, "p", 1.61f, 0.95f, -0.56f, 0.14f, 2.25f, 0.1f);
		// KLM in Pixeln
		pix(b, "p", 1.3f, -0.6f, 0.28f, 0.1f,
				"X.X.X...X.X",
				"X.X.X...XXX",
				"XX..X...XXX",
				"X.X.X...X.X",
				"X.X.XXX.X.X");
		// Kleiner roter Edelstein unten
		b.color(RD).glow(false);
		p(b, "p", -0.4f, 3.45f, -0.4f, 0.8f, 0.5f, 0.45f);
		b.color(R).glow(true);
		b.boxRot("p", PX, PY + 4.25f, PZ - 0.2f, 0, 0, PI / 4f, -0.35f, -0.35f, -0.25f, 0.7f, 0.7f, 0.5f);
		b.glow(false);
	}

	private static void pirate(PieceBuilder b) {
		int G = 0xF5C542, GL = 0xFFE58A, GD = 0xB8860B, GDD = 0x8A6208, W = 0xF4F1E6, K = 0x1A1A1A,
				S = 0xE9C46A, R = 0xD62828;
		vChain(b, G, GD, 0.7f, 10);
		bail(b, "p", G, GD);
		float cy = 2.45f;
		// Münze: Rand, Fläche, Glanz
		b.color(GDD);
		coin(b, "p", cy, 1.95f, -0.25f, 0.55f, 0.3f);
		b.color(GD);
		coin(b, "p", cy, 1.85f, -0.35f, 0.2f, 0.3f);
		b.color(G);
		coin(b, "p", cy, 1.5f, -0.45f, 0.2f, 0.3f);
		b.color(GL);
		p(b, "p", -1.2f, cy - 1.3f, -0.5f, 0.8f, 0.25f, 0.1f);
		p(b, "p", -1.45f, cy - 1.0f, -0.5f, 0.3f, 0.6f, 0.1f);
		// Totenkopf mit Strohhut und gekreuzten Knochen
		b.color(W);
		p(b, "p", -0.85f, cy - 0.45f, -0.6f, 1.7f, 1.2f, 0.15f);
		p(b, "p", -0.55f, cy + 0.75f, -0.6f, 1.1f, 0.4f, 0.15f);
		b.boxRot("p", PX, PY + cy + 0.9f, PZ - 0.6f, 0, 0, 0.6f, -1.3f, -0.12f, -0.02f, 2.6f, 0.25f, 0.12f);
		b.boxRot("p", PX, PY + cy + 0.9f, PZ - 0.6f, 0, 0, -0.6f, -1.3f, -0.12f, -0.02f, 2.6f, 0.25f, 0.12f);
		b.color(K);
		p(b, "p", -0.6f, cy - 0.05f, -0.66f, 0.45f, 0.45f, 0.1f);
		p(b, "p", 0.15f, cy - 0.05f, -0.66f, 0.45f, 0.45f, 0.1f);
		p(b, "p", -0.1f, cy + 0.5f, -0.66f, 0.2f, 0.2f, 0.1f);
		b.color(S);
		p(b, "p", -1.25f, cy - 0.75f, -0.66f, 2.5f, 0.32f, 0.14f);
		p(b, "p", -0.75f, cy - 1.25f, -0.66f, 1.5f, 0.52f, 0.14f);
		b.color(R);
		p(b, "p", -0.76f, cy - 0.88f, -0.7f, 1.52f, 0.16f, 0.1f);
	}

	private static void crystal(PieceBuilder b) {
		int C = 0x2B2B33, M = 0x9AA0AA, MD = 0x5E646E, G1 = 0xB5FFD9, G2 = 0x4BE39A, G3 = 0x1E9E62, G4 = 0x0E6B40;
		vChain(b, C, 0x3A3A44, 0.45f, 12);
		// Metallkappe
		b.color(M);
		p(b, "g", -0.45f, -0.1f, -0.45f, 0.9f, 0.5f, 0.9f);
		b.color(MD);
		p(b, "g", -0.55f, 0.35f, -0.55f, 1.1f, 0.3f, 1.1f);
		// Facettierter Kristall (Achteck-Querschnitt, nach unten spitz)
		float[] w = {0.9f, 1.35f, 1.6f, 1.6f, 1.45f, 1.15f, 0.8f, 0.45f, 0.2f};
		b.glow(true);
		for (int i = 0; i < w.length; i++) {
			float y = 0.65f + i * 0.5f;
			b.color(i < 2 ? G1 : i < 4 ? G2 : i < 7 ? G3 : G4);
			p(b, "g", -w[i] / 2f, y, -w[i] * 0.36f, w[i], 0.51f, w[i] * 0.72f);
			b.color(i < 3 ? G1 : i < 6 ? G2 : G3);
			p(b, "g", -w[i] * 0.36f, y, -w[i] / 2f, w[i] * 0.72f, 0.51f, w[i]);
		}
		b.color(0xFFFFFF);
		p(b, "g", -0.45f, 1.25f, -0.82f, 0.25f, 1.0f, 0.1f);
		b.glow(false);
	}

	private static void dragonBall(PieceBuilder b) {
		int G = 0xF5C542, GD = 0xC8931E, O = 0xFF9A1F, OL = 0xFFC46A, OD = 0xE2700C, R = 0xE5261F;
		vChain(b, G, GD, 0.6f, 10);
		bail(b, "p", G, GD);
		float cy = 2.5f, r = 1.75f;
		// Kugel aus Schichten (Kugel-Querschnitt), oben heller
		b.glow(true);
		int n = 7;
		for (int i = 0; i < n; i++) {
			float y = -r + (i + 0.5f) * 2f * r / n;
			float half = (float) Math.sqrt(Math.max(0f, r * r - y * y));
			b.color(i < 2 ? OL : i < 5 ? O : OD);
			p(b, "p", -half, cy + y - r / n, -half * 0.75f - 0.3f, 2f * half, 2f * r / n + 0.01f, 1.5f * half);
			p(b, "p", -half * 0.75f, cy + y - r / n, -half - 0.3f, 1.5f * half, 2f * r / n + 0.01f, 2f * half);
		}
		b.color(0xFFF2D6);
		p(b, "p", -1.0f, cy - 1.1f, -2.08f, 0.55f, 0.45f, 0.1f);
		p(b, "p", -1.15f, cy - 0.65f, -2.05f, 0.3f, 0.3f, 0.1f);
		// Vier Sterne
		b.color(R);
		float[][] st = {{-0.55f, -0.35f}, {0.45f, -0.35f}, {-0.55f, 0.55f}, {0.45f, 0.55f}};
		for (float[] s : st) {
			p(b, "p", s[0] - 0.25f, cy + s[1] - 0.1f, -2.08f, 0.5f, 0.2f, 0.1f);
			p(b, "p", s[0] - 0.1f, cy + s[1] - 0.25f, -2.08f, 0.2f, 0.5f, 0.1f);
		}
		b.glow(false);
		// Goldene Fassung (Krallen)
		b.color(GD);
		p(b, "p", -0.6f, cy - r - 0.2f, -0.9f, 1.2f, 0.4f, 1.2f);
		b.color(G);
		for (int s = -1; s <= 1; s += 2) {
			b.boxRot("p", PX + s * 0.5f, PY + cy - r, PZ - 0.3f, 0, 0, s * -0.55f, -0.15f, 0, -0.15f, 0.3f, 1.3f, 0.3f);
		}
		p(b, "p", -0.15f, cy - r - 0.1f, -2.05f, 0.3f, 1.1f, 0.3f);
	}

	private static void hanafuda(PieceBuilder b) {
		int W = 0xF6F0E2, WD = 0xD9CFB6, R = 0xD7263D, RL = 0xF04A5E, K = 0x1A1A1A, GN = 0x4FB286, WO = 0x8A5A2E;
		vChain(b, 0xC0272D, 0x8E1B20, 0.45f, 12);
		bail(b, "p", 0xC9A45A, 0x8A6A2A);
		// Karte mit Holzrand
		b.color(WO);
		p(b, "p", -1.35f, 0.65f, -0.3f, 2.7f, 4.1f, 0.35f);
		b.color(W);
		p(b, "p", -1.2f, 0.8f, -0.4f, 2.4f, 3.8f, 0.2f);
		b.color(WD);
		p(b, "p", -1.2f, 4.45f, -0.42f, 2.4f, 0.15f, 0.1f);
		// Rote aufgehende Sonne
		b.color(R);
		for (int i = 0; i < 6; i++) {
			float y = -0.9f + i * 0.3f + 0.15f;
			float half = (float) Math.sqrt(Math.max(0, 0.95f - y * y));
			p(b, "p", -half, 2.0f + y - 0.15f, -0.5f, 2f * half, 0.31f, 0.12f);
		}
		b.color(RL);
		p(b, "p", -0.55f, 1.3f, -0.55f, 0.4f, 0.3f, 0.08f);
		// Strahlenlinien und Horizont
		b.color(K);
		p(b, "p", -1.2f, 3.1f, -0.52f, 2.4f, 0.22f, 0.1f);
		p(b, "p", -1.2f, 3.6f, -0.52f, 2.4f, 0.22f, 0.1f);
		p(b, "p", -1.2f, 4.1f, -0.52f, 2.4f, 0.22f, 0.1f);
		b.color(GN);
		p(b, "p", -1.2f, 0.8f, -0.52f, 2.4f, 0.25f, 0.1f);
		p(b, "p", -1.2f, 0.8f, -0.52f, 0.22f, 2.0f, 0.1f);
		p(b, "p", 0.98f, 0.8f, -0.52f, 0.22f, 2.0f, 0.1f);
		// Kleine Quaste unten
		b.color(R);
		p(b, "p", -0.12f, 4.75f, -0.25f, 0.24f, 0.6f, 0.24f);
		p(b, "p", -0.3f, 5.3f, -0.4f, 0.6f, 0.9f, 0.5f);
	}

	static void register() {
		chain("chain_klm", "KLM Kette", "KLM", 0, Chains::klm);
		chain("chain_pirate", "Piraten-Dublone", "One Piece", 450, Chains::pirate);
		chain("chain_crystal", "Kristall-Kette", "Naruto", 450, Chains::crystal);
		chain("chain_dragonball", "Dragonball-Kette", "Dragon Ball", 500, Chains::dragonBall);
		chain("chain_hanafuda", "Hanafuda-Anhänger", "Demon Slayer", 400, Chains::hanafuda);
	}

	private Chains() {
	}
}
