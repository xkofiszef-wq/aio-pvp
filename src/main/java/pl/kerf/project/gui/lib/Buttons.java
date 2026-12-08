package pl.kerf.project.gui.lib;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.gui.theme.FlatButton;

/** Przyciski o szerokości dopasowanej do etykiety (tekst + 8 px z każdej strony). */
public final class Buttons {
	private Buttons() {
	}

	public static int fittedWidth(Font font, String label) {
		return font.width(Component.literal(Lang.t(label))) + 16;
	}

	/** Przycisk z etykietą przepuszczoną przez Lang; rozmiar nadaje układ. */
	public static FlatButton create(String label, FlatButton.Style style, Runnable action) {
		return FlatButton.builder(Component.literal(Lang.t(label)), b -> action.run()).dimensions(0, 0, 10, 18).style(style).build();
	}
}
