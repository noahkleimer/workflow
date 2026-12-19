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

	// ================================================================== One Piece: Strohhut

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

	// ================================================================== One Piece: Schwertkämpfer-Bandana

	/** Quader auf einer Seite des Bandanas (0 vorne, 1 rechts, 2 links, 3 hinten). */
	private static void face(PieceBuilder b, int side, float u, float v, float w, float h) {
		switch (side) {
			case 0 -> b.box("h", u, v, -4.64f, w, h, 0.1f);
			case 1 -> b.box("h", -4.64f, v, u, 0.1f, h, w);
			case 2 -> b.box("h", 4.54f, v, -u - w, 0.1f, h, w);
			default -> b.box("h", -u - w, v, 4.54f, w, h, 0.1f);
		}
	}

	/** Schwarzes Kopftuch, das den ganzen Oberkopf bedeckt; Knoten hinten, wehende Enden, drei Goldohrringe. */
	private static void swordBandana(PieceBuilder b) {
		int K = 0x17181C, KL = 0x2B2D34, KD = 0x0B0B0D, G = 0x3E8E4A, GL = 0x5DB86A, GD = 0xF2C14E, GDD = 0xB8860B;
		// Grüne Haarspitzen unter dem Tuch (Stirn und Schläfen)
		b.color(G);
		for (int i = 0; i < 6; i++) {
			float x = -3.9f + i * 1.45f;
			b.box("h", x, -6.0f, -4.48f, 1.1f, 0.8f + (i % 2) * 0.55f, 0.4f);
		}
		b.color(GL);
		b.box("h", -4.48f, -6.1f, -3.4f, 0.4f, 1.4f, 2.4f);
		b.box("h", 4.08f, -6.1f, -3.4f, 0.4f, 1.4f, 2.4f);
		// Tuch: Kuppel und Band
		b.color(K);
		b.box("h", -4.5f, -8.3f, -4.5f, 9.0f, 2.35f, 9.0f);
		b.box("h", -4.2f, -8.85f, -4.2f, 8.4f, 0.6f, 8.4f);
		b.box("h", -3.4f, -9.15f, -3.4f, 6.8f, 0.35f, 6.8f);
		// Falten und Kanten
		b.color(KL);
		b.box("h", -4.56f, -8.35f, -4.56f, 9.12f, 0.22f, 9.12f);
		b.box("h", -2.8f, -9.17f, -3.0f, 0.3f, 0.06f, 6.0f);
		b.box("h", 1.4f, -9.17f, -2.6f, 0.3f, 0.06f, 5.2f);
		b.color(KD);
		b.box("h", -4.56f, -6.15f, -4.56f, 9.12f, 0.22f, 9.12f);
		for (int side = 0; side < 4; side++) {
			b.color(KL);
			face(b, side, -3.6f, -7.4f, 7.2f, 0.12f);
		}
		// Knoten hinten
		b.color(KD);
		b.box("h", -0.95f, -7.9f, 4.35f, 1.9f, 1.9f, 1.0f);
		b.color(K);
		b.boxRot("h", -0.6f, -7.4f, 4.9f, 0, 0, 0.55f, -1.7f, -0.5f, -0.32f, 1.7f, 1.0f, 0.64f);
		b.boxRot("h", 0.6f, -7.4f, 4.9f, 0, 0, -0.55f, 0, -0.5f, -0.32f, 1.7f, 1.0f, 0.64f);
		b.color(KL);
		b.box("h", -0.3f, -7.2f, 5.33f, 0.6f, 0.6f, 0.1f);
		for (int r = 0; r < 2; r++) {
			float x = r == 0 ? -0.55f : 0.55f;
			for (int sg = 0; sg < 3; sg++) {
				float w = sg == 2 ? 0.85f : 1.3f;
				b.color(sg == 1 ? KL : K);
				b.boxRot("r" + r + sg, x, -6.9f, 5.1f, 0, 0, r == 0 ? 0.2f : -0.2f, -w / 2f, 0, -0.14f, w, 1.4f, 0.28f);
			}
		}
		// Drei Goldohrringe am linken Ohr (Spieler-links = +x), pendeln
		for (int e = 0; e < 3; e++) {
			float z = -0.7f + e * 0.7f;
			b.color(GDD);
			b.boxRot("e" + e, 4.1f, -3.3f, z, 0, 0, 0, -0.08f, 0, -0.08f, 0.16f, 0.9f, 0.16f);
			b.color(GD).glow(true);
			b.boxRot("e" + e, 4.1f, -3.3f, z, 0, 0, 0, -0.2f, 0.8f, -0.2f, 0.4f, 1.2f, 0.4f);
			b.glow(false);
		}
	}

	private static void swordAnim(Cosmetic.Piece p, Motion m) {
		char g = p.tag.charAt(0);
		if (g == 'r') {
			int r = Rig.digit(p.tag, 1), s = Rig.digit(p.tag, 2);
			Rig.ribbon(p, m, s, 1.35f, r * 1.7f, r == 0 ? 0.25f : 0.4f, 1.5f);
		} else if (g == 'e') {
			Rig.pendulum(p, m, 1.2f);
			p.rz += (float) Math.sin(m.t * 3.1f + Rig.digit(p.tag, 1) * 1.3f) * 0.08f;
		}
	}

	// ================================================================== One Piece: Feuerfaust-Cowboyhut

	/** Oranger Cowboyhut mit hochgebogener Krempe, roter Perlenschnur und zwei Gesichts-Plaketten. */
	private static void cowboyHat(PieceBuilder b) {
		int O = 0xF08A24, OL = 0xFFB050, OD = 0xB85E10, ODD = 0x8A420A, R = 0xD62828, RL = 0xFF5A4A, B = 0x3A6FD8,
				K = 0x1A1A1A, W = 0xF4F0E4;
		// Krempe: flach in der Mitte, an den Seiten hochgebogen
		b.color(OD);
		disc(b, "h", 0, -7.9f, 0, 6.0f, 0.3f, 0.6f);
		b.color(O);
		disc(b, "h", 0, -8.15f, 0, 5.85f, 0.25f, 0.6f);
		for (int s = -1; s <= 1; s += 2) {
			b.color(O);
			b.boxRot("h", s * 4.6f, -8.1f, 0, 0, 0, s * 0.5f, s < 0 ? -2.5f : 0f, -0.3f, -4.6f, 2.5f, 0.45f, 9.2f);
			b.color(OL);
			b.boxRot("h", s * 4.6f, -8.1f, 0, 0, 0, s * 0.5f, s < 0 ? -2.3f : 0.2f, -0.35f, -4.2f, 2.1f, 0.08f, 8.4f);
		}
		// Krone mit Delle oben (zwei Höcker)
		b.color(O);
		b.box("h", -3.7f, -11.4f, -3.4f, 7.4f, 3.3f, 6.8f);
		b.box("h", -3.3f, -12.1f, -3.0f, 6.6f, 0.75f, 6.0f);
		b.color(OL);
		b.box("h", -3.3f, -12.6f, -3.0f, 2.9f, 0.55f, 6.0f);
		b.box("h", 0.4f, -12.6f, -3.0f, 2.9f, 0.55f, 6.0f);
		b.color(OD);
		b.box("h", -0.4f, -12.25f, -3.1f, 0.8f, 0.2f, 6.2f);
		b.box("h", -3.75f, -11.45f, 2.2f, 7.5f, 3.3f, 0.2f);
		// Perlenschnur (rote Kugeln, eine blaue)
		for (int i = 0; i < 20; i++) {
			float a = i * 2f * PI / 20f;
			float x = (float) Math.sin(a) * 3.85f, z = -(float) Math.cos(a) * 3.55f;
			b.color(i % 7 == 3 ? B : (i % 2 == 0 ? R : RL));
			b.box("h", x - 0.35f, -8.95f, z - 0.35f, 0.7f, 0.7f, 0.7f);
		}
		// Zwei Plaketten vorne: lachend und traurig
		b.color(W);
		b.box("h", -2.6f, -10.9f, -3.62f, 1.9f, 1.9f, 0.25f);
		b.box("h", 0.7f, -10.9f, -3.62f, 1.9f, 1.9f, 0.25f);
		b.color(ODD);
		b.box("h", -2.7f, -11.0f, -3.58f, 2.1f, 2.1f, 0.2f);
		b.box("h", 0.6f, -11.0f, -3.58f, 2.1f, 2.1f, 0.2f);
		b.color(K);
		// lachend (Spieler-rechts): Augen + Lächeln
		b.box("h", -2.25f, -10.55f, -3.7f, 0.3f, 0.35f, 0.1f).box("h", -1.4f, -10.55f, -3.7f, 0.3f, 0.35f, 0.1f);
		b.box("h", -2.3f, -9.75f, -3.7f, 0.25f, 0.2f, 0.1f).box("h", -1.1f, -9.75f, -3.7f, 0.25f, 0.2f, 0.1f);
		b.box("h", -2.05f, -9.55f, -3.7f, 0.95f, 0.2f, 0.1f);
		// traurig: Augen + umgedrehter Mund
		b.box("h", 1.05f, -10.55f, -3.7f, 0.3f, 0.35f, 0.1f).box("h", 1.9f, -10.55f, -3.7f, 0.3f, 0.35f, 0.1f);
		b.box("h", 1.25f, -9.8f, -3.7f, 0.95f, 0.2f, 0.1f);
		b.box("h", 1.0f, -9.6f, -3.7f, 0.25f, 0.2f, 0.1f).box("h", 2.2f, -9.6f, -3.7f, 0.25f, 0.2f, 0.1f);
		// Kinnschnur
		for (int s = 0; s < 2; s++) {
			float x = s == 0 ? -4.1f : 4.1f;
			b.color(ODD);
			b.boxRot("p" + s, x, -7.7f, 0.6f, 0, 0, s == 0 ? 0.08f : -0.08f, -0.1f, 0, -0.1f, 0.2f, 7.0f, 0.2f);
		}
	}

	// ================================================================== Blue Lock: Stürmer-Haare

	/** Dunkelblaue Haare mit Pony und den zwei typischen abstehenden Strähnen (wippen). */
	private static void strikerHair(PieceBuilder b) {
		int N = 0x1E2648, NL = 0x323E70, ND = 0x121830, HL = 0x4A5CA0;
		hairCap(b, N, ND);
		// Volumen oben, Glanzlicht
		b.color(N);
		b.box("h", -4.0f, -9.3f, -4.0f, 8.0f, 0.8f, 8.0f);
		b.box("h", -3.2f, -9.8f, -3.0f, 6.4f, 0.55f, 6.5f);
		b.color(HL);
		b.box("h", -2.6f, -9.85f, -2.4f, 2.4f, 0.1f, 1.0f);
		b.box("h", 0.6f, -9.85f, -1.4f, 1.6f, 0.1f, 0.8f);
		// Pony: gezackte Strähnen über der Stirn
		for (int i = 0; i < 6; i++) {
			float x = -4.0f + i * 1.4f;
			float len = 1.0f + ((i * 7) % 3) * 0.4f;
			b.color(i % 2 == 0 ? N : NL);
			b.boxRot("h", x + 0.6f, -7.0f, -4.4f, 0.15f, 0, (i - 2.5f) * 0.07f, -0.6f, 0, -0.25f, 1.2f, len, 0.5f);
		}
		// Seitliche Strähnen über den Ohren
		b.color(NL);
		b.box("h", -4.55f, -7.0f, -2.0f, 0.5f, 3.0f, 2.4f);
		b.box("h", 4.05f, -7.0f, -2.0f, 0.5f, 3.0f, 2.4f);
		b.color(N);
		b.box("h", -4.5f, -6.4f, 0.6f, 0.45f, 2.8f, 3.4f);
		b.box("h", 4.05f, -6.4f, 0.6f, 0.45f, 2.8f, 3.4f);
		// Nacken
		b.color(ND);
		b.box("h", -3.6f, -2.0f, 4.0f, 7.2f, 0.9f, 0.5f);
		// Zwei abstehende Strähnen (Antennen), gebogen
		for (int a = 0; a < 2; a++) {
			float x = a == 0 ? -0.4f : 0.5f;
			float rz = a == 0 ? -0.35f : 0.5f;
			b.color(N);
			b.boxRot("a" + a + "0", x, -9.9f, -0.6f, -0.2f, 0, rz, -0.3f, -2.0f, -0.3f, 0.6f, 2.0f, 0.6f);
			b.color(NL);
			b.boxRot("a" + a + "1", x, -9.9f, -0.6f, -0.2f, 0, rz, -0.22f, -1.4f, -0.22f, 0.44f, 1.4f, 0.44f);
		}
	}

	private static void strikerAnim(Cosmetic.Piece p, Motion m) {
		if (p.tag.charAt(0) == 'a') {
			int a = Rig.digit(p.tag, 1), seg = Rig.digit(p.tag, 2);
			float bob = (float) Math.sin(m.t * (3f + Rig.speed(m) * 3f) + a * 1.6f) * (0.08f + Rig.speed(m) * 0.05f);
			float back = Rig.wind(m) * 0.35f + m.swingX * 0.3f;
			if (seg == 0) {
				p.rx = p.baseRx - back + bob;
				p.rz = p.baseRz + m.swingZ * 0.3f;
			} else { // oberes Glied sitzt auf der Spitze des unteren und biegt weiter
				float rx0 = p.baseRx - back + bob, rz0 = p.baseRz + m.swingZ * 0.3f;
				float L = 2.0f;
				float[] tip = rot(0, rz0, 0, -L * (float) Math.cos(rx0), L * (float) Math.sin(rx0));
				p.px = p.baseX + tip[0];
				p.py = p.baseY + tip[1];
				p.pz = p.baseZ + tip[2];
				p.rx = rx0 - back * 0.8f + bob * 1.5f;
				p.rz = rz0 * 1.6f;
			}
		}
	}

	// ================================================================== Blue Lock: Monster-Dribbler-Haare

	/** Schwarzer Bob mit gelben Spitzen, frech abstehende Seiten. */
	private static void dribblerHair(PieceBuilder b) {
		int K = 0x16161A, KL = 0x2A2A33, Y = 0xF2C21E, YL = 0xFFE066, YD = 0xC0900A;
		hairCap(b, K, KL);
		b.color(K);
		b.box("h", -4.2f, -9.2f, -4.2f, 8.4f, 0.9f, 8.4f);
		b.box("h", -3.4f, -9.6f, -3.4f, 6.8f, 0.45f, 6.8f);
		b.color(KL);
		b.box("h", -2.0f, -9.65f, -2.6f, 2.6f, 0.08f, 1.0f);
		// Bob: lange Seiten und Hinterkopf, unten gelb
		for (int s = -1; s <= 1; s += 2) {
			float x = s < 0 ? -4.75f : 4.15f;
			b.color(K);
			b.box("h", x, -7.6f, -3.6f, 0.6f, 4.2f, 7.8f);
			b.color(Y);
			b.box("h", x - s * 0.02f, -3.6f, -3.6f, 0.62f, 1.3f, 7.8f);
			b.color(YL);
			b.box("h", x - s * 0.04f, -3.6f, -3.6f, 0.64f, 0.3f, 7.8f);
			// abstehende Spitzen
			for (int q = 0; q < 3; q++) {
				b.color(q % 2 == 0 ? Y : YD);
				b.boxRot("h", x + (s > 0 ? 0.6f : 0f), -2.6f, -2.8f + q * 2.6f, 0, 0, -s * 0.6f,
						s > 0 ? 0f : -1.4f, -0.35f, -0.6f, 1.4f, 0.7f, 1.2f);
			}
		}
		b.color(K);
		b.box("h", -4.6f, -7.6f, 3.95f, 9.2f, 4.4f, 0.65f);
		b.color(Y);
		b.box("h", -4.6f, -3.4f, 3.97f, 9.2f, 1.3f, 0.67f);
		// Pony: zwei Wellen, Mitte gescheitelt
		for (int i = 0; i < 6; i++) {
			float x = -4.1f + i * 1.4f;
			boolean mid = i == 2 || i == 3;
			b.color(i % 2 == 0 ? K : KL);
			b.box("h", x, -7.0f, -4.5f, 1.3f, mid ? 0.8f : 1.4f + (i % 2) * 0.4f, 0.55f);
		}
		b.color(Y);
		b.box("h", -4.1f, -5.6f, -4.52f, 1.3f, 0.45f, 0.55f).box("h", 2.9f, -5.2f, -4.52f, 1.3f, 0.45f, 0.55f);
	}

	static void register() {
		hat("hat_straw", "Strohhut", "One Piece", 600, Hats::strawHat, Hats::strawAnim);
		hat("hat_swordband", "Schwertkämpfer-Bandana", "One Piece", 550, Hats::swordBandana, Hats::swordAnim);
		hat("hat_cowboy", "Feuerfaust-Cowboyhut", "One Piece", 650, Hats::cowboyHat, Hats::strawAnim);
		hat("hat_striker", "Stürmer-Haare", "Blue Lock", 500, Hats::strikerHair, Hats::strikerAnim);
		hat("hat_dribbler", "Monster-Dribbler-Haare", "Blue Lock", 500, Hats::dribblerHair, null);
	}

	private Hats() {
	}
}
