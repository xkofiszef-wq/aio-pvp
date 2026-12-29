package pl.kerf.project.screen;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import pl.kerf.project.Lang;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.mixin.ContainerScreenAccessor;
import pl.kerf.project.module.Modules;

/**
 * Dodatki do okien: wyszukiwarka w ekwipunku i skrzyniach, podgląd shulkera i Auto Reconnect na ekranie rozłączenia.
 * Wszystko po stronie klienta, przez zdarzenia ekranów Fabric API (mixin tylko do odczytu pól okna).
 */
public final class ScreenExtras {
	private static final Map<Screen, EditBox> SEARCH = new WeakHashMap<>();
	private static String query = "";

	/** Ostatni serwer, na którym byłeś (do ponownego połączenia) i licznik prób pod rząd. */
	private static ServerData lastServer;
	private static int attempts;

	private ScreenExtras() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> container) {
				initContainer(client, container);
			} else if (screen instanceof DisconnectedScreen disconnected) {
				initReconnect(client, disconnected);
			}
		});
		// Zamiast listy przedmiotów w opisie shulkera: krótka podpowiedź, a zawartość widać po przytrzymaniu Alt.
		net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
			Modules.TOOLTIPS.append(stack, type, lines);
			if (Modules.SHULKER_PREVIEW.on() && isShulker(stack)) {
				ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
				if (contents != null && !items(contents).stream().allMatch(ItemStack::isEmpty) && !altDown()) {
					lines.add(Component.literal(Lang.t("Przytrzymaj Alt: zawartość")).withStyle(net.minecraft.ChatFormatting.GRAY));
				}
			}
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			if (client.getCurrentServer() != null) {
				lastServer = client.getCurrentServer();
			}

			attempts = 0;
		});
	}

	// ---------- wyszukiwarka i podgląd shulkera ----------

	private static void initContainer(Minecraft client, AbstractContainerScreen<?> screen) {
		ContainerScreenAccessor accessor = (ContainerScreenAccessor) screen;
		EditBox box = null;
		// Kreatywny ekwipunek ma własne wyszukiwanie, a nasze pole zasłaniałoby jego zakładki.
		if (Modules.INVENTORY_SEARCH.on() && !(screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)) {
			int w = 160;
			int x = accessor.aio$left() + accessor.aio$width() / 2 - w / 2;
			box = new EditBox(client.font, x, Math.max(4, accessor.aio$top() - 24), w, 16, Component.literal(Lang.t("Szukaj")));
			box.setMaxLength(40);
			box.setHint(Component.literal(Lang.t("Szukaj przedmiotów…")).withColor(Theme.slab ? 0x9A9A9A : Theme.TEXT_4 & 0xFFFFFF));
			box.setValue(query);
			box.setResponder(text -> query = text);
			//? if <26.1.2 {
			Screens.getButtons(screen).add(box);
			//?} else {
			/*Screens.getWidgets(screen).add(box);
			*///?}
			SEARCH.put(screen, box);
		}

		final EditBox search = box;
		if (search != null) {
			// Z aktywnym polem klawisze trafiają do niego, a nie do ekwipunku (E zamykałoby okno, cyfry zamieniałyby sloty).
			ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> {
				if (search.isFocused() && event.key() != com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
					search.keyPressed(event);
					return false;
				}

				return true;
			});
		}

		// Chest Quick Move: klik w ikonkę obok okna.
		ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> {
			//? if <26.3 {
			int button = click.button();
			//?} else {
			/*int button = pl.kerf.project.gui.ModuleKeys.button(click.button());
			*///?}
			if (Modules.QUICK_MOVE.on() && pl.kerf.project.module.QuickMove.supported(screen) && button == 0) {
				int action = pl.kerf.project.module.QuickMove.at(accessor.aio$left(), accessor.aio$top(), accessor.aio$width(), click.x(), click.y());
				if (action >= 0) {
					Modules.QUICK_MOVE.start(screen, action);
					client.getSoundManager().play(pl.kerf.project.render.Compat.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
					return false;
				}
			}

			return true;
		});

		// Lock Items: klawisz na slocie ekwipunku zaznacza albo odznacza blokadę wyrzucania.
		ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> {
			if (Modules.LOCK_ITEMS.on() && pl.kerf.project.module.LockItems.key != null && pl.kerf.project.module.LockItems.key.matches(event)
				&& (search == null || !search.isFocused())) {
				Slot hovered = pl.kerf.project.render.Compat.hoveredSlot(accessor);
				if (hovered != null && Modules.LOCK_ITEMS.toggle(hovered)) {
					return false;
				}
			}

			return true;
		});
		//? if <26.1.2 {
		ScreenEvents.afterRender(screen).register(
		//?} else {
		/*ScreenEvents.afterExtract(screen).register(
		*///?}
			//? if <26.4 {
			(current, context, mouseX, mouseY, delta) -> {
			//?} else {
			/*(current, context) -> {
				int mouseX = context.mouseX(), mouseY = context.mouseY(); float delta = context.partialTicks();
			*///?}
			if (Modules.SHULKER_PREVIEW.on() && altDown()) {
				Slot hovered = pl.kerf.project.render.Compat.hoveredSlot(accessor);
				if (hovered != null && hovered.hasItem()) {
					drawShulker(client, context, hovered.getItem(), mouseX, mouseY);
				}
			}
		});
	}

	/** Nakładki na oknie kontenera. Rysowane z mixina na końcu render okna, czyli pod odroczonym tooltipem (afterRender Fabrica jest już nad nim). */
	public static void overlay(Minecraft client, AbstractContainerScreen<?> screen, GuiGraphics context, int mouseX, int mouseY) {
		ContainerScreenAccessor accessor = (ContainerScreenAccessor) screen;
		EditBox search = SEARCH.get(screen);
		// Hotbar Layout: sloty hotbara i drugiej ręki z innym itemem niż w zapisanym układzie.
		if (Modules.HOTBAR_GUARD.on() && Modules.HOTBAR_GUARD.inventory.on() && client.player != null) {
			for (Slot slot : screen.getMenu().slots) {
				int index = slot.getContainerSlot();
				if (slot.container == client.player.getInventory() && (index < 9 || index == 40)) {
					var expected = Modules.HOTBAR_GUARD.wrong(client, client.player, index == 40 ? pl.kerf.project.module.HotbarGuard.OFFHAND : index);
					if (expected != null) {
						Modules.HOTBAR_GUARD.mark(context, expected, accessor.aio$left() + slot.x, accessor.aio$top() + slot.y);
					}
				}
			}
		}

		if (Modules.QUICK_MOVE.on() && pl.kerf.project.module.QuickMove.supported(screen)) {
			Modules.QUICK_MOVE.render(context, accessor.aio$left(), accessor.aio$top(), accessor.aio$width(), mouseX, mouseY);
		}

		if (Modules.ENCHANT_PREVIEW.on() && screen.getMenu() instanceof net.minecraft.world.inventory.EnchantmentMenu enchant) {
			Modules.ENCHANT_PREVIEW.render(client, context, enchant, accessor.aio$left(), accessor.aio$top(), accessor.aio$width());
		}

		if (Modules.LOCK_ITEMS.on()) {
			for (Slot slot : screen.getMenu().slots) {
				if (Modules.LOCK_ITEMS.locked(slot)) {
					Draw.outlineExact(context, accessor.aio$left() + slot.x - 1, accessor.aio$top() + slot.y - 1, 18, 18, 0, Modules.LOCK_ITEMS.color.argb());
				}
			}
		}

		if (search != null && !query.isBlank()) {
			highlight(context, screen, accessor);
		}

		// Item Tracker: itemy z listy dostają ramkę i delikatne tło w kolorze swojego wpisu.
		if (Modules.ITEM_TRACKER.on() && Modules.ITEM_TRACKER.containers.on()) {
			for (Slot slot : screen.getMenu().slots) {
				var entry = slot.hasItem() ? Modules.ITEM_TRACKER.match(slot.getItem()) : null;
				if (entry != null) {
					int x = accessor.aio$left() + slot.x;
					int y = accessor.aio$top() + slot.y;
					int rgb = entry.color.rgb();
					context.fill(x, y, x + 16, y + 16, 0x50000000 | rgb);
					Draw.outlineExact(context, x - 1, y - 1, 18, 18, 0, 0xFF000000 | rgb);
				}
			}
		}
	}

	private static void highlight(GuiGraphics context, AbstractContainerScreen<?> screen, ContainerScreenAccessor accessor) {
		String q = query.strip().toLowerCase(Locale.ROOT);
		for (Slot slot : screen.getMenu().slots) {
			if (!slot.hasItem()) {
				continue;
			}

			int x = accessor.aio$left() + slot.x;
			int y = accessor.aio$top() + slot.y;
			if (matches(slot.getItem(), q)) {
				Draw.outlineExact(context, x - 1, y - 1, 18, 18, 0, 0xFFFFD25E);
			} else if (Modules.INVENTORY_SEARCH.dimOthers.on()) {
				context.fill(x, y, x + 16, y + 16, 0xA0000000);
			}
		}
	}

	private static boolean matches(ItemStack stack, String q) {
		if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
			|| net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace('_', ' ').contains(q)) {
			return true;
		}

		if (Modules.INVENTORY_SEARCH.searchInside.on()) {
			ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
			if (contents != null) {
				for (ItemStack inner : items(contents)) {
					if (!inner.isEmpty() && matches(inner, q)) {
						return true;
					}
				}
			}
		}

		return false;
	}

	private static NonNullList<ItemStack> items(ItemContainerContents contents) {
		NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
		contents.copyInto(items);
		return items;
	}

	private static boolean altDown() {
		//? if <26.3 {
		var window = Minecraft.getInstance().getWindow();
		return com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, com.mojang.blaze3d.platform.InputConstants.KEY_LALT)
			|| com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, com.mojang.blaze3d.platform.InputConstants.KEY_RALT);
		//?} else {
		/*return com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LALT)
			|| com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RALT);
		*///?}
	}

	private static boolean isShulker(ItemStack stack) {
		return stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock;
	}

	/** Siatka 9x3 z zawartością shulkera nad kursorem (pod nim, gdy nie ma miejsca). */
	private static void drawShulker(Minecraft client, GuiGraphics context, ItemStack stack, int mouseX, int mouseY) {
		if (!isShulker(stack)) {
			return;
		}

		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (contents == null) {
			return;
		}

		NonNullList<ItemStack> items = items(contents);
		if (items.stream().allMatch(ItemStack::isEmpty)) {
			return;
		}

		int w = 9 * 18 + 8;
		int h = 3 * 18 + 8;
		int x = Math.max(4, Math.min(context.guiWidth() - w - 4, mouseX - w / 2));
		int y = mouseY - h - 14 >= 4 ? mouseY - h - 14 : Math.min(context.guiHeight() - h - 4, mouseY + 20);
		Draw.roundExact(context, x, y, w, h, 4, 0xF2100818);
		Draw.outlineExact(context, x, y, w, h, 4, 0xFF8A4BD0);
		for (int i = 0; i < 27; i++) {
			int sx = x + 4 + i % 9 * 18;
			int sy = y + 4 + i / 9 * 18;
			context.fill(sx, sy, sx + 17, sy + 17, 0x40FFFFFF);
			ItemStack item = items.get(i);
			if (!item.isEmpty()) {
				//? if <26.1.2 {
				context.renderItem(item, sx + 1, sy + 1);
				context.renderItemDecorations(client.font, item, sx + 1, sy + 1);
				//?} else {
				/*context.item(item, sx + 1, sy + 1);
				context.itemDecorations(client.font, item, sx + 1, sy + 1);
				*///?}
			}
		}
	}

	// ---------- Auto Reconnect ----------

	private static void initReconnect(Minecraft client, DisconnectedScreen screen) {
		// After the disconnect no server is current any more, so the rules of the last one count.
		var rules = lastServer == null ? null : pl.kerf.project.module.ServerRules.find(lastServer.ip);
		if (!Modules.AUTO_RECONNECT.on() || lastServer == null || rules != null && rules.off().contains(Modules.AUTO_RECONNECT.id) || attempts >= Modules.AUTO_RECONNECT.attempts.i()) {
			return;
		}

		final long at = System.currentTimeMillis() + Modules.AUTO_RECONNECT.delay.i() * 1000L;
		final boolean[] cancelled = {false};
		final ServerData server = lastServer;
		ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> {
			if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
				cancelled[0] = true;
			}

			return true;
		});
		ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> {
			cancelled[0] = true;
			return true;
		});
		//? if <26.1.2 {
		ScreenEvents.afterRender(screen).register(
		//?} else {
		/*ScreenEvents.afterExtract(screen).register(
		*///?}
			//? if <26.4 {
			(current, context, mouseX, mouseY, delta) -> {
			//?} else {
			/*(current, context) -> {
				int mouseX = context.mouseX(), mouseY = context.mouseY(); float delta = context.partialTicks();
			*///?}
			String text = cancelled[0] ? Lang.t("Auto Reconnect anulowany.")
				: Lang.t("Łączę ponownie za ") + Math.max(0, (at - System.currentTimeMillis() + 999) / 1000) + " s ("
					+ (attempts + 1) + "/" + Modules.AUTO_RECONNECT.attempts.i() + Lang.t("), Esc albo klik anuluje");
			//? if <26.1.2 {
			context.drawCenteredString(client.font, text, context.guiWidth() / 2, 12, cancelled[0] ? 0xFFFF8080 : 0xFFA0F0A0);
			//?} else {
			/*context.centeredText(client.font, text, context.guiWidth() / 2, 12, cancelled[0] ? 0xFFFF8080 : 0xFFA0F0A0);
			*///?}
		});
		ScreenEvents.afterTick(screen).register(current -> {
			//? if <26.2 {
			boolean showing = client.screen == current;
			//?} else {
			/*boolean showing = client.gui.screen() == current;
			*///?}
			if (!cancelled[0] && System.currentTimeMillis() >= at && showing) {
				cancelled[0] = true;
				attempts++;
				ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), client, ServerAddress.parseString(server.ip), server, false, null);
			}
		});
	}
}
