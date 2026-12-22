package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.RiskyModule;

/**
 * Ekran wyboru presetu (pierwsze uruchomienie i przycisk w Ustawieniach): po lewej trzy presety (PvP, Survival, Custom),
 * po prawej okno funkcji z krótkim opisem presetu u góry i przyciskiem zatwierdzenia na dole. Każda funkcja ma opis po
 * polsku i angielsku, a gracz sam wybiera, które włączyć. Funkcje z szarej strefy
 * (Freelook, Instant Hit) nie są tu nigdy włączane: mają własne potwierdzenie w menu.
 */
public class PresetScreen extends Screen implements MenuScale.Scaled {
	/** Zestaw "PvP": funkcje do walki, bez ryzykownych (Freelook, Instant Hit). Gracz może go potem zmienić na liście. */
	private static final List<Module> PVP = List.of(
		Modules.ARMOR_HUD, Modules.ITEM_PREVIEW, Modules.POTION_STATUS, Modules.COORDINATES, Modules.FPS, Modules.PING, Modules.CPS,
		Modules.REACH, Modules.SPRINT_STATUS, Modules.SATURATION, Modules.CROSSHAIR, Modules.HITBOXES, Modules.HIT_COLOR,
		Modules.HEALTH, Modules.FIGHT_REPORT, Modules.COOLDOWN_FIX, Modules.LOW_FIRE, Modules.NO_POTION_PARTICLES,
		Modules.NO_EXPLOSION_PARTICLES, Modules.FULLBRIGHT, Modules.BLOCK_OUTLINE, Modules.NAMETAGS, Modules.CLEAR_VIEW,
		Modules.TOTEM, Modules.SHIELD, Modules.PARTY, Modules.PARTY_LIST, Modules.PARTY_VOTE);

	/** Zestaw "Survival": wygoda przy zwykłej grze, bez rzeczy stricte do walki. */
	private static final List<Module> SURVIVAL = List.of(
		Modules.COORDINATES, Modules.FPS, Modules.DAY, Modules.CLOCK, Modules.COMPASS, Modules.LOCATOR_BAR, Modules.ARMOR_HUD,
		Modules.POTION_STATUS, Modules.SPRINT_STATUS, Modules.SATURATION, Modules.FULLBRIGHT, Modules.BLOCK_OUTLINE, Modules.CLEAR_VIEW,
		Modules.FAST_XP, Modules.CHAT_HISTORY, Modules.NO_SIGN_GUI, Modules.WAYPOINTS, Modules.MARKERS, Modules.NOTES, Modules.OPTIMIZATION,
		Modules.PARTY, Modules.PARTY_LIST, Modules.PARTY_VOTE);

	private static final int ROW_H = 34;
	private static final int HEAD_H = 16;
	private static final String[] NAMES = {"PvP", "Survival", "Custom"};
	private static final String[] BLURBS = {
		"Combat HUD, hitboxes and PvP fixes.",
		"Everyday comfort: coordinates, compass, waypoints.",
		"Start from scratch and pick everything yourself."
	};

	/** Names of the languages as in the settings, in their own language. */
	private static final String[] LANGUAGES = {"English", "Polski"};
	private static final String[] SLAB_BLURBS = {
		"HUD do walki, hitboxy i poprawki PvP.",
		"Wygoda na co dzień: koordynaty, kompas, waypointy.",
		"Zacznij od zera i wybierz wszystko samemu."
	};

	private final Screen parent;
	private final List<Object> entries = new ArrayList<>();
	private final Map<Module, Boolean> chosen = new HashMap<>();
	private final Map<Module, Anim> anims = new HashMap<>();
	private final Anim[] cardHover = {new Anim(0.0F, 16.0F), new Anim(0.0F, 16.0F), new Anim(0.0F, 16.0F)};
	private final Anim[] cardSelected = {new Anim(1.0F, 16.0F), new Anim(0.0F, 16.0F), new Anim(0.0F, 16.0F)};
	private final Anim scroll = new Anim(0.0F, 18.0F);
	private double scrollTarget;
	private int selected;
	private int px;
	private int py;
	private int pw;
	private int ph;
	private final SlabFrame frame = new SlabFrame();

