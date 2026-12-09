package pl.kerf.libs.theme;

import net.minecraft.client.gui.GuiGraphics;

/** Gotowe tła w stylu biblioteki: pole tekstowe, karta, wstawka, okno, suwak. Kolory biorą się z bieżącego motywu (Theme). */
public final class Widgets {
	/** Promień rogów dużych okien (o 2 px większy niż przycisków, bo okno je obejmuje). */
	public static final int WINDOW_R = 6;

	@FunctionalInterface
	public interface Painter {
		void paint(GuiGraphics context, int x, int y, int w, int h);
	}

	/** Jak rysować okno (Surface.WINDOW); mod może to podmienić, np. na kartę, gdy okno jest stroną w jego menu. */
	public static Painter windowPainter = Widgets::defaultWindow;

	private Widgets() {
	}

	/** Pole tekstowe: ciemne tło, ramka w kolorze akcentu, gdy jest aktywne, opcjonalna lupa. */
	public static void field(GuiGraphics context, int x, int y, int w, int h, boolean focused, boolean searchIcon) {
		Draw.roundExact(context, x, y, w, h, 4, Theme.INSET);
		Draw.outlineExact(context, x, y, w, h, 4, focused ? Theme.ACCENT : Theme.BORDER);
		if (searchIcon) {
			Draw.icon(context, Draw.Icon.SEARCH, x + 5, y + (h - 9) / 2, focused ? Theme.TEXT_2 : Theme.TEXT_4);
		}
	}

	/** Pole z kontrolą wartości: przy błędzie czerwona ramka zamiast akcentu (jak w Cloth Config). */
	public static void field(GuiGraphics context, int x, int y, int w, int h, boolean focused, boolean searchIcon, boolean invalid) {
		field(context, x, y, w, h, focused, searchIcon);
		if (invalid) {
			invalid(context, x, y, w, h);
		}
	}

	/** Czerwona ramka błędnej wartości na dowolnym polu (np. vanillowym z własną ramką); rysować po polu. */
	public static void invalid(GuiGraphics context, int x, int y, int w, int h) {
		Draw.outlineExact(context, x, y, w, h, 4, Theme.DANGER);
		Draw.outlineExact(context, x + 1, y + 1, w - 2, h - 2, 3, Theme.alpha(Theme.DANGER, 0x60));
	}

	/** Karta wiersza: zaokrąglona, jaśniejsza pod kursorem. */
	public static void card(GuiGraphics context, int x, int y, int w, int h, boolean hover) {
		Draw.roundExact(context, x, y, w, h, 5, hover ? Theme.CARD_HOVER : Theme.CARD);
		Draw.outlineExact(context, x, y, w, h, 5, hover ? Theme.BORDER_STRONG : Theme.BORDER);
	}

	/** Karta z płynnym hoverem (0..1, np. z Hovers): kolory przechodzą łagodnie zamiast przeskakiwać. */
	public static void card(GuiGraphics context, int x, int y, int w, int h, float hover) {
		Draw.roundExact(context, x, y, w, h, 5, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
		Draw.outlineExact(context, x, y, w, h, 5, Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hover));
	}

	/** Suwak: tor, wypełnienie kolorem i biała gałka. */
	public static void slider(GuiGraphics context, int x, int y, int w, float fraction, int color) {
		Draw.roundExact(context, x, y, w, 4, 2, Theme.SURFACE_3);
		int filled = Math.round(w * Math.max(0.0F, Math.min(1.0F, fraction)));
		Draw.roundExact(context, x, y, Math.max(4, filled), 4, 2, color);
		Draw.roundExact(context, x + filled - 4, y - 2, 8, 8, 4, 0xFFF2F4F8);
	}

	/** Okno (przez windowPainter). */
	public static void window(GuiGraphics context, int x, int y, int w, int h) {
		windowPainter.paint(context, x, y, w, h);
	}

	/** Domyślne okno: miękki cień, mocno kryjące szkło motywu i mocniejsza ramka. */
	public static void defaultWindow(GuiGraphics context, int x, int y, int w, int h) {
		Draw.shadow(context, x, y, w, h, WINDOW_R, 4);
		Draw.card(context, x, y, w, h, WINDOW_R, Theme.GLASS_STRONG, Theme.BORDER_STRONG);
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
}
