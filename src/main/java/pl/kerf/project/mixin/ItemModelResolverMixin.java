package pl.kerf.project.mixin;

import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.ItemTintExt;

/**
 * Enemy Info: tarcza w ręce gracza dostaje kolor stanu (gotowa / zbita). updateForTopItem woła i trzecia osoba
 * (przez updateForLiving), i pierwsza osoba, więc jedno miejsce obejmuje obie; GUI i przedmioty na ziemi odpadają na kontekście.
 */
@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
	@Inject(method = "updateForTopItem", at = @At("TAIL"))
	private void aio$shieldTint(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
		if (owner instanceof LivingEntity entity && inHand(context) && stack.has(DataComponents.BLOCKS_ATTACKS)) {
			((ItemTintExt) state).aio$setTint(Modules.ENEMY_INFO.shieldTint(entity, stack));
		}
	}

	private static boolean inHand(ItemDisplayContext context) {
		return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
			|| context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
	}
}
