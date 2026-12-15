package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.cosmetic.Attach;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.ModelRaster;
import de.levoraweb.cosmetics.cosmetic.Slot;
import de.levoraweb.cosmetics.emote.Emote;
import de.levoraweb.cosmetics.emote.Emotes;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zeichnet Vorschaubilder (Cape-Texturen / Flügel) per Rechtecken ins GUI. */
final class Thumbs {
	private static final Map<String, BufferedImage> CACHE = new HashMap<>();

	private static final Map<String, BufferedImage> MODELS = new HashMap<>();

	/** Vorschaubild eines Cosmetics (3D-Modell oder Textur). spin: dreht sich (Hover). */
	static void cosmetic(GuiGraphicsExtractor g, Cosmetic c, int x, int y, int w, int h, float t, boolean spin) {
		if ((c.slot == Slot.BACK || c.slot == Slot.WINGS) && draw(g, c, x, y, w, h, t)) return;
		int step = spin ? Math.floorMod((int) (t * 10f), 36) : 0;
		float yaw = ModelRaster.yawFor(c) + step * (float) Math.PI * 2f / 36f;
		String key = c.id + "@" + step + "@" + w + "x" + h;
		BufferedImage img = MODELS.get(key);
		if (img == null) {
			try {
				img = ModelRaster.render(ModelRaster.layersFor(c), null, yaw, 0.3f, w, h, 0.4f, Thumbs::load);
			} catch (Throwable e) {
				img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
			}
			MODELS.put(key, img);
		}
		blit(g, img, x, y);
	}

	/** Vorschaubild eines Emotes: Mannequin in der Emote-Pose + Effekt. */
	static void emote(GuiGraphicsExtractor g, Emote e, int x, int y, int w, int h, float t, boolean spin) {
		int step = spin ? Math.floorMod((int) (t * 10f), 36) : 0;
		String key = e.id + "@" + step + "@" + w + "x" + h;
		BufferedImage img = MODELS.get(key);
		if (img == null) {
			try {
				float[][] pose = Attach.restPose();
				float tt = Emotes.thumbTime(e);
				float st = Emotes.stretch, ti = Emotes.time;
				Emotes.apply(e, pose, tt);
				List<Cosmetic> layers = e.effect == null ? List.of(ModelRaster.MANNEQUIN) : List.of(ModelRaster.MANNEQUIN, e.effect);
				img = ModelRaster.render(layers, pose, 0.55f + step * (float) Math.PI * 2f / 36f, 0.2f, w, h, tt, Thumbs::load);
				Emotes.stretch = st;
				Emotes.time = ti;
			} catch (Throwable ex) {
				img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
			}
			MODELS.put(key, img);
		}
		blit(g, img, x, y);
	}

	/** Bild zeilenweise als Rechteck-Läufe zeichnen. */
	static void blit(GuiGraphicsExtractor g, BufferedImage img, int x, int y) {
		int w = img.getWidth(), h = img.getHeight();
		for (int dy = 0; dy < h; dy++) {
			int runStart = 0, runCol = 0;
			for (int dx = 0; dx <= w; dx++) {
				int col = 0;
				if (dx < w) {
					int argb = img.getRGB(dx, dy);
					col = (argb >>> 24) < 40 ? 0 : (argb | 0xFF000000);
				}
				if (dx == w || col != runCol) {
					if (runCol != 0 && dx > runStart) g.fill(x + runStart, y + dy, x + dx, y + dy + 1, runCol);
					runStart = dx;
					runCol = col;
				}
			}
		}
	}

	static BufferedImage load(String name) {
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
			if (img.getWidth() == 128 && img.getHeight() == 128) {
				sw = 96;
				sh = 64;
			}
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
