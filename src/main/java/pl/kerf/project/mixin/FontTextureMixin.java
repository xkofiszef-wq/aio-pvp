package pl.kerf.project.mixin;

//? if <26.4 {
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
//?} else {
/*import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.gui.MenuFont;

/^* Gładka czcionka menu (26.4): tekstura siedzi w TextureResources, a rozpoznajemy ją po id czcionki moda. ^/
@Mixin(FontTexture.class)
public class FontTextureMixin {
	@Shadow
	private TextureResources texture;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void aio$rememberMenuFont(TextureManager textureManager, Identifier textureId, GlyphRenderTypes renderTypes, boolean colored, CallbackInfo ci) {
		if (textureId.toString().contains("aio_pvp") && textureId.getPath().contains("ui")) {
			MenuFont.SMOOTH_TEXTURES.add(this.texture.textureView());
		}
	}
}
*///?}
