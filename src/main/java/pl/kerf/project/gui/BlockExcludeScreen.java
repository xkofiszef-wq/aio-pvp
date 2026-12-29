package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.module.Modules;

/**
 * Exclude lista Block Auto Clickera: na górze siatka wykluczonych bloków, pod nią siatka wszystkich bloków z wyszukiwarką.
 * Same kwadraciki z ikonami (bez nazw), nazwa pokazuje się po najechaniu. Klik dodaje blok do listy albo go z niej usuwa.
 */
public class BlockExcludeScreen extends Screen implements MenuScale.Scaled {
	private static final int CELL = 22;
	private static final int HEADER = 14;
	private final Screen parent;
	private final List<Block> all = new ArrayList<>();
	private List<Block> shown = List.of();
	private EditBox search;
	private String query = "";
	private int scroll;
	private int left;
	private int panelW;
	private int listTop;
	private int top;
	private int bottom;
	private final SlabFrame frame = new SlabFrame();

	/** Blok do wyboru: item (to on jest w ręce), ikona i nazwa w języku gry. */
	protected record Block(Item item, String id, ItemStack icon, String name) {
	}

	private record Placed(Block block, String header, int x, int y) {
	}

	public BlockExcludeScreen(Screen parent) {
		this(parent, "Exclude lista", true);
	}

	protected BlockExcludeScreen(Screen parent, String title, boolean blocksOnly) {
		super(Component.literal(Lang.t(title)));
		this.parent = parent;
		for (Item item : BuiltInRegistries.ITEM) {
			if ((item instanceof BlockItem || !blocksOnly && item != net.minecraft.world.item.Items.AIR) && ready(item)) {
				ItemStack stack = new ItemStack(item);
				this.all.add(new Block(item, BuiltInRegistries.ITEM.getKey(item).toString(), stack, stack.getHoverName().getString()));
			}
		}

		this.filter();
	}

	/** W 26.x przedmioty mają dane (ikona, nazwa) dopiero w świecie; na ekranie tytułowym siatka jest pusta. */
	private static boolean ready(Item item) {
		//? if <26.1.2 {
		return true;
		//?} else {
		/*return item.builtInRegistryHolder().areComponentsBound();
		*///?}
	}

	private void filter() {
		String q = this.query.toLowerCase(Locale.ROOT).strip();
		this.shown = q.isEmpty() ? this.all : this.all.stream().filter(b -> b.name().toLowerCase(Locale.ROOT).contains(q) || b.id().contains(q)).toList();
		this.scroll = 0;
	}

	/** Texts of the screen: what it is for, the header of the first grid, the text when it is empty, the header of the second one, the hint at the bottom. */
	protected String[] texts() {
		return new String[] {"Bloki, których auto clicker nie przyspiesza", "Wykluczone (klik usuwa)", "Pusto: auto clicker przyspiesza każdy blok.",
			"Wszystkie bloki (klik dodaje)", "Najedź na kwadracik, żeby zobaczyć nazwę bloku. Te bloki stawiasz w zwykłym tempie gry."};
	}

	protected boolean chosen(Block block) {
		return Modules.BLOCK_CLICKER.isExcluded(block.item());
	}

	protected void pick(Block block) {
		Modules.BLOCK_CLICKER.toggleExcluded(block.item());
		ConfigManager.save();
	}

	/** The entry of an item, null when it is not on the list. */
	protected Block block(Item item) {
		return this.all.stream().filter(b -> b.item() == item).findFirst().orElse(null);
	}

	/** Wykluczone bloki w kolejności dodania (pomija id, których ta wersja gry nie zna). */
	protected List<Block> first() {
		List<Block> blocks = new ArrayList<>();
		for (String id : Modules.BLOCK_CLICKER.excluded()) {
			Identifier key = Identifier.tryParse(id);
			if (key == null) {
				continue;
			}

			Item item = BuiltInRegistries.ITEM.getValue(key);
			if (item instanceof BlockItem && ready(item)) {
				ItemStack stack = new ItemStack(item);
				blocks.add(new Block(item, id, stack, stack.getHoverName().getString()));
			}
		}

		return blocks;
	}

