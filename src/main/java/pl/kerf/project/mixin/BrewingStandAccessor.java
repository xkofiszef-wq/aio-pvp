package pl.kerf.project.mixin;

import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Jade: brew time and fuel of a brewing stand (private fields, read from the server in singleplayer). */
@Mixin(BrewingStandBlockEntity.class)
public interface BrewingStandAccessor {
	@Accessor("brewTime")
	int aio$brewTime();

	@Accessor("fuel")
	int aio$fuel();

	//? if >=26.3 {
	/*@Accessor("totalBrewTime")
	int aio$totalBrewTime();
	*///?}
}
