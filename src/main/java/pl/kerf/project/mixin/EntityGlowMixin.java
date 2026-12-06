package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

/** Highlight Shulker Projectiles: pocisk shulkera dostaje obrys w wybranym kolorze. */
@Mixin(Entity.class)
public class EntityGlowMixin {
	@ModifyReturnValue(method = "isCurrentlyGlowing", at = @At("RETURN"))
	private boolean aio$shulkerGlow(boolean glowing) {
		return glowing || Modules.SHULKER_GLOW.on() && (Object) this instanceof ShulkerBullet;
	}

	@ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
	private int aio$shulkerColor(int color) {
		return Modules.SHULKER_GLOW.on() && (Object) this instanceof ShulkerBullet ? Modules.SHULKER_GLOW.color.argb() & 0xFFFFFF : color;
	}
}
