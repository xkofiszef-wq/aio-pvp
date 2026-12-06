package pl.kerf.project.gui.theme;

/**
 * Płynna wartość: sprężyna krytycznie tłumiona, więc rusza miękko (bez skoku prędkości), hamuje miękko i nie przestrzeliwuje.
 * Krok liczy się z prawdziwego czasu między wywołaniami tej wartości, więc ruch jest taki sam przy 60, 120 czy 240 FPS.
 */
public final class Anim {
	/** Przerwa dłuższa niż to (wartość nie była rysowana) nie przeskakuje animacji, tylko zaczyna ją od tego miejsca. */
	private static final float MAX_STEP = 0.1F;

	private float value;
	private float velocity;
	private long lastNanos;
	private final float omega;

	/** speed jak dawniej (większa = szybciej); sprężyna dochodzi do celu w podobnym czasie co stary wykładniczy ruch. */
	public Anim(float initial, float speed) {
		this.value = initial;
		this.omega = speed * 1.6F;
	}

	public Anim(float initial) {
		this(initial, 14.0F);
	}

	public float to(float target) {
		long now = System.nanoTime();
		float dt = this.lastNanos == 0L ? 0.0F : (now - this.lastNanos) / 1.0E9F;
		this.lastNanos = now;
		if (dt > MAX_STEP) {
			dt = 0.0F;
		}

		// Rozwiązanie sprężyny w zamkniętej postaci (jak SmoothDamp): stabilne przy każdym kroku czasu.
		float x = this.omega * dt;
		float decay = 1.0F / (1.0F + x + 0.48F * x * x + 0.235F * x * x * x);
		float change = this.value - target;
		float temp = (this.velocity + this.omega * change) * dt;
		this.velocity = (this.velocity - this.omega * temp) * decay;
		this.value = target + (change + temp) * decay;
		if (Math.abs(target - this.value) < 0.0005F && Math.abs(this.velocity) < 0.01F) {
			this.value = target;
			this.velocity = 0.0F;
		}

		return this.value;
	}

	public float to(boolean on) {
		return this.to(on ? 1.0F : 0.0F);
	}

	public float get() {
		return this.value;
	}

	public void set(float value) {
		this.value = value;
		this.velocity = 0.0F;
		this.lastNanos = 0L;
	}

	/** Wygładzenie krzywej 0..1 (wolny start i koniec), dla animacji liczonych z czasu. */
	/** Zostawione dla ekranów, które wołają to na początku klatki; czas liczy każda animacja sama. */
	public static void frame() {
	}

	public static float ease(float t) {
		t = Math.max(0.0F, Math.min(1.0F, t));
		return t * t * (3.0F - 2.0F * t);
	}

	/**
	 * Część ułamkowa przewinięcia, dociągnięta do piksela ekranu: lista jedzie co piksel monitora, a nie co piksel menu,
	 * i tekst zostaje ostry. pixels = ile pikseli ekranu ma jeden piksel menu.
	 */
	public static float subpixel(float scroll, float pixels) {
		return snap(Math.round(scroll) - scroll, pixels);
	}

	/** Wartość zaokrąglona do najbliższego piksela ekranu. */
	public static float snap(float value, float pixels) {
		return pixels <= 0.0F ? Math.round(value) : Math.round(value * pixels) / pixels;
	}

	/** Ile pikseli ekranu ma teraz jeden piksel menu (skala GUI razy skala menu, gdy menu się rysuje). */
	public static float pixels() {
		return (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale() * pl.kerf.project.gui.MenuScale.drawing;
	}
}
