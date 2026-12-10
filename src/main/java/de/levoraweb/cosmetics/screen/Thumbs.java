package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Zeichnet Vorschaubilder (Cape-Texturen / Flügel) per Rechtecken ins GUI. */
final class Thumbs {
	private static final Map<String, BufferedImage> CACHE = new HashMap<>();

	private static BufferedImage load(String name) {
		if (CACHE.containsKey(name)) return CACHE.get(name);
		BufferedImage img = null;
		try (InputStream in = Thumbs.class.getResourceAsStream("/assets/levoracosmetics/textures/" + name + ".png")) {
			if (in != null) img = ImageIO.read(in);
		} catch (Throwable ignored) {
		}
		CACHE.put(name, img);
		return img;
	}

	/** @return true, wenn ein Bild gezeichnet wurde */
	static boolean draw(GuiGraphicsExtractor g, Cosmetic c, int x, int y, int w, int h, float t) {
		if (c.texture == null) return false;
		boolean wings = c.slot == de.levoraweb.cosmetics.cosmetic.Slot.WINGS;
		boolean cape = c.slot == de.levoraweb.cosmetics.cosmetic.Slot.BACK;
		if (!wings && !cape) return false;
		String name = c.texture;
		if (name.endsWith("_#")) name = name.substring(0, name.length() - 1) + Math.floorMod((int) (t * 8f), 6);
		BufferedImage img = load(name);
		if (img == null) return false;
		int sx0 = 0, sy0 = 0, sw = img.getWidth(), sh = img.getHeight();
		if (wings) {
			sw = Math.min(c.thumbW, img.getWidth());
			sh = Math.min(c.thumbH, img.getHeight());
		}
		for (int dy = 0; dy < h; dy++) {
			int sy = sy0 + dy * sh / h;
			int runStart = 0, runCol = 0;
			for (int dx = 0; dx <= w; dx++) {
				int col = 0;
				if (dx < w) {
					int argb = img.getRGB(sx0 + dx * sw / w, sy);
					col = (argb >>> 24) < 40 ? 0 : (argb | 0xFF000000);
				}
				if (dx == w || col != runCol) {
					if (runCol != 0 && dx > runStart) g.fill(x + runStart, y + dy, x + dx, y + dy + 1, runCol);
					runStart = dx;
					runCol = col;
				}
			}
		}
		return true;
	}

	private Thumbs() {
	}
}
