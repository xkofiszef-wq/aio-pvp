package pl.kerf.project.gui;

import pl.kerf.project.Lang;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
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
 * Główne menu moda w stylu OneClient: jedno okno z paskiem sekcji po lewej (kategorie, narzędzia, ustawienia),
 * górnym paskiem (tytuł, wyszukiwarka, zamknięcie), pigułkami filtrów i siatką kafelków albo listą modułów.
 * Ustawienia modułu otwierają się jako osobna strona w tym samym oknie, każde ustawienie w swojej karcie.
 */
public class SettingsScreen extends Screen implements MenuScale.Scaled, pl.kerf.libs.gui.Intro.Own {
	static final int ROW = 20;
	/** Wiersz ustawienia w karcie: margines w środku karty i odstęp między kartami. */
	static final int CARD_PAD = 3;
	static final int CARD_GAP = 4;
	/** Górny pasek: pierwszy rząd (logo, wyszukiwarka, narzędzia, zamknięcie) i drugi rząd z zakładkami kategorii. */
	static final int TOP_H = 50;
	static final int TAB_ROW_Y = 29;
	static final int TAB_H = 15;
	static final int TOOL = 18;
	static final int CHIP_H = 14;
	static final int LIST_H = 30;
	static final int CARD_H = 40;
	static final int GRID_GAP = 8;
	/** Pasek szybkiego wyboru po lewej stronie okna: szerokość, odstęp od okna i wysokość przycisku. */
	static final int QUICK_W = 26;
	static final int QUICK_GAP = 4;
	static final int QUICK_ITEM = 22;

	/** Zapamiętane między otwarciami: kategoria (null = wszystkie), otwarta strona modułu, wyszukiwanie i filtry. */
	static Module.Category category;
	static Module openModule;
	/** Set by {@link #select}: the menu has to open on the page of the module, also in the grid view of the new menu. */
	static boolean picked;
	static String query = "";
	/** Sortowanie listy: 0 = domyślne, 1 = alfabetycznie, 2 = najnowsze. */
	static int sortMode;
	static boolean favoritesOnly;
	static boolean enabledOnly;
	static final java.util.Set<GroupModule> expanded = new java.util.HashSet<>();

	final Screen parent;
	final List<Module> visible = new ArrayList<>();
	final Map<Module, Anim> cardHover = new HashMap<>();
	final Map<Module, Anim> cardSwitch = new HashMap<>();
	/** Hover of the small elements (chips, view buttons, setting cards) and the click dip of everything clickable. */
	final pl.kerf.libs.gui.Hovers<Object> hovers = new pl.kerf.libs.gui.Hovers<>();
	final pl.kerf.libs.gui.Hovers<Object> presses = new pl.kerf.libs.gui.Hovers<>(14.0F);
	/** Element under the held mouse button; it stays pressed until release. */
	Object held;
	final Anim panel = new Anim(0.0F, 13.0F);
	final Anim cardScroll = new Anim(0.0F, 18.0F);
	final Anim panelScroll = new Anim(0.0F, 18.0F);
	final Anim dropdownAnim = new Anim(0.0F, 20.0F);
	/** Otwarcie okna (fade + skalowanie) oraz suwak zakładki: pozycja i szerokość aktywnej zakładki. */
	final Anim open = new Anim(0.0F, 12.0F);
	final Anim tabX = new Anim(-1.0F, 18.0F);
	final Anim tabW = new Anim(0.0F, 18.0F);
	final Map<Integer, Anim> tabHover = new HashMap<>();
	final Map<Integer, Anim> toolHover = new HashMap<>();
	final Map<Module, Anim> quickHover = new HashMap<>();
	double cardScrollTarget;
	double panelScrollTarget;
	/** Przeciągany pasek przewijania (0 = żaden) i odstęp kursora od góry uchwytu. */
	int draggingBar;
	double barGrab;
	static final int BAR_CARDS = 1;
	static final int BAR_PANEL = 2;
	Module hoveredCard;
	int mouseX;
	int mouseY;

	// Strona modułu.
	Module panelModule;
	final List<Control> controls = new ArrayList<>();
	/** Cofnij / ponów (Ctrl+Z / Ctrl+Y) dla zmian ustawień w tym oknie. */
	final SettingsHistory history = new SettingsHistory();
	int panelContentH;
	DropdownControl dropdown;
	KeybindControl capturing;
	/** Wiersz Command Keys czekający na klawisz bindu. */
	BindControl capturingBind;
	SliderControl draggingSlider;

	// Widgety.
	EditBox search;
	/** Czeka na klawisz otwierający to menu (wiersz w stopce paska bocznego). */
	boolean capturingMenuKey;

	/** Okno menu (wy/wh służą też jako granice list rozwijanych), pasek boczny i obszar treści. */
	int wx;
	int wy;
	int ww;
	int wh;
	int contentX;
	int contentW;
	/** Język i skala, z którymi zbudowano ekran (zmiana w ustawieniach przebudowuje go od razu). */
	int languageSetting;
	int scaleSetting;
	final List<SideEntry> side = new ArrayList<>();
	/** Moduły z paska szybkiego wyboru (odświeżane przy budowie ekranu i zmianie ustawienia). */
	List<Module> quick = List.of();
	/** Ekran otwarty jako strona w oknie menu (party, waypointy, dźwięki, kolor...), zamiast osobnego okna. */
	Screen embedded;
	/** Przejście między stronami: treść wjeżdża kilka pikseli z dołu i wyłania się z tła okna. */
	final Anim pageAnim = new Anim(1.0F, 11.0F);

	/** Pozycja górnego paska: zakładka kategorii (action == null) albo przycisk narzędzia z ikoną (action != null). */
	record SideEntry(String label, Draw.Icon icon, Module.Category category, Runnable action, boolean header, Class<?> page) {
		SideEntry(String label, Draw.Icon icon, Module.Category category, Runnable action, boolean header) {
			this(label, icon, category, action, header, null);
		}
	}

	public SettingsScreen(Screen parent) {
		super(Component.literal(Lang.t("Kerf Client")));
		this.parent = parent;
		this.menuAtOpen = Modules.GUI_THEME.menu.get();
		if (instantOpen) {
			this.open.set(1.0F);
		}
	}

	/** Menu setting (new or classic) this window was opened with; when it changes, tick() swaps the window. */
	final int menuAtOpen;

	/** Do testu: zrzuty ekranu bez animacji otwarcia okna. */
	public static boolean instantOpen;

	/** Otwiera menu od razu na ustawieniach danej funkcji (null = lista wszystkich funkcji). */
	public static void select(Module module) {
		category = module == null ? null : module.category;
		openModule = module;
		picked = module != null;
		query = "";
	}

	/** Do testu: otwiera menu na liście jednej kategorii. */
	public static void selectCategory(Module.Category entry) {
		select(null);
		category = entry;
	}

	/** Otwiera ekran jako stronę w tym oknie (pod górnym paskiem, obok paska bocznego). */
	void embed(Screen child) {
		this.closeEmbedded();
		this.embedded = child;
		child.init(this.embedW(), this.embedH());
		this.pageAnim.set(0.0F);
	}

	int embedX() {
		return this.contentX;
	}

	int embedW() {
		return this.contentW;
	}

	/** Do testu: otwiera ekran jako stronę menu od razu, bez animacji. */
	public void openPageForTest(java.util.function.Function<Screen, Screen> page) {
		this.embed(page.apply(this));
		this.pageAnim.set(1.0F);
	}

	/** Do testu: przewija stronę modułu tak, żeby wiersz ustawienia był u góry listy. */
	public void scrollToSettingForTest(Setting<?> setting) {
		for (Control control : this.controls) {
			if (control.setting == setting) {
				int max = Math.max(0, this.panelContentH - (this.rowsBottom() - this.rowsTop()));
				this.panelScrollTarget = Math.max(0, Math.min(max, control.y - 4));
				this.panelScroll.set((float) this.panelScrollTarget);
			}
		}
	}

	/** Do testu: otwiera menu pod prawym przyciskiem dla wiersza danego ustawienia (strona modułu musi być otwarta). */
	public boolean settingMenuForTest(Setting<?> setting) {
		for (Control control : this.controls) {
			if (control.setting == setting) {
				int cy = this.rowsTop() - Math.round(this.panelScroll.get()) + control.y;
				this.openSettingMenu(control, this.panelX() + this.panelW() / 2, cy + 8);
				return true;
			}
		}

		return false;
	}

	/** Do testu: klika pozycję otwartego menu (0 = przywróć, 1 = kopiuj, 2 = wklej) tak, jak zrobiłaby to myszka. */
	public void settingMenuClickForTest(int entry) {
		var box = this.contextMenu.box();
		this.contextMenu.click(box.x() + 10, box.y() + 3 + entry * pl.kerf.libs.gui.ContextMenu.ROW_H + 7);
		this.contextMenu = null;
	}

	public boolean embeds(Screen screen) {
		return screen != null && this.embedded == screen;
	}

	/** Zamyka osadzoną stronę (np. "Gotowe" albo Esc w niej) i wraca do listy funkcji. */
	public void closeEmbedded() {
		if (this.embedded != null) {
			this.embedded.removed();
			this.embedded = null;
			this.pageAnim.set(0.0F);
		}
	}

	int embedY() {
		return this.wy + TOP_H + 1;
	}

	int embedH() {
		return this.wh - TOP_H - 2;
	}

	MouseButtonEvent toEmbedded(MouseButtonEvent click) {
		return new MouseButtonEvent(click.x() - this.embedX(), click.y() - this.embedY(), click.buttonInfo());
	}

	boolean insideEmbed(double mx, double my) {
		return this.embedded != null && inside(mx, my, this.embedX(), this.embedY(), this.embedW(), this.embedH());
	}

	static String categoryTitle(Module.Category entry) {
		return entry == null ? Lang.t("Wszystkie funkcje") : entry.label;
	}

	// --- układ ---

	@Override
	protected void init() {
		// Jedno okno na ok. 92% ekranu; w większym oknie gry rośnie razem ze skalą menu (MenuScale).
		// Proporcje jak w OneClient: ok. 72% szerokości i 66% wysokości ekranu, w małym oknie prawie cały ekran.
		this.quick = Modules.GUI_THEME.quickModules();
		this.wh = Math.min(this.height - 12, Math.max(220, Math.round(this.height * 0.66F)));
		// Pasek szybkiego wyboru stoi po lewej, więc okno z paskiem jest wyśrodkowane razem (miejsce tylko, gdy pasek się pokazuje).
		int bar = this.quickShown() == 0 ? 0 : QUICK_W + QUICK_GAP;
		this.ww = Math.min(this.width - 12 - bar, Math.max(380, Math.round(this.width * 0.72F)));
		this.wx = (this.width - this.ww - bar) / 2 + bar;
		this.wy = (this.height - this.wh) / 2;
		this.contentX = this.wx;
		this.contentW = this.ww;
		this.languageSetting = Modules.GUI_THEME.language.get();
		this.scaleSetting = Modules.GUI_THEME.menuScale.get();
		this.buildSide();

		int sw = this.searchW();
		this.search = Fields.plain(this.font, "Szukaj", "Szukaj funkcji…", 32);
		this.search.setValue(query);
		Fields.place(this.search, this.searchX() + 16, this.wy + 11, sw - 20, 10);
		this.search.setResponder(text -> {
			if (!text.isBlank() && this.panelOpen()) {
				this.closePanel();
			}

			query = text;
			this.cardScrollTarget = 0.0;
			this.refresh();
		});
		this.addRenderableWidget(this.search);


		this.refresh();
		if (openModule != null) {
			this.buildPanel(openModule);
			this.panel.set(1.0F);
		}

		if (this.embedded != null) {
			this.embedded.init(this.embedW(), this.embedH());
		}
	}

	/** Sekcje paska bocznego jak w OneClient: funkcje (kategorie), narzędzia i personalizacja. */
	void buildSide() {
		this.side.clear();
		this.side.add(new SideEntry(Lang.t("Wszystkie"), Draw.Icon.ALL, null, null, false));
		for (Module.Category entry : Module.Category.values()) {
			this.side.add(new SideEntry(entry.label, pl.kerf.project.gui.Categories.icon(entry), entry, null, false));
		}

		//? if <26.2 {
		this.side.add(new SideEntry(Lang.t("Party (beta)"), Draw.Icon.SHARE, null, () -> this.embed(new PartyScreen(this)), false, PartyScreen.class));
		this.side.add(new SideEntry(Lang.t("Znajomi"), Draw.Icon.PROFILE, null, () -> this.embed(new FriendsScreen(this)), false, FriendsScreen.class));
		this.side.add(new SideEntry(Lang.t("Waypointy"), Draw.Icon.PIN, null, () -> this.embed(new WaypointScreen(this)), false, WaypointScreen.class));
		//?} else {
		/*this.side.add(new SideEntry(Lang.t("Party (beta)"), Draw.Icon.SHARE, null, () -> this.embed(new PartyScreen(this)), false, PartyScreen.class));
		this.side.add(new SideEntry(Lang.t("Znajomi"), Draw.Icon.PROFILE, null, () -> this.embed(new FriendsScreen(this)), false, FriendsScreen.class));
		this.side.add(new SideEntry(Lang.t("Waypointy"), Draw.Icon.PIN, null, () -> this.embed(new WaypointScreen(this)), false, WaypointScreen.class));
		*///?}
		if (this.minecraft.player != null) {
			//? if <26.2 {
			this.side.add(new SideEntry(Lang.t("Edytor HUD"), Draw.Icon.LAYOUT, null, () -> this.minecraft.setScreen(new HudEditorScreen(this)), false));
			//?} else {
			/*this.side.add(new SideEntry(Lang.t("Edytor HUD"), Draw.Icon.LAYOUT, null, () -> this.minecraft.gui.setScreen(new HudEditorScreen(this)), false));
			*///?}
		}

		this.side.add(new SideEntry(Lang.t("Profile"), Draw.Icon.PROFILE, null, () -> this.embed(new ProfilesScreen(this)), false, ProfilesScreen.class));
		this.side.add(new SideEntry(Lang.t("Pack Manager"), Draw.Icon.PACKS, null, () -> this.embed(new PackManagerScreen(this)), false, PackManagerScreen.class));
		this.side.add(new SideEntry(Lang.t("Galeria zrzutów"), Draw.Icon.GALLERY, null, () -> this.embed(new GalleryScreen(this)), false, GalleryScreen.class));
		this.side.add(new SideEntry(Lang.t("Ustawienia"), Draw.Icon.GEAR, null, () -> {
			this.closeEmbedded();
			this.buildPanel(Modules.GUI_THEME);
		}, false));
	}

	/** Pages of the menu (Friends, Waypoints...) found by the search, as indices of {@link #side}; buttons above the cards. */
	final List<Integer> found = new ArrayList<>();
	private static final int FOUND_H = 20;

