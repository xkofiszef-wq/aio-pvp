package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import pl.kerf.project.AioPvp;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.module.FightTracker;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/**
 * Menu w motywie "Panel": płaskie okno z zakładkami u góry, filtrem kategorii z lewej i siatką kwadratowych kafelków
 * (nazwa, ikona, przełącznik). Strona funkcji to lista ustawień z przełącznikami z lewej, suwakami na całą szerokość
 * i wyborem "‹ wartość ›". Ikony to własne grafiki wektorowe (tools/icons), rysowane gładko w rozdzielczości ekranu.
 * Specjalne edytory (kolor, celownik, party, dźwięki, waypointy, profile, edytor HUD) otwierają się jako osobne ekrany.
 */
public class PanelScreen extends Screen implements MenuScale.Scaled {
	/** Numer motywu "Panel" na liście motywów (Theme.THEME_NAMES). */
	public static final int THEME = 10;
	private static final int HEAD_H = 20;
	private static final int TAB_H = 16;
	private static final int FOOT_H = 20;
	private static final int SIDE_W = 86;
	private static final int GAP = 6;
	private static final int TILE_H = 66;
	private static final int ROW_H = 18;
	private static final int SLIDER_H = 26;
	private static final int ICON_SIZE = 64;
	private static final int LIST_H = 30;

	private static String query = "";
	private static Module.Category category;
	private static boolean favoritesOnly;
	/** Do testów i skrótów: strona funkcji otwarta od razu po otwarciu menu. */
	public static Module pending;

	private final Screen parent;
	private final List<Module> visible = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private final Anim scroll = new Anim(0.0F, 18.0F);
	private final Anim pageAnim = new Anim(1.0F, 11.0F);
	private static final java.util.Map<String, Anim> ANIMS = new java.util.HashMap<>();
	private boolean draggingBar;
	private double barGrab;
	private double scrollTarget;
	private Module page;
	private boolean settingsTab;
	private Row capturing;
	private Row dragging;
	private Row editing;
	private EditBox search;
	private EditBox editor;
	private int wx;
	private int wy;
	private int ww;
	private int wh;

	public PanelScreen(Screen parent) {
		super(Component.literal("Kerf Client"));
		this.parent = parent;
	}

	/** Menu w wybranym motywie: "Panel" ma własny ekran, pozostałe motywy klasyczne okno. */
	public static Screen open(Screen parent) {
		if (SetupScreen.due()) {
			return new SetupScreen(parent);
		}

		if (!Modules.GUI_THEME.classic()) {
			return new KerfMenu(parent);
		}

		return Modules.GUI_THEME.theme.get() == THEME ? new PanelScreen(parent) : new SettingsScreen(parent);
	}

	// --- układ ---

	@Override
	protected void init() {
		this.ww = Math.min(this.width - 16, 470);
		this.wh = Math.min(this.height - 16, 290);
		this.wx = (this.width - this.ww) / 2;
		this.wy = (this.height - this.wh) / 2;

		int sw = Math.min(130, this.ww - SIDE_W - 3 * 74 - 40);
		this.search = Fields.plain(this.font, "Szukaj", "Szukaj...", 32);
		this.search.setValue(query);
		Fields.place(this.search, this.searchX() + 16, this.tabY() + 4, sw - 20, 10);
		this.search.setResponder(text -> {
			query = text;
			this.page = null;
			this.settingsTab = false;
			this.scrollTarget = 0.0;
			this.refresh();
		});
		this.addRenderableWidget(this.search);

		this.editor = Fields.plain(this.font, "", null, 256);
		this.editor.setRectangle(100, 10, 0, 0);
		pl.kerf.project.render.Compat.visible(this.editor, false);
		this.addRenderableWidget(this.editor);
		this.refresh();
		if (pending != null) {
			this.page = pending;
			pending = null;
		}

		this.buildRows();
	}

	private int tabY() {
		return this.wy + HEAD_H + 4;
	}

	private int bodyY() {
		return this.tabY() + TAB_H + 8;
	}

	private int bodyBottom() {
		return this.wy + this.wh - FOOT_H - 6;
	}

	private int mainX() {
		return this.wx + SIDE_W + 8;
	}

	private int mainW() {
		return this.ww - SIDE_W - 14;
	}

	private int searchW() {
		return Math.min(130, this.ww - SIDE_W - 3 * 74 - 40);
	}

	private int searchX() {
		return this.wx + this.ww - 6 - this.searchW();
	}

	private int columns() {
		return Math.max(4, (this.mainW() + GAP) / (84 + GAP));
	}

	private int tileW() {
		int cols = this.columns();
		return (this.mainW() - 6 - (cols - 1) * GAP) / cols;
	}

	/** Strona funkcji albo zakładka Ustawienia (to też strona: moduł Settings). */
	private Module shownPage() {
		return this.settingsTab ? Modules.GUI_THEME : this.page;
	}

	// --- dane ---

	private void refresh() {
		this.visible.clear();
		String q = query.trim().toLowerCase(Locale.ROOT);
		for (Module module : Modules.ALL) {
			if (module == Modules.GUI_THEME || module == Modules.PARTY_VOTE) {
				continue;
			}

			boolean match = q.isEmpty() ? (category == null || module.category == category) : matches(module, q);
			if (match && (!favoritesOnly || Modules.GUI_THEME.isFavorite(module))) {
				this.visible.add(module);
			}
		}
	}

	private static boolean matches(Module module, String q) {
		if (module.name.toLowerCase(Locale.ROOT).contains(q) || Lang.t(module.description).toLowerCase(Locale.ROOT).contains(q)) {
			return true;
		}

		for (Setting<?> setting : module.settings) {
			if (!setting.hidden && !Modules.GUI_THEME.unused(setting) && Lang.t(setting.label).toLowerCase(Locale.ROOT).contains(q)) {
				return true;
			}
		}

		return false;
	}

	private void openPage(Module module) {
		this.page = module;
		this.settingsTab = false;
		this.scrollTarget = 0.0;
		this.scroll.set(0.0F);
		this.pageAnim.set(0.0F);
		this.buildRows();
	}

	private void closePage() {
		this.page = null;
		this.settingsTab = false;
		this.scrollTarget = 0.0;
		this.scroll.set(0.0F);
		this.pageAnim.set(0.0F);
		this.stopEditing();
		this.buildRows();
	}

