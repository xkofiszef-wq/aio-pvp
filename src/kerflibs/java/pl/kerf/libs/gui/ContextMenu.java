package pl.kerf.libs.gui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.libs.KerfLibs;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;

/**
 * Menu pod prawym przyciskiem (jak w ImGui albo Fzzy Config): lista akcji przy kursorze, dosunięta tak, żeby nie wyszła
 * poza ekran, z płynnym pojawieniem się. Ekran trzyma je w polu, rysuje na wierzchu i oddaje mu pierwszy klik: klik w
 * pozycję wykonuje ją, klik gdziekolwiek zamyka menu. Wyłączona pozycja jest szara i nic nie robi.
 */
public final class ContextMenu {
	public record Entry(String label, Runnable action, boolean enabled) {
		public static Entry of(String label, Runnable action) {
			return new Entry(label, action, true);
		}
	}

	public static final int ROW_H = 14;
	private static final int PAD = 3;
	private final List<Entry> entries;
	private final int x;
	private final int y;
	private final int w;
	private final int h;
	private final Animation anim = Animation.of(120, Easing.OUT_CUBIC).forwards();

	private ContextMenu(List<Entry> entries, int x, int y, int w, int h) {
		this.entries = List.copyOf(entries);
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	/** Menu z lewym górnym rogiem przy kursorze; przy krawędzi ekranu otwiera się w lewo albo w górę. */
	public static ContextMenu open(Font font, int mouseX, int mouseY, int screenW, int screenH, List<Entry> entries) {
		int widest = 0;
		for (Entry entry : entries) {
			widest = Math.max(widest, font.width(KerfLibs.t(entry.label())));
		}

		int w = widest + 16;
		int h = entries.size() * ROW_H + 2 * PAD;
		int x = mouseX + w > screenW ? Math.max(0, mouseX - w) : mouseX;
		int y = mouseY + h > screenH ? Math.max(0, mouseY - h) : mouseY;
		return new ContextMenu(entries, x, y, w, h);
	}

	public Flow.Rect box() {
		return new Flow.Rect(this.x, this.y, this.w, this.h);
	}

	public boolean contains(double mx, double my) {
		return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
	}

	/** Indeks pozycji pod kursorem albo -1. */
	public int entryAt(double mx, double my) {
		if (!this.contains(mx, my)) {
			return -1;
		}

		int index = (int) Math.floor((my - this.y - PAD) / ROW_H);
		return index >= 0 && index < this.entries.size() ? index : -1;
	}

	/** Obsługuje klik; zwraca true, gdy trafił w menu (wtedy też je zamyka wołający). Akcja włączonej pozycji rusza od razu. */
	public boolean click(double mx, double my) {
		int index = this.entryAt(mx, my);
		if (index >= 0 && this.entries.get(index).enabled()) {
			this.entries.get(index).action().run();
		}

		return this.contains(mx, my);
	}

	public void render(GuiGraphics context, Font font, int mouseX, int mouseY) {
		float t = this.anim.value();
		context.pose().pushMatrix();
		if (t < 1.0F) {
			// Rośnie z 92 procent od rogu przy kursorze.
			float k = 0.92F + 0.08F * t;
			context.pose().translate(this.x, this.y);
			context.pose().scale(k, k);
			context.pose().translate(-this.x, -this.y);
		}

		Surface.shadow(5, 3).and(Surface.round(5, Theme.POPUP)).and(Surface.outline(Theme.BORDER_STRONG, 5)).draw(context, this.box());
		int hovered = this.entryAt(mouseX, mouseY);
		for (int i = 0; i < this.entries.size(); i++) {
			Entry entry = this.entries.get(i);
			int ry = this.y + PAD + i * ROW_H;
			if (i == hovered && entry.enabled()) {
				Draw.roundExact(context, this.x + 2, ry, this.w - 4, ROW_H, 4, Theme.SURFACE_HOVER);
			}

			int color = entry.enabled() ? (i == hovered ? Theme.TEXT : Theme.TEXT_2) : Theme.TEXT_4;
			context.drawString(font, KerfLibs.t(entry.label()), this.x + 8, ry + 3, Theme.alpha(color, Math.round(0xFF * Math.min(1.0F, 0.3F + t))), false);
		}

		context.pose().popMatrix();
	}
}
