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
	/** Erstattung pro gekauftem Teil, das es nicht mehr gibt. */
	private static final int REFUND = 600;
	public List<String> owned = new ArrayList<>();

	// ---- Einstellungen (Mod-Menü)
	/** Zugang zum Store: Button im Pause-Menü. */
	public boolean pauseButton = true;
	/** Zugang zum Store: Button im Inventar. */
	public boolean inventoryButton = true;
	/** Zugang zum Store: Chat-Befehle /cosmetics und /levora. */
	public boolean chatCommand = true;
	/** Alle Cosmetics ausblenden (ohne sie abzulegen). */
	public boolean hideCosmetics = false;
	/** Levora-Icon vor dem eigenen Namen (Namensschild, Tab-Liste). */
	public boolean nameIcon = true;
	/** Eigenes Namensschild in der Third-Person-Ansicht (F5) anzeigen. */
	public boolean ownNameTag = true;
	/** Anderer Levora-Server, z. B. "abc.tun.ply.gg:25565". Leer = eingebauter Standard-Server. */
	public String backendUrl = "";
	/** Eigene Cosmetics und Icon über den Server mit anderen teilen. */
	public boolean shareCosmetics = true;
	/** Cosmetics und Icons anderer Levora-Spieler anzeigen. */
	public boolean showOthers = true;
	/** Beim Tanzen in die Third-Person-Ansicht (von vorne) wechseln. */
	public boolean emoteCamera = true;
	/** Position des Inventar-Buttons: 0 = oben links, 1 = oben rechts. */
	public int inventoryButtonSide = 0;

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
				// Alte Cosmetics (vor 1.2) gibt es nicht mehr: unbekannte IDs entfernen
				c.equipped.values().removeIf(id -> de.levoraweb.cosmetics.cosmetic.Cosmetics.get(id) == null);
				c.equipped.keySet().removeIf(k -> { try { de.levoraweb.cosmetics.cosmetic.Slot.valueOf(k); return false; } catch (IllegalArgumentException e) { return true; } });
				// Seit 1.6 gibt es nur noch 5 Teile pro Kategorie: gekaufte, entfernte Teile werden erstattet
				int removed = 0;
				for (java.util.Iterator<String> it = c.owned.iterator(); it.hasNext(); ) {
					String id = it.next();
					if (de.levoraweb.cosmetics.cosmetic.Cosmetics.get(id) == null) {
						it.remove();
						removed++;
					}
				}
				c.points += removed * REFUND;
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
