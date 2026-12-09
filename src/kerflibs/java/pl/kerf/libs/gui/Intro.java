package pl.kerf.libs.gui;

import java.lang.ref.WeakReference;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * Animacja otwarcia okien moda: przez pierwsze 180 ms treść ekranu rośnie z 94 do 100 procent wokół środka (krzywa OUT_CUBIC),
 * tak jak główne menu. Tło (rozmycie, przyciemnienie) zostaje na miejscu, bo powiększenie zaczyna się dopiero po nim.
 * Działa dla ekranów oznaczonych {@link Animated}, gdy mod woła frameStart, afterBackground i frameEnd przy rysowaniu ekranu
 * (Kerf Client robi to mixinem na Screen); ekran z własną animacją oznacza się {@link Own}.
 */
public final class Intro {
	/** Ekran, który dostaje animację otwarcia. */
	public interface Animated {
	}

	/** Ekran ma własną animację otwarcia (np. główne menu). */
	public interface Own {
	}

	public static final int DURATION_MS = 180;
	/** Wyłącza animację (testy robią zrzuty zaraz po otwarciu ekranu). */
	public static boolean enabled = true;
	private static WeakReference<Screen> screen = new WeakReference<>(null);
	private static Animation anim = Animation.of(DURATION_MS, Easing.OUT_CUBIC).jump(1.0F);
	private static boolean drawing;
	private static boolean pushed;

	private Intro() {
	}

	/** Skala treści dla postępu t (0..1): 0.94 na starcie, 1 na końcu. */
	public static float scale(float t) {
		return 0.94F + 0.06F * Math.max(0.0F, Math.min(1.0F, t));
	}

	/** Początek klatki ekranu (przed tłem): nowy ekran zaczyna animację od zera. */
	public static void frameStart(Screen s) {
		drawing = enabled && s instanceof Animated && !(s instanceof Own);
		if (screen.get() != s) {
			screen = new WeakReference<>(s);
			anim = Animation.of(DURATION_MS, Easing.OUT_CUBIC).forwards();
		}
	}

	/** Po tle ekranu: do końca klatki wszystko rysuje się powiększone wokół środka. */
	public static void afterBackground(GuiGraphics context, Screen s) {
		if (!drawing || pushed || screen.get() != s) {
			return;
		}

		float t = anim.value();
		if (t >= 1.0F) {
			return;
		}

		float k = scale(t);
		float cx = s.width / 2.0F;
		float cy = s.height / 2.0F;
		context.pose().pushMatrix();
		context.pose().translate(cx, cy);
		context.pose().scale(k, k);
		context.pose().translate(-cx, -cy);
		pushed = true;
	}

	/** Koniec klatki ekranu. */
	public static void frameEnd(GuiGraphics context) {
		if (pushed) {
			context.pose().popMatrix();
			pushed = false;
		}

		drawing = false;
	}

	/** True, dopóki okno jeszcze rośnie (testy). */
	public static boolean running() {
		return anim.running();
	}
}
