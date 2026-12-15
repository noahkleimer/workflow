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
		BUNDLES.add(new Bundle("bundle_pirate", "Strohhut-Pirat", "One Piece", 0xE53935,
				"cape_pirate", "hat_straw", "wings_phoenix", "pet_reindeer", "chain_pirate"));
		BUNDLES.add(new Bundle("bundle_ninja", "Schatten-Ninja", "Naruto", 0xFF8F1F,
				"cape_ninja", "hat_leafband", "wings_chakra", "pet_fox", "chain_crystal"));
		BUNDLES.add(new Bundle("bundle_saiyan", "Saiyajin-Krieger", "Dragon Ball", 0xFFC928,
				"cape_saiyan", "hat_saiyan", "wings_ki", "pet_shenlong", "chain_dragonball"));
		BUNDLES.add(new Bundle("bundle_curse", "Fluch-Meister", "Jujutsu Kaisen", 0x7C4DFF,
				"cape_domain", "hat_blindfold", "wings_curse", "pet_divinedog", "chain_finger"));
		BUNDLES.add(new Bundle("bundle_slayer", "Dämonenjäger", "Demon Slayer", 0x26A69A,
				"cape_haori", "hat_foxmask", "wings_flame", "pet_crow", "chain_hanafuda"));
		BUNDLES.add(new Bundle("bundle_hunter", "Hunter", "Hunter x Hunter", 0x42A5F5,
				"cape_godspeed", "hat_hunter", "wings_nen", "pet_foxbear", "chain_judgment"));
		BUNDLES.add(new Bundle("bundle_heaven", "Himmlisch", "Levora", 0xFFE082,
				"cape_heaven", "hat_halo", "wings_angel", "pet_cherub", "chain_pearl"));
	}

	private Cosmetics() {
	}
}