	/** Wiersze strony: skrót, przyciski specjalnych edytorów i wszystkie widoczne ustawienia modułu. */
	private void buildRows() {
		this.rows.clear();
		this.capturing = null;
		this.dragging = null;
		Module module = this.shownPage();
		if (module == null) {
			return;
		}

		for (ModuleKeys.Action action : ModuleKeys.actions(module)) {
			this.rows.add(Row.key(action));
		}

		if (module == Modules.CROSSHAIR) {
			this.rows.add(Row.action("Rysuj celownik: bez celu i na celu", () -> this.go(new CrosshairEditorScreen(this))));
		} else if (module == Modules.PARTY) {
			this.rows.add(Row.action("Otwórz menu party", () -> this.go(new PartyScreen(this))));
		} else if (module == Modules.SOUNDS) {
			this.rows.add(Row.action("Otwórz listę dźwięków", () -> this.go(new SoundsScreen(this))));
		} else if (module == Modules.HOTBAR_GUARD) {
			this.rows.add(Row.action("Zapisz obecny hotbar jako układ", () -> Modules.HOTBAR_GUARD.save(this.minecraft)));
			this.rows.add(Row.action("Usuń zapisany układ", () -> Modules.HOTBAR_GUARD.clear(this.minecraft)));
		} else if (module == Modules.ENEMY_INFO) {
			this.rows.add(Row.action("Kolory zbroi wg wytrzymałości", () -> this.go(new ArmorColorsScreen(this))));
		} else if (module == Modules.NICK_ALARM) {
			this.rows.add(Row.action("Otwórz listę nicków", () -> this.go(new NickListScreen(this))));
		} else if (module == Modules.ITEM_TRACKER) {
			this.rows.add(Row.action("Otwórz listę itemów", () -> this.go(new ItemTrackerScreen(this))));
		} else if (module == Modules.WAYPOINTS) {
			this.rows.add(Row.action("Otwórz menu waypointów", () -> this.go(new WaypointScreen(this))));
			this.rows.add(Row.action("Edytor wyglądu…", () -> this.go(new MarkerLookScreen(this, pl.kerf.project.render.MarkerLook.Kind.WAYPOINT, ""))));
		} else if (module == Modules.MARKERS) {
			this.rows.add(Row.action("Edytor wyglądu…", () -> this.go(new MarkerLookScreen(this, pl.kerf.project.render.MarkerLook.Kind.MARKER, ""))));
		} else if (module == Modules.PARTY) {
			this.rows.add(Row.action("Edytor wyglądu głów…", () -> this.go(new MarkerLookScreen(this, pl.kerf.project.render.MarkerLook.Kind.HEAD, ""))));
		} else if (module == Modules.FIGHT_REPORT) {
			this.rows.add(Row.action("Pokaż ostatni raport", () -> {
				if (FightTracker.last() == null) {
					Notifications.push("Fight Report", "Jeszcze nie było żadnej walki", Theme.WARNING);
				} else {
					this.go(new FightReportScreen(this, FightTracker.last()));
				}
			}));
		} else if (module == Modules.COMMAND_KEYS) {
			// Bindy mają własny edytor wierszy w klasycznym menu: otwiera się na tej funkcji.
			this.rows.add(Row.action("Edytuj bindy", () -> {
				SettingsScreen.select(Modules.COMMAND_KEYS);
				this.go(new SettingsScreen(this));
			}));
		} else if (module == Modules.GUI_THEME) {
			this.rows.add(Row.action("Profile", () -> this.go(new ProfilesScreen(this))));
		}

		boolean header = false;
		for (Setting<?> setting : module.settings) {
			if (setting.hidden || Modules.GUI_THEME.unused(setting)) {
				continue;
			}

			if (!header) {
				this.rows.add(Row.header("Ustawienia"));
				header = true;
			}

			this.rows.add(Row.of(setting));
		}
	}

	private void go(Screen screen) {
		this.stopEditing();
		//? if <26.2 {
		this.minecraft.setScreen(screen);
		//?} else {
		/*this.minecraft.gui.setScreen(screen);
		*///?}
	}

	private int contentHeight() {
		if (this.shownPage() != null) {
			int h = 0;
			for (Row row : this.rows) {
				h += row.height();
			}

			return h + 4;
		}

		if (this.listView()) {
			return this.visible.size() * (LIST_H + 4);
		}

		int lines = (this.visible.size() + this.columns() - 1) / this.columns();
		return lines * (TILE_H + GAP);
	}

	/** Widok modułów z ustawień (Siatka albo Lista), tak samo jak w klasycznym menu. */
	private boolean listView() {
		return Modules.GUI_THEME.cardStyle.is(1);
	}

	/** Płynna wartość 0..1 dla stanu (hover, włączony, aktywny): klucz tekstowy, szybkość jak w klasycznym menu. */
	private static float anim(String key, boolean on) {
		return ANIMS.computeIfAbsent(key, k -> new Anim(on ? 1.0F : 0.0F, 16.0F)).to(on);
	}

	private int listTop() {
		return this.bodyY() + (this.shownPage() != null ? 22 : 0);
	}

	private double maxScroll() {
		return Math.max(0, this.contentHeight() - (this.bodyBottom() - this.listTop()));
	}

	// --- rysowanie ---

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		if (Modules.GUI_THEME.theme.get() != THEME || !Modules.GUI_THEME.classic()) {
			// Motyw zmieniony na inny w zakładce Ustawienia: klasyczne okno od razu.
			this.go(open(this.parent));
			return;
		}

		this.scroll.to((float) this.scrollTarget);
		Font font = this.font;
		// Okno też lewituje nad grą: szeroki, miękki cień pod spodem.
		for (int i = 10; i >= 1; i--) {
			Draw.roundExact(context, this.wx - i, this.wy + 4 - i, this.ww + 2 * i, this.wh + 2 * i, 4 + i, 0x10000000);
		}

		// Okno: jednolite płaskie tło, ciemniejszy pasek tytułu, cienka ramka.
		context.fill(this.wx, this.wy, this.wx + this.ww, this.wy + this.wh, Theme.BASE);
		context.fill(this.wx, this.wy, this.wx + this.ww, this.wy + HEAD_H, Theme.INSET);
		outline(context, this.wx, this.wy, this.ww, this.wh, Theme.BORDER);
		context.drawString(font, MenuFont.title("KERF CLIENT"), this.wx + 8, this.wy + 6, Theme.TEXT, false);
		boolean closeHover = Ui.inside(mouseX, mouseY, this.wx + this.ww - 18, this.wy + 3, 14, 14);
		icon(context, "tool_close", this.wx + this.ww - 16, this.wy + 5, 10, closeHover ? Theme.TEXT : Theme.TEXT_3);

