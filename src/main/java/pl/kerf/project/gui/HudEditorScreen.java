package pl.kerf.project.gui;

import pl.kerf.project.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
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
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.ScalePreview;
import pl.kerf.libs.gui.Selection;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Modules;

/**
 * Edytor HUD-u. Na ekranie są elementy HUD-u z ramkami, wymiarami i uchwytami w rogach. Mały przycisk
 * "+ HUDs" otwiera okienko z kafelkami (podgląd na żywo): klik dodaje/usuwa element, przeciągnięcie stawia go na ekranie.
 */
public class HudEditorScreen extends Screen {
	private static final int SNAP = 4;
	private static final int HANDLE = 5;
	private static final int TILE_H = 42;
	private static final String HINT = "Przeciągnij  ·  rogi: rozmiar  ·  kółko: skala  ·  PPM: reset  ·  strzałki: 1 px  ·  G: siatka  ·  S: przyciąganie  ·  Shift+klik: wiele  ·  P: skale GUI";
	private static boolean snapping = true;
	private static boolean grid;
	private static boolean scalePreview;
	private static boolean pickerOpen;
	/** The list of the new menu opens by itself the first time, when the window has room for it. */
	private static boolean pickerTouched;

	private final Screen parent;
	private final List<EditorElement> elements = new ArrayList<>();
	/** Zaznaczone elementy (Shift+klik dodaje); selected to główny z nich, do którego należą narożniki rozmiaru. */
	private final Selection<EditorElement> picked = new Selection<>();
	private EditorElement selected;
	private EditorElement dragging;
	private float grabX;
	private float grabY;
	/** Zmiana rozmiaru: przeciągany róg (0..3) i stały, przeciwległy punkt. */
	private int resizeCorner = -1;
	private float fixedX;
	private float fixedY;
	private float startScale;
	private float startCornerX;
	private float startCornerY;
	private Float guideX;
	private Float guideY;
	private final long openedAt = System.currentTimeMillis();

	// Okienko HUDs.
	private EditBox search;
	private double pickerScroll;
	private HudModule pressedTile;
	private HudModule placing;
	private double pressX;
	private double pressY;

	/** Otwiera lub zamyka okienko HUDs (np. żeby edytor otworzył się od razu z nim). */
	public static void setPickerOpen(boolean open) {
		pickerOpen = open;
		pickerTouched = true;
	}

