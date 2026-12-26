package pl.kerf.project.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
//? if <26.3 || >=26.4 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}
//? if <26.3 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
//?} else {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
*///?}
//? if =26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?}
//? if >=26.4 {
/*import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.RenderPassLayouts;
*///?}
//? if <26.2 {
import com.mojang.blaze3d.textures.TextureFormat;
import java.util.OptionalInt;
//?} else {
/*import java.util.Optional;
*///?}
//? if =26.2 {
/*import com.mojang.blaze3d.GpuFormat;
*///?}
//? if >=26.3 {
/*import com.mojang.renderpearl.api.GpuFormat;
*///?}
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryUtil;
import pl.kerf.project.AioPvp;
import pl.kerf.project.module.Modules;

/**
 * Motion Blur: po narysowaniu świata (przed ręką, więc ręka i przedmiot w dłoni zostają ostre) każdy piksel
 * rozmywa się wzdłuż drogi, jaką przebył na ekranie od poprzedniej klatki. Liczy się tylko ruch kamery:
 * postać, która idzie przed stojącą kamerą, smugi nie dostaje.
 */
public final class MotionBlur {
	//? if <26.4 {
	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
		.withLocation(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "pipeline/motion_blur"))
		.withVertexShader("core/screenquad")
	//?} else {
	/*// 26.4: bez POST_PROCESSING_SNIPPET i core/screenquad; tak samo jak vanilla'owy PostChain.createPass.
	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withLocation(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "pipeline/motion_blur"))
		.withVertexShader("core/screentriangle")
	*///?}
		//? if <26.3 {
		.withFragmentShader(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "post/motion_blur"))
		//?} else {
		/*.withFragmentShader(Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "post/motion_blur_26_3"))
		*///?}
		//? if <26.2 {
		.withSampler("InSampler")
		.withSampler("DepthSampler")
		.withUniform("MotionBlurInfo", UniformType.UNIFORM_BUFFER)
		//?}
		//? if <26.1.2 {
		.withoutBlend()
		//?}
		//? if =26.2 {
		/*.withBindGroupLayout(com.mojang.blaze3d.pipeline.BindGroupLayout.builder()
			.withSampler("InSampler")
			.withSampler("DepthSampler")
			.withUniform("MotionBlurInfo", UniformType.UNIFORM_BUFFER)
			.build())
		*///?}
		//? if >=26.3 {
		/*.withBindGroupLayout(com.mojang.renderpearl.api.pipeline.BindGroupLayout.builder()
			.withUniform("InSampler", UniformType.COMBINED_IMAGE_SAMPLER)
			.withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
			.withUniform("MotionBlurInfo", UniformType.UNIFORM_BUFFER)
			.build())
		.withColorTargetState(com.mojang.renderpearl.api.pipeline.ColorTargetState.DEFAULT)
		*///?}
		.build();
	/** 2 macierze 4x4 i 3 wektory vec4 w układzie std140. */
	private static final int UBO_SIZE = 64 + 64 + 16 + 16 + 16;
	/** Najdłuższa smuga: 6% szerokości ekranu. */
	private static final float MAX_LENGTH = 0.06F;
	/** Większy skok kamery to teleport albo zmiana świata: wtedy bez rozmycia w tej klatce. */
	private static final double TELEPORT = 8.0;

	/** Since 26.2 the depth buffer is reversed: 1 is near, 0 is far. */
	//? if <26.2 {
	private static final float REVERSED_DEPTH = 0.0F;
	//?} else {
	/*private static final float REVERSED_DEPTH = 1.0F;
	*///?}

	private static GpuTexture copy;
	private static GpuTextureView copyView;
	private static GpuBuffer info;
	private static final Matrix4f PREV_VIEW_PROJ = new Matrix4f();
	private static final Matrix4f VIEW_PROJ = new Matrix4f();
	private static final Matrix4f INVERSE = new Matrix4f();
	private static Vec3 prevCamera;
	private static int prevWidth;
	private static int prevHeight;
	/** Wygładzony czas klatki (s): smuga liczona jak przy stałym czasie naświetlania 1/60 s, niezależnie od FPS. */
	private static float frameSeconds = 1.0F / 60.0F;
	private static long lastFrameNanos;
	/** Mnożnik smugi przy wysokim FPS ma górny limit: przy 1000 FPS ruch między klatkami jest prawie zerowy i szumi. */
	private static final float MAX_SHUTTER_SCALE = 16.0F;
	/** VulkanMod podmienia cały renderer i własnych przebiegów rysowania nie obsługuje: wtedy efekt się nie włącza. */
	private static final boolean UNSUPPORTED = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("vulkanmod");

	private MotionBlur() {
	}

	/** Wołane zaraz po narysowaniu świata; modelView to sam obrót kamery, a świat jest rysowany względem jej pozycji. */
	public static void apply(Matrix4fc modelView, Matrix4fc projection, Vec3 camera) {
		pl.kerf.project.gui.WorldShot.frame();
		// A camera held by the server on something else than a player means a full-screen server UI: turning it only moves the pointer.
		Entity eye = Minecraft.getInstance().getCameraEntity();
		boolean blur = Modules.MOTION_BLUR.on() && (eye == null || eye instanceof Player);
		boolean grade = Modules.WORLD_COLOR.on();
		if (!blur && !grade || UNSUPPORTED) {
			prevCamera = null;
			return;
		}

		//? if <26.2 {
		RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
		//?} else {
		/*RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
		*///?}
		int width = target.width;
		int height = target.height;
		projection.mul(modelView, VIEW_PROJ);
		boolean fresh = prevCamera == null || width != prevWidth || height != prevHeight || camera.distanceToSqr(prevCamera) > TELEPORT * TELEPORT;
		// Sam World Color (bez blura albo w klatce po teleporcie) idzie tym samym przebiegiem z zerową smugą.
		if (!fresh || grade) {
			draw(target, width, height, camera, blur && !fresh);
		}

		PREV_VIEW_PROJ.set(VIEW_PROJ);
		// Without blur the next blurred frame starts fresh, so leaving a server UI gives no streak.
		prevCamera = blur ? camera : null;
		prevWidth = width;
		prevHeight = height;
	}

	private static void draw(RenderTarget target, int width, int height, Vec3 camera, boolean blur) {
		GpuDevice device = RenderSystem.getDevice();
		if (copy == null || copy.getWidth(0) != width || copy.getHeight(0) != height) {
			release();
			//? if <26.2 {
			copy = device.createTexture(() -> "Kerf motion blur copy", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, width, height, 1, 1);
			//?} else {
			/*copy = device.createTexture(() -> "Kerf motion blur copy", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
			*///?}
			copyView = device.createTextureView(copy);
		}

		if (info == null) {
			info = device.createBuffer(() -> "Kerf motion blur info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UBO_SIZE);
		}

		// Głębia 0..1 (Vulkan i część kart) albo -1..1 (OpenGL) zależnie od tego, jak gra liczy rzutowanie.
		//? if <26.1.2 {
		float zeroToOne = 0.0F;
		//?} else if <26.2 {
		/*float zeroToOne = device.isZZeroToOne() ? 1.0F : 0.0F;
		*///?} else {
		/*float zeroToOne = device.getDeviceInfo().isZZeroToOne() ? 1.0F : 0.0F;
		*///?}
		VIEW_PROJ.invert(INVERSE);
		// Naturalny blur: ruch między klatkami przeliczony na naświetlanie 1/60 s. Przy 60 FPS bez zmian, przy 600 FPS
		// smuga 10x dłuższa niż sam ruch z jednej klatki, więc rozmycie wygląda tak samo przy każdym FPS.
		long now = System.nanoTime();
		if (lastFrameNanos != 0L) {
			float dt = Math.max(1.0E-4F, Math.min(0.1F, (now - lastFrameNanos) / 1.0E9F));
			frameSeconds += (dt - frameSeconds) * 0.1F;
		}

		lastFrameNanos = now;
		float shutterScale = Math.max(1.0F, Math.min(MAX_SHUTTER_SCALE, (1.0F / 60.0F) / frameSeconds));
		float strength = (float) (Modules.MOTION_BLUR.strength.get() / 100.0);
		strength = blur ? strength * shutterScale : 0.0F;
		Vec3 delta = blur ? camera.subtract(prevCamera) : Vec3.ZERO;
		ByteBuffer data = MemoryUtil.memAlloc(UBO_SIZE);
		try {
			// get() przewija bufor na początek: bez tego do karty poszłoby 0 bajtów.
			ByteBuffer filled = Std140Builder.intoBuffer(data)
				.putMat4f(INVERSE)
				.putMat4f(PREV_VIEW_PROJ)
				.putVec4((float) delta.x, (float) delta.y, (float) delta.z, zeroToOne)
				.putVec4(strength, MAX_LENGTH, 1.0F / width, 1.0F / height)
				.putVec4(Modules.WORLD_COLOR.on() ? (float) (Modules.WORLD_COLOR.saturation.get() / 100.0) : 1.0F, REVERSED_DEPTH, 0.0F, 0.0F)
				.get();
			CommandEncoder encoder = device.createCommandEncoder();
			encoder.writeToBuffer(info.slice(), filled);
			encoder.copyTextureToTexture(target.getColorTexture(), copy, 0, 0, 0, 0, 0, width, height);
			//? if <26.2 {
			try (RenderPass pass = encoder.createRenderPass(() -> "Kerf motion blur", target.getColorTextureView(), OptionalInt.empty())) {
			//?} else if <26.4 {
			/*try (RenderPass pass = encoder.createRenderPass(() -> "Kerf motion blur", target.getColorTextureView(), Optional.empty())) {
			*///?} else {
			/*try (RenderPass pass = encoder.createRenderPass(() -> "Kerf motion blur", RenderPassLayouts.COLOR_ONLY, target.getColorTextureView())) {
			*///?}
				//? if <26.3 {
				pass.setPipeline(PIPELINE);
				pass.bindTexture("InSampler", copyView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
				pass.bindTexture("DepthSampler", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
				//?} else if <26.4 {
				/*pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
				*///?} else {
				/*pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
				RenderSystem.bindDefaultUniforms(pass);
				*///?}
				//? if >=26.3 {
				/*pass.setUniform("InSampler", copyView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
				pass.setUniform("DepthSampler", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
				*///?}
				pass.setUniform("MotionBlurInfo", info);
				//? if <26.2 {
				pass.draw(0, 3);
				//?} else {
				/*pass.draw(3, 1, 0, 0);
				*///?}
			}
		} finally {
			MemoryUtil.memFree(data);
		}
	}

	private static void release() {
		if (copyView != null) {
			copyView.close();
			copyView = null;
		}

		if (copy != null) {
			copy.close();
			copy = null;
		}
	}
}
