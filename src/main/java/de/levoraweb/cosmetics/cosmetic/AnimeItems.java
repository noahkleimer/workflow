package de.levoraweb.cosmetics.cosmetic;

import static de.levoraweb.cosmetics.cosmetic.Cosmetics.PI;
import static de.levoraweb.cosmetics.cosmetic.Cosmetics.reg;

/**
 * Anime-Kollektionen, Teil 2 (eigene Fanart-Hommagen aus Quadern, keine fremden Assets):
 * One Piece, Naruto, Dragon Ball, Jujutsu Kaisen, Hunter x Hunter, Dämonenjäger, Sakura x Ninja.
 * Dazu neue Effekt-Typen: Flammen-Aura, Wasser-Ring, Haki-Blitze.
 */
public final class AnimeItems {

	// ================================================================ Bau-Helfer
	/** Achteckige Scheibe (Hutkrempe) mit Radius r. */
	public static void disc(PieceBuilder b, String tag, float r, float y, float h) {
		float s = r * 0.42f, q = r * 0.76f;
		b.box(tag, -r, y, -s, 2 * r, h, 2 * s);
		b.box(tag, -s, y, -r, 2 * s, h, 2 * r);
		b.box(tag, -q, y, -q, 2 * q, h, 2 * q);
	}

	/** Zacke (Haar, Flamme): breite Basis + schmale Spitze, zeigt ohne Drehung nach oben. */
	public static void spike(PieceBuilder b, String tag, float px, float py, float pz, float rx, float rz, float len, float w) {
		b.boxRot(tag, px, py, pz, rx, 0, rz, -w / 2f, -len * 0.55f, -w / 2f, w, len * 0.55f + 0.4f, w);
		b.boxRot(tag, px, py, pz, rx, 0, rz, -w * 0.3f, -len, -w * 0.3f, w * 0.6f, len * 0.5f, w * 0.6f);
	}

	/** Katana mit Scheide, Tsuba und Griff; zeigt mit der Scheide nach hinten (+z). */
	public static void katana(PieceBuilder b, String tag, float px, float py, float pz, float rx, float ry, float rz,
					   int sheath, int hilt, int guard, float len) {
		b.color(sheath);
		b.boxRot(tag, px, py, pz, rx, ry, rz, -0.45f, -0.55f, 0.3f, 0.9f, 1.1f, len);
		b.color(shade(sheath, 0.7f));
		b.boxRot(tag, px, py, pz, rx, ry, rz, -0.5f, -0.6f, len - 0.4f, 1.0f, 1.2f, 0.7f);
		b.color(guard);
		b.boxRot(tag, px, py, pz, rx, ry, rz, -0.9f, -0.95f, -0.1f, 1.8f, 1.9f, 0.4f);
		b.color(hilt);
		b.boxRot(tag, px, py, pz, rx, ry, rz, -0.4f, -0.45f, -3.6f, 0.8f, 0.9f, 3.5f);
		b.color(shade(hilt, 1.35f));
		for (int i = 0; i < 3; i++)
			b.boxRot(tag, px, py, pz, rx, ry, rz, -0.45f, -0.5f, -3.2f + i * 1.1f, 0.9f, 1.0f, 0.35f);
		b.color(guard);
		b.boxRot(tag, px, py, pz, rx, ry, rz, -0.45f, -0.5f, -3.9f, 0.9f, 1.0f, 0.4f);
	}

	static int shade(int c, float k) {
		return Cosmetics.shade(c, k);
	}

	/** Kette (Silber-Glieder) mit eigenem Anhänger: danach zeichnen Teile ohne UV einfarbig. */
	static void cord(PieceBuilder b, int tint) {
		Cosmetics.bindingChains(b, tint, 0);
		b.noUv();
	}

	// ================================================================ Effekte
	/** Flammen-Aura: aufsteigende, schrumpfende Flammenzungen rund um den Körper + optionale Funken. */
	public static void flameAura(PieceBuilder b, int c1, int c2, int c3, int spark) {
		b.attach(Attach.ROOT);
		int[] cols = {c1, c2, c3};
		for (int i = 0; i < 14; i++) {
			b.color(cols[i % 3]).glow(true);
			float s = 1.6f - (i % 4) * 0.25f;
			b.boxRot("fl" + (char) ('a' + i), 0, 20, 0, 0, 0, PI / 4f, -s / 2f, -s * 1.4f, -s / 2f, s, s * 1.8f, s);
		}
		if (spark != 0) {
			b.color(spark).glow(true);
			for (int i = 0; i < 4; i++) {
				String tag = "zp" + i;
				b.boxRot(tag, 0, 0, 0, 0, 0, 0, -0.25f, -1.6f, -0.25f, 0.5f, 1.8f, 0.5f);
				b.boxRot(tag, 0, 0, 0, 0, 0, 0.9f, -0.25f, -0.2f, -0.25f, 0.5f, 1.6f, 0.5f);
				b.boxRot(tag, 0, 0, 0, 0, 0, 0, 0.9f, 1.0f, -0.25f, 0.5f, 1.8f, 0.5f);
			}
		}
		b.glow(false).attach(null);
	}

	/** Wasser-Ring: zwei sich windende Bänder aus Tropfen rund um den Körper. */
	public static void waterRing(PieceBuilder b, int c1, int c2) {
		b.attach(Attach.ROOT);
		for (int i = 0; i < 20; i++) {
			b.color(i % 3 == 0 ? c2 : c1).glow(true);
			float s = i % 2 == 0 ? 1.1f : 0.8f;
			b.boxRot("wv" + (char) ('a' + i), 0, 12, 0, 0, 0, 0, -s / 2f, -s / 2f, -s / 2f, s, s, s * 1.6f);
		}
		b.glow(false).attach(null);
	}

