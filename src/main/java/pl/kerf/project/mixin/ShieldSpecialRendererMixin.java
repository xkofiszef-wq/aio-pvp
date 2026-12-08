package pl.kerf.project.mixin;

import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.kerf.project.module.EnemyInfo;
import pl.kerf.project.module.Modules;

/**
 * Enemy Info: kolor modelu tarczy. Każde -1 w submit to biały kolor przekazywany do submitModel(Part)
 * (podstawa, płyta, połysk), więc podmiana tej stałej barwi tarczę we wszystkich wersjach. Wzory banera mają własne kolory.
 */
@Mixin(ShieldSpecialRenderer.class)
public class ShieldSpecialRendererMixin {
	// "submit*": obok właściwej metody jest mostek submit(Object, ...) bez stałych -1, więc zmienia się tylko właściwa.
	@ModifyConstant(method = "submit*", constant = @Constant(intValue = -1))
	private int aio$tint(int white) {
		return EnemyInfo.renderTint != 0 ? EnemyInfo.renderTint : white;
	}

	// Kolor mnoży się z ciemnym drewnem, więc w cieniu wychodzi brąz; pełne światło trzyma go czytelnym (pierwszy int to światło).
	@ModifyVariable(method = "submit*", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int aio$bright(int light) {
		return EnemyInfo.renderTint != 0 && Modules.ENEMY_INFO.glow.on() ? 0xF000F0 : light;
	}
}
