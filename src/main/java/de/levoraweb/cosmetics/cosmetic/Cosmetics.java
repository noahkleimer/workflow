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

	/** Kollektion/Thema (z. B. "One Piece") oder "Levora". */
	public static String themeOf(Cosmetic c) {
		return THEME.getOrDefault(c.id, "Levora");
	}

	public static Bundle bundleOf(Cosmetic c) {
		for (Bundle b : BUNDLES) if (b.items.contains(c.id)) return b;
		return null;
	}

	/** Neu in diesem Update (Badge im Store). */
	private static final java.util.Set<String> NEW = java.util.Set.of(
			"cape_swords", "hat_swordband", "wings_dragonwind", "pet_snail", "chain_katana",
			"cape_fire", "hat_cowboy", "pet_devilfruit", "chain_beads",
			"cape_egoist", "hat_striker", "wings_ego", "pet_football", "chain_puzzle",
			"cape_monster", "hat_dribbler", "wings_monster", "pet_monster", "chain_boot");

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
		BUNDLES.add(new Bundle("bundle_strawhat", "Strohhut-Kapitän", "One Piece", 0xE53935,
				"cape_pirate", "hat_straw", "wings_phoenix", "pet_reindeer", "chain_pirate"));
		BUNDLES.add(new Bundle("bundle_swords", "Drei-Schwerter-Kämpfer", "One Piece", 0x3E8E4A,
				"cape_swords", "hat_swordband", "wings_dragonwind", "pet_snail", "chain_katana"));
		BUNDLES.add(new Bundle("bundle_firefist", "Feuerfaust", "One Piece", 0xF08A24,
				"cape_fire", "hat_cowboy", "wings_flame", "pet_devilfruit", "chain_beads"));
		BUNDLES.add(new Bundle("bundle_egoist", "Ego-Stürmer", "Blue Lock", 0x1E4FD8,
				"cape_egoist", "hat_striker", "wings_ego", "pet_football", "chain_puzzle"));
		BUNDLES.add(new Bundle("bundle_monster", "Monster-Dribbler", "Blue Lock", 0xF2C21E,
				"cape_monster", "hat_dribbler", "wings_monster", "pet_monster", "chain_boot"));
	}

	private Cosmetics() {
	}
}
