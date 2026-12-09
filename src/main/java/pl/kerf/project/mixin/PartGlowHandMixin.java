package pl.kerf.project.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.ItemTracker;
import pl.kerf.project.render.PartGlow;

/** Item Tracker "tylko przedmiot": obrys samego itemu w ręce. */
@Mixin(ItemInHandLayer.class)
public class PartGlowHandMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"))
	private void aio$partGlowStart(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector collector, int light,
		CallbackInfo ci) {
		PartGlow.begin(state, arm == HumanoidArm.RIGHT ? ItemTracker.PART_RIGHT_HAND : ItemTracker.PART_LEFT_HAND);
	}

	@Inject(method = "submitArmWithItem", at = @At("RETURN"))
	private void aio$partGlowEnd(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector collector, int light,
		CallbackInfo ci) {
		PartGlow.end(state);
	}
}
