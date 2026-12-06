package pl.kerf.project.packs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;
import pl.kerf.project.AioPvp;

/**
 * Wyszukiwanie i pobieranie resource packów oraz shaderów z Modrinth (publiczne API v2, bez klucza).
 * Wszystko poza wątkiem gry. Pobrany plik trafia do .part, jest sprawdzany sumą SHA-512 z API i dopiero wtedy
 * przenoszony na miejsce; akceptujemy tylko pliki .zip z hosta cdn.modrinth.com.
 */
public final class ModrinthClient {
	private static final String API = "https://api.modrinth.com/v2";
	private static final long MAX_BYTES = 400L * 1024 * 1024;
	private static final ExecutorService POOL = Executors.newFixedThreadPool(2, runnable -> {
		Thread thread = new Thread(runnable, "aio-modrinth");
		thread.setDaemon(true);
		return thread;
	});
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
	/** Modrinth wymaga rozpoznawalnego User-Agent. */
	private static final String AGENT = "xkofiszef-wq/aio-pvp (Minecraft mod; github.com/xkofiszef-wq/aio-pvp)";

	/** Rodzaj paczki: resource pack albo shader. */
	public enum Kind {
		RESOURCE_PACK("resourcepack"),
		SHADER("shader");

		final String type;

		Kind(String type) {
			this.type = type;
		}
	}

	/** iconUrl może być null (projekt bez ikony); color to kolor projektu z Modrinth albo 0. */
	public record Hit(String id, String title, String author, String description, long downloads, Kind kind, String iconUrl, int color) {
	}

	/** Ikona gotowa do tekstury: ARGB, size x size. */
	public record Icon(String id, int size, int[] argb) {
	}

	private ModrinthClient() {
	}

	public static String minecraftVersion() {
		return FabricLoader.getInstance().getModContainer("minecraft").map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
	}

