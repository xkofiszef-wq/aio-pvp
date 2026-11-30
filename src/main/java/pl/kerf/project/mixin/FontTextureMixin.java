package pl.kerf.project.mixin;

import java.util.function.Supplier;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.gui.MenuFont;

/** Gładka czcionka menu: zapamiętuje tekstury z literami Poppins, żeby GlyphRenderStateMixin rysował je z wygładzaniem. */
@Mixin(FontTexture.class)
public class FontTextureMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void aio$rememberMenuFont(Supplier<String> label, GlyphRenderTypes renderTypes, boolean colored, CallbackInfo ci) {
		if (label.get().startsWith("aio_pvp:ui")) {
			MenuFont.SMOOTH_TEXTURES.add(((AbstractTexture) (Object) this).getTextureView());
		}
	}
}
