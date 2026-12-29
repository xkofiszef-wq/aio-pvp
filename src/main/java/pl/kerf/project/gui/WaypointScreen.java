package pl.kerf.project.gui;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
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
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.config.PixelGrid;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.libs.gui.RowScroll;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Waypoints;

/**
 * Menu waypointów: formularz (nazwa, współrzędne, kolor z wybieraka, opcjonalna ikona) i lista z usuwaniem.
 * Współrzędne wpisują się same z twojej pozycji; zmieniasz je tylko, gdy chcesz punkt gdzie indziej.
 */
public class WaypointScreen extends Screen implements MenuScale.Scaled, KerfMenu.SlabPage {
	private static final int ROW = 26;
	private static final int FORM_W = 216;
	/** Szerokość prawej kolumny karty formularza (wybierak koloru, hex, ostatnie kolory). */
	private static final int PICK_COL = 92;
	private static final int PICKER = 70;
	private String query = "";
	private int formX;
	/** Width of the list slab in the new menu, 0 = classic look. */
	private int split;
	/** Left edge of the box with the drawn icon. */
	private int iconBoxX;
	private int formTop;
	private int listW;
	private int iconY;
	private final Screen parent;
	// Stan formularza żyje w polach, bo init() odtwarza widżety (np. po powrocie z edytora ikony).
	private String name = "";
	private String x = "";
	private String y = "";
	private String z = "";
	private boolean useIcon;
	/** A drawing or the id of an item, see {@link Waypoints.Point}. */
	private String icon = "";
	/** Id of the look, empty = the default one. */
	private String look = "";
	private String message = "";
	private int messageColor = Theme.TEXT;
	private final RowScroll scroll = new RowScroll();
	private ContextMenu menu;
	/** Wiersze wjeżdżają kaskadą po otwarciu, hover przechodzi płynnie. */
	private final Entrance entrance = new Entrance();
	private final Hovers<String> hovers = new Hovers<>();
	private int left;
	private int panelW;
	private int formBottom;
	private int pickerRecentX;
	private int pickerRecentY;
	private final ColorPicker picker = new ColorPicker(0xFF30FFFF, argb -> this.color = argb);
	private int color = 0xFF30FFFF;
	/** Punkt, który właśnie edytujesz (null = dodajesz nowy). */
	private Waypoints.Point editing;

	public WaypointScreen(Screen parent) {
		super(Component.literal(Lang.t("Waypointy")));
		this.parent = parent;
		this.fillPosition();
	}


	/** What stands on the marker: the first letter of the name, a block or item, or a drawing. */
	private void openIconMenu(int x, int y) {
		this.menu = ContextMenu.open(this.font, x, y, this.width, this.height, List.of(
			ContextMenu.Entry.of("Litera", () -> {
				this.setIcon("");
				this.rebuildWidgets();
			}),
			ContextMenu.Entry.of("Blok albo item", this::openItemPicker),
			ContextMenu.Entry.of("Rysunek", this::openIconEditor)));
	}

	/** Looks to choose from; one that is not the default also brings its icon and color. */
	private void openLookMenu(int x, int y) {
		List<ContextMenu.Entry> entries = new java.util.ArrayList<>();
		for (pl.kerf.project.render.MarkerLook look : Modules.WAYPOINTS.looks.all()) {
			entries.add(ContextMenu.Entry.of(look.id.isEmpty() ? "Domyślny" : look.name, () -> {
				this.look = look.id;
				if (!look.id.isEmpty()) {
					this.setIcon(look.icon);
					this.color = look.color.argb();
				}

				this.rebuildWidgets();
			}));
		}

		entries.add(ContextMenu.Entry.of("Edytor wyglądu…", () -> {
			MarkerLookScreen editor = new MarkerLookScreen(Ui.host(this, this.parent), pl.kerf.project.render.MarkerLook.Kind.WAYPOINT, this.look);
			//? if <26.2 {
			this.minecraft.setScreen(editor);
			//?} else {
			/*this.minecraft.gui.setScreen(editor);
			*///?}
		}));
		this.menu = ContextMenu.open(this.font, x, y, this.width, this.height, entries);
	}

	private void setIcon(String icon) {
		this.icon = icon;
		this.useIcon = !icon.isEmpty();
	}

	private boolean itemIcon() {
		return this.icon.indexOf(':') >= 0;
	}

	private void openItemPicker() {
		WaypointItemScreen picker = new WaypointItemScreen(Ui.host(this, this.parent), this.icon, this::setIcon);
		//? if <26.2 {
		this.minecraft.setScreen(picker);
		//?} else {
		/*this.minecraft.gui.setScreen(picker);
		*///?}
	}

