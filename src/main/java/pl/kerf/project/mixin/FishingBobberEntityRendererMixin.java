package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

@Mixin(FishingHookRenderer.class)
public class FishingBobberEntityRendererMixin {
	/** Clear View: spławik cudzej wędki zaczepiony o ciebie nie zasłania ekranu. */
	@Inject(
		//? if <26.3 {
		method = "shouldRender(Lnet/minecraft/world/entity/projectile/FishingHook;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z",
		//?} else {
		/*method = "shouldRender(Lnet/minecraft/world/entity/projectile/FishingHook;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z",
		*///?}
		at = @At("HEAD"),
		cancellable = true
	)
	//? if <26.3 {
	private void aio$hideHookedOnMe(FishingHook bobber, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
	//?} else {
	/*private void aio$hideHookedOnMe(FishingHook bobber, Frustum frustum, double x, double y, double z, float tickProgress, CallbackInfoReturnable<Boolean> cir) {
	*///?}
		Minecraft client = Minecraft.getInstance();
		if (Modules.CLEAR_VIEW.on() && Modules.CLEAR_VIEW.bobber.on() && client.player != null && bobber.getHookedIn() == client.player) {
			cir.setReturnValue(false);
		}
	}

	/** Custom Fishing Line: kolor żyłki (vanilla: czarna). */
	@com.llamalad7.mixinextras.injector.ModifyExpressionValue(
		method = "stringVertex",
		at = @At(value = "CONSTANT", args = "intValue=-16777216")
	)
	private static int aio$lineColor(int color) {
		return Modules.FISHING_LINE.on() ? Modules.FISHING_LINE.color.argb() : color;
	}

	/** Custom Fishing Line: grubość żyłki. */
	@org.spongepowered.asm.mixin.injection.ModifyArg(
		method = "stringVertex",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setLineWidth(F)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
		index = 0
	)
	private static float aio$lineWidth(float width) {
		return Modules.FISHING_LINE.on() ? width * Modules.FISHING_LINE.thickness.f() : width;
	}
}
