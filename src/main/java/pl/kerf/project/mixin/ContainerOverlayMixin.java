package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.screen.ScreenExtras;

/**
 * Nakładki na ekranach z ekwipunkiem rysujemy na końcu render okna: po slotach, ale przed odroczonym tooltipem przedmiotu.
 * Zdarzenie afterRender z Fabric API odpala się dopiero po nim, więc nakładki lądowałyby nad tooltipem.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerOverlayMixin {
	//? if <26.1.2 {
	@Inject(method = "render", at = @At("TAIL"))
	private void aio$overlay(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		ScreenExtras.overlay(Minecraft.getInstance(), (AbstractContainerScreen<?>) (Object) this, context, mouseX, mouseY);
	}
	//?} else if <26.4 {
	/*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"))
	private void aio$overlay(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		ScreenExtras.overlay(Minecraft.getInstance(), (AbstractContainerScreen<?>) (Object) this, context, mouseX, mouseY);
	}
	*///?} else {
	/*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
	private void aio$overlay(GuiGraphics context, CallbackInfo ci) {
		ScreenExtras.overlay(Minecraft.getInstance(), (AbstractContainerScreen<?>) (Object) this, context, context.mouseX(), context.mouseY());
	}
	*///?}
}
