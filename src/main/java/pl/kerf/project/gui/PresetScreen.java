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
import pl.kerf.project.gui.theme.Anim;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.Theme;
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

	public PresetScreen(Screen parent) {
		super(Component.literal("AIO PvP"));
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
		this.pw = Math.min(this.width - 16, 600);
		this.ph = Math.min(this.height - 16, 340);
		this.px = (this.width - this.pw) / 2;
		this.py = (this.height - this.ph) / 2;
	}

	// --- geometria ---

	private int leftW() {
		return Math.max(110, this.pw / 4);
	}

	private int presetX() {
		return this.px + 12;
	}

	private int presetH() {
		return (this.ph - 44 - 12 - 2 * 8) / 3;
	}

	private int presetY(int index) {
		return this.py + 44 + index * (this.presetH() + 8);
	}

	/** Okno funkcji po prawej: opis presetu u góry, lista, na dole przycisk zatwierdzenia. */
	private int winX() {
		return this.presetX() + this.leftW() + 10;
	}

	private int winW() {
		return this.px + this.pw - 12 - this.winX();
	}

	private int winY() {
		return this.py + 44;
	}

	private int winH() {
		return this.ph - 44 - 12;
	}

	private int listTop() {
		return this.winY() + 28;
	}

	private int listBottom() {
		return this.winY() + this.winH() - 34;
	}

	private int btnW() {
		return 130;
	}

	private int btnX() {
		return this.winX() + this.winW() - 8 - this.btnW();
	}

	private int btnY() {
		return this.winY() + this.winH() - 28;
	}

	private int contentH() {
		int h = 0;
		for (Object entry : this.entries) {
			h += entry instanceof Module && !(entry instanceof GroupModule) ? ROW_H : HEAD_H;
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
		Draw.shadow(context, this.px, this.py, this.pw, this.ph, 8, 6);
		Draw.card(context, this.px, this.py, this.pw, this.ph, 8, Theme.BASE, Theme.BORDER);
		context.drawString(font, MenuFont.title("AIO PvP"), this.px + 14, this.py + 11, Theme.ACCENT, false);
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
				if (y + ROW_H >= top && y < bottom) {
					this.renderRow(context, module, y, mouseX, mouseY);
				}

				y += ROW_H;
			} else {
				if (y + HEAD_H >= top && y < bottom) {
					String shown = entry instanceof GroupModule group ? group.name + ": " + group.description + " / " + Lang.en(group.description) : (String) entry;
					Draw.text(context, font, Draw.fit(font, shown, w0 - 28), x0 + 10, y + 4, Theme.TEXT_4);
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
		Draw.roundExact(context, this.btnX(), this.btnY(), this.btnW(), 20, 4, okHover ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.15F) : Theme.ACCENT);
		String ok = "Zatwierdź / Confirm";
		Draw.text(context, font, ok, this.btnX() + (this.btnW() - font.width(ok)) / 2, this.btnY() + 6, 0xFFFFFFFF);
	}

	private void renderRow(GuiGraphics context, Module module, int y, int mouseX, int mouseY) {
		Font font = this.font;
		int x = this.winX() + 8;
		int w = this.winW() - 22;
		boolean hover = inside(mouseX, mouseY, x, y, w, ROW_H - 3) && mouseY >= this.listTop() && mouseY < this.listBottom();
		boolean on = this.chosen.getOrDefault(module, false);
		float t = this.anims.computeIfAbsent(module, m -> new Anim(on ? 1.0F : 0.0F, 16.0F)).to(on);
		Draw.roundExact(context, x, y, w, ROW_H - 3, 5, hover ? Theme.CARD_HOVER : Theme.CARD);
		Draw.outlineExact(context, x, y, w, ROW_H - 3, 5, Theme.mix(hover ? Theme.BORDER_STRONG : Theme.BORDER, Theme.ACCENT, 0.3F * t));
		ModuleIcons.draw(context, module, x + 8, y + (ROW_H - 3 - 16) / 2, Theme.mix(Theme.TEXT_2, Theme.ACCENT, t));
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
					if (my >= y && my < y + ROW_H - 3 && mx >= this.winX() + 8 && mx < this.winX() + this.winW() - 14) {
						Ui.click();
						this.chosen.put(module, !this.chosen.get(module));
						return true;
					}

					y += ROW_H;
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
		this.scrollTarget = Math.max(0.0, Math.min(max, this.scrollTarget - verticalAmount * ROW_H));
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