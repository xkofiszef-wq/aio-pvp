package pl.kerf.libs.gui;

import pl.kerf.libs.theme.Theme;

/**
 * Animacja w czasie z krzywą (Easing): ma długość w milisekundach i kierunek. forwards() jedzie do 1, backwards() wraca do 0,
 * a zmiana kierunku w połowie zawraca z miejsca, w którym animacja jest (bez skoku). Postęp liczy się z prawdziwego czasu
 * między odczytami, więc wygląda tak samo przy każdym FPS. Przy nagłych zmianach celu lepiej sprawdza się sprężyna (theme.Anim).
 */
public final class Animation {
	/** Przerwa dłuższa niż to (nikt nie rysował) nie przeskakuje animacji, tylko wznawia ją od tego miejsca. */
	private static final long MAX_STEP_NANOS = 100_000_000L;
	private final float durationMs;
	private final Easing easing;
	private float progress;
	private int direction;
	private long last;

	private Animation(int durationMs, Easing easing) {
		this.durationMs = Math.max(1, durationMs);
		this.easing = easing;
	}

	public static Animation of(int durationMs, Easing easing) {
		return new Animation(durationMs, easing);
	}

	public Animation forwards() {
		this.direction = 1;
		return this;
	}

	public Animation backwards() {
		this.direction = -1;
		return this;
	}

	/** Do przodu, gdy on, inaczej do tyłu (np. hover, rozwinięcie). */
	public Animation toward(boolean on) {
		this.direction = on ? 1 : -1;
		return this;
	}

	/** Ustawia postęp bez animacji (0 = początek, 1 = koniec). */
	public Animation jump(float progress) {
		this.progress = Math.max(0.0F, Math.min(1.0F, progress));
		this.last = 0L;
		return this;
	}

	/** Postęp po krzywej (0..1, OUT_BACK może chwilę wyjść ponad 1), przesunięty do teraz. */
	public float value() {
		return this.value(System.nanoTime());
	}

	/** Jak wyżej, z podanym czasem (testy). */
	public float value(long nanos) {
		if (this.last != 0L && this.direction != 0) {
			long step = Math.min(MAX_STEP_NANOS, Math.max(0L, nanos - this.last));
			this.progress = Math.max(0.0F, Math.min(1.0F, this.progress + this.direction * step / 1.0E6F / this.durationMs));
		}

		this.last = nanos;
		return this.easing.at(this.progress);
	}

	/** Postęp liniowy w czasie (bez krzywej), bez przesuwania. */
	public float progress() {
		return this.progress;
	}

	/** True, dopóki nie doszła do końca w swoim kierunku. */
	public boolean running() {
		return this.direction > 0 ? this.progress < 1.0F : this.direction < 0 && this.progress > 0.0F;
	}

	public float lerp(float from, float to) {
		return from + (to - from) * this.value();
	}

	/** Kolor między from i to (ARGB). */
	public int color(int from, int to) {
		return Theme.mix(from, to, this.value());
	}
}
