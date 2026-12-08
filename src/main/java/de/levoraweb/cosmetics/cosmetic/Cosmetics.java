package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Alle eingebauten Cosmetics. Bandana und Kette (eigene Anime-Entwürfe aus Quadern). */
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
	private static final int PINK = 0xF48FB1, ROSE = 0xC2185B, SNOW = 0xFFF5F8, SILVER = 0xD5DAE3,
			GOLD = 0xFFD54F, CYAN = 0x7EE8FA, INK = 0x3B1B5E;

	private static void ring(PieceBuilder b, String tag, float y, float h, float r, float thick) {
		b.box(tag, -r, y, -r, 2 * r, h, thick);
		b.box(tag, -r, y, r - thick, 2 * r, h, thick);
		b.box(tag, -r, y, -r + thick, thick, h, 2 * r - 2 * thick);
		b.box(tag, r - thick, y, -r + thick, thick, h, 2 * r - 2 * thick);
	}

	/** Sakura-Blüte (5 Blätter + gelbes Zentrum) auf der Vorderseite. */
	private static void flowerFront(PieceBuilder b, float cx, float cy, float z) {
		b.color(SNOW);
		for (int i = 0; i < 5; i++) {
			float a = i * 2f * PI / 5f - PI / 2f;
			b.cube("fl", cx + 0.75f * (float) Math.cos(a), cy + 0.75f * (float) Math.sin(a), z, 0.7f, a);
		}
		b.color(GOLD);
		b.cube("fl", cx, cy, z - 0.05f, 0.55f, PI / 4f);
	}

	/** Sakura-Blüte seitlich (side -1 = rechte Kopfseite, +1 = linke). */
	private static void flowerSide(PieceBuilder b, int side, float cy, float cz) {
		float x = side * 4.5f;
		b.color(SNOW);
		for (int i = 0; i < 5; i++) {
			float a = i * 2f * PI / 5f - PI / 2f;
			b.boxRot("fl", x, cy + 0.75f * (float) Math.sin(a), cz + 0.75f * (float) Math.cos(a),
					0, 0, 0, -0.1f, -0.35f, -0.35f, 0.25f, 0.7f, 0.7f);
		}
		b.color(GOLD);
		b.box("fl", x - 0.1f, cy - 0.3f, cz - 0.3f, 0.3f, 0.6f, 0.6f);
	}

	private static void tailPiece(PieceBuilder b, int side, float[] widths, float len) {
		String s = side < 0 ? "A" : "B";
		for (int i = 0; i < widths.length; i++) {
			b.color(i == widths.length - 1 ? SNOW : (i % 2 == 0 ? PINK : 0xF8A9C4));
			b.boxAt("t" + s + i, side * 0.8f, -6.9f, 5.0f, -widths[i] / 2f, 0f, -0.2f, widths[i], len + 0.15f, 0.4f);
		}
		b.color(ROSE);
		int last = widths.length - 1;
		b.boxAt("t" + s + last, side * 0.8f, -6.9f, 5.0f, -widths[last] / 2f, len * 0.7f, -0.25f, widths[last], 0.3f, 0.5f);
	}

	private static void tail(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		if (p.tag.length() == 3 && p.tag.charAt(0) == 't') {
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
		} else if (p.tag.startsWith("sp")) {
			int i = p.tag.charAt(2) - '0';
			float a = t * 1.4f + i * 2.094f;
			p.px = (float) Math.cos(a) * 6.8f;
			p.pz = (float) Math.sin(a) * 6.8f;
			p.py = -11f + (float) Math.sin(t * 3f + i) * 0.9f;
			p.ry = t * 2f;
			p.rx = t * 1.3f;
		}
	}

	private static void vChain(PieceBuilder b, float startX, float z, float length, int links, float size) {
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i <= links; i++) {
				if (i == links && s == 1) continue;
				b.color(i % 3 == 2 ? PINK : SILVER);
				float u = i / (float) links;
				b.cube("k", s * startX * (1f - u), 0.2f + length * u, z, size, (i % 2 == 0) ? 0f : PI / 4f);
			}
		}
		b.color(SILVER);
		b.box("k", -startX, 0f, 2.0f, startX * 2f, 0.8f, 0.6f);
		b.box("k", -startX - 0.3f, 0f, -2.4f, 0.6f, 0.8f, 4.8f);
		b.box("k", startX - 0.3f, 0f, -2.4f, 0.6f, 0.8f, 4.8f);
	}

	private static void registerAll() {
		// ------------------------------------------------ Anime-Bandana (Sakura)
		reg(new Cosmetic("bandana", "Sakura-Bandana", Slot.HAT, Attach.HEAD, b -> {
			b.color(PINK);
			ring(b, "band", -7.8f, 1.9f, 4.4f, 0.5f);
			b.color(ROSE);
			ring(b, "hem", -7.85f, 0.35f, 4.45f, 0.5f);
			ring(b, "hem", -6.2f, 0.35f, 4.45f, 0.5f);
			// Metallplatte mit Stern vorne
			b.color(0x9AA3B5);
			b.box("plate", -2.7f, -7.9f, -4.65f, 5.4f, 1.9f, 0.3f);
			b.color(SILVER);
			b.box("plate", -2.4f, -7.6f, -4.75f, 4.8f, 1.3f, 0.2f);
			b.color(GOLD).glow(true);
			b.cube("star", 0f, -6.95f, -4.9f, 1.0f, PI / 4f);
			b.cube("star", 0f, -6.95f, -4.92f, 1.0f, 0f);
			b.glow(false);
			// Blüten
			flowerFront(b, -3.6f, -6.9f, -4.6f);
			flowerFront(b, 3.6f, -6.9f, -4.6f);
			flowerSide(b, -1, -6.9f, -1.5f);
			flowerSide(b, 1, -6.9f, -1.5f);
			flowerSide(b, -1, -6.9f, 1.8f);
			flowerSide(b, 1, -6.9f, 1.8f);
			// Knoten
			b.color(ROSE);
			b.box("knot", -1.1f, -7.6f, 4.4f, 2.2f, 1.6f, 1.1f);
			b.color(PINK);
			b.boxRot("loop", -1.4f, -7.0f, 4.9f, 0, 0, -0.5f, -2.2f, -0.9f, -0.3f, 2.2f, 1.8f, 0.6f);
			b.boxRot("loop", 1.4f, -7.0f, 4.9f, 0, 0, 0.5f, 0f, -0.9f, -0.3f, 2.2f, 1.8f, 0.6f);
			// lange, weiche Enden (4 Segmente)
			float[] w = {1.7f, 1.6f, 1.4f, 1.2f};
			tailPiece(b, -1, w, 1.8f);
			tailPiece(b, 1, w, 1.8f);
			// schwebende Glitzer
			int[] cols = {0xFFB7D5, CYAN, GOLD};
			for (int i = 0; i < 3; i++) {
				b.color(cols[i]).glow(true);
				b.boxRot("sp" + i, 0, -11f, 0, 0, 0, PI / 4f, -0.45f, -0.45f, -0.45f, 0.9f, 0.9f, 0.9f);
			}
			b.glow(false);
		}, Cosmetics::tail));

		// ------------------------------------------------ Chibi-Kette
		reg(new Cosmetic("chibi_chain", "Chibi-Kette", Slot.CHAIN, Attach.BODY, b -> {
			vChain(b, 2.4f, -2.5f, 6f, 7, 1.0f);
			float px = 0f, py = 6.1f, pz = -2.6f; // Aufhängepunkt des Anhängers
			b.color(GOLD);
			b.boxRot("pend", px, py, pz, 0, 0, PI / 4f, -0.5f, -0.5f, -0.3f, 1f, 1f, 0.6f);
			b.color(PINK);
			b.boxAt("pend", px, py, pz, -1.7f, 0.5f, -0.1f, 3.4f, 3.5f, 0.5f);        // Haare hinten
			b.boxAt("pend", px, py, pz, -1.7f, -0.2f, -0.1f, 0.9f, 1.1f, 0.5f);       // Katzenohr links
			b.boxAt("pend", px, py, pz, 0.8f, -0.2f, -0.1f, 0.9f, 1.1f, 0.5f);        // Katzenohr rechts
			b.color(0xFFE0C2);
			b.boxAt("pend", px, py, pz, -1.4f, 1.3f, -0.4f, 2.8f, 2.4f, 0.4f);        // Gesicht
			b.color(PINK);
			b.boxAt("pend", px, py, pz, -1.7f, 0.8f, -0.55f, 3.4f, 0.9f, 0.3f);       // Pony
			b.boxAt("pend", px, py, pz, -1.7f, 1.6f, -0.55f, 0.5f, 1.7f, 0.3f);       // Strähne links
			b.boxAt("pend", px, py, pz, 1.2f, 1.6f, -0.55f, 0.5f, 1.7f, 0.3f);        // Strähne rechts
			b.color(INK);
			b.boxAt("pend", px, py, pz, -1.1f, 2.2f, -0.6f, 0.7f, 0.9f, 0.1f);        // Auge links
			b.boxAt("pend", px, py, pz, 0.4f, 2.2f, -0.6f, 0.7f, 0.9f, 0.1f);         // Auge rechts
			b.color(0xFFFFFF).glow(true);
			b.boxAt("pend", px, py, pz, -0.9f, 2.25f, -0.7f, 0.25f, 0.3f, 0.1f);      // Glanzpunkt
			b.boxAt("pend", px, py, pz, 0.6f, 2.25f, -0.7f, 0.25f, 0.3f, 0.1f);
			b.glow(false);
			b.color(0xFF8A80);
			b.boxAt("pend", px, py, pz, -1.2f, 3.0f, -0.6f, 0.5f, 0.25f, 0.1f);       // Wangenröte
			b.boxAt("pend", px, py, pz, 0.7f, 3.0f, -0.6f, 0.5f, 0.25f, 0.1f);
			b.color(ROSE);
			b.boxAt("pend", px, py, pz, -0.25f, 3.1f, -0.6f, 0.5f, 0.15f, 0.1f);      // Mund
		}, (p, t, limb, sneak) -> {
			if (p.tag.equals("pend")) {
				p.rz = (float) Math.sin(t * 2f) * 0.1f;
				p.rx = -0.05f - limb * 0.4f;
			}
		}));
	}


	// ===================================================== Fluch-Kollektion
	private static void sorcery(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		String tag = p.tag;
		if (tag.equals("cA") || tag.equals("cB")) {
			float th1 = (float) Math.toRadians(6f + limb * 45f + Math.sin(t * 1.7f) * 1.5f + (sneak ? 25f : 0f));
			float th2 = th1 + (float) Math.toRadians(4f + limb * 20f + Math.sin(t * 2.3f + 1f) * 3f);
			if (tag.equals("cA")) {
				p.rx = th1;
			} else {
				p.rx = th2;
				p.py = 0.3f + 8f * (float) Math.cos(th1);
				p.pz = 2.1f + 8f * (float) Math.sin(th1);
			}
		} else if (tag.equals("wr") || tag.equals("wl")) {
			float a = 0.30f + 0.20f * (float) Math.sin(t * 2.6f) + limb * 0.25f + (sneak ? 0.3f : 0f);
			p.ry = tag.equals("wr") ? a : -a;
		} else if (tag.length() == 4 && tag.charAt(0) == 'q') {
			int side = tag.charAt(1) == 'A' ? -1 : 1;
			int strand = tag.charAt(2) - '0';
			int idx = tag.charAt(3) - '0';
			float y = 4f + strand * 2f, z = 3.3f, len = 1.7f;
			for (int j = 0; j <= idx; j++) {
				float th = 0.12f + limb * 0.55f + (sneak ? 0.2f : 0f)
						+ (float) Math.sin(t * 2f + strand * 1.7f + (side < 0 ? 0f : 0.9f) - j * 0.5f) * (0.06f + 0.03f * j);
				if (j == idx) {
					p.py = y;
					p.pz = z;
					p.rx = th;
					return;
				}
				y += len * (float) Math.cos(th);
				z += len * (float) Math.sin(th);
			}
		} else if (tag.startsWith("au")) {
			int i = tag.charAt(2) - '0';
			float a = t * 1.2f + i * PI / 3f;
			p.px = (float) Math.cos(a) * 7.5f;
			p.pz = (float) Math.sin(a) * 7.5f;
			p.py = 5f + (float) Math.sin(t * 2.5f + i * 1.1f) * 2.5f + (i % 2 == 0 ? -3f : 3f);
			p.ry = -a;
			p.rx = (float) Math.sin(t * 1.5f + i) * 0.4f;
		}
	}

	/** Cape aus zwei Teilen (oben/unten), die Textur zeigt das Motiv auf dem Rücken. */
	private static void texturedCape(PieceBuilder b, String tex) {
		b.texture(tex).color(0xFFFFFF);
		b.uv(0, 0, 1, 0.5f);
		b.boxAt("cA", 0, 0.3f, 2.1f, -5, 0, 0, 10, 8, 0.6f);
		b.uv(0, 0.5f, 1, 1);
		b.boxAt("cB", 0, 8.3f, 2.1f, -5, 0, 0, 10, 8.1f, 0.6f);
	}

	private static void bladeWings(PieceBuilder b, int[] cols, int glowFrom, int bladeColor) {
		float[] len = {21, 20, 18, 16, 14, 11.5f, 9};
		for (int side = -1; side <= 1; side += 2) {
			String tag = side < 0 ? "wr" : "wl";
			float px = side * 1.2f, py = 1f, pz = 2.8f;
			for (int i = 0; i < len.length; i++) {
				float phi = 0.40f - i * 0.22f;
				b.color(cols[Math.min(i, cols.length - 1)]).glow(i >= glowFrom);
				b.boxRot(tag, px, py, pz, 0, 0, -side * phi, side < 0 ? -len[i] : 0f, -0.5f, -0.3f,
						len[i], 1.9f - i * 0.12f, 0.6f);
			}
			b.color(0x1C2030).glow(false);
			b.boxRot(tag, px, py, pz, 0, 0, -side * 0.45f, side < 0 ? -19f : 0f, -1.0f, -0.5f, 19f, 1.3f, 1f);
			for (int i = 0; i < 4; i++) {
				float x = side * (3f + 4.5f * i) - 0.45f;
				b.boxRot(tag, px, py, pz, 0, 0, -side * 0.45f, x, -2.8f, -0.35f, 0.9f, 1.9f, 0.7f);
			}
		}
		// hängende Ketten mit leuchtender Klinge am Ende
		for (int side = -1; side <= 1; side += 2) {
			for (int strand = 0; strand < 2; strand++) {
				String base = "q" + (side < 0 ? "A" : "B") + strand;
				float bx = side * (5.5f + strand * 3.5f), by = 4f + strand * 2f, bz = 3.3f;
				for (int i = 0; i < 8; i++) {
					b.color(0xC9D1E6).glow(false);
					if (i % 2 == 0) b.boxAt(base + i, bx, by, bz, -0.45f, 0, -0.25f, 0.9f, 1.7f, 0.5f);
					else b.boxAt(base + i, bx, by, bz, -0.25f, 0, -0.45f, 0.5f, 1.7f, 0.9f);
				}
				b.color(bladeColor).glow(true);
				b.boxAt(base + 8, bx, by, bz, -0.5f, 0, -0.3f, 1f, 2.2f, 0.6f);
				b.glow(false);
			}
		}
	}

	private static void bindingChains(PieceBuilder b) {
		for (int dir = -1; dir <= 1; dir += 2) {
			for (int i = 0; i < 10; i++) {
				float u = i / 9f;
				b.color(i % 2 == 0 ? 0xC9D1E6 : 0x8A93AD);
				b.cube("k", dir * (-3.4f + 6.8f * u), 0.4f + 10.5f * u, dir > 0 ? -2.5f : -2.65f, 1.0f,
						(i % 2 == 0) ? 0f : PI / 4f);
			}
		}
		b.color(0x1C2030);
		b.box("lock", -1.2f, 4.2f, -3.1f, 2.4f, 2.4f, 0.7f);
		b.color(0x6FD8FF).glow(true);
		b.cube("lock", 0f, 5.4f, -3.55f, 1.0f, PI / 4f);
		b.glow(false);
		// Rückseite: gleiche Ketten gespiegelt
		for (int dir = -1; dir <= 1; dir += 2) {
			for (int i = 0; i < 10; i++) {
				float u = i / 9f;
				b.color(i % 2 == 0 ? 0xC9D1E6 : 0x8A93AD);
				b.cube("k", dir * (-3.4f + 6.8f * u), 0.4f + 10.5f * u, dir > 0 ? 2.5f : 2.65f, 1.0f,
						(i % 2 == 0) ? 0f : PI / 4f);
			}
		}
	}

	private static void aura(PieceBuilder b, int c1, int c2) {
		for (int i = 0; i < 6; i++) {
			b.color(i % 2 == 0 ? c1 : c2).glow(true);
			b.boxRot("au" + i, 0, 5f, 0, 0, 0, PI / 4f, -0.4f, -1.0f, -0.4f, 0.8f, 2.0f, 0.8f);
		}
		b.glow(false);
	}

	private static void registerSorcery() {
		reg(new Cosmetic("cape_curse_lightning", "Fluch-Cape: Blitz", Slot.BACK, Attach.BODY,
				b -> texturedCape(b, "cape_lightning_#"), Cosmetics::sorcery));
		reg(new Cosmetic("cape_curse_moon", "Fluch-Cape: Blutmond", Slot.BACK, Attach.BODY,
				b -> texturedCape(b, "cape_moon"), Cosmetics::sorcery));
		reg(new Cosmetic("cape_curse_sorcerer", "Fluch-Cape: Schattenzauberer", Slot.BACK, Attach.BODY,
				b -> texturedCape(b, "cape_sorcerer"), Cosmetics::sorcery));
		reg(new Cosmetic("cape_curse_seal", "Fluch-Cape: Siegel", Slot.BACK, Attach.BODY,
				b -> texturedCape(b, "cape_seal"), Cosmetics::sorcery));
		reg(new Cosmetic("wings_curse_azure", "Fluchflügel: Azur", Slot.BACK, Attach.BODY,
				b -> bladeWings(b, new int[]{0x0A1030, 0x0F2A7A, 0x1747C8, 0x2F7BFF, 0x5FB4FF, 0x9FE0FF, 0xDFF6FF}, 4, 0x6FD8FF),
				Cosmetics::sorcery));
		reg(new Cosmetic("wings_curse_crimson", "Fluchflügel: Purpur", Slot.BACK, Attach.BODY,
				b -> bladeWings(b, new int[]{0x1A0A1C, 0x4B0F3A, 0x8C1535, 0xD21F4A, 0xFF4F6E, 0xFF9AAE, 0xFFD6DD}, 4, 0xFF4F6E),
				Cosmetics::sorcery));
		reg(new Cosmetic("curse_chains", "Fluchketten", Slot.CHAIN, Attach.BODY, Cosmetics::bindingChains));
		reg(new Cosmetic("aura_curse_blue", "Fluchaura: Blau", Slot.AURA, Attach.BODY,
				b -> aura(b, 0x4FA8FF, 0xA6E3FF), Cosmetics::sorcery));
		reg(new Cosmetic("aura_curse_red", "Fluchaura: Rot", Slot.AURA, Attach.BODY,
				b -> aura(b, 0xFF3B5C, 0xFFB3C1), Cosmetics::sorcery));
	}

	static {
		registerAll();
		registerSorcery();
	}

	private Cosmetics() {
	}
}
