package pl.kerf.project.gui.lib;

/** Margines albo wcięcie: jedna wartość zamiast czterech osobnych liczb. */
public record Insets(int left, int top, int right, int bottom) {
	public static final Insets NONE = new Insets(0, 0, 0, 0);

	public static Insets all(int v) {
		return new Insets(v, v, v, v);
	}

	/** h po bokach, v u góry i u dołu. */
	public static Insets of(int h, int v) {
		return new Insets(h, v, h, v);
	}

	public int horizontal() {
		return this.left + this.right;
	}

	public int vertical() {
		return this.top + this.bottom;
	}
}