		this.renderTabs(context, mouseX, mouseY);
		this.renderSidebar(context, mouseX, mouseY);
		Module shown = this.shownPage();
		// Zmiana strony albo filtra: treść wjeżdża z 10 px niżej, a tło okna nad nią znika (jak w klasycznym menu).
		float t = Math.min(1.0F, this.pageAnim.to(1.0F));
		context.pose().pushMatrix();
		context.pose().translate(0.0F, Anim.snap((1.0F - t) * 10.0F, Anim.pixels()));
		if (shown != null) {
			this.renderPage(context, shown, mouseX, mouseY);
		} else {
			this.renderGrid(context, mouseX, mouseY);
		}

		context.pose().popMatrix();
		if (t < 0.99F) {
			int fade = Math.round((Theme.BASE >>> 24) * (1.0F - t));
			context.fill(this.mainX() - 6, this.bodyY() - 4, this.wx + this.ww - 1, this.bodyBottom() + 4, Theme.alpha(Theme.BASE, fade));
		}

		this.renderFooter(context, shown, mouseX, mouseY);

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		Tip.render(context, mouseX, mouseY);
	}

	private void renderTabs(GuiGraphics context, int mouseX, int mouseY) {
		String[] tabs = {"Funkcje", "Ustawienia", "Profile"};
		int x = this.wx + 6;
		for (int i = 0; i < tabs.length; i++) {
			boolean active = i == 0 ? !this.settingsTab : i == 1 && this.settingsTab;
			boolean hover = Ui.inside(mouseX, mouseY, x, this.tabY(), 72, TAB_H);
			float on = anim("tab" + i, active);
			float over = anim("tabh" + i, hover);
			button(context, x, this.tabY(), 72, TAB_H, Theme.mix(Theme.mix(Theme.CARD, Theme.CARD_HOVER, over), Theme.ACCENT, on));
			String label = Lang.t(tabs[i]);
			context.drawString(this.font, label, x + (72 - this.font.width(label)) / 2, this.tabY() + 4, Theme.mix(Theme.TEXT_2, 0xFFFFFFFF, on), false);
			x += 74;
		}

		int sx = this.searchX();
		boolean focused = this.getFocused() == this.search;
		button(context, sx, this.tabY(), this.searchW(), TAB_H, Theme.INSET, focused ? Theme.ACCENT : Theme.BORDER);
		icon(context, "tool_search", sx + 4, this.tabY() + 4, 8, focused ? Theme.TEXT_2 : Theme.TEXT_4);
	}

	private record SideEntry(String label, String icon, Module.Category category, boolean favorites, Runnable tool) {
	}

	private List<SideEntry> sideEntries() {
		List<SideEntry> list = new ArrayList<>();
		list.add(new SideEntry("Wszystkie", "cat_all", null, false, null));
		list.add(new SideEntry("Ulubione", "cat_favorites", null, true, null));
		for (Module.Category c : Module.Category.values()) {
			list.add(new SideEntry(c.label, "cat_" + c.name().toLowerCase(Locale.ROOT), c, false, null));
		}

		list.add(null);
		list.add(new SideEntry("Party", "tool_party", null, false, () -> this.go(new PartyScreen(this))));
		list.add(new SideEntry("Znajomi", "tool_friends", null, false, () -> this.go(new FriendsScreen(this))));
		list.add(new SideEntry("Waypointy", "tool_waypoints", null, false, () -> this.go(new WaypointScreen(this))));
		return list;
	}

	private int sideRowY(int index) {
		int y = this.bodyY() + 14;
		List<SideEntry> list = this.sideEntries();
		for (int i = 0; i < index; i++) {
			y += list.get(i) == null ? 14 : 16;
		}

		return y;
	}

	private void renderSidebar(GuiGraphics context, int mouseX, int mouseY) {
		int x = this.wx + 6;
		// Filtr na własnej karcie, która "unosi się" nad oknem: cień pod spodem i obwódka.
		// Karta kończy się nad stopką (razem z cieniem), żeby nie wchodzić na przycisk HUD Editor.
		floating(context, x - 2, this.bodyY() - 4, SIDE_W - 2, this.bodyBottom() - this.bodyY() - 1, Theme.CARD, Theme.BORDER, 0.0F);
		String filter = Lang.t("Filtr");
		context.drawString(this.font, filter, x + (SIDE_W - 6 - this.font.width(filter)) / 2, this.bodyY() + 1, Theme.TEXT_3, false);
		List<SideEntry> list = this.sideEntries();
		for (int i = 0; i < list.size(); i++) {
			SideEntry entry = list.get(i);
			int y = this.sideRowY(i);
			if (entry == null) {
				String tools = Lang.t("Narzędzia");
				context.drawString(this.font, tools, x + (SIDE_W - 6 - this.font.width(tools)) / 2, y + 3, Theme.TEXT_3, false);
				continue;
			}

			boolean active = entry.tool == null && this.shownPage() == null && query.isEmpty()
				&& (entry.favorites ? favoritesOnly : !favoritesOnly && category == entry.category);
			boolean hover = Ui.inside(mouseX, mouseY, x, y, SIDE_W - 6, 14);
			float on = anim("side" + i, active);
			float over = anim("sideh" + i, hover);
			if (over > 0.01F) {
				context.fill(x, y, x + SIDE_W - 6, y + 14, Theme.alpha(Theme.CARD_HOVER, Math.round(0xFF * over * (1.0F - on))));
			}

			if (on > 0.01F) {
				context.fill(x, y, x + SIDE_W - 6, y + 14, Theme.alpha(Theme.ACCENT, Math.round(0xFF * on)));
			}

			int color = Theme.mix(Theme.TEXT_2, 0xFFFFFFFF, on);
			icon(context, entry.icon, x + 4, y + 3, 8, Theme.mix(entry.category != null ? pl.kerf.project.gui.Categories.color(entry.category) : Theme.TEXT_2, 0xFFFFFFFF, on));
			context.drawString(this.font, Lang.t(entry.label), x + 16, y + 3, color, false);
		}
	}

	private void renderGrid(GuiGraphics context, int mouseX, int mouseY) {
		int x0 = this.mainX();
		int top = this.listTop();
		int bottom = this.bodyBottom();
		if (this.visible.isEmpty()) {
			String empty = query.isBlank() ? Lang.t("Brak funkcji w tym widoku.") : Lang.t("Nic nie pasuje do \"") + query.trim() + "\"";
			context.drawString(this.font, empty, x0 + (this.mainW() - this.font.width(empty)) / 2, top + 30, Theme.TEXT_3, false);
			return;
		}

		int cols = this.columns();
		int tw = this.tileW();
		float offset = this.scroll.get();
		// Scissor szerszy niż siatka: cienie kafelków i podniesiony kafelek nie są ucinane przy krawędziach.
		context.enableScissor(x0 - 6, top - 3, x0 + this.mainW(), bottom + 3);
		for (int i = 0; i < this.visible.size(); i++) {
			if (this.listView()) {
				float ry = top + i * (LIST_H + 4) - offset;
				if (ry + LIST_H < top - 6 || ry > bottom + 6) {
					continue;
				}

				this.renderListRow(context, this.visible.get(i), x0, Math.round(ry), this.mainW() - 8, mouseX, mouseY, mouseY >= top && mouseY < bottom);
				continue;
			}

			int tx = x0 + i % cols * (tw + GAP);
			float ty = top + i / cols * (TILE_H + GAP) - offset;
			if (ty + TILE_H < top - 6 || ty > bottom + 6) {
				continue;
			}

			this.renderTile(context, this.visible.get(i), tx, Math.round(ty), tw, mouseX, mouseY, mouseY >= top && mouseY < bottom);
		}

		context.disableScissor();
		this.fadeEdges(context, x0 - 6, top, x0 + this.mainW(), bottom);
		this.renderScrollbar(context, x0 + this.mainW() - 4, top, bottom);
	}

	/** Miękkie wygaszenie przy górnej i dolnej krawędzi, gdzie treść jest pod nimi ucięta (zamiast twardego cięcia). */
	private void fadeEdges(GuiGraphics context, int x1, int top, int x2, int bottom) {
		int a = Theme.BASE >>> 24;
		int h = 8;
		double off = this.scroll.get();
		if (off > 1.0) {
			context.fillGradient(x1, top, x2, top + h, Theme.alpha(Theme.BASE, a), Theme.alpha(Theme.BASE, 0));
		}

		if (off < this.maxScroll() - 1.0) {
			context.fillGradient(x1, bottom - h, x2, bottom, Theme.alpha(Theme.BASE, 0), Theme.alpha(Theme.BASE, a));
		}
	}

	/** Widok Lista: wiersz z gwiazdką, ikoną, nazwą z opisem i przełącznikiem. */
	private void renderListRow(GuiGraphics context, Module module, int x, int y, int w, int mouseX, int mouseY, boolean inList) {
		boolean hover = inList && Ui.inside(mouseX, mouseY, x, y, w, LIST_H);
		int accent = pl.kerf.project.gui.Categories.color(module.category);
		float lift = anim("lift:" + module.id, hover);
		y -= Math.round(lift * 1.0F);
		floating(context, x, y, w, LIST_H, Theme.mix(Theme.CARD, Theme.CARD_HOVER, lift), hover ? Theme.alpha(accent, 0xC0) : Theme.BORDER, lift * 0.6F);
		boolean favorite = Modules.GUI_THEME.isFavorite(module);
		boolean starHover = hover && Ui.inside(mouseX, mouseY, x + 5, y + (LIST_H - 12) / 2, 14, 12);
		icon(context, "cat_favorites", x + 8, y + (LIST_H - 9) / 2, 9, favorite ? Theme.WARNING : starHover ? Theme.TEXT : Theme.TEXT_4);
		float on = anim("sw:" + module.id, module.on());
		icon(context, module.id, x + 26, y + (LIST_H - 16) / 2, 16, Theme.mix(Theme.mix(accent, Theme.TEXT_4, 0.6F), accent, on));
		int textX = x + 50;
		int textW = w - 50 - 36;
		context.drawString(this.font, Draw.fit(this.font, module.name, textW), textX, y + 6, Theme.mix(Theme.TEXT_2, Theme.TEXT, Math.max(on, lift)), false);
		String description = Draw.fit(this.font, module.info(), textW);
		context.drawString(this.font, description, textX, y + 17, module.blockedOn() == null ? Theme.TEXT_3 : Theme.DANGER, false);
		if (hover && !description.equals(module.info())) {
			Tip.offer(module.info());
		}

		switchAt(context, x + w - 28, y + (LIST_H - 10) / 2, on);
	}

	private void renderTile(GuiGraphics context, Module module, int x, int y, int w, int mouseX, int mouseY, boolean inList) {
		boolean hover = inList && Ui.inside(mouseX, mouseY, x, y, w, TILE_H);
		// Kafelek unosi się nad oknem (cień i obwódka); pod kursorem jaśniejszy, z obwódką w kolorze kategorii.
		int accent = pl.kerf.project.gui.Categories.color(module.category);
		float lift = anim("lift:" + module.id, hover);
		// Pod kursorem kafelek płynnie podnosi się o 2 px, a jego cień rośnie.
		y -= Math.round(lift * 2.0F);
		floating(context, x, y, w, TILE_H, Theme.mix(Theme.CARD, Theme.CARD_HOVER, lift), hover ? Theme.alpha(accent, 0xC0) : Theme.BORDER, lift);

		String name = Draw.fit(this.font, module.name, w - 8);
		context.drawString(this.font, name, x + (w - this.font.width(name)) / 2, y + 6, Theme.TEXT, false);
		icon(context, module.id, x + (w - 22) / 2, y + 19, 22, Theme.mix(Theme.mix(accent, Theme.TEXT_4, 0.6F), accent, anim("sw:" + module.id, module.on())));
		switchAt(context, x + (w - 22) / 2, y + TILE_H - 15, anim("sw:" + module.id, module.on()));

		boolean favorite = Modules.GUI_THEME.isFavorite(module);
		if (favorite || hover) {
			boolean starHover = hover && Ui.inside(mouseX, mouseY, x + w - 14, y + 3, 12, 12);
			icon(context, "cat_favorites", x + w - 12, y + 4, 8, favorite ? Theme.WARNING : starHover ? Theme.TEXT : Theme.TEXT_4);
		}

		if (hover) {
			Tip.offer(module.info());
		}
	}

	private void renderPage(GuiGraphics context, Module module, int mouseX, int mouseY) {
		int x0 = this.mainX();
		int y = this.bodyY();
		boolean backHover = !this.settingsTab && Ui.inside(mouseX, mouseY, x0, y, 14, 14);
		int tx = x0;
		if (!this.settingsTab) {
			icon(context, "tool_back", x0 + 1, y + 2, 10, backHover ? Theme.TEXT : Theme.TEXT_2);
			tx += 16;
		}

		Component title = MenuFont.title(this.settingsTab ? Lang.t("Ustawienia") : module.name);
		context.drawString(this.font, title, tx, y + 2, Theme.TEXT, false);
		int dx = tx + this.font.width(title) + 6;
		String desc = Draw.fit(this.font, "| " + module.info(), x0 + this.mainW() - dx);
		context.drawString(this.font, desc, dx, y + 4, Theme.TEXT_3, false);
		context.fill(x0, y + 17, x0 + this.mainW(), y + 18, Theme.DIVIDER);

		int top = this.listTop();
		int bottom = this.bodyBottom();
		float ry = top - this.scroll.get();
		pl.kerf.project.render.Compat.visible(this.editor, false);
		context.enableScissor(x0 - 6, top, x0 + this.mainW(), bottom);
		for (Row row : this.rows) {
			int h = row.height();
			int iy = Math.round(ry);
			if (iy + h >= top && iy <= bottom) {
				boolean hover = mouseY >= top && mouseY < bottom && Ui.inside(mouseX, mouseY, x0, iy, this.mainW() - 6, h);
				this.renderRow(context, row, x0, iy, this.mainW() - 8, hover, mouseX);
			}

			ry += h;
		}

		context.disableScissor();
		this.fadeEdges(context, x0 - 6, top, x0 + this.mainW(), bottom);
		this.renderScrollbar(context, x0 + this.mainW() - 4, top, bottom);
	}

	private void renderRow(GuiGraphics context, Row row, int x, int y, int w, boolean hover, int mouseX) {
		Font font = this.font;
		String label = Lang.t(row.label);
		switch (row.kind) {
			case HEADER -> {
				context.drawString(font, label, x, y + 8, Theme.TEXT_3, false);
			}
			case ACTION -> {
				int bw = font.width(label) + 20;
				button(context, x, y + 2, bw, 14, hover ? Theme.ACCENT : Theme.CARD);
				context.drawString(font, label, x + 10, y + 5, hover ? 0xFFFFFFFF : Theme.TEXT, false);
			}
			case KEY -> {
				context.drawString(font, label, x, y + 5, Theme.TEXT, false);
				boolean capturing = this.capturing == row;
				String key = capturing ? Lang.t("Wciśnij klawisz...") : ModuleKeys.name(row.key);
				int bw = Math.max(60, font.width(key) + 16);
				button(context, x + w - bw, y + 2, bw, 14, capturing ? Theme.alpha(Theme.ACCENT, 0x50) : hover ? Theme.CARD_HOVER : Theme.CARD);
				context.drawString(font, key, x + w - bw + (bw - font.width(key)) / 2, y + 5, capturing ? Theme.TEXT : Theme.TEXT_2, false);
			}
			case BOOL -> {
				Setting.Bool bool = (Setting.Bool) row.setting;
				String lock = bool.lockReason();
				switchAt(context, x, y + 4, anim("b:" + System.identityHashCode(bool), bool.on() && lock == null));
				context.drawString(font, label, x + 28, y + 5, lock != null ? Theme.TEXT_4 : Theme.TEXT, false);
				if (lock != null && hover) {
					Tip.offer(Lang.t(lock));
				}
			}
			case NUM -> {
				Setting.Num num = (Setting.Num) row.setting;
				context.drawString(font, label, x, y + 3, Theme.TEXT, false);
				String value = num.format();
				context.drawString(font, value, x + w - font.width(value), y + 3, Theme.TEXT_2, false);
				float fraction = (float) ((num.get() - num.min) / (num.max - num.min));
				int ty = y + 17;
				context.fill(x, ty, x + w, ty + 2, Theme.BORDER_STRONG);
				int filled = Math.round(w * Math.max(0.0F, Math.min(1.0F, fraction)));
				context.fill(x, ty, x + filled, ty + 2, Theme.ACCENT);
				Draw.roundExact(context, x + filled - 3, ty - 2, 6, 6, 3, 0xFFFFFFFF);
			}
			case MODE -> {
				Setting.Mode mode = (Setting.Mode) row.setting;
				context.drawString(font, label, x, y + 5, Theme.TEXT, false);
				String value = Lang.t(mode.current());
				int bw = Math.max(90, font.width(value) + 30);
				int bx = x + w - bw;
				icon(context, "tool_prev", bx, y + 4, 8, hover ? Theme.TEXT : Theme.TEXT_3);
				icon(context, "tool_next", x + w - 8, y + 4, 8, hover ? Theme.TEXT : Theme.TEXT_3);
				context.drawString(font, value, bx + (bw - font.width(value)) / 2, y + 3, Theme.TEXT, false);
				// Kreski pod wartością: ile opcji i która wybrana.
				int count = mode.options.length;
				int segW = Math.max(3, Math.min(14, (bw - 20) / count - 2));
				int sx = bx + (bw - count * (segW + 2)) / 2;
				for (int i = 0; i < count; i++) {
					context.fill(sx + i * (segW + 2), y + 14, sx + i * (segW + 2) + segW, y + 15, i == mode.get() ? Theme.ACCENT : Theme.BORDER_STRONG);
				}
			}
			case COLOR -> {
				Setting.Color color = (Setting.Color) row.setting;
				context.drawString(font, label, x, y + 5, Theme.TEXT, false);
				context.fill(x + w - 26, y + 3, x + w, y + 15, Theme.BORDER_STRONG);
				context.fill(x + w - 25, y + 4, x + w - 1, y + 14, color.argb() | 0xFF000000);
			}
			case TEXT -> {
				Setting.Str str = (Setting.Str) row.setting;
				context.drawString(font, label, x, y + 5, Theme.TEXT, false);
				int bw = Math.min(150, w / 2);
				int bx = x + w - bw;
				boolean editing = this.editing == row;
				button(context, bx, y + 2, x + w - bx, 14, Theme.INSET);
				outline(context, bx, y + 2, bw, 14, editing ? Theme.ACCENT : Theme.BORDER);
				if (editing) {
					this.editor.setX(bx + 4);
					this.editor.setY(y + 5);
					this.editor.setWidth(bw - 8);
					pl.kerf.project.render.Compat.visible(this.editor, true);
				} else {
					context.drawString(font, Draw.fit(font, str.get(), bw - 8), bx + 4, y + 5, Theme.TEXT_2, false);
				}
			}
		}
	}

	private void renderFooter(GuiGraphics context, Module shown, int mouseX, int mouseY) {
		int fy = this.wy + this.wh - FOOT_H - 2;
		context.fill(this.wx + 1, fy - 3, this.wx + this.ww - 1, fy - 2, Theme.DIVIDER);
		int x = this.wx + 6;
		boolean hudHover = Ui.inside(mouseX, mouseY, x, fy, SIDE_W - 6, 16);
		button(context, x, fy, SIDE_W - 6, 16, Theme.mix(Theme.CARD, Theme.CARD_HOVER, anim("hud", hudHover)));
		String hud = Lang.t("Edytor HUD");
		context.drawString(this.font, hud, x + (SIDE_W - 6 - this.font.width(hud)) / 2, fy + 4, Theme.TEXT, false);
		if (shown == null) {
			String count = this.visible.size() + " " + Lang.t("funkcji");
			context.drawString(this.font, count, this.mainX(), fy + 4, Theme.TEXT_3, false);
			return;
		}

		// Reset i duży przełącznik funkcji (zielony nie: akcent gdy włączona, czerwony gdy wyłączona).
		int rx = this.mainX() + this.mainW() / 2 - 100;
		boolean resetHover = Ui.inside(mouseX, mouseY, rx, fy, 90, 16);
		button(context, rx, fy, 90, 16, Theme.mix(Theme.CARD, Theme.CARD_HOVER, anim("reset", resetHover)));
		String reset = Lang.t("Przywróć domyślne");
		context.drawString(this.font, Draw.fit(this.font, reset, 84), rx + (90 - Math.min(84, this.font.width(reset))) / 2, fy + 4, Theme.TEXT, false);
		if (shown != Modules.GUI_THEME) {
			int ex = this.mainX() + this.mainW() - 110;
			boolean on = shown.on();
			boolean hover = Ui.inside(mouseX, mouseY, ex, fy, 110, 16);
			int fill = on ? Theme.ACCENT : Theme.DANGER;
			button(context, ex, fy, 110, 16, hover ? Theme.mix(fill, 0xFFFFFFFF, 0.15F) : fill);
			String state = Lang.t(on ? "Włączona" : "Wyłączona");
			context.drawString(this.font, state, ex + (110 - this.font.width(state)) / 2, fy + 4, 0xFFFFFFFF, false);
		}
	}

	private int barX() {
		return this.mainX() + this.mainW() - 4;
	}

	private int barThumb(int track, double max) {
		return Math.max(18, (int) (track * track / (double) (track + max)));
	}

	private void renderScrollbar(GuiGraphics context, int x, int top, int bottom) {
		double max = this.maxScroll();
		if (max <= 0) {
			return;
		}

		int track = bottom - top;
		int thumb = this.barThumb(track, max);
		int ty = top + (int) ((track - thumb) * (this.scroll.get() / max));
		// Tor i uchwyt w kolorze akcentu, widoczne też na szkle (akryl); przeciągany uchwyt jaśniejszy.
		Draw.roundExact(context, x, top, 4, track, 2, Theme.alpha(Theme.TEXT_3, 0x30));
		Draw.roundExact(context, x, ty, 4, thumb, 2, this.draggingBar ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.3F) : Theme.ACCENT);
	}

	private void dragBar(double my) {
		int top = this.listTop();
		int track = this.bodyBottom() - top;
		double max = this.maxScroll();
		int thumb = this.barThumb(track, max);
		double fraction = (my - this.barGrab - top) / Math.max(1.0, track - thumb);
		this.scrollTarget = Math.max(0.0, Math.min(max, fraction * max));
		this.scroll.set((float) this.scrollTarget);
	}

	// --- prymitywy ---

	private static void outline(GuiGraphics context, int x, int y, int w, int h, int color) {
		context.fill(x, y, x + w, y + 1, color);
		context.fill(x, y + h - 1, x + w, y + h, color);
		context.fill(x, y + 1, x + 1, y + h - 1, color);
		context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
	}

	/**
	 * Karta, która unosi się nad oknem: zaokrąglone rogi, miękki cień z kilku warstw przesunięty w dół i obwódka.
	 * lift (0..1) podnosi kartę: cień robi się większy i dalszy, jak pod kursorem.
	 */
	private static void floating(GuiGraphics context, int x, int y, int w, int h, int fill, int border, float lift) {
		int spread = 4 + Math.round(lift * 3.0F);
		int drop = 3 + Math.round(lift * 3.0F);
		// Szklana (półprzezroczysta) karta: cień prześwituje przez nią, więc słabszy.
		int shadow = (fill >>> 24) >= 0xC0 ? 0x1C000000 : 0x05000000;
		for (int i = spread; i >= 1; i--) {
			Draw.roundExact(context, x - i, y + drop - i, w + 2 * i, h + 2 * i, 3 + i, shadow);
		}

		Draw.roundExact(context, x + 1, y + 1, w - 2, h - 2, 2, fill);
		ring(context, x, y, w, h, border);
	}

	/** Sama zaokrąglona ramka (bez wypełnienia pod spodem), więc szklany środek karty zostaje przezroczysty. */
	private static void ring(GuiGraphics context, int x, int y, int w, int h, int color) {
		context.fill(x + 2, y, x + w - 2, y + 1, color);
		context.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
		context.fill(x, y + 2, x + 1, y + h - 2, color);
		context.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
		context.fill(x + 1, y + 1, x + 2, y + 2, color);
		context.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
		context.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
		context.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
	}

	/** Przycisk, zakładka albo pole: zaokrąglone, z obwódką (pełny akcent bez jaśniejszej krawędzi). */
	private static void button(GuiGraphics context, int x, int y, int w, int h, int fill) {
		button(context, x, y, w, h, fill, fill == Theme.ACCENT ? fill : Theme.BORDER);
	}

	private static void button(GuiGraphics context, int x, int y, int w, int h, int fill, int border) {
		Draw.roundExact(context, x + 1, y + 1, w - 2, h - 2, 2, fill);
		ring(context, x, y, w, h, border);
	}

	/** Przełącznik: tor z gałką; włączony = akcent z białym ptaszkiem, wyłączony = szary z krzyżykiem. */
	private static void switchAt(GuiGraphics context, int x, int y, float on) {
		Draw.roundExact(context, x, y, 22, 10, 5, Theme.mix(Theme.BORDER_STRONG, Theme.ACCENT, on));
		int kx = x + Math.round(12.0F * on);
		Draw.roundExact(context, kx, y, 10, 10, 5, 0xFFFFFFFF);
		icon(context, on > 0.5F ? "tool_check" : "tool_close", kx + 2, y + 2, 6, on > 0.5F ? Theme.ACCENT : 0xFF6A6D74);
	}

	private static final java.util.Map<String, Identifier> ICONS = new java.util.HashMap<>();

	/**
	 * Własna ikona (textures/gui/icons, 64x64, z "blur" w .mcmeta = filtrowanie liniowe) w kolorze color, rozmiar size.
	 * Rysowana przeskalowaną macierzą, więc gładka przy każdej skali GUI; brak ikony = ikona kategorii "misc".
	 */
	static void icon(GuiGraphics context, String name, float x, float y, float size, int color) {
		Identifier id = ICONS.computeIfAbsent(name, n -> {
			Identifier candidate = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/icons/" + n + ".png");
			boolean exists = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(candidate).isPresent();
			return exists ? candidate : Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/icons/cat_misc.png");
		});
		context.pose().pushMatrix();
		context.pose().translate(x, y);
		context.pose().scale(size / ICON_SIZE, size / ICON_SIZE);
		context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, id, 0, 0, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, color);
		context.pose().popMatrix();
	}

	// --- wejście ---

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		if (this.editing != null && !Ui.inside(mx, my, this.editor.getX() - 4, this.editor.getY() - 3, this.editor.getWidth() + 8, 14)) {
			this.stopEditing();
		}

		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		if (this.capturing != null) {
			this.capturing = null;
			return true;
		}

		// Pasek przewijania: chwyt za uchwyt albo klik w tor przeskakuje do miejsca.
		if (this.maxScroll() > 0 && Ui.inside(mx, my, this.barX() - 3, this.listTop(), 10, this.bodyBottom() - this.listTop())) {
			int track = this.bodyBottom() - this.listTop();
			int thumb = this.barThumb(track, this.maxScroll());
			int ty = this.listTop() + (int) ((track - thumb) * (this.scroll.get() / this.maxScroll()));
			this.barGrab = my >= ty && my < ty + thumb ? my - ty : thumb / 2.0;
			this.draggingBar = true;
			this.dragBar(my);
			return true;
		}

		// Zamknij.
		if (Ui.inside(mx, my, this.wx + this.ww - 18, this.wy + 3, 14, 14)) {
			this.onClose();
			return true;
		}

		// Zakładki.
		int tx = this.wx + 6;
		for (int i = 0; i < 3; i++) {
			if (Ui.inside(mx, my, tx + i * 74, this.tabY(), 72, TAB_H)) {
				Ui.click();
				if (i == 0) {
					this.closePage();
				} else if (i == 1) {
					this.page = null;
					this.settingsTab = true;
					this.scrollTarget = 0.0;
					this.scroll.set(0.0F);
		this.pageAnim.set(0.0F);
			this.pageAnim.set(0.0F);
					this.buildRows();
				} else {
					this.go(new ProfilesScreen(this));
				}

				return true;
			}
		}

		// Pasek boczny.
		List<SideEntry> list = this.sideEntries();
		for (int i = 0; i < list.size(); i++) {
			SideEntry entry = list.get(i);
			if (entry != null && Ui.inside(mx, my, this.wx + 6, this.sideRowY(i), SIDE_W - 6, 14)) {
				Ui.click();
				if (entry.tool != null) {
					entry.tool.run();
				} else {
					favoritesOnly = entry.favorites;
					category = entry.favorites ? null : entry.category;
					query = "";
					this.search.setValue("");
					this.closePage();
					this.refresh();
				}

				return true;
			}
		}

		// Stopka.
		int fy = this.wy + this.wh - FOOT_H - 2;
		if (Ui.inside(mx, my, this.wx + 6, fy, SIDE_W - 6, 16)) {
			Ui.click();
			this.go(new HudEditorScreen(this));
			return true;
		}

		Module shown = this.shownPage();
		if (shown != null) {
			if (Ui.inside(mx, my, this.mainX() + this.mainW() / 2 - 100, fy, 90, 16)) {
				Ui.click();
				shown.reset();
				ConfigManager.save();
				this.buildRows();
				return true;
			}

			if (shown != Modules.GUI_THEME && Ui.inside(mx, my, this.mainX() + this.mainW() - 110, fy, 110, 16)) {
				Ui.click();
				shown.toggle();
				ConfigManager.save();
				return true;
			}

			if (!this.settingsTab && Ui.inside(mx, my, this.mainX(), this.bodyY(), 14, 14)) {
				Ui.click();
				this.closePage();
				return true;
			}

			return this.clickRow(mx, my, click.button());
		}

		return this.clickTile(mx, my);
	}

	private boolean clickTile(double mx, double my) {
		int top = this.listTop();
		if (my < top || my >= this.bodyBottom()) {
			return false;
		}

		if (this.listView()) {
			int w = this.mainW() - 8;
			for (int i = 0; i < this.visible.size(); i++) {
				int y = Math.round(top + i * (LIST_H + 4) - this.scroll.get());
				if (!Ui.inside(mx, my, this.mainX(), y, w, LIST_H)) {
					continue;
				}

				Module module = this.visible.get(i);
				Ui.click();
				if (Ui.inside(mx, my, this.mainX() + 5, y + (LIST_H - 12) / 2, 14, 12)) {
					Modules.GUI_THEME.toggleFavorite(module);
					ConfigManager.save();
					this.refresh();
				} else if (Ui.inside(mx, my, this.mainX() + w - 32, y, 32, LIST_H)) {
					module.toggle();
					ConfigManager.save();
				} else {
					this.openPage(module);
				}

				return true;
			}

			return false;
		}

		int cols = this.columns();
		int tw = this.tileW();
		for (int i = 0; i < this.visible.size(); i++) {
			int x = this.mainX() + i % cols * (tw + GAP);
			int y = Math.round(top + i / cols * (TILE_H + GAP) - this.scroll.get());
			if (!Ui.inside(mx, my, x, y, tw, TILE_H)) {
				continue;
			}

			Module module = this.visible.get(i);
			Ui.click();
			if (Ui.inside(mx, my, x + tw - 14, y + 3, 12, 12)) {
				Modules.GUI_THEME.toggleFavorite(module);
				ConfigManager.save();
				this.refresh();
			} else if (Ui.inside(mx, my, x + (tw - 22) / 2 - 4, y + TILE_H - 18, 30, 16)) {
				module.toggle();
				ConfigManager.save();
			} else {
				this.openPage(module);
			}

			return true;
		}

		return false;
	}

	/** Wiersz pod kursorem i jego górna krawędź. */
	private Row rowAt(double mx, double my, int[] rowY) {
		int top = this.listTop();
		if (my < top || my >= this.bodyBottom() || mx < this.mainX() || mx >= this.mainX() + this.mainW() - 6) {
			return null;
		}

		float y = top - this.scroll.get();
		for (Row row : this.rows) {
			if (my >= y && my < y + row.height()) {
				rowY[0] = Math.round(y);
				return row;
			}

			y += row.height();
		}

		return null;
	}

	private boolean clickRow(double mx, double my, int button) {
		int[] rowY = new int[1];
		Row row = this.rowAt(mx, my, rowY);
		if (row == null) {
			return false;
		}

		int x = this.mainX();
		int w = this.mainW() - 8;
		switch (row.kind) {
			case ACTION -> {
				if (mx <= x + this.font.width(Lang.t(row.label)) + 20) {
					Ui.click();
					row.action.run();
				}
			}
			case KEY -> {
				Ui.click();
				this.capturing = row;
			}
			case BOOL -> {
				Setting.Bool bool = (Setting.Bool) row.setting;
				if (bool.lockReason() == null) {
					Ui.click();
					bool.set(!bool.on());
					ConfigManager.save();
				}
			}
			case NUM -> {
				this.dragging = row;
				this.dragTo(mx);
			}
			case MODE -> {
				Setting.Mode mode = (Setting.Mode) row.setting;
				Ui.click();
				// Lewa połowa pola (strzałka ‹) cofa, reszta i prawy przycisk myszy idą dalej.
				int bw = Math.max(90, this.font.width(Lang.t(mode.current())) + 30);
				boolean back = button == 1 || mx < x + w - bw / 2.0;
				int count = mode.options.length;
				mode.set(back ? (mode.get() - 1 + count) % count : (mode.get() + 1) % count);
				ConfigManager.save();
			}
			case COLOR -> {
				Ui.click();
				this.go(new ColorScreen(this, (Setting.Color) row.setting, this.shownPage()));
			}
			case TEXT -> {
				Ui.click();
				this.editing = row;
				this.editor.setValue(((Setting.Str) row.setting).get());
				pl.kerf.project.render.Compat.visible(this.editor, true);
				this.setFocused(this.editor);
			}
			default -> {
				return false;
			}
		}

		return true;
	}

	private void dragTo(double mx) {
		Setting.Num num = (Setting.Num) this.dragging.setting;
		double fraction = Math.max(0.0, Math.min(1.0, (mx - this.mainX()) / (double) (this.mainW() - 8)));
		double value = num.min + (num.max - num.min) * fraction;
		num.set(Math.round(value / num.step) * num.step);
	}

	private void stopEditing() {
		if (this.editing != null) {
			((Setting.Str) this.editing.setting).set(this.editor.getValue());
			ConfigManager.save();
			this.editing = null;
		}

		if (this.editor != null) {
			pl.kerf.project.render.Compat.visible(this.editor, false);
			if (this.getFocused() == this.editor) {
				this.setFocused(null);
			}
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.draggingBar) {
			this.dragBar(click.y());
			return true;
		}

		if (this.dragging != null) {
			this.dragTo(click.x());
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (this.draggingBar) {
			this.draggingBar = false;
			return true;
		}

		if (this.dragging != null) {
			this.dragging = null;
			ConfigManager.save();
			return true;
		}

		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scrollTarget = Math.max(0.0, Math.min(this.maxScroll(), this.scrollTarget - verticalAmount * 24.0));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		if (this.capturing != null) {
			int key = input.key();
			if (key != InputConstants.KEY_ESCAPE) {
				boolean clear = key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE;
				ModuleKeys.setBinding(this.capturing.key, clear ? -1 : key);
			}

			this.capturing = null;
			return true;
		}

		if (this.editing != null && (input.key() == InputConstants.KEY_RETURN || input.key() == InputConstants.KEY_ESCAPE)) {
			this.stopEditing();
			return true;
		}

		return super.keyPressed(input);
	}

	@Override
	public void removed() {
		this.stopEditing();
		super.removed();
	}

	@Override
	public void onClose() {
		this.stopEditing();
		ConfigManager.save();
		//? if <26.2 {
		this.minecraft.setScreen(this.parent);
		//?} else {
		/*this.minecraft.gui.setScreen(this.parent);
		*///?}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// --- wiersze strony ---

	private enum Kind { HEADER, ACTION, KEY, BOOL, NUM, MODE, COLOR, TEXT }

	private static final class Row {
		final Kind kind;
		final String label;
		final Setting<?> setting;
		final net.minecraft.client.KeyMapping key;
		final Runnable action;

		private Row(Kind kind, String label, Setting<?> setting, net.minecraft.client.KeyMapping key, Runnable action) {
			this.kind = kind;
			this.label = label;
			this.setting = setting;
			this.key = key;
			this.action = action;
		}

		static Row header(String label) {
			return new Row(Kind.HEADER, label, null, null, null);
		}

		static Row action(String label, Runnable action) {
			return new Row(Kind.ACTION, label, null, null, action);
		}

		static Row key(ModuleKeys.Action action) {
			return new Row(Kind.KEY, action.label(), null, action.key(), null);
		}

		static Row of(Setting<?> setting) {
			Kind kind = setting instanceof Setting.Bool ? Kind.BOOL
				: setting instanceof Setting.Num ? Kind.NUM
				: setting instanceof Setting.Mode ? Kind.MODE
				: setting instanceof Setting.Color ? Kind.COLOR
				: Kind.TEXT;
			return new Row(kind, setting.label, setting, null, null);
		}

		int height() {
			return switch (this.kind) {
				case HEADER -> 20;
				case NUM -> SLIDER_H;
				default -> ROW_H;
			};
		}
	}
}
