package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if <26.1.2 {
import net.minecraft.client.renderer.LightTexture;
//?} else {
/*import net.minecraft.client.renderer.LightmapRenderStateExtractor;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;
//? if >=26.1.2 {
/*import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}
import pl.kerf.project.module.Modules;

//? if <26.1.2 {
@Mixin(LightTexture.class)
//?} else {
/*@Mixin(LightmapRenderStateExtractor.class)
*///?}
public class LightmapTextureManagerMixin {
	/** Podmienia gammę tylko w obliczeniach lightmapy; suwak jasności w opcjach gry zostaje nietknięty. */
	@ModifyExpressionValue(
		//? if <26.1.2 {
		method = "updateLightTexture",
		//?} else {
		/*method = "extract",
		*///?}
		slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;")),
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0)
	)
	private Object aio$fullbright(Object gamma) {
		return Modules.FULLBRIGHT.on() ? (Object) Double.valueOf(Modules.FULLBRIGHT.brightness.get() / 100.0) : gamma;
	}

	/** Gamma nie rozjaśni miejsc z zerowym światłem (jaskinie bez światła blokowego i nieba zostają czarne), więc podnosimy minimum światła otoczenia. */
	//? if <26.1.2 {
	@ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ambientLight()F", ordinal = 0))
	private float aio$fullbrightFloor(float ambient) {
		return Modules.FULLBRIGHT.on() ? Math.max(ambient, Modules.FULLBRIGHT.ambientFloor()) : ambient;
	}
	//?} else {
	/*@Inject(method = "extract", at = @At("TAIL"))
	private void aio$fullbrightFloor(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
		if (state.needsUpdate && Modules.FULLBRIGHT.on()) {
			float floor = Modules.FULLBRIGHT.ambientFloor();
			state.ambientColor = new Vector3f(
				Math.max(state.ambientColor.x(), floor), Math.max(state.ambientColor.y(), floor), Math.max(state.ambientColor.z(), floor)
			);
		}
	}
	*///?}
}
