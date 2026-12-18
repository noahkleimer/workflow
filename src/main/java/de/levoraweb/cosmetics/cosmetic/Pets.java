package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

/**
 * Begleiter als 3D-Voxel-Modelle mit Physik: Sie bleiben durch ihre Trägheit hinter dir zurück und
 * laufen hinterher ({@link Motion#lagX}), drehen sich in Laufrichtung ({@link Motion#petYaw}) und
 * schwingen in Kurven nach außen ({@link Motion#orbit}). Schwänze bestehen aus Gliedern, die im
 * Fahrtwind nach hinten wehen.
 * <p>
 * Gruppen (erster Buchstabe des Tags): b = Körper, h = Kopf, l0..l3 = Beine (VR, VL, HR, HL),
 * a0/a1 = Arme, t = Schwanzglieder (t + Schwanz + Glied), w/x = Flügel innen/außen, q = Quasten,
 * s = Drachensegmente, f = umkreisende Kugeln.
 */
final class Pets {
	private static final float PI = (float) Math.PI;

	/** Laufendes Pet: Boden bei y=24, links neben dem Spieler. */
	private static final float GX = 13f, GY = 24f, GZ = -1f;
	/** Schwebendes Pet: auf Schulterhöhe. */
	private static final float FY = 6f;

	/** Hilfs-Baukasten: Quader in Pet-Koordinaten (Ursprung = Boden unter der Pet-Mitte, -y = oben, -z = vorne). */
	static final class Kit {
		final PieceBuilder b;
		final float ax, ay, az;
		String tag = "b";
		float gx, gy, gz, rx, ry, rz;

		Kit(PieceBuilder b, float ax, float ay, float az) {
			this.b = b;
			this.ax = ax;
			this.ay = ay;
			this.az = az;
			b.attach(Attach.ROOT);
		}

		/** Neue Gruppe mit Pivot (Pet-Koordinaten). */
		Kit g(String tag, float x, float y, float z) {
			this.tag = tag;
			gx = x;
			gy = y;
			gz = z;
			rx = ry = rz = 0;
			return this;
		}

		Kit rot(float x, float y, float z) {
			rx = x;
			ry = y;
			rz = z;
			return this;
		}

		Kit c(int rgb) {
			b.color(rgb).glow(false);
			return this;
		}

		Kit glow(int rgb) {
			b.color(rgb).glow(true);
			return this;
		}

		/** Quader in absoluten Pet-Koordinaten (nur ohne Gruppen-Rotation sinnvoll). */
		Kit box(float x, float y, float z, float w, float h, float d) {
			b.boxRot(tag, ax + gx, ay + gy, az + gz, rx, ry, rz, x - gx, y - gy, z - gz, w, h, d);
			return this;
		}

		/** Quader relativ zum Gruppen-Pivot (für gedrehte Teile). */
		Kit rel(float x, float y, float z, float w, float h, float d) {
			b.boxRot(tag, ax + gx, ay + gy, az + gz, rx, ry, rz, x, y, z, w, h, d);
			return this;
		}

		Kit cube(float cx, float cy, float cz, float size) {
			float h = size / 2f;
			return box(cx - h, cy - h, cz - h, size, size, size);
		}

		/** Abgerundeter Körper (Ellipsoid) um (cx,cy,cz) aus n Schichten, achteckiger Querschnitt. */
		Kit blob(float cx, float cy, float cz, float rx, float ry, float rz, int n) {
			for (int i = 0; i < n; i++) {
				float yy = -ry + (i + 0.5f) * 2f * ry / n;
				float k = (float) Math.sqrt(Math.max(0.08f, 1f - (yy / ry) * (yy / ry)));
				float h = 2f * ry / n + 0.02f;
				float y = cy + yy - ry / n;
				box(cx - rx * k, y, cz - rz * k * 0.72f, 2f * rx * k, h, 2f * rz * k * 0.72f);
				box(cx - rx * k * 0.72f, y, cz - rz * k, 2f * rx * k * 0.72f, h, 2f * rz * k);
			}
			return this;
		}

		/** Gefüllte Scheibe (Streifen), oben bei y. */
		Kit disc(float cx, float y, float cz, float r, float h, float step) {
			for (float z = -r; z < r - 1e-3f; z += step) {
				float zm = z + step / 2f;
				float half = (float) Math.sqrt(Math.max(0f, r * r - zm * zm));
				if (half < 0.05f) continue;
				box(cx - half, y, cz + z, 2f * half, h, step);
			}
			return this;
		}

		/** Spiegelpaar (x und -x-w). */
		Kit pair(float x, float y, float z, float w, float h, float d) {
			box(x, y, z, w, h, d);
			return box(-x - w, y, z, w, h, d);
		}
	}

	private static void pet(String id, String name, String theme, int price, boolean fly,
							float ax, float ay, float az, Consumer<Kit> d, Local local) {
		Cosmetics.add(new Cosmetic(id, name, Slot.PET, Attach.ROOT, b -> d.accept(new Kit(b, ax, ay, az)),
				(p, m) -> {
					animate(p, m, fly, local);
					place(p, m, ax, ay, az);
				}), price, theme);
	}

