package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Alle eingebauten Cosmetics. Aktuell nur das Bandana (eigener Entwurf aus Quadern). */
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

	private static void registerAll() {
		reg(new Cosmetic("bandana", "Bandana", Slot.HAT, Attach.HEAD, b -> {
			// Band um die Stirn
			b.color(0xC62828);
			b.box("band", -4.4f, -7.8f, -4.4f, 8.8f, 1.9f, 0.5f);
			b.box("band", -4.4f, -7.8f, 3.9f, 8.8f, 1.9f, 0.5f);
			b.box("band", -4.4f, -7.8f, -3.9f, 0.5f, 1.9f, 7.8f);
			b.box("band", 3.9f, -7.8f, -3.9f, 0.5f, 1.9f, 7.8f);
			// weiße Punkte vorne
			b.color(0xFFFFFF);
			for (float x : new float[]{-3.2f, -1.2f, 0.8f, 2.8f}) {
				b.box("dot", x, -7.1f, -4.55f, 0.6f, 0.6f, 0.2f);
			}
			// Knoten und zwei wehende Enden hinten
			b.color(0x9E1B1B);
			b.box("knot", -0.8f, -7.4f, 4.4f, 1.6f, 1.4f, 1f);
			b.color(0xC62828);
			b.boxAt("tail", -0.6f, -6.8f, 5.2f, -0.9f, 0f, 0f, 1.4f, 4.5f, 0.4f);
			b.boxAt("tail2", 0.6f, -6.8f, 5.2f, -0.5f, 0f, 0f, 1.4f, 3.5f, 0.4f);
		}, (p, t, limb, sneak) -> {
			float sway = (float) Math.sin(t * 3f + (p.tag.equals("tail2") ? 1.2f : 0f));
			if (p.tag.startsWith("tail")) {
				p.rx = 0.25f + limb * 0.5f + sway * 0.1f;
				p.rz = sway * 0.15f * (p.tag.equals("tail") ? 1f : -1f);
			}
		}));
	}

	static {
		registerAll();
	}

	private Cosmetics() {
	}
}
