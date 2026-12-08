package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.kerf.project.gui.lib.Insets;
import pl.kerf.project.gui.lib.Label;
import pl.kerf.project.gui.lib.Leaf;
import pl.kerf.project.gui.lib.Node;
import pl.kerf.project.gui.lib.Size;
import pl.kerf.project.gui.lib.Stack;
import pl.kerf.project.gui.theme.FlatButton;
import pl.kerf.project.gui.theme.Theme;

/**
 * Okno potwierdzenia albo wyboru: tytuł, opis i lista przycisków jeden pod drugim, na środku ekranu. Wysokość wynika z treści,
 * więc przy każdej skali GUI okno jest tak małe, jak się da. Wybór wywołuje akcję i wraca do poprzedniego ekranu; Esc anuluje.
 */
public class ChoiceScreen extends Screen implements MenuScale.Scaled {
	public record Choice(String label, Runnable action, boolean primary) {
	}

	private static final int PANEL_W = 260;
	private final Screen parent;
	private final String message;
	private final List<Choice> choices;
	private Node root;
	private int panelX;
	private int panelY;
	private int panelW;
	private int panelH;

	public ChoiceScreen(Screen parent, String title, String message, List<Choice> choices) {
		super(Component.literal(title));
		this.parent = parent;
		this.message = message;
		this.choices = List.copyOf(choices);
	}

	@Override
	protected void init() {
		this.panelW = Size.atLeast(Math.min(this.width - 12, PANEL_W), 0);
		List<Node> kids = new ArrayList<>();
		kids.add(Label.line(this.font, this.title.getString(), Theme.TEXT));
		kids.add(Label.paragraph(this.font, this.message, Theme.TEXT_3).h(Node.CONTENT).margin(new Insets(0, 6, 0, 8)));
		for (Choice choice : this.choices) {
			FlatButton button = FlatButton.builder(Component.literal(choice.label()), b -> {
				this.onClose();
				choice.action().run();
			}).dimensions(0, 0, 10, 20).style(choice.primary() ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY).build();
			this.addRenderableWidget(button);
			kids.add(Leaf.widget(button).h(20).margin(new Insets(0, 0, 0, 4)));
		}

		this.root = Stack.column(0, kids.toArray(new Node[0])).padding(new Insets(10, 10, 10, 6));
		this.panelH = Math.min(this.root.heightFor(this.panelW), this.height - 2 * Ui.PAD);
		this.panelX = (this.width - this.panelW) / 2;
		this.panelY = (this.height - this.panelH) / 2;
		this.root.layout(this.panelX, this.panelY, this.panelW, this.panelH);
	}

	@Override
	//? if <26.1.2 {
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.renderBackground(context, mouseX, mouseY, deltaTicks);
	//?} else if <26.4 {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.extractBackground(context, mouseX, mouseY, deltaTicks);
	*///?} else {
	/*public void extractBackground(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
		super.extractBackground(context);
	*///?}
		Ui.panel(context, this.panelX, this.panelY, this.panelW, this.panelH);
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		this.root.render(context);
		super.render(context, mouseX, mouseY, deltaTicks);
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		this.root.render(context);
		super.extractRenderState(context, mouseX, mouseY, deltaTicks);
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
		this.root.render(context);
		super.extractRenderState(context);
	*///?}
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
