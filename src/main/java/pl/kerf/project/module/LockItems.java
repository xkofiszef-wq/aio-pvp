package pl.kerf.project.module;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;
import pl.kerf.project.mixin.SlotWrapperAccessor;

/**
 * Lock Items: zaznaczone przedmioty w ekwipunku nie dadzą się wyrzucić (Q, Ctrl+Q, przeciągnięcie poza okno) ani przenieść.
 * Blokada może iść za slotem albo za rodzajem przedmiotu; zaznaczasz klawiszem, najeżdżając na slot w ekwipunku.
 */
public final class LockItems extends Module {
	/** Klawisz zaznaczania (Opcje -> Sterowanie); ustawia go ModuleKeys. */
	public static KeyMapping key;
	public static final int MODE_SLOT = 0;
	public static final int MODE_ITEM = 1;
	public final Setting.Mode mode = this.add(new Setting.Mode("mode", "Blokada", MODE_SLOT, "Slot", "Przedmiot"));
	/** Off: a locked item only cannot be thrown out or moved with Shift or a number key. */
	public final Setting.Bool move = this.add(new Setting.Bool("block_move", "Blokuj też przenoszenie", true));
	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor ramki", 0xFFFF5555, false));
	/** Numery zablokowanych slotów ekwipunku gracza (po przecinku). Ukryte, zapisywane w configu. */
	private final Setting.Str slots = this.add(new Setting.Str("slots", "Zablokowane sloty", "")).hide();
	/** Id zablokowanych przedmiotów (po przecinku). */
	private final Setting.Str items = this.add(new Setting.Str("items", "Zablokowane przedmioty", "")).hide();
	/** Stos na kursorze został podniesiony z zablokowanego slotu: nie wolno go wyrzucić poza okno. */
	private boolean carriedLocked;

	LockItems() {
		super("lock_items", "Lock Items", "Zablokowanych przedmiotów nie wyrzucisz ani nie przeniesiesz. Najedź na slot w ekwipunku i naciśnij klawisz blokady (ustawisz go poniżej), a bez otwartego okna zablokujesz przedmiot w ręce.", Category.ITEMS, false);
		this.preview = false;
	}

	private static Set<String> parse(String text) {
		Set<String> set = new LinkedHashSet<>();
		for (String part : text.split(",")) {
			if (!part.isBlank()) {
				set.add(part.strip());
			}
		}

		return set;
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** Czy ten stos w tym slocie ekwipunku gracza jest chroniony (według wybranego trybu). */
	public boolean locked(int inventoryIndex, ItemStack stack) {
		if (!this.on() || stack.isEmpty()) {
			return false;
		}

		return this.mode.is(MODE_SLOT)
			? parse(this.slots.get()).contains(String.valueOf(inventoryIndex))
			: parse(this.items.get()).contains(id(stack));
	}

	/** Czy slot okna należy do ekwipunku gracza i jest zablokowany (do ramki i do blokowania). */
	public boolean locked(Slot slot) {
		return slot.container instanceof Inventory && this.locked(index(slot), slot.getItem());
	}

	/** Slot number in the player inventory. The creative inventory wraps the real slots and numbers them in its own way. */
	private static int index(Slot slot) {
		return slot instanceof SlotWrapperAccessor wrapper ? wrapper.aio$target().getContainerSlot() : slot.getContainerSlot();
	}

	/** Locks or unlocks a slot (in the item mode: the kind of item in it). Returns whether anything changed. */
	public boolean toggle(Slot slot) {
		return slot.container instanceof Inventory && this.toggle(index(slot), slot.getItem());
	}

	private boolean toggle(int inventoryIndex, ItemStack stack) {
		if (!this.on() || stack.isEmpty() && this.mode.is(MODE_ITEM)) {
			return false;
		}

		Setting.Str target = this.mode.is(MODE_SLOT) ? this.slots : this.items;
		String entry = this.mode.is(MODE_SLOT) ? String.valueOf(inventoryIndex) : id(stack);
		Set<String> set = parse(target.get());
		boolean added = !set.remove(entry);
		if (added) {
			set.add(entry);
		}

		target.set(String.join(",", set));
		ConfigManager.save();
		sound(SoundEvents.UI_BUTTON_CLICK.value(), added ? 1.2F : 0.8F);
		return true;
	}

	/** Click in a container window by its slot number (-999 = outside the window): true = cancel it. */
	public boolean guardClick(Player player, int slotNum, int button, String type) {
		AbstractContainerMenu menu = player.containerMenu;
		return this.guardClick(player, menu, slotNum >= 0 && slotNum < menu.slots.size() ? menu.slots.get(slotNum) : null, slotNum == -999, button, type);
	}

	/**
	 * Click in a container window: true = cancel it. A locked item cannot be thrown out, and with "Block moving too"
	 * it also stays in its slot. type is the name of the vanilla click type (its class has another name since 26.1).
	 */
	public boolean guardClick(Player player, AbstractContainerMenu menu, Slot slot, boolean outside, int button, String type) {
		if (!this.on()) {
			return false;
		}

		ItemStack carried = menu.getCarried();
		if (slot == null) {
			return outside && !type.equals("QUICK_CRAFT") && !carried.isEmpty()
				&& this.blocked(this.carriedLocked || this.mode.is(MODE_ITEM) && parse(this.items.get()).contains(id(carried)));
		}

		boolean locked = this.locked(slot);
		return this.blocked(switch (type) {
			case "THROW", "QUICK_MOVE" -> locked;
			// The number keys and F take the item from the hotbar or the off hand and put it under the cursor.
			case "SWAP" -> locked || this.locked(button, player.getInventory().getItem(button));
			case "PICKUP" -> {
				if (!locked) {
					yield false;
				}

				if (this.move.on()) {
					// Adding more of the same item to the slot is fine.
					yield carried.isEmpty() || !ItemStack.isSameItemSameComponents(carried, slot.getItem());
				}

				this.carriedLocked |= carried.isEmpty();
				yield false;
			}
			// A double click collects the same items from all slots, also from the locked ones.
			case "PICKUP_ALL" -> this.move.on() && menu.slots.stream().anyMatch(other -> this.locked(other) && ItemStack.isSameItemSameComponents(carried, other.getItem()));
			default -> false;
		});
	}

	/** Q albo Ctrl+Q na hotbarze: true = anuluj, gdy trzymany slot jest zablokowany. */
	public boolean guardDrop(Player player) {
		Inventory inventory = player.getInventory();
		return this.blocked(this.locked(inventory.getSelectedSlot(), inventory.getSelectedItem()));
	}

	/** A stopped click or drop makes a dull sound, so you know that the lock did it and not lag. */
	private boolean blocked(boolean blocked) {
		if (blocked) {
			sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
		}

		return blocked;
	}

	private static void sound(SoundEvent sound, float pitch) {
		Minecraft.getInstance().getSoundManager().play(pl.kerf.project.render.Compat.forUI(sound, pitch));
	}

	public void tick(Minecraft client) {
		if (client.player == null) {
			return;
		}

		if (client.player.containerMenu.getCarried().isEmpty()) {
			this.carriedLocked = false;
		}

		// Without an open window the key locks the held item. On a key shared with another action (vanilla has Advancements on L) it does not.
		while (key != null && key.consumeClick()) {
			Inventory inventory = client.player.getInventory();
			if (this.on() && !key.same(client.options.keyAdvancements)) {
				this.toggle(inventory.getSelectedSlot(), inventory.getSelectedItem());
			}
		}
	}
}
