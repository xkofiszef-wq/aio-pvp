package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.module.CustomF3;
import pl.kerf.project.module.CustomF3.Block;
import pl.kerf.project.module.Modules;

/**
 * Edytor ekranu F3: tylko bloki F3 na tle gry, bez żadnych HUD-ów. Bloki przeciągasz gdzie chcesz (przyklejają się do ścian
 * i do siebie), prawy przycisk otwiera menu bloku albo menu dodawania, kółko zmienia rozmiar.
 */
public class CustomF3EditorScreen extends Screen {
	private static final int SNAP = 5;
	private static final float MIN_SCALE = 0.5F;
	private static final float MAX_SCALE = 3.0F;
	private static final float STEP = 0.25F;

	private final Screen parent;
	private final CustomF3 module = Modules.CUSTOM_F3;
	private Block dragging;
	private Block selected;
	private int grabX;
	private int grabY;
	private ContextMenu menu;

	public CustomF3EditorScreen(Screen parent) {
		super(Component.literal(Lang.t("Edytor Custom F3")));
		this.parent = parent;
	}

	// --- geometria ---

	private List<CustomF3.Line> lines(Block block) {
		return CustomF3.colorize(block, this.module.linesFor(block.group));
	}

	private int w(Block block) {
		return CustomF3.width(this.font, this.lines(block), block.scale);
	}

	private int h(Block block) {
		return CustomF3.height(this.lines(block), block.scale);
	}

	private int x(Block block) {
		return CustomF3.position(block, this.width, this.height, this.w(block), this.h(block))[0];
	}

	private int y(Block block) {
		return CustomF3.position(block, this.width, this.height, this.w(block), this.h(block))[1];
	}

