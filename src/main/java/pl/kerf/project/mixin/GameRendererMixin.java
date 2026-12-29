package pl.kerf.project.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
//? if <26.1.2 {
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
//?}
//? if >=26.1.2 {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pl.kerf.project.module.Modules;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	/** No Camera Shake skips the bobbing of the world and Zoom softens it. The hand has its own call, so it still bobs. */
	@WrapOperation(
		method = "renderLevel",
		//? if <26.1.2 {
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lcom/mojang/blaze3d/vertex/PoseStack;F)V")
		//?} else {
		/*at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V")
		*///?}
	)
	//? if <26.1.2 {
	private void aio$bobbing(GameRenderer renderer, PoseStack matrices, float tickProgress, Operation<Void> original) {
	//?} else {
	/*private void aio$bobbing(GameRenderer renderer, CameraRenderState camera, PoseStack matrices, Operation<Void> original) {
	*///?}
		if (Modules.NO_CAMERA_SHAKE.on()) {
			return;
		}

		PoseStack target = Modules.ZOOM.zoomed() ? new PoseStack() : matrices;
		//? if <26.1.2 {
		original.call(renderer, target, tickProgress);
		//?} else {
		/*original.call(renderer, camera, target);
		*///?}
		if (target != matrices) {
			Modules.ZOOM.applyBobbing(target.last().pose(), matrices);
		}
	}

	//? if <26.1.2 {
	/** Motion Blur: zaraz po świecie, a przed ręką (gra czyści wtedy głębię), więc ręka zostaje ostra. */
	@WrapOperation(
		method = "renderLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V")
	)
	private void aio$motionBlur(LevelRenderer level, GraphicsResourceAllocator allocator, DeltaTracker delta, boolean outline, Camera camera, Matrix4f modelView,
		Matrix4f projection, Matrix4f culling, GpuBufferSlice fog, Vector4f fogColor, boolean sky, Operation<Void> original) {
		original.call(level, allocator, delta, outline, camera, modelView, projection, culling, fog, fogColor, sky);
		pl.kerf.project.render.MotionBlur.apply(modelView, projection, camera.position());
	}
	//?}

	//? if =26.1.2 {
	/*@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
		method = "renderLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V")
	)
	private void aio$motionBlur(net.minecraft.client.renderer.LevelRenderer level, com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, net.minecraft.client.DeltaTracker delta,
		boolean outline, CameraRenderState camera, org.joml.Matrix4fc modelView, com.mojang.blaze3d.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColor, boolean sky,
		net.minecraft.client.renderer.chunk.ChunkSectionsToRender sections, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		original.call(level, allocator, delta, outline, camera, modelView, fog, fogColor, sky, sections);
		pl.kerf.project.render.MotionBlur.apply(modelView, camera.projectionMatrix, camera.pos);
	}
	*///?}

	//? if =26.2 {
	/*@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
		method = "renderLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V")
	)
	private void aio$motionBlur(net.minecraft.client.renderer.LevelRenderer level, com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, net.minecraft.client.DeltaTracker delta,
		boolean outline, CameraRenderState camera, org.joml.Matrix4fc modelView, com.mojang.blaze3d.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColor, boolean sky,
		com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		original.call(level, allocator, delta, outline, camera, modelView, fog, fogColor, sky);
		pl.kerf.project.render.MotionBlur.apply(camera.viewRotationMatrix, camera.projectionMatrix, camera.pos);
	}
	*///?}

	//? if =26.3 {
	/*@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
		method = "renderLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V")
	)
	private void aio$motionBlur(net.minecraft.client.renderer.LevelRenderer level, com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, boolean outline,
		CameraRenderState camera, com.mojang.renderpearl.api.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColor, boolean sky, boolean other,
		com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		original.call(level, allocator, outline, camera, fog, fogColor, sky, other);
		pl.kerf.project.render.MotionBlur.apply(camera.viewRotationMatrix, camera.projectionMatrix, camera.pos);
	}
	*///?}

	//? if >=26.4 {
	/*@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
		method = "renderLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V")
	)
	private void aio$motionBlur(net.minecraft.client.renderer.LevelRenderer level, com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, boolean outline,
		CameraRenderState camera, com.mojang.renderpearl.api.buffers.GpuBufferSlice fog, boolean consistentDepth,
		com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		original.call(level, allocator, outline, camera, fog, consistentDepth);
		pl.kerf.project.render.MotionBlur.apply(camera.viewRotationMatrix, camera.projectionMatrix, camera.pos);
	}
	*///?}
}
