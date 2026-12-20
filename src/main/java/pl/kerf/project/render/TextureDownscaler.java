package pl.kerf.project.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Optimization;

/**
 * Texture Downscaler: przy wczytywaniu tekstur zmniejsza sprite'y do wybranego rozmiaru (uśrednianie bloków pikseli z wagą
 * przezroczystości, więc brzegi nie brudzą się czarnym). Mniej pikseli to mniej pamięci karty i mniejszy atlas.
 * Dotyczy tylko atlasów świata (bloki, przedmioty, cząsteczki, byty, wykończenia, obrazy): menu i czcionki zostają ostre.
 */
public final class TextureDownscaler {
	private static final String[] ROOTS = {"block/", "item/", "particle/", "entity/", "trims/", "painting/"};

	private TextureDownscaler() {
	}

	/** Docelowy rozmiar klatki dla sprite'a o tym id albo 0, gdy go nie ruszać. Wołane z wątków wczytywania tekstur. */
	public static int target(Identifier id) {
		Optimization optimization = Modules.OPTIMIZATION;
		int vanilla = optimization.vanillaSize();
		int pack = optimization.packSize();
		if (vanilla == 0 && pack == 0) {
			return 0;
		}

		String path = id.getPath();
		boolean world = false;
		for (String root : ROOTS) {
			if (path.startsWith(root)) {
				world = optimization.downscales(root);
				break;
			}
		}

		if (!world) {
			return 0;
		}

		if (vanilla == pack) {
			return vanilla;
		}

		String source = sourceOf(id);
		// Nie wiemy, skąd jest ta tekstura (np. wygenerowana): zostaje bez zmian.
		return source == null ? 0 : "vanilla".equals(source) ? vanilla : pack;
	}

	/** Id paczki, która dostarcza tę teksturę ("vanilla", "server", "file/...", paczka moda), albo null. */
	private static String sourceOf(Identifier id) {
		try {
			var manager = Minecraft.getInstance().getResourceManager();
			return manager.getResource(id.withPath(path -> "textures/" + path + ".png")).map(Resource::sourcePackId).orElse(null);
		} catch (Throwable t) {
			return null;
		}
	}

	/**
	 * Zmniejsza obraz tak, żeby klatka miała najwyżej target pikseli na krótszym boku. Zwraca null, gdy nie ma czego
	 * zmniejszać albo wymiary nie dzielą się równo (wtedy tekstura zostaje taka, jaka jest).
	 */
	public static NativeImage shrink(NativeImage image, FrameSize size, int target) {
		int frameW = size.width();
		int frameH = size.height();
		int factor = Math.min(frameW, frameH) / Math.max(1, target);
		while (factor > 1 && (frameW % factor != 0 || frameH % factor != 0 || image.getWidth() % factor != 0 || image.getHeight() % factor != 0)) {
			factor--;
		}

		if (factor <= 1) {
			return null;
		}

		int w = image.getWidth() / factor;
		int h = image.getHeight() / factor;
		NativeImage out = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				out.setPixel(x, y, average(image, x * factor, y * factor, factor));
			}
		}

		return out;
	}

	/** Średnia bloku factor x factor: kolor ważony przezroczystością, przezroczystość zwykła średnia. Kolejność kanałów bez znaczenia, alfa jest zawsze najwyższym bajtem. */
	private static int average(NativeImage source, int x0, int y0, int factor) {
		long alpha = 0;
		long[] weighted = new long[3];
		long[] plain = new long[3];
		for (int y = 0; y < factor; y++) {
			for (int x = 0; x < factor; x++) {
				int pixel = source.getPixel(x0 + x, y0 + y);
				int a = pixel >>> 24;
				alpha += a;
				for (int c = 0; c < 3; c++) {
					int value = pixel >>> (c * 8) & 0xFF;
					weighted[c] += (long) value * a;
					plain[c] += value;
				}
			}
		}

		int count = factor * factor;
		int out = (int) (alpha / count) << 24;
		for (int c = 0; c < 3; c++) {
			// Całkiem przezroczysty blok: kolor nie ma znaczenia, bierzemy zwykłą średnią.
			long value = alpha == 0 ? plain[c] / count : weighted[c] / alpha;
			out |= (int) value << (c * 8);
		}

		return out;
	}
}
