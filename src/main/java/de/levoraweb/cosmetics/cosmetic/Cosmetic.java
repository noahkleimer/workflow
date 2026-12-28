package de.levoraweb.cosmetics.cosmetic;

/**
 * Definition eines Cosmetics: texturiertes 3D-Modell mit Gelenken ({@link Model}), bei Capes zusätzlich ein
 * Stoffnetz ({@link Cloth}), dazu eine Animation. Bewusst frei von Minecraft-Klassen; gezeichnet wird in
 * {@link CosmeticGeometry}.
 */
public final class Cosmetic {

	/** Bewegung pro Frame: dreht die Gelenke der Pose; m enthält Zeit, Laufen und die Physik des Spielers. */
	@FunctionalInterface
	public interface Anim {
		void apply(Pose p, Motion m);
	}

	public final String id;
	public final String name;
	public final Slot slot;
	/** null bei Tänzen. */
	public final Model model;
	/** Nur bei Capes. */
	public final Cloth cloth;
	public final Anim anim;
	/** Leitfarbe (Katalog, Store). */
	public final int color;

	public Cosmetic(String id, String name, Slot slot, Model model, Cloth cloth, Anim anim, int color) {
		this.id = id;
		this.name = name;
		this.slot = slot;
		this.model = model;
		this.cloth = cloth;
		this.anim = anim;
		this.color = color;
	}
}
