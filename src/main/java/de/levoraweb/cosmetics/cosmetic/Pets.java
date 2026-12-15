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

	private static final Cosmetic.Anim FLY = anim(true);

	private static void reg(Consumer<Cosmetic> out, String id, String name, Consumer<PieceBuilder> d, Cosmetic.Anim a) {
		out.accept(new Cosmetic(id, name, Slot.PET, Attach.ROOT, d, a));
	}

	/** Laufender Begleiter: Boden bei y=24, links neben dem Spieler. */
	private static final float GX = 13f, GY = 24f, GZ = -1f;
	/** Schwebender Begleiter: auf Schulterhöhe. */
	private static final float FY = 6f;

	private static void sparks(Kit k, float cy, int c1, int c2, int n) {
		for (int i = 0; i < n; i++) {
			k.g("f" + i, 0, cy, 0).glow(i % 2 == 0 ? c1 : c2);
			k.rel(-0.4f, -0.4f, -0.4f, 0.8f, 0.8f, 0.8f);
		}
	}

	static void register(Consumer<Cosmetic> out) {
		// ============================================================ Hunter x Hunter
		reg(out, "pet_hxh_frog", "Hunter x Hunter: Nen-Frosch", b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int G = 0x5BC24E, D = 0x2E7A28, L = 0xD6F2AC;
			k.g("l0", -2.2f, -1.6f, -2.4f).c(D).box(-2.9f, -1.6f, -3.2f, 1.4f, 1.6f, 1.4f);
			k.g("l1", 2.2f, -1.6f, -2.4f).c(D).box(1.5f, -1.6f, -3.2f, 1.4f, 1.6f, 1.4f);
			k.g("l2", -3f, -2.2f, 1f).c(G).box(-4.4f, -2.6f, -0.2f, 2.2f, 2.6f, 3.6f);
			k.c(D).box(-4.6f, -0.6f, -1.2f, 2.4f, 0.6f, 2.0f);
			k.g("l3", 3f, -2.2f, 1f).c(G).box(2.2f, -2.6f, -0.2f, 2.2f, 2.6f, 3.6f);
			k.c(D).box(2.2f, -0.6f, -1.2f, 2.4f, 0.6f, 2.0f);
			k.g("b", 0, 0, 0).c(G).box(-3.4f, -4.6f, -2.8f, 6.8f, 3.8f, 6f);
			k.c(L).box(-2.6f, -3.8f, -3.0f, 5.2f, 2.8f, 0.4f);
			k.g("h", 0, -4.6f, -1f).c(G).box(-3.6f, -7.4f, -3.6f, 7.2f, 2.9f, 5.2f);
			k.c(0xFFFFFF).pair(1.1f, -9.2f, -2.8f, 2.4f, 2.2f, 2.4f);
			k.c(0x1E3A1E).pair(1.5f, -8.6f, -3.05f, 1.4f, 1.4f, 0.3f);
			k.c(0xFFFFFF).pair(2.2f, -8.6f, -3.15f, 0.5f, 0.5f, 0.2f);
			k.c(D).box(-2.4f, -5.2f, -3.75f, 4.8f, 0.35f, 0.2f);
			k.c(0xF7A8C0).pair(2.4f, -6.4f, -3.7f, 1.0f, 0.6f, 0.15f);
			sparks(k, -5f, 0xFFD858, 0xFFFCE8, 3);
		}, anim(false));

		reg(out, "pet_hxh_thundercat", "Hunter x Hunter: Blitz-Katze", b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int W = 0xEEF1F7, S = 0xB8C2D4, BL = 0x57B8FF;
			k.g("l0", -1.4f, -3.4f, -2.8f).c(W).box(-2.0f, -3.4f, -3.4f, 1.3f, 3.4f, 1.3f);
			k.g("l1", 1.4f, -3.4f, -2.8f).c(W).box(0.7f, -3.4f, -3.4f, 1.3f, 3.4f, 1.3f);
			k.g("l2", -1.4f, -3.4f, 2.2f).c(W).box(-2.0f, -3.4f, 1.6f, 1.3f, 3.4f, 1.3f);
			k.g("l3", 1.4f, -3.4f, 2.2f).c(W).box(0.7f, -3.4f, 1.6f, 1.3f, 3.4f, 1.3f);
			k.g("b", 0, 0, 0).c(W).box(-2.4f, -6.4f, -3.8f, 4.8f, 3.2f, 7.2f);
			k.c(S).box(-2.5f, -6.5f, -1.0f, 5.0f, 0.6f, 0.8f).box(-2.5f, -6.5f, 1.2f, 5.0f, 0.6f, 0.8f);
			k.g("t0", 0, -5.8f, 3.3f).rot(0.9f, 0, 0).c(W).rel(-0.5f, -0.5f, 0, 1f, 1f, 5.5f);
			k.c(BL).rel(-0.55f, -0.55f, 4.6f, 1.1f, 1.1f, 1f);
			k.g("h", 0, -6f, -3.6f).c(W).box(-2.8f, -10f, -6.8f, 5.6f, 4.6f, 4.2f);
			k.c(W).pair(1.2f, -11.6f, -5.6f, 1.6f, 1.8f, 1.2f);
			k.c(0xF7A8C0).pair(1.5f, -11.1f, -5.75f, 0.9f, 1.1f, 0.2f);
			k.glow(BL).pair(0.7f, -8.9f, -6.95f, 1.4f, 1.3f, 0.2f);
			k.c(0x10243A).pair(1.0f, -8.9f, -7.0f, 0.5f, 1.3f, 0.15f);
			k.c(0xF7A8C0).box(-0.4f, -7.4f, -7.0f, 0.8f, 0.5f, 0.2f);
			k.c(S).pair(2.8f, -7.4f, -6.0f, 2.0f, 0.2f, 0.2f);
			sparks(k, -6f, 0x57E8FF, 0xEAF6FF, 3);
		}, anim(false));

		// ============================================================ Jujutsu Kaisen
		reg(out, "pet_jjk_divinedog", "Jujutsu Kaisen: Göttlicher Hund", b -> {
			Kit k = new Kit(b, GX + 1f, GY, GZ);
			int W = 0xF2F4F8, G = 0xC9D2E0, DK = 0x2A2D38;
			k.g("l0", -1.7f, -4.2f, -3.4f).c(W).box(-2.5f, -4.2f, -4.2f, 1.6f, 4.2f, 1.6f);
			k.g("l1", 1.7f, -4.2f, -3.4f).c(W).box(0.9f, -4.2f, -4.2f, 1.6f, 4.2f, 1.6f);
			k.g("l2", -1.7f, -4.2f, 3f).c(W).box(-2.5f, -4.2f, 2.2f, 1.6f, 4.2f, 1.6f);
			k.g("l3", 1.7f, -4.2f, 3f).c(W).box(0.9f, -4.2f, 2.2f, 1.6f, 4.2f, 1.6f);
			k.g("b", 0, 0, 0).c(W).box(-2.9f, -8.4f, -4.8f, 5.8f, 4.4f, 9.2f);
			k.c(G).box(-3.0f, -8.6f, -5.0f, 6.0f, 3.4f, 2.4f);
			k.c(DK).box(-3.0f, -8.6f, 0.5f, 6.0f, 0.6f, 3.0f);
			k.g("t0", 0, -7.6f, 4.3f).rot(0.5f, 0, 0).c(W).rel(-1.1f, -1.1f, 0, 2.2f, 2.2f, 5f);
			k.c(DK).rel(-1.2f, -1.2f, 4f, 2.4f, 2.4f, 1.3f);
			k.g("h", 0, -8.4f, -4.6f).c(W).box(-3f, -13.2f, -8.6f, 6f, 5.4f, 5f);
			k.c(G).box(-1.6f, -10.8f, -10.8f, 3.2f, 2.6f, 2.4f);
			k.c(DK).box(-0.7f, -10.9f, -11.0f, 1.4f, 0.9f, 0.4f);
			k.c(W).pair(1.4f, -15.6f, -7.2f, 1.6f, 2.6f, 1.4f);
			k.c(DK).pair(1.5f, -15.8f, -7.3f, 1.4f, 0.9f, 1.6f);
			k.c(0x1E2430).pair(0.8f, -12.2f, -8.75f, 1.2f, 0.9f, 0.2f);
			k.glow(0x57E8FF).pair(1.2f, -12.2f, -8.8f, 0.5f, 0.4f, 0.15f);
			k.c(DK).cube(0f, -13.4f, -8.7f, 1.0f);
			k.c(0xC8102E).box(-3.1f, -8.9f, -6.2f, 6.2f, 0.7f, 3.2f);
			sparks(k, -6f, 0x9B5CF0, 0x3A1E6A, 3);
		}, anim(false));

		reg(out, "pet_jjk_curse", "Jujutsu Kaisen: Fluchgeist", b -> {
			Kit k = new Kit(b, GX, FY, GZ);
			int P = 0x6B4E9A, PD = 0x463166;
			k.g("b", 0, 0, 0).c(P).box(-3f, -3.4f, -3f, 6f, 6f, 6f);
			k.c(PD).box(-3.4f, -2f, -2.4f, 6.8f, 4f, 4.8f).box(-2.4f, 2.6f, -2.4f, 4.8f, 1.6f, 4.8f);
			k.c(PD).box(-2f, 4.2f, -1.2f, 1f, 1.6f, 1f).box(0.6f, 4.2f, 0.4f, 1f, 2.2f, 1f).box(-0.6f, 4.2f, -2f, 0.9f, 1.2f, 0.9f);
			k.c(0x1A1024).pair(1.2f, -5.2f, -1f, 1.0f, 2f, 1.0f);
			k.c(0x1A1024).box(-1.8f, 0.8f, -3.15f, 3.6f, 1.1f, 0.3f);
			k.c(0xF2F2E8).box(-1.5f, 0.8f, -3.25f, 0.6f, 0.6f, 0.2f).box(-0.3f, 0.8f, -3.25f, 0.6f, 0.6f, 0.2f).box(0.9f, 0.8f, -3.25f, 0.6f, 0.6f, 0.2f);
			k.g("h", 0, -1f, -3f).c(0xFFFFFF).box(-1.9f, -2.9f, -3.4f, 3.8f, 3.4f, 0.5f);
			k.glow(0xFFD23F).box(-1.1f, -2.2f, -3.6f, 2.2f, 2.2f, 0.3f);
			k.c(0x120A18).box(-0.25f, -2.1f, -3.7f, 0.5f, 2.0f, 0.2f);
			k.g("w0", -3f, 0f, 0f).c(PD).rel(-2.4f, -0.6f, -0.6f, 2.4f, 1.2f, 1.2f);
			k.g("w1", 3f, 0f, 0f).c(PD).rel(0f, -0.6f, -0.6f, 2.4f, 1.2f, 1.2f);
			sparks(k, 0f, 0x4F8CFF, 0x1A1A3A, 3);
		}, anim(true));

		// ============================================================ One Piece
		reg(out, "pet_op_reindeer", "One Piece: Rentier-Doktor", b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int BR = 0xA8703C, LT = 0xE3B57C, PK = 0xF26FA0, DK = 0x4A2E14;
			k.g("l0", -1f, -2.8f, 0).c(BR).box(-1.8f, -2.8f, -0.7f, 1.5f, 2.2f, 1.4f);
			k.c(DK).box(-1.9f, -0.6f, -0.9f, 1.7f, 0.6f, 1.7f);
			k.g("l1", 1f, -2.8f, 0).c(BR).box(0.3f, -2.8f, -0.7f, 1.5f, 2.2f, 1.4f);
			k.c(DK).box(0.2f, -0.6f, -0.9f, 1.7f, 0.6f, 1.7f);
			k.g("b", 0, 0, 0).c(0x3E6ED8).box(-2.1f, -3.9f, -1.5f, 4.2f, 1.4f, 3.0f);
			k.c(BR).box(-2f, -6.6f, -1.4f, 4f, 2.8f, 2.8f);
			k.c(LT).box(-1.2f, -6.2f, -1.55f, 2.4f, 2f, 0.3f);
			k.g("w0", -2f, -6.2f, 0).c(BR).rel(-1.2f, -0.4f, -0.6f, 1.2f, 2.4f, 1.2f);
			k.c(DK).rel(-1.3f, 1.8f, -0.7f, 1.4f, 0.7f, 1.4f);
			k.g("w1", 2f, -6.2f, 0).c(BR).rel(0f, -0.4f, -0.6f, 1.2f, 2.4f, 1.2f);
			k.c(DK).rel(-0.1f, 1.8f, -0.7f, 1.4f, 0.7f, 1.4f);
			k.g("h", 0, -6.6f, 0).c(BR).box(-3f, -11.6f, -2.6f, 6f, 5f, 5f);
			k.c(LT).box(-2.2f, -9.4f, -2.8f, 4.4f, 2.6f, 0.4f);
			k.c(0x3E7BE8).box(-0.6f, -9.2f, -3.2f, 1.2f, 0.9f, 0.6f);
			k.c(0x2E2415).pair(0.9f, -10.4f, -2.95f, 0.9f, 1.1f, 0.2f);
			k.c(0xFFFFFF).pair(1.3f, -10.4f, -3.05f, 0.35f, 0.35f, 0.15f);
			k.c(0xF7A8C0).pair(1.9f, -8.9f, -2.9f, 0.9f, 0.5f, 0.15f);
			k.c(PK).box(-3.7f, -12.1f, -3.2f, 7.4f, 0.6f, 6.4f);
			k.c(PK).box(-2.6f, -15.8f, -2.2f, 5.2f, 3.8f, 4.4f);
			k.c(0xE04A80).box(-2.7f, -12.9f, -2.3f, 5.4f, 0.8f, 4.6f);
			k.c(0xFFFFFF);
			for (int q = -2; q <= 2; q++) {
				k.box(q * 0.55f - 0.3f, -14.3f + q * 0.55f, -2.35f, 0.6f, 0.6f, 0.2f);
				k.box(q * 0.55f - 0.3f, -14.3f - q * 0.55f, -2.36f, 0.6f, 0.6f, 0.2f);
			}
			k.c(0x6E4826);
			k.pair(3.0f, -14.6f, -0.35f, 0.7f, 3.0f, 0.7f);
			k.pair(3.0f, -15.2f, -0.35f, 2.2f, 0.7f, 0.7f);
			k.pair(4.6f, -16.8f, -0.35f, 0.7f, 2.2f, 0.7f);
			k.pair(3.0f, -16.6f, -0.35f, 0.7f, 1.4f, 0.7f);
			sparks(k, -8f, 0xFFD23F, 0xFFF6D8, 2);
		}, anim(false));

		reg(out, "pet_op_snail", "One Piece: Teleschnecke", b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int SK = 0xF2D27A, SKD = 0xC9A24B, SH = 0x4FA0E8, SHD = 0x2E6AB0;
			k.g("b", 0, 0, 0).c(SK).box(-1.8f, -1.6f, -4.6f, 3.6f, 1.6f, 8.4f);
			k.c(SKD).box(-1.9f, -0.4f, -4.7f, 3.8f, 0.4f, 8.6f);
			k.c(SH).box(-2.6f, -7.2f, -1.2f, 5.2f, 5.6f, 5.2f);
			k.c(SH).box(-2.2f, -7.8f, -0.6f, 4.4f, 0.6f, 4f);
			for (int s = -1; s <= 1; s += 2) {
				float x = s < 0 ? -2.75f : 2.55f;
				k.c(SHD).box(x, -6.4f, -0.4f, 0.2f, 3.8f, 3.8f);
				k.c(SH).box(x - s * 0.02f, -5.8f, 0.2f, 0.22f, 2.6f, 2.6f);
				k.c(SHD).box(x - s * 0.04f, -5.2f, 0.8f, 0.24f, 1.4f, 1.4f);
				k.c(0xFFFFFF).box(x - s * 0.06f, -4.8f, 1.2f, 0.26f, 0.6f, 0.6f);
			}
			k.c(0x1C1C24).box(-2.4f, -8.8f, -0.4f, 1.2f, 1.2f, 3.6f).box(1.2f, -8.8f, -0.4f, 1.2f, 1.2f, 3.6f);
			k.c(0x1C1C24).box(-1.2f, -8.6f, 1.0f, 2.4f, 0.6f, 0.8f);
			k.c(0x1C1C24).box(-0.2f, -7.9f, 1.3f, 0.4f, 0.9f, 0.4f);
			k.g("h", 0, -1.6f, -3.6f).c(SK).box(-1.5f, -5.8f, -5.6f, 3f, 4.4f, 2.4f);
			k.c(SK).box(-1.3f, -7.8f, -4.8f, 0.6f, 2.2f, 0.6f).box(0.7f, -7.8f, -4.8f, 0.6f, 2.2f, 0.6f);
			k.c(0xFFFFFF).box(-1.6f, -8.8f, -5.1f, 1.2f, 1.2f, 1.2f).box(0.4f, -8.8f, -5.1f, 1.2f, 1.2f, 1.2f);
			k.c(0x1C1C24).box(-1.3f, -8.5f, -5.25f, 0.6f, 0.6f, 0.2f).box(0.7f, -8.5f, -5.25f, 0.6f, 0.6f, 0.2f);
			k.c(0xF29AB0).box(-1.2f, -3.6f, -5.85f, 2.4f, 0.9f, 0.4f);
			k.c(0xFFFFFF).box(-0.9f, -3.4f, -5.95f, 1.8f, 0.35f, 0.2f);
		}, anim(false));

		reg(out, "pet_op_devilfruit", "One Piece: Gum-Gum-Frucht", b -> {
			Kit k = new Kit(b, GX, FY, GZ);
			int P = 0x8E4FD0, PL = 0xC79BF2, PD = 0x5E2E96;
			k.g("r", 0, 0, 0).c(P).box(-2.6f, -2.6f, -2.6f, 5.2f, 5.2f, 5.2f);
			k.c(P).box(-3.1f, -2f, -2f, 6.2f, 4f, 4f).box(-2f, -3.1f, -2f, 4f, 6.2f, 4f).box(-2f, -2f, -3.1f, 4f, 4f, 6.2f);
			// Spiralen auf vier Seiten
			k.c(PL);
			k.box(-1.6f, -1.6f, -3.25f, 3.2f, 0.5f, 0.2f).box(1.1f, -1.6f, -3.25f, 0.5f, 2.8f, 0.2f)
					.box(-1.0f, 0.8f, -3.25f, 2.6f, 0.5f, 0.2f).box(-1.0f, -0.5f, -3.25f, 0.5f, 1.8f, 0.2f)
					.box(-0.5f, -0.5f, -3.25f, 1.0f, 0.5f, 0.2f);
			k.box(-1.6f, -1.6f, 3.05f, 3.2f, 0.5f, 0.2f).box(-1.6f, -1.6f, 3.05f, 0.5f, 2.8f, 0.2f)
					.box(-1.6f, 0.8f, 3.05f, 2.6f, 0.5f, 0.2f).box(0.5f, -0.5f, 3.05f, 0.5f, 1.8f, 0.2f);
			k.box(-3.25f, -1.6f, -1.6f, 0.2f, 0.5f, 3.2f).box(-3.25f, -1.6f, 1.1f, 0.2f, 2.8f, 0.5f)
					.box(-3.25f, 0.8f, -1.0f, 0.2f, 0.5f, 2.6f);
			k.box(3.05f, -1.6f, -1.6f, 0.2f, 0.5f, 3.2f).box(3.05f, -1.6f, -1.6f, 0.2f, 2.8f, 0.5f)
					.box(3.05f, 0.8f, -1.6f, 0.2f, 0.5f, 2.6f);
			k.c(PD).box(-1.6f, 2.9f, -1.6f, 3.2f, 0.4f, 3.2f);
			k.c(0x3E8A2E).box(-0.4f, -4.6f, -0.4f, 0.8f, 1.8f, 0.8f).box(-0.4f, -5.0f, -0.4f, 2f, 0.7f, 0.8f)
					.box(1.2f, -5.0f, -0.4f, 0.7f, 1.2f, 0.8f);
			k.c(0x5BC24E).box(-2.6f, -4.2f, -0.6f, 2.2f, 0.4f, 1.4f);
			sparks(k, 0f, 0xFFD23F, 0xFFFFFF, 3);
		}, anim(true));

		reg(out, "pet_op_sunny", "One Piece: Mini-Sonnenschiff", b -> {
			Kit k = new Kit(b, GX + 1f, 14f, GZ);
			int HULL = 0xB5773A, DECK = 0xE0B070, MANE = 0xF5A623, FACE = 0xF8D86A;
			k.g("k", 0, -2f, 0).c(HULL).box(-2.6f, -3.2f, -5f, 5.2f, 2.6f, 10f);
			k.c(HULL).box(-2f, -0.6f, -4f, 4f, 0.8f, 8f);
			k.c(0x5BA4E8).box(-2.65f, -2.4f, -5.05f, 5.3f, 0.6f, 10.1f);
			k.c(DECK).box(-2.3f, -3.4f, -4.7f, 4.6f, 0.3f, 9.4f);
			k.c(0x8A5428).box(-2.7f, -4.0f, -4.8f, 0.4f, 0.7f, 9.6f).box(2.3f, -4.0f, -4.8f, 0.4f, 0.7f, 9.6f)
					.box(-2.7f, -4.0f, 4.4f, 5.4f, 0.7f, 0.4f);
			// Löwenkopf am Bug
			k.c(MANE).box(-2.6f, -7.0f, -7.4f, 5.2f, 5.2f, 2.2f);
			for (int i = 0; i < 8; i++) {
				float a = i * PI / 4f;
				k.b.boxRot("k", k.ax, k.ay - 4.4f, k.az - 6.6f, 0, 0, a, -0.7f, -4.0f, -0.6f, 1.4f, 1.6f, 1.2f);
			}
			k.c(FACE).box(-1.7f, -6.1f, -7.9f, 3.4f, 3.4f, 0.6f);
			k.c(0x2E2415).box(-1.2f, -5.4f, -8.05f, 0.7f, 0.7f, 0.2f).box(0.5f, -5.4f, -8.05f, 0.7f, 0.7f, 0.2f);
			k.c(0xB5773A).box(-0.5f, -4.6f, -8.1f, 1f, 0.6f, 0.3f);
			// Mast, Segel, Flagge
			k.c(0x6E4826).box(-0.3f, -14.5f, -0.3f, 0.6f, 11f, 0.6f);
			k.c(0xF4F1E8).box(-3.6f, -12.8f, -0.9f, 7.2f, 5.8f, 0.3f);
			k.c(0x1C1C24).box(-1.4f, -11.4f, -1.0f, 2.8f, 2.8f, 0.2f);
			k.c(0xFFFFFF).box(-0.8f, -10.8f, -1.1f, 1.6f, 1.3f, 0.15f);
			k.c(0xE8C878).box(-1.1f, -11.2f, -1.15f, 2.2f, 0.4f, 0.15f);
			k.c(0x1C1C24).box(0.3f, -16.6f, -0.2f, 2.6f, 1.6f, 0.2f);
			k.c(0xFFFFFF).box(1.2f, -16.2f, -0.25f, 0.8f, 0.8f, 0.1f);
			k.g("f0", 0, 1.5f, 0).c(0xEAF6FF).rel(-1f, -0.4f, -1f, 2f, 0.8f, 2f);
			k.g("f1", 0, 1.5f, 0).c(0x7EC8F0).rel(-0.8f, -0.4f, -0.8f, 1.6f, 0.8f, 1.6f);
			k.g("f2", 0, 1.5f, 0).c(0xEAF6FF).rel(-0.7f, -0.4f, -0.7f, 1.4f, 0.8f, 1.4f);
		}, anim(true));

		// ============================================================ Naruto
		reg(out, "pet_naruto_fox", "Naruto: Neunschwänziger Fuchs", b -> {
			Kit k = new Kit(b, GX + 1f, GY, GZ);
			int O = 0xF07A1E, OL = 0xFFB060, CR = 0xFFE8C8, DK = 0x2A1A14;
			float[][] legs = {{-1.6f, -3.4f}, {1.6f, -3.4f}, {-1.6f, 2.4f}, {1.6f, 2.4f}};
			for (int i = 0; i < 4; i++) {
				k.g("l" + i, legs[i][0], -3.6f, legs[i][1]).c(O).box(legs[i][0] - 0.7f, -3.6f, legs[i][1] - 0.7f, 1.4f, 3.0f, 1.4f);
				k.c(DK).box(legs[i][0] - 0.75f, -0.7f, legs[i][1] - 0.85f, 1.5f, 0.7f, 1.6f);
			}
			k.g("b", 0, 0, 0).c(O).box(-2.4f, -6.8f, -4.2f, 4.8f, 3.4f, 7.6f);
			k.c(CR).box(-1.8f, -3.6f, -3.8f, 3.6f, 0.4f, 5.6f);
			for (int i = 0; i < 9; i++) {
				k.g("t" + i, 0, -5.6f, 3.2f).rot(0.35f + (4 - Math.abs(i - 4)) * 0.16f, (i - 4) * 0.3f, 0).c(i % 2 == 0 ? O : 0xE86A12);
				k.rel(-0.9f, -0.9f, 0, 1.8f, 1.8f, 6.4f);
				k.c(OL).rel(-0.7f, -0.7f, 6.0f, 1.4f, 1.4f, 1.4f);
			}
			k.g("h", 0, -6.6f, -4f).c(O).box(-2.8f, -10.8f, -7.6f, 5.6f, 4.6f, 4.2f);
			k.c(CR).box(-1.6f, -8.8f, -9.6f, 3.2f, 2.2f, 2.2f).box(-2.9f, -8.0f, -7.7f, 5.8f, 1.6f, 0.4f);
			k.c(DK).box(-0.6f, -8.9f, -9.8f, 1.2f, 0.8f, 0.4f);
			k.c(O).pair(0.9f, -13.6f, -6.6f, 2.0f, 3.0f, 1.4f);
			k.c(DK).pair(1.0f, -14.0f, -6.7f, 1.8f, 1.2f, 1.6f);
			k.glow(0xE21B1B).pair(0.7f, -10.0f, -7.75f, 1.5f, 1.0f, 0.2f);
			k.c(0x1A0A0A).pair(1.25f, -10.0f, -7.8f, 0.4f, 1.0f, 0.15f);
			k.c(0x8A1010).pair(0.5f, -9.0f, -7.7f, 1.9f, 0.3f, 0.15f);
			sparks(k, -7f, 0xFF7A1A, 0xFFD34A, 3);
		}, anim(false));

		reg(out, "pet_naruto_toad", "Naruto: Kröten-Kumpel", b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int O = 0xE8642A, OD = 0xB8461A, Y = 0xFFD9A0, V = 0x2E5EB8;
			k.g("l0", -2.4f, -1.8f, -2.6f).c(OD).box(-3.2f, -1.8f, -3.4f, 1.6f, 1.8f, 1.6f);
			k.g("l1", 2.4f, -1.8f, -2.6f).c(OD).box(1.6f, -1.8f, -3.4f, 1.6f, 1.8f, 1.6f);
			k.g("l2", -3.2f, -2.4f, 1f).c(O).box(-4.8f, -2.8f, -0.4f, 2.4f, 2.8f, 4f);
			k.g("l3", 3.2f, -2.4f, 1f).c(O).box(2.4f, -2.8f, -0.4f, 2.4f, 2.8f, 4f);
			k.g("b", 0, 0, 0).c(O).box(-3.6f, -5.4f, -3f, 7.2f, 4.6f, 6.4f);
			k.c(Y).box(-2.6f, -4.4f, -3.2f, 5.2f, 3.4f, 0.4f);
			k.c(V).box(-3.8f, -5.6f, -2.0f, 7.6f, 3.4f, 5.6f);
			k.c(0x1C3A80).box(-3.9f, -5.7f, -1.2f, 0.4f, 3.6f, 0.6f).box(3.5f, -5.7f, -1.2f, 0.4f, 3.6f, 0.6f);
			k.c(0xE8DCC0).box(-1.2f, -7.2f, 2.6f, 2.4f, 2.4f, 1.0f);
			k.c(0xC8102E).box(-1.3f, -6.4f, 2.55f, 2.6f, 0.6f, 1.1f);
			k.g("h", 0, -5.4f, -1f).c(O).box(-3.8f, -8.6f, -3.8f, 7.6f, 3.2f, 5.4f);
			k.c(Y).pair(1.0f, -10.4f, -3.0f, 2.6f, 2.4f, 2.6f);
			k.c(0x1C1C24).pair(1.4f, -9.6f, -3.15f, 1.6f, 0.6f, 0.3f);
			k.c(OD).box(-3f, -6.0f, -3.95f, 6f, 0.35f, 0.2f);
			k.c(0x6E4826).box(1.4f, -6.4f, -5.4f, 0.4f, 0.4f, 1.8f).box(1.2f, -7.2f, -5.8f, 0.8f, 1f, 0.8f);
			k.glow(0xEAF6FF).box(1.3f, -8.2f, -5.7f, 0.6f, 0.6f, 0.6f);
		}, anim(false));

		// ============================================================ Dragon Ball
		reg(out, "pet_db_nimbus", "Dragon Ball: Flugwolke", b -> {
			Kit k = new Kit(b, GX, 18f, GZ);
			int Y = 0xFFD84A, YL = 0xFFF0A0, YD = 0xE8B020;
			k.g("k", 0, 0, 0).c(Y).box(-3.6f, -2f, -4f, 7.2f, 3f, 8f);
			k.c(YL).box(-2.6f, -3.4f, -3f, 5.2f, 1.6f, 6f).box(-4.4f, -1.4f, -2.6f, 1f, 2f, 5f).box(3.4f, -1.4f, -2.4f, 1f, 2f, 4.6f);
			k.c(Y).box(-2f, -2.6f, -5.2f, 4f, 2.8f, 1.4f).box(-2.4f, -1.6f, 3.6f, 4.8f, 2.4f, 2.2f);
			k.c(YD).box(-3.2f, 0.6f, -3.4f, 6.4f, 0.8f, 6.8f);
			k.c(Y).box(-1.6f, -1.2f, 5.6f, 3.2f, 1.8f, 1.8f);
			k.c(YL).box(-1f, -0.8f, 7.2f, 2f, 1.2f, 1.4f);
			k.glow(0xFFFFFF).box(-1.0f, -3.6f, -1.8f, 1.2f, 0.4f, 1.2f).box(1.4f, -3.6f, 0.6f, 0.8f, 0.4f, 0.8f);
			sparks(k, -1f, 0xFFF0A0, 0xFFFFFF, 3);
		}, anim(true));

		reg(out, "pet_db_dragon", "Dragon Ball: Wunschdrache", b -> {
			Kit k = new Kit(b, GX, GY - 2f, GZ);
			int G = 0x2E9A4A, GD = 0x1E6E34, Y = 0xF2D27A;
			k.g("s0", 0, 0, 0).c(G).rel(-1.4f, -1.4f, -1.8f, 2.8f, 2.4f, 3.2f);
			k.c(G).rel(-1.0f, -0.6f, -3.6f, 2.0f, 1.4f, 2.0f);
			k.c(Y).rel(-0.9f, 0.6f, -3.4f, 1.8f, 0.4f, 1.8f);
			k.glow(0xFF2A2A).rel(-1.3f, -1.0f, -1.9f, 0.6f, 0.5f, 0.2f).rel(0.7f, -1.0f, -1.9f, 0.6f, 0.5f, 0.2f);
			k.c(0xE8DCC0).rel(-1.2f, -3.2f, -0.2f, 0.5f, 2f, 0.5f).rel(0.7f, -3.2f, -0.2f, 0.5f, 2f, 0.5f);
			k.c(0xE8DCC0).rel(-3.8f, -0.2f, -3.4f, 2.8f, 0.2f, 0.2f).rel(1.0f, -0.2f, -3.4f, 2.8f, 0.2f, 0.2f);
			for (int i = 1; i <= 9; i++) {
				float s = 2.4f - i * 0.12f;
				k.g("s" + i, 0, 0, 0).c(i % 2 == 0 ? G : GD).rel(-s / 2f, -s / 2f, -s / 2f, s, s, s * 1.2f);
				k.c(Y).rel(-s / 2.6f, s / 2f - 0.05f, -s / 2.6f, s / 1.3f, 0.3f, s / 1.3f);
				if (i % 3 == 1) k.c(0xC8402E).rel(-0.25f, -s / 2f - 0.6f, -0.25f, 0.5f, 0.6f, 0.5f);
			}
			sparks(k, -10f, 0xFFB020, 0xFFF0A0, 2);
		}, (p, t, limb, sneak) -> {
			if (p.tag.charAt(0) == 's') {
				int i = p.tag.charAt(1) - '0';
				float a = t * 1.4f - i * 0.6f;
				float r = 4.2f;
				float bob = -(float) Math.sin(t * 2f) * 0.8f;
				p.px = p.baseX + (float) Math.cos(a) * r;
				p.pz = p.baseZ + (float) Math.sin(a) * r;
				p.py = p.baseY - 16f + i * 1.5f + bob;
				p.ry = -a + PI;
				p.rx = 0.35f;
			} else {
				FLY.apply(p, t, limb, sneak);
			}
		});

		// ============================================================ Dämonenjäger
		reg(out, "pet_slayer_crow", "Dämonenjäger: Botenkrähe", b -> {
			Kit k = new Kit(b, GX - 1f, 0f, GZ + 1f);
			int BK = 0x1C1C24, BKL = 0x34344A;
			k.g("b", 0, 0, 0).c(BK).box(-1.5f, -2f, -2.4f, 3f, 2.6f, 4.6f);
			k.c(BKL).box(-1.0f, -1.6f, 2.0f, 2f, 0.6f, 2.6f);
			k.c(0xC9A64A).box(-0.6f, 0.6f, -0.6f, 0.4f, 1.2f, 0.4f).box(0.2f, 0.6f, -0.6f, 0.4f, 1.2f, 0.4f);
			k.g("h", 0, -2f, -2f).c(BK).box(-1.3f, -4.4f, -4.4f, 2.6f, 2.6f, 2.6f);
			k.c(0x9A8A6A).box(-0.45f, -3.4f, -5.8f, 0.9f, 0.8f, 1.5f);
			k.c(0xFFFFFF).pair(0.7f, -3.9f, -4.0f, 0.65f, 0.6f, 0.6f);
			k.c(0x000000).pair(0.75f, -3.8f, -4.1f, 0.5f, 0.4f, 0.6f);
			k.g("w0", -1.5f, -1.6f, -0.4f).c(BK).rel(-5.4f, -0.2f, -1.6f, 5.4f, 0.5f, 3.6f);
			k.c(BKL).rel(-6.4f, -0.15f, -1.0f, 1.2f, 0.4f, 2.6f);
			k.g("w1", 1.5f, -1.6f, -0.4f).c(BK).rel(0f, -0.2f, -1.6f, 5.4f, 0.5f, 3.6f);
			k.c(BKL).rel(5.2f, -0.15f, -1.0f, 1.2f, 0.4f, 2.6f);
		}, anim(true));

		// ============================================================ Sakura x Ninja
		reg(out, "pet_sakura_kitsune", "Sakura x Ninja: Blütenfuchs", b -> {
			Kit k = new Kit(b, GX, GY, GZ);
			int W = 0xFFF6F8, PK = 0xF7A8C6, PD = 0xE878A8;
			float[][] legs = {{-1.4f, -3f}, {1.4f, -3f}, {-1.4f, 2f}, {1.4f, 2f}};
			for (int i = 0; i < 4; i++) {
				k.g("l" + i, legs[i][0], -3.2f, legs[i][1]).c(W).box(legs[i][0] - 0.65f, -3.2f, legs[i][1] - 0.65f, 1.3f, 3.2f, 1.3f);
				k.c(PK).box(legs[i][0] - 0.7f, -0.6f, legs[i][1] - 0.8f, 1.4f, 0.6f, 1.5f);
			}
			k.g("b", 0, 0, 0).c(W).box(-2.2f, -6.2f, -3.8f, 4.4f, 3.2f, 6.8f);
			k.c(PK).box(-2.3f, -6.3f, -1.4f, 4.6f, 0.5f, 0.6f);
			for (int i = 0; i < 2; i++) {
				k.g("t" + i, 0, -5.2f, 2.8f).rot(0.8f, i == 0 ? -0.35f : 0.35f, 0).c(W).rel(-1.1f, -1.1f, 0, 2.2f, 2.2f, 5.4f);
				k.c(PK).rel(-1.2f, -1.2f, 4.0f, 2.4f, 2.4f, 1.4f);
				k.c(PD).rel(-0.8f, -0.8f, 5.3f, 1.6f, 1.6f, 0.8f);
			}
			k.g("h", 0, -6f, -3.6f).c(W).box(-2.6f, -9.9f, -7f, 5.2f, 4.2f, 4f);
			k.c(W).box(-1.3f, -8.2f, -8.6f, 2.6f, 1.8f, 1.8f);
			k.c(PD).box(-0.45f, -8.3f, -8.8f, 0.9f, 0.6f, 0.4f);
			k.c(W).pair(0.8f, -11.3f, -6f, 1.9f, 1.5f, 1.2f).pair(1.1f, -12.5f, -5.9f, 1.2f, 1.3f, 1.0f);
			k.c(PK).pair(1.2f, -11.6f, -6.1f, 1.1f, 1.4f, 0.2f);
			k.c(0x8C4A66).pair(0.8f, -8.9f, -7.1f, 1.3f, 0.35f, 0.2f);
			k.c(0xE84A6A).pair(0.4f, -9.6f, -7.1f, 0.4f, 0.8f, 0.15f);
			k.c(0xF7B8CC).pair(1.6f, -8.3f, -7.1f, 0.8f, 0.4f, 0.15f);
			k.c(PK).cube(-2.2f, -11.4f, -5.2f, 1.2f).c(0xFFD870).cube(-2.2f, -11.4f, -5.85f, 0.5f);
			sparks(k, -6f, 0xFFB1CB, 0xFFE9A0, 3);
		}, anim(false));
	}

	private Pets() {
	}
}
