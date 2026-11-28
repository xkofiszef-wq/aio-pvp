package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import pl.kerf.project.module.PartyNotes;

/**
 * Tekst notatki party na ekranie. Znaczniki: **pogrubienie**, __podkreślenie__, {#RRGGBB}kolor{/}, a linia "- [ ] " to zadanie
 * (odhaczone: "- [x] "). Współrzędne (trzy liczby albo "x: .. z: ..") i nicki członków party są wyróżnione kolorem same.
 * Ułożone linie są trzymane w pamięci, więc rysowanie co klatkę nic nie liczy od nowa.
 */
public final class NoteFormat {
	public static final int COORDS = 0xFF7FB0FF;
	public static final int NAME = 0xFFFFD25E;
	/** Kolory z paska narzędzi edytora: czerwony, bursztyn, zielony, niebieski, różowy. */
	public static final int[] PALETTE = {0xFFE5675F, 0xFFE6B34E, 0xFF6CC98E, 0xFF5EC8FF, 0xFFF28FB0};
	private static final Pattern COORD = Pattern.compile(
		"-?\\d{1,7}[ ,;/]+-?\\d{1,4}[ ,;/]+-?\\d{1,7}|[xX][:= ]*-?\\d{1,7}[ ,;]*(?:[yY][:= ]*-?\\d{1,4}[ ,;]*)?[zZ][:= ]*-?\\d{1,7}");
	private static final Pattern MARK = Pattern.compile("\\*\\*|__|\\{#([0-9A-Fa-f]{6})}|\\{/}");
	private static final Map<String, List<Line>> CACHE = new LinkedHashMap<>(64, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, List<Line>> eldest) {
			return this.size() > 96;
		}
	};

	/**
	 * Jedna linia na ekranie po zawinięciu. source = numer linii w tekście notatki (do odhaczania), task/done = kratka zadania,
	 * first = pierwsza linia danej linii tekstu (tylko przy niej rysuje się kratka).
	 */
	public record Line(FormattedCharSequence text, int source, boolean task, boolean done, boolean first) {
	}

	/** Szerokość wcięcia tekstu zadania (kratka 7 px + odstęp). */
	public static final int TASK_INDENT = 11;

	private NoteFormat() {
	}

	public static List<Line> layout(Font font, String text, Collection<String> names, int width, int color) {
		String key = width + "|" + color + "|" + String.join(",", names) + "|" + text;
		List<Line> cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}

		List<Line> out = new ArrayList<>();
		String[] lines = text.split("\n", -1);
		for (int i = 0; i < lines.length; i++) {
			String line = lines[i];
			boolean done = line.startsWith(PartyNotes.TASK_DONE);
			boolean task = done || line.startsWith(PartyNotes.TASK_OPEN);
			String content = task ? line.substring(PartyNotes.TASK_OPEN.length()) : line;
			if (content.isEmpty()) {
				out.add(new Line(FormattedCharSequence.EMPTY, i, task, done, true));
				continue;
			}

			List<FormattedCharSequence> parts = font.split(parse(content, names, color, done), Math.max(20, width - (task ? TASK_INDENT : 0)));
			for (int k = 0; k < parts.size(); k++) {
				out.add(new Line(parts.get(k), i, task, done, k == 0));
			}
		}

		List<Line> result = List.copyOf(out);
		CACHE.put(key, result);
		return result;
	}

	/** Linia z pogrubieniem, podkreśleniem i kolorami ze znaczników; odhaczone zadanie jest szare i przekreślone. */
	public static MutableComponent parse(String text, Collection<String> names, int color, boolean done) {
		MutableComponent out = Component.empty();
		boolean bold = false;
		boolean underline = false;
		List<Integer> colors = new ArrayList<>();
		Matcher marks = MARK.matcher(text);
		int at = 0;
		while (marks.find()) {
			append(out, text.substring(at, marks.start()), names, style(bold, underline, colors, color, done), !colors.isEmpty() || done);
			String mark = marks.group();
			if (mark.equals("**")) {
				bold = !bold;
			} else if (mark.equals("__")) {
				underline = !underline;
			} else if (mark.equals("{/}")) {
				if (!colors.isEmpty()) {
					colors.removeLast();
				}
			} else {
				colors.add(0xFF000000 | Integer.parseInt(marks.group(1), 16));
			}

			at = marks.end();
		}

		append(out, text.substring(at), names, style(bold, underline, colors, color, done), !colors.isEmpty() || done);
		return out;
	}

	private static Style style(boolean bold, boolean underline, List<Integer> colors, int color, boolean done) {
		int rgb = done ? 0xFF8C92A0 : colors.isEmpty() ? color : colors.getLast();
		return Style.EMPTY.withBold(bold).withUnderlined(underline).withStrikethrough(done).withColor(TextColor.fromRgb(rgb & 0xFFFFFF));
	}

	/** Dokleja kawałek tekstu; bez własnego koloru wyróżnia w nim współrzędne i nicki członków party. */
	private static void append(MutableComponent out, String text, Collection<String> names, Style style, boolean keepColor) {
		if (text.isEmpty()) {
			return;
		}

		if (keepColor) {
			out.append(Component.literal(text).withStyle(style));
			return;
		}

		int at = 0;
		while (at < text.length()) {
			int bestStart = -1;
			int bestEnd = -1;
			int bestColor = 0;
			Matcher coords = COORD.matcher(text);
			if (coords.find(at)) {
				bestStart = coords.start();
				bestEnd = coords.end();
				bestColor = COORDS;
			}

			for (String name : names) {
				if (name.length() < 3) {
					continue;
				}

				int found = indexOfWord(text, name, at);
				if (found >= 0 && (bestStart < 0 || found < bestStart)) {
					bestStart = found;
					bestEnd = found + name.length();
					bestColor = NAME;
				}
			}

			if (bestStart < 0) {
				out.append(Component.literal(text.substring(at)).withStyle(style));
				return;
			}

			if (bestStart > at) {
				out.append(Component.literal(text.substring(at, bestStart)).withStyle(style));
			}

			out.append(Component.literal(text.substring(bestStart, bestEnd)).withStyle(style.withColor(TextColor.fromRgb(bestColor & 0xFFFFFF))));
			at = bestEnd;
		}
	}

	/** Nick jako całe słowo (bez rozróżniania wielkości liter). */
	private static int indexOfWord(String text, String word, int from) {
		String lower = text.toLowerCase(java.util.Locale.ROOT);
		String needle = word.toLowerCase(java.util.Locale.ROOT);
		int found = lower.indexOf(needle, from);
		while (found >= 0) {
			boolean startOk = found == 0 || !Character.isLetterOrDigit(lower.charAt(found - 1)) && lower.charAt(found - 1) != '_';
			int end = found + needle.length();
			boolean endOk = end == lower.length() || !Character.isLetterOrDigit(lower.charAt(end)) && lower.charAt(end) != '_';
			if (startOk && endOk) {
				return found;
			}

			found = lower.indexOf(needle, found + 1);
		}

		return -1;
	}

	/** Kratka zadania 7x7 w (x, y); odhaczona ma ptaszek w kolorze akcentu. */
	public static void checkbox(net.minecraft.client.gui.GuiGraphics context, int x, int y, boolean done, int border, int tick) {
		context.fill(x, y, x + 7, y + 1, border);
		context.fill(x, y + 6, x + 7, y + 7, border);
		context.fill(x, y + 1, x + 1, y + 6, border);
		context.fill(x + 6, y + 1, x + 7, y + 6, border);
		if (done) {
			context.fill(x + 1, y + 3, x + 2, y + 5, tick);
			context.fill(x + 2, y + 4, x + 3, y + 6, tick);
			context.fill(x + 3, y + 3, x + 4, y + 5, tick);
			context.fill(x + 4, y + 2, x + 5, y + 4, tick);
			context.fill(x + 5, y + 1, x + 6, y + 3, tick);
		}
	}
}
