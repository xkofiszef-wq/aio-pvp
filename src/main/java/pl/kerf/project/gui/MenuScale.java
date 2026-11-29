package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import pl.kerf.project.module.Modules;

/**
 * Własna skala menu moda, niezależna od skali GUI Minecrafta. Ekran oznaczony {@link Scaled} dostaje mniejsze
 * "wirtualne" wymiary, rysuje się powiększony, a pozycja myszy przelicza się sama (mixiny na Screen i MouseHandler),
 * więc kod ekranu nic o skali nie wie. Skala w pikselach okna jest zawsze całkowita, żeby czcionka była ostra.
 */
public final class MenuScale {
	/** Ekrany menu, które rosną razem z ustawieniem "Skala menu". */
	public interface Scaled {
	}

	/** Skala ekranu menu, który właśnie się rysuje (1 poza nim): Draw liczy z nią kształty w pikselach ekranu. */
	public static float drawing = 1.0F;

	/** Auto szuka takiej skali, przy której menu ma co najmniej tyle miejsca (w pikselach GUI). */
	private static final int AUTO_MIN_W = 900;
	private static final int AUTO_MIN_H = 500;

	private MenuScale() {
	}

	/** Ile razy ekran jest większy niż przy skali GUI gry (1 = bez zmian). */
	public static float factor(Screen screen) {
		// Tylko ekran, który jest teraz otwarty: ekran osadzony w menu (strona w oknie SettingsScreen) już jest w skali menu.
		if (!(screen instanceof Scaled) || screen != current()) {
			return 1.0F;
		}

		Window window = Minecraft.getInstance().getWindow();
		int gui = Math.max(1, (int) Math.round(window.getGuiScale()));
		return (float) target(window, gui) / gui;
	}

	/** Docelowa skala w pikselach okna na piksel menu. Auto nigdy nie jest mniejsza niż skala GUI gry. */
	private static int target(Window window, int gui) {
		int chosen = Modules.GUI_THEME.menuScale.get();
		int fit = Math.max(1, Math.min(window.getWidth() / AUTO_MIN_W, window.getHeight() / AUTO_MIN_H));
		if (chosen == 0) {
			return Math.max(gui, fit);
		}

		// Ręcznie wybrana skala, ale nie większa niż to, co mieści się w oknie (menu musi mieć min. 320x200).
		int max = Math.max(1, Math.min(window.getWidth() / 320, window.getHeight() / 200));
		return Math.min(chosen, max);
	}

	public static int scaled(Screen screen, int size) {
		float factor = factor(screen);
		return factor == 1.0F ? size : Math.max(1, (int) Math.floor(size / factor));
	}

	private static Screen current() {
		//? if <26.2 {
		return Minecraft.getInstance().screen;
		//?} else {
		/*return Minecraft.getInstance().gui.screen();
		*///?}
	}

	public static double mouse(double guiPos) {
		float factor = factor(current());
		return factor == 1.0F ? guiPos : guiPos / factor;
	}
}
