package de.levoraweb.cosmetics.cosmetic;

import java.util.function.Consumer;

/**
 * Begleiter als echte 3D-Voxel-Modelle (statt flacher Sprites): Beine laufen im Takt, Köpfe nicken
 * und schauen, Schwänze wedeln, Flügel schlagen. Gruppen werden über den ersten Buchstaben des Tags
 * gesteuert:
 * b = Körper (hüpft), h = Kopf, l0..l3 = Beine (VL, VR, HL, HR), t* = Schwänze, w0/w1 = Flügel/Arme,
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
	}

	private Pets() {
	}
}
