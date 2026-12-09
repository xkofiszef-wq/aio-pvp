package pl.kerf.project.module;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;

/** Lepsze tooltipy: wytrzymałość liczbą, co daje jedzenie, maksymalny poziom enchantu i kara kowadła. */
public final class Tooltips extends Module {
	public final Setting.Bool durability = this.add(new Setting.Bool("durability", "Wytrzymałość liczbą", true));
	public final Setting.Bool food = this.add(new Setting.Bool("food", "Głód i nasycenie z jedzenia", true));
	public final Setting.Bool maxLevel = this.add(new Setting.Bool("max_level", "Maksymalny poziom enchantu", true));
	public final Setting.Bool repair = this.add(new Setting.Bool("repair", "Kara naprawy w kowadle", true));

	Tooltips() {
		super("tooltips", "Better Tooltips", "Więcej w opisie przedmiotu: wytrzymałość liczbą, ile głodu i nasycenia daje jedzenie, maksymalny poziom enchantów i kara naprawy w kowadle.", Category.ITEMS, true);
		this.preview = false;
	}

	/** Dopisuje linie do opisu (wołane z ItemTooltipCallback). */
	public void append(ItemStack stack, TooltipFlag flag, List<Component> lines) {
		if (!this.on() || stack.isEmpty()) {
			return;
		}

		if (this.maxLevel.on()) {
			this.maxLevels(stack.get(DataComponents.ENCHANTMENTS), lines);
			this.maxLevels(stack.get(DataComponents.STORED_ENCHANTMENTS), lines);
		}

		// Z F3+H gra sama pisze wytrzymałość, więc nie dublujemy.
		if (this.durability.on() && stack.isDamageableItem() && !flag.isAdvanced()) {
			int max = stack.getMaxDamage();
			int left = max - stack.getDamageValue();
			lines.add(Component.literal(Lang.t("Wytrzymałość: ")).withStyle(ChatFormatting.GRAY)
				.append(Component.literal(left + " / " + max).withColor(durabilityColor(left, max))));
		}

		var properties = stack.get(DataComponents.FOOD);
		if (this.food.on() && properties != null) {
			lines.add(Component.literal(Lang.t("Głód: +") + properties.nutrition() + "  " + Lang.t("Nasycenie: +")
				+ String.format(java.util.Locale.ROOT, "%.1f", properties.saturation())).withColor(0xE0B060));
		}

		Integer cost = stack.get(DataComponents.REPAIR_COST);
		if (this.repair.on() && cost != null && cost > 0) {
			lines.add(Component.literal(Lang.t("Kara kowadła: ") + cost + Lang.t(" poz.")).withColor(cost >= 31 ? 0xFF5555 : 0x9AA0AA));
		}
	}

	/** Do linii enchantu dopisuje " / V", gdy poziom nie jest maksymalny (linie porównujemy z tekstem, który składa gra). */
	private void maxLevels(ItemEnchantments enchants, List<Component> lines) {
		if (enchants == null || enchants.isEmpty()) {
			return;
		}

		for (var entry : enchants.entrySet()) {
			Holder<Enchantment> holder = entry.getKey();
			int level = entry.getIntValue();
			int max = holder.value().getMaxLevel();
			if (max <= 1 || level >= max) {
				continue;
			}

			String full = Enchantment.getFullname(holder, level).getString();
			for (int i = 0; i < lines.size(); i++) {
				if (lines.get(i).getString().equals(full)) {
					MutableComponent line = lines.get(i).copy();
					line.append(Component.literal(" / " + Component.translatable("enchantment.level." + max).getString()).withStyle(ChatFormatting.DARK_GRAY));
					lines.set(i, line);
					break;
				}
			}
		}
	}

	public static int durabilityColor(int left, int max) {
		double f = (double) left / max;
		return f > 0.6 ? 0x55FF55 : f > 0.3 ? 0xFFFF55 : f > 0.1 ? 0xFFAA00 : 0xFF5555;
	}
}
