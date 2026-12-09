package pl.kerf.project.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.ItemTracker;
import pl.kerf.project.render.PartGlow;

/** Item Tracker "tylko przedmiot": obrys samego elementu zbroi z listy. */
@Mixin(HumanoidArmorLayer.class)
public class PartGlowArmorMixin {
	@Inject(method = "renderArmorPiece", at = @At("HEAD"))
	private void aio$partGlowStart(PoseStack poseStack, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		int part = switch (slot) {
			case HEAD -> ItemTracker.PART_HEAD;
			case CHEST -> ItemTracker.PART_CHEST;
			case LEGS -> ItemTracker.PART_LEGS;
			default -> ItemTracker.PART_FEET;
		};
		PartGlow.begin(state, part);
	}

	@Inject(method = "renderArmorPiece", at = @At("RETURN"))
	private void aio$partGlowEnd(PoseStack poseStack, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		PartGlow.end(state);
	}
}
