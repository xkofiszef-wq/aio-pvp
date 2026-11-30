package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

/** Hide: szron na ekranie w sypkim śniegu. Na kliencie procent zamarznięcia służy tylko do nakładki. */
@Mixin(Entity.class)
public class HideFrostMixin {
	@Inject(method = "getPercentFrozen", at = @At("HEAD"), cancellable = true)
	private void aio$noFrost(CallbackInfoReturnable<Float> cir) {
		if ((Object) this == Minecraft.getInstance().player && Modules.HIDE.active(Modules.HIDE.frost)) {
			cir.setReturnValue(0.0F);
		}
	}
}
