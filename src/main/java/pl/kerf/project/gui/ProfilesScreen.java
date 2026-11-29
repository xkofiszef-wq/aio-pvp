package pl.kerf.project.gui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Profiles;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.FlatButton;
import pl.kerf.project.gui.theme.Theme;
import pl.kerf.project.gui.theme.Tip;

/**
 * Profile (jak w OneClient): karta "Nowy profil" i karty zapisanych profili, aktywny z ramką w kolorze akcentu.
 * Zaznaczony profil można wczytać, przemianować, udostępnić kodem (kopiuje się do schowka) albo usunąć;
 * kod od kogoś wklejasz przyciskiem "Importuj kod". Otwiera się jako strona w oknie menu.
 */
public class ProfilesScreen extends Screen implements MenuScale.Scaled {
	private static final int PAD = 10;
	private static final int CARD_W = 104;
	private static final int CARD_H = 84;
	private static final int GAP = 8;

	private final Screen parent;
	private Profiles.Profile selected;
	private boolean importing;
	private String status = "";
	private int statusColor = Theme.TEXT_3;
	private int mouseX;
	private int mouseY;

	private EditBox code;
	private EditBox name;

	public ProfilesScreen(Screen parent) {
		super(Component.literal(Lang.t("Profile")));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (this.selected == null || !Profiles.all().contains(this.selected)) {
			this.selected = Profiles.active();
		}

		int right = this.width - PAD;
		Component importLabel = Component.literal(Lang.t("Importuj kod"));
		int iw = this.font.width(importLabel) + 16;
		this.addRenderableWidget(FlatButton.builder(importLabel, button -> {
			this.importing = !this.importing;
			this.rebuildWidgets();
		}).dimensions(right - iw, 8, iw, 16).style(this.importing ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY).build());

		if (this.importing) {
			int y = 30;
			Component add = Component.literal(Lang.t("Dodaj"));
			int aw = this.font.width(add) + 16;
			this.code = new EditBox(this.font, PAD + 6, y + 4, this.width - 2 * PAD - aw - 16, 10, Component.literal(Lang.t("Kod profilu")));
			this.code.setBordered(false);
			this.code.setMaxLength(65536);
			this.code.setHint(Component.literal(Lang.t("Wklej kod profilu (AIO1-...)")).withColor(Theme.TEXT_4 & 0xFFFFFF));
			this.addRenderableWidget(this.code);
			this.setFocused(this.code);
			this.addRenderableWidget(FlatButton.builder(add, button -> this.doImport())
				.dimensions(right - aw, y, aw, 18).style(FlatButton.Style.PRIMARY).build());
		}

		if (this.selected != null) {
			int by = this.height - 26;
			this.name = new EditBox(this.font, PAD + 6, by + 5, 110, 10, Component.literal(Lang.t("Nazwa profilu")));
			this.name.setBordered(false);
			this.name.setMaxLength(24);
			this.name.setValue(this.selected.name);
			this.addRenderableWidget(this.name);
			int x = PAD + 128;
			x = this.action(x, by, "Zmień nazwę", FlatButton.Style.SECONDARY, true, () -> {
				Profiles.rename(this.selected, this.name.getValue());
				this.say(Lang.t("Nazwa zapisana."), Theme.SUCCESS);
				this.rebuildWidgets();
			});
			boolean active = this.selected == Profiles.active();
			x = this.action(x, by, active ? "Aktywny" : "Wczytaj", FlatButton.Style.PRIMARY, !active, () -> {
				Profiles.switchTo(this.selected);
				this.say(Lang.t("Wczytano profil: ") + this.selected.name, Theme.SUCCESS);
				this.rebuildWidgets();
			});
			x = this.action(x, by, "Kopiuj kod", FlatButton.Style.SECONDARY, true, () -> {
				String text = Profiles.export(this.selected);
				//? if <26.2 {
				this.minecraft.keyboardHandler.setClipboard(text);
				//?} else {
				/*this.minecraft.keyboardHandler.setClipboard(text);
				*///?}
				this.say(Lang.t("Kod skopiowany do schowka (") + text.length() + Lang.t(" znaków). Wyślij go znajomemu."), Theme.SUCCESS);
			});
			this.action(x, by, "Usuń", FlatButton.Style.SECONDARY, Profiles.all().size() > 1, () -> {
				String gone = this.selected.name;
				if (Profiles.delete(this.selected)) {
					this.selected = Profiles.active();
					this.say(Lang.t("Usunięto profil: ") + gone, Theme.WARNING);
					this.rebuildWidgets();
				}
			});
		}
	}

