package pl.kerf.libs.gui;

/** Wyrównanie w wolnym miejscu: do początku, środka albo końca osi (jak justify-content / align-items we flexboxie). */
public enum Align {
	START,
	CENTER,
	END;

	/** Przesunięcie elementu, gdy zostało free pikseli wolnego miejsca (nigdy ujemne). */
	public int offset(int free) {
		int f = Math.max(0, free);
		return switch (this) {
			case START -> 0;
			case CENTER -> f / 2;
			case END -> f;
		};
	}
}
