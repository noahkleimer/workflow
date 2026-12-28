package de.levoraweb.cosmetics;
import java.util.*;
public final class Config {
	private static final Config I = new Config();
	public Map<String, String> equipped = new HashMap<>();
	public List<String> owned = new ArrayList<>();
	public static Config get() { return I; }
	public boolean isOwned(String id) { return owned.contains(id); }
}
