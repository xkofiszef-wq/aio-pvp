package pl.kerf.project.packs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import pl.kerf.project.AioPvp;

/**
 * Shader packi przez Iris (opcjonalny). Iris nie jest zależnością: jego klasy wołamy refleksją, więc mod działa bez niego,
 * a Pack Manager wtedy tylko pokazuje listę i pobiera paczki. Wszystkie wywołania są w try/catch, bo API Iris się zmienia.
 */
public final class IrisBridge {
	private IrisBridge() {
	}

	public static boolean present() {
		return FabricLoader.getInstance().isModLoaded("iris");
	}

	public static Path folder() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("shaderpacks");
	}

	/** Nazwy paczek w folderze shaderpacks (pliki .zip i katalogi), alfabetycznie. */
	public static List<String> installed() {
		List<String> names = new ArrayList<>();
		try (Stream<Path> stream = Files.isDirectory(folder()) ? Files.list(folder()) : Stream.<Path>empty()) {
			stream.forEach(path -> {
				String name = path.getFileName().toString();
				if (Files.isDirectory(path) || name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
					names.add(name);
				}
			});
		} catch (IOException e) {
			AioPvp.LOGGER.warn("Nie udało się wczytać listy shaderów", e);
		}

		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	/** Aktywna paczka (null = wyłączone albo brak Iris). */
	public static String active() {
		if (!present()) {
			return null;
		}

		try {
			Object config = config();
			boolean enabled = (boolean) config.getClass().getMethod("areShadersEnabled").invoke(config);
			Object name = config.getClass().getMethod("getShaderPackName").invoke(config);
			if (!enabled || !(name instanceof Optional<?> optional) || optional.isEmpty()) {
				return null;
			}

			return String.valueOf(optional.get());
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	/** Włącza paczkę (null = wyłącz shadery); zwraca false, gdy Iris nie odpowiedział. */
	public static boolean apply(String name) {
		if (!present()) {
			return false;
		}

		try {
			Object config = config();
			if (name != null) {
				config.getClass().getMethod("setShaderPackName", String.class).invoke(config, name);
			}

			config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, name != null);
			config.getClass().getMethod("save").invoke(config);
			Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
			iris.getMethod("reload").invoke(null);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			AioPvp.LOGGER.warn("Nie udało się przełączyć shaderów przez Iris", e);
			return false;
		}
	}

	private static Object config() throws ReflectiveOperationException {
		return Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null);
	}
}
