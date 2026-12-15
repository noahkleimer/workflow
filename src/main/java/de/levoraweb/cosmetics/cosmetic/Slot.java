package de.levoraweb.cosmetics.cosmetic;

/** Ein Slot kann immer nur ein Cosmetic gleichzeitig tragen. */
public enum Slot {
	HAT("Hüte"),
	FACE("Gesicht"),
	CHAIN("Ketten"),
	AURA("Auren"),
	BACK("Capes"),
	WINGS("Flügel"),
	SHOES("Schuhe"),
	WEAPON("Waffen"),
	PET("Begleiter");

	public final String label;

	Slot(String label) {
		this.label = label;
	}
}
