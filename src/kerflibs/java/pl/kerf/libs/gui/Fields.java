package pl.kerf.libs.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.KerfLibs;
import pl.kerf.libs.theme.Theme;

/** Pole tekstowe w stylu moda: bez ramki (tło rysuje Widgets.field), z podpowiedzią w kolorze TEXT_4. Pozycję ustawia układ (Leaf). */
public final class Fields {
	private Fields() {
	}

	/** hint może być null (bez podpowiedzi). */
	public static EditBox plain(Font font, String label, String hint, int maxLength) {
		EditBox box = new EditBox(font, 0, 0, 10, 10, Component.literal(KerfLibs.t(label)));
		box.setBordered(false);
		box.setMaxLength(maxLength);
		if (hint != null) {
			box.setHint(Component.literal(KerfLibs.t(hint)).withColor(Theme.TEXT_4 & 0xFFFFFF));
		}

		return box;
	}

	/**
	 * Ustawia prostokąt pola. Wartość ustawiona przed układem liczyła przewinięcie przy szerokości 10, więc po zmianie
	 * rozmiaru przeliczamy ją jeszcze raz (kursor wraca na koniec, jak przy zwykłym setValue).
	 */
	public static void place(EditBox box, int x, int y, int w, int h) {
		box.setRectangle(w, h, x, y);
		String value = box.getValue();
		if (!value.isEmpty()) {
			// Początek, potem koniec: samo setValue zostawiłoby przewinięcie wyliczone przy szerokości 10.
			box.moveCursorToStart(false);
			box.moveCursorToEnd(false);
		}
	}

	/** Węzeł układu dla pola wpisanego w ramkę Widgets.field: pole z wcięciem 6 px po bokach i 5 px od góry, wysokość 10. */
	public static Node inFrame(EditBox box) {
		return inFrame(box, 6);
	}

	/** Jak wyżej, z własnym wcięciem na boki (ramka w PartyScreen ma 5 px). */
	public static Node inFrame(EditBox box, int inset) {
		return Leaf.of(r -> place(box, r.x() + inset, r.y() + 5, Size.atLeast(r.w() - 2 * inset, 0), 10));
	}
}
