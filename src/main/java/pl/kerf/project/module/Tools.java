package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import pl.kerf.project.config.Setting;

/** Narzędzia: zasięg rysowania encji, timer TNT, rozmycie za ekwipunkiem i automatyczne ponowne łączenie. */
public final class Tools {
	private Tools() {
	}

	public static final class EntityDistance extends Module {
		public final Setting.Num players = this.add(new Setting.Num("players", "Gracze", 128, 8, 128, 4, " bl"));
		public final Setting.Num hostile = this.add(new Setting.Num("hostile", "Wrogie moby", 64, 8, 128, 4, " bl"));
		public final Setting.Num passive = this.add(new Setting.Num("passive", "Pokojowe moby", 48, 8, 128, 4, " bl"));
		public final Setting.Num items = this.add(new Setting.Num("items", "Leżące itemy", 32, 8, 128, 4, " bl"));
		public final Setting.Num other = this.add(new Setting.Num("other", "Reszta (ramki, wózki, strzały)", 64, 8, 128, 4, " bl"));

		EntityDistance() {
			super("entity_distance", "Entity Distance", "Osobny zasięg rysowania dla graczy, mobów i itemów: dalekie encje nie zjadają FPS. 128 = bez limitu.", Category.MISC, false);
		}

		/** Czy encja jest za daleko od kamery dla swojej grupy. */
		public boolean tooFar(Entity entity) {
			if (!this.on()) {
				return false;
			}

			Minecraft client = Minecraft.getInstance();
			Entity camera = client.getCameraEntity();
			if (camera == null || entity == camera || entity == client.player) {
				return false;
			}

			Setting.Num limit = entity instanceof Player ? this.players : entity instanceof Enemy ? this.hostile
				: entity instanceof LivingEntity ? this.passive : entity instanceof ItemEntity ? this.items : this.other;
			double max = limit.get();
			return max < 128.0 && entity.distanceToSqr(camera) > max * max;
		}
	}

	public static final class TntTimer extends Module {
		public final Setting.Bool decimals = this.add(new Setting.Bool("decimals", "Dziesiąte sekundy", true));

		TntTimer() {
			super("tnt_timer", "TNT Timer", "Ile sekund zostało do wybuchu, nad każdym podpalonym TNT.", Category.VISUALS, false);
		}
	}

	public static final class InventoryBlur extends Module {
		InventoryBlur() {
			super("inventory_blur", "Inventory Blur", "Rozmyty świat za ekwipunkiem i skrzynkami. Siłę ustawiasz w Dostępności (Rozmycie tła menu).", Category.VISUALS, false);
		}
	}

	public static final class UnfocusedFps extends Module {
		public final Setting.Num limit = this.add(new Setting.Num("limit", "Limit FPS bez aktywnego okna", 15, 5, 60, 5, " FPS"));

		UnfocusedFps() {
			super("unfocused_fps", "Unfocused FPS Limit", "Gdy okno gry nie jest aktywne (alt-tab), FPS spadają do ustawionego limitu: mniej grzania i prądu, a granie w tle nie zjada GPU.", Category.MISC, false);
		}
	}

	public static final class AutoReconnect extends Module {
		public final Setting.Num delay = this.add(new Setting.Num("delay", "Odczekaj", 5, 1, 30, 1, " s"));

		AutoReconnect() {
			super("auto_reconnect", "Auto Reconnect", "Po rozłączeniu z serwerem przycisk z odliczaniem: po czasie łączy ponownie sam.", Category.MISC, false);
		}
	}
}
