package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.HitColorTexture;
import pl.kerf.project.render.HitTracker;
import pl.kerf.project.render.LivingStateExt;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL")
	)
	private void aio$copyExtraState(LivingEntity entity, LivingEntityRenderState state, float tickProgress, CallbackInfo ci) {
		float hurtProgress = 0.0F;
		if (entity.deathTime > 0) {
			hurtProgress = 1.0F;
		} else if (entity.hurtTime > 0) {
			int max = entity.hurtDuration > 0 ? entity.hurtDuration : 10;
			hurtProgress = Math.max(0.0F, Math.min(1.0F, (entity.hurtTime - tickProgress) / max));
		}

		((LivingStateExt) state).aio$set(hurtProgress, entity.getHealth(), entity.getMaxHealth(), entity.getAbsorptionAmount());
		((LivingStateExt) state).aio$setAttackHit(HitTracker.recent(entity));
		// Wiersz Enemy Info składamy tylko dla graczy w zasięgu; reszta encji dostaje null (nic się nie rysuje).
		net.minecraft.network.chat.Component info = null;
		if (Modules.ENEMY_INFO.on() && entity instanceof net.minecraft.world.entity.Avatar) {
			Minecraft client = Minecraft.getInstance();
			double max = Modules.ENEMY_INFO.distance.get();
			// Without a name (some servers hide it) only a visible player gets the line: it would give away someone invisible.
			boolean shown = state.nameTag != null || entity instanceof net.minecraft.world.entity.player.Player && !entity.isInvisible() && !pl.kerf.project.render.HealthLabel.skipped(entity);
			if (shown && client.player != null && entity.distanceToSqr(client.player) <= max * max) {
				info = Modules.ENEMY_INFO.label(entity);
			}
		}

		((LivingStateExt) state).aio$setEnemyInfo(info);
		net.minecraft.network.chat.Component hearts = pl.kerf.project.render.HealthLabel.extra(entity, state.nameTag != null);
		((LivingStateExt) state).aio$setHearts(hearts);
		if ((hearts != null || info != null) && state.nameTag == null) {
			// Vanilla looks for the place of the name only when there is a name.
			state.nameTagAttachment = entity.getAttachments().getNullable(net.minecraft.world.entity.EntityAttachment.NAME_TAG, 0, entity.getYRot(tickProgress));
		}

		((LivingStateExt) state).aio$setArmorTint(Modules.ENEMY_INFO.armorTints(entity));
		// Item Tracker "tylko przedmiot": kolory części tylko, gdy encja nie świeci już cała (np. efekt Glowing).
		((LivingStateExt) state).aio$setPartGlow(state.outlineColor == 0 ? Modules.ITEM_TRACKER.partGlow(entity) : null);
	}

	/** Hearts over mobs and players without a visible name, and Enemy Info of such players; not see-through, so a wall covers them. */
	@Inject(
		//? if <26.1.2 {
		method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
		//?} else {
		/*method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		*///?}
		at = @At("TAIL")
	)
	//? if <26.1.2 {
	private void aio$hearts(LivingEntityRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.CameraRenderState camera, CallbackInfo ci) {
	//?} else {
	/*private void aio$hearts(LivingEntityRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.level.CameraRenderState camera, CallbackInfo ci) {
	*///?}
		net.minecraft.network.chat.Component hearts = ((LivingStateExt) state).aio$hearts();
		net.minecraft.network.chat.Component info = state.nameTag == null ? ((LivingStateExt) state).aio$enemyInfo() : null;
		if (hearts == null && info == null || state.nameTagAttachment == null) {
			return;
		}

		boolean label = state.nameTag != null || state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState avatar && avatar.scoreText != null;
		int y = label ? -10 : 0;
		if (hearts != null) {
			y += Modules.HEALTH.offset.i();
			aio$submit(state, matrices, queue, camera, hearts, y);
		}

		if (info != null) {
			// Next to the hearts when there are any, otherwise in their place.
			int side = hearts == null ? 0 : Modules.ENEMY_INFO.position.is(0) ? -10 : 10;
			aio$submit(state, matrices, queue, camera, info, y + side + Modules.ENEMY_INFO.offset.i());
		}
	}

	//? if <26.1.2 {
	private static void aio$submit(LivingEntityRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.CameraRenderState camera, net.minecraft.network.chat.Component text, int y) {
	//?} else {
	/*private static void aio$submit(LivingEntityRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.level.CameraRenderState camera, net.minecraft.network.chat.Component text, int y) {
	*///?}
		pl.kerf.project.render.HealthLabel.submitting = true;
		pl.kerf.project.render.HealthLabel.solid = true;
		try {
			//? if <26.2 {
			queue.submitNameTag(matrices, state.nameTagAttachment, y, text, false, state.lightCoords, state.distanceToCameraSq, camera);
			//?} else {
			/*queue.submitNameTag(matrices, state.nameTagAttachment, y, text, false, state.lightCoords, camera);
			*///?}
		} finally {
			pl.kerf.project.render.HealthLabel.submitting = false;
			pl.kerf.project.render.HealthLabel.solid = false;
		}
	}

	/**
	 * Name in 3rd Person: vanilla nie pokazuje nicku encji, z której patrzy kamera. Z funkcją, w trzeciej osobie,
	 * własny gracz nie jest traktowany jak kamera, więc nick się pojawia (reszta warunków vanilla zostaje).
	 */
	@ModifyExpressionValue(
		method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getCameraEntity()Lnet/minecraft/world/entity/Entity;")
	)
	private Entity aio$ownName(Entity camera, LivingEntity entity, double distance) {
		Minecraft client = Minecraft.getInstance();
		if (Modules.OWN_NAME.on() && entity == client.player && !client.options.getCameraType().isFirstPerson()) {
			return null;
		}

		return camera;
	}

	/** Tryb "zanikanie": zamiast stałego wiersza tekstury wybiera wiersz o kryciu zależnym od postępu efektu. */
	@Inject(method = "getOverlayCoords", at = @At("RETURN"), cancellable = true)
	private static void aio$fadeHitColor(LivingEntityRenderState state, float whiteOverlayProgress, CallbackInfoReturnable<Integer> cir) {
		// Hit Color koloruje tylko uderzenia: przy obrażeniach bez sprawcy (ogień, lawa, upadek) encja nie świeci się na czerwono.
		if (state.hasRedOverlay && Modules.HIT_COLOR.on() && !((LivingStateExt) state).aio$attackHit()) {
			cir.setReturnValue(OverlayTexture.pack(cir.getReturnValue() & 0xFFFF, 10));
			return;
		}

		if (state.hasRedOverlay && HitColorTexture.fading()) {
			int u = cir.getReturnValue() & 0xFFFF;
			cir.setReturnValue(OverlayTexture.pack(u, HitColorTexture.fadeRow(((LivingStateExt) state).aio$hurtProgress())));
		}
	}
}
