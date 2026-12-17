package de.levoraweb.cosmetics;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Dances;
import de.levoraweb.cosmetics.cosmetic.Slot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Verbindung zum Levora-Server: lädt die eigenen Cosmetics hoch und holt die der
 * Spieler in der Nähe bzw. in der Tab-Liste. Alles Netzwerk läuft in einem eigenen Thread.
 * <p>
 * Anmeldung wie bei Minecraft-Servern: Die Mod meldet sich mit einer vom Backend vergebenen serverId bei
 * Mojang an; das Backend fragt Mojang, ob das stimmt. Das Minecraft-Login (Access-Token) geht dabei nur
 * an sessionserver.mojang.com, nie an das Backend.
 */
public final class Sync {
	/** Fest eingebaute Server-Adresse; wird benutzt, solange in den Einstellungen nichts eingetragen ist. */
	public static final String DEFAULT_URL = "psychic-barbara.tun.ply.gg:25565";

	/** @param emote laufender Tanz (oder null), emoteStart = lokale Startzeit in ms */
	public record Remote(Map<Slot, Cosmetic> equipped, boolean icon, String emote, long emoteStart) {
	}

	private static final Gson GSON = new Gson();
	private static final String MOJANG_JOIN = "https://sessionserver.mojang.com/session/minecraft/join";
	private static final long FETCH_MS = 4_000, REUPLOAD_MS = 5 * 60_000, AUTH_BACKOFF_MS = 60_000;

