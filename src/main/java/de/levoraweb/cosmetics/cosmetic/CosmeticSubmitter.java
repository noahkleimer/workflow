package de.levoraweb.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Reicht die ausgerüsteten Cosmetics beim Rendern des lokalen Spielers an den SubmitNodeCollector.
 * Das eigentliche Zeichnen passiert später im Callback (Submit-Rendering von 26.x).
 */
public final class CosmeticSubmitter {
	private static final Identifier WHITE = Identifier.fromNamespaceAndPath("levoracosmetics", "textures/white.png");

	private static final int FRAMES = 6;

	public static void submit(PoseStack poseStack, SubmitNodeCollector collector, int light) {
		if (!LocalPose.valid) return;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;

		final float limb = (float) Math.min(1.0, player.getDeltaMovement().horizontalDistance() * 5.0);
		final boolean sneaking = player.isCrouching();
		final float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;

		boolean hide = de.levoraweb.cosmetics.Config.get().hideCosmetics && !de.levoraweb.cosmetics.Preview.active;
		for (Slot slot : Slot.values()) {
			if (hide) break;
			Cosmetic cosmetic = Cosmetics.equipped(slot);
			if (cosmetic != null) submitOne(cosmetic, poseStack, collector, light, t, limb, sneaking);
		}
		Cosmetic fx = de.levoraweb.cosmetics.emote.EmotePlayer.effect();
		if (fx != null) submitOne(fx, poseStack, collector, light, t, limb, sneaking);
	}

	private static void submitOne(Cosmetic cosmetic, PoseStack poseStack, SubmitNodeCollector collector, int light,
								  float t, float limb, boolean sneaking) {
		String name = cosmetic.texture;
		if (name != null && name.endsWith("_#")) // animierte Textur: Frames _0 bis _5, ~10 Bilder/s
			name = name.substring(0, name.length() - 1) + Math.floorMod((int) (t * 10f), FRAMES);
		Identifier tex = name == null ? WHITE
				: Identifier.fromNamespaceAndPath("levoracosmetics", "textures/" + name + ".png");
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(tex),
				(pose, consumer) -> {
					try {
						CosmeticGeometry.draw(cosmetic, pose, consumer, light, t, limb, sneaking);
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
