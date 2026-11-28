package pl.kerf.project.mixin;

import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Edytor notatek party: zaznaczenie i kursor wielolinijkowego pola (do przycisków pogrubienia, podkreślenia i koloru). */
@Mixin(MultiLineEditBox.class)
public interface MultiLineEditBoxAccessor {
	@Accessor("textField")
	MultilineTextField aio$textField();
}
