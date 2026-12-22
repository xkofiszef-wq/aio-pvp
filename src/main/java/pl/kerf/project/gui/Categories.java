package pl.kerf.project.gui;

import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.Module;

/** Kolor i ikona kategorii modułów (paski na kartach, zakładki). */
public final class Categories {
	private Categories() {
	}

	public static int color(Module.Category category) {
		return switch (category) {
			case HUD -> 0xFF6FA8E8;
			case COMBAT -> 0xFFE5675F;
			case VISUALS -> 0xFFE6B34E;
			case ITEMS -> 0xFF6CC98E;
			case MISC -> 0xFFA88CE8;
		};
	}

	/** Colour of a module icon: its category when the module is on, muted when it is off. */
	public static int iconColor(Module module, float on) {
		return Theme.mix(Theme.TEXT_3, color(module.category), on);
	}

	public static Draw.Icon icon(Module.Category category) {
		return switch (category) {
			case HUD -> Draw.Icon.HUD;
			case COMBAT -> Draw.Icon.COMBAT;
			case VISUALS -> Draw.Icon.VISUALS;
			case ITEMS -> Draw.Icon.ITEMS;
			case MISC -> Draw.Icon.MISC;
		};
	}
}
