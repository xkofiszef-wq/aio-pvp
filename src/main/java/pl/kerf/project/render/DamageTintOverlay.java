package pl.kerf.project.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.gui.theme.Anim;
import pl.kerf.project.module.Modules;

/** Damage Tint: miękka czerwona ramka wzdłuż krawędzi ekranu, mocniejsza przy mniejszym zdrowiu. */
public final class DamageTintOverlay {
	/** Ramka z 16 pasów: każdy dokłada trochę krycia, więc przejście do środka jest płynne. */
	private static final int STEPS = 16;
	private static final Anim FADE = new Anim(0.0F, 6.0F);

	private DamageTintOverlay() {
	}

	public static void render(GuiGraphics context, Minecraft client) {
		float strength = FADE.to(Modules.DAMAGE_TINT.strength(client));
		if (strength <= 0.01F) {
			return;
		}

		int width = context.guiWidth();
		int height = context.guiHeight();
		int argb = Modules.DAMAGE_TINT.color.argb();
		int alpha = Math.round((argb >>> 24) * strength / STEPS);
		if (alpha <= 0) {
			return;
		}

		int color = alpha << 24 | argb & 0xFFFFFF;
		int depth = Math.max(STEPS, Math.min(width, height) / 4);
		for (int i = 0; i < STEPS; i++) {
			// Pas i zaczyna się głębiej: przy krawędzi nakłada się wszystkie 16, na końcu ramki tylko 1.
			int inset = depth * i / STEPS;
			int band = depth - inset;
			context.fill(0, 0, width, band, color);
			context.fill(0, height - band, width, height, color);
			context.fill(0, band, band, height - band, color);
			context.fill(width - band, band, width, height - band, color);
		}
	}
}
