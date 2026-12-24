package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.render.OwnParticles;

/** Clear View: crumbs of eaten food and broken items, and the bubbles of active effects. */
@Mixin(LivingEntity.class)
public class OwnParticlesMixin {
	@Inject(method = "spawnItemParticles", at = @At("HEAD"), cancellable = true)
	private void aio$ownItem(ItemStack stack, int count, CallbackInfo ci) {
		if (OwnParticles.hidden((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}

	@WrapWithCondition(
		method = "tickEffects",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")
	)
	private boolean aio$ownEffects(Level level, ParticleOptions options, double x, double y, double z, double vx, double vy, double vz) {
		return !OwnParticles.hidden((LivingEntity) (Object) this);
	}
}
