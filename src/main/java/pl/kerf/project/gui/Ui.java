package pl.kerf.project.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.Theme;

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
		Draw.roundExact(context, x, y, w, h, 4, Theme.INSET);
		Draw.outlineExact(context, x, y, w, h, 4, focused ? Theme.ACCENT : Theme.BORDER);
		if (searchIcon) {
			Draw.icon(context, Draw.Icon.SEARCH, x + 5, y + (h - 9) / 2, focused ? Theme.TEXT_2 : Theme.TEXT_4);
		}
	}

	/** Karta wiersza w stylu menu (jak ustawienia modułu): zaokrąglona, jaśniejsza pod kursorem. */
	public static void card(GuiGraphics context, int x, int y, int w, int h, boolean hover) {
		Draw.roundExact(context, x, y, w, h, 5, hover ? Theme.CARD_HOVER : Theme.CARD);
		Draw.outlineExact(context, x, y, w, h, 5, hover ? Theme.BORDER_STRONG : Theme.BORDER);
	}

	/** Suwak w stylu menu: tor, wypełnienie akcentem i biała gałka. */
	public static void slider(GuiGraphics context, int x, int y, int w, float fraction, int color) {
		Draw.roundExact(context, x, y, w, 4, 2, Theme.SURFACE_3);
		int filled = Math.round(w * Math.max(0.0F, Math.min(1.0F, fraction)));
		Draw.roundExact(context, x, y, Math.max(4, filled), 4, 2, color);
		Draw.roundExact(context, x + filled - 4, y - 2, 8, 8, 4, 0xFFF2F4F8);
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

		Draw.shadow(context, x, y, w, h, PANEL_R, 4);
		Draw.card(context, x, y, w, h, PANEL_R, Theme.GLASS_STRONG, Theme.BORDER_STRONG);
	}

	public static void inset(GuiGraphics context, int x, int y, int w, int h) {
		Draw.round(context, x, y, w, h, 4, Theme.INSET);
		Draw.outline(context, x, y, w, h, 4, Theme.BORDER);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** Szachownica pod kolorami z kryciem, żeby było widać przezroczystość. */
	public static void checker(GuiGraphics context, int x, int y, int w, int h) {
		int cell = 4;
		for (int cy = 0; cy < h; cy += cell) {
			for (int cx = 0; cx < w; cx += cell) {
				boolean dark = (cx / cell + cy / cell) % 2 == 0;
				context.fill(x + cx, y + cy, x + Math.min(w, cx + cell), y + Math.min(h, cy + cell), dark ? 0xFF6A6E78 : 0xFF9EA3AD);
			}
		}
	}

	/** Dźwięk kliknięcia jak w przyciskach moda (dla rysowanych ręcznie przycisków ikon). */
	public static void click() {
		net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
			net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.35F));
	}

	public static String ellipsis(Font font, String text, int width) {
		return Draw.fit(font, text, width);
	}
}
