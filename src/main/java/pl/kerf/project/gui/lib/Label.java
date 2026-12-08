package pl.kerf.project.gui.lib;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

/**
 * Tekst, który sam pilnuje swojego pudełka: jedna linia ze skróceniem "…" albo zawinięty akapit przycięty do wysokości.
 * Skrócony tekst i wiersze są liczone przy zmianie pudełka lub tekstu, nie co klatkę.
 */
public final class Label extends Node {
	private final Font font;
	private final boolean wrap;
	private String text;
	private int color;
	private boolean centered;
	private String shown = "";
	private List<FormattedCharSequence> lines = List.of();

	private Label(Font font, String text, int color, boolean wrap) {
		this.font = font;
		this.text = text;
		this.color = color;
		this.wrap = wrap;
		this.h = CONTENT;
		this.w = wrap ? FILL : CONTENT;
	}

	/** Jedna linia, skracana wielokropkiem. */
	public static Label line(Font font, String text, int color) {
		return new Label(font, text, color, false);
	}

	/** Akapit zawijany do szerokości pudełka. */
	public static Label paragraph(Font font, String text, int color) {
		return new Label(font, text, color, true);
	}

	/** Linia wyśrodkowana w pudełku. */
	public Label centered() {
		this.centered = true;
		this.w = FILL;
		return this;
	}

	public void set(String text, int color) {
		if (text.equals(this.text) && color == this.color) {
			return;
		}

		this.text = text;
		this.color = color;
		this.place(this.box);
	}

	@Override
	protected int contentW() {
		return this.font.width(this.text);
	}

	@Override
	protected int contentH(int availW) {
		return this.wrap ? Text.wrap(this.font, this.text, availW).size() * 9 : 9;
	}

	@Override
	protected void place(Flow.Rect r) {
		super.place(r);
		if (this.wrap) {
			this.lines = Text.wrap(this.font, this.text, r.w());
		} else {
			this.shown = Text.ellipsis(this.font, this.text, r.w());
		}
	}

	@Override
	public void render(GuiGraphics context) {
		if (this.wrap) {
			int max = Math.max(0, this.box.h() / 9);
			for (int i = 0; i < Math.min(max, this.lines.size()); i++) {
				context.drawString(this.font, this.lines.get(i), this.box.x(), this.box.y() + 9 * i, this.color, false);
			}
		} else {
			context.drawString(this.font, this.shown, this.centered ? this.box.x() + (this.box.w() - this.font.width(this.shown)) / 2 : this.box.x(), this.box.y(), this.color, false);
		}
	}
}
