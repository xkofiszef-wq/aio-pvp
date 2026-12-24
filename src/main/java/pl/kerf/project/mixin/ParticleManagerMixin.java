package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.OwnParticles;

@Mixin(ParticleEngine.class)
public class ParticleManagerMixin {
	@Inject(
		method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true
	)
	private void aio$hideParticles(
		ParticleOptions parameters, double x, double y, double z, double velocityX, double velocityY, double velocityZ, CallbackInfoReturnable<Particle> cir
	) {
		if (OwnParticles.splashing) {
			cir.setReturnValue(null);
			return;
		}

		ParticleType<?> type = parameters.getType();
		if (Modules.NO_EXPLOSION_PARTICLES.on() && (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER)) {
			cir.setReturnValue(null);
			return;
		}

		if (Modules.ELDER_GUARDIAN.on() && type == ParticleTypes.ELDER_GUARDIAN) {
			cir.setReturnValue(null);
			return;
		}

		if (Modules.HIDE.active(Modules.HIDE.lavaParticles) && (type == ParticleTypes.LAVA || type == ParticleTypes.DRIPPING_LAVA || type == ParticleTypes.FALLING_LAVA || type == ParticleTypes.LANDING_LAVA)) {
			cir.setReturnValue(null);
			return;
		}

		Modules.PotionParticles potions = Modules.NO_POTION_PARTICLES;
		if (!potions.on()) {
			return;
		}

		if (type == ParticleTypes.ENTITY_EFFECT) {
			if (!potions.ownOnly.on() || aio$nearOwnPlayer(x, y, z)) {
				cir.setReturnValue(null);
			}
		} else if (potions.splash.on() && (type == ParticleTypes.EFFECT || type == ParticleTypes.INSTANT_EFFECT)) {
			cir.setReturnValue(null);
		}
	}

	/** Clear View: the cloud of our own totem (the enemy's one stays). */
	@Inject(method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V", at = @At("HEAD"), cancellable = true)
	private void aio$ownTotem(net.minecraft.world.entity.Entity entity, ParticleOptions parameters, int age, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (parameters.getType() == ParticleTypes.TOTEM_OF_UNDYING && OwnParticles.hidden(entity)) {
			ci.cancel();
		}
	}

	/** Cząsteczki efektów powstają wewnątrz hitboxa encji, więc "własne" to te w hitboxie gracza. */
	private static boolean aio$nearOwnPlayer(double x, double y, double z) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return false;
		}

		// Bez tworzenia nowego Box przy każdej cząsteczce (to samo co getBoundingBox().expand(0.3).contains).
		net.minecraft.world.phys.AABB box = player.getBoundingBox();
		return x >= box.minX - 0.3 && x < box.maxX + 0.3 && y >= box.minY - 0.3 && y < box.maxY + 0.3 && z >= box.minZ - 0.3 && z < box.maxZ + 0.3;
	}
}
