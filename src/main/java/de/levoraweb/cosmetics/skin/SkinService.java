package de.levoraweb.cosmetics.skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.levoraweb.cosmetics.Config;
import net.minecraft.client.Minecraft;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;

/** Skin-Upload über die offizielle Mojang-API (benötigt einen gültigen Microsoft-Login). */
public final class SkinService {
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final String SKIN_API = "https://api.minecraftservices.com/minecraft/profile/skins";

	/** Liefert eine Statusmeldung oder wirft eine Exception mit lesbarer Meldung. */
	public static CompletableFuture<String> apply(String raw, boolean slim) {
		String token = Minecraft.getInstance().getUser().getAccessToken();
		return CompletableFuture.supplyAsync(() -> {
			try {
				String src = raw.trim();
				if (src.length() > 1 && src.startsWith("\"") && src.endsWith("\"")) {
					src = src.substring(1, src.length() - 1);
				}
				if (token == null || token.isBlank() || token.equals("0")) {
					throw new IllegalStateException("Kein gültiger Microsoft-Account (Offline/Dev-Login).");
				}
				HttpResponse<String> res;
				if (src.matches("(?i)^https?://.+")) {
					res = uploadUrl(token, src.replaceFirst("(?i)^http://", "https://"), slim);
				} else if (src.matches("^[A-Za-z0-9_]{1,16}$")) {
					String[] info = lookup(src);
					res = uploadUrl(token, info[0], Boolean.parseBoolean(info[1]));
				} else {
					res = uploadFile(token, Path.of(src), slim);
				}
				if (res.statusCode() == 401) throw new IllegalStateException("Login abgelaufen, Spiel neu starten.");
				if (res.statusCode() / 100 != 2) throw new IllegalStateException("Mojang lehnte ab (" + res.statusCode() + ").");
				Config.get().addRecentSkin(raw.trim());
				return "Skin geändert. Sichtbar nach Neu-Beitritt (Cache kann ~1 Min dauern).";
			} catch (RuntimeException e) {
				throw e;
			} catch (Exception e) {
				throw new IllegalStateException(e.getMessage() == null ? e.toString() : e.getMessage(), e);
			}
		});
	}

	private static HttpResponse<String> uploadUrl(String token, String url, boolean slim) throws Exception {
		JsonObject body = new JsonObject();
		body.addProperty("variant", slim ? "slim" : "classic");
		body.addProperty("url", url);
		return HTTP.send(HttpRequest.newBuilder(URI.create(SKIN_API))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
	}

	private static HttpResponse<String> uploadFile(String token, Path file, boolean slim) throws Exception {
		if (!Files.isRegularFile(file) || Files.size(file) > 1_000_000) {
			throw new IllegalStateException("Datei nicht gefunden oder zu groß.");
		}
		byte[] png = Files.readAllBytes(file);
		BufferedImage img = ImageIO.read(file.toFile());
		if (img == null || img.getWidth() != 64 || (img.getHeight() != 64 && img.getHeight() != 32)) {
			throw new IllegalStateException("Skin muss ein PNG mit 64x64 sein.");
		}
		String boundary = "----levora" + System.nanoTime();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n"
				+ (slim ? "slim" : "classic") + "\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\n"
				+ "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		out.write(png);
		out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
		return HTTP.send(HttpRequest.newBuilder(URI.create(SKIN_API))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "multipart/form-data; boundary=" + boundary)
				.POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
	}

	/** Spielername -> {Skin-URL, "true" wenn slim}. */
	private static String[] lookup(String name) throws Exception {
		HttpResponse<String> r1 = HTTP.send(HttpRequest.newBuilder(
				URI.create("https://api.mojang.com/users/profiles/minecraft/" + name)).GET().build(),
				HttpResponse.BodyHandlers.ofString());
		if (r1.statusCode() != 200) throw new IllegalStateException("Spieler nicht gefunden: " + name);
		String id = JsonParser.parseString(r1.body()).getAsJsonObject().get("id").getAsString();
		HttpResponse<String> r2 = HTTP.send(HttpRequest.newBuilder(
				URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + id)).GET().build(),
				HttpResponse.BodyHandlers.ofString());
		if (r2.statusCode() != 200) throw new IllegalStateException("Profil nicht abrufbar (Rate-Limit?).");
		JsonArray props = JsonParser.parseString(r2.body()).getAsJsonObject().getAsJsonArray("properties");
		for (JsonElement e : props) {
			JsonObject o = e.getAsJsonObject();
			if (!"textures".equals(o.get("name").getAsString())) continue;
			String json = new String(Base64.getDecoder().decode(o.get("value").getAsString()), StandardCharsets.UTF_8);
			JsonObject skin = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures").getAsJsonObject("SKIN");
			boolean slim = skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
			return new String[]{skin.get("url").getAsString().replaceFirst("^http://", "https://"), String.valueOf(slim)};
		}
		throw new IllegalStateException("Dieser Spieler hat keinen Skin.");
	}

	private SkinService() {
	}
}