	/** Zusätzliche, pet-spezifische Bewegung einzelner Teile. */
	interface Local {
		/** @return true, wenn das Teil behandelt wurde */
		boolean apply(Cosmetic.Piece p, Motion m, float walk, float bob);
	}

	private static final Local NONE = (p, m, w, b) -> false;

	static float walk(Motion m) {
		return Math.min(1f, Math.max(m.limb * 2f, Rig.speed(m) * 0.28f
				+ (float) Math.sqrt(m.lagX * m.lagX + m.lagZ * m.lagZ) * 0.05f));
	}

	/** Gemeinsame Bewegungen aller Pets (Hüpfen, Kopf, Beine, Arme). */
	private static void animate(Cosmetic.Piece p, Motion m, boolean fly, Local local) {
		float t = m.t, walk = walk(m);
		float bob = fly
				? -(float) Math.sin(t * 2.2f) * 1.0f - walk * 0.8f
				: -(float) Math.abs(Math.sin(t * 9f)) * 1.1f * walk - (float) Math.sin(t * 2.2f) * 0.15f * (1f - walk);
		if (m.sneak) bob += fly ? 0.6f : 1.0f;
		String tag = p.tag;
		char g = tag.charAt(0);
		if (g != 's') p.py += bob;
		if (local.apply(p, m, walk, bob)) return;
		int idx = Rig.digit(tag, 1);
		switch (g) {
			case 'h' -> {
				float look = (float) Math.sin(t * 0.7f);
				p.ry += (look > 0.6f ? (look - 0.6f) * 1.6f : look < -0.6f ? (look + 0.6f) * 1.6f : 0f) * (1f - walk);
				p.rx += (float) Math.sin(t * 9f) * 0.07f * walk + (float) Math.sin(t * 1.9f) * 0.04f;
				p.rz += (float) Math.sin(t * 1.1f) * 0.05f * (1f - walk);
			}
			case 'l' -> {
				float sign = (idx == 0 || idx == 3) ? 1f : -1f;
				p.rx += (float) Math.sin(t * 9f) * 0.85f * walk * sign;
			}
			case 'a' -> {
				float sign = idx == 0 ? -1f : 1f;
				p.rx += (float) Math.sin(t * 9f) * 0.7f * walk * sign;
				p.rz += (idx == 0 ? 1f : -1f) * (0.08f + (float) Math.sin(t * 2.1f) * 0.05f);
			}
			case 'f' -> {
				float a = t * 2.1f + idx * 2f * PI / 3f;
				p.px = p.baseX + (float) Math.cos(a) * 6.2f;
				p.pz = p.baseZ + (float) Math.sin(a) * 6.2f;
				p.py = p.baseY + (float) Math.sin(t * 3.1f + idx * 1.7f) * 1.4f + bob;
				p.rx = t * 2.3f;
				p.ry = t * 1.7f;
			}
			default -> {
			}
		}
	}

	/** Ganzes Pet: in Blickrichtung drehen, um den Spieler schwingen, durch Trägheit zurückbleiben. */
	private static void place(Cosmetic.Piece p, Motion m, float cx, float cy, float cz) {
		float yaw = m.petYaw, orb = m.orbit;
		float dx = p.px - cx, dz = p.pz - cz;
		float c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
		float qx = cx + dx * c + dz * s, qz = cz - dx * s + dz * c;
		float co = (float) Math.cos(orb), so = (float) Math.sin(orb);
		p.px = qx * co + qz * so + m.lagX;
		p.pz = -qx * so + qz * co + m.lagZ;
		p.py += m.lagY;
		p.preYaw = yaw + orb;
	}

	/**
	 * Schwanz aus Gliedern entlang lokal +z (nach hinten). Glied j beginnt am Ende von Glied j-1.
	 * a = Anhebung (+ = nach oben), b = seitlich.
	 */
	static void tailChain(Cosmetic.Piece p, Motion m, int seg, float len, float[] rest, float spread,
						  float phase, float wag, float windK) {
		float x = 0f, y = 0f, z = 0f;
		for (int j = 0; j <= seg; j++) {
			float a = tailA(m, j, rest, phase, windK);
			float b = tailB(m, j, spread, phase, wag);
			if (j == seg) {
				p.px = p.baseX + x;
				p.py += y;
				p.pz = p.baseZ + z;
				p.rx = a;
				p.ry = b;
				return;
			}
			float ca = (float) Math.cos(a);
			x += len * ca * (float) Math.sin(b);
			y += -len * (float) Math.sin(a);
			z += len * ca * (float) Math.cos(b);
		}
	}

	private static float tailA(Motion m, int j, float[] rest, float phase, float windK) {
		float r = rest[Math.min(j, rest.length - 1)];
		return r - Rig.wind(m) * windK * (0.6f + 0.3f * j) + (float) Math.sin(m.t * 3.0f - j * 0.8f + phase) * 0.1f
				- m.lagY * 0.03f;
	}

	private static float tailB(Motion m, int j, float spread, float phase, float wag) {
		float sp = 3.0f + walk(m) * 5f;
		return spread + (float) Math.sin(m.t * sp - j * 0.85f + phase) * wag * (0.5f + 0.5f * j)
				- m.lagX * 0.035f * (j + 1);
	}

