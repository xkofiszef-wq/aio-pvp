package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.EnemyInfo;
import pl.kerf.project.module.Modules;

/** HUD Tweaker: ping w liście graczy pod Tab jako liczba ("84ms") zamiast kresek. */
@Mixin(PlayerTabOverlay.class)
public class TabPingMixin {
	//? if <26.1.2 {
	@Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true)
	//?} else {
	/*@Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
	*///?}
	private void aio$numericPing(GuiGraphics context, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
		if (!Modules.HUD_TWEAKER.on() || !Modules.HUD_TWEAKER.tabPing.on()) {
			return;
		}

		var font = Minecraft.getInstance().font;
		String text = info.getLatency() + "ms";
		context.drawString(font, text, x + width - 1 - font.width(text), y, 0xFF000000 | EnemyInfo.pingColor(info.getLatency()), true);
		ci.cancel();
	}
}
