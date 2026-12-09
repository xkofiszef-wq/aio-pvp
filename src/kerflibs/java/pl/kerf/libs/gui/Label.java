package pl.kerf.libs.gui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import pl.kerf.libs.KerfLibs;

/**
 * Tekst, który sam pilnuje swojego pudełka: jedna linia ze skróceniem "…" albo zawinięty akapit przycięty do wysokości.
 * Skrócony tekst i wiersze są liczone przy zmianie pudełka lub tekstu, nie co klatkę.
 */
public final class Label extends Node {
	private final Font font;
	private final boolean wrap;
	/** Tekst tak, jak podał go ekran (do wykrywania zmian); text to jego tłumaczenie. */
	private String raw;
	private String text;
	private int color;
	private boolean centered;
	private String shown = "";
	private List<FormattedCharSequence> lines = List.of();

	private Label(Font font, String text, int color, boolean wrap) {
		this.font = font;
		this.raw = text;
		this.text = KerfLibs.t(text);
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
		if (text.equals(this.raw) && color == this.color) {
			return;
		}

		this.raw = text;
		this.text = KerfLibs.t(text);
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

	/** True, gdy to, co zostanie narysowane, mieści się w pudełku (do testów). */
	public boolean fits() {
		return this.wrap ? Math.min(this.lines.size(), this.box.h() / 9) * 9 <= this.box.h() && Text.widest(this.font, this.lines) <= this.box.w()
			: this.font.width(this.shown) <= this.box.w();
	}

	@Override
	public void render(GuiGraphics context) {
		if (this.wrap) {
			int max = Math.max(0, this.box.h() / 9);
			// Przycięcie: pojedynczy znak szerszy od pudełka nie wystaje poza nie.
			context.enableScissor(this.box.x(), this.box.y(), this.box.x() + this.box.w(), this.box.y() + this.box.h());
			for (int i = 0; i < Math.min(max, this.lines.size()); i++) {
				context.drawString(this.font, this.lines.get(i), this.box.x(), this.box.y() + 9 * i, this.color, false);
			}

			context.disableScissor();
		} else {
			context.drawString(this.font, this.shown, this.centered ? this.box.x() + (this.box.w() - this.font.width(this.shown)) / 2 : this.box.x(), this.box.y(), this.color, false);
		}
	}
}
