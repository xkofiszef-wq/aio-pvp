package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.kerf.project.module.Modules;

/** Fog Customizer: zmienia odległości mgły tuż przed zapisaniem ich do bufora dla shaderów. */
@Mixin(FogRenderer.class)
public class FogCustomizerMixin {
	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float aio$envStart(float value) {
		return aio$environment(value);
	}

	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private float aio$envEnd(float value) {
		return aio$environment(value);
	}

	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private float aio$edgeStart(float value) {
		return Modules.FOG.on() && Modules.FOG.edge.on() ? 1.0E6F : value;
	}

	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float aio$edgeEnd(float value) {
		return Modules.FOG.on() && Modules.FOG.edge.on() ? 2.0E6F : value;
	}

	/** Ślepota i mrok też idą przez mgłę środowiska: wtedy bez zmian, żeby nie omijać efektu. */
	private static float aio$environment(float value) {
		var player = Minecraft.getInstance().player;
		if (!Modules.FOG.on() || player == null || player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.DARKNESS)) {
			return value;
		}

		return value * (float) (Modules.FOG.environment.get() / 100.0);
	}
}
