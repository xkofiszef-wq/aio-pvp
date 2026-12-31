package pl.kerf.project.gui;

import pl.kerf.project.Lang;
import pl.kerf.libs.theme.Theme;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.HealthLabel;
import pl.kerf.project.render.CustomCrosshairRenderer;

/** Ikony funkcji i podglądy na żywo w menu (odświeżane co klatkę, więc zmiana ustawienia widać od razu). */
public final class Previews {
	//? if <26.1.2 {
	private static final Map<Module, ItemStack> ICONS = new HashMap<>();
	private static final Map<Module.Category, ItemStack> CATEGORY_ICONS = new HashMap<>();
	//?} else {
	/*// Same przedmioty; ItemStack tworzymy przy pierwszym rysowaniu, bo w 26.x nie wolno przed wczytaniem danych przedmiotów.
	private static final Map<Module, net.minecraft.world.item.Item> ICONS = new HashMap<>();
	private static final Map<Module.Category, net.minecraft.world.item.Item> CATEGORY_ICONS = new HashMap<>();
	private static final Map<net.minecraft.world.item.Item, ItemStack> STACKS = new HashMap<>();
	*///?}
	private static final Identifier CROSSHAIR = Identifier.withDefaultNamespace("hud/crosshair");

	static {
		icon(Modules.ARMOR_HUD, Items.DIAMOND_CHESTPLATE);
		icon(Modules.ITEM_PREVIEW, Items.ENDER_PEARL);
		icon(Modules.POTION_STATUS, Items.POTION);
		icon(Modules.KEY_OVERLAY, Items.OAK_SIGN);
		icon(Modules.ELYTRA_PITCH, Items.ELYTRA);
		icon(Modules.BOW_PITCH, Items.BOW);
		icon(Modules.HUD_TWEAKER, Items.PAINTING);
		icon(Modules.COORDINATES, Items.MAP);
		icon(Modules.JADE, Items.EMERALD);
		icon(Modules.FPS, Items.REDSTONE);
		icon(Modules.PING, Items.REPEATER);
		icon(Modules.CPS, Items.STONE_BUTTON);
		icon(Modules.DAY, Items.DAYLIGHT_DETECTOR);
		icon(Modules.CLOCK, Items.CLOCK);
		icon(Modules.COMPASS, Items.COMPASS);
		icon(Modules.MEDIA, Items.JUKEBOX);
		icon(Modules.CROSSHAIR, Items.SPYGLASS);
		icon(Modules.HITBOXES, Items.ARMOR_STAND);
		//? if <26.2 {
		icon(Modules.HIT_COLOR, Items.RED_DYE);
		//?} else {
		/*icon(Modules.HIT_COLOR, Items.DYE.pick(net.minecraft.world.item.DyeColor.RED));
		*///?}
		icon(Modules.HEALTH, Items.GOLDEN_APPLE);
		icon(Modules.ENEMY_INFO, Items.ENCHANTED_GOLDEN_APPLE);
		icon(Modules.LOW_FIRE, Items.FLINT_AND_STEEL);
		icon(Modules.NO_POTION_PARTICLES, Items.GLASS_BOTTLE);
		icon(Modules.NO_EXPLOSION_PARTICLES, Items.END_CRYSTAL);
		icon(Modules.FULLBRIGHT, Items.GLOWSTONE_DUST);
		icon(Modules.BLOCK_OUTLINE, Items.GRASS_BLOCK);
		icon(Modules.NAMETAGS, Items.NAME_TAG);
		icon(Modules.VIEW_MODEL, Items.DIAMOND_SWORD);
		icon(Modules.SHIELD, Items.SHIELD);
		icon(Modules.TOTEM, Items.TOTEM_OF_UNDYING);
		icon(Modules.BOAT_VIEW, Items.OAK_BOAT);
		icon(Modules.FAST_XP, Items.EXPERIENCE_BOTTLE);
		icon(Modules.CHAT_HISTORY, Items.WRITABLE_BOOK);
		icon(Modules.CHAT_TWEAKS, Items.OAK_SIGN);
		icon(Modules.COOLDOWN_FIX, Items.IRON_AXE);
		icon(Modules.OWN_NAME, Items.PLAYER_HEAD);
		icon(Modules.CLEAR_VIEW, Items.CARVED_PUMPKIN);
		icon(Modules.SATURATION, Items.GOLDEN_CARROT);
		icon(Modules.LOCATOR_BAR, Items.COMPASS);
		icon(Modules.NO_CAMERA_SHAKE, Items.ENDER_EYE);
		icon(Modules.NO_JUMP_DELAY, Items.RABBIT_FOOT);
		icon(Modules.INVISIBLE_HAND, Items.FERMENTED_SPIDER_EYE);
		icon(Modules.NO_SIGN_GUI, Items.OAK_HANGING_SIGN);
		icon(Modules.COMMAND_KEYS, Items.COMMAND_BLOCK);
		icon(Modules.ITEM_TRACKER, Items.DIAMOND_SWORD);
		icon(Modules.TOOLTIPS, Items.NAME_TAG);
		icon(Modules.HOTBAR_GUARD, Items.ITEM_FRAME);
		icon(Modules.QUICK_MOVE, Items.CHEST);
		icon(Modules.ENCHANT_PREVIEW, Items.ENCHANTING_TABLE);
		icon(Modules.SPRINT_STATUS, Items.LEATHER_BOOTS);
		icon(Modules.FIGHT_REPORT, Items.PAPER);
		icon(Modules.LAG_DETECTOR, Items.REDSTONE_TORCH);
		icon(Modules.REACH, Items.SPYGLASS);
		icon(Modules.NOTES, Items.WRITABLE_BOOK);
		icon(Modules.MOTION_BLUR, Items.FEATHER);
		icon(Modules.PARTY_LIST, Items.PLAYER_HEAD);
		icon(Modules.OLD_ANIMATIONS, Items.GOLDEN_SWORD);
		//? if <26.2 {
		icon(Modules.INSTANT_HIT, Items.LIGHTNING_ROD);
		//?} else {
		/*icon(Modules.INSTANT_HIT, Items.LIGHTNING_ROD.weathering().unaffected());
		*///?}
		icon(Modules.FREELOOK, Items.ENDER_EYE);
		icon(Modules.DAMAGE_CALC, Items.NETHERITE_SWORD);
		icon(Modules.COMBO, Items.IRON_SWORD);
		icon(Modules.SPEEDOMETER, Items.SUGAR);
		icon(Modules.SERVER_ADDRESS, Items.LEAD);
		icon(Modules.STOPWATCH, Items.BELL);
		icon(Modules.SLEEP_TIMER, Items.CLOCK);
		icon(Modules.HIDE, Items.GLASS);
		icon(Modules.WORLD_COLOR, Items.AMETHYST_SHARD);
		icon(Modules.FOG, Items.SNOWBALL);
		icon(Modules.TIME_WEATHER, Items.WATER_BUCKET);
		icon(Modules.LIGHT_OVERLAY, Items.TORCH);
		icon(Modules.DAMAGE_TINT, Items.BEETROOT);
		icon(Modules.ITEM_PHYSICS, Items.ITEM_FRAME);
		icon(Modules.TNT_TIMER, Items.TNT);
		icon(Modules.INVENTORY_BLUR, Items.BARREL);
		icon(Modules.ENTITY_DISTANCE, Items.COMPARATOR);
		icon(Modules.UNFOCUSED_FPS, Items.REPEATER);
		//? if <26.2 {
		icon(Modules.GUI_THEME, Items.CYAN_DYE);
		//?}
		//? if <26.1.2 {
		CATEGORY_ICONS.put(Module.Category.HUD, new ItemStack(Items.COMPASS));
		CATEGORY_ICONS.put(Module.Category.COMBAT, new ItemStack(Items.NETHERITE_SWORD));
		CATEGORY_ICONS.put(Module.Category.VISUALS, new ItemStack(Items.ENDER_EYE));
		CATEGORY_ICONS.put(Module.Category.ITEMS, new ItemStack(Items.CHEST));
		CATEGORY_ICONS.put(Module.Category.MISC, new ItemStack(Items.COMPARATOR));
		//?}
		//? if >=26.2 {
		/*icon(Modules.GUI_THEME, Items.DYE.pick(net.minecraft.world.item.DyeColor.CYAN));
		*///?}
		//? if >=26.1.2 {
		/*CATEGORY_ICONS.put(Module.Category.HUD, Items.COMPASS);
		CATEGORY_ICONS.put(Module.Category.COMBAT, Items.NETHERITE_SWORD);
		CATEGORY_ICONS.put(Module.Category.VISUALS, Items.ENDER_EYE);
		CATEGORY_ICONS.put(Module.Category.ITEMS, Items.CHEST);
		CATEGORY_ICONS.put(Module.Category.MISC, Items.COMPARATOR);
		*///?}
	}

