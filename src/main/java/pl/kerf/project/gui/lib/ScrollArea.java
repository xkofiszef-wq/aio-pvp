package pl.kerf.project.gui.lib;

import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.gui.Ui;
import pl.kerf.project.gui.theme.Theme;

/**
 * Obszar z przewijaniem pionowym i suwakiem do przeciągania. Ekran woła layout() co klatkę (viewport + wysokość treści),
 * rysuje treść między begin() a end(), potem bar(), i przekazuje mu myszkę. bottomAnchored: treść przylega do dołu
 * (czat), scroll liczy się od dołu i nowe wiadomości nie przesuwają widoku.
 */
public final class ScrollArea {
	public static final int BAR_W = 5;
	private final boolean bottomAnchored;
	private int x;
	private int y;
	private int w;
	private int h;
	private int contentH;
	/** Piksele od krawędzi kotwiczącej (dół dla bottomAnchored, inaczej góra). */
	private int scroll;
	private boolean dragging;

	public ScrollArea(boolean bottomAnchored) {
		this.bottomAnchored = bottomAnchored;
	}

	public void layout(int x, int y, int w, int h, int contentH) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
		this.contentH = contentH;
		this.scroll = Size.clamp(this.scroll, 0, this.max());
	}

	public int max() {
		return Math.max(0, this.contentH - this.h);
	}

	public void jumpToAnchor() {
		this.scroll = 0;
	}

	/** Ekranowe y górnej krawędzi treści (dla bottomAnchored: treść krótsza od widoku przylega do dołu). */
	public int contentTop() {
		return this.bottomAnchored ? this.y + this.h + this.scroll - this.contentH : this.y - this.scroll;
	}

	/** Przycina rysowanie do widoku (z ramką 1 px, bo tło jest wstawką z obrysem); zamknij przez end(). */
	public void begin(GuiGraphics context) {
		context.enableScissor(this.x + 1, this.y + 1, this.x + this.w - 1, this.y + this.h - 1);
	}

	public void end(GuiGraphics context) {
		context.disableScissor();
	}

	private int offsetTop() {
		return this.bottomAnchored ? this.max() - this.scroll : this.scroll;
	}

	private int trackY() {
		return this.y + 3;
	}

	private int trackH() {
		return Math.max(1, this.h - 6);
	}

	private int thumbH() {
		return Math.max(16, this.trackH() * this.h / Math.max(1, this.contentH));
	}

	public void bar(GuiGraphics context, int mouseX, int mouseY) {
		if (this.max() <= 0) {
			return;
		}

		int bx = this.x + this.w - BAR_W - 3;
		int by = this.trackY();
		int bh = this.trackH();
		context.fill(bx, by, bx + BAR_W, by + bh, Theme.SURFACE_2);
		int thumb = this.thumbH();
		int ty = by + Math.round((float) this.offsetTop() / this.max() * (bh - thumb));
		boolean hot = this.dragging || Ui.inside(mouseX, mouseY, bx - 2, by, BAR_W + 4, bh);
		context.fill(bx, ty, bx + BAR_W, ty + thumb, hot ? Theme.TEXT_3 : Theme.TEXT_4);
	}

	/** True, gdy kliknięcie trafiło w suwak (zaczyna przeciąganie). */
	public boolean mouseClicked(double mx, double my) {
		if (this.max() > 0 && Ui.inside(mx, my, this.x + this.w - BAR_W - 6, this.y, BAR_W + 6, this.h)) {
			this.dragging = true;
			this.mouseDragged(my);
			return true;
		}

		return false;
	}

	public boolean mouseDragged(double my) {
		if (!this.dragging) {
			return false;
		}

		double ratio = (my - this.trackY() - this.thumbH() / 2.0) / Math.max(1, this.trackH() - this.thumbH());
		int top = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * this.max());
		this.scroll = this.bottomAnchored ? this.max() - top : top;
		return true;
	}

	public void mouseReleased() {
		this.dragging = false;
	}

	public void mouseScrolled(double vertical) {
		int step = (int) Math.signum(vertical) * 18;
		this.scroll = Size.clamp(this.scroll + (this.bottomAnchored ? step : -step), 0, this.max());
	}
}
