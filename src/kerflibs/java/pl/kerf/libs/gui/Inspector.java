package pl.kerf.libs.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * Podgląd układu dla programisty: w środowisku deweloperskim przytrzymaj Ctrl+Shift nad ekranem moda, a każde pudełko z drzewa
 * dostanie obrys (kolor wg głębokości), a to pod kursorem podświetlenie i podpis z typem, rozmiarem i pozycją. Drzewa
 * zgłaszają się same przy layout(); ekran rysuje je przez ScreenScaleMixin, więc w ekranach nic nie trzeba dopisywać.
 */
public final class Inspector {
	private static final int[] DEPTH_COLORS = {0xFF4FC3D9, 0xFF6CC98E, 0xFFE6B34E, 0xFFE5675F, 0xFFA88CE8};
	private static final Map<Screen, List<Node>> ROOTS = new WeakHashMap<>();
	/** Włącza podgląd bez klawiszy (testy, zrzuty ekranu). */
	public static boolean forced;

	private Inspector() {
	}

	/** Zapamiętuje korzeń drzewa dla bieżącego ekranu (wołane przez Node.layout). */
	static void track(Node root) {
		Screen screen = current();
		if (screen == null) {
			return;
		}

		List<Node> roots = ROOTS.computeIfAbsent(screen, s -> new ArrayList<>());
		if (!roots.contains(root)) {
			roots.add(root);
		}
	}

	/** Ekran buduje się od nowa (init): stare drzewa wypadają. */
	public static void reset(Screen screen) {
		ROOTS.remove(screen);
	}

	/** Liczba drzew zapamiętanych dla ekranu (testy). */
	public static int roots(Screen screen) {
		List<Node> roots = ROOTS.get(screen);
		return roots == null ? 0 : roots.size();
	}

	public static boolean active() {
		return forced || FabricLoader.getInstance().isDevelopmentEnvironment() && down(InputConstants.KEY_LCONTROL) && down(InputConstants.KEY_LSHIFT);
	}

	public static void render(GuiGraphics context, Screen screen, int mouseX, int mouseY) {
		List<Node> roots = ROOTS.get(screen);
		if (roots == null || roots.isEmpty() || !active()) {
			return;
		}

		Node[] hovered = new Node[1];
		for (Node root : roots) {
			outline(context, root, 0, mouseX, mouseY, hovered);
		}

		Node hot = hovered[0];
		if (hot == null) {
			return;
		}

		Flow.Rect b = hot.box();
		context.fill(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), 0x404FC3D9);
		Font font = Minecraft.getInstance().font;
		String label = hot.describe() + "  " + b.w() + "x" + b.h() + "  @" + b.x() + "," + b.y();
		int lw = font.width(label) + 6;
		int lx = Math.max(0, Math.min(b.x(), screen.width - lw));
		int ly = b.y() >= 12 ? b.y() - 12 : b.y() + b.h() + 1;
		context.fill(lx, ly, lx + lw, ly + 11, 0xE0000000);
		context.drawString(font, label, lx + 3, ly + 2, 0xFFFFFFFF, false);
	}

	private static void outline(GuiGraphics context, Node node, int depth, int mouseX, int mouseY, Node[] hovered) {
		Flow.Rect b = node.box();
		int color = DEPTH_COLORS[depth % DEPTH_COLORS.length];
		if (b.w() > 0 && b.h() > 0) {
			context.fill(b.x(), b.y(), b.x() + b.w(), b.y() + 1, color);
			context.fill(b.x(), b.y() + b.h() - 1, b.x() + b.w(), b.y() + b.h(), color);
			context.fill(b.x(), b.y(), b.x() + 1, b.y() + b.h(), color);
			context.fill(b.x() + b.w() - 1, b.y(), b.x() + b.w(), b.y() + b.h(), color);
			// Najgłębsze pudełko pod kursorem wygrywa (dzieci są odwiedzane po rodzicu).
			if (mouseX >= b.x() && mouseX < b.x() + b.w() && mouseY >= b.y() && mouseY < b.y() + b.h()) {
				hovered[0] = node;
			}
		}

		for (Node kid : node.children()) {
			outline(context, kid, depth + 1, mouseX, mouseY, hovered);
		}
	}

	private static boolean down(int key) {
		//? if <26.3 {
		return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
		//?} else {
		/*return InputConstants.isKeyDown(key);
		*///?}
	}

	private static Screen current() {
		//? if <26.2 {
		return Minecraft.getInstance().screen;
		//?} else {
		/*return Minecraft.getInstance().gui.screen();
		*///?}
	}
}
