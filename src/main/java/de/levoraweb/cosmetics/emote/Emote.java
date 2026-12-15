package de.levoraweb.cosmetics.emote;

import de.levoraweb.cosmetics.cosmetic.Cosmetic;

/** Ein Emote: Körper-Pose über die Zeit + optionaler Effekt (Quader-Modell). Frei von Minecraft-Klassen. */
public final class Emote {
	/** Schreibt die Ziel-Pose in p (Attach.PARTS x 7: x, y, z, xRot, yRot, zRot, yScale). t = Sekunden seit Start. */
	@FunctionalInterface
	public interface Pose {
		void apply(float[][] p, float t);
	}

	public final String id;
	public final String name;
	/** Länge in Sekunden (bei loop: Dauer eines Durchlaufs). */
	public final float length;
	public final boolean loop;
	/** Darf man sich bewegen, ohne dass das Emote endet? */
	public final boolean allowMove;
	public final Pose pose;
	public final Cosmetic effect;
	public final int price;
	/** Akzentfarbe (Karten, Emote-Rad). */
	public final int color;

	public Emote(String id, String name, float length, boolean loop, boolean allowMove, int price, int color,
				 Pose pose, Cosmetic effect) {
		this.id = id;
		this.name = name;
		this.length = length;
		this.loop = loop;
		this.allowMove = allowMove;
		this.price = price;
		this.color = color;
		this.pose = pose;
		this.effect = effect;
	}
}
