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
		// Elytren hängen am Rücken: Cape und Flügel würden hindurchragen
		if (motion.elytra && !Preview.active && (cosmetic.slot == Slot.BACK || cosmetic.slot == Slot.WINGS)) return;
		if (cosmetic.cloth != null) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture(cosmetic.cloth.texture(motion.t))),
					(pose, consumer) -> {
						try {
							CosmeticGeometry.cloth(cosmetic, pose, consumer, light, motion, parts);
						} catch (Throwable e) {
							fail(e);
						}
					});
		}
		if (cosmetic.model != null && cosmetic.model.quads > 0) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture(cosmetic.model.texture(motion.t))),
					(pose, consumer) -> {
						try {
							CosmeticGeometry.model(cosmetic, pose, consumer, light, motion, parts);
						} catch (Throwable e) {
							fail(e);
						}
					});
		}
	}

	private static Identifier texture(String name) {
		return Identifier.fromNamespaceAndPath("levoracosmetics", "textures/cosmetic/" + name + ".png");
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
