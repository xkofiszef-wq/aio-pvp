package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.render.PartGlow;

/**
 * Item Tracker "tylko przedmiot": encja bez obrysu całej postaci, ale ze świecącym itemem, też musi włączyć przebieg obrysu
 * w tej klatce. Od 26.4 gra sama sprawdza, czy coś ma obrys, i tej metody już nie ma (stąd require = 0).
 */
@Mixin(LevelRenderer.class)
public class PartGlowLevelMixin {
	@WrapOperation(
		method = "extractVisibleEntities",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;appearsGlowing()Z"),
		require = 0
	)
	private boolean aio$partGlowPass(EntityRenderState state, Operation<Boolean> original) {
		return original.call(state) || PartGlow.any(state);
	}
}
