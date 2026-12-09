package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
//? if >=26.1.2 {
/*import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.client.gui.GuiGraphics;
//? if >=26.1.2 {
/*import net.minecraft.client.gui.screens.Screen;
*///?}
import net.minecraft.client.gui.components.EditBox;
//? if <26.1.2 {
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.RowScroll;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Sounds;

/** Lista wszystkich dźwięków Minecrafta z wyszukiwarką i suwakiem głośności (0-200%) przy każdym. Prawy przycisk resetuje wiersz. */
public class SoundsScreen extends Screen implements MenuScale.Scaled {
	private static final int ROW = 26;
	private static final int SLIDER_W = 110;
	private final Screen parent;
	private final List<String> all = new ArrayList<>();
	private List<String> shown = List.of();
	/** Wiersze wjeżdżają kaskadą po otwarciu, hover przechodzi płynnie. */
	private final Entrance entrance = new Entrance();
	private final Hovers<String> hovers = new Hovers<>();
	private EditBox search;
	private String query = "";
	private final RowScroll scroll = new RowScroll();
	private int left;
	private int panelW;
	private int listTop;
	private String dragging;

	public SoundsScreen(Screen parent) {
		super(Component.literal(Lang.t("Dźwięki")));
		this.parent = parent;
		BuiltInRegistries.SOUND_EVENT.keySet().forEach(id -> this.all.add(id.toString()));
		this.all.sort(String::compareTo);
		this.filter();
	}

	private void filter() {
		String q = this.query.toLowerCase(Locale.ROOT).strip();
		this.shown = q.isEmpty() ? this.all : this.all.stream().filter(id -> id.contains(q)).toList();
		this.scroll.reset();
	}

	@Override
	protected void init() {
		// Jako strona menu: cała szerokość strony; samodzielnie: panel na środku ekranu.
		boolean page = Ui.embedded(this, this.parent);
		this.panelW = page ? this.width - 4 : Math.min(this.width - 12, 420);
		this.left = (this.width - this.panelW) / 2;
		int inner = this.left + 8;
		int sw = Math.max(90, Math.min(170, (this.panelW - 16) / 2));
		this.search = Fields.plain(this.font, "Szukaj dźwięku...", "Szukaj dźwięku...", 32);
		this.search.setValue(this.query);
		this.search.setResponder(text -> {
			this.query = text;
			this.filter();
		});
		this.addRenderableWidget(this.search);
		// Pole wyszukiwania przy prawej krawędzi nagłówka: ramka sw szerokości, pole z wcięciem 16 px od lewej.
		Stack.row(0, Leaf.of(r -> Fields.place(this.search, r.x() + 16, r.y(), sw - 20, 10)).w(sw)).justify(Align.END).layout(inner, Ui.PAD + 10, this.panelW - 16, 10);
		this.listTop = Ui.PAD + 32;
		if (!page) {
			FlatButton done = FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(0, 0, 10, 20).build();
			this.addRenderableWidget(done);
			Stack.row(0, Leaf.widget(done)).layout(inner, this.height - Ui.PAD - 26, this.panelW - 16, 20);
		}
	}

	private int bottomReserve() {
		return Ui.embedded(this, this.parent) ? 26 : 52;
	}

