package pl.kerf.libs.gui;

import java.util.HashMap;
import java.util.Map;
import pl.kerf.libs.theme.Anim;

/**
 * Płynny hover dla wielu elementów listy naraz: każdy klucz (wiersz, karta) ma swoją sprężynę 0..1, która dojeżdża do 1
 * pod kursorem i wraca do 0 po zjechaniu. Klucze, których nikt nie pytał przez dłuższy czas, wypadają (sweep przy rysowaniu).
 */
public final class Hovers<K> {
	private final Map<K, Anim> values = new HashMap<>();
	private final float speed;

	public Hovers(float speed) {
		this.speed = speed;
	}

	public Hovers() {
		this(18.0F);
	}

	/** Wartość hoveru dla klucza po kroku w stronę on. */
	public float get(K key, boolean on) {
		Anim anim = this.values.get(key);
		if (anim == null) {
			if (!on) {
				return 0.0F;
			}

			anim = new Anim(0.0F, this.speed);
			this.values.put(key, anim);
		}

		float value = anim.to(on);
		if (!on && value < 0.002F) {
			this.values.remove(key);
			return 0.0F;
		}

		return Math.max(0.0F, Math.min(1.0F, value));
	}

	public void clear() {
		this.values.clear();
	}
}
