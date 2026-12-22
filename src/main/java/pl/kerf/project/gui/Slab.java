package pl.kerf.project.gui;

import java.util.List;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;

/**
 * Shared pieces of the tool screens in the new menu (Party, Waypoints, Profiles, Packs, Gallery): the left part of such a screen
 * lies on the list slab and the rest on the page slab. "split" is the width of the list slab, see {@link Ui#split}.
 */
final class Slab {
	static final int ROW = 30;
	/** Free space at the right end of the header, under the close button of the menu. */
	static final int CLOSE = 22;

	private Slab() {
	}

	static boolean small(int split) {
		return split < 200;
	}

	static int pageX(int split) {
		return split + (small(split) ? 9 : 14);
	}

	static int pageW(int width, int split) {
		return width - pageX(split) - (small(split) ? 9 : 14);
	}

	static int headY(int split) {
		return small(split) ? 8 : 12;
	}

	static int searchY(int split) {
		return small(split) ? 8 : 10;
	}

	static void placeSearch(EditBox box, int split) {
		Fields.place(box, 27, searchY(split) + 6, split - 42, 10);
		box.setTextColor(Theme.TEXT);
	}

	static void search(GuiGraphics context, int split, boolean focused) {
		int y = searchY(split);
		Draw.cut(context, 8, y, split - 18, 20, 5, Draw.TR | Draw.BL, Theme.RAIL);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_search"), 13, y + 5, 10, focused ? Theme.TEXT : Theme.TEXT_3);
	}

	/** Box of a text field on the page, drawn under the field. */
	static void field(GuiGraphics context, int x, int y, int w, int h, boolean focused) {
		Draw.cut(context, x, y, w, h, 3, Draw.TL | Draw.BR, Theme.INSET);
		if (focused) {
			context.fill(x, y + h - 1, x + w - 3, y + h, Theme.ACCENT);
		}
	}

	/** Position of each tab {x, y, w}; tabs that do not fit go to the next line. */
	private static int[][] tabs(Font font, String[] names, int split, int y) {
		int[][] out = new int[names.length][];
		int x = 14;
		for (int i = 0; i < names.length; i++) {
			int w = font.width(names[i]);
			if (i > 0 && x + w > split - 6) {
				x = 14;
				y += 13;
			}

			out[i] = new int[] {x, y, w};
			x += w + 9;
		}

		return out;
	}

	/** Draws text tabs and returns the y under them. */
	static int drawTabs(GuiGraphics context, Font font, String[] names, int split, int y, int active, double mx, double my) {
		int[][] rects = tabs(font, names, split, y);
		int over = tabAt(font, names, split, y, mx, my);
		for (int i = 0; i < names.length; i++) {
			Draw.text(context, font, names[i], rects[i][0], rects[i][1], i == active || i == over ? Theme.TEXT : Theme.TEXT_3);
		}

		return rects[names.length - 1][1] + 14;
	}

	static int tabsBottom(Font font, String[] names, int split, int y) {
		return tabs(font, names, split, y)[names.length - 1][1] + 14;
	}

	static int tabAt(Font font, String[] names, int split, int y, double mx, double my) {
		int[][] rects = tabs(font, names, split, y);
		for (int i = 0; i < names.length; i++) {
			if (Ui.inside(mx, my, rects[i][0] - 4, rects[i][1] - 3, rects[i][2] + 8, 13)) {
				return i;
			}
		}

		return -1;
	}

	/** Title and subtitle of a 30 px row; the icon (18 px at x 14) is drawn by the caller. right = where the text has to end. */
	static void rowText(GuiGraphics context, Font font, int y, int right, String title, String subtitle, int color) {
		Draw.text(context, font, Draw.fit(font, title, right - 39), 39, y + 6, color);
		context.drawString(font, MenuFont.small(fit(font, MenuFont::small, subtitle, right - 39)), 39, y + 16, Theme.TEXT_3, false);
	}

	/** Header of the page: title and up to two lines of description beside a 26 px icon drawn by the caller; returns the y under it. */
	static int head(GuiGraphics context, Font font, int split, int width, String title, String description, int reserved) {
		int x = pageX(split);
		int y = headY(split);
		int w = pageW(width, split);
		title(context, font, title, x + 35, y + 5, w - 35 - CLOSE - reserved);
		int dy = y + 27;
		for (String line : lines(font, split, width, description)) {
			Draw.text(context, font, line, x, dy, Theme.TEXT_3);
			dy += 10;
		}

		return dy + 7;
	}

	static int headBottom(Font font, int split, int width, String description) {
		return headY(split) + 27 + 10 * lines(font, split, width, description).size() + 7;
	}

	private static List<String> lines(Font font, int split, int width, String description) {
		return description.isEmpty() ? List.of() : Draw.wrap(font, description, Math.min(400, pageW(width, split)), 2);
	}

	static void title(GuiGraphics context, Font font, String text, int x, int y, int w) {
		context.drawString(font, MenuFont.title(fit(font, MenuFont::title, text, w)), x, y, Theme.TEXT, false);
	}

	/** Shortens the text until it fits in the width when written with the given font. */
	static String fit(Font font, Function<String, Component> style, String text, int width) {
		if (font.width(style.apply(text)) <= width) {
			return text;
		}

		int end = text.length();
		while (end > 0 && font.width(style.apply(text.substring(0, end) + "…")) > width) {
			end--;
		}

		return end == 0 ? "" : text.substring(0, end).stripTrailing() + "…";
	}

	/** Tells the menu which row is chosen; the row becomes a part of the page slab. A row outside of the visible list has no tab. */
	static void choose(net.minecraft.client.gui.screens.Screen parent, int y, int h, int top, int bottom) {
		((KerfMenu) parent).childTab(y >= top - 3 && y + h <= bottom + 3 ? y : -1, h);
	}
}
