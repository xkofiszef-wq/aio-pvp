package pl.kerf.libs.theme;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.libs.KerfLibs;

/**
 * Pusta lista: ikona w kółku, tytuł i podpowiedź, co zrobić, wyśrodkowane w polu listy (jak "empty state" w aplikacjach),
 * zamiast samotnej linijki szarego tekstu. Teksty idą przez tłumacza biblioteki.
 */
public final class EmptyState {
	private EmptyState() {
	}

	/** Wysokość bloku dla danej szerokości (do wyśrodkowania albo sprawdzenia, czy się zmieści). */
	public static int height(Font font, String hint, int w) {
		return 36 + 6 + 10 + (hint == null || hint.isEmpty() ? 0 : 4 + 10 * Draw.wrap(font, KerfLibs.t(hint), Math.max(20, w - 20), 3).size());
	}

	/** Rysuje blok w pudełku (x, y, w, h): w pionie na środku, ale nie wyżej niż top pudełka plus 8. */
	public static void render(GuiGraphics context, Font font, int x, int y, int w, int h, Draw.Icon icon, String title, String hint) {
		int block = height(font, hint, w);
		int cx = x + w / 2;
		if (block > h) {
			// Za mało miejsca na ikonę: sam tytuł i podpowiedź od góry pudełka.
			int ty = y + 4;
			String shownTitle = Draw.fit(font, title, w - 8);
			context.drawString(font, shownTitle, cx - font.width(shownTitle) / 2, ty, Theme.TEXT, false);
			ty += 12;
			if (hint != null && !hint.isEmpty()) {
				for (String line : Draw.wrap(font, KerfLibs.t(hint), Math.max(20, w - 20), Math.max(1, (h - 16) / 10))) {
					context.drawString(font, line, cx - font.width(line) / 2, ty, Theme.TEXT_3, false);
					ty += 10;
				}
			}

			return;
		}

		int top = y + Math.max(0, Math.min(Math.max(8, (h - block) / 2), h - block));
		Draw.roundExact(context, cx - 18, top, 36, 36, 18, Theme.SURFACE_2);
		Draw.outlineExact(context, cx - 18, top, 36, 36, 18, Theme.BORDER);
		context.pose().pushMatrix();
		context.pose().translate(cx - 9, top + 9);
		context.pose().scale(2.0F, 2.0F);
		Draw.icon(context, icon, 0, 0, Theme.TEXT_3);
		context.pose().popMatrix();
		int ty = top + 36 + 6;
		String shownTitle = Draw.fit(font, title, w - 8);
		context.drawString(font, shownTitle, cx - font.width(shownTitle) / 2, ty, Theme.TEXT, false);
		ty += 14;
		if (hint != null && !hint.isEmpty()) {
			List<String> lines = Draw.wrap(font, KerfLibs.t(hint), Math.max(20, w - 20), 3);
			for (String line : lines) {
				context.drawString(font, line, cx - font.width(line) / 2, ty, Theme.TEXT_3, false);
				ty += 10;
			}
		}
	}
}
