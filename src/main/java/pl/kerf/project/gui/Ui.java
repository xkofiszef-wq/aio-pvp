package pl.kerf.project.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Widgets;

/**
 * Wspólny wygląd pomocniczych ekranów (picker koloru, edytory). Korzysta z tej samej palety i prymitywów
 * co menu główne, więc wszystkie ekrany wyglądają spójnie.
 */
public final class Ui {
	public static final int PAD = 6;
	/** Promień rogów dużych okien (o 2 px większy niż przycisków, bo okno je obejmuje); komponent "Panel szklany" w Figmie. */
	public static final int PANEL_R = 6;

	private Ui() {
	}

	/**
	 * Strona menu rysuje tło osadzonego ekranu: vanillowe tło (rozmycie, przyciemnienie) jest wtedy pomijane
	 * (ScreenScaleMixin), a panele ekranu rysują się jako karty w stylu menu.
	 */
	public static boolean childBackground;

	/** Ekran jest stroną w oknie menu (SettingsScreen): bez własnego panelu i przycisku "Gotowe", wstecz daje menu. */
	public static boolean embedded(net.minecraft.client.gui.screens.Screen self, net.minecraft.client.gui.screens.Screen parent) {
		return parent instanceof SettingsScreen host && host.embeds(self);
	}

	/** Pole tekstowe w stylu menu: ciemne tło, ramka w kolorze akcentu, gdy jest aktywne, opcjonalna lupa. */
	public static void field(GuiGraphics context, int x, int y, int w, int h, boolean focused, boolean searchIcon) {
		Widgets.field(context, x, y, w, h, focused, searchIcon);
	}

	/** Karta wiersza w stylu menu (jak ustawienia modułu): zaokrąglona, jaśniejsza pod kursorem. */
	public static void card(GuiGraphics context, int x, int y, int w, int h, boolean hover) {
		Widgets.card(context, x, y, w, h, hover);
	}

	/** Suwak w stylu menu: tor, wypełnienie akcentem i biała gałka. */
	public static void slider(GuiGraphics context, int x, int y, int w, float fraction, int color) {
		Widgets.slider(context, x, y, w, fraction, color);
	}

	/** Tekst łamany na linie o danej szerokości (najwyżej maxLines, ostatnia skrócona wielokropkiem). */
	public static java.util.List<String> wrap(Font font, String text, int width, int maxLines) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (font.width(next) <= width || line.isEmpty()) {
				line = new StringBuilder(next);
			} else {
				lines.add(line.toString());
				line = new StringBuilder(word);
			}
		}

		if (!line.isEmpty()) {
			lines.add(line.toString());
		}

		if (lines.size() > maxLines) {
			java.util.List<String> cut = new java.util.ArrayList<>(lines.subList(0, maxLines));
			cut.set(maxLines - 1, ellipsis(font, cut.get(maxLines - 1) + " " + lines.get(maxLines), width));
			return cut;
		}

		return lines;
	}

	/** Powrót z ekranu: osadzony w oknie menu zamyka tylko swoją stronę, samodzielny wraca do poprzedniego ekranu. */
	public static void back(net.minecraft.client.gui.screens.Screen self, net.minecraft.client.gui.screens.Screen parent) {
		if (parent instanceof SettingsScreen host && host.embeds(self)) {
			host.closeEmbedded();
			return;
		}

		//? if <26.2 {
		net.minecraft.client.Minecraft.getInstance().setScreen(parent);
		//?} else {
		/*net.minecraft.client.Minecraft.getInstance().gui.setScreen(parent);
		*///?}
	}

	/** Okno pomocnicze: mocniej kryjące niż menu, bo bywa nad światem bez rozmycia (edytor HUD). */
	public static void panel(GuiGraphics context, int x, int y, int w, int h) {
		if (childBackground) {
			card(context, x, y, w, h, false);
			return;
		}

		Widgets.defaultWindow(context, x, y, w, h);
	}

	public static void inset(GuiGraphics context, int x, int y, int w, int h) {
		Widgets.inset(context, x, y, w, h);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return Widgets.inside(mx, my, x, y, w, h);
	}

	/** Szachownica pod kolorami z kryciem, żeby było widać przezroczystość. */
	public static void checker(GuiGraphics context, int x, int y, int w, int h) {
		Widgets.checker(context, x, y, w, h);
	}

	/** Dźwięk kliknięcia jak w przyciskach moda (dla rysowanych ręcznie przycisków ikon). */
	public static void click() {
		net.minecraft.client.Minecraft.getInstance().getSoundManager().play(pl.kerf.project.render.Compat.forUI(
			net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.35F));
	}

	public static String ellipsis(Font font, String text, int width) {
		return Draw.fit(font, text, width);
	}
}
