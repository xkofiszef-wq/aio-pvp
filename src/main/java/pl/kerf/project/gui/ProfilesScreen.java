package pl.kerf.project.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Profiles;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Buttons;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Flow;
import pl.kerf.libs.gui.Grid;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.Size;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;

/**
 * Profile: karta "Nowy profil" i karty zapisanych profili, aktywny z ramką w kolorze akcentu.
 * Zaznaczony profil można wczytać, przemianować, udostępnić kodem (kopiuje się do schowka) albo usunąć;
 * kod od kogoś wklejasz przyciskiem "Importuj kod". Otwiera się jako strona w oknie menu.
 */
public class ProfilesScreen extends Screen implements MenuScale.Scaled {
	private static final int PAD = 10;
	private static final int CARD_W = 104;
	private static final int CARD_H = 84;
	private static final int GAP = 8;

	private final Screen parent;
	private Profiles.Profile selected;
	private boolean importing;
	private String status = "";
	private int statusColor = Theme.TEXT_3;
	private int mouseX;
	private int mouseY;
	private ContextMenu menu;

	private EditBox code;
	private EditBox name;

	public ProfilesScreen(Screen parent) {
		super(Component.literal(Lang.t("Profile")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (this.selected == null || !Profiles.all().contains(this.selected)) {
			this.selected = Profiles.active();
		}

		int rowW = this.width - 2 * PAD;
		FlatButton importButton = Buttons.create("Importuj kod", this.importing ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY, () -> {
			this.importing = !this.importing;
			this.rebuildWidgets();
		});
		this.addRenderableWidget(importButton);
		Stack.row(0, Leaf.widget(importButton).w(Buttons.fittedWidth(this.font, "Importuj kod"))).justify(Align.END).layout(PAD, 8, rowW, 16);

		if (this.importing) {
			this.code = Fields.plain(this.font, "Kod profilu", "Wklej kod profilu (AIO2-...)", 65536);
			this.addRenderableWidget(this.code);
			this.setFocused(this.code);
			FlatButton add = Buttons.create("Dodaj", FlatButton.Style.PRIMARY, this::doImport);
			this.addRenderableWidget(add);
			Stack.row(0, Leaf.of(r -> Fields.place(this.code, r.x() + 6, r.y() + 4, Size.atLeast(r.w() - 16, 0), 10)), Leaf.widget(add).w(Buttons.fittedWidth(this.font, "Dodaj"))).layout(PAD, 30, rowW, 18);
		}

		if (this.selected != null) {
			this.name = Fields.plain(this.font, "Nazwa profilu", null, 24);
			this.name.setValue(this.selected.name);
			this.addRenderableWidget(this.name);
			boolean active = this.selected == Profiles.active();
			Stack.row(6,
				Leaf.of(r -> Fields.place(this.name, r.x() + 6, r.y() + 5, 110, 10)).w(122),
				this.action("Zmień nazwę", FlatButton.Style.SECONDARY, true, () -> {
					Profiles.rename(this.selected, this.name.getValue());
					this.say(Lang.t("Nazwa zapisana."), Theme.SUCCESS);
					this.rebuildWidgets();
				}),
				this.action(active ? "Aktywny" : "Wczytaj", FlatButton.Style.PRIMARY, !active, () -> {
					Profiles.switchTo(this.selected);
					this.say(Lang.t("Wczytano profil: ") + this.selected.name, Theme.SUCCESS);
					this.rebuildWidgets();
				}),
				this.action("Kopiuj kod", FlatButton.Style.SECONDARY, true, () -> {
					String text = Profiles.export(this.selected);
					//? if <26.2 {
					this.minecraft.keyboardHandler.setClipboard(text);
					//?} else {
					/*this.minecraft.keyboardHandler.setClipboard(text);
					*///?}
					this.say(Lang.t("Kod skopiowany do schowka (") + text.length() + Lang.t(" znaków). Wyślij go znajomemu."), Theme.SUCCESS);
				}),
				this.action("Usuń", FlatButton.Style.SECONDARY, Profiles.all().size() > 1, () -> {
					String gone = this.selected.name;
					if (Profiles.delete(this.selected)) {
						this.selected = Profiles.active();
						this.say(Lang.t("Usunięto profil: ") + gone, Theme.WARNING);
						this.rebuildWidgets();
					}
				})
			).layout(PAD, this.height - 26, rowW, 18);
		}
	}

	/** Przycisk akcji o szerokości etykiety; zwraca węzeł do rzędu. */
	private Node action(String label, FlatButton.Style style, boolean enabled, Runnable run) {
		FlatButton button = Buttons.create(label, style, run);
		button.active = enabled;
		this.addRenderableWidget(button);
		return Leaf.widget(button).w(Buttons.fittedWidth(this.font, label));
	}

	private void say(String text, int color) {
		this.status = text;
		this.statusColor = color;
	}

	private void doImport() {
		try {
			Profiles.Profile profile = Profiles.importCode(this.code.getValue());
			this.selected = profile;
			this.importing = false;
			this.say(Lang.t("Dodano profil: ") + profile.name + Lang.t(". Kliknij Wczytaj, żeby go użyć."), Theme.SUCCESS);
			this.rebuildWidgets();
		} catch (IllegalArgumentException e) {
			this.say(Lang.t(e.getMessage()), Theme.DANGER);
		}
	}

	// --- siatka kart ---

	private int gridTop() {
		return this.importing ? 56 : 32;
	}

	private int gridBottom() {
		return this.height - 34;
	}

	private int columns() {
		return Math.max(1, (this.width - 2 * PAD + GAP) / (CARD_W + GAP));
	}

	/** Prostokąty kart z siatki (Grid); liczone od nowa, gdy zmieni się liczba kart albo rozmiar. */
	private final List<Flow.Rect> cards = new java.util.ArrayList<>();
	private int cardsFor = -1;
	private int cardsW = -1;
	private int cardsTop = -1;
	private final Entrance entrance = new Entrance(25, 240, 12);
	private final Hovers<Integer> hovers = new Hovers<>();

	private Flow.Rect card(int index) {
		int count = Profiles.all().size() + 1;
		if (this.cardsFor != count || this.cardsW != this.width || this.cardsTop != this.gridTop()) {
			this.cardsFor = count;
			this.cardsW = this.width;
			this.cardsTop = this.gridTop();
			int cols = Math.min(count, this.columns());
			Flow.Rect[] placed = new Flow.Rect[count];
			Node[] kids = new Node[count];
			for (int i = 0; i < count; i++) {
				int at = i;
				kids[i] = Leaf.of(r -> placed[at] = r).w(CARD_W).h(CARD_H);
			}

			int gridW = cols * CARD_W + (cols - 1) * GAP;
			Grid grid = Grid.of(cols, GAP, kids);
			grid.layout(PAD, this.gridTop(), gridW, grid.heightFor(gridW));
			this.cards.clear();
			this.cards.addAll(java.util.Arrays.asList(placed));
		}

		return this.cards.get(index);
	}

	private int cardX(int index) {
		return this.card(index).x();
	}

	private int cardY(int index) {
		return this.card(index).y();
	}

	/** Indeks karty pod kursorem: 0 = "Nowy profil", 1.. = profile; -1 = nic. */
	private int cardAt(double mx, double my) {
		int count = Profiles.all().size() + 1;
		for (int i = 0; i < count; i++) {
			int y = this.cardY(i);
			if (y + CARD_H <= this.gridBottom() && Ui.inside(mx, my, this.cardX(i), y, CARD_W, CARD_H)) {
				return i;
			}
		}

		return -1;
	}

	/** Menu pod prawym przyciskiem na karcie profilu: wczytaj, kopiuj kod, duplikuj, usuń. */
	private void openMenu(Profiles.Profile profile, int mx, int my) {
		boolean active = profile == Profiles.active();
		this.menu = ContextMenu.open(this.font, mx, my, this.width, this.height, List.of(
			new ContextMenu.Entry("Wczytaj", () -> {
				Profiles.switchTo(profile);
				this.say(Lang.t("Wczytano profil: ") + profile.name, Theme.SUCCESS);
				this.rebuildWidgets();
			}, !active),
			ContextMenu.Entry.of("Kopiuj kod", () -> {
				String text = Profiles.export(profile);
				this.minecraft.keyboardHandler.setClipboard(text);
				this.say(Lang.t("Kod skopiowany do schowka (") + text.length() + Lang.t(" znaków). Wyślij go znajomemu."), Theme.SUCCESS);
			}),
			ContextMenu.Entry.of("Duplikuj", () -> {
				try {
					this.selected = Profiles.importCode(Profiles.export(profile));
					this.say(Lang.t("Dodano profil: ") + this.selected.name, Theme.SUCCESS);
				} catch (IllegalArgumentException e) {
					this.say(Lang.t(e.getMessage()), Theme.DANGER);
				}

				this.rebuildWidgets();
			}),
			new ContextMenu.Entry("Usuń", () -> {
				String gone = profile.name;
				if (Profiles.delete(profile)) {
					this.selected = Profiles.active();
					this.say(Lang.t("Usunięto profil: ") + gone, Theme.WARNING);
					this.rebuildWidgets();
				}
			}, Profiles.all().size() > 1)));
		Ui.click();
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent input) {
		if (this.menu != null) {
			this.menu = null;
			return true;
		}

		return super.keyPressed(input);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.menu != null) {
			if (this.menu.click(click.x(), click.y())) {
				Ui.click();
			}

			this.menu = null;
			return true;
		}

		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		int card = this.cardAt(click.x(), click.y());
		if (card > 0 && click.button() == 1) {
			this.selected = Profiles.all().get(card - 1);
			this.rebuildWidgets();
			this.openMenu(this.selected, (int) click.x(), (int) click.y());
			return true;
		}

		if (card == 0) {
			Ui.click();
			this.selected = Profiles.create(Lang.t("Profil"));
			this.say(Lang.t("Nowy profil z obecnych ustawień. Zmieniaj ustawienia i wczytuj profile, kiedy chcesz."), Theme.SUCCESS);
			this.rebuildWidgets();
			return true;
		}

		if (card > 0) {
			Ui.click();
			this.selected = Profiles.all().get(card - 1);
			// Podwójne kliknięcie od razu wczytuje profil.
			if (doubled && this.selected != Profiles.active()) {
				Profiles.switchTo(this.selected);
				this.say(Lang.t("Wczytano profil: ") + this.selected.name, Theme.SUCCESS);
			}

			this.rebuildWidgets();
			return true;
		}

		return false;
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
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		List<Profiles.Profile> profiles = Profiles.all();
		Draw.text(context, this.font, Lang.t("Twoje profile") + " (" + profiles.size() + ")", PAD, 12, Theme.TEXT);

		if (this.importing) {
			int y = 30;
			int w = this.width - 2 * PAD - (this.font.width(Lang.t("Dodaj")) + 16) - 6;
			boolean focused = this.getFocused() == this.code;
			Draw.roundExact(context, PAD, y, w, 18, 4, Theme.INSET);
			Draw.outlineExact(context, PAD, y, w, 18, 4, focused ? Theme.ACCENT : Theme.BORDER);
		}

		Profiles.Profile active = Profiles.active();
		int hovered = this.cardAt(mouseX, mouseY);
		context.enableScissor(0, this.gridTop() - 2, this.width, this.gridBottom());
		for (int i = 0; i <= profiles.size(); i++) {
			int x = this.cardX(i);
			int y = this.cardY(i);
			if (y + CARD_H > this.gridBottom()) {
				break;
			}

			boolean hover = hovered == i;
			// Karty wjeżdżają kaskadą po otwarciu, a pod kursorem płynnie się rozjaśniają i unoszą o 2 piksele.
			float hv = this.hovers.get(i, hover);
			y += this.entrance.offset(i, 10) - Math.round(hv * 2.0F);
			if (i == 0) {
				this.newCard(context, x, y, hover, hv);
			} else {
				Profiles.Profile profile = profiles.get(i - 1);
				this.profileCard(context, profile, x, y, hover, hv, profile == active, profile == this.selected);
			}
		}

		context.disableScissor();

		if (this.selected != null) {
			int by = this.height - 26;
			context.fill(PAD, by - 6, this.width - PAD, by - 5, Theme.DIVIDER);
			boolean focused = this.getFocused() == this.name;
			Draw.roundExact(context, PAD, by, 120, 18, 4, Theme.INSET);
			Draw.outlineExact(context, PAD, by, 120, 18, 4, focused ? Theme.ACCENT : Theme.BORDER);
		}

		if (!this.status.isEmpty()) {
			String shown = Draw.fit(this.font, this.status, this.width - 2 * PAD);
			Draw.text(context, this.font, shown, PAD, this.height - 42 + (this.selected == null ? 30 : 0), this.statusColor);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		if (this.menu != null) {
			this.menu.render(context, this.font, mouseX, mouseY);
		}

		Tip.render(context, mouseX, mouseY);
	}

	/** Karta "Nowy profil": plus w kółku. */
	private void newCard(GuiGraphics context, int x, int y, boolean hover, float hv) {
		Draw.roundExact(context, x, y, CARD_W, CARD_H, 6, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hv));
		Draw.outlineExact(context, x, y, CARD_W, CARD_H, 6, Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hv));
		int cx = x + CARD_W / 2;
		Draw.roundExact(context, cx - 14, y + 14, 28, 28, 14, Theme.SURFACE_2);
		context.fill(cx - 5, y + 27, cx + 6, y + 29, Theme.TEXT_2);
		context.fill(cx - 1, y + 23, cx + 1, y + 34, Theme.TEXT_2);
		String label = Draw.fit(this.font, Lang.t("Nowy profil"), CARD_W - 10);
		Draw.text(context, this.font, label, cx - this.font.width(label) / 2, y + 54, hover ? Theme.TEXT : Theme.TEXT_2);
		if (hover) {
			Tip.offer(Lang.t("Nowy profil z obecnych ustawień moda."));
		}
	}

