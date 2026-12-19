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

	// ================================================================== Neon Gamer: RGB-Headset

	private static void headset(PieceBuilder b) {
		int K = 0x16161C, K2 = 0x26262E, G = 0x3A3A46, CU = 0x2C2C36, PAD = 0x4A4A56;
		// Kopfbügel als Bogen über den Kopf (gepolstert)
		int n = 13;
		for (int i = 0; i < n; i++) {
			float a = (i / (float) (n - 1) - 0.5f) * PI;
			float x = (float) Math.sin(a) * 4.85f, y = -4.6f - (float) Math.cos(a) * 4.45f;
			b.color(K);
			b.boxRot("h", x, y, 0.2f, 0, 0, a, -0.62f, -0.55f, -1.0f, 1.24f, 0.75f, 2.0f);
			b.color(PAD);
			b.boxRot("h", x, y, 0.2f, 0, 0, a, -0.6f, 0.15f, -0.8f, 1.2f, 0.35f, 1.6f);
		}
		b.color(G);
		b.boxRot("h", 0, -9.05f, 0.2f, 0, 0, 0, -1.6f, -0.62f, -1.05f, 3.2f, 0.25f, 2.1f);
		// Ohrmuscheln mit RGB-Ring (Regenbogen läuft durch)
		for (int s = -1; s <= 1; s += 2) {
			float x = s * 4.3f;
			float o = s < 0 ? -1f : 0f;
			b.color(PAD);
			b.box("h", x + o * 0.6f, -6.1f, -1.9f, 0.6f, 3.8f, 3.8f);
			b.color(CU);
			b.box("h", x + s * 0.6f + o * 1.3f, -6.6f, -2.1f, 1.3f, 4.8f, 4.2f);
			b.box("h", x + s * 0.6f + o * 1.3f, -6.1f, -2.6f, 1.3f, 3.8f, 5.2f);
			b.rainbow().glow(true);
			float fx = x + s * 1.9f + o * 0.25f;
			b.box("h", fx, -6.7f, -2.2f, 0.25f, 0.45f, 4.4f);
			b.box("h", fx, -2.25f, -2.2f, 0.25f, 0.45f, 4.4f);
			b.box("h", fx, -6.25f, -2.65f, 0.25f, 3.9f, 0.45f);
			b.box("h", fx, -6.25f, 1.75f, 0.25f, 3.9f, 0.45f);
			b.glow(false).color(K2);
			b.box("h", fx + s * 0.05f, -5.8f, -1.75f, 0.2f, 3.0f, 3.5f);
			b.color(0x00E5FF).glow(true);
			b.box("h", fx + s * 0.12f, -4.65f, -0.6f, 0.15f, 0.7f, 0.7f);
			b.glow(false);
		}
		// Mikrofonarm vom linken Ohr (Spieler-rechts) zum Mund
		b.color(K);
		b.boxRot("h", -5.6f, -3.6f, -1.2f, 0, -0.55f, 0.15f, -0.2f, -0.2f, -3.2f, 0.4f, 0.4f, 3.2f);
		b.boxRot("h", -4.1f, -3.1f, -3.9f, 0, -1.25f, 0, -0.2f, -0.2f, -2.2f, 0.4f, 0.4f, 2.2f);
		b.color(G);
		b.box("h", -2.5f, -3.45f, -4.95f, 1.2f, 0.75f, 0.75f);
		b.color(0xFF2A3A).glow(true);
		b.box("L", -2.0f, -3.6f, -5.0f, 0.3f, 0.2f, 0.3f);
		b.glow(false);
	}

	private static void ledAnim(Cosmetic.Piece p, Motion m) {
		if (p.tag.charAt(0) == 'L') p.hidden = (m.t % 1.6f) > 1.1f;
	}

	// ================================================================== Street King: Snapback rückwärts

	private static void snapback(PieceBuilder b) {
		int K = 0x1A1A1F, K2 = 0x26262D, SEAM = 0x34343D, GD = 0xF2C14E, GDD = 0xB8860B, W = 0xF2F2F2, U = 0x2E7D32;
		// Krone der Kappe: gestufte Kuppel (eng am Kopf)
		b.color(K);
		b.box("h", -4.35f, -8.9f, -4.35f, 8.7f, 1.6f, 8.7f);
		b.color(K2);
		b.box("h", -4.05f, -9.7f, -4.05f, 8.1f, 0.85f, 8.1f);
		b.color(K);
		b.box("h", -3.4f, -10.3f, -3.4f, 6.8f, 0.65f, 6.8f);
		b.box("h", -2.2f, -10.65f, -2.2f, 4.4f, 0.4f, 4.4f);
		// Nähte der Paneele (flach auf der Kuppel)
		b.color(SEAM);
		b.box("h", -0.08f, -10.68f, -4.37f, 0.16f, 0.05f, 8.74f);
		b.box("h", -4.37f, -10.68f, -0.08f, 8.74f, 0.05f, 0.16f);
		b.box("h", -0.08f, -9.72f, -4.4f, 0.16f, 0.85f, 0.06f);
		b.box("h", -0.08f, -9.72f, 4.34f, 0.16f, 0.85f, 0.06f);
		// Knopf oben
		b.color(K2);
		b.box("h", -0.5f, -10.95f, -0.5f, 1.0f, 0.32f, 1.0f);
		// Logo (Krone) auf dem Frontpaneel – rückwärts getragen, also hinten
		b.color(GD);
		bitmap(b, "h", new String[]{
				"X..X..X",
				"XX.X.XX",
				"XXXXXXX",
				"XXXXXXX",
		}, -1.75f, -9.95f, 4.38f, 0.5f, 0.1f);
		b.color(0xE53935);
		b.box("h", -0.25f, -9.0f, 4.42f, 0.5f, 0.4f, 0.08f);
		// Flacher Schirm nach hinten, grüne Unterseite, Größen-Sticker
		b.color(K);
		b.box("h", -4.0f, -7.85f, 4.0f, 8.0f, 0.4f, 3.6f);
		b.box("h", -3.3f, -7.85f, 7.6f, 6.6f, 0.4f, 0.6f);
		b.color(U);
		b.box("h", -3.9f, -7.47f, 4.1f, 7.8f, 0.06f, 3.4f);
		b.color(GD).glow(true);
		b.box("h", 1.0f, -7.9f, 5.6f, 1.6f, 0.06f, 1.6f);
		b.glow(false).color(GDD);
		b.box("h", 1.35f, -7.92f, 5.95f, 0.9f, 0.04f, 0.9f);
		// Snap-Verschluss vorne über der Stirn
		b.color(K2);
		b.box("h", -1.9f, -8.6f, -4.5f, 3.8f, 0.55f, 0.2f);
		b.color(W);
		for (int i = 0; i < 4; i++) b.box("h", -1.5f + i * 0.85f, -8.45f, -4.56f, 0.3f, 0.3f, 0.08f);
		b.color(0x0E0E12);
		b.box("h", -1.4f, -8.9f, -4.4f, 2.8f, 0.3f, 0.06f);
	}

	// ================================================================== Pixel Arcade: VR-Brille

	private static void vrHeadset(PieceBuilder b) {
		int W = 0xEDEFF4, WS = 0xC8CDD8, K = 0x101014, K2 = 0x1E1E26, S = 0x30303A;
		// Gehäuse vor dem Gesicht (abgerundet)
		b.color(W);
		b.box("h", -3.7f, -6.5f, -6.4f, 7.4f, 3.8f, 2.4f);
		b.box("h", -3.95f, -6.1f, -6.2f, 7.9f, 3.0f, 2.0f);
		b.color(WS);
		b.box("h", -3.7f, -2.9f, -6.3f, 7.4f, 0.3f, 2.2f);
		b.box("h", -3.6f, -6.5f, -4.2f, 7.2f, 3.8f, 0.3f);
		// Glänzende Front
		b.color(K);
		b.box("h", -3.3f, -6.1f, -6.55f, 6.6f, 3.0f, 0.2f);
		b.color(K2);
		b.box("h", -3.3f, -6.1f, -6.58f, 6.6f, 0.4f, 0.1f);
		// Lauflicht (Scanner) und Sensoren
		b.color(0xB04DFF).glow(true);
		b.box("h", -3.1f, -4.65f, -6.62f, 6.2f, 0.12f, 0.06f);
		b.color(0xFF4DD2);
		b.boxAt("s", 0, -4.75f, -6.66f, -0.45f, 0, 0, 0.9f, 0.32f, 0.08f);
		b.color(0xFFFFFF);
		for (float[] q : new float[][]{{-2.8f, -5.8f}, {2.5f, -5.8f}, {-2.8f, -3.5f}, {2.5f, -3.5f}}) {
			b.box("h", q[0], q[1], -6.62f, 0.3f, 0.3f, 0.06f);
		}
		b.glow(false);
		// Kopfband und Bügel oben
		b.color(S);
		b.box("h", -4.4f, -5.6f, -4.3f, 8.8f, 1.5f, 8.7f);
		b.box("h", -0.75f, -8.45f, -3.8f, 1.5f, 0.45f, 8.0f);
		b.color(W);
		b.box("h", -1.8f, -6.0f, 4.1f, 3.6f, 2.3f, 0.8f);
		b.color(0xB04DFF).glow(true);
		b.box("h", -1.2f, -5.1f, 4.92f, 2.4f, 0.3f, 0.1f);
		b.glow(false);
	}

	private static void vrAnim(Cosmetic.Piece p, Motion m) {
		if (p.tag.charAt(0) == 's') p.px = p.baseX + (float) Math.sin(m.t * 2.6f) * 2.6f;
	}

	// ================================================================== Esports Pro: Cyber-Visor

	private static void cyberVisor(PieceBuilder b) {
		int K = 0x14161E, M = 0x2B3240, ML = 0x4A5568, C = 0x2AD8FF, CL = 0xB6F4FF, BL = 0x1E6BFF;
		// Visier-Band um die Augen
		b.color(K);
		b.box("h", -4.45f, -6.0f, -4.6f, 8.9f, 2.2f, 0.5f);
		b.box("h", -4.6f, -6.0f, -4.45f, 0.5f, 2.2f, 5.5f);
		b.box("h", 4.1f, -6.0f, -4.45f, 0.5f, 2.2f, 5.5f);
		b.color(M);
		b.box("h", -4.5f, -6.3f, -4.65f, 9.0f, 0.3f, 0.55f);
		b.box("h", -4.5f, -3.85f, -4.65f, 9.0f, 0.3f, 0.55f);
		// Leucht-Equalizer im Visier (7 Spalten x 3 Zeilen)
		b.glow(true);
		for (int c = 0; c < 7; c++) {
			for (int r = 0; r < 3; r++) {
				b.color(r == 0 ? CL : r == 1 ? C : BL);
				b.box("v" + c + r, -3.85f + c * 1.12f, -4.55f - r * 0.55f, -4.75f, 0.9f, 0.45f, 0.08f);
			}
		}
		b.glow(false);
		// Ohrstücke mit Antenne
		for (int s = -1; s <= 1; s += 2) {
			float x = s < 0 ? -5.1f : 4.1f;
			b.color(M);
			b.box("h", x, -6.6f, -1.6f, 1.0f, 3.2f, 3.2f);
			b.color(ML);
			b.box("h", x + (s < 0 ? -0.1f : 0.1f), -6.2f, -1.2f, 1.0f, 2.4f, 2.4f);
			b.color(C).glow(true);
			b.box("h", x + (s < 0 ? -0.15f : 0.95f), -5.3f, -0.3f, 0.2f, 0.6f, 0.6f);
			b.glow(false);
		}
		b.color(ML);
		b.box("h", -4.95f, -9.4f, 0.0f, 0.3f, 2.9f, 0.3f);
		b.color(C).glow(true);
		b.box("L", -5.05f, -9.9f, -0.1f, 0.5f, 0.5f, 0.5f);
		b.glow(false);
	}

	private static void cyberAnim(Cosmetic.Piece p, Motion m) {
		char g = p.tag.charAt(0);
		if (g == 'v') {
			int c = Rig.digit(p.tag, 1), r = Rig.digit(p.tag, 2);
			float level = 1.2f + 1.8f * (0.5f + 0.5f * (float) Math.sin(m.t * (3.1f + c * 0.7f) + c * 1.3f))
					* (0.6f + 0.4f * Rig.hash((float) Math.floor(m.t * 6f), c));
			p.hidden = r >= level;
		} else if (g == 'L') {
			p.hidden = (m.t % 1.2f) > 0.8f;
		}
	}

	static void register() {
		hat("hat_klm", "KLM Bandana + Pixel-Brille", "KLM", 0, b -> {
			klmBandana(b);
			klmPixel(b);
		}, Hats::klmAnim);
		hat("hat_headset", "RGB-Gaming-Headset", "Neon Gamer", 700, Hats::headset, Hats::ledAnim);
		hat("hat_snapback", "Snapback (rückwärts)", "Street King", 450, Hats::snapback, null);
		hat("hat_vr", "VR-Brille", "Pixel Arcade", 800, Hats::vrHeadset, Hats::vrAnim);
		hat("hat_cyber", "Cyber-Visor", "Esports Pro", 900, Hats::cyberVisor, Hats::cyberAnim);
	}

	private Hats() {
	}
}
