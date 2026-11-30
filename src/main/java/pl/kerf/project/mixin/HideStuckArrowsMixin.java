package pl.kerf.project.mixin;

import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Hide: strzały i żądła wbite w graczy. */
@Mixin(StuckInBodyLayer.class)
public class HideStuckArrowsMixin {
	@Inject(method = "submit", at = @At("HEAD"), cancellable = true, require = 1, allow = 2)
	private void aio$hide(CallbackInfo ci) {
		if (Modules.HIDE.active(Modules.HIDE.stuckArrows)) {
			ci.cancel();
		}
	}
}
