package de.levoraweb.cosmetics.cosmetic;

import java.util.List;

/** Ein Store-Produkt: fünf Teile (Cape, Flügel, Kette, Hut, Schuhe), die zusammen gekauft und getragen werden. */
public final class Bundle {
	public final String id;
	public final String name;
	public final int price;
	public final int accent;
	public final List<Cosmetic> items;

	public Bundle(String id, String name, int price, int accent, List<Cosmetic> items) {
		this.id = id;
		this.name = name;
		this.price = price;
		this.accent = accent;
		this.items = List.copyOf(items);
	}
}
