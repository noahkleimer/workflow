package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

import static de.levoraweb.cosmetics.cosmetic.Shapes.*;

/** Ketten und Anhänger (am Körper; Brust vorne bei z = -2, Hals bei y = 0). */
final class Chains {
	/** Pivot des Anhängers (unteres Ende der Kette). */
	private static final float PX = 0f, PY = 4.6f, PZ = -2.55f;

	private static void chain(String id, String name, String theme, int price, Consumer<PieceBuilder> d) {
		Cosmetics.add(new Cosmetic(id, name, Slot.CHAIN, Attach.BODY, d, Chains::anim), price, theme);
	}

	static void anim(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		char g = p.tag.charAt(0);
		if (g == 'p') { // Anhänger pendelt
			p.rz += (float) Math.sin(t * 2.4f) * (0.06f + limb * 0.12f);
			p.rx += -0.08f - limb * 0.15f;
		} else if (g == 'g') { // dreht sich langsam (Kristall)
			p.rz += (float) Math.sin(t * 2.4f) * (0.06f + limb * 0.12f);
			p.ry += t * 1.2f;
		} else if (g == 'd') { // baumelnde Ketten (Hand)
			int i = p.tag.length() > 1 ? p.tag.charAt(1) - '0' : 0;
			p.rx += (float) Math.sin(t * 3f + i) * (0.12f + limb * 0.3f);
			p.rz += (float) Math.sin(t * 2.2f + i * 1.7f) * 0.1f;
		}
	}

