package pl.kerf.project.module;

import pl.kerf.project.config.Setting;

/** Highlight Shulker Projectiles: pociski shulkera świecą wybranym kolorem (efekt świecenia po stronie klienta). */
public final class ShulkerGlow extends Module {
	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor", 0xFFFF55FF, false));

	ShulkerGlow() {
		super("shulker_glow", "Highlight Shulker Projectiles", "Pociski shulkera są podświetlone wybranym kolorem, widać je przez ściany.", Category.VISUALS, false);
		this.preview = false;
	}
}
