package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.PvpLook;

/**
 * Item Physics: leżące itemy bez bujania i obracania. W trybie "Fizyka" item leży płasko na ziemi (obrócony o stały kąt
 * z jego losowej fazy), w trybie 2D jest płaskim obrazkiem zwróconym do gracza. Rozmiar działa w każdym trybie.
 */
@Mixin(ItemEntityRenderer.class)
public class ItemPhysicsMixin {
	//? if <26.1.2 {
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";
	//?} else {
	/*private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";
	*///?}

	/** Najniższy punkt bujania (sin = -1): item stoi nisko zamiast wisieć w powietrzu. */
	@ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(D)F"))
	private float aio$noBob(float sin) {
		return Modules.ITEM_PHYSICS.still() ? -1.0F : sin;
	}

	@ModifyExpressionValue(method = SUBMIT, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
	private float aio$noSpin(float spin) {
		return Modules.ITEM_PHYSICS.still() ? 0.0F : spin;
	}

	@WrapOperation(
		method = SUBMIT,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V")
	)
	private void aio$physics(PoseStack pose, SubmitNodeCollector collector, int count, ItemClusterRenderState state, RandomSource random, AABB box, Operation<Void> original) {
		PvpLook.ItemPhysics module = Modules.ITEM_PHYSICS;
		if (module.on()) {
			if (module.size.i() != 100) {
				float scale = module.size.f() / 100.0F;
				pose.scale(scale, scale, scale);
			}

			// Wysokość środka modelu nad ziemią przy wyłączonym bujaniu (patrz render w grze: -minY + 1/16).
			double centerHeight = -box.minY + 0.0625;
			if (module.mode.get() == PvpLook.ItemPhysics.MODE_PHYSICS) {
				// Obrót o 90° w osi X kładzie model płasko, więc dawna grubość (oś Z) staje się wysokością: opuszczamy go na ziemię.
				float yaw = state instanceof ItemEntityRenderState entity ? entity.bobOffset : 0.0F;
				pose.translate(0.0, box.maxZ + 0.001 - centerHeight, 0.0);
				rotate(pose, new Quaternionf().rotateY(yaw).rotateX((float) (Math.PI / 2.0)));
			} else if (module.mode.get() == PvpLook.ItemPhysics.MODE_FLAT_2D && !state.item.usesBlockLight()) {
				// Płaski obrazek patrzy prosto w kamerę (w głowę gracza, także z góry i z dołu): pozycja itemu względem kamery to przesunięcie na stosie.
				// Bloki (modele 3D) zostają bryłami: spłaszczone wyglądały jak cienkie plastry.
				org.joml.Vector3f at = pose.last().pose().getTranslation(new org.joml.Vector3f());
				float length = at.length();
				if (length > 1.0E-3F) {
					float yaw = (float) Math.atan2(-at.x, -at.z);
					float pitch = (float) Math.asin(Math.max(-1.0F, Math.min(1.0F, -at.y / length)));
					rotate(pose, new Quaternionf().rotateY(yaw).rotateX(-pitch));
					pose.scale(1.0F, 1.0F, 0.1F);
				}
			}
		}

		original.call(pose, collector, count, state, random, box);
	}

	private static void rotate(PoseStack pose, Quaternionf rotation) {
		//? if <26.3 {
		pose.mulPose(rotation);
		//?} else {
		/*pose.rotate(rotation);
		*///?}
	}
}
