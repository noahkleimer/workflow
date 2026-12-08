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

	public static void submit(PoseStack poseStack, SubmitNodeCollector collector, int light) {
		if (!LocalPose.valid) return;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;

		final float limb = (float) Math.min(1.0, player.getDeltaMovement().horizontalDistance() * 5.0);
		final boolean sneaking = player.isCrouching();
		final float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;

		for (Slot slot : Slot.values()) {
			final Cosmetic cosmetic = Cosmetics.equipped(slot);
			if (cosmetic == null) continue;
			Identifier tex = cosmetic.texture == null ? WHITE
					: Identifier.fromNamespaceAndPath("levoracosmetics", "textures/" + cosmetic.texture + ".png");
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(tex),
					(pose, consumer) -> CosmeticGeometry.draw(cosmetic, pose, consumer, light, t, limb, sneaking));
		}
	}

	private CosmeticSubmitter() {
	}
}