	public HudEditorScreen(Screen parent) {
		super(Component.literal(Lang.t("Edytor HUD")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.elements.clear();
		this.undo.clear();
		if (Theme.slab && !pickerTouched) {
			pickerOpen = this.width >= 600;
		}

		for (HudModule module : Modules.HUD) {
			this.elements.add(new EditorElement.Hud(module));
		}

		this.elements.add(new EditorElement.Title());
		this.elements.add(new EditorElement.Actionbar());
		this.elements.add(new EditorElement.Scoreboard());
		this.elements.add(new EditorElement.Bossbar());
		this.elements.add(new EditorElement.TabList());

		String query = this.search == null ? "" : this.search.getValue();
		this.search = Fields.plain(this.font, "Szukaj", Theme.slab ? "Szukaj elementów" : "Szukaj HUD-ów…", 32);
		this.search.setRectangle(100, 12, 0, 0);
		this.search.setValue(query);
		this.search.setTextColor(Theme.TEXT);
		this.search.setResponder(text -> this.pickerScroll = 0.0);
		this.addRenderableWidget(this.search);
		this.layoutPicker();
	}

	// --- okienko HUDs: geometria ---

	/** Przycisk HUDs: sama ikona na prawej krawędzi, w połowie wysokości ekranu. */
	private static final int HUDS_SIZE = 17;
	/** Width of the tab that slides the list in and out in the new menu. */
	private static final int HUDS_W = 14;

	private int hudsX() {
		if (Theme.slab) {
			return this.width - (pickerOpen ? this.pickerW() : 0) - HUDS_W;
		}

		return this.width - HUDS_SIZE - 4;
	}

	private int hudsY() {
		if (Theme.slab) {
			return this.pickerY() + 12;
		}

		return this.height / 2 - HUDS_SIZE / 2;
	}

	private int pickerW() {
		if (Theme.slab) {
			return this.width < 600 ? 140 : 180;
		}

		return Math.min(180, this.width - HUDS_SIZE - 20);
	}

	/** Panel otwiera się tuż obok przycisku, żeby go nie zasłaniać. */
	private int pickerX() {
		if (Theme.slab) {
			return this.width - this.pickerW();
		}

		return this.hudsX() - this.pickerW() - 4;
	}

	private int pickerY() {
		return Theme.slab ? 40 : 24;
	}

	private int pickerH() {
		if (Theme.slab) {
			return this.height - this.pickerY() - 40;
		}

		return Math.min(210, this.height - this.pickerY() - 8);
	}

	private int tilesTop() {
		return this.pickerY() + 50;
	}

	private int tilesBottom() {
		return this.pickerY() + this.pickerH() - 6;
	}

	private int columns() {
		return !Theme.slab && this.pickerW() >= 150 ? 2 : 1;
	}

	private int tileH() {
		return Theme.slab ? 20 : TILE_H;
	}

	private int tileGap() {
		return Theme.slab ? 0 : 6;
	}

	private int tileW() {
		return (this.pickerW() - 16 - (this.columns() - 1) * 6) / this.columns();
	}

	private void layoutPicker() {
		pl.kerf.project.render.Compat.visible(this.search, pickerOpen);
		this.search.setX(this.pickerX() + (Theme.slab ? 30 : 22));
		this.search.setY(this.pickerY() + (Theme.slab ? 14 : 18));
		this.search.setWidth(this.pickerW() - (Theme.slab ? 44 : 34));
		if (!pickerOpen && this.getFocused() == this.search) {
			this.setFocused(null);
		}
	}

	private boolean overPicker(double mx, double my) {
		return pickerOpen && Ui.inside(mx, my, this.pickerX(), this.pickerY(), this.pickerW(), this.pickerH());
	}

	private boolean overHudsButton(double mx, double my) {
		return Ui.inside(mx, my, this.hudsX(), this.hudsY(), Theme.slab ? HUDS_W : HUDS_SIZE, Theme.slab ? 28 : HUDS_SIZE);
	}

	private List<HudModule> pickerModules() {
		String query = this.search.getValue().trim().toLowerCase(Locale.ROOT);
		List<HudModule> list = new ArrayList<>();
		for (HudModule module : Modules.HUD) {
			if (query.isEmpty() || module.name.toLowerCase(Locale.ROOT).contains(query) || module.description.toLowerCase(Locale.ROOT).contains(query)) {
				list.add(module);
			}
		}

		return list;
	}

	private int tileX(int index) {
		return this.pickerX() + 8 + index % this.columns() * (this.tileW() + 6);
	}

	private int tileY(int index) {
		return this.tilesTop() + index / this.columns() * (this.tileH() + this.tileGap()) - (int) this.pickerScroll;
	}

	private HudModule tileAt(double mx, double my) {
		if (my < this.tilesTop() || my >= this.tilesBottom()) {
			return null;
		}

		List<HudModule> modules = this.pickerModules();
		for (int i = 0; i < modules.size(); i++) {
			if (Ui.inside(mx, my, this.tileX(i), this.tileY(i), this.tileW(), this.tileH())) {
				return modules.get(i);
			}
		}

		return null;
	}

	private void clampPickerScroll() {
		int rows = (this.pickerModules().size() + this.columns() - 1) / this.columns();
		int content = rows * (this.tileH() + this.tileGap()) - this.tileGap();
		int max = Math.max(0, content - (this.tilesBottom() - this.tilesTop()));
		this.pickerScroll = Math.max(0.0, Math.min(max, this.pickerScroll));
	}

	// --- undo ---

	private final java.util.ArrayDeque<List<float[]>> undo = new java.util.ArrayDeque<>();

	private List<float[]> state() {
		return this.elements.stream().map(EditorElement::state).toList();
	}

	private static boolean same(List<float[]> a, List<float[]> b) {
		return java.util.Arrays.deepEquals(a.toArray(), b.toArray());
	}

	/** Called before every change; a state that turns out to be the same as the next one is skipped by {@link #undo}. */
	private void remember() {
		List<float[]> now = this.state();
		if (this.undo.isEmpty() || !same(this.undo.peek(), now)) {
			this.undo.push(now);
			if (this.undo.size() > 100) {
				this.undo.removeLast();
			}
		}
	}

	private boolean canUndo() {
		return this.undo.size() > 1 || !this.undo.isEmpty() && !same(this.undo.peek(), this.state());
	}

	private void undo() {
		List<float[]> now = this.state();
		while (!this.undo.isEmpty()) {
			List<float[]> before = this.undo.pop();
			if (!same(before, now)) {
				for (int i = 0; i < before.size(); i++) {
					this.elements.get(i).restore(before.get(i));
				}

				return;
			}
		}
	}

	// --- panels of the new menu ---

	/** A clickable place of the panels; filled while drawing, read by the clicks. */
	private record Spot(String id, int x, int y, int w, int h, Runnable action) {
	}

	private final List<Spot> spots = new ArrayList<>();

	/** Opacity of what slab() and button() draw now: the chip turns see-through while its element is being moved. */
	private float fade = 1.0F;
	private final pl.kerf.libs.theme.Anim chipFade = new pl.kerf.libs.theme.Anim(1.0F, 18.0F);

	private int faded(int color) {
		return Theme.alpha(color, Math.round((color >>> 24) * this.fade));
	}

	/** Text fades less than its background, so the position can be read while moving. */
	private int fadedText(int color) {
		return Theme.alpha(color, Math.round((color >>> 24) * (0.6F + 0.4F * this.fade)));
	}

	private void slab(GuiGraphics context, int x, int y, int w, int h, int corners, int color) {
		// The dark layers below would show through a see-through slab.
		if (Theme.depth && this.fade > 0.99F) {
			Draw.shadow(context, x, y + 1, w, h, 2, 6);
			Draw.cut(context, x, y + 2, w, h, 5, corners, Theme.EDGE);
		}

		Draw.cut(context, x, y, w, h, 5, corners, this.faded(color));
	}

	private int button(GuiGraphics context, String id, String label, int x, int y, int w, int h, int mouseX, int mouseY, boolean primary, boolean enabled, Runnable action) {
		boolean hover = enabled && Ui.inside(mouseX, mouseY, x, y, w, h);
		int fill = !enabled ? Theme.alpha(Theme.CTL, 0x70) : primary ? hover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT : hover ? Theme.CTL_2 : Theme.CTL;
		Draw.raised(context, x, y, w, h, 3, this.faded(fill));
		Draw.text(context, this.font, label, x + (w - this.font.width(label) + 1) / 2, y + h / 2 - 4, this.faded(!enabled ? Theme.TEXT_4 : primary ? Theme.ON_ACCENT : Theme.TEXT));
		if (enabled) {
			this.spots.add(new Spot(id, x, y, w, h, action));
		}

		return x + w + 5;
	}

	private void renderSlabs(GuiGraphics context, int mouseX, int mouseY) {
		this.spots.clear();
		if (this.selected != null && this.selected.visible() && this.selected.movable()) {
			this.fade = this.chipFade.to(this.dragging == null ? 1.0F : 0.45F);
			this.renderChip(context, mouseX, mouseY, this.selected);
			this.fade = 1.0F;
		}

		// Moving an element: nothing may cover the place where it goes.
		if (this.dragging == null) {
			this.renderBar(context, mouseX, mouseY);
		}

		int tx = this.hudsX();
		int ty = this.hudsY();
		boolean over = this.overHudsButton(mouseX, mouseY);
		if (pickerOpen) {
			this.renderDock(context, mouseX, mouseY);
		}

		Draw.cut(context, tx, ty, HUDS_W, 28, 4, Draw.TL | Draw.BL, over ? Theme.PAGE : Theme.LIST);
		// Arrow made of steps: points to where the list goes.
		for (int i = 0; i < 4; i++) {
			int column = pickerOpen ? i : 3 - i;
			context.fill(tx + 5 + i, ty + 10 + column, tx + 6 + i, ty + 18 - column, over ? Theme.TEXT : Theme.TEXT_2);
		}
	}

	/** How far the player moved the bar from the top middle, to reach the elements under it. */
	private static int barX;
	private static int barY;
	private boolean barDragged;
	private double barMoveX;
	private double barMoveY;

	private void renderBar(GuiGraphics context, int mouseX, int mouseY) {
		String[] labels = {Lang.t("Siatka"), Lang.t("Cofnij"), Lang.t("Resetuj wszystko"), Lang.t("Gotowe")};
		boolean[] enabled = {true, this.canUndo(), true, true};
		Runnable[] actions = {() -> grid = !grid, this::undo, this::resetAll, this::onClose};
		String title = Lang.t("Edytor HUD");
		int titleW = this.width < 380 ? 0 : this.font.width(title) + 12;
		int w = 30 + titleW + 4;
		for (String label : labels) {
			w += this.font.width(label) + 21;
		}

		int x = Math.max(0, Math.min(this.width - w, (this.width - w) / 2 + barX));
		int y = Math.max(0, Math.min(this.height - 29, 6 + barY));
		this.spots.add(new Spot("bar", x, y, w, 27, () -> this.barDragged = true));
		this.slab(context, x, y, w, 27, Draw.TR | Draw.BL, Theme.PAGE);
		ModuleIcons.styledAt(context, "tool_hud_editor", x + 16, y + 13, 18, 18, 1.0F);
		if (titleW > 0) {
			Draw.text(context, this.font, title, x + 30, y + 9, Theme.TEXT);
		}

		int bx = x + 30 + titleW;
		for (int i = 0; i < labels.length; i++) {
			int bw = this.font.width(labels[i]) + 16;
			bx = this.button(context, new String[] {"grid", "undo", "reset", "done"}[i], labels[i], bx, y + 5, bw, 17, mouseX, mouseY, i == 3, enabled[i], actions[i]);
			if (i == 0 && grid) {
				context.fill(bx - 5 - bw + 3, y + 19, bx - 5 - 6, y + 20, Theme.ACCENT);
			}
		}
	}

	private void resetAll() {
		this.remember();
		this.elements.forEach(EditorElement::reset);
	}

	/** Name, place, scale and settings of the chosen element, next to it. */
	private void renderChip(GuiGraphics context, int mouseX, int mouseY, EditorElement element) {
		String place = "X " + Math.round(element.x()) + "  Y " + Math.round(element.y());
		String scale = Math.round(element.scale() * 100.0F) + "%";
		String settings = Lang.t("Ustawienia");
		HudModule module = element instanceof EditorElement.Hud hud ? hud.module : null;
		int nameX = module == null ? 7 : 24;
		int placeX = nameX + this.font.width(element.name) + 7;
		int minusX = placeX + this.font.width("X 0000  Y 0000") + 2;
		int plusX = minusX + 12 + 29;
		int w = plusX + 12 + 5 + (module == null ? 0 : this.font.width(settings) + 13);
		int right = this.width - (pickerOpen ? this.pickerW() + HUDS_W : 0) - 4;
		int x = Math.max(4, Math.min(right - w, Math.round(element.x() + element.w() / 2.0F) - w / 2));
		int y = Math.round(element.y()) - 27;
		if (y < 40) {
			y = Math.round(element.y() + element.h()) + 7;
		}

		if (y + 21 > this.height) {
			y = Math.max(40, this.height - 60);
		}

		this.spots.add(new Spot("chip", x, y, w, 20, null));
		this.slab(context, x, y, w, 20, Draw.TR | Draw.BL, Theme.PAGE);
		if (module != null) {
			ModuleIcons.styledAt(context, module.id, x + 13, y + 10, 15, 15, this.fade);
		}

		Draw.text(context, this.font, element.name, x + nameX, y + 6, this.fadedText(Theme.TEXT));
		Draw.text(context, this.font, place, x + placeX, y + 6, this.fadedText(Theme.TEXT));
		this.button(context, "minus", "-", x + minusX, y + 4, 12, 12, mouseX, mouseY, false, element.scale() > element.minScale() + 0.01F, () -> {
			this.remember();
			this.changeScale(element, -0.05F);
		});
		Draw.text(context, this.font, scale, x + minusX + 12 + (29 - this.font.width(scale)) / 2, y + 6, this.fadedText(Theme.TEXT_2));
		this.button(context, "plus", "+", x + plusX, y + 4, 12, 12, mouseX, mouseY, false, element.scale() < element.maxScale() - 0.01F, () -> {
			this.remember();
			this.changeScale(element, 0.05F);
		});
		if (module != null) {
			this.button(context, "settings", settings, x + plusX + 16, y + 3, this.font.width(settings) + 10, 14, mouseX, mouseY, false, true, () -> this.openSettings(module));
		}
	}

	private void openSettings(HudModule module) {
		ConfigManager.save();
		SettingsScreen.select(module);
		Screen menu = this.parent instanceof KerfMenu ? this.parent : PanelScreen.open(this.parent);
		//? if <26.2 {
		this.minecraft.setScreen(menu);
		//?} else {
		/*this.minecraft.gui.setScreen(menu);
		*///?}
	}

	private void renderDock(GuiGraphics context, int mouseX, int mouseY) {
		int x = this.pickerX();
		int y = this.pickerY();
		int w = this.pickerW();
		this.slab(context, x, y, w, this.pickerH(), Draw.BL, Theme.LIST);
		Draw.cut(context, x + 10, y + 9, w - 20, 20, 5, Draw.TR | Draw.BL, Theme.RAIL);
		ModuleIcons.drawSized(context, ModuleIcons.texture("tool_search"), x + 15, y + 14, 10, this.getFocused() == this.search ? Theme.TEXT : Theme.TEXT_3);
		Draw.text(context, this.font, Draw.fit(this.font, Lang.t("Przeciągnij na ekran"), w - 24), x + 12, y + 37, Theme.TEXT_3);
		List<HudModule> modules = this.pickerModules();
		this.clampPickerScroll();
		int top = this.tilesTop();
		int bottom = this.tilesBottom();
		context.enableScissor(x, top, x + w, bottom);
		for (int i = 0; i < modules.size(); i++) {
			HudModule module = modules.get(i);
			int ty = this.tileY(i);
			if (ty + 20 < top || ty > bottom) {
				continue;
			}

			boolean hover = this.dragging == null && mouseY >= top && mouseY < bottom && Ui.inside(mouseX, mouseY, this.tileX(i), ty, this.tileW(), 20);
			boolean chosen = this.selected instanceof EditorElement.Hud hud && hud.module == module;
			if (hover || chosen) {
				Draw.cut(context, x + 8, ty, w - 8, 20, 4, Draw.TL | Draw.BL, chosen ? Theme.PAGE : Theme.INSET);
			}

			ModuleIcons.styledAt(context, module.id, x + 23, ty + 10, hover || chosen ? 19 : 17, 17, module.on() ? 1.0F : 0.5F);
			Draw.text(context, this.font, Draw.fit(this.font, module.name, w - 76), x + 38, ty + 6, module.on() ? Theme.TEXT : Theme.TEXT_3);
			Draw.toggle(context, x + w - 30, ty + 5, this.toggles.computeIfAbsent(module, key -> new pl.kerf.libs.theme.Anim(module.on() ? 1.0F : 0.0F, 32.0F)).to(module.on()));
		}

		context.disableScissor();
	}

	private final java.util.Map<HudModule, pl.kerf.libs.theme.Anim> toggles = new java.util.HashMap<>();

	/** True when the click belongs to the bar or to the chip of the chosen element. */
	private boolean clickSlabs(double mx, double my) {
		for (int i = this.spots.size() - 1; i >= 0; i--) {
			Spot spot = this.spots.get(i);
			if (Ui.inside(mx, my, spot.x, spot.y, spot.w, spot.h)) {
				if (spot.action != null) {
					if (!spot.id.equals("bar")) {
						Ui.click();
					}

					spot.action.run();
				}

				return true;
			}
		}

		return false;
	}

	/** Middle of a named place for the game test: "grid", "undo", "reset", "done", "minus", "plus", "settings". */
	public double[] spotForTest(String id) {
		for (Spot spot : this.spots) {
			if (spot.id.equals(id)) {
				return new double[] {spot.x + spot.w / 2.0, spot.y + spot.h / 2.0};
			}
		}

		throw new IllegalArgumentException(id);
	}

	public void pickForTest(HudModule module) {
		this.pick(this.elementOf(module));
	}

	public float[] middleForTest(HudModule module) {
		EditorElement element = this.elementOf(module);
		return new float[] {element.x() + element.w() / 2.0F, element.y() + element.h() / 2.0F};
	}

	// --- elementy: geometria ---

	private EditorElement at(double x, double y) {
		if (this.overPicker(x, y)) {
			return null;
		}

		// Od końca listy: element narysowany później leży wyżej, więc ma pierwszeństwo.
		for (int i = this.elements.size() - 1; i >= 0; i--) {
			EditorElement element = this.elements.get(i);
			if (element.visible() && element.movable()
				&& Ui.inside(x, y, (int) element.x(), (int) element.y(), (int) Math.ceil(element.w()), (int) Math.ceil(element.h()))) {
				return element;
			}
		}

		return null;
	}

	private static float cornerX(EditorElement element, int corner) {
		return corner % 2 == 0 ? element.x() : element.x() + element.w();
	}

	private static float cornerY(EditorElement element, int corner) {
		return corner < 2 ? element.y() : element.y() + element.h();
	}

	private int cornerAt(EditorElement element, double mx, double my) {
		if (element == null || !element.visible() || !element.movable()) {
			return -1;
		}

		for (int corner = 0; corner < 4; corner++) {
			if (Math.abs(mx - cornerX(element, corner)) <= HANDLE && Math.abs(my - cornerY(element, corner)) <= HANDLE) {
				return corner;
			}
		}

		return -1;
	}

	private EditorElement elementOf(HudModule module) {
		for (EditorElement element : this.elements) {
			if (element instanceof EditorElement.Hud hud && hud.module == module) {
				return element;
			}
		}

		return null;
	}

	// --- przyciąganie ---

	/** Linie, do których przyciągamy w osi X: krawędzie i środek ekranu, hotbar oraz krawędzie innych elementów. */
	private List<Float> targetsX(EditorElement moving) {
		List<Float> targets = new ArrayList<>(List.of(0.0F, this.width / 2.0F, (float) this.width, this.width / 2.0F - 91.0F, this.width / 2.0F + 91.0F));
		for (EditorElement element : this.elements) {
			if (element != moving && element.visible()) {
				targets.add(element.x());
				targets.add(element.x() + element.w());
				targets.add(element.x() + element.w() / 2.0F);
			}
		}

		return targets;
	}

	private List<Float> targetsY(EditorElement moving) {
		List<Float> targets = new ArrayList<>(List.of(0.0F, this.height / 2.0F, (float) this.height, this.height - 22.0F));
		for (EditorElement element : this.elements) {
			if (element != moving && element.visible()) {
				targets.add(element.y());
				targets.add(element.y() + element.h());
				targets.add(element.y() + element.h() / 2.0F);
			}
		}

		return targets;
	}

	/** Przesunięcie, które dosuwa najbliższą krawędź lub środek elementu do linii, albo null. */
	private static Float snapOffset(float start, float size, List<Float> targets) {
		Float best = null;
		for (float line : new float[] {start, start + size / 2.0F, start + size}) {
			for (float target : targets) {
				float diff = target - line;
				if (Math.abs(diff) <= SNAP && (best == null || Math.abs(diff) < Math.abs(best))) {
					best = diff;
				}
			}
		}

		return best;
	}

	private static Float guideLine(float start, float size, List<Float> targets) {
		for (float line : new float[] {start, start + size / 2.0F, start + size}) {
			for (float target : targets) {
				if (Math.abs(target - line) < 0.01F) {
					return target;
				}
			}
		}

		return null;
	}

	private void moveElement(EditorElement element, float x, float y) {
		this.guideX = null;
		this.guideY = null;
		if (snapping) {
			List<Float> tx = this.targetsX(element);
			List<Float> ty = this.targetsY(element);
			Float dx = snapOffset(x, element.w(), tx);
			Float dy = snapOffset(y, element.h(), ty);
			if (dx != null) {
				x += dx;
				this.guideX = guideLine(x, element.w(), tx);
			}

			if (dy != null) {
				y += dy;
				this.guideY = guideLine(y, element.h(), ty);
			}
		}

		if (grid && this.guideX == null) {
			x = Math.round(x / 10.0F) * 10.0F;
		}

		if (grid && this.guideY == null) {
			y = Math.round(y / 10.0F) * 10.0F;
		}

		element.setTopLeft(Math.max(0.0F, Math.min(this.width - element.w(), x)), Math.max(0.0F, Math.min(this.height - element.h(), y)));
	}

	private void resizeDragged(double mx, double my) {
		EditorElement element = this.dragging;
		// Rzut kursora na przekątną elementu: płynna skala niezależnie od kierunku ruchu.
		float vx = this.startCornerX - this.fixedX;
		float vy = this.startCornerY - this.fixedY;
		float length = vx * vx + vy * vy;
		if (length < 1.0F) {
			return;
		}

		float ratio = (float) (((mx - this.fixedX) * vx + (my - this.fixedY) * vy) / length);
		float scale = Math.max(element.minScale(), Math.min(element.maxScale(), this.startScale * ratio));
		element.setScaleAround(Math.round(scale * 20.0F) / 20.0F, this.fixedX, this.fixedY);
	}

	private void changeScale(EditorElement element, float delta) {
		float scale = Math.max(element.minScale(), Math.min(element.maxScale(), element.scale() + delta));
		// Skalowanie względem środka, żeby element nie "uciekał" spod kursora.
		element.setScaleAround(scale, element.x() + element.w() / 2.0F, element.y() + element.h() / 2.0F);
	}

	/** Stawia element z kafelka pod kursorem (włącza go, jeśli był wyłączony). */
	private void placeFromTile(HudModule module, double mx, double my) {
		if (!module.on()) {
			module.setEnabled(true);
		}

		// Element jeszcze nie był narysowany, więc rozmiar liczymy z jego zawartości.
		module.boundsW = module.width(this.minecraft, true) * module.scale;
		module.boundsH = module.height(this.minecraft, true) * module.scale;
		EditorElement element = this.elementOf(module);
		if (element != null && element.movable()) {
			this.moveElement(element, (float) mx - element.w() / 2.0F, (float) my - element.h() / 2.0F);
			this.pick(element);
		}
	}

	// --- wejście ---

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		//? if <26.3 {
		if (this.overHudsButton(mx, my) && click.button() == 0) {
		//?} else {
		/*if (this.overHudsButton(mx, my) && ModuleKeys.button(click.button()) == 0) {
		*///?}
			pickerOpen = !pickerOpen;
			pickerTouched = true;
			this.layoutPicker();
			return true;
		}

		if (Theme.slab && !this.overPicker(mx, my) && this.clickSlabs(mx, my)) {
			return true;
		}

		this.remember();
		if (this.overPicker(mx, my)) {
			if (!Theme.slab && Ui.inside(mx, my, this.pickerX() + this.pickerW() - 16, this.pickerY() + 3, 12, 12)) {
				pickerOpen = false;
				this.layoutPicker();
				return true;
			}

			if (super.mouseClicked(click, doubled)) {
				return true;
			}

			HudModule tile = this.tileAt(mx, my);
			//? if <26.3 {
			if (tile != null && click.button() == 0) {
			//?} else {
			/*if (tile != null && ModuleKeys.button(click.button()) == 0) {
			*///?}
				this.pressedTile = tile;
				this.pressX = mx;
				this.pressY = my;
			}

			return true;
		}

		int corner = this.cornerAt(this.selected, mx, my);
		//? if <26.3 {
		if (corner >= 0 && click.button() == 0) {
		//?} else {
		/*if (corner >= 0 && ModuleKeys.button(click.button()) == 0) {
		*///?}
			EditorElement element = this.selected;
			this.dragging = element;
			this.resizeCorner = corner;
			this.fixedX = cornerX(element, 3 - corner);
			this.fixedY = cornerY(element, 3 - corner);
			this.startCornerX = cornerX(element, corner);
			this.startCornerY = cornerY(element, corner);
			this.startScale = element.scale();
			return true;
		}

		EditorElement element = this.at(mx, my);
		if (element != null && click.hasShiftDown()) {
			this.picked.shiftClick(element);
			this.selected = this.picked.primary();
			return true;
		}

		this.pick(element);
		if (element == null) {
			return super.mouseClicked(click, doubled);
		}

		//? if <26.3 {
		if (click.button() == 1) {
		//?} else {
		/*if (ModuleKeys.button(click.button()) == 1) {
		*///?}
			element.reset();
		//? if <26.3 {
		} else if (click.button() == 0) {
		//?} else {
		/*} else if (ModuleKeys.button(click.button()) == 0) {
		*///?}
			this.dragging = element;
			this.resizeCorner = -1;
			this.grabX = (float) mx - element.x();
			this.grabY = (float) my - element.y();
		}

		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.barDragged) {
			this.barMoveX += offsetX;
			this.barMoveY += offsetY;
			barX += (int) this.barMoveX;
			barY += (int) this.barMoveY;
			this.barMoveX %= 1.0;
			this.barMoveY %= 1.0;
			return true;
		}

		if (this.pressedTile != null) {
			if (this.placing == null && Math.hypot(click.x() - this.pressX, click.y() - this.pressY) > 4.0) {
				this.placing = this.pressedTile;
			}

			if (this.placing != null) {
				this.placeFromTile(this.placing, click.x(), click.y());
			}

			return true;
		}

		if (this.dragging != null) {
			if (this.resizeCorner >= 0) {
				this.resizeDragged(click.x(), click.y());
			} else {
				EditorElement lead = this.dragging;
				float beforeX = lead.x();
				float beforeY = lead.y();
				this.moveElement(lead, (float) click.x() - this.grabX, (float) click.y() - this.grabY);
				// Reszta zaznaczonych jedzie o to samo przesunięcie co główny (po przyciąganiu), każdy w granicach ekranu.
				float dx = lead.x() - beforeX;
				float dy = lead.y() - beforeY;
				if (dx != 0.0F || dy != 0.0F) {
					for (EditorElement other : this.picked.all()) {
						if (other != lead) {
							this.shift(other, dx, dy);
						}
					}
				}
			}

			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (this.pressedTile != null && this.placing == null) {
			// Zwykły klik w kafelek: dodaj albo usuń element. In the new menu a click next to the switch only chooses an element that is on.
			if (Theme.slab && this.pressedTile.on() && this.pressX < this.width - 34) {
				this.pick(this.elementOf(this.pressedTile));
			} else {
				this.pressedTile.toggle();
			}

		}

		this.barDragged = false;
		this.pressedTile = null;
		this.placing = null;
		this.dragging = null;
		this.resizeCorner = -1;
		this.guideX = null;
		this.guideY = null;
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.overPicker(mouseX, mouseY)) {
			this.pickerScroll -= verticalAmount * (Theme.slab ? 40.0 : (TILE_H + 6) / 2.0);
			this.clampPickerScroll();
			return true;
		}

		EditorElement element = this.at(mouseX, mouseY);
		if (element != null && verticalAmount != 0.0) {
			this.remember();
			this.pick(element);
			this.changeScale(element, verticalAmount > 0.0 ? 0.05F : -0.05F);
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	/** Zaznacza element zwykłym klikiem (null = puste miejsce zdejmuje zaznaczenie). */
	private void pick(EditorElement element) {
		this.picked.click(element);
		this.selected = this.picked.primary();
	}

	/** Przesuwa element o (dx, dy) w granicach ekranu; pomija ukryte i nieruchome. */
	private void shift(EditorElement element, float dx, float dy) {
		if (element.visible() && element.movable()) {
			element.setTopLeft(
				Math.max(0.0F, Math.min(this.width - element.w(), element.x() + dx)),
				Math.max(0.0F, Math.min(this.height - element.h(), element.y() + dy))
			);
		}
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		if (this.getFocused() == this.search && pl.kerf.project.render.Compat.isVisible(this.search)) {
			//? if <26.3 {
			if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
			//?} else {
			/*if (input.key() == InputConstants.KEY_ESCAPE) {
			*///?}
				this.setFocused(null);
				return true;
			}

			return super.keyPressed(input);
		}

		if (SettingsHistory.shortcut(input.key(), input.modifiers()) == 1) {
			this.undo();
			return true;
		}

		//? if <26.3 {
		if (input.key() == GLFW.GLFW_KEY_G) {
		//?} else {
		/*if (input.key() == InputConstants.KEY_G) {
		*///?}
			grid = !grid;
			return true;
		}

		//? if <26.3 {
		if (input.key() == GLFW.GLFW_KEY_S) {
		//?} else {
		/*if (input.key() == InputConstants.KEY_S) {
		*///?}
			snapping = !snapping;
			return true;
		}

		//? if <26.3 {
		if (input.key() == GLFW.GLFW_KEY_P) {
		//?} else {
		/*if (input.key() == InputConstants.KEY_P) {
		*///?}
			scalePreview = !scalePreview;
			return true;
		}

		EditorElement element = this.selected;
		if (element != null && element.visible() && element.movable()) {
			//? if <26.3 {
			int step = (input.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0 ? 10 : 1;
			//?} else {
			/*int step = (input.modifiers() & InputConstants.MOD_SHIFT) != 0 ? 10 : 1;
			*///?}
			int dx = 0;
			int dy = 0;
			switch (input.key()) {
				//? if <26.3 {
				case GLFW.GLFW_KEY_LEFT -> dx = -step;
				case GLFW.GLFW_KEY_RIGHT -> dx = step;
				case GLFW.GLFW_KEY_UP -> dy = -step;
				case GLFW.GLFW_KEY_DOWN -> dy = step;
				case GLFW.GLFW_KEY_R -> {
				//?} else {
				/*case InputConstants.KEY_LEFT -> dx = -step;
				case InputConstants.KEY_RIGHT -> dx = step;
				case InputConstants.KEY_UP -> dy = -step;
				case InputConstants.KEY_DOWN -> dy = step;
				case InputConstants.KEY_R -> {
				*///?}
					this.remember();
					for (EditorElement each : this.picked.all()) {
						each.reset();
					}

					return true;
				}
				default -> {
				}
			}

			if (dx != 0 || dy != 0) {
				this.remember();
				for (EditorElement each : this.picked.all()) {
					this.shift(each, dx, dy);
				}

				return true;
			}
		}

		return super.keyPressed(input);
	}

	// --- rysowanie ---

	@Override
	//? if <26.1.2 {
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractBackground(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		// Bez rozmycia i przyciemnienia: HUD pod spodem ma być widoczny tak jak w grze.
		//? if <26.1.2 {
		this.minecraft.gui.renderDeferredSubtitles();
		//?}
		//? if >=26.2 {
		/*this.minecraft.gui.hud.extractDeferredSubtitles();
		*///?}
		//? if =26.1.2 {
		/*this.minecraft.gui.extractDeferredSubtitles();
		*///?}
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
		if (grid) {
			for (int x = 0; x < this.width; x += 10) {
				context.fill(x, 0, x + 1, this.height, 0x14FFFFFF);
			}

			for (int y = 0; y < this.height; y += 10) {
				context.fill(0, y, this.width, y + 1, 0x14FFFFFF);
			}
		}

		for (EditorElement element : this.elements) {
			element.drawSample(context, this.font);
		}

		EditorElement hovered = this.dragging != null ? this.dragging : this.at(mouseX, mouseY);
		for (EditorElement element : this.elements) {
			if (element.visible()) {
				this.drawFrame(context, element, this.picked.has(element), element == hovered);
			}
		}

		if (this.guideX != null) {
			int gx = Math.round(this.guideX);
			context.fill(gx, 0, gx + 1, this.height, Theme.ACCENT);
		}

		if (this.guideY != null) {
			int gy = Math.round(this.guideY);
			context.fill(0, gy, this.width, gy + 1, Theme.ACCENT);
		}

		if (!Theme.slab) {
			boolean hudsHover = this.overHudsButton(mouseX, mouseY);
			this.iconButton(context, this.hudsX(), this.hudsY(), HUDS_SIZE, Draw.Icon.HUD, hudsHover, pickerOpen);
		}

		MenuFont.panel = Theme.slab;
		// Podpowiedź tylko przez kilka sekund po otwarciu, potem znika, żeby nie zasłaniała elementów.
		long shown = System.currentTimeMillis() - this.openedAt;
		if ((Theme.slab || !pickerOpen) && this.dragging == null && this.selected == null && shown < 6000L) {
			float fade = shown < 5000L ? 1.0F : (6000L - shown) / 1000.0F;
			String hint = Ui.ellipsis(this.font, HINT, this.width - 28 - (Theme.slab && pickerOpen ? 2 * (this.pickerW() + HUDS_W) : 0));
			int w = this.font.width(hint) + 14;
			int hx = this.width / 2 - w / 2;
			int hy = Theme.slab ? this.height - 60 : 22;
			if (Theme.slab) {
				Draw.cut(context, hx, hy - 1, w, 16, 4, Draw.TR | Draw.BL, Theme.alpha(Theme.PAGE, Math.round(0xE6 * fade)));
			} else {
				Draw.round(context, hx, hy, w, 14, 4, Theme.alpha(Theme.GLASS_STRONG, Math.round(0xE6 * fade)));
				Draw.outline(context, hx, hy, w, 14, 4, Theme.alpha(Theme.BORDER, Math.round(0x24 * fade)));
			}

			Draw.text(context, this.font, hint, hx + 7, hy + 3, Theme.alpha(Theme.TEXT_2, Math.round(255 * fade)));
		}

		if (scalePreview) {
			this.drawScalePreview(context);
		}

		if (Theme.slab) {
			this.renderSlabs(context, mouseX, mouseY);
		} else if (pickerOpen) {
			this.drawPicker(context, mouseX, mouseY);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		MenuFont.panel = false;
	}

	/** Miniatury układu przy skalach GUI 1-6 (klawisz P): pokazują, co się stanie z elementami po zmianie skali. */
	private void drawScalePreview(GuiGraphics context) {
		var window = net.minecraft.client.Minecraft.getInstance().getWindow();
		int winW = window.getWidth();
		int winH = window.getHeight();
		int[] scales = {1, 2, 3, 4, 5, 6};
		int thumbW = Math.max(24, Math.min(56, (this.width - 40) / scales.length - 6));
		int total = ScalePreview.rowWidth(thumbW, scales.length, 6);
		int thumbH = ScalePreview.thumbHeight(thumbW, winW, winH);
		int x = (this.width - total) / 2;
		int y = 52;
		Draw.round(context, x - 8, y - 8, total + 16, thumbH + 40, 4, Theme.alpha(Theme.GLASS_STRONG, 0xE6));
		Draw.outline(context, x - 8, y - 8, total + 16, thumbH + 40, 4, Theme.alpha(Theme.BORDER, 0x40));
		int used = ScalePreview.draw(context, this.font, x, y, thumbW, 6, winW, winH, scales, (int) window.getGuiScale(), (guiW, guiH) -> {
			List<ScalePreview.Box> boxes = new ArrayList<>();
			for (EditorElement element : this.elements) {
				float[] at = element.visible() ? element.placementAt(guiW, guiH) : null;
				if (at != null) {
					float hx = (guiW - ScalePreview.HOTBAR_W) / 2.0F;
					float hy = guiH - ScalePreview.HOTBAR_H;
					boolean onHotbar = at[0] < hx + ScalePreview.HOTBAR_W && at[0] + element.w() > hx && at[1] + element.h() > hy;
					boxes.add(new ScalePreview.Box(at[0], at[1], element.w(), element.h(), this.picked.has(element) ? Theme.TEXT : element.accent, at[2] > 0.0F || onHotbar));
				}
			}

			return boxes;
		});
		String note = Ui.ellipsis(this.font, "Skale GUI: czerwona ramka = element poza ekranem lub na hotbarze", total);
		Draw.text(context, this.font, note, x, y + used + 2, Theme.TEXT_3);
	}

	/** Mały kwadratowy szklany przycisk z samą ikoną 9x9 (przycisk HUDs). Otwarty panel = podświetlenie akcentem. */
	private void iconButton(GuiGraphics context, int x, int y, int size, Draw.Icon icon, boolean hover, boolean open) {
		boolean active = hover || open;
		Draw.card(context, x, y, size, size, 4, active ? Theme.mix(Theme.GLASS_STRONG, Theme.alpha(Theme.ACCENT, 0xE6), open ? 0.35F : 0.15F) : Theme.GLASS_STRONG,
			active ? Theme.alpha(Theme.ACCENT, 0xB0) : Theme.BORDER_STRONG);
		Draw.icon(context, icon, x + (size - 9) / 2, y + (size - 9) / 2, open ? Theme.TEXT : hover ? Theme.TEXT_2 : Theme.TEXT_3);
	}

	private void drawPicker(GuiGraphics context, int mouseX, int mouseY) {
		int x = this.pickerX();
		int y = this.pickerY();
		int w = this.pickerW();
		int h = this.pickerH();
		Ui.panel(context, x, y, w, h);
		Draw.text(context, this.font, "HUDs", x + 9, y + 5, Theme.TEXT);
		boolean closeHover = Ui.inside(mouseX, mouseY, x + w - 16, y + 3, 12, 12);
		if (closeHover) {
			Draw.round(context, x + w - 17, y + 2, 14, 14, 3, Theme.SURFACE_HOVER);
		}

		Draw.icon(context, Draw.Icon.CLOSE, x + w - 15, y + 4, closeHover ? Theme.TEXT : Theme.TEXT_3);

		// Szklane pole wyszukiwania (sam tekst rysuje widget, bez vanillowego tła).
		boolean focused = this.getFocused() == this.search;
		Draw.round(context, x + 8, y + 16, w - 16, 16, 4, Theme.SURFACE_2);
		Draw.outline(context, x + 8, y + 16, w - 16, 16, 4, focused ? Theme.alpha(Theme.ACCENT, 0xC0) : Theme.BORDER);
		Draw.icon(context, Draw.Icon.SEARCH, x + 12, y + 20, focused ? Theme.TEXT_2 : Theme.TEXT_4);
		Draw.text(context, this.font, Ui.ellipsis(this.font, "Klik: dodaj, przeciągnij: ustaw", w - 16), x + 9, y + 37, Theme.TEXT_4);

		List<HudModule> modules = this.pickerModules();
		this.clampPickerScroll();
		context.enableScissor(x + 1, this.tilesTop(), x + w - 1, this.tilesBottom());
		for (int i = 0; i < modules.size(); i++) {
			HudModule module = modules.get(i);
			int tx = this.tileX(i);
			int ty = this.tileY(i);
			if (ty + TILE_H < this.tilesTop() || ty > this.tilesBottom()) {
				continue;
			}

			boolean hover = Ui.inside(mouseX, mouseY, tx, ty, this.tileW(), TILE_H) && mouseY >= this.tilesTop() && mouseY < this.tilesBottom();
			int accent = pl.kerf.project.gui.Categories.color(module.category);
			int border = module.on() ? Theme.alpha(accent, 0xB0) : hover ? Theme.BORDER_STRONG : Theme.BORDER;
			Draw.card(context, tx, ty, this.tileW(), TILE_H, 4, hover ? Theme.SURFACE_2 : Theme.SURFACE, border);
			int boxW = this.tileW() - 6;
			Draw.round(context, tx + 3, ty + 3, boxW, 26, 3, Theme.INSET);
			context.enableScissor(tx + 4, Math.max(ty + 4, this.tilesTop()), tx + 2 + boxW, Math.min(ty + 28, this.tilesBottom()));
			if (module.hasPreview() && this.minecraft.player != null) {
				module.renderPreview(context, this.minecraft, tx + 3, ty + 3, boxW, 26, 1.0F);
			} else {
				Previews.draw(context, this.minecraft, module, tx + 3, ty + 3, boxW, 26);
			}

			context.disableScissor();
			String name = Ui.ellipsis(this.font, module.name, this.tileW() - 24);
			Draw.text(context, this.font, name, tx + (this.tileW() - this.font.width(name)) / 2, ty + 31, module.on() ? Theme.TEXT : Theme.TEXT_3);
			if (module.on()) {
				Draw.round(context, tx + this.tileW() - 9, ty + 33, 4, 4, 2, accent);
			}
		}

		context.disableScissor();
	}

	private void drawFrame(GuiGraphics context, EditorElement element, boolean isSelected, boolean hovered) {
		int x1 = Math.round(element.x()) - 1;
		int y1 = Math.round(element.y()) - 1;
		int x2 = Math.round(element.x() + element.w()) + 1;
		int y2 = Math.round(element.y() + element.h()) + 1;
		// Bez wypełnienia na zaznaczonym: zawartość elementu ma być widać w całości, ramka tylko go obrysowuje.
		if (hovered && !isSelected) {
			context.fill(x1, y1, x2, y2, 0x12FFFFFF);
		}

		int line = isSelected ? Theme.alpha(Theme.ACCENT, 0x90) : hovered ? 0x90FFFFFF : 0x30FFFFFF;
		//? if <26.1.2 {
		context.renderOutline(x1, y1, x2 - x1, y2 - y1, line);
		//?} else {
		/*context.outline(x1, y1, x2 - x1, y2 - y1, line);
		*///?}
		if (!element.movable()) {
			return;
		}

		boolean active = element == this.dragging;
		if (isSelected && element == this.selected) {
			// Narożniki "L" na zewnątrz ramki zamiast kwadratów: widać, gdzie łapać, a nic nie zasłaniają.
			// Pole łapania (HANDLE) się nie zmienia, więc rozciąganie działa tak samo.
			int arm = 5;
			int corners = active && this.resizeCorner >= 0 ? Theme.TEXT : Theme.ACCENT;
			for (int corner = 0; corner < 4; corner++) {
				int cx = corner % 2 == 0 ? x1 - 1 : x2;
				int cy = corner < 2 ? y1 - 1 : y2;
				int dx = corner % 2 == 0 ? 1 : -1;
				int dy = corner < 2 ? 1 : -1;
				context.fill(Math.min(cx, cx + dx * arm), cy, Math.max(cx, cx + dx * arm) + 1, cy + 1, corners);
				context.fill(cx, Math.min(cy, cy + dy * arm), cx + 1, Math.max(cy, cy + dy * arm) + 1, corners);
			}
		}

		// Podpis tylko gdy coś się dzieje: nazwa przy najechaniu, rozmiar podczas przeciągania. Zaznaczony i nieruszany = sama ramka.
		String label = Theme.slab && isSelected && element == this.selected ? null : active ? Math.round(element.w()) + " x " + Math.round(element.h()) : hovered && !isSelected ? element.name : null;
		if (label != null) {
			int labelW = this.font.width(label) + 6;
			int lx = Math.max(0, Math.min(this.width - labelW, x1 - 1));
			int ly = y1 - 13 < 0 ? y2 + 3 : y1 - 13;
			Draw.round(context, lx, ly, labelW, 11, 2, Theme.alpha(Theme.GLASS_STRONG, 0xC0));
			Draw.text(context, this.font, label, lx + 3, ly + 2, active ? Theme.TEXT : Theme.TEXT_2);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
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
}
