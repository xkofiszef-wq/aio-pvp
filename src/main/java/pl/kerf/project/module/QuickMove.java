package pl.kerf.project.module;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;

/**
 * Szybkie przenoszenie przy skrzyniach, beczkach, shulkerach i enderskrzyni: trzy ikonki obok okna (zabierz wszystko,
 * włóż wszystko, dołóż do pasujących). Zwykłe kliknięcia z Shiftem, po kilka na tick, żeby serwer ich nie odrzucał.
 */
public final class QuickMove extends Module {
	public static final int TAKE = 0;
	public static final int PUT = 1;
	public static final int MATCH = 2;
	private static final int SIZE = 18;
	private static final net.minecraft.resources.Identifier BUTTON = net.minecraft.resources.Identifier.withDefaultNamespace("widget/button");
	private static final net.minecraft.resources.Identifier BUTTON_HOVER = net.minecraft.resources.Identifier.withDefaultNamespace("widget/button_highlighted");
	private static final String[][] ICONS = {
		{"...###...", "...###...", "...###...", "#########", ".#######.", "..#####..", "...###...", "....#....", "#########"},
		{"#########", "....#....", "...###...", "..#####..", ".#######.", "#########", "...###...", "...###...", "...###..."},
		{"....#....", "...###...", "..#####..", ".#######.", "...###...", ".........", "#########", ".........", "#########"}
	};
	private static final String[] TIPS = {
		"Zabierz wszystko", "Włóż wszystko (bez hotbara)", "Dołóż do pasujących (bez hotbara)"
	};

	public final Setting.Num speed = this.add(new Setting.Num("speed", "Kliknięć na tick", 2, 1, 6, 1, ""));
	private final Deque<Integer> queue = new ArrayDeque<>();
	private AbstractContainerScreen<?> queued;

	QuickMove() {
		super("quick_move", "Chest Quick Move", "Ikonki obok skrzyni, beczki, shulkera i enderskrzyni: zabierz wszystko, włóż wszystko i dołóż do pasujących stosów.", Category.ITEMS, true);
		this.preview = false;
	}

	public static boolean supported(AbstractContainerScreen<?> screen) {
		AbstractContainerMenu menu = screen.getMenu();
		return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;
	}

	private static boolean playerMain(Slot slot) {
		return slot.container instanceof Inventory && slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36;
	}

	/** Sloty do kliknięcia z Shiftem dla danej akcji. */
	public static java.util.List<Integer> slots(AbstractContainerMenu menu, int action) {
		Set<Item> inside = new HashSet<>();
		for (Slot slot : menu.slots) {
			if (!(slot.container instanceof Inventory) && slot.hasItem()) {
				inside.add(slot.getItem().getItem());
			}
		}

		java.util.List<Integer> list = new java.util.ArrayList<>();
		for (Slot slot : menu.slots) {
			if (!slot.hasItem()) {
				continue;
			}

			boolean take = action == TAKE && !(slot.container instanceof Inventory);
			boolean put = action == PUT && playerMain(slot);
			boolean match = action == MATCH && playerMain(slot) && inside.contains(slot.getItem().getItem());
			if (take || put || match) {
				list.add(slot.index);
			}
		}

		return list;
	}

	public void start(AbstractContainerScreen<?> screen, int action) {
		this.queue.clear();
		this.queue.addAll(slots(screen.getMenu(), action));
		this.queued = screen;
	}

	public boolean busy() {
		return !this.queue.isEmpty();
	}

	public void tick(Minecraft client) {
		if (this.queue.isEmpty()) {
			return;
		}

		//? if <26.2 {
		var screen = client.screen;
		//?} else {
		/*var screen = client.gui.screen();
		*///?}
		if (screen != this.queued || client.player == null || client.gameMode == null) {
			this.queue.clear();
			return;
		}

		AbstractContainerMenu menu = this.queued.getMenu();
		for (int i = 0; i < this.speed.i() && !this.queue.isEmpty(); i++) {
			int index = this.queue.poll();
			if (index < menu.slots.size() && menu.getSlot(index).hasItem()) {
				//? if <26.1.2 {
				client.gameMode.handleInventoryMouseClick(menu.containerId, index, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, client.player);
				//?} else {
				/*client.gameMode.handleContainerInput(menu.containerId, index, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, client.player);
				*///?}
			}
		}
	}

	/** Lewy górny róg przycisku akcji: pionowo z prawej strony okna. */
	public static int[] button(int left, int top, int width, int action) {
		return new int[] {left + width + 4, top + 4 + action * (SIZE + 3)};
	}

	public void render(GuiGraphics context, int left, int top, int width, int mouseX, int mouseY) {
		for (int action = TAKE; action <= MATCH; action++) {
			int[] at = button(left, top, width, action);
			boolean hover = inside(mouseX, mouseY, at);
			context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, hover ? BUTTON_HOVER : BUTTON, at[0], at[1], SIZE, SIZE);
			icon(context, ICONS[action], at[0] + 5, at[1] + 5, hover ? 0xFFFFFFA0 : 0xFFE0E0E0);
			if (hover) {
				//? if <26.4 {
				context.setTooltipForNextFrame(Minecraft.getInstance().font, net.minecraft.network.chat.Component.literal(Lang.t(TIPS[action])), mouseX, mouseY);
				//?} else {
				/*context.setTooltipForNextFrame(net.minecraft.network.chat.Component.literal(Lang.t(TIPS[action])), mouseX, mouseY);
				*///?}
			}
		}
	}

	/** Akcja pod kursorem albo -1. */
	public static int at(int left, int top, int width, double mouseX, double mouseY) {
		for (int action = TAKE; action <= MATCH; action++) {
			if (inside(mouseX, mouseY, button(left, top, width, action))) {
				return action;
			}
		}

		return -1;
	}

	private static boolean inside(double mouseX, double mouseY, int[] at) {
		return mouseX >= at[0] && mouseX < at[0] + SIZE && mouseY >= at[1] && mouseY < at[1] + SIZE;
	}

	private static void icon(GuiGraphics context, String[] mask, int x, int y, int color) {
		for (int row = 0; row < mask.length; row++) {
			for (int col = 0; col < mask[row].length(); col++) {
				if (mask[row].charAt(col) == '#') {
					context.fill(x + col, y + row, x + col + 1, y + row + 1, color);
				}
			}
		}
	}
}
