package de.levoraweb.cosmetics.cosmetic;

/** Hüte, Haare und Masken: Registrierung und Animation (Modelle: tools/cosmetic-gen/hats.py). */
final class Hats {
	private static void hat(String id, String name, String theme, int price, int color, Cosmetic.Anim anim) {
		Cosmetics.add(new Cosmetic(id, name, Slot.HAT, Model.load(id), null, anim, color), price, theme);
	}

	static void register() {
		hat("hat_water", "Burgunder-Mähne", "Demon Slayer", 900, 0x6E2027, (p, m) -> {
			// Ohrringe pendeln und bleiben senkrecht, wenn man rennt oder bremst
			for (String n : new String[]{"ear_l", "ear_r"}) {
				Pose.B b = p.get(n);
				b.rx += m.swingX * 0.9f;
				b.rz += m.swingZ * 0.9f + (float) Math.sin(m.t * 2.1f) * 0.03f;
			}
		});
	}

	private Hats() {
	}
}
