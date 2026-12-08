package de.levoraweb.cosmetics.cosmetic;

/** Ein Slot kann immer nur ein Cosmetic gleichzeitig tragen. */
public enum Slot {
	HAT("Hüte"),
	FACE("Brillen"),
	CHAIN("Ketten"),
	AURA("Auren"),
	BACK("Capes & Flügel");

	public final String label;

	Slot(String label) {
		this.label = label;
	}
}
