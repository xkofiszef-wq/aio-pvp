package pl.kerf.project;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;

/**
 * Przy starcie gry pyta GitHuba o wydania moda. Gdy dla tej wersji Minecrafta jest nowsze,
 * w menu na dole po lewej wysuwa się na kilka sekund małe powiadomienie (tylko po angielsku).
 */
public final class UpdateCheck {
	private static final String RELEASES = "https://api.github.com/repos/xkofiszef-wq/aio-pvp/releases?per_page=30";
	private static final long LIFE = 9000L;
	private static final long SLIDE = 250L;
	private static final int MAX_WIDTH = 170;
	private static final int HEIGHT = 30;

	private static String current = "";
	private static volatile String latest;
	private static long shownAt;

	private UpdateCheck() {
	}

	public static void start() {
		// Wersja moda to "1.0.55+1.21.11": przed plusem wersja moda, po nim Minecraft (tak samo jak tagi wydań).
		String full = FabricLoader.getInstance().getModContainer(AioPvp.MOD_ID)
			.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
		int plus = full.indexOf('+');
		if (plus < 0) {
			return;
		}

		current = full.substring(0, plus);
		// W środowisku deweloperskim (testy) nie pytamy GitHuba.
		if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
			return;
		}

		String suffix = full.substring(plus);
		HttpRequest request = HttpRequest.newBuilder(URI.create(RELEASES)).timeout(Duration.ofSeconds(10))
			.header("Accept", "application/vnd.github+json").header("User-Agent", "kerf-client-mod").GET().build();
		HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
			.sendAsync(request, HttpResponse.BodyHandlers.ofString())
			.thenAccept(response -> {
				if (response.statusCode() != 200) {
					ModLog.log("update", "GitHub odpowiedział " + response.statusCode());
					return;
				}

				String best = null;
				for (JsonElement release : JsonParser.parseString(response.body()).getAsJsonArray()) {
					String tag = release.getAsJsonObject().get("tag_name").getAsString();
					if (tag.startsWith("v") && tag.endsWith(suffix) && !release.getAsJsonObject().get("draft").getAsBoolean()) {
						String version = tag.substring(1, tag.length() - suffix.length());
						if (newer(version, best == null ? current : best)) {
							best = version;
						}
					}
				}

				if (best != null) {
					found(best);
				}
			})
			.exceptionally(error -> {
				ModLog.log("update", "Nie udało się sprawdzić wydań: " + error);
				return null;
			});
	}

	/** Nowsze wydanie znalezione: powiadomienie pokaże się przy najbliższym menu. */
	public static void found(String version) {
		ModLog.log("update", "Nowsze wydanie: " + version + " (masz " + current + ")");
		latest = version;
		shownAt = 0L;
	}

	/** true, gdy a jest nowsze od b ("1.0.10" > "1.0.9"). */
	public static boolean newer(String a, String b) {
		String[] x = a.split("\\.");
		String[] y = b.split("\\.");
		try {
			for (int i = 0; i < Math.max(x.length, y.length); i++) {
				int left = i < x.length ? Integer.parseInt(x[i]) : 0;
				int right = i < y.length ? Integer.parseInt(y[i]) : 0;
				if (left != right) {
					return left > right;
				}
			}
		} catch (NumberFormatException e) {
			return false;
		}

		return false;
	}

	public static void render(GuiGraphics context) {
		String version = latest;
		Minecraft client = Minecraft.getInstance();
		// Tylko w menu (nie zasłania czatu w grze) i dopiero gdy zniknie ekran ładowania, żeby czas nie leciał pod nim.
		//? if <26.2 {
		if (version == null || client.level != null || client.getOverlay() != null) {
		//?} else {
		/*if (version == null || client.level != null || client.gui.overlay() != null) {
		*///?}
			return;
		}

		if (!pl.kerf.project.module.Modules.GUI_THEME.updateNotice.on()) {
			return;
		}

		long now = System.currentTimeMillis();
		if (shownAt == 0L) {
			shownAt = now;
		}

		long age = now - shownAt;
		if (age > LIFE) {
			latest = null;
			return;
		}

		Font font = client.font;
		String title = "Kerf Client update";
		String message = version + " is available";
		// Krótki tekst i ramka na jego miarę: mieści się z lewej obok przycisków ekranu tytułowego.
		int width = Math.min(MAX_WIDTH, Math.max(font.width(title), font.width(message)) + 16);
		float t = Math.min(Anim.ease(age / (float) SLIDE), Anim.ease((LIFE - age) / (float) SLIDE));
		int x = 6 - Math.round((1.0F - t) * (width + 10));
		// Nad napisem z wersją Minecrafta, który ekran tytułowy rysuje w samym rogu.
		int y = context.guiHeight() - 16 - HEIGHT;
		context.nextStratum();
		Draw.shadow(context, x, y, width, HEIGHT, 4, 3);
		Draw.card(context, x, y, width, HEIGHT, 4, Theme.GLASS_STRONG, Theme.BORDER);
		Draw.round(context, x + 1, y + 5, 2, HEIGHT - 10, 1, Theme.ACCENT);
		Draw.text(context, font, Draw.fit(font, title, width - 14), x + 9, y + 6, Theme.TEXT);
		Draw.text(context, font, Draw.fit(font, message, width - 14), x + 9, y + 17, Theme.TEXT_3);
	}
}
