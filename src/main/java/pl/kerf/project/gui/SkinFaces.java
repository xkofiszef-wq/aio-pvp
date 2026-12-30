package pl.kerf.project.gui;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.properties.Property;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import pl.kerf.project.AioPvp;
import pl.kerf.project.ModLog;

/**
 * Pamięta twarze (głowa + nakładka 8x8) graczy, których widziałeś: znajomych i osób z party. Dzięki temu offline albo na innym
 * serwerze zamiast domyślnego Steve'a/Alexa widać ich prawdziwy skin. Twarz bierzemy z danych profilu gracza z listy serwera,
 * a gdy gracza nigdy nie było na liście, pobieramy skin z Mojanga (po UUID albo po nicku). Zapis w config/aio_pvp-faces.json.
 */
public final class SkinFaces {
	private static final int MAX_FACES = 400;
	private static final long RETRY_MS = 10 * 60_000L;
	private static final Gson GSON = new Gson();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(AioPvp.MOD_ID + "-faces.json");
	/** Nick (małe litery) -> 64 kolory ARGB twarzy, wiersz po wierszu. */
	private static final Map<String, int[]> FACES = new ConcurrentHashMap<>();
	/** Nick -> kiedy ostatnio próbowaliśmy (udane też): bez tego każda klatka odpalałaby pobieranie. */
	private static final Map<String, Long> TRIED = new ConcurrentHashMap<>();
	private static final ExecutorService POOL = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "aio-skin-faces");
		thread.setDaemon(true);
		return thread;
	});
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
	private static volatile boolean loaded;
	private static volatile boolean dirty;

	private SkinFaces() {
	}

	/** Skin of a player from the tab list, also when the server sent it without a signature. */
	public static PlayerSkin skin(PlayerInfo info) {
		return skin(info, info.getProfile().id());
	}

	/**
	 * The game shows the default skin when the server sends textures without a valid signature (many networks do) or does not list
	 * the player at all. Player heads (items) have no such rule, so their cache gives the real skin: from the unsigned textures,
	 * else from Mojang by UUID, or by name on servers with offline UUIDs. The default skin stays until it is loaded.
	 */
	public static PlayerSkin skin(PlayerInfo info, UUID uuid) {
		PlayerSkin listed = info == null ? null : info.getSkin();
		if (listed != null && !listed.equals(DefaultPlayerSkin.get(info.getProfile().id()))) {
			return listed;
		}

		ResolvableProfile profile = null;
		if (info != null && info.getProfile().properties().containsKey("textures")) {
			profile = ResolvableProfile.createResolved(info.getProfile());
		} else if (uuid.version() == 4) {
			profile = ResolvableProfile.createUnresolved(uuid);
		} else if (info != null && info.getProfile().name().matches("[A-Za-z0-9_]{3,16}")) {
			profile = ResolvableProfile.createUnresolved(info.getProfile().name());
		}

		if (profile != null) {
			return Minecraft.getInstance().playerSkinRenderCache().getOrDefault(profile).playerSkin();
		}

		return listed != null ? listed : DefaultPlayerSkin.get(uuid);
	}

	/** Gracz jest na liście serwera: zapamiętaj jego twarz (raz na sesję, bo skin mógł się zmienić). */
	public static void remember(String name, PlayerInfo info) {
		String key = key(name);
		if (key.isEmpty() || info == null || !claim(key, true)) {
			return;
		}

		String textures = null;
		try {
			for (Property property : info.getProfile().properties().get("textures")) {
				textures = property.value();
				break;
			}
		} catch (Throwable t) {
			ModLog.log("faces", "profile read failed: " + t);
		}

		String value = textures;
		POOL.execute(() -> store(key, value));
	}

	/** Rysuje zapamiętaną twarz. Zwraca false, gdy jej nie ma (wtedy rysuj domyślny skin); nieznaną zleca do pobrania. */
	public static boolean draw(GuiGraphics context, String name, String uuid, int x, int y, int size, int tint) {
		String key = key(name);
		if (key.isEmpty()) {
			return false;
		}

		load();
		int[] face = FACES.get(key);
		if (face == null) {
			if (claim(key, false)) {
				String id = uuid;
				POOL.execute(() -> store(key, id == null || id.isBlank() ? textureByName(name) : textureByUuid(id)));
			}

			return false;
		}

		int alpha = tint >>> 24;
		for (int row = 0; row < 8; row++) {
			int y0 = y + row * size / 8;
			int y1 = y + (row + 1) * size / 8;
			for (int col = 0; col < 8; col++) {
				int pixel = face[row * 8 + col];
				int a = (pixel >>> 24) * alpha / 255;
				context.fill(x + col * size / 8, y0, x + (col + 1) * size / 8, y1, a << 24 | pixel & 0xFFFFFF);
			}
		}

		return true;
	}

	private static String key(String name) {
		return name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
	}

	/** Czy wolno teraz zacząć pobieranie dla tego nicku (raz na RETRY_MS; przy "refresh" raz na sesję). */
	private static boolean claim(String key, boolean refresh) {
		load();
		long now = System.currentTimeMillis();
		Long last = TRIED.get(key);
		if (last != null && (refresh || now - last < RETRY_MS)) {
			return false;
		}

		TRIED.put(key, now);
		return true;
	}

	/** Z wartości właściwości "textures" (base64 JSON) wyciąga adres skina, pobiera PNG i zapisuje twarz. */
	private static void store(String key, String texturesValue) {
		try {
			if (texturesValue == null) {
				return;
			}

			JsonObject root = JsonParser.parseString(new String(Base64.getDecoder().decode(texturesValue))).getAsJsonObject();
			String url = root.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
			// Mojang podaje adresy tekstur jako http://textures.minecraft.net/...; ten sam host działa też po https.
			URI uri = URI.create(url.startsWith("http://") ? "https://" + url.substring(7) : url);
			// Adres pochodzi z danych serwera (może być wrogi): tylko https i tylko tekstury Mojanga.
			if (!"https".equals(uri.getScheme()) || uri.getHost() == null || !uri.getHost().equals("textures.minecraft.net")) {
				return;
			}

			HttpResponse<InputStream> response = HTTP.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8)).build(), HttpResponse.BodyHandlers.ofInputStream());
			if (response.statusCode() != 200) {
				return;
			}

			byte[] bytes;
			try (InputStream in = response.body()) {
				bytes = in.readNBytes(256 * 1024);
			}

			BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
			if (image == null || image.getWidth() < 64 || image.getHeight() < 16) {
				return;
			}

			int[] face = face(image);
			if (FACES.size() >= MAX_FACES && !FACES.containsKey(key)) {
				FACES.keySet().stream().findFirst().ifPresent(FACES::remove);
			}

			FACES.put(key, face);
			dirty = true;
			save();
		} catch (Throwable t) {
			ModLog.log("faces", "store " + key + " failed: " + t);
		}
	}

	/** The 8x8 face with its hat layer. Old 64x32 skins without transparency have no hat, the game drops that layer too. */
	public static int[] face(BufferedImage image) {
		boolean hats = image.getHeight() != 32;
		for (int i = 0; !hats && i < 32 * 32; i++) {
			hats = image.getRGB(32 + i % 32, i / 32) >>> 24 < 0x80;
		}

		int[] face = new int[64];
		for (int row = 0; row < 8; row++) {
			for (int col = 0; col < 8; col++) {
				int hat = image.getRGB(40 + col, 8 + row);
				face[row * 8 + col] = 0xFF000000 | (hats && hat >>> 24 > 0x80 ? hat : image.getRGB(8 + col, 8 + row));
			}
		}

		return face;
	}

	private static String textureByUuid(String uuid) {
		try {
			// Mojang przyjmuje UUID bez myślników.
			String id = uuid.replace("-", "");
			JsonObject profile = getJson("https://sessionserver.mojang.com/session/minecraft/profile/" + id);
			return profile == null ? null : profile.getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
		} catch (Throwable t) {
			return null;
		}
	}

	private static String textureByName(String name) {
		try {
			if (!name.matches("[A-Za-z0-9_]{1,16}")) {
				return null;
			}

			JsonObject found = getJson("https://api.mojang.com/users/profiles/minecraft/" + name);
			return found == null ? null : textureByUuid(found.get("id").getAsString());
		} catch (Throwable t) {
			return null;
		}
	}

	private static JsonObject getJson(String url) throws Exception {
		HttpResponse<String> response = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).build(), HttpResponse.BodyHandlers.ofString());
		return response.statusCode() == 200 ? JsonParser.parseString(response.body()).getAsJsonObject() : null;
	}

	private static synchronized void load() {
		if (loaded) {
			return;
		}

		loaded = true;
		try {
			if (Files.exists(PATH)) {
				Map<String, int[]> read = GSON.fromJson(Files.readString(PATH), new TypeToken<Map<String, int[]>>() { }.getType());
				if (read != null) {
					read.forEach((key, face) -> {
						// One flat color is a face saved by an older version from a skin without a hat: load it again.
						if (face != null && face.length == 64 && java.util.Arrays.stream(face).distinct().count() > 1) {
							FACES.put(key, face);
						}
					});
				}
			}
		} catch (Throwable t) {
			ModLog.log("faces", "load failed: " + t);
		}
	}

	private static synchronized void save() {
		if (!dirty) {
			return;
		}

		dirty = false;
		try {
			Files.writeString(PATH, GSON.toJson(FACES));
		} catch (Throwable t) {
			ModLog.log("faces", "save failed: " + t);
		}
	}
}
