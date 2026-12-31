package pl.kerf.project.render;

//? if <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} else if <26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?}

/** GUI_TEXTURED itd. W 26.4 blit przyjmuje GuiPipeline, a stałe zniknęły z RenderPipelines. */
public final class Pipelines {
	private Pipelines() {
	}

	//? if <26.4 {
	public static final RenderPipeline GUI_TEXTURED = RenderPipelines.GUI_TEXTURED;
	public static final RenderPipeline GUI_TEXTURED_PREMULTIPLIED_ALPHA = RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
	public static final RenderPipeline CROSSHAIR = RenderPipelines.CROSSHAIR;
	//?} else {
	/*public static final GuiPipeline GUI_TEXTURED = GuiPipeline.TEXTURED;
	public static final GuiPipeline GUI_TEXTURED_PREMULTIPLIED_ALPHA = GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA;
	public static final GuiPipeline CROSSHAIR = GuiPipeline.CROSSHAIR;
	*///?}
}
