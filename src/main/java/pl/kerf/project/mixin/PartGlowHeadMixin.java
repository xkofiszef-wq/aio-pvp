package pl.kerf.project.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.ItemTracker;
import pl.kerf.project.render.PartGlow;

/** Item Tracker "tylko przedmiot": item na głowie, który nie jest zbroją (głowa, dynia, custom czapka z serwera). */
@Mixin(CustomHeadLayer.class)
public class PartGlowHeadMixin {
	private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;FF)V";

	@Inject(method = SUBMIT, at = @At("HEAD"))
	private void aio$partGlowStart(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
		PartGlow.begin(state, ItemTracker.PART_HEAD);
	}

	@Inject(method = SUBMIT, at = @At("RETURN"))
	private void aio$partGlowEnd(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
		PartGlow.end(state);
	}
}
