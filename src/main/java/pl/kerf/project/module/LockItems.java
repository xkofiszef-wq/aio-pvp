package pl.kerf.project.module;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;

/**
 * Lock Items: zaznaczone przedmioty w ekwipunku nie dadzą się wyrzucić (Q, Ctrl+Q, przeciągnięcie poza okno).
 * Blokada może iść za slotem albo za rodzajem przedmiotu; zaznaczasz klawiszem, najeżdżając na slot w ekwipunku.
 */
public final class LockItems extends Module {
	/** Klawisz zaznaczania (Opcje -> Sterowanie); ustawia go ModuleKeys. */
	public static KeyMapping key;
	public static final int MODE_SLOT = 0;
	public static final int MODE_ITEM = 1;
	public final Setting.Mode mode = this.add(new Setting.Mode("mode", "Blokada", MODE_SLOT, "Slot", "Przedmiot"));
	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor ramki", 0xFFFF5555, false));
	/** Numery zablokowanych slotów ekwipunku gracza (po przecinku). Ukryte, zapisywane w configu. */
	private final Setting.Str slots = this.add(new Setting.Str("slots", "Zablokowane sloty", "")).hide();
	/** Id zablokowanych przedmiotów (po przecinku). */
	private final Setting.Str items = this.add(new Setting.Str("items", "Zablokowane przedmioty", "")).hide();
	/** Stos na kursorze został podniesiony z zablokowanego slotu: nie wolno go wyrzucić poza okno. */
	private boolean carriedLocked;

	LockItems() {
		super("lock_items", "Lock Items", "Zaznaczone przedmioty w ekwipunku nie dają się wyrzucić. Najedź na slot i naciśnij klawisz (Opcje, Sterowanie).", Category.ITEMS, false);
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
		return slot.container instanceof Inventory && this.locked(slot.getContainerSlot(), slot.getItem());
	}

	/** Zaznacza albo odznacza slot (w trybie przedmiotu: rodzaj przedmiotu w nim). Zwraca, czy coś się zmieniło. */
	public boolean toggle(Slot slot) {
		if (!this.on() || !(slot.container instanceof Inventory)) {
			return false;
		}

		Setting.Str target = this.mode.is(MODE_SLOT) ? this.slots : this.items;
		String entry;
		if (this.mode.is(MODE_SLOT)) {
			entry = String.valueOf(slot.getContainerSlot());
		} else if (slot.getItem().isEmpty()) {
			return false;
		} else {
			entry = id(slot.getItem());
		}

		Set<String> set = parse(target.get());
		if (!set.remove(entry)) {
			set.add(entry);
		}

		target.set(String.join(",", set));
		ConfigManager.save();
		return true;
	}

	/**
	 * Kliknięcie w oknie ekwipunku: true = anuluj. Blokuje wyrzucenie zablokowanego slotu (Q w oknie)
	 * i upuszczenie poza okno stosu, który podniesiono z zablokowanego slotu.
	 */
	public boolean guardClick(Player player, int slotNum, boolean throwClick, boolean pickupClick, boolean moveClick) {
		if (!this.on()) {
			return false;
		}

		AbstractContainerMenu menu = player.containerMenu;
		if (slotNum == -999) {
			ItemStack carried = menu.getCarried();
			return !carried.isEmpty() && (this.carriedLocked || this.mode.is(MODE_ITEM) && parse(this.items.get()).contains(id(carried)));
		}

		if (slotNum < 0 || slotNum >= menu.slots.size()) {
			return false;
		}

		Slot slot = menu.slots.get(slotNum);
		boolean locked = this.locked(slot);
		// Shift-klik i zamiana klawiszem cyfry też wyciągają przedmiot z zablokowanego slotu (np. do skrzyni).
		if (throwClick || moveClick) {
			return locked;
		}

		if (pickupClick && locked && menu.getCarried().isEmpty()) {
			this.carriedLocked = true;
		}

		return false;
	}

	/** Q albo Ctrl+Q na hotbarze: true = anuluj, gdy trzymany slot jest zablokowany. */
	public boolean guardDrop(Player player) {
		Inventory inventory = player.getInventory();
		return this.locked(inventory.getSelectedSlot(), inventory.getSelectedItem());
	}

	public void tick(Minecraft client) {
		if (client.player != null && client.player.containerMenu.getCarried().isEmpty()) {
			this.carriedLocked = false;
		}
	}
}