	public PresetScreen(Screen parent) {
		super(Component.literal("Kerf Client"));
		this.parent = parent;
		for (Module module : Modules.ALL) {
			if (this.listed(module)) {
				this.chosen.put(module, false);
			}
		}

		for (GroupModule group : Groups.ALL) {
			this.entries.add(group);
			for (Module member : group.members) {
				this.entries.add(member);
			}
		}

		this.entries.add("Inne / Other");
		for (Module module : Modules.ALL) {
			if (this.listed(module) && Groups.of(module) == null) {
				this.entries.add(module);
			}
		}

		this.select(0);
	}

	private boolean listed(Module module) {
		return module != Modules.GUI_THEME && !(module instanceof RiskyModule);
	}

	/** Wybór presetu zaznacza jego funkcje na liście (Custom: żadnej); potem gracz poprawia je ręcznie. */
	private void select(int index) {
		this.selected = index;
		List<Module> preset = index == 0 ? PVP : index == 1 ? SURVIVAL : List.of();
		this.chosen.replaceAll((module, on) -> preset.contains(module));
		this.scrollTarget = 0.0;
		this.scroll.set(0.0F);
	}

	@Override
	protected void init() {
		if (Theme.slab) {
			this.frame.layout(this, false, 600, 340);
			this.frame.split = Math.max(120, Math.min(170, this.frame.w / 4));
			this.px = this.frame.x;
			this.py = this.frame.y;
			this.pw = this.frame.w;
			this.ph = this.frame.h;
			return;
		}

		this.frame.on = false;
		this.pw = Math.min(this.width - 16, 600);
		this.ph = Math.min(this.height - 16, 340);
		this.px = (this.width - this.pw) / 2;
		this.py = (this.height - this.ph) / 2;
	}

	// --- geometria ---

	private int leftW() {
		return Theme.slab ? this.frame.split - 8 : Math.max(110, this.pw / 4);
	}

	private int presetX() {
		return this.px + (Theme.slab ? 8 : 12);
	}

	private int presetH() {
		return Theme.slab ? 34 : (this.ph - 44 - 12 - 2 * 8) / 3;
	}

	private int presetY(int index) {
		if (Theme.slab) {
			return this.py + 34 + index * 36;
		}

		return this.py + 44 + index * (this.presetH() + 8);
	}

	/** Okno funkcji po prawej: opis presetu u góry, lista, na dole przycisk zatwierdzenia. */
	private int winX() {
		return Theme.slab ? this.px + this.frame.split + 6 : this.presetX() + this.leftW() + 10;
	}

	private int winW() {
		return this.px + this.pw - (Theme.slab ? 6 : 12) - this.winX();
	}

	private int winY() {
		return this.py + 44;
	}

	private int winH() {
		return this.ph - 44 - 12;
	}

	private int listTop() {
		return Theme.slab ? this.py + 48 : this.winY() + 28;
	}

	private int listBottom() {
		return Theme.slab ? this.py + this.ph - 38 : this.winY() + this.winH() - 34;
	}

	private int btnW() {
		return 130;
	}

	private int btnX() {
		return this.winX() + this.winW() - 8 - this.btnW();
	}

	private int btnY() {
		return Theme.slab ? this.py + this.ph - 30 : this.winY() + this.winH() - 28;
	}

	/** Slab look: one description in the chosen language, so the rows are lower. */
	private static int rowH() {
		return Theme.slab ? 28 : ROW_H;
	}

