package pl.kerf.project.gui.lib;

/** Rozmiary, które nigdy nie wychodzą ujemne, także przy małym oknie i dużej skali GUI. */
public final class Size {
	private Size() {
	}

	public static int atLeast(int value, int min) {
		return Math.max(min, value);
	}

	/** Wartość w [min, max]; gdy max < min, wygrywa min; wynik nigdy nie jest ujemny. */
	public static int clamp(int value, int min, int max) {
		return Math.max(0, Math.max(min, Math.min(value, max)));
	}
}
