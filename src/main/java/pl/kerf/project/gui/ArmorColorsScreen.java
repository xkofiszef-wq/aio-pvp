package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.kerf.libs.gui.Buttons;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.module.EnemyInfo;
import pl.kerf.project.module.Modules;

/**
 * Enemy Info: kolory zbroi wroga wg wytrzymałości. U góry sety (każdy ma swoje przedziały), pod spodem przedziały
 * wybranego setu: od % do % i kolor (klik w kwadrat = wybór koloru, prawy klik = bez koloru). Przycisk "Ustaw to samo dla
 * wszystkich setów" kopiuje przedziały wybranego setu wszędzie (po drugim kliknięciu, a potem da się to cofnąć).
 */
public class ArmorColorsScreen extends Screen implements MenuScale.Scaled {
	private static final int ROW = 26;
	private static final int TAB = 26;
	/** shortcut: bez przewijania listy, więc najwyżej tyle przedziałów na set; przewijanie dodać, gdyby było mało. */
	private static final int MAX_BANDS = 7;
	private static final Item[] ICONS = {
		Items.LEATHER_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.GOLDEN_CHESTPLATE,
		Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE, Items.TURTLE_HELMET, Items.ELYTRA
	};

	private final Screen parent;
	private int set = 4;
	private final List<EditBox[]> fields = new ArrayList<>();
	private FlatButton addButton;
	private FlatButton allButton;
	private FlatButton resetButton;
	private FlatButton undoButton;
	/** Drugi klik "dla wszystkich" w ciągu 3 s potwierdza kopiowanie. */
	private long confirmUntil;
	/** Stan wszystkich setów przed ostatnim "dla wszystkich" (do cofnięcia); null = nie ma czego cofać. */
	private List<int[]>[] undo;
	private int left;
	private int panelW;
	private int listTop;

