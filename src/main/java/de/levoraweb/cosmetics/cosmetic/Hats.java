package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

import static de.levoraweb.cosmetics.cosmetic.Shapes.*;

/** Hüte, Haare und Kopfschmuck (am Kopf befestigt; Kopf = x -4..4, y -8..0, z -4..4). */
final class Hats {

	private static void hat(String id, String name, String theme, int price, Consumer<PieceBuilder> d) {
		Cosmetics.add(new Cosmetic(id, name, Slot.HAT, Attach.HEAD, d, Hats::anim), price, theme);
	}

	static void anim(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		switch (p.tag.charAt(0)) {
			case 'o' -> { // Heiligenschein: schwebt und dreht sich langsam
				p.py += (float) Math.sin(t * 2.2f) * 0.35f;
				p.ry += t * 0.9f;
			}
			case 's' -> { // Energie-Haare flimmern
				float k = (float) Math.sin(t * 14f + p.baseX * 2.1f + p.baseZ * 1.3f);
				p.py += k * 0.12f;
				p.rx += k * 0.03f;
			}
			case 't' -> { // Stirnband-Enden flattern
				int i = p.tag.length() > 1 ? p.tag.charAt(1) - '0' : 0;
				p.rx += 0.35f + limb * 0.7f + (float) Math.sin(t * (4f + limb * 6f) + i) * (0.12f + 0.2f * limb);
				p.rz += (i == 0 ? -1f : 1f) * (0.25f + (float) Math.sin(t * 3f + i * 1.3f) * 0.08f);
			}
			case 'e' -> { // Katzenohren zucken ab und zu
				float tw = (float) Math.sin(t * 0.9f + (p.tag.charAt(1) - '0') * 2.5f);
				if (tw > 0.93f) p.rz += (tw - 0.93f) * 6f * (p.tag.charAt(1) == '0' ? -1f : 1f);
			}
			case 'g' -> { // Edelsteine funkeln
				p.ry += t * 1.5f;
			}
			case 'q' -> { // Sonnenbrille fällt alle 8 Sekunden von oben auf die Augen ("Deal with it")
				float c = t % 8f;
				if (c < 0.7f) {
					float k = 1f - c / 0.7f;
					p.py -= k * k * 9f;
				}
			}
			case 'z' -> { // Kettensäge vibriert
				p.py += (float) Math.sin(t * 60f) * 0.06f;
				p.px += (float) Math.cos(t * 47f) * 0.04f;
			}
			case 'w' -> { // Zauberhut-Spitze wippt
				int i = p.tag.length() > 1 ? p.tag.charAt(1) - '0' : 0;
				p.rz += (float) Math.sin(t * 2.2f - i * 0.5f) * 0.04f * i;
				p.rx += limb * 0.05f * i;
			}
			default -> {
			}
		}
	}

