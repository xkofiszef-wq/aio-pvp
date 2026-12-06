package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import pl.kerf.project.config.Setting;

/** Hide Foliage: trawa, kwiaty i (opcjonalnie) liście przestają się rysować. Kolizje i wygląd serwera się nie zmieniają. */
public final class HideFoliage extends Module {
	public final Setting.Bool grass = this.add(new Setting.Bool("grass", "Trawa, paprocie i krzaki", true));
	public final Setting.Bool flowers = this.add(new Setting.Bool("flowers", "Kwiaty", true));
	public final Setting.Bool leaves = this.add(new Setting.Bool("leaves", "Liście", false));
	/** Ostatni zastosowany zestaw opcji; po zmianie świat trzeba przebudować, żeby bloki zniknęły albo wróciły. */
	private int applied = -1;

	HideFoliage() {
		super("hide_foliage", "Hide Foliage", "Ukrywa trawę, kwiaty i opcjonalnie liście, żeby lepiej widzieć świat.", Category.VISUALS, false);
		this.preview = false;
	}

	public boolean hides(BlockState state) {
		return this.on() && (this.grass.on() && (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
			|| state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH))
			|| this.flowers.on() && state.is(BlockTags.FLOWERS)
			|| this.leaves.on() && state.is(BlockTags.LEAVES));
	}

	/** Raz na tick: przy zmianie opcji przebudowuje bryły świata. */
	public void tick(Minecraft client) {
		int now = (this.on() ? 1 : 0) | (this.grass.on() ? 2 : 0) | (this.flowers.on() ? 4 : 0) | (this.leaves.on() ? 8 : 0);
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