	private static HttpClient http;
	private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Levora-Sync");
		t.setDaemon(true);
		return t;
	});
	private static final Map<UUID, Remote> CACHE = new ConcurrentHashMap<>();

	private static volatile boolean busy;
	private static volatile String status = "Aus (keine Server-Adresse)";
	private static int ticks;

	// nur im Sync-Thread benutzt
	private static String token, tokenUrl;
	private static long tokenExp, authBackoffUntil, lastUploadAt, lastFetchAt;
	private static String lastUpload = "";

	public static String status() {
		return status;
	}

	/** Cosmetics eines anderen Spielers (oder null). */
	public static Remote get(UUID uuid) {
		if (uuid == null || !Config.get().showOthers) return null;
		return CACHE.get(uuid);
	}

	public static boolean hasIcon(UUID uuid) {
		Remote r = get(uuid);
		return r != null && r.icon();
	}

	/** Server-Adresse aus der Config, normalisiert (http:// ergänzt, ohne / am Ende) oder null. */
	static String baseUrl() {
		String u = Config.get().backendUrl;
		if (u == null || u.isBlank()) u = DEFAULT_URL;
		u = u.trim();
		if (u.isEmpty()) return null;
		if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
		while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
		return u;
	}

	/** Alle 2 Sekunden aus dem Client-Tick: Daten im Hauptthread einsammeln, Netzwerk im Sync-Thread. */
	public static void tick(Minecraft mc) {
		if (++ticks % 40 != 0) return;
		String url = baseUrl();
		if (url == null) {
			status = "Aus (keine Server-Adresse)";
			CACHE.clear();
			return;
		}
		if (busy || mc.player == null) return;
		Config c = Config.get();

		Set<UUID> ids = new LinkedHashSet<>();
		if (mc.level != null) {
			for (Player p : mc.level.players()) ids.add(p.getUUID());
		}
		ClientPacketListener con = mc.getConnection();
		if (con != null) {
			for (PlayerInfo info : con.getOnlinePlayers()) {
				if (ids.size() >= 200) break;
				ids.add(info.getProfile().id());
			}
		}
		UUID me = mc.player.getUUID();
		ids.remove(me);

		String name = mc.getUser().getName();
		String access = mc.getUser().getAccessToken();
		String payload = c.shareCosmetics ? payload(c) : null;
		boolean fetch = c.showOthers;

		busy = true;
		EXEC.execute(() -> {
			try {
				run(url, name, me, access, payload, fetch ? new ArrayList<>(ids) : List.of());
			} catch (Throwable e) {
				status = "Fehler: " + e.getClass().getSimpleName() + (e.getMessage() != null ? " – " + e.getMessage() : "");
			} finally {
				busy = false;
			}
		});
	}

	private static String payload(Config c) {
		Map<String, Object> m = new LinkedHashMap<>();
		Map<String, String> eq = new LinkedHashMap<>();
		if (!c.hideCosmetics) {
			for (Slot s : Slot.WEARABLE) {
				String id = c.equipped.get(s.name());
				if (id != null && Cosmetics.get(id) != null) eq.put(s.name(), id);
			}
		}
		m.put("equipped", eq);
		m.put("icon", c.nameIcon);
		Dances.Dance d = EmotePlayer.current();
		if (d != null && !c.hideCosmetics) {
			m.put("emote", d.id);
			m.put("emoteStart", EmotePlayer.startedAt());
		}
		return GSON.toJson(m);
	}

	// ---------------------------------------------------------------- Sync-Thread
	private static void run(String url, String name, UUID me, String access, String payload, List<UUID> ids) throws Exception {
		if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
		if (!url.equals(tokenUrl)) {
			token = null;
			lastUpload = "";
			tokenUrl = url;
		}
		long now = System.currentTimeMillis();
		String authNote = "";

		if (payload != null && (!payload.equals(lastUpload) || now - lastUploadAt > REUPLOAD_MS)) {
			String err = ensureToken(url, name, me, access);
			if (err == null) {
				HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(url + "/v1/me"))
						.header("Authorization", "Bearer " + token)
						.header("Content-Type", "application/json")
						.PUT(HttpRequest.BodyPublishers.ofString(withAge(payload))));
				if (r.statusCode() == 401) {
					token = null;
				} else if (r.statusCode() == 200) {
					lastUpload = payload;
					lastUploadAt = now;
				} else {
					authNote = " · Hochladen fehlgeschlagen (" + r.statusCode() + ")";
				}
			} else {
				authNote = " · " + err;
			}
		} else if (payload == null && !lastUpload.isEmpty() && token != null) {
			send(HttpRequest.newBuilder(URI.create(url + "/v1/me"))
					.header("Authorization", "Bearer " + token).DELETE());
			lastUpload = "";
		}

		if (!ids.isEmpty() && now - lastFetchAt > FETCH_MS) {
			lastFetchAt = now;
			Map<String, Object> body = new HashMap<>();
			List<String> list = new ArrayList<>();
			for (UUID u : ids) list.add(u.toString());
			body.put("uuids", list);
			HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(url + "/v1/players"))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body))));
			if (r.statusCode() != 200) throw new IllegalStateException("Server antwortet " + r.statusCode());
			JsonObject players = JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonObject("players");
			for (UUID u : ids) {
				JsonElement e = players == null ? null : players.get(u.toString());
				if (e == null || !e.isJsonObject()) CACHE.remove(u);
				else CACHE.put(u, parse(e.getAsJsonObject()));
			}
			CACHE.keySet().retainAll(ids);
		} else if (ids.isEmpty()) {
			CACHE.clear();
		}

		long withMod = CACHE.size();
		status = "Verbunden" + (token != null && lastUpload.length() > 0 ? " · deine Cosmetics sind sichtbar" : "")
				+ " · " + withMod + (withMod == 1 ? " Spieler" : " Spieler") + " mit Levora in der Nähe" + authNote;
	}

	/** Ersetzt die (rechnerabhängige) Startzeit durch das Alter in ms, damit die Uhren egal sind. */
	private static String withAge(String payload) {
		JsonObject o = JsonParser.parseString(payload).getAsJsonObject();
		if (o.has("emoteStart")) {
			long start = o.get("emoteStart").getAsLong();
			o.remove("emoteStart");
			o.addProperty("emoteAge", Math.max(0L, System.currentTimeMillis() - start));
		}
		return GSON.toJson(o);
	}

	private static Remote parse(JsonObject o) {
		Map<Slot, Cosmetic> eq = new EnumMap<>(Slot.class);
		JsonObject e = o.has("equipped") && o.get("equipped").isJsonObject() ? o.getAsJsonObject("equipped") : new JsonObject();
		for (Map.Entry<String, JsonElement> en : e.entrySet()) {
			try {
				Slot s = Slot.valueOf(en.getKey());
				Cosmetic c = Cosmetics.get(en.getValue().getAsString());
				if (c != null && c.slot == s) eq.put(s, c);
			} catch (Exception ignored) {
			}
		}
		boolean icon = o.has("icon") && o.get("icon").isJsonPrimitive() && o.get("icon").getAsBoolean();
		String emote = null;
		long emoteStart = 0;
		try {
			if (o.has("emote") && o.get("emote").isJsonPrimitive()) {
				String id = o.get("emote").getAsString();
				if (Dances.get(id) != null) {
					emote = id;
					long age = o.has("emoteAge") ? o.get("emoteAge").getAsLong() : 0L;
					emoteStart = System.currentTimeMillis() - Math.max(0L, age);
				}
			}
		} catch (Exception ignored) {
		}
		return new Remote(Collections.unmodifiableMap(eq), icon, emote, emoteStart);
	}

	/** @return null wenn angemeldet, sonst eine kurze Fehlermeldung */
	private static String ensureToken(String url, String name, UUID me, String access) throws Exception {
		long now = System.currentTimeMillis();
		if (token != null && now < tokenExp - 60_000) return null;
		if (now < authBackoffUntil) return "Anmeldung fehlgeschlagen, neuer Versuch gleich";
		token = null;
		authBackoffUntil = now + AUTH_BACKOFF_MS;

		Map<String, Object> ch = new HashMap<>();
		ch.put("name", name);
		HttpResponse<String> r = send(HttpRequest.newBuilder(URI.create(url + "/v1/auth/challenge"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(ch))));
		if (r.statusCode() != 200) return "Anmeldung: Server antwortet " + r.statusCode();
		String serverId = JsonParser.parseString(r.body()).getAsJsonObject().get("serverId").getAsString();

		// Bei Mojang anmelden (wie beim Betreten eines Minecraft-Servers)
		Map<String, Object> join = new HashMap<>();
		join.put("accessToken", access);
		join.put("selectedProfile", me.toString().replace("-", ""));
		join.put("serverId", serverId);
		HttpResponse<String> mj = send(HttpRequest.newBuilder(URI.create(MOJANG_JOIN))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(join))));
		if (mj.statusCode() != 204 && mj.statusCode() != 200) return "Mojang-Anmeldung abgelehnt (" + mj.statusCode() + ")";

		Map<String, Object> vf = new HashMap<>();
		vf.put("name", name);
		vf.put("serverId", serverId);
		HttpResponse<String> v = send(HttpRequest.newBuilder(URI.create(url + "/v1/auth/verify"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(vf))));
		if (v.statusCode() != 200) return "Anmeldung abgelehnt (" + v.statusCode() + ")";
		JsonObject o = JsonParser.parseString(v.body()).getAsJsonObject();
		token = o.get("token").getAsString();
		tokenExp = now + o.get("expiresIn").getAsLong() * 1000L;
		authBackoffUntil = 0;
		return null;
	}

	private static HttpResponse<String> send(HttpRequest.Builder b) throws Exception {
		return http.send(b.timeout(Duration.ofSeconds(8)).header("User-Agent", "LevoraCosmetics").build(),
				HttpResponse.BodyHandlers.ofString());
	}

	private Sync() {
	}
}
