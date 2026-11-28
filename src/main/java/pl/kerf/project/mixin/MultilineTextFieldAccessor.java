package pl.kerf.project.mixin;

import net.minecraft.client.gui.components.MultilineTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Edytor notatek party: drugi koniec zaznaczenia (pierwszy to publiczne cursor()). */
@Mixin(MultilineTextField.class)
public interface MultilineTextFieldAccessor {
	@Accessor("selectCursor")
	int aio$selectCursor();
}
