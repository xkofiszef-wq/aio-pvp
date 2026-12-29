package pl.kerf.project.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;
import net.fabricmc.loader.api.FabricLoader;
import pl.kerf.project.AioPvp;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.RiskyModule;

/**
 * Profile: zapisane zestawy wszystkich ustawień moda (włączone funkcje, ich ustawienia, skróty
 * i pozycje HUD-u). Aktywny profil zapisuje się sam przy każdej zmianie; przełączenie najpierw zapisuje bieżący stan.
 * Profil da się udostępnić kodem (tylko różnice względem ustawień domyślnych, skompresowane): bez żadnego serwera,
 * kopiujesz tekst, druga osoba go wkleja. Dane świata (waypointy, party, notatki) i język nie są częścią profilu.
 */
public final class Profiles {
	public static final class Profile {
		public String name;
		JsonObject data;

		Profile(String name, JsonObject data) {
			this.name = name;
			this.data = data;
		}
	}

	/** AIO1- = gzip (stare kody, nadal przyjmowane); AIO2- = deflate bez nagłówka i ze słownikiem nazw, ok. 40% krócej. */
	private static final String CODE_PREFIX_V1 = "AIO1-";
	private static final String CODE_PREFIX = "AIO2-";
	private static final int MAX_NAME = 24;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(AioPvp.MOD_ID + "-profiles.json");
	/** Ustawienia, które nie należą do profilu: dane świata i preferencje tej konkretnej osoby. */
	private static final Map<String, Set<String>> PRIVATE = Map.of(
		"party", Set.of("saved_party", "personal_notes"),
		"waypoints", Set.of("data", "shared"),
		"gui_theme", Set.of("language", "menu_scale", "menu"));

	private static final List<Profile> LIST = new ArrayList<>();
	private static String active;
	private static boolean loaded;
	private static JsonObject defaults;

	private Profiles() {
	}

	public static List<Profile> all() {
		ensure();
		return Collections.unmodifiableList(LIST);
	}

	public static Profile active() {
		ensure();
		for (Profile profile : LIST) {
			if (profile.name.equals(active)) {
				return profile;
			}
		}

		return LIST.isEmpty() ? null : LIST.getFirst();
	}

	/** Pierwsze użycie: wczytuje plik profili, a bez niego tworzy profil "Default" z obecnych ustawień. */
	private static void ensure() {
		if (loaded) {
			return;
		}

		loaded = true;
		try {
			if (Files.exists(PATH)) {
				JsonObject root = JsonParser.parseString(Files.readString(PATH, StandardCharsets.UTF_8)).getAsJsonObject();
				for (JsonElement element : root.getAsJsonArray("profiles")) {
					JsonObject o = element.getAsJsonObject();
					LIST.add(new Profile(o.get("name").getAsString(), o.getAsJsonObject("data")));
				}

				active = root.has("active") ? root.get("active").getAsString() : null;
			}
		} catch (IOException | RuntimeException e) {
			AioPvp.LOGGER.error("Nie udało się wczytać {}, profile zaczynają się od nowa", PATH, e);
			LIST.clear();
		}

		if (LIST.isEmpty()) {
			LIST.add(new Profile("Default", snapshot()));
			active = "Default";
			write();
		}
	}

	/** Obecne ustawienia wszystkich modułów bez danych świata. */
	private static JsonObject snapshot() {
		JsonObject root = new JsonObject();
		for (Module module : Modules.ALL) {
			JsonObject json = module.write();
			PRIVATE.getOrDefault(module.id, Set.of()).forEach(json::remove);
			root.add(module.id, json);
		}

		return root;
	}

	/** Wołane przy każdym zapisie configu: aktywny profil dostaje bieżące ustawienia. */
	static void onSave() {
		if (!loaded) {
			return;
		}

		Profile current = active();
		if (current != null) {
			current.data = snapshot();
			write();
		}
	}

