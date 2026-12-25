package pl.kerf.project.mixin;

//? if <26.4 {
import net.minecraft.client.DeltaTracker;
//?}
//? if <26.2 {
import net.minecraft.client.gui.Gui;
//?} else {
/*import net.minecraft.client.gui.Hud;
*///?}
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** HUD Caching: the crosshair is drawn live in every frame (HudCache.liveCrosshair). */
//? if <26.2 {
@Mixin(Gui.class)
//?} else {
/*@Mixin(Hud.class)
*///?}
public interface CrosshairInvoker {
	//? if <26.1.2 {
	@Invoker("renderCrosshair")
	//?} else {
	/*@Invoker("extractCrosshair")
	*///?}
	//? if <26.4 {
	void aio$crosshair(GuiGraphics graphics, DeltaTracker deltaTracker);
	//?} else {
	/*void aio$crosshair(GuiGraphics graphics);
	*///?}
}
