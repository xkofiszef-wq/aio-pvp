package pl.kerf.project.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** WAILA: how far the block you are breaking is (0..1). */
@Mixin(MultiPlayerGameMode.class)
public interface BreakProgressAccessor {
	@Accessor("destroyProgress")
	float aio$destroyProgress();

	@Accessor("destroyBlockPos")
	BlockPos aio$destroyPos();
}
