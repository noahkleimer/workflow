package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

import static de.levoraweb.cosmetics.cosmetic.Shapes.*;

/**
 * Hüte und Kopfschmuck (am Kopf befestigt; Kopf = x -4..4, y -8..0, z -4..4, -z = Gesicht).
 * Bänder wehen im Fahrtwind ({@link Rig#ribbon}), Quasten und Schnüre pendeln ({@link Rig#pendulum}).
 */
final class Hats {

	private static void hat(String id, String name, String theme, int price, Consumer<PieceBuilder> d, Cosmetic.Anim a) {
		Cosmetics.add(new Cosmetic(id, name, Slot.HAT, Attach.HEAD, d, a), price, theme);
	}

	// ================================================================== Hilfen

	/** Pixelbild aus Zeichen ('X' = Pixel) als Quader in der XY-Ebene; eine Zeile = Läufe gleicher Pixel. */
	static void bitmap(PieceBuilder b, String tag, String[] rows, float x0, float y0, float z, float px, float d) {
		for (int r = 0; r < rows.length; r++) {
			String row = rows[r];
			int start = -1;
			for (int c = 0; c <= row.length(); c++) {
				boolean on = c < row.length() && row.charAt(c) == 'X';
				if (on && start < 0) start = c;
				if (!on && start >= 0) {
					b.box(tag, x0 + start * px, y0 + r * px, z, (c - start) * px, px, d);
					start = -1;
				}
			}
		}
	}

	/** Stachel aus 4 Schichten mit Farbverlauf von der Basis zur Spitze. */
	static void spike4(PieceBuilder b, String tag, float px, float py, float pz, float rx, float rz,
					   float len, float w, int base, int tip) {
		int n = 4;
		for (int i = 0; i < n; i++) {
			float k = 1f - i / (float) n * 0.85f;
			float ww = w * k;
			b.color(mix(base, tip, i / (float) (n - 1)));
			b.boxRot(tag, px, py, pz, rx, 0, rz, -ww / 2f, -len * (i + 1) / n, -ww / 2f, ww, len / n + 0.06f, ww);
		}
	}

	static int mix(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int r = (int) (((a >> 16) & 255) + ((((b >> 16) & 255) - ((a >> 16) & 255)) * t));
		int g = (int) (((a >> 8) & 255) + ((((b >> 8) & 255) - ((a >> 8) & 255)) * t));
		int bl = (int) ((a & 255) + (((b & 255) - (a & 255)) * t));
		return (r << 16) | (g << 8) | bl;
	}

	/** Lokaler Punkt nach Drehung Rz·Ry (für Teile an gedrehten Baugruppen). */
	static float[] rot(float ry, float rz, float x, float y, float z) {
		float cy = (float) Math.cos(ry), sy = (float) Math.sin(ry);
		float x1 = x * cy + z * sy, z1 = -x * sy + z * cy;
		float cz = (float) Math.cos(rz), sz = (float) Math.sin(rz);
		return new float[]{x1 * cz - y * sz, x1 * sz + y * cz, z1};
	}

	// ================================================================== KLM

