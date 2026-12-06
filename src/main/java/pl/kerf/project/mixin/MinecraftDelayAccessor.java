package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Przerwa między kolejnymi użyciami przedmiotu przy trzymanym prawym przycisku (Block Auto Clicker). */
@Mixin(Minecraft.class)
public interface MinecraftDelayAccessor {
	@Accessor("rightClickDelay")
	int aio$rightClickDelay();

	@Accessor("rightClickDelay")
	void aio$setRightClickDelay(int delay);
}
