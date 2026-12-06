package pl.kerf.project.packs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Otwiera folder w menedżerze plików systemu (bez zależności od API gry, które zmienia się między wersjami). */
public final class FolderOpener {
	private FolderOpener() {
	}

	public static void open(Path dir) throws IOException {
		Files.createDirectories(dir);
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		String path = dir.toAbsolutePath().toString();
		String[] command = os.contains("win") ? new String[] {"explorer.exe", path}
			: os.contains("mac") ? new String[] {"open", path} : new String[] {"xdg-open", path};
		new ProcessBuilder(command).start();
	}
}