	/** Rotes Bandana als Stirnband: Paisley-Muster, Knoten hinten, zwei wehende Enden. */
	static void klmBandana(PieceBuilder b) {
		int R = 0xD3162B, RL = 0xEE3346, RD = 0x8E0E1C, K = 0x121214, W = 0xF4F4F4;
		b.color(R);
		b.box("h", -4.5f, -8.05f, -4.5f, 9.0f, 2.5f, 9.0f);
		// Falten (helle Oberkante, dunkle Unterkante, Querfalte)
		b.color(RL);
		b.box("h", -4.56f, -8.1f, -4.56f, 9.12f, 0.32f, 9.12f);
		b.color(RD);
		b.box("h", -4.56f, -5.86f, -4.56f, 9.12f, 0.3f, 9.12f);
		b.box("h", -4.58f, -7.0f, -4.58f, 9.16f, 0.14f, 9.16f);
		// Bandana-Muster: schwarze Zierlinien, dazwischen Punkte (weiß/schwarz im Wechsel)
		for (int side = 0; side < 4; side++) {
			b.color(K);
			face(b, side, -4.3f, -7.72f, 8.6f, 0.14f);
			face(b, side, -4.3f, -6.28f, 8.6f, 0.14f);
			for (int i = 0; i < 8; i++) {
				float u = -3.85f + i * 1.05f;
				if (side == 3 && Math.abs(u + 0.15f) < 1.3f) continue; // hinten sitzt der Knoten
				boolean up = i % 2 == 0;
				b.color(up ? W : K);
				face(b, side, u, up ? -7.3f : -6.95f, 0.32f, 0.32f);
				b.color(up ? K : W);
				face(b, side, u + 0.42f, up ? -6.85f : -7.35f, 0.2f, 0.2f);
			}
		}
		// Knoten hinten mit zwei Schlaufen
		b.color(RD);
		b.box("h", -0.95f, -7.65f, 4.35f, 1.9f, 1.8f, 1.0f);
		b.color(R);
		b.boxRot("h", -0.6f, -7.2f, 4.9f, 0, 0, 0.6f, -1.6f, -0.45f, -0.3f, 1.6f, 0.9f, 0.6f);
		b.boxRot("h", 0.6f, -7.2f, 4.9f, 0, 0, -0.6f, 0, -0.45f, -0.3f, 1.6f, 0.9f, 0.6f);
		b.color(K);
		b.box("h", -0.25f, -7.05f, 5.33f, 0.5f, 0.5f, 0.1f);
		// Enden: je 3 Segmente
		for (int r = 0; r < 2; r++) {
			float x = r == 0 ? -0.55f : 0.55f;
			for (int s = 0; s < 3; s++) {
				float w = s == 2 ? 0.8f : 1.25f;
				b.color(s == 1 ? RL : R);
				b.boxRot("r" + r + s, x, -6.7f, 5.1f, 0, 0, r == 0 ? 0.22f : -0.22f, -w / 2f, 0, -0.14f, w, 1.36f, 0.28f);
				if (s == 1) {
					b.color(K);
					b.boxRot("r" + r + s, x, -6.7f, 5.1f, 0, 0, r == 0 ? 0.22f : -0.22f, -0.25f, 0.4f, 0.15f, 0.5f, 0.5f, 0.06f);
				}
			}
		}
	}

	/** Quader auf einer Seite des Stirnbands (0 vorne, 1 rechts, 2 links, 3 hinten). */
	private static void face(PieceBuilder b, int side, float u, float v, float w, float h) {
		switch (side) {
			case 0 -> b.box("h", u, v, -4.64f, w, h, 0.1f);
			case 1 -> b.box("h", -4.64f, v, u, 0.1f, h, w);
			case 2 -> b.box("h", 4.54f, v, -u - w, 0.1f, h, w);
			default -> b.box("h", -u - w, v, 4.54f, w, h, 0.1f);
		}
	}

	/** Pixel-Sonnenbrille: gestufter Rahmen, Glanz- und rote Pixel, Bügel. */
	static void klmPixel(PieceBuilder b) {
		int K = 0x0B0B0E, K2 = 0x23232A, R = 0xFF2A3A, W = 0xFFFFFF;
		float z = -4.72f, P = 0.5f;
		b.color(K);
		bitmap(b, "h", new String[]{
				"XXXXXXXXXXXXXXXX",
				".XXXXXX..XXXXXX.",
				"..XXXX....XXXX..",
		}, -4.0f, -5.35f, z, P, 0.36f);
		b.color(K2);
		bitmap(b, "h", new String[]{"..XXXX....XXXX.."}, -4.0f, -5.35f + P, z - 0.03f, P, 0.05f);
		b.color(W).glow(true);
		b.box("h", -3.35f, -4.78f, z - 0.07f, 0.3f, 0.3f, 0.05f);
		b.box("h", 0.65f, -4.78f, z - 0.07f, 0.3f, 0.3f, 0.05f);
		b.color(R);
		b.box("h", -2.0f, -4.3f, z - 0.07f, 0.3f, 0.3f, 0.05f);
		b.box("h", 2.0f, -4.3f, z - 0.07f, 0.3f, 0.3f, 0.05f);
		b.glow(false).color(K);
		// Bügel
		b.box("h", -4.36f, -5.32f, -4.45f, 0.3f, 0.4f, 5.4f);
		b.box("h", 4.06f, -5.32f, -4.45f, 0.3f, 0.4f, 5.4f);
	}