	private Previews() {
	}

	private static void icon(Module module, net.minecraft.world.item.Item item) {
		//? if <26.1.2 {
		ICONS.put(module, new ItemStack(item));
		//?} else {
		/*ICONS.put(module, item);
	}

	private static ItemStack stack(net.minecraft.world.item.Item item) {
		// W 26.x przedmioty mają dane dopiero w świecie; na ekranie tytułowym karta jest bez ikony.
		if (item == null || !item.builtInRegistryHolder().areComponentsBound()) {
			return ItemStack.EMPTY;
		}

		return STACKS.computeIfAbsent(item, ItemStack::new);
		*///?}
	}

	public static ItemStack icon(Module module) {
		//? if <26.1.2 {
		return ICONS.getOrDefault(module, ItemStack.EMPTY);
		//?} else {
		/*return stack(ICONS.get(module));
		*///?}
	}

	public static ItemStack icon(Module.Category category) {
		//? if <26.1.2 {
		return CATEGORY_ICONS.getOrDefault(category, ItemStack.EMPTY);
		//?} else {
		/*return stack(CATEGORY_ICONS.get(category));
		*///?}
	}

	/** Weak, because the bot holds the world it was made in. */
	private static java.lang.ref.WeakReference<net.minecraft.client.player.RemotePlayer> lastBot = new java.lang.ref.WeakReference<>(null);
	private static int botArmor;
	/** Armor of the bot in the order of the Damage Calculator setting (0 = none). */
	private static final net.minecraft.world.item.Item[][] ARMOR = {
		{},
		{Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
		{Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
		{Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS},
		{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
		{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS},
		{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}
	};
	private static final net.minecraft.world.entity.EquipmentSlot[] ARMOR_SLOTS = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
		net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};

	/** A player that exists only in the previews: never added to the world, so nobody else and no module sees it. */
	private static net.minecraft.client.player.RemotePlayer bot(Minecraft client) {
		return bot(client, 0);
	}

	private static net.minecraft.client.player.RemotePlayer bot(Minecraft client, int armor) {
		var bot = lastBot.get();
		if (bot == null || bot.level() != client.level) {
			bot = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(net.minecraft.core.UUIDUtil.createOfflinePlayerUUID("Kerfuss_"), "Kerfuss_"));
			// Never added to the world, but since 26.2 the game crashes when it draws an entity without an id.
			bot.setId(Integer.MIN_VALUE);
			lastBot = new java.lang.ref.WeakReference<>(bot);
			botArmor = 0;
		}

		if (botArmor != armor) {
			botArmor = armor;
			for (int i = 0; i < ARMOR_SLOTS.length; i++) {
				bot.setItemSlot(ARMOR_SLOTS[i], armor == 0 ? ItemStack.EMPTY : new ItemStack(ARMOR[armor][i]));
			}
		}

		// High above the player: full light and too far for the game to add its own name tag. The age moves the arms.
		bot.setPos(client.player.getX(), client.player.getY() + 1000.0, client.player.getZ());
		bot.tickCount = client.player.tickCount;
		return bot;
	}

	private static boolean inWorld(Minecraft client) {
		return client.player != null && client.level != null;
	}

	/** Draws the preview of a module in a box; in the new menu with the font of the game, like in the world. */
	public static void draw(GuiGraphics context, Minecraft client, Module module, int x, int y, int w, int h) {
		if (!Theme.slab) {
			drawModule(context, client, module, x, y, w, h);
			return;
		}

		MenuFont.suspended++;
		try {
			drawModule(context, client, module, x, y, w, h);
		} finally {
			MenuFont.suspended = Math.max(0, MenuFont.suspended - 1);
		}
	}

	private static void drawModule(GuiGraphics context, Minecraft client, Module module, int x, int y, int w, int h) {
		int cx = x + w / 2;
		int cy = y + h / 2;
		// Key Overlay nie potrzebuje świata (rysuje hotbar i klawisze), reszta HUD-u czyta dane gracza.
		if (module instanceof HudModule hud && hud.hasPreview() && (inWorld(client) || module == Modules.KEY_OVERLAY)) {
			hud.renderPreview(context, client, x, y, w, h);
			return;
		}

		if (module == Modules.HIT_COLOR && inWorld(client)) {
			int size = Math.min(h / 2 - 4, Theme.slab ? 58 : 40);
			player(context, bot(client), cx - 50, y + 4, cx + 50, y + h - 4, size, true);
		} else if (module == Modules.HITBOXES && inWorld(client)) {
			hitboxes(context, client, x, y, w, h);
		} else if (module == Modules.CROSSHAIR) {
			crosshair(context, client, cx, cy, w);
		} else if (module == Modules.BLOCK_OUTLINE) {
			// In the new menu the block stands on the ground of the picture.
			IsoBlockPreview.draw(context, cx, Theme.slab ? y + h * 3 / 5 : cy + h / 12, Math.min(w, h) / (Theme.slab ? 4 : 3));
		} else if (module == Modules.HEALTH) {
			// Twoje prawdziwe zdrowie (tak samo wyglądają serca nad innymi graczami); bez świata pełne 10 serc.
			boolean world = client.player != null;
			float health = world ? client.player.getHealth() : 20.0F;
			float max = world ? client.player.getMaxHealth() : 20.0F;
			float absorption = world && Modules.HEALTH.absorption.on() ? client.player.getAbsorptionAmount() : 0.0F;
			Component label = HealthLabel.build(health, max, absorption);
			boolean above = Modules.HEALTH.position.is(0);
			cy = labelY(context, client, cx, cy, y, h);
			context.pose().pushMatrix();
			context.pose().translate(cx, cy);
			context.pose().scale(1.5F, 1.5F);
			// Serca bez tła, tak jak w grze; nick z vanillowym tłem.
			nametag(context, client, label, 0, above ? -10 : 2, 0);
			nametag(context, client, Component.literal(Lang.t("Kerfuss_")), 0, above ? 2 : -10, 0x40000000);
			context.pose().popMatrix();
		} else if (module == Modules.DAMAGE_CALC) {
			if (Theme.slab && inWorld(client) && h >= 110) {
				// The opponent in the chosen armor, the result on a dark strip below.
				player(context, bot(client, Modules.DAMAGE_CALC.armor.get()), cx - 50, y + 2, cx + 50, y + h - 40, (h - 44) / 2 - 3, false);
				context.fill(x, y + h - 48, x + w, y + h, 0xA0000000);
				cy = y + h - 24;
			}

			damageCalc(context, client, cx, cy);
		} else if (module == Modules.NAMETAGS) {
			boolean white = Modules.NAMETAGS.on() && Modules.NAMETAGS.whiteText.on();
			int bg = !Modules.NAMETAGS.on() ? 0x40000000 : Modules.NAMETAGS.backgroundEnabled.on() ? Modules.NAMETAGS.background.argb() : 0;
			cy = labelY(context, client, cx, cy, y, h);
			context.pose().pushMatrix();
			context.pose().translate(cx, cy);
			context.pose().scale(2.0F, 2.0F);
			nametag(context, client, Component.literal(Lang.t("Kerfuss_")).withColor(white ? 0xFFFFFF : 0xBBBBBB), 0, -4, bg);
			context.pose().popMatrix();
		} else {
			bigIcon(context, icon(module), cx, cy);
			if (module instanceof HudModule || module == Modules.HIT_COLOR || module == Modules.HITBOXES) {
				//? if <26.1.2 {
				context.drawCenteredString(client.font, Lang.t("Podgląd w świecie"), cx, y + h - 12, 0xFF8A8A96);
				//?} else {
				/*context.centeredText(client.font, Lang.t("Podgląd w świecie"), cx, y + h - 12, 0xFF8A8A96);
				*///?}
			}
		}
	}

	/** Draws the bot in the lower part of a preview of the new menu and returns the height of the name above its head. */
	private static int labelY(GuiGraphics context, Minecraft client, int cx, int cy, int y, int h) {
		if (!Theme.slab || !inWorld(client) || h < 110) {
			return cy;
		}

		player(context, bot(client), cx - 50, y + 36, cx + 50, y + h - 4, (h - 40) / 2 - 4, false);
		return y + 24;
	}

	/**
	 * Model gracza w GUI. Z {@code hurt} chwilowo udaje trafienie, żeby renderer nałożył kolor trafienia
	 * (tryb zanikania widać jako pętlę animacji).
	 */
	private static void player(GuiGraphics context, net.minecraft.world.entity.LivingEntity player, int x1, int y1, int x2, int y2, int size, boolean hurt) {
		int hurtTime = player.hurtTime;
		int maxHurtTime = player.hurtDuration;
		if (hurt) {
			player.hurtDuration = 10;
			pl.kerf.project.render.HitTracker.mark(player);
			player.hurtTime = Modules.HIT_COLOR.behavior.is(1) ? 10 - (int) (System.currentTimeMillis() / 60 % 14) : 8;
			player.hurtTime = Math.max(1, player.hurtTime);
		}

		// The game draws the entity at absolute coordinates, so the move of a page inside the menu and the scale of the menu have to be added by hand.
		var pose = context.pose();
		float scale = pose.m00();
		x1 = Math.round(x1 * scale + pose.m20());
		x2 = Math.round(x2 * scale + pose.m20());
		y1 = Math.round(y1 * scale + pose.m21());
		y2 = Math.round(y2 * scale + pose.m21());
		size = Math.max(1, Math.round(size * scale));
		pose.pushMatrix();
		pose.identity();
		try {
			//? if <26.1.2 {
			InventoryScreen.renderEntityInInventoryFollowsMouse(context, x1, y1, x2, y2, size, 0.0625F, (x1 + x2) / 2.0F, (y1 + y2) / 2.0F, player);
			//?} else if <26.4 {
			/*InventoryScreen.extractEntityInInventoryFollowsMouse(context, x1, y1, x2, y2, size, 0.0625F, (x1 + x2) / 2.0F, (y1 + y2) / 2.0F, player);
			*///?} else {
			/*pl.kerf.project.render.Compat.entityFollowsMouse(context, x1, y1, x2, y2, size, 0.0625F, (x1 + x2) / 2.0F, (y1 + y2) / 2.0F, player);
			*///?}
		} finally {
			pose.popMatrix();
			player.hurtTime = hurtTime;
			player.hurtDuration = maxHurtTime;
		}
	}

	private static void hitboxes(GuiGraphics context, Minecraft client, int x, int y, int w, int h) {
		Modules.Hitboxes module = Modules.HITBOXES;
		int size = Math.min(h / 2 - 8, Theme.slab ? 54 : 32);
		int[] centers = {x + w / 4 + 4, x + w * 3 / 4 - 4};
		int[] colors = {module.playerColor.argb(), module.targetColor.argb()};
		String[] labels = {"Gracz", "Na celu"};
		for (int i = 0; i < 2; i++) {
			int c = centers[i];
			player(context, bot(client), c - 40, y + 4, c + 40, y + h - 14, size, false);
			int boxW = Math.round(size * 0.6F);
			int boxH = Math.round(size * 1.8F);
			int bottom = y + (h - 14) / 2 + 4 + Math.round(size * 0.9F) + 2;
			// Wyłączone hitboxy graczy: bez ramki, także na celu.
			if (module.players.on()) {
				//? if <26.1.2 {
				context.renderOutline(c - boxW / 2, bottom - boxH, boxW, boxH, colors[i]);
				//?} else {
				/*context.outline(c - boxW / 2, bottom - boxH, boxW, boxH, colors[i]);
				*///?}
			}

			String label = module.players.on() ? labels[i] : "wyłączone";
			//? if <26.1.2 {
			context.drawCenteredString(client.font, Lang.t(label), c, y + h - 11, module.players.on() ? 0xFFD0D0D8 : 0xFF8A8A96);
			//?} else {
			/*context.centeredText(client.font, Lang.t(label), c, y + h - 11, module.players.on() ? 0xFFD0D0D8 : 0xFF8A8A96);
			*///?}
		}
	}

	private static void crosshair(GuiGraphics context, Minecraft client, int cx, int cy, int w) {
		Modules.Crosshair module = Modules.CROSSHAIR;
		int offset = Math.min(w / 4, 34);
		boolean scene = Theme.slab && inWorld(client);
		if (scene) {
			offset = w / 4;
			player(context, bot(client), cx + offset - 40, cy - 66, cx + offset + 40, cy + 58, 54, false);
		}

		for (int i = 0; i < 2; i++) {
			boolean target = i == 1;
			int px = cx + (target ? offset : -offset);
			context.pose().pushMatrix();
			context.pose().translate(px, cy - 4);
			context.pose().scale(2.0F, 2.0F);
			boolean colored = target && module.recolor.on();
			if (module.custom.on()) {
				// Gdy włączony jest własny celownik, podgląd pokazuje jego, nie vanillowy plus.
				CustomCrosshairRenderer.drawPreview(context, module.grid(target).get(), -7.5F, -7.5F, 1.0F);
			} else {
				context.blitSprite(colored ? pl.kerf.project.render.Pipelines.GUI_TEXTURED : pl.kerf.project.render.Pipelines.CROSSHAIR, CROSSHAIR, -8, -8, 15, 15, colored ? module.color.argb() : 0xFFFFFFFF);
			}

			context.pose().popMatrix();
			//? if <26.1.2 {
			context.drawCenteredString(client.font, target ? Lang.t("Na celu") : Lang.t("Bez celu"), px, cy + (scene ? 62 : 30), scene ? 0xFFFFFFFF : 0xFFD0D0D8);
			//?} else {
			/*context.centeredText(client.font, target ? Lang.t("Na celu") : Lang.t("Bez celu"), px, cy + (scene ? 62 : 30), scene ? 0xFFFFFFFF : 0xFFD0D0D8);
			*///?}
		}
	}

	/** Wynik kalkulatora na żywo: obrażenia ciosu w sercach i liczba ciosów do zabicia. */
	private static void damageCalc(GuiGraphics context, Minecraft client, int cx, int cy) {
		var calc = Modules.DAMAGE_CALC;
		float hit = calc.hit();
		int hits = calc.hitsToKill();
		String damage = String.format(java.util.Locale.ROOT, "%.2f", hit / 2.0F);
		int dw = client.font.width(damage) * 2;
		context.pose().pushMatrix();
		context.pose().translate(cx - (dw + 13) / 2.0F, cy - 20);
		context.pose().scale(2.0F, 2.0F);
		context.drawString(client.font, damage, 0, 0, 0xFFF0F1F5, true);
		context.pose().popMatrix();
		context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, net.minecraft.resources.Identifier.withDefaultNamespace("hud/heart/full"),
			cx - (dw + 13) / 2 + dw + 4, cy - 17, 9, 9);
		String kill = hits < 0 ? Lang.t("Nie zabijesz: leczy się szybciej") : hits + Lang.t(hits == 1 ? " cios" : hits < 5 ? " ciosy" : " ciosów") + Lang.t(" do zabicia");
		int killColor = hits < 0 ? 0xFFE5675F : 0xFF6CC98E;
		//? if <26.1.2 {
		context.drawCenteredString(client.font, kill, cx, cy + 2, killColor);
		//?} else {
		/*context.centeredText(client.font, kill, cx, cy + 2, killColor);
		*///?}
		if (hits > 0) {
			float seconds = (hits - 1) * calc.interval() / 20.0F;
			//? if <26.1.2 {
			context.drawCenteredString(client.font, String.format(java.util.Locale.ROOT, Lang.t("około %.1f s pełnych ciosów"), seconds), cx, cy + 14, 0xFF8C92A0);
			//?} else {
			/*context.centeredText(client.font, String.format(java.util.Locale.ROOT, Lang.t("około %.1f s pełnych ciosów"), seconds), cx, cy + 14, 0xFF8C92A0);
			*///?}
		}
	}

	private static void bigIcon(GuiGraphics context, ItemStack stack, int cx, int cy) {
		context.pose().pushMatrix();
		context.pose().translate(cx - 24, cy - 24);
		context.pose().scale(3.0F, 3.0F);
		//? if <26.1.2 {
		context.renderItem(stack, 0, 0);
		//?} else {
		/*context.item(stack, 0, 0);
		*///?}
		context.pose().popMatrix();
	}

	private static void nametag(GuiGraphics context, Minecraft client, Component text, int cx, int y, int background) {
		int w = client.font.width(text);
		context.fill(cx - w / 2 - 1, y - 1, cx + w / 2 + 1, y + 9, background);
		context.drawString(client.font, text, cx - w / 2, y, 0xFFFFFFFF, false);
	}
}
