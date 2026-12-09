package pl.kerf.libs.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** Pudełko z tłem (Surface) i wcięciem wokół jednego dziecka: okno, karta, wstawka. Tło rysuje się pod dzieckiem. */
public final class Panel extends Node {
	private final Surface surface;
	private final Node child;
	private Insets padding = Insets.NONE;

	private Panel(Surface surface, Node child) {
		this.surface = surface;
		this.child = child;
		this.h = CONTENT;
	}

	public static Panel of(Surface surface, Node child) {
		return new Panel(surface, child);
	}

	public Panel padding(Insets padding) {
		this.padding = padding;
		return this;
	}

	@Override
	public List<Node> children() {
		return List.of(this.child);
	}

	@Override
	protected int contentW() {
		return this.child.prefW() + this.padding.horizontal();
	}

	@Override
	protected int contentH(int availW) {
		return this.child.prefH(Size.atLeast(availW - this.padding.horizontal(), 0)) + this.padding.vertical();
	}

	@Override
	protected void place(Flow.Rect r) {
		super.place(r);
		Insets m = this.child.margin;
		this.child.place(new Flow.Rect(r.x() + this.padding.left() + m.left(), r.y() + this.padding.top() + m.top(),
			Size.atLeast(r.w() - this.padding.horizontal() - m.horizontal(), 0), Size.atLeast(r.h() - this.padding.vertical() - m.vertical(), 0)));
	}

	@Override
	public void render(GuiGraphics context) {
		this.surface.draw(context, this.box);
		this.child.render(context);
	}
}