	public static Profile create(String name) {
		ensure();
		Profile profile = new Profile(unique(name), snapshot());
		LIST.add(profile);
		write();
		return profile;
	}

	/** Przełącza profil: bieżący zapisuje się, wybrany wczytuje się w miejsce obecnych ustawień. */
	public static void switchTo(Profile profile) {
		ensure();
		Profile current = active();
		if (current == profile) {
			return;
		}

		if (current != null) {
			current.data = snapshot();
		}

		active = profile.name;
		apply(profile.data);
		ConfigManager.save();
	}

	/** Ustawienia z profilu; brakujące wracają do domyślnych, dane świata i ryzykowne moduły zostają jak są. */
	private static void apply(JsonObject data) {
		for (Module module : Modules.ALL) {
			JsonObject current = module.write();
			JsonObject next = data.has(module.id) && data.get(module.id).isJsonObject() ? data.getAsJsonObject(module.id).deepCopy() : new JsonObject();
			for (String key : PRIVATE.getOrDefault(module.id, Set.of())) {
				if (current.has(key)) {
					next.add(key, current.get(key));
				}
			}

			// Freelook i Instant Hit włącza się tylko świadomie (z ostrzeżeniem), nigdy z cudzego profilu.
			if (module instanceof RiskyModule) {
				next.addProperty("enabled", module.wanted());
			}

			module.reset();
			module.read(next);
		}

		Modules.WAYPOINTS.looks.forget();
		Modules.MARKERS.looks.forget();
		Modules.PARTY.looks.forget();
		Modules.GUI_THEME.sync();
	}

	public static void rename(Profile profile, String name) {
		ensure();
		String clean = name.strip();
		if (clean.isEmpty() || clean.equals(profile.name)) {
			return;
		}

		boolean wasActive = profile.name.equals(active);
		profile.name = unique(clean.length() > MAX_NAME ? clean.substring(0, MAX_NAME) : clean);
		if (wasActive) {
			active = profile.name;
		}

		write();
	}

	/** Usuwa profil; ostatniego nie da się usunąć, a po usunięciu aktywnego wczytuje się pierwszy z pozostałych. */
	public static boolean delete(Profile profile) {
		ensure();
		if (LIST.size() <= 1) {
			return false;
		}

		boolean wasActive = profile == active();
		LIST.remove(profile);
		if (wasActive) {
			Profile next = LIST.getFirst();
			active = next.name;
			apply(next.data);
			ConfigManager.save();
		}

		write();
		return true;
	}

	private static String unique(String name) {
		String base = name.isBlank() ? "Profil" : name;
		String candidate = base;
		int n = 2;
		while (exists(candidate)) {
			candidate = base + " (" + n++ + ")";
		}

		return candidate;
	}

	private static boolean exists(String name) {
		return LIST.stream().anyMatch(profile -> profile.name.equalsIgnoreCase(name));
	}

	// --- kod do udostępniania ---

	/** Ustawienia domyślne wszystkich modułów (liczone raz: moduł na chwilę wraca do domyślnych i od razu do swoich). */
	private static JsonObject defaults() {
		if (defaults == null) {
			defaults = new JsonObject();
			for (Module module : Modules.ALL) {
				JsonObject own = module.write();
				module.reset();
				JsonObject def = module.write();
				module.read(own);
				defaults.add(module.id, def);
			}
		}

		return defaults;
	}

