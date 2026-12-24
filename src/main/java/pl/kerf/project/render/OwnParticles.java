package pl.kerf.project.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.phys.AABB;
import pl.kerf.project.module.Modules;

/** Clear View: particles made by the player (food, effects, totem, thrown potions) are not added; those of others stay. */
public final class OwnParticles {
	/** How far from the broken bottle its entity can still be: it is drawn a few ticks behind or ahead of the server. */
	private static final double SEARCH = 6.0;
	/** True while the game draws the splash of our own bottle; ParticleEngine then adds nothing. */
	public static boolean splashing;

	private OwnParticles() {
	}

	public static boolean hidden(Entity entity) {
		return Modules.CLEAR_VIEW.on() && Modules.CLEAR_VIEW.ownParticles.on() && entity == Minecraft.getInstance().player;
	}

	/** The splash event has only a place, so the owner comes from the closest thrown bottle, which is removed just after the event. */
	public static boolean ownSplash(BlockPos pos) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null || !hidden(client.player)) {
			return false;
		}

		ThrowableItemProjectile closest = null;
		double best = Double.MAX_VALUE;
		for (ThrowableItemProjectile bottle : client.level.getEntitiesOfClass(ThrowableItemProjectile.class, new AABB(pos).inflate(SEARCH))) {
			double distance = bottle.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (distance < best) {
				best = distance;
				closest = bottle;
			}
		}

		return closest != null && closest.getOwner() == client.player;
	}
}
