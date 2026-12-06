package pl.kerf.project.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.module.HudModule;

/** Ekwipunek na ekranie: 9x3 slotów głównego ekwipunku (bez hotbara, ten widać na dole), w stylu vanilla albo na kolorowym tle. */
public final class InventoryViewerHud extends HudModule {
	private static final int SLOT = 18;
	private static final int PAD = 4;
	private static final int COLUMNS = 9;
	private static final int ROWS = 3;
	public static final int STYLE_VANILLA = 0;
	public final Setting.Mode style = this.add(new Setting.Mode("style", "Styl", STYLE_VANILLA, "Vanilla", "Kolorowe tło"));
	public final Setting.Color background = this.add(new Setting.Color("background", "Kolor tła", 0xB0101018, true));
	public final Setting.Bool slotFrames = this.add(new Setting.Bool("slot_frames", "Ramki slotów", true));
	public final Setting.Bool hotbar = this.add(new Setting.Bool("hotbar", "Pokaż też hotbar", false));

	public InventoryViewerHud() {
		super("inventory_viewer", "Inventory Viewer", "Twój ekwipunek na ekranie: styl vanilla albo własny kolor tła.", false, 1.0F, 1.0F, 1.0F, 1.0F, -4.0F, -4.0F);
	}

	private int rows() {
		return this.hotbar.on() ? ROWS + 1 : ROWS;
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		return COLUMNS * SLOT + 2 * PAD;
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return this.rows() * SLOT + 2 * PAD;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		int w = this.width(client, editing);
		int h = this.height(client, editing);
		boolean vanilla = this.style.is(STYLE_VANILLA);
		if (vanilla) {
			// Panel jak okno ekwipunku w vanilla: jasnoszary z ramką w trzech odcieniach.
			context.fill(0, 0, w, h, 0xFF000000);
			context.fill(1, 1, w - 1, h - 1, 0xFFFFFFFF);
			context.fill(2, 2, w - 1, h - 1, 0xFF555555);
			context.fill(2, 2, w - 2, h - 2, 0xFFC6C6C6);
		} else {
			Draw.roundExact(context, 0, 0, w, h, 4, this.background.argb());
		}

		for (int row = 0; row < this.rows(); row++) {
			for (int column = 0; column < COLUMNS; column++) {
				int x = PAD + column * SLOT;
				int y = PAD + row * SLOT;
				if (vanilla && this.slotFrames.on()) {
					context.fill(x, y, x + SLOT, y + SLOT, 0xFF373737);
					context.fill(x + 1, y + 1, x + SLOT, y + SLOT, 0xFFFFFFFF);
					context.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
				} else if (this.slotFrames.on()) {
					context.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x30FFFFFF);
				}

				ItemStack stack = this.stack(client, row, column, editing);
				if (!stack.isEmpty()) {
					//? if <26.1.2 {
					context.renderItem(stack, x + 1, y + 1);
					context.renderItemDecorations(client.font, stack, x + 1, y + 1);
					//?} else {
					/*context.item(stack, x + 1, y + 1);
					context.itemDecorations(client.font, stack, x + 1, y + 1);
					*///?}
				}
			}
		}
	}

	/** Wiersz 0-2 to sloty 9-35 ekwipunku; przy opcji hotbara czwarty wiersz to sloty 0-8. W edytorze, gdy pusto, przykładowe przedmioty. */
	private ItemStack stack(Minecraft client, int row, int column, boolean editing) {
		int index = row < ROWS ? 9 + row * COLUMNS + column : column;
		ItemStack stack = client.player.getInventory().getItem(index);
		if (stack.isEmpty() && editing && row == 0 && column < 5) {
			return new ItemStack(switch (column) {
				case 0 -> Items.DIAMOND;
				case 1 -> Items.GOLDEN_APPLE;
				case 2 -> Items.ENDER_PEARL;
				case 3 -> Items.OAK_LOG;
				default -> Items.COOKED_BEEF;
			}, column == 3 ? 64 : 1);
		}

		return stack;
	}
}
