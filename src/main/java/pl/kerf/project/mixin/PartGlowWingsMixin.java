package pl.kerf.project.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.ItemTracker;
import pl.kerf.project.render.PartGlow;

/** Item Tracker "tylko przedmiot": elytra (slot napierśnika) świeci jak element zbroi. */
@Mixin(WingsLayer.class)
public class PartGlowWingsMixin {
	private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V";

	@Inject(method = SUBMIT, at = @At("HEAD"))
	private void aio$partGlowStart(PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidRenderState state, float yRot, float xRot, CallbackInfo ci) {
		PartGlow.begin(state, ItemTracker.PART_CHEST);
	}

	@Inject(method = SUBMIT, at = @At("RETURN"))
	private void aio$partGlowEnd(PoseStack poseStack, SubmitNodeCollector collector, int light, HumanoidRenderState state, float yRot, float xRot, CallbackInfo ci) {
		PartGlow.end(state);
	}
}
