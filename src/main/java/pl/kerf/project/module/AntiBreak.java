package pl.kerf.project.module;

import net.minecraft.world.item.ItemStack;
import pl.kerf.project.config.Setting;

/** Anti Break Tools: narzędzie z małą wytrzymałością nie dostaje już kolejnych uderzeń ani użyć. */
public final class AntiBreak extends Module {
	public final Setting.Num threshold = this.add(new Setting.Num("threshold", "Chroń, gdy zostanie użyć", 1.0, 1.0, 50.0, 1.0));

	AntiBreak() {
		super("anti_break", "Anti Break Tools", "Nie pozwala zniszczyć narzędzia: przy małej wytrzymałości blokuje kopanie, bicie i używanie nim.", Category.ITEMS, false);
		this.preview = false;
	}

	/** True, gdy przedmiot ma tyle życia, że kolejne użycie byłoby ryzykowne. */
	public boolean protects(ItemStack stack) {
		return this.on() && !stack.isEmpty() && stack.isDamageableItem()
			&& stack.getMaxDamage() - stack.getDamageValue() <= Math.round(this.threshold.f());
	}
}
