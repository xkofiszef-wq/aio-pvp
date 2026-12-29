package pl.kerf.project;

import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import pl.kerf.project.module.Modules;

/**
 * Language of the menu and the HUD of the mod (Settings, English by default). Texts in the code are Polish and are the keys of
 * assets/aio_pvp/i18n/&lt;code&gt;.json. A text that a language does not have is shown in English.
 */
public final class Lang {
	/** In the order of the language setting; Polish has no file, because its texts are the keys. */
	private static final String[] CODES = {"en", "pl", "de", "es", "fr", "pt", "it", "cs", "ru", "uk", "tr", "zh"};
	private static final int POLISH = 1;
	private static final Map<String, String> EN = load("en");
	private static Map<String, String> current = EN;
	private static int loaded;

	private Lang() {
	}

	/** The smooth fonts have no Chinese letters, so Chinese uses the font of the game for everything. */
	public static boolean smoothFont() {
		return Modules.GUI_THEME.language.get() != 11;
	}

	/** Tekst w wybranym języku. */
	public static String t(String polish) {
		int language = Modules.GUI_THEME.language.get();
		if (polish == null || language == POLISH) {
			return polish;
		}

		if (language != loaded) {
			current = language == 0 ? EN : load(CODES[language]);
			loaded = language;
		}

		String text = current.get(polish);
		return text != null ? text : EN.getOrDefault(polish, polish);
	}

	/** Czy dla tego tekstu jest tłumaczenie (do testu: wszystkie teksty GUI mają je mieć). */
	public static boolean has(String polish) {
		return EN.containsKey(polish);
	}

	private static Map<String, String> load(String code) {
		Map<String, String> map = new HashMap<>();
		try (InputStream in = Lang.class.getResourceAsStream("/assets/aio_pvp/i18n/" + code + ".json")) {
			if (in != null) {
				JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
					.entrySet().forEach(entry -> map.put(entry.getKey(), entry.getValue().getAsString()));
			}
		} catch (Exception e) {
			// Uszkodzony plik tłumaczeń nie może zablokować gry: zostaje angielski.
			AioPvp.LOGGER.error("Nie udało się wczytać tłumaczeń", e);
		}

		return map;
	}
}
