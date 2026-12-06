package pl.kerf.project.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

/** Lock Items: Q i Ctrl+Q na hotbarze nie wyrzucą zablokowanego slotu (w 26.3 robi to SurvivalMixin). */
@Mixin(LocalPlayer.class)
public class LockDropMixin {
	//? if <26.3 {
	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void aio$lockDrop(boolean all, CallbackInfoReturnable<Boolean> cir) {
		if (Modules.LOCK_ITEMS.guardDrop((LocalPlayer) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
	//?}
}
