package pl.kerf.project.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.2 {
import net.minecraft.client.gui.contextualbar.ExperienceBarRenderer;
//?} else {
/*import net.minecraft.client.gui.contextualbar.ExperienceBar;
*///?}
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.LocatorBarHud;

/** Locator Bar z opcją "Na pasku XP": ikony waypointów rysują się na pasku doświadczenia. */
//? if <26.2 {
@Mixin(ExperienceBarRenderer.class)
//?} else {
/*@Mixin(ExperienceBar.class)
*///?}
public class ExperienceBarMixin {
	/** Custom XP Color: the filled part of the bar from the active resource pack, in the chosen color. */
	//? if <26.1.2 {
	@WrapOperation(method = "renderBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V", ordinal = 0))
	//?} else {
	/*@WrapOperation(method = "extractBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite", ordinal = 1))
	*///?}
	//? if <26.4 {
	private void aio$xpColor(GuiGraphics graphics, RenderPipeline pipeline, Identifier sprite, int textureW, int textureH, int u, int v, int x, int y, int w, int h, Operation<Void> original) {
	//?} else {
	/*private void aio$xpColor(GuiGraphics graphics, GuiPipeline pipeline, Identifier sprite, int textureW, int textureH, int u, int v, int x, int y, int w, int h, Operation<Void> original) {
	*///?}
		Identifier own = pl.kerf.project.render.HudColors.xp(sprite);
		if (own != null) {
			graphics.blit(pipeline, own, x, y, (float) u, (float) v, w, h, w, h, textureW, textureH, 0xFFFFFFFF);
		} else {
			original.call(graphics, pipeline, sprite, textureW, textureH, u, v, x, y, w, h);
		}
	}

	//? if <26.1.2 {
	@Inject(method = "render", at = @At("HEAD"))
	private void aio$locatorOnXp(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
	//?} else if <26.4 {
	/*@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void aio$locatorOnXp(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
	*///?} else {
	/*@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void aio$locatorOnXp(GuiGraphics graphics, CallbackInfo ci) {
		DeltaTracker deltaTracker = graphics.deltaTracker();
	*///?}
		Minecraft client = Minecraft.getInstance();
		if (Modules.LOCATOR_BAR.on() && Modules.LOCATOR_BAR.xpBar.on() && client.player != null
			&& client.player.connection.getWaypointManager().hasWaypoints()) {
			//? if <26.1.2 {
			LocatorBarHud.draw(context, tickCounter, client);
			//?} else {
			/*LocatorBarHud.draw(graphics, deltaTracker, client);
			*///?}
		}
	}
}
