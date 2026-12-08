//? if >=26.4 {
/*package pl.kerf.project.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/^* 26.4 trzyma kursor w GuiGraphicsExtractor (final), a osadzone ekrany potrzebują go przesuniętego. ^/
@Mixin(GuiGraphicsExtractor.class)
public interface ExtractorMouseAccessor {
	@Mutable
	@Accessor("mouseX")
	void aio$setMouseX(int x);

	@Mutable
	@Accessor("mouseY")
	void aio$setMouseY(int y);
}
*///?}