	/** Ustawia blok tak, żeby jego lewy górny róg był w (x, y), ale w ekranie. */
	private void place(Block block, int x, int y) {
		int free = this.width - this.w(block);
		int freeY = this.height - this.h(block);
		block.fx = free <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float) x / free));
		block.fy = freeY <= 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float) y / freeY));
	}

	private Block blockAt(double mx, double my) {
		List<Block> blocks = this.module.blocks();
		for (int i = blocks.size() - 1; i >= 0; i--) {
			Block block = blocks.get(i);
			int x = this.x(block);
			int y = this.y(block);
			if (mx >= x && mx < x + this.w(block) && my >= y && my < y + this.h(block)) {
				return block;
			}
		}

		return null;
	}

	/** Przyciąga pozycję do ścian ekranu i krawędzi innych bloków (w obrębie {@link #SNAP} pikseli). */
	private int[] snap(Block block, int x, int y) {
		int w = this.w(block);
		int h = this.h(block);
		List<Integer> xs = new ArrayList<>(List.of(0, this.width - w));
		List<Integer> ys = new ArrayList<>(List.of(0, this.height - h));
		for (Block other : this.module.blocks()) {
			if (other != block) {
				int ox = this.x(other);
				int oy = this.y(other);
				int ow = this.w(other);
				int oh = this.h(other);
				xs.addAll(List.of(ox, ox + ow - w, ox + ow, ox - w));
				ys.addAll(List.of(oy, oy + oh - h, oy + oh, oy - h));
			}
		}

		return new int[] {nearest(x, xs), nearest(y, ys)};
	}

	private static int nearest(int value, List<Integer> targets) {
		int best = value;
		int bestDistance = SNAP + 1;
		for (int target : targets) {
			int distance = Math.abs(target - value);
			if (distance < bestDistance) {
				best = target;
				bestDistance = distance;
			}
		}

		return best;
	}

	// --- akcje ---

	private void open(Screen screen) {
		//? if <26.2 {
		this.minecraft.setScreen(screen);
		//?} else {
		/*this.minecraft.gui.setScreen(screen);
		*///?}
	}

	private void scale(Block block, float delta) {
		int x = this.x(block);
		int y = this.y(block);
		block.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round((block.scale + delta) * 100.0F) / 100.0F));
		this.place(block, x, y);
	}

	private void duplicate(Block block) {
		Block copy = block.copy();
		this.module.blocks().add(copy);
		this.place(copy, this.x(block) + 12, this.y(block) + 12);
		this.selected = copy;
	}

	private void swap(Block block, CustomF3.Group group) {
		int x = this.x(block);
		int y = this.y(block);
		block.group = group.id();
		block.resetColors();
		this.place(block, x, y);
	}

	/** The menu is measured in the font it is drawn with; this screen is not in the scale of the menu, so the font has to be asked for. */
	private static ContextMenu openMenu(net.minecraft.client.gui.Font font, int mx, int my, int w, int h, List<ContextMenu.Entry> entries) {
		MenuFont.panel = Theme.slab;
		try {
			return ContextMenu.open(font, mx, my, w, h, entries);
		} finally {
			MenuFont.panel = false;
		}
	}

	private void groupMenu(int mx, int my, java.util.function.Consumer<CustomF3.Group> pick) {
		List<ContextMenu.Entry> entries = new ArrayList<>();
		for (CustomF3.Group group : CustomF3.GROUPS) {
			entries.add(ContextMenu.Entry.of(group.label(), () -> pick.accept(group)));
		}

		this.menu = openMenu(this.font, mx, my, this.width, this.height, entries);
	}

	/** Lista części tekstu, których kolor można zmienić (osie X, Y, Z tylko w XYZ). */
	private void colorMenu(Block block, int mx, int my) {
		List<ContextMenu.Entry> entries = new ArrayList<>();
		entries.add(ContextMenu.Entry.of("Etykieta", () -> this.open(new ColorScreen(this, block.label))));
		if (block.group.equals("xyz")) {
			entries.add(ContextMenu.Entry.of("Oś X", () -> this.open(new ColorScreen(this, block.axisX))));
			entries.add(ContextMenu.Entry.of("Oś Y", () -> this.open(new ColorScreen(this, block.axisY))));
			entries.add(ContextMenu.Entry.of("Oś Z", () -> this.open(new ColorScreen(this, block.axisZ))));
		} else {
			entries.add(ContextMenu.Entry.of("Liczby", () -> this.open(new ColorScreen(this, block.number))));
		}

		entries.add(ContextMenu.Entry.of("Tekst", () -> this.open(new ColorScreen(this, block.text))));
		entries.add(ContextMenu.Entry.of("Separatory", () -> this.open(new ColorScreen(this, block.separator))));
		this.menu = openMenu(this.font, mx, my, this.width, this.height, entries);
	}

	private void blockMenu(Block block, int mx, int my) {
		List<Block> blocks = this.module.blocks();
		this.selected = block;
		this.menu = openMenu(this.font, mx, my, this.width, this.height, List.of(
			ContextMenu.Entry.of("Usuń", () -> blocks.remove(block)),
			ContextMenu.Entry.of("Duplikuj", () -> this.duplicate(block)),
			ContextMenu.Entry.of("Zamień na…", () -> this.groupMenu(mx, my, group -> this.swap(block, group))),
			ContextMenu.Entry.of("Większy", () -> this.scale(block, STEP)),
			ContextMenu.Entry.of("Mniejszy", () -> this.scale(block, -STEP)),
			ContextMenu.Entry.of("Kolory…", () -> this.colorMenu(block, mx, my)),
			ContextMenu.Entry.of("Na wierzch", () -> {
				blocks.remove(block);
				blocks.add(block);
			}),
			ContextMenu.Entry.of("Na spód", () -> {
				blocks.remove(block);
				blocks.add(0, block);
			})));
	}

	private void emptyMenu(int mx, int my) {
		this.menu = openMenu(this.font, mx, my, this.width, this.height, List.of(
			ContextMenu.Entry.of("Dodaj blok…", () -> this.groupMenu(mx, my, group -> {
				Block block = new Block(group.id(), 0.0F, 0.0F, 1.0F);
				this.module.blocks().add(block);
				this.place(block, mx, my);
				this.selected = block;
			})),
			ContextMenu.Entry.of("Przywróć układ domyślny", () -> {
				this.module.resetLayout();
				this.selected = null;
			})));
	}

	// --- hooki testowe ---

	/** Do testu: otwiera menu bloku o danym indeksie tak, jakby kliknięto go prawym przyciskiem. */
	public void blockMenuForTest(int index) {
		Block block = this.module.blocks().get(index);
		this.blockMenu(block, this.x(block) + 4, this.y(block) + 4);
	}

	/** Do testu: otwiera menu pustego miejsca (środek ekranu, niżej). */
	public void emptyMenuForTest() {
		this.emptyMenu(this.width / 2 - 40, this.height / 2 + 30);
	}

	/** Do testu: klika pozycję otwartego menu; akcja może otworzyć kolejne menu. */
	public void menuClickForTest(int entry) {
		ContextMenu open = this.menu;
		open.click(open.box().x() + 10, open.box().y() + 3 + entry * ContextMenu.ROW_H + 7);
		if (this.menu == open) {
			this.menu = null;
		}
	}

	// --- wejście ---

	private static int button(MouseButtonEvent click) {
		//? if <26.3 {
		return click.button();
		//?} else {
		/*return ModuleKeys.button(click.button());
		*///?}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.menu != null) {
			ContextMenu open = this.menu;
			boolean inside = open.click(click.x(), click.y());
			// Akcja mogła otworzyć kolejne menu (np. wybór grupy), wtedy zostaje ono.
			if (this.menu == open) {
				this.menu = null;
			}

			return inside || super.mouseClicked(click, doubled);
		}

		Block block = this.blockAt(click.x(), click.y());
		if (button(click) == 1) {
			if (block != null) {
				this.blockMenu(block, (int) click.x(), (int) click.y());
			} else {
				this.emptyMenu((int) click.x(), (int) click.y());
			}

			Ui.click();
			return true;
		}

		if (button(click) == 0 && block != null) {
			this.selected = block;
			this.dragging = block;
			this.grabX = (int) click.x() - this.x(block);
			this.grabY = (int) click.y() - this.y(block);
			return true;
		}

		this.selected = null;
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.dragging != null) {
			int[] at = this.snap(this.dragging, (int) click.x() - this.grabX, (int) click.y() - this.grabY);
			this.place(this.dragging, at[0], at[1]);
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		this.dragging = null;
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		Block block = this.blockAt(mouseX, mouseY);
		if (block != null) {
			this.scale(block, (float) Math.signum(verticalAmount) * 0.1F);
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		if (this.selected != null && this.menu == null) {
			// GLFW key codes: Delete, Right, Left, Down, Up.
			int key = input.key();
			int dx = key == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT ? 1 : key == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT ? -1 : 0;
			int dy = key == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN ? 1 : key == com.mojang.blaze3d.platform.InputConstants.KEY_UP ? -1 : 0;
			if (key == com.mojang.blaze3d.platform.InputConstants.KEY_DELETE) {
				this.module.blocks().remove(this.selected);
				this.selected = null;
				return true;
			}

			if (dx != 0 || dy != 0) {
				this.place(this.selected, this.x(this.selected) + dx, this.y(this.selected) + dy);
				return true;
			}
		}

		return super.keyPressed(input);
	}

	/** Bez rozmycia i przyciemnienia: ekran F3 w grze też leży na ostrym obrazie. */
	@Override
	//? if <26.1.2 {
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractBackground(GuiGraphics context) {
	*///?}
	}

	@Override
	public void onClose() {
		this.module.save();
		ConfigManager.save();
		this.open(this.parent);
	}

	// --- rysowanie ---

	/** Cienka półprzezroczysta ramka wokół bloku; widać ją tylko pod kursorem (albo przy zaznaczonym i przeciąganym). */
	private static void outline(GuiGraphics context, int x, int y, int w, int h, int color) {
		context.fill(x - 1, y - 1, x + w + 1, y, color);
		context.fill(x - 1, y + h, x + w + 1, y + h + 1, color);
		context.fill(x - 1, y, x, y + h, color);
		context.fill(x + w, y, x + w + 1, y + h, color);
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
		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		Block hover = this.menu == null ? this.blockAt(mouseX, mouseY) : null;
		for (Block block : this.module.blocks()) {
			int x = this.x(block);
			int y = this.y(block);
			int w = this.w(block);
			int h = this.h(block);
			CustomF3.draw(context, this.font, this.lines(block), block.scale, x, y, this.module.backgroundArgb());
			if (block == hover || block == this.dragging || block == this.selected) {
				boolean chosen = block == this.selected || block == this.dragging;
				outline(context, x, y, w, h, Theme.slab && chosen ? Theme.ACCENT : 0x80FFFFFF);
				if (Theme.slab && chosen) {
					this.sizeLabel(context, block, x, y, h);
				}
			}
		}

		String hint = Lang.t("Przeciągnij blok  ·  PPM: menu  ·  kółko: rozmiar  ·  strzałki: 1 px  ·  Del: usuń  ·  Esc: gotowe");
		MenuFont.panel = Theme.slab;
		try {
			if (Theme.slab) {
				String shown = Draw.fit(this.font, hint, this.width - 32);
				int hintW = this.font.width(shown) + 20;
				int hintX = (this.width - hintW) / 2;
				Draw.cut(context, hintX, this.height - 22, hintW, 18, 5, Draw.TR | Draw.BL, Theme.PAGE);
				Draw.text(context, this.font, shown, hintX + 10, this.height - 17, Theme.TEXT_2);
			} else {
				int hintX = (this.width - this.font.width(hint)) / 2;
				context.fill(hintX - 4, this.height - 15, hintX + this.font.width(hint) + 4, this.height - 3, 0x90000000);
				context.drawString(this.font, hint, hintX, this.height - 13, 0xFFFFFFFF, true);
			}

			if (this.menu != null) {
				this.menu.render(context, this.font, mouseX, mouseY);
			}
		} finally {
			MenuFont.panel = false;
		}
	}

	/** Size of the chosen block, under it (above it at the bottom of the screen). */
	private void sizeLabel(GuiGraphics context, Block block, int x, int y, int h) {
		MenuFont.panel = true;
		String size = Math.round(block.scale * 100.0F) + "%";
		int w = this.font.width(size) + 10;
		int ly = y + h + 3 + 13 > this.height - 24 ? y - 16 : y + h + 3;
		Draw.cut(context, x, ly, w, 13, 3, Draw.TR | Draw.BL, Theme.PAGE);
		Draw.text(context, this.font, size, x + 5, ly + 3, Theme.TEXT);
		MenuFont.panel = false;
	}
}
