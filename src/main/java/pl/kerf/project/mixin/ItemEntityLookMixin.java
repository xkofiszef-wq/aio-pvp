package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import pl.kerf.project.module.Modules;

/** Item Look: leżące itemy bez bujania i obracania, w wybranym rozmiarze. */
@Mixin(ItemEntityRenderer.class)
public class ItemEntityLookMixin {
	//? if <26.1.2 {
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";
	//?} else {
	/*private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
	*///?}

	/** Najniższy punkt bujania (sin = -1): item leży przy ziemi zamiast wisieć w powietrzu. */
	@ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(D)F"))
	private float aio$noBob(float sin) {
		return Modules.ITEM_LOOK.active(Modules.ITEM_LOOK.still) ? -1.0F : sin;
	}

	@ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
	private float aio$noSpin(float spin) {
		return Modules.ITEM_LOOK.active(Modules.ITEM_LOOK.still) ? 0.0F : spin;
	}

	@ModifyArg(
		method = SUBMIT, index = 0,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V")
	)
	private PoseStack aio$size(PoseStack pose) {
		if (Modules.ITEM_LOOK.on() && Modules.ITEM_LOOK.size.i() != 100) {
			float scale = Modules.ITEM_LOOK.size.f() / 100.0F;
			pose.scale(scale, scale, scale);
		}

		return pose;
	}
}
