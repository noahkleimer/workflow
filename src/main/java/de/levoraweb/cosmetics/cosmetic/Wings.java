package de.levoraweb.cosmetics.cosmetic;

/**
 * Flügel aus Pixel-Spalten: Für jede Spalte (u = 0 am Rücken .. 1 an der Spitze) und jede Pixelzeile
 * liefert ein Stil die Farbe; gleiche Farben untereinander werden zu einem Quader zusammengefasst.
 * <p>
 * Jeder Flügel hat zwei Teile mit Gelenk: Der innere Teil dreht an der Schulter, der äußere am Gelenk
 * und schwingt mit Verzögerung nach (Welle beim Flügelschlag). Physik aus {@link Motion}: kräftige
 * Schläge beim Springen, Ausbreiten und Gleiten beim Fallen, Einklappen beim Schleichen, Fahrtwind.
 */
final class Wings {
	private static final float PI = (float) Math.PI;
	/** Markierungen im Farbwert: leuchtet / Flammen flackern / Glitch springt. */
	static final int GLOW = 0x1000000, FIRE = 0x2000000, GLITCH = 0x4000000;

	interface Style {
		/** @return Farbe (RGB, optional | GLOW | FIRE | GLITCH) oder -1 für leer */
		int at(float u, float y, int col);
	}

	private static final int COLS = 20;
	/** Spalten des inneren Teils (bis zum Gelenk). */
	private static final int JOINT = 7;
	private static final float CELL = 0.85f;
	private static final float Y0 = -16f, Y1 = 14f;
	private static final float PX = 1.2f, PY = 2.6f, PZ = 2.7f;

	private static void wings(String id, String name, String theme, int price, Style left, Style right) {
		Cosmetics.add(new Cosmetic(id, name, Slot.WINGS, Attach.BODY, b -> build(b, left, right), Wings::anim), price, theme);
	}

	private static void build(PieceBuilder b, Style left, Style right) {
		for (int side = 0; side < 2; side++) {
			Style st = side == 0 ? left : right;
			float s = side == 0 ? -1f : 1f;
			for (int c = 0; c < COLS; c++) {
				float u = (c + 0.5f) / COLS;
				int runCol = -1;
				float runStart = 0;
				for (float y = Y0; y <= Y1 + CELL; y += CELL) {
					int col = y <= Y1 ? st.at(u, y + CELL / 2f, c) : -1;
					if (col != runCol) {
						if (runCol != -1) emit(b, side, s, c, runStart, y, runCol);
						runCol = col;
						runStart = y;
					}
				}
			}
		}
	}

	private static void emit(PieceBuilder b, int side, float s, int c, float y0, float y1, int col) {
		boolean outer = c >= JOINT;
		char fx = (col & FIRE) != 0 ? 'f' : (col & GLITCH) != 0 ? 'x' : '-';
		String tag = "w" + side + (outer ? 'o' : 'i') + fx;
		b.color(col & 0xFFFFFF).glow((col & GLOW) != 0);
		float x0 = s < 0 ? -(c + 1) * CELL : c * CELL;
		float px = s * PX, py = PY, pz = PZ;
		if (outer) { // relativ zum Gelenk
			x0 -= s * JOINT * CELL;
			px += s * JOINT * CELL;
		}
		float depth = 0.6f - c * 0.012f;
		// Flügel wölbt sich zur Spitze hin leicht nach vorne (statt flacher Platte)
		float curve = c * c * 0.0045f;
		b.boxRot(tag, px, py, pz, 0, -s * 0.3f, 0, x0, y0, -depth / 2f - curve, CELL, y1 - y0, depth);
	}

