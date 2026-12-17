package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

/**
 * Begleiter als echte 3D-Voxel-Modelle (statt flacher Sprites): Beine laufen im Takt, Köpfe nicken
 * und schauen, Schwänze wedeln, Flügel schlagen. Gruppen werden über den ersten Buchstaben des Tags
 * gesteuert:
 * b = Körper (hüpft), h = Kopf, v0/v1 = senkrechte Falterflügel, l0..l3 = Beine (VL, VR, HL, HR), t* = Schwänze, w0/w1 = Flügel/Arme,
 * k = Schaukeln (Schiff/Wolke), r = Rotation um die Hochachse, f* = umkreisende Funken,
 * s* = Schlangensegmente.
 */
final class Pets {
	private static final Cosmetic.Anim WALK = anim(false), FLY = anim(true);

	private static final float PI = (float) Math.PI;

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

		/** Quader relativ zum Gruppen-Pivot (für gedrehte Teile wie Schwänze). */
		Kit rel(float x, float y, float z, float w, float h, float d) {
			b.boxRot(tag, ax + gx, ay + gy, az + gz, rx, ry, rz, x, y, z, w, h, d);
			return this;
		}

		/** Würfel um (cx,cy,cz). */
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

		/** Spiegelpaar (x und -x-w). */
		Kit pair(float x, float y, float z, float w, float h, float d) {
			box(x, y, z, w, h, d);
			return box(-x - w, y, z, w, h, d);
		}
	}

	/** Lauf-/Schwebe-Animation. fly = schwebt statt zu laufen. */
	static Cosmetic.Anim anim(boolean fly) {
		return (p, t, limb, sneak) -> {
			String tag = p.tag;
			char g = tag.charAt(0);
			float walk = Math.min(1f, limb * 2f);
			float bob = fly
					? -(float) Math.sin(t * 2.2f) * 1.1f - walk * 1.2f
					: -(float) Math.abs(Math.sin(t * 9f)) * 1.3f * walk - (float) Math.sin(t * 2.2f) * 0.18f * (1f - walk);
			if (sneak) bob += 1.2f;
			p.py += bob;
			int idx = tag.length() > 1 ? tag.charAt(1) - '0' : 0;
			switch (g) {
				case 'h' -> {
					// gelegentlich zur Seite schauen, beim Laufen nicken
					float look = (float) Math.sin(t * 0.7f);
					p.ry += (look > 0.6f ? (look - 0.6f) * 1.6f : look < -0.6f ? (look + 0.6f) * 1.6f : 0f) * (1f - walk);
					p.rx += (float) Math.sin(t * 9f) * 0.08f * walk + (float) Math.sin(t * 1.9f) * 0.04f;
					p.rz += (float) Math.sin(t * 1.1f) * 0.05f * (1f - walk);
				}
				case 'l' -> {
					float sign = (idx == 0 || idx == 3) ? 1f : -1f;
					p.rx += (float) Math.sin(t * 9f) * 0.9f * walk * sign;
				}
				case 't' -> {
					float sp = 3.2f + walk * 6f;
					float s = (float) Math.sin(t * sp + idx * 0.55f);
					p.ry += s * (0.35f + 0.15f * walk);
					p.rz += s * 0.12f;
					p.rx += (float) Math.sin(t * 1.7f + idx * 0.8f) * 0.06f;
				}
				case 'w' -> {
					float side = idx == 0 ? 1f : -1f;
					float sp = fly ? 9f + walk * 5f : 2.2f;
					float amp = fly ? 0.55f : 0.25f;
					p.rz += side * (float) Math.sin(t * sp) * amp;
				}
				case 'v' -> { // senkrechte Schmetterlingsflügel klappen um die Hochachse
					float side = idx == 0 ? -1f : 1f;
					p.ry += side * ((float) Math.sin(t * 7f) * 0.55f - 0.2f);
				}
				case 'k' -> {
					p.rz += (float) Math.sin(t * 1.8f) * 0.10f;
					p.rx += (float) Math.sin(t * 1.3f + 0.7f) * 0.06f;
				}
				case 'r' -> p.ry += t * 1.1f;
				case 's' -> {
					// Schlangenkörper (Drache): Segmente folgen dem Kopf auf einer Kreisbahn
					float a = t * 1.5f - idx * 0.42f;
					p.px = p.baseX + (float) Math.cos(a) * 5.0f;
					p.pz = p.baseZ + (float) Math.sin(a) * 5.0f;
					p.py = p.baseY + (float) Math.sin(t * 2.4f - idx * 0.9f) * 1.2f + bob * 0.3f;
					p.ry = PI - a;
					p.rx = (float) Math.sin(t * 2.4f - idx * 0.9f + 1.2f) * 0.25f;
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
		};
	}

	private static void sparks(Kit k, float cy, int c1, int c2, int n) {
		for (int i = 0; i < n; i++) {
			k.g("f" + i, 0, cy, 0).glow(i % 2 == 0 ? c1 : c2);
			k.rel(-0.4f, -0.4f, -0.4f, 0.8f, 0.8f, 0.8f);
		}
	}


	private static void pet(String id, String name, String theme, int price, Consumer<PieceBuilder> d, Cosmetic.Anim a) {
		Cosmetics.add(new Cosmetic(id, name, Slot.PET, Attach.ROOT, d, a), price, theme);
	}

	/** Laufendes Pet: Boden bei y=24, links neben dem Spieler. */
	private static final float GX = 13f, GY = 24f, GZ = -1f;
	/** Schwebendes Pet: auf Schulterhöhe. */
	private static final float FY = 6f;

	/** Große Kulleraugen mit Glanzpunkt (Blick nach vorne, -z). */
	private static void eyes(Kit k, float x, float y, float z, float w, float h, int iris) {
		k.c(0xFFFFFF).pair(x, y, z, w, h, 0.2f);
		k.c(iris).pair(x + w * 0.2f, y + h * 0.25f, z - 0.05f, w * 0.6f, h * 0.75f, 0.2f);
		k.c(0x111118).pair(x + w * 0.3f, y + h * 0.4f, z - 0.1f, w * 0.4f, h * 0.5f, 0.2f);
		k.c(0xFFFFFF).pair(x + w * 0.55f, y + h * 0.3f, z - 0.15f, w * 0.25f, h * 0.22f, 0.2f);
	}

	static void register() {
		// ============================================================ One Piece: Rentier-Doktor
		pet("pet_reindeer", "Rentier-Doktor", "One Piece", 1000, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int BR = 0xA8703C, LT = 0xE6BD86, PK = 0xF06BA0, PKD = 0xC94A80, DK = 0x4A2E14;
			k.g("l0", -1.1f, -2.6f, 0).c(BR).box(-1.9f, -2.6f, -0.8f, 1.6f, 2.0f, 1.6f);
			k.c(DK).box(-2.0f, -0.6f, -1.0f, 1.8f, 0.6f, 1.9f);
			k.g("l1", 1.1f, -2.6f, 0).c(BR).box(0.3f, -2.6f, -0.8f, 1.6f, 2.0f, 1.6f);
			k.c(DK).box(0.2f, -0.6f, -1.0f, 1.8f, 0.6f, 1.9f);
			k.g("b", 0, 0, 0).c(0x3A78D8).box(-2.3f, -4.0f, -1.6f, 4.6f, 1.5f, 3.2f);
			k.c(BR).box(-2.1f, -6.4f, -1.5f, 4.2f, 2.5f, 3.0f);
			k.c(LT).box(-1.3f, -6.1f, -1.65f, 2.6f, 1.9f, 0.3f);
			k.c(0x4A8A3A).box(-1.8f, -6.6f, 1.4f, 3.6f, 3.0f, 1.6f); // Rucksack
			k.c(0xFFFFFF).box(-0.3f, -5.8f, 3.0f, 0.6f, 1.6f, 0.15f).box(-0.8f, -5.3f, 3.0f, 1.6f, 0.6f, 0.15f);
			k.g("w0", -2.1f, -6.0f, 0).c(BR).rel(-1.2f, -0.4f, -0.6f, 1.2f, 2.3f, 1.2f);
			k.c(DK).rel(-1.3f, 1.7f, -0.7f, 1.4f, 0.7f, 1.4f);
			k.g("w1", 2.1f, -6.0f, 0).c(BR).rel(0f, -0.4f, -0.6f, 1.2f, 2.3f, 1.2f);
			k.c(DK).rel(-0.1f, 1.7f, -0.7f, 1.4f, 0.7f, 1.4f);
			k.g("h", 0, -6.4f, 0).c(BR).box(-3.4f, -12.2f, -3.0f, 6.8f, 5.8f, 5.8f);
			k.c(LT).box(-2.4f, -9.4f, -3.2f, 4.8f, 2.6f, 0.4f);
			k.c(0x3E7BE8).box(-0.7f, -9.3f, -3.6f, 1.4f, 1.0f, 0.6f);
			eyes(k, 0.7f, -11.2f, -3.15f, 1.6f, 1.6f, 0x3A2412);
			k.c(0xF7A8C0).pair(2.2f, -9.2f, -3.2f, 0.9f, 0.5f, 0.15f);
			// Zylinder mit X
			k.c(PK).box(-4.0f, -12.8f, -3.6f, 8.0f, 0.7f, 7.0f);
			k.c(PK).box(-2.8f, -16.8f, -2.6f, 5.6f, 4.0f, 5.0f);
			k.c(PKD).box(-2.9f, -13.7f, -2.7f, 5.8f, 0.9f, 5.2f);
			k.c(0xFFFFFF);
			for (int q = -2; q <= 2; q++) {
				k.box(q * 0.55f - 0.3f, -15.3f + q * 0.55f, -2.75f, 0.6f, 0.6f, 0.2f);
				k.box(q * 0.55f - 0.3f, -15.3f - q * 0.55f, -2.76f, 0.6f, 0.6f, 0.2f);
			}
			// Geweih
			k.c(0x6E4826);
			k.pair(3.2f, -15.0f, -0.4f, 0.8f, 3.0f, 0.8f);
			k.pair(3.2f, -15.6f, -0.4f, 2.4f, 0.8f, 0.8f);
			k.pair(4.8f, -17.4f, -0.4f, 0.8f, 2.4f, 0.8f);
			k.pair(3.2f, -17.0f, -0.4f, 0.8f, 1.6f, 0.8f);
			k.g("t0", 0, -4.6f, 1.5f).c(BR).rel(-0.6f, -0.6f, 0, 1.2f, 1.2f, 0.9f);
		}, WALK);

		// ============================================================ Naruto: Neunschwänziger Fuchs
		pet("pet_fox", "Neunschwänziger Fuchs", "Naruto", 1500, b -> {
			Kit k = new Kit(b, GX, GY, GZ + 1f);
			int O = 0xFF7A1A, OD = 0xD9530C, OL = 0xFFB066, K = 0x2A1208;
			k.g("l0", -1.4f, -3.2f, -2.4f).c(O).box(-2.1f, -3.2f, -3.1f, 1.4f, 3.2f, 1.4f);
			k.c(K).box(-2.15f, -0.8f, -3.15f, 1.5f, 0.8f, 1.5f);
			k.g("l1", 1.4f, -3.2f, -2.4f).c(O).box(0.7f, -3.2f, -3.1f, 1.4f, 3.2f, 1.4f);
			k.c(K).box(0.65f, -0.8f, -3.15f, 1.5f, 0.8f, 1.5f);
			k.g("l2", -1.4f, -3.2f, 2.0f).c(O).box(-2.1f, -3.2f, 1.3f, 1.4f, 3.2f, 1.4f);
			k.c(K).box(-2.15f, -0.8f, 1.25f, 1.5f, 0.8f, 1.5f);
			k.g("l3", 1.4f, -3.2f, 2.0f).c(O).box(0.7f, -3.2f, 1.3f, 1.4f, 3.2f, 1.4f);
			k.c(K).box(0.65f, -0.8f, 1.25f, 1.5f, 0.8f, 1.5f);
			k.g("b", 0, 0, 0).c(O).box(-2.4f, -6.4f, -3.6f, 4.8f, 3.4f, 7.0f);
			k.c(OL).box(-1.8f, -4.2f, -3.8f, 3.6f, 1.4f, 3.0f);
			for (int i = 0; i < 9; i++) {
				float off = i - 4f;
				float rx = 0.55f + (4f - Math.abs(off)) * 0.12f;
				k.g("t" + i, 0, -5.8f, 3.2f).rot(rx, off * 0.24f, off * 0.1f).c(O).rel(-0.75f, -0.75f, 0, 1.5f, 1.5f, 3.4f);
				k.c(OD).rel(-0.9f, -0.9f, 2.6f, 1.8f, 1.8f, 2.6f);
				k.c(O).rel(-0.7f, -0.7f, 5.0f, 1.4f, 1.4f, 1.6f);
				k.c(OL).rel(-0.4f, -0.4f, 6.4f, 0.8f, 0.8f, 0.8f);
			}
			k.g("h", 0, -6.0f, -3.4f).c(O).box(-3.0f, -10.8f, -7.0f, 6.0f, 5.0f, 4.6f);
			k.c(OL).box(-1.4f, -8.0f, -8.6f, 2.8f, 2.0f, 1.8f).box(-2.9f, -7.4f, -7.1f, 5.8f, 1.6f, 0.4f);
			k.c(K).box(-0.5f, -8.2f, -8.75f, 1.0f, 0.8f, 0.3f);
			k.c(O).pair(1.2f, -13.4f, -5.6f, 1.8f, 2.8f, 1.2f);
			k.c(K).pair(1.4f, -13.8f, -5.65f, 1.4f, 1.0f, 1.3f);
			k.glow(0xFF2A2A).pair(0.7f, -9.8f, -7.1f, 1.6f, 0.9f, 0.2f);
			k.c(0x1A0505).pair(1.2f, -9.8f, -7.15f, 0.45f, 0.9f, 0.2f);
			k.c(K).pair(2.3f, -9.0f, -7.1f, 1.0f, 0.3f, 0.2f).pair(2.3f, -8.5f, -7.1f, 1.0f, 0.3f, 0.2f);
			sparks(k, -6f, 0xFF8A2A, 0xFFE0A0, 3);
		}, WALK);

		// ============================================================ Dragon Ball: Shenlong
		pet("pet_shenlong", "Mini-Shenlong", "Dragon Ball", 1600, b -> {
			Kit k = new Kit(b, GX, FY - 2f, GZ + 2f);
			int G = 0x2E9E4F, GD = 0x1D6B33, Y = 0xF5D04A;
			for (int i = 1; i < 10; i++) {
				float w = 2.6f - i * 0.17f;
				k.g("s" + i, 0, i * 0.55f, 0).c(i % 2 == 0 ? G : GD).rel(-w / 2f, -w / 2f, -1.3f, w, w, 2.6f);
				k.c(Y).rel(-w * 0.35f, w / 2f - 0.15f, -1.2f, w * 0.7f, 0.35f, 2.4f);
				if (i % 3 == 1) k.c(0xE04A3A).rel(-0.25f, -w / 2f - 0.6f, -0.4f, 0.5f, 0.7f, 0.8f);
			}
			k.g("s0", 0, 0, 0).c(G).rel(-1.8f, -1.8f, -2.6f, 3.6f, 3.2f, 3.6f);
			k.c(GD).rel(-1.3f, -0.6f, -4.6f, 2.6f, 1.8f, 2.2f);
			k.c(Y).rel(-1.2f, 1.0f, -4.4f, 2.4f, 0.4f, 2.0f);
			k.c(0xFFFFFF).rel(-1.1f, 0.6f, -4.7f, 0.4f, 0.6f, 0.3f).rel(0.7f, 0.6f, -4.7f, 0.4f, 0.6f, 0.3f);
			k.glow(0xFF2A2A).rel(-1.85f, -1.2f, -2.2f, 0.3f, 0.7f, 0.9f).rel(1.55f, -1.2f, -2.2f, 0.3f, 0.7f, 0.9f);
			k.c(0xF2E6D0).rel(-1.4f, -3.4f, -0.4f, 0.5f, 1.8f, 0.5f).rel(0.9f, -3.4f, -0.4f, 0.5f, 1.8f, 0.5f);
			k.c(0xF2E6D0).rel(-1.4f, -4.0f, 0.1f, 0.5f, 0.6f, 1.0f).rel(0.9f, -4.0f, 0.1f, 0.5f, 0.6f, 1.0f);
			k.c(Y).rel(-3.4f, 0.0f, -4.0f, 2.0f, 0.25f, 0.25f).rel(1.4f, 0.0f, -4.0f, 2.0f, 0.25f, 0.25f);
			k.c(GD).rel(-0.4f, -2.4f, -1.6f, 0.8f, 0.8f, 3.4f);
			k.g("f0", 0, -2f, 0).glow(0xFFB300).rel(-0.6f, -0.6f, -0.6f, 1.2f, 1.2f, 1.2f);
			k.glow(0xE53935).rel(-0.25f, -0.25f, -0.7f, 0.5f, 0.5f, 0.2f);
		}, FLY);

		// ============================================================ Jujutsu Kaisen: Göttlicher Hund
		pet("pet_divinedog", "Göttlicher Hund", "Jujutsu Kaisen", 1200, b -> {
			Kit k = new Kit(b, GX + 1f, GY, GZ);
			int W = 0xF2F4F8, G = 0xC9D2E0, DK = 0x22252E;
			k.g("l0", -1.7f, -4.0f, -3.2f).c(W).box(-2.5f, -4.0f, -4.0f, 1.6f, 4.0f, 1.6f);
			k.c(DK).box(-2.55f, -1.0f, -4.05f, 1.7f, 1.0f, 1.7f);
			k.g("l1", 1.7f, -4.0f, -3.2f).c(W).box(0.9f, -4.0f, -4.0f, 1.6f, 4.0f, 1.6f);
			k.c(DK).box(0.85f, -1.0f, -4.05f, 1.7f, 1.0f, 1.7f);
			k.g("l2", -1.7f, -4.0f, 2.8f).c(W).box(-2.5f, -4.0f, 2.0f, 1.6f, 4.0f, 1.6f);
			k.g("l3", 1.7f, -4.0f, 2.8f).c(W).box(0.9f, -4.0f, 2.0f, 1.6f, 4.0f, 1.6f);
			k.g("b", 0, 0, 0).c(W).box(-2.9f, -8.2f, -4.6f, 5.8f, 4.4f, 9.0f);
			k.c(G).box(-3.1f, -8.6f, -4.9f, 6.2f, 4.2f, 3.0f);
			k.c(DK).box(-3.0f, -8.4f, 0.6f, 6.0f, 0.6f, 0.8f).box(-3.0f, -8.4f, 2.2f, 6.0f, 0.6f, 0.8f);
			k.c(0x7C4DFF).box(-3.2f, -8.9f, -5.4f, 6.4f, 0.7f, 1.0f);
			k.g("t0", 0, -7.4f, 4.2f).rot(0.55f, 0, 0).c(W).rel(-1.1f, -1.1f, 0, 2.2f, 2.2f, 4.4f);
			k.c(DK).rel(-1.2f, -1.2f, 3.6f, 2.4f, 2.4f, 1.4f);
			k.g("h", 0, -8.2f, -4.4f).c(W).box(-3.0f, -13.2f, -8.4f, 6.0f, 5.4f, 5.0f);
			k.c(G).box(-1.6f, -10.8f, -10.6f, 3.2f, 2.6f, 2.4f);
			k.c(DK).box(-0.7f, -10.9f, -10.8f, 1.4f, 0.9f, 0.4f);
			k.c(W).pair(1.3f, -15.8f, -7.0f, 1.7f, 2.8f, 1.4f);
			k.c(DK).pair(1.4f, -16.0f, -7.1f, 1.5f, 1.0f, 1.6f);
			k.c(DK).pair(0.7f, -12.4f, -8.5f, 1.4f, 0.4f, 0.2f);
			k.glow(0x57E8FF).pair(0.9f, -12.0f, -8.55f, 1.0f, 0.6f, 0.15f);
			k.c(DK).box(-0.5f, -13.4f, -8.5f, 1.0f, 1.6f, 0.2f);
			sparks(k, -6f, 0x9B5CF0, 0x3A1E6A, 3);
		}, WALK);

		// ============================================================ Demon Slayer: Kasugai-Krähe
		pet("pet_crow", "Kasugai-Krähe", "Demon Slayer", 900, b -> {
			Kit k = new Kit(b, GX - 2f, FY - 4f, GZ);
			int K = 0x1C1C24, KL = 0x353545, Y = 0xF2B705;
			k.g("b", 0, 0, 0).c(K).box(-1.8f, -2.0f, -2.6f, 3.6f, 3.6f, 5.0f);
			k.c(KL).box(-1.2f, -0.4f, -2.8f, 2.4f, 1.8f, 0.4f);
			k.c(K).box(-1.4f, -1.2f, 2.2f, 2.8f, 0.8f, 3.0f).box(-1.0f, -1.0f, 4.8f, 2.0f, 0.6f, 1.2f);
			k.g("h", 0, -2.0f, -2.4f).c(K).box(-1.7f, -5.2f, -4.4f, 3.4f, 3.4f, 3.4f);
			k.c(Y).box(-0.6f, -3.6f, -6.4f, 1.2f, 1.0f, 2.2f);
			k.c(0xE09F00).box(-0.5f, -2.9f, -5.8f, 1.0f, 0.4f, 1.4f);
			k.c(0xFFFFFF).pair(1.2f, -4.6f, -3.6f, 0.6f, 0.8f, 0.8f);
			k.c(0x0A0A0A).pair(1.3f, -4.4f, -3.5f, 0.6f, 0.5f, 0.5f);
			k.c(0xD7263D).box(-1.75f, -2.2f, -4.0f, 3.5f, 0.4f, 3.0f);
			k.g("w0", -1.8f, -1.4f, 0).c(K).rel(-5.0f, -0.3f, -1.8f, 5.0f, 0.5f, 3.6f);
			k.c(KL).rel(-6.4f, -0.2f, -1.2f, 1.6f, 0.4f, 3.4f);
			k.g("w1", 1.8f, -1.4f, 0).c(K).rel(0f, -0.3f, -1.8f, 5.0f, 0.5f, 3.6f);
			k.c(KL).rel(4.8f, -0.2f, -1.2f, 1.6f, 0.4f, 3.4f);
			k.g("b", 0, 0, 0).c(0xE09F00).box(-1.0f, 1.6f, -0.6f, 0.6f, 1.2f, 0.6f).box(0.4f, 1.6f, -0.6f, 0.6f, 1.2f, 0.6f);
		}, FLY);

		// ============================================================ Hunter x Hunter: Fuchsbär
		pet("pet_foxbear", "Fuchsbär", "Hunter x Hunter", 900, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int BR = 0x8A5A32, BD = 0x5E3A1E, CR = 0xE9C9A0;
			k.g("l0", -1.6f, -2.6f, -2.0f).c(BD).box(-2.4f, -2.6f, -2.8f, 1.6f, 2.6f, 1.6f);
			k.g("l1", 1.6f, -2.6f, -2.0f).c(BD).box(0.8f, -2.6f, -2.8f, 1.6f, 2.6f, 1.6f);
			k.g("l2", -1.6f, -2.6f, 2.0f).c(BD).box(-2.4f, -2.6f, 1.2f, 1.6f, 2.6f, 1.6f);
			k.g("l3", 1.6f, -2.6f, 2.0f).c(BD).box(0.8f, -2.6f, 1.2f, 1.6f, 2.6f, 1.6f);
			k.g("b", 0, 0, 0).c(BR).box(-3.0f, -6.6f, -3.4f, 6.0f, 4.4f, 7.0f);
			k.c(CR).box(-2.0f, -4.4f, -3.6f, 4.0f, 2.0f, 2.6f);
			k.g("t0", 0, -5.4f, 3.4f).rot(0.4f, 0, 0).c(BR).rel(-1.6f, -1.6f, 0, 3.2f, 3.2f, 2.6f);
			k.c(CR).rel(-1.2f, -1.2f, 2.4f, 2.4f, 2.4f, 1.4f);
			k.g("h", 0, -6.2f, -3.0f).c(BR).box(-3.4f, -11.6f, -6.6f, 6.8f, 5.8f, 5.0f);
			k.c(CR).box(-2.0f, -8.4f, -7.8f, 4.0f, 2.4f, 1.4f);
			k.c(0x1A1008).box(-0.6f, -8.6f, -7.95f, 1.2f, 0.8f, 0.3f);
			k.c(BR).pair(1.8f, -14.0f, -5.0f, 2.4f, 2.6f, 1.2f);
			k.c(0xF2A98C).pair(2.3f, -13.4f, -5.1f, 1.4f, 1.6f, 0.2f);
			eyes(k, 0.8f, -10.6f, -6.75f, 1.6f, 1.6f, 0x3A2412);
			k.c(0x5E3A1E).pair(0.8f, -11.2f, -6.8f, 1.6f, 0.3f, 0.2f);
		}, WALK);

		// ============================================================ Himmlisch: Cherub
		pet("pet_cherub", "Mini-Engel", "Levora", 800, b -> {
			Kit k = new Kit(b, GX - 1f, FY - 3f, GZ);
			int SK = 0xF6D6B8, W = 0xFFFFFF, G = 0xFFD54F;
			k.g("b", 0, 0, 0).c(W).box(-1.8f, -1.0f, -1.4f, 3.6f, 3.8f, 2.8f);
			k.c(G).box(-1.9f, 0.6f, -1.5f, 3.8f, 0.5f, 3.0f);
			k.c(SK).box(-1.2f, 2.8f, -0.8f, 1.0f, 1.2f, 1.0f).box(0.2f, 2.8f, -0.8f, 1.0f, 1.2f, 1.0f);
			k.g("h", 0, -1.0f, 0).c(SK).box(-2.8f, -6.4f, -2.6f, 5.6f, 5.4f, 5.2f);
			k.c(G).box(-3.0f, -6.8f, -2.8f, 6.0f, 1.8f, 5.6f).box(-3.0f, -5.4f, 1.8f, 6.0f, 3.0f, 1.0f);
			k.c(G).box(-3.0f, -5.4f, -2.85f, 1.2f, 1.2f, 0.4f).box(1.4f, -5.6f, -2.85f, 1.6f, 1.0f, 0.4f);
			eyes(k, 0.5f, -4.2f, -2.75f, 1.4f, 1.6f, 0x4FA3FF);
			k.c(0xF7A8C0).pair(1.9f, -2.6f, -2.7f, 0.8f, 0.5f, 0.15f);
			k.c(0xD46A6A).box(-0.5f, -2.1f, -2.7f, 1.0f, 0.3f, 0.15f);
			k.g("r", 0, -8.2f, 0).glow(0xFFE27A);
			for (int i = 0; i < 12; i++) {
				float a = i * PI / 6f;
				k.rot(0, a, 0).rel(-0.55f, -0.25f, 2.0f, 1.1f, 0.5f, 0.5f);
			}
			k.g("w0", -1.6f, 0.4f, 1.4f).rot(0, 0.4f, 0).c(W).rel(-4.4f, -2.6f, 0, 4.4f, 2.6f, 0.5f);
			k.c(0xEEF2F8).rel(-3.6f, 0f, 0, 3.6f, 1.4f, 0.5f).rel(-2.4f, 1.4f, 0, 2.4f, 1.0f, 0.5f);
			k.g("w1", 1.6f, 0.4f, 1.4f).rot(0, -0.4f, 0).c(W).rel(0f, -2.6f, 0, 4.4f, 2.6f, 0.5f);
			k.c(0xEEF2F8).rel(0f, 0f, 0, 3.6f, 1.4f, 0.5f).rel(0f, 1.4f, 0, 2.4f, 1.0f, 0.5f);
		}, FLY);

		// ============================================================ Levora: Babydrache
		pet("pet_babydragon", "Babydrache", "Levora", 1300, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int R = 0xD83A3A, RD = 0x9E2222, Y = 0xF7C96A, H = 0xF2E6D0;
			k.g("l2", -1.6f, -3.0f, 1.4f).c(R).box(-2.6f, -3.0f, 0.2f, 2.0f, 3.0f, 2.4f);
			k.c(H).box(-2.6f, -0.5f, -0.2f, 2.0f, 0.5f, 0.6f);
			k.g("l3", 1.6f, -3.0f, 1.4f).c(R).box(0.6f, -3.0f, 0.2f, 2.0f, 3.0f, 2.4f);
			k.c(H).box(0.6f, -0.5f, -0.2f, 2.0f, 0.5f, 0.6f);
			k.g("b", 0, 0, 0).c(R).box(-2.6f, -7.6f, -2.2f, 5.2f, 5.0f, 4.4f);
			k.c(Y).box(-1.8f, -7.0f, -2.45f, 3.6f, 4.2f, 0.4f);
			k.c(RD);
			for (int i = 0; i < 3; i++) k.box(-0.4f, -8.2f + i * 0.2f, -1.0f + i * 1.4f, 0.8f, 0.8f, 0.8f);
			k.g("t0", 0, -3.2f, 2.0f).rot(0.9f, 0, 0).c(R).rel(-1.0f, -1.0f, 0, 2.0f, 2.0f, 3.0f);
			k.c(R).rel(-0.7f, -0.7f, 2.8f, 1.4f, 1.4f, 2.4f);
			k.c(RD).rel(-1.0f, -0.3f, 5.0f, 2.0f, 0.6f, 1.4f);
			k.g("w0", -2.4f, -7.0f, 1.2f).rot(0, 0.5f, 0).c(RD).rel(-4.6f, -3.0f, 0, 4.6f, 0.6f, 0.4f);
			k.c(0xF08080).rel(-4.4f, -2.4f, 0, 4.4f, 2.4f, 0.3f).rel(-3.0f, 0f, 0, 3.0f, 1.2f, 0.3f);
			k.g("w1", 2.4f, -7.0f, 1.2f).rot(0, -0.5f, 0).c(RD).rel(0f, -3.0f, 0, 4.6f, 0.6f, 0.4f);
			k.c(0xF08080).rel(0f, -2.4f, 0, 4.4f, 2.4f, 0.3f).rel(0f, 0f, 0, 3.0f, 1.2f, 0.3f);
			k.g("h", 0, -7.4f, -1.0f).c(R).box(-3.0f, -12.6f, -4.4f, 6.0f, 5.2f, 5.2f);
			k.c(R).box(-2.0f, -10.4f, -6.6f, 4.0f, 2.6f, 2.4f);
			k.c(Y).box(-1.8f, -8.4f, -6.7f, 3.6f, 0.6f, 2.4f);
			k.c(0x3A0A0A).box(-1.2f, -10.2f, -6.75f, 0.5f, 0.4f, 0.2f).box(0.7f, -10.2f, -6.75f, 0.5f, 0.4f, 0.2f);
			eyes(k, 0.6f, -12.0f, -4.55f, 1.6f, 1.8f, 0x2E9E4F);
			k.c(H).pair(1.4f, -14.6f, -1.6f, 0.9f, 2.4f, 0.9f);
			k.c(H).pair(1.7f, -15.4f, -1.0f, 0.6f, 1.0f, 0.6f);
		}, WALK);

		// ============================================================ Levora: Glückskatze
		pet("pet_cat", "Schwarze Katze", "Levora", 500, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int K = 0x22222A, KL = 0x34343F, R = 0xD7263D, G = 0xFFD23F;
			k.g("l0", -1.1f, -3.0f, -2.4f).c(K).box(-1.7f, -3.0f, -3.0f, 1.2f, 3.0f, 1.2f);
			k.g("l1", 1.1f, -3.0f, -2.4f).c(K).box(0.5f, -3.0f, -3.0f, 1.2f, 3.0f, 1.2f);
			k.g("l2", -1.1f, -3.0f, 2.2f).c(K).box(-1.7f, -3.0f, 1.6f, 1.2f, 3.0f, 1.2f);
			k.g("l3", 1.1f, -3.0f, 2.2f).c(K).box(0.5f, -3.0f, 1.6f, 1.2f, 3.0f, 1.2f);
			k.g("b", 0, 0, 0).c(K).box(-2.0f, -5.8f, -3.4f, 4.0f, 2.8f, 6.6f);
			k.g("t0", 0, -5.2f, 3.0f).rot(-0.6f, 0, 0).c(K).rel(-0.5f, -6.0f, -0.5f, 1.0f, 6.0f, 1.0f);
			k.c(KL).rel(-0.55f, -6.6f, -0.2f, 1.1f, 1.2f, 1.6f);
			k.g("h", 0, -5.4f, -3.2f).c(K).box(-2.6f, -9.6f, -6.4f, 5.2f, 4.4f, 4.0f);
			k.c(K).pair(1.0f, -11.0f, -5.2f, 1.6f, 1.6f, 1.0f).pair(1.4f, -11.8f, -5.2f, 0.8f, 0.9f, 1.0f);
			k.c(0xF7A8C0).pair(1.3f, -10.8f, -5.3f, 0.9f, 0.9f, 0.2f);
			k.glow(0xFFE04A).pair(0.6f, -8.6f, -6.55f, 1.3f, 1.1f, 0.2f);
			k.c(0x0A0A0A).pair(1.05f, -8.6f, -6.6f, 0.4f, 1.1f, 0.2f);
			k.c(0xF7A8C0).box(-0.35f, -7.0f, -6.55f, 0.7f, 0.4f, 0.2f);
			k.c(R).box(-2.1f, -6.2f, -4.6f, 4.2f, 0.7f, 2.4f);
			k.glow(G).cube(0f, -5.2f, -4.9f, 1.1f);
		}, WALK);

		// ============================================================ Attack on Titan: Mini-Titan
		pet("pet_titan", "Mini-Titan", "Attack on Titan", 1100, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int SK = 0xE0A890, SD = 0xB97A62, M = 0x6A2A22, HR = 0x3A2A1E;
			k.g("l0", -1.2f, -4.2f, 0).c(SK).box(-2.1f, -4.2f, -0.9f, 1.8f, 4.2f, 1.8f);
			k.c(SD).box(-2.2f, -0.6f, -1.2f, 2.0f, 0.6f, 2.2f);
			k.g("l1", 1.2f, -4.2f, 0).c(SK).box(0.3f, -4.2f, -0.9f, 1.8f, 4.2f, 1.8f);
			k.c(SD).box(0.2f, -0.6f, -1.2f, 2.0f, 0.6f, 2.2f);
			k.g("b", 0, 0, 0).c(SK).blob(0, -7.2f, 0, 2.9f, 3.4f, 2.2f, 6);
			k.c(SD).box(-0.4f, -9.0f, -2.2f, 0.8f, 0.3f, 0.2f).box(-1.8f, -7.6f, -2.2f, 1.4f, 0.3f, 0.2f).box(0.4f, -7.6f, -2.2f, 1.4f, 0.3f, 0.2f);
			k.g("w0", -2.8f, -9.4f, 0).c(SK).rel(-1.4f, -0.4f, -0.8f, 1.4f, 5.6f, 1.6f);
			k.g("w1", 2.8f, -9.4f, 0).c(SK).rel(0f, -0.4f, -0.8f, 1.4f, 5.6f, 1.6f);
			k.g("h", 0, -10.4f, 0).c(SK).blob(0, -14.0f, -0.2f, 3.6f, 3.6f, 3.4f, 7);
			k.c(HR).box(-3.5f, -17.8f, -2.6f, 7.0f, 1.4f, 5.6f).box(-3.6f, -17.0f, 0.8f, 7.2f, 3.0f, 2.2f);
			// riesiges Grinsen
			k.c(M).box(-2.8f, -12.8f, -3.55f, 5.6f, 1.4f, 0.3f);
			k.c(0xFFFFFF);
			for (int i = 0; i < 7; i++) k.box(-2.7f + i * 0.78f, -12.8f, -3.65f, 0.6f, 0.6f, 0.2f).box(-2.7f + i * 0.78f, -12.0f, -3.65f, 0.6f, 0.6f, 0.2f);
			k.c(0xFFFFFF).pair(0.8f, -15.2f, -3.55f, 1.3f, 1.1f, 0.2f);
			k.c(0x1A1A1A).pair(1.2f, -15.0f, -3.6f, 0.5f, 0.6f, 0.2f);
			k.c(SD).pair(3.4f, -14.8f, -0.8f, 0.6f, 1.6f, 1.2f);
			sparks(k, -16f, 0xFFFFFF, 0xDDE3EE, 3);
		}, WALK);

		// ============================================================ Bleach: Höllenfalter
		pet("pet_hellbutterfly", "Höllenfalter", "Bleach", 700, b -> {
			Kit k = new Kit(b, GX - 3f, FY - 4f, GZ);
			int K = 0x15151C, KL = 0x3A2A5A, P = 0xB45CFF;
			k.g("b", 0, 0, 0).c(K).box(-0.5f, -0.6f, -2.2f, 1.0f, 1.1f, 4.4f);
			k.g("h", 0, 0, -2.2f).c(K).box(-0.6f, -0.7f, -3.2f, 1.2f, 1.2f, 1.2f);
			k.c(K).box(-0.9f, -2.6f, -3.0f, 0.2f, 2.0f, 0.2f).box(0.7f, -2.6f, -3.0f, 0.2f, 2.0f, 0.2f);
			for (int s2 = 0; s2 < 2; s2++) {
				float sx = s2 == 0 ? -1f : 1f;
				k.g("v" + s2, sx * 0.4f, 0, 0).rot(0, -sx * 0.35f, 0);
				float o = s2 == 0 ? -1f : 0f;
				float m = s2 == 0 ? -1f : 1f;
				// oberer Flügellappen (senkrecht), unterer kleiner
				k.c(K).rel(o * 5.6f, -5.4f, -0.15f, 5.6f, 4.6f, 0.3f);
				k.c(K).rel(o * 4.4f + m * 0.6f * 0, -6.4f, -0.15f, 4.4f, 1.0f, 0.3f);
				k.c(KL).rel(o * 3.6f + (s2 == 0 ? -1.0f : 1.0f), -4.4f, -0.2f, 3.6f, 2.4f, 0.3f);
				k.c(K).rel(o * 4.0f, -0.9f, -0.15f, 4.0f, 3.4f, 0.3f);
				k.c(K).rel(o * 2.6f, 2.4f, -0.15f, 2.6f, 1.2f, 0.3f);
				k.glow(P).rel(o * 5.8f + (s2 == 0 ? 0 : 5.0f), -6.0f, -0.25f, 0.8f, 0.8f, 0.4f);
				k.glow(P).rel(o * 4.2f + (s2 == 0 ? 0 : 3.4f), 1.6f, -0.25f, 0.8f, 0.8f, 0.4f);
				k.glow(P).rel(o * 1.6f + (s2 == 0 ? 0 : 0.8f), -3.0f, -0.25f, 0.8f, 0.5f, 0.4f);
			}
		}, FLY);

		// ============================================================ Chainsaw Man: Kettensägen-Hund
		pet("pet_chainsawdog", "Kettensägen-Hund", "Chainsaw Man", 1400, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int O = 0xF27A1A, OD = 0xC75A0C, M = 0xB8BEC8, MT = 0xE8ECF4;
			k.g("l0", -1.4f, -2.0f, -1.6f).c(OD).box(-2.1f, -2.0f, -2.3f, 1.4f, 2.0f, 1.4f);
			k.g("l1", 1.4f, -2.0f, -1.6f).c(OD).box(0.7f, -2.0f, -2.3f, 1.4f, 2.0f, 1.4f);
			k.g("l2", -1.4f, -2.0f, 1.8f).c(OD).box(-2.1f, -2.0f, 1.1f, 1.4f, 2.0f, 1.4f);
			k.g("l3", 1.4f, -2.0f, 1.8f).c(OD).box(0.7f, -2.0f, 1.1f, 1.4f, 2.0f, 1.4f);
			k.g("b", 0, 0, 0).c(O).blob(0, -4.6f, 0.2f, 2.8f, 2.6f, 3.6f, 6);
			k.g("h", 0, -5.0f, -2.6f).c(O).blob(0, -8.4f, -3.4f, 3.0f, 2.8f, 2.6f, 6);
			k.c(0xFFFFFF).pair(1.0f, -8.8f, -5.55f, 1.2f, 1.2f, 0.2f);
			k.c(0x1A1A1A).pair(1.3f, -8.6f, -5.6f, 0.6f, 0.7f, 0.2f);
			k.c(0x1A1A1A).box(-0.5f, -7.4f, -5.6f, 1.0f, 0.6f, 0.2f);
			k.c(0xFF8FA8).box(-0.4f, -6.6f, -5.6f, 0.8f, 0.9f, 0.2f);
			k.c(OD).pair(2.2f, -10.4f, -3.6f, 1.2f, 1.6f, 1.2f);
			// Säge aus der Stirn
			k.c(0x7A808C).box(-0.8f, -11.6f, -4.6f, 1.6f, 1.2f, 1.6f);
			k.c(M).box(-0.4f, -16.2f, -4.2f, 0.8f, 4.8f, 1.4f);
			k.c(MT);
			for (int i = 0; i < 5; i++) k.box(-0.3f, -15.8f + i * 0.95f, -4.75f, 0.6f, 0.5f, 0.55f).box(-0.3f, -15.4f + i * 0.95f, -2.8f, 0.6f, 0.5f, 0.55f);
			// Starterkabel als Schwanz
			k.g("t0", 0, -4.8f, 3.6f).rot(-0.3f, 0, 0).c(0x2A2A30).rel(-0.2f, -0.2f, 0, 0.4f, 0.4f, 3.2f);
			k.c(0x2A2A30).rel(-1.0f, -0.4f, 3.0f, 2.0f, 0.8f, 0.6f);
		}, WALK);

		// ============================================================ Memes: Capybara (mit Orange auf dem Kopf)
		pet("pet_capybara", "Capybara", "Memes", 800, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int BR = 0x9A6A42, BD = 0x7A5032, DK = 0x2A1A10, OR = 0xFF9A1F;
			k.g("l0", -1.6f, -2.0f, -2.2f).c(BD).box(-2.3f, -2.0f, -2.9f, 1.4f, 2.0f, 1.4f);
			k.g("l1", 1.6f, -2.0f, -2.2f).c(BD).box(0.9f, -2.0f, -2.9f, 1.4f, 2.0f, 1.4f);
			k.g("l2", -1.6f, -2.0f, 2.2f).c(BD).box(-2.3f, -2.0f, 1.5f, 1.4f, 2.0f, 1.4f);
			k.g("l3", 1.6f, -2.0f, 2.2f).c(BD).box(0.9f, -2.0f, 1.5f, 1.4f, 2.0f, 1.4f);
			k.g("b", 0, 0, 0).c(BR).blob(0, -4.6f, 0.4f, 3.0f, 2.8f, 4.6f, 6);
			k.g("h", 0, -5.0f, -3.4f).c(BR).box(-2.4f, -9.6f, -7.6f, 4.8f, 4.2f, 4.8f);
			k.c(BD).box(-2.0f, -8.4f, -9.4f, 4.0f, 3.0f, 2.0f);
			k.c(DK).box(-1.2f, -8.2f, -9.5f, 0.5f, 0.6f, 0.2f).box(0.7f, -8.2f, -9.5f, 0.5f, 0.6f, 0.2f);
			// müde, zufriedene Augen
			k.c(DK).pair(1.0f, -8.8f, -7.7f, 1.2f, 0.3f, 0.2f);
			k.c(BD).pair(1.6f, -10.4f, -4.4f, 1.0f, 1.0f, 0.8f);
			// Orange auf dem Kopf
			k.c(OR).blob(0, -10.7f, -5.4f, 1.4f, 1.1f, 1.4f, 4);
			k.c(0x3FA34D).box(-0.2f, -12.2f, -5.6f, 0.4f, 0.5f, 0.4f).box(0.1f, -12.3f, -5.6f, 1.0f, 0.3f, 0.5f);
		}, WALK);

		// ============================================================ Memes: Doge
		pet("pet_doge", "Doge", "Memes", 900, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int T = 0xE0A050, TD = 0xC0843A, CR = 0xFBEBD0, DK = 0x2A1A10;
			k.g("l0", -1.4f, -3.0f, -2.2f).c(T).box(-2.1f, -3.0f, -2.9f, 1.4f, 3.0f, 1.4f);
			k.c(CR).box(-2.15f, -0.7f, -2.95f, 1.5f, 0.7f, 1.5f);
			k.g("l1", 1.4f, -3.0f, -2.2f).c(T).box(0.7f, -3.0f, -2.9f, 1.4f, 3.0f, 1.4f);
			k.c(CR).box(0.65f, -0.7f, -2.95f, 1.5f, 0.7f, 1.5f);
			k.g("l2", -1.4f, -3.0f, 2.0f).c(T).box(-2.1f, -3.0f, 1.3f, 1.4f, 3.0f, 1.4f);
			k.g("l3", 1.4f, -3.0f, 2.0f).c(T).box(0.7f, -3.0f, 1.3f, 1.4f, 3.0f, 1.4f);
			k.g("b", 0, 0, 0).c(T).blob(0, -5.0f, 0, 2.6f, 2.2f, 4.0f, 5);
			k.c(CR).box(-1.6f, -4.0f, -3.4f, 3.2f, 1.6f, 2.6f);
			// Ringelschwanz
			k.g("t0", 0, -6.2f, 3.4f).c(T).rel(-0.8f, -2.2f, -0.6f, 1.6f, 2.2f, 1.6f);
			k.c(CR).rel(-0.7f, -2.8f, -1.8f, 1.4f, 1.4f, 1.6f);
			k.g("h", 0, -6.0f, -3.4f).c(T).blob(0, -9.2f, -5.2f, 2.9f, 2.5f, 2.4f, 5);
			k.c(CR).box(-1.6f, -8.6f, -8.0f, 3.2f, 1.8f, 1.6f).box(-2.6f, -8.2f, -7.3f, 5.2f, 1.6f, 1.2f);
			k.c(DK).box(-0.5f, -8.8f, -8.1f, 1.0f, 0.6f, 0.2f);
			// spitze Ohren
			k.c(T).pair(1.0f, -12.8f, -5.6f, 1.6f, 1.8f, 1.0f).pair(1.3f, -13.4f, -5.6f, 0.9f, 0.7f, 1.0f);
			k.c(CR).pair(1.3f, -12.4f, -5.7f, 1.0f, 1.0f, 0.2f);
			// misstrauischer Seitenblick + Augenbrauenpunkte
			k.c(0xFFFFFF).pair(0.6f, -10.4f, -7.65f, 1.3f, 0.9f, 0.2f);
			k.c(DK).box(-1.9f, -10.3f, -7.7f, 0.5f, 0.7f, 0.2f).box(0.6f, -10.3f, -7.7f, 0.5f, 0.7f, 0.2f);
			k.c(CR).pair(0.9f, -11.4f, -7.4f, 0.6f, 0.4f, 0.2f);
		}, WALK);

		// ============================================================ Memes: Gummi-Ente
		pet("pet_duck", "Gummi-Ente", "Memes", 400, b -> {
			Kit k = new Kit(b, GX - 1f, FY - 1f, GZ);
			int Y = 0xFFD83A, YD = 0xF0B820, OR = 0xFF7A1A;
			k.g("k", 0, 0, 0).c(Y).blob(0, -1.6f, 0.4f, 3.0f, 2.2f, 3.6f, 5);
			k.c(YD).box(-2.4f, -2.6f, -0.6f, 0.4f, 1.6f, 3.0f).box(2.0f, -2.6f, -0.6f, 0.4f, 1.6f, 3.0f);
			k.c(Y).rel(-1.0f, -3.6f, 3.2f, 2.0f, 1.4f, 1.4f);
			k.g("h", 0, -3.4f, -1.4f).c(Y).blob(0, -5.6f, -1.6f, 2.0f, 2.0f, 2.0f, 5);
			k.c(OR).box(-1.2f, -5.2f, -4.4f, 2.4f, 0.7f, 1.4f).box(-1.0f, -4.6f, -4.2f, 2.0f, 0.5f, 1.1f);
			k.c(0x1A1A1A).pair(0.7f, -6.6f, -3.45f, 0.6f, 0.7f, 0.2f);
			k.c(0xFFFFFF).pair(0.95f, -6.6f, -3.5f, 0.25f, 0.25f, 0.2f);
		}, FLY);

		// ============================================================ Levora: Geistchen
		pet("pet_ghost", "Geistchen", "Levora", 600, b -> {
			Kit k = new Kit(b, GX - 2f, FY - 3f, GZ);
			int W = 0xF4F6FF;
			k.g("b", 0, 0, 0).glow(W).blob(0, -2.2f, 0, 3.0f, 3.2f, 2.8f, 6);
			k.glow(W).box(-2.9f, -1.0f, -2.0f, 5.8f, 2.0f, 4.0f);
			for (int i = 0; i < 4; i++) {
				k.g("t" + i, -2.2f + i * 1.45f, 1.0f, 0).glow(i % 2 == 0 ? W : 0xDCE2F4).rel(-0.65f, 0, -1.6f, 1.3f, 1.4f + (i % 2) * 0.5f, 3.2f);
			}
			k.g("h", 0, 0, 0).c(0x1A1A2A).pair(0.7f, -3.6f, -2.85f, 0.9f, 1.3f, 0.2f);
			k.c(0xFFFFFF).pair(1.1f, -3.5f, -2.9f, 0.35f, 0.35f, 0.2f);
			k.c(0x1A1A2A).box(-0.6f, -1.8f, -2.85f, 1.2f, 0.9f, 0.2f);
			k.c(0xFF6A8A).box(-0.4f, -1.3f, -2.9f, 0.8f, 0.6f, 0.2f);
			k.glow(0xFFB3C8).pair(1.8f, -2.4f, -2.8f, 0.8f, 0.5f, 0.2f);
		}, FLY);

		// ============================================================ Levora: Qualle
		pet("pet_jellyfish", "Leuchtqualle", "Levora", 900, b -> {
			Kit k = new Kit(b, GX - 2f, FY - 5f, GZ);
			int P = 0xFF8AD8, PL = 0xFFC6EE, PD = 0xC04AB0;
			k.g("b", 0, 0, 0).glow(P);
			for (int i = 0; i < 5; i++) {
				float yy = -3.0f + i * 0.7f;
				float r = 3.2f * (float) Math.sqrt(Math.max(0.15f, 1f - ((4 - i) / 4.6f) * ((4 - i) / 4.6f)));
				k.glow(i == 0 ? PL : P).box(-r, yy, -r * 0.72f, 2 * r, 0.72f, 2 * r * 0.72f).box(-r * 0.72f, yy, -r, 2 * r * 0.72f, 0.72f, 2 * r);
			}
			k.glow(PD).box(-3.3f, 0.5f, -2.4f, 6.6f, 0.4f, 4.8f).box(-2.4f, 0.5f, -3.3f, 4.8f, 0.4f, 6.6f);
			k.glow(0xFFFFFF).pair(0.8f, -1.4f, -3.3f, 0.6f, 0.8f, 0.2f);
			for (int i = 0; i < 6; i++) {
				float a = i * PI / 3f;
				float x = (float) Math.cos(a) * 1.9f, z = (float) Math.sin(a) * 1.9f;
				k.g("t" + i, x, 0.9f, z).glow(i % 2 == 0 ? P : PL);
				for (int l = 0; l < 4; l++) k.rel(-0.25f + (l % 2) * 0.2f, l * 1.3f, -0.25f, 0.5f, 1.35f, 0.5f);
			}
			sparks(k, -1f, 0xFFC6EE, 0x8AE8FF, 3);
		}, FLY);

		// ============================================================ KLM: Katze mit Bandana und Pixel-Brille (gratis)
		pet("pet_klm", "KLM-Katze", "KLM", 0, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int K = 0x1C1C22, KL = 0x2C2C36, R = 0xD3162B, RD = 0x8E0E1C;
			k.g("l0", -1.1f, -3.0f, -2.4f).c(K).box(-1.7f, -3.0f, -3.0f, 1.2f, 3.0f, 1.2f);
			k.g("l1", 1.1f, -3.0f, -2.4f).c(K).box(0.5f, -3.0f, -3.0f, 1.2f, 3.0f, 1.2f);
			k.g("l2", -1.1f, -3.0f, 2.2f).c(K).box(-1.7f, -3.0f, 1.6f, 1.2f, 3.0f, 1.2f);
			k.g("l3", 1.1f, -3.0f, 2.2f).c(K).box(0.5f, -3.0f, 1.6f, 1.2f, 3.0f, 1.2f);
			k.g("b", 0, 0, 0).c(K).blob(0, -4.4f, 0, 2.1f, 1.6f, 3.6f, 4);
			k.g("t0", 0, -5.2f, 3.0f).rot(-0.6f, 0, 0).c(K).rel(-0.5f, -6.0f, -0.5f, 1.0f, 6.0f, 1.0f);
			k.c(R).rel(-0.55f, -6.6f, -0.55f, 1.1f, 0.9f, 1.1f);
			k.g("h", 0, -5.4f, -3.2f).c(K).blob(0, -7.6f, -4.4f, 2.7f, 2.3f, 2.2f, 5);
			k.c(K).pair(1.0f, -11.0f, -5.0f, 1.6f, 1.6f, 1.0f).pair(1.4f, -11.8f, -5.0f, 0.8f, 0.9f, 1.0f);
			k.c(0xF7A8C0).pair(1.3f, -10.8f, -5.1f, 0.9f, 0.9f, 0.2f);
			// Bandana
			k.c(R).box(-2.8f, -9.6f, -6.75f, 5.6f, 1.1f, 4.8f);
			k.c(K).box(-1.8f, -9.3f, -6.8f, 0.4f, 0.4f, 0.1f).box(0.2f, -9.4f, -6.8f, 0.4f, 0.4f, 0.1f).box(1.6f, -9.2f, -6.8f, 0.4f, 0.4f, 0.1f);
			k.c(RD).box(-0.6f, -9.7f, -2.2f, 1.2f, 1.2f, 0.6f);
			// Pixel-Brille
			k.c(0x0A0A0C).box(-2.7f, -8.2f, -6.75f, 5.4f, 0.5f, 0.2f).box(-2.3f, -7.7f, -6.75f, 2.0f, 0.6f, 0.2f).box(0.3f, -7.7f, -6.75f, 2.0f, 0.6f, 0.2f);
			k.glow(0xFF2A3A).box(-2.0f, -7.6f, -6.8f, 0.4f, 0.4f, 0.1f).box(0.6f, -7.6f, -6.8f, 0.4f, 0.4f, 0.1f);
			k.c(0xF7A8C0).box(-0.35f, -6.6f, -6.75f, 0.7f, 0.4f, 0.2f);
			k.c(KL).box(-1.9f, -5.9f, -4.3f, 3.8f, 0.6f, 1.6f);
		}, WALK);


		// ============================================================ Winter: Pinguin
		pet("pet_penguin", "Pinguin", "Winter", 700, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int K = 0x1E2230, W = 0xF6F6F2, O = 0xFF9A1F, R = 0xD32F2F;
			k.g("l0", -1.1f, -0.8f, -0.4f).c(O).box(-1.9f, -0.8f, -1.8f, 1.6f, 0.8f, 2.2f);
			k.g("l1", 1.1f, -0.8f, -0.4f).c(O).box(0.3f, -0.8f, -1.8f, 1.6f, 0.8f, 2.2f);
			k.g("b", 0, 0, 0).c(K).blob(0, -4.6f, 0.2f, 3.0f, 3.8f, 2.8f, 7);
			k.c(W).blob(0, -4.2f, -0.9f, 2.2f, 3.0f, 2.0f, 6);
			k.g("w0", -2.8f, -6.4f, 0).c(K).rel(-0.7f, 0, -1.2f, 0.7f, 4.0f, 2.4f);
			k.g("w1", 2.8f, -6.4f, 0).c(K).rel(0, 0, -1.2f, 0.7f, 4.0f, 2.4f);
			k.g("h", 0, -7.6f, 0).c(K).blob(0, -10.0f, 0, 2.6f, 2.3f, 2.4f, 5);
			k.c(W).pair(0.4f, -11.0f, -2.35f, 1.4f, 1.8f, 0.3f);
			k.c(0x111118).pair(0.8f, -10.6f, -2.5f, 0.6f, 0.8f, 0.2f);
			k.c(W).pair(1.05f, -10.5f, -2.55f, 0.25f, 0.25f, 0.2f);
			k.c(O).box(-0.6f, -9.6f, -3.6f, 1.2f, 0.8f, 1.4f);
			// Schal
			k.g("b", 0, 0, 0).c(R).box(-2.5f, -8.0f, -2.4f, 5.0f, 0.9f, 4.8f);
			k.c(0xFFFFFF).box(-2.55f, -7.7f, -2.45f, 5.1f, 0.25f, 4.9f);
			k.g("t0", 1.6f, -7.4f, -2.2f).c(R).rel(-0.6f, 0, -0.3f, 1.2f, 2.6f, 0.4f);
		}, WALK);

		// ============================================================ Winter: Schneemann
		pet("pet_snowman", "Schneemann", "Winter", 600, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int W = 0xF8FBFF, WS = 0xDDE6F2, K = 0x1A1A22, O = 0xFF7A1A, R = 0x2E7D32, BR = 0x6B4423;
			k.g("b", 0, 0, 0).c(W).blob(0, -2.6f, 0, 3.4f, 2.6f, 3.4f, 6);
			k.c(W).blob(0, -6.8f, 0, 2.6f, 2.0f, 2.6f, 5);
			k.c(K).box(-0.4f, -7.6f, -2.75f, 0.8f, 0.8f, 0.3f).box(-0.4f, -6.0f, -2.75f, 0.8f, 0.8f, 0.3f).box(-0.4f, -3.6f, -3.5f, 0.8f, 0.8f, 0.3f);
			k.c(R).box(-2.3f, -8.8f, -2.3f, 4.6f, 0.9f, 4.6f);
			k.g("t0", 1.5f, -8.4f, -2.0f).c(R).rel(-0.5f, 0, -0.3f, 1.0f, 2.8f, 0.4f);
			k.g("w0", -2.4f, -7.0f, 0).rot(0, 0, 0.9f).c(BR).rel(-0.3f, -0.3f, -0.3f, 0.6f, 0.6f, 0.6f).rel(-3.6f, -0.25f, -0.25f, 3.6f, 0.5f, 0.5f);
			k.rel(-2.6f, -1.4f, -0.2f, 0.4f, 1.2f, 0.4f);
			k.g("w1", 2.4f, -7.0f, 0).rot(0, 0, -0.9f).c(BR).rel(0, -0.25f, -0.25f, 3.6f, 0.5f, 0.5f);
			k.rel(2.2f, -1.4f, -0.2f, 0.4f, 1.2f, 0.4f);
			k.g("h", 0, -8.8f, 0).c(W).blob(0, -10.6f, 0, 2.0f, 1.8f, 2.0f, 5);
			k.c(K).pair(0.5f, -11.3f, -1.95f, 0.6f, 0.6f, 0.2f);
			k.c(O).box(-0.35f, -10.7f, -3.8f, 0.7f, 0.7f, 2.0f);
			k.c(K);
			for (int i = 0; i < 5; i++) k.box(-1.3f + i * 0.55f, -9.7f + Math.abs(i - 2) * -0.15f, -1.9f, 0.35f, 0.35f, 0.2f);
			k.c(K).box(-1.8f, -12.6f, -1.8f, 3.6f, 0.4f, 3.6f).box(-1.2f, -14.8f, -1.2f, 2.4f, 2.4f, 2.4f);
			k.c(0xC62828).box(-1.25f, -13.0f, -1.25f, 2.5f, 0.45f, 2.5f);
		}, WALK);

		// ============================================================ Gamer: Mini-Roboter
		pet("pet_robot", "Mini-Roboter", "Gamer", 1100, b -> {
			Kit k = new Kit(b, GX - 1f, FY - 2f, GZ);
			int S = 0xC8D0DC, SD = 0x8C96A6, K = 0x161A22, C = 0x39E6FF, M = 0xFF2BD6;
			k.g("b", 0, 0, 0).c(S).box(-2.4f, -3.6f, -2.0f, 4.8f, 4.2f, 4.0f);
			k.c(SD).box(-2.5f, -1.0f, -2.1f, 5.0f, 0.6f, 4.2f);
			k.glow(C).box(-1.2f, -2.8f, -2.15f, 2.4f, 1.0f, 0.2f);
			k.glow(0x7CFF6A).box(-0.6f, -1.5f, -2.15f, 0.5f, 0.4f, 0.2f);
			k.glow(M).box(0.3f, -1.5f, -2.15f, 0.5f, 0.4f, 0.2f);
			// Düse
			k.c(SD).box(-1.2f, 0.6f, -1.2f, 2.4f, 0.8f, 2.4f);
			k.glow(0x6AD8FF).box(-0.8f, 1.4f, -0.8f, 1.6f, 0.8f, 1.6f);
			k.glow(0xFFFFFF).box(-0.4f, 2.2f, -0.4f, 0.8f, 0.6f, 0.8f);
			k.g("w0", -2.4f, -2.6f, 0).c(SD).rel(-1.6f, -0.4f, -0.4f, 1.6f, 0.8f, 0.8f).c(S).rel(-2.2f, -0.6f, -0.7f, 0.8f, 2.2f, 1.4f);
			k.g("w1", 2.4f, -2.6f, 0).c(SD).rel(0, -0.4f, -0.4f, 1.6f, 0.8f, 0.8f).c(S).rel(1.4f, -0.6f, -0.7f, 0.8f, 2.2f, 1.4f);
			k.g("h", 0, -3.6f, 0).c(S).box(-2.6f, -8.2f, -2.4f, 5.2f, 4.4f, 4.8f);
			k.c(K).box(-2.2f, -7.6f, -2.55f, 4.4f, 3.0f, 0.3f);
			k.glow(C).box(-1.7f, -7.0f, -2.65f, 1.2f, 1.4f, 0.2f).box(0.5f, -7.0f, -2.65f, 1.2f, 1.4f, 0.2f);
			k.glow(C).box(-1.0f, -5.3f, -2.65f, 2.0f, 0.35f, 0.2f);
			k.c(SD).box(-0.2f, -10.0f, -0.2f, 0.4f, 1.8f, 0.4f);
			k.glow(M).cube(0, -10.4f, 0, 0.9f);
			k.c(SD).pair(2.6f, -6.8f, -0.8f, 0.5f, 1.6f, 1.6f);
		}, FLY);

		// ============================================================ Gamer: Schleimi
		pet("pet_slime", "Schleimi", "Gamer", 450, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int G = 0x6FE06A, GD = 0x3FAE3C, GL = 0xB9FFB0, K = 0x1A3A1A;
			k.g("b", 0, 0, 0).c(GD).box(-2.4f, -4.4f, -2.4f, 4.8f, 4.4f, 4.8f);
			k.g("h", 0, 0, 0).glow(G).box(-3.2f, -6.4f, -3.2f, 6.4f, 6.4f, 6.4f);
			k.glow(GL).box(-2.8f, -6.2f, -3.3f, 1.4f, 1.0f, 0.2f);
			k.c(K).box(-2.0f, -4.6f, -3.35f, 1.2f, 1.2f, 0.2f).box(0.8f, -4.6f, -3.35f, 1.2f, 1.2f, 0.2f);
			k.c(K).box(-0.4f, -2.2f, -3.35f, 0.8f, 0.6f, 0.2f);
			k.c(0xFF8AB0).box(-2.6f, -3.0f, -3.33f, 0.9f, 0.5f, 0.2f).box(1.7f, -3.0f, -3.33f, 0.9f, 0.5f, 0.2f);
		}, WALK);

		// ============================================================ Natur: Axolotl
		pet("pet_axolotl", "Axolotl", "Levora", 750, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int P = 0xFFA6C9, PD = 0xE9789F, G = 0xFF5E9A, K = 0x1A1A22;
			k.g("l0", -1.6f, -1.2f, -1.8f).c(PD).box(-2.4f, -1.2f, -2.3f, 1.0f, 1.2f, 1.0f);
			k.g("l1", 1.6f, -1.2f, -1.8f).c(PD).box(1.4f, -1.2f, -2.3f, 1.0f, 1.2f, 1.0f);
			k.g("l2", -1.6f, -1.2f, 1.6f).c(PD).box(-2.4f, -1.2f, 1.1f, 1.0f, 1.2f, 1.0f);
			k.g("l3", 1.6f, -1.2f, 1.6f).c(PD).box(1.4f, -1.2f, 1.1f, 1.0f, 1.2f, 1.0f);
			k.g("b", 0, 0, 0).c(P).blob(0, -2.2f, 0.4f, 2.0f, 1.2f, 3.4f, 4);
			k.g("t0", 0, -2.2f, 3.6f).c(P).rel(-0.4f, -1.4f, 0, 0.8f, 2.6f, 4.0f);
			k.c(PD).rel(-0.25f, -1.9f, 0.6f, 0.5f, 0.6f, 3.2f);
			k.g("h", 0, -2.4f, -2.6f).c(P).box(-2.6f, -4.2f, -6.0f, 5.2f, 3.2f, 3.6f);
			// Kiemen-Fächer
			for (int s = -1; s <= 1; s += 2) {
				k.glow(G).box(s > 0 ? 2.6f : -3.4f, -5.2f, -4.4f, 0.8f, 0.8f, 0.6f);
				k.glow(G).box(s > 0 ? 2.6f : -3.6f, -4.2f, -4.6f, 1.0f, 0.6f, 0.6f);
				k.glow(G).box(s > 0 ? 2.6f : -3.4f, -3.2f, -4.4f, 0.8f, 0.6f, 0.6f);
			}
			k.c(K).pair(1.1f, -3.4f, -6.1f, 0.7f, 0.7f, 0.2f);
			k.c(PD).box(-1.0f, -1.9f, -6.1f, 2.0f, 0.3f, 0.2f);
		}, WALK);

		// ============================================================ Natur: Biene
		pet("pet_bee", "Hummel", "Levora", 550, b -> {
			Kit k = new Kit(b, GX - 2f, FY - 3f, GZ);
			int Y = 0xFFC928, K = 0x1E1A16, W = 0xE8F6FF;
			k.g("b", 0, 0, 0).c(Y).blob(0, -2.0f, 0.4f, 2.4f, 2.0f, 3.0f, 5);
			k.c(K).box(-2.45f, -3.2f, -0.2f, 4.9f, 2.6f, 0.8f).box(-2.2f, -3.0f, 1.6f, 4.4f, 2.2f, 0.7f);
			k.c(K).box(-0.3f, -2.3f, 3.3f, 0.6f, 0.6f, 0.9f);
			k.g("w0", -1.0f, -4.0f, 0.4f).glow(W).rel(-3.0f, -0.2f, -1.2f, 3.0f, 0.3f, 2.4f);
			k.g("w1", 1.0f, -4.0f, 0.4f).glow(W).rel(0, -0.2f, -1.2f, 3.0f, 0.3f, 2.4f);
			k.g("h", 0, -2.0f, -2.4f).c(K).blob(0, -2.2f, -3.4f, 1.8f, 1.6f, 1.4f, 4);
			k.c(0xFFFFFF).pair(0.5f, -3.0f, -4.75f, 0.7f, 0.8f, 0.2f);
			k.c(0x111111).pair(0.7f, -2.8f, -4.85f, 0.35f, 0.45f, 0.1f);
			k.c(K).pair(0.6f, -5.4f, -3.6f, 0.3f, 1.8f, 0.3f);
			k.c(Y).pair(0.5f, -5.8f, -3.7f, 0.5f, 0.5f, 0.5f);
			k.c(0xFF8AA8).pair(1.0f, -1.9f, -4.7f, 0.6f, 0.35f, 0.1f);
		}, FLY);

		// ============================================================ Natur: Eule
		pet("pet_owl", "Schneeeule", "Winter", 900, b -> {
			Kit k = new Kit(b, GX - 1f, FY - 2f, GZ);
			int W = 0xF4F4F0, G = 0xC8C8C4, K = 0x22201C, Y = 0xFFC928, O = 0xE89A2A;
			k.g("b", 0, 0, 0).c(W).blob(0, -3.4f, 0, 2.8f, 3.4f, 2.4f, 6);
			k.c(G);
			for (int i = 0; i < 4; i++) k.box(-1.6f + (i % 2) * 1.6f, -3.6f + i * 1.0f, -2.45f, 0.6f, 0.3f, 0.2f);
			k.g("w0", -2.6f, -5.0f, 0).c(W).rel(-0.8f, 0, -1.6f, 0.8f, 4.4f, 3.2f).c(G).rel(-0.85f, 3.0f, -1.6f, 0.9f, 0.4f, 3.2f);
			k.g("w1", 2.6f, -5.0f, 0).c(W).rel(0, 0, -1.6f, 0.8f, 4.4f, 3.2f).c(G).rel(-0.05f, 3.0f, -1.6f, 0.9f, 0.4f, 3.2f);
			k.g("b", 0, 0, 0).c(O).box(-1.4f, -0.2f, -1.4f, 1.0f, 0.6f, 1.2f).box(0.4f, -0.2f, -1.4f, 1.0f, 0.6f, 1.2f);
			k.g("h", 0, -6.4f, 0).c(W).blob(0, -8.6f, 0, 2.6f, 2.2f, 2.3f, 5);
			k.c(W).pair(1.4f, -11.4f, -0.6f, 1.0f, 1.2f, 1.0f);
			k.glow(Y).pair(0.4f, -9.6f, -2.35f, 1.6f, 1.6f, 0.3f);
			k.c(K).pair(0.85f, -9.15f, -2.5f, 0.7f, 0.7f, 0.2f);
			k.c(0xFFFFFF).pair(1.05f, -9.05f, -2.55f, 0.25f, 0.25f, 0.1f);
			k.c(K).box(-0.35f, -8.0f, -2.6f, 0.7f, 0.9f, 0.4f);
		}, FLY);

		// ============================================================ Memes: Winkekatze
		pet("pet_luckycat", "Winkekatze", "Memes", 800, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int W = 0xFBF8F2, R = 0xD32F2F, G = 0xFFC93C, K = 0x1A1A22, P = 0xFF9AB8;
			k.g("b", 0, 0, 0).c(W).blob(0, -3.0f, 0, 3.0f, 3.0f, 2.6f, 6);
			k.c(G).box(-1.6f, -2.8f, -2.75f, 3.2f, 2.2f, 0.3f);
			k.c(K).box(-1.0f, -2.2f, -2.85f, 2.0f, 1.0f, 0.1f);
			k.c(R).box(-2.6f, -5.4f, -2.2f, 5.2f, 0.7f, 4.4f);
			k.glow(G).cube(0, -4.8f, -2.4f, 1.0f);
			k.c(W).box(-2.8f, -1.0f, -2.6f, 1.4f, 1.0f, 1.6f);
			// winkende Pfote
			k.g("w0", 2.6f, -4.6f, -0.4f).c(W).rel(-0.6f, -4.0f, -0.8f, 1.6f, 4.4f, 1.6f);
			k.c(P).rel(-0.4f, -3.9f, -0.85f, 1.2f, 1.0f, 0.1f);
			k.g("h", 0, -6.0f, 0).c(W).blob(0, -8.6f, -0.2f, 3.2f, 2.6f, 2.6f, 5);
			k.c(W).pair(1.4f, -12.2f, -0.8f, 1.6f, 1.6f, 1.0f);
			k.c(P).pair(1.7f, -11.8f, -0.9f, 1.0f, 1.0f, 0.2f);
			k.c(K).pair(0.6f, -9.0f, -2.85f, 1.4f, 0.4f, 0.2f);
			k.c(P).box(-0.4f, -8.0f, -2.9f, 0.8f, 0.5f, 0.2f);
			k.c(K).pair(1.8f, -8.0f, -2.75f, 1.6f, 0.2f, 0.2f).pair(1.8f, -7.4f, -2.75f, 1.6f, 0.2f, 0.2f);
			k.c(R).pair(2.2f, -10.4f, -2.5f, 0.6f, 0.6f, 0.2f);
		}, WALK);

		// ============================================================ Weltraum: Mini-UFO
		pet("pet_ufo", "Mini-UFO", "Weltraum", 1000, b -> {
			Kit k = new Kit(b, GX - 2f, FY - 4f, GZ);
			int S = 0xB9C2CF, SD = 0x7E8796, G = 0x8CFFB0, L = 0x6AE3FF, A = 0x6FD86A;
			k.g("r", 0, 0, 0).c(S);
			for (int i = 0; i < 6; i++) {
				float zz = -4.0f + i * 1.35f + 0.6f;
				float half = (float) Math.sqrt(Math.max(0f, 16.8f - zz * zz));
				k.box(-half, -0.6f, -4.1f + i * 1.37f, 2f * half, 1.0f, 1.37f);
			}
			k.c(SD).blob(0, 0.9f, 0, 2.6f, 0.7f, 2.6f, 2);
			k.glow(L);
			for (int i = 0; i < 6; i++) {
				float a = i * 2f * PI / 6f;
				k.cube((float) Math.sin(a) * 3.6f, -0.1f, (float) Math.cos(a) * 3.6f, 0.7f);
			}
			k.g("h", 0, 0, 0).glow(G).blob(0, -2.0f, 0, 2.0f, 1.6f, 2.0f, 4);
			// kleiner Alien in der Kuppel
			k.c(A).blob(0, -2.2f, -0.2f, 0.9f, 0.8f, 0.8f, 3);
			k.c(0x111118).pair(0.15f, -2.4f, -1.0f, 0.4f, 0.5f, 0.1f);
			k.g("b", 0, 0, 0).glow(0xC8FFD8).box(-1.4f, 1.6f, -1.4f, 2.8f, 0.3f, 2.8f);
		}, FLY);

		// ============================================================ Anime: Panda
		pet("pet_panda", "Kung-Fu-Panda", "Anime", 950, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int W = 0xF6F6F2, K = 0x1C1C20, R = 0xD32F2F;
			k.g("l0", -1.6f, -2.6f, -2.2f).c(K).box(-2.6f, -2.6f, -3.0f, 2.0f, 2.6f, 2.0f);
			k.g("l1", 1.6f, -2.6f, -2.2f).c(K).box(0.6f, -2.6f, -3.0f, 2.0f, 2.6f, 2.0f);
			k.g("l2", -1.6f, -2.6f, 2.2f).c(K).box(-2.6f, -2.6f, 1.4f, 2.0f, 2.6f, 2.0f);
			k.g("l3", 1.6f, -2.6f, 2.2f).c(K).box(0.6f, -2.6f, 1.4f, 2.0f, 2.6f, 2.0f);
			k.g("b", 0, 0, 0).c(W).blob(0, -5.0f, 0, 3.2f, 2.8f, 4.2f, 6);
			k.c(K).box(-3.3f, -6.4f, -2.6f, 6.6f, 2.6f, 2.2f);
			k.c(R).box(-3.35f, -5.0f, -0.4f, 6.7f, 0.7f, 2.0f);
			k.g("t0", 0, -6.0f, 3.8f).c(K).rel(-0.6f, -0.6f, 0, 1.2f, 1.2f, 1.0f);
			k.g("h", 0, -6.4f, -3.4f).c(W).blob(0, -9.2f, -5.0f, 3.2f, 2.8f, 2.6f, 5);
			k.c(K).pair(1.8f, -13.0f, -5.2f, 1.6f, 1.6f, 1.0f);
			k.c(K).pair(0.6f, -10.2f, -7.65f, 1.6f, 1.8f, 0.3f);
			k.c(0xFFFFFF).pair(1.0f, -9.8f, -7.8f, 0.6f, 0.6f, 0.2f);
			k.c(0x111111).pair(1.15f, -9.6f, -7.9f, 0.3f, 0.35f, 0.1f);
			k.c(W).box(-1.4f, -8.4f, -7.9f, 2.8f, 1.6f, 0.6f);
			k.c(K).box(-0.5f, -8.3f, -8.55f, 1.0f, 0.6f, 0.2f);
			k.c(R).box(-3.3f, -11.0f, -7.0f, 6.6f, 0.6f, 4.0f);
			k.g("t1", 2.6f, -10.7f, -3.2f).c(R).rel(0, -0.3f, 0, 0.4f, 0.6f, 2.8f);
		}, WALK);

		// ============================================================ Natur: Frosch
		pet("pet_frog", "Frosch", "Memes", 400, b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int G = 0x5BBE4A, GD = 0x3F8F33, Y = 0xF4F0B0, K = 0x14141A;
			k.g("l0", -2.0f, -1.0f, 1.0f).c(GD).box(-3.6f, -1.0f, -0.6f, 2.0f, 1.0f, 3.2f);
			k.g("l1", 2.0f, -1.0f, 1.0f).c(GD).box(1.6f, -1.0f, -0.6f, 2.0f, 1.0f, 3.2f);
			k.g("b", 0, 0, 0).c(G).blob(0, -2.6f, 0.4f, 3.0f, 2.2f, 3.0f, 5);
			k.c(Y).box(-2.0f, -2.4f, -2.4f, 4.0f, 2.2f, 0.4f);
			k.c(GD).box(-2.2f, -1.0f, -2.6f, 1.0f, 1.0f, 1.0f).box(1.2f, -1.0f, -2.6f, 1.0f, 1.0f, 1.0f);
			k.g("h", 0, -3.6f, -1.6f).c(G);
			for (int s = -1; s <= 1; s += 2) {
				k.c(G).blob(s * 1.8f, -5.6f, -1.4f, 1.3f, 1.2f, 1.2f, 3);
				k.c(0xFFFFFF).box(s * 1.8f - 0.8f, -6.4f, -2.65f, 1.6f, 1.4f, 0.2f);
				k.c(K).box(s * 1.8f - 0.4f, -5.9f, -2.75f, 0.8f, 0.5f, 0.2f);
			}
			k.c(K).box(-1.8f, -3.9f, -2.75f, 3.6f, 0.3f, 0.2f);
			k.c(0xFF8AA8).box(-2.8f, -4.2f, -2.5f, 0.8f, 0.4f, 0.2f).box(2.0f, -4.2f, -2.5f, 0.8f, 0.4f, 0.2f);
		}, WALK);

		// ============================================================ Anime: Mini-Drache (Eis)
		pet("pet_icedragon", "Eisdrache", "Winter", 1400, b -> {
			Kit k = new Kit(b, GX - 2f, FY - 2f, GZ);
			int I = 0x9EE6FF, ID = 0x4FB6F0, W = 0xEFFCFF, K = 0x0E2A44;
			k.g("b", 0, 0, 0).c(I).blob(0, -2.2f, 0.4f, 2.0f, 1.8f, 3.0f, 5);
			k.c(W).box(-1.2f, -1.6f, -2.0f, 2.4f, 1.4f, 3.0f);
			k.g("w0", -1.6f, -3.6f, 0.4f).c(ID).rel(-4.4f, -0.2f, -1.4f, 4.4f, 0.3f, 2.8f).glow(W).rel(-4.6f, -0.1f, -1.6f, 1.4f, 0.3f, 0.6f);
			k.g("w1", 1.6f, -3.6f, 0.4f).c(ID).rel(0, -0.2f, -1.4f, 4.4f, 0.3f, 2.8f).glow(W).rel(3.2f, -0.1f, -1.6f, 1.4f, 0.3f, 0.6f);
			k.g("t0", 0, -2.0f, 3.2f).c(I).rel(-0.6f, -0.6f, 0, 1.2f, 1.2f, 2.4f);
			k.g("t1", 0, -2.0f, 5.4f).c(I).rel(-0.45f, -0.45f, 0, 0.9f, 0.9f, 2.0f).glow(W).rel(-0.7f, -0.7f, 1.8f, 1.4f, 1.4f, 0.6f);
			k.g("h", 0, -3.0f, -2.2f).c(I).blob(0, -4.6f, -3.6f, 1.9f, 1.6f, 1.8f, 4);
			k.c(I).box(-1.1f, -4.2f, -6.2f, 2.2f, 1.2f, 1.6f);
			k.c(K).box(-0.8f, -3.8f, -6.3f, 0.4f, 0.3f, 0.2f).box(0.4f, -3.8f, -6.3f, 0.4f, 0.3f, 0.2f);
			k.glow(0x6AF0FF).pair(0.6f, -5.4f, -5.25f, 0.8f, 0.6f, 0.2f);
			k.glow(W).pair(0.9f, -7.2f, -3.0f, 0.5f, 1.6f, 0.5f);
		}, FLY);
	}

	private Pets() {
	}
}