	public static CompletableFuture<List<Hit>> search(String query, Kind kind) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				String facets = "[[\"project_type:" + kind.type + "\"],[\"versions:" + minecraftVersion() + "\"]]";
				String url = API + "/search?limit=30&index=" + (query.isBlank() ? "downloads" : "relevance")
					+ "&query=" + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8) + "&facets=" + URLEncoder.encode(facets, StandardCharsets.UTF_8);
				JsonObject root = JsonParser.parseString(get(url)).getAsJsonObject();
				List<Hit> hits = new ArrayList<>();
				for (JsonElement element : root.getAsJsonArray("hits")) {
					JsonObject o = element.getAsJsonObject();
					hits.add(new Hit(o.get("project_id").getAsString(), o.get("title").getAsString(), o.get("author").getAsString(),
						o.get("description").getAsString(), o.get("downloads").getAsLong(), kind,
						o.has("icon_url") && !o.get("icon_url").isJsonNull() ? o.get("icon_url").getAsString() : null,
						o.has("color") && !o.get("color").isJsonNull() ? o.get("color").getAsInt() | 0xFF000000 : 0));
				}

				return hits;
			} catch (IOException | InterruptedException | RuntimeException e) {
				throw new java.util.concurrent.CompletionException(e);
			}
		}, POOL);
	}

	/** Pobiera najnowszą wersję paczki zgodną z wersją gry do {@code folder}; zwraca nazwę pliku. */
	public static CompletableFuture<String> install(Hit hit, Path folder) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				String url = API + "/project/" + URLEncoder.encode(hit.id(), StandardCharsets.UTF_8) + "/version?game_versions="
					+ URLEncoder.encode("[\"" + minecraftVersion() + "\"]", StandardCharsets.UTF_8);
				JsonArray versions = JsonParser.parseString(get(url)).getAsJsonArray();
				if (versions.isEmpty()) {
					throw new IOException("Brak wersji dla " + minecraftVersion());
				}

				JsonObject file = null;
				for (JsonElement element : versions.get(0).getAsJsonObject().getAsJsonArray("files")) {
					JsonObject candidate = element.getAsJsonObject();
					if (file == null || candidate.has("primary") && candidate.get("primary").getAsBoolean()) {
						file = candidate;
					}
				}

				if (file == null) {
					throw new IOException("Wersja bez plików");
				}

				URI uri = URI.create(file.get("url").getAsString());
				if (!"https".equals(uri.getScheme()) || !"cdn.modrinth.com".equals(uri.getHost())) {
					throw new IOException("Nieznany adres pobierania");
				}

				// Sama nazwa pliku, bez ścieżki (zabezpieczenie przed ../).
				String name = Path.of(file.get("filename").getAsString()).getFileName().toString();
				if (!name.toLowerCase(Locale.ROOT).endsWith(".zip") || name.contains("..")) {
					throw new IOException("Pomijam plik inny niż .zip: " + name);
				}

				Files.createDirectories(folder);
				Path target = folder.resolve(name).normalize();
				if (!target.getParent().equals(folder.normalize())) {
					throw new IOException("Zła nazwa pliku");
				}

				if (Files.exists(target)) {
					return name;
				}

				Path part = folder.resolve(name + ".part");
				HttpRequest request = HttpRequest.newBuilder(uri).header("User-Agent", AGENT).timeout(Duration.ofMinutes(5)).build();
				HttpResponse<InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
				if (response.statusCode() != 200) {
					throw new IOException("HTTP " + response.statusCode());
				}

				MessageDigest digest = MessageDigest.getInstance("SHA-512");
				long total = 0;
				try (InputStream in = response.body(); var out = Files.newOutputStream(part)) {
					byte[] buffer = new byte[64 * 1024];
					int read;
					while ((read = in.read(buffer)) > 0) {
						total += read;
						if (total > MAX_BYTES) {
							throw new IOException("Plik za duży");
						}

						digest.update(buffer, 0, read);
						out.write(buffer, 0, read);
					}
				} catch (IOException e) {
					Files.deleteIfExists(part);
					throw e;
				}

				String expected = file.getAsJsonObject("hashes").get("sha512").getAsString();
				if (!HexFormat.of().formatHex(digest.digest()).equalsIgnoreCase(expected)) {
					Files.deleteIfExists(part);
					throw new IOException("Suma kontrolna się nie zgadza");
				}

				Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
				return name;
			} catch (IOException | InterruptedException | java.security.NoSuchAlgorithmException | RuntimeException e) {
				AioPvp.LOGGER.warn("Pobieranie z Modrinth nie powiodło się: {}", hit.title(), e);
				throw new java.util.concurrent.CompletionException(e);
			}
		}, POOL);
	}

	/** Pobiera ikonę projektu i skaluje ją do size x size (tylko z cdn.modrinth.com, najwyżej 2 MB); null, gdy się nie da (np. webp). */
	public static CompletableFuture<Icon> icon(Hit hit, int size) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				if (hit.iconUrl() == null) {
					return null;
				}

				URI uri = URI.create(hit.iconUrl());
				if (!"https".equals(uri.getScheme()) || !"cdn.modrinth.com".equals(uri.getHost())) {
					return null;
				}

				HttpRequest request = HttpRequest.newBuilder(uri).header("User-Agent", AGENT).timeout(Duration.ofSeconds(15)).build();
				HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
				if (response.statusCode() != 200 || response.body().length > 2 * 1024 * 1024) {
					return null;
				}

				java.awt.image.BufferedImage source = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(response.body()));
				if (source == null) {
					return null;
				}

				java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
				java.awt.Graphics2D g = scaled.createGraphics();
				g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
				g.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);
				g.drawImage(source, 0, 0, size, size, null);
				g.dispose();
				return new Icon(hit.id(), size, scaled.getRGB(0, 0, size, size, null, 0, size));
			} catch (IOException | InterruptedException | RuntimeException e) {
				return null;
			}
		}, POOL);
	}

	private static String get(String url) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", AGENT).timeout(Duration.ofSeconds(15)).build();
		HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) {
			throw new IOException("HTTP " + response.statusCode());
		}

		return response.body();
	}
}
