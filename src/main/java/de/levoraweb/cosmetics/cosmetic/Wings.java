package de.levoraweb.cosmetics.cosmetic;

/**
 * Flügel aus Pixel-Spalten: Für jede Spalte (u = 0 am Rücken .. 1 an der Spitze) und jede Pixelzeile
 * liefert ein Stil die Farbe; gleiche Farben untereinander werden zu einem Quader zusammengefasst.
 * Jede Seite dreht sich als Ganzes (Flügelschlag).
 */
final class Wings {
	private static final float PI = (float) Math.PI;
	/** Markierung im Farbwert: leuchtet. */
	static final int GLOW = 0x1000000;

	interface Style {
		/** @return Farbe (RGB, optional | GLOW) oder -1 für leer */
		int at(float u, float y, int col);
	}

	private static final int COLS = 17;
	private static final float CELL = 1.0f;
	private static final float Y0 = -16f, Y1 = 14f;

	private static void wings(String id, String name, String theme, int price, boolean flicker, Style st) {
		wings(id, name, theme, price, flicker, st, st);
	}

	/** Flügel mit unterschiedlichem Stil links (Spieler-rechts) und rechts. */
	private static void wings(String id, String name, String theme, int price, boolean flicker, Style left, Style right) {
		Cosmetics.add(new Cosmetic(id, name, Slot.WINGS, Attach.BODY, b -> build(b, left, right, flicker), anim(flicker)), price, theme);
	}

	private static void build(PieceBuilder b, Style left, Style right, boolean flicker) {
		for (int side = 0; side < 2; side++) {
			Style st = side == 0 ? left : right;
			float s = side == 0 ? -1f : 1f;
			String tag = "w" + side + (flicker ? "f" : "");
			float px = s * 1.2f, py = 2.6f, pz = 2.7f, ry = -s * 0.3f;
			for (int c = 0; c < COLS; c++) {
				float u = (c + 0.5f) / COLS;
				int runCol = -1;
				float runStart = 0;
				for (float y = Y0; y <= Y1 + CELL; y += CELL) {
					int col = y <= Y1 ? st.at(u, y + CELL / 2f, c) : -1;
					if (col != runCol) {
						if (runCol != -1) emit(b, tag, px, py, pz, ry, s, c, runStart, y, runCol);
						runCol = col;
						runStart = y;
					}
				}
			}
		}
	}

	private static void emit(PieceBuilder b, String tag, float px, float py, float pz, float ry, float s,
							 int c, float y0, float y1, int col) {
		b.color(col & 0xFFFFFF).glow((col & GLOW) != 0);
		float x0 = s < 0 ? -(c + 1) * CELL : c * CELL;
		float depth = 0.55f - c * 0.012f;
		// Flügel wölbt sich zur Spitze hin leicht nach vorne (statt flacher Platte)
		float curve = c * c * 0.0055f;
		b.boxRot(tag, px, py, pz, 0, ry, 0, x0, y0, -depth / 2f - curve, CELL, y1 - y0, depth);
	}

	private static Cosmetic.Anim anim(boolean flicker) {
		return (p, t, limb, sneak) -> {
			if (p.tag.charAt(0) != 'w') return;
			float s = p.tag.charAt(1) == '0' ? -1f : 1f;
			float speed = 2.4f + limb * 5f;
			float flap = (float) Math.sin(t * speed) * (0.22f + limb * 0.18f) + (sneak ? 0.35f : 0f);
			p.ry += -s * (flap - 0.05f);
			p.rz += s * ((float) Math.sin(t * speed - 0.6f) * 0.05f);
			if (flicker) {
				float k = (float) Math.sin(t * 11f + p.x * 0.9f + p.y * 0.35f);
				if (p.y > 2f) p.py += k * 0.22f;
			}
		};
	}

