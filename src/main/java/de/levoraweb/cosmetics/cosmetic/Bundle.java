package de.levoraweb.cosmetics.cosmetic;

import java.util.ArrayList;
import java.util.List;

/** Ein Set aus mehreren Cosmetics (eines pro Slot) zum Sonderpreis. */
public final class Bundle {
	public final String id;
	public final String name;
	public final String theme;
	public final int color;
	public final List<String> items;

	public Bundle(String id, String name, String theme, int color, String... items) {
		this.id = id;
		this.name = name;
		this.theme = theme;
		this.color = color;
		this.items = List.of(items);
	}

	public List<Cosmetic> cosmetics() {
		List<Cosmetic> out = new ArrayList<>();
		for (String i : items) {
			Cosmetic c = Cosmetics.get(i);
			if (c != null) out.add(c);
		}
		return out;
	}

	/** Summe der Einzelpreise. */
	public int fullPrice() {
		int s = 0;
		for (Cosmetic c : cosmetics()) s += Cosmetics.priceOf(c);
		return s;
	}

	/** Bundle-Preis: 30 % Rabatt auf die noch nicht besessenen Teile. */
	public int price(java.util.function.Predicate<String> owned) {
		int s = 0;
		for (Cosmetic c : cosmetics()) if (!owned.test(c.id)) s += Cosmetics.priceOf(c);
		return Math.round(s * 0.7f / 10f) * 10;
	}
}
