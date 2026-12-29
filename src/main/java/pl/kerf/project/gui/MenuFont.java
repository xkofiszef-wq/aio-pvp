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
 * Gładka czcionka menu (Poppins, a cyrylica z Montserrat): gdy otwarte jest menu moda, domyślna czcionka gry podmienia się
 * na Poppins (FontMixin), więc każdy napis w menu, także w polach tekstowych, jest cienki i gładki. Na czas rysowania
 * HUD-u podmiana jest wstrzymana (HudFontMixin): HUD zostaje pikselowy. Tytuły i opisy mają osobne rozmiary.
 */
public final class MenuFont {
	/** Warianty dla skali ekranu 1..8: glif ma tyle pikseli, ile ekran, więc litery są ostre, a nie poszarpane. */
	private static final FontDescription[] UI = variants("ui");
	private static final FontDescription[] TITLE = variants("ui_title");
	private static final FontDescription[] SMALL = variants("ui_small");
	private static final FontDescription[] BRAND = variants("ui_brand");
	/** Tekstury z literami Poppins (FontTextureMixin): GlyphRenderStateMixin rysuje je z wygładzaniem. */
	public static final java.util.Set<Object> SMOOTH_TEXTURES = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
	//? if <26.3 {
	public static final String FILTER_MODE = "com/mojang/blaze3d/textures/FilterMode";
	public static final String GPU_SAMPLER = "com/mojang/blaze3d/textures/GpuSampler";
	//?} else {
	/*public static final String FILTER_MODE = "com/mojang/renderpearl/api/textures/FilterMode";
	public static final String GPU_SAMPLER = "com/mojang/renderpearl/api/textures/GpuSampler";
	*///?}
	/** Większe od zera: teraz rysuje się HUD (albo inna rzecz spoza menu), czcionka zostaje pikselowa. */
	public static int suspended;
	/** Set while a screen that is not in the scale of the menu (HUD editor) draws its own panels with the smooth font. */
	static boolean panel;

	/** Clears the text caches of Polydium; null without that mod. */
	private static final java.lang.invoke.MethodHandle CLEAR_CACHES = clearCaches();
	/** The font in place of the default one at the last text, null = the font of the game. */
	private static FontDescription lastFont;

	private MenuFont() {
	}

	private static java.lang.invoke.MethodHandle clearCaches() {
		try {
			return java.lang.invoke.MethodHandles.publicLookup().findStatic(Class.forName("org.polyfrost.polydium.client.perf.FontGeneration"),
				"bump", java.lang.invoke.MethodType.methodType(void.class));
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	/** Called before a text is measured or prepared: when the font has changed since the last one, caches keyed by text alone are stale. */
	public static void syncCaches() {
		if (CLEAR_CACHES == null || !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
			return;
		}

		FontDescription font = active() ? ui() : null;
		if (font != lastFont) {
			lastFont = font;
			try {
				CLEAR_CACHES.invokeExact();
			} catch (Throwable e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static FontDescription font(String name) {
		return new FontDescription.Resource(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, name));
	}

	private static FontDescription[] variants(String name) {
		FontDescription[] fonts = new FontDescription[8];
		for (int i = 0; i < fonts.length; i++) {
			fonts[i] = font(name + "_" + (i + 1));
		}

		return fonts;
	}

	/** Czcionka dopasowana do tego, ile pikseli ekranu ma teraz jeden piksel menu. */
	private static FontDescription pick(FontDescription[] fonts) {
		// Skala ekranu menu, a nie ta z chwili rysowania: pomiary szerokości przy układaniu i rysowanie dają ten sam wynik.
		Screen screen = current();
		float factor = screen == null ? 1.0F : MenuScale.factor(screen);
		int half = Math.round((float) Minecraft.getInstance().getWindow().getGuiScale() * factor * 2.0F);
		// At a half scale letters land between screen pixels: glyphs of twice the density average to the same weight there,
		// a plain match would leave every other line faint. Above the densest variant the nearest one is good enough.
		int variant = half % 2 == 1 && half <= fonts.length ? half : (half + 1) / 2;
		return fonts[Math.max(1, Math.min(fonts.length, variant)) - 1];
	}

	public static FontDescription ui() {
		return pick(UI);
	}

	public static boolean active() {
		return suspended == 0 && (panel || current() instanceof MenuScale.Scaled) && Modules.GUI_THEME.smoothFont.on() && pl.kerf.project.Lang.smoothFont();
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
		return styled(text, pick(TITLE));
	}

	/** Name of the client next to the logo. */
	public static MutableComponent brand(String text) {
		return styled(text, pick(BRAND));
	}

	/** Mały szary opis pod nazwą ustawienia. */
	public static MutableComponent small(String text) {
		return styled(text, pick(SMALL));
	}

	private static MutableComponent styled(String text, FontDescription font) {
		MutableComponent component = Component.literal(text);
		return active() ? component.withStyle(style -> style.withFont(font)) : component;
	}
}
