package de.levoraweb.cosmetics.cosmetic;

/** Ein Slot kann immer nur ein Cosmetic gleichzeitig tragen. */
public enum Slot {
	BACK("Capes"),
	HAT("Hüte"),
	WINGS("Flügel"),
	PET("Pets"),
	CHAIN("Ketten"),
	/** Tänze: kein Modell, wird nicht „angelegt“, sondern abgespielt. */
	EMOTE("Tänze");

	/** Slots mit Modell am Körper (alle außer Tänzen). */
	public static final Slot[] WEARABLE = {BACK, HAT, WINGS, PET, CHAIN};

	public final String label;

	Slot(String label) {
		this.label = label;
	}
}
