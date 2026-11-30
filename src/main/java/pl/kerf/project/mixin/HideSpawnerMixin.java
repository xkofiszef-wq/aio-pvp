package pl.kerf.project.mixin;

import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Hide: kręcący się mob w spawnerze. */
@Mixin(SpawnerRenderer.class)
public class HideSpawnerMixin {
	@Inject(method = "submit", at = @At("HEAD"), cancellable = true, require = 1, allow = 2)
	private void aio$hide(CallbackInfo ci) {
		if (Modules.HIDE.active(Modules.HIDE.spawner)) {
			ci.cancel();
		}
	}
}
