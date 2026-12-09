package pl.kerf.libs.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Element drzewa układu. Rozmiar w każdej osi to: piksele (>= 0), CONTENT (tyle, ile zajmuje treść, mierzone prawdziwą czcionką)
 * albo FILL (równy udział w reszcie miejsca). Ekran buduje drzewo raz w init(), woła place() z prostokątem panelu
 * i render() co klatkę, więc ten sam kod działa przy każdej skali GUI i menu.
 */
public abstract class Node {
	public static final int FILL = Flow.FILL;
	public static final int CONTENT = -2;
	int w = FILL;
	int h = FILL;
	Insets margin = Insets.NONE;
	int minW;
	int minH;
	/** Waga wypełnienia (FILL) w osi głównej rodzica. */
	int grow = 1;
	Flow.Rect box = new Flow.Rect(0, 0, 0, 0);

	public Node w(int w) {
		this.w = w;
		return this;
	}

	public Node h(int h) {
		this.h = h;
		return this;
	}

	/** Najmniejszy rozmiar, gdy element jest FILL w osi głównej (wypełnienie nie zejdzie poniżej, nawet gdy brakuje miejsca). */
	public Node min(int minW, int minH) {
		this.minW = minW;
		this.minH = minH;
		return this;
	}

	/**
	 * Waga wypełnienia w osi głównej rzędu albo kolumny (jak flex-grow): dwa elementy FILL z wagami 1 i 2 dzielą wolne
	 * miejsce w proporcji 1:2. Działa tylko dla elementów FILL (domyślnie każdy element jest FILL).
	 */
	public Node grow(int weight) {
		this.grow = Math.max(1, weight);
		return this;
	}

	public Node margin(Insets margin) {
		this.margin = margin;
		return this;
	}

	/** Rozmiar treści (bez marginesów). Wysokość może zależeć od dostępnej szerokości (zawijanie). */
	protected abstract int contentW();

	protected abstract int contentH(int availW);

	/** Ustawia pudełko elementu (już bez marginesów). */
	protected void place(Flow.Rect r) {
		this.box = r;
	}

	public void render(GuiGraphics context) {
	}

	/** Dzieci w drzewie (dla kontenerów); Inspector chodzi po nich, żeby pokazać pudełka. */
	public java.util.List<Node> children() {
		return java.util.List.of();
	}

	/** Krótka nazwa do podglądu układu (Inspector). */
	public String describe() {
		return this.getClass().getSimpleName();
	}

	/** Wysokość, jakiej element potrzebuje przy danej szerokości (z marginesami). */
	public final int heightFor(int width) {
		return this.prefH(width);
	}

	public final Flow.Rect box() {
		return this.box;
	}

	public final void layout(int x, int y, int w, int h) {
		Inspector.track(this);
		this.place(new Flow.Rect(x, y, Size.atLeast(w, 0), Size.atLeast(h, 0)));
	}

	/** Preferowana szerokość razem z marginesami; FILL liczy się jak treść. */
	final int prefW() {
		return (this.w >= 0 ? this.w : this.contentW()) + this.margin.horizontal();
	}

	final int prefH(int availW) {
		return (this.h >= 0 ? this.h : this.contentH(Size.atLeast(availW - this.margin.horizontal(), 0))) + this.margin.vertical();
	}
}
