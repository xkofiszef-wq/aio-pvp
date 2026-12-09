package pl.kerf.libs.gui;

/**
 * Krzywe animacji: zamieniają postęp w czasie (0..1) na postęp ruchu (0..1). OUT_* szybko ruszają i miękko hamują (dobre na
 * pojawianie się), IN_OUT_* są miękkie z obu stron (przesuwanie), OUT_BACK lekko przestrzeliwuje i wraca (sprężysty "pop").
 */
@FunctionalInterface
public interface Easing {
	float apply(float t);

	/** Krzywa z wejściem przyciętym do 0..1. */
	default float at(float t) {
		return this.apply(Math.max(0.0F, Math.min(1.0F, t)));
	}

	Easing LINEAR = t -> t;
	Easing SINE = t -> (float) (-(Math.cos(Math.PI * t) - 1.0) / 2.0);
	Easing OUT_QUAD = t -> 1.0F - (1.0F - t) * (1.0F - t);
	Easing OUT_CUBIC = t -> 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
	Easing OUT_QUART = t -> 1.0F - (float) Math.pow(1.0F - t, 4);
	Easing OUT_EXPO = t -> t >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0, -10.0 * t);
	Easing IN_OUT_CUBIC = t -> t < 0.5F ? 4.0F * t * t * t : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3) / 2.0F;
	/** Lekkie przestrzelenie (do ok. 10 procent) i powrót. */
	Easing OUT_BACK = t -> {
		float c1 = 1.70158F;
		float c3 = c1 + 1.0F;
		float u = t - 1.0F;
		return 1.0F + c3 * u * u * u + c1 * u * u;
	};
	/** Odbicie jak piłka na końcu. */
	Easing OUT_BOUNCE = t -> {
		float n = 7.5625F;
		float d = 2.75F;
		if (t < 1.0F / d) {
			return n * t * t;
		} else if (t < 2.0F / d) {
			t -= 1.5F / d;
			return n * t * t + 0.75F;
		} else if (t < 2.5F / d) {
			t -= 2.25F / d;
			return n * t * t + 0.9375F;
		}

		t -= 2.625F / d;
		return n * t * t + 0.984375F;
	};
}
