package pl.kerf.project.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.kerf.project.gui.MenuFont;

/** Gładka czcionka menu: w otwartym menu moda domyślna czcionka gry zamienia się na Poppins (MenuFont). */
@Mixin(Font.class)
public class FontMixin {
	@ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
	private FontDescription aio$menuFont(FontDescription font) {
		if (!FontDescription.DEFAULT.equals(font)) {
			return font;
		}

		return MenuFont.hudActive() ? MenuFont.HUD : MenuFont.active() ? MenuFont.UI : font;
	}
}