	static void anim(Cosmetic.Piece p, Motion m) {
		String tag = p.tag;
		if (tag.length() < 4 || tag.charAt(0) != 'w') return;
		float s = tag.charAt(1) == '0' ? -1f : 1f;
		boolean outer = tag.charAt(2) == 'o';
		float fold = Math.max(0f, Math.min(1f, m.fold));
		float glide = Math.max(0f, Math.min(1f, m.glide));
		float open = (1f - fold) * (1f - glide * 0.75f);
		float flapI = (float) Math.sin(m.flapPhase) * m.flapAmp * open;
		float flapO = (float) Math.sin(m.flapPhase - 0.8f) * m.flapAmp * open;
		float breathe = (float) Math.sin(m.t * 1.3f) * 0.025f;

		// Rückwärts-Schwenk innen (+ = nach hinten), Knick außen
		float beta = 0.30f + breathe + Rig.wind(m) * 0.22f;
		beta += (1.18f - beta) * fold;
		beta += (-0.06f - beta) * glide;
		beta += flapI;
		float bend = 0.10f + flapO * 0.75f + fold * 0.75f - glide * 0.1f + Rig.wind(m) * 0.15f;
		float droop = fold * 0.15f + flapI * 0.16f - glide * 0.12f;
		float droopO = droop + flapO * 0.12f + fold * 0.05f;

		float ryI = -s * beta, rzI = s * droop;
		if (!outer) {
			p.ry = ryI;
			p.rz = rzI;
		} else {
			float[] j = Hats.rot(ryI, rzI, s * JOINT * CELL, 0f, 0f);
			p.px = s * PX + j[0];
			p.py = PY + j[1];
			p.pz = PZ + j[2];
			p.ry = -s * (beta + bend);
			p.rz = s * droopO;
		}
		char fx = tag.charAt(3);
		if (fx == 'f') { // Flammen züngeln
			float k = (float) Math.sin(m.t * 11f + p.x * 0.9f + p.y * 0.35f);
			if (p.y > 1f) p.py += k * 0.25f;
		} else if (fx == 'x') { // Glitch: Zeilen springen und verschwinden kurz
			float slot = (float) Math.floor(m.t * 10f);
			float h = Rig.hash(slot, p.y * 3.1f + p.x * 1.7f);
			if (h > 0.86f) p.pz += (h - 0.86f) * 9f;
			if (h > 0.93f) p.py += (h - 0.93f) * 12f;
			p.hidden = h < 0.04f;
		}
	}

