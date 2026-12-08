package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

/** Obrys po stronie klienta: pociski shulkera (Highlight Shulker Projectiles) i Item Tracker (itemy na ziemi i ci, co je trzymają). */
@Mixin(Entity.class)
public class EntityGlowMixin {
	@ModifyReturnValue(method = "isCurrentlyGlowing", at = @At("RETURN"))
	private boolean aio$shulkerGlow(boolean glowing) {
		if (glowing || Modules.ITEM_TRACKER.glowColor((Entity) (Object) this) >= 0) {
			return true;
		}

		return Modules.SHULKER_GLOW.on() && (Object) this instanceof ShulkerBullet;
	}

	@ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
	private int aio$shulkerColor(int color) {
		int tracked = Modules.ITEM_TRACKER.glowColor((Entity) (Object) this);
		if (tracked >= 0) {
			return tracked;
		}

		return Modules.SHULKER_GLOW.on() && (Object) this instanceof ShulkerBullet ? Modules.SHULKER_GLOW.color.argb() & 0xFFFFFF : color;
	}
}
