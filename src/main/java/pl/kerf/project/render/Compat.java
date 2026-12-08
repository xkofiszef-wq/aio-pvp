package pl.kerf.project.render;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
//? if >=26.4 {
/*import net.minecraft.core.Holder;
*///?}

/** Drobne różnice API między wersjami Minecrafta, żeby nie rozsypywać warunków po całym kodzie. */
public final class Compat {
	private Compat() {
	}

	public static void visible(net.minecraft.client.gui.components.AbstractWidget widget, boolean visible) {
		//? if >=26.4 {
		/*widget.setVisible(visible);
		*///?} else {
		widget.visible = visible;
		//?}
	}

	public static net.minecraft.world.inventory.Slot hoveredSlot(pl.kerf.project.mixin.ContainerScreenAccessor accessor) {
		//? if >=26.4 {
		/*var widget = accessor.aio$hoveredWidget();
		return widget == null ? null : widget.slot();
		*///?} else {
		return accessor.aio$hoveredSlot();
		//?}
	}

	public static boolean isVisible(net.minecraft.client.gui.components.AbstractWidget widget) {
		//? if >=26.4 {
		/*return widget.isVisible();
		*///?} else {
		return widget.visible;
		//?}
	}

	public static SimpleSoundInstance forUI(SoundEvent event, float pitch) {
		return forUI(event, pitch, 0.25F);
	}

	public static SimpleSoundInstance forUI(SoundEvent event, float pitch, float volume) {
		//? if >=26.4 {
		/*return SimpleSoundInstance.forUI(Holder.direct(event), pitch, volume);
		*///?} else {
		return SimpleSoundInstance.forUI(event, pitch, volume);
		//?}
	}

	//? if >=26.4 {
	/*/^* Zamiennik InventoryScreen.extractEntityInInventoryFollowsMouse, którego 26.4 już nie ma (to samo, co robił vanilla). ^/
	public static void entityFollowsMouse(net.minecraft.client.gui.GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int size,
		float yOffset, float mouseX, float mouseY, net.minecraft.world.entity.LivingEntity entity) {
		float cx = (x0 + x1) / 2.0F;
		float cy = (y0 + y1) / 2.0F;
		float xAngle = (float) Math.atan((cx - mouseX) / 40.0F);
		float yAngle = (float) Math.atan((cy - mouseY) / 40.0F);
		org.joml.Quaternionf rotation = new org.joml.Quaternionf().rotateZ((float) Math.PI);
		org.joml.Quaternionf xRotation = new org.joml.Quaternionf().rotateX(yAngle * 20.0F * ((float) Math.PI / 180.0F));
		rotation.mul(xRotation);
		float bodyRot = entity.yBodyRot;
		float yRot = entity.getYRot();
		float xRot = entity.getXRot();
		float headRotO = entity.yHeadRotO;
		float headRot = entity.yHeadRot;
		entity.yBodyRot = 180.0F + xAngle * 20.0F;
		entity.setYRot(180.0F + xAngle * 40.0F);
		entity.setXRot(-yAngle * 20.0F);
		entity.yHeadRot = entity.getYRot();
		entity.yHeadRotO = entity.getYRot();
		float entityScale = entity.getScale();
		org.joml.Vector3f translation = new org.joml.Vector3f(0.0F, entity.getBbHeight() / 2.0F + yOffset * entityScale, 0.0F);
		net.minecraft.client.renderer.entity.state.EntityRenderState state =
			net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, 1.0F);
		g.entity(state, size / entityScale, translation, rotation, xRotation, x0, y0, x1, y1);
		entity.yBodyRot = bodyRot;
		entity.setYRot(yRot);
		entity.setXRot(xRot);
		entity.yHeadRotO = headRotO;
		entity.yHeadRot = headRot;
	}
	*///?}
}
