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

	// ------------------------------------------------------------------ One Piece: Dublone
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

	// ------------------------------------------------------------------ One Piece: Drei Schwerter
	private static void katanas(PieceBuilder b) {
		int S = 0xD8DEE8, SL = 0xFFFFFF, SD = 0x8E96A6, W = 0xF4F0E4, K = 0x1A1A1E, R = 0xB0182A, G = 0xF2C14E, BK = 0x2A2A30;
		vChain(b, 0x2A2D38, 0x5A6070, 0.5f, 12);
		bail(b, "p", 0xB8BCC6, 0x6A7080);
		// drei gekreuzte Mini-Katanas (Griffwicklung in Weiß, Schwarz, Rot)
		int[] wrap = {W, K, R};
		float[] ang = {-0.75f, 0f, 0.75f};
		float cy = PY + 2.4f;
		for (int q = 0; q < 3; q++) {
			float a = ang[q];
			float zq = -0.45f - (q == 1 ? 0.25f : 0f);
			b.color(BK);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.2f, -2.15f, zq, 0.4f, 0.25f, 0.25f);
			b.color(wrap[q]);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.22f, -1.9f, zq, 0.44f, 1.1f, 0.25f);
			b.color(K);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.23f, -1.6f, zq - 0.02f, 0.46f, 0.12f, 0.06f);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.23f, -1.2f, zq - 0.02f, 0.46f, 0.12f, 0.06f);
			b.color(G);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.42f, -0.8f, zq - 0.03f, 0.84f, 0.2f, 0.31f);
			b.color(S);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.15f, -0.6f, zq + 0.03f, 0.3f, 2.4f, 0.18f);
			b.color(SL);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.15f, -0.6f, zq, 0.1f, 2.4f, 0.04f);
			b.color(SD);
			b.boxRot("p", PX, cy, PZ, 0, 0, a, -0.08f, 1.8f, zq + 0.03f, 0.16f, 0.3f, 0.18f);
		}
	}

	// ------------------------------------------------------------------ One Piece: Rote Perlenkette
	private static void beads(PieceBuilder b) {
		int R = 0xC81E28, RL = 0xF0484A, RD = 0x8A1018, Y = 0xF2C14E;
		// Große rote Perlen über Brust und Nacken
		for (int s = -1; s <= 1; s += 2) {
			int n = 7;
			for (int i = 0; i < n; i++) {
				float u = (i + 0.5f) / n;
				float x = s * 3.6f * (1f - u);
				float y = 0.2f + (PY + 0.4f) * (float) Math.pow(u, 0.85f);
				b.color(i % 2 == 0 ? R : RL);
				b.box("k", x - 0.48f, y - 0.48f, -2.85f - u * 0.15f, 0.96f, 0.96f, 0.96f);
				b.color(0xFFB0A8);
				b.box("k", x - 0.3f, y - 0.35f, -2.88f - u * 0.15f, 0.25f, 0.25f, 0.05f);
			}
		}
		b.color(R);
		for (int i = 0; i < 5; i++) {
			b.box("k", -4.1f, -0.5f, -2.0f + i * 0.95f, 0.85f, 0.85f, 0.85f);
			b.box("k", 3.25f, -0.5f, -2.0f + i * 0.95f, 0.85f, 0.85f, 0.85f);
		}
		for (int i = 0; i < 8; i++) b.box("k", -3.6f + i * 0.95f, -0.5f, 2.0f, 0.85f, 0.85f, 0.85f);
		// Mittlere Perle (größer) mit kleinem Goldring, pendelt
		b.color(Y);
		p(b, "p", -0.25f, -0.1f, -0.6f, 0.5f, 0.5f, 0.5f);
		b.color(RD);
		p(b, "p", -0.75f, 0.35f, -0.85f, 1.5f, 1.5f, 1.2f);
		b.color(R);
		p(b, "p", -0.65f, 0.45f, -0.95f, 1.3f, 1.3f, 1.2f);
		b.color(0xFFB0A8);
		p(b, "p", -0.45f, 0.6f, -1.0f, 0.35f, 0.35f, 0.08f);
	}

	// ------------------------------------------------------------------ Blue Lock: Puzzleteil
	private static void puzzle(PieceBuilder b) {
		int G = 0xF5C542, GL = 0xFFE58A, GD = 0xC99A2E, B = 0x1E4FD8, BL = 0x5CA8FF;
		vChain(b, 0x1A2248, B, 0.5f, 12);
		bail(b, "p", G, GD);
		float cy = 0.9f;
		// Puzzleteil: Quadrat, oben Nase eingelassen, rechts Nase ab, unten Nase ab
		b.color(GD);
		p(b, "p", -1.55f, cy + 0.55f, -0.3f, 3.1f, 3.1f, 0.55f);
		b.color(G);
		p(b, "p", -1.45f, cy + 0.65f, -0.42f, 2.9f, 2.9f, 0.2f);
		p(b, "p", 1.45f, cy + 1.55f, -0.42f, 0.9f, 1.1f, 0.2f);
		p(b, "p", -0.55f, cy + 3.55f, -0.42f, 1.1f, 0.9f, 0.2f);
		b.color(GD);
		p(b, "p", 1.45f, cy + 1.45f, -0.3f, 1.0f, 1.3f, 0.55f);
		p(b, "p", -0.65f, cy + 3.45f, -0.3f, 1.3f, 1.0f, 0.55f);
		// Aussparung links (dunkel)
		b.color(0x5A4410);
		p(b, "p", -1.47f, cy + 1.6f, -0.44f, 0.7f, 1.0f, 0.1f);
		b.color(GL);
		p(b, "p", -1.45f, cy + 0.65f, -0.46f, 2.9f, 0.2f, 0.06f);
		// Blaues Blitz-Symbol (Ego)
		b.color(B).glow(true);
		p(b, "p", -0.1f, cy + 1.0f, -0.5f, 0.8f, 0.5f, 0.08f);
		p(b, "p", -0.4f, cy + 1.5f, -0.5f, 0.8f, 0.5f, 0.08f);
		p(b, "p", -0.1f, cy + 2.0f, -0.5f, 0.8f, 0.5f, 0.08f);
		p(b, "p", -0.4f, cy + 2.5f, -0.5f, 0.8f, 0.5f, 0.08f);
		b.color(BL);
		p(b, "p", 0.2f, cy + 1.05f, -0.54f, 0.25f, 0.25f, 0.05f);
		b.glow(false);
	}

	// ------------------------------------------------------------------ Blue Lock: Goldener Schuh
	private static void boot(PieceBuilder b) {
		int G = 0xF5C542, GL = 0xFFF0A8, GD = 0xC99A2E, GDD = 0x8A6208, W = 0xF4F4F4, B = 0x1E4FD8;
		vChain(b, 0x1A2248, G, 0.5f, 12);
		bail(b, "p", G, GD);
		float cy = 0.8f;
		// Schaft
		b.color(G);
		p(b, "p", -0.9f, cy, -0.55f, 1.8f, 2.0f, 0.8f);
		b.color(GD);
		p(b, "p", -0.95f, cy, -0.58f, 1.9f, 0.3f, 0.84f);
		// Fuß nach vorne (im Bild nach links), Spitze
		b.color(G);
		p(b, "p", -2.5f, cy + 1.6f, -0.55f, 3.4f, 1.2f, 0.8f);
		p(b, "p", -2.9f, cy + 1.9f, -0.55f, 0.6f, 0.9f, 0.8f);
		b.color(GL);
		p(b, "p", -2.3f, cy + 1.65f, -0.62f, 1.8f, 0.2f, 0.06f);
		p(b, "p", -0.75f, cy + 0.2f, -0.62f, 0.2f, 1.6f, 0.06f);
		// Schnürung und blauer Streifen
		b.color(W);
		for (int q = 0; q < 3; q++) p(b, "p", -0.6f + q * 0.1f - 1.1f * (q == 2 ? 1 : 0), cy + 0.6f + q * 0.45f, -0.62f, 0.9f, 0.15f, 0.06f);
		b.color(B);
		p(b, "p", 0.35f, cy + 0.4f, -0.62f, 0.25f, 2.2f, 0.06f);
		// Sohle mit Stollen
		b.color(GDD);
		p(b, "p", -2.9f, cy + 2.8f, -0.55f, 3.8f, 0.3f, 0.8f);
		for (int q = 0; q < 4; q++) p(b, "p", -2.6f + q * 0.95f, cy + 3.1f, -0.45f, 0.35f, 0.3f, 0.6f);
		// Glitzer
		b.color(GL).glow(true);
		b.boxRot("g", PX, PY + cy + 0.4f, PZ - 0.7f, 0, 0, PI / 4f, -0.25f, -0.25f, -0.05f, 0.5f, 0.5f, 0.1f);
		b.glow(false);
	}

	static void register() {
		chain("chain_pirate", "Piraten-Dublone", "One Piece", 450, Chains::pirate);
		chain("chain_katana", "Drei-Schwerter-Anhänger", "One Piece", 500, Chains::katanas);
		chain("chain_beads", "Rote Perlenkette", "One Piece", 400, Chains::beads);
		chain("chain_puzzle", "Ego-Puzzleteil", "Blue Lock", 450, Chains::puzzle);
		chain("chain_boot", "Goldener Schuh", "Blue Lock", 600, Chains::boot);
	}

	private Chains() {
	}
}
