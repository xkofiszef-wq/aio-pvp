package pl.kerf.project.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.gui.theme.Theme;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.PartyShots;

/** Screen party na cały ekran (dopasowany do okna). Klik albo Esc zamyka. */
public class ShotViewScreen extends Screen implements MenuScale.Scaled {
	private final Screen parent;
	private final PartyShots.Shot shot;

	public ShotViewScreen(Screen parent, PartyShots.Shot shot) {
		super(Component.literal(Lang.t("Screen od ") + shot.from()));
		this.parent = parent;
		this.shot = shot;
	}

	@Override
	//? if <26.1.2 {
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?}
		context.fill(0, 0, this.width, this.height, Theme.GLASS_STRONG);
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.render(context, mouseX, mouseY, deltaTicks);
	//?} else {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(context, mouseX, mouseY, deltaTicks);
	*///?}
		PartyShots.Image image = Modules.PARTY.shots.image(this.shot.file());
		int margin = 12;
		int footer = 16;
		if (image != null) {
			float scale = Math.min((float) (this.width - 2 * margin) / image.width(), (float) (this.height - 2 * margin - footer) / image.height());
			int w = Math.round(image.width() * scale);
			int h = Math.round(image.height() * scale);
			context.pose().pushMatrix();
			context.pose().translate((this.width - w) / 2.0F, margin + (this.height - 2 * margin - footer - h) / 2.0F);
			context.pose().scale(scale, scale);
			context.blit(RenderPipelines.GUI_TEXTURED, image.texture(), 0, 0, 0.0F, 0.0F, image.width(), image.height(), image.width(), image.height());
			context.pose().popMatrix();
		}

		String caption = Lang.t("od ") + this.shot.from() + "  " + PartyScreen.ago(System.currentTimeMillis() - this.shot.time()) + "   " + Lang.t("Klik albo Esc zamyka");
		context.drawString(this.font, caption, (this.width - this.font.width(caption)) / 2, this.height - margin - 9, Theme.TEXT_2, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		this.onClose();
		return true;
	}

	@Override
	public void onClose() {
		//? if <26.2 {
		this.minecraft.setScreen(this.parent);
		//?} else {
		/*this.minecraft.gui.setScreen(this.parent);
		*///?}
	}
}
