package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.LocalRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public class AvatarRenderStateMixin implements LocalRenderState {
	@Unique
	private boolean levora$local;

	@Override
	public boolean levora$isLocal() {
		return levora$local;
	}

	@Override
	public void levora$setLocal(boolean local) {
		this.levora$local = local;
	}
}
