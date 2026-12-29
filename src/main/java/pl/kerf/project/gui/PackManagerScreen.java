package pl.kerf.project.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
import pl.kerf.project.Lang;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.packs.IrisBridge;
import pl.kerf.project.packs.ModrinthClient;

/**
 * Pack Manager: resource packi (włączanie, kolejność), shader packi (przez Iris, jeśli jest) i wyszukiwarka
 * Modrinth z pobieraniem. Otwiera się jako strona w oknie menu. Zmiany resource packów czekają na "Zastosuj",
 * bo przeładowanie zasobów trwa kilka sekund.
 */
public class PackManagerScreen extends Screen implements MenuScale.Scaled, KerfMenu.SlabPage {
	private static final int PAD = 10;
	private static final int ROW_H = 34;
	/** Wiersz wyniku z Modrinth: ikona projektu 32 px, tytuł, opis i autor z pobraniami. */
	private static final int HIT_H = 46;
	private static final int TAB_RESOURCE = 0;
	private static final int TAB_SHADERS = 1;
	private static final int TAB_MODRINTH = 2;

	private record Row(String id, String title, String description, boolean locked) {
	}

	private final Screen parent;
	private int tab;
	/** Width of the list slab in the new menu, 0 = classic look. */
	private int split;
	/** Chosen row of each tab: id of a pack, name of a shader ("" = off) or id of a project. */
	private final String[] chosen = new String[3];
	private double scrollTarget;
	private final Anim scroll = new Anim(0.0F, 18.0F);
	private int mouseX;
	private int mouseY;
	private String status = "";
	private int statusColor = Theme.TEXT_3;

	// Resource packi: kolejność włączonych (ostatni = najwyższy priorytet) i lista do pokazania.
	private final List<String> order = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private final Map<String, Pack> packs = new HashMap<>();
	private final Map<String, Anim> toggles = new HashMap<>();
	/** Ikony paczek z ich pack.png (null = paczka nie ma ikony, rysujemy ogólną). */
	private record PackIcon(net.minecraft.resources.Identifier texture, int w, int h) {
	}

	private final Map<String, PackIcon> packIcons = new HashMap<>();
	private final java.util.Set<String> packIconTried = new java.util.HashSet<>();

	// Modrinth.
	private EditBox search;
	private ModrinthClient.Kind kind = ModrinthClient.Kind.RESOURCE_PACK;
	private volatile List<ModrinthClient.Hit> hits = List.of();
	private volatile boolean searching;
	private volatile String searchError = "";
	private final Map<String, String> installState = new HashMap<>();
	private volatile boolean reloadPacks;
	private final Map<String, net.minecraft.resources.Identifier> icons = new HashMap<>();
	private final java.util.Set<String> iconRequested = new java.util.HashSet<>();
	private final java.util.concurrent.ConcurrentLinkedQueue<ModrinthClient.Icon> iconsReady = new java.util.concurrent.ConcurrentLinkedQueue<>();

