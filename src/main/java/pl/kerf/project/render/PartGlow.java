package pl.kerf.project.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * Item Tracker, tryb "tylko przedmiot": na czas rysowania jednej warstwy (ręka, element zbroi, głowa) stan encji dostaje
 * kolor obrysu tej części, a potem wraca do zera, więc obrys ma tylko item z listy, a nie cała postać.
 */
public final class PartGlow {
	private PartGlow() {
	}

	/** Ustawia obrys części; zwraca true, gdy trzeba go potem zdjąć ({@link #end}). */
	public static boolean begin(LivingEntityRenderState state, int part) {
		int[] colors = ((LivingStateExt) state).aio$partGlow();
		if (colors == null || state.outlineColor != 0) {
			return false;
		}

		state.outlineColor = colors[part];
		return true;
	}

	public static void end(LivingEntityRenderState state) {
		if (((LivingStateExt) state).aio$partGlow() != null) {
			state.outlineColor = 0;
		}
	}

	/** Czy encja ma choć jedną świecącą część (żeby gra włączyła przebieg obrysu w tej klatce). */
	public static boolean any(Object state) {
		if (!(state instanceof LivingStateExt ext) || ext.aio$partGlow() == null) {
			return false;
		}

		for (int color : ext.aio$partGlow()) {
			if (color != 0) {
				return true;
			}
		}

		return false;
	}
}
