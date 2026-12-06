package pl.kerf.project.render;

import net.minecraft.resources.Identifier;
import pl.kerf.project.module.Modules;

/**
 * Własne kolory serc, głodu i paska XP. Mnożenie koloru przez czerwone serce dałoby czerń, więc przy włączonym module
 * rysujemy szare sprite'y moda (assets/aio_pvp/textures/gui/sprites/hud) i barwimy je wybranym kolorem.
 */
public final class HudColors {
	private static final Identifier HEART_FULL = Identifier.fromNamespaceAndPath("aio_pvp", "hud/heart_full");
	private static final Identifier HEART_HALF = Identifier.fromNamespaceAndPath("aio_pvp", "hud/heart_half");
	private static final Identifier FOOD_FULL = Identifier.fromNamespaceAndPath("aio_pvp", "hud/food_full");
	private static final Identifier FOOD_HALF = Identifier.fromNamespaceAndPath("aio_pvp", "hud/food_half");
	private static final Identifier XP_BAR = Identifier.fromNamespaceAndPath("aio_pvp", "hud/xp_bar");

	private HudColors() {
	}

	/** Sprite moda zamiast serca (pełne/połowa, także hardcore i migające), albo null gdy nie podmieniamy. */
	public static Identifier heart(Identifier vanilla) {
		if (!Modules.CUSTOM_HEALTH.on() || !vanilla.getNamespace().equals("minecraft")) {
			return null;
		}

		return switch (vanilla.getPath()) {
			case "hud/heart/full", "hud/heart/full_blinking", "hud/heart/hardcore_full", "hud/heart/hardcore_full_blinking" -> HEART_FULL;
			case "hud/heart/half", "hud/heart/half_blinking", "hud/heart/hardcore_half", "hud/heart/hardcore_half_blinking" -> HEART_HALF;
			default -> null;
		};
	}

	public static Identifier food(Identifier vanilla) {
		if (!Modules.CUSTOM_HUNGER.on() || !vanilla.getNamespace().equals("minecraft")) {
			return null;
		}

		return switch (vanilla.getPath()) {
			case "hud/food_full" -> FOOD_FULL;
			case "hud/food_half" -> FOOD_HALF;
			default -> null;
		};
	}

	public static Identifier xp(Identifier vanilla) {
		return Modules.CUSTOM_XP.on() && vanilla.getNamespace().equals("minecraft") && vanilla.getPath().equals("hud/experience_bar_progress") ? XP_BAR : null;
	}
}
