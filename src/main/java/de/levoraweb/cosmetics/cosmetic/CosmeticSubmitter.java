package de.levoraweb.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.LocalRenderState;
import de.levoraweb.cosmetics.Preview;
import de.levoraweb.cosmetics.Sync;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Reicht die Cosmetics eines Spielers (du selbst oder laut Backend ein anderer) an den SubmitNodeCollector.
 * Das eigentliche Zeichnen passiert später im Callback (Submit-Rendering von 26.x).
 */
public final class CosmeticSubmitter {
	private static final Identifier WHITE = Identifier.fromNamespaceAndPath("levoracosmetics", "textures/white.png");

	private static final int FRAMES = 6;

	public static void submit(PoseStack poseStack, SubmitNodeCollector collector, int light,
							  AvatarRenderState state, LocalRenderState s) {
		// eigene Kopie der Pose: Das Zeichnen passiert später im Frame
		float[][] src = s.levora$pose();
		float[][] parts = new float[src.length][];
		for (int i = 0; i < src.length; i++) parts[i] = src[i].clone();

		Motion mo = s.levora$motion();
		if (mo == null) {
			mo = Motion.rest((System.currentTimeMillis() % 3_600_000L) / 1000f);
			mo.limb = Math.min(1f, state.walkAnimationSpeed * 1.4f);
			mo.sneak = state.isCrouching;
		}
		final Motion motion = mo;

		if (s.levora$isLocal()) {
			if (Config.get().hideCosmetics && !Preview.active) return;
			for (Slot slot : Slot.WEARABLE) {
				Cosmetic cosmetic = Cosmetics.equipped(slot);
				if (cosmetic != null) submitOne(cosmetic, poseStack, collector, light, motion, parts);
			}
		} else {
			Sync.Remote remote = Sync.get(s.levora$uuid());
			if (remote == null) return;
			for (Cosmetic cosmetic : remote.equipped().values()) {
				submitOne(cosmetic, poseStack, collector, light, motion, parts);
			}
		}
	}

	private static void submitOne(Cosmetic cosmetic, PoseStack poseStack, SubmitNodeCollector collector, int light,
								  Motion motion, float[][] parts) {
		float t = motion.t;
		String name = cosmetic.texture;
		if (name != null && name.endsWith("_#")) // animierte Textur: Frames _0 bis _5, ~10 Bilder/s
			name = name.substring(0, name.length() - 1) + Math.floorMod((int) (t * 10f), FRAMES);
		Identifier tex = name == null ? WHITE
				: Identifier.fromNamespaceAndPath("levoracosmetics", "textures/" + name + ".png");
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(tex),
				(pose, consumer) -> {
					try {
						CosmeticGeometry.draw(cosmetic, pose, consumer, light, motion, parts);
					} catch (Throwable e) {
						fail(e);
					}
				});
	}

	private static boolean failed;

	public static boolean isFailed() {
		return failed;
	}

	/** Fehler nie das Spiel crashen lassen: einmal loggen und Cosmetics abschalten. */
	public static void fail(Throwable e) {
		if (!failed) {
			failed = true;
			System.err.println("[LevoraCosmetics] Rendering deaktiviert wegen Fehler:");
			e.printStackTrace();
		}
	}

	private CosmeticSubmitter() {
	}
}
