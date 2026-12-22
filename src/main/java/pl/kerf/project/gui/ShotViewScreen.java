package pl.kerf.project.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.libs.gui.Flow;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Label;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.PartyShots;

/** Screen party na cały ekran (dopasowany do okna). Klik albo Esc zamyka. */
public class ShotViewScreen extends Screen implements MenuScale.Scaled {
	private final Screen parent;
	private final PartyShots.Shot shot;
	private Node root;
	private Label caption;
	/** Miejsce na obraz: cały ekran bez marginesu 12 px i bez pasa podpisu. */
	private Flow.Rect area = new Flow.Rect(0, 0, 0, 0);

	public ShotViewScreen(Screen parent, PartyShots.Shot shot) {
		super(Component.literal(Lang.t("Screen od ") + shot.from()));
		this.parent = parent;
		this.shot = shot;
	}

	@Override
	protected void init() {
		this.caption = Label.line(this.font, "", Theme.TEXT_2).centered();
		this.root = Stack.column(0, Leaf.of(r -> this.area = r).margin(new Insets(0, 0, 0, 7)), this.caption).padding(Insets.all(12));
		this.root.layout(0, 0, this.width, this.height);
	}

	@Override
	//? if <26.1.2 {
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractBackground(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		context.fill(0, 0, this.width, this.height, Theme.slab ? 0xE0000000 | Theme.RAIL & 0xFFFFFF : Theme.GLASS_STRONG);
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.render(context, mouseX, mouseY, deltaTicks);
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.extractRenderState(context, mouseX, mouseY, deltaTicks);
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
		super.extractRenderState(context);
	*///?}
		if (Theme.slab && Modules.PARTY.shots.image(this.shot.file()) == null) {
			String loading = Lang.t("Ładowanie screena...");
			Draw.text(context, this.font, loading, (this.width - this.font.width(loading)) / 2, this.height / 2 - 4, Theme.TEXT_3);
		}

		PartyShots.Image image = Modules.PARTY.shots.image(this.shot.file());
		if (image != null) {
			float scale = Math.min((float) this.area.w() / image.width(), (float) this.area.h() / image.height());
			int w = Math.round(image.width() * scale);
			int h = Math.round(image.height() * scale);
			if (Theme.slab) {
				// A slab a bit bigger than the picture, with the caption under it.
				Draw.cut(context, this.area.x() + (this.area.w() - w) / 2 - 6, this.area.y() + (this.area.h() - h) / 2 - 6, w + 12, h + 28, 6, Draw.TR | Draw.BL, Theme.PAGE);
			}

			context.pose().pushMatrix();
			context.pose().translate(this.area.x() + (this.area.w() - w) / 2.0F, this.area.y() + (this.area.h() - h) / 2.0F);
			context.pose().scale(scale, scale);
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, image.texture(), 0, 0, 0.0F, 0.0F, image.width(), image.height(), image.width(), image.height());
			context.pose().popMatrix();
		}

		String text = Lang.t("od ") + this.shot.from() + "  " + PartyScreen.ago(System.currentTimeMillis() - this.shot.time()) + "   " + Lang.t("Klik albo Esc zamyka");
		if (Theme.slab && image != null) {
			int h = Math.round(image.height() * Math.min((float) this.area.w() / image.width(), (float) this.area.h() / image.height()));
			text = Draw.fit(this.font, text, this.area.w());
			Draw.text(context, this.font, text, (this.width - this.font.width(text)) / 2, this.area.y() + (this.area.h() + h) / 2 + 7, Theme.TEXT_2);
			return;
		}

		this.caption.set(text, Theme.TEXT_2);
		this.root.render(context);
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
