package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.AioPvp;
import pl.kerf.project.render.TextureDownscaler;

/** Texture Downscaler: podmienia obraz i rozmiar klatki sprite'a, zanim konstruktor je zapamięta. */
@Mixin(SpriteContents.class)
public class SpriteDownscaleMixin {
	@Inject(method = "<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V", at = @At("HEAD"))
	private static void aio$downscale(Identifier name, FrameSize size, NativeImage image, Optional<AnimationMetadataSection> animation, List<MetadataSectionType.WithValue<?>> metadata, Optional<TextureMetadataSection> texture, CallbackInfo ci,
		@Local(argsOnly = true) LocalRef<FrameSize> sizeRef, @Local(argsOnly = true) LocalRef<NativeImage> imageRef) {
		try {
			int target = TextureDownscaler.target(name);
			if (target <= 0) {
				return;
			}

			NativeImage small = TextureDownscaler.shrink(image, size, target);
			if (small == null) {
				return;
			}

			int factor = image.getWidth() / small.getWidth();
			sizeRef.set(new FrameSize(size.width() / factor, size.height() / factor));
			imageRef.set(small);
			image.close();
		} catch (Throwable t) {
			// Zła tekstura nie może wywrócić wczytywania: zostaje oryginał.
			AioPvp.LOGGER.warn("Texture downscale skipped for {}", name, t);
		}
	}
}
