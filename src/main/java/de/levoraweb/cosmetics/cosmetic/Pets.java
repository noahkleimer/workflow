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

	// ================================================================== Neon Gamer: Mini-Drohne

	private static void drone(Kit k) {
		int B = 0x22252E, B2 = 0x323644, BL = 0x4A5064, C = 0x2AF5FF, M = 0xFF2BD6;
		// Rumpf (abgerundet) mit Bildschirm-Gesicht
		k.g("b", 0, 0, 0).c(B).blob(0, 0, 0, 2.6f, 1.3f, 2.6f, 4);
		k.c(B2).box(-1.9f, -1.5f, -1.9f, 3.8f, 0.4f, 3.8f);
		k.g("h", 0, 0, -2.2f).c(0x08090C).box(-1.6f, -0.9f, -2.75f, 3.2f, 1.6f, 0.3f);
		k.glow(C).box(-1.15f, -0.55f, -2.85f, 0.7f, 0.75f, 0.1f).box(0.45f, -0.55f, -2.85f, 0.7f, 0.75f, 0.1f);
		k.glow(M).box(-0.5f, 0.35f, -2.85f, 1.0f, 0.18f, 0.1f);
		// Kamera unten
		k.g("b", 0, 0, 0).c(BL).box(-0.7f, 1.1f, -1.2f, 1.4f, 0.8f, 1.4f);
		k.glow(C).box(-0.35f, 1.45f, -1.32f, 0.7f, 0.4f, 0.1f);
		// RGB-Leiste rundum
		k.b.rainbow().glow(true);
		k.box(-2.65f, 0.2f, -2.65f, 5.3f, 0.25f, 0.15f).box(-2.65f, 0.2f, 2.5f, 5.3f, 0.25f, 0.15f);
		k.box(-2.65f, 0.2f, -2.5f, 0.15f, 0.25f, 5.0f).box(2.5f, 0.2f, -2.5f, 0.15f, 0.25f, 5.0f);
		k.b.glow(false);
		// 4 Arme mit Motoren und Rotoren (Rotoren drehen sich: Tag r)
		for (int i = 0; i < 4; i++) {
			float sx = (i % 2 == 0) ? -1f : 1f, sz = (i < 2) ? -1f : 1f;
			float ex = sx * 3.6f, ez = sz * 3.6f;
			k.g("b", 0, 0, 0).c(B2);
			for (int q = 0; q < 3; q++) {
				float f = 0.35f + q * 0.28f;
				k.box(sx * 3.6f * f - 0.45f, -0.75f, sz * 3.6f * f - 0.45f, 0.9f, 0.55f, 0.9f);
			}
			k.c(BL).box(ex - 0.6f, -1.2f, ez - 0.6f, 1.2f, 1.0f, 1.2f);
			k.glow(i < 2 ? 0x3BFF6B : 0xFF3B3B).box(ex - 0.2f, -0.3f, ez - 0.2f, 0.4f, 0.25f, 0.4f);
			k.g("r" + i, ex, -1.45f, ez).c(0x9AA3B8).rel(-1.8f, -0.1f, -0.3f, 3.6f, 0.15f, 0.6f);
			k.c(0x6A7286).rel(-0.3f, -0.12f, -1.8f, 0.6f, 0.15f, 3.6f);
			k.c(B).rel(-0.35f, -0.3f, -0.35f, 0.7f, 0.3f, 0.7f);
		}
		// Antenne
		k.g("b", 0, 0, 0).c(BL).box(1.2f, -2.9f, 1.2f, 0.25f, 1.5f, 0.25f);
		k.g("L", 0, 0, 0).glow(M).box(1.1f, -3.3f, 1.1f, 0.45f, 0.45f, 0.45f);
	}

	private static boolean droneLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		if (g == 'r') {
			p.ry = m.t * (24f + walk * 10f) + Rig.digit(p.tag, 1) * 0.7f;
			// Drohne neigt sich in Flugrichtung
			p.rx += m.fwd * 0.05f;
			return true;
		}
		if (g == 'L') {
			p.hidden = (m.t % 1.0f) > 0.55f;
			return true;
		}
		if (g == 'b' || g == 'h') {
			p.rx += m.fwd * 0.05f;
			p.rz += (float) Math.sin(m.t * 1.3f) * 0.04f;
		}
		return false;
	}

	// ================================================================== Street King: Bulldogge

	private static void bulldog(Kit k) {
		int F = 0xC9A27A, FL = 0xE8CDAE, FD = 0x9C7650, W = 0xF3EEE6, N = 0x2A2022, PK = 0xE58A9A, GD = 0xF2C14E, K = 0x1A1A1F;
		// Kurze, kräftige Beine (O-Beine)
		float[][] legs = {{-1.7f, -2.0f}, {1.7f, -2.0f}, {-1.6f, 2.4f}, {1.6f, 2.4f}};
		for (int i = 0; i < 4; i++) {
			float x = legs[i][0], z = legs[i][1];
			k.g("l" + i, x, -2.4f, z).c(i < 2 ? F : FD).box(x - 0.75f, -2.4f, z - 0.75f, 1.5f, 2.4f, 1.5f);
			k.c(W).box(x - 0.85f, -0.55f, z - 0.95f, 1.7f, 0.55f, 1.8f);
		}
		// Breiter, tiefer Körper mit heller Brust
		k.g("b", 0, 0, 0).c(F).blob(0, -3.9f, 0.3f, 2.8f, 1.6f, 3.4f, 5);
		k.c(W).blob(0, -3.2f, -1.8f, 1.9f, 1.2f, 1.6f, 3);
		k.c(FD).box(-1.6f, -5.55f, 0.5f, 3.2f, 0.25f, 2.0f);
		// Goldkette mit Dollar-Anhänger
		k.c(GD).box(-2.2f, -5.5f, -2.85f, 4.4f, 0.5f, 0.6f);
		for (int q = 0; q < 5; q++) k.c(q % 2 == 0 ? GD : 0xC79A2E).box(-2.1f + q * 0.9f, -5.15f, -3.05f, 0.7f, 0.4f, 0.3f);
		k.glow(GD).box(-0.55f, -4.75f, -3.25f, 1.1f, 1.3f, 0.3f);
		k.c(0xB8860B).box(-0.12f, -4.65f, -3.35f, 0.24f, 1.1f, 0.1f).box(-0.4f, -4.4f, -3.35f, 0.8f, 0.2f, 0.1f)
				.box(-0.4f, -3.9f, -3.35f, 0.8f, 0.2f, 0.1f);
		// Stummelschwanz
		k.g("t", 0, -4.8f, 3.5f).c(F).rel(-0.4f, -0.5f, 0, 0.8f, 0.8f, 0.9f);
		// Großer, breiter Kopf
		k.g("h", 0, -5.2f, -2.6f).c(F).blob(0, -6.9f, -3.9f, 2.9f, 2.0f, 2.2f, 5);
		// Stirnfalten
		k.c(FD).box(-1.3f, -8.5f, -6.05f, 2.6f, 0.18f, 0.1f).box(-0.9f, -8.0f, -6.05f, 1.8f, 0.18f, 0.1f);
		// Weiße Blesse und flache Schnauze mit Hängebacken
		k.c(W).box(-0.45f, -8.9f, -6.1f, 0.9f, 2.0f, 0.2f);
		k.c(FL).box(-1.9f, -6.6f, -6.35f, 3.8f, 1.8f, 1.0f);
		k.c(FL).pair(1.2f, -5.5f, -6.25f, 1.0f, 0.9f, 1.0f);
		k.c(N).box(-0.8f, -6.95f, -6.55f, 1.6f, 0.75f, 0.35f);
		k.c(0x555055).box(-0.5f, -6.9f, -6.62f, 0.3f, 0.2f, 0.1f);
		// Unterbiss mit Zähnchen
		k.c(FD).box(-1.4f, -4.9f, -6.2f, 2.8f, 0.5f, 0.9f);
		k.c(W).box(-1.1f, -5.25f, -6.4f, 0.35f, 0.4f, 0.2f).box(0.75f, -5.25f, -6.4f, 0.35f, 0.4f, 0.2f);
		k.c(PK).box(-0.4f, -4.65f, -6.4f, 0.8f, 0.6f, 0.3f);
		// Augen (weit auseinander) und Fledermausohren
		k.c(0x1A1214).pair(1.25f, -8.0f, -6.05f, 0.75f, 0.75f, 0.15f);
		k.c(0xFFFFFF).pair(1.5f, -7.95f, -6.12f, 0.25f, 0.25f, 0.1f);
		k.c(FD).pair(1.9f, -10.0f, -4.4f, 1.2f, 1.5f, 0.5f).pair(2.1f, -10.6f, -4.4f, 0.8f, 0.7f, 0.5f);
		k.c(PK).pair(2.1f, -9.8f, -4.47f, 0.7f, 1.1f, 0.1f);
		// Mini-Snapback (schief, rückwärts)
		k.g("c", 0, -8.9f, -3.9f).rot(0, 0.25f, 0.12f).c(K).rel(-2.3f, -1.2f, -1.9f, 4.6f, 1.2f, 3.8f);
		k.c(0x26262D).rel(-1.8f, -1.6f, -1.5f, 3.6f, 0.45f, 3.0f);
		k.c(K).rel(-1.9f, -0.15f, 1.9f, 3.8f, 0.3f, 2.0f);
		k.c(0x2E7D32).rel(-1.85f, 0.15f, 2.0f, 3.7f, 0.05f, 1.8f);
		k.c(GD).rel(-0.5f, -0.9f, -1.98f, 1.0f, 0.6f, 0.1f);
	}

	private static boolean bulldogLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		if (p.tag.equals("t")) {
			p.ry = (float) Math.sin(m.t * (8f + walk * 8f)) * 0.6f;
			p.rx = -0.3f;
			return true;
		}
		if (p.tag.charAt(0) == 'c') { // Kappe wackelt mit dem Kopf mit
			p.rx += (float) Math.sin(m.t * 9f) * 0.07f * walk + (float) Math.sin(m.t * 1.9f) * 0.04f;
			return false;
		}
		if (p.tag.charAt(0) == 'b') { // Watschelgang
			p.rz += (float) Math.sin(m.t * 9f) * 0.08f * walk;
		}
		return false;
	}

	// ================================================================== Pixel Arcade: Pixel-Slime

	private static void slime(Kit k) {
		int S = 0xE04DFF, SL = 0xF29BFF, SD = 0x9A1FBF, CORE = 0x7A0F9E, K = 0x1A0A22;
		// Äußere halbtransparente Hülle (Kanten) + innerer Kern
		k.g("s", 0, -3.0f, 0).c(SD).box(-3.0f, -6.0f, -3.0f, 6.0f, 6.0f, 6.0f);
		k.c(S).box(-3.05f, -5.9f, -2.9f, 6.1f, 5.8f, 5.8f);
		k.c(S).box(-2.9f, -5.95f, -3.05f, 5.8f, 5.9f, 6.1f);
		k.c(SL).box(-2.9f, -6.05f, -2.9f, 5.8f, 0.2f, 5.8f);
		// Glanzlichter (Pixel)
		k.glow(0xFFFFFF).box(-2.5f, -5.4f, -3.12f, 0.8f, 0.8f, 0.1f).box(-1.7f, -5.4f, -3.12f, 0.4f, 0.4f, 0.1f)
				.box(-2.5f, -4.6f, -3.12f, 0.4f, 0.4f, 0.1f);
		// Gesicht
		k.c(K).box(-1.9f, -4.3f, -3.15f, 1.0f, 1.2f, 0.1f).box(0.9f, -4.3f, -3.15f, 1.0f, 1.2f, 0.1f);
		k.c(0xFFFFFF).box(-1.7f, -4.2f, -3.2f, 0.4f, 0.4f, 0.1f).box(1.1f, -4.2f, -3.2f, 0.4f, 0.4f, 0.1f);
		k.c(K).box(-0.6f, -2.6f, -3.15f, 1.2f, 0.3f, 0.1f).box(-0.9f, -2.9f, -3.15f, 0.3f, 0.3f, 0.1f)
				.box(0.6f, -2.9f, -3.15f, 0.3f, 0.3f, 0.1f);
		k.c(0xFF8AC8).box(-2.6f, -3.0f, -3.15f, 0.7f, 0.4f, 0.1f).box(1.9f, -3.0f, -3.15f, 0.7f, 0.4f, 0.1f);
		// Kern im Inneren (sichtbar von der Seite durch die Pixel-Löcher)
		k.c(CORE).box(-1.2f, -3.6f, 1.6f, 2.4f, 2.4f, 1.6f);
		// Mini-Krone (Arcade-Highscore)
		k.c(0xFFD34D).box(-1.3f, -6.8f, -0.6f, 2.6f, 0.8f, 1.2f);
		k.c(0xFFD34D).box(-1.3f, -7.4f, -0.6f, 0.5f, 0.6f, 1.2f).box(-0.25f, -7.6f, -0.6f, 0.5f, 0.8f, 1.2f)
				.box(0.8f, -7.4f, -0.6f, 0.5f, 0.6f, 1.2f);
		k.glow(0x2AF5FF).box(-0.2f, -6.6f, -0.7f, 0.4f, 0.4f, 0.1f);
		// Kleine Mini-Slimes, die mithüpfen
		k.g("m0", -4.2f, -0.8f, 1.8f).c(S).rel(-0.8f, -0.8f, -0.8f, 1.6f, 1.6f, 1.6f);
		k.c(K).rel(-0.5f, -0.45f, -0.85f, 0.25f, 0.3f, 0.05f).rel(0.25f, -0.45f, -0.85f, 0.25f, 0.3f, 0.05f);
		k.g("m1", 3.9f, -0.7f, 2.6f).c(0x5CFF8A).rel(-0.7f, -0.7f, -0.7f, 1.4f, 1.4f, 1.4f);
		k.c(K).rel(-0.45f, -0.4f, -0.75f, 0.22f, 0.25f, 0.05f).rel(0.22f, -0.4f, -0.75f, 0.22f, 0.25f, 0.05f);
	}

	private static boolean slimeLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		char g = p.tag.charAt(0);
		// Eigener Hüpf-Zyklus: zusammendrücken, springen, landen
		float per = 1.1f - walk * 0.45f;
		float ph = (m.t % per) / per;
		float jump = ph < 0.55f ? (float) Math.sin(ph / 0.55f * PI) : 0f;
		float squash = ph >= 0.55f ? (float) Math.sin((ph - 0.55f) / 0.45f * PI) : 0f;
		if (g == 's' || g == 'b') {
			p.py = p.baseY - jump * (0.9f + walk * 2.6f) + squash * 0.7f + (m.sneak ? 1.0f : 0f);
			p.rx = -jump * 0.12f * walk;
			return true;
		}
		if (g == 'm') {
			int i = Rig.digit(p.tag, 1);
			float ph2 = ((m.t + 0.3f + i * 0.4f) % per) / per;
			float j2 = ph2 < 0.55f ? (float) Math.sin(ph2 / 0.55f * PI) : 0f;
			p.py = p.baseY - j2 * (0.6f + walk * 1.6f);
			p.ry = (float) Math.sin(m.t * 1.5f + i) * 0.3f;
			return true;
		}
		return false;
	}

	// ================================================================== Esports Pro: Cyber-Wolf

	private static void cyberwolf(Kit k) {
		int D = 0x1C2030, D2 = 0x2A3046, M = 0x3E4660, C = 0x2AD8FF, CL = 0xB6F4FF, W = 0xE6EAF2;
		// Beine mit leuchtenden Gelenken
		float[][] legs = {{-1.2f, -2.8f}, {1.2f, -2.8f}, {-1.2f, 2.6f}, {1.2f, 2.6f}};
		for (int i = 0; i < 4; i++) {
			float x = legs[i][0], z = legs[i][1];
			k.g("l" + i, x, -4.0f, z).c(D2).box(x - 0.6f, -4.0f, z - 0.6f, 1.2f, 4.0f, 1.2f);
			k.glow(C).box(x - 0.65f, -2.2f, z - 0.65f, 1.3f, 0.25f, 1.3f);
			k.c(M).box(x - 0.7f, -0.6f, z - 0.85f, 1.4f, 0.6f, 1.6f);
		}
		// Schlanker Körper mit Panzerplatten und Leitungen
		k.g("b", 0, 0, 0).c(D).blob(0, -5.2f, 0, 1.9f, 1.5f, 4.0f, 5);
		k.c(D2).box(-1.5f, -6.85f, -2.6f, 3.0f, 0.4f, 5.2f);
		k.c(M).box(-1.2f, -7.0f, -1.8f, 2.4f, 0.2f, 1.2f).box(-1.2f, -7.0f, 0.4f, 2.4f, 0.2f, 1.2f);
		k.glow(C).box(-0.15f, -7.05f, -2.6f, 0.3f, 0.1f, 5.2f);
		k.glow(C).pair(1.85f, -5.6f, -2.5f, 0.12f, 0.2f, 5.0f);
		// Halskrause (Fell-Stacheln, metallisch)
		k.c(D2).box(-2.2f, -7.6f, -3.6f, 4.4f, 2.6f, 1.5f);
		k.c(M).box(-1.8f, -8.1f, -3.4f, 3.6f, 0.6f, 1.0f);
		// Schwanz (3 Glieder, buschig, leuchtende Spitze)
		for (int j = 0; j < 3; j++) {
			float w = 1.3f - j * 0.15f;
			k.g("t0" + j, 0, -6.2f, 3.8f).c(j == 2 ? C : D2).b.glow(j == 2);
			k.rel(-w / 2f, -w / 2f, 0, w, w, 1.9f);
			if (j < 2) k.glow(C).rel(-0.1f, -w / 2f - 0.05f, 0.3f, 0.2f, 0.1f, 1.3f);
		}
		// Kopf: lange Schnauze, Visier-Augen, spitze Ohren
		k.g("h", 0, -7.2f, -3.6f).c(D).blob(0, -8.6f, -4.6f, 1.9f, 1.6f, 1.8f, 4);
		k.c(D2).box(-1.1f, -8.3f, -8.0f, 2.2f, 1.4f, 2.4f);
		k.c(D).box(-0.9f, -7.0f, -7.7f, 1.8f, 0.6f, 2.0f);
		k.c(0x0A0A10).box(-0.45f, -8.4f, -8.15f, 0.9f, 0.55f, 0.25f);
		k.c(M).box(-1.15f, -8.5f, -6.4f, 2.3f, 0.25f, 1.2f);
		k.glow(C).box(-1.85f, -9.3f, -6.2f, 3.7f, 0.5f, 0.2f);
		k.glow(CL).pair(0.8f, -9.25f, -6.3f, 0.7f, 0.4f, 0.1f);
		k.c(W).box(-0.7f, -6.85f, -7.85f, 0.25f, 0.35f, 0.15f).box(0.45f, -6.85f, -7.85f, 0.25f, 0.35f, 0.15f);
		k.c(D2).pair(0.7f, -11.4f, -4.4f, 1.1f, 1.4f, 0.8f).pair(0.85f, -12.2f, -4.4f, 0.7f, 0.9f, 0.7f);
		k.glow(C).pair(0.95f, -11.6f, -4.85f, 0.45f, 1.2f, 0.1f);
	}

	private static final float[] WOLF_TAIL = {0.55f, 0.35f, 0.15f};

	private static boolean cyberwolfLocal(Cosmetic.Piece p, Motion m, float walk, float bob) {
		if (p.tag.charAt(0) == 't') {
			tailChain(p, m, Rig.digit(p.tag, 2), 1.85f, WOLF_TAIL, 0f, 0.4f, 0.22f, 1.0f);
			return true;
		}
		return false;
	}

	static void register() {
		pet("pet_klm", "KLM-Katze", "KLM", 0, false, GX, GY, GZ, Pets::klmCat, Pets::klmLocal);
		pet("pet_drone", "Mini-Drohne", "Neon Gamer", 1300, true, GX, FY - 2f, GZ, Pets::drone, Pets::droneLocal);
		pet("pet_bulldog", "Street-Bulldogge", "Street King", 1100, false, GX, GY, GZ, Pets::bulldog, Pets::bulldogLocal);
		pet("pet_slime", "Pixel-Slime", "Pixel Arcade", 900, false, GX, GY, GZ, Pets::slime, Pets::slimeLocal);
		pet("pet_cyberwolf", "Cyber-Wolf", "Esports Pro", 1500, false, GX, GY, GZ + 1f, Pets::cyberwolf, Pets::cyberwolfLocal);
	}

	private Pets() {
	}
}
