package pl.kerf.project.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import pl.kerf.project.AioPvp;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/** Zapis i odczyt ustawień z config/aio_pvp.json. */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(AioPvp.MOD_ID + ".json");
	/** Wybór presetu jeszcze nie był zamknięty (nowa instalacja albo config ze starszej wersji): ekran tytułowy pokaże go raz. */
	public static boolean firstRun;
	/** Copies of the file from the last starts of the game, the newest with the highest name. */
	private static final Path BACKUPS = PATH.resolveSibling(AioPvp.MOD_ID + "-backups");
	private static final int BACKUPS_KEPT = 10;
	/** The file as it was loaded: settings this version does not know (from a newer one) go back into it on save. */
	private static JsonObject loaded = new JsonObject();

	private ConfigManager() {
	}

	public static void load() {
		if (!Files.exists(PATH)) {
			firstRun = true;
			return;
		}

		JsonObject root = null;
		try {
			root = parse(PATH);
			backup();
		} catch (IOException | RuntimeException e) {
			// A broken file must not stop the game: it is put aside before the first save replaces it, and the newest good copy takes its place.
			AioPvp.LOGGER.error("Nie udało się wczytać {} (kopia: .bak)", PATH, e);
			try {
				Files.copy(PATH, PATH.resolveSibling(PATH.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException backupError) {
				AioPvp.LOGGER.error("Nie udało się zrobić kopii uszkodzonego configu", backupError);
			}

			for (Path copy : backups().reversed()) {
				try {
					root = parse(copy);
					AioPvp.LOGGER.warn("Ustawienia przywrócone z {}", copy);
					break;
				} catch (IOException | RuntimeException copyError) {
					AioPvp.LOGGER.error("Nie udało się wczytać {}", copy, copyError);
				}
			}
		}

		if (root != null) {
			read(root);
		}
	}

	private static JsonObject parse(Path path) throws IOException {
		return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	private static void read(JsonObject root) {
		try {
			migrate(root);
		} catch (RuntimeException e) {
			AioPvp.LOGGER.error("Nie udało się przenieść ustawień ze starszej wersji", e);
		}

		loaded = root;
		// Wybór presetu pokazuje się raz: także po aktualizacji ze starszej wersji, która go nie miała.
		firstRun = !(root.has("preset_done") && root.get("preset_done").getAsBoolean());
		for (Module module : Modules.ALL) {
			JsonElement element = root.get(module.id);
			if (element != null && element.isJsonObject()) {
				try {
					module.read(element.getAsJsonObject());
				} catch (RuntimeException e) {
					// One bad module must not take the settings of all the others with it.
					AioPvp.LOGGER.error("Nie udało się wczytać ustawień modułu {}", module.id, e);
				}
			}
		}

		// Ustawienie "zapamiętuj ryzykowne moduły" jest wczytywane razem z resztą, więc dopiero teraz wiadomo, czy je przywrócić.
		for (Module module : Modules.ALL) {
			if (module instanceof pl.kerf.project.module.RiskyModule risky) {
				risky.applyRemembered();
			}
		}
	}

	/** Copies of the file, the oldest first. */
	private static List<Path> backups() {
		if (!Files.isDirectory(BACKUPS)) {
			return List.of();
		}

		try (var files = Files.list(BACKUPS)) {
			return files.filter(file -> file.getFileName().toString().endsWith(".json")).sorted().toList();
		} catch (IOException e) {
			AioPvp.LOGGER.error("Nie udało się odczytać {}", BACKUPS, e);
			return List.of();
		}
	}

	/** One copy per start of the game, unless nothing changed since the last one. */
	private static void backup() {
		try {
			List<Path> copies = backups();
			if (!copies.isEmpty() && Files.mismatch(copies.getLast(), PATH) == -1) {
				return;
			}

			Files.createDirectories(BACKUPS);
			String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS", Locale.ROOT));
			Files.copy(PATH, BACKUPS.resolve(time + ".json"), StandardCopyOption.REPLACE_EXISTING);
			for (int i = 0; i <= copies.size() - BACKUPS_KEPT; i++) {
				Files.deleteIfExists(copies.get(i));
			}
		} catch (IOException e) {
			AioPvp.LOGGER.error("Nie udało się zrobić kopii ustawień", e);
		}
	}

	/**
	 * Starsze wersje miały osobny moduł "custom_crosshair". Teraz celownik z pikseli jest częścią Crosshair Indicator,
	 * więc przenosimy narysowany celownik (jako "bez celu") i jego skalę, żeby nic nie zginęło.
	 */
	private static void migrate(JsonObject root) {
		migrateShield(root);
		migratePartyVote(root);
		if (!root.has("custom_crosshair") || !root.get("custom_crosshair").isJsonObject()) {
			return;
		}

		JsonObject old = root.getAsJsonObject("custom_crosshair");
		JsonObject crosshair = root.has("crosshair") && root.get("crosshair").isJsonObject() ? root.getAsJsonObject("crosshair") : new JsonObject();
		if (!crosshair.has("pixels") && old.has("pixels")) {
			crosshair.add("pixels", old.get("pixels"));
			if (old.has("scale")) {
				crosshair.add("scale", old.get("scale"));
			}

			if (old.has("enabled") && old.get("enabled").getAsBoolean()) {
				crosshair.addProperty("custom", true);
				crosshair.addProperty("enabled", true);
			}
		}

		root.add("crosshair", crosshair);
		root.remove("custom_crosshair");
	}

	/**
	 * Starsze wersje miały trzy moduły tarczy: "shield" (pozycja), "shield_anim_fix" i "shield_delay".
	 * Teraz to jeden moduł "shield": stare przełączniki stają się jego opcjami, a sam moduł jest włączony.
	 */
	/** Wygląd okienka głosowania przeniesiony z modułu "party_vote" do "party" (1.0.47): stare kolory i zaokrąglenie przechodzą, jeśli w party ich jeszcze nie ma. */
	private static void migratePartyVote(JsonObject root) {
		if (!root.has("party_vote") || !root.get("party_vote").isJsonObject()) {
			return;
		}

		JsonObject vote = root.getAsJsonObject("party_vote");
		JsonObject party = root.has("party") && root.get("party").isJsonObject() ? root.getAsJsonObject("party") : new JsonObject();
		String[][] keys = {{"background", "vote_background"}, {"yes_color", "vote_yes_color"}, {"no_color", "vote_no_color"}, {"rounding", "vote_rounding"}};
		boolean changed = false;
		for (String[] key : keys) {
			if (vote.has(key[0]) && !party.has(key[1])) {
				party.add(key[1], vote.get(key[0]));
				changed = true;
			}
		}

		if (changed) {
			root.add("party", party);
		}
	}

	private static void migrateShield(JsonObject root) {
		if (!root.has("shield_anim_fix") && !root.has("shield_delay")) {
			return;
		}

		JsonObject shield = root.has("shield") && root.get("shield").isJsonObject() ? root.getAsJsonObject("shield") : new JsonObject();
		if (shield.has("enabled")) {
			shield.add("position", shield.get("enabled"));
		}

		copyEnabled(root, "shield_anim_fix", shield, "anim_fix");
		copyEnabled(root, "shield_delay", shield, "delay_fix");
		shield.addProperty("enabled", true);
		root.add("shield", shield);
		root.remove("shield_anim_fix");
		root.remove("shield_delay");
	}

	private static void copyEnabled(JsonObject root, String oldId, JsonObject target, String key) {
		JsonElement old = root.get(oldId);
		if (old != null && old.isJsonObject() && old.getAsJsonObject().has("enabled")) {
			target.add(key, old.getAsJsonObject().get("enabled"));
		}
	}

	private static void keepUnknown(JsonObject from, JsonObject to) {
		from.entrySet().stream().filter(entry -> !to.has(entry.getKey())).forEach(entry -> to.add(entry.getKey(), entry.getValue()));
	}

	public static void save() {
		JsonObject root = new JsonObject();
		// Numer formatu pliku: przyszłe migracje mają się opierać na nim, nie na wykrywaniu starych kluczy.
		root.addProperty("version", 1);
		root.addProperty("preset_done", !firstRun);
		for (Module module : Modules.ALL) {
			root.add(module.id, module.write());
		}

		keepUnknown(loaded, root);
		for (Module module : Modules.ALL) {
			if (loaded.get(module.id) instanceof JsonObject old) {
				keepUnknown(old, root.getAsJsonObject(module.id));
			}
		}

		try {
			Files.createDirectories(PATH.getParent());
			// Najpierw plik tymczasowy, potem podmiana: przerwany zapis nie zostawia uciętego configu.
			Path tmp = PATH.resolveSibling(PATH.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
			try {
				Files.move(tmp, PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException | java.nio.file.AccessDeniedException e) {
				// Windows odmawia atomowej podmiany, gdy plik jest chwilowo zajęty (częste zapisy przy przeciąganiu suwaka, antywirus).
				Files.move(tmp, PATH, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			AioPvp.LOGGER.error("Nie udało się zapisać {}", PATH, e);
		}

		// Aktywny profil śledzi każdą zmianę ustawień.
		Profiles.onSave();
	}
}
