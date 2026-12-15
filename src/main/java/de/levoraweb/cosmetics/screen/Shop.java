package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Store-Logik: Seltenheit, Tagesangebot, effektiver Preis. */
final class Shop {
	static final String[] RARITY = {"Gratis", "Gewöhnlich", "Selten", "Episch", "Legendär", "Mythisch"};
	static final int[] RARITY_COL = {0xFF6EE07A, 0xFFB0B0C0, 0xFF4FA8FF, 0xFFB06AFF, 0xFFFFB02E, 0xFFFF4E6E};
	static final float DEAL_DISCOUNT = 0.4f;

	static int rarity(int price) {
		if (price <= 0) return 0;
		if (price <= 250) return 1;
		if (price <= 450) return 2;
		if (price <= 800) return 3;
		if (price <= 1200) return 4;
		return 5;
	}

	/** Täglich wechselndes Angebot (für alle gleich, abhängig vom Datum). */
	static Cosmetic dailyDeal() {
		List<Cosmetic> pool = new ArrayList<>();
		for (Cosmetic c : Cosmetics.ALL) if (Cosmetics.priceOf(c) >= 400) pool.add(c);
		if (pool.isEmpty()) return null;
		long day = LocalDate.now().toEpochDay();
		long h = day * 2654435761L;
		return pool.get((int) Math.floorMod(h ^ (h >>> 16), (long) pool.size()));
	}

	static int price(Cosmetic c) {
		int p = Cosmetics.priceOf(c);
		Cosmetic deal = dailyDeal();
		if (deal != null && deal == c) return Math.round(p * (1f - DEAL_DISCOUNT));
		return p;
	}

	private Shop() {
	}
}
