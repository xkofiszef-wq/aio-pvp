package pl.kerf.project.gui.lib;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Zaznaczenie wielu elementów z jednym głównym (do niego przyciąga się podczas przeciągania). Klik bez Shift zaznacza jeden
 * element (albo, gdy już należy do grupy, tylko robi go głównym), Shift+klik dodaje lub odejmuje element od grupy.
 */
public final class Selection<T> {
	private final Set<T> items = new LinkedHashSet<>();
	private T primary;

	public T primary() {
		return this.primary;
	}

	public boolean has(T item) {
		return this.items.contains(item);
	}

	public List<T> all() {
		return new ArrayList<>(this.items);
	}

	public int size() {
		return this.items.size();
	}

	public void clear() {
		this.items.clear();
		this.primary = null;
	}

	/** Zwykły klik; null = klik w puste miejsce. */
	public void click(T item) {
		if (item == null) {
			this.clear();
		} else if (this.items.contains(item)) {
			this.primary = item;
		} else {
			this.items.clear();
			this.items.add(item);
			this.primary = item;
		}
	}

	/** Shift+klik: dodaje element do grupy (i robi go głównym) albo go odejmuje. */
	public void shiftClick(T item) {
		if (item == null) {
			return;
		}

		if (this.items.remove(item)) {
			if (item == this.primary) {
				this.primary = this.items.isEmpty() ? null : this.last();
			}
		} else {
			this.items.add(item);
			this.primary = item;
		}
	}

	/** Zostawia tylko elementy spełniające warunek (np. te, które nadal istnieją). */
	public void retain(Predicate<T> keep) {
		this.items.removeIf(item -> !keep.test(item));
		if (this.primary != null && !this.items.contains(this.primary)) {
			this.primary = this.items.isEmpty() ? null : this.last();
		}
	}

	private T last() {
		T last = null;
		for (T item : this.items) {
			last = item;
		}

		return last;
	}
}
