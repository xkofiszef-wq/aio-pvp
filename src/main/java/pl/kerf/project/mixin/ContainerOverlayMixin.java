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
 * Overlays on container windows: after the slots, before the item on the cursor and the tooltip. Windows with a recipe book
 * (player inventory, crafting table, furnaces) do not call the render of AbstractContainerScreen, but every window draws the carried item.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerOverlayMixin {
	//? if <26.1.2 {
	@Inject(method = "renderCarriedItem", at = @At("HEAD"))
	private void aio$overlay(GuiGraphics context, int mouseX, int mouseY, CallbackInfo ci) {
	//?} else if <26.4 {
	/*@Inject(method = "extractCarriedItem", at = @At("HEAD"))
	private void aio$overlay(GuiGraphics context, int mouseX, int mouseY, CallbackInfo ci) {
	*///?} else {
	/*@Inject(method = "extractCarriedItem", at = @At("HEAD"))
	private void aio$overlay(GuiGraphics context, CallbackInfo ci) {
		int mouseX = context.mouseX();
		int mouseY = context.mouseY();
	*///?}
		ScreenExtras.overlay(Minecraft.getInstance(), (AbstractContainerScreen<?>) (Object) this, context, mouseX, mouseY);
	}
}
