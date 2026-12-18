package de.levoraweb.cosmetics;

import java.util.UUID;

/**
 * Wird per Mixin in AvatarRenderState eingebaut: ob der Render-State zum lokalen Spieler gehört, die UUID
 * des Spielers (für Cosmetics anderer Spieler) und ein Schnappschuss seiner Körperhaltung.
 * Liegt bewusst NICHT im mixin-Paket.
 */
public interface LocalRenderState {
	boolean levora$isLocal();

	void levora$setLocal(boolean local);

	UUID levora$uuid();

	void levora$setUuid(UUID uuid);

	/** Körperteil-Pose (Index = Attach.ordinal()): x, y, z, xRot, yRot, zRot, yScale. */
	float[][] levora$pose();

	boolean levora$posed();

	/** Physik/Bewegung dieses Spielers im aktuellen Frame (oder null). */
	de.levoraweb.cosmetics.cosmetic.Motion levora$motion();

	void levora$setMotion(de.levoraweb.cosmetics.cosmetic.Motion motion);

	void levora$setPosed(boolean posed);
}
