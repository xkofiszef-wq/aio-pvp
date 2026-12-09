package pl.kerf.project;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;

/**
 * Własny log moda: logs/kerf-client.log w folderze gry. Zapisuje to, czego zwykły log nie pokazuje, a co jest potrzebne do
 * szukania błędów party: każdą wysłaną i odebraną wiadomość moda, odpowiedzi serwera zaraz po wysłaniu (np. antyspam)
 * i powód odrzucenia wiadomości. Plik ma najwyżej 1 MB; starszy kawałek przechodzi do kerf-client.old.log.
 */
public final class ModLog {
	private static final long MAX_BYTES = 1024L * 1024L;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
	private static BufferedWriter writer;
	private static long written;
	private static boolean failed;

	private ModLog() {
	}

	public static Path dir() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("logs");
	}

	/** Otwiera folder z logiem w eksploratorze systemu (polecenie systemu, bo 26.3 nie ma już otwierania plików w grze). */
	public static void openFolder() {
		try {
			Files.createDirectories(dir());
			String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
			String tool = os.contains("win") ? "explorer.exe" : os.contains("mac") ? "open" : "xdg-open";
			new ProcessBuilder(tool, dir().toAbsolutePath().toString()).start();
		} catch (IOException | RuntimeException e) {
			AioPvp.LOGGER.warn("Kerf Client: nie udało się otworzyć folderu logów", e);
		}
	}

	public static Path file() {
		return dir().resolve("kerf-client.log");
	}

	/** Jedna linia: czas, kategoria i treść (nowe linie w treści zamienione na " | "). */
	public static synchronized void log(String category, String message) {
		if (failed) {
			return;
		}

		try {
			if (writer == null) {
				open();
			}

			String line = LocalDateTime.now().format(TIME) + " [" + category + "] " + message.replace("\r", "").replace("\n", " | ") + "\n";
			writer.write(line);
			writer.flush();
			written += line.getBytes(StandardCharsets.UTF_8).length;
			if (written > MAX_BYTES) {
				writer.close();
				writer = null;
				Files.move(file(), dir().resolve("kerf-client.old.log"), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException | RuntimeException e) {
			// Log nie może zepsuć gry: po błędzie zapisu przestajemy próbować do restartu.
			failed = true;
			AioPvp.LOGGER.warn("Kerf Client: nie udało się zapisać logs/kerf-client.log", e);
		}
	}

	private static void open() throws IOException {
		Files.createDirectories(dir());
		Path file = file();
		written = Files.exists(file) ? Files.size(file) : 0L;
		writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		String version = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("aio_pvp")
			.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("?");
		writer.write("---- Kerf Client " + version + ", start " + LocalDateTime.now().format(TIME) + " ----\n");
	}
}
