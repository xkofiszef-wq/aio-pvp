package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.AioPvp;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/**
 * The new main menu: three slabs that stand on each other (sections, list of modules, page of the chosen module). The chosen
 * row is a part of the slab on its right. Behaviour that both menus share (settings controls, history, key capture,
 * embedded screens) lives in {@link SettingsScreen}; this class only has its own layout, drawing and clicks.
 */
public final class KerfMenu extends SettingsScreen {
	/** A tool screen that fills the list and the page; it lays its left part on the list slab, see {@link Ui#split}. */
	interface SlabPage {
	}

	private enum Kind { HEAD, GROUP, MODULE, SECTION, NOTE, TOOL }

	/** A row of the list; y in the coordinates of the scrolled content. */
	private record Row(Kind kind, Module module, String text, String note, boolean sub, int x, int y, int w, int h) {
	}

	/** An entry of the rail on the left; count -1 = a tool, without a number. */
	private record Nav(String icon, String label, int count, Runnable action, java.util.function.BooleanSupplier active) {
	}

	/** Pages of the menu settings: name, description and icon. */
	private static final String[][] SECTIONS = {
		{"Wygląd menu", "Kolory, ikony i czcionka menu.", "tool_packs"},
		{"Ogólne", "Język, rozmiar i klawisz otwierający menu.", "tool_settings"},
		{"Bezpieczeństwo", "Funkcje, na które część serwerów nie pozwala.", "cat_items"}
	};
	private static final int CUT = 14;
	private static final int FILLET = 6;
	private static final int TILE_GAP = 5;
	private static final int PREVIEW_W = 180;
	private static final int PREVIEW_H = 150;
	private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");

	/** Remembered between openings: the page of the menu settings and the module to return to after them. */
	private static int section;
	private static Module lastModule;

	private final List<Row> rows = new ArrayList<>();
	private final List<Nav> nav = new ArrayList<>();
	private final Map<Object, Integer> controlHeights = new HashMap<>();
	private final Anim navTab = new Anim(-1.0F, 18.0F);
	private final Anim rowTab = new Anim(-1.0F, 18.0F);
	private List<String> description = List.of();
	private int listContentH;
	private int toolStart;
	private boolean small;
	private int childTabY = -1;
	private int childTabH;
	private boolean draggingMap;
	private float mapGrabX;
	private float mapGrabY;
	/** Guide lines shown while the position map is dragged, in game GUI pixels; -1 = none. */
	private float guideX = -1.0F;
	private float guideY = -1.0F;

	/** Tool opened straight away by its key or command: closing it closes the whole menu, until the player goes somewhere else. */
	private String direct;
	/** Grid view: true = the tiles are on screen, false = the page of the chosen module. */
	private boolean browsing = true;

	public KerfMenu(Screen parent) {
		super(parent);
	}

	/** The menu with one of its tools already open (icon id of the tool); in the classic menu the tool is a screen of its own. */
	public static Screen tool(String icon) {
		if (Modules.GUI_THEME.classic()) {
			return icon.equals("tool_party") ? new PartyScreen(null) : icon.equals("tool_friends") ? new FriendsScreen(null) : new WaypointScreen(null);
		}

		KerfMenu menu = new KerfMenu(null);
		menu.direct = icon;
		return menu;
	}

	// --- layout ---

	@Override
	protected void init() {
		if (picked) {
			picked = false;
			this.browsing = false;
		}

		WorldShot.request(PREVIEW_W, PREVIEW_H, this.minecraft.getWindow().getWidth() / (float) this.width);
		this.ww = Math.min(this.width - 16, 820);
		this.wh = Math.min(this.height - 12, 470);
		this.wx = (this.width - this.ww) / 2;
		this.wy = (this.height - this.wh) / 2;
		this.small = this.ww < 600 || this.wh < 330;
		this.contentX = this.listX();
		this.contentW = this.wx + this.ww - this.contentX;
		this.english = Lang.english();
		this.scaleSetting = Modules.GUI_THEME.menuScale.get();
		this.panel.set(1.0F);
		this.cardScroll.set((float) this.cardScrollTarget);

		this.search = Fields.plain(this.font, "Szukaj", this.small ? "Szukaj..." : "Szukaj funkcji i ustawień", 32);
		this.search.setValue(query);
		this.search.setTextColor(Theme.TEXT);
		Fields.place(this.search, this.listX() + 27, this.wy + this.top() + 6, this.searchWidth() - 24, 10);
		this.search.setResponder(text -> {
			query = text;
			this.cardScrollTarget = 0.0;
			this.refresh();
		});
		this.addRenderableWidget(this.search);

		if (openModule != null && openModule != Modules.GUI_THEME && !this.listed(openModule)) {
			favoritesOnly = false;
			enabledOnly = false;
		}

		if (openModule != null && query.isBlank() && Groups.of(openModule) != null) {
			expanded.add(Groups.of(openModule));
		}

		this.buildSide();
		this.refresh();
		if (openModule == null) {
			openModule = lastModule != null && this.listed(lastModule) ? lastModule : this.firstModule();
		}

		this.buildPanel(openModule == null ? Modules.ALL.get(0) : openModule);
		this.pageAnim.set(1.0F);
		this.navTab.set(-1.0F);
		this.rowTab.set(-1.0F);
		this.showSelected();
		if (this.embedded != null) {
			this.embedded.init(this.embedW(), this.embedH());
		} else if (this.direct != null) {
			this.openTool(this.direct);
		}
	}

	private int top() {
		return this.small ? 8 : 10;
	}

	private int railW() {
		return this.small ? 30 : 112;
	}

	int listX() {
		return this.wx + this.railW();
	}

	int listW() {
		if (this.grid() && !(this.embedded instanceof SlabPage)) {
			return this.browsing ? this.wx + this.ww - this.listX() : 0;
		}

		return this.small ? 138 : 212;
	}

	/** The modules fill the whole window as tiles and a module opens in their place; the menu settings keep their list. */
	private boolean grid() {
		return Modules.GUI_THEME.moduleList.is(1) && !this.settingsOpen();
	}

	private boolean tiles() {
		return this.grid() && this.browsing && this.embedded == null;
	}

	private void browse() {
		this.browsing = true;
		this.pageAnim.set(0.0F);
	}

	private int searchWidth() {
		return this.grid() ? this.small ? 190 : 240 : this.listW() - 18;
	}

	private int pageX() {
		return this.listX() + this.listW();
	}

	private int pageRight() {
		return this.wx + this.ww - (this.small ? 9 : 14);
	}

	private int listTop() {
		return this.wy + this.top() + 45;
	}

	private int listBottom() {
		return this.wy + this.wh - (this.settingsOpen() ? 32 : 8);
	}

	/** The opened tool lies on the list and the page; other embedded screens only on the page, if it is wide enough for them. */
	private boolean wide() {
		return this.embedded instanceof SlabPage || this.grid() && !this.browsing || this.embedded != null && this.wx + this.ww - this.pageX() < 400;
	}

	private boolean settingsOpen() {
		return openModule == Modules.GUI_THEME;
	}

	@Override
	int quickShown() {
		return 0;
	}

	@Override
	int embedX() {
		return this.embedded instanceof SlabPage || this.wide() ? this.listX() : this.pageX();
	}

	@Override
	int embedW() {
		return this.wx + this.ww - this.embedX();
	}

	@Override
	int embedY() {
		return this.embedded instanceof SlabPage ? this.wy : this.wy + (this.small ? 28 : 38);
	}

	@Override
	int embedH() {
		return this.wy + this.wh - this.embedY();
	}

	/** Called by the embedded tool while it draws: where its chosen row is, so the row becomes a part of the page slab. */
	void childTab(int y, int h) {
		this.childTabY = y;
		this.childTabH = h;
	}

	@Override
	void embed(Screen child) {
		this.childTabY = -1;
		this.rowTab.set(-1.0F);
		// Changing the page is not closing the tool the menu was opened for.
		String opened = this.direct;
		this.direct = null;
		if (!(child instanceof SlabPage)) {
			// A color picker and the like belong to the page of a module.
			this.browsing = false;
		}

		super.embed(child);
		this.direct = opened;
	}

	@Override
	public void closeEmbedded() {
		if (this.embedded != null && this.direct != null) {
			this.direct = null;
			this.onClose();
			return;
		}

		if (this.embedded != null) {
			this.rowTab.set(-1.0F);
		}

		super.closeEmbedded();
	}

	// --- rail ---

	@Override
	void buildSide() {
		this.side.clear();
		this.nav.clear();
		int[] counts = new int[Module.Category.values().length];
		int all = 0;
		int favorites = 0;
		for (Module module : Modules.ALL) {
			if (hidden(module)) {
				continue;
			}

			all++;
			counts[module.category.ordinal()]++;
			favorites += Modules.GUI_THEME.isFavorite(module) ? 1 : 0;
		}

		this.nav.add(this.categoryNav("cat_all", "Wszystkie", all, null, false));
		this.nav.add(this.categoryNav("cat_favorites", "Ulubione", favorites, null, true));
		for (Module.Category entry : Module.Category.values()) {
			this.nav.add(this.categoryNav("cat_" + entry.name().toLowerCase(Locale.ROOT), entry.label, counts[entry.ordinal()], entry, false));
		}

		this.toolStart = this.nav.size();
		if (this.minecraft.player != null) {
			this.nav.add(new Nav("tool_hud_editor", "Edytor HUD", -1, () -> this.go(new HudEditorScreen(this)), () -> false));
		}

		this.nav.add(this.toolNav("tool_party", "Party", PartyScreen.class, () -> new PartyScreen(this)));
		this.nav.add(this.toolNav("tool_friends", "Znajomi", FriendsScreen.class, () -> new FriendsScreen(this)));
		this.nav.add(this.toolNav("tool_waypoints", "Waypointy", WaypointScreen.class, () -> new WaypointScreen(this)));
		this.nav.add(this.toolNav("tool_profiles", "Profile", ProfilesScreen.class, () -> new ProfilesScreen(this)));
		this.nav.add(this.toolNav("tool_packs", "Paczki zasobów", PackManagerScreen.class, () -> new PackManagerScreen(this)));
		this.nav.add(this.toolNav("tool_gallery", "Galeria", GalleryScreen.class, () -> new GalleryScreen(this)));
		this.nav.add(new Nav("tool_settings", "Ustawienia", -1, () -> {
			this.closeEmbedded();
			this.search.setValue("");
			this.buildPanel(Modules.GUI_THEME);
		}, () -> this.settingsOpen() && !(this.embedded instanceof SlabPage)));
	}

