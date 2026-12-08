package pl.kerf.project.gui.lib;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import pl.kerf.project.gui.theme.Draw;

/** Tekst mierzony prawdziwą czcionką: skrócenie wielokropkiem i zawijanie wierszy. */
public final class Text {
	private Text() {
	}

	/** Skraca tekst z "…" tak, żeby mieścił się w width (przepuszcza przez Lang jak reszta moda). */
	public static String ellipsis(Font font, String text, int width) {
		return Draw.fit(font, text, width);
	}

	/** Zawija tekst na wiersze o szerokości najwyżej width (wymiar liczy czcionka, nie liczba znaków). */
	public static List<FormattedCharSequence> wrap(Font font, String text, int width) {
		return font.split(Component.literal(text), Size.atLeast(width, 1));
	}

	/** Szerokość najszerszego wiersza; 0 dla pustej listy. */
	public static int widest(Font font, List<FormattedCharSequence> lines) {
		int max = 0;
		for (FormattedCharSequence line : lines) {
			max = Math.max(max, font.width(line));
		}

		return max;
	}
}
