package pl.kerf.project.gui.lib;

/**
 * Układ w jednej osi: stałe rozmiary i wypełnienie z odstępem. Bez reguł w stylu CSS: podajesz listę rozmiarów,
 * dostajesz prostokąty. FILL dzieli resztę miejsca po równo; gdy miejsca brakuje, wypełnienia dostają 0 (nie wartość ujemną).
 */
public final class Flow {
	public static final int FILL = -1;

	public record Rect(int x, int y, int w, int h) {
	}

	private Flow() {
	}

	/** Kolumna: elementy jeden pod drugim w prostokącie x,y,w,h; sizes to wysokości. */
	public static Rect[] column(int x, int y, int w, int h, int gap, int... sizes) {
		return column(x, y, w, h, gap, sizes, new int[sizes.length]);
	}

	/** Jak wyżej; mins[i] to najmniejszy rozmiar elementu FILL (wypełnienie nie schodzi poniżej, nawet gdy brakuje miejsca). */
	public static Rect[] column(int x, int y, int w, int h, int gap, int[] sizes, int[] mins) {
		int[] pos = split(h, gap, sizes, mins);
		Rect[] out = new Rect[sizes.length];
		for (int i = 0; i < sizes.length; i++) {
			out[i] = new Rect(x, y + pos[2 * i], Size.atLeast(w, 0), pos[2 * i + 1]);
		}

		return out;
	}

	/** Rząd: elementy obok siebie; sizes to szerokości. */
	public static Rect[] row(int x, int y, int w, int h, int gap, int... sizes) {
		return row(x, y, w, h, gap, sizes, new int[sizes.length]);
	}

	public static Rect[] row(int x, int y, int w, int h, int gap, int[] sizes, int[] mins) {
		int[] pos = split(w, gap, sizes, mins);
		Rect[] out = new Rect[sizes.length];
		for (int i = 0; i < sizes.length; i++) {
			out[i] = new Rect(x + pos[2 * i], y, pos[2 * i + 1], Size.atLeast(h, 0));
		}

		return out;
	}

	/** Zwraca pary (przesunięcie, rozmiar) dla każdego elementu. */
	private static int[] split(int total, int gap, int[] sizes, int[] mins) {
		int fixed = 0;
		int fills = 0;
		for (int s : sizes) {
			if (s == FILL) {
				fills++;
			} else {
				fixed += Size.atLeast(s, 0);
			}
		}

		int free = Size.atLeast(total - fixed - gap * Math.max(0, sizes.length - 1), 0);
		int[] out = new int[sizes.length * 2];
		int offset = 0;
		int fillIndex = 0;
		for (int i = 0; i < sizes.length; i++) {
			int size;
			if (sizes[i] == FILL) {
				// Reszta z dzielenia trafia do ostatniego wypełnienia, żeby suma zgadzała się co do piksela.
				size = Math.max(mins[i], free / fills + (++fillIndex == fills ? free % fills : 0));
			} else {
				size = Size.atLeast(sizes[i], 0);
			}

			out[2 * i] = offset;
			out[2 * i + 1] = size;
			offset += size + gap;
		}

		return out;
	}
}
