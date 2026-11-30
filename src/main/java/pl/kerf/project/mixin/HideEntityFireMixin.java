package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Hide: ogień na innych encjach (twój własny ogień ustawia Low Fire). */
@Mixin(EntityRenderer.class)
public class HideEntityFireMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void aio$noFire(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
		if (state.displayFireAnimation && entity != Minecraft.getInstance().player && Modules.HIDE.active(Modules.HIDE.entityFire)) {
			state.displayFireAnimation = false;
		}
	}
}
