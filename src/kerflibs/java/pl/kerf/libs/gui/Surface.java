package pl.kerf.libs.gui;

import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.libs.theme.Widgets;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;

/**
 * Tło pudełka: co narysować pod treścią Panelu. Gotowe tła biorą kolory z bieżącego motywu, więc zmiana motywu zmienia
 * wszystkie panele naraz. Tła składa się przez and(): np. Surface.flat(kolor).and(Surface.outline(ramka, 4)).
 */
@FunctionalInterface
public interface Surface {
	void draw(GuiGraphics context, Flow.Rect box);

	/** Najpierw to tło, potem next (na wierzchu). */
	default Surface and(Surface next) {
		return (context, box) -> {
			this.draw(context, box);
			next.draw(context, box);
		};
	}

	Surface NONE = (context, box) -> {
	};

	/** Okno pomocnicze: cień, szkło motywu i mocniejsza ramka (Widgets.window; mod może podmienić je przez Widgets.windowPainter). */
	Surface WINDOW = (context, box) -> Widgets.window(context, box.x(), box.y(), box.w(), box.h());

	/** Karta wiersza w stylu menu. */
	Surface CARD = (context, box) -> Widgets.card(context, box.x(), box.y(), box.w(), box.h(), false);

	/** Ciemna wstawka (pola, podglądy, listy). */
	Surface INSET = (context, box) -> Widgets.inset(context, box.x(), box.y(), box.w(), box.h());

	/** Przyciemnienie pod oknem modalnym. */
	Surface DIM = flat(0x90000000);

	/** Jednolite wypełnienie (bez zaokrągleń). */
	static Surface flat(int argb) {
		return (context, box) -> context.fill(box.x(), box.y(), box.x() + box.w(), box.y() + box.h(), argb);
	}

	/** Zaokrąglone wypełnienie o promieniu r. */
	static Surface round(int radius, int argb) {
		return (context, box) -> Draw.roundExact(context, box.x(), box.y(), box.w(), box.h(), radius, argb);
	}

	/** Sama ramka. */
	static Surface outline(int argb, int radius) {
		return (context, box) -> Draw.outlineExact(context, box.x(), box.y(), box.w(), box.h(), radius, argb);
	}

	/** Miękki cień wokół pudełka (na zewnątrz, bez przyciemniania środka). */
	static Surface shadow(int radius, int size) {
		return (context, box) -> Draw.shadow(context, box.x(), box.y(), box.w(), box.h(), radius, size);
	}

	/** Pasek akcentu motywu przy lewej krawędzi (jak kolorowy pasek kategorii na kartach). */
	static Surface accentBar(int width) {
		return (context, box) -> context.fill(box.x(), box.y() + 2, box.x() + width, box.y() + box.h() - 2, Theme.ACCENT);
	}
}
