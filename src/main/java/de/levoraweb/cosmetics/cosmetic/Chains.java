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

	// ------------------------------------------------------------------ Neon Gamer: Gamepad
	private static void controller(PieceBuilder b) {
		int K = 0x1C1E26, K2 = 0x2C2F3A, KH = 0x434858, C = 0x2AF5FF, M = 0xFF2BD6;
		vChain(b, 0x2A2D38, C, 0.5f, 12);
		bail(b, "p", 0xB8BCC6, 0x6A7080);
		float cy = 1.0f;
		// Gehäuse mit Griffen
		b.color(K);
		p(b, "p", -2.3f, cy, -0.45f, 4.6f, 1.9f, 0.6f);
		p(b, "p", -2.6f, cy + 0.4f, -0.45f, 5.2f, 1.2f, 0.6f);
		p(b, "p", -2.6f, cy + 1.6f, -0.45f, 1.5f, 1.0f, 0.6f);
		p(b, "p", 1.1f, cy + 1.6f, -0.45f, 1.5f, 1.0f, 0.6f);
		b.color(KH);
		p(b, "p", -2.2f, cy - 0.1f, -0.4f, 4.4f, 0.15f, 0.5f);
		// Schultertasten
		b.color(K2);
		p(b, "p", -2.2f, cy - 0.35f, -0.3f, 1.3f, 0.3f, 0.4f);
		p(b, "p", 0.9f, cy - 0.35f, -0.3f, 1.3f, 0.3f, 0.4f);
		// Steuerkreuz (Spieler sieht von vorne: links im Bild = +x)
		b.color(0x0E0F14);
		p(b, "p", 1.05f, cy + 0.55f, -0.55f, 1.1f, 0.36f, 0.12f);
		p(b, "p", 1.42f, cy + 0.2f, -0.55f, 0.36f, 1.06f, 0.12f);
		// Aktionstasten (bunt)
		int[] btn = {0x3BE05A, 0xFF3B3B, 0x2EA8FF, 0xFFD34D};
		float[][] pos = {{-1.6f, 1.05f}, {-1.15f, 0.6f}, {-2.05f, 0.6f}, {-1.6f, 0.15f}};
		b.glow(true);
		for (int q = 0; q < 4; q++) {
			b.color(btn[q]);
			p(b, "p", pos[q][0], cy + pos[q][1], -0.56f, 0.32f, 0.32f, 0.12f);
		}
		b.glow(false);
		// Analogsticks
		b.color(K2);
		p(b, "p", 0.15f, cy + 1.15f, -0.65f, 0.6f, 0.6f, 0.25f);
		p(b, "p", -0.95f, cy + 1.15f, -0.65f, 0.6f, 0.6f, 0.25f);
		b.color(KH);
		p(b, "p", 0.25f, cy + 1.25f, -0.72f, 0.4f, 0.4f, 0.1f);
		p(b, "p", -0.85f, cy + 1.25f, -0.72f, 0.4f, 0.4f, 0.1f);
		// Leuchtstreifen
		b.color(M).glow(true);
		p(b, "p", -0.4f, cy + 0.25f, -0.56f, 0.8f, 0.18f, 0.1f);
		b.color(C);
		p(b, "p", -2.6f, cy + 1.0f, -0.5f, 0.1f, 0.5f, 0.5f);
		p(b, "p", 2.5f, cy + 1.0f, -0.5f, 0.1f, 0.5f, 0.5f);
		b.glow(false);
	}

	// ------------------------------------------------------------------ Street King: Cuban Link + Krone
	private static void cuban(PieceBuilder b) {
		int G = 0xF5C542, GL = 0xFFE58A, GD = 0xC99A2E, GDD = 0x8A6208, D = 0xE8F6FF, R = 0xE53935;
		// Dicke, flache Panzerglieder
		for (int s = -1; s <= 1; s += 2) {
			int links = 9;
			for (int i = 0; i < links; i++) {
				float u = (i + 0.5f) / links;
				float x = s * 3.6f * (1f - u);
				float y = 0.15f + (PY - 0.7f) * (float) Math.pow(u, 0.9f);
				float rz = s * (0.9f - u * 0.6f);
				b.color(i % 2 == 0 ? G : GD);
				b.boxRot("k", x, y, -2.35f - u * 0.2f, 0, 0, rz, -0.55f, -0.4f, -0.2f, 1.1f, 0.8f, 0.42f);
				b.color(GL);
				b.boxRot("k", x, y, -2.35f - u * 0.2f, 0, 0, rz, -0.45f, -0.4f, -0.26f, 0.9f, 0.15f, 0.08f);
			}
		}
		b.color(G);
		b.box("k", -4.0f, -0.4f, -2.45f, 0.8f, 0.6f, 4.9f);
		b.box("k", 3.2f, -0.4f, -2.45f, 0.8f, 0.6f, 4.9f);
		b.box("k", -4.0f, -0.4f, 2.0f, 8.0f, 0.6f, 0.7f);
		b.color(GD);
		for (int i = 0; i < 5; i++) {
			b.box("k", -4.05f, -0.45f, -1.9f + i * 0.9f, 0.9f, 0.2f, 0.4f);
			b.box("k", 3.15f, -0.45f, -1.9f + i * 0.9f, 0.9f, 0.2f, 0.4f);
		}
		bail(b, "p", G, GD);
		// Krone
		float cy = 1.0f;
		b.color(GDD);
		p(b, "p", -2.0f, cy + 1.75f, -0.4f, 4.0f, 0.6f, 0.55f);
		b.color(G);
		p(b, "p", -1.9f, cy + 0.65f, -0.45f, 3.8f, 1.15f, 0.55f);
		p(b, "p", -1.9f, cy - 0.35f, -0.45f, 0.75f, 1.0f, 0.55f);
		p(b, "p", -0.38f, cy - 0.65f, -0.45f, 0.76f, 1.3f, 0.55f);
		p(b, "p", 1.15f, cy - 0.35f, -0.45f, 0.75f, 1.0f, 0.55f);
		b.color(GL);
		p(b, "p", -1.9f, cy + 0.65f, -0.5f, 3.8f, 0.18f, 0.1f);
		// Edelsteine
		b.color(D).glow(true);
		p(b, "p", -1.75f, cy - 0.6f, -0.52f, 0.45f, 0.45f, 0.12f);
		p(b, "p", -0.22f, cy - 0.95f, -0.52f, 0.45f, 0.45f, 0.12f);
		p(b, "p", 1.3f, cy - 0.6f, -0.52f, 0.45f, 0.45f, 0.12f);
		for (int q = 0; q < 5; q++) p(b, "p", -1.6f + q * 0.75f, cy + 1.92f, -0.46f, 0.3f, 0.3f, 0.1f);
		b.color(R);
		b.boxRot("g", PX, PY + cy + 1.2f, PZ - 0.55f, 0, 0, PI / 4f, -0.35f, -0.35f, -0.12f, 0.7f, 0.7f, 0.2f);
		b.glow(false);
	}

	// ------------------------------------------------------------------ Pixel Arcade: Arcade-Münze
	private static void token(PieceBuilder b) {
		int P = 0x8F4BFF, PD = 0x5A23B8, Y = 0xFFD34D, YD = 0xC99A1F, R = 0xFF3B5C;
		vChain(b, 0x5A23B8, Y, 0.5f, 12);
		bail(b, "p", Y, YD);
		float cy = 2.4f;
		// Gerillter Rand (abwechselnd hell/dunkel)
		b.color(YD);
		coin(b, "p", cy, 1.95f, -0.25f, 0.55f, 0.25f);
		for (int q = 0; q < 16; q++) {
			float a = q * PI / 8f;
			b.color(q % 2 == 0 ? Y : YD);
			b.boxRot("p", PX, PY + cy, PZ, 0, 0, a, -0.14f, -2.0f, -0.32f, 0.28f, 0.3f, 0.6f);
		}
		b.color(P);
		coin(b, "p", cy, 1.55f, -0.36f, 0.2f, 0.25f);
		b.color(PD);
		coin(b, "p", cy, 1.2f, -0.42f, 0.1f, 0.25f);
		// Pixel-Herz
		b.color(R).glow(true);
		pix(b, "p", cy - 0.75f, -0.5f, 0.25f, 0.1f,
				".XX.XX.",
				"XXXXXXX",
				"XXXXXXX",
				".XXXXX.",
				"..XXX..",
				"...X...");
		b.color(0xFFFFFF);
		p(b, "p", -0.62f, cy - 0.5f, -0.56f, 0.25f, 0.25f, 0.06f);
		b.glow(false);
	}

	// ------------------------------------------------------------------ Esports Pro: Mini-Pokal
	private static void trophy(PieceBuilder b) {
		int G = 0xF5C542, GL = 0xFFF0A8, GD = 0xC99A2E, GDD = 0x8A6208, K = 0x1C1E26, C = 0x2AD8FF;
		vChain(b, 0x2B3240, C, 0.5f, 12);
		bail(b, "p", G, GD);
		float cy = 0.8f;
		// Becher (verjüngt)
		b.color(G);
		p(b, "p", -1.4f, cy, -0.75f, 2.8f, 0.5f, 1.0f);
		p(b, "p", -1.25f, cy + 0.5f, -0.7f, 2.5f, 0.6f, 0.9f);
		p(b, "p", -1.0f, cy + 1.1f, -0.65f, 2.0f, 0.5f, 0.8f);
		p(b, "p", -0.65f, cy + 1.6f, -0.55f, 1.3f, 0.35f, 0.6f);
		b.color(GL);
		p(b, "p", -1.1f, cy + 0.15f, -0.8f, 0.3f, 1.2f, 0.08f);
		b.color(GDD);
		p(b, "p", -1.4f, cy - 0.1f, -0.75f, 2.8f, 0.12f, 1.0f);
		// Henkel
		b.color(GD);
		p(b, "p", -2.0f, cy + 0.15f, -0.4f, 0.35f, 1.1f, 0.3f);
		p(b, "p", -1.75f, cy + 0.15f, -0.4f, 0.4f, 0.25f, 0.3f);
		p(b, "p", -1.75f, cy + 1.0f, -0.4f, 0.6f, 0.25f, 0.3f);
		p(b, "p", 1.65f, cy + 0.15f, -0.4f, 0.35f, 1.1f, 0.3f);
		p(b, "p", 1.35f, cy + 0.15f, -0.4f, 0.4f, 0.25f, 0.3f);
		p(b, "p", 1.15f, cy + 1.0f, -0.4f, 0.6f, 0.25f, 0.3f);
		// Stiel und Sockel
		b.color(GD);
		p(b, "p", -0.25f, cy + 1.95f, -0.4f, 0.5f, 0.6f, 0.4f);
		b.color(G);
		p(b, "p", -0.7f, cy + 2.5f, -0.5f, 1.4f, 0.3f, 0.6f);
		b.color(K);
		p(b, "p", -1.1f, cy + 2.8f, -0.6f, 2.2f, 0.9f, 0.8f);
		// Plakette mit "1"
		b.color(G);
		p(b, "p", -0.6f, cy + 2.95f, -0.66f, 1.2f, 0.6f, 0.08f);
		b.color(K);
		p(b, "p", -0.07f, cy + 3.0f, -0.7f, 0.14f, 0.5f, 0.06f);
		p(b, "p", -0.21f, cy + 3.0f, -0.7f, 0.14f, 0.14f, 0.06f);
		// Leuchtring am Sockel und Stern über dem Becher
		b.color(C).glow(true);
		p(b, "p", -1.15f, cy + 3.6f, -0.64f, 2.3f, 0.12f, 0.86f);
		b.color(GL);
		b.boxRot("g", PX, PY + cy + 0.6f, PZ - 0.85f, 0, 0, PI / 4f, -0.3f, -0.3f, -0.05f, 0.6f, 0.6f, 0.1f);
		b.glow(false);
	}

	static void register() {
		chain("chain_klm", "KLM Kette", "KLM", 0, Chains::klm);
		chain("chain_controller", "Gamepad-Anhänger", "Neon Gamer", 500, Chains::controller);
		chain("chain_cuban", "Cuban-Link mit Krone", "Street King", 700, Chains::cuban);
		chain("chain_token", "Arcade-Münze", "Pixel Arcade", 400, Chains::token);
		chain("chain_trophy", "Mini-Pokal", "Esports Pro", 600, Chains::trophy);
	}

	private Chains() {
	}
}