	private Nav categoryNav(String icon, String label, int count, Module.Category entry, boolean favorites) {
		return new Nav(icon, label, count, () -> {
			category = entry;
			favoritesOnly = favorites;
			this.closeEmbedded();
			this.leaveSettings();
			this.search.setValue("");
			this.cardScrollTarget = 0.0;
			this.browse();
			this.refresh();
		}, () -> !(this.embedded instanceof SlabPage) && !this.settingsOpen() && query.isBlank() && category == entry && favoritesOnly == favorites);
	}

	private Nav toolNav(String icon, String label, Class<?> type, java.util.function.Supplier<Screen> screen) {
		return new Nav(icon, label, -1, () -> {
			this.leaveSettings();
			this.embed(screen.get());
		}, () -> this.embedded != null && this.embedded.getClass() == type);
	}

	private void go(Screen screen) {
		//? if <26.2 {
		this.minecraft.setScreen(screen);
		//?} else {
		/*this.minecraft.gui.setScreen(screen);
		*///?}
	}

	private void leaveSettings() {
		if (this.settingsOpen()) {
			this.buildPanel(lastModule != null ? lastModule : Modules.ALL.get(0));
		}
	}

	private int navH() {
		return this.small ? Math.min(14, (this.wh - 22) / Math.max(1, this.nav.size())) : 19;
	}

	private int navY(int index) {
		int h = this.navH();
		return index < this.toolStart ? this.wy + this.top() + (this.small ? 0 : 30) + index * h
			: this.wy + this.wh - (this.small ? 12 : 16) - (this.nav.size() - index) * h;
	}

	private int navX() {
		return this.wx + (this.small ? 4 : 8);
	}

	private int navAt(double mx, double my) {
		for (int i = 0; i < this.nav.size(); i++) {
			if (inside(mx, my, this.navX(), this.navY(i), this.listX() - this.navX(), this.navH())) {
				return i;
			}
		}

		return -1;
	}

	// --- list ---

	private static boolean hidden(Module module) {
		return module == Modules.GUI_THEME || module == Modules.PARTY_VOTE;
	}

	private boolean listed(Module module) {
		return !hidden(module) && this.inCategory(module) && (!enabledOnly || module.on());
	}

	private boolean inCategory(Module module) {
		return favoritesOnly ? Modules.GUI_THEME.isFavorite(module) : category == null || module.category == category;
	}

	private Module firstModule() {
		for (Row row : this.rows) {
			if (row.kind == Kind.MODULE) {
				return row.module;
			}
		}

		return null;
	}

	/** Name of the setting that made the module match the search; empty = the module itself matches, null = no match. */
	private static String match(Module module, String q) {
		if (module.name.toLowerCase(Locale.ROOT).contains(q)) {
			return "";
		}

		for (Setting<?> setting : module.settings) {
			if (!setting.hidden && Lang.t(setting.label).toLowerCase(Locale.ROOT).contains(q)) {
				return Lang.t(setting.label);
			}
		}

		return Lang.t(module.description).toLowerCase(Locale.ROOT).contains(q) ? "" : null;
	}

	@Override
	void refresh() {
		this.rows.clear();
		String q = query.trim().toLowerCase(Locale.ROOT);
		if (this.settingsOpen() && q.isEmpty()) {
			for (int i = 0; i < SECTIONS.length; i++) {
				this.row(Kind.SECTION, null, SECTIONS[i][0], SECTIONS[i][1], false, 30);
			}
		} else if (!q.isEmpty()) {
			// Pages of the menu (Friends, Waypoints...) first; the "Enabled" filter is only about modules.
			for (int i = this.toolStart; i < this.nav.size() && !enabledOnly; i++) {
				if (Lang.t(this.nav.get(i).label).toLowerCase(Locale.ROOT).contains(q)) {
					this.row(Kind.TOOL, null, this.nav.get(i).label, this.nav.get(i).icon, false, this.rowH());
				}
			}

			for (Module module : Modules.ALL) {
				String found = hidden(module) || enabledOnly && !module.on() ? null : match(module, q);
				if (found != null) {
					this.row(Kind.MODULE, module, "", found, false, this.rowH());
				}
			}

			if (this.rows.isEmpty()) {
				this.row(Kind.NOTE, null, Lang.t("Nic nie pasuje do \"") + query.trim() + "\"", "", false, 34);
			}
		} else {
			this.fillCategory();
		}

		this.listContentH = this.rows.isEmpty() ? 0 : this.rows.get(this.rows.size() - 1).y + this.rows.get(this.rows.size() - 1).h;
		this.cardScrollTarget = Math.max(0.0, Math.min(this.cardScrollTarget, this.listContentH - (this.listBottom() - this.listTop())));
	}

	private void fillCategory() {
		// Groups only where they make the list shorter: favorites and the "Enabled" filter show plain modules.
		boolean grouped = !favoritesOnly && !enabledOnly;
		List<GroupModule> groups = new ArrayList<>();
		List<Module> single = new ArrayList<>();
		for (Module module : Modules.ALL) {
			if (!this.listed(module)) {
				continue;
			}

			GroupModule group = grouped ? Groups.of(module) : null;
			if (group == null) {
				single.add(module);
			} else if (!groups.contains(group)) {
				groups.add(group);
			}
		}

		if (!groups.isEmpty() && this.grid()) {
			for (GroupModule group : groups) {
				this.row(Kind.HEAD, null, group.name, "", false, 17);
				for (Module member : group.members) {
					if (this.listed(member)) {
						this.row(Kind.MODULE, member, "", "", false, this.rowH());
					}
				}
			}

			if (!single.isEmpty()) {
				this.row(Kind.HEAD, null, "Moduły", "", false, 17);
			}
		} else if (!groups.isEmpty()) {
			this.row(Kind.HEAD, null, "Grupy", "", false, 17);
			for (GroupModule group : groups) {
				boolean open = expanded.contains(group);
				this.row(Kind.GROUP, group, "", "", false, this.rowH() + (open ? 0 : 1));
				if (open) {
					for (int i = 0; i < group.members.size(); i++) {
						this.row(Kind.MODULE, group.members.get(i), "", "", true, this.rowH() + (i == group.members.size() - 1 ? 6 : 0));
					}
				}
			}

			if (!single.isEmpty()) {
				this.row(Kind.HEAD, null, "Moduły", "", false, 17);
			}
		}

		for (Module module : single) {
			this.row(Kind.MODULE, module, "", "", false, this.rowH());
		}

		if (favoritesOnly) {
			this.row(Kind.NOTE, null, single.isEmpty() ? "Brak ulubionych. Kliknij gwiazdkę obok modułu, żeby był tutaj." : "Gwiazdka obok modułu dodaje go tu albo usuwa.", "", false, 34);
		} else if (this.rows.isEmpty()) {
			this.row(Kind.NOTE, null, "Brak funkcji w tym widoku.", "", false, 34);
		}
	}

	private void row(Kind kind, Module module, String text, String note, boolean sub, int h) {
		Row last = this.rows.isEmpty() ? null : this.rows.get(this.rows.size() - 1);
		int y = last == null ? 0 : last.y + last.h;
		if (!this.grid() || kind != Kind.MODULE && kind != Kind.TOOL) {
			this.rows.add(new Row(kind, module, text, note, sub, 0, y, this.listW() - 18, h));
			return;
		}

		int width = this.wx + this.ww - this.listX() - 18;
		int columns = Math.max(1, width / (this.small ? 170 : 200));
		int w = (width - (columns - 1) * TILE_GAP) / columns;
		boolean beside = last != null && (last.kind == Kind.MODULE || last.kind == Kind.TOOL) && last.x + 2 * w + TILE_GAP <= width;
		this.rows.add(new Row(kind, module, text, note, false, beside ? last.x + w + TILE_GAP : 0, beside ? last.y : y, w, (this.small ? 22 : 33) + TILE_GAP));
	}

	private int rowH() {
		return this.small ? 18 : 20;
	}

	/** Height of the clickable part of a row, without the gap under it. */
	private int body(Row row) {
		if (this.grid()) {
			return row.kind == Kind.MODULE || row.kind == Kind.TOOL ? row.h - TILE_GAP : row.h;
		}

		return row.kind == Kind.GROUP || row.kind == Kind.MODULE || row.kind == Kind.TOOL ? this.rowH() : row.h;
	}

	private int rowY(Row row) {
		return this.listTop() + row.y - Math.round(this.cardScroll.get());
	}

	private Row rowAt(double mx, double my) {
		if (this.wide() || my < this.listTop() || my >= this.listBottom() || mx < this.listX() + 8 || mx >= this.pageX() - 7) {
			return null;
		}

		for (Row row : this.rows) {
			int y = this.rowY(row);
			boolean across = !this.grid() || mx >= this.listX() + 8 + row.x && mx < this.listX() + 8 + row.x + row.w;
			if (across && my >= y && my < y + this.body(row)) {
				return row;
			}
		}

		return null;
	}

	private Row selectedRow() {
		if (this.settingsOpen()) {
			return query.isBlank() && this.rows.size() > section ? this.rows.get(section) : null;
		}

		for (Row row : this.rows) {
			if (row.kind == Kind.MODULE && row.module == openModule) {
				return row;
			}
		}

		return null;
	}

	/** Scrolls the list so the chosen module is visible. */
	private void showSelected() {
		Row row = this.selectedRow();
		int view = this.listBottom() - this.listTop();
		if (row != null) {
			this.cardScrollTarget = Math.max(row.y + row.h - view, Math.min(this.cardScrollTarget, row.y));
			this.cardScrollTarget = Math.max(0.0, Math.min(this.cardScrollTarget, Math.max(0, this.listContentH - view)));
		}
	}

	private int toggleX(Row row) {
		return this.grid() ? this.listX() + 8 + row.x + row.w - 28 : this.pageX() - (row.sub ? 14 : 10) - 20;
	}

	@Override
	Module cardAt(double mx, double my) {
		return null;
	}

	// --- page ---

	@Override
	int previewH() {
		return 0;
	}

	@Override
	int rowsTop() {
		return this.wy + (this.small ? 8 : 12) + 27 + this.description.size() * 10 + (this.small ? 2 : 7);
	}

	@Override
	int rowsBottom() {
		return this.wy + this.wh - 12;
	}

	@Override
	int panelX() {
		return this.pageX() + (this.small ? 9 : 14);
	}

