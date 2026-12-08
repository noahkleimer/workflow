package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Alle eingebauten Cosmetics. Alle Designs sind eigene Entwürfe aus einfachen Quadern. */
public final class Cosmetics {
	public static final List<Cosmetic> ALL = new ArrayList<>();
	private static final Map<String, Cosmetic> BY_ID = new HashMap<>();

	public static Cosmetic get(String id) {
		return BY_ID.get(id);
	}

	public static List<Cosmetic> in(Slot slot) {
		List<Cosmetic> out = new ArrayList<>();
		for (Cosmetic c : ALL) {
			if (c.slot == slot) out.add(c);
		}
		return out;
	}

	public static Cosmetic equipped(Slot slot) {
		String id = Config.get().equipped.get(slot.name());
		return id == null ? null : BY_ID.get(id);
	}

	private static void reg(Cosmetic c) {
		ALL.add(c);
		BY_ID.put(c.id, c);
	}

	private static float rad(float deg) {
		return (float) Math.toRadians(deg);
	}

	private static final float PI = (float) Math.PI;

	private static void registerAll() {
		// ------------------------------------------------------------------ HÜTE
		reg(new Cosmetic("crown", "Goldkrone", Slot.HAT, Attach.HEAD, b -> {
			b.color(0xF5C518);
			b.box("c", -4.5f, -9.5f, -4.5f, 9, 2, 1);
			b.box("c", -4.5f, -9.5f, 3.5f, 9, 2, 1);
			b.box("c", -4.5f, -9.5f, -3.5f, 1, 2, 7);
			b.box("c", 3.5f, -9.5f, -3.5f, 1, 2, 7);
			for (float x : new float[]{-4.5f, -0.75f, 3.0f}) {
				b.box("c", x, -11.5f, -4.5f, 1.5f, 2, 1);
				b.box("c", x, -11.5f, 3.5f, 1.5f, 2, 1);
			}
			b.box("c", -4.5f, -11.5f, -0.75f, 1, 2, 1.5f);
			b.box("c", 3.5f, -11.5f, -0.75f, 1, 2, 1.5f);
			b.color(0xE63946).glow(true);
			b.box("g", -0.8f, -9f, -4.7f, 1.6f, 1.2f, 0.4f);
			b.glow(false);
		}));

		reg(new Cosmetic("halo", "Heiligenschein", Slot.HAT, Attach.HEAD, b -> {
			b.color(0xFFE680).glow(true);
			int n = 12;
			for (int i = 0; i < n; i++) {
				float a = (float) (i * 2 * Math.PI / n);
				float cx = 5.2f * (float) Math.cos(a);
				float cz = 5.2f * (float) Math.sin(a);
				b.boxRot("h", cx, -13f, cz, 0, -(a + PI / 2f), 0, -1.5f, -0.3f, -0.5f, 3f, 0.6f, 1f);
			}
		}, (p, t, limb, sneak) -> p.py = p.baseY + (float) Math.sin(t * 2f) * 0.7f));

		reg(new Cosmetic("wizard", "Zauberhut", Slot.HAT, Attach.HEAD, b -> {
			b.color(0x5B2A86);
			b.box("w", -6f, -9f, -6f, 12, 1, 12);
			b.box("w", -4f, -12f, -4f, 8, 3, 8);
			b.box("w", -2.5f, -15f, -2.5f, 5, 3, 5);
			b.box("w", -1.2f, -18f, -1.2f, 2.4f, 3, 2.4f);
			b.color(0xF5C518);
			b.box("w", -4.2f, -10.4f, -4.2f, 8.4f, 1, 8.4f);
			b.glow(true);
			b.box("w", -1f, -11.6f, -4.3f, 2, 2, 0.3f);
			b.glow(false);
		}));

		reg(new Cosmetic("cat_ears", "Katzenohren", Slot.HAT, Attach.HEAD, b -> {
			for (int s = -1; s <= 1; s += 2) {
				float x = s < 0 ? -4f : 2f;
				b.color(0x2B2B2B);
				b.box("e", x, -10f, -3.5f, 2, 2, 1.4f);
				b.box("e", x + 0.5f, -11.3f, -3.2f, 1, 1.3f, 0.8f);
				b.color(0xF48FB1);
				b.box("e", x + 0.4f, -9.6f, -3.9f, 1.2f, 1.2f, 0.4f);
			}
		}));

		reg(new Cosmetic("headset", "Neon-Headset", Slot.HAT, Attach.HEAD, b -> {
			b.color(0x222222);
			b.box("b", -4.8f, -9f, -0.5f, 9.6f, 0.8f, 1);
			b.box("b", 4.0f, -8.4f, -0.5f, 0.8f, 4.6f, 1);
			b.box("b", -4.8f, -8.4f, -0.5f, 0.8f, 4.6f, 1);
			b.color(0x3A3A3A);
			b.box("b", 4.3f, -5.8f, -2f, 1.6f, 3.6f, 4);
			b.box("b", -5.9f, -5.8f, -2f, 1.6f, 3.6f, 4);
			b.rainbow().glow(true);
			b.box("n", 5.9f, -5.2f, -1.4f, 0.3f, 2.4f, 2.8f);
			b.box("n", -6.2f, -5.2f, -1.4f, 0.3f, 2.4f, 2.8f);
			b.glow(false);
		}));

		reg(new Cosmetic("horns", "Teufelshörner", Slot.HAT, Attach.HEAD, b -> {
			b.color(0xC1121F);
			for (int s = -1; s <= 1; s += 2) {
				float x = s < 0 ? -3.4f : 1.8f;
				b.box("h", x, -9.5f, -2f, 1.6f, 1.6f, 1.6f);
				b.box("h", x + 0.3f * s, -10.8f, -1.8f, 1.2f, 1.4f, 1.2f);
				b.box("h", x + 0.6f * s, -12f, -1.6f, 0.8f, 1.3f, 0.8f);
			}
		}));

		// -------------------------------------------------------------- BRILLEN
		reg(new Cosmetic("shades", "Sonnenbrille", Slot.FACE, Attach.HEAD, b -> {
			b.color(0x111111);
			b.box("l", -3.8f, -5f, -4.5f, 3.2f, 2.2f, 0.5f);
			b.box("l", 0.6f, -5f, -4.5f, 3.2f, 2.2f, 0.5f);
			b.color(0x2A2A2A);
			b.box("f", -0.6f, -4.6f, -4.5f, 1.2f, 0.6f, 0.5f);
			b.box("f", -4.5f, -4.7f, -4.5f, 0.4f, 0.6f, 8.5f);
			b.box("f", 4.1f, -4.7f, -4.5f, 0.4f, 0.6f, 8.5f);
		}));

		reg(new Cosmetic("neon_shades", "Neon-Brille", Slot.FACE, Attach.HEAD, b -> {
			b.rainbow().glow(true);
			b.box("l", -3.8f, -5f, -4.5f, 3.2f, 2.2f, 0.5f);
			b.box("l", 0.6f, -5f, -4.5f, 3.2f, 2.2f, 0.5f);
			b.color(0xFFFFFF).glow(false);
			b.box("f", -0.6f, -4.6f, -4.5f, 1.2f, 0.6f, 0.5f);
			b.box("f", -4.5f, -4.7f, -4.5f, 0.4f, 0.6f, 8.5f);
			b.box("f", 4.1f, -4.7f, -4.5f, 0.4f, 0.6f, 8.5f);
		}));

		// --------------------------------------------------------------- KETTEN
		reg(new Cosmetic("gold_chain", "Goldkette", Slot.CHAIN, Attach.BODY, b -> {
			vChain(b, 0xF5C518, 2.4f, -2.5f, 6f, 7, 1.1f, false);
		}));

		reg(new Cosmetic("silver_chain", "Silberkette", Slot.CHAIN, Attach.BODY, b -> {
			vChain(b, 0xCFD8DC, 2.4f, -2.5f, 5f, 6, 0.9f, false);
		}));

		reg(new Cosmetic("diamond_chain", "Diamantkette", Slot.CHAIN, Attach.BODY, b -> {
			vChain(b, 0xF5C518, 2.4f, -2.5f, 6.5f, 7, 1.1f, false);
			b.color(0x4DD0E1).glow(true);
			b.cube("d", 0, 7.8f, -2.7f, 2.4f, PI / 4f);
			b.cube("d", -1.7f, 3.6f, -2.7f, 0.9f, PI / 4f);
			b.cube("d", 1.7f, 3.6f, -2.7f, 0.9f, PI / 4f);
			b.glow(false);
		}));

		reg(new Cosmetic("layered_chains", "Doppelketten", Slot.CHAIN, Attach.BODY, b -> {
			vChain(b, 0xF5C518, 2.6f, -2.6f, 7f, 8, 1.0f, false);
			vChain(b, 0xCFD8DC, 2.3f, -2.3f, 3.5f, 5, 0.8f, false);
		}));

		reg(new Cosmetic("neon_chain", "Neon-Kette", Slot.CHAIN, Attach.BODY, b -> {
			vChain(b, 0xFFFFFF, 2.4f, -2.5f, 6f, 7, 1.1f, true);
		}));

		// ----------------------------------------------------- CAPES & FLÜGEL
		reg(new Cosmetic("angel_wings", "Engelsflügel", Slot.BACK, Attach.BODY,
				b -> {
					wing(b, -1, 0xFFFFFF, 0xF3E9D2, ANGEL, false);
					wing(b, 1, 0xFFFFFF, 0xF3E9D2, ANGEL, false);
				}, WING_FLAP));

		reg(new Cosmetic("demon_wings", "Dämonenflügel", Slot.BACK, Attach.BODY,
				b -> {
					wing(b, -1, 0x2B0A0A, 0x8E1B1B, DEMON, false);
					wing(b, 1, 0x2B0A0A, 0x8E1B1B, DEMON, false);
				}, WING_FLAP));

		reg(new Cosmetic("butterfly_wings", "Schmetterlingsflügel", Slot.BACK, Attach.BODY,
				b -> {
					wing(b, -1, 0xFFFFFF, 0xFFFFFF, BUTTERFLY, true);
					wing(b, 1, 0xFFFFFF, 0xFFFFFF, BUTTERFLY, true);
				}, WING_FLAP));

		reg(new Cosmetic("cape_royal", "Königscape", Slot.BACK, Attach.BODY,
				b -> cape(b, 0xB71C1C, 0xF5F5F5, false), CAPE_SWING));

		reg(new Cosmetic("cape_midnight", "Mitternachtscape", Slot.BACK, Attach.BODY,
				b -> cape(b, 0x0D1B4C, 0x5C6BC0, false), CAPE_SWING));

		reg(new Cosmetic("cape_rainbow", "Regenbogencape", Slot.BACK, Attach.BODY,
				b -> cape(b, 0xFFFFFF, 0xFFFFFF, true), CAPE_SWING));
	}