	private static void klmAnim(Cosmetic.Piece p, Motion m) {
		if (p.tag.charAt(0) == 'r') {
			int r = Rig.digit(p.tag, 1), s = Rig.digit(p.tag, 2);
			Rig.ribbon(p, m, s, 1.3f, r * 1.7f, r == 0 ? 0.28f : 0.42f, 1.5f);
		}
	}

	// ================================================================== One Piece

	private static void strawHat(PieceBuilder b) {
		int S = 0xE9C46A, SL = 0xF7DE95, SD = 0xC99A3E, SDD = 0xA07428, R = 0xD62828, RD = 0x8F1515;
		// Unterseite der Krempe (dunkler)
		b.color(SDD);
		disc(b, "h", 0, -7.72f, 0, 7.55f, 0.24f, 0.6f);
		// Krempe: geflochtene Ringe, abwechselnd hell/dunkel
		float[] rs = {4.85f, 5.45f, 6.05f, 6.65f, 7.25f};
		for (int i = 0; i < rs.length; i++) {
			b.color(i % 2 == 0 ? S : SL);
			ring(b, "h", 0, -7.95f, 0, rs[i], 0.66f, 0.46f, Math.round(2f * PI * rs[i] / 0.95f));
		}
		b.color(SD);
		ring(b, "h", 0, -7.98f, 0, 7.55f, 0.18f, 0.5f, 52);
		// Ausgefranste Strohhalme an der Kante
		b.color(SL);
		for (int i = 0; i < 30; i++) {
			float a = i * 2f * PI / 30f + Rig.hash(i, 3) * 0.15f;
			float len = 0.5f + Rig.hash(i, 7) * 0.8f;
			b.color(i % 3 == 0 ? SD : SL);
			b.boxRot("h", 0, -7.95f, 0, (Rig.hash(i, 9) - 0.5f) * 0.4f, a, 0, -0.11f, -0.1f, 7.5f, 0.22f, 0.2f, len);
		}
		// Krone: geflochtene Reihen
		for (int i = 0; i < 7; i++) {
			float y = -8.4f - i * 0.52f;
			float r = 4.5f - Math.max(0, i - 4) * 0.25f;
			b.color(i % 2 == 0 ? S : SL);
			disc(b, "h", 0, y, 0, r, 0.54f, 0.6f);
		}
		b.color(S);
		disc(b, "h", 0, -12.05f, 0, 4.0f, 0.4f, 0.6f);
		b.color(SL);
		disc(b, "h", 0, -12.3f, 0, 3.2f, 0.3f, 0.6f);
		// Rotes Band mit dunklen Kanten
		b.color(R);
		ring(b, "h", 0, -9.15f, 0, 4.62f, 0.42f, 1.35f, 34);
		b.color(RD);
		ring(b, "h", 0, -9.8f, 0, 4.66f, 0.42f, 0.16f, 34);
		ring(b, "h", 0, -8.5f, 0, 4.66f, 0.42f, 0.16f, 34);
		// Kinnschnur (pendelt)
		for (int s = 0; s < 2; s++) {
			float x = s == 0 ? -4.42f : 4.42f;
			String t = "p" + s;
			b.color(0xB8893A);
			b.boxRot(t, x, -7.7f, 0.4f, 0, 0, s == 0 ? 0.08f : -0.08f, -0.11f, 0, -0.11f, 0.22f, 7.4f, 0.22f);
			b.color(SD);
			b.boxRot(t, x, -7.7f, 0.4f, 0, 0, s == 0 ? 0.08f : -0.08f, -0.25f, 7.2f, -0.25f, 0.5f, 0.6f, 0.5f);
		}
	}

