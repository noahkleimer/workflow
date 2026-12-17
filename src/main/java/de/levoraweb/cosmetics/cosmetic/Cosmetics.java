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
			"hat_santa", "hat_antlers", "hat_icecrown", "hat_headset", "hat_snapback", "hat_cyber", "hat_astronaut",
			"hat_ufo", "hat_frog", "hat_party", "hat_chef", "hat_cowboy", "hat_mushroom", "hat_onimask", "hat_ninjamask",
			"hat_bunny", "pet_penguin", "pet_snowman", "pet_robot", "pet_slime", "pet_axolotl", "pet_bee", "pet_owl",
			"pet_luckycat", "pet_ufo", "pet_panda", "pet_frog", "pet_icedragon", "wings_frost", "wings_neon", "wings_rgb",
			"wings_starry", "wings_bat", "wings_monarch", "wings_sakura", "wings_shadow", "wings_golden",
			"chain_pixelheart", "chain_star", "chain_planet", "chain_skull", "chain_snowflake", "chain_bell",
			"chain_controller", "chain_bolt", "chain_sword", "chain_yinyang", "cape_winter", "cape_matrix", "cape_rgb",
			"cape_lava", "cape_space", "cape_moon", "cape_checker", "cape_thunder", "cape_camo", "cape_ink",
			"bundle_winter", "bundle_gamer", "bundle_space", "bundle_anime", "bundle_klm", "cape_klm", "hat_klm",
			"hat_klm_bandana", "hat_klm_pixel", "wings_klm", "pet_klm", "chain_klm", "emote_griddy", "emote_ldance",
			"emote_twerk", "emote_floss", "emote_dab", "emote_robot", "emote_jumpingjack", "emote_disco", "emote_headbang",
			"emote_shimmy", "emote_handjive", "emote_kazotsky", "emote_moonwalk", "emote_spin");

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
		BUNDLES.add(new Bundle("bundle_scout", "Aufklärungstrupp", "Attack on Titan", 0x4E8A52,
				"cape_scout", "hat_scouthood", "wings_freedom", "pet_titan", "chain_key"));
		BUNDLES.add(new Bundle("bundle_soul", "Seelenreaper", "Bleach", 0xE8E4DA,
				"cape_shinigami", "hat_hollowmask", "wings_getsuga", "pet_hellbutterfly", "chain_soul"));
		BUNDLES.add(new Bundle("bundle_devil", "Teufelsjäger", "Chainsaw Man", 0xF27A1A,
				"cape_devil", "hat_chainsaw", "wings_devil", "pet_chainsawdog", "chain_pin"));
		BUNDLES.add(new Bundle("bundle_meme", "Meme-Lord", "Memes", 0x2BD66A,
				"cape_stonks", "hat_dealwithit", "wings_pixel", "pet_doge", "chain_bling"));
		BUNDLES.add(0, new Bundle("bundle_klm", "KLM Collection", "KLM", 0xD3162B,
				"cape_klm", "hat_klm", "wings_klm", "pet_klm", "chain_klm"));
		BUNDLES.add(1, new Bundle("bundle_winter", "Winterzauber", "Winter", 0x9EE6FF,
				"cape_winter", "hat_santa", "wings_frost", "pet_penguin", "chain_snowflake"));
		BUNDLES.add(2, new Bundle("bundle_gamer", "Pro-Gamer", "Gamer", 0x39FF88,
				"cape_rgb", "hat_headset", "wings_neon", "pet_robot", "chain_controller"));
		BUNDLES.add(3, new Bundle("bundle_space", "Astronaut", "Weltraum", 0x5A8AFF,
				"cape_space", "hat_astronaut", "wings_starry", "pet_ufo", "chain_planet"));
		BUNDLES.add(4, new Bundle("bundle_anime", "Schattenkrieger", "Anime", 0xC62828,
				"cape_ink", "hat_onimask", "wings_shadow", "pet_panda", "chain_sword"));
	}

	private Cosmetics() {
	}
}