	@Override
	int panelW() {
		return Math.min(this.grid() ? 440 : 330, this.pageRight() - this.panelX() - (this.previewShown() ? PREVIEW_W + 16 : 0) - (this.panelContentH > this.rowsBottom() - this.rowsTop() ? 5 : 0));
	}

	private boolean previewShown() {
		Module module = this.panelModule;
		return module != null && module.preview && this.pageRight() - this.panelX() >= PREVIEW_W + 16 + 210
			&& (module instanceof HudModule hud ? hud.hasPreview() || hud.movable() : module == Modules.HIT_COLOR || module == Modules.HITBOXES || module == Modules.CROSSHAIR
			|| module == Modules.BLOCK_OUTLINE || module == Modules.HEALTH || module == Modules.DAMAGE_CALC || module == Modules.NAMETAGS);
	}

	@Override
	void buildPanel(Module module) {
		boolean same = module == this.panelModule && this.panelContentH > 0;
		boolean settings = this.settingsOpen();
		super.buildPanel(module);
		if (module == Modules.GUI_THEME) {
			this.controls.removeIf(control -> sectionOf(control) != section);
		} else {
			lastModule = module;
			// On/off is in the header and the quick bar belongs to the classic menu.
			this.controls.subList(0, 2).clear();
		}

		// The first header would only repeat that these are settings.
		this.controls.removeIf(control -> control instanceof HeaderControl header && header.title.equals("Ustawienia"));
		int y = 0;
		this.controlHeights.clear();
		for (Control control : this.controls) {
			int h = this.heightOf(control);
			control.y = y;
			this.controlHeights.put(control, h);
			if (control instanceof TextControl text) {
				text.field.setTextColor(Theme.TEXT);
			} else if (control instanceof BindControl bind) {
				bind.field.setTextColor(Theme.TEXT);
			}

			y += h;
		}

		this.panelContentH = y;
		String text = module == Modules.GUI_THEME ? SECTIONS[section][1] : module.description;
		this.description = Draw.wrap(this.font, Lang.t(text), Math.min(400, this.grid() ? this.pageRight() - this.listX() - 14 : this.pageRight() - this.panelX()), this.small ? 2 : 3);
		if (same) {
			this.pageAnim.set(1.0F);
		}

		if (settings != this.settingsOpen()) {
			this.cardScrollTarget = 0.0;
			this.rowTab.set(-1.0F);
			this.refresh();
		}
	}

	private static int sectionOf(Control control) {
		Modules.GuiTheme theme = Modules.GUI_THEME;
		if (control.setting == theme.language || control.setting == theme.menuScale || control.setting == theme.updateNotice
			|| control instanceof MenuKeyControl || control instanceof ActionControl action && action.label.equals("Wybierz preset")) {
			return 1;
		}

		return control.setting == theme.rememberRisky ? 2 : control.setting != null ? 0 : -1;
	}

	private int heightOf(Control control) {
		return control instanceof LockedControl ? 30 : control instanceof ActionControl || control instanceof BindControl ? 23 : this.small ? 19 : 21;
	}

	private int heightNow(Control control) {
		return this.controlHeights.getOrDefault(control, 21);
	}

	private void choose(Module module) {
		this.closeEmbedded();
		this.browsing = false;
		this.pageAnim.set(0.0F);
		if (module != this.panelModule) {
			this.buildPanel(module);
		}
	}

	@Override
	int[] bar(int which) {
		return which == BAR_PANEL
			? new int[] {this.panelX() + this.panelW() + 4, this.rowsTop(), this.rowsBottom(), this.panelContentH}
			: new int[] {this.pageX() - 5, this.listTop(), this.listBottom(), this.listContentH};
	}

	@Override
	boolean grabBars(double mx, double my) {
		return !this.wide() && this.grabBar(mx, my, BAR_CARDS) || this.embedded == null && !this.tiles() && this.grabBar(mx, my, BAR_PANEL);
	}

	// --- input ---

	private int closeLeft() {
		return this.wx + this.ww - (this.small ? 26 : 28);
	}

	private int closeTop() {
		return this.wy + (this.small ? 10 : 14);
	}

	@Override
	boolean mouseClicked0(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		int button = button(click);
		if (this.clickModal(mx, my, button)) {
			return true;
		}

		if (inside(mx, my, this.closeLeft(), this.closeTop(), 16, 16)) {
			Ui.click();
			this.onClose();
			return true;
		}

		int entry = this.navAt(mx, my);
		if (entry >= 0) {
			this.press("nav" + entry);
			Ui.click();
			this.setFocused(null);
			this.direct = null;
			this.nav.get(entry).action.run();
			return true;
		}

		if (!this.wide() && inside(mx, my, this.listX() + 8, this.wy + this.top(), this.searchWidth(), 20)) {
			this.closeEmbedded();
			this.setFocused(this.search);
			this.clickWidgets(click, doubled);
			return true;
		}

		if (this.embedded != null) {
			if (!(this.embedded instanceof SlabPage) && inside(mx, my, this.embedX() + 9, this.wy + 12, 18, 18)) {
				Ui.click();
				// Same as Esc: a page with a step inside (a picker) goes one step back first.
				this.embedded.onClose();
				return true;
			}

			if (this.insideEmbed(mx, my)) {
				return this.embedded.mouseClicked(this.toEmbedded(click), doubled);
			}
		}

		if (!this.wide() && mx >= this.listX() && mx < this.pageX()) {
			this.setFocused(null);
			return this.clickList(mx, my, button);
		}

		if (this.embedded != null || !inside(mx, my, this.pageX(), this.wy, this.wx + this.ww - this.pageX(), this.wh)) {
			return false;
		}

		if (this.clickWidgets(click, doubled)) {
			return true;
		}

		this.setFocused(null);
		return this.clickPage(mx, my, button);
	}

	private boolean clickList(double mx, double my, int button) {
		int filter = this.filterAt(mx, my);
		if (filter >= 0) {
			Ui.click();
			enabledOnly = filter == 1;
			this.cardScrollTarget = 0.0;
			this.refresh();
			return true;
		}

		if (this.settingsOpen() && inside(mx, my, this.listX() + 8, this.wy + this.wh - 25, this.listW() - 16, 17)) {
			Ui.click();
			this.resetAll();
			return true;
		}

		Row row = this.rowAt(mx, my);
		if (row == null || row.kind == Kind.HEAD || row.kind == Kind.NOTE) {
			return false;
		}

		this.press(row.module != null ? row.module : row.text);
		Ui.click();
		if (row.kind == Kind.SECTION) {
			section = this.rows.indexOf(row);
			this.closeEmbedded();
			this.panelModule = null;
			this.buildPanel(Modules.GUI_THEME);
		} else if (row.kind == Kind.TOOL) {
			this.openTool(row.note);
		} else if (button == 1 || row.kind == Kind.MODULE && mx >= this.toggleX(row) - 3) {
			// The right button switches a module (or a whole group) from anywhere in its row.
			row.module.toggle();
			ConfigManager.save();
			if (enabledOnly) {
				this.refresh();
			}
		} else if (row.kind == Kind.GROUP) {
			if (!expanded.remove(row.module)) {
				expanded.add((GroupModule) row.module);
			}

			this.refresh();
		} else if (mx >= this.toggleX(row) - 18) {
			this.toggleStar(row.module);
		} else {
			this.choose(row.module);
		}

		return true;
	}

	private void toggleStar(Module module) {
		Modules.GUI_THEME.toggleFavorite(module);
		this.buildSide();
		this.refresh();
	}

	private boolean clickPage(double mx, double my, int button) {
		if (this.grid() && inside(mx, my, this.pageX() + 9, this.wy + (this.small ? 8 : 12), 18, 18)) {
			Ui.click();
			this.browse();
			return true;
		}

		Module module = this.panelModule;
		int y = this.wy + (this.small ? 8 : 12);
		if (module != Modules.GUI_THEME) {
			if (inside(mx, my, this.closeLeft() - 30, y + 3, 26, 14)) {
				this.press("enabled");
				module.toggle();
				ConfigManager.save();
				Ui.click();
				return true;
			}

			if (inside(mx, my, this.starX() - 3, y + 1, 18, 18)) {
				this.press("star");
				this.toggleStar(module);
				Ui.click();
				return true;
			}
		}

		if (button == 0 && this.mapShown() && inside(mx, my, this.previewX(), this.mapY(), PREVIEW_W, this.mapH())) {
			HudModule hud = (HudModule) module;
			float s = this.mapScale();
			float[] at = this.place(hud);
			float gx = (float) (mx - this.previewX()) / s;
			float gy = (float) (my - this.mapY()) / s;
			// Grabbing beside the element moves it under the cursor.
			boolean on = gx >= at[0] - 3 && gx <= at[0] + hud.boundsW + 3 && gy >= at[1] - 3 && gy <= at[1] + hud.boundsH + 3;
			this.mapGrabX = on ? gx - at[0] : hud.boundsW / 2.0F;
			this.mapGrabY = on ? gy - at[1] : hud.boundsH / 2.0F;
			this.draggingMap = true;
			this.dragMap(mx, my);
			return true;
		}

		if (inside(mx, my, this.panelX(), this.rowsTop(), this.panelW(), this.rowsBottom() - this.rowsTop())) {
			this.clickPanel(mx, my, button);
		}

		return true;
	}

	@Override
	void clickPanel(double mx, double my, int button) {
		int x = this.panelX();
		int w = this.panelW();
		int base = this.rowsTop() - Math.round(this.panelScroll.get());
		for (Control control : List.copyOf(this.controls)) {
			int y = base + control.y;
			int h = this.heightNow(control);
			if (my < y || my >= y + h) {
				continue;
			}

			int left = x + w - this.controlWidth(control, w);
			if (button == 0 && control.resettable() && mx >= left - 16 && mx < left - 2) {
				this.resetSetting(control);
				Ui.click();
			} else if (button == 1 && control.setting != null) {
				this.openSettingMenu(control, (int) mx, (int) my);
			} else if (control instanceof DropdownControl pick) {
				this.clickPick(pick, mx, my, left, y + (h - 14) / 2, w);
			} else if (control instanceof ActionControl action) {
				if (mx < x + this.actionWidth(action, w)) {
					this.press(control);
					Ui.click();
					action.action.run();
				}
			} else if (control instanceof BindControl bind) {
				if (mx < x + BindControl.KEY_W) {
					this.capturingBind = bind;
				} else if (mx >= x + w - 16) {
					Modules.COMMAND_KEYS.binds.remove(bind.bind);
					ConfigManager.save();
					this.rebuildPanel();
				} else {
					this.setFocused(bind.field);
				}
			} else if (!(control instanceof HeaderControl) && !(control instanceof NoteControl) && !(control instanceof LockedControl)) {
				if (control instanceof ToggleControl || control instanceof ColorControl || control instanceof KeybindControl || control instanceof MenuKeyControl) {
					this.press(control);
					Ui.click();
				}

				control.click(mx, my, button, x, y, w);
			}

			return;
		}
	}

