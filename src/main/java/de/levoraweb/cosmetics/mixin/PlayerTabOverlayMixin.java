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

/** Levora-Icon in der Tab-Liste: bei dir und bei Spielern, die laut Backend Levora nutzen. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void levora$icon(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || info == null) return;
		java.util.UUID id = info.getProfile().id();
		boolean me = id.equals(mc.player.getUUID());
		if (me ? NameIcon.enabled() : de.levoraweb.cosmetics.Sync.hasIcon(id)) {
			cir.setReturnValue(NameIcon.withIcon(cir.getReturnValue()));
		}
	}
}
