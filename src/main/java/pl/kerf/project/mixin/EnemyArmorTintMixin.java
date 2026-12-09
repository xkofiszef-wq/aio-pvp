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
import pl.kerf.project.module.EnemyInfo;
import pl.kerf.project.render.LivingStateExt;

/** Enemy Info: na czas rysowania jednego elementu zbroi innego gracza kolor wg jego wytrzymałości (czytany przez EquipmentLayerTintMixin). */
@Mixin(HumanoidArmorLayer.class)
public class EnemyArmorTintMixin {
	@Inject(method = "renderArmorPiece", at = @At("HEAD"))
	private void aio$armorTintStart(PoseStack poseStack, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		int[] tints = ((LivingStateExt) state).aio$armorTint();
		EnemyInfo.armorRenderTint = tints == null ? 0 : tints[EnemyInfo.armorSlot(slot)];
	}

	@Inject(method = "renderArmorPiece", at = @At("RETURN"))
	private void aio$armorTintEnd(PoseStack poseStack, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		EnemyInfo.armorRenderTint = 0;
	}
}
