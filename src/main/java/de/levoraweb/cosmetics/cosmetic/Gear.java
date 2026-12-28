package de.levoraweb.cosmetics.cosmetic;

/** Ketten und Flügel: Registrierung und Animation (Modelle: tools/cosmetic-gen/gear.py). */
final class Gear {
	private static float sin(float a) {
		return (float) Math.sin(a);
	}

	static void register() {
		Cosmetics.add(new Cosmetic("chain_water", "Schwertblatt-Kordel", Slot.CHAIN, Model.load("chain_water"), null, (p, m) -> {
			Pose.B b = p.get("pend"), q = p.get("tassel");
			b.rx += m.swingX;
			b.rz += m.swingZ;
			q.rx += m.swingX * 0.6f;
			q.rz += m.swingZ * 0.7f + sin(m.t * 2.3f) * 0.05f;
		}, 0xF2C652), 700, "Demon Slayer");
		Cosmetics.add(new Cosmetic("wings_water", "Wellenschwingen", Slot.WINGS, Model.load("wings_water"), null, (p, m) -> {
			// Schlag läuft als Welle von der Wurzel zur Spitze; Schleichen klappt ein, Fallen spannt auf
			for (int i = 0; i < 4; i++) {
				float ph = m.flapPhase - i * 0.35f;
				float a = sin(ph) * m.flapAmp + m.glide * 0.16f - m.fold * (0.75f - i * 0.12f);
				float b = sin(ph - 0.8f) * (0.05f + m.flapAmp * 0.8f) - m.fold * 0.35f;
				float c = sin(ph - 1.7f) * (0.08f + m.flapAmp);
				for (int s = 0; s < 2; s++) {
					String n = s == 0 ? "L_" : "R_";
					float k = s == 0 ? -1f : 1f;
					p.get(n + "a" + i).rz += k * a;
					p.get(n + "a" + i).ry += k * (m.fold * 0.5f - sin(ph - 0.4f) * m.flapAmp * 0.5f);
					p.get(n + "b" + i).rz += k * b;
					p.get(n + "c" + i).rz += k * c;
				}
			}
		}, 0x2F86C8), 1500, "Demon Slayer");
	}

	private Gear() {
	}
}
