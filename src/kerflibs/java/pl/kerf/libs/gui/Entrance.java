package pl.kerf.libs.gui;

/**
 * Wejście listy "kaskadą": każdy wiersz wjeżdża kilka pikseli z dołu i rozjaśnia się, z małym opóźnieniem za poprzednim.
 * Ekran trzyma jedno Entrance na listę, woła restart() przy otwarciu (albo zmianie zawartości) i przy rysowaniu wiersza
 * pyta o at(i) / offset(i). Przy Intro.enabled = false (testy) wszystko jest od razu na miejscu.
 */
public final class Entrance {
	private final int delayMs;
	private final int durationMs;
	private final int maxRows;
	private long start = System.nanoTime();

	public Entrance(int delayMs, int durationMs, int maxRows) {
		this.delayMs = delayMs;
		this.durationMs = Math.max(1, durationMs);
		this.maxRows = maxRows;
	}

	/** 30 ms między wierszami, 220 ms na wiersz, kaskada najwyżej przez 10 wierszy. */
	public Entrance() {
		this(30, 220, 10);
	}

	public Entrance restart() {
		this.start = System.nanoTime();
		return this;
	}

	/** Postęp wiersza (0..1, po krzywej OUT_CUBIC) w chwili nanos. */
	public float at(int index, long nanos) {
		if (!Intro.enabled) {
			return 1.0F;
		}

		float ms = (nanos - this.start) / 1.0E6F - Math.min(Math.max(0, index), this.maxRows) * this.delayMs;
		return Easing.OUT_CUBIC.at(Math.max(0.0F, Math.min(1.0F, ms / this.durationMs)));
	}

	public float at(int index) {
		return this.at(index, System.nanoTime());
	}

	/** Przesunięcie wiersza w dół w pikselach (od distance do 0). */
	public int offset(int index, int distance) {
		return Math.round((1.0F - this.at(index)) * distance);
	}

	/** Kolor z przezroczystością wg postępu wiersza. */
	public int fade(int index, int color) {
		float t = this.at(index);
		return t >= 1.0F ? color : pl.kerf.libs.theme.Theme.alpha(color, Math.round((color >>> 24) * t));
	}

	/** True, dopóki któryś z count wierszy jeszcze wjeżdża. */
	public boolean running(int count) {
		return Intro.enabled && this.at(Math.min(count, this.maxRows)) < 1.0F;
	}
}
