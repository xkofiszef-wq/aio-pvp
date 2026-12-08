package pl.kerf.project.gui.lib;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.Theme;

/**
 * Rząd miniatur ekranu przy różnych skalach GUI: pokazuje, gdzie wyląduje układ, gdy gracz zmieni skalę (rozmiar ekranu w
 * pikselach GUI to rozmiar okna / skala). Miniatura zna tylko prostokąty i kolor; skąd się biorą, mówi Provider.
 */
public final class ScalePreview {
	/** Prostokąt w pikselach GUI danej skali; warn = element jest wypchnięty poza ekran albo nachodzi na hotbar. */
	public record Box(float x, float y, float w, float h, int color, boolean warn) {
	}

	@FunctionalInterface
	public interface Provider {
		List<Box> boxes(int guiW, int guiH);
	}

	/** Pasek hotbara w pikselach GUI: 182 x 22 przy dolnej krawędzi, na środku. */
	public static final int HOTBAR_W = 182;
	public static final int HOTBAR_H = 22;

	private ScalePreview() {
	}

	/** Rozmiar ekranu w pikselach GUI (Minecraft zaokrągla w górę). */
	public static int guiSize(int windowPixels, int scale) {
		return (int) Math.ceil(windowPixels / (double) scale);
	}

	/** Szerokość całego rzędu miniatur. */
	public static int rowWidth(int thumbW, int count, int gap) {
		return count * thumbW + Math.max(0, count - 1) * gap;
	}

	public static int thumbHeight(int thumbW, int winW, int winH) {
		return Math.max(8, Math.round(thumbW * winH / (float) Math.max(1, winW)));
	}

	/** Rysuje miniatury skal w rzędzie od (x, y); current to bieżąca skala (podświetlona). Zwraca wysokość z podpisami. */
	public static int draw(GuiGraphics context, Font font, int x, int y, int thumbW, int gap, int winW, int winH, int[] scales, int current, Provider provider) {
		int thumbH = thumbHeight(thumbW, winW, winH);
		for (int i = 0; i < scales.length; i++) {
			int scale = scales[i];
			int tx = x + i * (thumbW + gap);
			int guiW = guiSize(winW, scale);
			int guiH = guiSize(winH, scale);
			float k = thumbW / (float) guiW;
			Draw.round(context, tx, y, thumbW, thumbH, 2, Theme.INSET);
			Draw.outline(context, tx, y, thumbW, thumbH, 2, scale == current ? Theme.ACCENT : Theme.BORDER);
			int hx = tx + Math.round((guiW - HOTBAR_W) / 2.0F * k);
			int hy = y + Math.round((guiH - HOTBAR_H) * k);
			context.fill(hx, hy, hx + Math.max(1, Math.round(HOTBAR_W * k)), y + thumbH - 1, Theme.alpha(Theme.TEXT_4, 0x70));
			for (Box box : provider.boxes(guiW, guiH)) {
				int bx = tx + Math.round(box.x() * k);
				int by = y + Math.round(box.y() * k);
				int bw = Math.max(2, Math.round(box.w() * k));
				int bh = Math.max(2, Math.round(box.h() * k));
				context.fill(bx, by, bx + bw, by + bh, Theme.alpha(box.color(), 0xB0));
				if (box.warn()) {
					context.fill(bx, by, bx + bw, by + 1, Theme.DANGER);
					context.fill(bx, by + bh - 1, bx + bw, by + bh, Theme.DANGER);
					context.fill(bx, by, bx + 1, by + bh, Theme.DANGER);
					context.fill(bx + bw - 1, by, bx + bw, by + bh, Theme.DANGER);
				}
			}

			String label = "x" + scale;
			context.drawString(font, label, tx + (thumbW - font.width(label)) / 2, y + thumbH + 2, scale == current ? Theme.TEXT : Theme.TEXT_3, false);
		}

		return thumbH + 12;
	}
}
