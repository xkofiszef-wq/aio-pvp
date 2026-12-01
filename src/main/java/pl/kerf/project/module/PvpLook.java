package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
import pl.kerf.project.config.Setting;

/** Wizualne dodatki pod PvP: błyszczące mikstury, czerwony ekran przy niskim HP, wygląd leżących itemów. */
public final class PvpLook {
	private PvpLook() {
	}

	public static final class DamageTint extends Module {
		public final Setting.Num below = this.add(new Setting.Num("below", "Poniżej zdrowia", 8, 1, 20, 1, " HP"));
		public final Setting.Color color = this.add(new Setting.Color("color", "Kolor", 0xC0FF0000, true));

		DamageTint() {
			super("damage_tint", "Damage Tint", "Krawędzie ekranu czerwienieją, gdy masz mało zdrowia: im mniej, tym mocniej.", Category.COMBAT, false);
		}

		/** Siła 0..1 dla obecnego zdrowia gracza. */
		public float strength(Minecraft client) {
			if (!this.on() || client.player == null || client.player.isCreative() || client.player.isSpectator()) {
				return 0.0F;
			}

			float health = client.player.getHealth();
			float limit = this.below.f();
			return health >= limit ? 0.0F : Math.min(1.0F, 1.0F - health / limit + 0.15F);
		}
	}

	public static final class ItemPhysics extends Module {
		public static final int MODE_VANILLA = 0;
		public static final int MODE_STILL = 1;
		public static final int MODE_PHYSICS = 2;
		public static final int MODE_FLAT_2D = 3;
		public final Setting.Mode mode = this.add(new Setting.Mode("mode", "Tryb itemów na ziemi", MODE_PHYSICS,
			"Standard (bujają się)", "Bez bujania i obracania", "Fizyka: leżą na ziemi", "Płaskie 2D, zwrócone do gracza"));
		public final Setting.Num size = this.add(new Setting.Num("size", "Rozmiar leżących itemów", 100, 50, 200, 5, "%"));
		public final Setting.Bool shinyPotions = this.add(new Setting.Bool("shiny_potions", "Błyszczące mikstury", true));

		ItemPhysics() {
			super("item_physics", "Item Physics", "Itemy leżą na ziemi zamiast się kręcić (albo są płaskie 2D), mają własny rozmiar, a mikstury błyszczą.", Category.ITEMS, false);
		}

		public boolean active(Setting.Bool option) {
			return this.on() && option.on();
		}

		/** Czy item ma się nie bujać i nie obracać (każdy tryb poza standardowym). */
		public boolean still() {
			return this.on() && this.mode.get() != MODE_VANILLA;
		}
	}
}
