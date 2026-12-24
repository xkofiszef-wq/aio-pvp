package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import pl.kerf.project.render.OwnParticles;

/** Clear View: the splash of our own thrown bottle keeps its sound, only the particles are left out (see ParticleManagerMixin). */
@Mixin(LevelEventHandler.class)
public class OwnSplashMixin {
	private static final int SPLASH = 2002;
	private static final int INSTANT_SPLASH = 2007;

	@WrapMethod(method = "levelEvent")
	private void aio$ownSplash(int type, BlockPos pos, int data, Operation<Void> original) {
		OwnParticles.splashing = (type == SPLASH || type == INSTANT_SPLASH) && OwnParticles.ownSplash(pos);
		try {
			original.call(type, pos, data);
		} finally {
			OwnParticles.splashing = false;
		}
	}
}
