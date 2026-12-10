package de.levoraweb.cosmetics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Persistente Einstellungen: ausgerüstete Cosmetics, Skin-Variante, zuletzt benutzte Skin-Quellen. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance = new Config();

	/** Slot-Name -> Cosmetic-ID */
	public Map<String, String> equipped = new HashMap<>();
	public boolean slimSkin = false;
	public List<String> recentSkins = new ArrayList<>();
	/** Store: Punktestand (werden beim Spielen verdient) und gekaufte Cosmetics. */
	public int points = 250;
	public List<String> owned = new ArrayList<>();

	public boolean isOwned(String id) {
		return owned.contains(id);
	}

	public void own(String id) {
		if (!owned.contains(id)) owned.add(id);
	}

	public static Config get() {
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("levoracosmetics.json");
	}

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) {
			return;
		}
		try {
			Config c = GSON.fromJson(Files.readString(f), Config.class);
			if (c != null) {
				if (c.equipped == null) c.equipped = new HashMap<>();
				if (c.recentSkins == null) c.recentSkins = new ArrayList<>();
				if (c.owned == null) c.owned = new ArrayList<>();
				String bk = c.equipped.get("BACK");
				if (bk != null && bk.startsWith("wings_")) { c.equipped.remove("BACK"); c.equipped.put("WINGS", bk); }
				for (String id : c.equipped.values()) c.own(id); // bereits getragene Cosmetics gehören dir
				instance = c;
			}
		} catch (Exception e) {
			System.err.println("[LevoraCosmetics] Konfiguration konnte nicht geladen werden: " + e);
		}
	}

	public static void save() {
		try {
			Files.writeString(file(), GSON.toJson(instance));
		} catch (IOException e) {
			System.err.println("[LevoraCosmetics] Konfiguration konnte nicht gespeichert werden: " + e);
		}
	}

	public void addRecentSkin(String source) {
		recentSkins.remove(source);
		recentSkins.add(0, source);
		while (recentSkins.size() > 5) {
			recentSkins.remove(recentSkins.size() - 1);
		}
		save();
	}
}
