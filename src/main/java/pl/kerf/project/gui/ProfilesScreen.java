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
public class ProfilesScreen extends Screen implements MenuScale.Scaled, KerfMenu.SlabPage {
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

	/** Width of the list slab in the new menu, 0 = classic look. */
	private int split;
	private int scroll;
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

		this.split = Ui.split(this, this.parent);
		if (this.split > 0) {
			this.initSlab();
			return;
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

	/** New menu: profiles on the list slab, name and actions of the chosen one on the page. */
	private void initSlab() {
		int half = (this.split - 20) / 2;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Nowy profil")), button -> this.createNew()).dimensions(8, this.height - 25, half, 17).style(FlatButton.Style.PRIMARY).build());
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Importuj kod")), button -> {
			this.importing = !this.importing;
			this.rebuildWidgets();
		}).dimensions(12 + half, this.height - 25, half, 17).build());
		int x = Slab.pageX(this.split);
		int w = Math.min(330, Slab.pageW(this.width, this.split));
		int y = Slab.headBottom(this.font, this.split, this.width, this.pageText());
		if (this.importing) {
			this.code = Fields.plain(this.font, "Kod profilu", "Wklej kod profilu (AIO2-...)", 65536);
			Fields.place(this.code, x + 6, y + 5, w - 72, 10);
			this.code.setTextColor(Theme.TEXT);
			this.addRenderableWidget(this.code);
			this.setFocused(this.code);
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Dodaj")), button -> this.doImport()).dimensions(x + w - 56, y, 56, 18).style(FlatButton.Style.PRIMARY).build());
			return;
		}

		this.name = Fields.plain(this.font, "Nazwa profilu", null, 24);
		this.name.setValue(this.selected.name);
		this.name.setTextColor(Theme.TEXT);
		Fields.place(this.name, x + 6, y + 5, w - 102, 10);
		this.addRenderableWidget(this.name);
		Profiles.Profile profile = this.selected;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Zmień nazwę")), button -> {
			Profiles.rename(profile, this.name.getValue());
			this.say(Lang.t("Nazwa zapisana."), Theme.SUCCESS);
			this.rebuildWidgets();
		}).dimensions(x + w - 86, y, 86, 18).build());
		// The same actions as in the right click menu, in two columns.
		List<ContextMenu.Entry> actions = this.actions(profile);
		for (int i = 0; i < actions.size(); i++) {
			ContextMenu.Entry action = actions.get(i);
			int bw = (w - 6) / 2;
			FlatButton button = FlatButton.builder(Component.literal(Lang.t(action.label())), b -> action.action().run()).dimensions(x + i % 2 * (bw + 6), y + 28 + i / 2 * 23, bw, 18)
				.style(i == 0 ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY).build();
			button.active = action.enabled();
			this.addRenderableWidget(button);
		}
	}

	public void importForTest() {
		this.importing = true;
		this.rebuildWidgets();
	}

	private String pageText() {
		if (this.importing) {
			return Lang.t("Wklej kod od znajomego. Jego ustawienia zapiszą się jako nowy profil.");
		}

		return Lang.t(this.selected == Profiles.active() ? "Aktywny profil: zmiany ustawień zapisują się w nim same." : "Ustawienia wszystkich modułów i miejsca na ekranie zapisane pod jedną nazwą.");
	}

	private int listTop() {
		return 30;
	}

	private int visibleRows() {
		return Math.max(1, (this.height - 32 - this.listTop()) / Slab.ROW);
	}

	private void renderSlab(GuiGraphics context, int mouseX, int mouseY) {
		List<Profiles.Profile> profiles = Profiles.all();
		Draw.text(context, this.font, Lang.t("Twoje profile") + " (" + profiles.size() + ")", 14, 14, Theme.TEXT_3);
		this.scroll = Math.max(0, Math.min(this.scroll, profiles.size() - this.visibleRows()));
		int top = this.listTop();
		boolean chosen = false;
		for (int i = 0; i < this.visibleRows() && i + this.scroll < profiles.size(); i++) {
			Profiles.Profile profile = profiles.get(i + this.scroll);
			int y = top + i * Slab.ROW;
			boolean selected = profile == this.selected && !this.importing;
			boolean active = profile == Profiles.active();
			boolean hover = this.menu == null && Ui.inside(mouseX, mouseY, 8, y, this.split - 16, Slab.ROW);
			if (selected) {
				chosen = true;
				Slab.choose(this.parent, y, Slab.ROW, top, this.height);
			}

			ModuleIcons.styledAt(context, "tool_profiles", 23, y + 15, selected ? 23 : hover ? 20 : 18, 18, 1.0F);
			Slab.rowText(context, this.font, y, this.split - 10, profile.name, Lang.t(active ? "Aktywny" : "Kliknij dwa razy, żeby wczytać"), Theme.TEXT);
		}

		if (!chosen) {
			((KerfMenu) this.parent).childTab(-1, 0);
		}

		int x = Slab.pageX(this.split);
		int w = Math.min(330, Slab.pageW(this.width, this.split));
		ModuleIcons.styledAt(context, "tool_profiles", x + 13, Slab.headY(this.split) + 10, 26, 26, 1.0F);
		int y = Slab.head(context, this.font, this.split, this.width, this.importing ? Lang.t("Importuj kod") : this.selected.name, this.pageText(), 0);
		EditBox field = this.importing ? this.code : this.name;
		Slab.field(context, x, y, w - (this.importing ? 62 : 92), 18, this.getFocused() == field);
		int line = y + (this.importing ? 26 : 80);
		for (String text : Draw.wrap(this.font, this.status, Slab.pageW(this.width, this.split), 3)) {
			Draw.text(context, this.font, text, x, line, this.statusColor);
			line += 10;
		}
	}

	private boolean clickSlab(MouseButtonEvent click, boolean doubled) {
		int i = (int) Math.floor((click.y() - this.listTop()) / Slab.ROW);
		if (click.x() < 8 || click.x() >= this.split - 8 || i < 0 || i >= this.visibleRows() || i + this.scroll >= Profiles.all().size()) {
			return false;
		}

		this.pick(Profiles.all().get(i + this.scroll), click, doubled);
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll = Math.max(0, this.scroll - (int) Math.signum(verticalAmount));
		return true;
	}

	private void createNew() {
		this.importing = false;
		this.selected = Profiles.create(Lang.t("Profil"));
		this.say(Lang.t("Nowy profil z obecnych ustawień. Zmieniaj ustawienia i wczytuj profile, kiedy chcesz."), Theme.SUCCESS);
		this.rebuildWidgets();
	}

	/** Click in a profile: the left button chooses it, a double click loads it, the right button opens its menu. */
	private void pick(Profiles.Profile profile, MouseButtonEvent click, boolean doubled) {
		this.importing = this.split == 0 && this.importing;
		this.selected = profile;
		if (SettingsScreen.button(click) == 1) {
			this.rebuildWidgets();
			this.openMenu(profile, (int) click.x(), (int) click.y());
			return;
		}

		Ui.click();
		// Podwójne kliknięcie od razu wczytuje profil.
		if (doubled && profile != Profiles.active()) {
			Profiles.switchTo(profile);
			this.say(Lang.t("Wczytano profil: ") + profile.name, Theme.SUCCESS);
		} else if (this.split > 0) {
			this.status = "";
		}

		this.rebuildWidgets();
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
		this.menu = ContextMenu.open(this.font, mx, my, this.width, this.height, this.actions(profile));
		Ui.click();
	}

	private List<ContextMenu.Entry> actions(Profiles.Profile profile) {
		boolean active = profile == Profiles.active();
		return List.of(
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
			}, Profiles.all().size() > 1));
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

		if (this.split > 0) {
			return this.clickSlab(click, doubled);
		}

		int card = this.cardAt(click.x(), click.y());
		if (card == 0) {
			Ui.click();
			this.createNew();
			return true;
		}

		if (card > 0) {
			this.pick(Profiles.all().get(card - 1), click, doubled);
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
		if (this.split > 0) {
			this.renderSlab(context, mouseX, mouseY);
		} else {
			this.renderCards(context, mouseX, mouseY);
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

	private void renderCards(GuiGraphics context, int mouseX, int mouseY) {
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

		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_profiles"), x + (CARD_W - 28) / 2, y + 11, 28, active ? Theme.TEXT : Theme.TEXT_2);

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