	/** Große Kulleraugen mit Glanzpunkt (Blick nach vorne, -z). */
	private static void eyes(Kit k, float x, float y, float z, float w, float h, int iris) {
		k.c(0xFFFFFF).pair(x, y, z, w, h, 0.2f);
		k.c(iris).pair(x + w * 0.15f, y + h * 0.2f, z - 0.05f, w * 0.7f, h * 0.8f, 0.2f);
		k.c(0x111118).pair(x + w * 0.3f, y + h * 0.38f, z - 0.1f, w * 0.42f, h * 0.52f, 0.2f);
		k.c(0xFFFFFF).pair(x + w * 0.55f, y + h * 0.3f, z - 0.15f, w * 0.26f, h * 0.24f, 0.2f);
	}

	// ================================================================== KLM-Katze

	private static void klmCat(Kit k) {
		int K = 0x1C1C22, KL = 0x2E2E3A, KH = 0x3E3E4C, R = 0xD3162B, RD = 0x8E0E1C, PK = 0xF7A8C0, GD = 0xF2C14E;
		// Beine mit Pfoten
		float[][] legs = {{-1.1f, -2.6f}, {1.1f, -2.6f}, {-1.1f, 2.3f}, {1.1f, 2.3f}};
		for (int i = 0; i < 4; i++) {
			float x = legs[i][0], z = legs[i][1];
			k.g("l" + i, x, -3.2f, z).c(K).box(x - 0.6f, -3.2f, z - 0.6f, 1.2f, 3.2f, 1.2f);
			k.c(KL).box(x - 0.68f, -0.6f, z - 0.8f, 1.36f, 0.6f, 1.5f);
		}
		// Körper, Brust und Halsband
		k.g("b", 0, 0, 0).c(K).blob(0, -4.5f, 0.2f, 2.1f, 1.7f, 3.7f, 5);
		k.c(KL).blob(0, -4.0f, -0.4f, 1.5f, 1.1f, 2.6f, 3);
		k.c(R).box(-1.75f, -6.6f, -3.35f, 3.5f, 0.6f, 1.6f);
		k.c(GD).box(-0.4f, -6.1f, -3.55f, 0.8f, 0.8f, 0.3f);
		// Schwanz (4 Glieder, wedelt und weht)
		for (int j = 0; j < 4; j++) {
			float w = j == 3 ? 0.8f : 1.0f;
			k.g("t0" + j, 0, -5.4f, 3.6f).c(j == 3 ? R : K).rel(-w / 2f, -w / 2f, 0, w, w, 1.75f);
		}
		// Kopf
		k.g("h", 0, -5.8f, -3.2f).c(K).blob(0, -8.0f, -4.6f, 2.7f, 2.3f, 2.25f, 5);
		k.c(KL).blob(0, -6.9f, -6.2f, 1.4f, 0.8f, 0.9f, 3);
		// Ohren (gestuft) mit rosa Innenseite
		k.c(K).pair(0.8f, -11.2f, -5.2f, 1.8f, 1.1f, 1.1f).pair(1.1f, -12.0f, -5.2f, 1.2f, 0.9f, 1.0f)
				.pair(1.4f, -12.6f, -5.2f, 0.6f, 0.7f, 0.9f);
		k.c(PK).pair(1.1f, -11.6f, -5.28f, 0.9f, 0.9f, 0.1f);
		// Bandana mit Muster und Knoten
		k.c(R).box(-2.75f, -9.95f, -6.7f, 5.5f, 1.15f, 4.4f);
		k.c(RD).box(-2.78f, -8.9f, -6.73f, 5.56f, 0.2f, 4.46f);
		k.c(K).box(-1.9f, -9.6f, -6.76f, 0.45f, 0.45f, 0.1f).box(0.1f, -9.7f, -6.76f, 0.45f, 0.45f, 0.1f)
				.box(1.5f, -9.5f, -6.76f, 0.45f, 0.45f, 0.1f);
		k.c(0xF4F4F4).box(-0.9f, -9.4f, -6.77f, 0.25f, 0.25f, 0.1f).box(1.05f, -9.3f, -6.77f, 0.25f, 0.25f, 0.1f);
		k.c(RD).box(-0.55f, -9.9f, -2.5f, 1.1f, 1.1f, 0.7f);
		// Pixel-Brille
		k.c(0x0A0A0C).box(-2.75f, -8.35f, -6.85f, 5.5f, 0.5f, 0.25f)
				.box(-2.4f, -7.85f, -6.85f, 2.1f, 0.5f, 0.25f).box(0.3f, -7.85f, -6.85f, 2.1f, 0.5f, 0.25f)
				.box(-2.0f, -7.35f, -6.85f, 1.2f, 0.5f, 0.25f).box(0.8f, -7.35f, -6.85f, 1.2f, 0.5f, 0.25f);
		k.glow(0xFFFFFF).box(-2.15f, -7.8f, -6.92f, 0.3f, 0.3f, 0.1f).box(0.55f, -7.8f, -6.92f, 0.3f, 0.3f, 0.1f);
		k.glow(0xFF2A3A).box(-1.6f, -7.3f, -6.92f, 0.35f, 0.35f, 0.1f).box(1.1f, -7.3f, -6.92f, 0.35f, 0.35f, 0.1f);
		// Nase, Mund, Schnurrhaare
		k.c(PK).box(-0.35f, -6.95f, -7.05f, 0.7f, 0.45f, 0.25f);
		k.c(KH).box(-0.05f, -6.5f, -7.05f, 0.1f, 0.4f, 0.2f).box(-0.6f, -6.15f, -7.05f, 0.55f, 0.12f, 0.2f)
				.box(0.05f, -6.15f, -7.05f, 0.55f, 0.12f, 0.2f);
		k.c(0xC8C8D0).pair(1.2f, -6.9f, -6.85f, 2.4f, 0.12f, 0.12f).pair(1.2f, -6.4f, -6.85f, 2.2f, 0.12f, 0.12f);
		// Knotenenden des Bandanas (pendeln)
		k.g("q0", -0.3f, -9.3f, -2.1f).c(R).rel(-0.35f, 0, 0, 0.7f, 1.6f, 0.2f);
		k.g("q1", 0.3f, -9.3f, -2.1f).c(R).rel(-0.35f, 0, 0, 0.7f, 1.3f, 0.2f);
	}