	private int rows() {
		// Pod listą: wskazówka (2 linie) i (samodzielnie) przycisk Gotowe.
		return Math.max(1, (this.height - Ui.PAD - this.bottomReserve() - this.listTop) / ROW);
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
		if (!Ui.embedded(this, this.parent)) {
			Ui.panel(context, this.left, Ui.PAD, this.panelW, this.height - 2 * Ui.PAD);
		}
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		// Nagłówek: licznik po lewej, wyszukiwarka po prawej (jak w menu).
		String count = this.shown.size() + " / " + this.all.size() + "  -  " + Modules.SOUNDS.customized() + " " + Lang.t("zmienionych");
		int sw = this.search.getWidth() + 20;
		context.drawString(this.font, Ui.ellipsis(this.font, count, innerW - sw - 10), inner, Ui.PAD + 11, Theme.TEXT_3, false);
		Ui.field(context, this.search.getX() - 16, Ui.PAD + 6, sw, 16, this.getFocused() == this.search, true);
		this.scroll.clamp(this.shown.size(), this.rows());
		this.scroll.frame();
		int hovered = this.rowAt(mouseX, mouseY);
		int first = this.scroll.first();
		int off = this.scroll.offset(ROW);
		// Lista jedzie płynnie: wiersz więcej niż się mieści, przycięty do pola listy.
		if (this.shown.isEmpty()) {
			EmptyState.render(context, this.font, inner, this.listTop, innerW, this.rows() * ROW, Draw.Icon.SEARCH, "Brak wyników.", "Zmień albo wyczyść wyszukiwanie.");
		}

		context.enableScissor(inner - 2, this.listTop, inner + innerW + 2, this.listTop + this.rows() * ROW);
		for (int i = 0; i <= this.rows() && i + first < this.shown.size(); i++) {
			String id = this.shown.get(i + first);
			int ry = this.listTop + i * ROW - off + this.entrance.offset(i, 8);
			int percent = Modules.SOUNDS.percent(id);
			Ui.card(context, inner, ry, innerW, ROW - 4, this.hovers.get(id, hovered == i + first));
			context.drawString(this.font, Ui.ellipsis(this.font, id, innerW - SLIDER_W - 60), inner + 8, ry + 7, percent == 100 ? Theme.TEXT : Theme.ACCENT, false);
			Ui.slider(context, this.sliderX(), ry + 9, SLIDER_W, percent / (float) Sounds.MAX_PERCENT, Theme.ACCENT);
			String label = percent + "%";
			context.drawString(this.font, label, inner + innerW - 8 - this.font.width(label), ry + 7, percent == 100 ? Theme.TEXT_2 : Theme.TEXT, false);
		}

		context.disableScissor();

		// Wskazówka pod listą.
		int tipY = this.height - Ui.PAD - this.bottomReserve() + 4;
		for (String line : Ui.wrap(this.font, Lang.t("Nie wiesz, jak nazywa się dźwięk? Włącz napisy: Opcje, Ułatwienia dostępu, Pokaż napisy. Pojawią się w prawym dolnym rogu i podpowiedzą nazwę."), innerW, 2)) {
			context.drawString(this.font, line, inner, tipY, Theme.TEXT_3, false);
			tipY += 10;
		}
		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
	}

	private int sliderX() {
		return this.left + this.panelW - 8 - 8 - 34 - SLIDER_W;
	}

	private int rowAt(double mx, double my) {
		if (mx < this.left + 8 || mx >= this.left + this.panelW - 8 || my < this.listTop) {
			return -1;
		}

		if (my >= this.listTop + this.rows() * ROW) {
			return -1;
		}

		int row = this.scroll.rowAt(my, this.listTop, ROW);
		return row >= 0 && row < this.shown.size() ? row : -1;
	}

	private void setFromMouse(String id, double mx) {
		double fraction = Math.max(0.0, Math.min(1.0, (mx - this.sliderX()) / SLIDER_W));
		Modules.SOUNDS.set(id, (int) Math.round(fraction * Sounds.MAX_PERCENT / 5.0) * 5);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		int row = this.rowAt(click.x(), click.y());
		if (row >= 0) {
			String id = this.shown.get(row);
			if (click.button() == 1) {
				Modules.SOUNDS.set(id, 100);
				return true;
			}

			if (click.x() >= this.sliderX() - 4 && click.x() <= this.sliderX() + SLIDER_W + 4) {
				this.dragging = id;
				this.setFromMouse(id, click.x());
				return true;
			}
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.dragging != null) {
			this.setFromMouse(this.dragging, click.x());
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		this.dragging = null;
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll.scrollBy(-(float) Math.signum(verticalAmount) * 3);
		return true;
	}

	@Override
	public void onClose() {
		// Osadzony w menu (strona okna SettingsScreen) zamyka tylko stronę, inaczej wraca do poprzedniego ekranu.
		Ui.back(this, this.parent);
	}
}