	// ------------------------------------------------------------------ Helfer

	/** V-förmige Kette auf der Brust mit alternierend gedrehten Gliedern, plus Nacken-Ring. */
	private static void vChain(PieceBuilder b, int rgb, float startX, float z, float length, int links,
							   float size, boolean rainbow) {
		if (rainbow) b.rainbow().glow(true); else b.color(rgb);
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i <= links; i++) {
				if (i == links && s == 1) continue;
				float u = i / (float) links;
				float x = s * startX * (1f - u);
				float y = 0.2f + length * u;
				b.cube("k", x, y, z, size, (i % 2 == 0) ? 0f : PI / 4f);
			}
		}
		// Nackenring: hinten und über die Schultern
		b.box("k", -startX, 0f, 2.0f, startX * 2f, 0.8f, 0.6f);
		b.box("k", -startX - 0.3f, 0f, -2.4f, 0.6f, 0.8f, 4.8f);
		b.box("k", startX - 0.3f, 0f, -2.4f, 0.6f, 0.8f, 4.8f);
		b.glow(false);
	}

	/** Flügel-Stufen: {Länge, y-Offset, Höhe}. */
	private static final float[][] ANGEL = {{18, 0, 2.5f}, {16, 2.5f, 2.5f}, {13, 5, 2.5f}, {9, 7.5f, 2.5f}, {5, 10, 2f}};
	private static final float[][] DEMON = {{20, -1, 1.2f}, {18, 0.2f, 4}, {14, 4.2f, 4}, {9, 8.2f, 3}, {4, 11.2f, 2}};
	private static final float[][] BUTTERFLY = {{14, -3, 7}, {10, 4, 3}, {9, 7, 5}};

	private static final Cosmetic.Anim WING_FLAP = (p, t, limb, sneak) -> {
		float a = 0.35f + 0.22f * (float) Math.sin(t * 3.2f) + limb * 0.25f + (sneak ? 0.3f : 0f);
		p.ry = p.tag.equals("wr") ? a : -a;
	};

	private static final Cosmetic.Anim CAPE_SWING = (p, t, limb, sneak) ->
			p.rx = rad(6f + limb * 50f + (float) Math.sin(t * 1.7f) * 1.5f + (sneak ? 25f : 0f));

	private static void wing(PieceBuilder b, int side, int c1, int c2, float[][] tiers, boolean rainbow) {
		String tag = side < 0 ? "wr" : "wl";
		float px = side * 1.2f, py = 1.0f, pz = 2.8f;
		for (int i = 0; i < tiers.length; i++) {
			float len = tiers[i][0], y = tiers[i][1], h = tiers[i][2];
			if (rainbow) b.rainbow().glow(true); else b.color(i == 0 ? c1 : c2);
			float x = side < 0 ? -len : 0f;
			b.boxAt(tag, px, py, pz, x, y, -0.4f, len, h, 0.8f);
		}
		b.glow(false);
	}

	private static void cape(PieceBuilder b, int main, int trim, boolean rainbow) {
		if (rainbow) b.rainbow(); else b.color(main);
		b.boxAt("cape", 0, 0.3f, 2.1f, -5f, 0, 0, 10, 16, 0.6f);
		b.color(trim);
		b.boxAt("cape", 0, 0.3f, 2.1f, -5.05f, 14f, -0.05f, 10.1f, 2f, 0.7f);
	}

	// Muss am Ende stehen, damit alle statischen Felder oben schon initialisiert sind.
	static {
		registerAll();
	}

	private Cosmetics() {
	}
}
