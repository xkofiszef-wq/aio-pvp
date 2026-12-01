package pl.kerf.project.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.kerf.project.module.Modules;

/** Item Look: błysk zaklęcia na miksturach (hasFoil służy tylko do rysowania). */
@Mixin(ItemStack.class)
public class ShinyPotionsMixin {
	@Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
	private void aio$shiny(CallbackInfoReturnable<Boolean> cir) {
		ItemStack stack = (ItemStack) (Object) this;
		if (Modules.ITEM_PHYSICS.active(Modules.ITEM_PHYSICS.shinyPotions)
			&& (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))) {
			cir.setReturnValue(true);
		}
	}
}