	private static float smooth(float a, float b, float x) {
		float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	// ------------------------------------------------------------------ Federflügel
	private static float featherTop(float u) {
		// Vorderkante steigt vom Rücken schräg nach außen oben, Spitze leicht abgerundet
		return -1.5f - 14.5f * (float) Math.pow(u, 0.75f) + smooth(0.86f, 1f, u) * 3.5f;
	}

	private static float featherBottom(float u, int col, float jag) {
		// Schwungfedern werden nach außen länger, die äußersten laufen spitz zu
		float b = 3.5f + 13f * u - smooth(0.72f, 1f, u) * 22f;
		return b + (col % 2) * 1.4f + (col % 3 == 0 ? 0.8f : 0f) + jag;
	}

	/** Federflügel: Kante, Deckfedern, Armschwingen, Spitzen. */
	static Style feathers(int edge, int cover, int mid, int tip, boolean glow, float flame) {
		int g = glow ? GLOW : 0;
		return (u, y, col) -> {
			float top = featherTop(u);
			float jag = flame * Math.abs((float) Math.sin(col * 1.9f)) * (0.5f + u);
			float bot = featherBottom(u, col, jag);
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			if (v < 0.09f) return edge | g;
			float shade = (col % 2 == 0) ? 1f : 0.9f;
			if (v < 0.36f) return scale(cover, (col % 3 == 0) ? 0.95f : 1f) | g;
			if (v < 0.7f) return scale(mid, shade) | g;
			return scale(tip, shade) | g;
		};
	}

	/** Blitz-Flügel: Federform mit zuckenden hellen Adern. */
	static Style lightning(int base, int bright, int core) {
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0);
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			for (int k = 0; k < 3; k++) {
				float line = top + (bot - top) * (0.2f + 0.3f * k) + (float) Math.sin(col * 2.3f + k * 4f) * 1.6f;
				if (Math.abs(y - line) < 0.55f) return core | GLOW;
				if (Math.abs(y - line) < 1.4f) return bright | GLOW;
			}
			return scale(base, 1f - v * 0.35f) | GLOW;
		};
	}

	// ------------------------------------------------------------------ Hautflügel (Drache, Dämon)
	static Style membrane(int bone, int skin, int skin2, int claw, int rim, boolean glowRim) {
		final float uw = 0.42f;
		final float[] fu = {0.42f, 0.64f, 0.84f, 1.0f};
		final float[] fy = {12f, 11f, 6f, -6f};
		return (u, y, col) -> {
			float arm = u < uw ? -2f - 10f * (float) Math.sin(u / uw * PI / 2f) : -12f - (u - uw) * 3.5f;
			if (u > 0.94f) arm += (u - 0.94f) / 0.06f * 3f;
			// Krallen am Handgelenk
			if (Math.abs(u - uw) < 0.04f && y < arm && y > arm - 2.2f) return claw;
			if (y < arm) return -1;
			if (y < arm + 1.3f) return bone;
			// Fingerknochen
			float wy = -2f - 10f;
			for (int k = 1; k < fu.length; k++) {
				if (u >= uw && u <= fu[k]) {
					float fyAt = wy + (fy[k] - wy) * (u - uw) / (fu[k] - uw);
					if (Math.abs(y - fyAt) < 0.75f) return bone;
				}
			}
			// Unterkante: Bögen zwischen den Fingerspitzen
			float bot;
			if (u < fu[0]) {
				float f = u / fu[0];
				bot = 8f + (fy[0] - 8f) * f - 2.5f * (float) Math.sin(f * PI);
			} else {
				int k = 0;
				while (k < fu.length - 2 && u > fu[k + 1]) k++;
				float f = (u - fu[k]) / (fu[k + 1] - fu[k]);
				bot = fy[k] + (fy[k + 1] - fy[k]) * f - 3.2f * (float) Math.sin(f * PI);
			}
			if (y > bot) return -1;
			if (y > bot - 1f) return rim | (glowRim ? GLOW : 0);
			float v = (y - arm) / Math.max(1f, bot - arm);
			return mix(skin, skin2, v) | (((col + (int) y) % 7 == 0) ? 0 : 0);
		};
	}

	/** Schmetterlingsflügel: zwei Lappen, Farbverlauf, Punkte. */
	static Style butterfly(int c1, int c2, int edge, int dot) {
		return (u, y, col) -> {
			float ex = (u - 0.55f) / 0.47f, ey = (y + 6.5f) / 8.5f;
			float fx = (u - 0.38f) / 0.36f, fy = (y - 5f) / 5.5f;
			float a = ex * ex + ey * ey, b = fx * fx + fy * fy;
			if (a > 1f && b > 1f) return -1;
			float d = Math.min(a, b);
			if (d > 0.78f) return edge | GLOW;
			if ((a < 1f && Math.abs(ex - 0.35f) < 0.12f && Math.abs(ey + 0.25f) < 0.12f)
					|| (b < 1f && Math.abs(fx) < 0.14f && Math.abs(fy - 0.2f) < 0.14f)) return dot | GLOW;
			return mix(c1, c2, Math.min(1f, d * 1.15f)) | GLOW;
		};
	}

	private static float hash(int a, int b) {
		float h = (float) Math.sin(a * 127.1f + b * 311.7f) * 43758.547f;
		return h - (float) Math.floor(h);
	}

	/** Federform, deren Farbe ein Muster liefert (v = 0 an der Vorderkante .. 1 an der Spitze). */
	interface Pattern {
		int at(float u, float v, float y, int col);
	}

	static Style shaped(Pattern pat) {
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0);
			if (y < top || y > bot) return -1;
			return pat.at(u, (y - top) / (bot - top), y, col);
		};
	}

	/** 8-Bit-Regenbogen in Bändern. */
	static Style rainbow() {
		int[] rb = {0xFF3B3B, 0xFF9A1F, 0xFFE34A, 0x3BD66A, 0x3B8CFF, 0x9B5CFF};
		return shaped((u, v, y, col) -> v < 0.07f ? 0xFFFFFF | GLOW : rb[Math.min(5, (int) (v * 6f))] | GLOW);
	}

	/** Kristall: facettierte Flächen in Eisblau, helle Kanten. */
	static Style crystal(int light, int mid, int dark) {
		return shaped((u, v, y, col) -> {
			if (v < 0.07f) return 0xFFFFFF | GLOW;
			float h = hash(col / 3, (int) Math.floor((y + col * 0.7f) / 3.2f));
			if (h > 0.86f) return 0xFFFFFF | GLOW;
			int c = h < 0.33f ? dark : h < 0.66f ? mid : light;
			return mix(c, dark, v * 0.35f) | GLOW;
		});
	}

	/** Galaxie: Nebelverlauf mit Sternen. */
	static Style galaxy() {
		return shaped((u, v, y, col) -> {
			if (v < 0.06f) return 0xE9DDFF | GLOW;
			float h = hash(col, (int) Math.floor(y * 1.7f));
			if (h > 0.93f) return 0xFFFFFF | GLOW;
			float n = (float) (Math.sin(col * 0.6f + y * 0.25f) + Math.sin(col * 0.3f - y * 0.4f + 1.3f)) * 0.25f + 0.5f;
			int c = mix(0x1A0E3E, 0x7A2AC8, n);
			if (n > 0.7f) c = mix(c, 0xFF6AD5, (n - 0.7f) * 3f);
			if (v > 0.8f) c = mix(c, 0x2A7AFF, (v - 0.8f) * 4f);
			return c | GLOW;
		});
	}

	/** KLM: schwarze Federn mit roten Glitch-Streifen und roter Leuchtkante. */
	static Style glitch(int base, int accent) {
		return shaped((u, v, y, col) -> {
			if (v < 0.07f) return accent | GLOW;
			int row = (int) Math.floor(y);
			float h = hash(row, col / 4);
			if (h > 0.9f) return accent | GLOW;
			if (h > 0.84f) return 0xFFFFFF | GLOW;
			if (v > 0.86f) return mix(base, accent, (v - 0.86f) * 5f);
			return scale(base, (col % 2 == 0) ? 1f : 0.82f);
		});
	}

	/** Neon: dunkle Fläche mit leuchtenden Konturen und Feder-Linien. */
	static Style neon(int dark, int line, int line2) {
		return shaped((u, v, y, col) -> {
			if (v < 0.08f || v > 0.9f) return line | GLOW;
			if (col % 4 == 0 && v > 0.3f) return line2 | GLOW;
			return scale(dark, 1f - v * 0.3f);
		});
	}

	/** Farbverlauf über die Spannweite (RGB). */
	static Style spectrum() {
		return shaped((u, v, y, col) -> {
			if (v < 0.07f) return 0xFFFFFF | GLOW;
			return Colors.hsv((u * 0.85f + v * 0.15f) % 1f, 0.8f, 1f - v * 0.15f) | GLOW;
		});
	}

	/** Sternenhimmel: Nachtblau mit goldenen Sternen. */
	static Style starry(int deep, int mid, int star) {
		return shaped((u, v, y, col) -> {
			if (v < 0.07f) return star | GLOW;
			float h = hash(col * 3, (int) Math.floor(y * 1.3f));
			if (h > 0.94f) return star | GLOW;
			if (h > 0.91f) return 0xFFFFFF | GLOW;
			return mix(mid, deep, v) | GLOW;
		});
	}

	static int scale(int c, float k) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * k));
		int g = Math.min(255, (int) (((c >> 8) & 255) * k));
		int bl = Math.min(255, (int) ((c & 255) * k));
		return (r << 16) | (g << 8) | bl;
	}

	static int mix(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | bl;
	}

	static void register() {
		wings("wings_angel", "Engelsflügel", "Levora", 1200, false,
				feathers(0xFFFFFF, 0xF4F6FB, 0xE2E7F1, 0xFFE59A, false, 0f));
		wings("wings_phoenix", "Phönixflügel", "One Piece", 1800, true,
				feathers(0xFFE66B, 0x5CD0FF, 0x1E8BF0, 0xC8F4FF, true, 1.6f));
		wings("wings_chakra", "Chakra-Flügel", "Naruto", 1600, true,
				feathers(0xFFF3B0, 0xFFB13B, 0xFF7A1A, 0xD8430B, true, 1.4f));
		wings("wings_ki", "Ki-Flügel", "Dragon Ball", 1600, true,
				feathers(0xFFFFFF, 0xFFF59D, 0xFFE04A, 0xFFB300, true, 1.0f));
		wings("wings_curse", "Fluchschwingen", "Jujutsu Kaisen", 1600, false,
				membrane(0x1C1026, 0x5E2A8C, 0x3A1660, 0xE6DCF5, 0x9D5CFF, true));
		wings("wings_flame", "Flammenatmung", "Demon Slayer", 1600, true,
				feathers(0xFFE7A0, 0xFF9E2C, 0xE8401C, 0x9C1B10, true, 2.6f));
		wings("wings_nen", "Nen-Blitze", "Hunter x Hunter", 1600, true,
				lightning(0x1D4E9E, 0x6EC8FF, 0xFFFFFF));
		wings("wings_dragon", "Drachenflügel", "Levora", 1400, false,
				membrane(0x5A1010, 0xC62828, 0xE57373, 0xF2E6D0, 0x7A1414, false));
		wings("wings_demon", "Dämonenflügel", "Levora", 1400, false,
				membrane(0x111114, 0x2A1D2E, 0x161018, 0xBFB6C8, 0xFF2A2A, true));
		wings("wings_fairy", "Feenflügel", "Levora", 1100, false,
				butterfly(0xFFB3E1, 0x9B6BFF, 0xFFFFFF, 0xFFF59D));

		// ------------------------------------------------------------ Neue Kollektionen
		wings("wings_freedom", "Flügel der Freiheit", "Attack on Titan", 1500, false,
				feathers(0xFFFFFF, 0xF4F6FB, 0xDDE3EE, 0xC4CCDA, false, 0f),
				feathers(0x9FC2FF, 0x2F5FB3, 0x244C96, 0x1A3878, false, 0f));
		wings("wings_getsuga", "Getsuga-Schwingen", "Bleach", 1600, true,
				feathers(0xFF2A3A, 0x1A1A22, 0x121218, 0x3A0A14, true, 2.2f));
		wings("wings_devil", "Teufelsschwingen", "Chainsaw Man", 1500, false,
				membrane(0x3A3F48, 0x8E0E12, 0x4A0608, 0xE8ECF4, 0xF27A1A, true));
		wings("wings_pixel", "8-Bit-Regenbogen", "Memes", 1000, false, rainbow());
		wings("wings_crystal", "Kristallflügel", "Levora", 1700, false, crystal(0xD6F6FF, 0x7FD8F5, 0x2E8ADB));
		wings("wings_galaxy", "Galaxieflügel", "Levora", 1700, false, galaxy());
		wings("wings_klm", "KLM Glitch-Flügel", "KLM", 0, false, glitch(0x16161A, 0xE8182E));

		// ------------------------------------------------------------ Update: Winter, Gamer, Weltraum
		wings("wings_frost", "Frostflügel", "Winter", 1300, false, crystal(0xF4FDFF, 0xBFEFFF, 0x6FC4EE));
		wings("wings_neon", "Neon-Flügel", "Gamer", 1200, false, neon(0x101018, 0x39FF88, 0x00E5FF));
		wings("wings_rgb", "RGB-Flügel", "Gamer", 1400, false, spectrum());
		wings("wings_starry", "Sternennacht", "Weltraum", 1500, false, starry(0x0A1030, 0x23387A, 0xFFD84A));
		wings("wings_bat", "Fledermausflügel", "Levora", 900, false,
				membrane(0x2A2230, 0x4A3A58, 0x2E2438, 0xD8D0E0, 0x9A6AFF, true));
		wings("wings_monarch", "Monarchfalter", "Levora", 1000, false,
				butterfly(0xFFB13B, 0xE8601A, 0x1A1410, 0xFFFFFF));
		wings("wings_sakura", "Kirschblütenflügel", "Anime", 1300, false,
				butterfly(0xFFE6F0, 0xFF8AB8, 0xFFFFFF, 0xFFD1E6));
		wings("wings_shadow", "Schattenflügel", "Anime", 1500, true,
				feathers(0x6A4AFF, 0x2A2A36, 0x1A1A22, 0x0C0C10, false, 1.8f));
		wings("wings_golden", "Goldene Flügel", "Levora", 2000, false,
				feathers(0xFFFFFF, 0xFFE27A, 0xF2B632, 0xC8861A, true, 0f));
	}

	private Wings() {
	}
}