	private void openIconEditor() {
		//? if <26.2 {
		this.minecraft.setScreen(new WaypointIconScreen(Ui.host(this, this.parent), this.itemIcon() ? "" : this.icon, this::drawn));
		//?} else {
		/*this.minecraft.gui.setScreen(new WaypointIconScreen(Ui.host(this, this.parent), this.itemIcon() ? "" : this.icon, this::drawn));
		*///?}
	}

	/** An empty drawing leaves the block or item that was there before. */
	private void drawn(String grid) {
		if (!grid.isEmpty() || !this.itemIcon()) {
			this.setIcon(grid);
		}
	}

	/** Wpisuje twoją aktualną pozycję do pól X, Y, Z. */
	private void fillPosition() {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			this.x = String.valueOf(client.player.getBlockX());
			this.y = String.valueOf(client.player.getBlockY());
			this.z = String.valueOf(client.player.getBlockZ());
		}
	}

	@Override
	protected void init() {
		this.fields.clear();
		this.split = Ui.split(this, this.parent);
		// Jako strona menu: cała szerokość strony bez własnego panelu i przycisku "Gotowe".
		this.panelW = Ui.embedded(this, this.parent) ? this.width - 4 : Math.min(this.width - 12, 460);
		this.left = (this.width - this.panelW) / 2;
		int inner = this.left + 8;
		int content = this.panelW - 16;
		int top = Ui.PAD + 22;
		// Dwie kolumny: lista z wyszukiwarką po lewej, karta formularza po prawej.
		this.formX = inner + content - FORM_W;
		// W bardzo wąskim oknie lista dostaje minimum 64 i zasłania mniej niż wcześniej; nazwy w wierszach się skracają.
		this.listW = Math.max(64, this.formX - 8 - inner);
		this.formX = Math.max(this.formX, inner + this.listW + 8);
		this.field(inner, top, this.listW, Lang.t("Szukaj"), this.query, 32, null, value -> {
			this.query = value;
			this.scroll.reset();
		});
		if (this.split > 0) {
			// New menu: the list on the left slab, the form is the page of the chosen point.
			inner = 8;
			this.listW = this.split - 16;
			this.formX = Slab.pageX(this.split) - 8;
			Slab.placeSearch(this.fields.get(0).box, this.split);
			this.fields.remove(0);
			top = Slab.headBottom(this.font, this.split, this.width, this.pageText());
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Nowy waypoint tutaj")), button -> this.cancelEdit())
				.dimensions(8, this.height - 25, this.split - 16, 17).style(FlatButton.Style.PRIMARY).build());
		}

		this.formTop = top;
		// Karta formularza: po lewej pola i przyciski, po prawej wybierak koloru, żeby całość była niska i mieściła się na stronie menu.
		int fx = this.formX + 8;
		int leftW = this.split > 0 ? Math.min(220, Slab.pageW(this.width, this.split) - PICK_COL - 16) : FORM_W - 8 - PICK_COL - 8 - 8;
		this.iconBoxX = fx + leftW - 20;
		int rx = fx + leftW + (this.split > 0 ? 16 : 8);
		int y = top;
		this.field(fx, y, leftW, Lang.t("Nazwa"), this.name, 32, null, value -> this.name = value);
		this.field(fx, y + 22, leftW, "X", this.x, 8, "-?\\d*", value -> this.x = value);
		this.field(fx, y + 44, leftW, "Y", this.y, 8, "-?\\d*", value -> this.y = value);
		this.field(fx, y + 66, leftW, "Z", this.z, 8, "-?\\d*", value -> this.z = value);
		this.iconY = y + 88;
		int toggleW = this.useIcon ? leftW - 22 : leftW;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Ikona") + ": " + Lang.t(!this.useIcon ? "Litera" : this.itemIcon() ? "Item" : "Rysunek")),
			button -> this.openIconMenu(fx, this.iconY + 19)).dimensions(fx, this.iconY, toggleW, 18).build());
		pl.kerf.project.render.MarkerLook chosen = Modules.WAYPOINTS.looks.get(this.look);
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Styl") + ": " + (chosen.id.isEmpty() ? Lang.t("Domyślny") : chosen.name)),
			button -> this.openLookMenu(fx, this.iconY + 41)).dimensions(fx, this.iconY + 22, leftW, 18).build());

		// Wybierak koloru: kwadrat + pasek odcienia, pod nim pole hex i ostatnie kolory.
		this.picker.layout(rx, y, PICKER);
		this.picker.setColor(this.color);
		this.addRenderableWidget(this.picker.hexField(this.font, rx, y + PICKER + 6, PICK_COL));
		this.pickerRecentX = rx;
		this.pickerRecentY = y + PICKER + 6 + 24;

		// Przy edycji istniejącego punktu: "Zapisz" zmienia go, "Anuluj" wraca do dodawania nowego.
		int saveY = y + 134;
		String saveLabel = Lang.t(this.editing != null ? "Zapisz" : "Dodaj");
		int saveWidth = this.editing != null ? leftW - 52 : leftW;
		this.addRenderableWidget(FlatButton.builder(Component.literal(saveLabel), button -> this.add()).dimensions(fx, saveY, saveWidth, 20).style(FlatButton.Style.PRIMARY).build());
		if (this.editing != null) {
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t(this.split > 0 ? "Usuń" : "Anuluj")), button -> {
				if (this.split > 0) {
					Modules.WAYPOINTS.delete(this.editing);
				}

				this.cancelEdit();
			}).dimensions(fx + saveWidth + 4, saveY, 48, 20).build());
		}
		this.formBottom = saveY + 20 + 16;
		if (!Ui.embedded(this, this.parent)) {
			this.addRenderableWidget(FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(inner, this.height - Ui.PAD - 28, content, 20).build());
		}
	}

	/** Pola formularza z ich prostokątem: tło w stylu menu rysuje się pod polem bez vanillowej ramki. */
	private record Field(EditBox box, int x, int y, int w) {
	}

	private final List<Field> fields = new java.util.ArrayList<>();

	private void field(int fx, int fy, int fw, String hint, String value, int max, String regex, Consumer<String> setter) {
		EditBox field = new EditBox(this.font, fx + 5, fy + 5, fw - 10, 10, Component.literal(hint));
		field.setBordered(false);
		field.setTextShadow(!Theme.slab);
		field.setTextColor(Theme.TEXT);
		this.fields.add(new Field(field, fx, fy, fw));
		field.setMaxLength(max);
		//? if <26.1.2 {
		if (regex != null) {
			field.setFilter(text -> text.matches(regex));
		}

		//?}
		field.setValue(value);
		field.setHint(pl.kerf.libs.gui.Fields.hint(hint));
		//? if <26.1.2 {
		field.setResponder(setter);
		//?} else {
		/*// Ta wersja Minecrafta nie ma filtra znaków w polu tekstowym: niepasujący tekst wracamy do ostatniego poprawnego.
		String[] last = {value};
		field.setResponder(text -> {
			if (regex != null && !text.matches(regex)) {
				field.setValue(last[0]);
				return;
			}

			last[0] = text;
			setter.accept(text);
		});
		*///?}
		this.addRenderableWidget(field);
	}

	/** Największa współrzędna X/Z w świecie (granica mapy). */
	private static final int WORLD_LIMIT = 29_999_984;

	/** Błąd w polu koordynatu (czerwona ramka i podpowiedź) albo null, gdy wartość jest dobra; nazwa i szukajka bez kontroli. */
	private String fieldError(Field field) {
		String axis = field.box.getMessage().getString();
		if (axis.length() != 1) {
			return null;
		}

		return coordError(axis, field.box.getValue());
	}

	public static String coordError(String axis, String text) {
		if (text.isEmpty() || text.equals("-")) {
			return Lang.t("Wpisz liczbę.");
		}

		try {
			long value = Long.parseLong(text);
			long limit = axis.equals("Y") ? 20_000_000L : WORLD_LIMIT;
			return Math.abs(value) > limit ? Lang.t("Poza światem (najwyżej ") + limit + ")." : null;
		} catch (NumberFormatException e) {
			return Lang.t("Wpisz liczbę.");
		}
	}

	private void add() {
		Minecraft client = Minecraft.getInstance();
		String invalid = coordError("X", this.x) != null ? "X" : coordError("Y", this.y) != null ? "Y" : coordError("Z", this.z) != null ? "Z" : null;
		if (invalid != null) {
			String text = invalid.equals("X") ? this.x : invalid.equals("Y") ? this.y : this.z;
			this.message = invalid + ": " + coordError(invalid, text);
			this.messageColor = Theme.DANGER;
			return;
		}

		try {
			String icon = this.useIcon ? this.icon : "";
			int px = Integer.parseInt(this.x);
			int py = Integer.parseInt(this.y);
			int pz = Integer.parseInt(this.z);
			boolean edit = this.editing != null;
			String error = edit
				? Modules.WAYPOINTS.update(client, this.editing, this.name, px, py, pz, this.color, icon, this.look)
				: Modules.WAYPOINTS.create(client, this.name, px, py, pz, this.color, icon, this.look, List.of());
			this.message = error != null ? error : Lang.t(edit ? "Zapisano waypoint: " : "Dodano waypoint: ") + this.name;
			this.messageColor = error != null ? Theme.DANGER : Theme.SUCCESS;
			if (error == null) {
				this.editing = null;
				this.name = "";
				this.icon = "";
				this.look = "";
				this.useIcon = false;
				this.fillPosition();
				this.rebuildWidgets();
			}
		} catch (NumberFormatException e) {
			this.message = Lang.t("Podaj współrzędne X, Y i Z.");
			this.messageColor = Theme.DANGER;
		}
	}

	/** Klik w punkt na liście: jego dane trafiają do formularza, a "Dodaj" zmienia się w "Zapisz". */
	private void startEdit(Waypoints.Point point) {
		this.editing = point;
		this.name = point.name();
		this.x = String.valueOf(point.x());
		this.y = String.valueOf(point.y());
		this.z = String.valueOf(point.z());
		this.color = point.color();
		this.useIcon = !point.icon().isEmpty();
		this.icon = point.icon();
		this.look = Modules.WAYPOINTS.looks.get(point.look()).id;
		this.message = this.split > 0 ? "" : Lang.t("Edytujesz: ") + point.name();
		this.messageColor = Theme.WARNING;
		this.rebuildWidgets();
	}

	private void cancelEdit() {
		this.editing = null;
		this.name = "";
		this.icon = "";
		this.look = "";
		this.useIcon = false;
		this.message = "";
		this.fillPosition();
		this.rebuildWidgets();
	}

	/** Punkty tego świata po filtrze z wyszukiwarki (po fragmencie nazwy, bez rozróżniania wielkości liter). */
	private List<Waypoints.Point> shown() {
		List<Waypoints.Point> all = Modules.WAYPOINTS.here(this.minecraft);
		String needle = this.query.trim().toLowerCase(java.util.Locale.ROOT);
		return needle.isEmpty() ? all : all.stream().filter(point -> point.name().toLowerCase(java.util.Locale.ROOT).contains(needle)).toList();
	}

	private int listTop() {
		return this.split > 0 ? 53 : Ui.PAD + 22 + 36;
	}

	private int rowH() {
		return this.split > 0 ? Slab.ROW : ROW;
	}

	/** Description under the title of the page. */
	private String pageText() {
		if (this.editing == null) {
			return Lang.t("Zapisuje miejsce, w którym stoisz. Możesz też wpisać inne współrzędne.");
		}

		return Lang.t("Odległość: ") + this.distance(this.editing) + " m" + (this.editing.fromParty() ? ". " + Lang.t("od ") + this.editing.sharedBy() : "") + ".";
	}

	private long distance(Waypoints.Point point) {
		return this.minecraft.player == null ? 0 : Math.round(Math.sqrt(this.minecraft.player.distanceToSqr(point.x() + 0.5, point.y(), point.z() + 0.5)));
	}

	private int visibleRows() {
		int bottom = this.split > 0 ? 26 : Ui.embedded(this, this.parent) ? 8 : 34;
		return Math.max(1, (this.height - Ui.PAD - bottom - this.listTop()) / this.rowH());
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
		// Formularz w karcie po prawej, pola z tłem w stylu menu.
		String formTitle = this.editing != null ? Lang.t("Edycja waypointa") : Lang.t("Nowy waypoint");
		if (this.split > 0) {
			inner = 8;
			boolean searching = this.getFocused() instanceof EditBox box && box.getX() < this.split;
			Slab.search(context, this.split, searching);
			Slab.head(context, this.font, this.split, this.width, this.editing != null ? this.editing.name() : formTitle, this.pageText(), 0);
			if (this.editing != null) {
				this.badge(context, this.editing, Slab.pageX(this.split), Slab.headY(this.split) - 3, 26);
			} else {
				ModuleIcons.styledAt(context, "tool_waypoints", Slab.pageX(this.split) + 13, Slab.headY(this.split) + 10, 26, 26, 1.0F);
			}
		} else {
			context.drawString(this.font, formTitle.toUpperCase(java.util.Locale.ROOT), this.formX + 4, Ui.PAD + 8, Theme.TEXT_4, false);
			Ui.card(context, this.formX, Ui.PAD + 18, FORM_W, this.formBottom - Ui.PAD - 18 - 2, false);
		}

		for (Field field : this.fields) {
			String error = this.fieldError(field);
			if (this.split > 0 && error == null) {
				Slab.field(context, field.x, field.y, field.w, 18, this.getFocused() == field.box);
			} else {
				Ui.field(context, field.x, field.y, field.w, 18, this.getFocused() == field.box, false, error != null);
			}

			if (error != null && Ui.inside(mouseX, mouseY, field.x, field.y, field.w, 18)) {
				Tip.offer(error);
			}

			String axis = field.box.getMessage().getString();
			if (axis.length() == 1) {
				context.drawString(this.font, axis, field.x + field.w - 12, field.y + 5, Theme.TEXT_4, false);
			}
		}

		this.picker.render(context);
		this.picker.renderRecent(context, this.pickerRecentX, this.pickerRecentY);
		if (this.useIcon) {
			int boxX = this.iconBoxX;
			boolean over = Ui.inside(mouseX, mouseY, boxX, this.iconY, 20, 18);
			if (Theme.slab) {
				Draw.raised(context, boxX, this.iconY, 20, 18, 3, over ? Theme.CTL_2 : Theme.CTL);
			} else {
				Ui.card(context, boxX, this.iconY, 20, 18, over);
			}

			this.drawIcon(context, this.icon, boxX + 2, this.iconY + 1);
		}
		context.drawString(this.font, Ui.ellipsis(this.font, this.message, this.split > 0 ? Slab.pageW(this.width, this.split) : FORM_W - 8), this.formX + (this.split > 0 ? 8 : 4), this.formBottom - 10, this.messageColor, false);

		List<Waypoints.Point> list = this.shown();
		int top = this.listTop();
		if (this.split > 0) {
			Draw.text(context, this.font, Draw.fit(this.font, Lang.t("Waypointy w tym świecie") + " (" + list.size() + ")", this.split - 24), 14, 38, Theme.TEXT_3);
		} else {
			context.drawString(this.font, (Lang.t("Waypointy w tym świecie") + " (" + list.size() + ")").toUpperCase(java.util.Locale.ROOT), inner, top - 12, Theme.TEXT_4, false);
		}

		if (list.isEmpty()) {
			EmptyState.render(context, this.font, inner, top, this.listW, this.visibleRows() * this.rowH(), this.query.isEmpty() ? Draw.Icon.PIN : Draw.Icon.SEARCH,
					this.query.isEmpty() ? "Brak waypointów w tym świecie." : "Brak wyników.",
					this.query.isEmpty() ? "Wpisz nazwę w formularzu i kliknij Dodaj: zapisze miejsce, w którym stoisz." : "Zmień albo wyczyść wyszukiwanie.");
		}

		this.scroll.clamp(list.size(), this.visibleRows());
		this.scroll.frame();
		int first = this.scroll.first();
		int off = this.scroll.offset(this.rowH());
		int listBottom = top + this.visibleRows() * this.rowH();
		if (this.split > 0) {
			this.renderRows(context, list, mouseX, mouseY, top, listBottom, first, off);
			list = List.of();
		}

		// Płynne przewijanie: wiersz zapasu pod spodem, przycięty do pola listy.
		context.enableScissor(inner - 2, top, inner + this.listW + 2, listBottom);
		for (int i = 0; i <= this.visibleRows() && i + first < list.size(); i++) {
			Waypoints.Point point = list.get(i + first);
			int ry = top + i * ROW - off + this.entrance.offset(i, 8);
			boolean rowHover = this.menu == null && mouseY >= top && mouseY < listBottom && Ui.inside(mouseX, mouseY, inner, ry, this.listW, ROW - 2);
			Ui.card(context, inner, ry, this.listW, ROW - 2, point.equals(this.editing) ? 1.0F : this.hovers.get(point.name(), rowHover));
			if (Waypoints.known(point.icon()).isEmpty()) {
				// Plakietka jak na HUD: kolorowe kółko z pierwszą literą nazwy.
				Draw.roundExact(context, inner + 5, ry + 3, 18, 18, 9, point.color());
				String initial = point.name().isEmpty() ? "?" : point.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
				context.drawString(this.font, initial, inner + 14 - this.font.width(initial) / 2, ry + 8, 0xFFFFFFFF, true);
			} else {
				this.drawIcon(context, point.icon(), inner + 5, ry + 5);
			}

			double distance = Math.sqrt(this.minecraft.player.distanceToSqr(point.x() + 0.5, point.y(), point.z() + 0.5));
			int textW = Math.max(8, this.listW - 30 - this.buttonsWidth() - 4);
			String tag = point.fromParty() ? " " + Lang.t("(party)") : "";
			String name = Ui.ellipsis(this.font, point.name(), textW - this.font.width(tag));
			int nameColor = point.hidden() ? Theme.TEXT_4 : point.color();
			context.drawString(this.font, name, inner + 30, ry + 4, nameColor, false);
			if (!tag.isEmpty()) {
				context.drawString(this.font, tag, inner + 30 + this.font.width(name), ry + 4, Theme.TEXT_3, false);
			}

			String info = point.x() + " " + point.y() + " " + point.z() + "  " + Math.round(distance) + "m" + (point.fromParty() ? "  " + Lang.t("od ") + point.sharedBy() : "");
			context.drawString(this.font, Ui.ellipsis(this.font, info, textW), inner + 30, ry + 14, point.hidden() ? Theme.TEXT_4 : Theme.TEXT_3, false);
			int bx = inner + this.listW - this.buttonsWidth();
			this.iconButton(context, mouseX, mouseY, bx, ry, point.hidden() ? "tool_eye_off" : "tool_eye", false, true);
			bx += 20;
			if (Modules.PARTY.inParty()) {
				this.iconButton(context, mouseX, mouseY, bx, ry, "tool_share", false, true, Modules.WAYPOINTS.isShared(point));
				bx += 20;
			}

			this.iconButton(context, mouseX, mouseY, bx, ry, "tool_trash", true, true);
		}

		context.disableScissor();
		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		// Pole hex wybieraka: czerwona ramka, dopóki kod koloru jest niepełny albo błędny.
		this.picker.renderHexState(context, mouseX, mouseY);
		if (this.menu != null) {
			this.menu.render(context, this.font, mouseX, mouseY);
		} else if (!Ui.embedded(this, this.parent)) {
			Tip.render(context, mouseX, mouseY);
		}
	}

	/** Rows of the new menu: badge, name, coordinates and small buttons (in a small window only the eye; the rest is in the right click menu). */
	private void renderRows(GuiGraphics context, List<Waypoints.Point> list, int mouseX, int mouseY, int top, int bottom, int first, int off) {
		boolean chosen = false;
		context.enableScissor(0, top, this.split, bottom);
		for (int i = 0; i <= this.visibleRows() && i + first < list.size(); i++) {
			Waypoints.Point point = list.get(i + first);
			int y = top + i * Slab.ROW - off;
			boolean over = this.menu == null && mouseY >= top && mouseY < bottom && Ui.inside(mouseX, mouseY, 8, y, this.split - 16, Slab.ROW);
			boolean selected = point.equals(this.editing);
			if (selected) {
				chosen = true;
				Slab.choose(this.parent, y, Slab.ROW, top, bottom);
			}

			this.badge(context, point, 14, y + 6, 18);
			int bx = this.split - 10 - this.buttonsWidth();
			String info = this.distance(point) + " m,  " + point.x() + " " + point.y() + " " + point.z() + (point.fromParty() ? "  " + Lang.t("od ") + point.sharedBy() : "");
			Slab.rowText(context, this.font, y, bx - 4, point.name(), info, point.hidden() && !over && !selected ? Theme.TEXT_3 : Theme.TEXT);
			this.rowIcon(context, mouseX, mouseY, bx, y, point.hidden() ? "tool_eye_off" : "tool_eye", !point.hidden());
			if (this.shareButton()) {
				this.rowIcon(context, mouseX, mouseY, bx + 18, y, "tool_share", Modules.WAYPOINTS.isShared(point));
			}
		}

		context.disableScissor();
		if (!chosen) {
			((KerfMenu) this.parent).childTab(-1, 0);
		}
	}

	private boolean shareButton() {
		return Modules.PARTY.inParty() && (this.split == 0 || !Slab.small(this.split));
	}

	private void rowIcon(GuiGraphics context, int mouseX, int mouseY, int x, int y, String icon, boolean on) {
		boolean hover = Ui.inside(mouseX, mouseY, x, y + 6, 16, 18);
		ModuleIcons.drawSized(context, ModuleIcons.texture(icon), x + 2, y + 9, 12, hover ? Theme.TEXT : on ? Theme.TEXT_2 : Theme.TEXT_3);
	}

	/** Icon of a point: the one drawn by the player or a round badge with the first letter, like on the HUD. */
	private void badge(GuiGraphics context, Waypoints.Point point, int x, int y, int size) {
		if (!Waypoints.known(point.icon()).isEmpty()) {
			this.drawIcon(context, point.icon(), x + (size - 15) / 2, y + (size - 15) / 2);
			return;
		}

		Draw.cut(context, x, y, size, size, size / 4, Draw.TL | Draw.TR | Draw.BR | Draw.BL, point.color());
		String initial = point.name().isEmpty() ? "?" : point.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
		boolean light = ((point.color() >> 16 & 0xFF) * 3 + (point.color() >> 8 & 0xFF) * 6 + (point.color() & 0xFF)) / 10 > 140;
		Draw.text(context, this.font, initial, x + (size + 1 - this.font.width(initial)) / 2, y + size / 2 - 4, light ? 0xFF1A1410 : 0xFFFFFFFF);
	}

	/** Menu pod prawym przyciskiem na wierszu: edycja, kordy do schowka, ukrycie, udostępnienie party, usunięcie. */
	private void openMenu(Waypoints.Point point, int mx, int my) {
		List<ContextMenu.Entry> entries = new java.util.ArrayList<>();
		entries.add(ContextMenu.Entry.of("Edytuj", () -> this.startEdit(point)));
		entries.add(ContextMenu.Entry.of("Kopiuj koordynaty", () -> {
			this.minecraft.keyboardHandler.setClipboard(point.x() + " " + point.y() + " " + point.z());
			this.message = Lang.t("Skopiowano koordynaty: ") + point.name();
			this.messageColor = Theme.SUCCESS;
		}));
		entries.add(ContextMenu.Entry.of(point.hidden() ? "Pokaż" : "Ukryj", () -> Modules.WAYPOINTS.toggleHidden(point)));
		if (Modules.PARTY.inParty()) {
			entries.add(ContextMenu.Entry.of(Modules.WAYPOINTS.isShared(point) ? "Cofnij udostępnienie" : "Udostępnij party", () -> {
				boolean now = Modules.WAYPOINTS.share(point);
				this.message = Lang.t(now ? "Udostępniono party: " : "Cofnięto udostępnienie: ") + point.name();
				this.messageColor = Theme.SUCCESS;
			}));
		}

		entries.add(ContextMenu.Entry.of("Usuń", () -> {
			Modules.WAYPOINTS.delete(point);
			if (point.equals(this.editing)) {
				this.cancelEdit();
			}
		}));
		this.menu = ContextMenu.open(this.font, mx, my, this.width, this.height, entries);
		Ui.click();
	}

	/** Do testu: menu pod prawym przyciskiem dla pierwszego waypointa na liście. */
	public boolean openMenuForTest() {
		List<Waypoints.Point> list = this.shown();
		if (list.isEmpty()) {
			return false;
		}

		this.openMenu(list.get(0), this.width / 2, this.listTop() + 10);
		return true;
	}

	/** Do testu: puste pole X (czerwona ramka) i błędny kod w polu hex. */
	public void invalidForTest() {
		for (Field field : this.fields) {
			if (field.box.getMessage().getString().equals("X")) {
				field.box.setValue("");
			}
		}

		this.picker.hexForTest("#12");
	}

	/** Szerokość przycisków na końcu wiersza: oczko, udostępnij (tylko w party) i usuń, po 18 px z odstępem 2 px. */
	private int buttonsWidth() {
		if (this.split > 0) {
			return this.shareButton() ? 34 : 16;
		}

		return Modules.PARTY.inParty() ? 58 : 38;
	}

	/** Mały przycisk z ikoną 9x9 na końcu wiersza; danger = czerwony po najechaniu (usuwanie). */
	private void iconButton(GuiGraphics context, int mouseX, int mouseY, int bx, int ry, String icon, boolean danger, boolean enabled) {
		this.iconButton(context, mouseX, mouseY, bx, ry, icon, danger, enabled, false);
	}

	/** active = przycisk włączony (np. punkt udostępniony): wypełnienie w kolorze akcentu. */
	private void iconButton(GuiGraphics context, int mouseX, int mouseY, int bx, int ry, String icon, boolean danger, boolean enabled, boolean active) {
		boolean hover = enabled && Ui.inside(mouseX, mouseY, bx, ry + 1, 18, ROW - 4);
		int fill = active ? Theme.mix(Theme.ACCENT, 0xFF000000, hover ? 0.1F : 0.3F) : hover ? (danger ? Theme.DANGER : Theme.SURFACE_3) : Theme.SURFACE_2;
		Draw.roundExact(context, bx, ry + 2, 18, ROW - 6, 4, fill);
		ModuleIcons.drawSized(context, ModuleIcons.texture(icon), bx + 3, ry + 3, 12, enabled ? Theme.TEXT : Theme.TEXT_4);
	}

	/** Ikona 15x15 w skali 1:1 (bez ikony nic nie rysuje). */
	private void drawIcon(GuiGraphics context, String icon, int ix, int iy) {
		net.minecraft.world.item.ItemStack item = Waypoints.item(icon);
		if (!item.isEmpty()) {
			Waypoints.drawItem(context, item, ix, iy, 16.0F);
			return;
		}

		int[] pixels = PixelGrid.decode(icon);
		for (int i = 0; i < pixels.length; i++) {
			if (pixels[i] >>> 24 != 0) {
				int px = ix + i % PixelGrid.SIZE;
				int py = iy + i / PixelGrid.SIZE;
				context.fill(px, py, px + 1, py + 1, pixels[i]);
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.menu != null) {
			// Pierwszy klik należy do menu: wybiera pozycję albo tylko je zamyka.
			if (this.menu.click(click.x(), click.y())) {
				Ui.click();
			}

			this.menu = null;
			return true;
		}

		int inner = this.left + 8;
		if (this.useIcon && Ui.inside(click.x(), click.y(), this.iconBoxX, this.iconY, 20, 18)) {
			if (this.itemIcon()) {
				this.openItemPicker();
			} else {
				this.openIconEditor();
			}

			Ui.click();
			return true;
		}

		if (this.picker.click(click.x(), click.y())) {
			this.color = this.picker.color();
			return true;
		}

		if (this.picker.clickRecent(click.x(), click.y(), this.pickerRecentX, this.pickerRecentY)) {
			this.color = this.picker.color();
			return true;
		}

		List<Waypoints.Point> list = this.shown();
		int listTop = this.listTop();
		boolean inList = click.y() >= listTop && click.y() < listTop + this.visibleRows() * this.rowH();
		int first = this.scroll.first();
		int off = this.scroll.offset(this.rowH());
		if (this.split > 0) {
			if (inList && this.clickRow(click, list, listTop, first, off)) {
				return true;
			}

			inList = false;
		}

		for (int i = 0; inList && i <= this.visibleRows() && i + first < list.size(); i++) {
			Waypoints.Point point = list.get(i + first);
			int ry = listTop + i * ROW - off + 1;
			if (SettingsScreen.button(click) == 1 && Ui.inside(click.x(), click.y(), inner, ry - 1, this.listW, ROW - 2)) {
				this.openMenu(point, (int) click.x(), (int) click.y());
				return true;
			}

			int bx = inner + this.listW - this.buttonsWidth();
			if (Ui.inside(click.x(), click.y(), bx, ry, 18, ROW - 4)) {
				Modules.WAYPOINTS.toggleHidden(point);
				Ui.click();
				return true;
			}

			bx += 20;
			if (Modules.PARTY.inParty()) {
				if (Ui.inside(click.x(), click.y(), bx, ry, 18, ROW - 4)) {
					boolean now = Modules.WAYPOINTS.share(point);
					this.message = Lang.t(now ? "Udostępniono party: " : "Cofnięto udostępnienie: ") + point.name();
					this.messageColor = Theme.SUCCESS;
					Ui.click();
					return true;
				}

				bx += 20;
			}

			if (Ui.inside(click.x(), click.y(), bx, ry, 18, ROW - 4)) {
				Modules.WAYPOINTS.delete(point);
				if (point.equals(this.editing)) {
					this.cancelEdit();
				}

				Ui.click();
				return true;
			}

			// Klik w resztę wiersza wybiera punkt do edycji.
			if (Ui.inside(click.x(), click.y(), inner, ry - 1, this.listW - this.buttonsWidth() - 2, ROW - 2)) {
				this.startEdit(point);
				return true;
			}
		}

		return super.mouseClicked(click, doubled);
	}

	private boolean clickRow(MouseButtonEvent click, List<Waypoints.Point> list, int top, int first, int off) {
		int i = (int) Math.floor((click.y() - top + off) / Slab.ROW);
		if (click.x() < 8 || click.x() >= this.split - 8 || i < 0 || i + first >= list.size()) {
			return false;
		}

		Waypoints.Point point = list.get(i + first);
		int bx = this.split - 10 - this.buttonsWidth();
		if (SettingsScreen.button(click) == 1) {
			this.openMenu(point, (int) click.x(), (int) click.y());
		} else if (click.x() >= bx && click.x() < bx + 17) {
			Modules.WAYPOINTS.toggleHidden(point);
		} else if (this.shareButton() && click.x() >= bx + 17) {
			boolean now = Modules.WAYPOINTS.share(point);
			this.message = Lang.t(now ? "Udostępniono party: " : "Cofnięto udostępnienie: ") + point.name();
			this.messageColor = Theme.SUCCESS;
		} else {
			this.startEdit(point);
		}

		Ui.click();
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.picker.dragged(click.x(), click.y())) {
			this.color = this.picker.color();
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (this.picker.release()) {
			return true;
		}

		return super.mouseReleased(click);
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
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll.scrollBy(-(float) Math.signum(verticalAmount));
		return true;
	}

	@Override
	public void onClose() {
		// Osadzony w menu (strona okna SettingsScreen) zamyka tylko stronę, inaczej wraca do poprzedniego ekranu.
		Ui.back(this, this.parent);
	}
}