	public PackManagerScreen(Screen parent) {
		super(Component.literal(Lang.t("Pack Manager")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.search = Fields.plain(this.font, "Szukaj", "Szukaj na Modrinth…", 60);
		Fields.place(this.search, PAD + 22, 36, this.width - 2 * PAD - 22 - 130, 10);
		pl.kerf.project.render.Compat.visible(this.search, this.tab == TAB_MODRINTH);
		this.addRenderableWidget(this.search);
		this.split = Ui.split(this, this.parent);
		if (this.split > 0) {
			Slab.placeSearch(this.search, this.split);
		}

		this.loadResourcePacks();
		if (this.tab == TAB_MODRINTH && this.hits.isEmpty() && !this.searching) {
			this.runSearch();
		}
	}

	// --- dane ---

	private PackRepository repo() {
		return this.minecraft.getResourcePackRepository();
	}

	private void loadResourcePacks() {
		this.packs.clear();
		this.order.clear();
		for (Pack pack : this.repo().getAvailablePacks()) {
			this.packs.put(pack.getId(), pack);
		}

		this.order.addAll(this.repo().getSelectedIds());
		this.order.removeIf(id -> !this.packs.containsKey(id));
		this.rebuildRows();
	}

	/** Włączone od najwyższego priorytetu, potem wyłączone alfabetycznie. */
	private void rebuildRows() {
		this.rows.clear();
		// Paczki wymagane i przypięte (vanilla, zasoby modów jak "Fabric Mod ...") nie są do wyboru, więc ich nie pokazujemy.
		for (int i = this.order.size() - 1; i >= 0; i--) {
			Pack pack = this.packs.get(this.order.get(i));
			if (!hidden(pack)) {
				this.rows.add(this.row(pack));
			}
		}

		this.packs.values().stream().filter(pack -> !this.order.contains(pack.getId()) && !hidden(pack))
			.sorted(Comparator.comparing(pack -> pack.getTitle().getString().toLowerCase(Locale.ROOT)))
			.forEach(pack -> this.rows.add(this.row(pack)));
	}

	private static boolean hidden(Pack pack) {
		return pack.isRequired() || pack.isFixedPosition();
	}

	private Row row(Pack pack) {
		return new Row(pack.getId(), pack.getTitle().getString(), pack.getDescription().getString().replace('\n', ' '), pack.isRequired() || pack.isFixedPosition());
	}

	private boolean pending() {
		return !this.order.equals(new ArrayList<>(this.repo().getSelectedIds()));
	}

	private void apply() {
		this.repo().setSelected(this.order);
		this.minecraft.options.updateResourcePacks(this.repo());
		this.say(Lang.t("Zastosowano resource packi."), Theme.SUCCESS);
		this.loadResourcePacks();
	}

	private void runSearch() {
		this.searching = true;
		this.searchError = "";
		ModrinthClient.search(this.search == null ? "" : this.search.getValue(), this.kind).whenComplete((result, error) -> {
			if (error != null) {
				this.searchError = Lang.t("Nie udało się połączyć z Modrinth.");
				this.hits = List.of();
			} else {
				this.hits = result;
			}

			this.searching = false;
			this.scrollTarget = 0.0;
		});
	}

	private void install(ModrinthClient.Hit hit) {
		this.installState.put(hit.id(), "...");
		Path folder = hit.kind() == ModrinthClient.Kind.SHADER ? IrisBridge.folder() : this.minecraft.getResourcePackDirectory();
		CompletableFuture<String> future = ModrinthClient.install(hit, folder);
		future.whenComplete((name, error) -> {
			this.installState.put(hit.id(), error == null ? "ok" : "err");
			if (error == null && hit.kind() == ModrinthClient.Kind.RESOURCE_PACK) {
				this.reloadPacks = true;
			}
		});
	}

	private void say(String text, int color) {
		this.status = text;
		this.statusColor = color;
	}

	// --- geometria ---

	private int rowH() {
		if (this.split > 0) {
			return Slab.ROW;
		}

		return this.tab == TAB_MODRINTH ? HIT_H : ROW_H;
	}

	private String[] tabNames() {
		return new String[] {this.tabLabel(0), this.tabLabel(1), this.tabLabel(2)};
	}

	/** New menu: Modrinth has the search box above the tabs. */
	private int tabsY() {
		return this.tab == TAB_MODRINTH ? 38 : 14;
	}

	private int listTop() {
		if (this.split > 0) {
			return Slab.tabsBottom(this.font, this.tabNames(), this.split, this.tabsY()) + 3;
		}

		return this.tab == TAB_MODRINTH ? 58 : 34;
	}

	private int listBottom() {
		return this.height - (this.split > 0 ? 32 : 34);
	}

	private int count() {
		return switch (this.tab) {
			case TAB_RESOURCE -> this.rows.size();
			case TAB_SHADERS -> IrisBridge.installed().size() + 1;
			default -> this.hits.size();
		};
	}

	private int tabX(int index) {
		int x = PAD;
		for (int i = 0; i < index; i++) {
			x += this.font.width(this.tabLabel(i)) + 36;
		}

		return x;
	}

	private static String tabIcon(int index) {
		return index == TAB_RESOURCE ? "tool_packs" : index == TAB_SHADERS ? "fullbright" : "tab_modrinth";
	}

	private String tabLabel(int index) {
		return Lang.t(index == TAB_RESOURCE ? "Resource packi" : index == TAB_SHADERS ? "Shadery" : "Modrinth");
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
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
		Anim.frame();
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.scroll.to((float) this.scrollTarget);
		if (this.reloadPacks) {
			this.reloadPacks = false;
			this.repo().reload();
			this.loadResourcePacks();
			this.say(Lang.t("Pobrano. Włącz paczkę na liście i kliknij Zastosuj."), Theme.SUCCESS);
		}

		if (this.split > 0) {
			this.renderSlab(context, mouseX, mouseY);
		} else {
			this.renderClassic(context, mouseX, mouseY);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		Tip.render(context, mouseX, mouseY);
	}

	private void renderClassic(GuiGraphics context, int mouseX, int mouseY) {
		for (int i = 0; i < 3; i++) {
			int x = this.tabX(i);
			int w = this.font.width(this.tabLabel(i)) + 30;
			boolean active = this.tab == i;
			boolean hover = inside(mouseX, mouseY, x, 8, w, 18);
			Draw.roundExact(context, x, 8, w, 18, 4, active ? Theme.ACCENT : hover ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
			ModuleIcons.drawSized(context, ModuleIcons.texture(tabIcon(i)), x + 6, 11, 12, active ? 0xFFFFFFFF : Theme.TEXT_2);
			Draw.text(context, this.font, this.tabLabel(i), x + 22, 13, active ? 0xFFFFFFFF : Theme.TEXT_2);
		}

		if (this.tab == TAB_MODRINTH) {
			this.renderSearchBar(context, mouseX, mouseY);
		}

		int top = this.listTop();
		int bottom = this.listBottom();
		pl.kerf.project.render.Compat.visible(this.search, this.tab == TAB_MODRINTH);
		context.enableScissor(0, top, this.width, bottom);
		int y = top - Math.round(this.scroll.get());
		int shown = this.count();
		switch (this.tab) {
			case TAB_RESOURCE -> {
				for (int i = 0; i < shown; i++) {
					if (y + ROW_H >= top && y < bottom) {
						this.renderPackRow(context, this.rows.get(i), i, y);
					}

					y += ROW_H;
				}
			}
			case TAB_SHADERS -> this.renderShaders(context, y, top, bottom);
			default -> this.renderHits(context, y, top, bottom);
		}

		context.disableScissor();
		this.renderFooter(context, mouseX, mouseY);
	}

	// --- new menu: list on the left slab, the chosen pack on the page ---

	/** A button drawn by hand on the page or under the list; the list is filled while drawing and read by the clicks. */
	private record Button(int x, int y, int w, Runnable action) {
	}

	private final List<Button> buttons = new ArrayList<>();

	private int button(GuiGraphics context, String label, int x, int y, int w, boolean primary, boolean enabled, Runnable action) {
		boolean hover = enabled && inside(this.mouseX, this.mouseY, x, y, w, 17);
		int fill = !enabled ? Theme.alpha(Theme.CTL, 0x70) : primary ? hover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT : hover ? Theme.CTL_2 : Theme.CTL;
		Draw.raised(context, x, y, w, 17, 4, fill);
		String text = Draw.fit(this.font, label, w - 6);
		Draw.text(context, this.font, text, x + (w - this.font.width(text)) / 2, y + 5, !enabled ? Theme.TEXT_4 : primary ? Theme.ON_ACCENT : Theme.TEXT);
		if (enabled) {
			this.buttons.add(new Button(x, y, w, action));
		}

		return x + w + 5;
	}

	private int buttonW(String label) {
		return this.font.width(label) + 16;
	}

	private String rowId(int index) {
		return switch (this.tab) {
			case TAB_RESOURCE -> this.rows.get(index).id();
			case TAB_SHADERS -> index == 0 ? "" : IrisBridge.installed().get(index - 1);
			default -> this.hits.get(index).id();
		};
	}

	private int chosenIndex() {
		int count = this.count();
		for (int i = 0; i < count; i++) {
			if (this.rowId(i).equals(this.chosen[this.tab])) {
				return i;
			}
		}

		return count > 0 ? 0 : -1;
	}

	private void renderSlab(GuiGraphics context, int mouseX, int mouseY) {
		this.buttons.clear();
		this.registerIcons();
		pl.kerf.project.render.Compat.visible(this.search, this.tab == TAB_MODRINTH);
		if (this.tab == TAB_MODRINTH) {
			Slab.search(context, this.split, this.getFocused() == this.search);
		}

		Slab.drawTabs(context, this.font, this.tabNames(), this.split, this.tabsY(), this.tab, mouseX, mouseY);
		int top = this.listTop();
		int bottom = this.listBottom();
		int selected = this.chosenIndex();
		int first = top - Math.round(this.scroll.get());
		if (selected < 0) {
			((KerfMenu) this.parent).childTab(-1, 0);
			String text = this.tab != TAB_MODRINTH ? Lang.t("Brak paczek. Wrzuć je do folderu.") : this.searching ? Lang.t("Szukam…") : this.searchError.isEmpty() ? Lang.t("Nic nie znaleziono.") : this.searchError;
			int y = top + 6;
			for (String line : Draw.wrap(this.font, text, this.split - 28, 3)) {
				Draw.text(context, this.font, line, 14, y, Theme.TEXT_3);
				y += 10;
			}
		} else {
			Slab.choose(this.parent, first + selected * Slab.ROW, Slab.ROW, top, bottom);
		}

		context.enableScissor(0, top, this.split, bottom);
		for (int i = 0; i < this.count(); i++) {
			int y = first + i * Slab.ROW;
			if (y + Slab.ROW > top && y < bottom) {
				this.renderSlabRow(context, i, y);
			}
		}

		context.disableScissor();
		boolean shaders = this.tab == TAB_SHADERS || this.tab == TAB_MODRINTH && this.kind == ModrinthClient.Kind.SHADER;
		if (this.tab == TAB_MODRINTH) {
			int half = (this.split - 20) / 2;
			this.button(context, Lang.t(shaders ? "Shadery" : "Resource packi"), 8, this.height - 25, half, false, true, () -> {
				this.kind = shaders ? ModrinthClient.Kind.RESOURCE_PACK : ModrinthClient.Kind.SHADER;
				this.runSearch();
			});
			this.button(context, Lang.t("Szukaj"), 12 + half, this.height - 25, half, true, true, this::runSearch);
		} else {
			this.button(context, Lang.t("Otwórz folder"), 8, this.height - 25, this.split - 16, false, true, this::openFolder);
		}

		if (selected >= 0) {
			switch (this.tab) {
				case TAB_RESOURCE -> this.renderPackPage(context, this.rows.get(selected), selected);
				case TAB_SHADERS -> this.renderShaderPage(context, selected);
				default -> this.renderHitPage(context, this.hits.get(selected));
			}
		}

		if (!this.status.isEmpty() && !(this.tab == TAB_RESOURCE && this.pending())) {
			Draw.text(context, this.font, Draw.fit(this.font, this.status, Slab.pageW(this.width, this.split)), Slab.pageX(this.split), this.height - 20, this.statusColor);
		}
	}

	private void renderSlabRow(GuiGraphics context, int index, int y) {
		if (this.tab == TAB_MODRINTH) {
			ModrinthClient.Hit hit = this.hits.get(index);
			this.scaled(context, 14, y + 6, 18.0F / 32.0F, () -> this.drawProjectIcon(context, hit, 0, 0));
			Slab.rowText(context, this.font, y, this.split - 10, hit.title(), hit.author() + ", " + compact(hit.downloads()) + " " + Lang.t("pobrań"), Theme.TEXT);
			return;
		}

		boolean on;
		String title;
		String text;
		if (this.tab == TAB_RESOURCE) {
			Row row = this.rows.get(index);
			on = this.order.contains(row.id());
			title = row.title();
			text = row.description();
			this.scaled(context, 14, y + 6, 18.0F / 24.0F, () -> this.packPicture(context, row.id()));
		} else {
			String active = IrisBridge.active();
			String name = this.rowId(index);
			on = index == 0 ? active == null : name.equals(active);
			title = index == 0 ? Lang.t("Wyłączone") : name;
			text = Lang.t(index == 0 ? "Zwykły wygląd gry" : "Shader pack");
			ModuleIcons.styledAt(context, index == 0 ? "cat_visuals" : "fullbright", 23, y + 15, 18, 18, 1.0F);
		}

		Slab.rowText(context, this.font, y, this.split - 36, title, text, on ? Theme.TEXT : Theme.TEXT_2);
		float t = this.toggles.computeIfAbsent(this.tab + this.rowId(index), id -> new Anim(on ? 1.0F : 0.0F, 32.0F)).to(on);
		Draw.toggle(context, this.split - 30, y + 10, t);
	}

	/** Picture of a pack, 24 px: its own or the styled icon of packs. */
	private void packPicture(GuiGraphics context, String id) {
		if (this.packIcon(id) == null) {
			ModuleIcons.styledAt(context, "tool_packs", 12, 12, 24, 24, 1.0F);
		} else {
			this.drawPackIcon(context, id, 0, 0, 24, Theme.TEXT);
		}
	}

	private void scaled(GuiGraphics context, int x, int y, float scale, Runnable draw) {
		context.pose().pushMatrix();
		context.pose().translate(x, y);
		context.pose().scale(scale, scale);
		draw.run();
		context.pose().popMatrix();
	}

	private void renderPackPage(GuiGraphics context, Row row, int index) {
		int x = Slab.pageX(this.split);
		int w = Math.min(330, Slab.pageW(this.width, this.split));
		boolean enabled = this.order.contains(row.id());
		this.scaled(context, x, Slab.headY(this.split) - 3, 26.0F / 24.0F, () -> this.packPicture(context, row.id()));
		int y = Slab.head(context, this.font, this.split, this.width, row.title(), row.description(), 0);
		// A row like the settings of a module; the whole row switches the pack.
		Draw.text(context, this.font, Lang.t("Włączona"), x, y + 6, Theme.TEXT_2);
		Draw.toggle(context, x + w - 20, y + 5, this.toggles.computeIfAbsent(this.tab + row.id(), id -> new Anim(enabled ? 1.0F : 0.0F, 32.0F)).get());
		context.fill(x, y + 20, x + w, y + 21, Theme.DIVIDER);
		this.buttons.add(new Button(x, y + 2, w, () -> this.togglePack(row.id())));
		y += 21;
		if (enabled) {
			Draw.text(context, this.font, Lang.t("Kolejność (wyżej = ważniejsza)"), x, y + 6, Theme.TEXT_2);
			int up = this.buttonW(Lang.t("Wyżej"));
			int down = this.buttonW(Lang.t("Niżej"));
			this.button(context, Lang.t("Wyżej"), x + w - up - down - 5, y + 2, up, false, index > 0, () -> this.move(row.id(), 1));
			this.button(context, Lang.t("Niżej"), x + w - down, y + 2, down, false, this.order.indexOf(row.id()) > 0, () -> this.move(row.id(), -1));
			context.fill(x, y + 20, x + w, y + 21, Theme.DIVIDER);
			y += 21;
		}

		if (this.packIcon(row.id()) != null) {
			int side = Math.min(128, this.height - y - 44);
			if (side >= 48) {
				this.drawPackIcon(context, row.id(), x + 1, y + 11, side - 2, Theme.TEXT);
			}
		}

		boolean pending = this.pending();
		if (pending) {
			int right = x + Slab.pageW(this.width, this.split);
			int aw = this.buttonW(Lang.t("Zastosuj"));
			Draw.text(context, this.font, Draw.fit(this.font, Lang.t("Zmiany czekają: kliknij Zastosuj."), right - x - aw - 8), x, this.height - 20, Theme.WARNING);
			this.button(context, Lang.t("Zastosuj"), right - aw, this.height - 25, aw, true, true, this::apply);
		}
	}

	private void renderShaderPage(GuiGraphics context, int index) {
		int x = Slab.pageX(this.split);
		boolean on = index == 0 ? IrisBridge.active() == null : this.rowId(index).equals(IrisBridge.active());
		ModuleIcons.styledAt(context, index == 0 ? "cat_visuals" : "fullbright", x + 13, Slab.headY(this.split) + 10, 26, 26, 1.0F);
		String text = IrisBridge.present() ? Lang.t(on ? "Tak gra wygląda teraz." : "Kliknij Włącz, żeby zmienić wygląd świata.") : Lang.t("Iris nie jest zainstalowany: shadery działają tylko z Iris.");
		int y = Slab.head(context, this.font, this.split, this.width, index == 0 ? Lang.t("Bez shaderów") : this.rowId(index), text, 0);
		String label = Lang.t(on ? "Aktywny" : "Włącz");
		this.button(context, label, x, y, Math.max(70, this.buttonW(label)), true, !on && IrisBridge.present(), () -> this.clickShader(index));
	}

	private void renderHitPage(GuiGraphics context, ModrinthClient.Hit hit) {
		int x = Slab.pageX(this.split);
		this.scaled(context, x, Slab.headY(this.split) - 3, 26.0F / 32.0F, () -> this.drawProjectIcon(context, hit, 0, 0));
		int y = Slab.head(context, this.font, this.split, this.width, hit.title(), hit.description(), 0);
		Draw.text(context, this.font, Draw.fit(this.font, Lang.t("autor: ") + hit.author() + ",  " + compact(hit.downloads()) + " " + Lang.t("pobrań"), Slab.pageW(this.width, this.split)), x, y, Theme.TEXT_2);
		String state = this.installState.getOrDefault(hit.id(), "");
		String label = Lang.t(state.equals("...") ? "Pobieranie…" : state.equals("ok") ? "Pobrano" : state.equals("err") ? "Błąd, spróbuj ponownie" : "Pobierz");
		this.button(context, label, x, y + 16, Math.max(80, this.buttonW(label)), true, !state.equals("...") && !state.equals("ok"), () -> this.install(hit));
	}

	private void openFolder() {
		Path dir = this.tab == TAB_SHADERS || this.tab == TAB_MODRINTH && this.kind == ModrinthClient.Kind.SHADER
			? IrisBridge.folder() : this.minecraft.getResourcePackDirectory();
		try {
			pl.kerf.project.packs.FolderOpener.open(dir);
		} catch (java.io.IOException e) {
			this.say(Lang.t("Nie udało się otworzyć folderu."), Theme.DANGER);
		}
	}

	private void togglePack(String id) {
		if (!this.order.remove(id)) {
			this.order.add(id);
		}

		this.rebuildRows();
	}

	private boolean clickSlab(double mx, double my) {
		for (Button button : List.copyOf(this.buttons)) {
			if (inside(mx, my, button.x, button.y, button.w, 17)) {
				Ui.click();
				button.action.run();
				return true;
			}
		}

		int tab = Slab.tabAt(this.font, this.tabNames(), this.split, this.tabsY(), mx, my);
		if (tab >= 0) {
			Ui.click();
			this.openTab(tab);
			return true;
		}

		int index = (int) Math.floor((my - this.listTop() + this.scroll.get()) / Slab.ROW);
		if (mx < 8 || mx >= this.split - 8 || my < this.listTop() || my >= this.listBottom() || index < 0 || index >= this.count()) {
			return false;
		}

		String id = this.rowId(index);
		this.chosen[this.tab] = id;
		if (mx >= this.split - 34 && this.tab == TAB_RESOURCE) {
			this.togglePack(id);
		} else if (mx >= this.split - 34 && this.tab == TAB_SHADERS) {
			this.clickShader(index);
		}

		Ui.click();
		return true;
	}

	/** For tests: opens the page of a pack; false when it is not on the list. */
	public boolean chooseForTest(String id) {
		this.chosen[this.tab] = id;
		return this.chosenIndex() >= 0 && this.packIcon(id) != null;
	}

	public void tabForTest(int index) {
		this.openTab(index);
	}

	private void openTab(int index) {
		if (this.tab == index) {
			return;
		}

		this.tab = index;
		this.scrollTarget = 0.0;
		this.scroll.set(0.0F);
		pl.kerf.project.render.Compat.visible(this.search, index == TAB_MODRINTH);
		if (index == TAB_MODRINTH && this.hits.isEmpty() && !this.searching) {
			this.runSearch();
		}
	}

	private void renderSearchBar(GuiGraphics context, int mouseX, int mouseY) {
		int w = this.width - 2 * PAD - 124;
		Ui.field(context, PAD, 32, w, 18, this.getFocused() == this.search, true);
		String kindLabel = Lang.t(this.kind == ModrinthClient.Kind.SHADER ? "Shadery" : "Resource packi");
		int kw = this.font.width(kindLabel) + 14;
		int kx = PAD + w + 6;
		boolean kindHover = inside(mouseX, mouseY, kx, 32, kw, 18);
		Draw.roundExact(context, kx, 32, kw, 18, 4, kindHover ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
		Draw.text(context, this.font, kindLabel, kx + 7, 37, Theme.TEXT_2);
		String go = Lang.t("Szukaj");
		int gw = this.font.width(go) + 14;
		int gx = this.width - PAD - gw;
		boolean goHover = inside(mouseX, mouseY, gx, 32, gw, 18);
		Draw.roundExact(context, gx, 32, gw, 18, 4, goHover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT);
		Draw.text(context, this.font, go, gx + 7, 37, 0xFFFFFFFF);
	}

	private void renderPackRow(GuiGraphics context, Row row, int index, int y) {
		int x = PAD;
		int w = this.width - 2 * PAD - 8;
		boolean enabled = this.order.contains(row.id());
		boolean hover = inside(this.mouseX, this.mouseY, x, y, w, ROW_H - 4) && this.mouseY >= this.listTop() && this.mouseY < this.listBottom();
		float t = this.toggles.computeIfAbsent(row.id(), id -> new Anim(enabled ? 1.0F : 0.0F, 32.0F)).to(enabled);
		Ui.card(context, x, y, w, ROW_H - 4, hover);
		this.drawPackIcon(context, row.id(), x + 6, y + (ROW_H - 4 - 24) / 2, 24, Theme.mix(Theme.TEXT_3, Theme.ACCENT, t));
		int right = x + w - 8 - 20;
		int textW = right - (x + 32) - (enabled && !row.locked() ? 44 : 8);
		Draw.text(context, this.font, Draw.fit(this.font, row.title(), textW), x + 32, y + 6, Theme.mix(Theme.TEXT_2, Theme.TEXT, t));
		Draw.text(context, this.font, Draw.fit(this.font, row.description(), textW), x + 32, y + 17, Theme.TEXT_3);
		if (row.locked()) {
			Draw.text(context, this.font, Lang.t("Wymagany"), right - this.font.width(Lang.t("Wymagany")) - 6, y + 11, Theme.TEXT_4);
		} else {
			Draw.toggle(context, right, y + (ROW_H - 4 - 10) / 2, t);
		}

		if (enabled && !row.locked()) {
			int ux = right - 40;
			this.arrow(context, ux, y + 6, true, index > 0);
			this.arrow(context, ux, y + 16, false, index < this.order.size() - 1);
		}

		if (hover && !row.description().equals(Draw.fit(this.font, row.description(), textW))) {
			Tip.offer(row.description());
		}
	}

	private void arrow(GuiGraphics context, int x, int y, boolean up, boolean enabled) {
		boolean hover = enabled && inside(this.mouseX, this.mouseY, x - 2, y - 2, 20, 10);
		int color = !enabled ? Theme.alpha(Theme.TEXT_4, 0x60) : hover ? Theme.TEXT : Theme.TEXT_3;
		for (int row = 0; row < 3; row++) {
			int inset = up ? 2 - row : row;
			context.fill(x + 3 + inset, y + row, x + 12 - inset, y + row + 1, color);
		}
	}

	private void renderShaders(GuiGraphics context, int y, int top, int bottom) {
		List<String> installed = IrisBridge.installed();
		String active = IrisBridge.active();
		if (!IrisBridge.present()) {
			Draw.text(context, this.font, Draw.fit(this.font, Lang.t("Iris nie jest zainstalowany: shadery działają tylko z Iris."), this.width - 2 * PAD), PAD, top + 2, Theme.WARNING);
			y += 14;
		}

		for (int i = 0; i <= installed.size(); i++) {
			if (y + ROW_H >= top && y < bottom) {
				String name = i == 0 ? Lang.t("Wyłączone") : installed.get(i - 1);
				boolean on = i == 0 ? active == null : name.equals(active);
				int w = this.width - 2 * PAD - 8;
				boolean hover = inside(this.mouseX, this.mouseY, PAD, y, w, ROW_H - 4) && this.mouseY >= top && this.mouseY < bottom;
				Ui.card(context, PAD, y, w, ROW_H - 4, hover);
				if (on) {
					Draw.outlineExact(context, PAD, y, w, ROW_H - 4, 5, Theme.ACCENT);
				}

				ModuleIcons.draw(context, "tool_packs", PAD + 8, y + (ROW_H - 4 - 16) / 2, on ? Theme.ACCENT : Theme.TEXT_3);
				Draw.text(context, this.font, Draw.fit(this.font, name, w - 100), PAD + 32, y + (ROW_H - 4 - 8) / 2, on ? Theme.TEXT : Theme.TEXT_2);
				if (on) {
					String badge = Lang.t("Aktywny");
					Draw.text(context, this.font, badge, PAD + w - 10 - this.font.width(badge), y + (ROW_H - 4 - 8) / 2, Theme.ACCENT);
				}
			}

			y += ROW_H;
		}
	}

	private void renderHits(GuiGraphics context, int y, int top, int bottom) {
		if (this.searching || this.hits.isEmpty()) {
			String text = this.searching ? Lang.t("Szukam…") : this.searchError.isEmpty() ? Lang.t("Nic nie znaleziono.") : this.searchError;
			Draw.text(context, this.font, text, PAD, top + 6, Theme.TEXT_3);
			return;
		}

		this.registerIcons();
		for (ModrinthClient.Hit hit : this.hits) {
			if (y + HIT_H >= top && y < bottom) {
				int w = this.width - 2 * PAD - 8;
				int h = HIT_H - 4;
				boolean hover = inside(this.mouseX, this.mouseY, PAD, y, w, h) && this.mouseY >= top && this.mouseY < bottom;
				Ui.card(context, PAD, y, w, h, hover);
				this.drawProjectIcon(context, hit, PAD + 8, y + (h - 32) / 2);
				String state = this.installState.getOrDefault(hit.id(), "");
				String label = Lang.t(state.equals("...") ? "Pobieranie…" : state.equals("ok") ? "Pobrano" : state.equals("err") ? "Błąd, spróbuj ponownie" : "Pobierz");
				int bw = this.font.width(label) + 14;
				int bx = PAD + w - 8 - bw;
				boolean ok = state.equals("ok");
				boolean btnHover = hover && inside(this.mouseX, this.mouseY, bx, y + (h - 18) / 2, bw, 18);
				Draw.roundExact(context, bx, y + (h - 18) / 2, bw, 18, 4, ok ? Theme.alpha(Theme.SUCCESS, 0x50) : btnHover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT);
				Draw.text(context, this.font, label, bx + 7, y + (h - 8) / 2, 0xFFFFFFFF);
				int tx = PAD + 8 + 32 + 10;
				int textW = bx - tx - 10;
				Draw.text(context, this.font, Draw.fit(this.font, hit.title(), textW), tx, y + 5, Theme.TEXT);
				Draw.text(context, this.font, Draw.fit(this.font, hit.description(), textW), tx, y + 16, Theme.TEXT_3);
				Draw.text(context, this.font, Draw.fit(this.font, Lang.t("autor: ") + hit.author() + "  -  " + compact(hit.downloads()) + " " + Lang.t("pobrań"), textW), tx, y + 27, Theme.TEXT_4);
			}

			y += HIT_H;
		}
	}

	/** Liczba pobrań skrócona: 18252794 -> 18.3M. */
	private static String compact(long value) {
		if (value >= 1_000_000) {
			return String.format(Locale.ROOT, "%.1fM", value / 1_000_000.0);
		}

		return value >= 1_000 ? String.format(Locale.ROOT, "%.1fK", value / 1_000.0) : String.valueOf(value);
	}

	/** The pack.png of a pack (read once), without one the icon of packs. The frame is square and around the picture: cut corners would let it stick out. */
	private void drawPackIcon(GuiGraphics context, String id, int x, int y, int side, int fallbackColor) {
		PackIcon icon = this.packIcon(id);
		if (icon == null) {
			ModuleIcons.draw(context, "tool_packs", x + 2, y + 4, fallbackColor);
			return;
		}

		context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, icon.texture(), x, y, 0.0F, 0.0F, side, side, icon.w(), icon.h(), icon.w(), icon.h());
		Draw.outlineExact(context, x - 1, y - 1, side + 2, side + 2, 0, Theme.BORDER);
	}

	private PackIcon packIcon(String id) {
		PackIcon have = this.packIcons.get(id);
		if (have != null || !this.packIconTried.add(id)) {
			return have;
		}

		Pack pack = this.packs.get(id);
		if (pack == null) {
			return null;
		}

		//? if <26.3 {
		try (var resources = pack.open()) {
		//?} else {
		/*try (var resources = pack.openMetadata()) {
		*///?}
			var supplier = resources.getRootResource("pack.png");
			if (supplier == null) {
				return null;
			}

			try (java.io.InputStream in = supplier.get()) {
				com.mojang.blaze3d.platform.NativeImage image = com.mojang.blaze3d.platform.NativeImage.read(in);
				net.minecraft.resources.Identifier texture = net.minecraft.resources.Identifier.fromNamespaceAndPath(pl.kerf.project.AioPvp.MOD_ID, "packicon/" + Integer.toHexString(id.hashCode()) + "_" + System.nanoTime());
				PackIcon icon = new PackIcon(texture, image.getWidth(), image.getHeight());
				pl.kerf.project.render.Textures.register(texture, () -> "Kerf Client pack icon", image);
				this.packIcons.put(id, icon);
				return icon;
			}
		} catch (java.io.IOException | RuntimeException e) {
			return null;
		}
	}

	/** Ikona projektu z Modrinth (pobierana w tle) albo, gdy jej nie ma, plakietka w kolorze projektu z pierwszą literą. */
	private void drawProjectIcon(GuiGraphics context, ModrinthClient.Hit hit, int x, int y) {
		net.minecraft.resources.Identifier texture = this.icons.get(hit.id());
		if (texture == null) {
			this.requestIcon(hit);
			int color = hit.color() != 0 ? hit.color() : Theme.ACCENT;
			Draw.roundExact(context, x, y, 32, 32, 6, Theme.alpha(color, 0xB0));
			String letter = hit.title().isBlank() ? "?" : hit.title().substring(0, 1).toUpperCase(Locale.ROOT);
			Draw.text(context, this.font, letter, x + (32 - this.font.width(letter)) / 2, y + 12, 0xFFFFFFFF);
			return;
		}

		int pixels = 32 * this.iconScale();
		context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, 32, 32, pixels, pixels, pixels, pixels);
		Draw.outlineExact(context, x - 1, y - 1, 34, 34, 0, Theme.BORDER);
	}

	private int iconScale() {
		return Math.max(1, Math.round((float) this.minecraft.getWindow().getGuiScale() * pl.kerf.libs.KerfLibs.drawScale));
	}

	private void requestIcon(ModrinthClient.Hit hit) {
		if (hit.iconUrl() != null && this.iconRequested.add(hit.id())) {
			ModrinthClient.icon(hit, 32 * this.iconScale()).thenAccept(icon -> {
				if (icon != null) {
					this.iconsReady.add(icon);
				}
			});
		}
	}

	/** Zamienia pobrane ikony na tekstury w wątku gry (po kilka na klatkę). */
	private void registerIcons() {
		for (int i = 0; i < 3; i++) {
			ModrinthClient.Icon icon = this.iconsReady.poll();
			if (icon == null) {
				return;
			}

			com.mojang.blaze3d.platform.NativeImage image = new com.mojang.blaze3d.platform.NativeImage(icon.size(), icon.size(), false);
			for (int py = 0; py < icon.size(); py++) {
				for (int px = 0; px < icon.size(); px++) {
					image.setPixel(px, py, icon.argb()[py * icon.size() + px]);
				}
			}

			net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath(pl.kerf.project.AioPvp.MOD_ID, "modrinth/" + Integer.toHexString(icon.id().hashCode()) + "_" + System.nanoTime());
			pl.kerf.project.render.Textures.register(id, () -> "Kerf Client Modrinth icon", image);
			this.icons.put(icon.id(), id);
		}
	}

	@Override
	public void removed() {
		this.icons.values().forEach(id -> this.minecraft.getTextureManager().release(id));
		this.icons.clear();
		this.packIcons.values().forEach(icon -> this.minecraft.getTextureManager().release(icon.texture()));
		this.packIcons.clear();
		super.removed();
	}
	private void renderFooter(GuiGraphics context, int mouseX, int mouseY) {
		int by = this.height - 26;
		context.fill(PAD, by - 6, this.width - PAD, by - 5, Theme.DIVIDER);
		String folder = Lang.t("Otwórz folder");
		int fw = this.font.width(folder) + 16;
		boolean fh = inside(mouseX, mouseY, PAD, by, fw, 18);
		Draw.roundExact(context, PAD, by, fw, 18, 4, fh ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
		Draw.text(context, this.font, folder, PAD + 8, by + 5, Theme.TEXT_2);
		if (this.tab == TAB_RESOURCE) {
			boolean pending = this.pending();
			String apply = Lang.t("Zastosuj");
			int aw = this.font.width(apply) + 16;
			int ax = this.width - PAD - aw;
			boolean hover = pending && inside(mouseX, mouseY, ax, by, aw, 18);
			Draw.roundExact(context, ax, by, aw, 18, 4, !pending ? Theme.SURFACE_2 : hover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT);
			Draw.text(context, this.font, apply, ax + 8, by + 5, pending ? 0xFFFFFFFF : Theme.TEXT_4);
			if (pending) {
				this.status = "";
				Draw.text(context, this.font, Lang.t("Zmiany czekają: kliknij Zastosuj."), PAD + fw + 10, by + 5, Theme.WARNING);
				return;
			}
		}

		if (!this.status.isEmpty()) {
			Draw.text(context, this.font, Draw.fit(this.font, this.status, this.width - 2 * PAD - fw - 100), PAD + fw + 10, by + 5, this.statusColor);
		}
	}

	// --- wejście ---

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		if (this.split > 0) {
			return this.clickSlab(mx, my);
		}

		for (int i = 0; i < 3; i++) {
			if (inside(mx, my, this.tabX(i), 8, this.font.width(this.tabLabel(i)) + 30, 18) && this.tab != i) {
				Ui.click();
				this.openTab(i);
				return true;
			}
		}

		int by = this.height - 26;
		String folder = Lang.t("Otwórz folder");
		if (inside(mx, my, PAD, by, this.font.width(folder) + 16, 18)) {
			Ui.click();
			this.openFolder();
			return true;
		}

		if (this.tab == TAB_RESOURCE) {
			String apply = Lang.t("Zastosuj");
			int aw = this.font.width(apply) + 16;
			if (this.pending() && inside(mx, my, this.width - PAD - aw, by, aw, 18)) {
				Ui.click();
				this.apply();
				return true;
			}
		}

		if (this.tab == TAB_MODRINTH && this.clickSearchBar(mx, my)) {
			return true;
		}

		if (my < this.listTop() || my >= this.listBottom()) {
			return false;
		}

		int index = (int) Math.floor((my - this.listTop() + this.scroll.get() - (this.tab == TAB_SHADERS && !IrisBridge.present() ? 14 : 0)) / this.rowH());
		if (index < 0 || index >= this.count()) {
			return false;
		}

		int rowY = this.listTop() - Math.round(this.scroll.get()) + index * this.rowH() + (this.tab == TAB_SHADERS && !IrisBridge.present() ? 14 : 0);
		switch (this.tab) {
			case TAB_RESOURCE -> this.clickPack(mx, my, index, rowY);
			case TAB_SHADERS -> this.clickShader(index);
			default -> this.clickHit(mx, my, index, rowY);
		}

		return true;
	}

	private boolean clickSearchBar(double mx, double my) {
		int w = this.width - 2 * PAD - 124;
		String kindLabel = Lang.t(this.kind == ModrinthClient.Kind.SHADER ? "Shadery" : "Resource packi");
		if (inside(mx, my, PAD + w + 6, 32, this.font.width(kindLabel) + 14, 18)) {
			Ui.click();
			this.kind = this.kind == ModrinthClient.Kind.SHADER ? ModrinthClient.Kind.RESOURCE_PACK : ModrinthClient.Kind.SHADER;
			this.runSearch();
			return true;
		}

		int gw = this.font.width(Lang.t("Szukaj")) + 14;
		if (inside(mx, my, this.width - PAD - gw, 32, gw, 18)) {
			Ui.click();
			this.runSearch();
			return true;
		}

		return false;
	}

	private void clickPack(double mx, double my, int index, int rowY) {
		Row row = this.rows.get(index);
		if (row.locked()) {
			return;
		}

		int w = this.width - 2 * PAD - 8;
		int right = PAD + w - 8 - 20;
		boolean enabled = this.order.contains(row.id());
		if (enabled && inside(mx, my, right - 42, rowY + 4, 20, 10)) {
			this.move(row.id(), 1);
			Ui.click();
		} else if (enabled && inside(mx, my, right - 42, rowY + 14, 20, 10)) {
			this.move(row.id(), -1);
			Ui.click();
		} else if (inside(mx, my, right - 4, rowY, 28, ROW_H - 4) || inside(mx, my, PAD, rowY, w - 56, ROW_H - 4)) {
			Ui.click();
			this.togglePack(row.id());
		}
	}

	/** Przesuwa włączoną paczkę w liście (w górę = wyższy priorytet = dalej w {@link #order}). */
	private void move(String id, int delta) {
		int at = this.order.indexOf(id);
		int to = at + delta;
		if (at < 0 || to < 0 || to >= this.order.size()) {
			return;
		}

		this.order.remove(at);
		this.order.add(to, id);
		this.rebuildRows();
	}

	private void clickShader(int index) {
		if (!IrisBridge.present()) {
			this.say(Lang.t("Zainstaluj Iris, żeby włączać shadery."), Theme.WARNING);
			return;
		}

		Ui.click();
		List<String> installed = IrisBridge.installed();
		boolean ok = IrisBridge.apply(index == 0 ? null : installed.get(index - 1));
		this.say(ok ? Lang.t("Przełączono shadery.") : Lang.t("Iris nie odpowiedział."), ok ? Theme.SUCCESS : Theme.DANGER);
	}

	private void clickHit(double mx, double my, int index, int rowY) {
		ModrinthClient.Hit hit = this.hits.get(index);
		String state = this.installState.getOrDefault(hit.id(), "");
		if (state.equals("...") || state.equals("ok")) {
			return;
		}

		int w = this.width - 2 * PAD - 8;
		String label = Lang.t(state.equals("err") ? "Błąd, spróbuj ponownie" : "Pobierz");
		int bw = this.font.width(label) + 14;
		if (inside(mx, my, PAD + w - 8 - bw, rowY + (HIT_H - 4 - 18) / 2, bw, 18)) {
			Ui.click();
			this.install(hit);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		int max = Math.max(0, this.count() * this.rowH() - (this.listBottom() - this.listTop()));
		this.scrollTarget = Math.max(0.0, Math.min(max, this.scrollTarget - verticalAmount * this.rowH()));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		//? if <26.3 {
		boolean enter = input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER;
		//?} else {
		/*boolean enter = input.key() == InputConstants.KEY_RETURN || input.key() == InputConstants.KEY_NUMPADENTER;
		*///?}
		if (enter && this.tab == TAB_MODRINTH && this.getFocused() == this.search) {
			this.runSearch();
			return true;
		}

		return super.keyPressed(input);
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}
}
