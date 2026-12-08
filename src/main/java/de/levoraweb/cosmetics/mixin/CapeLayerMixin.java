package de.levoraweb.cosmetics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.levoraweb.cosmetics.LocalRenderState;
import de.levoraweb.cosmetics.cosmetic.CosmeticSubmitter;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wir hängen uns an den Cape-Layer, weil er für jeden Spieler garantiert mitläuft.
 * HEAD, denn der Layer bricht ohne Vanilla-Cape früh ab.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
	@Inject(
			method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
			at = @At("HEAD"))
	private void levora$submitCosmetics(PoseStack poseStack, SubmitNodeCollector collector, int light,
										AvatarRenderState state, float yRot, float xRot, CallbackInfo ci) {
		if (CosmeticSubmitter.isFailed()) return;
		try {
			if (state instanceof LocalRenderState local && local.levora$isLocal()) {
				CosmeticSubmitter.submit(poseStack, collector, light);
			}
		} catch (Throwable e) {
			CosmeticSubmitter.fail(e);
		}
	}
}
