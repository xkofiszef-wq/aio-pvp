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
