package pl.kerf.project.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Licznik przerwy między skokami (vanilla: 10 ticków po każdym skoku), używany przez No Jump Delay. */
@Mixin(LivingEntity.class)
public interface LivingEntityJumpAccessor {
	@Accessor("noJumpDelay")
	void aio$setNoJumpDelay(int delay);
}
