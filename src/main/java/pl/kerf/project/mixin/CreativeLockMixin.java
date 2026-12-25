package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
//? if <26.1.2 {
import net.minecraft.world.inventory.ClickType;
//?} else {
/*import net.minecraft.world.inventory.ContainerInput;
*///?}
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;

/** Lock Items in the creative inventory, which handles its clicks itself (survival windows: SurvivalMixin). */
@Mixin(CreativeModeInventoryScreen.class)
public class CreativeLockMixin {
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	//? if <26.1.2 {
	private void aio$lock(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
	//?} else if <26.4 {
	/*private void aio$lock(Slot slot, int slotId, int button, ContainerInput type, CallbackInfo ci) {
	*///?} else {
	/*private void aio$lock(net.minecraft.client.gui.components.inventory.SlotWidget widget, int slotId, int button, ContainerInput type, CallbackInfo ci) {
		Slot slot = widget == null ? null : widget.slot();
	*///?}
		var menu = ((CreativeModeInventoryScreen) (Object) this).getMenu();
		if (Modules.LOCK_ITEMS.guardClick(Minecraft.getInstance().player, menu, slot, slot == null, button, type.name())) {
			ci.cancel();
		}
	}
}
