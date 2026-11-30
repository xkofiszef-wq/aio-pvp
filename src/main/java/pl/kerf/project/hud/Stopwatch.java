package pl.kerf.project.hud;

import net.minecraft.client.KeyMapping;
import org.jspecify.annotations.Nullable;

/** Stoper: klawisz start/stop (pauza zachowuje czas) i reset. Klawisze ustawiasz w Sterowaniu. */
public final class Stopwatch {
	public static @Nullable KeyMapping startKey;
	public static @Nullable KeyMapping resetKey;
	private static long elapsed;
	private static long startedAt = -1L;

	private Stopwatch() {
	}

	public static void tick() {
		while (startKey != null && startKey.consumeClick()) {
			if (startedAt < 0L) {
				startedAt = System.currentTimeMillis();
			} else {
				elapsed += System.currentTimeMillis() - startedAt;
				startedAt = -1L;
			}
		}

		while (resetKey != null && resetKey.consumeClick()) {
			elapsed = 0L;
			startedAt = startedAt < 0L ? -1L : System.currentTimeMillis();
		}
	}

	public static boolean running() {
		return startedAt >= 0L;
	}

	/** Czas w formacie m:ss.cc (setne sekundy). */
	public static String text() {
		long ms = elapsed + (startedAt >= 0L ? System.currentTimeMillis() - startedAt : 0L);
		return String.format(java.util.Locale.ROOT, "%d:%02d.%02d", ms / 60000L, ms / 1000L % 60L, ms / 10L % 100L);
	}
}