	void refresh() {
		this.visible.clear();
		this.found.clear();
		String q = query.trim().toLowerCase(Locale.ROOT);
		for (int i = 0; i < this.side.size() && !q.isEmpty() && !favoritesOnly && !enabledOnly; i++) {
			if (this.side.get(i).action != null && this.side.get(i).label.toLowerCase(Locale.ROOT).contains(q)) {
				this.found.add(i);
			}
		}

		for (Module module : Modules.ALL) {
			// Settings (motyw, język, reset) ma własną pozycję w pasku bocznym, nie kafelek.
			boolean match = module != Modules.GUI_THEME && module != Modules.PARTY_VOTE && (q.isEmpty() ? category == null || module.category == category : matches(module, q));
			if (match && (!favoritesOnly || Modules.GUI_THEME.isFavorite(module)) && (!enabledOnly || module.on())) {
				this.visible.add(module);
			}
		}

		// Ulubione zawsze na początku; w ich obrębie i poza nimi wg wybranego sortowania (stabilnie, więc domyślna kolejność zostaje).
		Comparator<Module> order = switch (sortMode) {
			case 1 -> Comparator.comparing(module -> module.name.toLowerCase(Locale.ROOT));
			case 2 -> Comparator.comparingInt((Module module) -> Modules.addedRank(module)).reversed();
			default -> (a, b) -> 0;
		};
		this.visible.sort(Comparator.comparing((Module module) -> !Modules.GUI_THEME.isFavorite(module)).thenComparing(order));
		if (q.isEmpty()) {
			this.groupVisible();
		}
	}

	/** Pokrewne funkcje zwijają się w kartę grupy na miejscu pierwszej z nich; rozwinięta grupa pokazuje swoich członków pod sobą. */
	void groupVisible() {
		List<Module> grouped = new ArrayList<>();
		java.util.Set<GroupModule> placed = new java.util.HashSet<>();
		for (Module module : this.visible) {
			GroupModule group = Groups.of(module);
			if (group == null) {
				grouped.add(module);
			} else if (placed.add(group)) {
				grouped.add(group);
				if (expanded.contains(group)) {
					// Wszyscy członkowie grupy (licznik na karcie liczy wszystkich), także z innych kategorii niż otwarta.
					grouped.addAll(group.members);
				}
			}
		}

		this.visible.clear();
		this.visible.addAll(grouped);
	}


	/** Wyszukiwanie po nazwie, opisie i nazwach ustawień (np. "kolor" znajdzie wszystko z kolorem). */
	static boolean matches(Module module, String q) {
		if (module.name.toLowerCase(Locale.ROOT).contains(q) || Lang.t(module.description).toLowerCase(Locale.ROOT).contains(q)) {
			return true;
		}

		for (Setting<?> setting : module.settings) {
			if (!setting.hidden && Lang.t(setting.label).toLowerCase(Locale.ROOT).contains(q)) {
				return true;
			}
		}

		return false;
	}

