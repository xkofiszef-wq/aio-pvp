package pl.kerf.project.mixin;

import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.EnemyInfo;
import pl.kerf.project.module.Modules;

/**
 * Enemy Info: kolor wytrzymałości mnoży kolor warstwy zbroi (barwienie skórzanej zostaje, tylko pomnożone). Wzory (trim)
 * mają własny kolor poza getColorForLayer, więc zostają jak w vanilla; połysk zaklęć też.
 */
@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerTintMixin {
	@Inject(method = "getColorForLayer", at = @At("RETURN"), cancellable = true)
	private static void aio$armorTint(EquipmentClientInfo.Layer layer, int dye, CallbackInfoReturnable<Integer> cir) {
		int tint = EnemyInfo.armorRenderTint;
		if (tint != 0) {
			cir.setReturnValue(multiply(cir.getReturnValueI(), tint));
		}
	}

	// Pierwszy int to światło (oba warianty renderLayers; krótki przekazuje je do długiego, więc podmiana jest ta sama).
	@ModifyVariable(method = "renderLayers", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int aio$armorBright(int light) {
		return EnemyInfo.armorRenderTint != 0 && Modules.ENEMY_INFO.armorGlow.on() ? 0xF000F0 : light;
	}

	private static int multiply(int a, int b) {
		int alpha = (a >>> 24) * (b >>> 24) / 255;
		int red = (a >> 16 & 0xFF) * (b >> 16 & 0xFF) / 255;
		int green = (a >> 8 & 0xFF) * (b >> 8 & 0xFF) / 255;
		int blue = (a & 0xFF) * (b & 0xFF) / 255;
		return alpha << 24 | red << 16 | green << 8 | blue;
	}
}
