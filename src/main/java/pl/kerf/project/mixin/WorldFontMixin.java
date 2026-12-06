package pl.kerf.project.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.gui.MenuFont;

/** Napisy w świecie (nicki nad głowami) zawsze w czcionce gry, także gdy za nimi jest otwarte menu moda. */
@Mixin(GameRenderer.class)
public class WorldFontMixin {
	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void aio$worldFontStart(CallbackInfo ci) {
		MenuFont.suspended++;
	}

	@Inject(method = "renderLevel", at = @At("RETURN"))
	private void aio$worldFontEnd(CallbackInfo ci) {
		MenuFont.suspended = Math.max(0, MenuFont.suspended - 1);
	}
}