	private static void strawAnim(Cosmetic.Piece p, Motion m) {
		if (p.tag.charAt(0) == 'p') {
			int s = Rig.digit(p.tag, 1);
			p.rx = p.baseRx + Math.max(-0.5f, m.swingX * 0.7f) + Rig.wind(m) * 0.5f;
			p.rz = p.baseRz + m.swingZ * 0.5f + (float) Math.sin(m.t * 2.1f + s * 2f) * 0.03f;
		}
	}

	// ================================================================== Naruto

	private static void leafBand(PieceBuilder b) {
		int Y = 0xFFD23F, YL = 0xFFEC94, YD = 0xDD9F18, BL = 0x1F2A55, BLD = 0x141B38,
				M = 0xC8D0DC, MH = 0xEFF3F8, MD = 0x6A7383, MK = 0x454D5C;
		hairCap(b, Y, YD);
		// Stacheln oben und hinten (wiegen sich im Wind)
		for (int i = 0; i < 11; i++) {
			float a = (i / 10f - 0.5f) * 2.4f;
			float x = (float) Math.sin(a) * 3.2f, z = (float) Math.cos(a) * 1.6f + 0.6f;
			spike4(b, "s" + (i % 10), x, -8.2f, z, -0.35f - (float) Math.cos(a) * 0.25f, a * 0.55f,
					3.4f + (i % 3) * 0.7f, 2.8f, Y, YL);
		}
		for (int i = 0; i < 6; i++) {
			float x = -3.75f + i * 1.5f;
			spike4(b, "s" + i, x, -7.4f, 3.7f, -1.3f, (x / 4f) * 0.45f, 3.0f, 2.3f, YD, Y);
		}
		// Seitliche Strähnen vor den Ohren
		b.color(Y);
		b.boxRot("h", -4.2f, -6.0f, -2.2f, 0, 0, 0.15f, -0.3f, 0, -0.5f, 0.6f, 3.0f, 1.2f);
		b.boxRot("h", 4.2f, -6.0f, -2.2f, 0, 0, -0.15f, -0.3f, 0, -0.5f, 0.6f, 3.0f, 1.2f);
		// Stirnband (Stoff)
		b.color(BL);
		b.box("h", -4.48f, -7.05f, -4.48f, 8.96f, 1.8f, 8.96f);
		b.color(BLD);
		b.box("h", -4.52f, -5.4f, -4.52f, 9.04f, 0.18f, 9.04f);
		// Metallplatte mit Kanten, Glanz, Nieten und eingraviertem Blatt
		b.color(M);
		b.box("h", -2.9f, -7.3f, -4.86f, 5.8f, 2.35f, 0.42f);
		b.color(MH);
		b.box("h", -2.9f, -7.3f, -4.9f, 5.8f, 0.22f, 0.1f);
		b.box("h", -2.9f, -7.3f, -4.9f, 0.22f, 2.35f, 0.1f);
		b.color(MD);
		b.box("h", -2.9f, -5.17f, -4.9f, 5.8f, 0.22f, 0.1f);
		b.box("h", 2.68f, -7.3f, -4.9f, 0.22f, 2.35f, 0.1f);
		b.color(MK);
		for (float[] r : new float[][]{{-2.55f, -7.0f}, {2.25f, -7.0f}, {-2.55f, -5.7f}, {2.25f, -5.7f}}) {
			b.box("h", r[0], r[1], -4.94f, 0.32f, 0.32f, 0.1f);
		}
		b.color(MK);
		bitmap(b, "h", new String[]{
				"...XXXX...",
				"..X....X..",
				".X..XX..X.",
				".X.X..X.X.",
				".X.X.X..X.",
				".X..X..X..",
				"XX.....X..",
				"X.XXXXX...",
		}, -1.2f, -7.05f, -4.95f, 0.24f, 0.08f);
		// Kratzer
		b.color(MD);
		b.boxRot("h", 1.4f, -6.5f, -4.95f, 0, 0, 0.5f, 0, 0, 0, 1.0f, 0.12f, 0.06f);
		// Knoten hinten
		b.color(BLD);
		b.box("h", -0.85f, -6.95f, 4.4f, 1.7f, 1.6f, 0.9f);
		// Bandenden: je 3 Segmente
		for (int r = 0; r < 2; r++) {
			float x = r == 0 ? -0.5f : 0.5f;
			for (int s = 0; s < 3; s++) {
				b.color(s == 2 ? BLD : BL);
				float w = s == 2 ? 0.85f : 1.05f;
				b.boxRot("r" + r + s, x, -6.3f, 5.0f, 0, 0, r == 0 ? 0.18f : -0.18f, -w / 2f, 0, -0.15f, w, 1.66f, 0.3f);
			}
		}
	}

