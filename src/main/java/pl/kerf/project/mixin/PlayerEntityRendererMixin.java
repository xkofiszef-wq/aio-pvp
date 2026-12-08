package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//? if <26.1.2 {
import net.minecraft.client.renderer.state.CameraRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?}
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.HealthLabel;
import pl.kerf.project.render.LivingStateExt;

@Mixin(AvatarRenderer.class)
public class PlayerEntityRendererMixin {
	/**
	 * Shield Fix (MC-238293): poza używania (tarcza, łuk, kusza, trójząb, luneta) rysuje się tylko gdy
	 * getItemUseTimeLeft() > 0. Gracz śledzony od połowy używania ma ten licznik = 0 (stan nie dosłany przy
	 * dołączeniu), choć flaga "używa" jest ustawiona. Wtedy udajemy dodatni licznik, żeby poza się pokazała.
	 */
	@ModifyExpressionValue(
		method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Avatar;getUseItemRemainingTicks()I")
	)
	private static int aio$fixUseAnim(int useTimeLeft, Avatar player, ItemStack stack, InteractionHand hand) {
		if (useTimeLeft <= 0 && Modules.SHIELD.animFix() && player.isUsingItem() && player.getUsedItemHand() == hand) {
			return 1;
		}

		return useTimeLeft;
	}

	/**
	 * Shield Delay Fix: tarcza realnie blokuje dopiero po block_delay (vanilla 5 ticków), ale pozę bloku vanilla
	 * pokazuje od razu. Dopóki nie minął delay, pokazujemy zwykłe trzymanie (ITEM), nie blok. Pomija wymuszony
	 * przypadek z MC-238293 (itemUseTimeLeft == 0), bo tam gracz blokuje już od dawna.
	 */
	@ModifyReturnValue(
		method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
		at = @At("RETURN")
	)
	private static HumanoidModel.ArmPose aio$shieldDelay(HumanoidModel.ArmPose pose, Avatar player, ItemStack stack, InteractionHand hand) {
		if (pose == HumanoidModel.ArmPose.BLOCK && Modules.SHIELD.delayFix() && player.getUseItemRemainingTicks() > 0) {
			BlocksAttacks blocks = stack.get(DataComponents.BLOCKS_ATTACKS);
			int delay = blocks != null ? blocks.blockDelayTicks() : 5;
			if (player.getTicksUsingItem() < delay) {
				return HumanoidModel.ArmPose.ITEM;
			}
		}

		return pose;
	}
	/** Dodatkowa etykieta ze zdrowiem, w tej samej macierzy co nick (więc uwzględnia wiersz punktacji pod nickiem). */
	@Inject(
		//? if <26.1.2 {
		method = "submitNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
		//?} else {
		/*method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		*///?}
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V")
	)
	private void aio$healthLabel(AvatarRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
		Modules.Health module = Modules.HEALTH;
		if (!module.on() || state.nameTag == null
			|| state.distanceToCameraSq > module.distance.get() * module.distance.get()) {
			return;
		}

		LivingStateExt ext = (LivingStateExt) state;
		//? if <26.1.2 {
		// Etykiety mają oś Y w dół: -10 to wiersz nad nickiem, +10 pod nim. Punktacja serwera pod nickiem
		// (state.playerName, np. "20 ❤") zajmuje wiersz pod nickiem, więc wtedy serca schodzą o wiersz niżej, pod nią.
		int below = state.scoreText != null ? 20 : 10;
		int y = (state.showExtraEars ? -10 : 0) + (module.position.is(0) ? -10 : below) + module.offset.i();
		//?} else {
		/*// Etykiety mają oś Y w dół. W 26.x gra liczy od dołu: wiersz pod nickiem (scoreText, np. wynik albo "NPC")
		// jest w pozycji 0, a nick o wiersz wyżej. Serca "nad" idą wiersz nad nickiem, "pod" - wiersz pod najniższą etykietą.
		int above = state.scoreText != null ? -20 : -10;
		int y = (state.showExtraEars ? -10 : 0) + (module.position.is(0) ? above : 10) + module.offset.i();
		*///?}
		HealthLabel.submitting = true;
		try {
			queue.submitNameTag(
				matrices, state.nameTagAttachment, y, HealthLabel.build(ext.aio$health(), ext.aio$maxHealth(), ext.aio$absorption()),
				//? if <26.2 {
				!state.isDiscrete, state.lightCoords, state.distanceToCameraSq, camera
				//?} else {
				/*!state.isDiscrete, state.lightCoords, camera
				*///?}
			);
		} finally {
			HealthLabel.submitting = false;
		}
	}

	/**
	 * Enemy Info: wiersz z tarczą, jabłkiem i efektami. Stoi o wiersz dalej od nicku niż serca, gdy serca są po tej samej stronie,
	 * żeby się nie nakładały.
	 */
	@Inject(
		//? if <26.1.2 {
		method = "submitNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
		//?} else {
		/*method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		*///?}
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V")
	)
	private void aio$enemyInfo(AvatarRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
		net.minecraft.network.chat.Component info = ((LivingStateExt) state).aio$enemyInfo();
		if (info == null || state.nameTag == null) {
			return;
		}

		Modules.Health health = Modules.HEALTH;
		boolean above = Modules.ENEMY_INFO.position.is(0);
		// Serca po tej samej stronie i w zasięgu: przesuwamy się o kolejny wiersz, razem z ich własnym przesunięciem.
		boolean hearts = health.on() && health.position.is(0) == above
			&& state.distanceToCameraSq <= health.distance.get() * health.distance.get();
		//? if <26.1.2 {
		int below = state.scoreText != null ? 20 : 10;
		int y = (state.showExtraEars ? -10 : 0) + (above ? (hearts ? -20 : -10) : (hearts ? below + 10 : below)) + (hearts ? health.offset.i() : 0) + Modules.ENEMY_INFO.offset.i();
		//?} else {
		/*int top = state.scoreText != null ? -20 : -10;
		int y = (state.showExtraEars ? -10 : 0) + (above ? (hearts ? top - 10 : top) : (hearts ? 20 : 10)) + (hearts ? health.offset.i() : 0) + Modules.ENEMY_INFO.offset.i();
		*///?}
		HealthLabel.submitting = true;
		try {
			queue.submitNameTag(
				matrices, state.nameTagAttachment, y, info,
				//? if <26.2 {
				!state.isDiscrete, state.lightCoords, state.distanceToCameraSq, camera
				//?} else {
				/*!state.isDiscrete, state.lightCoords, camera
				*///?}
			);
		} finally {
			HealthLabel.submitting = false;
		}
	}
}
