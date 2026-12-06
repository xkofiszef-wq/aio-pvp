package pl.kerf.project.module;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import pl.kerf.project.mixin.KeyMappingAccessor;

/**
 * Inventory Move: z otwartym ekwipunkiem (albo skrzynią) dalej chodzisz klawiszami ruchu, skaczesz i sprintujesz.
 * Zabroniony na części serwerów (anty-cheat widzi ruch przy otwartym oknie), więc to {@link RiskyModule}.
 */
public final class InventoryMove extends RiskyModule {
	//? if <26.3 {
	private static final InputConstants.Type KEYBOARD_TYPE = InputConstants.Type.KEYSYM;
	//?} else {
	/*private static final InputConstants.Type KEYBOARD_TYPE = InputConstants.Type.KEYBOARD;
	*///?}

	InventoryMove() {
		super("inventory_move", "Inventory Move", "Chodzisz i skaczesz z otwartym ekwipunkiem. Na części serwerów zabronione: blokuje się do restartu gry.",
			Category.MISC, "Ten moduł pozwala się ruszać z otwartym ekwipunkiem.");
	}

	/** Co tick: w oknie kontenera kopiuje stan fizycznych klawiszy ruchu do przycisków gry (okno je normalnie zeruje). */
	public void tick(Minecraft client) {
		if (!this.on() || client.player == null) {
			return;
		}

		//? if <26.2 {
		var screen = client.screen;
		//?} else {
		/*var screen = client.gui.screen();
		*///?}
		if (!(screen instanceof AbstractContainerScreen<?>)) {
			return;
		}

		// Pole tekstowe w oknie (wyszukiwarka): litery trafiają do niego, a nie w ruch.
		if (screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox) {
			return;
		}

		var options = client.options;
		for (KeyMapping mapping : new KeyMapping[] {options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump, options.keySprint}) {
			InputConstants.Key key = ((KeyMappingAccessor) mapping).aio$key();
			if (key.getType() == KEYBOARD_TYPE) {
				mapping.setDown(isDown(client, key.getValue()));
			}
		}
	}

	private static boolean isDown(Minecraft client, int code) {
		//? if <26.3 {
		return InputConstants.isKeyDown(client.getWindow(), code);
		//?} else {
		/*return InputConstants.isKeyDown(code);
		*///?}
	}
}