	private void clickPick(DropdownControl pick, double mx, double my, int left, int top, int w) {
		if (!inside(mx, my, left, top - 2, this.controlWidth(pick, w), 18)) {
			return;
		}

		int count = pick.setting.options.length;
		if (this.segmented(pick, w)) {
			int sx = left;
			for (int i = 0; i < count; i++) {
				int sw = this.segmentW(pick, i);
				if (mx < sx + sw) {
					pick.setting.set(i);
					break;
				}

				sx += sw;
			}
		} else if (mx < left + 14) {
			pick.setting.set((pick.setting.get() + count - 1) % count);
		} else if (mx >= left + this.controlWidth(pick, w) - 14) {
			pick.setting.set((pick.setting.get() + 1) % count);
		} else {
			this.dropdown = pick;
			this.dropdownAnim.set(0.0F);
		}

		Ui.click();
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.draggingMap) {
			this.dragMap(click.x(), click.y());
			return true;
		}

		if (this.draggingBar != 0) {
			this.dragBar(click.y());
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	boolean mouseReleased0(MouseButtonEvent click) {
		if (this.draggingMap) {
			this.draggingMap = false;
			this.guideX = this.guideY = -1.0F;
			ConfigManager.save();
		}

		return super.mouseReleased0(click);
	}

	@Override
	boolean mouseScrolled0(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.dropdown != null || this.contextMenu != null) {
			return true;
		}

		if (this.insideEmbed(mouseX, mouseY)) {
			return this.embedded.mouseScrolled(mouseX - this.embedX(), mouseY - this.embedY(), horizontalAmount, verticalAmount);
		}

		if (mouseX < this.pageX() && !this.wide()) {
			int max = Math.max(0, this.listContentH - (this.listBottom() - this.listTop()));
			this.cardScrollTarget = Math.max(0.0, Math.min(max, this.cardScrollTarget - verticalAmount * this.rowH() * 1.5));
		} else if (this.embedded == null) {
			int max = Math.max(0, this.panelContentH - (this.rowsBottom() - this.rowsTop()));
			this.panelScrollTarget = Math.max(0.0, Math.min(max, this.panelScrollTarget - verticalAmount * 28.0));
		}

		return true;
	}

	@Override
	boolean charTyped0(net.minecraft.client.input.CharacterEvent input) {
		// Typing anywhere in the menu goes to the search box.
		if (this.embedded == null && this.getFocused() == null) {
			if (this.grid()) {
				this.browse();
			}

			this.setFocused(this.search);
		}

		return super.charTyped0(input);
	}

	@Override
	boolean navigate(KeyEvent input) {
		int key = input.key();
		if (key == InputConstants.KEY_ESCAPE) {
			if (this.dropdown != null) {
				this.dropdown = null;
				return true;
			}

			if (this.grid() && !this.browsing) {
				this.browse();
				return true;
			}

			if (!query.isBlank()) {
				this.search.setValue("");
				this.showSelected();
				return true;
			}
		}

		boolean list = this.getFocused() == null || this.getFocused() == this.search;
		if (list && (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_UP)) {
			this.step(key == InputConstants.KEY_DOWN ? 1 : -1);
			return true;
		}

		if (list && key == InputConstants.KEY_RETURN && this.tiles()) {
			this.setFocused(null);
			this.choose(this.panelModule);
			return true;
		}

		if (list && key == InputConstants.KEY_RETURN && !this.settingsOpen()) {
			this.panelModule.toggle();
			ConfigManager.save();
			return true;
		}

		return this.typeInWidgets(input);
	}

	/** Chooses the next or the previous module of the list. */
	private void step(int direction) {
		int at = this.rows.indexOf(this.selectedRow());
		for (int i = at + direction; i >= 0 && i < this.rows.size(); i += direction) {
			Row row = this.rows.get(i);
			if (row.kind == Kind.SECTION) {
				section = i;
				this.panelModule = null;
				this.buildPanel(Modules.GUI_THEME);
				return;
			}

			if (row.kind == Kind.MODULE) {
				this.buildPanel(row.module);
				this.showSelected();
				return;
			}
		}
	}

	// --- position map ---

	private int previewX() {
		return this.pageRight() - PREVIEW_W;
	}

	private int mapY() {
		return this.rowsTop() + PREVIEW_H + 18;
	}

	private int guiW() {
		return this.minecraft.getWindow().getGuiScaledWidth();
	}

	private int guiH() {
		return this.minecraft.getWindow().getGuiScaledHeight();
	}

	private float mapScale() {
		return (float) PREVIEW_W / this.guiW();
	}

	private int mapH() {
		return Math.round(this.guiH() * this.mapScale());
	}

	private boolean mapShown() {
		return this.previewShown() && this.panelModule instanceof HudModule hud && hud.movable() && this.minecraft.player != null && this.mapY() + this.mapH() <= this.rowsBottom() + 6;
	}

	/** Where the element stands on the game screen; its size is measured here, because a switched off element was never drawn. */
	private float[] place(HudModule hud) {
		hud.boundsW = hud.width(this.minecraft, true) * hud.scale;
		hud.boundsH = hud.height(this.minecraft, true) * hud.scale;
		return hud.boundsAt(this.guiW(), this.guiH());
	}

	private void dragMap(double mx, double my) {
		HudModule hud = (HudModule) this.panelModule;
		this.place(hud);
		float s = this.mapScale();
		float x = (float) (mx - this.previewX()) / s - this.mapGrabX;
		float y = (float) (my - this.mapY()) / s - this.mapGrabY;
		float reach = 5.0F;
		this.guideX = this.guideY = -1.0F;
		float[][] snapX = {{4, 0}, {(this.guiW() - hud.boundsW) / 2, this.guiW() / 2.0F}, {this.guiW() - hud.boundsW - 4, this.guiW() - 2}};
		float[][] snapY = {{4, 0}, {(this.guiH() - hud.boundsH) / 2, this.guiH() / 2.0F}, {this.guiH() - hud.boundsH - 4, this.guiH() - 2}};
		for (int i = 0; i < 3; i++) {
			if (Math.abs(x - snapX[i][0]) < reach) {
				x = snapX[i][0];
				this.guideX = snapX[i][1];
			}

			if (Math.abs(y - snapY[i][0]) < reach) {
				y = snapY[i][0];
				this.guideY = snapY[i][1];
			}
		}

		hud.moveTo(x, y, this.guiW(), this.guiH());
	}

	// --- drawing ---

	@Override
	void paint(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		float opened = Anim.ease(this.open.to(1.0F));
		boolean opening = opened < 0.999F;
		if (opening) {
			float scale = 0.94F + 0.06F * opened;
			float cx = this.wx + this.ww / 2.0F;
			float cy = this.wy + this.wh / 2.0F;
			context.pose().pushMatrix();
			context.pose().translate(cx, cy);
			context.pose().scale(scale, scale);
			context.pose().translate(-cx, -cy);
		}

		boolean wide = this.wide();
		this.drawSlabs(context, wide);
		this.drawRail(context, mouseX, mouseY);
		pl.kerf.project.render.Compat.visible(this.search, !wide);
		if (!wide) {
			this.drawList(context, mouseX, mouseY);
		}

		float t = Anim.ease(this.pageAnim.to(1.0F));
		context.pose().pushMatrix();
		context.pose().translate(0.0F, Math.round((1.0F - t) * 5.0F));
		if (this.embedded != null) {
			if (!(this.embedded instanceof SlabPage)) {
				this.drawChildHead(context, mouseX, mouseY);
			}

			this.paintEmbedded(context, mouseX, mouseY, deltaTicks);
		} else if (!this.tiles()) {
			this.drawPage(context, mouseX, mouseY);
		}

		context.pose().popMatrix();
		this.drawClose(context, mouseX, mouseY);
		this.layoutPanelWidgets();
		this.paintWidgets(context, mouseX, mouseY, deltaTicks);
		if (this.dropdown != null) {
			this.dropdown.renderList(context, mouseX, mouseY);
		}

		if (this.contextMenu != null) {
			this.contextMenu.render(context, this.font, mouseX, mouseY);
		}

		if (opening) {
			context.pose().popMatrix();
		}

		Tip.render(context, mouseX, mouseY);
	}

	/** The rail at the bottom, the list on it and the page on the list; each with the chosen row of the previous one attached. */
	private void drawSlabs(GuiGraphics context, boolean wide) {
		int s = Draw.pixels();
		context.pose().pushMatrix();
		context.pose().scale(1.0F / s, 1.0F / s);
		int right = this.wx + this.ww;
		boolean split = !wide && !this.tiles() || this.embedded instanceof SlabPage;
		Draw.cutPx(context, this.wx * s, this.wy * s, this.railW() * s, this.wh * s, CUT * s, Draw.BL, 0, Theme.RAIL);

		int active = -1;
		for (int i = 0; i < this.nav.size(); i++) {
			if (this.nav.get(i).active.getAsBoolean()) {
				active = i;
			}
		}

		float navY = active < 0 ? -1.0F : this.follow(this.navTab, this.navY(active) - this.wy);
		this.slab(context, s, this.listX(), split ? this.pageX() : right, split ? Theme.LIST : Theme.PAGE, !split, this.navX(), navY, this.navH());
		if (active < 0) {
			this.navTab.set(-1.0F);
		}

		if (split) {
			float y = -1.0F;
			int h = 0;
			int x = this.listX() + 8;
			if (this.embedded instanceof SlabPage) {
				y = this.childTabY < 0 ? -1.0F : this.follow(this.rowTab, this.childTabY);
				h = this.childTabH;
			} else {
				Row row = this.selectedRow();
				if (row != null) {
					// The animation follows the row in the list, so scrolling moves the tab together with it.
					int scroll = Math.round(this.cardScroll.get());
					float at = this.follow(this.rowTab, row.y) - scroll + this.listTop() - this.wy;
					h = this.body(row);
					if (at + this.wy >= this.listTop() - 3 && at + this.wy + h <= this.listBottom() + 3) {
						y = at;
					}
				}
			}

			if (y < 0.0F && h == 0) {
				this.rowTab.set(-1.0F);
			}

			this.slab(context, s, this.pageX(), right, Theme.PAGE, true, x, y, h);
		}

		context.pose().popMatrix();
	}

