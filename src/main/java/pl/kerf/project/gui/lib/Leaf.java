package pl.kerf.project.gui.lib;

import java.util.function.Consumer;

/** Węzeł bez rysowania: dostaje swój prostokąt i go przekazuje (np. do widżetu: przycisk, pole tekstowe). */
public final class Leaf extends Node {
	private final Consumer<Flow.Rect> onPlace;

	private Leaf(Consumer<Flow.Rect> onPlace) {
		this.onPlace = onPlace;
	}

	public static Leaf of(Consumer<Flow.Rect> onPlace) {
		return new Leaf(onPlace);
	}

	/** Pusty odstęp. */
	public static Leaf spacer() {
		return new Leaf(r -> {
		});
	}

	@Override
	protected int contentW() {
		return 0;
	}

	@Override
	protected int contentH(int availW) {
		return 0;
	}

	@Override
	protected void place(Flow.Rect r) {
		super.place(r);
		this.onPlace.accept(r);
	}
}
