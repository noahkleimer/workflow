package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.EmotePlayer;
import de.levoraweb.cosmetics.LocalRenderState;
import de.levoraweb.cosmetics.Sync;
import de.levoraweb.cosmetics.cosmetic.CosmeticSubmitter;
import de.levoraweb.cosmetics.cosmetic.Dances;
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
		if (!(state instanceof LocalRenderState s)) return;
		Sync.Remote remote = s.levora$isLocal() ? null : Sync.get(s.levora$uuid());
		if (!s.levora$isLocal() && remote == null) return;
		try {
			PlayerModel model = (PlayerModel) (Object) this;
			float[][] pose = s.levora$pose();
			LocalPose.capture(model, pose);
			boolean danced = false;
			if (s.levora$isLocal()) {
				danced = EmotePlayer.pose(pose);
			} else if (remote.emote() != null) {
				Dances.Dance d = Dances.get(remote.emote());
				float t = (System.currentTimeMillis() - remote.emoteStart()) / 1000f;
				if (d != null && t >= 0 && (d.loop ? t < 600f : t < d.length)) {
					Dances.apply(d, pose, t);
					danced = true;
				}
			}
			if (danced) LocalPose.write(model, pose);
			s.levora$setPosed(true);
		} catch (Throwable e) {
			CosmeticSubmitter.fail(e);
		}
	}
}
