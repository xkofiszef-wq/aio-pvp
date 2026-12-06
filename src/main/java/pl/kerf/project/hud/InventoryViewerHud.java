package pl.kerf.project.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.HudModule;

/** Inventory Viewer: zawartość twojego ekwipunku (3 rzędy, opcjonalnie z hotbarem) na ekranie, bez otwierania okna. */
public final class InventoryViewerHud extends HudModule {
	public final Setting.Mode style = this.add(new Setting.Mode("style", "Wygląd", 1, "Zwykły", "Vanilla GUI", "Resourcepack GUI"));
	public final Setting.Bool hotbar = this.add(new Setting.Bool("hotbar", "Pokaż też hotbar", false));

	public InventoryViewerHud() {
		super("inventory_viewer", "Inventory Viewer", "Ekwipunek na ekranie: 27 slotów (opcjonalnie z hotbarem), żeby nie otwierać okna w trakcie walki.",
			false, 0.0F, 1.0F, 0.0F, 1.0F, 4.0F, -80.0F);
	}

	private boolean vanilla() {
		return !this.style.is(0);
	}

	private int pitch() {
		return this.vanilla() ? VanillaGui.SLOT_PITCH : 18;
	}

	private int rows() {
		return this.hotbar.on() ? 4 : 3;
	}

	@Override
	public int margin() {
		return this.vanilla() ? VanillaGui.SLOT_MARGIN : 0;
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		return 8 * this.pitch() + 16;
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return (this.rows() - 1) * this.pitch() + 16;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		if (client.player == null) {
			return;
		}

		int pitch = this.pitch();
		if (this.vanilla()) {
			for (int r = 0; r < this.rows(); r++) {
				VanillaGui.slots(context, 0, r * pitch, 9, true, this.style.is(2));
			}
		} else {
			context.fill(-2, -2, 8 * pitch + 18, (this.rows() - 1) * pitch + 18, 0x90000000);
		}

		for (int r = 0; r < this.rows(); r++) {
			for (int c = 0; c < 9; c++) {
				// Rzędy 0-2 to slot 9-35 (główny ekwipunek), czwarty rząd to hotbar (0-8).
				int slot = r < 3 ? 9 + r * 9 + c : c;
				ItemStack stack = client.player.getInventory().getItem(slot);
				if (stack.isEmpty()) {
					continue;
				}

				int x = c * pitch;
				int y = r * pitch;
				//? if <26.1.2 {
				context.renderItem(stack, x, y);
				context.renderItemDecorations(client.font, stack, x, y);
				//?} else {
				/*context.item(stack, x, y);
				context.itemDecorations(client.font, stack, x, y);
				*///?}
			}
		}
	}
}
