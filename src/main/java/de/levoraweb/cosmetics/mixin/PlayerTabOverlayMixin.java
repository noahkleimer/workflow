package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.NameIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Levora-Icon vor dem eigenen Namen in der Tab-Liste. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void levora$icon(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (!NameIcon.enabled() || mc.player == null || info == null) return;
		if (info.getProfile().id().equals(mc.player.getUUID())) {
			cir.setReturnValue(NameIcon.withIcon(cir.getReturnValue()));
		}
	}
}
