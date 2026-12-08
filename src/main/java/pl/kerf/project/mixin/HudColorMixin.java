package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.2 {
import net.minecraft.client.gui.Gui;
//?} else {
/*import net.minecraft.client.gui.Hud;
*///?}
//? if <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} else if <26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.HudColors;

/** Custom Health / Hunger Color: serca i głód rysowane szarym spritem moda w wybranym kolorze. */
//? if <26.2 {
@Mixin(Gui.class)
//?} else {
/*@Mixin(Hud.class)
*///?}
public class HudColorMixin {
	//? if <26.1.2 {
	@WrapOperation(method = "renderHeart", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	//?} else {
	/*@WrapOperation(method = "extractHeart", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite"))
	*///?}
	//? if <26.4 {
	private void aio$heart(GuiGraphics graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
	//?} else {
	/*private void aio$heart(GuiGraphics graphics, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
	*///?}
		Identifier own = HudColors.heart(sprite);
		if (own != null) {
			graphics.blitSprite(pipeline, own, x, y, w, h, Modules.CUSTOM_HEALTH.color.argb());
		} else {
			original.call(graphics, pipeline, sprite, x, y, w, h);
		}
	}

	//? if <26.1.2 {
	@WrapOperation(method = "renderFood", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	//?} else {
	/*@WrapOperation(method = "extractFood", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite"))
	*///?}
	//? if <26.4 {
	private void aio$food(GuiGraphics graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
	//?} else {
	/*private void aio$food(GuiGraphics graphics, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
	*///?}
		Identifier own = HudColors.food(sprite);
		if (own != null) {
			graphics.blitSprite(pipeline, own, x, y, w, h, Modules.CUSTOM_HUNGER.color.argb());
		} else {
			original.call(graphics, pipeline, sprite, x, y, w, h);
		}
	}
}
