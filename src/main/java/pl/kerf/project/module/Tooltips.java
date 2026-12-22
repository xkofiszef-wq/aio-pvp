package pl.kerf.project.module;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import pl.kerf.project.AioPvp;
import pl.kerf.project.Lang;
import pl.kerf.project.render.SaturationOutline;
import pl.kerf.project.config.Setting;

/** Lepsze tooltipy: wytrzymałość liczbą, co daje jedzenie, maksymalny poziom enchantu i kara kowadła. */
public final class Tooltips extends Module {
	/** Markers in the food line: the tooltip_icons font makes them 9 px wide, {@link #drawIcons} draws the icons. */
	private static final int FOOD_MARK = 0xE000;
	private static final int SATURATION_MARK = 0xE001;
	private static final Style ICON_STYLE = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "tooltip_icons")));
	/** Food whose tooltip is being built (its icon is drawn from its model, so from the resource pack). */
	private static ItemStack foodStack = ItemStack.EMPTY;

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
			foodStack = stack;
			// Markers use their own font, so they must not be the parent of the numbers (which would inherit it).
			lines.add(Component.empty()
				.append(Component.literal(Character.toString(FOOD_MARK)).setStyle(ICON_STYLE))
				.append(Component.literal("+" + properties.nutrition() + "   ").withColor(0xE0B060))
				.append(Component.literal(Character.toString(SATURATION_MARK)).setStyle(ICON_STYLE))
				.append(Component.literal("+" + String.format(java.util.Locale.ROOT, "%.1f", properties.saturation())).withColor(0xE0B060)));
		}

		Integer cost = stack.get(DataComponents.REPAIR_COST);
		if (this.repair.on() && cost != null && cost > 0) {
			lines.add(Component.literal(Lang.t("Kara kowadła: ") + cost + Lang.t(" poz.")).withColor(cost >= 31 ? 0xFF5555 : 0x9AA0AA));
		}
	}

	/** Draws the icons at the food line markers: the food model (9x9) and the saturation outline from the HUD bar. */
	public static void drawIcons(GuiGraphics context, Font font, FormattedCharSequence text, int x, int y) {
		List<int[]> marks = new ArrayList<>();
		int[] count = {0};
		text.accept((index, style, codepoint) -> {
			if (codepoint == FOOD_MARK || codepoint == SATURATION_MARK) {
				marks.add(new int[] {count[0], codepoint});
			}

			count[0]++;
			return true;
		});
		for (int[] mark : marks) {
			// Width of the text before the marker.
			int[] seen = {0};
			int before = font.width((FormattedCharSequence) sink -> text.accept((index, style, codepoint) -> seen[0]++ < mark[0] && sink.accept(index, style, codepoint)));
			if (mark[1] == SATURATION_MARK) {
				SaturationOutline.drawIcon(context, x + before, y);
			} else if (!foodStack.isEmpty()) {
				context.pose().pushMatrix();
				context.pose().translate((float) (x + before), (float) y);
				context.pose().scale(9.0F / 16.0F, 9.0F / 16.0F);
				//? if <26.1.2 {
				context.renderItem(foodStack, 0, 0);
				//?} else {
				/*context.item(foodStack, 0, 0);
				*///?}
				context.pose().popMatrix();
			}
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