	private static final float[] CAT_TAIL = {0.45f, 0.95f, 1.45f, 1.95f};

	private static boolean klmLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 't') {
			tailChain(p, m, Rig.digit(p.tag, 2), 1.65f, CAT_TAIL, 0f, 0f, 0.32f, 0.9f);
			return true;
		}
		if (g == 'q') {
			p.rx = p.baseRx + 0.35f + Rig.wind(m) * 0.8f + (float) Math.sin(m.t * 3f + Rig.digit(p.tag, 1)) * 0.08f;
			p.rz = (Rig.digit(p.tag, 1) == 0 ? -0.2f : 0.2f) + m.swingZ * 0.4f;
			return true;
		}
		return false;
	}

	// ================================================================== Rentier-Doktor

	private static void reindeer(Kit k) {
		int BR = 0xA8703C, BRL = 0xC08850, LT = 0xEBC892, DK = 0x4A2E14, PK = 0xF06BA0, PKD = 0xC4467E,
				PKL = 0xFF9CC4, BL = 0x3E7BE8, SH = 0xB23A4A, AN = 0x6E4826, ANL = 0x8E6236, BP = 0x3B7FC4;
		// Beine mit Hufen
		for (int i = 0; i < 2; i++) {
			float x = i == 0 ? -1.05f : 1.05f;
			k.g("l" + i, x, -2.6f, 0).c(BR).box(x - 0.75f, -2.6f, -0.75f, 1.5f, 2.0f, 1.5f);
			k.c(DK).box(x - 0.85f, -0.65f, -0.95f, 1.7f, 0.65f, 1.8f);
		}
		// Körper: Shorts, Fell, heller Bauch, Rucksack mit Kreuz
		k.g("b", 0, 0, 0).c(SH).box(-2.25f, -3.9f, -1.55f, 4.5f, 1.5f, 3.1f);
		k.c(0x8A2A38).box(-2.28f, -3.95f, -1.58f, 4.56f, 0.3f, 3.16f);
		k.c(BR).blob(0, -5.3f, 0, 2.15f, 1.5f, 1.7f, 4);
		k.c(LT).box(-1.2f, -6.0f, -1.75f, 2.4f, 1.8f, 0.3f);
		k.c(BP).box(-1.7f, -6.8f, 1.2f, 3.4f, 3.0f, 1.6f);
		k.c(0x2C5E94).box(-1.75f, -6.9f, 1.15f, 3.5f, 0.6f, 1.7f);
		k.c(0xFFFFFF).box(-0.3f, -5.9f, 2.82f, 0.6f, 1.6f, 0.12f).box(-0.8f, -5.4f, 2.82f, 1.6f, 0.6f, 0.12f);
		// Arme mit Hufen
		for (int i = 0; i < 2; i++) {
			float s = i == 0 ? -1f : 1f;
			k.g("a" + i, s * 2.0f, -6.0f, 0).c(BR).rel(s < 0 ? -1.2f : 0f, -0.3f, -0.6f, 1.2f, 2.2f, 1.2f);
			k.c(DK).rel(s < 0 ? -1.3f : -0.1f, 1.7f, -0.7f, 1.4f, 0.7f, 1.4f);
		}
		// Kopf: rund, heller Maulbereich, blaue Nase mit Glanz, große Augen, Bäckchen
		k.g("h", 0, -6.4f, 0).c(BR).blob(0, -9.4f, -0.2f, 3.3f, 2.8f, 2.9f, 6);
		k.c(BRL).blob(0, -10.2f, -0.6f, 2.8f, 1.8f, 2.6f, 4);
		k.c(LT).blob(0, -8.1f, -2.4f, 1.9f, 1.0f, 0.9f, 3);
		k.c(BL).box(-0.75f, -8.85f, -3.45f, 1.5f, 1.05f, 0.7f);
		k.glow(0xBFE3FF).box(-0.45f, -8.75f, -3.55f, 0.45f, 0.35f, 0.12f);
		eyes(k, 0.5f, -10.9f, -2.75f, 1.6f, 1.75f, 0x3A2412);
		k.c(DK).pair(0.6f, -11.25f, -2.72f, 1.4f, 0.25f, 0.2f);
		k.c(0xF7A8C0).pair(2.15f, -8.9f, -2.5f, 0.9f, 0.5f, 0.15f);
		k.c(DK).box(-0.6f, -7.75f, -3.12f, 1.2f, 0.18f, 0.15f);
		// Ohren seitlich
		k.c(BR).pair(3.0f, -10.6f, -0.6f, 1.6f, 0.8f, 0.9f);
		k.c(PK).pair(3.3f, -10.45f, -0.7f, 1.0f, 0.4f, 0.1f);
		// Zylinder: Krempe, Krone, Band, weißes X
		k.c(PKD).disc(0, -12.3f, -0.2f, 3.9f, 0.55f, 0.55f);
		k.c(PK).disc(0, -12.55f, -0.2f, 3.6f, 0.3f, 0.55f);
		k.c(PK).disc(0, -16.4f, -0.2f, 2.55f, 3.9f, 0.55f);
		k.c(PKL).disc(0, -16.6f, -0.2f, 2.2f, 0.25f, 0.55f);
		k.c(PKD).disc(0, -13.7f, -0.2f, 2.62f, 0.9f, 0.55f);
		k.c(0xFFFFFF);
		for (int q = -2; q <= 2; q++) {
			k.box(q * 0.5f - 0.27f, -15.2f + q * 0.5f, -2.95f, 0.55f, 0.55f, 0.2f);
			k.box(q * 0.5f - 0.27f, -15.2f - q * 0.5f, -2.96f, 0.55f, 0.55f, 0.2f);
		}
		// Geweih mit Verzweigungen
		for (int s = -1; s <= 1; s += 2) {
			float bx = s * 2.9f;
			k.c(AN).box(bx - 0.4f + s * 0.6f, -13.6f, -0.6f, 0.8f, 1.8f, 0.8f);
			k.box(s > 0 ? bx + 0.2f : bx - 2.6f, -14.2f, -0.6f, 2.4f, 0.8f, 0.8f);
			k.c(ANL).box(s > 0 ? bx + 2.0f : bx - 2.6f, -16.4f, -0.6f, 0.75f, 2.4f, 0.75f);
			k.c(AN).box(s > 0 ? bx + 0.9f : bx - 1.65f, -15.6f, -0.6f, 0.75f, 1.5f, 0.75f);
			k.c(ANL).box(s > 0 ? bx + 2.6f : bx - 3.2f, -15.4f, -0.6f, 0.6f, 0.6f, 0.6f);
		}
		// Stummelschwanz
		k.g("t", 0, -4.8f, 1.5f).c(BR).rel(-0.6f, -0.6f, 0, 1.2f, 1.2f, 0.9f);
		k.c(LT).rel(-0.4f, -0.4f, 0.6f, 0.8f, 0.8f, 0.5f);
	}

	private static boolean reindeerLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		if (p.tag.equals("t")) {
			p.ry = (float) Math.sin(m.t * (6f + walk * 6f)) * 0.4f;
			return true;
		}
		return false;
	}

	// ================================================================== Neunschwänziger Fuchs

	private static void fox(Kit k) {
		int O = 0xFF7A1A, OD = 0xD9530C, OL = 0xFFB066, CR = 0xFFE6C2, K = 0x2A1208, R = 0xFF2A2A;
		float[][] legs = {{-1.4f, -2.6f}, {1.4f, -2.6f}, {-1.4f, 2.2f}, {1.4f, 2.2f}};
		for (int i = 0; i < 4; i++) {
			float x = legs[i][0], z = legs[i][1];
			k.g("l" + i, x, -3.4f, z).c(O).box(x - 0.7f, -3.4f, z - 0.7f, 1.4f, 3.4f, 1.4f);
			k.c(K).box(x - 0.78f, -1.0f, z - 0.85f, 1.56f, 1.0f, 1.6f);
		}
		k.g("b", 0, 0, 0).c(O).blob(0, -5.0f, 0, 2.4f, 1.9f, 3.9f, 5);
		k.c(CR).blob(0, -4.2f, -0.6f, 1.7f, 1.1f, 2.8f, 3);
		k.c(OL).blob(0, -5.6f, -3.2f, 1.9f, 1.6f, 1.2f, 3); // Brustfell
		k.c(OD).box(-1.2f, -7.0f, -1.5f, 2.4f, 0.3f, 4.0f);
		// Neun Schwänze aus je drei Gliedern
		for (int i = 0; i < 9; i++) {
			for (int j = 0; j < 3; j++) {
				float w = j == 0 ? 1.5f : j == 1 ? 2.0f : 1.6f;
				k.g("t" + i + j, 0, -5.6f, 3.4f).c(j == 1 ? OD : O).rel(-w / 2f, -w / 2f, 0, w, w, 2.5f);
				if (j == 2) {
					k.c(OL).rel(-0.6f, -0.6f, 2.3f, 1.2f, 1.2f, 0.9f);
					k.c(CR).rel(-0.35f, -0.35f, 3.0f, 0.7f, 0.7f, 0.5f);
				}
			}
		}
		// Kopf
		k.g("h", 0, -6.2f, -3.6f).c(O).blob(0, -8.7f, -5.4f, 2.9f, 2.3f, 2.4f, 5);
		k.c(CR).box(-1.4f, -7.6f, -8.6f, 2.8f, 1.8f, 1.9f);
		k.c(O).box(-1.3f, -8.6f, -8.4f, 2.6f, 1.0f, 1.7f);
		k.c(K).box(-0.5f, -8.75f, -8.7f, 1.0f, 0.75f, 0.35f);
		k.c(CR).pair(2.2f, -8.0f, -6.9f, 1.4f, 1.6f, 1.6f); // Wangenfell
		k.c(OL).pair(2.9f, -7.6f, -6.6f, 0.8f, 1.0f, 1.0f);
		// Ohren: hoch, schwarze Spitzen
		k.c(O).pair(1.1f, -12.2f, -5.6f, 1.9f, 1.6f, 1.2f).pair(1.4f, -13.4f, -5.6f, 1.3f, 1.3f, 1.1f);
		k.c(K).pair(1.6f, -14.2f, -5.6f, 0.8f, 0.9f, 1.0f);
		k.c(OD).pair(1.4f, -12.6f, -5.7f, 1.0f, 1.2f, 0.1f);
		// Rote Schlitzaugen mit dunkler Zeichnung
		k.c(K).pair(0.55f, -10.05f, -7.62f, 1.9f, 0.35f, 0.2f);
		k.glow(R).pair(0.7f, -9.75f, -7.65f, 1.6f, 0.85f, 0.2f);
		k.c(0x1A0505).pair(1.25f, -9.75f, -7.7f, 0.4f, 0.85f, 0.2f);
		k.c(K).pair(2.2f, -9.0f, -7.55f, 1.0f, 0.28f, 0.2f).pair(2.2f, -8.5f, -7.55f, 1.0f, 0.28f, 0.2f);
		k.c(K).box(-0.9f, -7.65f, -8.65f, 1.8f, 0.15f, 0.1f);
		// Chakra-Funken
		for (int i = 0; i < 3; i++) {
			k.g("f" + i, 0, -6f, 0).glow(i % 2 == 0 ? 0xFF8A2A : 0xFFE0A0).rel(-0.4f, -0.4f, -0.4f, 0.8f, 0.8f, 0.8f);
		}
	}

	private static final float[] FOX_TAIL = {0.3f, 0.55f, 0.8f};

	private static boolean foxLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		if (p.tag.charAt(0) == 't') {
			int i = Rig.digit(p.tag, 1), j = Rig.digit(p.tag, 2);
			float off = i - 4f;
			float lift = (4f - Math.abs(off)) * 0.09f;
			float[] rest = {FOX_TAIL[0] + lift, FOX_TAIL[1] + lift, FOX_TAIL[2] + lift};
			tailChain(p, m, j, 2.35f, rest, off * 0.17f, i * 0.7f, 0.16f, 0.55f);
			p.rz = off * 0.08f;
			return true;
		}
		return false;
	}

	// ================================================================== Shenlong

	private static final int DRAGON_SEGS = 12;

	private static void shenlong(Kit k) {
		int G = 0x2E9E4F, GL = 0x46BE66, GD = 0x1D6B33, Y = 0xF5D04A, YD = 0xD8A82A, R = 0xE04A3A, H = 0xF2E6D0;
		// Körpersegmente (je eigener Pivot, Position und Richtung aus der Bahn)
		for (int i = 1; i < DRAGON_SEGS; i++) {
			float w = 2.6f - i * 0.12f;
			if (i == DRAGON_SEGS - 1) w = 1.2f;
			String t = "s" + (char) ('a' + i);
			k.g(t, 0, 0, 0).c(i % 2 == 0 ? G : GD).rel(-w / 2f, -w / 2f, -1.3f, w, w, 2.7f);
			k.c(GL).rel(-w * 0.32f, -w / 2f - 0.05f, -1.2f, w * 0.64f, 0.3f, 2.4f);
			k.c(Y).rel(-w * 0.36f, w / 2f - 0.1f, -1.25f, w * 0.72f, 0.35f, 2.5f);
			k.c(YD).rel(-w * 0.36f, w / 2f, -0.1f, w * 0.72f, 0.3f, 0.2f);
			if (i % 2 == 1 && i < DRAGON_SEGS - 1) k.c(R).rel(-0.22f, -w / 2f - 0.75f, -0.5f, 0.44f, 0.8f, 1.0f);
			if (i == 2 || i == 7) { // Beine mit goldenen Krallen
				k.c(GD).rel(-w / 2f - 0.6f, 0, -0.4f, 0.6f, 1.4f, 0.8f).rel(w / 2f, 0, -0.4f, 0.6f, 1.4f, 0.8f);
				k.c(Y).rel(-w / 2f - 0.7f, 1.3f, -0.6f, 0.8f, 0.35f, 1.0f).rel(w / 2f - 0.1f, 1.3f, -0.6f, 0.8f, 0.35f, 1.0f);
			}
			if (i == DRAGON_SEGS - 1) { // Schwanzquaste
				k.c(GL).rel(-0.9f, -0.9f, 1.2f, 1.8f, 1.8f, 1.0f);
				k.c(R).rel(-0.25f, -1.5f, 0.6f, 0.5f, 0.8f, 1.6f);
			}
		}
		// Kopf
		String hd = "sa";
		k.g(hd, 0, 0, 0).c(G).rel(-1.8f, -1.8f, -2.6f, 3.6f, 3.2f, 3.6f);
		k.c(GL).rel(-1.5f, -1.95f, -2.4f, 3.0f, 0.4f, 3.0f);
		k.c(G).rel(-1.3f, -1.0f, -4.8f, 2.6f, 1.6f, 2.4f);
		k.c(GD).rel(-1.25f, 0.6f, -4.6f, 2.5f, 0.8f, 2.2f);
		k.c(Y).rel(-1.1f, 1.3f, -4.3f, 2.2f, 0.35f, 2.8f);
		k.c(0x111118).rel(-0.8f, -0.9f, -4.9f, 0.4f, 0.3f, 0.2f).rel(0.4f, -0.9f, -4.9f, 0.4f, 0.3f, 0.2f);
		k.c(0xFFFFFF).rel(-1.1f, 0.4f, -4.75f, 0.35f, 0.6f, 0.3f).rel(0.75f, 0.4f, -4.75f, 0.35f, 0.6f, 0.3f);
		k.glow(0xFF2A2A).rel(-1.85f, -1.1f, -2.3f, 0.3f, 0.7f, 1.0f).rel(1.55f, -1.1f, -2.3f, 0.3f, 0.7f, 1.0f);
		k.c(R).rel(-1.85f, -1.55f, -2.4f, 0.3f, 0.3f, 1.2f).rel(1.55f, -1.55f, -2.4f, 0.3f, 0.3f, 1.2f);
		// Hörner nach hinten oben
		k.c(H).rel(-1.4f, -3.4f, -0.4f, 0.5f, 1.8f, 0.5f).rel(0.9f, -3.4f, -0.4f, 0.5f, 1.8f, 0.5f);
		k.c(H).rel(-1.4f, -4.0f, 0.1f, 0.5f, 0.6f, 1.2f).rel(0.9f, -4.0f, 0.1f, 0.5f, 0.6f, 1.2f);
		// Lange Barthaare
		k.c(Y).rel(-3.6f, 0.0f, -4.2f, 2.3f, 0.22f, 0.22f).rel(1.3f, 0.0f, -4.2f, 2.3f, 0.22f, 0.22f);
		k.c(Y).rel(-4.4f, 0.2f, -4.2f, 0.9f, 0.22f, 0.22f).rel(3.5f, 0.2f, -4.2f, 0.9f, 0.22f, 0.22f);
		// Mähne
		k.c(GD).rel(-0.4f, -2.5f, -1.8f, 0.8f, 0.8f, 3.6f).rel(-1.9f, -1.6f, 0.4f, 0.6f, 1.6f, 1.2f)
				.rel(1.3f, -1.6f, 0.4f, 0.6f, 1.6f, 1.2f);
		// Dragonballs
		for (int i = 0; i < 3; i++) {
			k.g("f" + i, 0, -2f, 0).glow(0xFFA21A).rel(-0.65f, -0.65f, -0.65f, 1.3f, 1.3f, 1.3f);
			k.glow(0xFFE07A).rel(-0.45f, -0.75f, -0.45f, 0.5f, 0.2f, 0.5f);
			k.glow(0xE53935).rel(-0.2f, -0.2f, -0.75f, 0.4f, 0.4f, 0.2f);
		}
	}

	/** Bahn des Drachen: Spirale, die sich nach oben windet (Kopf oben), s = Segment (kontinuierlich). */
	private static float[] dragonPath(float t, float s, float wind) {
		float a = t * 1.0f - s * 0.62f;
		float r = 3.0f + s * 0.12f;
		float x = (float) Math.cos(a) * r;
		float z = (float) Math.sin(a) * r * 0.85f + s * wind * 0.9f;
		float y = -3.2f + s * 0.8f + (float) Math.sin(t * 1.7f - s * 0.5f) * 0.35f;
		return new float[]{x, y, z};
	}

	private static boolean shenlongLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		if (p.tag.charAt(0) != 's') return false;
		int i = p.tag.charAt(1) - 'a';
		float wind = Rig.wind(m);
		float[] a = dragonPath(m.t, i, wind), b = dragonPath(m.t, i - 0.2f, wind);
		float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
		p.px = p.baseX + a[0];
		p.py = p.baseY + a[1] + bob * 0.3f;
		p.pz = p.baseZ + a[2];
		float hl = (float) Math.sqrt(dx * dx + dz * dz);
		p.ry = (float) Math.atan2(-dx, -dz);
		p.rx = (float) Math.atan2(dy, hl);
		if (i == 0) { // Kopf schaut eher nach vorne als die Spirale entlang
			p.rx *= 0.4f;
		}
		return true;
	}

	// ================================================================== Kasugai-Krähe

	private static void crow(Kit k) {
		int K = 0x1A1A22, KL = 0x2E2E3E, KS = 0x3A3F5C, Y = 0xF2B705, YD = 0xC98A00;
		k.g("b", 0, 0, 0).c(K).blob(0, -0.3f, 0.2f, 1.8f, 1.7f, 2.6f, 5);
		k.c(KS).blob(0, -1.2f, 0.4f, 1.3f, 0.7f, 2.0f, 2);
		k.c(KL).box(-1.1f, -0.2f, -2.4f, 2.2f, 1.6f, 0.4f);
		// Schwanzfedern (Fächer)
		k.g("tt", 0, -0.5f, 2.4f).c(K).rel(-0.7f, -0.2f, 0, 1.4f, 0.4f, 3.2f);
		k.c(KL).rel(-1.5f, -0.1f, 0.2f, 0.9f, 0.35f, 2.6f).rel(0.6f, -0.1f, 0.2f, 0.9f, 0.35f, 2.6f);
		// Kopf
		k.g("h", 0, -1.8f, -2.4f).c(K).blob(0, -3.3f, -3.3f, 1.75f, 1.6f, 1.75f, 4);
		k.c(KS).box(-1.2f, -4.9f, -4.2f, 2.4f, 0.35f, 2.0f);
		k.c(Y).box(-0.6f, -3.6f, -6.2f, 1.2f, 0.75f, 1.9f);
		k.c(Y).box(-0.4f, -3.55f, -6.9f, 0.8f, 0.55f, 0.8f);
		k.c(YD).box(-0.5f, -2.9f, -5.8f, 1.0f, 0.4f, 1.3f);
		k.c(0xFFFFFF).pair(1.25f, -4.2f, -3.9f, 0.55f, 0.75f, 0.8f);
		k.c(0x0A0A0A).pair(1.32f, -4.0f, -3.8f, 0.55f, 0.45f, 0.5f);
		k.c(0xFFFFFF).pair(1.4f, -4.1f, -3.82f, 0.5f, 0.15f, 0.15f);
		// Flügel: innen + außen mit Schwungfedern
		for (int s = 0; s < 2; s++) {
			float sg = s == 0 ? -1f : 1f;
			k.g("w" + s, sg * 1.7f, -1.0f, 0.2f).c(K).rel(sg < 0 ? -3.0f : 0f, -0.3f, -1.8f, 3.0f, 0.55f, 3.4f);
			k.c(KL).rel(sg < 0 ? -2.8f : 0.2f, -0.35f, -1.9f, 2.6f, 0.2f, 1.0f);
			float jx = sg * (1.7f + 2.9f);
			k.g("x" + s, jx, -1.0f, 0.2f).c(K).rel(sg < 0 ? -2.8f : 0f, -0.25f, -1.6f, 2.8f, 0.45f, 3.0f);
			for (int f = 0; f < 4; f++) {
				float fx = sg < 0 ? -2.8f - 0.9f - f * 0.15f : 2.8f + f * 0.15f;
				k.c(f % 2 == 0 ? KL : K).rel(fx, -0.2f, -1.4f + f * 0.75f, 0.9f, 0.35f, 0.6f);
			}
		}
		// Füße
		k.g("b", 0, 0, 0).c(YD).box(-1.0f, 1.3f, -0.4f, 0.55f, 1.0f, 0.55f).box(0.45f, 1.3f, -0.4f, 0.55f, 1.0f, 0.55f);
		k.c(Y).box(-1.1f, 2.2f, -0.8f, 0.75f, 0.25f, 1.0f).box(0.35f, 2.2f, -0.8f, 0.75f, 0.25f, 1.0f);
	}

	private static boolean crowLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 'w' || g == 'x') {
			int s = Rig.digit(p.tag, 1);
			float sg = s == 0 ? -1f : 1f;
			float sp = 9f + walk * 6f;
			float amp = 0.55f + walk * 0.2f;
			float ph = m.t * sp;
			float rzI = -sg * ((float) Math.sin(ph) * amp + 0.1f);
			if (g == 'w') {
				p.rz = rzI;
			} else {
				float L = 2.9f;
				p.px = p.baseX - sg * L + sg * L * (float) Math.cos(rzI);
				p.py += sg * L * (float) Math.sin(rzI);
				p.rz = rzI - sg * (float) Math.sin(ph - 0.8f) * amp * 0.7f;
			}
			return true;
		}
		if (p.tag.equals("tt")) {
			p.rx = -0.15f + (float) Math.sin(m.t * 2.3f) * 0.06f + Rig.wind(m) * 0.2f;
			p.ry = (float) Math.sin(m.t * 1.7f) * 0.1f - m.lagX * 0.03f;
			return true;
		}
		return false;
	}

	static void register() {
		pet("pet_klm", "KLM-Katze", "KLM", 0, false, GX, GY, GZ, Pets::klmCat, Pets::klmLocal);
		pet("pet_reindeer", "Rentier-Doktor", "One Piece", 1000, false, GX, GY, GZ, Pets::reindeer, Pets::reindeerLocal);
		pet("pet_fox", "Neunschwänziger Fuchs", "Naruto", 1500, false, GX, GY, GZ + 1f, Pets::fox, Pets::foxLocal);
		pet("pet_shenlong", "Mini-Shenlong", "Dragon Ball", 1600, true, GX, FY - 3f, GZ + 2f, Pets::shenlong, Pets::shenlongLocal);
		pet("pet_crow", "Kasugai-Krähe", "Demon Slayer", 900, true, GX - 2f, FY - 4f, GZ, Pets::crow, Pets::crowLocal);
	}

	private Pets() {
	}
}
