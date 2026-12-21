package pl.kerf.project.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Custom F3: zamiast stałych kolumn rysuje linie ekranu F3 jako bloki ułożone w edytorze, z kolorami. */
@Mixin(DebugScreenOverlay.class)
public class DebugScreenMixin {
	@Shadow
	@Final
	private Font font;

	private List<String> aio$leftLines = List.of();

	//? if <26.1.2 {
	@Inject(method = "renderLines", at = @At("HEAD"), cancellable = true)
	private void aio$lines(GuiGraphics context, List<String> lines, boolean left, CallbackInfo ci) {
		this.aio$draw(context, lines, left, ci);
	}
	//?} else if <26.3 {
	/*@Inject(method = "extractLines", at = @At("HEAD"), cancellable = true)
	private void aio$lines(GuiGraphics context, List<String> lines, boolean left, CallbackInfo ci) {
		this.aio$draw(context, lines, left, ci);
	}
	*///?} else if <26.4 {
	/*@Inject(method = "extractLines", at = @At("HEAD"), cancellable = true)
	private void aio$lines(GuiGraphics context, List<String> lines, boolean left, int unused, CallbackInfo ci) {
		this.aio$draw(context, lines, left, ci);
	}
	*///?}

	//? if <26.4 {
	private void aio$draw(GuiGraphics context, List<String> lines, boolean left, CallbackInfo ci) {
		// The game draws the left column first and the right one second; the blocks need both lists at once.
		if (left) {
			this.aio$leftLines = new ArrayList<>(lines);
			if (Modules.CUSTOM_F3.on()) {
				ci.cancel();
			}

			return;
		}

		List<String> all = new ArrayList<>(this.aio$leftLines);
		all.addAll(lines);
		this.aio$leftLines = List.of();
		Modules.CUSTOM_F3.capture(all);
		if (Modules.CUSTOM_F3.on()) {
			ci.cancel();
			Modules.CUSTOM_F3.render(context, this.font, all);
		}
	}
	//?}
}