	private static float smooth(float a, float b, float x) {
		float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	// ------------------------------------------------------------------ Federform
	private static float featherTop(float u) {
		// Vorderkante steigt vom Rücken schräg nach außen oben, Spitze leicht abgerundet
		return -1.5f - 14.5f * (float) Math.pow(u, 0.75f) + smooth(0.86f, 1f, u) * 3.5f;
	}

	private static float featherBottom(float u, int col, float jag) {
		// Schwungfedern werden nach außen länger, die äußersten laufen spitz zu
		float b = 3.5f + 13f * u - smooth(0.72f, 1f, u) * 22f;
		return b + (col % 2) * 1.2f + (col % 3 == 0 ? 0.7f : 0f) + jag;
	}

	/**
	 * Federflügel mit Kante (Glanzlicht), geschuppten Deckfedern, Armschwingen und Handschwingen;
	 * jede Feder abwechselnd schattiert, Spitzen dunkler. flame = gezackte Flammenspitzen.
	 */
	static Style feathers(int edge, int cover, int mid, int tip, boolean glow, float flame, boolean fire) {
		int g = glow ? GLOW : 0;
		return (u, y, col) -> {
			float top = featherTop(u);
			float jag = flame * Math.abs((float) Math.sin(col * 1.9f)) * (0.5f + u);
			float bot = featherBottom(u, col, jag);
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			float alt = (col % 2 == 0) ? 1f : 0.88f;
			if (v < 0.06f) return scale(edge, 1.08f) | g;
			if (v < 0.11f) return scale(edge, 0.86f) | g;
			if (v < 0.36f) { // Deckfedern: Reihen wie Schuppen
				float rf = (y - top) / 1.7f;
				int row = (int) Math.floor(rf);
				if (rf - row > 0.7f) return scale(cover, 0.86f) | g;
				return scale(cover, ((row + col / 2) % 2 == 0) ? 1f : 0.96f) | g;
			}
			if (v < 0.66f) { // Armschwingen: dunkler werdend, Federkiel hell
				float k = alt * (1f - (v - 0.36f) * 0.3f);
				return scale(mid, k) | g;
			}
			// Handschwingen: Übergang zur Spitzenfarbe
			int c = mix(mid, tip, (v - 0.66f) / 0.22f);
			float k = alt * (1f - Math.max(0f, v - 0.9f) * 1.6f);
			return scale(c, k) | g | (fire && v > 0.55f ? FIRE : 0);
		};
	}

	/** Blitz-Flügel: Federform mit zuckenden hellen Adern. */
	static Style lightning(int base, int bright, int core, int edge) {
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0.6f * Math.abs((float) Math.sin(col * 2.7f)));
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			if (v < 0.07f) return edge | GLOW;
			for (int k = 0; k < 3; k++) {
				float line = top + (bot - top) * (0.22f + 0.28f * k) + (float) Math.sin(col * 2.3f + k * 4f) * 1.6f;
				if (Math.abs(y - line) < 0.5f) return core | GLOW | FIRE;
				if (Math.abs(y - line) < 1.3f) return bright | GLOW | FIRE;
			}
			float alt = (col % 2 == 0) ? 1f : 0.9f;
			return scale(base, (1f - v * 0.35f) * alt) | GLOW;
		};
	}

	private static float hash(int a, int b) {
		float h = (float) Math.sin(a * 127.1f + b * 311.7f) * 43758.547f;
		return h - (float) Math.floor(h);
	}

	private static final String[][] FONT = {
			{"X.X", "X.X", "XX.", "X.X", "X.X"}, // K
			{"X..", "X..", "X..", "X..", "XXX"}, // L
			{"X.X", "XXX", "XXX", "X.X", "X.X"}, // M
	};

	/** Pixel von "KLM" im äußeren Flügel; mirror = von hinten gesehen von rechts nach links. */
	private static boolean klmLetter(int col, float y, boolean mirror) {
		int c = col - 8;
		if (c < 0 || c > 10) return false;
		if (mirror) c = 10 - c;
		int r = (int) Math.floor((y - (-9.2f)) / CELL);
		if (r < 0 || r > 4) return false;
		int letter = c / 4, lc = c % 4;
		if (lc == 3) return false;
		char ch = FONT[letter][r].charAt(lc);
		return ch == 'X';
	}

	/** KLM: schwarze Federn, rote Kante, Glitch-Zeilen und leuchtende Buchstaben. */
	static Style klm(boolean mirror) {
		int K = 0x16161A, K2 = 0x24242B, R = 0xE8182E, RD = 0x8E0E1C;
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0);
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			if (v < 0.07f) return R | GLOW;
			if (klmLetter(col, y, mirror)) return R | GLOW;
			int row = (int) Math.floor(y / CELL);
			float h = hash(row, col / 4);
			if (h > 0.92f) return R | GLOW | GLITCH;
			if (h > 0.87f) return 0xFFFFFF | GLOW | GLITCH;
			if (v > 0.86f) return mix(RD, R, (v - 0.86f) * 6f) | GLOW;
			float alt = (col % 2 == 0) ? 1f : 0.82f;
			return scale(v < 0.36f ? K2 : K, alt);
		};
	}

	/** Neon-Wireframe: dunkle Fläche, leuchtende Kontur und Gitterlinien (Tron-Look). */
	static Style neon(int line, int line2, int fill) {
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0);
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			if (y - top < 0.9f || bot - y < 0.9f) return line | GLOW;
			if (col % 6 == 5) return mix(line, line2, v) | GLOW;
			for (int k = 1; k < 4; k++) {
				if (Math.abs(y - (top + (bot - top) * k / 4f)) < 0.45f) return mix(line, line2, v) | GLOW;
			}
			float rows = v * 4f;
			float alt = ((col / 6 + (int) rows) % 2 == 0) ? 1f : 0.78f;
			return scale(fill, alt * (1.15f - v * 0.4f));
		};
	}

	/** Drip: schwarze Federn, goldene Kante, flüssiges Gold tropft von den Spitzen. */
	static Style drip(int base, int gold, int goldDark) {
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0);
			float drop = 1.2f + 2.8f * hash(col, 7) * (hash(col, 3) > 0.45f ? 1f : 0.2f);
			if (y < top || y > bot + drop) return -1;
			if (y > bot) { // Tropfen: schmaler Faden, unten rund
				float k = (y - bot) / drop;
				return (k > 0.75f ? gold : mix(gold, goldDark, 0.3f)) | GLOW;
			}
			float v = (y - top) / (bot - top);
			if (v < 0.07f) return scale(gold, 1.12f) | GLOW;
			if (v < 0.12f) return goldDark;
			// Gold läuft von unten die Federn hoch, gewellte Grenze
			float edge = 0.78f - 0.1f * (float) Math.sin(col * 1.7f) - 0.06f * hash(col, 1);
			if (v > edge) return (v - edge < 0.04f ? scale(gold, 1.2f) : mix(gold, goldDark, (v - edge) * 2f)) | GLOW;
			float alt = (col % 2 == 0) ? 1f : 0.82f;
			float rf = (y - top) / 1.7f;
			if (v < 0.36f && rf - Math.floor(rf) > 0.72f) return scale(base, 1.6f);
			return scale(base, alt);
		};
	}

	/** 8-Bit: grob gestufter Umriss (2x2-Pixel), Regenbogen-Bänder wie ein Retro-Sprite. */
	static Style pixel8() {
		int[] bands = {0xFF3B3B, 0xFF9A1F, 0xFFE22E, 0x3BE05A, 0x2EA8FF, 0x8F4BFF};
		return (u, y, col) -> {
			int cc = col / 2 * 2;
			float uq = (cc + 1f) / COLS;
			float top = (float) Math.floor(featherTop(uq) / 1.7f) * 1.7f;
			float bot = (float) Math.floor(featherBottom(uq, 0, 0) / 1.7f) * 1.7f + ((col / 2) % 2) * 1.7f;
			if (y < top || y > bot) return -1;
			if (y - top < 1.7f || bot - y < 1.7f) return 0x101018;
			float v = (y - top - 1.7f) / Math.max(1f, bot - top - 3.4f);
			int band = Math.min(bands.length - 1, (int) Math.floor(v * bands.length));
			int c = bands[band];
			if (cc == 2 && (int) Math.floor((y - top) / 1.7f) == 2) return 0xFFFFFF | GLOW; // Glanzpixel
			return scale(c, (col % 2 == 0) ? 1f : 0.9f) | GLOW;
		};
	}

	/** Hologramm: halbleuchtendes Cyan mit Sechseck-Gitter, Scanlinien und Glitch. */
	static Style holo(int base, int line, int hi) {
		return (u, y, col) -> {
			float top = featherTop(u);
			float bot = featherBottom(u, col, 0.4f * Math.abs((float) Math.sin(col * 2.1f)));
			if (y < top || y > bot) return -1;
			float v = (y - top) / (bot - top);
			if (v < 0.06f) return hi | GLOW;
			// Sechseck-Gitter: versetzte Zellen
			float hy = y / 3.4f + ((col / 4) % 2) * 0.5f;
			float fh = (float) (hy - Math.floor(hy));
			boolean hexEdge = fh < 0.13f || (col % 4 == 0 && fh < 0.55f);
			int row = (int) Math.floor(y / CELL);
			float h = hash(row, col / 5);
			if (h > 0.97f) return hi | GLOW | GLITCH;
			if (hexEdge) return line | GLOW;
			return scale(base, (row % 3 == 0 ? 1.12f : 1f) - v * 0.35f) | GLOW;
		};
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
		wings("wings_klm", "KLM Glitch-Flügel", "KLM", 0, klm(false), klm(true));
		Style neon = neon(0x2AF5FF, 0xFF2BD6, 0x0B0F1C);
		wings("wings_neon", "Neon-Wireframe", "Neon Gamer", 1500, neon, neon);
		Style drip = drip(0x141416, 0xFFC531, 0xA8740E);
		wings("wings_drip", "Drip-Flügel", "Street King", 1500, drip, drip);
		Style px = pixel8();
		wings("wings_pixel", "8-Bit-Flügel", "Pixel Arcade", 1400, px, px);
		Style holo = holo(0x1A9FD6, 0x7CF3FF, 0xE6FDFF);
		wings("wings_holo", "Hologramm-Flügel", "Esports Pro", 1700, holo, holo);
	}

	private Wings() {
	}
}
