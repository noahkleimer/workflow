package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.LocalRenderState;
import de.levoraweb.cosmetics.cosmetic.CosmeticSubmitter;
import de.levoraweb.cosmetics.cosmetic.LocalPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
        @Inject(
                        method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
                        at = @At("TAIL"))
        private void levora$snapshot(AvatarRenderState state, CallbackInfo ci) {
                if (!(state instanceof LocalRenderState local) || !local.levora$isLocal()) {
                        return;
                }
                try {
                        LocalPose.capture((PlayerModel) (Object) this);
                } catch (Throwable e) {
                        CosmeticSubmitter.fail(e);
                }
        }
}
