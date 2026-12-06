package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import pl.kerf.project.config.Setting;

/** Clear Glass: szkło przestaje się rysować (widzisz przez nie bez smug i odbić). Kolizje zostają. */
public final class ClearGlass extends Module {
	public final Setting.Bool panes = this.add(new Setting.Bool("panes", "Także szyby (panes)", true));
	public final Setting.Bool colored = this.add(new Setting.Bool("colored", "Także kolorowe i przyciemnione szkło", false));
	private int applied = -1;

	ClearGlass() {
		super("clear_glass", "Clear Glass", "Szkło jest niewidoczne, widzisz przez nie jak przez powietrze. Nadal blokuje ruch.", Category.VISUALS, false);
		this.preview = false;
	}

	public boolean hides(BlockState state) {
		if (!this.on()) {
			return false;
		}

		if (state.is(Blocks.GLASS) || this.panes.on() && state.is(Blocks.GLASS_PANE)) {
			return true;
		}

		return this.colored.on() && (state.is(Blocks.TINTED_GLASS) || state.getBlock() instanceof StainedGlassBlock
			|| this.panes.on() && state.getBlock() instanceof StainedGlassPaneBlock);
	}

	/** Raz na tick: przy zmianie opcji przebudowuje bryły świata. */
	public void tick(Minecraft client) {
		int now = (this.on() ? 1 : 0) | (this.panes.on() ? 2 : 0) | (this.colored.on() ? 4 : 0);
		if (now != this.applied) {
			boolean first = this.applied < 0;
			this.applied = now;
			if (!first && client.levelRenderer != null && client.level != null) {
				//? if <26.2 {
				client.levelRenderer.allChanged();
				//?} else {
				/*client.levelExtractor.allChanged();
				*///?}
			}
		}
	}
}
