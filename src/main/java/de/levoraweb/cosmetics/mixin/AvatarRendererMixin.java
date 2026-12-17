package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.LocalRenderState;
import de.levoraweb.cosmetics.NameIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityAttachment;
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
		levora$nameIcon(entity, state, partialTick);
		if (de.levoraweb.cosmetics.Preview.active && entity == Minecraft.getInstance().player) {
			state.bodyRot += de.levoraweb.cosmetics.Preview.yaw;
		}
	}

	/** Eigenes Namensschild mit Levora-Icon; in F5 auch dann, wenn Vanilla den eigenen Namen ausblendet. */
	private static void levora$nameIcon(Avatar entity, AvatarRenderState state, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (entity == null || entity != mc.player || !NameIcon.enabled() || de.levoraweb.cosmetics.Preview.active) return;
		if (state.nameTag != null) {
			state.nameTag = NameIcon.withIcon(state.nameTag);
			return;
		}
		if (!Config.get().ownNameTag || mc.options.getCameraType().isFirstPerson() || entity.isInvisible()
				|| mc.options.hideGui) return;
		state.nameTag = NameIcon.withIcon(entity.getDisplayName());
		state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTick));
	}
}
