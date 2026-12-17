package de.levoraweb.cosmetics.cosmetic;

/**
 * Capes: 4 Stoff-Segmente mit Wellen-Physik, Kragen über den Schultern. Das Motiv kommt aus einer
 * animierten Textur (80x128, 6 Frames: textures/NAME_0..5.png), generiert von tools/cosmetic-gen.
 */
final class Capes {
	static final int SEGS = 4;
	static final float LEN = 4.05f, W = 10.4f;

	private static void cape(String id, String name, String theme, int price, boolean glow) {
		Cosmetics.add(new Cosmetic(id, name, Slot.BACK, Attach.BODY, b -> model(b, id + "_#", glow), Capes::anim),
				price, theme);
	}

	static void model(PieceBuilder b, String tex, boolean glow) {
		b.texture(tex).color(0xFFFFFF).glow(glow);
		for (int j = 0; j < SEGS; j++) {
			b.uv(0, j / (float) SEGS, 1, (j + 1) / (float) SEGS);
			b.boxAt("c" + j, 0, 0.3f + j * LEN, 2.1f, -W / 2f, 0, 0, W, LEN + 0.05f, 0.55f);
		}
		// Kragen: oberster Texturstreifen, liegt über den Schultern
		b.glow(false);
		b.uv(0.05f, 0f, 0.95f, 0.03f);
		b.box("cl", -5.4f, -0.45f, 1.6f, 10.8f, 0.9f, 1.3f);
		b.uv(0.0f, 0f, 0.15f, 0.03f);
		b.box("cl", -5.4f, -0.4f, -2.4f, 2.6f, 0.6f, 4.2f);
		b.uv(0.85f, 0f, 1.0f, 0.03f);
		b.box("cl", 2.8f, -0.4f, -2.4f, 2.6f, 0.6f, 4.2f);
		// Schließe vorne
		b.noUv().color(0xD4AF37).glow(true);
		b.box("cl", -3.6f, -0.2f, -2.55f, 1.0f, 1.0f, 0.3f);
		b.box("cl", 2.6f, -0.2f, -2.55f, 1.0f, 1.0f, 0.3f);
	}

	/** Stoff-Physik light: Segmentwinkel aus Laufen, Schleichen und einer nach unten laufenden Welle. */
	static void anim(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		if (p.tag.length() != 2 || p.tag.charAt(0) != 'c' || !Character.isDigit(p.tag.charAt(1))) return;
		int idx = p.tag.charAt(1) - '0';
		float y = 0.3f, z = 2.1f;
		float base = (float) Math.toRadians(5f + limb * 62f + (sneak ? 22f : 0f));
		float speed = 2.0f + limb * 7f;
		for (int j = 0; j <= idx; j++) {
			float lag = (float) Math.toRadians(j * (3f + limb * 4f));
			float wave = (float) Math.sin(t * speed - j * 1.1f) * (0.035f + 0.03f * j) * (0.6f + limb);
			float th = base + lag + wave;
			if (j == idx) {
				p.py = y;
				p.pz = z;
				p.rx = th;
				p.rz = (float) Math.sin(t * 1.3f - j * 0.7f) * 0.025f * j;
				return;
			}
			y += LEN * (float) Math.cos(th);
			z += LEN * (float) Math.sin(th);
		}
	}

	static void register() {
		cape("cape_levora", "Levora Classic", "Levora", 0, false);
		cape("cape_pirate", "Strohhut-Flagge", "One Piece", 900, false);
		cape("cape_ninja", "Rote Wolken", "Naruto", 900, false);
		cape("cape_saiyan", "Ki-Explosion", "Dragon Ball", 1000, true);
		cape("cape_domain", "Unendliche Leere", "Jujutsu Kaisen", 1100, true);
		cape("cape_haori", "Wasser-Haori", "Demon Slayer", 900, false);
		cape("cape_godspeed", "Godspeed", "Hunter x Hunter", 1000, true);
		cape("cape_heaven", "Himmelsmantel", "Levora", 700, false);
		cape("cape_phoenix", "Phönixfeuer", "One Piece", 1200, true);
		cape("cape_galaxy", "Galaxie", "Levora", 800, true);
		cape("cape_sakura", "Kirschblüten", "Levora", 600, false);
		cape("cape_dragon", "Goldener Drache", "Levora", 1000, false);
		cape("cape_scout", "Aufklärungstrupp", "Attack on Titan", 900, false);
		cape("cape_shinigami", "Kapitäns-Haori", "Bleach", 1000, false);
		cape("cape_devil", "Teufelsjäger", "Chainsaw Man", 1000, false);
		cape("cape_stonks", "Stonks", "Memes", 700, true);
		cape("cape_aurora", "Polarlicht", "Levora", 900, true);
		cape("cape_neon", "Neon-Sonnenuntergang", "Levora", 900, true);
		cape("cape_ocean", "Ozeanwellen", "Levora", 700, false);
		cape("cape_klm", "KLM Cape", "KLM", 0, true);

		// ------------------------------------------------------------ Update: Winter, Gamer, Weltraum, Anime
		cape("cape_winter", "Winternacht", "Winter", 500, false);
		cape("cape_matrix", "Code-Regen", "Gamer", 800, true);
		cape("cape_rgb", "RGB-Gaming", "Gamer", 900, true);
		cape("cape_lava", "Lavastrom", "Levora", 900, true);
		cape("cape_space", "Weltraum-Mission", "Weltraum", 800, false);
		cape("cape_moon", "Mondnacht", "Weltraum", 650, false);
		cape("cape_checker", "Zielflagge", "Memes", 400, false);
		cape("cape_thunder", "Gewittersturm", "Levora", 900, true);
		cape("cape_camo", "Tarnmuster", "Memes", 350, false);
		cape("cape_ink", "Tusche-Drache", "Anime", 1000, false);
	}

	private Capes() {
	}
}