	private void profileCard(GuiGraphics context, Profiles.Profile profile, int x, int y, boolean hover, float hv, boolean active, boolean selected) {
		Draw.roundExact(context, x, y, CARD_W, CARD_H, 6, Theme.mix(Theme.CARD, Theme.CARD_HOVER, selected ? 1.0F : hv));
		int border = active ? Theme.ACCENT : selected ? Theme.BORDER_STRONG : Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hv);
		Draw.outlineExact(context, x, y, CARD_W, CARD_H, 6, border);
		if (active) {
			Draw.outlineExact(context, x + 1, y + 1, CARD_W - 2, CARD_H - 2, 5, border);
		}

		// Ikona osoby 3x (ostra przy całkowitej skali).
		context.pose().pushMatrix();
		context.pose().translate(x + (CARD_W - 27) / 2.0F, y + 12);
		context.pose().scale(3.0F, 3.0F);
		Draw.icon(context, Draw.Icon.PROFILE, 0, 0, active ? Theme.TEXT : Theme.TEXT_2);
		context.pose().popMatrix();

		String label = Draw.fit(this.font, profile.name, CARD_W - 10);
		Draw.text(context, this.font, label, x + (CARD_W - this.font.width(label)) / 2, y + 48, Theme.TEXT);
		if (active) {
			String badge = Lang.t("Aktywny");
			int bw = this.font.width(badge) + 10;
			Draw.roundExact(context, x + (CARD_W - bw) / 2, y + 62, bw, 13, 4, Theme.alpha(Theme.ACCENT, 0x40));
			Draw.text(context, this.font, badge, x + (CARD_W - bw) / 2 + 5, y + 65, Theme.TEXT);
		}

		if (hover) {
			Tip.offer(Lang.t(active ? "Aktywny profil: zmiany ustawień zapisują się w nim same." : "Kliknij, żeby zaznaczyć; dwuklik wczytuje profil."));
		}
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}
}
