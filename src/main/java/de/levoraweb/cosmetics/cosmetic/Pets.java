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

	// ================================================================== One Piece: Rentier-Doktor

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

	// ================================================================== One Piece: Teleschnecke

	private static void snail(Kit k) {
		int SK = 0x8FD06A, SKL = 0xB5E890, SKD = 0x5E9A40, SH = 0xF2E4C8, SHD = 0xC9B48E, K = 0x1A1A1A, W = 0xF4F4F4,
				GR = 0x3A3A44, GRL = 0x5A5A66, Y = 0xF2C14E;
		// Fuß / Körper (lang, flach) und Hals
		k.g("b", 0, 0, 0).c(SKD).box(-1.6f, -0.7f, -3.6f, 3.2f, 0.7f, 7.4f);
		k.c(SK).box(-1.5f, -1.6f, -3.4f, 3.0f, 1.0f, 7.0f);
		k.c(SKL).box(-1.2f, -1.65f, -3.2f, 2.4f, 0.1f, 2.0f);
		// Hals + Kopf (wackelt): Tag h
		k.g("h", 0, -1.6f, -3.0f).c(SK).box(-1.2f, -4.6f, -4.2f, 2.4f, 3.2f, 2.2f);
		k.c(SK).box(-1.4f, -6.4f, -4.6f, 2.8f, 2.2f, 2.6f);
		// Augenstiele mit Brille wie ein Profi
		k.c(SKD).box(-1.1f, -8.0f, -4.0f, 0.5f, 1.8f, 0.5f).box(0.6f, -8.0f, -4.0f, 0.5f, 1.8f, 0.5f);
		k.c(W).box(-1.35f, -8.9f, -4.3f, 1.0f, 1.0f, 1.0f).box(0.35f, -8.9f, -4.3f, 1.0f, 1.0f, 1.0f);
		k.c(K).box(-1.05f, -8.6f, -4.38f, 0.5f, 0.55f, 0.1f).box(0.65f, -8.6f, -4.38f, 0.5f, 0.55f, 0.1f);
		// Mund mit Hörer (grinst)
		k.c(K).box(-0.8f, -5.0f, -4.68f, 1.6f, 0.2f, 0.1f);
		k.c(0xE05A6A).box(-0.5f, -4.85f, -4.68f, 1.0f, 0.3f, 0.1f);
		// Gehäuse: Spirale + Telefon-Wählscheibe obendrauf
		k.g("b", 0, 0, 0).c(SH).blob(0, -4.2f, 1.4f, 2.6f, 2.6f, 2.6f, 5);
		k.c(SHD).box(-2.65f, -4.5f, 1.0f, 0.1f, 0.4f, 1.2f).box(2.55f, -4.5f, 1.0f, 0.1f, 0.4f, 1.2f);
		k.c(SHD);
		for (int q = 0; q < 10; q++) {
			float a = q * 0.62f, r = 0.4f + q * 0.2f;
			k.box(2.62f, -4.2f + (float) Math.sin(a) * r - 0.15f, 1.4f + (float) Math.cos(a) * r - 0.15f, 0.12f, 0.3f, 0.3f);
			k.box(-2.74f, -4.2f + (float) Math.sin(a) * r - 0.15f, 1.4f - (float) Math.cos(a) * r - 0.15f, 0.12f, 0.3f, 0.3f);
		}
		k.c(GR).disc(0, -7.1f, 1.4f, 1.8f, 0.4f, 0.4f);
		k.c(W).disc(0, -7.25f, 1.4f, 1.3f, 0.15f, 0.4f);
		k.c(GRL);
		for (int q = 0; q < 8; q++) {
			float a = q * 0.68f;
			k.box((float) Math.sin(a) * 0.95f - 0.15f, -7.35f, 1.4f - (float) Math.cos(a) * 0.95f - 0.15f, 0.3f, 0.12f, 0.3f);
		}
		k.c(Y).box(-0.2f, -7.4f, 1.2f, 0.4f, 0.15f, 0.4f);
		// Hörer auf Gabel (Tag r: hüpft beim Klingeln)
		k.g("r", 0, -7.6f, 1.4f).c(GR).rel(-2.3f, -0.6f, -0.4f, 4.6f, 0.5f, 0.8f);
		k.c(GR).rel(-2.4f, -0.4f, -0.5f, 0.8f, 0.9f, 1.0f).rel(1.6f, -0.4f, -0.5f, 0.8f, 0.9f, 1.0f);
		// Kabel zum Mund
		k.g("b", 0, 0, 0).c(K).box(-2.0f, -6.8f, -0.4f, 0.2f, 2.0f, 0.2f).box(-2.0f, -4.9f, -3.0f, 0.2f, 0.2f, 2.8f);
	}

	private static boolean snailLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 'r') { // klingelt alle paar Sekunden: Hörer hüpft
			float ph = m.t % 5f;
			float ring = ph < 0.8f ? (float) Math.abs(Math.sin(ph * 30f)) * 0.5f : 0f;
			p.py -= ring;
			p.rz = ring * 0.3f * (float) Math.sin(ph * 40f);
			return true;
		}
		if (g == 'b') { // Schnecken-Wellen statt Hüpfen
			p.py -= bob;
			p.py += (float) Math.sin(m.t * 6f) * 0.08f * walk;
			return true;
		}
		return false;
	}

	// ================================================================== One Piece: Teufelsfrucht

	private static void devilFruit(Kit k) {
		int P = 0x8A3FC8, PL = 0xB070E8, PD = 0x5A1F90, ST = 0x6A4A22, L = 0x4CAF50, LL = 0x7CD67E, K = 0x1A0A22;
		// Frucht aus Kugel mit Spiral-Rillen
		k.g("b", 0, 0, 0).c(P).blob(0, 0, 0, 2.7f, 2.6f, 2.7f, 6);
		k.c(PL);
		for (int q = 0; q < 26; q++) {
			float a = q * 0.75f, r = 0.5f + q * 0.075f;
			float y = -2.2f + q * 0.17f;
			float rr = (float) Math.sqrt(Math.max(0.05f, 2.7f * 2.7f - y * y)) * 0.98f;
			for (int sgn = -1; sgn <= 1; sgn += 2) {
				float ang = a + (sgn < 0 ? PI : 0);
				k.box((float) Math.sin(ang) * rr - 0.3f, y - 0.15f, -(float) Math.cos(ang) * rr * 0.75f - 0.3f, 0.6f, 0.3f, 0.6f);
			}
			if (r > 99) break;
		}
		k.c(PL).box(-1.6f, -1.9f, -2.1f, 0.8f, 0.6f, 0.2f).box(-1.9f, -1.3f, -2.1f, 0.3f, 0.6f, 0.2f);
		// Gesicht (frech)
		k.c(K).box(-1.2f, -0.4f, -2.05f, 0.55f, 0.75f, 0.1f).box(0.65f, -0.4f, -2.05f, 0.55f, 0.75f, 0.1f);
		k.c(0xFFFFFF).box(-1.05f, -0.35f, -2.1f, 0.22f, 0.22f, 0.05f).box(0.8f, -0.35f, -2.1f, 0.22f, 0.22f, 0.05f);
		k.c(K).box(-0.7f, 0.75f, -2.05f, 1.4f, 0.22f, 0.1f);
		k.c(0xFF6A8A).box(-0.4f, 0.95f, -2.05f, 0.8f, 0.3f, 0.1f);
		// Stiel (Ranke) und zwei Blätter (wippen)
		k.g("b", 0, 0, 0).c(ST).box(-0.3f, -3.6f, -0.3f, 0.6f, 1.4f, 0.6f);
		k.box(-0.2f, -4.1f, -0.9f, 0.4f, 0.6f, 0.9f);
		k.g("w0", 0.3f, -3.2f, 0).c(L).rel(0, -0.15f, -0.7f, 2.2f, 0.3f, 1.4f);
		k.c(LL).rel(0.4f, -0.2f, -0.2f, 1.4f, 0.1f, 0.3f);
		k.g("w1", -0.3f, -3.2f, 0.2f).c(L).rel(-1.9f, -0.15f, -0.6f, 1.9f, 0.3f, 1.2f);
		// Funken, die um die Frucht kreisen (Tag f)
		for (int i = 0; i < 3; i++) k.g("f" + i, 0, 0, 0).glow(0xE6B8FF).rel(-0.25f, -0.25f, -0.25f, 0.5f, 0.5f, 0.5f);
	}

	private static boolean fruitLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 'w') {
			int s = Rig.digit(p.tag, 1);
			p.rz = (s == 0 ? -0.35f : 0.35f) + (float) Math.sin(m.t * 3f + s) * 0.15f + Rig.wind(m) * (s == 0 ? -0.4f : 0.4f);
			return true;
		}
		if (g == 'b') {
			p.ry += (float) Math.sin(m.t * 0.9f) * 0.25f;
			p.rz += (float) Math.sin(m.t * 1.7f) * 0.08f;
		}
		return false;
	}

	// ================================================================== Blue Lock: Fußball-Kumpel

	private static void football(Kit k) {
		int W = 0xF4F4F4, WS = 0xD6D8DE, K = 0x1A1A22, B = 0x1E4FD8, R = 0xFF6A8A;
		// Ball (rollt): Tag s
		k.g("s", 0, -3.0f, 0).c(W).blob(0, -3.0f, 0, 3.0f, 3.0f, 3.0f, 6);
		k.c(WS).box(-2.3f, -0.4f, -2.0f, 4.6f, 0.3f, 4.0f);
		// Fünfecke (schwarz) rundum
		k.c(K);
		float[][] pent = {{0, -3.0f, -3.05f}, {0, -6.05f, 0}, {0, -3.0f, 3.05f}, {-3.05f, -3.0f, 0}, {3.05f, -3.0f, 0},
				{-1.9f, -5.2f, -1.9f}, {1.9f, -5.2f, 1.9f}, {1.9f, -1.0f, -1.9f}, {-1.9f, -1.0f, 1.9f}};
		for (float[] q : pent) {
			float x = q[0], y = q[1], z = q[2];
			boolean side = Math.abs(x) > 2.5f, top = y < -5.5f, front = Math.abs(z) > 2.5f;
			if (top) k.box(x - 0.8f, y - 0.1f, z - 0.8f, 1.6f, 0.2f, 1.6f);
			else if (side) k.box(x - 0.1f, y - 0.8f, z - 0.8f, 0.2f, 1.6f, 1.6f);
			else if (front) k.box(x - 0.8f, y - 0.8f, z - 0.1f, 1.6f, 1.6f, 0.2f);
			else k.box(x - 0.6f, y - 0.6f, z - 0.6f, 1.2f, 1.2f, 1.2f);
		}
		// Gesicht vorne über dem Fünfeck nach oben versetzt: Tag h (bleibt aufrecht)
		k.g("h", 0, -3.0f, 0).c(K).box(-1.5f, -4.9f, -3.15f, 0.7f, 0.9f, 0.1f).box(0.8f, -4.9f, -3.15f, 0.7f, 0.9f, 0.1f);
		k.c(0xFFFFFF).box(-1.3f, -4.8f, -3.2f, 0.25f, 0.25f, 0.05f).box(1.0f, -4.8f, -3.2f, 0.25f, 0.25f, 0.05f);
		k.c(R).box(-2.4f, -3.7f, -3.12f, 0.8f, 0.4f, 0.1f).box(1.6f, -3.7f, -3.12f, 0.8f, 0.4f, 0.1f);
		// Kapitänsbinde-Stirnband (blau) mit wehenden Enden
		k.c(B).box(-2.6f, -5.6f, -2.35f, 5.2f, 0.55f, 0.25f).box(-2.6f, -5.6f, 2.1f, 5.2f, 0.55f, 0.25f)
				.box(-2.6f, -5.6f, -2.35f, 0.25f, 0.55f, 4.7f).box(2.35f, -5.6f, -2.35f, 0.25f, 0.55f, 4.7f);
		k.g("r0", 0.4f, -5.4f, 2.35f).c(B).rel(-0.3f, 0, -0.1f, 0.6f, 1.6f, 0.2f);
		k.g("r1", -0.4f, -5.4f, 2.35f).c(B).rel(-0.3f, 0, -0.1f, 0.6f, 1.3f, 0.2f);
		// Kleine Füße (Schuhe mit Stollen)
		for (int i = 0; i < 2; i++) {
			float x = i == 0 ? -1.3f : 1.3f;
			k.g("l" + (i == 0 ? 0 : 1), x, -0.5f, -0.6f).c(B).box(x - 0.6f, -0.6f, -1.4f, 1.2f, 0.6f, 2.0f);
			k.c(W).box(x - 0.6f, -0.1f, -1.4f, 1.2f, 0.1f, 2.0f);
		}
	}

	private static boolean footballLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 's') { // rollt beim Laufen, hüpft wie ein Ball
			p.rx = -m.t * 6f * walk;
			p.py += -(float) Math.abs(Math.sin(m.t * 6f)) * 0.8f * (0.3f + walk);
			return true;
		}
		if (g == 'h') {
			p.py += -(float) Math.abs(Math.sin(m.t * 6f)) * 0.8f * (0.3f + walk);
			return true;
		}
		if (g == 'r') {
			p.rx = 0.4f + Rig.wind(m) * 0.9f + (float) Math.sin(m.t * 4f + Rig.digit(p.tag, 1)) * 0.12f;
			p.py += -(float) Math.abs(Math.sin(m.t * 6f)) * 0.8f * (0.3f + walk);
			return true;
		}
		return false;
	}

	// ================================================================== Blue Lock: Schatten-Monster

	private static void shadowMonster(Kit k) {
		int K = 0x15121C, K2 = 0x241E30, K3 = 0x342C46, Y = 0xF2C21E, YL = 0xFFF08A, W = 0xF4F0E4, M = 0x400A12;
		// Körper: Blob, unten in Fetzen auslaufend
		k.g("b", 0, 0, 0).c(K).blob(0, -1.0f, 0, 3.0f, 2.8f, 2.6f, 6);
		k.c(K2).blob(0, -2.2f, 0.4f, 2.4f, 1.4f, 2.2f, 3);
		for (int q = 0; q < 5; q++) {
			float x = -2.2f + q * 1.1f;
			k.g("t" + q, x, 1.6f, (q % 2) * 0.6f - 0.3f).c(q % 2 == 0 ? K : K2).rel(-0.45f, 0, -0.45f, 0.9f, 1.4f + (q % 2) * 0.6f, 0.9f);
		}
		// Hörner
		k.g("h", 0, -3.0f, 0).c(K3).box(-2.6f, -4.6f, -0.5f, 0.9f, 1.6f, 0.9f).box(1.7f, -4.6f, -0.5f, 0.9f, 1.6f, 0.9f);
		k.c(K3).box(-2.9f, -5.5f, -0.4f, 0.6f, 1.0f, 0.6f).box(2.3f, -5.5f, -0.4f, 0.6f, 1.0f, 0.6f);
		// Große gelbe Augen mit Schlitz
		k.glow(Y).box(-2.1f, -2.6f, -2.75f, 1.5f, 1.3f, 0.2f).box(0.6f, -2.6f, -2.75f, 1.5f, 1.3f, 0.2f);
		k.glow(YL).box(-1.9f, -2.5f, -2.8f, 0.4f, 0.3f, 0.1f).box(0.8f, -2.5f, -2.8f, 0.4f, 0.3f, 0.1f);
		k.c(0x0A0A0A).box(-1.45f, -2.6f, -2.82f, 0.25f, 1.3f, 0.1f).box(1.25f, -2.6f, -2.82f, 0.25f, 1.3f, 0.1f);
		// Breites Zackengrinsen
		k.c(M).box(-2.0f, -0.6f, -2.7f, 4.0f, 1.0f, 0.15f);
		k.c(W);
		for (int q = 0; q < 6; q++) {
			float x = -1.95f + q * 0.66f;
			k.box(x, -0.6f, -2.78f, 0.4f, 0.45f, 0.1f);
			k.box(x + 0.3f, -0.05f, -2.78f, 0.36f, 0.45f, 0.1f);
		}
		// Schwebende Krallen-Hände
		for (int i = 0; i < 2; i++) {
			float s = i == 0 ? -1f : 1f;
			k.g("a" + i, s * 3.4f, -1.0f, -0.6f).c(K2).rel(s < 0 ? -1.0f : 0f, -0.5f, -0.6f, 1.0f, 1.2f, 1.2f);
			k.c(W).rel(s < 0 ? -1.1f : 0.6f, 0.6f, -0.7f, 0.5f, 0.5f, 0.2f).rel(s < 0 ? -0.5f : 0.1f, 0.6f, -0.7f, 0.4f, 0.5f, 0.2f);
		}
	}

	private static boolean monsterLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 't') {
			int q = Rig.digit(p.tag, 1);
			p.rx = 0.25f + Rig.wind(m) * 1.1f + (float) Math.sin(m.t * 4.5f + q * 1.3f) * 0.25f;
			p.rz = (float) Math.sin(m.t * 3.1f + q) * 0.15f;
			return true;
		}
		if (g == 'a') {
			int i = Rig.digit(p.tag, 1);
			p.py += (float) Math.sin(m.t * 2.6f + i * PI) * 0.7f;
			p.rz = (i == 0 ? 1f : -1f) * (0.1f + (float) Math.sin(m.t * 2.6f + i * PI) * 0.15f);
			return true;
		}
		return false;
	}

	static void register() {
		pet("pet_reindeer", "Rentier-Doktor", "One Piece", 1000, false, GX, GY, GZ, Pets::reindeer, Pets::reindeerLocal);
		pet("pet_snail", "Teleschnecke", "One Piece", 800, false, GX, GY, GZ, Pets::snail, Pets::snailLocal);
		pet("pet_devilfruit", "Teufelsfrucht", "One Piece", 900, true, GX - 1f, FY - 2f, GZ, Pets::devilFruit, Pets::fruitLocal);
		pet("pet_football", "Fußball-Kumpel", "Blue Lock", 800, false, GX, GY, GZ, Pets::football, Pets::footballLocal);
		pet("pet_monster", "Schatten-Monster", "Blue Lock", 1200, true, GX, FY - 3f, GZ + 1f, Pets::shadowMonster, Pets::monsterLocal);
	}

	private Pets() {
	}
}
