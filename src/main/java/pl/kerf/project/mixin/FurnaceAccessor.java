package pl.kerf.project.mixin;

import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Jade: smelting progress and fuel of a furnace (private fields, read from the server in singleplayer). */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceAccessor {
	@Accessor("litTimeRemaining")
	int aio$litTime();

	@Accessor("litTotalTime")
	int aio$litTotal();

	@Accessor("cookingTimer")
	int aio$cookTime();

	@Accessor("cookingTotalTime")
	int aio$cookTotal();

	@Accessor("quickCheck")
	RecipeManager.CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe> aio$recipes();
}