	private static void leafAnim(Cosmetic.Piece p, Motion m) {
		char c = p.tag.charAt(0);
		if (c == 'r') {
			int r = Rig.digit(p.tag, 1), s = Rig.digit(p.tag, 2);
			Rig.ribbon(p, m, s, 1.6f, r * 2.3f, r == 0 ? 0.32f : 0.45f, 1.7f);
		} else if (c == 's') {
			int i = Rig.digit(p.tag, 1);
			p.rx = p.baseRx - Rig.wind(m) * 0.12f + (float) Math.sin(m.t * 2.4f + i) * 0.015f;
		}
	}

	// ================================================================== Dragon Ball

	private static void saiyanHair(PieceBuilder b) {
		int G = 0xFFD63A, GL = 0xFFF7B8, GD = 0xF0A800, T = 0x19B7A8, TL = 0x9BFFF3;
		b.glow(true);
		hairCap(b, G, GD);
		float[][] sp = { // x, z, rx, rz, len
				{0, -1.5f, -0.25f, 0, 7.8f}, {-2.2f, -1.0f, -0.3f, -0.45f, 7.0f}, {2.2f, -1.0f, -0.3f, 0.45f, 7.0f},
				{-3.5f, 0.6f, -0.45f, -0.85f, 6.2f}, {3.5f, 0.6f, -0.45f, 0.85f, 6.2f},
				{-1.2f, 1.6f, -0.75f, -0.25f, 7.4f}, {1.2f, 1.6f, -0.75f, 0.25f, 7.4f},
				{-2.8f, 3.0f, -1.05f, -0.55f, 6.2f}, {2.8f, 3.0f, -1.05f, 0.55f, 6.2f}, {0, 3.4f, -1.25f, 0, 6.6f},
				{-3.9f, -2.6f, 0.05f, -1.15f, 4.8f}, {3.9f, -2.6f, 0.05f, 1.15f, 4.8f},
				{-1.1f, -2.8f, 0.1f, -0.2f, 4.0f}, {1.1f, -2.8f, 0.1f, 0.2f, 4.0f},
		};
		for (int i = 0; i < sp.length; i++) {
			float[] s = sp[i];
			spike4(b, "s" + (i % 10), s[0], -8.0f, s[1], s[2], s[3], s[4], 2.7f, G, GL);
		}
		// Strähne über der Stirn
		b.color(G);
		b.boxRot("s0", 0.6f, -7.6f, -4.5f, 0.25f, 0, 0.35f, -0.5f, 0, -0.4f, 1.0f, 3.8f, 0.8f);
		b.color(GL);
		b.boxRot("s0", 0.6f, -7.6f, -4.5f, 0.25f, 0, 0.35f, -0.3f, 2.4f, -0.45f, 0.6f, 1.6f, 0.8f);
		// Augenbrauen (golden) und türkise Augen
		b.color(GD);
		b.boxRot("h", -2.0f, -5.3f, -4.14f, 0, 0, 0.22f, -0.95f, -0.2f, -0.1f, 1.9f, 0.4f, 0.2f);
		b.boxRot("h", 2.0f, -5.3f, -4.14f, 0, 0, -0.22f, -0.95f, -0.2f, -0.1f, 1.9f, 0.4f, 0.2f);
		b.color(T);
		b.box("h", -2.9f, -4.7f, -4.16f, 1.5f, 0.75f, 0.2f);
		b.box("h", 1.4f, -4.7f, -4.16f, 1.5f, 0.75f, 0.2f);
		b.color(TL);
		b.box("h", -2.3f, -4.6f, -4.2f, 0.5f, 0.45f, 0.1f);
		b.box("h", 2.0f, -4.6f, -4.2f, 0.5f, 0.45f, 0.1f);
		// Aufsteigende Ki-Funken
		for (int k = 0; k < 10; k++) {
			b.color(k % 3 == 0 ? 0xFFFFFF : GL);
			float sz = 0.35f + (k % 3) * 0.12f;
			b.boxAt("e" + k, 0, 0, 0, -sz / 2f, -sz / 2f, -sz / 2f, sz, sz, sz);
		}
		// Blitze (Super Saiyajin 2) – zucken kurz auf
		for (int k = 0; k < 3; k++) {
			b.color(k == 1 ? 0xFFFFFF : 0x8FE3FF);
			float bx = k == 0 ? -5.4f : k == 1 ? 4.9f : -1.0f, by = k == 2 ? -14.2f : -10.5f, bz = k == 2 ? 1.5f : 0.5f;
			b.boxRot("z" + k, bx, by, bz, 0, 0, 0.5f, -0.15f, 0, -0.15f, 0.3f, 1.6f, 0.3f);
			b.boxRot("z" + k, bx, by, bz, 0, 0, -0.6f, -0.15f, 1.4f, -0.15f, 0.3f, 0.3f, 0.3f);
			b.boxRot("z" + k, bx + 0.9f, by + 1.6f, bz, 0, 0, 0.5f, -0.15f, 0, -0.15f, 0.3f, 1.6f, 0.3f);
			b.boxRot("z" + k, bx - 0.4f, by + 1.0f, bz, 0, 0, -1.1f, -0.15f, 0, -0.15f, 0.3f, 1.5f, 0.3f);
		}
		b.glow(false);
	}

