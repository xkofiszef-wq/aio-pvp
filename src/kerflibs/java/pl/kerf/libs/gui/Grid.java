package pl.kerf.libs.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Siatka: dzieci po kolei w wierszach po cols kolumn. Kolumny dzielą szerokość po równo, wiersz ma wysokość najwyższego
 * dziecka (albo stałą rowH). Dziecko z rozmiarem w pikselach albo CONTENT siedzi w komórce wg align, FILL zajmuje całą.
 */
public final class Grid extends Node {
	private final int cols;
	private final int gapX;
	private final int gapY;
	private final List<Node> kids;
	private int rowH = CONTENT;
	private Align align = Align.START;

	private Grid(int cols, int gapX, int gapY, Node... kids) {
		this.cols = Math.max(1, cols);
		this.gapX = gapX;
		this.gapY = gapY;
		this.kids = List.of(kids);
		this.h = CONTENT;
	}

	public static Grid of(int cols, int gap, Node... kids) {
		return new Grid(cols, gap, gap, kids);
	}

	public static Grid of(int cols, int gapX, int gapY, Node... kids) {
		return new Grid(cols, gapX, gapY, kids);
	}

	/** Stała wysokość wiersza zamiast wysokości najwyższego dziecka. */
	public Grid rowHeight(int rowH) {
		this.rowH = rowH;
		return this;
	}

	/** Wyrównanie mniejszego dziecka w komórce (w obu osiach). */
	public Grid align(Align align) {
		this.align = align;
		return this;
	}

	public int rows() {
		return (this.kids.size() + this.cols - 1) / this.cols;
	}

	@Override
	public List<Node> children() {
		return this.kids;
	}

	private int cellW(int width) {
		return Size.atLeast((width - this.gapX * (this.cols - 1)) / this.cols, 0);
	}

	private int rowHeight(int row, int cellW) {
		if (this.rowH >= 0) {
			return this.rowH;
		}

		int max = 0;
		for (int i = row * this.cols; i < Math.min(this.kids.size(), (row + 1) * this.cols); i++) {
			max = Math.max(max, this.kids.get(i).prefH(cellW));
		}

		return max;
	}

	@Override
	protected int contentW() {
		int widest = 0;
		for (Node kid : this.kids) {
			widest = Math.max(widest, kid.prefW());
		}

		return widest * this.cols + this.gapX * (this.cols - 1);
	}

	@Override
	protected int contentH(int availW) {
		int rows = this.rows();
		int cellW = this.cellW(availW);
		int total = 0;
		for (int r = 0; r < rows; r++) {
			total += this.rowHeight(r, cellW);
		}

		return total + this.gapY * Math.max(0, rows - 1);
	}

	@Override
	protected void place(Flow.Rect r) {
		super.place(r);
		int cellW = this.cellW(r.w());
		int y = r.y();
		for (int row = 0; row < this.rows(); row++) {
			int rh = this.rowHeight(row, cellW);
			for (int col = 0; col < this.cols; col++) {
				int i = row * this.cols + col;
				if (i >= this.kids.size()) {
					break;
				}

				Node kid = this.kids.get(i);
				Insets m = kid.margin;
				int roomW = Size.atLeast(cellW - m.horizontal(), 0);
				int roomH = Size.atLeast(rh - m.vertical(), 0);
				int bw = kid.w == FILL ? roomW : Math.min(kid.prefW() - m.horizontal(), roomW);
				int bh = kid.h == FILL ? roomH : Math.min(kid.prefH(bw + m.horizontal()) - m.vertical(), roomH);
				int x = r.x() + col * (cellW + this.gapX) + m.left() + this.align.offset(roomW - bw);
				kid.place(new Flow.Rect(x, y + m.top() + this.align.offset(roomH - bh), Size.atLeast(bw, 0), Size.atLeast(bh, 0)));
			}

			y += rh + this.gapY;
		}
	}

	@Override
	public void render(GuiGraphics context) {
		for (Node kid : this.kids) {
			kid.render(context);
		}
	}
}
