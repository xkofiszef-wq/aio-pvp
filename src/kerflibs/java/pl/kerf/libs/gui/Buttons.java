package pl.kerf.libs.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.KerfLibs;
import pl.kerf.libs.theme.FlatButton;

/** Przyciski o szerokości dopasowanej do etykiety (tekst + 8 px z każdej strony). */
public final class Buttons {
	private Buttons() {
	}

	public static int fittedWidth(Font font, String label) {
		return font.width(Component.literal(KerfLibs.t(label))) + 16;
	}

	/** Przycisk z etykietą przepuszczoną przez tłumaczenie (KerfLibs.t); rozmiar nadaje układ. */
	public static FlatButton create(String label, FlatButton.Style style, Runnable action) {
		return FlatButton.builder(Component.literal(KerfLibs.t(label)), b -> action.run()).dimensions(0, 0, 10, 18).style(style).build();
	}
}
