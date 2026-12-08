package pl.kerf.project.mixin;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Enemy Info: lista cząsteczek efektów, którą serwer synchronizuje dla każdej żywej encji (z niej vanilla rysuje "bąbelki"). */
@Mixin(LivingEntity.class)
public interface LivingEntityEffectsAccessor {
	@Accessor("DATA_EFFECT_PARTICLES")
	static EntityDataAccessor<List<ParticleOptions>> aio$effectParticles() {
		throw new AssertionError();
	}
}
