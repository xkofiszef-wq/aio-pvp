package pl.kerf.project.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pozycja okna i slot pod kursorem w ekranach z ekwipunkiem (wyszukiwarka, podgląd shulkera). */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
	@Accessor("leftPos")
	int aio$left();

	@Accessor("topPos")
	int aio$top();

	@Accessor("imageWidth")
	int aio$width();

	//? if <26.4 {
	@Accessor("hoveredSlot")
	Slot aio$hoveredSlot();
	//?} else {
	/*@org.spongepowered.asm.mixin.gen.Invoker("getHoveredSlot")
	net.minecraft.client.gui.components.inventory.SlotWidget aio$hoveredWidget();
	*///?}
}
