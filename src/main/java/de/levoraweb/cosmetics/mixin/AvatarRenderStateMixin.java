package de.levoraweb.cosmetics.mixin;

import de.levoraweb.cosmetics.LocalRenderState;
import de.levoraweb.cosmetics.cosmetic.Attach;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.UUID;

@Mixin(AvatarRenderState.class)
public class AvatarRenderStateMixin implements LocalRenderState {
	@Unique
	private boolean levora$local;
	@Unique
	private UUID levora$uuid;
	@Unique
	private float[][] levora$pose;
	@Unique
	private boolean levora$posed;
	@Unique
	private de.levoraweb.cosmetics.cosmetic.Motion levora$motion;

	@Override
	public de.levoraweb.cosmetics.cosmetic.Motion levora$motion() {
		return levora$motion;
	}

	@Override
	public void levora$setMotion(de.levoraweb.cosmetics.cosmetic.Motion motion) {
		this.levora$motion = motion;
	}

	@Override
	public boolean levora$isLocal() {
		return levora$local;
	}

	@Override
	public void levora$setLocal(boolean local) {
		this.levora$local = local;
	}

	@Override
	public UUID levora$uuid() {
		return levora$uuid;
	}

	@Override
	public void levora$setUuid(UUID uuid) {
		this.levora$uuid = uuid;
	}

	@Override
	public float[][] levora$pose() {
		if (levora$pose == null) levora$pose = new float[Attach.PARTS][7];
		return levora$pose;
	}

	@Override
	public boolean levora$posed() {
		return levora$posed;
	}

	@Override
	public void levora$setPosed(boolean posed) {
		this.levora$posed = posed;
	}
}