	public ArmorColorsScreen(Screen parent) {
		super(Component.literal("Enemy Info"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		boolean page = Ui.embedded(this, this.parent);
		this.panelW = page ? this.width - 4 : Math.min(this.width - 12, 420);
		this.left = (this.width - this.panelW) / 2;
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		this.listTop = Ui.PAD + 30 + TAB + 16;
		int[] cols = this.cols(inner);
		this.addButton = Buttons.create("+ Przedział", FlatButton.Style.SECONDARY, this::addBand);
		this.allButton = Buttons.create("Ustaw to samo dla wszystkich setów", FlatButton.Style.PRIMARY, this::copyToAll);
		this.resetButton = Buttons.create("Domyślne", FlatButton.Style.SECONDARY, () -> {
			Modules.ENEMY_INFO.resetBands(EnemyInfo.SETS[this.set]);
			this.rebuildWidgets();
		});
		this.undoButton = Buttons.create("Cofnij", FlatButton.Style.SECONDARY, this::undo);
		int by = Ui.PAD + 6;
		int x = inner + innerW;
		for (FlatButton button : new FlatButton[] {this.allButton, this.resetButton, this.addButton, this.undoButton}) {
			String label = button == this.allButton ? "Ustaw to samo dla wszystkich setów" : button == this.resetButton ? "Domyślne" : button == this.addButton ? "+ Przedział" : "Cofnij";
			int w = Buttons.fittedWidth(this.font, label);
			x -= w;
			button.setX(x);
			button.setY(by);
			button.setWidth(w);
			x -= 6;
			this.addRenderableWidget(button);
		}

		pl.kerf.project.render.Compat.visible(this.undoButton, this.undo != null);
		this.addButton.active = this.bands().size() < MAX_BANDS;
		this.fields.clear();
		List<EnemyInfo.Band> bands = this.bands();
		for (int i = 0; i < bands.size(); i++) {
			EnemyInfo.Band band = bands.get(i);
			int ry = this.listTop + i * ROW;
			EditBox from = this.number(band.from, value -> band.from = value);
			EditBox to = this.number(band.to, value -> band.to = value);
			Fields.place(from, cols[1], ry + 8, 26, 10);
			Fields.place(to, cols[4], ry + 8, 26, 10);
			this.fields.add(new EditBox[] {from, to});
		}

		if (!page) {
			FlatButton done = FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(inner, this.height - Ui.PAD - 26, innerW, 20).build();
			this.addRenderableWidget(done);
		}
	}

	/** Kolumny wiersza (zależą od długości napisów "od"/"do" po przetłumaczeniu): napis od, pole od, %, napis do, pole do, %, kolor. */
	private int[] cols(int inner) {
		int fromLabel = inner + 26;
		int fromField = fromLabel + this.font.width(Lang.t("od")) + 8;
		int fromPct = fromField + 32;
		int toLabel = fromPct + this.font.width("%") + 8;
		int toField = toLabel + this.font.width(Lang.t("do")) + 8;
		int toPct = toField + 32;
		return new int[] {fromLabel, fromField, fromPct, toLabel, toField, toPct, toPct + this.font.width("%") + 10};
	}

	private List<EnemyInfo.Band> bands() {
		return Modules.ENEMY_INFO.bands(EnemyInfo.SETS[this.set]);
	}

	/** Pole procentu 0-100; zapis po każdej poprawnej zmianie. */
	private EditBox number(int value, java.util.function.IntConsumer apply) {
		EditBox box = Fields.plain(this.font, "%", "%", 3);
		box.setValue(String.valueOf(value));
		//? if <26.1.2 {
		box.setFilter(text -> text.chars().allMatch(Character::isDigit));
		//?}
		box.setResponder(text -> {
			// 26.x nie ma filtra pola, więc litery po prostu pomijamy.
			String digits = text.replaceAll("[^0-9]", "");
			if (!digits.isEmpty() && digits.length() <= 3) {
				apply.accept(Math.min(100, Integer.parseInt(digits)));
				Modules.ENEMY_INFO.saveBands();
			}
		});
		this.addRenderableWidget(box);
		return box;
	}

	private void addBand() {
		List<EnemyInfo.Band> bands = this.bands();
		int top = bands.isEmpty() ? 100 : Math.max(0, bands.get(bands.size() - 1).to - 1);
		bands.add(new EnemyInfo.Band(top, 0, 0xFFFF5555));
		Modules.ENEMY_INFO.saveBands();
		Ui.click();
		this.rebuildWidgets();
	}

	/** Pierwszy klik prosi o potwierdzenie, drugi (w 3 s) kopiuje; poprzedni stan zostaje do "Cofnij". */
	private void copyToAll() {
		if (System.currentTimeMillis() > this.confirmUntil) {
			this.confirmUntil = System.currentTimeMillis() + 3000;
			return;
		}

		this.confirmUntil = 0;
		@SuppressWarnings("unchecked")
		List<int[]>[] before = new List[EnemyInfo.SETS.length];
		for (int i = 0; i < EnemyInfo.SETS.length; i++) {
			before[i] = new ArrayList<>();
			for (EnemyInfo.Band band : Modules.ENEMY_INFO.bands(EnemyInfo.SETS[i])) {
				before[i].add(new int[] {band.from, band.to, band.color.argb()});
			}
		}

		this.undo = before;
		Modules.ENEMY_INFO.copyBandsToAll(EnemyInfo.SETS[this.set]);
		this.rebuildWidgets();
	}

	private void undo() {
		if (this.undo == null) {
			return;
		}

		for (int i = 0; i < EnemyInfo.SETS.length; i++) {
			List<EnemyInfo.Band> bands = Modules.ENEMY_INFO.bands(EnemyInfo.SETS[i]);
			bands.clear();
			for (int[] band : this.undo[i]) {
				bands.add(new EnemyInfo.Band(band[0], band[1], band[2]));
			}
		}

		this.undo = null;
		Modules.ENEMY_INFO.saveBands();
		this.rebuildWidgets();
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
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		boolean confirm = System.currentTimeMillis() <= this.confirmUntil;
		String title = confirm ? Lang.t("Kliknij jeszcze raz, żeby skopiować do wszystkich") : Lang.t("Kolory zbroi wroga");
		int titleW = this.undoButton.getX() - inner - 8;
		if (!pl.kerf.project.render.Compat.isVisible(this.undoButton)) {
			titleW = this.addButton.getX() - inner - 8;
		}

		context.drawString(this.font, Ui.ellipsis(this.font, title, titleW), inner, Ui.PAD + 11, confirm ? Theme.WARNING : Theme.TEXT_2, false);

		// Sety: ikona napierśnika (żółw: hełm, inne: elytra), wybrany podświetlony.
		int tabY = Ui.PAD + 30;
		int tabW = Math.min(46, innerW / EnemyInfo.SETS.length - 2);
		for (int i = 0; i < EnemyInfo.SETS.length; i++) {
			int tx = inner + i * (tabW + 2);
			boolean hover = Ui.inside(mouseX, mouseY, tx, tabY, tabW, TAB);
			Draw.roundExact(context, tx, tabY, tabW, TAB, 4, i == this.set ? Theme.alpha(Theme.ACCENT, 0x40) : hover ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
			if (i == this.set) {
				Draw.outlineExact(context, tx, tabY, tabW, TAB, 4, Theme.ACCENT);
			}

			this.item(context, new ItemStack(ICONS[i]), tx + (tabW - 16) / 2, tabY + 5);
			if (hover) {
				Tip.offer(EnemyInfo.SET_NAMES[i]);
			}
		}

		context.drawString(this.font, Lang.t(EnemyInfo.SET_NAMES[this.set]), inner, this.listTop - 2 - 9, Theme.TEXT_3, false);
		List<EnemyInfo.Band> bands = this.bands();
		for (int i = 0; i < bands.size() && i < this.fields.size(); i++) {
			EnemyInfo.Band band = bands.get(i);
			int ry = this.listTop + i * ROW;
			boolean rowHover = Ui.inside(mouseX, mouseY, inner, ry, innerW, ROW - 4);
			Ui.card(context, inner, ry, innerW, ROW - 4, rowHover);
			// Podgląd: napierśnik tego setu na tle koloru przedziału.
			int argb = band.color.argb();
			boolean none = argb >>> 24 == 0;
			Draw.roundExact(context, inner + 4, ry + 2, 18, 18, 4, none ? Theme.SURFACE_3 : argb | 0xFF000000);
			this.item(context, new ItemStack(ICONS[this.set]), inner + 5, ry + 3);
			int[] cols = this.cols(inner);
			context.drawString(this.font, Lang.t("od"), cols[0], ry + 8, Theme.TEXT_3, false);
			context.drawString(this.font, Lang.t("do"), cols[3], ry + 8, Theme.TEXT_3, false);
			EditBox[] boxes = this.fields.get(i);
			Ui.field(context, boxes[0].getX() - 4, ry + 3, 34, 16, this.getFocused() == boxes[0], false);
			Ui.field(context, boxes[1].getX() - 4, ry + 3, 34, 16, this.getFocused() == boxes[1], false);
			context.drawString(this.font, "%", cols[2], ry + 8, Theme.TEXT_3, false);
			context.drawString(this.font, "%", cols[5], ry + 8, Theme.TEXT_3, false);
			// Kolor: kwadrat (klik = wybór, prawy klik = bez koloru) i podpis.
			int cx = cols[6];
			boolean colorHover = Ui.inside(mouseX, mouseY, cx, ry + 2, 18, 18);
			if (none) {
				Ui.checker(context, cx, ry + 2, 18, 18);
			} else {
				Draw.roundExact(context, cx, ry + 2, 18, 18, 4, argb | 0xFF000000);
			}

			Draw.outlineExact(context, cx, ry + 2, 18, 18, 4, colorHover ? Theme.TEXT : Theme.BORDER_STRONG);
			if (colorHover) {
				Tip.offer(Lang.t("Klik: kolor, prawy klik: bez koloru"));
			}

			String label = none ? Lang.t("bez koloru") : String.format("#%06X", argb & 0xFFFFFF);
			context.drawString(this.font, label, cx + 24, ry + 8, none ? Theme.TEXT_4 : Theme.TEXT_2, false);
			int dx = inner + innerW - 20;
			boolean delHover = Ui.inside(mouseX, mouseY, dx, ry + 3, 16, 16);
			Draw.round(context, dx, ry + 3, 16, 16, 3, delHover ? Theme.alpha(Theme.DANGER, 0x40) : Theme.SURFACE_3);
			Draw.icon(context, Draw.Icon.TRASH, dx + 4, ry + 7, delHover ? Theme.DANGER : Theme.TEXT_3);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		if (!Ui.embedded(this, this.parent)) {
			Tip.render(context, mouseX, mouseY);
		}
	}

	private void item(GuiGraphics context, ItemStack stack, int x, int y) {
		//? if <26.1.2 {
		context.renderItem(stack, x, y);
		//?} else {
		/*context.item(stack, x, y);
		*///?}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		double mx = click.x();
		double my = click.y();
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		int tabY = Ui.PAD + 30;
		int tabW = Math.min(46, innerW / EnemyInfo.SETS.length - 2);
		for (int i = 0; i < EnemyInfo.SETS.length; i++) {
			if (Ui.inside(mx, my, inner + i * (tabW + 2), tabY, tabW, TAB)) {
				this.set = i;
				Ui.click();
				this.rebuildWidgets();
				return true;
			}
		}

		List<EnemyInfo.Band> bands = this.bands();
		for (int i = 0; i < bands.size(); i++) {
			int ry = this.listTop + i * ROW;
			EnemyInfo.Band band = bands.get(i);
			if (Ui.inside(mx, my, this.cols(inner)[6], ry + 2, 18, 18)) {
				if (click.button() == 1) {
					band.color.set(0x00FFFFFF);
					Modules.ENEMY_INFO.saveBands();
				} else {
					if (band.color.argb() >>> 24 == 0) {
						band.color.set(0xFFFFFFFF);
					}

					ColorScreen screen = new ColorScreen(this, band.color);
					//? if <26.2 {
					this.minecraft.setScreen(screen);
					//?} else {
					/*this.minecraft.gui.setScreen(screen);
					*///?}
				}

				Ui.click();
				return true;
			}

			if (Ui.inside(mx, my, inner + innerW - 20, ry + 3, 16, 16)) {
				bands.remove(i);
				Modules.ENEMY_INFO.saveBands();
				Ui.click();
				this.rebuildWidgets();
				return true;
			}
		}

		return false;
	}

	@Override
	public void onClose() {
		ConfigManager.save();
		Ui.back(this, this.parent);
	}

	/** Do testu: wybrany set (indeks w EnemyInfo.SETS). */
	public void selectForTest(int set) {
		this.set = set;
		this.rebuildWidgets();
	}
}
