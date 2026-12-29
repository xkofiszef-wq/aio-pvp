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

	/** The screen to come back to from a screen opened by self: the menu when self is its page, otherwise self. */
	public static net.minecraft.client.gui.screens.Screen host(net.minecraft.client.gui.screens.Screen self, net.minecraft.client.gui.screens.Screen parent) {
		return embedded(self, parent) ? parent : self;
	}

	/** Width of the list slab when the screen is a tool of the new menu (its left part lies on the list, the rest on the page), otherwise 0. */
	public static int split(net.minecraft.client.gui.screens.Screen self, net.minecraft.client.gui.screens.Screen parent) {
		return parent instanceof KerfMenu menu && menu.embeds(self) ? menu.listW() : 0;
	}

	/** Pole tekstowe w stylu menu: ciemne tło, ramka w kolorze akcentu, gdy jest aktywne, opcjonalna lupa. */
	public static void field(GuiGraphics context, int x, int y, int w, int h, boolean focused, boolean searchIcon) {
		Widgets.field(context, x, y, w, h, focused, searchIcon);
	}

	public static void field(GuiGraphics context, int x, int y, int w, int h, boolean focused, boolean searchIcon, boolean invalid) {
		Widgets.field(context, x, y, w, h, focused, searchIcon, invalid);
	}

	/** Karta wiersza w stylu menu (jak ustawienia modułu): zaokrąglona, jaśniejsza pod kursorem. */
	public static void card(GuiGraphics context, int x, int y, int w, int h, boolean hover) {
		Widgets.card(context, x, y, w, h, hover);
	}

	public static void card(GuiGraphics context, int x, int y, int w, int h, float hover) {
		Widgets.card(context, x, y, w, h, hover);
	}

	/** Suwak w stylu menu: tor, wypełnienie akcentem i biała gałka. */
	public static void slider(GuiGraphics context, int x, int y, int w, float fraction, int color) {
		Widgets.slider(context, x, y, w, fraction, color);
	}

	/** Tekst łamany na linie o danej szerokości (najwyżej maxLines, ostatnia skrócona wielokropkiem). */
	public static java.util.List<String> wrap(Font font, String text, int width, int maxLines) {
		return Draw.wrap(font, text, width, maxLines);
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
			if (Theme.slab) {
				// The page slab of the menu is already there.
				return;
			}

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

	/** Rebuilds a screen that changed by itself without interrupting the player: the field they type in keeps the focus, the cursor and the selection. */
	public static void keepTyping(net.minecraft.client.gui.screens.Screen screen, Runnable rebuild) {
		if (!(screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox old)) {
			rebuild.run();
			return;
		}

		int cursor = old.getCursorPosition();
		String selected = old.getHighlighted();
		int anchor = old.getValue().startsWith(selected, cursor) ? cursor + selected.length() : cursor - selected.length();
		rebuild.run();
		for (var child : screen.children()) {
			// The new field is another object with the same narrated name.
			if (child instanceof net.minecraft.client.gui.components.EditBox box && box.active && box.getMessage().equals(old.getMessage())) {
				screen.setFocused(box);
				box.setCursorPosition(cursor);
				box.setHighlightPos(anchor);
				return;
			}
		}
	}
}