	/** V-förmige Kette über die Schultern bis zum Anhänger-Pivot. */
	static void vChain(PieceBuilder b, int c1, int c2, float size, int links) {
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i < links; i++) {
				float u = i / (float) links;
				float x = s * 3.5f * (1f - u);
				float y = 0.1f + (PY - 0.4f) * (float) Math.pow(u, 0.9f);
				b.color(i % 2 == 0 ? c1 : c2);
				b.cube("k", x, y, -2.3f - u * 0.2f, size, (i % 2 == 0) ? 0f : PI / 4f);
			}
		}
		b.color(c1);
		b.box("k", -3.9f, -0.35f, -2.4f, 0.7f, 0.6f, 4.8f);
		b.box("k", 3.2f, -0.35f, -2.4f, 0.7f, 0.6f, 4.8f);
		b.box("k", -3.9f, -0.35f, 2.0f, 7.8f, 0.6f, 0.6f);
	}

	/** Kugel aus Scheiben (in der XY-Ebene geschichtet), Pivot = Anhänger. */
	static void ball(PieceBuilder b, String tag, float cy, float r, int col) {
		b.color(col);
		int n = 5;
		for (int i = 0; i < n; i++) {
			float y = -r + (i + 0.5f) * 2f * r / n;
			float half = (float) Math.sqrt(Math.max(0f, r * r - y * y));
			b.boxRot(tag, PX, PY, PZ, 0, 0, 0, -half, cy + y - r / n, -half, 2f * half, 2f * r / n, 2f * half);
		}
	}

	/** Pixel-Anhänger: jede Zeichen-Spalte ein Quader (Leerzeichen/'.' = leer), zentriert unter dem Pivot. */
	private static void pix(PieceBuilder b, String tag, float cell, float y0, String chars, int[] cols, String... rows) {
		int w = 0;
		for (String r : rows) w = Math.max(w, r.length());
		float x0 = -w * cell / 2f;
		for (int ry = 0; ry < rows.length; ry++) {
			String r = rows[ry];
			for (int rx = 0; rx < r.length(); rx++) {
				int ci = chars.indexOf(r.charAt(rx));
				if (ci < 0) continue;
				int col = cols[ci];
				b.color(col & 0xFFFFFF).glow((col & 0x1000000) != 0);
				b.boxRot(tag, PX, PY, PZ, 0, 0, 0, x0 + rx * cell, y0 + ry * cell, -0.35f, cell + 0.01f, cell + 0.01f, 0.7f);
			}
		}
		b.glow(false);
	}

	private static final int G = 0x1000000;

	private static void p(PieceBuilder b, String tag, float x, float y, float z, float w, float h, float d) {
		b.boxRot(tag, PX, PY, PZ, 0, 0, 0, x, y, z, w, h, d);
	}

	static void register() {
		chain("chain_pirate", "Piraten-Dublone", "One Piece", 450, b -> {
			int G = 0xF5C542, GD = 0xB8860B;
			vChain(b, G, GD, 0.75f, 9);
			b.color(G);
			p(b, "p", -0.4f, 0f, -0.3f, 0.8f, 0.8f, 0.6f);
			b.color(GD);
			for (int i = 0; i < 7; i++) {
				float y = -2.1f + i * 0.6f + 0.3f;
				float half = (float) Math.sqrt(Math.max(0, 4.4f - (y) * (y))) ;
				p(b, "p", -half, 0.8f + 2.2f + y - 0.3f, -0.3f, 2f * half, 0.6f, 0.5f);
			}
			b.color(G);
			for (int i = 0; i < 5; i++) {
				float y = -1.6f + i * 0.64f + 0.32f;
				float half = (float) Math.sqrt(Math.max(0, 2.6f - y * y));
				p(b, "p", -half, 3.0f + y - 0.32f, -0.4f, 2f * half, 0.64f, 0.2f);
			}
			b.color(0xF4F1E6);
			p(b, "p", -0.9f, 2.0f, -0.55f, 1.8f, 1.4f, 0.2f);
			p(b, "p", -0.6f, 3.4f, -0.55f, 1.2f, 0.5f, 0.2f);
			b.color(0x1A1A1A);
			p(b, "p", -0.65f, 2.5f, -0.6f, 0.45f, 0.45f, 0.15f);
			p(b, "p", 0.2f, 2.5f, -0.6f, 0.45f, 0.45f, 0.15f);
			b.color(0xE9C46A);
			p(b, "p", -1.4f, 1.7f, -0.6f, 2.8f, 0.35f, 0.25f);
			p(b, "p", -0.8f, 1.2f, -0.6f, 1.6f, 0.5f, 0.25f);
			b.color(0xD62828);
			p(b, "p", -0.8f, 1.55f, -0.62f, 1.6f, 0.2f, 0.25f);
		});
		chain("chain_crystal", "Kristall-Kette", "Naruto", 450, b -> {
			vChain(b, 0x2B2B33, 0x3A3A44, 0.5f, 10);
			b.color(0x8A8F99);
			p(b, "g", -0.35f, 0f, -0.35f, 0.7f, 0.6f, 0.7f);
			float[] w = {0.6f, 1.2f, 1.5f, 1.5f, 1.3f, 1.0f, 0.6f, 0.3f};
			for (int i = 0; i < w.length; i++) {
				b.color(i < 2 ? 0x9CF5C8 : i < 5 ? 0x3FD18A : 0x1E9E62).glow(true);
				p(b, "g", -w[i] / 2f, 0.6f + i * 0.55f, -w[i] / 2f, w[i], 0.56f, w[i]);
			}
			b.glow(false);
		});
		chain("chain_dragonball", "Dragonball-Kette", "Dragon Ball", 500, b -> {
			vChain(b, 0xF5C542, 0xC8931E, 0.6f, 9);
			b.color(0xC8931E);
			p(b, "p", -0.5f, -0.1f, -0.4f, 1.0f, 0.7f, 0.8f);
			b.glow(true);
			ball(b, "p", 2.3f, 1.8f, 0xFF9A1F);
			b.color(0xFFD08A);
			p(b, "p", -1.0f, 1.0f, -1.95f, 0.6f, 0.6f, 0.2f);
			b.color(0xE5261F);
			float[][] st = {{-0.6f, 1.8f}, {0.3f, 1.8f}, {-0.6f, 2.7f}, {0.3f, 2.7f}};
			for (float[] s : st) p(b, "p", s[0], s[1], -1.95f, 0.45f, 0.45f, 0.2f);
			b.glow(false);
		});
		chain("chain_finger", "Fluch-Finger", "Jujutsu Kaisen", 500, b -> {
			vChain(b, 0x3A1E5C, 0x24123A, 0.5f, 10);
			b.color(0x6E5E52);
			for (int i = 0; i < 3; i++) p(b, "p", -0.55f + i * 0.05f, 0.2f + i * 1.5f, -0.55f, 1.1f - i * 0.1f, 1.45f, 1.1f);
			b.color(0x4A3E36);
			p(b, "p", -0.6f, 1.6f, -0.6f, 1.2f, 0.2f, 1.2f);
			p(b, "p", -0.55f, 3.1f, -0.6f, 1.1f, 0.2f, 1.2f);
			b.color(0x2A1A1A);
			p(b, "p", -0.4f, 4.5f, -0.6f, 0.8f, 0.5f, 0.3f);
			b.color(0xF4EBD6);
			p(b, "p", -0.75f, 0.9f, -0.75f, 1.5f, 1.8f, 1.5f);
			b.color(0xC0272D);
			p(b, "p", -0.5f, 1.1f, -0.8f, 1.0f, 0.25f, 0.2f);
			p(b, "p", -0.12f, 1.1f, -0.8f, 0.25f, 1.4f, 0.2f);
			b.color(0x9D5CFF).glow(true);
			p(b, "p", -0.2f, -0.6f, -0.2f, 0.4f, 0.4f, 0.4f);
			b.glow(false);
		});
		chain("chain_hanafuda", "Hanafuda-Anhänger", "Demon Slayer", 400, b -> {
			vChain(b, 0xC0272D, 0x8E1B20, 0.45f, 10);
			b.color(0xF6F0E2);
			p(b, "p", -1.2f, 0.2f, -0.3f, 2.4f, 3.8f, 0.3f);
			b.color(0xD7263D);
			for (int i = 0; i < 4; i++) {
				float y = -0.8f + i * 0.5f + 0.25f;
				float half = (float) Math.sqrt(Math.max(0, 0.9f - y * y));
				p(b, "p", -half, 1.6f + y - 0.25f, -0.4f, 2f * half, 0.5f, 0.15f);
			}
			b.color(0x1A1A1A);
			p(b, "p", -1.2f, 3.2f, -0.4f, 2.4f, 0.3f, 0.15f);
			p(b, "p", -1.2f, 3.7f, -0.4f, 2.4f, 0.3f, 0.15f);
			b.color(0x4FB286);
			p(b, "p", -1.2f, 0.2f, -0.4f, 2.4f, 0.25f, 0.15f);
		});
		chain("chain_judgment", "Richter-Ketten", "Hunter x Hunter", 700, b -> {
			int S = 0xC9CED8, SD = 0x8C93A3, G = 0xF5C542;
			b.attach(Attach.RIGHT_ARM);
			for (int r = 0; r < 3; r++) {
				b.color(r % 2 == 0 ? S : SD);
				ring(b, "k", -1f, 4.0f + r * 1.8f, 0, 2.45f, 0.45f, 0.6f, 14);
			}
			// fünf Ketten an den Fingern mit unterschiedlichen Spitzen
			int[] tipCol = {G, S, 0x6EC8FF, S, G};
			for (int i = 0; i < 5; i++) {
				float x = -2.6f + i * 0.8f;
				String tag = "d" + i;
				for (int l = 0; l < 4; l++) {
					b.color(l % 2 == 0 ? S : SD);
					b.boxRot(tag, x, 10.2f, -0.4f, 0, 0, 0, -0.25f, l * 0.9f, -0.25f, 0.5f, 0.7f, 0.5f);
				}
				b.color(tipCol[i]).glow(i == 2);
				b.boxRot(tag, x, 10.2f, -0.4f, 0, 0, i == 2 ? PI / 4f : 0, -0.45f, 3.6f, -0.45f, 0.9f, 0.9f, 0.9f);
				b.glow(false);
			}
			b.color(S);
			b.box("k", -3.1f, 9.2f, -2.15f, 4.2f, 0.7f, 4.3f);
		});
		chain("chain_pearl", "Perlenkette", "Levora", 0, b -> {
			for (int s = -1; s <= 1; s += 2) {
				for (int i = 0; i < 9; i++) {
					float u = i / 9f;
					b.color(i % 2 == 0 ? 0xFFFFFF : 0xF3EEF8).glow(true);
					b.cube("k", s * 3.5f * (1f - u), 0.1f + 3.9f * u, -2.35f, 0.75f, 0f);
				}
			}
			b.color(0xFFFFFF);
			b.box("k", -3.9f, -0.35f, -2.4f, 0.7f, 0.6f, 4.8f);
			b.box("k", 3.2f, -0.35f, -2.4f, 0.7f, 0.6f, 4.8f);
			b.color(0xFFD54F).glow(true);
			p(b, "p", -0.3f, 0.2f, -0.3f, 0.6f, 2.6f, 0.4f);
			p(b, "p", -1.2f, 1.1f, -0.3f, 2.4f, 0.6f, 0.4f);
			b.color(0xFFF6CF);
			p(b, "p", -0.2f, 1.0f, -0.4f, 0.4f, 0.8f, 0.2f);
			b.glow(false);
		});
		chain("chain_diamond", "Diamant-Kette", "Levora", 800, b -> {
			vChain(b, 0xE8ECF4, 0xB9C2D2, 0.7f, 10);
			b.color(0xB9F2FF).glow(true);
			float[] w = {1.6f, 2.6f, 2.2f, 1.6f, 1.0f, 0.4f};
			for (int i = 0; i < w.length; i++) p(b, "g", -w[i] / 2f, 0.4f + i * 0.6f, -w[i] / 2f, w[i], 0.62f, w[i]);
			b.color(0xFFFFFF);
			p(b, "g", -0.3f, 0.9f, -1.35f, 0.6f, 0.6f, 0.2f);
			b.glow(false);
		});
		chain("chain_heart", "Herz-Medaillon", "Levora", 350, b -> {
			vChain(b, 0xF2B8A0, 0xD9967A, 0.55f, 10);
			b.color(0xFF5C8A).glow(true);
			p(b, "p", -1.6f, 0.4f, -0.4f, 1.4f, 1.2f, 0.7f);
			p(b, "p", 0.2f, 0.4f, -0.4f, 1.4f, 1.2f, 0.7f);
			p(b, "p", -1.5f, 1.4f, -0.4f, 3.0f, 0.9f, 0.7f);
			p(b, "p", -1.0f, 2.2f, -0.4f, 2.0f, 0.8f, 0.7f);
			p(b, "p", -0.5f, 2.9f, -0.4f, 1.0f, 0.7f, 0.7f);
			b.color(0xFFD0DD);
			p(b, "p", -1.2f, 0.7f, -0.5f, 0.5f, 0.5f, 0.2f);
			b.glow(false);
		});

		// ------------------------------------------------------------ Attack on Titan
		chain("chain_key", "Kellerschlüssel", "Attack on Titan", 400, b -> {
			vChain(b, 0x3A2A1E, 0x2A1E14, 0.4f, 11);
			int K = 0xC9A86A, KD = 0x8A6A3A;
			b.color(K);
			ringXY(b, "p", 0, 1.1f, -2.55f - 0.3f, 1.0f, 0.4f, 0.4f, 10);
			b.color(K);
			p(b, "p", -0.3f, 2.0f, -0.5f, 0.6f, 3.8f, 0.4f);
			b.color(KD);
			p(b, "p", 0.3f, 4.6f, -0.5f, 1.0f, 0.45f, 0.4f);
			p(b, "p", 0.3f, 5.3f, -0.5f, 0.8f, 0.45f, 0.4f);
			p(b, "p", -0.5f, 2.0f, -0.55f, 1.0f, 0.3f, 0.45f);
		});

		// ------------------------------------------------------------ Bleach
		chain("chain_soul", "Kette des Schicksals", "Bleach", 450, b -> {
			int S = 0xB8BEC8, SD = 0x7A808C;
			b.color(SD);
			p(b, "p", -0.7f, -0.3f, -0.5f, 1.4f, 0.8f, 0.8f);
			// gerissene Kette hängt aus der Brust
			for (int i = 0; i < 6; i++) {
				b.color(i % 2 == 0 ? S : SD);
				float y = 0.4f + i * 1.25f;
				if (i % 2 == 0) {
					b.boxRot("d0", PX, PY, PZ, 0, 0, 0, -0.55f, y, -0.55f, 1.1f, 0.3f, 0.3f);
					b.boxRot("d0", PX, PY, PZ, 0, 0, 0, -0.55f, y + 1.1f, -0.55f, 1.1f, 0.3f, 0.3f);
					b.boxRot("d0", PX, PY, PZ, 0, 0, 0, -0.55f, y, -0.55f, 0.3f, 1.4f, 0.3f);
					if (i < 4) b.boxRot("d0", PX, PY, PZ, 0, 0, 0, 0.25f, y, -0.55f, 0.3f, 1.4f, 0.3f);
				} else {
					b.boxRot("d0", PX, PY, PZ, 0, 0, 0, -0.15f, y - 0.2f, -0.95f, 0.3f, 1.8f, 0.3f);
					b.boxRot("d0", PX, PY, PZ, 0, 0, 0, -0.15f, y - 0.2f, -0.2f, 0.3f, 1.8f, 0.3f);
				}
			}
		});

		// ------------------------------------------------------------ Chainsaw Man
		chain("chain_pin", "Granatstift", "Chainsaw Man", 350, b -> {
			vChain(b, 0x1A1A1E, 0x2A2A30, 0.35f, 11);
			int S = 0xC9CED8, SD = 0x8C93A3;
			b.color(S);
			ringXY(b, "p", 0, 1.9f, -2.55f - 0.4f, 1.5f, 0.35f, 0.35f, 14);
			b.color(SD);
			p(b, "p", -0.2f, 3.2f, -0.55f, 0.4f, 2.6f, 0.35f);
			p(b, "p", -0.2f, 5.6f, -0.55f, 1.4f, 0.35f, 0.35f);
			b.color(0xF27A1A);
			p(b, "p", -0.3f, 0.0f, -0.5f, 0.6f, 0.5f, 0.5f);
		});

		// ------------------------------------------------------------ Memes
		chain("chain_bling", "Gold-Bling", "Memes", 700, b -> {
			int G = 0xF5C542, GD = 0xC8931E;
			vChain(b, G, GD, 1.0f, 8);
			b.color(G).glow(true);
			// großes Dollarzeichen
			p(b, "p", -1.6f, 0.4f, -0.5f, 3.2f, 0.7f, 0.6f);
			p(b, "p", -1.6f, 1.1f, -0.5f, 0.7f, 1.2f, 0.6f);
			p(b, "p", -1.6f, 2.2f, -0.5f, 3.2f, 0.7f, 0.6f);
			p(b, "p", 0.9f, 2.9f, -0.5f, 0.7f, 1.2f, 0.6f);
			p(b, "p", -1.6f, 4.0f, -0.5f, 3.2f, 0.7f, 0.6f);
			p(b, "p", -0.3f, -0.2f, -0.5f, 0.6f, 5.6f, 0.6f);
			b.color(0xFFFFFF);
			p(b, "p", -1.4f, 0.5f, -0.62f, 0.4f, 0.4f, 0.15f);
			b.color(0xB9F2FF);
			p(b, "p", -0.4f, 2.25f, -0.66f, 0.8f, 0.6f, 0.15f);
			b.glow(false);
		});

		// ------------------------------------------------------------ Levora
		chain("chain_moon", "Mondsichel", "Levora", 500, b -> {
			vChain(b, 0xDDE3EE, 0xB0B8C8, 0.45f, 11);
			b.color(0xE6EEFF).glow(true);
			for (int i = 0; i < 9; i++) {
				float a = -1.9f + i * 0.475f;
				float x = -(float) Math.cos(a) * 1.8f + 0.6f, y = (float) Math.sin(a) * 1.8f + 2.4f;
				float w = 0.9f - Math.abs(i - 4) * 0.12f;
				b.boxRot("p", PX, PY, PZ, 0, 0, 0, x - w / 2f - 0.5f, y - w / 2f, -0.5f, w, w, 0.5f);
			}
			b.color(0xFFE27A);
			b.boxRot("p", PX, PY, PZ, 0, 0, PI / 4f, 0.5f, 1.2f, -0.55f, 0.5f, 0.5f, 0.3f);
			b.glow(false);
		});
		chain("chain_infinity", "Unendlichkeit", "Levora", 650, b -> {
			vChain(b, 0x2A2A44, 0x3A3A5A, 0.45f, 11);
			b.glow(true);
			int n = 22;
			for (int i = 0; i < n; i++) {
				float a = i * 2f * PI / n;
				float d = 1f + (float) Math.sin(a) * (float) Math.sin(a);
				float x = 2.4f * (float) Math.cos(a) / d, y = 2.4f * (float) Math.sin(a) * (float) Math.cos(a) / d;
				b.color(Wings.mix(0x6AE8FF, 0xC06AFF, i / (float) n));
				b.boxRot("g", PX, PY, PZ, 0, 0, 0, x - 0.3f, 1.6f + y - 0.3f, -0.3f, 0.6f, 0.6f, 0.6f);
			}
			b.glow(false);
		});

		// ------------------------------------------------------------ KLM (gratis)
		chain("chain_klm", "KLM Kette", "KLM", 0, b -> {
			vChain(b, 0x1A1A1E, 0xD3162B, 0.55f, 10);
			b.color(0x1A1A1E);
			p(b, "p", -1.6f, 0.2f, -0.45f, 3.2f, 3.4f, 0.5f);
			b.color(0xE8182E).glow(true);
			p(b, "p", -1.4f, 0.4f, -0.55f, 2.8f, 0.3f, 0.15f);
			p(b, "p", -1.4f, 3.1f, -0.55f, 2.8f, 0.3f, 0.15f);
			// K in Pixeln
			p(b, "p", -0.9f, 0.9f, -0.6f, 0.5f, 1.9f, 0.15f);
			p(b, "p", -0.4f, 1.6f, -0.6f, 0.5f, 0.5f, 0.15f);
			p(b, "p", 0.1f, 1.1f, -0.6f, 0.5f, 0.5f, 0.15f);
			p(b, "p", 0.5f, 0.9f, -0.6f, 0.4f, 0.4f, 0.15f);
			p(b, "p", 0.1f, 2.1f, -0.6f, 0.5f, 0.5f, 0.15f);
			p(b, "p", 0.5f, 2.5f, -0.6f, 0.4f, 0.4f, 0.15f);
			b.glow(false);
		});

		// ------------------------------------------------------------ Update: Winter, Gamer, Weltraum, Anime
		chain("chain_pixelheart", "Pixel-Herz", "Levora", 300, b -> {
			vChain(b, 0xE8E8F0, 0xB8B8C8, 0.45f, 11);
			pix(b, "p", 0.5f, 0.2f, "rRw", new int[]{0xE5264A | G, 0xA8122E, 0xFFFFFF | G},
					".rr.rr.", "rwrrrrr", "rrrrrrR", ".rrrrR.", "..rrR..", "...R...");
		});
		chain("chain_star", "Sternanhänger", "Weltraum", 400, b -> {
			vChain(b, 0xF5C542, 0xC8931E, 0.45f, 11);
			pix(b, "g", 0.45f, 0.2f, "yY", new int[]{0xFFE04A | G, 0xFFB300 | G},
					"...y...", "...y...", "yyyYyyy", ".yYYYy.", "..yYy..", ".yy.yy.", "yy...yy");
		});
		chain("chain_planet", "Mini-Planet", "Weltraum", 650, b -> {
			vChain(b, 0x5A6A8A, 0x3A4A6A, 0.45f, 11);
			b.color(0xFF9A5A);
			ball(b, "g", 2.2f, 1.5f, 0xE8804A);
			b.color(0xFFD08A).glow(true);
			int n = 18;
			for (int i = 0; i < n; i++) {
				float a = i * 2f * PI / n;
				b.boxRot("g", PX, PY, PZ, 0.35f, 0, 0, (float) Math.cos(a) * 2.6f - 0.3f, 2.2f - 0.15f, (float) Math.sin(a) * 2.6f - 0.3f, 0.6f, 0.3f, 0.6f);
			}
			b.glow(false);
		});
		chain("chain_skull", "Totenkopf", "Levora", 450, b -> {
			vChain(b, 0x2A2A30, 0x4A4A52, 0.5f, 10);
			pix(b, "p", 0.5f, 0.2f, "wkd", new int[]{0xEDEAE0, 0x111114, 0xC8C4B8},
					".wwwww.", "wwwwwww", "wkkwkkw", "wkkwkkw", "wwwkwww", ".wwwww.", ".wdwdw.");
		});
		chain("chain_snowflake", "Schneeflocke", "Winter", 350, b -> {
			vChain(b, 0xDDEFFF, 0x9EC8E8, 0.45f, 11);
			pix(b, "g", 0.42f, 0.2f, "iI", new int[]{0xBFEFFF | G, 0xFFFFFF | G},
					"..i.i.i..", "...iii...", "i..iIi..i", ".iiIIIii.", "iIIIIIIIi", ".iiIIIii.", "i..iIi..i", "...iii...", "..i.i.i..");
		});
		chain("chain_bell", "Glöckchen", "Winter", 300, b -> {
			vChain(b, 0xC62828, 0x2E7D32, 0.5f, 10);
			pix(b, "p", 0.5f, 0.1f, "gGrk", new int[]{0xFFD54A, 0xC8961E, 0xD32F2F, 0x5A3A10},
					"..rrr..", "...g...", "..ggg..", ".gggGg.", ".gggGg.", "gggggGg", "GGGGGGG", "...k...");
		});
		chain("chain_controller", "Gamepad", "Gamer", 500, b -> {
			vChain(b, 0x1A1A22, 0x39FF88, 0.45f, 11);
			pix(b, "p", 0.42f, 0.2f, "kdgrbyw", new int[]{0x22222C, 0x15151C, 0x39FF88 | G, 0xFF3B5C | G, 0x3BA0FF | G, 0xFFD84A | G, 0xB8B8C8},
					".kkkkkkkkk.", "kkwkkkkkykk", "kwwwkkkrkbk", "kkwkkkkkgkk", "kkkkkddkkkk", "kkk.....kkk", ".k.......k.");
		});
		chain("chain_bolt", "Blitz", "Gamer", 400, b -> {
			vChain(b, 0x2A2A44, 0x3A3A5A, 0.45f, 11);
			pix(b, "p", 0.45f, 0.2f, "yY", new int[]{0xFFE04A | G, 0xFFFFFF | G},
					"...yy", "..yy.", ".yyY.", "yyyyy", "..yy.", ".yy..", "yy...", "y....");
		});
		chain("chain_sword", "Mini-Katana", "Anime", 550, b -> {
			vChain(b, 0x2A2A30, 0x8E1B1B, 0.45f, 11);
			pix(b, "p", 0.36f, 0.0f, "rgsSk", new int[]{0xB71C1C, 0xFFC93C, 0xD8DEE8, 0xFFFFFF | G, 0x1A1A22},
					".k.", ".r.", ".r.", ".r.", "ggg", ".s.", ".s.", ".S.", ".s.", ".s.", ".S.", ".s.", ".s.");
		});
		chain("chain_yinyang", "Yin & Yang", "Anime", 450, b -> {
			vChain(b, 0x2A2A30, 0xE8E8F0, 0.45f, 11);
			pix(b, "g", 0.42f, 0.2f, "wk", new int[]{0xF6F6F2, 0x141418},
					"..wwwk..", ".wwwwkk.", "wwkwwkkk", "wwwwkkkk", "wwwkkkkk", "wwwkkwkk", ".wwkkkk.", "..wkkk..");
		});
	}

	private Chains() {
	}
}
