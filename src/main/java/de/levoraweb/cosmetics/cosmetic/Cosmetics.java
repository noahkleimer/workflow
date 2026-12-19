package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Registry aller Cosmetics und Bundles. Die Modelle liegen in Capes, Hats, Wings, Pets und Chains. */
public final class Cosmetics {
	public static final List<Cosmetic> ALL = new ArrayList<>();
	public static final List<Bundle> BUNDLES = new ArrayList<>();
	private static final Map<String, Cosmetic> BY_ID = new HashMap<>();
	private static final Map<String, Integer> PRICE = new HashMap<>();
	private static final Map<String, String> THEME = new HashMap<>();

	public static Cosmetic get(String id) {
		return BY_ID.get(id);
	}

	public static List<Cosmetic> in(Slot slot) {
		List<Cosmetic> out = new ArrayList<>();
		for (Cosmetic c : ALL) if (c.slot == slot) out.add(c);
		return out;
	}

	public static Cosmetic equipped(Slot slot) {
		String id = Config.get().equipped.get(slot.name());
		return id == null ? null : BY_ID.get(id);
	}

	/** Preis in Punkten (0 = gratis). */
	public static int priceOf(Cosmetic c) {
		return PRICE.getOrDefault(c.id, 500);
	}

	/** Kollektion/Thema (z. B. "Street King") oder "Levora". */
	public static String themeOf(Cosmetic c) {
		return THEME.getOrDefault(c.id, "Levora");
	}

	public static Bundle bundleOf(Cosmetic c) {
		for (Bundle b : BUNDLES) if (b.items.contains(c.id)) return b;
		return null;
	}

	/** Neu in diesem Update (Badge im Store). */
	private static final java.util.Set<String> NEW = java.util.Set.of(
			"cape_circuit", "hat_headset", "wings_neon", "pet_drone", "chain_controller",
			"cape_graffiti", "hat_snapback", "wings_drip", "pet_bulldog", "chain_cuban",
			"cape_arcade", "hat_vr", "wings_pixel", "pet_slime", "chain_token",
			"cape_jersey", "hat_cyber", "wings_holo", "pet_cyberwolf", "chain_trophy");

	public static boolean isNew(String id) {
		return NEW.contains(id);
	}

	static void add(Cosmetic c, int price, String theme) {
		ALL.add(c);
		BY_ID.put(c.id, c);
		PRICE.put(c.id, price);
		THEME.put(c.id, theme);
	}

	static {
		Capes.register();
		Hats.register();
		Wings.register();
		Pets.register();
		Chains.register();
		Dances.register();
		BUNDLES.add(new Bundle("bundle_klm", "KLM Collection", "KLM", 0xD3162B,
				"cape_klm", "hat_klm", "wings_klm", "pet_klm", "chain_klm"));
		BUNDLES.add(new Bundle("bundle_neon", "Neon-Gamer", "Neon Gamer", 0x2AF5FF,
				"cape_circuit", "hat_headset", "wings_neon", "pet_drone", "chain_controller"));
		BUNDLES.add(new Bundle("bundle_street", "Street King", "Street King", 0xF2C14E,
				"cape_graffiti", "hat_snapback", "wings_drip", "pet_bulldog", "chain_cuban"));
		BUNDLES.add(new Bundle("bundle_arcade", "Pixel-Arcade", "Pixel Arcade", 0xE04DFF,
				"cape_arcade", "hat_vr", "wings_pixel", "pet_slime", "chain_token"));
		BUNDLES.add(new Bundle("bundle_esports", "Esports-Pro", "Esports Pro", 0x1E5BFF,
				"cape_jersey", "hat_cyber", "wings_holo", "pet_cyberwolf", "chain_trophy"));
	}

	private Cosmetics() {
	}
}
