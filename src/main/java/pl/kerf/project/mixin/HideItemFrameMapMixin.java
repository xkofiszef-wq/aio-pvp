package pl.kerf.project.mixin;

import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Hide: mapy w ramkach (ramka zostaje pusta; ściany map potrafią mocno zbić FPS). */
@Mixin(ItemFrameRenderer.class)
public class HideItemFrameMapMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("TAIL"))
	private void aio$hideMap(ItemFrame frame, ItemFrameRenderState state, float partialTick, CallbackInfo ci) {
		if (state.mapId != null && Modules.HIDE.active(Modules.HIDE.frameMaps)) {
			state.mapId = null;
			state.item.clear();
		}
	}
}
