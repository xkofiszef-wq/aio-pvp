package pl.kerf.libs.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Elementy od lewej do prawej, a gdy brakuje miejsca, w następnej linii (jak tekst albo flex-wrap). Każde dziecko ma swoją
 * szerokość (piksele albo treść; FILL liczy się jak treść), linia ma wysokość najwyższego. Dobre na kafelki, kolory, tagi.
 */
public final class Wrap extends Node {
	private final int gapX;
	private final int gapY;
	private final List<Node> kids;
	private Align justify = Align.START;

	private Wrap(int gapX, int gapY, Node... kids) {
		this.gapX = gapX;
		this.gapY = gapY;
		this.kids = List.of(kids);
		this.h = CONTENT;
	}

	public static Wrap of(int gap, Node... kids) {
		return new Wrap(gap, gap, kids);
	}

	public static Wrap of(int gapX, int gapY, Node... kids) {
		return new Wrap(gapX, gapY, kids);
	}

	/** Wyrównanie każdej linii (np. CENTER: kafelki na środku, ostatnia niepełna linia też). */
	public Wrap justify(Align justify) {
		this.justify = justify;
		return this;
	}

	@Override
	public List<Node> children() {
		return this.kids;
	}

	/** Podział na linie: indeksy pierwszego dziecka każdej linii. Element szerszy niż cała szerokość dostaje własną linię. */
	private List<Integer> lineStarts(int width) {
		List<Integer> starts = new ArrayList<>();
		int x = 0;
		for (int i = 0; i < this.kids.size(); i++) {
			int kw = this.kids.get(i).prefW();
			// Odstęp liczy się po każdym elemencie linii, także o szerokości 0 (tak samo jak przy rozmieszczaniu).
			if (i == 0 || x + this.gapX + kw > width) {
				starts.add(i);
				x = kw;
			} else {
				x += this.gapX + kw;
			}
		}

		return starts;
	}

	private int lineHeight(int from, int to, int width) {
		int max = 0;
		for (int i = from; i < to; i++) {
			Node kid = this.kids.get(i);
			max = Math.max(max, kid.prefH(Math.min(kid.prefW(), width)));
		}

		return max;
	}

	@Override
	protected int contentW() {
		int total = 0;
		for (Node kid : this.kids) {
			total += kid.prefW();
		}

		return total + this.gapX * Math.max(0, this.kids.size() - 1);
	}

	@Override
	protected int contentH(int availW) {
		List<Integer> starts = this.lineStarts(availW);
		int total = 0;
		for (int l = 0; l < starts.size(); l++) {
			int to = l + 1 < starts.size() ? starts.get(l + 1) : this.kids.size();
			total += this.lineHeight(starts.get(l), to, availW);
		}

		return total + this.gapY * Math.max(0, starts.size() - 1);
	}

	@Override
	protected void place(Flow.Rect r) {
		super.place(r);
		List<Integer> starts = this.lineStarts(r.w());
		int y = r.y();
		for (int l = 0; l < starts.size(); l++) {
			int from = starts.get(l);
			int to = l + 1 < starts.size() ? starts.get(l + 1) : this.kids.size();
			int lh = this.lineHeight(from, to, r.w());
			int used = this.gapX * (to - from - 1);
			for (int i = from; i < to; i++) {
				used += this.kids.get(i).prefW();
			}

			int x = r.x() + this.justify.offset(r.w() - used);
			for (int i = from; i < to; i++) {
				Node kid = this.kids.get(i);
				Insets m = kid.margin;
				int bw = Size.atLeast(Math.min(kid.prefW(), r.w()) - m.horizontal(), 0);
				int bh = Size.atLeast(kid.h == FILL ? lh - m.vertical() : kid.prefH(bw + m.horizontal()) - m.vertical(), 0);
				kid.place(new Flow.Rect(x + m.left(), y + m.top(), bw, bh));
				x += kid.prefW() + this.gapX;
			}

			y += lh + this.gapY;
		}
	}

	@Override
	public void render(GuiGraphics context) {
		for (Node kid : this.kids) {
			kid.render(context);
		}
	}
}
