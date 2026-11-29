package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.gui.MenuScale;

/** Skala menu: pozycja myszy w powiększonym ekranie menu moda (obie drogi, którymi gra ją liczy, przechodzą tędy). */
@Mixin(MouseHandler.class)
public class MouseScaleMixin {
	@ModifyReturnValue(method = "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D", at = @At("RETURN"))
	private static double aio$menuX(double x) {
		return MenuScale.mouse(x);
	}

	@ModifyReturnValue(method = "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;D)D", at = @At("RETURN"))
	private static double aio$menuY(double y) {
		return MenuScale.mouse(y);
	}
}
