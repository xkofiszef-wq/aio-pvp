package pl.kerf.project.mixin;

//? if <26.2 {
import net.minecraft.client.gui.contextualbar.ContextualBarRenderer;
//?} else {
/*import net.minecraft.client.gui.contextualbar.ContextualBar;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import pl.kerf.project.module.Modules;

/** Custom XP Color: the level number takes the color of the bar. */
//? if <26.2 {
@Mixin(ContextualBarRenderer.class)
//?} else {
/*@Mixin(ContextualBar.class)
*///?}
public interface ExperienceLevelMixin {
	//? if <26.1.2 {
	@ModifyConstant(method = "renderExperienceLevel", constant = @Constant(intValue = 0xFF80FF20))
	//?} else {
	/*@ModifyConstant(method = "extractExperienceLevel", constant = @Constant(intValue = 0xFF80FF20))
	*///?}
	private static int aio$levelColor(int original) {
		return Modules.CUSTOM_XP.on() ? Modules.CUSTOM_XP.color.argb() : original;
	}
}
