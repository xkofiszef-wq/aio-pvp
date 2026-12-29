package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.AioPvp;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/**
 * First start of the menu: language, look, features and keys, one page each. Every choice works right away, so leaving at any
 * moment loses nothing. The parts that can be clicked are collected while the page is drawn ({@link Hit}).
 */
public class SetupScreen extends Screen implements MenuScale.Scaled {
	/** A clickable part of the page; the id is stable between frames, so the keyboard focus can stay on it. */
	private record Hit(String id, int x, int y, int w, int h, Runnable action) {
	}

	private static final String[] STEPS = {"Język", "Wygląd menu", "Funkcje", "Klawisze"};
	private static final String[][] HEADS = {
		{"Wybierz język", "Cały Kerf Client zmieni się od razu. Później zmienisz to w Ustawieniach."},
		{"Jak ma wyglądać menu?", "Klikaj śmiało, to okno zmienia się razem z tobą."},
		{"Czego chcesz używać?", "Włącz, co lubisz. Reszta funkcji czeka w menu."},
		{"Ostatnia rzecz: klawisze", "Kliknij klawisz, żeby go zmienić. Czerwony jest już używany przez coś innego."}
	};
	private static final String[] GROUPS = {"Na ekranie", "W walce", "Na co dzień", "Ze znajomymi"};
	private static final String[][] FEATURES = {
		{"fps", "ping", "coordinates", "armor_hud", "potion_status", "key_overlay", "media", "compass"},
		{"reach_display", "combo", "hitboxes", "hit_color", "enemy_info", "health"},
		{"waypoints", "zoom", "fullbright", "shulker_preview", "inventory_search", "jade"},
		{"party", "markers"}
	};
	/** Switched on when a new player sees the list for the first time. */
	private static final List<String> SUGGESTED = List.of("fps", "coordinates", "armor_hud", "potion_status", "key_overlay", "hitboxes", "waypoints", "zoom", "party");
	private static final String[] SAMPLE_ICONS = {"armor_hud", "zoom", "hitboxes", "waypoints", "party", "compass", "fullbright", "media"};
	/** Rail, page and accent of the palettes in Theme.SLAB_NAMES. */
	private static final int[][] SWATCHES = {
		{0xFF0F2A31, 0xFF1C444D, 0xFFFF9F2E}, {0xFF2A1B19, 0xFF452F2A, 0xFFF0663F}, {0xFFE6D3AD, 0xFFFCF4E0, 0xFFE2543B}, {0xFF0E1013, 0xFF1E2227, 0xFF3352FF}
	};
	private static final int PREVIEW_W = 198;
	/** The preview shows a small game window of this width, so its texts can still be read. */
	private static final int GAME_W = 396;
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "textures/gui/logo.png");
	private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");

	private final Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, Module> modules = new HashMap<>();
	private final Map<String, Anim> anims = new HashMap<>();
	private final Anim scroll = new Anim(0.0F, 18.0F);
	private double scrollTarget;
	private int step;
	private int contentH;
	/** The setup always has the new look; the classic menu is switched on when it closes. */
	private boolean classic;
	private boolean entered;
	private boolean suggested;
	private int scaleSetting;
	private KeyMapping capturing;
	private String focus = "";
	private int mx;
	private int my;
	private int x;
	private int y;
	private int w;
	private int h;
	private int rail;
	private int side;

	/** parent = what is behind the menu; closing the setup leads to the menu over it. */
	public SetupScreen(Screen parent) {
		super(Component.literal("Kerf Client"));
		this.parent = parent;
		for (Module module : Modules.ALL) {
			this.modules.put(module.id, module);
		}
	}

	/** The first start shows the setup instead of the menu; the game test opens menus by itself. */
	static boolean due() {
		return ConfigManager.firstRun && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("aio_pvp_test");
	}

	// --- opening and closing ---

	@Override
	protected void init() {
		if (!this.entered) {
			this.entered = true;
			this.classic = Modules.GUI_THEME.classic();
			Modules.GUI_THEME.menu.set(0);
			Modules.GUI_THEME.sync();
		}

		this.scaleSetting = Modules.GUI_THEME.menuScale.get();
		this.w = Math.min(this.width - 12, 660);
		this.h = Math.min(this.height - 12, 370);
		this.x = (this.width - this.w) / 2;
		this.y = (this.height - this.h) / 2;
		this.side = this.w >= 560 ? 226 : 0;
		this.rail = this.w < 430 ? 92 : 128;
		WorldShot.request(PREVIEW_W, PREVIEW_W * 9 / 16, this.minecraft.getWindow().getWidth() / (float) this.width);
	}

	private void leave() {
		if (this.entered) {
			this.entered = false;
			Modules.GUI_THEME.menu.set(this.classic ? 1 : 0);
			Modules.GUI_THEME.sync();
			ConfigManager.firstRun = false;
			ConfigManager.save();
		}
	}

	@Override
	public void removed() {
		this.leave();
		super.removed();
	}

	/** Skip and the last button: on to the menu. */
	private void finish() {
		this.leave();
		this.show(PanelScreen.open(this.parent));
	}

	@Override
	public void onClose() {
		this.leave();
		this.show(this.parent);
	}

	private void show(Screen screen) {
		//? if <26.2 {
		this.minecraft.setScreen(screen);
		//?} else {
		/*this.minecraft.gui.setScreen(screen);
		*///?}
	}

	private void go(int step) {
		this.step = step;
		this.scrollTarget = 0.0;
		this.scroll.set(0.0F);
		this.capturing = null;
		this.focus = "";
		if (step == 2 && ConfigManager.firstRun && !this.suggested) {
			this.suggested = true;
			SUGGESTED.forEach(id -> this.modules.get(id).setEnabled(true));
		}
	}

	// --- drawing ---

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY();
	*///?}
		Anim.frame();
		if (Modules.GUI_THEME.menuScale.get() != this.scaleSetting) {
			com.mojang.blaze3d.platform.Window window = this.minecraft.getWindow();
			this.resize(window.getGuiScaledWidth(), window.getGuiScaledHeight());
			return;
		}

		this.mx = mouseX;
		this.my = mouseY;
		this.hits.clear();
		if (Theme.depth) {
			Draw.cut(context, this.x, this.y + 3, this.w, this.h, 10, Draw.TR | Draw.BL, 0x60000000);
		}

		int page = this.w - this.side;
		Draw.cut(context, this.x, this.y, page, this.h, 10, this.side > 0 ? Draw.BL : Draw.TR | Draw.BL, Theme.RAIL);
		if (this.side > 0) {
			Draw.cut(context, this.x + page, this.y, this.side, this.h, 10, Draw.TR, Theme.LIST);
		}

		this.drawRail(context);
		this.drawPage(context, this.x + this.rail + 14, page - this.rail - 28);
		if (this.side > 0) {
			this.drawSide(context, this.x + page + 14, this.y + 16);
		}

		for (Hit hit : this.hits) {
			if (hit.id.equals(this.focus)) {
				Draw.outlineExact(context, hit.x - 1, hit.y - 1, hit.w + 2, hit.h + 2, 0, Theme.ACCENT);
			}
		}
	}

	private void drawRail(GuiGraphics context) {
		ModuleIcons.drawSized(context, LOGO, this.x + 13, this.y + 13, 18, Theme.TEXT);
		if (this.rail > 100) {
			context.drawString(this.font, MenuFont.brand("Kerf Client"), this.x + 37, this.y + 17, Theme.TEXT, false);
		}

		for (int i = 0; i < STEPS.length; i++) {
			int ry = this.y + 42 + i * 23;
			int target = i;
			boolean hover = this.hit("step" + i, this.x + 8, ry, this.rail - 8, 21, () -> this.go(target));
			if (i == this.step) {
				context.fill(this.x + 8, ry, this.x + this.rail, ry + 21, Theme.PAGE);
			}

			String number = String.valueOf(i + 1);
			this.text(context, number, this.x + 24 - this.font.width(number), ry + 7, i < this.step ? Theme.ACCENT_TEXT : Theme.TEXT_3);
			this.text(context, Draw.fit(this.font, Lang.t(STEPS[i]), this.rail - 42), this.x + 32, ry + 7, i == this.step || hover ? Theme.TEXT : Theme.TEXT_2);
		}
	}

	private void drawPage(GuiGraphics context, int px, int pw) {
		Font font = this.font;
		Slab.title(context, font, Lang.t(HEADS[this.step][0]), px, this.y + 17, pw);
		int ty = this.y + 34;
		for (String line : Draw.wrap(font, Lang.t(HEADS[this.step][1]), pw, 2)) {
			this.text(context, line, px, ty, Theme.TEXT_3);
			ty += 11;
		}

		int top = ty + 5;
		int bottom = this.y + this.h - 36;
		this.scrollTarget = Math.max(0.0, Math.min(this.scrollTarget, this.contentH - (bottom - top)));
		this.scroll.to((float) this.scrollTarget);
		int start = top - Math.round(this.scroll.get());
		int first = this.hits.size();
		context.enableScissor(px - 2, top, px + pw + 6, bottom);
		int end = switch (this.step) {
			case 0 -> this.drawLanguages(context, px, start, pw);
			case 1 -> this.drawLook(context, px, start, pw);
			case 2 -> this.drawFeatures(context, px, start, pw);
			default -> this.drawKeys(context, px, start, pw);
		};
		context.disableScissor();
		this.contentH = end - start;
		int view = bottom - top;
		if (this.contentH > view) {
			int bar = Math.max(14, view * view / this.contentH);
			int by = top + Math.round((view - bar) * this.scroll.get() / (this.contentH - view));
			context.fill(px + pw + 4, by, px + pw + 6, by + bar, Theme.CTL_2);
		}

		// What is scrolled out of the page must not take clicks meant for the buttons under it.
		for (int i = first; i < this.hits.size(); i++) {
			Hit hit = this.hits.get(i);
			int cut = Math.max(hit.y, top);
			this.hits.set(i, new Hit(hit.id, hit.x, cut, hit.w, Math.max(0, Math.min(hit.y + hit.h, bottom) - cut), hit.action));
		}

		int by = this.y + this.h - 29;
		int right = px + pw;
		right -= this.button(context, "next", this.step < 3 ? "Dalej" : "Otwórz menu", right, by, true, this.step < 3 ? () -> this.go(this.step + 1) : this::finish) + 7;
		if (this.step > 0) {
			this.button(context, "back", "Wstecz", right, by, false, () -> this.go(this.step - 1));
		}

		String skip = Lang.t("Pomiń");
		this.button(context, "skip", skip, px + font.width(skip) + 20, by, false, this::finish);
	}

	private int drawLanguages(GuiGraphics context, int px, int y, int pw) {
		String[] names = Modules.GUI_THEME.language.options;
		int cw = (pw - 10) / 2;
		for (int i = 0; i < names.length; i++) {
			int index = i;
			this.option(context, "language" + i, names[i], px + i % 2 * (cw + 10), y + i / 2 * 22, cw, Modules.GUI_THEME.language.is(i), () -> Modules.GUI_THEME.language.set(index));
		}

		return y + (names.length + 1) / 2 * 22;
	}

	private int drawLook(GuiGraphics context, int px, int y, int pw) {
		Modules.GuiTheme theme = Modules.GUI_THEME;
		y = this.section(context, "Kolory", px, y);
		int cw = (pw - 10) / 2;
		for (int i = 0; i < SWATCHES.length; i++) {
			int index = i;
			int ox = px + i % 2 * (cw + 10);
			int oy = y + i / 2 * 22;
			this.option(context, "palette" + i, Theme.SLAB_NAMES[i], ox, oy, cw, theme.palette.is(i), () -> theme.palette.set(index));
			if (cw > 104) {
				for (int c = 0; c < 3; c++) {
					context.fill(ox + cw - 47 + c * 14, oy + 7, ox + cw - 35 + c * 14, oy + 14, SWATCHES[i][c]);
				}
			}
		}

		y = this.section(context, "Ikony", px, y + 50);
		for (int i = 0; i < 3; i++) {
			int index = i;
			this.option(context, "icons" + i, Lang.t(theme.icons.options[i]), px + i % 2 * (cw + 10), y + i / 2 * 22, cw, theme.icons.is(i), () -> theme.icons.set(index));
		}

		y = this.section(context, "Lista modułów", px, y + 50);
		String[] lists = {"Lista", "Siatka", "Klasyczne menu"};
		for (int i = 0; i < 3; i++) {
			int index = i;
			boolean chosen = this.classic ? i == 2 : i != 2 && theme.moduleList.is(i);
			this.option(context, "list" + i, Lang.t(lists[i]), px + i % 2 * (cw + 10), y + i / 2 * 22, cw, chosen, () -> {
				this.classic = index == 2;
				if (index < 2) {
					theme.moduleList.set(index);
				}
			});
		}

		return y + 44;
	}

	private int drawFeatures(GuiGraphics context, int px, int y, int pw) {
		int columns = pw < 230 ? 1 : 2;
		int cw = (pw - (columns - 1) * 12) / columns;
		for (int g = 0; g < GROUPS.length; g++) {
			y = this.section(context, GROUPS[g], px, y);
			for (int i = 0; i < FEATURES[g].length; i++) {
				Module module = this.modules.get(FEATURES[g][i]);
				int rx = px + i % columns * (cw + 12);
				int ry = y + i / columns * 20;
				boolean hover = this.hit(module.id, rx, ry, cw, 19, () -> module.setEnabled(!module.on()));
				float t = this.anims.computeIfAbsent(module.id, id -> new Anim(module.on() ? 1.0F : 0.0F, 16.0F)).to(module.on());
				if (hover) {
					Draw.cut(context, rx, ry, cw, 19, 4, Draw.TL | Draw.BR, Theme.SURFACE);
				}

				ModuleIcons.styledAt(context, module.id, rx + 11, ry + 9.5F, 16, 16, 0.5F + 0.5F * t);
				this.text(context, Draw.fit(this.font, module.name, cw - 54), rx + 25, ry + 6, Theme.mix(Theme.TEXT_3, Theme.TEXT, hover ? 1.0F : t));
				Draw.toggle(context, rx + cw - 24, ry + 5, t);
			}

			y += (FEATURES[g].length + columns - 1) / columns * 20 + 8;
		}

		return y;
	}

	private int drawKeys(GuiGraphics context, int px, int y, int pw) {
		KeyMapping[] keys = {ModuleKeys.menuKey(), pl.kerf.project.module.Zoom.key, pl.kerf.project.module.Markers.key, pl.kerf.project.module.Waypoints.key, pl.kerf.project.module.Party.friendsKey};
		String[] names = {"Otwórz to menu", "Przybliżenie", "Pokaż miejsce drużynie", "Dodaj waypoint tutaj", "Pokaż znajomych i party"};
		for (int i = 0; i < keys.length; i++) {
			KeyMapping key = keys[i];
			boolean waiting = this.capturing == key;
			String shown = waiting ? Lang.t("Naciśnij klawisz") : ModuleKeys.name(key);
			int bw = Math.min(pw / 2, Math.max(44, this.font.width(shown) + 14));
			boolean hover = this.hit("key" + i, px + pw - bw, y + 2, bw, 16, () -> this.capturing = waiting ? null : key);
			this.text(context, Draw.fit(this.font, Lang.t(names[i]), pw - bw - 8), px, y + 6, Theme.TEXT_2);
			Draw.cut(context, px + pw - bw, y + 2, bw, 16, 3, Draw.TL | Draw.BR, hover ? Theme.CTL : Theme.INSET);
			String fit = Draw.fit(this.font, shown, bw - 8);
			this.text(context, fit, px + pw - bw + (bw - this.font.width(fit)) / 2, y + 6, waiting ? Theme.ACCENT_TEXT : this.taken(key) ? Theme.DANGER : Theme.TEXT);
			context.fill(px, y + 20, px + pw, y + 21, Theme.DIVIDER);
			y += 22;
		}

		y = this.section(context, "Rozmiar menu", px, y + 10);
		Modules.GuiTheme theme = Modules.GUI_THEME;
		int cx = px;
		for (int i = 0; i < 6; i++) {
			int index = i;
			String name = theme.menuScale.options[i];
			int cw = this.font.width(name) + 14;
			if (cx + cw > px + pw) {
				cx = px;
				y += 20;
			}

			boolean hover = this.hit("size" + i, cx, y, cw, 18, () -> theme.menuScale.set(index));
			boolean chosen = theme.menuScale.is(i);
			if (chosen) {
				Draw.raised(context, cx, y, cw, 18, 4, Theme.CTL_2);
			}

			this.text(context, name, cx + 7, y + 5, chosen || hover ? Theme.TEXT : Theme.TEXT_3);
			cx += cw + 1;
		}

		return y + 20;
	}

	/** A key the player has changed is already used by something else. The default keys of the mod share theirs on purpose. */
	private boolean taken(KeyMapping key) {
		if (key.isUnbound() || key.isDefault()) {
			return false;
		}

		for (KeyMapping other : this.minecraft.options.keyMappings) {
			if (other != key && key.same(other)) {
				return true;
			}
		}

		return false;
	}

	private void drawSide(GuiGraphics context, int sx, int y) {
		if (this.step == 1) {
			this.text(context, Lang.t("Twoje ikony"), sx, y, Theme.TEXT_3);
			for (int i = 0; i < SAMPLE_ICONS.length; i++) {
				Module module = this.modules.get(SAMPLE_ICONS[i]);
				int ix = sx + i % 2 * 102;
				int iy = y + 16 + i / 2 * 22;
				ModuleIcons.styledAt(context, module.id, ix + 9, iy + 9, 18, 18, 1.0F);
				this.text(context, Draw.fit(this.font, module.name, 74), ix + 24, iy + 6, Theme.TEXT_2);
			}

			return;
		}

		this.text(context, Lang.t(this.step == 3 ? "Wszystko gotowe" : this.step == 2 ? "Twój ekran w grze" : "Podgląd"), sx, y, Theme.TEXT_3);
		y += 14;
		if (this.step == 3) {
			Modules.GuiTheme theme = Modules.GUI_THEME;
			String[][] rows = {
				{"Język", theme.language.current()}, {"Kolory", Theme.SLAB_NAMES[theme.palette.get()]}, {"Ikony", Lang.t(theme.icons.current())},
				{"Włączone funkcje", String.valueOf(Modules.ALL.stream().filter(module -> module != Modules.GUI_THEME && module.on()).count())}
			};
			for (String[] row : rows) {
				int vw = this.font.width(row[1]);
				this.text(context, Draw.fit(this.font, Lang.t(row[0]), PREVIEW_W - vw - 8), sx, y + 5, Theme.TEXT_2);
				this.text(context, row[1], sx + PREVIEW_W - vw, y + 5, Theme.TEXT);
				context.fill(sx, y + 19, sx + PREVIEW_W, y + 20, Theme.DIVIDER);
				y += 20;
			}

			y += 10;
		}

		int gameH = GAME_W * this.minecraft.getWindow().getHeight() / Math.max(1, this.minecraft.getWindow().getWidth());
		int ph = Math.min(PREVIEW_W * gameH / GAME_W, this.y + this.h - 14 - y);
		this.drawGame(context, sx, y, ph, gameH);
		if (this.step == 2) {
			for (String line : Draw.wrap(this.font, Lang.t("Elementy przesuniesz potem w edytorze HUD."), PREVIEW_W, 2)) {
				this.text(context, line, sx, y + ph + 8, Theme.TEXT_3);
				y += 11;
			}
		}
	}

	/** The game screen with every HUD element that is on, at its own place. */
	private void drawGame(GuiGraphics context, int sx, int y, int h, int gameH) {
		context.enableScissor(sx, y, sx + PREVIEW_W, y + h);
		WorldShot.map(context, sx, y, PREVIEW_W, h);
		// HUD elements read the player, so without a world there is only the picture.
		if (this.minecraft.player != null) {
			context.pose().pushMatrix();
			context.pose().translate(sx, y);
			context.pose().scale((float) PREVIEW_W / GAME_W, (float) PREVIEW_W / GAME_W);
			context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, HOTBAR, GAME_W / 2 - 91, gameH - 22, 182, 22);
			for (Module module : Modules.ALL) {
				if (module != Modules.PARTY_VOTE && module instanceof HudModule hud && hud.on() && hud.movable() && hud.hasPreview()) {
					hud.boundsW = hud.width(this.minecraft, true) * hud.scale;
					hud.boundsH = hud.height(this.minecraft, true) * hud.scale;
					float[] at = hud.boundsAt(GAME_W, gameH);
					int m = Math.round(hud.margin() * hud.scale);
					hud.renderPreview(context, this.minecraft, Math.round(at[0]) - m - 4, Math.round(at[1]) - m - 4,
						Math.round(hud.boundsW) + 2 * m + 8, Math.round(hud.boundsH) + 2 * m + 8, hud.scale);
				}
			}

			context.pose().popMatrix();
		}

		context.disableScissor();
	}

	// --- parts ---

	/** Text that is already in the chosen language. */
	private void text(GuiGraphics context, String text, int x, int y, int color) {
		Draw.text(context, this.font, Component.literal(text), x, y, color);
	}

	private int section(GuiGraphics context, String name, int x, int y) {
		this.text(context, Lang.t(name), x, y + 3, Theme.TEXT_3);
		return y + 16;
	}

	/** Remembers a clickable part and tells whether the cursor is on it. */
	private boolean hit(String id, int x, int y, int w, int h, Runnable action) {
		this.hits.add(new Hit(id, x, y, w, h, action));
		return Ui.inside(this.mx, this.my, x, y, w, h);
	}

	private void option(GuiGraphics context, String id, String name, int x, int y, int w, boolean chosen, Runnable action) {
		boolean hover = this.hit(id, x, y, w, 21, action);
		if (chosen) {
			Draw.cut(context, x, y, w, 21, 4, Draw.TL | Draw.BR, Theme.CTL);
		} else if (hover) {
			Draw.cut(context, x, y, w, 21, 4, Draw.TL | Draw.BR, Theme.SURFACE);
		}

		int color = chosen ? Theme.ACCENT : Theme.CTL_2;
		for (int i = 0; i < 5; i++) {
			int reach = 2 - Math.abs(i - 2);
			context.fill(x + 10 - reach, y + 8 + i, x + 11 + reach, y + 9 + i, color);
		}

		this.text(context, Draw.fit(this.font, name, w - 26), x + 20, y + 7, chosen || hover ? Theme.TEXT : Theme.TEXT_2);
	}

	/** Button that ends at the given x; returns its width. */
	private int button(GuiGraphics context, String id, String label, int right, int y, boolean primary, Runnable action) {
		String shown = Lang.t(label);
		int bw = this.font.width(shown) + 20;
		boolean hover = this.hit(id, right - bw, y, bw, 19, action);
		int color = primary ? Theme.ACCENT : Theme.CTL;
		Draw.raised(context, right - bw, y, bw, 19, 4, hover ? Theme.mix(color, 0xFFFFFFFF, 0.12F) : color);
		this.text(context, shown, right - bw + 10, y + 6, primary ? Theme.ON_ACCENT : Theme.TEXT);
		return bw;
	}

	// --- input ---

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		//? if <26.3 {
		int button = click.button();
		//?} else {
		/*int button = ModuleKeys.button(click.button());
		*///?}
		if (this.capturing != null && button > 1) {
			this.assign(ModuleKeys.MOUSE + button);
			return true;
		}

		if (button != 0) {
			return super.mouseClicked(click, doubled);
		}

		this.focus = "";
		// Hits of the page come before the buttons under it, so the last one drawn at this place wins.
		for (int i = this.hits.size() - 1; i >= 0; i--) {
			Hit hit = this.hits.get(i);
			if (Ui.inside(click.x(), click.y(), hit.x, hit.y, hit.w, hit.h)) {
				this.press(hit);
				return true;
			}
		}

		this.capturing = null;
		return super.mouseClicked(click, doubled);
	}

	private void press(Hit hit) {
		Ui.click();
		KeyMapping before = this.capturing;
		hit.action.run();
		if (this.capturing == before) {
			this.capturing = null;
		}
	}

	private void assign(int key) {
		// Without its key the menu could not be opened again.
		if (key >= 0 || this.capturing != ModuleKeys.menuKey()) {
			ModuleKeys.setBinding(this.capturing, key);
		}

		this.capturing = null;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scrollTarget = Math.max(0.0, this.scrollTarget - verticalAmount * 22.0);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		int key = input.key();
		//? if <26.3 {
		boolean escape = key == GLFW.GLFW_KEY_ESCAPE;
		boolean clear = key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE;
		boolean tab = key == GLFW.GLFW_KEY_TAB;
		boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE;
		boolean back = (input.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0;
		//?} else {
		/*boolean escape = key == InputConstants.KEY_ESCAPE;
		boolean clear = key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE;
		boolean tab = key == InputConstants.KEY_TAB;
		boolean enter = key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE;
		boolean back = input.hasShiftDown();
		*///?}
		if (this.capturing != null) {
			if (escape) {
				this.capturing = null;
			} else {
				this.assign(clear ? -1 : key);
			}

			return true;
		}

		if (tab && !this.hits.isEmpty()) {
			int at = -1;
			for (int i = 0; i < this.hits.size(); i++) {
				at = this.hits.get(i).id.equals(this.focus) ? i : at;
			}

			at = at < 0 ? back ? this.hits.size() - 1 : 0 : Math.floorMod(at + (back ? -1 : 1), this.hits.size());
			this.focus = this.hits.get(at).id;
			return true;
		}

		if (enter) {
			for (Hit hit : this.hits) {
				if (hit.id.equals(this.focus.isEmpty() ? "next" : this.focus)) {
					this.press(hit);
					return true;
				}
			}
		}

		return super.keyPressed(input);
	}

	// --- helpers for the game test ---

	/** Middle of a clickable part of the page that is on screen now. */
	public double[] hitForTest(String id) {
		for (Hit hit : this.hits) {
			if (hit.id.equals(id)) {
				return new double[] {hit.x + hit.w / 2.0, hit.y + hit.h / 2.0};
			}
		}

		throw new IllegalArgumentException(id);
	}

	public void stepForTest(int step) {
		this.go(step);
	}
}
