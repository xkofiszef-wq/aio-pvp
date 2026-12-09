package pl.kerf.libs.gui;

import pl.kerf.libs.theme.Anim;

/**
 * Płynne przewijanie listy wierszy o stałej wysokości. Cel liczy się w wierszach (kółko przesuwa o kilka naraz), a widok
 * dojeżdża do niego sprężyną, więc lista nie skacze. Ekran co klatkę woła clamp() i frame(), rysuje wiersze od first()
 * przesunięte o offset() w górę (z jednym wierszem zapasu pod scissorem) i pyta rowAt() o wiersz pod kursorem.
 */
public final class RowScroll {
	private float target;
	private final Anim anim = new Anim(0.0F, 18.0F);

	/** Pilnuje, żeby cel mieścił się w liście (count wierszy, visible widocznych naraz). */
	public void clamp(int count, int visible) {
		float max = Math.max(0, count - visible);
		this.target = Math.max(0.0F, Math.min(max, this.target));
	}

	/** Przesuwa widok w stronę celu; wołać raz na klatkę. */
	public float frame() {
		return this.anim.to(this.target);
	}

	/** Pozycja widoku w wierszach (może być ułamkowa). */
	public float pos() {
		return this.anim.get();
	}

	/** Indeks pierwszego (częściowo) widocznego wiersza. */
	public int first() {
		return Math.max(0, (int) Math.floor(this.pos()));
	}

	/** O ile pikseli pierwszy wiersz wystaje ponad górę listy. */
	public int offset(int rowH) {
		return Math.round((this.pos() - this.first()) * rowH);
	}

	/** Kółko myszy: dodatnie rows przewija w dół. */
	public void scrollBy(float rows) {
		this.target += rows;
	}

	/** Wiersz pod kursorem (indeks w całej liście) albo -1 nad listą. Zakres listy sprawdza wołający. */
	public int rowAt(double my, int top, int rowH) {
		if (my < top) {
			return -1;
		}

		return (int) Math.floor((my - top + this.offset(rowH)) / rowH) + this.first();
	}

	/** Na górę od razu, bez animacji (nowa lista, nowe wyszukiwanie). */
	public void reset() {
		this.target = 0.0F;
		this.anim.set(0.0F);
	}

	/** Na koniec listy od razu, bez animacji. */
	public void jumpToEnd(int count, int visible) {
		this.target = Math.max(0, count - visible);
		this.anim.set(this.target);
	}

	/** Cel przewijania (testy). */
	public float target() {
		return this.target;
	}
}
