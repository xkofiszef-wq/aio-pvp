package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import pl.kerf.project.AioPvp;
import pl.kerf.project.ModLog;
import pl.kerf.libs.theme.Theme;

/**
 * The background of the previews: a screenshot of the player's own game, taken when the menu opens, without the hand and the HUD.
 * Without a world it is the panorama of the title screen. Both pictures are made in the size they are shown in, so they stay sharp.
 */
public final class WorldShot {
	/** Middle of the screen, for the preview. */
	private static final Identifier SCENE = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "ui_shot");
	/** The whole screen, for the position map. */
	private static final Identifier MAP = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "ui_shot_map");
	private static final Identifier PANORAMA = Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png");
	private static boolean wanted;
	private static boolean ready;
	private static int sceneW;
	private static int sceneH;

	private WorldShot() {
	}

	/** Asks for a new picture for a preview of w x h; {@code pixels} = pixels of the monitor in one unit of the menu. */
	static void request(int w, int h, float pixels) {
		sceneW = Math.max(1, Math.round(w * pixels));
		sceneH = Math.max(1, Math.round(h * pixels));
		Minecraft client = Minecraft.getInstance();
		wanted = client.level != null;
		if (wanted) {
			return;
		}

		try (InputStream in = client.getResourceManager().open(PANORAMA); NativeImage image = NativeImage.read(in)) {
			use(image);
		} catch (java.io.IOException e) {
			ModLog.log("preview", "panorama: " + e);
		}
	}

	/** Called in every frame right after the world is drawn and before the hand. */
	public static void frame() {
		if (!wanted) {
			return;
		}

		wanted = false;
		//? if <26.2 {
		var target = Minecraft.getInstance().getMainRenderTarget();
		//?} else {
		/*var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
		*///?}
		try {
			Screenshot.takeScreenshot(target, image -> {
				try (image) {
					use(image);
				}
			});
		} catch (RuntimeException e) {
			// The preview then keeps its plain background; the menu must open anyway.
			ModLog.log("preview", "screenshot: " + e);
		}
	}

	/** Scaling a big window takes a few milliseconds, so it is not done on the render thread. */
	private static void use(NativeImage image) {
		int[] pixels = image.getPixels();
		int w = image.getWidth();
		int h = image.getHeight();
		int outW = sceneW;
		int outH = sceneH;
		int mapH = Math.max(1, Math.round(outW * (float) h / w));
		int cropW = Math.min(w, Math.round(h * (float) outW / outH));
		int cropH = Math.min(h, Math.round(w * (float) outH / outW));
		CompletableFuture.runAsync(() -> {
			int[] scene = scale(pixels, w, (w - cropW) / 2, (h - cropH) / 2, cropW, cropH, outW, outH);
			int[] map = scale(pixels, w, 0, 0, w, h, outW, mapH);
			Minecraft.getInstance().execute(() -> {
				register(SCENE, scene, outW, outH);
				register(MAP, map, outW, mapH);
				ready = true;
			});
		});
	}

	/** Every new pixel is the average of the pixels it covers. */
	static int[] scale(int[] pixels, int stride, int x, int y, int w, int h, int outW, int outH) {
		int[] out = new int[outW * outH];
		for (int oy = 0; oy < outH; oy++) {
			int y0 = y + (int) ((long) oy * h / outH);
			int y1 = Math.max(y0 + 1, y + (int) ((long) (oy + 1) * h / outH));
			for (int ox = 0; ox < outW; ox++) {
				int x0 = x + (int) ((long) ox * w / outW);
				int x1 = Math.max(x0 + 1, x + (int) ((long) (ox + 1) * w / outW));
				int r = 0;
				int g = 0;
				int b = 0;
				for (int py = y0; py < y1; py++) {
					for (int px = x0; px < x1; px++) {
						int pixel = pixels[py * stride + px];
						r += pixel >> 16 & 0xFF;
						g += pixel >> 8 & 0xFF;
						b += pixel & 0xFF;
					}
				}

				int n = (y1 - y0) * (x1 - x0);
				out[oy * outW + ox] = 0xFF000000 | r / n << 16 | g / n << 8 | b / n;
			}
		}

		return out;
	}

	private static void register(Identifier id, int[] pixels, int w, int h) {
		NativeImage image = new NativeImage(w, h, false);
		for (int i = 0; i < pixels.length; i++) {
			image.setPixel(i % w, i / w, pixels[i]);
		}

		pl.kerf.project.render.Textures.register(id, () -> "Kerf Client " + id, image);
	}

	/** Fills the box with the middle of the screen; the picture keeps its proportions, the rest is cut off. */
	static void scene(GuiGraphics context, int x, int y, int w, int h) {
		float s = ready ? Math.max((float) w / sceneW, (float) h / sceneH) : 1.0F;
		draw(context, SCENE, x, y, w, h, Math.round(sceneW * s), Math.round(sceneH * s));
	}

	static void map(GuiGraphics context, int x, int y, int w, int h) {
		draw(context, MAP, x, y, w, h, w, h);
	}

	private static void draw(GuiGraphics context, Identifier id, int x, int y, int w, int h, int fullW, int fullH) {
		context.fill(x, y, x + w, y + h, Theme.RAIL);
		if (ready) {
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, id, x, y, (fullW - w) / 2.0F, (fullH - h) / 2.0F, w, h, fullW, fullH, -1);
		}
	}

	/** For tests: a picture of the game is ready. */
	public static boolean readyForTest() {
		return ready && !wanted;
	}
}