	private int action(int x, int y, String label, FlatButton.Style style, boolean enabled, Runnable run) {
		Component text = Component.literal(Lang.t(label));
		int w = this.font.width(text) + 16;
		FlatButton button = FlatButton.builder(text, b -> run.run()).dimensions(x, y, w, 18).style(style).build();
		button.active = enabled;
		this.addRenderableWidget(button);
		return x + w + 6;
	}

	private void say(String text, int color) {
		this.status = text;
		this.statusColor = color;
	}

	private void doImport() {
		try {
			Profiles.Profile profile = Profiles.importCode(this.code.getValue());
			this.selected = profile;
			this.importing = false;
			this.say(Lang.t("Dodano profil: ") + profile.name + Lang.t(". Kliknij Wczytaj, żeby go użyć."), Theme.SUCCESS);
			this.rebuildWidgets();
		} catch (IllegalArgumentException e) {
			this.say(Lang.t(e.getMessage()), Theme.DANGER);
		}
	}

	// --- siatka kart ---

	private int gridTop() {
		return this.importing ? 56 : 32;
	}

	private int gridBottom() {
		return this.height - 34;
	}

	private int columns() {
		return Math.max(1, (this.width - 2 * PAD + GAP) / (CARD_W + GAP));
	}

	private int cardX(int index) {
		return PAD + index % this.columns() * (CARD_W + GAP);
	}

	private int cardY(int index) {
		return this.gridTop() + index / this.columns() * (CARD_H + GAP);
	}

	/** Indeks karty pod kursorem: 0 = "Nowy profil", 1.. = profile; -1 = nic. */
	private int cardAt(double mx, double my) {
		int count = Profiles.all().size() + 1;
		for (int i = 0; i < count; i++) {
			int y = this.cardY(i);
			if (y + CARD_H <= this.gridBottom() && Ui.inside(mx, my, this.cardX(i), y, CARD_W, CARD_H)) {
				return i;
			}
		}

		return -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		int card = this.cardAt(click.x(), click.y());
		if (card == 0) {
			Ui.click();
			this.selected = Profiles.create(Lang.t("Profil"));
			this.say(Lang.t("Nowy profil z obecnych ustawień. Zmieniaj ustawienia i wczytuj profile, kiedy chcesz."), Theme.SUCCESS);
			this.rebuildWidgets();
			return true;
		}

		if (card > 0) {
			Ui.click();
			this.selected = Profiles.all().get(card - 1);
			// Podwójne kliknięcie od razu wczytuje profil.
			if (doubled && this.selected != Profiles.active()) {
				Profiles.switchTo(this.selected);
				this.say(Lang.t("Wczytano profil: ") + this.selected.name, Theme.SUCCESS);
			}

			this.rebuildWidgets();
			return true;
		}

		return false;
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?}
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		List<Profiles.Profile> profiles = Profiles.all();
		Draw.text(context, this.font, Lang.t("Twoje profile") + " (" + profiles.size() + ")", PAD, 12, Theme.TEXT);

		if (this.importing) {
			int y = 30;
			int w = this.width - 2 * PAD - (this.font.width(Lang.t("Dodaj")) + 16) - 6;
			boolean focused = this.getFocused() == this.code;
			Draw.roundExact(context, PAD, y, w, 18, 4, Theme.INSET);
			Draw.outlineExact(context, PAD, y, w, 18, 4, focused ? Theme.ACCENT : Theme.BORDER);
		}

		Profiles.Profile active = Profiles.active();
		int hovered = this.cardAt(mouseX, mouseY);
		context.enableScissor(0, this.gridTop() - 2, this.width, this.gridBottom());
		for (int i = 0; i <= profiles.size(); i++) {
			int x = this.cardX(i);
			int y = this.cardY(i);
			if (y + CARD_H > this.gridBottom()) {
				break;
			}

			boolean hover = hovered == i;
			if (i == 0) {
				this.newCard(context, x, y, hover);
			} else {
				Profiles.Profile profile = profiles.get(i - 1);
				this.profileCard(context, profile, x, y, hover, profile == active, profile == this.selected);
			}
		}

