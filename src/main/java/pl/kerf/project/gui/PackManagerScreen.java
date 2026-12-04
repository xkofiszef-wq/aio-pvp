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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
import pl.kerf.project.Lang;
import pl.kerf.project.gui.theme.Anim;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.Theme;
import pl.kerf.project.gui.theme.Tip;
import pl.kerf.project.packs.IrisBridge;
import pl.kerf.project.packs.ModrinthClient;

/**
 * Pack Manager: resource packi (włączanie, kolejność), shader packi (przez Iris, jeśli jest) i wyszukiwarka
 * Modrinth z pobieraniem. Otwiera się jako strona w oknie menu. Zmiany resource packów czekają na "Zastosuj",
 * bo przeładowanie zasobów trwa kilka sekund.
 */
public class PackManagerScreen extends Screen implements MenuScale.Scaled {
	private static final int PAD = 10;
	private static final int ROW_H = 34;
	private static final int TAB_RESOURCE = 0;
	private static final int TAB_SHADERS = 1;
	private static final int TAB_MODRINTH = 2;

	private record Row(String id, String title, String description, boolean locked) {
	}

	private final Screen parent;
	private int tab;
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

	// Modrinth.
	private EditBox search;
	private ModrinthClient.Kind kind = ModrinthClient.Kind.RESOURCE_PACK;
	private volatile List<ModrinthClient.Hit> hits = List.of();
	private volatile boolean searching;
	private volatile String searchError = "";
	private final Map<String, String> installState = new HashMap<>();
	private volatile boolean reloadPacks;

	public PackManagerScreen(Screen parent) {
		super(Component.literal(Lang.t("Pack Manager")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.search = new EditBox(this.font, PAD + 22, 36, this.width - 2 * PAD - 22 - 130, 10, Component.literal(Lang.t("Szukaj")));
		this.search.setBordered(false);
		this.search.setMaxLength(60);
		this.search.setHint(Component.literal(Lang.t("Szukaj na Modrinth…")).withColor(Theme.TEXT_4 & 0xFFFFFF));
		this.search.visible = this.tab == TAB_MODRINTH;
		this.addRenderableWidget(this.search);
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

	private int listTop() {
		return this.tab == TAB_MODRINTH ? 58 : 34;
	}

	private int listBottom() {
		return this.height - 34;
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
	//?} else {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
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
		this.search.visible = this.tab == TAB_MODRINTH;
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
		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?}
		Tip.render(context, mouseX, mouseY);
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
		float t = this.toggles.computeIfAbsent(row.id(), id -> new Anim(enabled ? 1.0F : 0.0F, 16.0F)).to(enabled);
		Ui.card(context, x, y, w, ROW_H - 4, hover);
		ModuleIcons.draw(context, "tool_packs", x + 8, y + (ROW_H - 4 - 16) / 2, Theme.mix(Theme.TEXT_3, Theme.ACCENT, t));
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

		for (ModrinthClient.Hit hit : this.hits) {
			if (y + ROW_H >= top && y < bottom) {
				int w = this.width - 2 * PAD - 8;
				boolean hover = inside(this.mouseX, this.mouseY, PAD, y, w, ROW_H - 4) && this.mouseY >= top && this.mouseY < bottom;
				Ui.card(context, PAD, y, w, ROW_H - 4, hover);
				String state = this.installState.getOrDefault(hit.id(), "");
				String label = Lang.t(state.equals("...") ? "Pobieranie…" : state.equals("ok") ? "Pobrano" : state.equals("err") ? "Błąd, spróbuj ponownie" : "Pobierz");
				int bw = this.font.width(label) + 14;
				int bx = PAD + w - 8 - bw;
				boolean ok = state.equals("ok");
				boolean btnHover = hover && inside(this.mouseX, this.mouseY, bx, y + 6, bw, 18);
				Draw.roundExact(context, bx, y + 6, bw, 18, 4, ok ? Theme.alpha(Theme.SUCCESS, 0x50) : btnHover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT);
				Draw.text(context, this.font, label, bx + 7, y + 11, 0xFFFFFFFF);
				int textW = bx - (PAD + 12) - 8;
				String title = hit.title() + "  " + Lang.t("autor: ") + hit.author() + "  " + hit.downloads() + " " + Lang.t("pobrań");
				Draw.text(context, this.font, Draw.fit(this.font, title, textW), PAD + 12, y + 6, Theme.TEXT);
				Draw.text(context, this.font, Draw.fit(this.font, hit.description(), textW), PAD + 12, y + 17, Theme.TEXT_3);
			}

			y += ROW_H;
		}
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

		for (int i = 0; i < 3; i++) {
			if (inside(mx, my, this.tabX(i), 8, this.font.width(this.tabLabel(i)) + 30, 18) && this.tab != i) {
				Ui.click();
				this.tab = i;
				this.scrollTarget = 0.0;
				this.scroll.set(0.0F);
				this.search.visible = i == TAB_MODRINTH;
				if (i == TAB_MODRINTH && this.hits.isEmpty() && !this.searching) {
					this.runSearch();
				}

				return true;
			}
		}

		int by = this.height - 26;
		String folder = Lang.t("Otwórz folder");
		if (inside(mx, my, PAD, by, this.font.width(folder) + 16, 18)) {
			Ui.click();
			Path dir = this.tab == TAB_SHADERS || this.tab == TAB_MODRINTH && this.kind == ModrinthClient.Kind.SHADER
				? IrisBridge.folder() : this.minecraft.getResourcePackDirectory();
			try {
				pl.kerf.project.packs.FolderOpener.open(dir);
			} catch (java.io.IOException e) {
				this.say(Lang.t("Nie udało się otworzyć folderu."), Theme.DANGER);
			}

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

		int index = (int) Math.floor((my - this.listTop() + this.scroll.get() - (this.tab == TAB_SHADERS && !IrisBridge.present() ? 14 : 0)) / ROW_H);
		if (index < 0 || index >= this.count()) {
			return false;
		}

		int rowY = this.listTop() - Math.round(this.scroll.get()) + index * ROW_H + (this.tab == TAB_SHADERS && !IrisBridge.present() ? 14 : 0);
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
			if (enabled) {
				this.order.remove(row.id());
			} else {
				this.order.add(row.id());
			}

			this.rebuildRows();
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
		if (inside(mx, my, PAD + w - 8 - bw, rowY + 6, bw, 18)) {
			Ui.click();
			this.install(hit);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		int max = Math.max(0, this.count() * ROW_H - (this.listBottom() - this.listTop()));
		this.scrollTarget = Math.max(0.0, Math.min(max, this.scrollTarget - verticalAmount * ROW_H));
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
