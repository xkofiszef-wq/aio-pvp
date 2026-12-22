package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Label;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.Panel;
import pl.kerf.libs.gui.Size;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.gui.Surface;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;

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
	private pl.kerf.libs.gui.Flow.Rect titleBox;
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
		// The slab look has the bigger font of titles.
		kids.add(Theme.slab ? Leaf.of(r -> this.titleBox = r).h(14) : Label.line(this.font, this.title.getString(), Theme.TEXT));
		kids.add(Label.paragraph(this.font, this.message, Theme.TEXT_3).h(Node.CONTENT).margin(new Insets(0, 6, 0, 8)));
		for (Choice choice : this.choices) {
			FlatButton button = FlatButton.builder(Component.literal(choice.label()), b -> {
				this.onClose();
				choice.action().run();
			}).dimensions(0, 0, 10, 20).style(choice.primary() ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY).build();
			this.addRenderableWidget(button);
			kids.add(Leaf.widget(button).h(20).margin(new Insets(0, 0, 0, 4)));
		}

		// Okno to Panel z tłem WINDOW: tło i treść rysują się razem z drzewa, rozmiar wynika z treści.
		this.root = Panel.of(Surface.WINDOW, Stack.column(0, kids.toArray(new Node[0]))).padding(Theme.slab ? new Insets(14, 12, 14, 10) : new Insets(10, 10, 10, 6));
		this.panelH = Math.min(this.root.heightFor(this.panelW), this.height - 2 * Ui.PAD);
		this.root.layout((this.width - this.panelW) / 2, (this.height - this.panelH) / 2, this.panelW, this.panelH);
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		this.root.render(context);
		this.drawTitle(context);
		super.render(context, mouseX, mouseY, deltaTicks);
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		this.root.render(context);
		this.drawTitle(context);
		super.extractRenderState(context, mouseX, mouseY, deltaTicks);
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
		this.root.render(context);
		this.drawTitle(context);
		super.extractRenderState(context);
	*///?}
	}

	private void drawTitle(GuiGraphics context) {
		if (Theme.slab && this.titleBox != null) {
			Slab.title(context, this.font, this.title.getString(), this.titleBox.x(), this.titleBox.y(), this.titleBox.w());
		}
	}

	/** Wybór, który odpala Enter: pierwszy główny (PRIMARY), a gdy żadnego nie ma i wybór jest jeden, ten jeden. */
	public Choice enterChoice() {
		for (Choice choice : this.choices) {
			if (choice.primary()) {
				return choice;
			}
		}

		return this.choices.size() == 1 ? this.choices.getFirst() : null;
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		// Enter bez przycisku z fokusem (Tab go nadaje) potwierdza główny wybór, jak w zwykłych oknach dialogowych.
		if ((event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) && this.getFocused() == null) {
			Choice choice = this.enterChoice();
			if (choice != null) {
				Ui.click();
				this.onClose();
				choice.action().run();
				return true;
			}
		}

		return super.keyPressed(event);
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