	private static void saiyanAnim(Cosmetic.Piece p, Motion m) {
		char c = p.tag.charAt(0);
		if (c == 's') {
			int i = Rig.digit(p.tag, 1);
			float k = (float) Math.sin(m.t * 15f + i * 1.9f);
			p.py += k * 0.1f;
			p.rx = p.baseRx + k * 0.025f - Rig.wind(m) * 0.1f;
		} else if (c == 'e') {
			int k = Rig.digit(p.tag, 1);
			float f = (m.t * 0.85f + k * 0.37f) % 1f;
			float a = k * 2.39996f + m.t * 0.7f;
			float r = 6.2f + (k % 3) * 0.7f - f * 0.8f;
			p.px = (float) Math.cos(a) * r;
			p.pz = (float) Math.sin(a) * r;
			p.py = -1.0f - f * 10.5f;
			p.ry = m.t * 3f + k;
			p.hidden = f > 0.88f;
		} else if (c == 'z') {
			int k = Rig.digit(p.tag, 1);
			float slot = (float) Math.floor(m.t * 9f);
			p.hidden = Rig.hash(slot, k * 13.7f) < 0.8f;
		}
	}

	// ================================================================== Demon Slayer

	private static final float FOX_PX = -4.55f, FOX_PY = -6.9f, FOX_PZ = -0.4f, FOX_RY = PI / 2f, FOX_RZ = -0.38f;

