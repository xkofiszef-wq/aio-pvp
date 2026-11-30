package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import pl.kerf.project.config.Setting;
import pl.kerf.project.mixin.AbstractArrowAccessor;

/** Ukrywanie rzeczy, które tylko zasłaniają widok albo zjadają FPS. Każdą włączasz osobno. */
public final class Hide extends Module {
	public final Setting.Bool stuckArrows = this.add(new Setting.Bool("stuck_arrows", "Strzały wbite w graczy", true));
	public final Setting.Bool groundArrows = this.add(new Setting.Bool("ground_arrows", "Strzały w ziemi i ścianach", true));
	public final Setting.Bool deathAnimation = this.add(new Setting.Bool("death_animation", "Animacja śmierci mobów", false));
	public final Setting.Bool entityFire = this.add(new Setting.Bool("entity_fire", "Ogień na innych", false));
	public final Setting.Bool frost = this.add(new Setting.Bool("frost", "Szron na ekranie", true));
	public final Setting.Bool spawner = this.add(new Setting.Bool("spawner", "Mob i cząsteczki w spawnerze", false));
	public final Setting.Bool frameMaps = this.add(new Setting.Bool("frame_maps", "Mapy w ramkach", false));
	public final Setting.Bool lavaParticles = this.add(new Setting.Bool("lava_particles", "Cząsteczki lawy", true));

	Hide() {
		super("hide", "Hide", "Ukrywa strzały, szron, ogień na mobach, mapy w ramkach i inne rozpraszacze.", Category.VISUALS, false);
	}

	public boolean active(Setting.Bool option) {
		return this.on() && option.on();
	}

	/** Czy encji w ogóle nie rysować (strzały w ziemi, umierające moby). */
	public boolean hidden(Entity entity) {
		if (!this.on()) {
			return false;
		}

		if (entity instanceof AbstractArrow arrow && this.groundArrows.on() && ((AbstractArrowAccessor) arrow).aio$isInGround()) {
			return true;
		}

		return entity instanceof LivingEntity living && !(entity instanceof Player) && this.deathAnimation.on() && living.isDeadOrDying()
			&& entity != Minecraft.getInstance().getCameraEntity();
	}
}
