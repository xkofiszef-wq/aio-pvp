package pl.kerf.project.module;

import pl.kerf.project.config.Setting;

/** Moduł z jednym kolorem: Custom Health, Hunger i XP Color. */
public final class ColorModule extends Module {
	public final Setting.Color color;

	ColorModule(String id, String name, String description, int defaultColor) {
		super(id, name, description, Category.VISUALS, false);
		this.color = this.add(new Setting.Color("color", "Kolor", defaultColor, false));
		this.preview = false;
	}
}
