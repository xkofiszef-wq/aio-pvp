//? if >=26.4 {
/*package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * Hit Color (26.4): vanilla zamyka teksturę overlay zaraz po wysłaniu pikseli (zostaje tylko widok), a do zamkniętej
 * tekstury nie da się już pisać. Zostawiamy ją otwartą, żeby HitColorTexture mógł podmienić kolor trafienia, i zamykamy razem z widokiem.
 ^/
@Mixin(OverlayTexture.class)
public class OverlayTextureMixin {
	@Shadow
	@Final
	private GpuTextureView textureView;

	@WrapWithCondition(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/textures/GpuTexture;close()V"))
	private boolean aio$keepTextureOpen(GpuTexture texture) {
		return false;
	}

	@Inject(method = "close", at = @At("TAIL"))
	private void aio$closeTexture(CallbackInfo ci) {
		this.textureView.texture().close();
	}
}
*///?}
