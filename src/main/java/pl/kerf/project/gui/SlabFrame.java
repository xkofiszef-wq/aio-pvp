package pl.kerf.project.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;

/**
 * Window of a screen that is opened on its own in the slab look: one slab in the middle with a title and a close button, or two
 * slabs (list and page) when split &gt; 0. In the menu and in the classic look it is switched off and draws nothing.
 */
final class SlabFrame {
	/** Height of the title row. */
	static final int HEAD = 30;
	boolean on;
	int x;
	int y;
	int w;
	int h;
	int split;

	/** page = the screen is a page of the menu. */
	void layout(Screen screen, boolean page, int maxW, int maxH) {
		this.on = Theme.slab && !page;
		this.w = Math.min(screen.width - 12, maxW);
		this.h = Math.min(screen.height - 12, maxH);
		this.x = (screen.width - this.w) / 2;
		this.y = (screen.height - this.h) / 2;
	}

	int right() {
		return this.x + this.w;
	}

	int bottom() {
		return this.y + this.h;
	}

	void draw(GuiGraphics context, Font font, String title, double mx, double my) {
		if (!this.on) {
			return;
		}

		if (this.split > 0) {
			if (Theme.depth) {
				Draw.cut(context, this.x, this.y + 3, this.w, this.h, 10, Draw.TR | Draw.BL, 0x60000000);
			}

			Draw.cut(context, this.x, this.y, this.split, this.h, 10, Draw.BL, Theme.LIST);
			Draw.cut(context, this.x + this.split, this.y, this.w - this.split, this.h, 10, Draw.TR, Theme.PAGE);
			context.fill(this.x + this.split - 2, this.y, this.x + this.split, this.y + this.h, Theme.EDGE);
		} else {
			Ui.panel(context, this.x, this.y, this.w, this.h);
		}

		int tx = this.x + this.split + 14;
		Slab.title(context, font, title, tx, this.y + 12, this.right() - 34 - tx);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_close"), this.right() - 24, this.y + 12, 12, this.closes(mx, my) ? Theme.TEXT : Theme.TEXT_3);
	}

	/** The cursor is on the close button. */
	boolean closes(double mx, double my) {
		return this.on && Ui.inside(mx, my, this.right() - 26, this.y + 10, 16, 16);
	}

	/** Closes the screen when the click hits the close button. */
	boolean click(Screen screen, double mx, double my) {
		if (!this.closes(mx, my)) {
			return false;
		}

		Ui.click();
		screen.onClose();
		return true;
	}
}
