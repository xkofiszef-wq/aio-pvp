package pl.kerf.project.mixin;

//? if <26.2 {
import net.minecraft.client.gui.Gui;
//?} else {
/*import net.minecraft.client.gui.Hud;
*///?}
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.gui.MenuFont;

/** HUD zostaje w pikselowej czcionce, także gdy nad grą jest otwarte menu moda z gładką czcionką. */
//? if <26.2 {
@Mixin(Gui.class)
//?} else {
/*@Mixin(Hud.class)
*///?}
public class HudFontMixin {
	//? if <26.1.2 {
	@Inject(method = "render", at = @At("HEAD"))
	//?} else if <26.4 {
	/*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
	*///?} else {
	/*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"))
	*///?}
	//? if <26.4 {
	private void aio$pixelFont(GuiGraphics context, DeltaTracker delta, CallbackInfo info) {
	//?} else {
	/*private void aio$pixelFont(GuiGraphics context, CallbackInfo info) {
	*///?}
		MenuFont.suspended = 1;
	}

	//? if <26.1.2 {
	@Inject(method = "render", at = @At("RETURN"))
	//?} else if <26.4 {
	/*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("RETURN"))
	*///?} else {
	/*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"))
	*///?}
	//? if <26.4 {
	private void aio$pixelFontEnd(GuiGraphics context, DeltaTracker delta, CallbackInfo info) {
	//?} else {
	/*private void aio$pixelFontEnd(GuiGraphics context, CallbackInfo info) {
	*///?}
		MenuFont.suspended = 0;
	}
}
