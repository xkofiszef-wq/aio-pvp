package pl.kerf.project.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

/** Time & Weather: pogoda tylko w świecie klienta (w singleplayerze serwer używa tej samej klasy Level). */
@Mixin(Level.class)
public class WeatherMixin {
	@Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
	private void aio$rain(float partialTick, CallbackInfoReturnable<Float> cir) {
		int weather = this.aio$weather();
		if (weather > 0) {
			cir.setReturnValue(weather == 1 ? 0.0F : 1.0F);
		}
	}

	@Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
	private void aio$thunder(float partialTick, CallbackInfoReturnable<Float> cir) {
		int weather = this.aio$weather();
		if (weather > 0) {
			cir.setReturnValue(weather == 3 ? 1.0F : 0.0F);
		}
	}

	private int aio$weather() {
		return (Object) this instanceof ClientLevel && Modules.TIME_WEATHER.on() ? Modules.TIME_WEATHER.weather.get() : 0;
	}
}
