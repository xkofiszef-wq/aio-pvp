package pl.kerf.project.mixin;

//? if <26.3 {
import com.mojang.blaze3d.textures.FilterMode;
//?} else {
/*import com.mojang.renderpearl.api.textures.FilterMode;
*///?}
import net.minecraft.client.gui.font.TextRenderable;
//? if <26.1.2 {
import net.minecraft.client.gui.render.state.GlyphRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.gui.GlyphRenderState;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import pl.kerf.project.gui.MenuFont;

/**
 * Gładka czcionka menu: gra rysuje litery bez wygładzania (NEAREST), więc litera postawiona między pikselami ekranu
 * albo lekko przeskalowana robi się poszarpana. Dla liter Poppins menu włączamy wygładzanie (LINEAR); reszta bez zmian.
 */
@Mixin(GlyphRenderState.class)
public class GlyphRenderStateMixin {
	@Shadow
	@Final
	private TextRenderable renderable;

	@ModifyArg(method = "textureSetup", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(L" + MenuFont.FILTER_MODE + ";)L" + MenuFont.GPU_SAMPLER + ";"))
	private FilterMode aio$smoothMenuFont(FilterMode mode) {
		return MenuFont.SMOOTH_TEXTURES.contains(this.renderable.textureView()) ? FilterMode.LINEAR : mode;
	}
}