	private static void foxMask(PieceBuilder b) {
		int W = 0xF8F5EE, WS = 0xE2DCCD, R = 0xD7263D, RL = 0xF0566A, K = 0x1E1A1A, G = 0x4FB286, CORD = 0xC3203A;
		// Schnur um den Kopf
		b.color(CORD);
		b.box("h", -4.42f, -7.6f, -4.42f, 8.84f, 0.36f, 8.84f);
		b.box("h", -4.46f, -7.62f, 3.3f, 8.92f, 0.4f, 0.5f);
		float px = FOX_PX, py = FOX_PY, pz = FOX_PZ, ry = FOX_RY, rz = FOX_RZ;
		// Gesichtsplatte mit abgerundeten Ecken (Gesicht zeigt nach lokal -z)
		b.color(W);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.3f, -2.5f, -1.4f, 4.6f, 4.6f, 1.4f);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.75f, -1.9f, -1.3f, 5.5f, 3.4f, 1.3f);
		b.color(WS);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.3f, 1.8f, -1.2f, 4.6f, 0.5f, 1.2f);
		// Schnauze
		b.color(W);
		b.boxRot("m", px, py, pz, 0, ry, rz, -1.25f, 0.0f, -2.6f, 2.5f, 2.0f, 1.3f);
		b.boxRot("m", px, py, pz, 0, ry, rz, -0.95f, 0.2f, -3.1f, 1.9f, 1.5f, 0.6f);
		b.color(K);
		b.boxRot("m", px, py, pz, 0, ry, rz, -0.45f, 0.25f, -3.2f, 0.9f, 0.6f, 0.15f);
		b.color(R);
		b.boxRot("m", px, py, pz, 0, ry, rz, -0.9f, 1.55f, -3.15f, 1.8f, 0.18f, 0.1f);
		// Ohren (gestuft) mit roter Innenseite
		for (int s = -1; s <= 1; s += 2) {
			float ox = s < 0 ? -2.6f : 1.0f;
			b.color(W);
			b.boxRot("m", px, py, pz, 0, ry, rz, ox, -3.1f, -1.1f, 1.6f, 0.7f, 1.1f);
			b.boxRot("m", px, py, pz, 0, ry, rz, ox + (s < 0 ? 0.2f : 0.4f), -3.7f, -1.0f, 1.0f, 0.65f, 1.0f);
			b.boxRot("m", px, py, pz, 0, ry, rz, ox + (s < 0 ? 0.35f : 0.75f), -4.2f, -0.9f, 0.5f, 0.55f, 0.9f);
			b.color(R);
			b.boxRot("m", px, py, pz, 0, ry, rz, ox + (s < 0 ? 0.4f : 0.5f), -3.3f, -1.18f, 0.7f, 0.9f, 0.1f);
		}
		// Augenschlitze (schräg) mit roter Umrandung oben
		b.color(K);
		b.boxRot("m", px - 0f, py, pz, 0, ry, rz, -1.95f, -0.85f, -1.5f, 1.3f, 0.42f, 0.12f);
		b.boxRot("m", px, py, pz, 0, ry, rz, 0.65f, -0.85f, -1.5f, 1.3f, 0.42f, 0.12f);
		b.color(R);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.2f, -1.6f, -1.5f, 1.6f, 0.32f, 0.12f);
		b.boxRot("m", px, py, pz, 0, ry, rz, 0.6f, -1.6f, -1.5f, 1.6f, 0.32f, 0.12f);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.3f, -1.3f, -1.5f, 0.35f, 0.5f, 0.12f);
		b.boxRot("m", px, py, pz, 0, ry, rz, 1.95f, -1.3f, -1.5f, 0.35f, 0.5f, 0.12f);
		// Flammen-Zeichen auf der Stirn
		b.color(R);
		b.boxRot("m", px, py, pz, 0, ry, rz, -0.25f, -2.4f, -1.5f, 0.5f, 1.1f, 0.12f);
		b.boxRot("m", px, py, pz, 0, ry, rz, -0.6f, -1.9f, -1.5f, 0.35f, 0.6f, 0.12f);
		b.boxRot("m", px, py, pz, 0, ry, rz, 0.25f, -1.9f, -1.5f, 0.35f, 0.6f, 0.12f);
		b.color(RL);
		b.boxRot("m", px, py, pz, 0, ry, rz, -0.12f, -2.1f, -1.55f, 0.24f, 0.5f, 0.1f);
		// Wangen-Wellen (grün)
		b.color(G);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.6f, 0.3f, -1.4f, 1.0f, 0.22f, 0.1f);
		b.boxRot("m", px, py, pz, 0, ry, rz, -2.4f, 0.7f, -1.4f, 0.8f, 0.22f, 0.1f);
		b.boxRot("m", px, py, pz, 0, ry, rz, 1.6f, 0.3f, -1.4f, 1.0f, 0.22f, 0.1f);
		b.boxRot("m", px, py, pz, 0, ry, rz, 1.6f, 0.7f, -1.4f, 0.8f, 0.22f, 0.1f);
		// Quasten unten an der Maske (pendeln)
		for (int s = 0; s < 2; s++) {
			float[] q = rot(ry, rz, s == 0 ? -1.7f : 1.7f, 2.2f, -0.6f);
			float qx = px + q[0], qy = py + q[1], qz = pz + q[2];
			String t = "p" + s;
			b.color(CORD);
			b.boxAt(t, qx, qy, qz, -0.1f, 0, -0.1f, 0.2f, 1.6f, 0.2f);
			b.color(R);
			b.boxAt(t, qx, qy, qz, -0.35f, 1.5f, -0.35f, 0.7f, 0.7f, 0.7f);
			b.color(0xF2C14E);
			b.boxAt(t, qx, qy, qz, -0.38f, 1.62f, -0.38f, 0.76f, 0.16f, 0.76f);
			b.color(RL);
			b.boxAt(t, qx, qy, qz, -0.3f, 2.2f, -0.3f, 0.6f, 1.4f, 0.6f);
			b.color(R);
			b.boxAt(t, qx, qy, qz, -0.2f, 3.5f, -0.2f, 0.4f, 0.3f, 0.4f);
		}
	}

	private static void foxAnim(Cosmetic.Piece p, Motion m) {
		if (p.tag.charAt(0) == 'p') {
			int s = Rig.digit(p.tag, 1);
			p.rx = p.baseRx + Math.max(-0.7f, m.swingX) * 0.9f + Rig.wind(m) * 0.8f;
			p.rz = p.baseRz + m.swingZ * 0.9f + (float) Math.sin(m.t * 2.3f + s * 1.6f) * 0.05f;
		}
	}

	static void register() {
		hat("hat_klm", "KLM Bandana + Pixel-Brille", "KLM", 0, b -> {
			klmBandana(b);
			klmPixel(b);
		}, Hats::klmAnim);
		hat("hat_straw", "Strohhut", "One Piece", 600, Hats::strawHat, Hats::strawAnim);
		hat("hat_leafband", "Ninja-Stirnband", "Naruto", 550, Hats::leafBand, Hats::leafAnim);
		hat("hat_saiyan", "Super-Saiyajin-Haare", "Dragon Ball", 800, Hats::saiyanHair, Hats::saiyanAnim);
		hat("hat_foxmask", "Fuchsmaske", "Demon Slayer", 600, Hats::foxMask, Hats::foxAnim);
	}

	private Hats() {
	}
}
