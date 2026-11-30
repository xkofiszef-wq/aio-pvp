package pl.kerf.project.module;

import pl.kerf.project.config.Setting;

/** Moduły wyglądu świata: kolory, mgła, pora dnia i pogoda (wszystko tylko u ciebie, serwer nic nie wie). */
public final class WorldLook {
	private WorldLook() {
	}

	public static final class WorldColor extends Module {
		public final Setting.Num saturation = this.add(new Setting.Num("saturation", "Nasycenie", 140, 0, 200, 5, "%"));

		WorldColor() {
			super("world_color", "World Color", "Nasycenie kolorów świata: 0% to czarno-biały obraz, 100% vanilla, wyżej żywsze kolory.", Category.VISUALS, false);
		}
	}

	public static final class Fog extends Module {
		public final Setting.Bool edge = this.add(new Setting.Bool("edge", "Bez mgły na granicy renderu", true));
		public final Setting.Num environment = this.add(new Setting.Num("environment", "Odsunięcie mgły (nether, end, deszcz)", 200, 100, 400, 25, "%"));

		Fog() {
			super("fog", "Fog Customizer", "Usuwa mgłę na końcu zasięgu renderu i odsuwa mgłę w netherze, endzie i w deszczu. Ślepoty nie rusza.", Category.VISUALS, false);
		}
	}

	public static final class TimeWeather extends Module {
		public final Setting.Bool time = this.add(new Setting.Bool("time", "Własna pora dnia", true));
		public final Setting.Num hour = this.add(new Setting.Num("hour", "Godzina", 12, 0, 23, 1, ":00"));
		public final Setting.Mode weather = this.add(new Setting.Mode("weather", "Pogoda", 1, "Bez zmian", "Bezchmurnie", "Deszcz", "Burza"));

		TimeWeather() {
			super("time_weather", "Time & Weather", "Stała pora dnia i pogoda tylko u ciebie, np. zawsze południe bez deszczu.", Category.VISUALS, false);
		}

		/** Godzina na ticki dnia (0 ticków = 6:00). */
		public long dayTicks() {
			return Math.floorMod(Math.round((this.hour.get() - 6.0) * 1000.0), 24000L);
		}
	}

	public static final class LightOverlay extends Module {
		public final Setting.Num radius = this.add(new Setting.Num("radius", "Zasięg", 16, 4, 32, 1, " bl"));
		public final Setting.Bool night = this.add(new Setting.Bool("night", "Także miejsca groźne tylko w nocy", true));

		LightOverlay() {
			super("light_overlay", "Light Overlay", "Czerwony krzyżyk tam, gdzie mogą się zrespić moby (światło bloków 0); żółty, gdy tylko w nocy.", Category.VISUALS, false);
		}
	}
}