	/** Haki-Blitze: schwarze Zickzack-Blitze mit rotem Glühen, flackern um den Körper. */
	public static void hakiBolts(PieceBuilder b, int core, int glowCol) {
		b.attach(Attach.ROOT);
		for (int i = 0; i < 5; i++) {
			String tag = "hk" + i;
			b.color(glowCol).glow(true);
			b.boxRot(tag, 0, 0, 0, 0, 0, 0.5f, -0.55f, -3.2f, -0.55f, 1.1f, 3.4f, 1.1f);
			b.boxRot(tag, 0, 0, 0, 0, 0, -0.6f, -2.0f, 0.0f, -0.55f, 1.1f, 3.0f, 1.1f);
			b.boxRot(tag, 0, 0, 0, 0, 0, 0.4f, 0.4f, 2.6f, -0.55f, 1.1f, 3.4f, 1.1f);
			b.color(core).glow(false);
			b.boxRot(tag, 0, 0, 0, 0, 0, 0.5f, -0.3f, -3.0f, -0.6f, 0.6f, 3.0f, 1.2f);
			b.boxRot(tag, 0, 0, 0, 0, 0, -0.6f, -1.75f, 0.2f, -0.6f, 0.6f, 2.6f, 1.2f);
			b.boxRot(tag, 0, 0, 0, 0, 0, 0.4f, 0.65f, 2.8f, -0.6f, 0.6f, 3.0f, 1.2f);
		}
		b.attach(null);
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	private static float hash(int n) {
		n = (n << 13) ^ n;
		return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / (float) 0x7fffffff;
	}

	/** Animationen für alle Effekt-Tags (fl*, zp*, wv*, hk*, sway, spin, ear, glint). */
	public static void fx(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		String tag = p.tag;
		if (tag.startsWith("fl")) {
			int i = tag.charAt(2) - 'a';
			float ph = frac(t * 0.75f + i * 0.37f);
			float a = i * 2f * PI / 14f + t * 0.5f + (float) Math.sin(t * 1.3f + i) * 0.2f;
			float r = 6.2f - ph * 2.4f + (float) Math.sin(t * 5f + i) * 0.4f;
			p.px = (float) Math.cos(a) * r;
			p.pz = (float) Math.sin(a) * r;
			p.py = 24.5f - ph * 36f;
			p.ry = -a;
			p.rz = PI / 4f + (float) Math.sin(t * 6f + i * 2f) * 0.25f;
			p.hidden = ph > 0.9f;
		} else if (tag.startsWith("zp")) {
			int i = tag.charAt(2) - '0';
			float k = t * 3.3f + i * 0.29f;
			int n = (int) Math.floor(k);
			p.hidden = frac(k) > 0.35f;
			float a = hash(n * 7 + i * 131) * 2f * PI;
			float r = 4.5f + hash(n * 13 + i) * 2.5f;
			p.px = (float) Math.cos(a) * r;
			p.pz = (float) Math.sin(a) * r;
			p.py = -6f + hash(n * 31 + i * 17) * 28f;
			p.ry = -a;
			p.rz = (hash(n + i * 7) - 0.5f) * 1.6f;
		} else if (tag.startsWith("wv")) {
			int i = tag.charAt(2) - 'a';
			int band = i % 2;
			float a = (i / 2) * 2f * PI / 10f + t * (band == 0 ? 2.2f : -1.8f);
			float r = 7.2f + (float) Math.sin(a * 3f + t * 2f) * 0.6f;
			p.px = (float) Math.cos(a) * r;
			p.pz = (float) Math.sin(a) * r;
			p.py = (band == 0 ? 8f : 16f) + (float) Math.sin(a * 2f + t * 3f) * 3.2f;
			p.ry = -a;
		} else if (tag.startsWith("hk")) {
			int i = tag.charAt(2) - '0';
			float k = t * 2.6f + i * 0.41f;
			int n = (int) Math.floor(k);
			p.hidden = frac(k) > 0.4f;
			float a = hash(n * 11 + i * 97) * 2f * PI;
			p.px = (float) Math.cos(a) * 7.5f;
			p.pz = (float) Math.sin(a) * 7.5f;
			p.py = -2f + hash(n * 5 + i * 3) * 22f;
			p.ry = -a + PI / 2f;
			p.rz += (hash(n * 3 + i) - 0.5f) * 0.8f;
		} else if (tag.equals("sway")) {
			p.rx += (float) Math.sin(t * 2.4f + p.baseX * 0.7f + p.baseZ * 0.5f) * 0.12f + limb * 0.35f;
			p.rz += (float) Math.sin(t * 1.9f + p.baseZ) * 0.08f;
		} else if (tag.equals("spin")) {
			p.rz += t * 0.8f;
		} else if (tag.equals("ear")) {
			p.rx += (float) Math.sin(t * 2.2f + p.baseX) * 0.15f + limb * 0.3f;
			p.rz += (float) Math.sin(t * 1.7f) * 0.08f;
		} else if (tag.equals("bob")) {
			p.py += (float) Math.sin(t * 2.5f) * 0.4f;
			p.rz += (float) Math.sin(t * 1.5f) * 0.1f;
		} else if (tag.equals("hair")) {
			p.rz += (float) Math.sin(t * 7f + p.baseX * 1.3f + p.baseZ) * 0.03f;
		}
	}

	private static void hat(String id, String name, java.util.function.Consumer<PieceBuilder> d) {
		reg(new Cosmetic(id, name, Slot.HAT, Attach.HEAD, d, AnimeItems::fx));
	}

	private static void face(String id, String name, java.util.function.Consumer<PieceBuilder> d) {
		reg(new Cosmetic(id, name, Slot.FACE, Attach.HEAD, d, AnimeItems::fx));
	}

	private static void chain(String id, String name, java.util.function.Consumer<PieceBuilder> d) {
		reg(new Cosmetic(id, name, Slot.CHAIN, Attach.BODY, d, AnimeItems::fx));
	}

	private static void weapon(String id, String name, java.util.function.Consumer<PieceBuilder> d) {
		reg(new Cosmetic(id, name, Slot.WEAPON, Attach.BODY, d, AnimeItems::fx));
	}

	private static void aura(String id, String name, java.util.function.Consumer<PieceBuilder> d) {
		reg(new Cosmetic(id, name, Slot.AURA, Attach.BODY, d, AnimeItems::fx));
	}

	/** Super-Saiyajin-Frisur. */
	private static void saiyanHair(PieceBuilder b, int base, int tip, boolean glow) {
		b.color(base).glow(glow);
		b.box("hair", -4.5f, -9.2f, -4.5f, 9f, 1.6f, 9f);
		b.box("hair", -4.6f, -8.8f, -4.65f, 9.2f, 1.6f, 1.0f);
		b.box("hair", -4.7f, -8.8f, -4.2f, 1.0f, 4.2f, 8.6f);
		b.box("hair", 3.7f, -8.8f, -4.2f, 1.0f, 4.2f, 8.6f);
		b.box("hair", -4.6f, -8.8f, 3.6f, 9.2f, 5.6f, 1.1f);
		float[][] sp = {
				// x, y, z, rx, rz, len, w
				{0f, -9f, 1f, -0.55f, 0f, 8f, 2.8f},
				{-2.2f, -9f, 0f, -0.3f, -0.4f, 7f, 2.5f}, {2.2f, -9f, 0f, -0.3f, 0.4f, 7f, 2.5f},
				{-3.6f, -8.4f, 1.5f, -0.6f, -0.95f, 6.5f, 2.3f}, {3.6f, -8.4f, 1.5f, -0.6f, 0.95f, 6.5f, 2.3f},
				{0f, -7f, 3.8f, -1.3f, 0f, 6.5f, 2.5f},
				{-2.6f, -6.6f, 3.6f, -1.15f, -0.55f, 5.5f, 2.2f}, {2.6f, -6.6f, 3.6f, -1.15f, 0.55f, 5.5f, 2.2f},
				{-4.4f, -6f, 0.5f, 0f, -1.55f, 4.5f, 2f}, {4.4f, -6f, 0.5f, 0f, 1.55f, 4.5f, 2f},
				{-1.2f, -9f, -2.8f, 0.3f, -0.2f, 6f, 2.3f}, {1.6f, -9f, -2.8f, 0.35f, 0.25f, 5.4f, 2.1f},
		};
		for (float[] s : sp) {
			float len = s[5] * 0.62f, w = s[6] * 0.85f;
			b.color(base).glow(glow);
			spike(b, "hair", s[0], s[1], s[2], s[3], s[4], len, w);
			b.color(tip);
			b.boxRot("hair", s[0], s[1], s[2], s[3], 0, s[4], -w * 0.18f, -len - 0.2f, -w * 0.18f, w * 0.36f, 0.9f, w * 0.36f);
		}
		b.color(base);
		float[][] bangs = {{-1.8f, 3.2f, -0.15f}, {0.6f, 3.8f, 0.1f}, {2.6f, 2.4f, 0.3f}};
		for (float[] s : bangs) spike(b, "hair", s[0], -8.2f, -4.55f, PI - 0.18f, s[2], s[1] * 0.75f, 1.4f);
		b.glow(false);
	}

	static void register() {
		// ============================================================ Capes (80x128, 6 Frames)
		Cosmetics.cape("cape_op_flag2", "One Piece: Strohhut-Flagge", "cape_op_flag2_#");
		Cosmetics.cape("cape_op_wanted", "One Piece: Steckbrief", "cape_op_wanted_#");
		Cosmetics.cape("cape_op_marine", "One Piece: Marine-Mantel", "cape_op_marine_#");
		Cosmetics.cape("cape_naruto_clouds", "Naruto: Rote Wolken", "cape_naruto_clouds_#");
		Cosmetics.cape("cape_naruto_hokage", "Naruto: Hokage-Mantel", "cape_naruto_hokage_#");
		Cosmetics.cape("cape_naruto_fox", "Naruto: Fuchs-Chakra", "cape_naruto_fox_#");
		Cosmetics.cape("cape_db_kamehameha", "Dragon Ball: Kamehameha", "cape_db_kamehameha_#");
		Cosmetics.cape("cape_db_balls", "Dragon Ball: Sieben Kugeln", "cape_db_balls_#");
		Cosmetics.cape("cape_db_saiyan", "Dragon Ball: Saiyajin-Aura", "cape_db_saiyan_#");
		Cosmetics.cape("cape_jjk_void", "Jujutsu Kaisen: Unendliche Leere", "cape_jjk_void_#");
		Cosmetics.cape("cape_jjk_shrine", "Jujutsu Kaisen: Fluchschrein", "cape_jjk_shrine_#");
		Cosmetics.cape("cape_hxh_godspeed", "Hunter x Hunter: Godspeed", "cape_hxh_godspeed_#");
		Cosmetics.cape("cape_slayer_flame", "Dämonenjäger: Flammen-Haori", "cape_slayer_flame_#");
		Cosmetics.cape("cape_slayer_thunder", "Dämonenjäger: Donner-Haori", "cape_slayer_thunder_#");
		Cosmetics.cape("cape_slayer_water", "Dämonenjäger: Wasser-Haori", "cape_slayer_water_#");
		// ============================================================ Flügel + Schuhe
		Cosmetics.wingsPx("wings_naruto_chakra", "Naruto: Chakra-Flügel", "wings_naruto_chakra", 100, 76);
		Cosmetics.wingsPx("wings_slayer_flame", "Dämonenjäger: Flammenflügel", "wings_slayer_flame", 100, 76);
		Cosmetics.wingsPx("wings_db_ki", "Dragon Ball: Ki-Flügel", "wings_db_ki", 100, 76);
		Cosmetics.animeShoes("shoes_naruto", "Naruto: Ninja-Sandalen", "shoes_naruto", 0xE8DCC0, 0x1F3F8C, 0x2E4AA8, 0x1C2E5E);
		Cosmetics.animeShoes("shoes_db", "Dragon Ball: Kampfstiefel", "shoes_db", 0xC8261A, 0xE8C030, 0x1F3A8C, 0xE8C030);
		Cosmetics.animeShoes("shoes_slayer", "Dämonenjäger: Tabi-Sandalen", "shoes_slayer", 0xC9A45E, 0x1C1C24, 0xF2F0E8, 0x2E7D5A);

		// ============================================================ One Piece
		hat("op_strawhat", "One Piece: Strohhut", b -> {
			b.color(0xE8C878);
			disc(b, "hat", 7.6f, -8.7f, 0.5f);
			b.color(0xD8B05C);
			disc(b, "hat", 7.7f, -8.3f, 0.12f);
			b.color(0xE8C878);
			b.box("hat", -4.4f, -11.8f, -4.4f, 8.8f, 3.2f, 8.8f);
			b.box("hat", -3.7f, -12.4f, -3.7f, 7.4f, 0.7f, 7.4f);
			b.color(0xD8B868);
			for (int i = 0; i < 4; i++) b.box("hat", -4.45f, -11.6f + i * 0.7f, -4.45f, 8.9f, 0.18f, 8.9f);
			b.color(0xD32F2F);
			b.box("hat", -4.55f, -9.8f, -4.55f, 9.1f, 1.1f, 9.1f);
			b.color(0xB71C1C);
			b.box("hat", -4.6f, -9.0f, -4.6f, 9.2f, 0.25f, 9.2f);
		});
		hat("op_firefist", "One Piece: Feuerfaust-Hut", b -> {
			int O = 0xF28C28, OD = 0xC8661A;
			b.color(O);
			b.box("hat", -6.4f, -8.8f, -4.0f, 12.8f, 0.5f, 8f);
			b.box("hat", -4.4f, -8.8f, -6.2f, 8.8f, 0.5f, 12.4f);
			b.boxRot("hat", -6.2f, -8.8f, 0f, 0, 0, -0.6f, -2.2f, -0.5f, -3.6f, 2.2f, 0.5f, 7.2f);
			b.boxRot("hat", 6.2f, -8.8f, 0f, 0, 0, 0.6f, 0f, -0.5f, -3.6f, 2.2f, 0.5f, 7.2f);
			b.box("hat", -3.8f, -12.0f, -3.8f, 7.6f, 3.3f, 7.6f);
			b.color(OD);
			b.box("hat", -1.0f, -12.1f, -3.0f, 2.0f, 0.5f, 6.0f);
			b.color(0x3A2A1A);
			b.box("hat", -3.9f, -9.7f, -3.9f, 7.8f, 0.8f, 7.8f);
			b.color(0xC8102E);
			for (int i = 0; i < 6; i++) b.cube("hat", -3.0f + i * 1.2f, -9.3f, -4.0f, 0.6f, 0f);
			b.color(0x8FD3F4);
			b.box("hat", -3.6f, -11.6f, -3.95f, 1.6f, 1.6f, 0.2f);
			b.color(0xF2F2E8);
			b.box("hat", 2.0f, -11.6f, -3.95f, 1.6f, 1.6f, 0.2f);
			b.color(0x1C1C24);
			b.box("hat", -3.3f, -11.0f, -4.05f, 0.3f, 0.3f, 0.1f).box("hat", -2.6f, -11.0f, -4.05f, 0.3f, 0.3f, 0.1f);
			b.box("hat", -3.2f, -10.4f, -4.05f, 0.9f, 0.2f, 0.1f);
			b.box("hat", 2.3f, -11.0f, -4.05f, 0.3f, 0.3f, 0.1f).box("hat", 3.0f, -11.0f, -4.05f, 0.3f, 0.3f, 0.1f);
			b.box("hat", 2.3f, -10.5f, -4.05f, 1.0f, 0.2f, 0.1f);
		});
		hat("op_surgeon", "One Piece: Chirurgen-Mütze", b -> {
			b.color(0xF4F1E8);
			b.box("hat", -4.6f, -11.6f, -4.6f, 9.2f, 3.4f, 9.2f);
			b.box("hat", -4.1f, -12.2f, -4.1f, 8.2f, 0.7f, 8.2f);
			b.box("hat", -4.95f, -8.8f, -4.95f, 9.9f, 1.8f, 9.9f);
			b.color(0x7A5230);
			float[][] spots = {{-4.0f, -8.4f, -5.0f}, {-0.6f, -8.2f, -5.0f}, {2.6f, -8.5f, -5.0f},
					{-4.0f, -8.4f, 4.85f}, {0.8f, -8.3f, 4.85f}};
			for (float[] s : spots) b.box("hat", s[0], s[1], s[2], 1.4f, 1.0f, 0.2f);
			b.box("hat", -5.05f, -8.4f, -2.0f, 0.2f, 1.0f, 1.4f).box("hat", -5.05f, -8.2f, 2.0f, 0.2f, 1.0f, 1.4f);
			b.box("hat", 4.85f, -8.5f, -1.0f, 0.2f, 1.0f, 1.4f).box("hat", 4.85f, -8.3f, 2.6f, 0.2f, 1.0f, 1.4f);
			b.box("hat", -2.4f, -12.3f, -1.2f, 1.2f, 0.2f, 1.0f).box("hat", 1.0f, -12.3f, 1.4f, 1.2f, 0.2f, 1.0f);
		});
		hat("op_marine", "One Piece: Marine-Mütze", b -> {
			b.color(0xF4F6FA);
			b.box("hat", -4.5f, -10.6f, -4.5f, 9f, 2.4f, 9f);
			b.box("hat", -4.1f, -11.0f, -4.1f, 8.2f, 0.5f, 8.2f);
			b.color(0x1C2E5E);
			b.box("hat", -4.6f, -9.0f, -4.6f, 9.2f, 0.7f, 9.2f);
			b.box("hat", -3.8f, -8.5f, -7.0f, 7.6f, 0.45f, 2.6f);
			b.color(0x4F8CFF);
			b.cube("hat", 0f, -9.9f, -4.6f, 1.2f, PI / 4f);
			b.color(0xFFFFFF);
			b.box("hat", -1.4f, -10.0f, -4.75f, 2.8f, 0.3f, 0.2f);
		});
		face("op_scar", "One Piece: Narbe", b -> {
			b.color(0x8A2A2A);
			b.box("sc", 0.9f, -3.05f, -4.15f, 2.6f, 0.35f, 0.2f);
			for (int i = 0; i < 3; i++) b.box("sc", 1.3f + i * 0.8f, -3.4f, -4.2f, 0.25f, 1.05f, 0.2f);
		});
		chain("op_jollyroger", "One Piece: Jolly-Roger-Anhänger", b -> {
			cord(b, 0xFFD34A);
			b.color(0x1C1C24);
			b.box("pd", -1.6f, 3.6f, -2.95f, 3.2f, 3.0f, 0.4f);
			b.color(0xF2F2E8);
			b.box("pd", -0.9f, 4.4f, -3.05f, 1.8f, 1.5f, 0.2f);
			b.box("pd", -1.3f, 5.6f, -3.05f, 2.6f, 0.3f, 0.2f);
			b.color(0x1C1C24);
			b.box("pd", -0.6f, 4.9f, -3.1f, 0.4f, 0.4f, 0.1f).box("pd", 0.2f, 4.9f, -3.1f, 0.4f, 0.4f, 0.1f);
			b.color(0xE8C878);
			b.box("pd", -1.2f, 3.9f, -3.1f, 2.4f, 0.6f, 0.2f);
			b.color(0xD32F2F);
			b.box("pd", -0.8f, 4.2f, -3.12f, 1.6f, 0.25f, 0.2f);
		});
		weapon("op_swords", "One Piece: Drei Schwerter", b -> {
			katana(b, "sw", 4.6f, 10.2f, -1.2f, -0.5f, 0.12f, 0f, 0xF2F2F2, 0xF2F2F2, 0xFFD54F, 10f);
			katana(b, "sw", 4.9f, 10.6f, -0.2f, -0.62f, 0.16f, 0f, 0x8B1A1A, 0x2A1010, 0xFFD54F, 10f);
			katana(b, "sw", 5.2f, 11.0f, 0.8f, -0.74f, 0.2f, 0f, 0x1C1C24, 0x6A2AAA, 0xC9A24B, 10f);
			b.color(0x2E7D32);
			b.box("belt", -4.3f, 9.6f, -2.35f, 8.6f, 1.8f, 4.7f);
		});

		// ============================================================ Naruto
		Cosmetics.animeBandana("naruto_band", "Naruto: Blatt-Stirnband", "bandana_naruto", 0x1F3F8C, 0x152C66);
		hat("naruto_hokage", "Naruto: Hokage-Hut", b -> {
			b.color(0xF4F1E8);
			disc(b, "hat", 8.0f, -8.8f, 0.5f);
			disc(b, "hat", 6.2f, -9.6f, 0.9f);
			disc(b, "hat", 4.8f, -10.5f, 0.9f);
			b.color(0xC8102E);
			disc(b, "hat", 3.5f, -11.4f, 0.9f);
			disc(b, "hat", 2.2f, -12.3f, 0.9f);
			b.box("hat", -0.8f, -13.4f, -0.8f, 1.6f, 1.1f, 1.6f);
			b.color(0xF4F1E8);
			b.box("hat", -0.15f, -12.2f, -3.65f, 0.3f, 1.5f, 0.2f);
			b.box("hat", -1.0f, -11.7f, -3.65f, 2.0f, 0.3f, 0.2f);
			b.box("hat", -1.0f, -11.3f, -3.6f, 0.3f, 0.6f, 0.2f).box("hat", 0.7f, -11.3f, -3.6f, 0.3f, 0.6f, 0.2f);
			b.color(0xD9D4C8);
			b.boxRot("sway", 0f, -8.4f, 4.6f, 0, 0, 0, -4.4f, 0f, 0f, 8.8f, 7.0f, 0.25f);
			b.color(0x4F7AD8);
			b.boxRot("sway", 0f, -8.4f, 4.6f, 0, 0, 0, -4.4f, 6.4f, 0.05f, 8.8f, 0.6f, 0.25f);
		});
		hat("naruto_ronin", "Naruto: Wanderer-Strohhut", b -> {
			b.color(0xC9A45E);
			disc(b, "hat", 7.4f, -8.8f, 0.6f);
			b.color(0xB8924E);
			disc(b, "hat", 5.8f, -9.6f, 0.9f);
			b.color(0xC9A45E);
			disc(b, "hat", 4.2f, -10.5f, 0.9f);
			b.color(0xB8924E);
			disc(b, "hat", 2.6f, -11.4f, 0.9f);
			b.box("hat", -0.9f, -12.4f, -0.9f, 1.8f, 1.0f, 1.8f);
			b.color(0xF4F1E8);
			for (int i = 0; i < 10; i++) {
				float a = i * 2f * PI / 10f;
				b.boxRot("sway", (float) Math.cos(a) * 7.0f, -8.4f, (float) Math.sin(a) * 7.0f, 0, -a, 0, -0.1f, 0f, -0.6f, 0.2f, 4.6f, 1.2f);
			}
			b.color(0xFFD54F);
			b.boxRot("sway", 0f, -8.4f, -7.2f, 0, 0, 0, -0.5f, 0.4f, -0.5f, 1.0f, 1.0f, 1.0f);
			b.color(0xC8102E);
			b.boxRot("sway", 0f, -8.4f, -7.2f, 0, 0, 0, -0.15f, -0.2f, -0.15f, 0.3f, 0.7f, 0.3f);
		});
		face("naruto_eyes", "Naruto: Sharingan", b -> {
			for (int s = -1; s <= 1; s += 2) {
				float cx = s * 2f;
				b.color(0xE21B1B).glow(true);
				b.box("e", cx - 1.05f, -4.35f, -4.2f, 2.1f, 1.5f, 0.2f);
				b.color(0x14060A).glow(false);
				b.box("e", cx - 0.3f, -3.85f, -4.3f, 0.6f, 0.5f, 0.15f);
				b.box("e", cx - 0.75f, -4.2f, -4.3f, 0.35f, 0.35f, 0.15f);
				b.box("e", cx + 0.45f, -4.2f, -4.3f, 0.35f, 0.35f, 0.15f);
				b.box("e", cx - 0.15f, -3.25f, -4.3f, 0.35f, 0.35f, 0.15f);
			}
		});
		face("naruto_whiskers", "Naruto: Fuchs-Schnurrhaare", b -> {
			b.color(0x3A2A24);
			for (int s = -1; s <= 1; s += 2) {
				for (int i = 0; i < 3; i++) {
					float y = -2.9f + i * 0.55f;
					b.box("w", s < 0 ? -3.7f : 1.5f, y, -4.18f, 2.2f, 0.22f, 0.15f);
				}
			}
		});
		face("naruto_copyninja", "Naruto: Kopier-Ninja-Maske", b -> {
			b.color(0x23284A);
			b.box("mask", -4.3f, -3.5f, -4.5f, 8.6f, 3.6f, 0.6f);
			b.box("mask", -4.5f, -3.5f, -4.3f, 0.6f, 3.6f, 8.6f);
			b.box("mask", 3.9f, -3.5f, -4.3f, 0.6f, 3.6f, 8.6f);
			b.box("mask", -4.3f, -3.5f, 3.9f, 8.6f, 3.6f, 0.6f);
			b.box("mask", -4.4f, -3.8f, -4.6f, 8.8f, 0.45f, 0.4f);
			b.color(0x1F3F8C);
			Cosmetics.ring(b, "band", -7.6f, 1.8f, 4.45f, 0.45f);
			b.box("band", 0.4f, -6.0f, -4.55f, 3.9f, 2.9f, 0.4f);
			b.color(0xC4CBD6);
			b.box("band", -2.6f, -7.7f, -4.7f, 5.2f, 2.0f, 0.3f);
			b.color(0x39404E);
			b.box("band", -1.6f, -6.9f, -4.8f, 3.2f, 0.25f, 0.15f);
			b.box("band", -0.12f, -7.4f, -4.8f, 0.25f, 1.2f, 0.15f);
		});
		chain("naruto_crystal", "Naruto: Kristall-Kette", b -> {
			cord(b, 0x34343C);
			b.color(0x3EE88A).glow(true);
			b.boxRot("pd", 0f, 5.6f, -2.9f, 0, 0, PI / 4f, -0.9f, -0.9f, -0.4f, 1.8f, 1.8f, 0.8f);
			b.box("pd", -0.5f, 5.2f, -3.0f, 1.0f, 2.8f, 0.8f);
			b.color(0xB8FFD8);
			b.box("pd", -0.25f, 5.4f, -3.15f, 0.4f, 1.4f, 0.2f);
			b.glow(false);
		});
		weapon("naruto_kunai", "Naruto: Kunai-Holster", b -> {
			b.attach(Attach.RIGHT_LEG).color(0x23284A);
			Cosmetics.ring(b, "hl", 1.8f, 0.9f, 2.25f, 0.3f);
			Cosmetics.ring(b, "hl", 3.6f, 0.7f, 2.25f, 0.3f);
			b.color(0x2E3460);
			b.box("hl", -3.0f, 1.4f, -1.4f, 1.0f, 3.6f, 2.8f);
			b.color(0x3A3A44);
			b.box("hl", -2.9f, -0.4f, -0.9f, 0.5f, 1.8f, 0.5f).box("hl", -2.9f, -0.2f, 0.3f, 0.5f, 1.6f, 0.5f);
			b.color(0x9AA3B5);
			b.box("hl", -3.0f, -1.0f, -1.0f, 0.7f, 0.7f, 0.7f).box("hl", -3.0f, -0.8f, 0.2f, 0.7f, 0.7f, 0.7f);
			b.attach(Attach.BODY).color(0xE8DCC0);
			b.boxRot("sc", 0f, 9.0f, 2.6f, 0, 0, 0.25f, -5.5f, -1.3f, 0f, 11f, 2.6f, 2.4f);
			b.color(0xC8102E);
			b.boxRot("sc", 0f, 9.0f, 2.6f, 0, 0, 0.25f, -5.6f, -1.35f, -0.05f, 1.2f, 2.7f, 2.5f);
			b.boxRot("sc", 0f, 9.0f, 2.6f, 0, 0, 0.25f, 4.4f, -1.35f, -0.05f, 1.2f, 2.7f, 2.5f);
			b.attach(null);
		});
		weapon("naruto_fuma", "Naruto: Riesen-Shuriken", b -> {
			b.color(0x5E6676);
			b.boxRot("spin", 0f, 5.5f, 3.0f, 0, 0, 0, -1.6f, -1.6f, 0f, 3.2f, 3.2f, 0.8f);
			b.color(0x1C1C24);
			b.boxRot("spin", 0f, 5.5f, 3.0f, 0, 0, 0, -0.7f, -0.7f, 0.65f, 1.4f, 1.4f, 0.3f);
			for (int i = 0; i < 4; i++) {
				float a = i * PI / 2f;
				b.color(0x9AA3B5);
				b.boxRot("spin", 0f, 5.5f, 3.0f, 0, 0, a, 1.2f, -1.2f, 0.15f, 5.6f, 2.4f, 0.5f);
				b.boxRot("spin", 0f, 5.5f, 3.0f, 0, 0, a, 5.2f, -1.2f, 0.15f, 2.2f, 1.2f, 0.5f);
				b.color(0xD5DAE3);
				b.boxRot("spin", 0f, 5.5f, 3.0f, 0, 0, a, 1.2f, -1.25f, 0.1f, 6.4f, 0.4f, 0.6f);
			}
		});

		// ============================================================ Dragon Ball
		hat("db_saiyan", "Dragon Ball: Super-Saiyajin-Haar", b -> saiyanHair(b, 0xFFD23F, 0xFFF4B0, true));
		hat("db_saiyan_blue", "Dragon Ball: Blaues Saiyajin-Haar", b -> saiyanHair(b, 0x2EB8F0, 0xC8F4FF, true));
		hat("db_saiyan_black", "Dragon Ball: Saiyajin-Frisur", b -> saiyanHair(b, 0x1C1C24, 0x34344A, false));
		face("db_scouter", "Dragon Ball: Scouter", b -> {
			b.color(0xE8ECF4);
			b.box("sc", 4.1f, -5.6f, -1.6f, 0.9f, 3.0f, 3.0f);
			b.color(0x9AA3B5);
			b.box("sc", 4.2f, -6.4f, -4.9f, 0.5f, 0.6f, 3.6f);
			b.box("sc", 3.6f, -6.4f, -5.0f, 1.1f, 3.0f, 0.5f);
			b.color(0x3EE84A).glow(true);
			b.box("sc", 0.6f, -6.2f, -5.0f, 3.1f, 2.6f, 0.2f);
			b.color(0xB8FFC0);
			b.box("sc", 1.0f, -5.6f, -5.1f, 0.8f, 0.2f, 0.1f).box("sc", 2.2f, -4.6f, -5.1f, 0.9f, 0.2f, 0.1f);
			b.color(0xE21B1B);
			b.box("sc", 4.4f, -5.2f, -1.7f, 0.5f, 0.5f, 0.2f);
			b.glow(false);
		});
		chain("db_dragonball", "Dragon Ball: Dragonball-Kette", b -> {
			cord(b, 0xFFD34A);
			b.color(0xFF9A1E).glow(true);
			b.box("pd", -1.4f, 4.4f, -3.4f, 2.8f, 2.8f, 1.2f);
			b.box("pd", -1.0f, 4.0f, -3.2f, 2.0f, 3.6f, 0.9f);
			b.box("pd", -1.8f, 4.8f, -3.2f, 3.6f, 2.0f, 0.9f);
			b.color(0xFFD9A0);
			b.box("pd", -1.0f, 4.6f, -3.5f, 0.6f, 0.6f, 0.1f);
			b.color(0xE21B1B);
			b.box("pd", -0.8f, 5.2f, -3.5f, 0.5f, 0.5f, 0.1f).box("pd", 0.3f, 5.2f, -3.5f, 0.5f, 0.5f, 0.1f);
			b.box("pd", -0.8f, 6.2f, -3.5f, 0.5f, 0.5f, 0.1f).box("pd", 0.3f, 6.2f, -3.5f, 0.5f, 0.5f, 0.1f);
			b.glow(false);
		});
		weapon("db_staff", "Dragon Ball: Kampfstab", b -> {
			b.color(0xC8102E);
			b.boxRot("st", 0f, 6f, 2.7f, 0, 0, 0.65f, -0.6f, -11f, -0.6f, 1.2f, 22f, 1.2f);
			b.color(0xFFC83A);
			b.boxRot("st", 0f, 6f, 2.7f, 0, 0, 0.65f, -0.75f, -12f, -0.75f, 1.5f, 1.6f, 1.5f);
			b.boxRot("st", 0f, 6f, 2.7f, 0, 0, 0.65f, -0.75f, 10.4f, -0.75f, 1.5f, 1.6f, 1.5f);
		});
		aura("aura_db_saiyan", "Dragon Ball: Super-Saiyajin-Aura", b -> flameAura(b, 0xFFD23F, 0xFFF4B0, 0xFFB020, 0x7EE8FF));
		aura("aura_db_blue", "Dragon Ball: Göttliche Aura", b -> flameAura(b, 0x2EB8F0, 0xC8F4FF, 0x4F6AFF, 0xFFFFFF));

		// ============================================================ Jujutsu Kaisen
		face("jjk_shades", "Jujutsu Kaisen: Runde Sonnenbrille", b -> {
			for (int s = -1; s <= 1; s += 2) {
				b.color(0x14141A);
				b.cube("gl", s * 2f, -4.1f, -4.5f, 2.0f, 0f);
				b.cube("gl", s * 2f, -4.1f, -4.55f, 2.0f, PI / 4f);
				b.color(0x34344A);
				b.box("gl", s * 2f - 0.9f + (s > 0 ? 0.6f : 0f), -4.9f, -4.95f, 0.5f, 0.4f, 0.1f);
			}
			b.color(0x9AA3B5);
			b.box("gl", -0.8f, -4.4f, -4.6f, 1.6f, 0.3f, 0.3f);
			b.box("gl", -4.4f, -4.4f, -4.2f, 0.3f, 0.3f, 4.6f).box("gl", 4.1f, -4.4f, -4.2f, 0.3f, 0.3f, 4.6f);
		});
		face("jjk_marks", "Jujutsu Kaisen: Fluchmale", b -> {
			b.color(0x15101A);
			for (int s = -1; s <= 1; s += 2) {
				float x0 = s < 0 ? -3.6f : 1.2f;
				b.box("m", x0, -2.7f, -4.17f, 2.4f, 0.25f, 0.15f);
				b.box("m", x0 + 0.3f, -2.1f, -4.17f, 1.8f, 0.25f, 0.15f);
				b.box("m", x0 + 0.4f, -3.0f, -4.19f, 1.6f, 0.55f, 0.15f);
			}
			b.box("m", -1.6f, -7.2f, -4.17f, 3.2f, 0.25f, 0.15f);
			b.box("m", -0.15f, -7.0f, -4.17f, 0.3f, 1.2f, 0.15f);
			b.color(0xC8102E).glow(true);
			b.box("m", -3.0f, -2.95f, -4.22f, 0.9f, 0.35f, 0.15f).box("m", 2.1f, -2.95f, -4.22f, 0.9f, 0.35f, 0.15f);
			b.glow(false);
		});
		chain("jjk_finger", "Jujutsu Kaisen: Fluchfinger-Anhänger", b -> {
			cord(b, 0x2A2A30);
			b.color(0x5A4636);
			b.boxRot("pd", 0f, 4.4f, -2.9f, 0, 0, 0.15f, -0.5f, 0f, -0.5f, 1.0f, 3.4f, 1.0f);
			b.color(0x3E2E22);
			b.boxRot("pd", 0f, 4.4f, -2.9f, 0, 0, 0.15f, -0.55f, 1.1f, -0.55f, 1.1f, 0.3f, 1.1f);
			b.boxRot("pd", 0f, 4.4f, -2.9f, 0, 0, 0.15f, -0.55f, 2.2f, -0.55f, 1.1f, 0.3f, 1.1f);
			b.color(0x1A1414);
			b.boxRot("pd", 0f, 4.4f, -2.9f, 0, 0, 0.15f, -0.35f, 3.0f, -0.65f, 0.7f, 0.6f, 0.3f);
			b.color(0xC8102E);
			b.boxRot("pd", 0f, 4.4f, -2.9f, 0, 0, 0.15f, -0.6f, -0.2f, -0.6f, 1.2f, 0.4f, 1.2f);
		});
		weapon("jjk_staff", "Jujutsu Kaisen: Dreiteiliger Stab", b -> {
			for (int i = 0; i < 3; i++) {
				float px = -2.6f + i * 2.6f, py = 5.5f + (i - 1) * 0.6f, pz = 2.7f + i * 0.35f;
				b.color(0xC8102E);
				b.boxRot("st", px, py, pz, 0, 0, 0.55f, -0.6f, -5.4f, -0.6f, 1.2f, 10.8f, 1.2f);
				b.color(0xFFC83A);
				b.boxRot("st", px, py, pz, 0, 0, 0.55f, -0.75f, -5.6f, -0.75f, 1.5f, 0.9f, 1.5f);
				b.boxRot("st", px, py, pz, 0, 0, 0.55f, -0.75f, 4.7f, -0.75f, 1.5f, 0.9f, 1.5f);
			}
			b.color(0xC9CED8);
			b.boxRot("st", -1.3f, 2.2f, 3.0f, 0, 0, 0f, -1.4f, -0.2f, -0.2f, 2.8f, 0.4f, 0.4f);
			b.boxRot("st", 1.3f, 9.8f, 3.3f, 0, 0, 0f, -1.4f, -0.2f, -0.2f, 2.8f, 0.4f, 0.4f);
		});
		aura("aura_jjk_cursed", "Jujutsu Kaisen: Fluchenergie", b -> flameAura(b, 0x2E4AD8, 0x0E0E2A, 0x6A9AFF, 0x9B5CF0));

		// ============================================================ Hunter x Hunter
		face("hxh_jester", "Hunter x Hunter: Gaukler-Schminke", b -> {
			b.color(0xF26FA0).glow(true);
			b.cube("m", 2.4f, -2.6f, -4.15f, 1.0f, 0f);
			b.cube("m", 2.4f, -2.6f, -4.17f, 1.0f, PI / 4f);
			b.color(0x3EC8F8);
			b.box("m", -2.8f, -2.9f, -4.17f, 0.6f, 0.9f, 0.15f);
			b.box("m", -2.65f, -3.3f, -4.17f, 0.3f, 0.4f, 0.15f);
			b.glow(false);
		});
		chain("hxh_chains", "Hunter x Hunter: Richter-Ketten", b -> {
			b.attach(Attach.RIGHT_ARM).color(0xC9CED8);
			for (int i = 0; i < 4; i++) Cosmetics.ring(b, "c", 6.2f + i * 0.9f, 0.5f, 2.3f + (i % 2) * 0.1f, 0.35f);
			b.color(0xA8AFBE);
			for (int i = 0; i < 4; i++) b.box("sway", -1.4f, 9.6f + i * 0.9f, -0.3f, 0.6f, 0.7f, 0.6f);
			b.color(0xE8ECF4);
			b.box("sway", -1.7f, 13.2f, -0.6f, 1.2f, 1.2f, 1.2f);
			b.color(0xFFD54F);
			b.box("sway", -1.25f, 13.0f, -0.15f, 0.3f, 0.4f, 0.3f);
			b.attach(null);
		});
		weapon("hxh_rod", "Hunter x Hunter: Angelrute", b -> {
			b.color(0x6E4826);
			b.boxRot("rod", 1f, 6f, 2.6f, 0, 0, -0.42f, -0.45f, -12f, -0.45f, 0.9f, 20f, 0.9f);
			b.color(0x8A5A30);
			b.boxRot("rod", 1f, 6f, 2.6f, 0, 0, -0.42f, -0.55f, 4f, -0.55f, 1.1f, 4f, 1.1f);
			b.color(0xC9CED8);
			b.boxRot("rod", 1f, 6f, 2.6f, 0, 0, -0.42f, -0.8f, 3f, -1.4f, 1.6f, 1.6f, 0.9f);
			b.color(0xE8E8E8);
			b.boxRot("sway", 5.5f, -4.6f, 2.6f, 0, 0, 0, -0.05f, 0f, -0.05f, 0.1f, 6f, 0.1f);
			b.color(0xE4342E);
			b.boxRot("sway", 5.5f, -4.6f, 2.6f, 0, 0, 0, -0.5f, 6f, -0.5f, 1.0f, 0.8f, 1.0f);
			b.color(0xFFFFFF);
			b.boxRot("sway", 5.5f, -4.6f, 2.6f, 0, 0, 0, -0.5f, 6.8f, -0.5f, 1.0f, 0.6f, 1.0f);
		});
		aura("aura_hxh_nen", "Hunter x Hunter: Nen-Aura", b -> flameAura(b, 0xFFD858, 0xFFFCE8, 0xFF9A2E, 0));
		aura("aura_hxh_godspeed", "Hunter x Hunter: Godspeed-Aura", b -> {
			hakiBolts(b, 0xEAF6FF, 0x57E8FF);
			b.attach(Attach.ROOT).color(0xBFFFF2).glow(true);
			for (int i = 0; i < 4; i++) b.boxRot("zp" + i, 0, 0, 0, 0, 0, 0, -0.25f, -1.2f, -0.25f, 0.5f, 2.4f, 0.5f);
			b.glow(false).attach(null);
		});

		// ============================================================ One Piece Auren
		aura("aura_op_haki", "One Piece: Königshaki", b -> hakiBolts(b, 0x120808, 0xFF1A2A));
		aura("aura_op_gear5", "One Piece: Gear-5-Wolken", b -> {
			b.attach(Attach.ROOT);
			for (int i = 0; i < 14; i++) {
				b.color(i % 3 == 0 ? 0xF2F2F2 : 0xFFFFFF).glow(true);
				float s = 2.2f - (i % 3) * 0.4f;
				b.boxRot("fl" + (char) ('a' + i), 0, 20, 0, 0, 0, 0, -s / 2f, -s / 2f, -s / 2f, s, s, s);
			}
			b.glow(false).attach(null);
		});

		// ============================================================ Dämonenjäger
		hat("slayer_boar", "Dämonenjäger: Keilerkopf", b -> {
			int F = 0x6E7A8A, FD = 0x4E5868, FL = 0x9AA6B6;
			b.color(F);
			b.box("hat", -4.7f, -9.0f, -4.8f, 9.4f, 9.2f, 9.6f);
			b.color(FD);
			b.box("hat", -4.8f, -9.4f, -2.0f, 9.6f, 1.0f, 7.0f);
			b.box("hat", -4.9f, -9.0f, 2.0f, 9.8f, 8.0f, 3.0f);
			b.color(FL);
			b.box("hat", -3.0f, -5.8f, -6.4f, 6.0f, 4.4f, 1.8f);
			b.color(0xD9A0A0);
			b.box("hat", -1.9f, -4.8f, -7.6f, 3.8f, 2.6f, 1.4f);
			b.color(0x3A2A2A);
			b.box("hat", -1.2f, -4.0f, -7.7f, 0.7f, 0.9f, 0.2f).box("hat", 0.5f, -4.0f, -7.7f, 0.7f, 0.9f, 0.2f);
			b.color(0xF2F2E8);
			b.boxRot("hat", -2.6f, -2.4f, -6.0f, 0, 0, 0.3f, -0.35f, -2.2f, -0.35f, 0.7f, 2.2f, 0.7f);
			b.boxRot("hat", 2.6f, -2.4f, -6.0f, 0, 0, -0.3f, -0.35f, -2.2f, -0.35f, 0.7f, 2.2f, 0.7f);
			b.color(0xBFE8FF).glow(true);
			b.box("hat", -3.6f, -7.2f, -4.95f, 1.6f, 1.0f, 0.2f).box("hat", 2.0f, -7.2f, -4.95f, 1.6f, 1.0f, 0.2f);
			b.color(0x1C1C24).glow(false);
			b.box("hat", -3.0f, -7.1f, -5.0f, 0.6f, 0.8f, 0.15f).box("hat", 2.4f, -7.1f, -5.0f, 0.6f, 0.8f, 0.15f);
			b.color(FD);
			b.boxRot("ear", -3.4f, -9.0f, -1.0f, 0, 0, -0.5f, -1.0f, -2.6f, -0.6f, 2.0f, 2.6f, 1.2f);
			b.boxRot("ear", 3.4f, -9.0f, -1.0f, 0, 0, 0.5f, -1.0f, -2.6f, -0.6f, 2.0f, 2.6f, 1.2f);
		});
		face("slayer_foxmask", "Dämonenjäger: Fuchsmaske", b -> {
			float x = -4.35f;
			b.color(0xF4F1E8);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.6f, -3.0f, -2.6f, 0.6f, 5.6f, 5.2f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -1.6f, -0.6f, -1.2f, 1.1f, 2.2f, 2.4f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.9f, -4.4f, -2.4f, 0.8f, 1.6f, 1.4f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.9f, -4.4f, 1.0f, 0.8f, 1.6f, 1.4f);
			b.color(0xC8102E);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.7f, -2.4f, -1.9f, 0.2f, 0.4f, 1.6f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.7f, -2.4f, 0.3f, 0.2f, 0.4f, 1.6f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.7f, -2.9f, -0.2f, 0.2f, 1.4f, 0.4f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -1.7f, 0.9f, -0.4f, 0.2f, 0.4f, 0.8f);
			b.color(0x1C1C24);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.7f, -1.4f, -2.0f, 0.2f, 0.6f, 1.2f);
			b.boxRot("m", x, -5.5f, 0.5f, 0, 0, 0.15f, -0.7f, -1.4f, 0.8f, 0.2f, 0.6f, 1.2f);
		});
		face("slayer_earrings", "Dämonenjäger: Hanafuda-Ohrringe", b -> {
			for (int s = -1; s <= 1; s += 2) {
				float x = s * 4.25f;
				b.color(0xF4F1E8);
				b.boxRot("ear", x, -3.6f, 0.2f, 0, 0, 0, -0.12f, 0.3f, -0.8f, 0.24f, 3.0f, 1.6f);
				b.color(0xC8102E);
				b.boxRot("ear", x, -3.6f, 0.2f, 0, 0, 0, -0.16f, 1.0f, -0.55f, 0.32f, 1.1f, 1.1f);
				b.color(0x1C1C24);
				b.boxRot("ear", x, -3.6f, 0.2f, 0, 0, 0, -0.18f, 2.3f, -0.7f, 0.36f, 0.35f, 1.4f);
				b.color(0xC9A24B);
				b.boxRot("ear", x, -3.6f, 0.2f, 0, 0, 0, -0.1f, -0.1f, -0.1f, 0.2f, 0.5f, 0.2f);
			}
		});
		weapon("slayer_katana", "Dämonenjäger: Nichirin-Klinge", b -> {
			katana(b, "sw", 4.6f, 10.4f, -0.8f, -0.55f, 0.15f, 0f, 0x1C1C24, 0x2E4A9A, 0xFF5A1A, 11f);
			b.color(0xFFB020).glow(true);
			b.boxRot("sw", 4.6f, 10.4f, -0.8f, -0.55f, 0.15f, 0f, -1.05f, -1.1f, 0.0f, 0.4f, 0.4f, 0.2f);
			b.boxRot("sw", 4.6f, 10.4f, -0.8f, -0.55f, 0.15f, 0f, 0.65f, 0.7f, 0.0f, 0.4f, 0.4f, 0.2f);
			b.glow(false);
			b.color(0xE8E0D0);
			b.box("belt", -4.3f, 9.8f, -2.35f, 8.6f, 1.4f, 4.7f);
		});
		aura("aura_slayer_water", "Dämonenjäger: Wasseratmung", b -> waterRing(b, 0x3E9AF0, 0xEAF6FF));
		aura("aura_slayer_flame", "Dämonenjäger: Flammenatmung", b -> flameAura(b, 0xFF3B1A, 0xFFB020, 0xFF7A1A, 0xFFF0A0));

		// ============================================================ Sakura x Ninja
		weapon("sakura_katana", "Sakura x Ninja: Blüten-Katana", b -> {
			katana(b, "sw", -3.6f, -0.6f, 2.8f, -2.2f, 0f, 0.6f, 0xF7A8C6, 0xFFF6F8, 0xFFD870, 12f);
		});
		aura("aura_sakura_storm", "Sakura x Ninja: Blütensturm", b -> waterRing(b, 0xFFB1CB, 0xFFF6F8));
	}

	private AnimeItems() {
	}
}
