package pl.kerf.project.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

/** Time & Weather: stała pora dnia u klienta. Od 26.1 czas świata liczą zegary (ClockManager), wcześniej dane poziomu. */
//? if <26.1.2 {
@Mixin(net.minecraft.client.multiplayer.ClientLevel.ClientLevelData.class)
//?} else if <26.3 {
/*@Mixin(net.minecraft.client.ClientClockManager.class)
*///?} else {
/*@Mixin(net.minecraft.client.ClientClockManager.ClientClockInstance.class)
*///?}
public class WorldTimeMixin {
	//? if <26.1.2 {
	@Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true)
	//?} else if <26.3 {
	/*@Inject(method = "getTotalTicks", at = @At("HEAD"), cancellable = true)
	*///?} else {
	/*@Inject(method = "totalTicks", at = @At("HEAD"), cancellable = true)
	*///?}
	private void aio$time(CallbackInfoReturnable<Long> cir) {
		if (Modules.TIME_WEATHER.on() && Modules.TIME_WEATHER.time.on()) {
			cir.setReturnValue(Modules.TIME_WEATHER.dayTicks());
		}
	}
}