	private float follow(Anim anim, float target) {
		if (anim.get() < 0.0F) {
			anim.set(target);
		}

		return anim.to(target);
	}

	/**
	 * One slab from x0 to x1 with an optional tab on its left (y from the top of the window, below 0 = no tab): a soft shadow and a
	 * dark side on what lies under it, a lit edge on top of the tab and 45 degree joints between the tab and the slab.
	 */
	private void slab(GuiGraphics context, int s, int x0, int x1, int color, boolean last, int tabX, float tabY, int tabH) {
		int top = this.wy * s;
		int bottom = (this.wy + this.wh) * s;
		int left = x0 * s;
		boolean tab = tabY >= 0.0F;
		int a = tab ? top + Math.round(tabY * s) : bottom;
		int b = tab ? a + tabH * s : bottom;
		int tx = tabX * s;
		int f = FILLET * s;
		int upper = Math.min(f, a - top);
		int lower = Math.min(f, bottom - b);
		int dark = Math.max(1, Math.round(0.8F * s));
		int side = Math.max(1, Math.round(1.8F * s));
		if (Theme.depth) {
			int reach = 9 * s;
			for (int d = 0; d < reach; d++) {
				float k = 1.0F - (float) d / reach;
				int shade = Theme.alpha(0xFF000000, Math.round(92 * k * k));
				context.fill(left - d - 1, top, left - d, tab ? a - upper : bottom, shade);
				if (tab) {
					context.fill(left - d - 1, b + lower, left - d, bottom, shade);
					context.fill(tx + 3 * s - Math.min(d, 5 * s), b + d, left - Math.max(0, lower - d), Math.min(bottom, b + d + 1), shade);
					if (d < 4 * s) {
						context.fill(tx - d - 1, a + 3 * s, tx - d, b - 2 * s, shade);
					}
				}
			}

			context.fill(left - dark, top, left, tab ? a - upper : bottom, Theme.EDGE);
			if (tab) {
				context.fill(left - dark, b + lower + side, left, bottom, Theme.EDGE);
				Draw.cutPx(context, tx - dark, a + dark, left - tx - f + dark, b - a - dark + side, 4 * s, Draw.BL, 0, Theme.EDGE);
				if (lower > 0) {
					Draw.corner(context, left - lower - dark, b + side - dark, lower, Draw.BL, 0, Theme.EDGE);
				}
			}
		}

		if (last) {
			Draw.cutPx(context, left, top, x1 * s - left, bottom - top, CUT * s, Draw.TR, 0, color);
		} else {
			context.fill(left, top, x1 * s, bottom, color);
		}

		if (tab) {
			Draw.cutPx(context, tx, a, left - tx, b - a, 4 * s, Draw.BL, 0, color);
			Draw.corner(context, left - upper, a - upper, upper, Draw.TL, 0, color);
			Draw.corner(context, left - lower, b, lower, Draw.BL, 0, color);
			if (Theme.depth) {
				context.fill(tx, a, left - upper, a + Math.max(1, Math.round(0.6F * s)), Theme.LIFT);
			}
		}
	}

