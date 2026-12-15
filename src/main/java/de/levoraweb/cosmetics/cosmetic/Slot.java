package de.levoraweb.cosmetics.cosmetic;

/** Ein Slot kann immer nur ein Cosmetic gleichzeitig tragen. */
public enum Slot {
	BACK("Capes"),
	HAT("Hüte"),
	WINGS("Flügel"),
	PET("Pets"),
	CHAIN("Ketten");

	public final String label;

	Slot(String label) {
		this.label = label;
	}
}
