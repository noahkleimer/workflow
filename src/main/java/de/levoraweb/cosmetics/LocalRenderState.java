package de.levoraweb.cosmetics;

/**
 * Wird per Mixin in AvatarRenderState eingebaut. Markiert, ob der Render-State zum lokalen Spieler
 * gehört (und sichtbar ist). Liegt bewusst NICHT im mixin-Paket.
 */
public interface LocalRenderState {
	boolean levora$isLocal();

	void levora$setLocal(boolean local);
}
