package de.levoraweb.cosmetics.cosmetic;

/** Capes: Stoffnetz plus Kragen-Modell (Texturen und Modelle: tools/cosmetic-gen/cloaks.py). */
final class Capes {
	static void register() {
		Cosmetics.add(new Cosmetic("cape_water", "Wellenmantel", Slot.BACK, Model.load("cape_water"),
				new Cloth("cape_water_cloth", 8, 7f, false, 9.4f, 12.4f, 17.5f, 0.55f, 0.22f), (p, m) -> {
			for (String n : new String[]{"tassel_l", "tassel_r"}) {
				Pose.B b = p.get(n);
				b.rx += m.swingX;
				b.rz += m.swingZ + (n.endsWith("l") ? -0.08f : 0.08f);
			}
		}, 0x2F7BBB), 1200, "Demon Slayer");
	}

	private Capes() {
	}
}
