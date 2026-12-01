package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

/** Unfocused FPS Limit: gdy okno gry nie jest aktywne, limit klatek spada do wybranej wartości (jeśli jest niższa od obecnego). */
@Mixin(FramerateLimitTracker.class)
public class FramerateLimitMixin {
	@ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
	private int aio$unfocused(int limit) {
		return Modules.UNFOCUSED_FPS.on() && !Minecraft.getInstance().isWindowActive() ? Math.min(limit, Modules.UNFOCUSED_FPS.limit.i()) : limit;
	}
}
