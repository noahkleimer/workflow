package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.LocalRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
			at = @At("RETURN"))
	private void levora$markLocal(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
		if (state instanceof LocalRenderState local) {
			local.levora$setLocal(entity != null
					&& entity == Minecraft.getInstance().player
					&& !entity.isInvisible());
		}
		if (de.levoraweb.cosmetics.Preview.active && entity == Minecraft.getInstance().player) {
			state.bodyRot += de.levoraweb.cosmetics.Preview.yaw;
		}
	}
}
