package pl.kerf.project.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.render.HudCache;

/** HUD Caching: ekran F3 nie trafia do tekstury HUD-u, tylko rysuje się na żywo co klatkę (HudCache.liveDebug). */
@Mixin(DebugScreenOverlay.class)
public class DebugOverlayCacheMixin {
	//? if <26.1.2 {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void aio$notCached(GuiGraphics context, CallbackInfo ci) {
	//?} else {
	/*@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void aio$notCached(GuiGraphics context, CallbackInfo ci) {
	*///?}
		if (HudCache.capturing) {
			ci.cancel();
		}
	}
}
