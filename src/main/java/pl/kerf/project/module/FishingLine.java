package pl.kerf.project.module;

import pl.kerf.project.config.Setting;

/** Custom Fishing Line: kolor i grubość żyłki wędki (domyślnie czarna). */
public final class FishingLine extends Module {
	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor", 0xFFFF0000, false));
	public final Setting.Num thickness = this.add(new Setting.Num("thickness", "Grubość", 1.0, 0.5, 4.0, 0.25, "x"));

	FishingLine() {
		super("fishing_line", "Custom Fishing Line", "Własny kolor i grubość żyłki wędki.", Category.VISUALS, false);
		this.preview = false;
	}
}