	/** Kod profilu: "AIO2-" + skompresowany JSON z nazwą i ustawieniami innymi niż domyślne. */
	public static String export(Profile profile) {
		ensure();
		JsonObject data = profile == active() ? snapshot() : profile.data;
		JsonObject diff = new JsonObject();
		JsonObject def = defaults();
		for (Map.Entry<String, JsonElement> module : data.entrySet()) {
			if (!module.getValue().isJsonObject()) {
				continue;
			}

			JsonObject base = def.has(module.getKey()) ? def.getAsJsonObject(module.getKey()) : new JsonObject();
			JsonObject changed = new JsonObject();
			for (Map.Entry<String, JsonElement> setting : module.getValue().getAsJsonObject().entrySet()) {
				if (!setting.getValue().equals(base.get(setting.getKey()))) {
					changed.add(setting.getKey(), setting.getValue());
				}
			}

			if (!changed.isEmpty()) {
				diff.add(module.getKey(), changed);
			}
		}

		JsonObject root = new JsonObject();
		root.addProperty("n", profile.name);
		root.add("d", diff);
		Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
		deflater.setDictionary(ProfileDictionary.BYTES);
		try (ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DeflaterOutputStream out = new DeflaterOutputStream(bytes, deflater)) {
			out.write(root.toString().getBytes(StandardCharsets.UTF_8));
			out.finish();
			return CODE_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
		} catch (IOException e) {
			throw new IllegalStateException(e);
		} finally {
			deflater.end();
		}
	}

	/** Rozpakowuje kod (AIO1- albo AIO2-) do JSON-a, najwyżej 1 MB: wklejony śmieć nie może zapchać pamięci. */
	private static JsonObject unpack(String clean) throws IOException {
		boolean v1 = clean.startsWith(CODE_PREFIX_V1);
		byte[] packed = Base64.getUrlDecoder().decode(clean.substring(CODE_PREFIX.length()));
		byte[] bytes;
		if (v1) {
			try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
				bytes = gzip.readNBytes(1 << 20);
			}
		} else {
			Inflater inflater = new Inflater(true);
			inflater.setDictionary(ProfileDictionary.BYTES);
			try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(packed), inflater)) {
				bytes = in.readNBytes(1 << 20);
			} finally {
				inflater.end();
			}
		}

		return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** Dodaje profil z kodu (nie przełącza na niego). Zły kod: IllegalArgumentException z powodem. */
	public static Profile importCode(String code) {
		ensure();
		String clean = code.strip();
		if (!clean.startsWith(CODE_PREFIX) && !clean.startsWith(CODE_PREFIX_V1)) {
			throw new IllegalArgumentException("To nie jest kod profilu Kerf Client.");
		}

		JsonObject root;
		try {
			root = unpack(clean);
		} catch (IOException | RuntimeException e) {
			throw new IllegalArgumentException("Kod jest uszkodzony albo niepełny.");
		}

		JsonObject data = defaults().deepCopy();
		JsonObject diff = root.has("d") && root.get("d").isJsonObject() ? root.getAsJsonObject("d") : new JsonObject();
		for (Map.Entry<String, JsonElement> module : diff.entrySet()) {
			if (!data.has(module.getKey()) || !module.getValue().isJsonObject()) {
				// Nieznany moduł (nowsza wersja moda u nadawcy): pomijamy.
				continue;
			}

			JsonObject target = data.getAsJsonObject(module.getKey());
			Set<String> skip = PRIVATE.getOrDefault(module.getKey(), Set.of());
			for (Map.Entry<String, JsonElement> setting : module.getValue().getAsJsonObject().entrySet()) {
				if (!skip.contains(setting.getKey())) {
					target.add(setting.getKey(), setting.getValue());
				}
			}
		}

		String name = root.has("n") ? root.get("n").getAsString() : "Profil";
		Profile profile = new Profile(unique(name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name), data);
		LIST.add(profile);
		write();
		return profile;
	}

	private static void write() {
		JsonObject root = new JsonObject();
		if (active != null) {
			root.addProperty("active", active);
		}

		JsonArray list = new JsonArray();
		for (Profile profile : LIST) {
			JsonObject o = new JsonObject();
			o.addProperty("name", profile.name);
			o.add("data", profile.data);
			list.add(o);
		}

		root.add("profiles", list);
		try {
			Files.createDirectories(PATH.getParent());
			Path tmp = PATH.resolveSibling(PATH.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
			Files.move(tmp, PATH, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			AioPvp.LOGGER.error("Nie udało się zapisać {}", PATH, e);
		}
	}
}
