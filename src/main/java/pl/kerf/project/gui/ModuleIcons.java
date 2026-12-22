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
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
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

	private static final Map<Draw.Icon, Identifier> SMALL = new java.util.EnumMap<>(Draw.Icon.class);

	static {
		for (Draw.Icon icon : Draw.Icon.values()) {
			SMALL.put(icon, texture(file(icon)));
		}
	}

	/** Icon sets of the new menu, in the order of the "Icons" setting; the classic menu keeps the white files next to these folders. */
	private static final String[] SETS = {"3d/", "2d/", "line/"};
	private static final int PIXEL_ART = 1;
	private static final int LINE = 2;

	private ModuleIcons() {
	}

	/** Icon of the chosen style ("3D", "2D color", "2D no color"), centred in a size x size box; alpha 0..1 dims switched off modules. */
	public static void styled(GuiGraphics context, String id, int x, int y, int size, float alpha) {
		styledAt(context, id, x + size / 2.0F, y + size / 2.0F, size, size, alpha);
	}

	/** The same around a middle point. size may differ from the resting size (hovered or chosen row); the plain outlines never grow. */
	public static void styledAt(GuiGraphics context, String id, float cx, float cy, int size, int rest, float alpha) {
		int set = pl.kerf.project.module.Modules.GUI_THEME.icons.get();
		Picture picture = picture(id, set, set == LINE ? rest : size);
		if (picture == null) {
			drawSized(context, texture(id), Math.round(cx - rest / 2.0F), Math.round(cy - rest / 2.0F), rest, Theme.alpha(Theme.TEXT, Math.round(255 * alpha)));
			return;
		}

		int scale = Draw.pixels();
		int px = Math.round(cx * scale - picture.side / 2.0F);
		int py = Math.round(cy * scale - picture.side / 2.0F);
		context.pose().pushMatrix();
		context.pose().scale(1.0F / scale, 1.0F / scale);
		if (set != LINE && Theme.depth) {
			blit(context, picture, px - Math.max(1, Math.round(0.8F * scale)), py + Math.max(1, Math.round(1.5F * scale)), Math.round(0x60 * alpha) << 24);
		}

		blit(context, picture, px, py, Math.round(255 * alpha) << 24 | (set == LINE ? Theme.TEXT & 0xFFFFFF : 0xFFFFFF));
		context.pose().popMatrix();
	}

	private static void blit(GuiGraphics context, Picture picture, int x, int y, int color) {
		int side = picture.side;
		context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, picture.texture, x, y, 0.0F, 0.0F, side, side, side, side, side, side, color);
	}

	/** A set icon prepared for one size on the screen; side in screen pixels. */
	private record Picture(Identifier texture, int side) {
	}

	private record Key(String id, int set, int pixels) {
	}

	private static final Map<Key, Picture> PICTURES = new HashMap<>();

	private static Picture picture(String id, int set, int size) {
		Key key = new Key(id, set, size * Draw.pixels());
		// A missing file is remembered as null: buttons such as "search" exist only in the white set.
		if (!PICTURES.containsKey(key)) {
			PICTURES.put(key, load(key));
		}

		return PICTURES.get(key);
	}

	public static boolean hasStyled(String id, int set) {
		return Minecraft.getInstance().getResourceManager().getResource(texture(SETS[set] + id)).isPresent();
	}

	private static Picture load(Key key) {
		if (key.id.equals("gui_theme")) {
			return load(new Key("tool_settings", key.set, key.pixels));
		}

		if (!hasStyled(key.id, key.set)) {
			return null;
		}

		NativeImage source;
		try (InputStream stream = Minecraft.getInstance().getResourceManager().open(texture(SETS[key.set] + key.id))) {
			source = NativeImage.read(stream);
		} catch (IOException e) {
			AioPvp.LOGGER.warn("Could not load icon {}: {}", key, e.toString());
			return null;
		}

		try (source) {
			int width = source.getWidth();
			// Pixel art keeps square pixels: only whole multiples of its own size, even if that is a pixel more or less than asked.
			int side = key.set == PIXEL_ART ? width * Math.max(1, Math.round((float) key.pixels / width)) : key.pixels;
			NativeImage target = new NativeImage(side, side, true);
			float step = (float) width / side;
			for (int ty = 0; ty < side; ty++) {
				for (int tx = 0; tx < side; tx++) {
					target.setPixel(tx, ty, averageColor(source, tx * step, ty * step, step));
				}
			}

			Identifier id = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "ui_icon/" + SETS[key.set] + key.id + "_" + side);
			pl.kerf.project.render.Textures.register(id, () -> "Kerf Client icon " + id, target);
			return new Picture(id, side);
		}
	}

	/** Average colour of the source under one target pixel; every pixel counts as much as it is opaque, so edges do not turn dark. */
	private static int averageColor(NativeImage source, float left, float top, float step) {
		float right = left + step;
		float bottom = top + step;
		float alpha = 0.0F;
		float red = 0.0F;
		float green = 0.0F;
		float blue = 0.0F;
		int max = source.getWidth() - 1;
		for (int sy = (int) Math.floor(top); sy < Math.ceil(bottom); sy++) {
			float wy = Math.min(bottom, sy + 1) - Math.max(top, sy);
			for (int sx = (int) Math.floor(left); sx < Math.ceil(right); sx++) {
				int pixel = source.getPixel(Math.min(max, sx), Math.min(max, sy));
				float weight = (Math.min(right, sx + 1) - Math.max(left, sx)) * wy * (pixel >>> 24);
				alpha += weight;
				red += (pixel >> 16 & 0xFF) * weight;
				green += (pixel >> 8 & 0xFF) * weight;
				blue += (pixel & 0xFF) * weight;
			}
		}

		if (alpha <= 0.0F) {
			return 0;
		}

		return Math.min(255, Math.round(alpha / (step * step))) << 24 | Math.round(red / alpha) << 16 | Math.round(green / alpha) << 8 | Math.round(blue / alpha);
	}

	public static Identifier texture(String id) {
		return Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/icons/" + id + ".png");
	}

	/** Logo moda (assets/aio_pvp/textures/gui/logo.png): planeta z pierścieniem, barwiona kolorem motywu. */
	public static void logo(GuiGraphics context, int x, int y, int color) {
		drawSized(context, Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/logo.png"), x, y, 24, color);
	}

	public static void draw(GuiGraphics context, String id, int x, int y, int color) {
		if (Theme.slab) {
			styled(context, id, x, y, SIZE, (color >>> 24) / 255.0F);
			return;
		}

		drawSized(context, texture(id), x, y, SIZE, color);
	}

	public static void draw(GuiGraphics context, Module module, int x, int y, int color) {
		draw(context, module.id, x, y, color);
	}

	/** Small icon of a button or a field, placed like the 9x9 pixel icons of Kerf Libs but drawn from the same set as the module icons. */
	public static void small(GuiGraphics context, Draw.Icon icon, int x, int y, int color) {
		drawSized(context, SMALL.get(icon), x - 1, y - 1, 11, color);
	}

	private static String file(Draw.Icon icon) {
		return switch (icon) {
			case ALL, HUD, COMBAT, VISUALS, ITEMS, MISC -> "tab_" + icon.name().toLowerCase(java.util.Locale.ROOT);
			case GEAR -> "tool_settings";
			case LAYOUT -> "tool_hud_editor";
			case IMAGE, GALLERY -> "tool_gallery";
			default -> "tool_" + icon.name().toLowerCase(java.util.Locale.ROOT);
		};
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
