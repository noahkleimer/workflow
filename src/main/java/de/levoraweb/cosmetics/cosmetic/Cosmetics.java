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
		} else if (tag.startsWith("wr") || tag.startsWith("wl")) {
			float speed = 2.2f + limb * 3.2f;
			float ph = (float) Math.sin(t * speed);
			float a = 0.50f + 0.32f * ph + limb * 0.2f + (sneak ? 0.3f : 0f);   // Schlag nach hinten/vorn
			p.ry = tag.startsWith("wr") ? a : -a;
			float lift = 0.10f * (float) Math.sin(t * speed + 0.7f);          // leichtes Heben/Senken
			p.rz = p.baseRz + (tag.startsWith("wr") ? lift : -lift);
			if (tag.length() == 3) { // Feder-Welle
				int idx = tag.charAt(2) >= 'p' ? tag.charAt(2) - 'p' : tag.charAt(2) - 'a';
				p.rz = p.baseRz + (float) Math.sin(t * 2.6f - idx * 0.35f) * 0.045f * (tag.charAt(0) == 'w' && tag.charAt(1) == 'r' ? 1f : -1f);
			}
		} else if (tag.length() == 3 && tag.charAt(0) == 't') {
			int idx = tag.charAt(2) - '0';
			float y = 7.3f, z = -3.4f, len = 2.3f;
			for (int j = 0; j <= idx; j++) {
				float th = 0.0f + limb * 0.5f + (sneak ? 0.15f : 0f)
						+ (float) Math.sin(t * 2.2f + (tag.charAt(1) == 'A' ? 0f : 1.1f) - j * 0.5f) * (0.05f + 0.03f * j);
				if (j == idx) {
					p.py = y;
					p.pz = z;
					p.rx = th;
					return;
				}
				y += len * (float) Math.cos(th);
				z += len * (float) Math.sin(th);
			}
		} else if (tag.length() == 4 && tag.charAt(0) == 'q') {
			int side = tag.charAt(1) == 'A' ? -1 : 1;
			int strand = tag.charAt(2) - '0';
			int ch = tag.charAt(3);
			int idx = ch >= 'a' ? 10 + (ch - 'a') : ch - '0';
			float y = 4f + strand * 2f, z = 3.3f, len = 2.0f;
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
		b.texture(tex).color(0xFFFFFF).glow(true);
		b.uv(0, 0, 1, 0.5f);
		b.boxAt("cA", 0, 0.3f, 2.1f, -5, 0, 0, 10, 8, 0.6f);
		b.uv(0, 0.5f, 1, 1);
		b.boxAt("cB", 0, 8.3f, 2.1f, -5, 0, 0, 10, 8.1f, 0.6f);
	}

	private static int shade(int c, float k) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * k));
		int g = Math.min(255, (int) (((c >> 8) & 255) * k));
		int bl = Math.min(255, (int) ((c & 255) * k));
		return (r << 16) | (g << 8) | bl;
	}

	/** Pixel-Sprite als dünne Fläche (Atlas 128x128): u/v in Texeln. */
	private static void sprite(PieceBuilder b, String tag, float px, float py, float pz, float rz,
							   float w, float h, float u0, float v0, float u1, float v1, float atlas) {
		b.uv(u0 / atlas, v0 / atlas, u1 / atlas, v1 / atlas);
		b.boxRot(tag, px, py, pz, 0, 0, rz, -w / 2f, 0f, -0.03f, w, h, 0.06f);
	}

	/** Pixel-Art-Flügel: je eine texturierte Fläche, dazu hängende Ketten mit Ring-Sprites und Sichel am Ende. */
	private static void pixelWings(PieceBuilder b, String atlas) {
		b.texture(atlas).color(0xFFFFFF).glow(true);
		for (int side = -1; side <= 1; side += 2) {
			final String tag = side < 0 ? "wr" : "wl";
			if (side < 0) b.uv(0f, 0f, 96f / 128f, 64f / 128f);
			else b.uv(96f / 128f, 0f, 0f, 64f / 128f);
			b.boxRot(tag, side * 1.2f, 1f, 2.8f, 0, 0, 0, side < 0 ? -30f : 0f, -14f, -0.2f, 30f, 20f, 0.4f);
		}
	}

	/** Gekreuzte Ketten + Gürtelkette aus Ring-Sprites (Atlas 64x64), Schloss und hängende Enden mit Sichel. */
	private static void bindingChains(PieceBuilder b) {
		// einfarbige Teile zuerst (Atlas-Mittelpixel ist weiß)
		b.texture("chains_curse").color(0x15182A).box("lock", -2.0f, 3.6f, -3.0f, 4.0f, 4.0f, 0.9f);
		b.color(0x8A93AD);
		for (int cx = -1; cx <= 1; cx += 2) for (int cy = 0; cy <= 1; cy++)
			b.box("lock", cx * 1.7f - 0.4f, 3.9f + cy * 3.4f, -3.1f, 0.8f, 0.8f, 1.0f);
		b.color(0x6FD8FF).glow(true);
		b.cube("lock", 0f, 5.6f, -3.7f, 1.8f, PI / 4f);
		b.color(0xE8FAFF).cube("lock", 0f, 5.6f, -3.8f, 0.8f, PI / 4f);
		b.color(0x15182A).glow(false).box("lock", -1.4f, 4.2f, 2.5f, 2.8f, 2.8f, 0.7f);
		b.color(0x6FD8FF).glow(true).cube("lock", 0f, 5.6f, 3.3f, 1.2f, PI / 4f);
		b.glow(false).color(0xFFFFFF);
		// X-Ketten vorn und hinten, jedes 4. Glied mit Dornen
		final int links = 10;
		for (int side = 0; side < 2; side++) {
			float z = side == 0 ? -2.5f : 2.5f;
			for (int dir = -1; dir <= 1; dir += 2) {
				float x0 = dir * -3.9f, y0 = -0.6f, x1 = dir * 3.9f, y1 = 11.6f;
				float roll = (float) Math.atan2(y1 - y0, x1 - x0) - PI / 2f;
				float ax = -(float) Math.sin(roll), ay = (float) Math.cos(roll);
				for (int i = 0; i < links; i++) {
					float u = i / (links - 1f);
					float cx = x0 + (x1 - x0) * u, cy = y0 + (y1 - y0) * u;
					chainLink(b, "k", cx, cy, ax, ay, z + (float) Math.sin(u * PI) * (side == 0 ? -0.5f : 0.5f), roll, i);
				}
			}
			// Gürtelkette (waagerecht)
			for (int i = 0; i < 6; i++) {
				float cx = -4.6f + i * 1.84f;
				chainLink(b, "k", cx, 11.0f, -1f, 0f, z + (side == 0 ? -0.2f : 0.2f), PI / 2f, i);
			}
		}
		// hängende Enden vorn mit Sichel
		for (int s = -1; s <= 1; s += 2) {
			char sd = s < 0 ? 'A' : 'B';
			for (int i = 0; i < 5; i++) {
				boolean face = i % 2 == 0;
				sprite(b, "t" + sd + i, s * 1.5f, 7.3f, -3.4f, 0, face ? 1.7f : 0.7f, 2.8f,
						face ? 0 : 13, 0, face ? 12 : 18, 20, 64);
			}
			sprite(b, "t" + sd + "5", s * 1.5f, 7.3f, -3.4f, 0, 1.9f, 2.2f, 36, 0, 48, 14, 64);
		}
	}

	/** Ein Glied (Ring / Kante / Dornenring), Mitte auf (cx,cy), Längsachse (ax,ay). */
	private static void chainLink(PieceBuilder b, String tag, float cx, float cy, float ax, float ay, float z, float roll, int i) {
		float px = cx - 1.4f * ax, py = cy - 1.4f * ay;
		if (i % 2 == 1) {
			sprite(b, tag, px, py, z, roll, 0.7f, 2.8f, 13, 0, 18, 20, 64);
		} else if (i % 4 == 0) {
			sprite(b, tag, px, py, z, roll, 2.5f, 2.8f, 19, 0, 37, 20, 64);
		} else {
			sprite(b, tag, px, py, z, roll, 1.7f, 2.8f, 0, 0, 12, 20, 64);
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
				b -> texturedCape(b, "cape_moon_#"), Cosmetics::sorcery));
		reg(new Cosmetic("cape_curse_sorcerer", "Fluch-Cape: Schattenzauberer", Slot.BACK, Attach.BODY,
				b -> texturedCape(b, "cape_sorcerer_#"), Cosmetics::sorcery));
		reg(new Cosmetic("cape_curse_seal", "Fluch-Cape: Siegel", Slot.BACK, Attach.BODY,
				b -> texturedCape(b, "cape_seal_#"), Cosmetics::sorcery));
		reg(new Cosmetic("wings_curse_azure", "Fluchflügel: Azur", Slot.BACK, Attach.BODY,
				b -> pixelWings(b, "wings_azure"),
				Cosmetics::sorcery));
		reg(new Cosmetic("wings_curse_crimson", "Fluchflügel: Purpur", Slot.BACK, Attach.BODY,
				b -> pixelWings(b, "wings_crimson"),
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
