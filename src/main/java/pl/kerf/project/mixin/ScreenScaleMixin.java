package pl.kerf.project.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.gui.MenuScale;

/**
 * Skala menu (MenuScale): ekran menu moda dostaje mniejsze wymiary i rysuje się w całości (tło, treść, dymki)
 * powiększony. Pozycję myszy przelicza MouseScaleMixin, więc kod ekranu działa jak przy zwykłej skali.
 */
@Mixin(Screen.class)
public class ScreenScaleMixin {
	@ModifyVariable(method = "init(II)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int aio$scaledWidth(int width) {
		return MenuScale.scaled((Screen) (Object) this, width);
	}

	@ModifyVariable(method = "init(II)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int aio$scaledHeight(int height) {
		return MenuScale.scaled((Screen) (Object) this, height);
	}

	@ModifyVariable(method = "resize", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int aio$resizedWidth(int width) {
		return MenuScale.scaled((Screen) (Object) this, width);
	}

	@ModifyVariable(method = "resize", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int aio$resizedHeight(int height) {
		return MenuScale.scaled((Screen) (Object) this, height);
	}

	/** Tło ekranu osadzonego w menu: bez vanillowego rozmycia i przyciemnienia (Ui.childBackground). */
	//? if <26.1.2 {
	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	//?} else {
	/*@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	*///?}
	//? if <26.4 {
	private void aio$childBackground(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo info) {
	//?} else {
	/*private void aio$childBackground(GuiGraphics context, CallbackInfo info) {
	*///?}
		if (pl.kerf.project.gui.Ui.childBackground) {
			info.cancel();
		}
	}

	//? if <26.1.2 {
	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("HEAD"))
	//?} else {
	/*@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	*///?}
	//? if <26.4 {
	private void aio$scaleUp(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo info) {
	//?} else {
	/*private void aio$scaleUp(GuiGraphics context, CallbackInfo info) {
	*///?}
		// HUD jest już narysowany: zerujemy licznik "czcionka HUD", żeby ewentualny wyciek nie zamieniał napisów menu na pikselowe.
		pl.kerf.project.gui.MenuFont.suspended = 0;
		float factor = MenuScale.factor((Screen) (Object) this);
		MenuScale.drawing = factor;
		context.pose().pushMatrix();
		context.pose().scale(factor, factor);
	}

	//? if <26.1.2 {
	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("RETURN"))
	//?} else {
	/*@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
	*///?}
	//? if <26.4 {
	private void aio$scaleDown(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo info) {
	//?} else {
	/*private void aio$scaleDown(GuiGraphics context, CallbackInfo info) {
	*///?}
		context.pose().popMatrix();
		MenuScale.drawing = 1.0F;
	}
}