	private int contentH() {
		int h = 0;
		for (Object entry : this.entries) {
			h += entry instanceof Module && !(entry instanceof GroupModule) ? rowH() : HEAD_H;
		}

		return h;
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
		Font font = this.font;
		if (Theme.slab) {
			this.drawSlab(context, mouseX, mouseY);
			return;
		}

		Draw.shadow(context, this.px, this.py, this.pw, this.ph, 8, 6);
		Draw.card(context, this.px, this.py, this.pw, this.ph, 8, Theme.BASE, Theme.BORDER);
		context.drawString(font, MenuFont.title("Kerf Client"), this.px + 14, this.py + 11, Theme.ACCENT, false);
		String sub = "Wybierz preset / Choose a preset";
		Draw.text(context, font, sub, this.px + this.pw - 14 - font.width(sub), this.py + 13, Theme.TEXT_3);
		context.fill(this.px + 1, this.py + 32, this.px + this.pw - 1, this.py + 33, Theme.DIVIDER);

		for (int i = 0; i < 3; i++) {
			int y = this.presetY(i);
			boolean hover = inside(mouseX, mouseY, this.presetX(), y, this.leftW(), this.presetH());
			float h = this.cardHover[i].to(hover);
			float s = this.cardSelected[i].to(i == this.selected);
			Draw.roundExact(context, this.presetX(), y, this.leftW(), this.presetH(), 6,
				Theme.mix(Theme.mix(Theme.CARD, Theme.CARD_HOVER, h), Theme.alpha(Theme.ACCENT, 0x40), s));
			Draw.outlineExact(context, this.presetX(), y, this.leftW(), this.presetH(), 6, Theme.mix(Theme.mix(Theme.BORDER, Theme.BORDER_STRONG, h), Theme.ACCENT, s));
			var name = MenuFont.title(NAMES[i]);
			context.drawString(font, name, this.presetX() + (this.leftW() - font.width(name)) / 2, y + (this.presetH() - 10) / 2, Theme.mix(Theme.TEXT_2, Theme.TEXT, Math.max(h, s)), false);
		}

		// Okno funkcji: krótki opis presetu (tylko po angielsku), lista i zatwierdzenie.
		Draw.roundExact(context, this.winX(), this.winY(), this.winW(), this.winH(), 6, Theme.alpha(Theme.CARD, 0xA0));
		Draw.outlineExact(context, this.winX(), this.winY(), this.winW(), this.winH(), 6, Theme.BORDER);
		Draw.text(context, font, Draw.fit(font, BLURBS[this.selected], this.winW() - 20), this.winX() + 10, this.winY() + 10, Theme.TEXT_2);
		context.fill(this.winX() + 1, this.winY() + 26, this.winX() + this.winW() - 1, this.winY() + 27, Theme.DIVIDER);
		this.renderList(context, mouseX, mouseY);
	}

	/** Languages under the presets: {x, y, w} of each name. */
	private int[][] languages() {
		int[][] out = new int[2][];
		int x = this.px + 14;
		for (int i = 0; i < 2; i++) {
			int w = this.font.width(LANGUAGES[i]);
			out[i] = new int[] {x, this.py + this.ph - 22, w};
			x += w + 12;
		}

		return out;
	}

	private void drawSlab(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		this.frame.draw(context, font, NAMES[this.selected], mouseX, mouseY);
		Draw.text(context, font, Draw.fit(font, Lang.t("Wybierz preset"), this.frame.split - 24), this.px + 14, this.py + 14, Theme.TEXT_3);
		for (int i = 0; i < 3; i++) {
			int y = this.presetY(i);
			boolean hover = inside(mouseX, mouseY, this.presetX(), y, this.leftW(), this.presetH());
			if (i == this.selected) {
				Draw.cut(context, this.presetX(), y, this.leftW(), this.presetH(), 5, Draw.TL | Draw.BL, Theme.PAGE);
			} else if (hover) {
				Draw.cut(context, this.presetX(), y, this.leftW() - 8, this.presetH(), 4, Draw.TL | Draw.BR, Theme.SURFACE);
			}

			int count = i == 0 ? PVP.size() : i == 1 ? SURVIVAL.size() : 0;
			Draw.text(context, font, NAMES[i], this.presetX() + 10, y + 8, i == this.selected || hover ? Theme.TEXT : Theme.TEXT_2);
			context.drawString(font, MenuFont.small(i == 2 ? Lang.t("Od zera") : count + " " + Lang.t("modułów")), this.presetX() + 10, y + 19, Theme.TEXT_3, false);
		}

		for (int i = 0; i < 2; i++) {
			int[] r = this.languages()[i];
			boolean chosen = Modules.GUI_THEME.language.is(i);
			Draw.text(context, font, LANGUAGES[i], r[0], r[1], chosen || inside(mouseX, mouseY, r[0] - 4, r[1] - 4, r[2] + 8, 16) ? Theme.TEXT : Theme.TEXT_3);
			if (chosen) {
				context.fill(r[0], r[1] + 10, r[0] + r[2], r[1] + 11, Theme.ACCENT);
			}
		}

		Draw.text(context, font, Draw.fit(font, Lang.t(SLAB_BLURBS[this.selected]), this.winW() - 22), this.winX() + 8, this.py + 28, Theme.TEXT_3);
		int on = 0;
		for (boolean chosen : this.chosen.values()) {
			on += chosen ? 1 : 0;
		}

		context.fill(this.winX() + 8, this.listBottom(), this.winX() + this.winW() - 8, this.listBottom() + 1, Theme.DIVIDER);
		Draw.text(context, font, Draw.fit(font, Lang.t("Włączonych:") + " " + on, this.btnX() - this.winX() - 16), this.winX() + 8, this.btnY() + 6, Theme.TEXT_2);
		this.renderList(context, mouseX, mouseY);
	}

