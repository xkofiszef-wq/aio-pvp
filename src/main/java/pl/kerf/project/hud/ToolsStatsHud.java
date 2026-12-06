package pl.kerf.project.hud;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.module.HudModule;

/**
 * Statystyki narzędzia w ręce: nazwa, wytrzymałość (liczba i procent) i ile bloków skopałeś nim w tej sesji gry.
 * Licznik bloków jest po stronie klienta i zeruje się po zamknięciu gry.
 */
public final class ToolsStatsHud extends HudModule {
	private static final int PAD = 4;
	/** Skopane bloki w tej sesji według rodzaju przedmiotu w ręce. */
	private static final Map<String, Integer> MINED = new HashMap<>();
	public final Setting.Bool background = this.add(new Setting.Bool("background", "Tło", true));
	public final Setting.Color backgroundColor = this.add(new Setting.Color("background_color", "Kolor tła", 0x90505050, true));
	public final Setting.Bool shadow = this.add(new Setting.Bool("shadow", "Cień tekstu", true));
	public final Setting.Bool mined = this.add(new Setting.Bool("mined", "Licznik skopanych bloków i zabójstw", true));
	private ItemStack stack = ItemStack.EMPTY;
	private String line1 = "";
	private String line2 = "";
	private int textColor = 0xFFFFFFFF;

	public ToolsStatsHud() {
		super("tools_stats", "Tools Stats", "Wytrzymałość narzędzia w ręce i liczba skopanych nim bloków.", false, 0.0F, 0.5F, 0.0F, 0.5F, 4.0F, 40.0F);
	}

	/** Wywoływane po zniszczeniu bloku przez gracza: liczy go dla przedmiotu w ręce. */
	public static void blockMined(ItemStack held) {
		if (!held.isEmpty()) {
			MINED.merge(BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), 1, Integer::sum);
		}
	}

	/** Zabójstwa w tej sesji według rodzaju broni. */
	private static final Map<String, Integer> KILLS = new HashMap<>();
	/** Ostatnio uderzona encja, bronią w ręce i w którym ticku świata: jeśli zaraz potem zginie, to nasze zabójstwo. */
	private static int lastTarget = -1;
	private static String lastWeapon = "";
	private static long lastHitTick;

	/** Miecze, maczuga i trójząb liczą zabójstwa zamiast skopanych bloków. */
	private static boolean weapon(ItemStack stack) {
		return stack.is(ItemTags.SWORDS) || stack.is(Items.MACE) || stack.is(Items.TRIDENT);
	}

	/** Wywoływane przy uderzeniu encji: zapamiętuje cel i broń. */
	public static void attacked(Entity target, ItemStack held) {
		if (target.level() != null && !held.isEmpty()) {
			lastTarget = target.getId();
			lastWeapon = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
			lastHitTick = target.level().getGameTime();
		}
	}

	/** Wywoływane po śmierci encji (zdarzenie 3): liczy zabójstwo, jeśli to ostatnio uderzony cel (do 5 s po ciosie). */
	public static void died(Entity entity) {
		if (entity != null && entity.getId() == lastTarget && entity.level() != null && entity.level().getGameTime() - lastHitTick <= 100) {
			KILLS.merge(lastWeapon, 1, Integer::sum);
			lastTarget = -1;
		}
	}

	private boolean prepare(Minecraft client, boolean editing) {
		ItemStack held = client.player.getMainHandItem();
		if (held.isEmpty() || !held.isDamageableItem()) {
			if (!editing) {
				return false;
			}

			held = new ItemStack(Items.NETHERITE_PICKAXE);
			held.setDamageValue(412);
		}

		this.stack = held;
		int max = held.getMaxDamage();
		int left = max - held.getDamageValue();
		int percent = Math.round(100.0F * left / max);
		this.line1 = held.getHoverName().getString();
		this.line2 = Lang.t("Wytrzymałość: ") + left + " / " + max + " (" + percent + "%)";
		if (this.mined.on()) {
			String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
			this.line2 += weapon(held) ? "  " + Lang.t("Zabito: ") + KILLS.getOrDefault(id, 0) : "  " + Lang.t("Skopano: ") + MINED.getOrDefault(id, 0);
		}

		// Zielony, żółty, czerwony: tak samo jak pasek wytrzymałości w grze.
		this.textColor = percent > 50 ? 0xFF55FF55 : percent > 20 ? 0xFFFFFF55 : 0xFFFF5555;
		return true;
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		if (!this.prepare(client, editing)) {
			return 0;
		}

		return 2 * PAD + 18 + 4 + Math.max(client.font.width(this.line1), client.font.width(this.line2));
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return this.stack.isEmpty() || !this.prepare(client, editing) ? 0 : 2 * PAD + 18;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		int w = this.width(client, editing);
		int h = this.height(client, editing);
		if (w <= 0) {
			return;
		}

		if (this.background.on()) {
			Draw.roundExact(context, 0, 0, w, h, 3, this.backgroundColor.argb());
		}

		//? if <26.1.2 {
		context.renderItem(this.stack, PAD, PAD + 1);
		//?} else {
		/*context.item(this.stack, PAD, PAD + 1);
		*///?}
		context.drawString(client.font, this.line1, PAD + 22, PAD, 0xFFFFFFFF, this.shadow.on());
		context.drawString(client.font, this.line2, PAD + 22, PAD + 10, this.textColor, this.shadow.on());
	}
}
