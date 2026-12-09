package pl.kerf.libs.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** Rząd albo kolumna dzieci z odstępem i wcięciem. Główna oś: rozmiary dzieci przez Flow; poprzeczna: FILL = cała szerokość, CONTENT = treść. */
public final class Stack extends Node {
	private final boolean horizontal;
	private final int gap;
	private final List<Node> kids;
	private Insets padding = Insets.NONE;
	private Align justify = Align.START;
	private Align align = Align.START;

	private Stack(boolean horizontal, int gap, Node... kids) {
		this.horizontal = horizontal;
		this.gap = gap;
		this.kids = List.of(kids);
	}

	public static Stack row(int gap, Node... kids) {
		return new Stack(true, gap, kids);
	}

	public static Stack column(int gap, Node... kids) {
		return new Stack(false, gap, kids);
	}

	public Stack padding(Insets padding) {
		this.padding = padding;
		return this;
	}

	/**
	 * Gdzie w osi głównej ląduje treść, gdy zostaje wolne miejsce (nie ma dzieci FILL): START, CENTER albo END. Zastępuje
	 * dawny Leaf.spacer() wstawiany tylko po to, żeby dosunąć przyciski do prawej.
	 */
	public Stack justify(Align justify) {
		this.justify = justify;
		return this;
	}

	/** Wyrównanie dzieci w osi poprzecznej (dotyczy dzieci, które nie są FILL w tej osi). */
	public Stack align(Align align) {
		this.align = align;
		return this;
	}

	@Override
	public List<Node> children() {
		return this.kids;
	}

	@Override
	public String describe() {
		return this.horizontal ? "Stack.row" : "Stack.column";
	}

	@Override
	protected int contentW() {
		int total = 0;
		for (Node kid : this.kids) {
			total = this.horizontal ? total + kid.prefW() : Math.max(total, kid.prefW());
		}

		return total + (this.horizontal ? this.gap * Math.max(0, this.kids.size() - 1) : 0) + this.padding.horizontal();
	}

	@Override
	protected int contentH(int availW) {
		int inner = Size.atLeast(availW - this.padding.horizontal(), 0);
		int total = 0;
		for (Node kid : this.kids) {
			int kh = kid.prefH(this.horizontal ? kid.prefW() : inner);
			total = this.horizontal ? Math.max(total, kh) : total + kh;
		}

		return total + (this.horizontal ? 0 : this.gap * Math.max(0, this.kids.size() - 1)) + this.padding.vertical();
	}

	@Override
	protected void place(Flow.Rect r) {
		super.place(r);
		int x = r.x() + this.padding.left();
		int y = r.y() + this.padding.top();
		int w = Size.atLeast(r.w() - this.padding.horizontal(), 0);
		int h = Size.atLeast(r.h() - this.padding.vertical(), 0);
		int[] sizes = new int[this.kids.size()];
		int[] mins = new int[sizes.length];
		int[] weights = new int[sizes.length];
		for (int i = 0; i < sizes.length; i++) {
			Node kid = this.kids.get(i);
			weights[i] = kid.grow;
			int mode = this.horizontal ? kid.w : kid.h;
			// FILL zostaje FILL (margines liczymy po podziale), reszta to piksele razem z marginesem.
			sizes[i] = mode == FILL ? FILL : this.horizontal ? kid.prefW() : kid.prefH(w);
			mins[i] = this.horizontal ? kid.minW + kid.margin.horizontal() : kid.minH + kid.margin.vertical();
		}

		Flow.Rect[] slots = this.horizontal ? Flow.row(x, y, w, h, this.gap, sizes, mins, weights) : Flow.column(x, y, w, h, this.gap, sizes, mins, weights);
		// Wolne miejsce w osi głównej (jest tylko wtedy, gdy żadne dziecko nie wypełnia): przesuwa całą treść wg justify.
		int shift = 0;
		if (slots.length > 0) {
			Flow.Rect last = slots[slots.length - 1];
			int used = this.horizontal ? last.x() + last.w() - x : last.y() + last.h() - y;
			shift = this.justify.offset((this.horizontal ? w : h) - used);
		}

		for (int i = 0; i < sizes.length; i++) {
			Node kid = this.kids.get(i);
			Flow.Rect s = slots[i];
			Insets m = kid.margin;
			int bx = s.x() + m.left() + (this.horizontal ? shift : 0);
			int by = s.y() + m.top() + (this.horizontal ? 0 : shift);
			int bw = Size.atLeast(s.w() - m.horizontal(), 0);
			int bh = Size.atLeast(s.h() - m.vertical(), 0);
			// Oś poprzeczna: wypełnienie, treść albo piksele; nigdy więcej niż jest miejsca.
			if (this.horizontal) {
				int room = Size.atLeast(h - m.vertical(), 0);
				bh = kid.h == FILL ? room : Math.min(kid.prefH(bw) - m.vertical(), room);
				by += this.align.offset(room - bh);
			} else {
				int room = Size.atLeast(w - m.horizontal(), 0);
				bw = kid.w == FILL ? room : Math.min(kid.prefW() - m.horizontal(), room);
				bx += this.align.offset(room - bw);
			}

			kid.place(new Flow.Rect(bx, by, bw, bh));
		}
	}

	@Override
	public void render(GuiGraphics context) {
		for (Node kid : this.kids) {
			kid.render(context);
		}
	}
}
