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

	private static final float PI = (float) Math.PI;
	private static final int RED = 0xC8312F, DARK = 0x8F1F1F, DEEP = 0x6E1414, CREAM = 0xF4E9D0;

	/** Vier Wände um den Kopf (Ring), r = halbe Außenbreite, thick = Wandstärke. */
	private static void ring(PieceBuilder b, String tag, float y, float h, float r, float thick) {
		b.box(tag, -r, y, -r, 2 * r, h, thick);
		b.box(tag, -r, y, r - thick, 2 * r, h, thick);
		b.box(tag, -r, y, -r + thick, thick, h, 2 * r - 2 * thick);
		b.box(tag, r - thick, y, -r + thick, thick, h, 2 * r - 2 * thick);
	}

	/** Flatterndes Ende aus 3 Segmenten; Position/Winkel setzt tail(). */
	private static void tailPiece(PieceBuilder b, int side, float[] widths, float len) {
		String s = side < 0 ? "A" : "B";
		for (int i = 0; i < widths.length; i++) {
			b.color(i == widths.length - 1 ? DARK : RED);
			b.boxAt("t" + s + i, side * 0.8f, -6.9f, 5.0f, -widths[i] / 2f, 0f, -0.2f, widths[i], len + 0.15f, 0.4f);
		}
		// Muster auf dem mittleren Segment ist Teil der Segment-Farbe; kleiner Zierstreifen am Ende
		b.color(CREAM);
		b.boxAt("t" + s + (widths.length - 1), side * 0.8f, -6.9f, 5.0f,
				-widths[widths.length - 1] / 2f, len * 0.35f, -0.25f, widths[widths.length - 1], 0.3f, 0.5f);
	}

	/** Kettenartige Wellenbewegung: jedes Segment hängt am Ende des vorherigen. */
	private static void tail(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		if (p.tag.length() != 3 || p.tag.charAt(0) != 't') return;
		int side = p.tag.charAt(1) == 'A' ? -1 : 1;
		int idx = p.tag.charAt(2) - '0';
		float y = -6.9f, z = 5.0f, len = 1.8f;
		for (int j = 0; j <= idx; j++) {
			float th = 0.35f + limb * 0.5f + (sneak ? 0.2f : 0f)
					+ (float) Math.sin(t * 3.2f - j * 0.8f + (side < 0 ? 0f : 1.3f)) * (0.12f + 0.1f * j);
			if (j == idx) {
				p.py = y;
				p.pz = z;
				p.rx = th;
				p.rz = side * 0.12f * (float) Math.sin(t * 2.1f + j);
				return;
			}
			y += len * (float) Math.cos(th);
			z += len * (float) Math.sin(th);
		}
	}

	private static void registerAll() {
		reg(new Cosmetic("bandana", "Bandana", Slot.HAT, Attach.HEAD, b -> {
			// Grundband
			b.color(RED);
			ring(b, "band", -7.8f, 1.9f, 4.4f, 0.5f);
			// Säume oben und unten (stehen minimal vor)
			b.color(DARK);
			ring(b, "hem", -7.85f, 0.35f, 4.45f, 0.5f);
			ring(b, "hem", -6.2f, 0.35f, 4.45f, 0.5f);
			// Falten-Linien vorne und hinten
			b.color(DEEP);
			for (float x : new float[]{-2.4f, 0f, 2.4f}) {
				b.box("fold", x - 0.05f, -7.5f, -4.5f, 0.1f, 1.3f, 0.1f);
			}
			// Muster: Punktereihe, Mittelraute, Seitenpunkte
			b.color(CREAM);
			for (float x : new float[]{-3.4f, -1.2f, 1.2f, 3.4f}) {
				b.box("dot", x - 0.3f, -7.45f, -4.6f, 0.6f, 0.6f, 0.15f);
			}
			b.cube("dia", 0f, -6.95f, -4.6f, 1.1f, PI / 4f);
			for (float z : new float[]{-2f, 0f, 2f}) {
				b.box("dot", -4.6f, -7.2f, z - 0.3f, 0.15f, 0.6f, 0.6f);
				b.box("dot", 4.45f, -7.2f, z - 0.3f, 0.15f, 0.6f, 0.6f);
			}
			b.color(RED);
			b.cube("dia", 0f, -6.95f, -4.68f, 0.5f, PI / 4f);
			// Knoten hinten mit Schlaufen
			b.color(DARK);
			b.box("knot", -1.1f, -7.6f, 4.4f, 2.2f, 1.6f, 1.1f);
			b.color(RED);
			b.boxRot("loop", -1.4f, -7.0f, 4.9f, 0, 0, -0.5f, -1.8f, -0.7f, -0.3f, 1.8f, 1.4f, 0.6f);
			b.boxRot("loop", 1.4f, -7.0f, 4.9f, 0, 0, 0.5f, 0f, -0.7f, -0.3f, 1.8f, 1.4f, 0.6f);
			b.color(DEEP);
			b.box("knot", -0.35f, -7.4f, 5.45f, 0.7f, 1.2f, 0.15f);
			// zwei flatternde Enden
			tailPiece(b, -1, new float[]{1.7f, 1.5f, 1.2f}, 1.8f);
			tailPiece(b, 1, new float[]{1.7f, 1.5f, 1.2f}, 1.8f);
		}, Cosmetics::tail));
	}

	static {
		registerAll();
	}

	private Cosmetics() {
	}
}