	private void drawRail(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		if (!this.small) {
			ModuleIcons.drawSized(context, Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/logo.png"), this.wx + 12, this.wy + 10, 20, Theme.TEXT);
			context.drawString(font, MenuFont.brand("Kerf Client"), this.wx + 38, this.wy + 16, Theme.TEXT, false);
		}

		int hovered = this.dropdown == null && this.contextMenu == null ? this.navAt(mouseX, mouseY) : -1;
		int h = this.navH();
		for (int i = 0; i < this.nav.size(); i++) {
			Nav entry = this.nav.get(i);
			int y = this.navY(i);
			boolean active = entry.active.getAsBoolean();
			int waiting = entry.icon.equals("tool_friends") ? Modules.PARTY.friends().waiting() : 0;
			float hover = this.hovers.get("nav" + i, hovered == i);
			this.beginPress(context, "nav" + i, this.navX(), y, this.railW() - 8, h);
			int base = this.small ? Math.min(13, h) : 16;
			int size = active ? this.small ? base + 2 : 21 : base + Math.round(hover * 2.0F);
			float cx = this.navX() + (this.small ? 12.5F : 15.0F) + (active && !this.small ? 1.0F : 0.0F);
			ModuleIcons.styledAt(context, entry.icon, cx, y + h / 2.0F - (active && !this.small ? 1.5F : 0.0F), size, base, 1.0F);
			if (!this.small) {
				int color = active ? Theme.TEXT : Theme.mix(Theme.TEXT_3, Theme.TEXT, hover);
				String count = waiting > 0 ? waiting > 99 ? "99+" : Integer.toString(waiting) : entry.count < 0 ? "" : Integer.toString(entry.count);
				int cw = font.width(count);
				Draw.text(context, font, Draw.fit(font, entry.label, this.listX() - this.navX() - 30 - 10 - cw), this.navX() + 28, y + 6, color);
				Draw.text(context, font, count, this.listX() - 10 - cw, y + 6, waiting > 0 ? Theme.ACCENT : Theme.TEXT_3);
			} else {
				if (waiting > 0) {
					context.fill(Math.round(cx) + 5, y + 1, Math.round(cx) + 9, y + 5, Theme.ACCENT);
				}

				if (hovered == i) {
					Tip.offer(entry.label);
				}
			}

			Draw.endPress(context);
		}
	}

	private static final String[] FILTERS = {"Wszystkie", "Włączone"};

	private int filterAt(double mx, double my) {
		if (this.settingsOpen() && query.isBlank()) {
			return -1;
		}

		int x = this.listX() + 14;
		for (int i = 0; i < FILTERS.length; i++) {
			int w = this.font.width(Lang.t(FILTERS[i]));
			if (inside(mx, my, x - 4, this.wy + this.top() + 26, w + 8, 16)) {
				return i;
			}

			x += w + 10;
		}

		return -1;
	}

	private void drawList(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		int x = this.listX() + 8;
		int top = this.wy + this.top();
		boolean focused = this.getFocused() == this.search;
		Draw.cut(context, x, top, this.searchWidth(), 20, 5, Draw.TR | Draw.BL, Theme.RAIL);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_search"), x + 6, top + 5, 10, focused ? Theme.TEXT : Theme.TEXT_3);

		int fy = top + 30;
		if (this.settingsOpen() && query.isBlank()) {
			Draw.text(context, font, "Ustawienia menu", x + 6, fy, Theme.TEXT);
		} else {
			int fx = x + 6;
			int over = this.filterAt(mouseX, mouseY);
			for (int i = 0; i < FILTERS.length; i++) {
				Draw.text(context, font, FILTERS[i], fx, fy, enabledOnly == (i == 1) || over == i ? Theme.TEXT : Theme.TEXT_3);
				fx += font.width(Lang.t(FILTERS[i])) + 10;
			}

			int number = 0;
			boolean found = !query.isBlank();
			for (Module module : Modules.ALL) {
				number += !found && !hidden(module) && this.inCategory(module) && module.on() ? 1 : 0;
			}

			for (Row row : this.rows) {
				number += found && (row.kind == Kind.MODULE || row.kind == Kind.TOOL) ? 1 : 0;
			}

			String count = number + " " + Lang.t(found ? "znalezionych" : "włączonych");
			if (fx + font.width(count) < this.pageX() - 10) {
				Draw.text(context, font, count, this.pageX() - 10 - font.width(count), fy, Theme.TEXT_3);
			}
		}

		int listTop = this.listTop();
		int listBottom = this.listBottom();
		Row over = this.dropdown == null && this.contextMenu == null ? this.rowAt(mouseX, mouseY) : null;
		// The chosen icon is bigger than its row, so the clip lets it stick out by two pixels.
		context.enableScissor(this.listX(), listTop - 2, this.pageX() + 2, listBottom);
		Row selected = this.selectedRow();
		for (Row row : this.rows) {
			int y = this.rowY(row);
			if (row.kind == Kind.GROUP && expanded.contains(row.module)) {
				int h = this.rowH() * (1 + ((GroupModule) row.module).members.size()) + 2;
				if (y + h > listTop && y < listBottom) {
					Draw.cut(context, x, y, this.listW() - 16, h, 5, Draw.TR | Draw.BL, Theme.INSET);
				}
			}
		}

		// The page slab was drawn before the box of an open group, so the tab of the chosen row goes over the box once more.
		if (selected != null && selected.sub) {
			this.coverTab(context, selected);
		}

		for (Row row : this.rows) {
			int y = this.rowY(row);
			if (y + row.h > listTop - 2 && y < listBottom) {
				if (this.grid() && (row.kind == Kind.MODULE || row.kind == Kind.TOOL)) {
					this.drawTile(context, row, x + row.x, y, row == over, row == selected);
				} else {
					this.drawRow(context, row, x, y, row == over, row == selected);
				}
			}
		}

		context.disableScissor();
		this.renderScrollbar(context, this.pageX() - 5, listTop, listBottom, this.listContentH, this.cardScroll.get());
		if (this.settingsOpen()) {
			this.button(context, "Resetuj wszystkie ustawienia", x, this.wy + this.wh - 25, this.listW() - 16, mouseX, mouseY, "resetall", true);
		}
	}

	private void coverTab(GuiGraphics context, Row row) {
		float at = this.rowTab.get() - Math.round(this.cardScroll.get()) + this.listTop();
		if (at < this.listTop() - 3 || at + this.rowH() > this.listBottom() + 3) {
			return;
		}

		int s = Draw.pixels();
		context.pose().pushMatrix();
		context.pose().scale(1.0F / s, 1.0F / s);
		this.slab(context, s, this.pageX(), this.pageX(), Theme.PAGE, false, this.listX() + 8, at - this.wy, this.rowH());
		context.pose().popMatrix();
	}

	private void drawRow(GuiGraphics context, Row row, int x, int y, boolean hovered, boolean selected) {
		Font font = this.font;
		int h = this.body(row);
		if (row.kind == Kind.HEAD) {
			Draw.text(context, font, row.text, x + 7, y + 6, Theme.TEXT_3);
			return;
		}

		if (row.kind == Kind.NOTE) {
			int ty = y + 6;
			for (String line : Draw.wrap(font, Lang.t(row.text), this.listW() - 30, 3)) {
				Draw.text(context, font, line, x + 7, ty, Theme.TEXT_3);
				ty += 10;
			}

			return;
		}

		Object key = row.module != null ? row.module : row.text;
		float hover = this.hovers.get(key, hovered);
		this.beginPress(context, key, x, y, this.listW() - 18, h);
		boolean on = row.module == null || row.module.on();
		int color = on || selected ? Theme.TEXT : Theme.mix(Theme.TEXT_3, Theme.TEXT, hover);
		int ix = x + (row.sub ? this.small ? 14 : 17 : row.kind == Kind.GROUP ? 17 : 7);
		int size = selected ? 23 : 17 + Math.round(hover * 2.0F);
		String icon = row.kind == Kind.SECTION ? SECTIONS[this.rows.indexOf(row)][2] : row.kind == Kind.TOOL ? row.note : row.module.id;
		ModuleIcons.styledAt(context, icon, ix + 8.5F + (selected ? 1.0F : 0.0F), y + h / 2.0F - (selected ? 1.5F : 0.0F), size, 17, on ? 1.0F : 0.5F + 0.5F * Math.max(hover, selected ? 1.0F : 0.0F));
		int tx = ix + 24 + Math.round(hover * 2.0F);
		if (row.kind == Kind.TOOL) {
			this.triangle(context, this.pageX() - 20, y + h / 2, 0, Theme.TEXT_3);
			Draw.text(context, font, Draw.fit(font, row.text, this.pageX() - 26 - tx), tx, y + h / 2 - 4, Theme.mix(Theme.TEXT_2, Theme.TEXT, hover));
		} else if (row.kind == Kind.SECTION) {
			Draw.text(context, font, row.text, tx, y + 6, Theme.TEXT);
			context.drawString(font, MenuFont.small(this.fitSmall(Lang.t(row.note), this.pageX() - 10 - tx)), tx, y + 16, Theme.TEXT_3, false);
		} else if (row.kind == Kind.GROUP) {
			GroupModule group = (GroupModule) row.module;
			boolean open = expanded.contains(group);
			this.triangle(context, x + 6, y + h / 2, open ? 1 : 0, Theme.TEXT_2);
			String count = open ? group.enabledCount() + " " + Lang.t("wł.") : Lang.t("%s w środku, %s wł.").formatted(group.members.size(), group.enabledCount());
			if (this.small) {
				count = group.enabledCount() + "/" + group.members.size();
			}

			var note = MenuFont.small(count);
			int nx = this.pageX() - 14 - font.width(note);
			context.drawString(font, note, nx, y + h / 2 - 4, Theme.TEXT_3, false);
			Draw.text(context, font, Draw.fit(font, group.name, nx - tx - 4), tx, y + h / 2 - 4, color);
			if (hovered) {
				Tip.offer(group.description);
			}
		} else {
			this.drawModule(context, row, tx, y, h, hovered, color);
		}

		Draw.endPress(context);
	}

	private void drawTile(GuiGraphics context, Row row, int x, int y, boolean hovered, boolean selected) {
		Font font = this.font;
		Module module = row.module;
		int h = this.body(row);
		Object key = module != null ? module : row.text;
		float hover = this.hovers.get(key, hovered);
		boolean on = module == null || module.on();
		this.beginPress(context, key, x, y, row.w, h);
		Draw.cut(context, x, y, row.w, h, 5, Draw.TR | Draw.BL, Theme.mix(Theme.LIST, Theme.CTL, Math.max(selected ? 0.45F : 0.0F, hover * 0.55F)));
		ModuleIcons.styledAt(context, module == null ? row.note : module.id, x + 16, y + h / 2.0F, 19 + Math.round(hover * 2.0F), 19, on ? 1.0F : 0.5F + 0.5F * hover);
		int tx = x + 31;
		int ty = this.small ? y + h / 2 - 4 : y + 8;
		int color = on ? Theme.TEXT : Theme.mix(Theme.TEXT_3, Theme.TEXT, hover);
		if (module == null) {
			this.triangle(context, x + row.w - 14, y + h / 2, 0, Theme.TEXT_3);
			Draw.text(context, font, Draw.fit(font, row.text, row.w - 50), tx, y + h / 2 - 4, color);
		} else {
			this.drawModule(context, row, tx, ty + 4 - this.rowH() / 2, this.rowH(), hovered, color);
			if (!this.small) {
				context.drawString(font, MenuFont.small(this.fitSmall(Lang.t(module.description), row.w - 38)), tx, y + 20, Theme.TEXT_3, false);
			}
		}

		Draw.endPress(context);
	}

	private void drawModule(GuiGraphics context, Row row, int tx, int y, int h, boolean hovered, int color) {
		Font font = this.font;
		Module module = row.module;
		int sx = this.toggleX(row);
		boolean favorite = Modules.GUI_THEME.isFavorite(module);
		boolean star = favorite || hovered && !this.small;
		if (star) {
			boolean hot = hovered && this.mouseX >= sx - 18 && this.mouseX < sx - 3;
			this.star(context, sx - 17, y + h / 2 - 6, 11, favorite, hot);
			if (hot) {
				Tip.offer(favorite ? "Usuń z ulubionych" : "Dodaj do ulubionych");
			}
		}

		int right = sx - (star ? 20 : 6);
		String name = Draw.fit(font, module.name, right - tx);
		Draw.text(context, font, name, tx, y + h / 2 - 4, color);
		int used = font.width(name) + 5;
		if (!row.note.isEmpty() && right - tx - used > 24) {
			context.drawString(font, MenuFont.small(this.fitSmall(row.note, right - tx - used)), tx + used, y + h / 2 - 4, Theme.TEXT_3, false);
		}

		float t = this.cardSwitch.computeIfAbsent(module, m -> new Anim(m.on() ? 1.0F : 0.0F, 16.0F)).to(module.on());
		Draw.toggle(context, sx, y + h / 2 - 5, t);
	}

	/** Favorite star: the coloured icon of the chosen style when set, a pale one otherwise. */
	private void star(GuiGraphics context, int x, int y, int size, boolean favorite, boolean hot) {
		String icon = favorite && Modules.GUI_THEME.icons.is(2) ? "star_on" : "cat_favorites";
		ModuleIcons.styledAt(context, icon, x + size / 2.0F, y + size / 2.0F, size, size, favorite ? 1.0F : hot ? 0.9F : 0.45F);
	}

	private String fitSmall(String text, int width) {
		return Slab.fit(this.font, MenuFont::small, text, width);
	}

	/** Filled triangle 4x7 (7x4 when it points down): direction 0 = right, 1 = down, 2 = left; cy is its middle. */
	private void triangle(GuiGraphics context, int x, int cy, int direction, int color) {
		int s = Draw.pixels();
		context.pose().pushMatrix();
		context.pose().scale(1.0F / s, 1.0F / s);
		int depth = 4 * s;
		for (int i = 0; i < depth; i++) {
			int half = Math.max(1, Math.round((depth - i) * 0.875F));
			if (direction == 1) {
				int mid = x * s + 2 * s;
				context.fill(mid - half, cy * s - 2 * s + i, mid + half, cy * s - 2 * s + i + 1, color);
			} else {
				int px = direction == 0 ? x * s + i : (x + 4) * s - i - 1;
				context.fill(px, cy * s - half, px + 1, cy * s + half, color);
			}
		}

		context.pose().popMatrix();
	}

	/** Raised button; returns whether the cursor is over it. */
	private boolean button(GuiGraphics context, String label, int x, int y, int w, int mouseX, int mouseY, Object key, boolean live) {
		boolean hovered = live && inside(mouseX, mouseY, x, y, w, 17);
		float hover = this.hovers.get(key, hovered);
		Draw.raised(context, x, y, w, 17, 4, Theme.mix(Theme.CTL, Theme.CTL_2, hover));
		String text = Draw.fit(this.font, Lang.t(label), w - 8);
		Draw.text(context, this.font, text, x + (w - this.font.width(text)) / 2, y + 5, Theme.TEXT);
		return hovered;
	}

	private void drawClose(GuiGraphics context, int mouseX, int mouseY) {
		boolean hover = inside(mouseX, mouseY, this.closeLeft(), this.closeTop(), 16, 16);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_close"), this.closeLeft() + 2, this.closeTop() + 2, 12, hover ? Theme.TEXT : Theme.TEXT_3);
	}

	/** Header of a screen that belongs to one module (color, sounds...): back arrow and title. */
	private void drawChildHead(GuiGraphics context, int mouseX, int mouseY) {
		int x = this.embedX() + 9;
		int y = this.wy + 12;
		boolean hover = inside(mouseX, mouseY, x, y, 18, 18);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_back"), x + 3, y + 3, 12, hover ? Theme.TEXT : Theme.TEXT_3);
		context.drawString(this.font, MenuFont.title(Draw.fit(this.font, this.embedded.getTitle().getString(), this.embedW() - 80)), x + 22, y + 4, Theme.TEXT, false);
	}

	private Component pageTitle() {
		return MenuFont.title(this.settingsOpen() ? Lang.t(SECTIONS[section][0]) : this.panelModule.name);
	}

	private int starX() {
		return this.headX() + (this.small ? 27 : 35) + this.font.width(this.pageTitle()) + 8;
	}

	/** The header of a page; in the grid view an arrow back to the tiles stands before it. */
	private int headX() {
		return this.panelX() + (this.grid() ? 20 : 0);
	}

	private void drawPage(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		Module module = this.panelModule;
		boolean settings = this.settingsOpen();
		int x = this.panelX();
		int y = this.wy + (this.small ? 8 : 12);
		if (this.grid()) {
			boolean back = inside(mouseX, mouseY, this.pageX() + 9, y, 18, 18);
			ModuleIcons.drawSized(context, ModuleIcons.texture("tool_back"), this.pageX() + 12, y + 3, 12, back ? Theme.TEXT : Theme.TEXT_3);
		}

		int hx = this.headX();
		int icon = this.small ? 20 : 26;
		ModuleIcons.styledAt(context, settings ? SECTIONS[section][2] : module.id, hx + icon / 2.0F, y + 10.0F, icon, icon, 1.0F);
		context.drawString(font, this.pageTitle(), hx + (this.small ? 27 : 35), y + 5, Theme.TEXT, false);
		if (!settings) {
			boolean favorite = Modules.GUI_THEME.isFavorite(module);
			boolean hot = inside(mouseX, mouseY, this.starX() - 3, y + 1, 18, 18);
			this.beginPress(context, "star", this.starX(), y + 4, 12, 12);
			this.star(context, this.starX(), y + 3, 13, favorite, hot);
			Draw.endPress(context);
			if (hot) {
				Tip.offer(favorite ? "Usuń z ulubionych" : "Dodaj do ulubionych");
			}

			float t = this.cardSwitch.computeIfAbsent(module, m -> new Anim(m.on() ? 1.0F : 0.0F, 16.0F)).to(module.on());
			this.beginPress(context, "enabled", this.closeLeft() - 28, y + 5, 20, 10);
			Draw.toggle(context, this.closeLeft() - 28, y + 5, t);
			Draw.endPress(context);
		}

		int dy = y + 27;
		for (String line : this.description) {
			Draw.text(context, font, line, x, dy, Theme.TEXT_3);
			dy += 10;
		}

		this.drawControls(context, mouseX, mouseY);
		if (this.previewShown()) {
			this.drawPreview(context, mouseX, mouseY);
		}
	}

	private void drawControls(GuiGraphics context, int mouseX, int mouseY) {
		int x = this.panelX();
		int w = this.panelW();
		int top = this.rowsTop();
		int bottom = this.rowsBottom();
		int base = top - Math.round(this.panelScroll.get());
		boolean free = this.dropdown == null && this.contextMenu == null && this.capturing == null && this.draggingSlider == null && !this.draggingMap;
		context.enableScissor(x - 4, top, x + w + 8, bottom);
		for (Control control : this.controls) {
			int y = base + control.y;
			int h = this.heightNow(control);
			if (y + h > top && y < bottom) {
				boolean hover = free && inside(mouseX, mouseY, x, Math.max(y, top), w, Math.min(h, bottom - y));
				this.drawControl(context, control, x, y, w, h, hover, mouseX, mouseY);
			}
		}

		context.disableScissor();
		this.renderScrollbar(context, x + w + 4, top, bottom, this.panelContentH, this.panelScroll.get());
	}

	private boolean segmented(DropdownControl pick, int w) {
		int total = 0;
		for (int i = 0; i < pick.setting.options.length; i++) {
			total += this.segmentW(pick, i);
		}

		return pick.setting.options.length <= 4 && total <= w - this.font.width(pick.label) - 26;
	}

	private int segmentW(DropdownControl pick, int index) {
		return this.font.width(Lang.t(pick.setting.options[index])) + 14;
	}

	private int actionWidth(ActionControl action, int w) {
		return Math.min(w, this.font.width(Lang.t(action.label)) + 20);
	}

	/** Width of the part of a row that holds the value. */
	private int controlWidth(Control control, int w) {
		Font font = this.font;
		if (control instanceof ToggleControl) {
			return 20;
		} else if (control instanceof ColorControl) {
			return 24;
		} else if (control instanceof SliderControl slider) {
			return (this.small ? 60 : 96) + 7 + Math.max(28, font.width(slider.setting.format()));
		} else if (control instanceof DropdownControl pick) {
			int total = 0;
			int widest = 0;
			for (int i = 0; i < pick.setting.options.length; i++) {
				total += this.segmentW(pick, i);
				widest = Math.max(widest, font.width(Lang.t(pick.setting.options[i])));
			}

			return this.segmented(pick, w) ? total : Math.min(w * 6 / 10, 28 + Math.max(this.small ? 44 : 70, widest + 6));
		} else if (control instanceof KeybindControl || control instanceof MenuKeyControl) {
			return Math.max(44, Math.min(w / 2, font.width(this.keyText(control)) + 14));
		} else if (control instanceof TextControl) {
			return w * 55 / 100;
		}

		return 0;
	}

	private String keyText(Control control) {
		if (control instanceof KeybindControl key) {
			return this.capturing == key ? Lang.t("Naciśnij klawisz…") : key.current();
		}

		return this.capturingMenuKey ? Lang.t("Naciśnij klawisz…") : ModuleKeys.menuKeyName();
	}

	private void drawControl(GuiGraphics context, Control control, int x, int y, int w, int h, boolean hover, int mouseX, int mouseY) {
		Font font = this.font;
		int ty = y + h / 2 - 4;
		if (control instanceof HeaderControl header) {
			Draw.text(context, font, header.title, x, y + h - 12, Theme.TEXT);
			return;
		} else if (control instanceof NoteControl note) {
			Draw.text(context, font, Draw.fit(font, Lang.t(note.text), w), x, ty, Theme.TEXT_3);
			return;
		} else if (control instanceof ActionControl action) {
			this.beginPress(context, control, x, y + 3, this.actionWidth(action, w), 17);
			this.button(context, action.label, x, y + 3, this.actionWidth(action, w), mouseX, mouseY, control, hover);
			Draw.endPress(context);
			return;
		} else if (control instanceof BindControl bind) {
			this.drawBind(context, bind, x, y, w, mouseX, mouseY, hover);
			return;
		}

		context.fill(x, y + h - 1, x + w, y + h, Theme.DIVIDER);
		if (control instanceof LockedControl locked) {
			context.drawString(font, locked.label, x, y + 4, Theme.TEXT_4, false);
			String status = Lang.t("Zablokowane");
			Draw.text(context, font, status, x + w - font.width(status), y + 4, Theme.TEXT_4);
			context.drawString(font, MenuFont.small(this.fitSmall(Lang.t(locked.reason), w)), x, y + 16, Theme.WARNING, false);
			return;
		}

		int cw = this.controlWidth(control, w);
		int cx = x + w - cw;
		Component label = this.labelOf(control);
		int room = w - cw - 8 - (control.resettable() ? 16 : 0);
		int labelColor = Theme.mix(Theme.TEXT_2, Theme.TEXT, this.hovers.get(control, hover));
		if (font.width(label) <= room) {
			context.drawString(font, label, x, ty, labelColor, false);
		} else {
			Draw.text(context, font, Draw.fit(font, label.getString(), room), x, ty, labelColor);
			if (hover) {
				Tip.offer(label.getString());
			}
		}

		if (control.resettable()) {
			boolean hot = hover && mouseX >= cx - 16 && mouseX < cx - 2;
			ModuleIcons.drawSized(context, ModuleIcons.texture("tool_reset"), cx - 14, y + h / 2 - 5, 9, hot ? Theme.TEXT : Theme.TEXT_3);
			if (hot) {
				Tip.offer("Przywróć domyślną wartość");
			}
		}

		if (control instanceof ToggleControl toggle) {
			this.beginPress(context, control, cx, y + h / 2 - 5, 20, 10);
			Draw.toggle(context, cx, y + h / 2 - 5, toggle.anim.to(toggle.state.getAsBoolean()));
			Draw.endPress(context);
		} else if (control instanceof ColorControl color) {
			int cy = y + h / 2 - 6;
			if (color.setting.argb() >>> 24 != 0xFF) {
				Ui.checker(context, cx, cy, 24, 12);
			}

			Draw.cut(context, cx, cy, 24, 12, 3, Draw.TL | Draw.BR, color.setting.argb());
			if (hover) {
				Tip.offer(color.setting.hasAlpha ? String.format(Locale.ROOT, "#%08X", color.setting.get()) : String.format(Locale.ROOT, "#%06X", color.setting.get() & 0xFFFFFF));
			}
		} else if (control instanceof SliderControl slider) {
			this.drawSlider(context, slider, cx, x + w, y + h / 2, ty, hover);
		} else if (control instanceof DropdownControl pick) {
			this.drawPick(context, pick, cx, cw, y + h / 2 - 7, w, mouseX, mouseY, hover);
		} else if (control instanceof TextControl text) {
			Draw.cut(context, cx, y + h / 2 - 8, cw, 16, 3, Draw.TL | Draw.BR, Theme.INSET);
			if (this.getFocused() == text.field) {
				context.fill(cx, y + h / 2 + 7, cx + cw - 3, y + h / 2 + 8, Theme.ACCENT);
			}
		} else {
			boolean waiting = control instanceof MenuKeyControl ? this.capturingMenuKey : this.capturing == control;
			context.fill(cx, y + h / 2 - 7, cx + cw, y + h / 2 + 7, Theme.INSET);
			String text = Draw.fit(font, this.keyText(control), cw - 6);
			boolean unbound = control instanceof KeybindControl key && key.unbound();
			Draw.text(context, font, text, cx + (cw - font.width(text)) / 2, ty, waiting ? Theme.ACCENT_TEXT : unbound && !hover ? Theme.TEXT_3 : Theme.TEXT);
			if (hover && !waiting) {
				Tip.offer("Kliknij i naciśnij klawisz albo boczny/środkowy przycisk myszy. Backspace usuwa skrót, PPM też.");
			}
		}
	}

	private Component labelOf(Control control) {
		if (control instanceof ToggleControl toggle) {
			return toggle.label;
		} else if (control instanceof ColorControl color) {
			return color.label;
		} else if (control instanceof SliderControl slider) {
			return slider.label;
		} else if (control instanceof DropdownControl pick) {
			return pick.label;
		} else if (control instanceof TextControl text) {
			return text.label;
		}

		return Component.literal(Lang.t(control instanceof KeybindControl key ? key.label : "Klawisz menu"));
	}

	private void drawSlider(GuiGraphics context, SliderControl slider, int x, int right, int cy, int ty, boolean hover) {
		slider.trackX = x;
		slider.trackW = this.small ? 60 : 96;
		float t = slider.anim.to(slider.fraction());
		int filled = Math.round(slider.trackW * t);
		int color = slider.setting.axis != 0 ? Modules.COORDINATES.axisColor(slider.setting.axis) : Theme.ACCENT;
		context.fill(x, cy - 1, x + slider.trackW, cy + 1, Theme.CTL_2);
		context.fill(x, cy - 1, x + filled, cy + 1, color);
		float grow = 1.0F + 0.5F * slider.knob.to(this.draggingSlider == slider ? 1.0F : hover ? 0.5F : 0.0F);
		context.pose().pushMatrix();
		context.pose().translate(x + filled, cy);
		context.pose().scale(grow, grow);
		Draw.cut(context, -4, -4, 8, 8, 4, Draw.TL | Draw.TR | Draw.BR | Draw.BL, Theme.TEXT);
		context.pose().popMatrix();
		String value = slider.setting.format();
		Draw.text(context, this.font, value, right - this.font.width(value), ty, Theme.TEXT);
	}

	private void drawPick(GuiGraphics context, DropdownControl pick, int x, int w, int y, int rowW, int mouseX, int mouseY, boolean hover) {
		Font font = this.font;
		context.fill(x, y, x + w, y + 14, Theme.INSET);
		pick.boxX = x;
		pick.boxY = y - 3;
		pick.boxW = w;
		if (this.segmented(pick, rowW)) {
			int sx = x;
			for (int i = 0; i < pick.setting.options.length; i++) {
				int sw = this.segmentW(pick, i);
				boolean on = pick.setting.is(i);
				if (on) {
					Draw.raised(context, sx, y, sw, 14, 3, Theme.CTL_2);
				}

				boolean hot = hover && mouseX >= sx && mouseX < sx + sw;
				Draw.text(context, font, pick.setting.options[i], sx + 7, y + 3, on || hot ? Theme.TEXT : Theme.TEXT_3);
				sx += sw;
			}

			return;
		}

		this.triangle(context, x + 5, y + 7, 2, hover && mouseX >= x && mouseX < x + 14 ? Theme.TEXT : Theme.TEXT_3);
		this.triangle(context, x + w - 9, y + 7, 0, hover && mouseX >= x + w - 14 ? Theme.TEXT : Theme.TEXT_3);
		String value = Draw.fit(font, Lang.t(pick.setting.current()), w - 30);
		Draw.text(context, font, value, x + (w - font.width(value)) / 2, y + 3, Theme.TEXT);
	}

	private void drawBind(GuiGraphics context, BindControl bind, int x, int y, int w, int mouseX, int mouseY, boolean hover) {
		Font font = this.font;
		boolean waiting = this.capturingBind == bind;
		boolean overKey = hover && mouseX < x + BindControl.KEY_W;
		boolean overDelete = hover && mouseX >= x + w - 16;
		Draw.raised(context, x, y + 3, BindControl.KEY_W, 17, 4, overKey ? Theme.CTL_2 : Theme.CTL);
		String key = Draw.fit(font, Lang.t(waiting ? "Naciśnij…" : bind.bind.key < 0 ? "Klawisz" : ModuleKeys.name(bind.bind.key)), BindControl.KEY_W - 8);
		Draw.text(context, font, key, x + (BindControl.KEY_W - font.width(key)) / 2, y + 7, waiting ? Theme.ACCENT_TEXT : bind.bind.key < 0 ? Theme.TEXT_3 : Theme.TEXT);
		int fx = x + BindControl.KEY_W + 5;
		Draw.cut(context, fx, y + 3, w - BindControl.KEY_W - 5 - 20, 17, 3, Draw.TL | Draw.BR, Theme.INSET);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_trash"), x + w - 13, y + 6, 11, overDelete ? Theme.DANGER : Theme.TEXT_3);
		if (overKey && !waiting) {
			Tip.offer("Kliknij i naciśnij klawisz albo boczny/środkowy przycisk myszy. Backspace usuwa.");
		} else if (overDelete) {
			Tip.offer("Usuń bind");
		}
	}

	@Override
	void layoutPanelWidgets() {
		int x = this.panelX();
		int w = this.panelW();
		int top = this.rowsTop();
		int bottom = this.rowsBottom();
		int base = top - Math.round(this.panelScroll.get());
		for (Control control : this.controls) {
			int y = base + control.y;
			boolean shown = this.embedded == null && !this.tiles() && y + 2 >= top && y + this.heightNow(control) <= bottom + 1;
			if (control instanceof TextControl text) {
				int cw = this.controlWidth(control, w);
				text.field.setX(x + w - cw + 5);
				text.field.setY(y + this.heightNow(control) / 2 - 4);
				text.field.setWidth(cw - 10);
				pl.kerf.project.render.Compat.visible(text.field, shown);
			} else if (control instanceof BindControl bind) {
				bind.field.setX(x + BindControl.KEY_W + 10);
				bind.field.setY(y + 7);
				bind.field.setWidth(w - BindControl.KEY_W - 10 - 26);
				pl.kerf.project.render.Compat.visible(bind.field, shown);
			}
		}
	}

	private void drawPreview(GuiGraphics context, int mouseX, int mouseY) {
		int x = this.previewX();
		int y = this.rowsTop();
		int h = Math.min(PREVIEW_H, this.rowsBottom() - y);
		context.enableScissor(x, y, x + PREVIEW_W, y + h);
		WorldShot.scene(context, x, y, PREVIEW_W, h);
		Previews.draw(context, this.minecraft, this.panelModule, x, y, PREVIEW_W, h);
		context.disableScissor();
		if (!this.mapShown()) {
			return;
		}

		HudModule hud = (HudModule) this.panelModule;
		float[] at = this.place(hud);
		int ly = y + PREVIEW_H + 5;
		Draw.text(context, this.font, "Pozycja", x, ly, Theme.TEXT_3);
		String position = Math.round(at[0]) + ", " + Math.round(at[1]);
		Draw.text(context, this.font, position, x + PREVIEW_W - this.font.width(position), ly, Theme.TEXT_2);

		int my = this.mapY();
		int mh = this.mapH();
		float s = this.mapScale();
		int gw = this.guiW();
		int gh = this.guiH();
		context.enableScissor(x, my, x + PREVIEW_W, my + mh);
		WorldShot.map(context, x, my, PREVIEW_W, mh);
		context.fill(x, my, x + PREVIEW_W, my + mh, 0x33000000);
		context.pose().pushMatrix();
		context.pose().translate(x, my);
		context.pose().scale(s, s);
		context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, HOTBAR, gw / 2 - 91, gh - 22, 182, 22);
		int m = Math.round(hud.margin() * hud.scale);
		int ex = Math.round(at[0]) - m;
		int ey = Math.round(at[1]) - m;
		int ew = Math.round(hud.boundsW) + 2 * m;
		int eh = Math.round(hud.boundsH) + 2 * m;
		if (ew > 0 && eh > 0) {
			// The preview keeps a margin of 4 px on each side, so the box is that much bigger to get the real size.
			hud.renderPreview(context, this.minecraft, ex - 4, ey - 4, ew + 8, eh + 8, hud.scale);
			//? if <26.1.2 {
			context.renderOutline(ex - 3, ey - 3, ew + 6, eh + 6, -1);
			context.renderOutline(ex - 2, ey - 2, ew + 4, eh + 4, -1);
			//?} else {
			/*context.outline(ex - 3, ey - 3, ew + 6, eh + 6, -1);
			context.outline(ex - 2, ey - 2, ew + 4, eh + 4, -1);
			*///?}
		}

		if (this.guideX >= 0.0F) {
			context.fill(Math.round(this.guideX), 0, Math.round(this.guideX) + 2, gh, Theme.ACCENT);
		}

		if (this.guideY >= 0.0F) {
			context.fill(0, Math.round(this.guideY), gw, Math.round(this.guideY) + 2, Theme.ACCENT);
		}

		context.pose().popMatrix();
		context.disableScissor();
		if (inside(mouseX, mouseY, x, my, PREVIEW_W, mh) && !this.draggingMap) {
			Tip.offer("Przeciągnij, żeby zmienić pozycję");
		}
	}

