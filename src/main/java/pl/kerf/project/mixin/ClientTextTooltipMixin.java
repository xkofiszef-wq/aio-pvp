package pl.kerf.project.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Tooltips;

/** Better Tooltips: draws the food icon and saturation outline where the food line reserves space with markers. */
@Mixin(ClientTextTooltip.class)
public class ClientTextTooltipMixin {
	@Shadow
	@Final
	private FormattedCharSequence text;

	//? if <26.1.2 {
	@Inject(method = "renderText", at = @At("TAIL"))
	private void aio$icons(GuiGraphics context, Font font, int x, int y, CallbackInfo ci) {
	//?} else {
	/*@Inject(method = "extractText", at = @At("TAIL"))
	private void aio$icons(GuiGraphics context, Font font, int x, int y, CallbackInfo ci) {
	*///?}
		Tooltips.drawIcons(context, font, this.text, x, y);
	}
}