	@Override
	protected void init() {
		boolean page = Ui.embedded(this, this.parent);
		this.frame.layout(this, page, 420, 360);
		// The range of the content: the screen without margins, the window under its title or the page of the menu.
		this.top = this.frame.on ? this.frame.y + SlabFrame.HEAD - 4 : Theme.slab ? 0 : Ui.PAD;
		this.bottom = this.frame.on ? this.frame.bottom() - 6 : this.height - (Theme.slab ? 4 : Ui.PAD);
		this.panelW = this.frame.on ? this.frame.w - 12 : page ? this.width - (Theme.slab ? 12 : 4) : Math.min(this.width - 12, 420);
		this.left = (this.width - this.panelW) / 2;
		int inner = this.left + 8;
		int sw = Math.max(90, Math.min(170, (this.panelW - 16) / 2));
		this.search = Fields.plain(this.font, "Szukaj...", "Szukaj...", 32);
		this.search.setValue(this.query);
		this.search.setResponder(text -> {
			this.query = text;
			this.filter();
		});
		this.addRenderableWidget(this.search);
		Stack.row(0, Leaf.of(r -> Fields.place(this.search, r.x() + 16, r.y(), sw - 20, 10)).w(sw)).justify(Align.END).layout(inner, this.top + 10, this.panelW - 16, 10);
		this.listTop = this.top + 32;
		if (!page && !this.frame.on) {
			FlatButton done = FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(0, 0, 10, 20).build();
			this.addRenderableWidget(done);
			Stack.row(0, Leaf.widget(done)).layout(inner, this.bottom - 26, this.panelW - 16, 20);
		}
	}

	private int listBottom() {
		return this.bottom - (Theme.slab || Ui.embedded(this, this.parent) ? 26 : 52);
	}

	/** Rozmieszczenie: nagłówek i siatka wykluczonych, potem nagłówek i siatka wszystkich bloków (po wyszukaniu). */
	private List<Placed> layout(int inner, int innerW) {
		List<Placed> placed = new ArrayList<>();
		int cols = Math.max(1, innerW / CELL);
		int[] y = {this.listTop - this.scroll};
		List<Block> excluded = this.first();
		String[] texts = this.texts();
		placed.add(new Placed(null, Lang.t(texts[1]) + "  " + excluded.size(), inner, y[0]));
		y[0] += HEADER;
		this.grid(placed, excluded, inner, cols, y);
		if (excluded.isEmpty()) {
			placed.add(new Placed(null, Lang.t(texts[2]), inner, y[0]));
			y[0] += HEADER;
		}

		y[0] += 6;
		placed.add(new Placed(null, Lang.t(texts[3]), inner, y[0]));
		y[0] += HEADER;
		this.grid(placed, this.shown, inner, cols, y);
		return placed;
	}

	private void grid(List<Placed> placed, List<Block> blocks, int inner, int cols, int[] y) {
		for (int i = 0; i < blocks.size(); i++) {
			placed.add(new Placed(blocks.get(i), null, inner + i % cols * CELL, y[0] + i / cols * CELL));
		}

		y[0] += (blocks.size() + cols - 1) / cols * CELL;
	}

	private int contentHeight(int inner, int innerW) {
		int bottom = 0;
		for (Placed placed : this.layout(inner, innerW)) {
			bottom = Math.max(bottom, placed.y() + (placed.block() == null ? HEADER : CELL));
		}

		return bottom + this.scroll - this.listTop;
	}

