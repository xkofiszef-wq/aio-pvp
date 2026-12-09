package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.resources.Identifier;
import pl.kerf.project.AioPvp;
import pl.kerf.project.module.Module;

/**
 * Ikony funkcji: białe tekstury 128x128 (assets/aio_pvp/textures/gui/icons/id.png), które menu barwi kolorem motywu.
 * Nazwa pliku = id modułu (grupy: group_party, zakładki: tab_all, narzędzia: tool_party, tool_hud_editor).
 *
 * Rysowanie tekstury w innym rozmiarze daje GPU wybór najbliższych pikseli, przez co cienkie linie się łamią. Dlatego
 * każda ikona jest raz na rozmiar uśredniana do dokładnej liczby pikseli ekranu, które zajmie (jak w EMUtils): linie
 * zostają gładkie przy każdej skali GUI i skali menu.
 */
public final class ModuleIcons {
	public static final int SIZE = 16;
	private static final Map<String, Identifier> CACHE = new HashMap<>();
	private static final Identifier FALLBACK = texture("cat_misc");

	private ModuleIcons() {
	}

	public static Identifier texture(String id) {
		return Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/icons/" + id + ".png");
	}

	/** Logo moda (assets/aio_pvp/textures/gui/logo.png): planeta z pierścieniem, barwiona kolorem motywu. */
	public static void logo(GuiGraphics context, int x, int y, int color) {
		drawSized(context, Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/logo.png"), x, y, 24, color);
	}

	public static void draw(GuiGraphics context, String id, int x, int y, int color) {
		drawSized(context, texture(id), x, y, SIZE, color);
	}

	public static void draw(GuiGraphics context, Module module, int x, int y, int color) {
		draw(context, module.id, x, y, color);
	}

	/** Ikona o boku {@code size} pikseli GUI, uśredniona do pikseli ekranu. */
	public static void drawSized(GuiGraphics context, Identifier source, int x, int y, int size, int color) {
		int scale = Math.max(1, Math.round((float) Minecraft.getInstance().getWindow().getGuiScale() * pl.kerf.libs.KerfLibs.drawScale));
		int pixels = size * scale;
		String key = source + "@" + pixels;
		// Brak pliku zapamiętujemy (null), żeby nie czytać go i nie logować błędu co klatkę; zamiast niego ikona kategorii.
		if (!CACHE.containsKey(key)) {
			CACHE.put(key, resample(source, pixels));
		}

		Identifier texture = CACHE.get(key);
		if (texture == null && !source.equals(FALLBACK)) {
			drawSized(context, FALLBACK, x, y, size, color);
			return;
		}

		if (texture != null) {
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, size, size, pixels, pixels, pixels, pixels, color);
		}
	}

	private static Identifier resample(Identifier source, int pixels) {
		NativeImage image;
		try (InputStream stream = Minecraft.getInstance().getResourceManager().open(source)) {
			image = NativeImage.read(stream);
		} catch (IOException e) {
			AioPvp.LOGGER.warn("Nie udało się wczytać ikony {}: {}", source, e.toString());
			return null;
		}

		NativeImage target = new NativeImage(pixels, pixels, true);
		try (image) {
			float step = (float) image.getWidth() / pixels;
			for (int ty = 0; ty < pixels; ty++) {
				for (int tx = 0; tx < pixels; tx++) {
					target.setPixel(tx, ty, average(image, tx * step, ty * step, step) << 24 | 0xFFFFFF);
				}
			}
		}

		Identifier id = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "ui_icon/" + source.getPath().replace('/', '_').replace(".png", "").toLowerCase(java.util.Locale.ROOT) + "_" + pixels);
		pl.kerf.project.render.Textures.register(id, () -> "Kerf Client icon " + id, target);
		return id;
	}

	/** Średnie krycie (0-255) pikseli źródła pod jednym pikselem docelowym, ważone powierzchnią. */
	private static int average(NativeImage source, float left, float top, float step) {
		float right = left + step;
		float bottom = top + step;
		float alpha = 0.0F;
		float area = 0.0F;
		int max = source.getWidth() - 1;
		for (int sy = (int) Math.floor(top); sy < Math.ceil(bottom); sy++) {
			float wy = Math.min(bottom, sy + 1) - Math.max(top, sy);
			for (int sx = (int) Math.floor(left); sx < Math.ceil(right); sx++) {
				float weight = (Math.min(right, sx + 1) - Math.max(left, sx)) * wy;
				int pixel = source.getPixel(Math.min(max, sx), Math.min(max, sy));
				alpha += (pixel >>> 24) * weight;
				area += weight;
			}
		}

		return area <= 0.0F ? 0 : Math.round(alpha / area);
	}
}
