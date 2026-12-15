package de.levoraweb.cosmetics.cosmetic;

/** Farb-Helfer (ohne Minecraft-Klassen). */
public final class Colors {
	/** HSV (alle 0..1) nach 0xRRGGBB. */
	public static int hsv(float h, float s, float v) {
		float r, g, b;
		float h6 = h * 6f;
		int i = (int) Math.floor(h6) % 6;
		float f = h6 - (float) Math.floor(h6);
		float p = v * (1f - s);
		float q = v * (1f - f * s);
		float tt = v * (1f - (1f - f) * s);
		switch (i) {
			case 0 -> { r = v; g = tt; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = tt; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = tt; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return ((int) (r * 255f) << 16) | ((int) (g * 255f) << 8) | (int) (b * 255f);
	}


	private Colors() {
	}
}
