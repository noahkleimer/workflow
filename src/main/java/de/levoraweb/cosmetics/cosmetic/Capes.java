package de.levoraweb.cosmetics.cosmetic;

/**
 * Capes: 8 Stoff-Segmente, jedes mit eigener Feder (siehe {@link Physics}): Fahrtwind hebt das Cape,
 * Bremsen schleudert es nach vorne, außen schwingt es lockerer nach als oben. Außenseite und Futter
 * kommen aus einer animierten Textur (160x128, 6 Frames: links das Motiv, rechts das Futter),
 * generiert von tools/cosmetic-gen.
 */
final class Capes {
	static final int SEGS = Motion.CAPE_SEGS;
	static final float LEN = 16.4f / SEGS, W = 10.6f;
	private static final float TOP_Y = 0.2f, TOP_Z = 2.15f;
	/** Dicke: Außenstoff und Futter. */
	private static final float OUTER = 0.34f, LINING = 0.14f;

	private static void cape(String id, String name, String theme, int price, int clasp, int claspDark) {
		Cosmetics.add(new Cosmetic(id, name, Slot.BACK, Attach.BODY, b -> model(b, id + "_#", clasp, claspDark),
				Capes::anim), price, theme);
	}

	static void model(PieceBuilder b, String tex, int clasp, int claspDark) {
		b.texture(tex).color(0xFFFFFF);
		for (int j = 0; j < SEGS; j++) {
			float v0 = j / (float) SEGS, v1 = (j + 1) / (float) SEGS;
			// Außenstoff (Motiv) – leicht überlappend, damit beim Knicken keine Spalten entstehen
			b.uv(0f, v0, 0.5f, v1);
			b.boxAt("c" + j, 0, TOP_Y, TOP_Z, -W / 2f, 0, 0, W, LEN + 0.08f, OUTER);
			// Futter zum Körper hin
			b.uv(0.5f, v0, 1f, v1);
			b.boxAt("c" + j, 0, TOP_Y, TOP_Z, -W / 2f + 0.05f, 0, -LINING, W - 0.1f, LEN + 0.08f, LINING);
		}
		// Kragen: Stehkragen hinten, Stoff über den Schultern (oberste Texturzeile)
		b.uv(0.04f, 0f, 0.46f, 0.02f);
		b.box("k", -5.3f, -1.5f, 1.85f, 10.6f, 1.9f, 0.6f);
		b.uv(0.54f, 0f, 0.96f, 0.02f);
		b.box("k", -5.1f, -1.4f, 1.6f, 10.2f, 1.6f, 0.26f);
		b.uv(0.0f, 0f, 0.12f, 0.02f);
		b.box("k", -5.45f, -0.55f, -2.35f, 2.7f, 0.75f, 4.5f);
		b.uv(0.38f, 0f, 0.5f, 0.02f);
		b.box("k", 2.75f, -0.55f, -2.35f, 2.7f, 0.75f, 4.5f);
		// Schließen vorne mit Kette dazwischen
		b.noUv().color(clasp).glow(false);
		b.box("k", -3.75f, -0.45f, -2.6f, 1.3f, 1.3f, 0.35f);
		b.box("k", 2.45f, -0.45f, -2.6f, 1.3f, 1.3f, 0.35f);
		b.color(claspDark);
		b.box("k", -3.45f, -0.15f, -2.7f, 0.7f, 0.7f, 0.15f);
		b.box("k", 2.75f, -0.15f, -2.7f, 0.7f, 0.7f, 0.15f);
		for (int i = 0; i < 6; i++) {
			float x = -2.3f + i * 0.8f;
			float y = 0.25f + (float) Math.sin(i / 5f * Math.PI) * 0.55f;
			b.color(i % 2 == 0 ? clasp : claspDark);
			b.box("k", x, y, -2.65f, 0.7f, 0.32f, 0.2f);
		}
	}

	/** Segmente als Kette: jedes Segment beginnt am Ende des vorigen, Winkel aus der Physik. */
	static void anim(Cosmetic.Piece p, Motion m) {
		String tag = p.tag;
		if (tag.length() != 2 || tag.charAt(0) != 'c') return;
		int idx = tag.charAt(1) - '0';
		if (idx < 0 || idx >= SEGS) return;
		float x = 0f, y = TOP_Y, z = TOP_Z;
		for (int j = 0; j < idx; j++) {
			float th = m.cape[j];
			float sd = m.capeSide * (j + 1) / SEGS;
			float c = (float) Math.cos(th);
			y += LEN * c * (float) Math.cos(sd);
			z += LEN * (float) Math.sin(th);
			x -= LEN * c * (float) Math.sin(sd);
		}
		p.px = x;
		p.py = y;
		p.pz = z;
		p.rx = m.cape[idx];
		p.rz = m.capeSide * (idx + 1) / SEGS;
	}

	static void register() {
		cape("cape_pirate", "Strohhut-Flagge", "One Piece", 900, 0xE9C46A, 0x9A7A2A);
		cape("cape_swords", "Drei-Schwerter-Cape", "One Piece", 900, 0x2F6B3A, 0x1A3E22);
		cape("cape_fire", "Feuerfaust-Cape", "One Piece", 1000, 0xF08A24, 0x8A420A);
		cape("cape_egoist", "Ego-Trikot", "Blue Lock", 1000, 0x1E4FD8, 0x0C2266);
		cape("cape_monster", "Monster-Cape", "Blue Lock", 1000, 0xF2C21E, 0x8A6A08);
	}

	private Capes() {
	}
}