	/** Reset wszystkiego (z ustawień menu) dopiero po potwierdzeniu w osobnym oknie. */
	void resetAll() {
		//? if <26.2 {
		this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
		//?} else {
		/*this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
		*///?}
			if (confirmed) {
				Modules.ALL.forEach(Module::reset);
				ConfigManager.save();
				Notifications.push("Ustawienia zresetowane", "Wszystkie funkcje mają wartości domyślne", Theme.WARNING);
			}

			//? if <26.2 {
			this.minecraft.setScreen(this);
			//?} else {
			/*this.minecraft.gui.setScreen(this);
			*///?}
		}, Component.literal(Lang.t("Zresetować wszystkie ustawienia?")),
			Component.literal(Lang.t("Wszystkie funkcje wrócą do ustawień domyślnych, a elementy HUD na swoje miejsca.")),
			Component.literal(Lang.t("Tak, resetuj")).withStyle(ChatFormatting.RED), Component.literal(Lang.t("Anuluj"))));
	}

	// --- geometria górnego paska ---

	int searchW() {
		return Math.max(90, Math.min(160, this.contentW * 29 / 100));
	}

	int searchX() {
		return this.toolsX() - 6 - this.searchW();
	}

	int closeX() {
		return this.contentX + this.contentW - 22;
	}

	// --- geometria siatki i listy ---

	boolean listView() {
		return Modules.GUI_THEME.cardStyle.is(1);
	}

	int cardsTop() {
		int top = this.wy + TOP_H + CHIP_H + 12;
		return this.found.isEmpty() ? top : this.foundRect(this.found.size() - 1)[1] + FOUND_H + 6;
	}

	/** Place of a found page: {x, y, w, h}. The buttons wrap to the next line. */
	int[] foundRect(int index) {
		int x = this.contentX + 10;
		int y = this.wy + TOP_H + CHIP_H + 12;
		for (int i = 0; ; i++) {
			int w = this.font.width(this.side.get(this.found.get(i)).label) + 32;
			if (x > this.contentX + 10 && x + w > this.contentX + this.contentW - 10) {
				x = this.contentX + 10;
				y += FOUND_H + 4;
			}

			if (i == index) {
				return new int[] {x, y, w, FOUND_H};
			}

			x += w + 4;
		}
	}

	int foundAt(double mx, double my) {
		for (int i = 0; i < this.found.size(); i++) {
			int[] r = this.foundRect(i);
			if (inside(mx, my, r[0], r[1], r[2], r[3])) {
				return i;
			}
		}

		return -1;
	}

	/** For the test: middle of the first found page. */
	public double[] foundForTest() {
		int[] r = this.foundRect(0);
		return new double[] {r[0] + r[2] / 2.0, r[1] + r[3] / 2.0};
	}

	/** For the test: types into the search box. */
	public void searchForTest(String text) {
		this.search.setValue(text);
	}

	/** For the test: the page open inside the menu. */
	public Screen childForTest() {
		return this.embedded;
	}

	int cardsBottom() {
		return this.wy + this.wh - 8;
	}

	int columns() {
		if (this.listView()) {
			return 1;
		}

		// Karty min. 150 px szerokości: 2 do 4 w rzędzie zależnie od okna.
		return Math.max(1, Math.min(4, (this.contentW - 20 + GRID_GAP) / (150 + GRID_GAP)));
	}

	int cardW() {
		int cols = this.columns();
		return (this.contentW - 20 - (cols - 1) * GRID_GAP) / cols;
	}

	int cardH() {
		return this.listView() ? LIST_H : CARD_H;
	}

	int cardX(int index) {
		return this.contentX + 10 + index % this.columns() * (this.cardW() + GRID_GAP);
	}

	int cardY(int index) {
		int gap = this.listView() ? 4 : GRID_GAP;
		return this.cardsTop() + index / this.columns() * (this.cardH() + gap) - Math.round(this.cardScroll.get());
	}

	int cardsContentH() {
		int gap = this.listView() ? 4 : GRID_GAP;
		int rows = (this.visible.size() + this.columns() - 1) / this.columns();
		return Math.max(0, rows * (this.cardH() + gap) - gap);
	}

	Module cardAt(double mx, double my) {
		if (my < this.cardsTop() || my >= this.cardsBottom() || this.panel.get() > 0.05F) {
			return null;
		}

		for (int i = 0; i < this.visible.size(); i++) {
			if (inside(mx, my, this.cardX(i), this.cardY(i), this.cardW(), this.cardH())) {
				return this.visible.get(i);
			}
		}

		return null;
	}

	/** Klik w przełącznik po prawej stronie karty włącza/wyłącza; reszta karty otwiera ustawienia. */
	boolean onCardSwitch(Module module, double mx, double my) {
		int i = this.visible.indexOf(module);
		boolean sub = query.isBlank() && !(module instanceof GroupModule) && Groups.of(module) != null && !this.listView();
		return inside(mx, my, this.cardX(i) + this.cardW() - 34, this.cardY(i) + (this.listView() ? (this.cardH() - 18) / 2 : sub ? 12 : 3), 30, sub ? 22 : 18);
	}

	boolean onCardStar(Module module, double mx, double my) {
		int i = this.visible.indexOf(module);
		return this.listView() ? inside(mx, my, this.cardX(i) + 2, this.cardY(i) + 2, 15, 14)
			: inside(mx, my, this.cardX(i) + this.cardW() - 48, this.cardY(i) + 4, 15, 14);
	}

	static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	boolean insideContent(double mx, double my) {
		return inside(mx, my, this.contentX, this.wy, this.contentW, this.wh);
	}

	// --- pigułki filtrów ---

	static final String[] CHIPS = {"Wszystkie", "Ulubione", "Włączone"};

	int chipX(int index) {
		int x = this.contentX + 10;
		for (int i = 0; i < index; i++) {
			x += this.chipW(i) + 4;
		}

		return x;
	}

	int chipW(int index) {
		String label = index < CHIPS.length ? Lang.t(CHIPS[index]) : sortLabel();
		return this.font.width(label) + (index == 1 ? 22 : 12);
	}

	int chipY() {
		return this.wy + TOP_H + 6;
	}

	boolean chipActive(int index) {
		return switch (index) {
			case 0 -> !favoritesOnly && !enabledOnly;
			case 1 -> favoritesOnly;
			case 2 -> enabledOnly;
			default -> sortMode != 0;
		};
	}

	/** Pigułka sortowania znika, gdy nie mieści się przed przełącznikiem widoku (wąskie okno). */
	int chipCount() {
		return this.chipX(CHIPS.length) + this.chipW(CHIPS.length) <= this.viewX(0) - 6 ? CHIPS.length + 1 : CHIPS.length;
	}

	int chipAt(double mx, double my) {
		for (int i = 0; i < this.chipCount(); i++) {
			if (inside(mx, my, this.chipX(i), this.chipY(), this.chipW(i), CHIP_H)) {
				return i;
			}
		}

		return -1;
	}

	static String sortLabel() {
		return Lang.t(sortMode == 1 ? "A-Z" : sortMode == 2 ? "Najnowsze" : "Domyślnie");
	}

	/** Przełącznik widoku (siatka / lista) po prawej stronie pigułek. */
	int viewX(int index) {
		return this.contentX + this.contentW - 10 - (2 - index) * 18;
	}

	// --- geometria zakładek i narzędzi w górnym pasku ---

	int toolCount() {
		int count = 0;
		for (SideEntry entry : this.side) {
			if (entry.action != null) {
				count++;
			}
		}

		return count;
	}

	int toolsX() {
		return this.closeX() - 4 - this.toolCount() * TOOL;
	}

	/** Prostokąt przycisku narzędzia o danym indeksie w {@link #side}: {x, y, w, h}. */
	int[] toolRect(int sideIndex) {
		int rank = 0;
		for (int i = 0; i < sideIndex; i++) {
			if (this.side.get(i).action != null) {
				rank++;
			}
		}

		return new int[] {this.toolsX() + rank * TOOL, this.wy + 7, 16, 16};
	}

	/** Prostokąt zakładki kategorii o danym indeksie w {@link #side}: {x, y, w, h}. */
	int[] tabRect(int sideIndex) {
		int x = this.contentX + 12;
		for (int i = 0; i < this.side.size(); i++) {
			SideEntry entry = this.side.get(i);
			if (entry.action != null) {
				continue;
			}

			int w = 28;
			if (i == sideIndex) {
				return new int[] {x, this.wy + TAB_ROW_Y + 2, w, TAB_H};
			}

			x += w + 2;
		}

		return new int[] {x, this.wy + TAB_ROW_Y + 2, 0, TAB_H};
	}

	/** Indeks wpisu w {@link #side} pod kursorem (zakładka albo narzędzie) albo -1. */
	int sideAt(double mx, double my) {
		for (int i = 0; i < this.side.size(); i++) {
			int[] r = this.side.get(i).action != null ? this.toolRect(i) : this.tabRect(i);
			if (inside(mx, my, r[0], r[1], r[2], r[3])) {
				return i;
			}
		}

		return -1;
	}

	/** Do testu: otwiera Ustawienia i podaje środek wiersza "Klawisz menu" (piksele menu). */
	public double[] menuKeyRowForTest() {
		this.closeEmbedded();
		this.buildPanel(Modules.GUI_THEME);
		this.panel.set(1.0F);
		this.pageAnim.set(1.0F);
		for (Control control : this.controls) {
			if (control instanceof MenuKeyControl) {
				return new double[] {this.contentX + this.contentW / 2.0, this.rowsTop() + control.y + control.outerHeight() / 2.0 - CARD_GAP / 2.0};
			}
		}

		throw new IllegalStateException("Brak wiersza klawisza menu");
	}

	// --- geometria strony modułu ---

	int panelW() {
		return this.contentW - 20;
	}

	int panelX() {
		// Strona wjeżdża z prawej o kilka pikseli: krótki, spokojny ruch zamiast przesuwania całego panelu.
		return this.contentX + 10 + Math.round((1.0F - Anim.ease(this.panel.get())) * 14.0F);
	}

	/** Podgląd na żywo, jak wygląda funkcja (HUD, wygląd); mniejszy niż dawniej, żeby zostawić miejsce na ustawienia. */
	int previewH() {
		return this.panelModule != null && this.panelModule.preview ? Math.max(40, Math.min(54, this.wh / 6)) : 0;
	}

	int rowsTop() {
		int preview = this.previewH();
		return this.wy + TOP_H + 8 + (preview > 0 ? preview + 8 : 0);
	}

	int rowsBottom() {
		return this.wy + this.wh - 8;
	}

	boolean panelOpen() {
		return this.panelModule != null && openModule != null;
	}

	// --- strona modułu: budowa ---

	void buildPanel(Module module) {
		for (Control control : this.controls) {
			if (control instanceof TextControl text) {
				this.removeWidget(text.field);
			} else if (control instanceof BindControl bind) {
				this.removeWidget(bind.field);
			}
		}

		this.controls.clear();
		this.dropdown = null;
		this.capturing = null;
		this.capturingBind = null;
		this.panelModule = module;
		openModule = module;
		this.pageAnim.set(0.0F);
		this.panelScrollTarget = 0.0;
		this.panelScroll.set(0.0F);

		// Settings nie da się wyłączyć ani przypisać mu skrótu: to ustawienia samego menu.
		if (module != Modules.GUI_THEME) {
			this.controls.add(new ToggleControl(Component.literal(Lang.t("Włączona")), module::on, module::toggle));
			this.controls.add(new ToggleControl(Component.literal(Lang.t("Szybki wybór (pasek po lewej)")), () -> Modules.GUI_THEME.isQuick(module), () -> {
				Modules.GUI_THEME.toggleQuick(module);
				ConfigManager.save();
				// Pasek zmienia ułożenie okna, więc przebuduj ekran jak przy zmianie rozmiaru, zostając w tym samym miejscu strony.
				double scroll = this.panelScrollTarget;
				com.mojang.blaze3d.platform.Window window = this.minecraft.getWindow();
				this.resize(window.getGuiScaledWidth(), window.getGuiScaledHeight());
				this.panelScrollTarget = scroll;
				this.panelScroll.set((float) scroll);
				this.pageAnim.set(1.0F);
			}));
		}

		if (module == Modules.CROSSHAIR) {
			//? if <26.2 {
			this.controls.add(new ActionControl("Rysuj celownik: bez celu i na celu", () -> this.embed(new CrosshairEditorScreen(this))));
			//?} else {
			/*this.controls.add(new ActionControl("Rysuj celownik: bez celu i na celu", () -> this.embed(new CrosshairEditorScreen(this))));
			*///?}
		}

		if (module == Modules.CUSTOM_F3) {
			//? if <26.2 {
			this.controls.add(new ActionControl("Otwórz edytor F3", () -> this.minecraft.setScreen(new CustomF3EditorScreen(this))));
			//?} else {
			/*this.controls.add(new ActionControl("Otwórz edytor F3", () -> this.minecraft.gui.setScreen(new CustomF3EditorScreen(this))));
			*///?}
		}

		if (module == Modules.PARTY) {
			//? if <26.2 {
			this.controls.add(new ActionControl("Otwórz menu party", () -> this.embed(new PartyScreen(this))));
			//?} else {
			/*this.controls.add(new ActionControl("Otwórz menu party", () -> this.embed(new PartyScreen(this))));
			*///?}
		}

		if (module == Modules.SOUNDS) {
			//? if <26.2 {
			this.controls.add(new ActionControl("Otwórz listę dźwięków", () -> this.embed(new SoundsScreen(this))));
			//?} else {
			/*this.controls.add(new ActionControl("Otwórz listę dźwięków", () -> this.embed(new SoundsScreen(this))));
			*///?}
		}

		if (module == Modules.HOTBAR_GUARD) {
			this.controls.add(new ActionControl("Zapisz obecny hotbar jako układ", () -> Modules.HOTBAR_GUARD.save(this.minecraft)));
			this.controls.add(new ActionControl("Usuń zapisany układ", () -> Modules.HOTBAR_GUARD.clear(this.minecraft)));
		}

		if (module == Modules.BLOCK_CLICKER) {
			this.controls.add(new ActionControl("Exclude lista: wybierz bloki", () -> this.embed(new BlockExcludeScreen(this))));
			this.controls.add(new ActionControl("Przywróć domyślną exclude listę", () -> {
				Modules.BLOCK_CLICKER.exclude.reset();
				ConfigManager.save();
			}));
		}

		if (module == Modules.ENEMY_INFO) {
			this.controls.add(new ActionControl("Kolory zbroi wg wytrzymałości", () -> this.embed(new ArmorColorsScreen(this))));
		}

		if (module == Modules.NICK_ALARM) {
			this.controls.add(new ActionControl("Otwórz listę nicków", () -> this.embed(new NickListScreen(this))));
		}

		if (module == Modules.ITEM_TRACKER) {
			this.controls.add(new ActionControl("Otwórz listę itemów", () -> {
				if (Theme.slab) {
					this.embed(new ItemTrackerScreen(this));
					return;
				}

				//? if <26.2 {
				this.minecraft.setScreen(new ItemTrackerScreen(this));
				//?} else {
				/*this.minecraft.gui.setScreen(new ItemTrackerScreen(this));
				*///?}
			}));
		}

		if (module == Modules.WAYPOINTS) {
			//? if <26.2 {
			this.controls.add(new ActionControl("Otwórz menu waypointów", () -> this.embed(new WaypointScreen(this))));
			//?} else {
			/*this.controls.add(new ActionControl("Otwórz menu waypointów", () -> this.embed(new WaypointScreen(this))));
			*///?}
		}

		if (module == Modules.WAYPOINTS || module == Modules.MARKERS || module == Modules.PARTY) {
			var kind = module == Modules.WAYPOINTS ? pl.kerf.project.render.MarkerLook.Kind.WAYPOINT : module == Modules.MARKERS ? pl.kerf.project.render.MarkerLook.Kind.MARKER : pl.kerf.project.render.MarkerLook.Kind.HEAD;
			this.controls.add(new ActionControl(module == Modules.PARTY ? "Edytor wyglądu głów…" : "Edytor wyglądu…", () -> this.embed(new MarkerLookScreen(this, kind, ""))));
		}

		for (ModuleKeys.Action action : ModuleKeys.actions(module)) {
			this.controls.add(new KeybindControl(action));
		}

		if (module == Modules.FIGHT_REPORT) {
			this.controls.add(new ActionControl("Pokaż ostatni raport", () -> {
				if (FightTracker.last() == null) {
					Notifications.push("Fight Report", "Jeszcze nie było żadnej walki", Theme.WARNING);
				} else {
					this.embed(FightPage.open(this));
				}
			}));
		}

		if (module == Modules.GUI_THEME) {
			this.controls.add(new MenuKeyControl());
		}

		if (module != Modules.COMMAND_KEYS) {
			this.controls.add(new HeaderControl("Ustawienia"));
		}

		for (Setting<?> setting : module.settings) {
			if (setting.hidden || module == Modules.GUI_THEME && Modules.GUI_THEME.unused(setting)) {
				continue;
			}

			Component label = label(setting);
			int before = this.controls.size();
			if (setting instanceof Setting.Bool bool) {
				if (bool.lockReason() != null) {
					this.controls.add(new LockedControl(label, bool.lockReason()));
				} else if (bool == Modules.GUI_THEME.rememberRisky) {
					this.controls.add(new ToggleControl(label, bool::on, this::toggleRememberRisky));
				} else {
					this.controls.add(new ToggleControl(label, bool::on, () -> bool.set(!bool.on())));
				}
			} else if (setting instanceof Setting.Mode mode) {
				this.controls.add(new DropdownControl(label, mode));
			} else if (setting instanceof Setting.Num num) {
				this.controls.add(new SliderControl(label, num));
			} else if (setting instanceof Setting.Color color) {
				this.controls.add(new ColorControl(label, color, module));
			} else if (setting instanceof Setting.Str str) {
				TextControl control = new TextControl(label, str);
				this.addRenderableWidget(control.field);
				this.controls.add(control);
			}

			// Kontrolka zna swoje ustawienie: przycisk "przywróć domyślne" i menu pod prawym przyciskiem (kopiuj, wklej).
			if (this.controls.size() > before && !(setting instanceof Setting.Bool bool && bool.lockReason() != null)) {
				this.controls.get(before).setting = setting;
			}
		}

		if (module == Modules.COMMAND_KEYS) {
			this.controls.add(new HeaderControl("Bindy"));
			this.controls.add(new NoteControl("Z / komenda, bez / czat"));
			for (Modules.CommandKeys.Bind bind : Modules.COMMAND_KEYS.binds) {
				BindControl control = new BindControl(bind);
				this.addRenderableWidget(control.field);
				this.controls.add(control);
			}

			this.controls.add(new ActionControl("+ Dodaj bind", () -> {
				Modules.COMMAND_KEYS.binds.add(new Modules.CommandKeys.Bind(-1, "/"));
				ConfigManager.save();
				this.rebuildPanel();
			}));
		} else if (module.settings.stream().allMatch(setting -> setting.hidden) && module != Modules.CROSSHAIR) {
			this.controls.add(new NoteControl("Ta funkcja nie ma dodatkowych ustawień."));
		}

		if (module == Modules.GUI_THEME) {
			this.controls.add(new ActionControl("Uruchom konfigurację od nowa", () -> {
				//? if <26.2 {
				this.minecraft.setScreen(new SetupScreen(this.parent));
				//?} else {
				/*this.minecraft.gui.setScreen(new SetupScreen(this.parent));
				*///?}
			}));
			this.controls.add(new ActionControl("Resetuj wszystkie ustawienia", this::resetAll));
		} else {
			this.controls.add(new ActionControl("Przywróć domyślne", () -> {
				module.reset();
				Notifications.push(module.name, "Przywrócono domyślne ustawienia", Theme.ACCENT);
				this.buildPanel(module);
			}));
		}

		int y = 0;
		for (Control control : this.controls) {
			control.y = y;
			y += control.outerHeight();
		}

		this.panelContentH = y;
	}

	/** Przebudowa strony po dodaniu/usunięciu wiersza, bez skakania na górę listy. */
	void rebuildPanel() {
		double scroll = this.panelScrollTarget;
		this.buildPanel(this.panelModule);
		this.panelScrollTarget = scroll;
		this.panelScroll.set((float) scroll);
	}

	void closePanel() {
		if (openModule != null) {
			this.pageAnim.set(0.0F);
		}

		openModule = null;
		this.dropdown = null;
		this.capturing = null;
		this.capturingBind = null;
	}

	/** Etykieta ustawienia; dla osi X/Y/Z ostatnia litera w kolorze osi. */
	static Component label(Setting<?> setting) {
		if (setting instanceof Setting.Num num && num.axis != 0 && !num.label.isEmpty()) {
			String prefix = Lang.t(num.label.substring(0, num.label.length() - 1));
			String letter = num.label.substring(num.label.length() - 1);
			return Component.literal(prefix).append(Component.literal(letter).withColor(Modules.COORDINATES.axisColor(num.axis) & 0xFFFFFF));
		}

		return Component.literal(Lang.t(setting.label));
	}

	// --- wejście ---

	// Każde zdarzenie wejścia idzie do właściwej obsługi, a potem historia porównuje ustawienia i zapisuje zmianę jako krok.
	// Przeciąganie suwaka liczy się jako jeden krok (zapis dopiero po puszczeniu myszy).

	<T> T recorded(T result) {
		if (this.draggingSlider == null && this.embedded == null) {
			this.history.capture();
		} else if (this.embedded != null) {
			// Osadzone strony (waypointy, party...) zmieniają swoje dane: nie są krokami historii menu.
			this.history.rebase();
		}

		return result;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		return this.recorded(this.mouseClicked0(click, doubled));
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		return this.recorded(this.mouseReleased0(click));
	}

	@Override
	public boolean charTyped(net.minecraft.client.input.CharacterEvent input) {
		return this.recorded(this.charTyped0(input));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		return this.recorded(this.mouseScrolled0(mouseX, mouseY, horizontalAmount, verticalAmount));
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		int shortcut = SettingsHistory.shortcut(input.key(), input.modifiers());
		if (shortcut != 0 && this.embedded == null && this.capturing == null && this.capturingBind == null && !this.capturingMenuKey) {
			this.contextMenu = null;
			this.dropdown = null;
			this.historyStep(shortcut == 1);
			return true;
		}

		return this.recorded(this.keyPressed0(input));
	}

	/** Cofa albo ponawia krok, odświeża kontrolki i zapisuje config. */
	void historyStep(boolean back) {
		String what = back ? this.history.undo() : this.history.redo();
		if (what == null) {
			Notifications.push(back ? "Cofnij" : "Ponów", back ? "Nie ma czego cofnąć" : "Nie ma czego ponowić", Theme.TEXT_3);
			return;
		}

		for (Control control : this.controls) {
			control.refresh();
		}

		ConfigManager.save();
		this.history.rebase();
		Notifications.push(back ? "Cofnij" : "Ponów", what, Theme.ACCENT);
	}

	/** Do testu: krok wstecz albo naprzód jak po Ctrl+Z / Ctrl+Y i zapis bieżących zmian do historii. */
	public void historyForTest(int action) {
		if (action == 0) {
			this.history.capture();
			this.history.seal();
		} else {
			this.historyStep(action == 1);
		}
	}

	void press(Object key) {
		this.held = key;
		this.presses.pulse(key);
	}

	void beginPress(GuiGraphics context, Object key, int x, int y, int w, int h) {
		Draw.beginPress(context, x, y, w, h, this.presses.get(key, key.equals(this.held)));
	}

	/** Mouse button in the numbers of the mod (0 left, 1 right, 2 middle) on every version of the game. */
	static int button(MouseButtonEvent click) {
		//? if <26.3 {
		return click.button();
		//?} else {
		/*return ModuleKeys.button(click.button());
		*///?}
	}

	/** Clicks handled by the widgets of the screen (search box and text settings). */
	boolean clickWidgets(MouseButtonEvent click, boolean doubled) {
		return super.mouseClicked(click, doubled);
	}

	boolean typeInWidgets(KeyEvent input) {
		return super.keyPressed(input);
	}

	/** Grabs the scrollbar of the visible page. */
	boolean grabBars(double mx, double my) {
		boolean panelShown = this.panel.get() > 0.5F && this.panelOpen();
		return panelShown ? this.grabBar(mx, my, BAR_PANEL) : this.grabBar(mx, my, BAR_CARDS);
	}

	/** Whatever waits for a click first: open menus and lists, scrollbars, a setting waiting for its key. */
	boolean clickModal(double mx, double my, int button) {
		if (this.contextMenu != null) {
			// Pierwszy klik należy do menu: wybiera pozycję albo tylko zamyka menu.
			if (this.contextMenu.click(mx, my)) {
				Ui.click();
			}

			this.contextMenu = null;
			return true;
		}

		int quickIndex = button == 0 && this.dropdown == null ? this.quickAt(mx, my) : -1;
		if (quickIndex >= 0) {
			this.press("quick" + quickIndex);
			this.capturingMenuKey = false;
			this.closeEmbedded();
			this.buildPanel(this.quick.get(quickIndex));
			Ui.click();
			return true;
		}

		if (this.dropdown != null) {
			if (!this.dropdown.clickList(mx, my)) {
				this.dropdown = null;
			}

			return true;
		}

		// Paski przewijania: chwyć i przeciągnij (dla myszy bez kółka), klik obok uchwytu przeskakuje w to miejsce.
		if (button == 0 && this.grabBars(mx, my)) {
			return true;
		}

		// Podczas czekania na klawisz: środkowy i boczne przyciski myszy (od 2 w górę) się przypisują,
		// lewy i prawy anulują (przypisanie ich do skrótu blokowałoby atak i używanie).
		int mouseCode = button >= 2 ? ModuleKeys.MOUSE + button : -1;
		if (this.capturing != null) {
			if (mouseCode >= 0) {
				this.capturing.assign(mouseCode);
				ConfigManager.save();
				Notifications.push(this.panelModule.name, Lang.t("Skrót: ") + this.capturing.current(), Theme.ACCENT);
			}

			this.capturing = null;
			return true;
		}

		if (this.capturingMenuKey) {
			this.capturingMenuKey = false;
			if (mouseCode >= 0) {
				ModuleKeys.setMenuKey(mouseCode);
				Notifications.push("Menu Kerf Client", Lang.t("Klawisz: ") + ModuleKeys.menuKeyName(), Theme.ACCENT);
			}

			return true;
		}

		if (this.capturingBind != null) {
			if (mouseCode >= 0) {
				this.capturingBind.bind.key = mouseCode;
				ConfigManager.save();
			}

			this.capturingBind = null;
			return true;
		}

		return false;
	}

	boolean mouseClicked0(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		int button = button(click);
		if (this.clickModal(mx, my, button)) {
			return true;
		}

		if (inside(mx, my, this.closeX(), this.wy + 7, 16, 16)) {
			this.onClose();
			return true;
		}

		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		int page = button == 0 && this.embedded == null && !this.panelOpen() ? this.foundAt(mx, my) : -1;
		int entry = page >= 0 ? this.found.get(page) : this.sideAt(mx, my);
		if (entry >= 0) {
			this.press((page >= 0 ? "found" : "side") + entry);
			Ui.click();
			SideEntry chosen = this.side.get(entry);
			if (chosen.action != null) {
				if (chosen.page != null) {
					this.closePanel();
				}

				chosen.action.run();
			} else {
				category = chosen.category;
				this.closeEmbedded();
				this.closePanel();
				this.pageAnim.set(0.0F);
				this.search.setValue("");
				this.cardScrollTarget = 0.0;
				this.refresh();
			}

			return true;
		}

		if (this.embedded != null) {
			if (inside(mx, my, this.contentX + 8, this.wy + 8, 14, 14)) {
				Ui.click();
				this.closeEmbedded();
				return true;
			}

			return this.insideEmbed(mx, my) && this.embedded.mouseClicked(this.toEmbedded(click), doubled);
		}

		if (this.panel.get() > 0.05F && this.panelOpen()) {
			if (inside(mx, my, this.contentX + 8, this.wy + 8, 14, 14)) {
				Ui.click();
				this.closePanel();
			} else if (inside(mx, my, this.panelX(), this.rowsTop(), this.panelW(), this.rowsBottom() - this.rowsTop())) {
				this.clickPanel(mx, my, button);
			}

			return true;
		}

		int chip = button == 0 ? this.chipAt(mx, my) : -1;
		if (chip >= 0) {
			this.press("chip" + chip);
			Ui.click();
			switch (chip) {
				case 0 -> {
					favoritesOnly = false;
					enabledOnly = false;
				}
				case 1 -> favoritesOnly = !favoritesOnly;
				case 2 -> enabledOnly = !enabledOnly;
				default -> sortMode = (sortMode + 1) % 3;
			}

			this.cardScrollTarget = 0.0;
			this.refresh();
			return true;
		}

		for (int view = 0; view < 2; view++) {
			if (button == 0 && inside(mx, my, this.viewX(view), this.chipY(), 16, CHIP_H)) {
				this.press("view" + view);
				Ui.click();
				Modules.GUI_THEME.cardStyle.set(view);
				ConfigManager.save();
				this.cardScrollTarget = 0.0;
				return true;
			}
		}

		Module module = this.cardAt(mx, my);
		if (module != null) {
			this.press(module);
			if (module instanceof GroupModule group && button == 0 && !this.onCardSwitch(module, mx, my)) {
				if (!expanded.remove(group)) {
					expanded.add(group);
				}

				this.refresh();
			} else if (button == 0 && !(module instanceof GroupModule) && this.onCardStar(module, mx, my)) {
				Modules.GUI_THEME.toggleFavorite(module);
				this.refresh();
			} else if (button == 1 || button == 0 && this.onCardSwitch(module, mx, my)) {
				// Prawy przycisk włącza/wyłącza z każdego miejsca kafelka, jak w OneClient.
				module.toggle();
			} else {
				this.buildPanel(module);
			}

			Ui.click();
			return true;
		}

		return false;
	}

	/** Skopiowana wartość ustawienia (menu pod prawym przyciskiem); wkleić można tylko do ustawienia tego samego typu. */
	static com.google.gson.JsonElement copiedValue;
	static Class<?> copiedType;
	pl.kerf.libs.gui.ContextMenu contextMenu;

	void resetSetting(Control control) {
		control.setting.reset();
		control.refresh();
		ConfigManager.save();
	}

	void openSettingMenu(Control control, int mx, int my) {
		Setting<?> setting = control.setting;
		boolean canPaste = copiedValue != null && copiedType == setting.getClass();
		this.contextMenu = pl.kerf.libs.gui.ContextMenu.open(this.font, mx, my, this.width, this.height, java.util.List.of(
			new pl.kerf.libs.gui.ContextMenu.Entry("Przywróć domyślną wartość", () -> this.resetSetting(control), !setting.isDefault()),
			pl.kerf.libs.gui.ContextMenu.Entry.of("Kopiuj wartość", () -> {
				copiedValue = setting.write();
				copiedType = setting.getClass();
				this.minecraft.keyboardHandler.setClipboard(copiedValue.toString());
			}),
			new pl.kerf.libs.gui.ContextMenu.Entry("Wklej wartość", () -> {
				setting.read(copiedValue);
				control.refresh();
				ConfigManager.save();
			}, canPaste)));
		Ui.click();
	}

	void clickPanel(double mx, double my, int button) {
		int px = this.panelX();
		int w = this.panelW();
		int base = this.rowsTop() - Math.round(this.panelScroll.get());
		for (Control control : this.controls) {
			int cy = base + control.y;
			if (inside(mx, my, px, cy, w, control.outerHeight())) {
				int pad = control.card() ? CARD_PAD : 0;
				if (button == 0 && control.resettable() && inside(mx, my, control.resetX(px + pad, w - 2 * pad), cy + pad + 3, 13, 13)) {
					this.resetSetting(control);
					Ui.click();
					return;
				}

				if (button == 1 && control.setting != null) {
					this.openSettingMenu(control, (int) mx, (int) my);
					return;
				}

				if (control.sinks()) {
					this.press(control);
				}

				control.click(mx, my, button, px + pad, cy + pad, w - 2 * pad);
				return;
			}
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.embedded != null) {
			return this.embedded.mouseDragged(this.toEmbedded(click), offsetX, offsetY);
		}

		if (this.draggingSlider != null) {
			this.draggingSlider.drag(click.x());
			return true;
		}

		if (this.draggingBar != 0) {
			this.dragBar(click.y());
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	boolean mouseReleased0(MouseButtonEvent click) {
		this.held = null;
		this.draggingSlider = null;
		this.draggingBar = 0;
		if (this.embedded != null) {
			return this.embedded.mouseReleased(this.toEmbedded(click));
		}

		return super.mouseReleased(click);
	}

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		if (this.embedded != null) {
			this.embedded.mouseMoved(mouseX - this.embedX(), mouseY - this.embedY());
		}

		super.mouseMoved(mouseX, mouseY);
	}

	boolean charTyped0(net.minecraft.client.input.CharacterEvent input) {
		if (this.embedded != null) {
			return this.embedded.charTyped(input);
		}

		return super.charTyped(input);
	}

	@Override
	public boolean keyReleased(KeyEvent input) {
		if (this.embedded != null) {
			return this.embedded.keyReleased(input);
		}

		return super.keyReleased(input);
	}

	@Override
	public void tick() {
		super.tick();
		if (Modules.GUI_THEME.menu.get() != this.menuAtOpen) {
			this.removed();
			//? if <26.2 {
			this.minecraft.setScreen(PanelScreen.open(this.parent));
			//?} else {
			/*this.minecraft.gui.setScreen(PanelScreen.open(this.parent));
			*///?}
			return;
		}

		if (this.embedded != null) {
			this.embedded.tick();
		}
	}

	@Override
	public void removed() {
		super.removed();
		if (this.embedded != null) {
			this.embedded.removed();
		}
	}

	// --- paski przewijania ---

	/** Geometria paska: x, góra, dół, wysokość treści (dla listy modułów albo strony modułu). */
	int[] bar(int which) {
		return which == BAR_PANEL
			? new int[] {this.contentX + this.contentW - 6, this.rowsTop(), this.rowsBottom(), this.panelContentH}
			: new int[] {this.contentX + this.contentW - 6, this.cardsTop(), this.cardsBottom(), this.cardsContentH()};
	}

	boolean grabBar(double mx, double my, int which) {
		int[] bar = this.bar(which);
		int view = bar[2] - bar[1];
		if (bar[3] <= view || mx < bar[0] - 3 || mx >= bar[0] + 6 || my < bar[1] || my >= bar[2]) {
			return false;
		}

		int barH = barHeight(view, bar[3]);
		double scroll = which == BAR_PANEL ? this.panelScrollTarget : this.cardScrollTarget;
		double barY = bar[1] + (view - barH) * scroll / (bar[3] - view);
		// Chwycony uchwyt jedzie za kursorem z tym samym odstępem; klik w tor centruje uchwyt pod kursorem.
		this.barGrab = my >= barY && my < barY + barH ? my - barY : barH / 2.0;
		this.draggingBar = which;
		this.dragBar(my);
		return true;
	}

	void dragBar(double my) {
		int[] bar = this.bar(this.draggingBar);
		int view = bar[2] - bar[1];
		int barH = barHeight(view, bar[3]);
		double fraction = Math.max(0.0, Math.min(1.0, (my - this.barGrab - bar[1]) / Math.max(1, view - barH)));
		double target = fraction * Math.max(0, bar[3] - view);
		// Bez animacji: uchwyt ma być dokładnie pod kursorem.
		if (this.draggingBar == BAR_PANEL) {
			this.panelScrollTarget = target;
			this.panelScroll.set((float) target);
		} else {
			this.cardScrollTarget = target;
			this.cardScroll.set((float) target);
		}
	}

	static int barHeight(int view, int content) {
		return Math.max(14, view * view / content);
	}

	/** Do testu: pasek listy modułów (x, góra, dół) i obecne przewinięcie w pikselach GUI. */
	public double[] cardScrollbarForTest() {
		int[] bar = this.bar(BAR_CARDS);
		return new double[] {bar[0], bar[1], bar[2], this.cardScrollTarget};
	}

	boolean mouseScrolled0(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.embedded != null) {
			return this.embedded.mouseScrolled(mouseX - this.embedX(), mouseY - this.embedY(), horizontalAmount, verticalAmount);
		}

		if (this.dropdown != null) {
			return true;
		}

		if (this.panel.get() > 0.5F && this.panelOpen() && this.insideContent(mouseX, mouseY)) {
			int max = Math.max(0, this.panelContentH - (this.rowsBottom() - this.rowsTop()));
			this.panelScrollTarget = Math.max(0.0, Math.min(max, this.panelScrollTarget - verticalAmount * (ROW + 8)));
			return true;
		}

		if (this.insideContent(mouseX, mouseY)) {
			int max = Math.max(0, this.cardsContentH() - (this.cardsBottom() - this.cardsTop()));
			this.cardScrollTarget = Math.max(0.0, Math.min(max, this.cardScrollTarget - verticalAmount * (this.cardH() + GRID_GAP) / 2.0));
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	boolean keyPressed0(KeyEvent input) {
		if (this.contextMenu != null) {
			// Każdy klawisz zamyka menu pod prawym przyciskiem; Esc nie zamyka przy tym całego okna.
			this.contextMenu = null;
			return true;
		}

		if (this.capturing != null) {
			Module module = this.panelModule;
			//? if <26.3 {
			if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
			//?} else {
			/*if (input.key() == InputConstants.KEY_ESCAPE) {
			*///?}
				this.capturing = null;
			} else {
				//? if <26.3 {
				boolean clear = input.key() == GLFW.GLFW_KEY_BACKSPACE || input.key() == GLFW.GLFW_KEY_DELETE;
				//?} else {
				/*boolean clear = input.key() == InputConstants.KEY_BACKSPACE || input.key() == InputConstants.KEY_DELETE;
				*///?}
				KeybindControl captured = this.capturing;
				captured.assign(clear ? -1 : input.key());
				this.capturing = null;
				ConfigManager.save();
				Notifications.push(module.name, clear ? "Skrót usunięty" : Lang.t("Skrót: ") + captured.current(), Theme.ACCENT);
			}

			return true;
		}

		if (this.capturingBind != null) {
			Modules.CommandKeys.Bind bind = this.capturingBind.bind;
			this.capturingBind = null;
			//? if <26.3 {
			if (input.key() != GLFW.GLFW_KEY_ESCAPE) {
				boolean clear = input.key() == GLFW.GLFW_KEY_BACKSPACE || input.key() == GLFW.GLFW_KEY_DELETE;
			//?} else {
			/*if (input.key() != InputConstants.KEY_ESCAPE) {
				boolean clear = input.key() == InputConstants.KEY_BACKSPACE || input.key() == InputConstants.KEY_DELETE;
			*///?}
				bind.key = clear ? -1 : input.key();
				ConfigManager.save();
			}

			return true;
		}

		if (this.capturingMenuKey) {
			this.capturingMenuKey = false;
			//? if <26.3 {
			if (input.key() != GLFW.GLFW_KEY_ESCAPE) {
				boolean clear = input.key() == GLFW.GLFW_KEY_BACKSPACE || input.key() == GLFW.GLFW_KEY_DELETE;
			//?} else {
			/*if (input.key() != InputConstants.KEY_ESCAPE) {
				boolean clear = input.key() == InputConstants.KEY_BACKSPACE || input.key() == InputConstants.KEY_DELETE;
			*///?}
				ModuleKeys.setMenuKey(clear ? -1 : input.key());
				Notifications.push("Menu Kerf Client", clear ? "Klawisz usunięty (zostaje Mod Menu)" : Lang.t("Klawisz: ") + ModuleKeys.menuKeyName(), Theme.ACCENT);
			}

			return true;
		}

		// Osadzona strona dostaje klawisze (pola tekstowe, Esc zamyka ją przez Ui.back).
		if (this.embedded != null) {
			return this.embedded.keyPressed(input);
		}

		return this.navigate(input);
	}

	/** Keys left for the window itself, after everything that captures them. */
	boolean navigate(KeyEvent input) {
		//? if <26.3 {
		if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
		//?} else {
		/*if (input.key() == InputConstants.KEY_ESCAPE) {
		*///?}
			if (this.dropdown != null) {
				this.dropdown = null;
				return true;
			}

			if (this.panelOpen() && this.getFocused() != this.search) {
				this.closePanel();
				return true;
			}
		}

		return super.keyPressed(input);
	}

	// --- rysowanie ---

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
		context.fill(0, 0, this.width, this.height, 0x18000000);
	}

	// --- pasek szybkiego wyboru ---

	int quickX() {
		return this.wx - QUICK_GAP - QUICK_W;
	}

	/** Ile przycisków mieści się obok okna (reszta po prostu się nie pokazuje). */
	int quickShown() {
		return Math.min(this.quick.size(), Math.max(0, (this.wh - 8) / QUICK_ITEM));
	}

	int quickAt(double mx, double my) {
		for (int i = 0; i < this.quickShown(); i++) {
			if (inside(mx, my, this.quickX() + 2, this.wy + 4 + i * QUICK_ITEM, QUICK_W - 4, QUICK_ITEM - 2)) {
				return i;
			}
		}

		return -1;
	}

	void renderQuick(GuiGraphics context, int mouseX, int mouseY) {
		int shown = this.quickShown();
		if (shown == 0) {
			return;
		}

		int x = this.quickX();
		int h = shown * QUICK_ITEM + 6;
		Draw.shadow(context, x, this.wy, QUICK_W, h, 6, 4);
		Draw.card(context, x, this.wy, QUICK_W, h, 6, Theme.BASE, Theme.BORDER);
		int hovered = this.quickAt(mouseX, mouseY);
		for (int i = 0; i < shown; i++) {
			Module module = this.quick.get(i);
			int y = this.wy + 4 + i * QUICK_ITEM;
			boolean active = this.panelOpen() && this.panelModule == module && this.embedded == null;
			float hover = this.quickHover.computeIfAbsent(module, m -> new Anim(0.0F, 18.0F)).to(hovered == i);
			this.beginPress(context, "quick" + i, x + 2, y, QUICK_W - 4, QUICK_ITEM - 2);
			if (active) {
				Draw.roundExact(context, x + 2, y, QUICK_W - 4, QUICK_ITEM - 2, 4, Theme.ACCENT);
			} else if (hover > 0.01F) {
				Draw.roundExact(context, x + 2, y, QUICK_W - 4, QUICK_ITEM - 2, 4, Theme.alpha(Theme.SURFACE_HOVER, Math.round((Theme.SURFACE_HOVER >>> 24) * hover)));
			}

			int color = active ? 0xFFFFFFFF : Theme.mix(Categories.iconColor(module, module.on() ? 1.0F : 0.0F), Theme.TEXT, hover * 0.5F);
			ModuleIcons.draw(context, module, x + (QUICK_W - 16) / 2, y + (QUICK_ITEM - 2 - 16) / 2, color);
			Draw.endPress(context);
			if (hovered == i) {
				Tip.offer(module.name);
			}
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
		Anim.frame();
		if (!this.prepare(mouseX, mouseY)) {
			return;
		}

		this.paint(context, mouseX, mouseY, deltaTicks);
	}

	/** Moves the animations and rebuilds the window when needed; false = another screen has just been opened, draw nothing. */
	boolean prepare(int mouseX, int mouseY) {
		// Motyw "Panel" ma własny ekran; klasyczne okno zostaje tylko jako edytor otwarty z niego (np. bindy).
		if (Modules.GUI_THEME.classic() && Modules.GUI_THEME.theme.get() == PanelScreen.THEME && !(this.parent instanceof PanelScreen)) {
			//? if <26.2 {
			this.minecraft.setScreen(new PanelScreen(this.parent));
			//?} else {
			/*this.minecraft.gui.setScreen(new PanelScreen(this.parent));
			*///?}
			return false;
		}

		this.cardScroll.to((float) this.cardScrollTarget);
		this.panelScroll.to((float) this.panelScrollTarget);
		this.panel.to(this.panelOpen());

		if (Modules.GUI_THEME.language.get() != this.languageSetting || Modules.GUI_THEME.menuScale.get() != this.scaleSetting) {
			// Nowa skala menu zmienia wirtualne wymiary ekranu (MenuScale): pełne przeliczenie jak przy zmianie okna.
			com.mojang.blaze3d.platform.Window window = this.minecraft.getWindow();
			this.resize(window.getGuiScaledWidth(), window.getGuiScaledHeight());
			return false;
		}

		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.hoveredCard = this.dropdown == null ? this.cardAt(mouseX, mouseY) : null;
		return true;
	}

	void paint(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {

		// Otwarcie: okno rośnie z 94% do 100% wokół środka, a pod koniec ściemnienie znika (fade).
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

		// Okno: jedno kryjące tło; górny pasek oddzielony linią od treści.
		Draw.shadow(context, this.wx, this.wy, this.ww, this.wh, 8, 6);
		Draw.card(context, this.wx, this.wy, this.ww, this.wh, 8, Theme.BASE, Theme.BORDER);
		// Scissor nie skaluje się z animacją otwarcia, więc kwadraty pojawiają się dopiero po niej.
		if (!opening) {
			Draw.backdrop(context, this.wx, this.wy, this.ww, this.wh, Theme.ACCENT);
		}

		this.renderQuick(context, mouseX, mouseY);

		this.renderTop(context, mouseX, mouseY);
		boolean page = this.embedded == null && this.panel.get() > 0.5F && this.panelModule != null;
		pl.kerf.project.render.Compat.visible(this.search, this.embedded == null && (!this.panelOpen() || this.titleFits()));
		// Zmiana strony: treść wjeżdża z 10 px niżej, a tło okna nad nią znika (jak w OneClient).
		float t = Anim.ease(this.pageAnim.to(1.0F));
		context.pose().pushMatrix();
		context.pose().translate(0.0F, Math.round((1.0F - t) * 10.0F));
		if (this.embedded != null) {
			this.renderEmbedded(context, mouseX, mouseY, deltaTicks);
		} else if (page) {
			this.renderPage(context, mouseX, mouseY);
		} else {
			this.renderGrid(context, mouseX, mouseY);
		}

		context.pose().popMatrix();
		if (t < 0.99F) {
			int fade = Math.round((Theme.BASE >>> 24) * (1.0F - t));
			context.fill(this.contentX + 1, this.wy + TOP_H + 1, this.contentX + this.contentW - 1, this.wy + this.wh - 1, Theme.alpha(Theme.BASE, fade));
		}

		this.renderClose(context, mouseX, mouseY);
		this.layoutPanelWidgets();

		this.paintWidgets(context, mouseX, mouseY, deltaTicks);
		if (this.dropdown != null) {
			this.dropdown.renderList(context, mouseX, mouseY);
		}

		if (this.contextMenu != null) {
			this.contextMenu.render(context, this.font, mouseX, mouseY);
		}

		if (opening) {
			Draw.round(context, this.wx, this.wy, this.ww, this.wh, 8, Theme.alpha(0xFF000000, Math.round(0x70 * (1.0F - opened))));
			context.pose().popMatrix();
		}

		Tip.render(context, mouseX, mouseY);
	}

	void paintWidgets(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
	}

	static String iconName(Draw.Icon icon) {
		return switch (icon) {
			case ALL -> "tab_all";
			case HUD -> "tab_hud";
			case COMBAT -> "tab_combat";
			case VISUALS -> "tab_visuals";
			case ITEMS -> "tab_items";
			case MISC -> "tab_misc";
			case SHARE -> "tool_party";
			case LAYOUT -> "tool_hud_editor";
			case PROFILE -> "tool_profiles";
			case PIN -> "waypoints";
			case PACKS -> "tool_packs";
			case GALLERY -> "tool_gallery";
			default -> "tool_settings";
		};
	}

	static String iconName(SideEntry entry) {
		return entry.page == FriendsScreen.class ? "tool_friends" : iconName(entry.icon);
	}

	/** Górny pasek: logo i licznik (lub strona modułu), narzędzia po prawej oraz zakładki kategorii z suwakiem pod aktywną. */
	void renderTop(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		boolean pageOpen = this.embedded != null || this.panelOpen() && this.panel.get() > 0.5F;
		if (!pageOpen) {
			// Logo moda: planeta z pierścieniem w kolorze akcentu, zamiast napisu.
			ModuleIcons.logo(context, this.contentX + 12, this.wy + 3, Theme.ACCENT);
			int logoW = 24;

			int active = 0;
			int total = 0;
			for (Module module : Modules.ALL) {
				if (module != Modules.GUI_THEME && module != Modules.PARTY_VOTE) {
					total++;
					active += module.on() ? 1 : 0;
				}
			}

			String count = active + "/" + total;
			int countX = this.contentX + 12 + logoW + 8;
			if (countX + font.width(count) + 8 < this.searchX() - 6) {
				Draw.roundExact(context, countX, this.wy + 9, font.width(count) + 8, 12, 4, Theme.SURFACE_2);
				Draw.text(context, font, count, countX + 4, this.wy + 11, Theme.TEXT_3);
				if (inside(mouseX, mouseY, countX, this.wy + 9, font.width(count) + 8, 12)) {
					Tip.offer(Lang.t("Aktywne funkcje"));
				}
			}
		}

		boolean searching = !query.isBlank();
		int hovered = this.sideAt(mouseX, mouseY);
		for (int i = 0; i < this.side.size(); i++) {
			SideEntry entry = this.side.get(i);
			if (entry.action == null) {
				continue;
			}

			int[] r = this.toolRect(i);
			boolean active = this.embedded != null ? entry.page == this.embedded.getClass()
				: entry.icon == Draw.Icon.GEAR && this.panelModule == Modules.GUI_THEME && this.panelOpen();
			float hover = this.toolHover.computeIfAbsent(i, k -> new Anim(0.0F, 18.0F)).to(hovered == i);
			this.beginPress(context, "side" + i, r[0], r[1], r[2], r[3]);
			if (hover > 0.01F) {
				Draw.roundExact(context, r[0], r[1], r[2], r[3], 4, Theme.alpha(Theme.SURFACE_HOVER, Math.round((Theme.SURFACE_HOVER >>> 24) * hover)));
			}

			int color = active ? 0xFFFFFFFF : Theme.mix(Theme.TEXT_3, Theme.TEXT, hover);
			ModuleIcons.draw(context, iconName(entry), r[0], r[1], color);
			Draw.endPress(context);
			if (hovered == i) {
				Tip.offer(entry.label);
			}
		}

		int waiting = Modules.PARTY.friends().waiting();
		for (int i = 0; i < this.side.size() && waiting > 0; i++) {
			if (this.side.get(i).page == FriendsScreen.class) {
				int[] r = this.toolRect(i);
				String count = waiting > 9 ? "9+" : Integer.toString(waiting);
				int w = font.width(count) + 4;
				int x = r[0] + r[2] + 2 - w;
				Draw.roundExact(context, x, r[1] - 4, w, 10, 3, Theme.ACCENT);
				Draw.text(context, font, count, x + 2, r[1] - 3, Theme.ON_ACCENT);
			}
		}

		// Zakładki: pigułka z miękkim tłem, pod aktywną przesuwa się podkreślenie w kolorze akcentu.
		int lastTab = -1;
		int firstTab = -1;
		for (int i = 0; i < this.side.size(); i++) {
			if (this.side.get(i).action == null) {
				firstTab = firstTab < 0 ? i : firstTab;
				lastTab = i;
			}
		}

		if (firstTab < 0) {
			return;
		}

		int[] first = this.tabRect(firstTab);
		int[] last = this.tabRect(lastTab);
		Draw.roundExact(context, first[0] - 3, first[1] - 2, last[0] + last[2] - first[0] + 6, TAB_H + 4, 6, Theme.INSET);
		Draw.outlineExact(context, first[0] - 3, first[1] - 2, last[0] + last[2] - first[0] + 6, TAB_H + 4, 6, Theme.BORDER);
		int activeTab = -1;
		for (int i = 0; i < this.side.size(); i++) {
			SideEntry entry = this.side.get(i);
			if (entry.action == null && entry.category == category) {
				activeTab = i;
			}
		}

		if (activeTab >= 0) {
			int[] a = this.tabRect(activeTab);
			if (this.tabX.get() < 0.0F) {
				this.tabX.set(a[0]);
				this.tabW.set(a[2]);
			}

			int ax = Math.round(this.tabX.to(a[0]));
			int aw = Math.round(this.tabW.to(a[2]));
			int tint = searching ? Theme.SURFACE_3 : Theme.alpha(Theme.ACCENT, 0x40);
			Draw.roundExact(context, ax, a[1], aw, TAB_H, 4, tint);
		}

		for (int i = 0; i < this.side.size(); i++) {
			SideEntry entry = this.side.get(i);
			if (entry.action != null) {
				continue;
			}

			int[] r = this.tabRect(i);
			boolean active = i == activeTab && !searching;
			float hover = this.tabHover.computeIfAbsent(i, k -> new Anim(0.0F, 18.0F)).to(hovered == i);
			this.beginPress(context, "side" + i, r[0], r[1], r[2], TAB_H);
			if (!active && hover > 0.01F) {
				Draw.roundExact(context, r[0], r[1], r[2], TAB_H, 4, Theme.alpha(Theme.SURFACE_HOVER, Math.round((Theme.SURFACE_HOVER >>> 24) * hover)));
			}

			int textY = r[1] + (TAB_H - 8) / 2;
			int tint = entry.category != null ? Categories.color(entry.category) : Theme.TEXT_2;
			ModuleIcons.draw(context, iconName(entry), r[0] + (r[2] - 16) / 2, r[1], active ? 0xFFFFFFFF : Theme.mix(tint, Theme.TEXT, hover));
			Draw.endPress(context);
			if (hovered == i) {
				Tip.offer(entry.label);
			}
		}
	}

	/** Strona z innym ekranem (party, waypointy...): wstecz i tytuł u góry, ekran pod spodem w swoim prostokącie. */
	void renderEmbedded(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		Font font = this.font;
		boolean backHover = inside(mouseX, mouseY, this.contentX + 8, this.wy + 8, 14, 14);
		if (backHover) {
			Draw.roundExact(context, this.contentX + 8, this.wy + 8, 14, 14, 4, Theme.SURFACE_HOVER);
		}

		Draw.icon(context, Draw.Icon.BACK, this.contentX + 11, this.wy + 11, backHover ? Theme.TEXT : Theme.TEXT_3);
		Draw.text(context, font, Draw.fit(font, this.embedded.getTitle().getString(), this.contentW - 60), this.contentX + 28, this.wy + 11, Theme.TEXT);
		context.fill(this.contentX + 1, this.wy + TOP_H, this.contentX + this.contentW - 1, this.wy + TOP_H + 1, Theme.DIVIDER);
		this.paintEmbedded(context, mouseX, mouseY, deltaTicks);
	}

	void paintEmbedded(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		int ex = this.embedX();
		int ey = this.embedY();
		context.enableScissor(ex + 1, ey, ex + this.embedW() - 1, ey + this.embedH());
		context.pose().pushMatrix();
		context.pose().translate(ex, ey);
		// Panele strony (bez vanillowego tła ekranu) jako karty w stylu menu.
		Ui.childBackground = true;
		try {
			//? if <26.1.2 {
			this.embedded.renderBackground(context, mouseX - ex, mouseY - ey, deltaTicks);
			//?} else if <26.4 {
			/*this.embedded.extractBackground(context, mouseX - ex, mouseY - ey, deltaTicks);
			*///?} else {
			/*this.embeddedExtract(context, true);
			*///?}
		} finally {
			Ui.childBackground = false;
		}

		//? if <26.1.2 {
		this.embedded.render(context, mouseX - ex, mouseY - ey, deltaTicks);
		//?} else if <26.4 {
		/*this.embedded.extractRenderState(context, mouseX - ex, mouseY - ey, deltaTicks);
		*///?} else {
		/*this.embeddedExtract(context, false);
		*///?}
		context.pose().popMatrix();
		context.disableScissor();
	}

	void renderClose(GuiGraphics context, int mouseX, int mouseY) {
		int cx = this.closeX();
		boolean hover = inside(mouseX, mouseY, cx, this.wy + 7, 16, 16);
		if (hover) {
			Draw.roundExact(context, cx, this.wy + 7, 16, 16, 4, Theme.SURFACE_HOVER);
		}

		Draw.icon(context, Draw.Icon.CLOSE, cx + 4, this.wy + 11, hover ? Theme.TEXT : Theme.TEXT_3);
	}

	/** Lista modułów: tytuł i wyszukiwarka u góry, pod nimi pigułki filtrów i przełącznik widoku, niżej kafelki. */
	void renderGrid(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		this.drawSearch(context);
		context.fill(this.contentX + 1, this.wy + TOP_H, this.contentX + this.contentW - 1, this.wy + TOP_H + 1, Theme.DIVIDER);

		// Pigułki filtrów i sortowania.
		for (int i = 0; i < this.chipCount(); i++) {
			int x = this.chipX(i);
			int w = this.chipW(i);
			boolean active = this.chipActive(i);
			float hover = this.hovers.get("chip" + i, inside(mouseX, mouseY, x, this.chipY(), w, CHIP_H));
			this.beginPress(context, "chip" + i, x, this.chipY(), w, CHIP_H);
			Draw.roundExact(context, x, this.chipY(), w, CHIP_H, 4, active ? Theme.ACCENT : Theme.mix(Theme.SURFACE_2, Theme.SURFACE_HOVER, hover));
			String label = i < CHIPS.length ? Lang.t(CHIPS[i]) : sortLabel();
			int lx = x + 6;
			if (i == 1) {
				StarIcon.draw(context, lx, this.chipY() + 3, favoritesOnly, active ? 0xFFFFFFFF : 0xFFFFD25E);
				lx += 10;
			}

			Draw.text(context, font, label, lx, this.chipY() + 3, active ? 0xFFFFFFFF : Theme.mix(Theme.TEXT_2, Theme.TEXT, hover));
			Draw.endPress(context);
		}

		// Widok: siatka albo lista.
		for (int view = 0; view < 2; view++) {
			int vx = this.viewX(view);
			boolean active = this.listView() == (view == 1);
			boolean hover = inside(mouseX, mouseY, vx, this.chipY(), 16, CHIP_H);
			float glow = this.hovers.get("view" + view, hover);
			this.beginPress(context, "view" + view, vx, this.chipY(), 16, CHIP_H);
			Draw.roundExact(context, vx, this.chipY(), 16, CHIP_H, 4, active ? Theme.SURFACE_3 : Theme.alpha(Theme.SURFACE_2, Math.round((Theme.SURFACE_2 >>> 24) * glow)));
			int color = active ? Theme.TEXT : Theme.mix(Theme.TEXT_3, Theme.TEXT, glow);
			if (view == 0) {
				for (int cell = 0; cell < 4; cell++) {
					int cx = vx + 4 + cell % 2 * 5;
					int cy = this.chipY() + 3 + cell / 2 * 5;
					context.fill(cx, cy, cx + 3, cy + 3, color);
				}
			} else {
				for (int line = 0; line < 3; line++) {
					context.fill(vx + 4, this.chipY() + 3 + line * 3, vx + 12, this.chipY() + 4 + line * 3, color);
				}
			}

			Draw.endPress(context);
			if (hover) {
				Tip.offer(Lang.t(view == 0 ? "Widok: siatka" : "Widok: lista"));
			}
		}

		int overPage = this.foundAt(mouseX, mouseY);
		for (int i = 0; i < this.found.size(); i++) {
			SideEntry entry = this.side.get(this.found.get(i));
			int[] r = this.foundRect(i);
			String key = "found" + this.found.get(i);
			float hover = this.hovers.get(key, overPage == i);
			this.beginPress(context, key, r[0], r[1], r[2], r[3]);
			Draw.roundExact(context, r[0], r[1], r[2], r[3], 5, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
			Draw.outlineExact(context, r[0], r[1], r[2], r[3], 5, Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hover));
			ModuleIcons.draw(context, iconName(entry), r[0] + 5, r[1] + 2, Theme.TEXT);
			Draw.text(context, font, entry.label, r[0] + 25, r[1] + 6, Theme.TEXT);
			Draw.endPress(context);
		}

		if (this.visible.isEmpty()) {
			if (!this.found.isEmpty()) {
				return;
			}

			String empty = !query.isBlank() ? Lang.t("Nic nie pasuje do \"") + query.trim() + "\"" : Lang.t("Brak funkcji w tym widoku.");
			empty = Draw.fit(font, empty, this.contentW - 20);
			Draw.text(context, font, empty, this.contentX + (this.contentW - font.width(empty)) / 2, this.cardsTop() + 24, Theme.TEXT_3);
			return;
		}

		int w = this.cardW();
		context.enableScissor(this.contentX + 1, this.cardsTop() - 2, this.contentX + this.contentW - 1, this.cardsBottom());
		for (int i = 0; i < this.visible.size(); i++) {
			Module module = this.visible.get(i);
			int x = this.cardX(i);
			int y = this.cardY(i);
			if (y + this.cardH() < this.cardsTop() - 2 || y > this.cardsBottom()) {
				continue;
			}

			this.beginPress(context, module, x, y, w, this.cardH());
			if (this.listView()) {
				this.renderRow(context, module, x, y, w, module == this.hoveredCard);
			} else {
				this.renderTile(context, module, x, y, w, module == this.hoveredCard);
			}

			Draw.endPress(context);
		}

		context.disableScissor();
		this.renderScrollbar(context, this.contentX + this.contentW - 6, this.cardsTop(), this.cardsBottom(), this.cardsContentH(), this.cardScroll.get());
	}

	/** Wyszukiwarka w górnym pasku: ciemne pole z lupą, ramka w kolorze akcentu po kliknięciu (jak w OneClient). */
	void drawSearch(GuiGraphics context) {
		int sx = this.searchX();
		boolean focused = this.getFocused() == this.search;
		Draw.roundExact(context, sx, this.wy + 7, this.searchW(), 16, 4, Theme.INSET);
		Draw.outlineExact(context, sx, this.wy + 7, this.searchW(), 16, 4, focused ? Theme.ACCENT : Theme.BORDER);
		Draw.icon(context, Draw.Icon.SEARCH, sx + 5, this.wy + 11, focused ? Theme.TEXT_2 : Theme.TEXT_4);
	}

	/**
	 * Karta modułu: ikona w ramce po lewej, nazwa z opisem i przełącznik po prawej. Najechanie unosi kartę i rozjaśnia
	 * ramkę, włączony moduł dostaje kolor akcentu w ramce i pod ikoną. Klik w przełącznik albo prawym przyciskiem
	 * włącza/wyłącza, klik w resztę karty otwiera ustawienia.
	 */
	void renderTile(GuiGraphics context, Module module, int x, int y, int w, boolean hovered) {
		Font font = this.font;
		int h = this.cardH();
		float hover = this.cardHover.computeIfAbsent(module, m -> new Anim(0.0F, 16.0F)).to(hovered);
		float on = this.cardSwitch.computeIfAbsent(module, m -> new Anim(m.on() ? 1.0F : 0.0F, 16.0F)).to(module.on());
		if (query.isBlank() && !(module instanceof GroupModule) && Groups.of(module) != null) {
			this.renderSubTile(context, module, x, y, w, h, hover, on, hovered);
			return;
		}

		int cy = y - Math.round(hover * 2.0F);
		if (hover > 0.02F) {
			Draw.roundExact(context, x, cy + 2, w, h, 6, Theme.alpha(0xFF000000, Math.round(0x40 * hover)));
		}

		Draw.roundExact(context, x, cy, w, h, 6, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
		int border = Theme.mix(Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hover), Theme.ACCENT, 0.3F * on);
		Draw.outlineExact(context, x, cy, w, h, 6, border);

		// Układ jak w EMUtils: mała ikona przy nazwie, pogrubiona nazwa, opis pod spodem na całą szerokość, przełącznik w rogu.
		ModuleIcons.draw(context, module, x + 7, cy + 5, Categories.iconColor(module, on));
		int textX = x + 28;
		int nameW = w - 28 - (module instanceof GroupModule ? 70 : 38);
		Draw.text(context, font, Draw.fit(font, module.name, nameW), textX, cy + 9, Theme.mix(Theme.TEXT, 0xFFFFFFFF, Math.max(on, hover)));
		String description = Draw.fit(font, module.info(), w - 16);
		Draw.text(context, font, description, x + 8, cy + 25, module.blockedOn() == null ? Theme.TEXT_3 : Theme.DANGER);
		if (hovered && !description.equals(module.info())) {
			Tip.offer(module.info());
		}

		Draw.toggle(context, x + w - 30, cy + 7, on);
		if (module instanceof GroupModule group) {
			this.drawChevron(context, x + w - 46, cy + 10, expanded.contains(group), hovered);
			String count = group.enabledCount() + "/" + group.members.size();
			Draw.text(context, font, count, x + w - 46 - font.width(count) - 4, cy + 9, Theme.TEXT_3);
		} else {
			if (Modules.GUI_THEME.isFavorite(module) || hovered) {
				this.drawCardStar(context, module, x + w - 46, cy + 8);
			}

			if (query.isBlank() && Groups.of(module) != null) {
				Draw.roundExact(context, x, cy + 6, 2, h - 12, 1, Theme.ACCENT);
			}
		}
	}
	/** Wiersz listy: ikona, nazwa z opisem i przełącznik po prawej. */
	void renderRow(GuiGraphics context, Module module, int x, int y, int w, boolean hovered) {
		Font font = this.font;
		float hover = this.cardHover.computeIfAbsent(module, m -> new Anim(0.0F, 16.0F)).to(hovered);
		float on = this.cardSwitch.computeIfAbsent(module, m -> new Anim(m.on() ? 1.0F : 0.0F, 16.0F)).to(module.on());
		Draw.roundExact(context, x, y, w, LIST_H, 5, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
		Draw.outlineExact(context, x, y, w, LIST_H, 5, Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hover));
		ModuleIcons.draw(context, module, x + 22, y + (LIST_H - 16) / 2, Categories.iconColor(module, on));
		int textX = x + 46;
		int textW = w - 46 - 44;
		Draw.text(context, font, Draw.fit(font, module.name, textW), textX, y + 6, Theme.mix(Theme.TEXT_2, Theme.TEXT, Math.max(on, hover)));
		String description = Draw.fit(font, module.info(), textW);
		Draw.text(context, font, description, textX, y + 17, module.blockedOn() == null ? Theme.TEXT_3 : Theme.DANGER);
		if (hovered && !description.equals(module.info())) {
			Tip.offer(module.info());
		}

		Draw.toggle(context, x + w - 30, y + 10, on);
		if (module instanceof GroupModule group) {
			this.drawChevron(context, x + 7, y + (LIST_H - 5) / 2, expanded.contains(group), hovered);
		} else {
			this.drawCardStar(context, module, x + 5, y + (LIST_H - 9) / 2);
		}
	}

	/** Mniejsza karta członka rozwiniętej grupy: węższa i niższa niż zwykły moduł, bez opisu, z linią akcentu po lewej. */
	void renderSubTile(GuiGraphics context, Module module, int x, int y, int w, int h, float hover, float on, boolean hovered) {
		Font font = this.font;
		int sx = x + 10;
		int sw = w - 10;
		int sh = h - 12;
		int sy = y + 6 - Math.round(hover);
		Draw.roundExact(context, sx, sy, sw, sh, 5, Theme.mix(Theme.alpha(Theme.CARD, 0xB0), Theme.CARD_HOVER, hover));
		Draw.outlineExact(context, sx, sy, sw, sh, 5, Theme.mix(Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, hover), Theme.ACCENT, 0.3F * on));
		ModuleIcons.drawSized(context, ModuleIcons.texture(module.id), sx + 6, sy + (sh - 12) / 2, 12, Categories.iconColor(module, on));
		Draw.text(context, font, Draw.fit(font, module.name, sw - 12 - 18 - 30), sx + 22, sy + (sh - 8) / 2, Theme.mix(Theme.TEXT_2, 0xFFFFFFFF, Math.max(on, hover)));
		Draw.toggle(context, sx + sw - 26, sy + (sh - 10) / 2, on);
		if (hovered) {
			Tip.offer(module.info());
		}
	}
	/** Strzałka rozwinięcia grupy: w dół gdy zwinięta, w górę gdy rozwinięta (5 px wysokości). */
	void drawChevron(GuiGraphics context, int x, int y, boolean open, boolean hot) {
		int color = hot ? Theme.TEXT : Theme.TEXT_3;
		for (int row = 0; row < 3; row++) {
			int inset = open ? 2 - row : row;
			context.fill(x + inset, y + row, x + 9 - inset, y + row + 1, color);
		}
	}

	void drawCardStar(GuiGraphics context, Module module, int x, int y) {
		boolean favorite = Modules.GUI_THEME.isFavorite(module);
		boolean hot = inside(this.mouseX, this.mouseY, x - 2, y - 2, 15, 15);
		int color = favorite ? 0xFFFFD25E : hot ? Theme.TEXT_2 : Theme.alpha(Theme.TEXT_3, 0xA0);
		StarIcon.draw(context, x, y, favorite, color);
		if (hot) {
			Tip.offer(Lang.t(favorite ? "Usuń z ulubionych" : "Dodaj do ulubionych"));
		}
	}

	void renderScrollbar(GuiGraphics context, int x, int top, int bottom, int content, float scroll) {
		int view = bottom - top;
		if (content <= view) {
			return;
		}

		int barH = barHeight(view, content);
		int barY = top + Math.round((view - barH) * scroll / (content - view));
		// Słaby tor pokazuje, że pasek da się chwycić; przeciągany uchwyt jaśniejszy.
		Draw.roundExact(context, x, top, 3, view, 1, Theme.alpha(Theme.TEXT_3, 0x22));
		Draw.roundExact(context, x, barY, 3, barH, 1, this.draggingBar != 0 ? Theme.alpha(Theme.TEXT_2, 0xD0) : Theme.alpha(Theme.TEXT_3, 0x90));
	}

	/** Strona modułu: wstecz, ikona i nazwa u góry, podgląd (dla elementów HUD i wyglądu), niżej karty ustawień. */
	String pageChip() {
		return this.panelModule == Modules.GUI_THEME ? Lang.t("Personalizacja") : this.panelModule.category.label;
	}

	/** In a small window the title of a module needs the place of the search box, which then waits on the list. */
	boolean titleFits() {
		int title = this.font.width(MenuFont.title(this.panelModule.name)) + 8 + this.font.width(this.pageChip()) + 10;
		return this.contentX + 46 + title + 6 <= this.searchX();
	}

	void renderPage(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		Module module = this.panelModule;
		boolean backHover = inside(mouseX, mouseY, this.contentX + 8, this.wy + 8, 14, 14);
		if (backHover) {
			Draw.roundExact(context, this.contentX + 8, this.wy + 8, 14, 14, 4, Theme.SURFACE_HOVER);
		}

		Draw.icon(context, Draw.Icon.BACK, this.contentX + 11, this.wy + 11, backHover ? Theme.TEXT : Theme.TEXT_3);
		ModuleIcons.draw(context, module, this.contentX + 26, this.wy + 7, Categories.color(module.category));
		String sub = this.pageChip();
		boolean searchShown = this.titleFits();
		int chipW = font.width(sub) + 10;
		int room = (searchShown ? this.searchX() : this.toolsX()) - (this.contentX + 46) - 6;
		var title = MenuFont.title(module.name);
		int titleW = font.width(title);
		if (titleW > room) {
			// The title font is wider than the one Draw.fit measures with.
			title = MenuFont.title(Draw.fit(font, module.name, room * font.width(module.name) / titleW));
			titleW = font.width(title);
		}

		context.drawString(font, title, this.contentX + 46, this.wy + 10, Theme.TEXT, false);
		if (titleW + 8 + chipW <= room) {
			int chipX = this.contentX + 46 + titleW + 8;
			int chipColor = module == Modules.GUI_THEME ? Theme.TEXT_3 : pl.kerf.project.gui.Categories.color(module.category);
			Draw.roundExact(context, chipX, this.wy + 9, chipW, 13, 4, Theme.alpha(chipColor, 0x30));
			Draw.text(context, font, sub, chipX + 5, this.wy + 12, chipColor);
		}

		if (searchShown) {
			this.drawSearch(context);
		}

		context.fill(this.contentX + 1, this.wy + TOP_H, this.contentX + this.contentW - 1, this.wy + TOP_H + 1, Theme.DIVIDER);

		int px = this.panelX();
		int pw = this.panelW();
		int preview = this.previewH();
		if (preview > 0) {
			int by = this.wy + TOP_H + 8;
			Draw.roundExact(context, px, by, pw, preview, 6, Theme.INSET);
			Draw.outlineExact(context, px, by, pw, preview, 6, Theme.BORDER);
			context.enableScissor(px + 1, by + 1, px + pw - 1, by + preview - 1);
			Previews.draw(context, this.minecraft, module, px, by, pw, preview);
			context.disableScissor();
		}

		int rowsTop = this.rowsTop();
		int rowsBottom = this.rowsBottom();
		int base = rowsTop - Math.round(this.panelScroll.get());
		context.enableScissor(this.contentX + 1, rowsTop, this.contentX + this.contentW - 1, rowsBottom);
		for (Control control : this.controls) {
			int cy = base + control.y;
			int outer = control.outerHeight();
			if (cy + outer < rowsTop || cy > rowsBottom) {
				continue;
			}

			boolean hover = this.dropdown == null && this.contextMenu == null && this.capturing == null && inside(mouseX, mouseY, px, cy, pw, outer - (control.card() ? CARD_GAP : 0))
				&& mouseY >= rowsTop && mouseY < rowsBottom;
			float glow = this.hovers.get(control, hover);
			this.beginPress(context, control, px, cy, pw, outer);
			if (control.card()) {
				// Każde ustawienie w swojej karcie, jak w OneClient.
				int ch = outer - CARD_GAP;
				Draw.roundExact(context, px, cy, pw, ch, 5, Theme.mix(Theme.CARD, Theme.CARD_HOVER, glow));
				Draw.outlineExact(context, px, cy, pw, ch, 5, Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, glow));
				control.render(context, px + CARD_PAD, cy + CARD_PAD, pw - 2 * CARD_PAD, hover, mouseX, mouseY);
				if (control.resettable()) {
					int rx = control.resetX(px + CARD_PAD, pw - 2 * CARD_PAD);
					int ry = cy + CARD_PAD + 3;
					boolean resetHover = hover && inside(mouseX, mouseY, rx, ry, 13, 13);
					if (resetHover) {
						Draw.roundExact(context, rx, ry, 13, 13, 4, Theme.SURFACE_HOVER);
						Tip.offer(Lang.t("Przywróć domyślną wartość"));
					}

					Draw.icon(context, Draw.Icon.RESET, rx + 2, ry + 2, resetHover ? Theme.ACCENT : Theme.TEXT_3);
				}
			} else {
				control.render(context, px, cy, pw, hover, mouseX, mouseY);
			}

			Draw.endPress(context);
		}

		context.disableScissor();
		this.renderScrollbar(context, this.contentX + this.contentW - 6, rowsTop, rowsBottom, this.panelContentH, this.panelScroll.get());
	}

	/** Pola tekstowe na stronie modułu jadą razem z listą i chowają się poza nią. */
	void layoutPanelWidgets() {
		boolean shown = this.panelModule != null && this.panel.get() > 0.9F;
		int px = this.panelX() + CARD_PAD;
		int pw = this.panelW() - 2 * CARD_PAD;
		int base = this.rowsTop() - Math.round(this.panelScroll.get()) + CARD_PAD;
		for (Control control : this.controls) {
			if (control instanceof TextControl text) {
				int fy = base + control.y + 15;
				text.field.setX(px + 8);
				text.field.setY(fy + 3);
				text.field.setWidth(pw - 16);
				pl.kerf.project.render.Compat.visible(text.field, shown && fy >= this.rowsTop() && fy + 16 <= this.rowsBottom());
			} else if (control instanceof BindControl bind) {
				int fy = base + control.y + 4;
				bind.field.setX(px + BindControl.KEY_W + 10);
				bind.field.setY(fy + 5);
				bind.field.setWidth(pw - BindControl.KEY_W - 10 - 26);
				pl.kerf.project.render.Compat.visible(bind.field, shown && fy >= this.rowsTop() && fy + 18 <= this.rowsBottom());
			}
		}
	}

	@Override
	public void onClose() {
		ConfigManager.save();
		//? if <26.2 {
		this.minecraft.setScreen(this.parent);
		//?} else {
		/*this.minecraft.gui.setScreen(this.parent);
		*///?}
	}

	// --- kontrolki panelu ---

	/** Wiersz panelu ustawień. Współrzędne x, w to obszar wiersza (bez marginesów panelu). */
	abstract class Control {
		int y;
		/** Ustawienie, które ta kontrolka zmienia (null: nagłówki, akcje, klawisze). */
		Setting<?> setting;

		/** Pokazuje przycisk przywracania, gdy wartość różni się od domyślnej (jak w YACL i Cloth Config). */
		boolean resettable() {
			return this.setting != null && !this.setting.isDefault();
		}

		/** Lewa krawędź przycisku przywracania: tuż przed kontrolką po prawej. */
		int resetX(int x, int w) {
			return x + w - this.controlW(w) - 16;
		}

		/** Wartość ustawienia zmieniła się spoza kontrolki (reset, wklejenie): kontrolki z własnym stanem go odświeżają. */
		void refresh() {
		}

		int height() {
			return ROW;
		}

		/** Ustawienie w swojej karcie (nagłówki, notki i przyciski akcji są bez karty). */
		boolean card() {
			return true;
		}

		/** Dips when clicked; off for controls with a value area under the cursor (sliders, text fields). */
		boolean sinks() {
			return false;
		}

		/** Miejsce na stronie: wiersz z marginesem karty i odstępem do następnej. */
		int outerHeight() {
			return this.card() ? this.height() + 2 * CARD_PAD + CARD_GAP : this.height();
		}

		abstract void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY);

		void click(double mx, double my, int button, int x, int y, int w) {
		}

		/** Szerokość kontrolki po prawej stronie wiersza. */
		int controlW(int w) {
			return Math.max(84, Math.min(130, w * 48 / 100));
		}

		void row(GuiGraphics context, int x, int y, int w, boolean hover, Component label) {
			// Tło i podświetlenie daje karta wiersza (renderPage), tu tylko nazwa ustawienia.
			int maxLabel = w - this.controlW(w) - 14 - (this.resettable() ? 14 : 0);
			String plain = label.getString();
			if (SettingsScreen.this.font.width(plain) <= maxLabel) {
				context.drawString(SettingsScreen.this.font, label, x + 6, y + 6, Theme.TEXT, false);
			} else {
				Draw.text(context, SettingsScreen.this.font, Draw.fit(SettingsScreen.this.font, plain, maxLabel), x + 6, y + 6, Theme.TEXT);
				if (hover) {
					Tip.offer(plain);
				}
			}
		}
	}

	final class HeaderControl extends Control {
		@Override
		boolean card() {
			return false;
		}

		final String title;

		HeaderControl(String title) {
			this.title = title;
		}

		@Override
		int height() {
			return 20;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			context.drawString(SettingsScreen.this.font, MenuFont.title(Lang.t(this.title)), x + 2, y + 7, Theme.TEXT, false);
		}
	}

	final class NoteControl extends Control {
		@Override
		boolean card() {
			return false;
		}

		final String text;

		NoteControl(String text) {
			this.text = text;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			Draw.text(context, SettingsScreen.this.font, Draw.fit(SettingsScreen.this.font, this.text, w - 12), x + 6, y + 6, Theme.TEXT_4);
		}
	}

	/** Wyłączenie od razu; włączenie ("na własne ryzyko") dopiero po oknie z ostrzeżeniem o banie. */
	void toggleRememberRisky() {
		Setting.Bool option = Modules.GUI_THEME.rememberRisky;
		if (option.on()) {
			option.set(false);
			ConfigManager.save();
			return;
		}

		//? if <26.2 {
		this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
		//?} else {
		/*this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
		*///?}
			if (confirmed) {
				option.set(true);
				ConfigManager.save();
			}

			//? if <26.2 {
			this.minecraft.setScreen(this);
			//?} else {
			/*this.minecraft.gui.setScreen(this);
			*///?}
		}, Component.literal(Lang.t("Ryzykowne moduły zostaną zapamiętane")).withStyle(net.minecraft.ChatFormatting.RED),
			Component.literal(Lang.t("Freelook i Instant Hit zostaną włączone po każdym uruchomieniu gry, jeśli je włączysz. Na części serwerów możesz za to dostać bana. Robisz to na własne ryzyko.")),
			Component.literal(Lang.t("Biorę ryzyko")).withStyle(net.minecraft.ChatFormatting.RED), Component.literal(Lang.t("Anuluj"))));
	}

	/** Zablokowana opcja (robi to już inny mod): przyciemniony wiersz bez przełącznika i powód w drugiej linii. */
	final class LockedControl extends Control {
		final Component label;
		final String reason;

		LockedControl(Component label, String reason) {
			this.label = label;
			this.reason = reason;
		}

		@Override
		int height() {
			return ROW + 11;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			context.drawString(SettingsScreen.this.font, this.label, x + 6, y + 6, Theme.TEXT_4, false);
			String status = Lang.t("Zablokowane");
			Draw.text(context, SettingsScreen.this.font, status, x + w - 6 - SettingsScreen.this.font.width(status), y + 6, Theme.TEXT_4);
			context.drawString(SettingsScreen.this.font, Draw.fit(SettingsScreen.this.font, this.reason, w - 12), x + 6, y + ROW - 2, Theme.WARNING, false);
		}
	}

	final class ToggleControl extends Control {
		final Component label;
		final BooleanSupplier state;
		final Runnable toggle;
		final Anim anim;

		@Override
		boolean sinks() {
			return true;
		}

		ToggleControl(Component label, BooleanSupplier state, Runnable toggle) {
			this.label = label;
			this.state = state;
			this.toggle = toggle;
			this.anim = new Anim(state.getAsBoolean() ? 1.0F : 0.0F, 16.0F);
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			this.row(context, x, y, w, hover, this.label);
			float t = this.anim.to(this.state.getAsBoolean());
			String status = this.state.getAsBoolean() ? "Wł." : "Wył.";
			int sx = x + w - 28;
			Draw.text(context, SettingsScreen.this.font, status, sx - 4 - SettingsScreen.this.font.width(status), y + 6,
				this.state.getAsBoolean() ? Theme.TEXT_2 : Theme.TEXT_4);
			Draw.toggle(context, sx, y + 5, t);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			if (button == 0) {
				this.toggle.run();
			}
		}
	}

	final class KeybindControl extends Control {
		final net.minecraft.client.KeyMapping key;
		final String label;

		KeybindControl(ModuleKeys.Action action) {
			this.key = action.key();
			this.label = action.label();
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			this.row(context, x, y, w, hover, Component.literal(Lang.t(this.label)));
			int cw = this.controlW(w);
			int bx = x + w - cw - 4;
			boolean capturing = SettingsScreen.this.capturing == this;
			int border = capturing ? Theme.ACCENT : hover ? Theme.BORDER_STRONG : Theme.BORDER;
			Draw.round(context, bx, y + 2, cw, 16, 4, capturing ? Theme.alpha(Theme.ACCENT, 0x26) : Theme.SURFACE_2);
			Draw.outline(context, bx, y + 2, cw, 16, 4, border);
			String text;
			int color;
			if (capturing) {
				// Pulsujący napis, dopóki gracz nie wciśnie klawisza.
				float pulse = 0.55F + 0.45F * (float) Math.sin(System.currentTimeMillis() / 160.0);
				text = "Naciśnij klawisz…";
				color = Theme.mix(Theme.TEXT_3, Theme.TEXT, pulse);
			} else {
				text = this.current();
				color = this.unbound() ? Theme.TEXT_4 : Theme.TEXT;
			}

			text = Draw.fit(SettingsScreen.this.font, text, cw - 10);
			Draw.text(context, SettingsScreen.this.font, text, bx + (cw - SettingsScreen.this.font.width(text)) / 2, y + 6, color);
			if (hover && !capturing) {
				Tip.offer("Kliknij i naciśnij klawisz albo boczny/środkowy przycisk myszy. Backspace usuwa skrót, PPM też.");
			}
		}

		void assign(int code) {
			ModuleKeys.setBinding(this.key, code);
		}

		boolean unbound() {
			return this.key.isUnbound();
		}

		String current() {
			return ModuleKeys.name(this.key);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			if (button == 1) {
				this.assign(-1);
				ConfigManager.save();
				return;
			}

			SettingsScreen.this.capturing = this;
		}
	}

	final class SliderControl extends Control {
		final Component label;
		final Setting.Num setting;
		final Anim anim;
		final Anim knob = new Anim(0.0F, 18.0F);
		int trackX;
		int trackW;

		SliderControl(Component label, Setting.Num setting) {
			this.label = label;
			this.setting = setting;
			this.anim = new Anim(this.fraction(), 22.0F);
		}

		float fraction() {
			return (float) ((this.setting.get() - this.setting.min) / (this.setting.max - this.setting.min));
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			this.row(context, x, y, w, hover, this.label);
			Font font = SettingsScreen.this.font;
			int cw = this.controlW(w);
			String value = this.setting.format();
			int valueW = Math.max(30, font.width(value));
			this.trackX = x + w - cw - 4;
			this.trackW = cw - valueW - 8;
			float t = this.anim.to(this.fraction());
			int axis = this.setting.axis != 0 ? Modules.COORDINATES.axisColor(this.setting.axis) : Theme.ACCENT;
			// Tor 6 px, gałka 8 px wyśrodkowana na torze (komponent "Suwak" w Figmie).
			int track = 6;
			int ty = y + 7;
			Draw.round(context, this.trackX, ty, this.trackW, track, 1, Theme.SURFACE_3);
			int filled = Math.round(this.trackW * t);
			Draw.round(context, this.trackX, ty, Math.max(track, filled), track, 1, axis);
			boolean active = SettingsScreen.this.draggingSlider == this;
			int knob = 8;
			int kx = this.trackX + filled - knob / 2;
			int ky = ty + track / 2 - knob / 2;
			float grow = 1.0F + 0.25F * this.knob.to(active ? 1.0F : hover ? 0.5F : 0.0F);
			context.pose().pushMatrix();
			context.pose().translate(kx + knob / 2.0F, ky + knob / 2.0F);
			context.pose().scale(grow, grow);
			context.pose().translate(-kx - knob / 2.0F, -ky - knob / 2.0F);
			Draw.round(context, kx, ky, knob, knob, knob / 2, 0xFFF2F4F8);
			Draw.outline(context, kx, ky, knob, knob, knob / 2, Theme.alpha(axis, 0xFF));
			context.pose().popMatrix();
			Draw.text(context, font, value, x + w - 4 - font.width(value), y + 6, Theme.TEXT);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			if (button == 0 && mx >= this.trackX - 4 && mx <= this.trackX + this.trackW + 4) {
				SettingsScreen.this.draggingSlider = this;
				this.drag(mx);
			}
		}

		void drag(double mx) {
			double f = Math.max(0.0, Math.min(1.0, (mx - this.trackX) / Math.max(1, this.trackW)));
			this.setting.set(this.setting.min + f * (this.setting.max - this.setting.min));
		}
	}

	final class DropdownControl extends Control {
		final Component label;
		final Setting.Mode setting;
		int boxX;
		int boxY;
		int boxW;

		DropdownControl(Component label, Setting.Mode setting) {
			this.label = label;
			this.setting = setting;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			this.row(context, x, y, w, hover, this.label);
			Font font = SettingsScreen.this.font;
			int cw = this.controlW(w);
			this.boxX = x + w - cw - 4;
			this.boxY = y + 2;
			this.boxW = cw;
			boolean open = SettingsScreen.this.dropdown == this;
			Draw.round(context, this.boxX, this.boxY, cw, 16, 4, open ? Theme.SURFACE_3 : Theme.SURFACE_2);
			Draw.outline(context, this.boxX, this.boxY, cw, 16, 4, open ? Theme.alpha(Theme.ACCENT, 0xC0) : hover ? Theme.BORDER_STRONG : Theme.BORDER);
			String value = Draw.fit(font, this.setting.current(), cw - 20);
			Draw.text(context, font, value, this.boxX + 6, y + 6, Theme.TEXT);
			// Strzałka w dół.
			int ax = this.boxX + cw - 11;
			int ay = y + 8;
			context.fill(ax, ay, ax + 5, ay + 1, Theme.TEXT_3);
			context.fill(ax + 1, ay + 1, ax + 4, ay + 2, Theme.TEXT_3);
			context.fill(ax + 2, ay + 2, ax + 3, ay + 3, Theme.TEXT_3);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			if (inside(mx, my, this.boxX, this.boxY, this.boxW, 16)) {
				SettingsScreen.this.dropdown = this;
				SettingsScreen.this.dropdownAnim.set(0.0F);
			}
		}

		int listY() {
			int h = this.setting.options.length * 16 + 6;
			int below = this.boxY + 18;
			return below + h <= SettingsScreen.this.wy + SettingsScreen.this.wh - 4 ? below : Math.max(2, this.boxY - h - 2);
		}

		void renderList(GuiGraphics context, int mouseX, int mouseY) {
			Font font = SettingsScreen.this.font;
			float t = Anim.ease(SettingsScreen.this.dropdownAnim.to(1.0F));
			int h = this.setting.options.length * 16 + 6;
			int ly = this.listY();
			int shown = Math.max(1, Math.round(h * t));
			context.nextStratum();
			Draw.shadow(context, this.boxX, ly, this.boxW, shown, 4, 4);
			Draw.round(context, this.boxX, ly, this.boxW, shown, 4, Theme.POPUP);
			Draw.outline(context, this.boxX, ly, this.boxW, shown, 4, Theme.BORDER_STRONG);
			context.enableScissor(this.boxX, ly, this.boxX + this.boxW, ly + shown);
			for (int i = 0; i < this.setting.options.length; i++) {
				int oy = ly + 3 + i * 16;
				boolean hover = inside(mouseX, mouseY, this.boxX + 3, oy, this.boxW - 6, 16);
				boolean selected = this.setting.is(i);
				if (hover) {
					Draw.round(context, this.boxX + 3, oy, this.boxW - 6, 16, 3, Theme.SURFACE_HOVER);
				}

				Draw.text(context, font, Draw.fit(font, this.setting.options[i], this.boxW - 22), this.boxX + 8, oy + 4, selected ? Theme.TEXT : Theme.TEXT_2);
				if (selected) {
					Draw.round(context, this.boxX + this.boxW - 11, oy + 6, 4, 4, 2, Theme.ACCENT);
				}
			}

			context.disableScissor();
		}

		/** Klik w liście: wybiera opcję. Zwraca false, gdy klik był poza listą. */
		boolean clickList(double mx, double my) {
			int ly = this.listY();
			for (int i = 0; i < this.setting.options.length; i++) {
				if (inside(mx, my, this.boxX + 3, ly + 3 + i * 16, this.boxW - 6, 16)) {
					this.setting.set(i);
					SettingsScreen.this.dropdown = null;
					return true;
				}
			}

			return false;
		}
	}

	final class ColorControl extends Control {
		final Component label;
		final Setting.Color setting;
		final Module module;

		ColorControl(Component label, Setting.Color setting, Module module) {
			this.label = label;
			this.setting = setting;
			this.module = module;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			this.row(context, x, y, w, hover, this.label);
			int cw = this.controlW(w);
			int bx = x + w - cw - 4;
			Draw.round(context, bx, y + 2, cw, 16, 4, Theme.SURFACE_2);
			Draw.outline(context, bx, y + 2, cw, 16, 4, hover ? Theme.BORDER_STRONG : Theme.BORDER);
			Ui.checker(context, bx + 4, y + 5, 10, 10);
			context.fill(bx + 4, y + 5, bx + 14, y + 15, this.setting.argb());
			Draw.outline(context, bx + 3, y + 4, 12, 12, 2, Theme.BORDER_STRONG);
			String hex = this.setting.hasAlpha ? String.format(Locale.ROOT, "#%08X", this.setting.get()) : String.format(Locale.ROOT, "#%06X", this.setting.get() & 0xFFFFFF);
			Draw.text(context, SettingsScreen.this.font, hex, bx + 22, y + 6, Theme.TEXT_2);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			//? if <26.2 {
			SettingsScreen.this.embed(new ColorScreen(SettingsScreen.this, this.setting, this.module));
			//?} else {
			/*SettingsScreen.this.embed(new ColorScreen(SettingsScreen.this, this.setting, this.module));
			*///?}
		}
	}

	final class TextControl extends Control {
		final Component label;
		final EditBox field;

		TextControl(Component label, Setting.Str setting) {
			this.label = label;
			this.field = new EditBox(SettingsScreen.this.font, 0, 0, 100, 12, label);
			this.field.setBordered(false);
			this.field.setMaxLength(2000);
			this.field.setValue(setting.get());
			this.field.moveCursorToStart(false);
			this.field.setResponder(setting::set);
		}

		@Override
		int height() {
			return 40;
		}

		@Override
		int resetX(int x, int w) {
			return x + w - 16;
		}

		@Override
		void refresh() {
			this.field.setValue(((Setting.Str) this.setting).get());
			this.field.moveCursorToStart(false);
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			context.drawString(SettingsScreen.this.font, this.label, x + 6, y + 4, Theme.TEXT_2, false);
			boolean focused = SettingsScreen.this.getFocused() == this.field;
			Draw.round(context, x + 2, y + 15, w - 4, 18, 4, Theme.SURFACE_2);
			Draw.outline(context, x + 2, y + 15, w - 4, 18, 4, focused ? Theme.alpha(Theme.ACCENT, 0xC0) : Theme.BORDER);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			SettingsScreen.this.setFocused(this.field);
		}
	}

	/** Jeden bind Command Keys: [klawisz] [komenda...] [x]. */
	final class BindControl extends Control {
		static final int KEY_W = 64;
		final Modules.CommandKeys.Bind bind;
		final EditBox field;

		BindControl(Modules.CommandKeys.Bind bind) {
			this.bind = bind;
			this.field = Fields.plain(SettingsScreen.this.font, "Komenda", "/spawn", Modules.CommandKeys.MAX_LENGTH);
			this.field.setRectangle(100, 12, 0, 0);
			this.field.setValue(bind.command);
			this.field.moveCursorToStart(false);
			this.field.setResponder(text -> bind.command = text);
		}

		@Override
		int height() {
			return 26;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			Font font = SettingsScreen.this.font;
			boolean capturing = SettingsScreen.this.capturingBind == this;
			boolean keyHover = inside(mouseX, mouseY, x + 2, y + 4, KEY_W, 18);
			Draw.round(context, x + 2, y + 4, KEY_W, 18, 4, capturing ? Theme.alpha(Theme.ACCENT, 0x26) : Theme.SURFACE_2);
			Draw.outline(context, x + 2, y + 4, KEY_W, 18, 4, capturing ? Theme.ACCENT : keyHover ? Theme.BORDER_STRONG : Theme.BORDER);
			String key = capturing ? "Naciśnij…" : this.bind.key < 0 ? "Klawisz" : ModuleKeys.name(this.bind.key);
			key = Draw.fit(font, key, KEY_W - 8);
			int keyColor = capturing ? Theme.ACCENT : this.bind.key < 0 ? Theme.TEXT_4 : Theme.TEXT;
			Draw.text(context, font, key, x + 2 + (KEY_W - font.width(key)) / 2, y + 9, keyColor);
			if (keyHover && !capturing) {
				Tip.offer("Kliknij i naciśnij klawisz albo boczny/środkowy przycisk myszy. Backspace usuwa.");
			}

			int fx = x + KEY_W + 6;
			int fw = w - KEY_W - 6 - 22;
			boolean focused = SettingsScreen.this.getFocused() == this.field;
			Draw.round(context, fx, y + 4, fw, 18, 4, Theme.SURFACE_2);
			Draw.outline(context, fx, y + 4, fw, 18, 4, focused ? Theme.alpha(Theme.ACCENT, 0xC0) : Theme.BORDER);

			int dx = x + w - 18;
			boolean deleteHover = inside(mouseX, mouseY, dx, y + 5, 16, 16);
			if (deleteHover) {
				Draw.round(context, dx, y + 5, 16, 16, 3, Theme.alpha(Theme.DANGER, 0x40));
				Tip.offer("Usuń bind");
			}

			Draw.icon(context, Draw.Icon.CLOSE, dx + 4, y + 9, deleteHover ? Theme.DANGER : Theme.TEXT_3);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			if (inside(mx, my, x + 2, y + 4, KEY_W, 18)) {
				SettingsScreen.this.capturingBind = this;
				SettingsScreen.this.setFocused(null);
			} else if (inside(mx, my, x + w - 18, y + 5, 16, 16)) {
				Modules.COMMAND_KEYS.binds.remove(this.bind);
				ConfigManager.save();
				SettingsScreen.this.rebuildPanel();
			} else {
				SettingsScreen.this.setFocused(this.field);
			}
		}
	}

	/** Klawisz otwierający to menu (ten sam co w Opcje -> Sterowanie): klik i naciśnij klawisz. */
	final class MenuKeyControl extends Control {
		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			this.row(context, x, y, w, hover, Component.literal(Lang.t("Klawisz menu")));
			int cw = this.controlW(w);
			int bx = x + w - cw - 4;
			boolean capturing = SettingsScreen.this.capturingMenuKey;
			Draw.round(context, bx, y + 2, cw, 16, 4, capturing ? Theme.alpha(Theme.ACCENT, 0x26) : Theme.SURFACE_2);
			Draw.outline(context, bx, y + 2, cw, 16, 4, capturing ? Theme.ACCENT : hover ? Theme.BORDER_STRONG : Theme.BORDER);
			String text = Draw.fit(SettingsScreen.this.font, capturing ? Lang.t("Naciśnij klawisz…") : ModuleKeys.menuKeyName(), cw - 10);
			Draw.text(context, SettingsScreen.this.font, text, bx + (cw - SettingsScreen.this.font.width(text)) / 2, y + 6, capturing ? Theme.ACCENT : Theme.TEXT);
			if (hover && !capturing) {
				Tip.offer(Lang.t("Klawisz otwierający to menu (ten sam co w Opcje -> Sterowanie). Kliknij i naciśnij klawisz albo boczny/środkowy przycisk myszy, Backspace usuwa."));
			}
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			SettingsScreen.this.capturingMenuKey = true;
		}
	}

	/** Przycisk na całą szerokość panelu (np. otwarcie edytora celownika). */
	final class ActionControl extends Control {
		@Override
		boolean card() {
			return false;
		}

		final String label;
		final Runnable action;
		final Anim hover = new Anim(0.0F, 18.0F);

		@Override
		boolean sinks() {
			return true;
		}

		ActionControl(String label, Runnable action) {
			this.label = label;
			this.action = action;
		}

		@Override
		int height() {
			return 28;
		}

		@Override
		void render(GuiGraphics context, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
			float h = this.hover.to(hover);
			Draw.round(context, x + 2, y + 4, w - 4, 20, 4, Theme.mix(Theme.alpha(Theme.ACCENT, 0x30), Theme.alpha(Theme.ACCENT, 0x55), h));
			Draw.outline(context, x + 2, y + 4, w - 4, 20, 4, Theme.alpha(Theme.ACCENT, 0xA0));
			String text = Draw.fit(SettingsScreen.this.font, this.label, w - 16);
			Draw.text(context, SettingsScreen.this.font, text, x + (w - SettingsScreen.this.font.width(text)) / 2, y + 10, Theme.TEXT);
		}

		@Override
		void click(double mx, double my, int button, int x, int y, int w) {
			this.action.run();
		}
	}

	//? if >=26.4 {
	/*/^* 26.4: kursor siedzi w extractorze, więc na czas rysowania osadzonego ekranu przesuwamy go o położenie panelu. ^/
	void embeddedExtract(GuiGraphics context, boolean background) {
		var acc = (pl.kerf.project.mixin.ExtractorMouseAccessor) context;
		int mx = context.mouseX();
		int my = context.mouseY();
		acc.aio$setMouseX(mx - this.embedX());
		acc.aio$setMouseY(my - this.embedY());
		try {
			if (background) {
				this.embedded.extractBackground(context);
			} else {
				this.embedded.extractRenderState(context);
			}
		} finally {
			acc.aio$setMouseX(mx);
			acc.aio$setMouseY(my);
		}
	}
	*///?}
}
