package pl.kerf.project.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import pl.kerf.project.AioPvp;
import pl.kerf.project.module.Modules;

/**
 * Gładka czcionka menu (Poppins, jak w OneClient): gdy otwarte jest menu moda, domyślna czcionka gry podmienia się
 * na Poppins (FontMixin), więc każdy napis w menu, także w polach tekstowych, jest cienki i gładki. Na czas rysowania
 * HUD-u podmiana jest wstrzymana (HudFontMixin): HUD zostaje pikselowy. Tytuły i opisy mają osobne rozmiary.
 */
public final class MenuFont {
	public static final FontDescription UI = font("ui");
	public static final FontDescription TITLE = font("ui_title");
	public static final FontDescription SMALL = font("ui_small");
	/** Czcionka elementów HUD moda (FPS, CPS, zbroja...) przy opcji "Gładka czcionka HUD". */
	public static final FontDescription HUD = font("hud");
	/** Większe od zera: teraz rysuje się element HUD moda. */
	public static int hud;
	/** Większe od zera: teraz rysuje się HUD (albo inna rzecz spoza menu), czcionka zostaje pikselowa. */
	public static int suspended;

	private MenuFont() {
	}

	private static FontDescription font(String name) {
		return new FontDescription.Resource(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, name));
	}

	/** Czy domyślna czcionka ma być teraz zastąpiona gładką czcionką HUD (tylko elementy HUD moda). */
	public static boolean hudActive() {
		return hud > 0 && Modules.GUI_THEME.smoothHudFont.on();
	}

	public static boolean active() {
		return suspended == 0 && current() instanceof MenuScale.Scaled && Modules.GUI_THEME.smoothFont.on();
	}

	private static Screen current() {
		//? if <26.2 {
		return Minecraft.getInstance().screen;
		//?} else {
		/*return Minecraft.getInstance().gui.screen();
		*///?}
	}

	/** Duży tytuł strony (np. nazwa modułu), z pikselową czcionką gdy gładka jest wyłączona. */
	public static MutableComponent title(String text) {
		return styled(text, TITLE);
	}

	/** Mały szary opis pod nazwą ustawienia. */
	public static MutableComponent small(String text) {
		return styled(text, SMALL);
	}

	private static MutableComponent styled(String text, FontDescription font) {
		MutableComponent component = Component.literal(text);
		return active() ? component.withStyle(style -> style.withFont(font)) : component;
	}
}