	/** For tests: the page with the last fights. */
	public void fightForTest() {
		this.embed(FightPage.open(this));
	}

	/** Opens a tool of the rail by its icon id, as a click would. */
	public void openTool(String icon) {
		for (Nav entry : this.nav) {
			if (entry.icon.equals(icon)) {
				entry.action.run();
				this.pageAnim.set(1.0F);
				return;
			}
		}

		throw new IllegalArgumentException(icon);
	}

	// --- helpers for the game test ---

	/** Opens a page of the menu settings (0 = look, 1 = general, 2 = safety). */
	public void sectionForTest(int index) {
		this.closeEmbedded();
		section = index;
		this.panelModule = null;
		this.buildPanel(Modules.GUI_THEME);
		this.pageAnim.set(1.0F);
	}

	public Module shownForTest() {
		return this.panelModule;
	}

	public void openForTest(Module module) {
		this.choose(module);
	}

	public boolean tilesForTest() {
		return this.tiles();
	}

	public int rowsForTest() {
		return (int) this.rows.stream().filter(row -> row.kind == Kind.MODULE).count();
	}

	/** Point of the embedded tool in the coordinates of the menu. */
	public double[] embedForTest(double x, double y) {
		return new double[] {this.embedX() + x, this.embedY() + y};
	}