		context.disableScissor();

		if (this.selected != null) {
			int by = this.height - 26;
			context.fill(PAD, by - 6, this.width - PAD, by - 5, Theme.DIVIDER);
			boolean focused = this.getFocused() == this.name;
			Draw.roundExact(context, PAD, by, 120, 18, 4, Theme.INSET);
			Draw.outlineExact(context, PAD, by, 120, 18, 4, focused ? Theme.ACCENT : Theme.BORDER);
		}

		if (!this.status.isEmpty()) {
			String shown = Draw.fit(this.font, this.status, this.width - 2 * PAD);
			Draw.text(context, this.font, shown, PAD, this.height - 42 + (this.selected == null ? 30 : 0), this.statusColor);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?}
		Tip.render(context, mouseX, mouseY);
	}

	/** Karta "Nowy profil": plus w kółku jak w OneClient. */
	private void newCard(GuiGraphics context, int x, int y, boolean hover) {
		Draw.roundExact(context, x, y, CARD_W, CARD_H, 6, hover ? Theme.CARD_HOVER : Theme.CARD);
		Draw.outlineExact(context, x, y, CARD_W, CARD_H, 6, hover ? Theme.BORDER_STRONG : Theme.BORDER);
		int cx = x + CARD_W / 2;
		Draw.roundExact(context, cx - 14, y + 14, 28, 28, 14, Theme.SURFACE_2);
		context.fill(cx - 5, y + 27, cx + 6, y + 29, Theme.TEXT_2);
		context.fill(cx - 1, y + 23, cx + 1, y + 34, Theme.TEXT_2);
		String label = Draw.fit(this.font, Lang.t("Nowy profil"), CARD_W - 10);
		Draw.text(context, this.font, label, cx - this.font.width(label) / 2, y + 54, hover ? Theme.TEXT : Theme.TEXT_2);
		if (hover) {
			Tip.offer(Lang.t("Nowy profil z obecnych ustawień moda."));
		}
	}

	private void profileCard(GuiGraphics context, Profiles.Profile profile, int x, int y, boolean hover, boolean active, boolean selected) {
		Draw.roundExact(context, x, y, CARD_W, CARD_H, 6, hover || selected ? Theme.CARD_HOVER : Theme.CARD);
		int border = active ? Theme.ACCENT : selected ? Theme.BORDER_STRONG : hover ? Theme.BORDER_STRONG : Theme.BORDER;
		Draw.outlineExact(context, x, y, CARD_W, CARD_H, 6, border);
		if (active) {
			Draw.outlineExact(context, x + 1, y + 1, CARD_W - 2, CARD_H - 2, 5, border);
		}

		// Ikona osoby 3x (ostra przy całkowitej skali).
		context.pose().pushMatrix();
		context.pose().translate(x + (CARD_W - 27) / 2.0F, y + 12);
		context.pose().scale(3.0F, 3.0F);
		Draw.icon(context, Draw.Icon.PROFILE, 0, 0, active ? Theme.TEXT : Theme.TEXT_2);
		context.pose().popMatrix();

		String label = Draw.fit(this.font, profile.name, CARD_W - 10);
		Draw.text(context, this.font, label, x + (CARD_W - this.font.width(label)) / 2, y + 48, Theme.TEXT);
		if (active) {
			String badge = Lang.t("Aktywny");
			int bw = this.font.width(badge) + 10;
			Draw.roundExact(context, x + (CARD_W - bw) / 2, y + 62, bw, 13, 4, Theme.alpha(Theme.ACCENT, 0x40));
			Draw.text(context, this.font, badge, x + (CARD_W - bw) / 2 + 5, y + 65, Theme.TEXT);
		}

		if (hover) {
			Tip.offer(Lang.t(active ? "Aktywny profil: zmiany ustawień zapisują się w nim same." : "Kliknij, żeby zaznaczyć; dwuklik wczytuje profil."));
		}
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}
}
