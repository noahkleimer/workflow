package de.levoraweb.cosmetics.screen;

import com.mojang.blaze3d.platform.NativeImage;
import de.levoraweb.cosmetics.cosmetic.Bundle;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Dances;
import de.levoraweb.cosmetics.cosmetic.Slot;
import de.levoraweb.cosmetics.cosmetic.ModelRaster;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 3D-Vorschaubilder für den Store. Sie werden einmalig in einem Hintergrund-Thread per Software-Renderer
 * erzeugt, als GPU-Textur hochgeladen und danach pro Frame nur noch mit einem einzigen blit gezeichnet.
 */
final class Thumbs {
	/** Texturgröße (doppelte Auflösung der Karten-Vorschau). */
	static final int TW = 144, TH = 128;

	private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "levora-thumbs");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static final Map<String, Identifier> READY = new HashMap<>();
	private static final Map<String, Future<BufferedImage>> PENDING = new HashMap<>();
	private static final Set<String> FAILED = new HashSet<>();
	private static final Map<String, BufferedImage> TEXTURES = new HashMap<>();

	static boolean cosmetic(GuiGraphicsExtractor g, Cosmetic c, int x, int y, int w, int h) {
		return draw(g, "c_" + c.id, () -> job(c), x, y, w, h);
	}

	private static BufferedImage job(Cosmetic c) {
		return ModelRaster.renderSmooth(ModelRaster.layersFor(c), Dances.thumbPose(c.id), ModelRaster.yawFor(c),
				c.slot == Slot.EMOTE ? 0.15f : 0.3f, TW, TH, Thumbs::load);
	}

	static boolean bundle(GuiGraphicsExtractor g, Bundle b, int x, int y, int w, int h) {
		return draw(g, "b_" + b.id, () -> ModelRaster.renderSmooth(ModelRaster.layersFor(b), ModelRaster.yawFor(b),
				0.22f, TW, TH, Thumbs::load), x, y, w, h);
	}

	/** Startet die Erzeugung schon vorab (z. B. für alle Karten eines Reiters). */
	static void prefetch(Cosmetic c) {
		String key = "c_" + c.id;
		if (READY.containsKey(key) || PENDING.containsKey(key) || FAILED.contains(key)) return;
		PENDING.put(key, EXEC.submit(() -> job(c)));
	}

	private static boolean draw(GuiGraphicsExtractor g, String key, Callable<BufferedImage> job, int x, int y, int w, int h) {
		Identifier id = READY.get(key);
		if (id == null) {
			if (FAILED.contains(key)) return false;
			Future<BufferedImage> f = PENDING.get(key);
			if (f == null) {
				PENDING.put(key, EXEC.submit(job));
				return false;
			}
			if (!f.isDone()) return false;
			PENDING.remove(key);
			try {
				id = upload(key, f.get());
				READY.put(key, id);
			} catch (Throwable e) {
				FAILED.add(key);
				System.err.println("[LevoraCosmetics] Vorschaubild fehlgeschlagen (" + key + "): " + e);
				return false;
			}
		}
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, TW, TH, TW, TH);
		return true;
	}

	private static Identifier upload(String key, BufferedImage img) {
		NativeImage ni = new NativeImage(TW, TH, true);
		for (int y = 0; y < TH; y++) {
			for (int x = 0; x < TW; x++) {
				int argb = x < img.getWidth() && y < img.getHeight() ? img.getRGB(x, y) : 0;
				ni.setPixel(x, y, argb);
			}
		}
		Identifier id = Identifier.fromNamespaceAndPath("levoracosmetics",
				"thumb/" + key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_"));
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "levora thumb " + key, ni));
		return id;
	}

	/** Lädt eine Mod-Textur (für Capes) als BufferedImage. */
	static synchronized BufferedImage load(String name) {
		if (TEXTURES.containsKey(name)) return TEXTURES.get(name);
		BufferedImage img = null;
		try (InputStream in = Thumbs.class.getResourceAsStream("/assets/levoracosmetics/textures/" + name + ".png")) {
			if (in != null) img = ImageIO.read(in);
		} catch (Throwable ignored) {
		}
		TEXTURES.put(name, img);
		return img;
	}

	private Thumbs() {
	}
}
