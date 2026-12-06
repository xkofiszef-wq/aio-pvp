package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

/** Survival: zabezpieczenia przed przypadkowym zepsuciem narzędzia, zdarciem kory i rozbiciem rosnącego ametystu. */
@Mixin(MultiPlayerGameMode.class)
public class SurvivalGameModeMixin {
	private static boolean aio$survival(Minecraft client) {
		return client.player != null && client.level != null && !client.player.getAbilities().instabuild;
	}

	@Inject(method = "startDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"), cancellable = true)
	private void aio$startBreak(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (aio$blocksBreak(pos)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "continueDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"), cancellable = true)
	private void aio$continueBreak(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (aio$blocksBreak(pos)) {
			cir.setReturnValue(false);
		}
	}

	private static boolean aio$blocksBreak(BlockPos pos) {
		Minecraft client = Minecraft.getInstance();
		if (!Modules.SURVIVAL.on() || !aio$survival(client)) {
			return false;
		}

		return Modules.SURVIVAL.protectsTool(client.player.getMainHandItem()) || Modules.SURVIVAL.protectsAmethyst(client.level.getBlockState(pos));
	}

	@Inject(method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
	private void aio$attack(Player player, Entity target, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (Modules.SURVIVAL.on() && aio$survival(client) && Modules.SURVIVAL.protectsTool(player.getMainHandItem())) {
			ci.cancel();
		}
	}

	@Inject(method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true)
	private void aio$useOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		Minecraft client = Minecraft.getInstance();
		// Shift omija zabezpieczenie: gdy naprawdę chcesz zedrzeć korę.
		if (Modules.SURVIVAL.on() && aio$survival(client) && !player.isShiftKeyDown()
			&& Modules.SURVIVAL.protectsLog(player.getItemInHand(hand), client.level.getBlockState(hit.getBlockPos()))) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
