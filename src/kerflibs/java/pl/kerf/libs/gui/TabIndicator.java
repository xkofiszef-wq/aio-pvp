package pl.kerf.libs.gui;

import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Theme;

/**
 * Pasek akcentu pod wybraną zakładką, który przy zmianie zakładki przejeżdża płynnie pod nową (pozycja i szerokość jadą
 * sprężyną). Ekran trzyma jeden obiekt przez cały czas życia (także po przebudowie widżetów) i co klatkę podaje prostokąt
 * wybranej zakładki.
 */
public final class TabIndicator {
	private final Anim x = new Anim(0.0F, 18.0F);
	private final Anim w = new Anim(0.0F, 18.0F);
	private boolean placed;

	/** Rysuje pasek o grubości 2 px na wysokości y pod zakładką [tabX, tabX + tabW). */
	public void render(GuiGraphics context, int tabX, int tabW, int y) {
		if (!this.placed) {
			this.x.set(tabX);
			this.w.set(tabW);
			this.placed = true;
		}

		float cx = this.x.to(tabX);
		float cw = this.w.to(tabW);
		int left = Math.round(cx) + 4;
		int right = Math.round(cx + cw) - 4;
		if (right > left) {
			context.fill(left, y, right, y + 2, Theme.ACCENT);
		}
	}

	/** Postęp do celu (testy): true, gdy pasek stoi pod zakładką. */
	public boolean settled(int tabX, int tabW) {
		return Math.abs(this.x.get() - tabX) < 0.5F && Math.abs(this.w.get() - tabW) < 0.5F;
	}
}
