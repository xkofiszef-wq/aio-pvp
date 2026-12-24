package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import pl.kerf.project.gui.MenuFont;

/**
 * Polydium remembers the width and the glyphs of a text by the text alone, so "64" measured in the menu font also
 * moved the item counts in chests. High priority: these wrappers must run before the lookup in its caches.
 */
@Mixin(value = Font.class, priority = 2000)
public class FontCacheMixin {
	@WrapMethod(method = "width(Ljava/lang/String;)I")
	private int aio$width(String text, Operation<Integer> original) {
		MenuFont.syncCaches();
		return original.call(text);
	}

	@WrapMethod(method = "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;")
	private Font.PreparedText aio$prepare(String text, float x, float y, int color, boolean shadow, int background, Operation<Font.PreparedText> original) {
		MenuFont.syncCaches();
		return original.call(text, x, y, color, shadow, background);
	}

	@WrapMethod(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;")
	private Font.PreparedText aio$prepare(FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background, Operation<Font.PreparedText> original) {
		MenuFont.syncCaches();
		return original.call(text, x, y, color, shadow, includeEmpty, background);
	}
}
