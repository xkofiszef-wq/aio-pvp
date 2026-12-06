package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

/** Zoom: zmienia kąt widzenia świata (nie ręki). W 26.x kąt liczy kamera, wcześniej GameRenderer. */
//? if <26.1.2 {
@Mixin(GameRenderer.class)
//?} else {
/*@Mixin(Camera.class)
*///?}
public class ZoomMixin {
	//? if <26.1.2 {
	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float aio$zoom(float fov, Camera camera, float tickProgress, boolean changingFov) {
		return changingFov ? Modules.ZOOM.apply(fov) : fov;
	}
	//?} else {
	/*@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float aio$zoom(float fov, float tickProgress) {
		return Modules.ZOOM.apply(fov);
	}
	*///?}
}