	@Override
	//? if <26.1.2 {
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.renderBackground(context, mouseX, mouseY, deltaTicks);
	//?} else if <26.4 {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.extractBackground(context, mouseX, mouseY, deltaTicks);
	*///?} else {
	/*public void extractBackground(GuiGraphics context) {
		super.extractBackground(context);
	*///?}
		if (!Theme.slab && !Ui.embedded(this, this.parent)) {
			Ui.panel(context, this.left, Ui.PAD, this.panelW, this.height - 2 * Ui.PAD);
		}
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY();
	*///?}
		this.frame.draw(context, this.font, this.title.getString(), mouseX, mouseY);
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		String count = Lang.t(this.texts()[0]);
		int sw = this.search.getWidth() + 20;
		context.drawString(this.font, Ui.ellipsis(this.font, count, innerW - sw - 10), inner, this.top + 11, Theme.TEXT_3, false);
		Ui.field(context, this.search.getX() - 16, this.top + 6, sw, 16, this.getFocused() == this.search, true);
		int bottom = this.listBottom();
		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.contentHeight(inner, innerW) - (bottom - this.listTop))));
		context.enableScissor(inner - 2, this.listTop - 2, inner + innerW + 2, bottom);
		List<Placed> layout = this.layout(inner, innerW);
		for (Placed placed : layout) {
			if (placed.y() + CELL < this.listTop - 2 || placed.y() > bottom) {
				continue;
			}

			if (placed.block() == null) {
				context.drawString(this.font, placed.header(), inner + 2, placed.y() + 3, Theme.TEXT_3, false);
				continue;
			}

			Block block = placed.block();
			boolean on = this.chosen(block);
			boolean hover = Ui.inside(mouseX, mouseY, placed.x(), placed.y(), CELL - 2, CELL - 2) && mouseY >= this.listTop && mouseY < bottom;
			Draw.roundExact(context, placed.x(), placed.y(), CELL - 2, CELL - 2, 3,
				hover ? Theme.SURFACE_HOVER : on ? Theme.alpha(Theme.ACCENT, 0x40) : Theme.SURFACE);
			//? if <26.1.2 {
			context.renderItem(block.icon(), placed.x() + 2, placed.y() + 2);
			//?} else {
			/*context.item(block.icon(), placed.x() + 2, placed.y() + 2);
			*///?}
			if (hover) {
				Tip.offer(block.name());
			}
		}

		context.disableScissor();
		if (this.all.isEmpty()) {
			int y = layout.get(layout.size() - 1).y() + HEADER + 4;
			EmptyState.render(context, this.font, inner, y, innerW, Math.max(40, Math.min(80, bottom - y)), Draw.Icon.SEARCH, "Wejdź do świata, żeby zobaczyć bloki.", "Lista działa też bez tego, a ikony gra wczytuje dopiero w świecie.");
		} else if (this.shown.isEmpty()) {
			int y = layout.get(layout.size() - 1).y() + HEADER + 4;
			if (y < bottom - 40) {
				EmptyState.render(context, this.font, inner, y, innerW, Math.min(80, bottom - y), Draw.Icon.SEARCH, "Brak wyników.", "Zmień albo wyczyść wyszukiwanie.");
			}
		}

		int tipY = bottom + 4;
		for (String line : Ui.wrap(this.font, Lang.t(this.texts()[4]), innerW, 2)) {
			context.drawString(this.font, line, inner, tipY, Theme.TEXT_3, false);
			tipY += 10;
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

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.frame.click(this, click.x(), click.y())) {
			return true;
		}

		int inner = this.left + 8;
		if (SettingsScreen.button(click) == 0 && click.y() >= this.listTop && click.y() < this.listBottom()) {
			for (Placed placed : this.layout(inner, this.panelW - 16)) {
				if (placed.block() != null && Ui.inside(click.x(), click.y(), placed.x(), placed.y(), CELL - 2, CELL - 2)) {
					Ui.click();
					this.pick(placed.block());
					return true;
				}
			}
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll -= (int) Math.signum(verticalAmount) * CELL * 2;
		return true;
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}
}
