package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

/** Hide Foliage: wybrane bloki roślinne są niewidzialne w rysowaniu świata. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockRenderShapeMixin {
	@ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
	private RenderShape aio$hideFoliage(RenderShape shape) {
		if (shape != RenderShape.MODEL || !Modules.HIDE_FOLIAGE.on() && !Modules.CLEAR_GLASS.on()) {
			return shape;
		}

		BlockState state = (BlockState) (Object) this;
		return Modules.HIDE_FOLIAGE.hides(state) || Modules.CLEAR_GLASS.hides(state) ? RenderShape.INVISIBLE : shape;
	}
}
