package pl.kerf.project.render;

//? if <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} else if <26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import pl.kerf.project.AioPvp;
import pl.kerf.project.config.PixelGrid;
import pl.kerf.project.module.Modules;

/** Rysuje celownik z pikseli. Ten sam kod służy grze, podglądowi w menu i edytorowi. */
public final class CustomCrosshairRenderer {
	private static final Identifier WHITE = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/white.png");

	private CustomCrosshairRenderer() {
	}

	/** Rysuje siatkę pikseli z lewym górnym rogiem w (x, y), każdy piksel jako kwadrat {@code pixel} x {@code pixel}. */
	public static void draw(GuiGraphics context, int[] grid, float x, float y, float pixel) {
		draw(context, grid, x, y, pixel, null);
	}

	/** A preview of the drawing as the game shows it: with the vanilla blending when it is on. */
	public static void drawPreview(GuiGraphics context, int[] grid, float x, float y, float pixel) {
		draw(context, grid, x, y, pixel, Modules.CROSSHAIR.blending.on() ? Pipelines.CROSSHAIR : null);
	}

	/** With {@code inverted} (the pipeline of the vanilla crosshair) white pixels invert what is behind them; colored ones keep their color. */
	//? if <26.4 {
	private static void draw(GuiGraphics context, int[] grid, float x, float y, float pixel, RenderPipeline inverted) {
	//?} else {
	/*private static void draw(GuiGraphics context, int[] grid, float x, float y, float pixel, GuiPipeline inverted) {
	*///?}
		int size = PixelGrid.SIZE;
		context.pose().pushMatrix();
		context.pose().translate(x, y);
		context.pose().scale(pixel, pixel);
		for (int i = 0; i < grid.length; i++) {
			int argb = grid[i];
			if (argb >>> 24 != 0) {
				int px = i % size;
				int py = i / size;
				if (inverted != null && argb == 0xFFFFFFFF) {
					context.blit(inverted, WHITE, px, py, 0.0F, 0.0F, 1, 1, 1, 1);
				} else {
					context.fill(px, py, px + 1, py + 1, argb);
				}
			}
		}

		context.pose().popMatrix();
	}

	/** Celownik w grze (bez celu albo na celu), wyśrodkowany tak jak vanillowy (15x15 przy skali 1). */
	//? if <26.4 {
	public static void drawInGame(GuiGraphics context, boolean onTarget, RenderPipeline vanilla) {
	//?} else {
	/*public static void drawInGame(GuiGraphics context, boolean onTarget, GuiPipeline vanilla) {
	*///?}
		float scale = Modules.CROSSHAIR.scale.f();
		float size = PixelGrid.SIZE * scale;
		// Zaokrąglenie w dół jak w vanilla, żeby piksele trafiały w siatkę ekranu.
		float x = (float) Math.floor((context.guiWidth() - size) / 2.0F);
		float y = (float) Math.floor((context.guiHeight() - size) / 2.0F);
		draw(context, Modules.CROSSHAIR.grid(onTarget).get(), x, y, scale, Modules.CROSSHAIR.blending.on() ? vanilla : null);
	}
}