	private void renderList(GuiGraphics context, int mouseX, int mouseY) {
		Font font = this.font;
		this.scroll.to((float) this.scrollTarget);
		int top = this.listTop();
		int bottom = this.listBottom();
		int x0 = this.winX();
		int w0 = this.winW();
		context.enableScissor(x0 + 1, top, x0 + w0 - 1, bottom);
		int y = top - Math.round(this.scroll.get());
		for (Object entry : this.entries) {
			if (entry instanceof Module module && !(entry instanceof GroupModule)) {
				if (y + rowH() >= top && y < bottom) {
					this.renderRow(context, module, y, mouseX, mouseY);
				}

				y += rowH();
			} else {
				if (y + HEAD_H >= top && y < bottom) {
					String shown = entry instanceof GroupModule group ? group.name + ": " + group.description + " / " + Lang.en(group.description) : (String) entry;
					if (Theme.slab) {
						shown = entry instanceof GroupModule group ? Lang.t(group.name) : Lang.t("Inne");
					}

					Draw.text(context, font, Draw.fit(font, shown, w0 - 28), x0 + (Theme.slab ? 8 : 10), y + 4, Theme.slab ? Theme.TEXT_3 : Theme.TEXT_4);
				}

				y += HEAD_H;
			}
		}

		context.disableScissor();
		int content = this.contentH();
		int view = bottom - top;
		if (content > view) {
			int barH = Math.max(14, view * view / content);
			int barY = top + Math.round((view - barH) * this.scroll.get() / (content - view));
			Draw.roundExact(context, x0 + w0 - 5, barY, 3, barH, 1, Theme.alpha(Theme.TEXT_3, 0x90));
		}

		boolean okHover = inside(mouseX, mouseY, this.btnX(), this.btnY(), this.btnW(), 20);
		int okColor = okHover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT;
		if (Theme.slab) {
			Draw.raised(context, this.btnX(), this.btnY(), this.btnW(), 20, 4, okColor);
		} else {
			Draw.roundExact(context, this.btnX(), this.btnY(), this.btnW(), 20, 4, okColor);
		}

		String ok = Theme.slab ? Lang.t("Zatwierdź") : "Zatwierdź / Confirm";
		Draw.text(context, font, ok, this.btnX() + (this.btnW() - font.width(ok)) / 2, this.btnY() + 6, Theme.slab ? Theme.ON_ACCENT : 0xFFFFFFFF);
	}

