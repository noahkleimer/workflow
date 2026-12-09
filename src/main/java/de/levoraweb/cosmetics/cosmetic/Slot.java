package de.levoraweb.cosmetics.cosmetic;

/** Jedes Bundle belegt genau einen Slot pro Kategorie; ein Slot trägt immer nur ein Teil. */
public enum Slot {
	CAPE("Capes"),
	WINGS("Flügel"),
	CHAIN("Ketten"),
	HAT("Hüte"),
	FEET("Schuhe");

	public final String label;

	Slot(String label) {
		this.label = label;
	}
}
