package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

/** Hide: dym i płomyki wokół spawnera (powstają tylko po stronie klienta). */
@Mixin(BaseSpawner.class)
public class HideSpawnerParticlesMixin {
	@WrapWithCondition(
		method = "clientTick", require = 2,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")
	)
	private boolean aio$particles(net.minecraft.world.level.Level level, net.minecraft.core.particles.ParticleOptions options, double x, double y, double z, double vx, double vy, double vz) {
		return !Modules.HIDE.active(Modules.HIDE.spawner);
	}
}