	private void renderRow(GuiGraphics context, Module module, int y, int mouseX, int mouseY) {
		Font font = this.font;
		int x = this.winX() + 8;
		int w = this.winW() - 22;
		boolean hover = inside(mouseX, mouseY, x, y, w, rowH() - 3) && mouseY >= this.listTop() && mouseY < this.listBottom();
		boolean on = this.chosen.getOrDefault(module, false);
		float t = this.anims.computeIfAbsent(module, m -> new Anim(on ? 1.0F : 0.0F, 16.0F)).to(on);
		if (Theme.slab) {
			if (hover) {
				Draw.cut(context, x, y, w, rowH() - 2, 4, Draw.TL | Draw.BR, Theme.SURFACE);
			}

			context.fill(x, y + rowH() - 1, x + w, y + rowH(), Theme.DIVIDER);
			ModuleIcons.styledAt(context, module.id, x + 13, y + 13.0F, 18, 18, 0.45F + 0.55F * t);
			Draw.text(context, font, Draw.fit(font, module.name, w - 66), x + 30, y + 5, Theme.mix(Theme.TEXT_3, Theme.TEXT, t));
			context.drawString(font, MenuFont.small(Slab.fit(font, MenuFont::small, Lang.t(module.description), w - 66)), x + 30, y + 16, Theme.TEXT_3, false);
			Draw.toggle(context, x + w - 26, y + 8, t);
			return;
		}

		Draw.roundExact(context, x, y, w, ROW_H - 3, 5, hover ? Theme.CARD_HOVER : Theme.CARD);
		Draw.outlineExact(context, x, y, w, ROW_H - 3, 5, Theme.mix(hover ? Theme.BORDER_STRONG : Theme.BORDER, Theme.ACCENT, 0.3F * t));
		ModuleIcons.draw(context, module, x + 8, y + (ROW_H - 3 - 16) / 2, Categories.iconColor(module, t));
		int tx = x + 32;
		int tw = w - 32 - 40;
		Draw.text(context, font, Draw.fit(font, module.name, tw), tx, y + 3, Theme.mix(Theme.TEXT_2, Theme.TEXT, t));
		Draw.text(context, font, Draw.fit(font, "PL  " + module.description, tw), tx, y + 13, Theme.TEXT_3);
		Draw.text(context, font, Draw.fit(font, "EN  " + Lang.en(module.description), tw), tx, y + 22, Theme.TEXT_3);
		Draw.toggle(context, x + w - 28, y + (ROW_H - 3 - 10) / 2, t);
	}

	// --- wejście ---

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		//? if <26.3 {
		int button = click.button();
		//?} else {
		/*int button = ModuleKeys.button(click.button());
		*///?}
		if (button != 0) {
			return super.mouseClicked(click, doubled);
		}

		if (this.frame.click(this, mx, my)) {
			return true;
		}

		for (int i = 0; Theme.slab && i < 2; i++) {
			int[] r = this.languages()[i];
			if (inside(mx, my, r[0] - 4, r[1] - 4, r[2] + 8, 16)) {
				Ui.click();
				Modules.GUI_THEME.language.set(i);
				return true;
			}
		}

		for (int i = 0; i < 3; i++) {
			if (inside(mx, my, this.presetX(), this.presetY(i), this.leftW(), this.presetH())) {
				Ui.click();
				this.select(i);
				return true;
			}
		}

		if (inside(mx, my, this.btnX(), this.btnY(), this.btnW(), 20)) {
			Ui.click();
			List<Module> picked = new ArrayList<>();
			this.chosen.forEach((module, on) -> {
				if (on) {
					picked.add(module);
				}
			});
			this.apply(picked);
			return true;
		}

		if (my >= this.listTop() && my < this.listBottom()) {
			int y = this.listTop() - Math.round(this.scroll.get());
			for (Object entry : this.entries) {
				if (entry instanceof Module module && !(entry instanceof GroupModule)) {
					if (my >= y && my < y + rowH() - 3 && mx >= this.winX() + 8 && mx < this.winX() + this.winW() - 14) {
						Ui.click();
						this.chosen.put(module, !this.chosen.get(module));
						return true;
					}

					y += rowH();
				} else {
					y += HEAD_H;
				}
			}
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		int max = Math.max(0, this.contentH() - (this.listBottom() - this.listTop()));
		this.scrollTarget = Math.max(0.0, Math.min(max, this.scrollTarget - verticalAmount * rowH()));
		return true;
	}

	/** Włącza wybrane funkcje, wyłącza resztę (poza ryzykownymi i Settings) i zapisuje config. */
	private void apply(List<Module> enabled) {
		for (Module module : Modules.ALL) {
			if (this.listed(module)) {
				module.setEnabled(enabled.contains(module));
			}
		}

		this.onClose();
	}

	@Override
	public void onClose() {
		// Zamknięcie bez wyboru też kończy pokazywanie ekranu; wrócić do niego można z Ustawień.
		ConfigManager.firstRun = false;
		ConfigManager.save();
		//? if <26.2 {
		this.minecraft.setScreen(this.parent);
		//?} else {
		/*this.minecraft.gui.setScreen(this.parent);
		*///?}
	}
}