package pl.kerf.project.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Inventory Blur: ekwipunki w grze dostają to samo rozmycie, co menu (vanilla przyciemnia je tylko gradientem). */
@Mixin(Screen.class)
public abstract class InventoryBlurMixin {
	//? if <26.1.2 {
	@Shadow
	protected abstract void renderBlurredBackground(GuiGraphics context);

	@Inject(method = "renderTransparentBackground", at = @At("HEAD"))
	//?} else {
	/*@Shadow
	protected abstract void extractBlurredBackground(GuiGraphics context);

	@Inject(method = "extractTransparentBackground", at = @At("HEAD"))
	*///?}
	private void aio$blur(GuiGraphics context, CallbackInfo ci) {
		if ((Object) this instanceof AbstractContainerScreen && Modules.INVENTORY_BLUR.on()) {
			//? if <26.1.2 {
			this.renderBlurredBackground(context);
			//?} else {
			/*this.extractBlurredBackground(context);
			*///?}
		}
	}
}
