package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Picks a block or an item as the icon of a waypoint: what you carry on top, everything in the game below, with a search. */
public class WaypointItemScreen extends BlockExcludeScreen {
	private final String chosen;
	private final Consumer<String> onPick;
	private final List<Block> carried = new ArrayList<>();

	public WaypointItemScreen(Screen parent, String chosen, Consumer<String> onPick) {
		super(parent, "Ikona waypointu", false);
		this.chosen = chosen;
		this.onPick = onPick;
		if (Minecraft.getInstance().player == null) {
			return;
		}

		Inventory inventory = Minecraft.getInstance().player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			Block block = stack.isEmpty() ? null : this.block(stack.getItem());
			if (block != null && !this.carried.contains(block)) {
				this.carried.add(block);
			}
		}
	}

	@Override
	protected String[] texts() {
		return new String[] {"Blok albo item na znaczniku", "Masz przy sobie", "Pusto: nic nie masz przy sobie.", "Wszystkie bloki i itemy",
			"Najedź na kwadracik, żeby zobaczyć nazwę. Klik wybiera ikonę."};
	}

	@Override
	protected List<Block> first() {
		return this.carried;
	}

	@Override
	protected boolean chosen(Block block) {
		return block.id().equals(this.chosen);
	}

	@Override
	protected void pick(Block block) {
		this.onPick.accept(block.id());
		this.onClose();
	}
}