	/** Middle of the named place in menu pixels: "row:id" (name of a module), "toggle:id", "star:id", "close" or "map". */
	public double[] spotForTest(String name) {
		if (name.equals("tiles")) {
			return new double[] {this.pageX() + 18, this.wy + 21};
		}

		if (name.equals("back")) {
			return new double[] {this.embedX() + 18, this.wy + 21};
		}

		if (name.equals("close")) {
			return new double[] {this.closeLeft() + 8, this.closeTop() + 8};
		} else if (name.equals("map")) {
			return new double[] {this.previewX() + PREVIEW_W / 2.0, this.mapY() + this.mapH() / 2.0};
		}

		if (name.equals("key")) {
			for (Control control : this.controls) {
				if (control instanceof KeybindControl) {
					return new double[] {this.panelX() + this.panelW() - 12, this.rowsTop() - Math.round(this.panelScroll.get()) + control.y + this.heightNow(control) / 2.0};
				}
			}
		}

		if (name.equals("scale")) {
			for (Control control : this.controls) {
				if (control instanceof DropdownControl pick && pick.setting == Modules.GUI_THEME.menuScale) {
					return new double[] {pick.boxX + pick.boxW / 2.0, pick.boxY + 10};
				}
			}
		}

		String id = name.substring(name.indexOf(':') + 1);
		for (Row row : this.rows) {
			if (name.startsWith("found:") && row.kind == Kind.TOOL && row.note.equals(id)) {
				return new double[] {this.listX() + 60, this.rowY(row) + this.rowH() / 2.0};
			}
		}

		for (int i = 0; name.startsWith("nav:") && i < this.nav.size(); i++) {
			if (this.nav.get(i).icon.equals(id)) {
				return new double[] {this.navX() + 12, this.navY(i) + this.navH() / 2.0};
			}
		}

		for (Row row : this.rows) {
			if (row.module != null && row.module.id.equals(id)) {
				return new double[] {name.startsWith("toggle:") ? this.toggleX(row) + 10 : name.startsWith("star:") ? this.toggleX(row) - 10 : this.listX() + 60 + row.x, this.rowY(row) + this.rowH() / 2.0};
			}
		}

		throw new IllegalArgumentException(name);
	}
}