	static void register() {
		// ------------------------------------------------------------ One Piece
		hat("hat_straw", "Strohhut", "One Piece", 600, b -> {
			int S = 0xE9C46A, SD = 0xC99A3E, SL = 0xF6DC92, R = 0xD62828;
			b.color(SD);
			disc(b, "h", 0, -8.0f, 0, 7.6f, 0.5f, 0.5f);
			b.color(S);
			disc(b, "h", 0, -8.25f, 0, 7.0f, 0.5f, 0.5f);
			b.color(SL);
			ring(b, "h", 0, -8.0f, 0, 5.6f, 0.35f, 0.55f, 28);
			b.color(SD);
			ring(b, "h", 0, -8.0f, 0, 6.6f, 0.3f, 0.55f, 32);
			// Krone (gestufte Kuppel)
			b.color(S);
			disc(b, "h", 0, -11.2f, 0, 4.5f, 3.0f, 0.5f);
			disc(b, "h", 0, -12.0f, 0, 3.9f, 0.8f, 0.5f);
			b.color(SL);
			disc(b, "h", 0, -12.5f, 0, 3.0f, 0.5f, 0.5f);
			// rotes Band
			b.color(R);
			ring(b, "h", 0, -9.0f, 0, 4.6f, 0.4f, 1.1f, 28);
		});
		hat("hat_marine", "Marine-Mütze", "One Piece", 350, b -> {
			int W = 0xF4F6FA, B = 0x1E4FA8;
			b.color(W);
			b.box("h", -4.5f, -10.4f, -4.5f, 9f, 2.4f, 9f);
			b.box("h", -4.0f, -11.0f, -4.0f, 8f, 0.6f, 8f);
			b.color(B);
			b.box("h", -4.6f, -8.6f, -4.6f, 9.2f, 0.9f, 9.2f);
			b.color(0x1A1A22);
			b.box("h", -4.2f, -8.0f, -7.2f, 8.4f, 0.4f, 3.0f);
			b.color(B).glow(true);
			b.box("h", -1.6f, -10.0f, -4.65f, 3.2f, 0.5f, 0.2f);
			b.box("h", -0.25f, -10.4f, -4.66f, 0.5f, 1.4f, 0.2f);
		});

		// ------------------------------------------------------------ Naruto
		hat("hat_leafband", "Ninja-Stirnband", "Naruto", 550, b -> {
			int Y = 0xFFD23F, YD = 0xE8A317, BL = 0x1F2A55, M = 0xC8D0DC, MD = 0x6A7383;
			hairCap(b, Y, YD);
			for (int i = 0; i < 11; i++) {
				float a = (i / 10f - 0.5f) * 2.4f;
				float x = (float) Math.sin(a) * 3.2f, z = (float) Math.cos(a) * 1.6f + 0.6f;
				spike(b, "h", x, -8.2f, z, -0.35f - (float) Math.cos(a) * 0.25f, a * 0.55f, 3.6f + (i % 3) * 0.8f, 2.2f, Y, YD);
			}
			for (int i = 0; i < 5; i++) {
				float x = -3.6f + i * 1.8f;
				spike(b, "h", x, -7.6f, 3.6f, -1.25f, (x / 4f) * 0.4f, 3.0f, 2.0f, Y, YD);
			}
			b.color(BL);
			b.box("h", -4.45f, -6.9f, -4.45f, 8.9f, 1.7f, 8.9f);
			b.color(M);
			b.box("h", -2.8f, -7.2f, -4.8f, 5.6f, 2.3f, 0.45f);
			b.color(MD);
			b.box("h", -2.8f, -7.2f, -4.85f, 5.6f, 0.25f, 0.2f);
			b.box("h", -2.8f, -5.15f, -4.85f, 5.6f, 0.25f, 0.2f);
			b.cube("h", -2.3f, -6.05f, -4.85f, 0.35f, 0);
			b.cube("h", 2.3f, -6.05f, -4.85f, 0.35f, 0);
			// Blatt-Spirale
			b.box("h", -0.9f, -6.7f, -4.9f, 1.8f, 0.25f, 0.15f);
			b.box("h", 0.65f, -6.7f, -4.9f, 0.25f, 1.3f, 0.15f);
			b.box("h", -0.5f, -5.65f, -4.9f, 1.4f, 0.25f, 0.15f);
			b.box("h", -0.5f, -6.25f, -4.9f, 0.25f, 0.85f, 0.15f);
			b.box("h", -0.3f, -6.25f, -4.9f, 0.6f, 0.25f, 0.15f);
			b.box("h", -1.15f, -6.0f, -4.9f, 0.25f, 0.9f, 0.15f);
			// Bandenden hinten
			b.color(BL);
			b.boxAt("t0", -0.6f, -6.1f, 4.5f, -0.5f, 0, 0, 1.0f, 4.2f, 0.3f);
			b.boxAt("t1", 0.6f, -6.1f, 4.5f, -0.5f, 0, 0, 1.0f, 3.6f, 0.3f);
		});

		// ------------------------------------------------------------ Dragon Ball
		hat("hat_saiyan", "Super-Saiyajin-Haare", "Dragon Ball", 800, b -> {
			int G = 0xFFE04A, GL = 0xFFF6B0, GD = 0xF2B705;
			b.glow(true);
			hairCap(b, G, GD);
			b.glow(true);
			float[][] sp = { // x, z, rx, rz, len
					{0, -1.5f, -0.25f, 0, 7.5f}, {-2.2f, -1.0f, -0.3f, -0.45f, 6.8f}, {2.2f, -1.0f, -0.3f, 0.45f, 6.8f},
					{-3.5f, 0.6f, -0.45f, -0.85f, 6.0f}, {3.5f, 0.6f, -0.45f, 0.85f, 6.0f},
					{-1.2f, 1.6f, -0.75f, -0.25f, 7.2f}, {1.2f, 1.6f, -0.75f, 0.25f, 7.2f},
					{-2.8f, 3.0f, -1.05f, -0.55f, 6.0f}, {2.8f, 3.0f, -1.05f, 0.55f, 6.0f}, {0, 3.4f, -1.25f, 0, 6.4f},
					{-3.9f, -2.6f, 0.05f, -1.15f, 4.6f}, {3.9f, -2.6f, 0.05f, 1.15f, 4.6f},
			};
			for (float[] s : sp) spike(b, "s", s[0], -8.0f, s[1], s[2], s[3], s[4], 2.6f, G, GL);
			// Strähne über der Stirn
			b.color(G);
			b.boxRot("s", 0.6f, -7.6f, -4.5f, 0.25f, 0, 0.35f, -0.5f, 0, -0.4f, 1.0f, 3.6f, 0.8f);
			b.glow(false).color(0x2A9DF4);
			b.box("h", -2.7f, -4.7f, -4.15f, 1.3f, 0.6f, 0.2f);
			b.box("h", 1.4f, -4.7f, -4.15f, 1.3f, 0.6f, 0.2f);
		});

		// ------------------------------------------------------------ Jujutsu Kaisen
		hat("hat_blindfold", "Augenbinde", "Jujutsu Kaisen", 700, b -> {
			int W = 0xF2F5FA, WD = 0xC9D3E3, K = 0x16161C;
			hairCap(b, W, WD);
			for (int i = 0; i < 13; i++) {
				float a = i * 2.4f;
				float r = 1.2f + (i % 4) * 0.8f;
				float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
				spike(b, "h", x, -8.2f, z, -z * 0.12f - 0.1f, x * 0.16f, 3.8f + (i % 3), 2.3f, W, WD);
			}
			b.color(K);
			b.box("h", -4.6f, -6.2f, -4.6f, 9.2f, 2.4f, 9.2f);
			b.color(0x2A2A34);
			b.box("h", -4.65f, -5.2f, -4.65f, 9.3f, 0.25f, 0.2f);
		});

		// ------------------------------------------------------------ Demon Slayer
		hat("hat_foxmask", "Fuchsmaske", "Demon Slayer", 600, b -> {
			int W = 0xF6F3EC, R = 0xD7263D, K = 0x1E1A1A;
			// Schnur ums Kinn/Kopf
			b.color(R);
			b.box("h", -4.4f, -7.6f, -4.4f, 8.8f, 0.4f, 8.8f);
			// Maske seitlich am Kopf (rechte Seite), gekippt
			float px = -4.6f, py = -6.8f, pz = -0.6f, ry = PI / 2f, rz = -0.35f;
			b.color(W);
			b.boxRot("m", px, py, pz, 0, ry, rz, -2.8f, -2.6f, -1.6f, 5.6f, 5.2f, 1.6f);
			b.boxRot("m", px, py, pz, 0, ry, rz, -1.4f, 0.2f, -2.8f, 2.8f, 2.0f, 1.4f);
			b.boxRot("m", px, py, pz, 0, ry, rz, -2.8f, -4.4f, -1.2f, 1.6f, 1.8f, 1.0f);
			b.boxRot("m", px, py, pz, 0, ry, rz, 1.2f, -4.4f, -1.2f, 1.6f, 1.8f, 1.0f);
			b.color(R);
			b.boxRot("m", px, py, pz, 0, ry, rz, -2.4f, -4.0f, -1.3f, 0.8f, 1.2f, 0.2f);
			b.boxRot("m", px, py, pz, 0, ry, rz, 1.6f, -4.0f, -1.3f, 0.8f, 1.2f, 0.2f);
			b.boxRot("m", px, py, pz, 0, ry, rz, -2.2f, -1.6f, -1.7f, 1.3f, 0.35f, 0.2f);
			b.boxRot("m", px, py, pz, 0, ry, rz, 0.9f, -1.6f, -1.7f, 1.3f, 0.35f, 0.2f);
			b.boxRot("m", px, py, pz, 0, ry, rz, -0.25f, -2.6f, -1.7f, 0.5f, 1.4f, 0.2f);
			b.color(K);
			b.boxRot("m", px, py, pz, 0, ry, rz, -1.9f, -0.9f, -1.7f, 1.2f, 0.5f, 0.2f);
			b.boxRot("m", px, py, pz, 0, ry, rz, 0.7f, -0.9f, -1.7f, 1.2f, 0.5f, 0.2f);
			b.boxRot("m", px, py, pz, 0, ry, rz, -0.4f, 0.4f, -2.9f, 0.8f, 0.5f, 0.2f);
			b.color(0x4FB286);
			b.boxRot("m", px, py, pz, 0, ry, rz, -2.6f, 1.4f, -1.7f, 5.2f, 0.3f, 0.2f);
		});

		// ------------------------------------------------------------ Hunter x Hunter
		hat("hat_hunter", "Stachelhaar", "Hunter x Hunter", 500, b -> {
			int K = 0x1E2420, G = 0x2F6B3C;
			hairCap(b, K, G);
			for (int i = 0; i < 16; i++) {
				float a = i * 2.39996f;
				float r = (float) Math.sqrt((i + 0.5f) / 16f) * 3.8f;
				float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r - 0.4f;
				spike(b, "h", x, -8.2f, z, -z * 0.09f - 0.05f, x * 0.09f, 5.5f + (i % 4) * 0.9f, 2.4f, K, G);
			}
		});

		// ------------------------------------------------------------ Himmlisch / Levora
		hat("hat_halo", "Heiligenschein", "Levora", 0, b -> {
			b.color(0xFFE27A).glow(true);
			ring(b, "o", 0, -11.6f, 0, 3.7f, 0.7f, 0.55f, 24);
			b.color(0xFFF6CF);
			ring(b, "o", 0, -11.6f, 0, 3.7f, 0.3f, 0.75f, 24);
		});
		hat("hat_crown", "Königskrone", "Levora", 900, b -> {
			int G = 0xF5C542, GD = 0xC8931E;
			b.color(G);
			b.box("h", -4.6f, -10.0f, -4.6f, 9.2f, 2.0f, 0.5f);
			b.box("h", -4.6f, -10.0f, 4.1f, 9.2f, 2.0f, 0.5f);
			b.box("h", -4.6f, -10.0f, -4.1f, 0.5f, 2.0f, 8.2f);
			b.box("h", 4.1f, -10.0f, -4.1f, 0.5f, 2.0f, 8.2f);
			b.color(GD);
			b.box("h", -4.7f, -8.3f, -4.7f, 9.4f, 0.5f, 9.4f);
			b.color(G);
			for (int i = 0; i < 4; i++) {
				float x = -4.1f + i * 2.73f;
				for (int side = 0; side < 4; side++) {
					float w = 1.4f;
					float[] p = switch (side) {
						case 0 -> new float[]{x, -4.6f, w, 0.5f};
						case 1 -> new float[]{x, 4.1f, w, 0.5f};
						case 2 -> new float[]{-4.6f, x, 0.5f, w};
						default -> new float[]{4.1f, x, 0.5f, w};
					};
					b.box("h", p[0], -11.2f, p[1], p[2], 1.2f, p[3]);
					b.box("h", p[0] + p[2] * 0.25f, -11.9f, p[1] + p[3] * 0.25f, p[2] * 0.5f, 0.7f, p[3] * 0.5f);
				}
			}
			int[] gems = {0xE53950, 0x3D7BFF, 0x34C77B};
			for (int i = 0; i < 3; i++) {
				b.color(gems[i]).glow(true);
				b.cube("g", -2.6f + i * 2.6f, -9.0f, -4.8f, 0.9f, PI / 4f);
				b.cube("g", -2.6f + i * 2.6f, -9.0f, 4.8f, 0.9f, PI / 4f);
			}
			b.color(0xFFFFFF).glow(true);
			b.cube("g", 0, -12.3f, -4.6f, 0.6f, PI / 4f);
		});
		hat("hat_horns", "Dämonenhörner", "Levora", 700, b -> {
			for (int s = -1; s <= 1; s += 2) {
				float x = s * 2.6f, y = -8.0f, z = -1.0f, ang = s * 0.9f;
				for (int i = 0; i < 7; i++) {
					float w = 1.9f - i * 0.22f;
					b.color(i >= 5 ? 0xFF5A2A : i >= 3 ? 0x5A1418 : 0x2A0A0E).glow(i >= 5);
					b.boxRot("h", x, y, z, -0.15f * i, 0, ang, -w / 2f, -1.2f, -w / 2f, w, 1.3f, w);
					x += (float) Math.sin(ang) * 1.1f;
					y -= (float) Math.cos(ang) * 1.1f;
					z += 0.15f * i;
					ang -= s * 0.28f;
				}
			}
		});
		hat("hat_catears", "Katzenohren", "Levora", 250, b -> {
			int K = 0x2B2B33, P = 0xF7A8C6;
			b.color(K);
			b.box("h", -4.4f, -8.5f, -1.0f, 8.8f, 0.6f, 1.2f);
			for (int s = 0; s < 2; s++) {
				float x = s == 0 ? -2.6f : 2.6f;
				String tag = "e" + s;
				float rz = s == 0 ? -0.25f : 0.25f;
				b.color(K);
				b.boxRot(tag, x, -8.4f, -0.4f, 0, 0, rz, -1.6f, -1.2f, -0.5f, 3.2f, 1.2f, 1.0f);
				b.boxRot(tag, x, -8.4f, -0.4f, 0, 0, rz, -1.2f, -2.3f, -0.5f, 2.4f, 1.2f, 1.0f);
				b.boxRot(tag, x, -8.4f, -0.4f, 0, 0, rz, -0.7f, -3.3f, -0.5f, 1.4f, 1.1f, 1.0f);
				b.boxRot(tag, x, -8.4f, -0.4f, 0, 0, rz, -0.3f, -4.0f, -0.5f, 0.6f, 0.8f, 1.0f);
				b.color(P);
				b.boxRot(tag, x, -8.4f, -0.4f, 0, 0, rz, -0.9f, -2.2f, -0.6f, 1.8f, 1.4f, 0.2f);
				b.boxRot(tag, x, -8.4f, -0.4f, 0, 0, rz, -0.4f, -3.1f, -0.6f, 0.8f, 0.9f, 0.2f);
			}
		});

		// ------------------------------------------------------------ Attack on Titan
		hat("hat_scouthood", "Aufklärer-Kapuze", "Attack on Titan", 500, b -> {
			int G = 0x2F5A33, GD = 0x21421F, GL = 0x3E7042;
			b.color(G);
			b.box("h", -4.75f, -8.9f, -3.6f, 9.5f, 1.0f, 8.4f);
			b.box("h", -4.75f, -8.2f, -3.6f, 0.6f, 8.6f, 8.4f);
			b.box("h", 4.15f, -8.2f, -3.6f, 0.6f, 8.6f, 8.4f);
			b.box("h", -4.75f, -8.6f, 4.15f, 9.5f, 9.4f, 0.7f);
			// Kapuzenspitze hinten oben
			b.color(GD);
			b.box("h", -3.6f, -9.4f, 1.0f, 7.2f, 0.8f, 3.9f);
			b.box("h", -2.2f, -9.8f, 2.6f, 4.4f, 0.6f, 2.0f);
			// heller Rand ums Gesicht
			b.color(GL);
			b.box("h", -4.8f, -9.0f, -4.15f, 9.6f, 0.9f, 0.6f);
			b.box("h", -4.8f, -8.2f, -4.15f, 0.65f, 8.4f, 0.6f);
			b.box("h", 4.15f, -8.2f, -4.15f, 0.65f, 8.4f, 0.6f);
			// Stoff fällt auf die Schultern
			b.color(G);
			b.box("h", -4.9f, 0.0f, -2.6f, 9.8f, 1.4f, 7.4f);
			// kleines Wappen hinten
			b.color(0xF2F4F8);
			b.box("h", -1.6f, -5.6f, 4.9f, 1.5f, 2.4f, 0.15f);
			b.color(0x2F5FB3);
			b.box("h", 0.1f, -5.6f, 4.9f, 1.5f, 2.4f, 0.15f);
		});

		// ------------------------------------------------------------ Bleach
		hat("hat_hollowmask", "Hollow-Maske", "Bleach", 750, b -> {
			int W = 0xF4F2EA, WD = 0xD6D2C4, K = 0x101014, R = 0xC8102E;
			b.color(W);
			b.box("h", -4.3f, -8.3f, -4.75f, 8.6f, 8.0f, 0.5f);
			b.box("h", -4.4f, -8.4f, -4.3f, 0.5f, 6.0f, 2.2f);
			b.box("h", 3.9f, -8.4f, -4.3f, 0.5f, 6.0f, 2.2f);
			b.color(WD);
			b.box("h", -1.0f, -6.2f, -5.15f, 2.0f, 2.4f, 0.4f); // Nase
			// Augenlöcher
			b.color(K);
			b.box("h", -3.3f, -5.4f, -4.8f, 2.3f, 1.3f, 0.1f);
			b.box("h", 1.0f, -5.4f, -4.8f, 2.3f, 1.3f, 0.1f);
			b.color(0xFFD23F).glow(true);
			b.box("h", -2.5f, -5.1f, -4.85f, 0.6f, 0.6f, 0.1f);
			b.box("h", 1.9f, -5.1f, -4.85f, 0.6f, 0.6f, 0.1f);
			b.glow(false);
			// rote Streifen über die linke Gesichtshälfte
			b.color(R);
			b.box("h", 1.3f, -8.3f, -4.8f, 0.7f, 2.8f, 0.1f);
			b.box("h", 2.5f, -8.3f, -4.8f, 0.7f, 2.6f, 0.1f);
			b.box("h", 1.3f, -4.0f, -4.8f, 0.7f, 3.3f, 0.1f);
			b.box("h", 2.5f, -4.0f, -4.8f, 0.7f, 2.4f, 0.1f);
			// Zähne
			b.color(K);
			b.box("h", -3.0f, -2.0f, -4.8f, 6.0f, 1.2f, 0.1f);
			b.color(W);
			for (int i = 0; i < 7; i++) b.box("h", -2.85f + i * 0.85f, -2.0f + (i % 2) * 0.3f, -4.85f, 0.55f, 0.9f, 0.1f);
			// kleine Hörner an der Stirn
			b.color(W);
			b.boxRot("h", -3.2f, -8.0f, -3.8f, -0.3f, 0, -0.4f, -0.5f, -2.4f, -0.5f, 1.0f, 2.4f, 1.0f);
			b.boxRot("h", 3.2f, -8.0f, -3.8f, -0.3f, 0, 0.4f, -0.5f, -2.4f, -0.5f, 1.0f, 2.4f, 1.0f);
		});

		// ------------------------------------------------------------ Chainsaw Man
		hat("hat_chainsaw", "Kettensägen-Kopf", "Chainsaw Man", 900, b -> {
			int O = 0xF27A1A, OD = 0xB8520C, M = 0xB8BEC8, MD = 0x7A808C, MT = 0xE8ECF4;
			b.color(O);
			b.box("h", -4.5f, -8.7f, -4.5f, 9.0f, 3.2f, 9.0f);
			b.box("h", -4.55f, -5.5f, 0.5f, 9.1f, 3.0f, 4.05f);
			b.color(OD);
			b.box("h", -4.6f, -5.7f, -4.6f, 9.2f, 0.5f, 9.2f);
			// Griffbügel seitlich
			b.color(0x2A2A30);
			for (int s2 = -1; s2 <= 1; s2 += 2) {
				b.box("h", s2 * 4.6f - 0.35f, -8.0f, -1.5f, 0.7f, 0.6f, 3.0f);
				b.box("h", s2 * 4.6f - 0.35f, -8.0f, -1.5f, 0.7f, 2.4f, 0.6f);
			}
			// Klinge aus der Stirn, leicht nach oben gekippt
			float px = 0, py = -7.0f, pz = -4.4f, rx = 0.35f;
			b.color(MD);
			b.boxRot("z", px, py, pz, rx, 0, 0, -1.1f, -1.6f, -1.2f, 2.2f, 3.2f, 1.4f);
			b.color(M);
			b.boxRot("z", px, py, pz, rx, 0, 0, -0.5f, -1.3f, -9.2f, 1.0f, 2.6f, 8.2f);
			b.boxRot("z", px, py, pz, rx, 0, 0, -0.5f, -1.0f, -10.0f, 1.0f, 2.0f, 0.9f);
			b.color(MT);
			for (int i = 0; i < 8; i++) {
				float z = -9.4f + i * 1.05f;
				b.boxRot("z", px, py, pz, rx, 0, 0, -0.35f, -1.8f, z, 0.7f, 0.55f, 0.55f);
				b.boxRot("z", px, py, pz, rx, 0, 0, -0.35f, 1.25f, z + 0.5f, 0.7f, 0.55f, 0.55f);
			}
		});

		// ------------------------------------------------------------ Memes
		hat("hat_dealwithit", "Deal-With-It-Brille", "Memes", 400, b -> {
			int K = 0x0A0A0C;
			b.color(K);
			b.box("q", -4.3f, -5.6f, -4.65f, 8.6f, 0.7f, 0.4f);
			b.box("q", -3.6f, -4.9f, -4.65f, 3.2f, 0.7f, 0.4f);
			b.box("q", -3.0f, -4.2f, -4.65f, 2.0f, 0.7f, 0.4f);
			b.box("q", 0.4f, -4.9f, -4.65f, 3.2f, 0.7f, 0.4f);
			b.box("q", 1.0f, -4.2f, -4.65f, 2.0f, 0.7f, 0.4f);
			b.box("q", -4.35f, -5.6f, -4.3f, 0.4f, 0.5f, 5.0f);
			b.box("q", 3.95f, -5.6f, -4.3f, 0.4f, 0.5f, 5.0f);
			b.color(0xFFFFFF).glow(true);
			b.box("q", -3.3f, -4.9f, -4.7f, 0.6f, 0.6f, 0.1f);
			b.box("q", -2.7f, -4.3f, -4.7f, 0.6f, 0.6f, 0.1f);
			b.box("q", 0.7f, -4.9f, -4.7f, 0.6f, 0.6f, 0.1f);
			b.box("q", 1.3f, -4.3f, -4.7f, 0.6f, 0.6f, 0.1f);
			b.glow(false);
		});
		hat("hat_cone", "Pylonen-Hut", "Memes", 300, b -> {
			b.color(0x1E1E22);
			b.box("h", -5.0f, -8.7f, -5.0f, 10.0f, 0.8f, 10.0f);
			int O = 0xFF6A1A, Wt = 0xF4F4F4;
			cone(b, "h", 0, -8.7f, 0, 4.2f, 10f, 10, new int[]{O, O, Wt, Wt, O, O, Wt, O, O, O});
		});
		hat("hat_tophat", "Gentleman-Zylinder", "Memes", 450, b -> {
			int K = 0x17171C, KL = 0x26262E;
			b.color(K);
			disc(b, "h", 0, -8.6f, 0, 6.2f, 0.5f, 0.5f);
			b.color(K);
			b.box("h", -3.6f, -15.2f, -3.6f, 7.2f, 6.6f, 7.2f);
			b.color(KL);
			b.box("h", -3.5f, -15.4f, -3.5f, 7.0f, 0.3f, 7.0f);
			b.color(0xB3141A);
			b.box("h", -3.7f, -10.4f, -3.7f, 7.4f, 1.2f, 7.4f);
			// Monokel am rechten Auge
			b.color(0xF5C542).glow(true);
			ringXY(b, "h", -2.2f, -4.6f, -4.55f, 1.15f, 0.3f, 0.2f, 12);
			b.glow(false).color(0xF5C542);
			b.box("h", -1.2f, -3.6f, -4.5f, 0.2f, 3.6f, 0.2f);
		});

		// ------------------------------------------------------------ Levora: Fantasy
		hat("hat_wizard", "Zaubererhut", "Levora", 700, b -> {
			int P = 0x3B1F7A, PD = 0x2A1458, G = 0xF5C542;
			b.color(PD);
			disc(b, "h", 0, -8.4f, 0, 7.4f, 0.6f, 0.5f);
			// Kegel in Segmenten, die zur Spitze nach hinten knicken
			float y = -8.4f, z = 0;
			for (int i = 0; i < 7; i++) {
				float r = 4.4f - i * 0.58f;
				float h = 1.7f;
				b.color(i % 2 == 0 ? P : PD);
				b.boxRot("w" + i, 0, y, z, 0, 0, 0, -r, -h, -r * 0.72f, 2 * r, h + 0.05f, 2 * r * 0.72f);
				b.boxRot("w" + i, 0, y, z, 0, 0, 0, -r * 0.72f, -h, -r, 2 * r * 0.72f, h + 0.05f, 2 * r);
				y -= h;
				z += i >= 3 ? 0.55f * (i - 2) : 0;
			}
			b.color(G);
			ring(b, "h", 0, -9.4f, 0, 4.45f, 0.4f, 1.0f, 26);
			b.color(G).glow(true);
			b.cube("g", -2.0f, -11.5f, -3.4f, 0.8f, PI / 4f);
			b.cube("g", 1.6f, -13.6f, -2.6f, 0.6f, PI / 4f);
			b.cube("g", 0.4f, -10.6f, -3.9f, 0.5f, PI / 4f);
			b.color(0xFFF6CF);
			b.cube("w6", 0, y - 0.6f, z, 0.9f, PI / 4f);
			b.glow(false);
		});
		hat("hat_viking", "Wikingerhelm", "Levora", 650, b -> {
			int S = 0x9AA2AE, SD = 0x6A7280, BR = 0x8A5A32, H = 0xF2E6D0, HD = 0xC9B89A;
			b.color(S);
			blob(b, "h", 0, -8.0f, 0, 4.7f, 2.6f, 4.7f, 5);
			b.color(SD);
			b.box("h", -4.75f, -8.0f, -4.75f, 9.5f, 1.2f, 9.5f);
			b.color(0xC9CED8);
			for (int i = 0; i < 8; i++) {
				float a = i * PI / 4f;
				b.cube("h", (float) Math.sin(a) * 4.8f, -7.4f, (float) Math.cos(a) * 4.8f, 0.5f, 0);
			}
			b.color(SD);
			b.box("h", -0.45f, -7.0f, -4.95f, 0.9f, 3.6f, 0.4f);
			b.box("h", -0.5f, -10.8f, -0.5f, 1.0f, 2.6f, 1.0f);
			b.color(BR);
			b.box("h", -0.6f, -11.0f, -0.6f, 1.2f, 0.5f, 1.2f);
			for (int s2 = -1; s2 <= 1; s2 += 2) {
				float x = s2 * 4.2f, yy = -8.6f, ang = s2 * 1.35f;
				for (int i = 0; i < 6; i++) {
					float w = 1.8f - i * 0.24f;
					b.color(i >= 4 ? HD : H);
					b.boxRot("h", x, yy, -0.6f, 0, 0, ang, -w / 2f, -1.25f, -w / 2f, w, 1.35f, w);
					x += (float) Math.sin(ang) * 1.15f;
					yy -= (float) Math.cos(ang) * 1.15f;
					ang -= s2 * 0.32f;
				}
			}
		});
		hat("hat_samurai", "Samurai-Kabuto", "Levora", 950, b -> {
			int R = 0x8E1B20, RD = 0x5E1014, K = 0x1A1416, G = 0xF5C542;
			b.color(R);
			blob(b, "h", 0, -8.2f, 0.2f, 4.8f, 2.4f, 4.9f, 4);
			b.color(K);
			b.box("h", -4.9f, -8.2f, -4.9f, 9.8f, 0.9f, 9.8f);
			b.color(RD);
			b.box("h", -5.0f, -8.0f, -5.6f, 10.0f, 0.5f, 1.2f);
			// Nackenschutz (gestufte Lamellen)
			for (int i = 0; i < 4; i++) {
				float o = 4.9f + i * 0.45f;
				b.color(i % 2 == 0 ? R : K);
				b.box("h", -o, -7.3f + i * 1.15f, -2.4f, 0.5f, 1.2f, o + 2.4f);
				b.box("h", o - 0.5f, -7.3f + i * 1.15f, -2.4f, 0.5f, 1.2f, o + 2.4f);
				b.box("h", -o, -7.3f + i * 1.15f, o - 0.5f, 2 * o, 1.2f, 0.5f);
			}
			b.color(G);
			b.box("h", -4.95f, -6.2f, -2.4f, 0.1f, 4.6f, 0.2f);
			b.box("h", 4.85f, -6.2f, -2.4f, 0.1f, 4.6f, 0.2f);
			// goldene Hörner (Kuwagata) vorne
			b.color(G).glow(true);
			b.box("h", -0.9f, -9.4f, -5.4f, 1.8f, 1.4f, 0.5f);
			for (int s2 = -1; s2 <= 1; s2 += 2) {
				float x = s2 * 0.6f, yy = -9.2f, ang = s2 * 0.35f;
				for (int i = 0; i < 6; i++) {
					b.boxRot("h", x, yy, -5.3f, 0, 0, ang, -0.35f, -1.3f, -0.2f, 0.7f, 1.4f, 0.4f);
					x += (float) Math.sin(ang) * 1.25f;
					yy -= (float) Math.cos(ang) * 1.25f;
					ang += s2 * 0.13f;
				}
			}
			b.glow(false);
		});
	}

	private Hats() {
	}
}
