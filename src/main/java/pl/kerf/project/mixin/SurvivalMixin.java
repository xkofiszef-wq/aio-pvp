package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
//? if <26.1.2 {
import net.minecraft.world.inventory.ClickType;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.hud.ToolsStatsHud;
import pl.kerf.project.module.Modules;

/** Survival: Lock Items, Anti Break Tools, Anti Amethyst Mining, Anti Strip Log i licznik skopanych bloków. */
@Mixin(MultiPlayerGameMode.class)
public class SurvivalMixin {
	private static boolean aio$amethyst(BlockPos pos) {
		Minecraft client = Minecraft.getInstance();
		if (!Modules.ANTI_AMETHYST.on() || client.level == null) {
			return false;
		}

		BlockState state = client.level.getBlockState(pos);
		return state.is(Blocks.BUDDING_AMETHYST);
	}

	private static boolean aio$tool() {
		Minecraft client = Minecraft.getInstance();
		return client.player != null && Modules.ANTI_BREAK.protects(client.player.getMainHandItem());
	}

	@Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
	private void aio$guardStart(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (aio$tool() || aio$amethyst(pos)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
	private void aio$guardContinue(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (aio$tool() || aio$amethyst(pos)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void aio$count(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		Minecraft client = Minecraft.getInstance();
		if (cir.getReturnValueZ() && client.player != null) {
			ToolsStatsHud.blockMined(client.player.getMainHandItem());
		}
	}

	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void aio$guardAttack(Player player, Entity target, CallbackInfo ci) {
		if (Modules.ANTI_BREAK.protects(player.getMainHandItem())) {
			ci.cancel();
			return;
		}

		ToolsStatsHud.attacked(target, player.getMainHandItem());
	}

	@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
	private void aio$guardUseOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		ItemStack stack = player.getItemInHand(hand);
		if (Modules.ANTI_BREAK.protects(stack)) {
			cir.setReturnValue(InteractionResult.FAIL);
			return;
		}

		if (Modules.ANTI_STRIP.on() && !player.isShiftKeyDown() && stack.is(ItemTags.AXES)
			&& Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockState(hit.getBlockPos()).is(BlockTags.LOGS)) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}

	@Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
	private void aio$guardUse(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (Modules.ANTI_BREAK.protects(player.getItemInHand(hand))) {
			cir.setReturnValue(InteractionResult.FAIL);
		}
	}

	//? if <26.1.2 {
	@Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
	private void aio$lockClick(int containerId, int slotNum, int buttonNum, ClickType type, Player player, CallbackInfo ci) {
		if (Modules.LOCK_ITEMS.guardClick(player, slotNum, type == ClickType.THROW, type == ClickType.PICKUP, type == ClickType.QUICK_MOVE || type == ClickType.SWAP)) {
			ci.cancel();
		}
	}
	//?} else {
	/*@Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
	private void aio$lockClick(int containerId, int slotNum, int buttonNum, net.minecraft.world.inventory.ContainerInput type, Player player, CallbackInfo ci) {
		if (Modules.LOCK_ITEMS.guardClick(player, slotNum, type == net.minecraft.world.inventory.ContainerInput.THROW, type == net.minecraft.world.inventory.ContainerInput.PICKUP,
			type == net.minecraft.world.inventory.ContainerInput.QUICK_MOVE || type == net.minecraft.world.inventory.ContainerInput.SWAP)) {
			ci.cancel();
		}
	}
	*///?}

	//? if >=26.3 {
	/*@Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
	private void aio$lockDrop(LocalPlayer player, boolean all, CallbackInfo ci) {
		if (Modules.LOCK_ITEMS.guardDrop(player)) {
			ci.cancel();
		}
	}
	*///?}
}
