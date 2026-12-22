package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import pl.kerf.project.Lang;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Buttons;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.module.ItemTracker;
import pl.kerf.project.module.Modules;

/**
 * Lista Item Trackera. Każdy wpis to karta: z lewej ikona itemu (model z paczki serwera albo z Minecrafta), obok nazwa,
 * pod nią kolor podświetlenia i pole z enchantami (klik na enchant zmienia poziom, prawy klik obniża, krzyżyk usuwa,
 * "+ Enchant" dodaje). Itemy dodajesz z ręki albo z wyboru: najpierw custom itemy zapamiętane z serwerów, potem wszystkie
 * itemy gry. Wybór itemu i enchantu to ta sama strona z wyszukiwarką.
 */
public class ItemTrackerScreen extends Screen implements MenuScale.Scaled {
	private static final int ROW = 48;
	private static final int ICON = 34;
	private static final int CELL = 22;
	private static final int MODE_LIST = 0;
	private static final int MODE_ITEMS = 1;
	private static final int MODE_ENCHANTS = 2;
	/** Zapasowa lista enchantów, gdy nie ma świata (menu główne): id -> najwyższy poziom. */
	private static final String[][] VANILLA_ENCHANTS = {
		{"sharpness", "5"}, {"smite", "5"}, {"bane_of_arthropods", "5"}, {"knockback", "2"}, {"fire_aspect", "2"}, {"looting", "3"}, {"sweeping_edge", "3"},
		{"protection", "4"}, {"fire_protection", "4"}, {"blast_protection", "4"}, {"projectile_protection", "4"}, {"feather_falling", "4"}, {"thorns", "3"},
		{"respiration", "3"}, {"aqua_affinity", "1"}, {"depth_strider", "3"}, {"frost_walker", "2"}, {"soul_speed", "3"}, {"swift_sneak", "3"},
		{"efficiency", "5"}, {"silk_touch", "1"}, {"fortune", "3"}, {"unbreaking", "3"}, {"mending", "1"},
		{"power", "5"}, {"punch", "2"}, {"flame", "1"}, {"infinity", "1"}, {"multishot", "1"}, {"piercing", "4"}, {"quick_charge", "3"},
		{"loyalty", "3"}, {"impaling", "5"}, {"riptide", "3"}, {"channeling", "1"}, {"density", "5"}, {"breach", "4"}, {"wind_burst", "3"},
		{"luck_of_the_sea", "3"}, {"lure", "3"}, {"binding_curse", "1"}, {"vanishing_curse", "1"}
	};

	private final Screen parent;
	private int mode = MODE_LIST;
	private ItemTracker.Entry target;
	private EditBox search;
	private FlatButton addButton;
	private FlatButton handButton;
	private FlatButton backButton;
	private String query = "";
	private int scroll;
	/** Menu pod prawym przyciskiem na wpisie listy. */
	private ContextMenu menu;
	/** Wpisy wjeżdżają kaskadą po otwarciu, hover przechodzi płynnie. */
	private final Entrance entrance = new Entrance();
	private final Hovers<ItemTracker.Entry> hovers = new Hovers<>();
	private int left;
	private int panelW;
	private int listTop;
	private int top;
	private int bottom;
	private final SlabFrame frame = new SlabFrame();
	/** Wyniki wyboru: itemy (Pick z ikoną) albo enchanty. */
	private final List<Pick> picks = new ArrayList<>();

	/** Pozycja w wyborze: item (z serwera albo z gry) albo enchant. */
	private record Pick(String id, String label, ItemStack icon, ItemTracker.Seen seen, int maxLevel, boolean header) {
	}

	public ItemTrackerScreen(Screen parent) {
		super(Component.literal("Item Tracker"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		boolean page = Ui.embedded(this, this.parent);
		this.frame.layout(this, page, 460, 320);
		// The range of the content: the screen without margins, the window under its title or the page of the menu.
		this.top = this.frame.on ? this.frame.y + SlabFrame.HEAD - 4 : Theme.slab ? 0 : Ui.PAD;
		this.bottom = this.frame.on ? this.frame.bottom() - 6 : this.height - (Theme.slab ? 4 : Ui.PAD);
		this.panelW = this.frame.on ? this.frame.w - 12 : page ? this.width - (Theme.slab ? 12 : 4) : Math.min(this.width - 12, 460);
		this.left = (this.width - this.panelW) / 2;
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		int sw = Math.max(90, Math.min(170, innerW / 2 - 20));
		this.search = Fields.plain(this.font, "Szukaj...", "Szukaj...", 40);
		this.search.setValue(this.query);
		this.search.setResponder(text -> {
			this.query = text;
			this.refresh();
		});
		this.addRenderableWidget(this.search);
		this.addButton = Buttons.create("+ Dodaj item", FlatButton.Style.PRIMARY, () -> this.open(MODE_ITEMS, null));
		this.handButton = Buttons.create("Z ręki", FlatButton.Style.SECONDARY, this::addFromHand);
		this.backButton = Buttons.create("Wróć", FlatButton.Style.SECONDARY, () -> this.open(MODE_LIST, null));
		this.addRenderableWidget(this.addButton);
		this.addRenderableWidget(this.handButton);
		this.addRenderableWidget(this.backButton);
		int top = this.top + 6;
		Stack.row(6, Leaf.widget(this.handButton).w(Buttons.fittedWidth(this.font, "Z ręki")),
			Leaf.widget(this.addButton).w(Buttons.fittedWidth(this.font, "+ Dodaj item"))).justify(Align.END).layout(inner, top, innerW, 18);
		Stack.row(6, Leaf.of(r -> Fields.place(this.search, r.x() + 16, r.y() + 5, sw - 20, 10)).w(sw),
			Leaf.widget(this.backButton).w(Buttons.fittedWidth(this.font, "Wróć"))).justify(Align.END).layout(inner, top, innerW, 18);
		this.listTop = this.top + 32;
		if (!page && !this.frame.on) {
			FlatButton done = FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(0, 0, 10, 20).build();
			this.addRenderableWidget(done);
			Stack.row(0, Leaf.widget(done)).layout(inner, this.bottom - 26, innerW, 20);
		}

		this.open(this.mode, this.target);
	}

	/** Przełącza stronę: lista wpisów, wybór itemu albo wybór enchantu do wpisu. */
	private void open(int mode, ItemTracker.Entry target) {
		this.mode = mode;
		this.target = target;
		this.scroll = 0;
		boolean list = mode == MODE_LIST;
		pl.kerf.project.render.Compat.visible(this.addButton, list);
		pl.kerf.project.render.Compat.visible(this.handButton, list);
		pl.kerf.project.render.Compat.visible(this.backButton, !list);
		pl.kerf.project.render.Compat.visible(this.search, !list);
		if (list) {
			this.setFocused(null);
		} else {
			this.search.setValue("");
			this.setFocused(this.search);
		}

		this.query = "";
		this.refresh();
	}

	private void refresh() {
		this.picks.clear();
		this.scroll = 0;
		String q = ItemTracker.lower(this.query.strip());
		if (this.mode == MODE_ITEMS) {
			String server = ItemTracker.server(this.minecraft);
			List<ItemTracker.Seen> seen = new ArrayList<>(Modules.ITEM_TRACKER.seen());
			// Itemy z tego serwera najpierw.
			seen.sort((a, b) -> Boolean.compare(!a.server().equals(server), !b.server().equals(server)));
			boolean header = false;
			for (ItemTracker.Seen s : seen) {
				String label = s.name().isEmpty() ? s.item() : s.name();
				if (!q.isEmpty() && !ItemTracker.lower(label).contains(q) && !s.item().contains(q)) {
					continue;
				}

				if (!header) {
					this.picks.add(new Pick("", Lang.t("Custom itemy z serwera"), ItemStack.EMPTY, null, 0, true));
					header = true;
				}

				this.picks.add(new Pick(s.item(), label + "  (" + s.server() + ")", ItemTracker.stackOf(s.item(), s.name(), s.model(), s.stack()), s, 0, false));
			}

			this.picks.add(new Pick("", Lang.t("Itemy z Minecrafta"), ItemStack.EMPTY, null, 0, true));
			for (Item item : BuiltInRegistries.ITEM) {
				if (item == Items.AIR) {
					continue;
				}

				ItemStack stack = new ItemStack(item);
				String id = BuiltInRegistries.ITEM.getKey(item).toString();
				String name = stack.getHoverName().getString();
				if (q.isEmpty() || ItemTracker.lower(name).contains(q) || id.contains(q)) {
					this.picks.add(new Pick(id, name, stack, null, 0, false));
				}
			}
		} else if (this.mode == MODE_ENCHANTS && this.target != null) {
			ItemStack stack = this.target.icon();
			List<Pick> fitting = new ArrayList<>();
			List<Pick> other = new ArrayList<>();
			if (this.minecraft.level != null) {
				var registry = this.minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				registry.listElements().forEach(holder -> {
					String id = holder.getRegisteredName();
					String name = holder.value().description().getString();
					if (this.target.enchants.containsKey(id) || !q.isEmpty() && !ItemTracker.lower(name).contains(q) && !id.contains(q)) {
						return;
					}

					Pick pick = new Pick(id, name, ItemStack.EMPTY, null, holder.value().getMaxLevel(), false);
					(fits(holder, stack) ? fitting : other).add(pick);
				});
			} else {
				for (String[] e : VANILLA_ENCHANTS) {
					String id = "minecraft:" + e[0];
					String name = Component.translatable("enchantment.minecraft." + e[0]).getString();
					if (this.target.enchants.containsKey(id) || !q.isEmpty() && !ItemTracker.lower(name).contains(q) && !id.contains(q)) {
						continue;
					}

					other.add(new Pick(id, name, ItemStack.EMPTY, null, Integer.parseInt(e[1]), false));
				}
			}

			fitting.sort((a, b) -> a.label().compareToIgnoreCase(b.label()));
			other.sort((a, b) -> a.label().compareToIgnoreCase(b.label()));
			if (!fitting.isEmpty()) {
				this.picks.add(new Pick("", Lang.t("Pasują do tego itemu"), ItemStack.EMPTY, null, 0, true));
				this.picks.addAll(fitting);
			}

			if (!other.isEmpty()) {
				this.picks.add(new Pick("", Lang.t(fitting.isEmpty() ? "Enchanty" : "Pozostałe"), ItemStack.EMPTY, null, 0, true));
				this.picks.addAll(other);
			}
		}
	}

	private static boolean fits(Holder<Enchantment> holder, ItemStack stack) {
		try {
			return holder.value().canEnchant(stack);
		} catch (RuntimeException e) {
			return false;
		}
	}

	private static boolean enchantable(ItemTracker.Entry entry) {
		ItemStack stack = new ItemStack(entry.itemType());
		return stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK) || stack.isEnchantable();
	}

	private void addFromHand() {
		if (this.minecraft.player == null || this.minecraft.player.getMainHandItem().isEmpty()) {
			Notifications.push("Item Tracker", "Weź item do ręki", Theme.WARNING);
			return;
		}

		if (Modules.ITEM_TRACKER.entries().size() >= ItemTracker.ENTRIES_MAX) {
			return;
		}

		Modules.ITEM_TRACKER.addFrom(this.minecraft.player.getMainHandItem());
	}

	// ---------- rysowanie ----------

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
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		this.frame.draw(context, this.font, this.title.getString(), mouseX, mouseY);
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		if (this.mode == MODE_LIST) {
			int count = Modules.ITEM_TRACKER.entries().size();
			context.drawString(this.font, Ui.ellipsis(this.font, count + " " + Lang.t("na liście"), innerW / 2), inner, this.top + 11, Theme.TEXT_3, false);
			this.renderEntries(context, inner, innerW, mouseX, mouseY);
		} else {
			String title = this.mode == MODE_ITEMS ? Lang.t("Wybierz item") : Lang.t("Dodaj enchant: ") + (this.target == null ? "" : this.target.displayName());
			context.drawString(this.font, Ui.ellipsis(this.font, title, innerW - this.search.getWidth() - 80), inner, this.top + 11, Theme.TEXT_2, false);
			Ui.field(context, this.search.getX() - 16, this.top + 6, this.search.getWidth() + 20, 18, this.getFocused() == this.search, true);
			if (this.mode == MODE_ITEMS) {
				this.renderItemPicks(context, inner, innerW, mouseX, mouseY);
			} else {
				this.renderEnchantPicks(context, inner, innerW, mouseX, mouseY);
			}
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		if (this.menu != null) {
			this.menu.render(context, this.font, mouseX, mouseY);
		} else if (!Ui.embedded(this, this.parent)) {
			Tip.render(context, mouseX, mouseY);
		}
	}

	private int listBottom() {
		return this.bottom - (Theme.slab || Ui.embedded(this, this.parent) ? 6 : 32);
	}

	private void renderEntries(GuiGraphics context, int inner, int innerW, int mouseX, int mouseY) {
		List<ItemTracker.Entry> entries = Modules.ITEM_TRACKER.entries();
		if (entries.isEmpty()) {
			EmptyState.render(context, this.font, inner, this.listTop, innerW, this.listBottom() - this.listTop, Draw.Icon.ITEMS, "Brak śledzonych itemów",
					"Pusto. Dodaj item z listy albo weź go do ręki i kliknij \"Z ręki\" (zapisze też nazwę, model z paczki serwera i enchanty).");

			return;
		}

		int rows = Math.max(1, (this.listBottom() - this.listTop) / ROW);
		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, entries.size() - rows)));
		context.enableScissor(inner - 2, this.listTop - 2, inner + innerW + 2, this.listBottom());
		for (int i = 0; i < rows + 1 && i + this.scroll < entries.size(); i++) {
			ItemTracker.Entry entry = entries.get(i + this.scroll);
			int ry = this.listTop + i * ROW + this.entrance.offset(i, 8);
			this.renderEntry(context, entry, inner, ry, innerW, mouseX, mouseY);
		}

		context.disableScissor();
	}

	/** Karta wpisu: ramka, ikona, nazwa, kolor, enchanty, oko i kosz. */
	private void renderEntry(GuiGraphics context, ItemTracker.Entry entry, int x, int y, int w, int mouseX, int mouseY) {
		boolean hover = this.menu == null && Ui.inside(mouseX, mouseY, x, y, w, ROW - 4) && mouseY < this.listBottom();
		Ui.card(context, x, y, w, ROW - 4, this.hovers.get(entry, hover));
		int color = 0xFF000000 | entry.color.rgb();
		// Pasek koloru na lewej krawędzi, żeby od razu było widać, który wpis świeci jakim kolorem.
		Draw.roundExact(context, x + 1, y + 6, 2, ROW - 16, 1, entry.enabled ? color : Theme.TEXT_4);

		// Ikona (czerwony kwadrat ze szkicu): item rysowany x2, z modelem z paczki serwera, gdy na serwerze.
		int ix = x + 7;
		int iy = y + 5;
		Draw.roundExact(context, ix, iy, ICON, ICON, 4, Theme.INSET);
		if (!Theme.slab) {
			Draw.outlineExact(context, ix, iy, ICON, ICON, 4, Theme.BORDER);
		}

		context.pose().pushMatrix();
		context.pose().translate(ix + 1, iy + 1);
		context.pose().scale(2.0F, 2.0F);
		//? if <26.1.2 {
		context.renderItem(entry.icon(), 0, 0);
		//?} else {
		/*context.item(entry.icon(), 0, 0);
		*///?}
		context.pose().popMatrix();
		if (Ui.inside(mouseX, mouseY, ix, iy, ICON, ICON)) {
			Tip.offer(entry.item + (entry.model.isEmpty() ? "" : "\n" + Lang.t("Model z paczki serwera: ") + entry.model));
		}

		// Prawa strona: oko (włącz/wyłącz wpis) i kosz.
		int dx = x + w - 20;
		int ex = dx - 20;
		boolean eyeHover = Ui.inside(mouseX, mouseY, ex, y + 6, 16, 16);
		boolean delHover = Ui.inside(mouseX, mouseY, dx, y + 6, 16, 16);
		if (eyeHover) {
			Draw.round(context, ex, y + 6, 16, 16, 3, Theme.SURFACE_3);
			Tip.offer(entry.enabled ? "Wyłącz podświetlanie tego itemu" : "Włącz podświetlanie tego itemu");
		}

		if (delHover) {
			Draw.round(context, dx, y + 6, 16, 16, 3, Theme.alpha(Theme.DANGER, 0x40));
			Tip.offer("Usuń z listy");
		}

		Draw.icon(context, entry.enabled ? Draw.Icon.EYE : Draw.Icon.EYE_OFF, ex + 4, y + 10, eyeHover ? Theme.TEXT : Theme.TEXT_3);
		Draw.icon(context, Draw.Icon.TRASH, dx + 4, y + 10, delHover ? Theme.DANGER : Theme.TEXT_3);

		// Nazwa (zielona linia ze szkicu) i znaczek "serwer" przy custom itemach.
		int tx = ix + ICON + 8;
		int nameW = ex - tx - 6;
		boolean custom = !entry.name.isEmpty() || !entry.model.isEmpty();
		String badge = custom ? Lang.t("serwer") : "";
		int badgeW = custom ? this.font.width(badge) + 8 : 0;
		// Wpis przypisany do jednego serwera: chip z adresem (przygaszony, gdy to inny serwer niż ten, na którym jesteś).
		boolean bound = !entry.server.isEmpty();
		boolean here = !bound || Modules.ITEM_TRACKER.activeHere(entry);
		String where = bound ? Ui.ellipsis(this.font, entry.server, Math.max(30, nameW / 3)) : "";
		int whereW = bound ? this.font.width(where) + 8 : 0;
		String name = Ui.ellipsis(this.font, entry.displayName(), nameW - badgeW - whereW - 8);
		context.drawString(this.font, name, tx, y + 7, entry.enabled && here ? Theme.TEXT : Theme.TEXT_3, false);
		int bx = tx + this.font.width(name) + 5;
		if (custom) {
			Draw.roundExact(context, bx, y + 5, badgeW, 11, 3, Theme.alpha(Theme.ACCENT, 0x40));
			context.drawString(this.font, badge, bx + 4, y + 7, Theme.ACCENT_TEXT, false);
			bx += badgeW + 4;
		}

		if (bound) {
			Draw.roundExact(context, bx, y + 5, whereW, 11, 3, here ? Theme.SURFACE_3 : Theme.SURFACE_2);
			context.drawString(this.font, where, bx + 4, y + 7, here ? Theme.TEXT_2 : Theme.TEXT_4, false);
			if (Ui.inside(mouseX, mouseY, bx, y + 5, whereW, 11)) {
				Tip.offer(Lang.t("Działa tylko na serwerze: ") + entry.server + (here ? "" : " (" + Lang.t("inny serwer") + ")"));
			}
		}

		// Kolor podświetlenia (z lewej od pola enchantów).
		int cy = y + 21;
		boolean colorHover = Ui.inside(mouseX, mouseY, tx, cy, 18, 18);
		Draw.roundExact(context, tx, cy, 18, 18, 4, color);
		if (!Theme.slab || colorHover) {
			Draw.outlineExact(context, tx, cy, 18, 18, 4, colorHover ? Theme.TEXT : Theme.BORDER_STRONG);
		}


		if (colorHover) {
			Tip.offer("Kolor podświetlenia: obrys i wiązka");
		}

		// Pole enchantów (niebieskie ze szkicu): chipy enchantów i "+ Enchant".
		int fx = tx + 24;
		int fw = x + w - 8 - fx;
		if (Theme.slab) {
			Ui.inset(context, fx, cy, fw, 18);
		} else {
			Draw.roundExact(context, fx, cy, fw, 18, 4, Theme.SURFACE_2);
			Draw.outlineExact(context, fx, cy, fw, 18, 4, Theme.BORDER);
		}

		for (Chip chip : this.chips(entry, fx, cy, fw)) {
			boolean chipHover = Ui.inside(mouseX, mouseY, chip.x, cy + 2, chip.w, 14);
			if (chip.id == null) {
				Draw.roundExact(context, chip.x, cy + 2, chip.w, 14, 3, chipHover ? Theme.alpha(Theme.ACCENT, 0x55) : Theme.alpha(Theme.ACCENT, 0x26));
				context.drawString(this.font, chip.text, chip.x + 5, cy + 5, Theme.ACCENT_TEXT, false);
				if (chipHover) {
					Tip.offer("Dodaj wymagany enchant");
				}
			} else {
				Draw.roundExact(context, chip.x, cy + 2, chip.w, 14, 3, chipHover ? Theme.SURFACE_HOVER : Theme.SURFACE_3);
				context.drawString(this.font, chip.text, chip.x + 5, cy + 5, Theme.slab ? Theme.TEXT : 0xFFB8A8FF, false);
				boolean xHover = Ui.inside(mouseX, mouseY, chip.x + chip.w - 12, cy + 2, 12, 14);
				context.drawString(this.font, "×", chip.x + chip.w - 9, cy + 5, xHover ? Theme.DANGER : Theme.TEXT_3, false);
				if (chipHover) {
					Tip.offer("Minimalny poziom. Klik: wyżej, prawy klik: niżej, x: usuń");
				}
			}
		}
	}

	/** Chip w polu enchantów; id == null to przycisk "+ Enchant". */
	private record Chip(String id, String text, int x, int w) {
	}

	private List<Chip> chips(ItemTracker.Entry entry, int fx, int cy, int fw) {
		List<Chip> chips = new ArrayList<>();
		int x = fx + 2;
		int limit = fx + fw - 2;
		String plus = Lang.t("+ Enchant");
		int plusW = this.font.width(plus) + 10;
		for (Map.Entry<String, Integer> e : entry.enchants.entrySet()) {
			String text = ItemTracker.enchantName(e.getKey(), e.getValue());
			int w = this.font.width(text) + 18;
			if (x + w > limit - plusW - 2) {
				text = Ui.ellipsis(this.font, text, Math.max(10, limit - plusW - 2 - x - 18));
				w = this.font.width(text) + 18;
				if (x + w > limit - plusW - 2) {
					break;
				}
			}

			chips.add(new Chip(e.getKey(), text, x, w));
			x += w + 3;
		}

		if (entry.enchants.size() < 12) {
			chips.add(new Chip(null, plus, x, plusW));
		}

		return chips;
	}

	private int columns(int innerW) {
		return Math.max(1, innerW / CELL);
	}

	/** Wybór itemu: nagłówki sekcji i siatka ikon. Zwraca rozmieszczenie przez {@link #layoutPicks}. */
	private void renderItemPicks(GuiGraphics context, int inner, int innerW, int mouseX, int mouseY) {
		context.enableScissor(inner - 2, this.listTop - 2, inner + innerW + 2, this.listBottom());
		for (Placed placed : this.layoutPicks(inner, innerW)) {
			if (placed.y + placed.h < this.listTop - 2 || placed.y > this.listBottom()) {
				continue;
			}

			Pick pick = placed.pick;
			if (pick.header()) {
				context.drawString(this.font, pick.label(), inner + 2, placed.y + 4, Theme.TEXT_3, false);
				continue;
			}

			boolean hover = Ui.inside(mouseX, mouseY, placed.x, placed.y, CELL - 2, CELL - 2) && mouseY < this.listBottom();
			Draw.roundExact(context, placed.x, placed.y, CELL - 2, CELL - 2, 3, hover ? Theme.SURFACE_HOVER : pick.seen() != null ? Theme.alpha(Theme.ACCENT, 0x26) : Theme.SURFACE);
			//? if <26.1.2 {
			context.renderItem(pick.icon(), placed.x + 2, placed.y + 2);
			//?} else {
			/*context.item(pick.icon(), placed.x + 2, placed.y + 2);
			*///?}
			if (hover) {
				Tip.offer(pick.label());
			}
		}

		context.disableScissor();
	}

	private record Placed(Pick pick, int x, int y, int h) {
	}

	private List<Placed> layoutPicks(int inner, int innerW) {
		List<Placed> placed = new ArrayList<>();
		int cols = this.columns(innerW);
		int y = this.listTop - this.scroll;
		int col = 0;
		for (Pick pick : this.picks) {
			if (pick.header()) {
				if (col > 0) {
					y += CELL;
					col = 0;
				}

				placed.add(new Placed(pick, inner, y, 14));
				y += 14;
				continue;
			}

			placed.add(new Placed(pick, inner + col * CELL, y, CELL));
			col++;
			if (col >= cols) {
				col = 0;
				y += CELL;
			}
		}

		return placed;
	}

	private int picksHeight(int inner, int innerW) {
		int total = 0;
		for (Placed placed : this.layoutPicks(inner, innerW)) {
			total = Math.max(total, placed.y + placed.h + this.scroll - this.listTop);
		}

		return total;
	}

	/** Wybór enchantu: lista nazw z najwyższym poziomem; klik dodaje enchant z najwyższym poziomem. */
	private void renderEnchantPicks(GuiGraphics context, int inner, int innerW, int mouseX, int mouseY) {
		context.enableScissor(inner - 2, this.listTop - 2, inner + innerW + 2, this.listBottom());
		int y = this.listTop - this.scroll;
		for (Pick pick : this.picks) {
			int h = pick.header() ? 14 : 20;
			if (y + h >= this.listTop - 2 && y <= this.listBottom()) {
				if (pick.header()) {
					context.drawString(this.font, pick.label(), inner + 2, y + 4, Theme.TEXT_3, false);
				} else {
					boolean hover = Ui.inside(mouseX, mouseY, inner, y, innerW, 18) && mouseY < this.listBottom();
					Ui.card(context, inner, y, innerW, 18, hover);
					context.drawString(this.font, Ui.ellipsis(this.font, pick.label(), innerW - 60), inner + 8, y + 5, Theme.TEXT, false);
					String max = "max " + Component.translatable("enchantment.level." + pick.maxLevel()).getString();
					context.drawString(this.font, max, inner + innerW - 8 - this.font.width(max), y + 5, Theme.TEXT_3, false);
				}
			}

			y += h;
		}

		context.disableScissor();
	}

	private int enchantsHeight() {
		int total = 0;
		for (Pick pick : this.picks) {
			total += pick.header() ? 14 : 20;
		}

		return total;
	}

	// ---------- mysz ----------

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.menu != null) {
			// Pierwszy klik należy do menu: wybiera pozycję albo tylko je zamyka.
			this.menu.click(click.x(), click.y());
			this.menu = null;
			return true;
		}

		if (this.frame.click(this, click.x(), click.y()) || super.mouseClicked(click, doubled)) {
			return true;
		}

		double mx = click.x();
		double my = click.y();
		if (my < this.listTop || my >= this.listBottom()) {
			return false;
		}

		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		if (this.mode == MODE_LIST) {
			return this.clickEntries(mx, my, SettingsScreen.button(click), inner, innerW);
		}

		if (this.mode == MODE_ITEMS) {
			for (Placed placed : this.layoutPicks(inner, innerW)) {
				if (!placed.pick.header() && Ui.inside(mx, my, placed.x, placed.y, CELL - 2, CELL - 2)) {
					Pick pick = placed.pick;
					ItemTracker.Entry added = null;
					if (Modules.ITEM_TRACKER.entries().size() < ItemTracker.ENTRIES_MAX) {
						if (pick.seen() != null) {
							added = Modules.ITEM_TRACKER.add(pick.seen().item(), pick.seen().name(), pick.seen().model(), pick.seen().stack());
						} else {
							added = Modules.ITEM_TRACKER.add(pick.id(), "", "", null);
						}
					}

					Ui.click();
					// Item, który da się enchantować (miecz, siekiera, księga...): od razu wybór enchantu, bez szukania "+ Enchant".
					if (added != null && enchantable(added)) {
						this.open(MODE_ENCHANTS, added);
						return true;
					}

					this.open(MODE_LIST, null);
					this.scroll = Integer.MAX_VALUE;
					return true;
				}
			}

			return false;
		}

		int y = this.listTop - this.scroll;
		for (Pick pick : this.picks) {
			int h = pick.header() ? 14 : 20;
			if (!pick.header() && Ui.inside(mx, my, inner, y, innerW, 18) && this.target != null) {
				this.target.enchants.put(pick.id(), Math.max(1, pick.maxLevel()));
				Modules.ITEM_TRACKER.save();
				Ui.click();
				this.open(MODE_LIST, null);
				this.scroll = Integer.MAX_VALUE;
				return true;
			}

			y += h;
		}

		return false;
	}

	private boolean clickEntries(double mx, double my, int button, int inner, int innerW) {
		List<ItemTracker.Entry> entries = Modules.ITEM_TRACKER.entries();
		int index = (int) ((my - this.listTop) / ROW) + this.scroll;
		if (index < 0 || index >= entries.size()) {
			return false;
		}

		ItemTracker.Entry entry = entries.get(index);
		int y = this.listTop + (index - this.scroll) * ROW;
		int x = inner;
		int w = innerW;
		int dx = x + w - 20;
		int ex = dx - 20;
		if (Ui.inside(mx, my, dx, y + 6, 16, 16)) {
			Modules.ITEM_TRACKER.remove(entry);
			Ui.click();
			return true;
		}

		if (Ui.inside(mx, my, ex, y + 6, 16, 16)) {
			entry.enabled = !entry.enabled;
			Modules.ITEM_TRACKER.save();
			Ui.click();
			return true;
		}

		int tx = x + 7 + ICON + 8;
		int cy = y + 21;
		if (Ui.inside(mx, my, tx, cy, 18, 18)) {
			Ui.click();
			this.openColor(entry);
			return true;
		}

		int fx = tx + 24;
		int fw = x + w - 8 - fx;
		for (Chip chip : this.chips(entry, fx, cy, fw)) {
			if (!Ui.inside(mx, my, chip.x, cy + 2, chip.w, 14)) {
				continue;
			}

			Ui.click();
			if (chip.id == null) {
				this.open(MODE_ENCHANTS, entry);
				return true;
			}

			if (Ui.inside(mx, my, chip.x + chip.w - 12, cy + 2, 12, 14)) {
				entry.enchants.remove(chip.id);
			} else {
				int level = entry.enchants.get(chip.id);
				entry.enchants.put(chip.id, button == 1 ? Math.max(1, level - 1) : Math.min(10, level + 1));
			}

			Modules.ITEM_TRACKER.save();
			return true;
		}

		if (button == 1) {
			this.openEntryMenu(entry, (int) mx, (int) my);
			Ui.click();
			return true;
		}

		return false;
	}

	/** Menu wpisu: włącz/wyłącz, kolor, enchant, duplikat, kolejność i usunięcie. */
	private void openEntryMenu(ItemTracker.Entry entry, int mx, int my) {
		List<ItemTracker.Entry> entries = Modules.ITEM_TRACKER.entries();
		int index = entries.indexOf(entry);
		List<ContextMenu.Entry> items = new ArrayList<>();
		items.add(ContextMenu.Entry.of(entry.enabled ? "Wyłącz" : "Włącz", () -> {
			entry.enabled = !entry.enabled;
			Modules.ITEM_TRACKER.save();
		}));
		items.add(ContextMenu.Entry.of("Zmień kolor", () -> this.openColor(entry)));
		items.add(new ContextMenu.Entry("Dodaj enchant", () -> this.open(MODE_ENCHANTS, entry), enchantable(entry)));
		boolean room = entries.size() < ItemTracker.ENTRIES_MAX;
		items.add(new ContextMenu.Entry("Duplikuj", () -> Modules.ITEM_TRACKER.duplicate(entry), room));
		// Wpis może działać na wszystkich serwerach albo tylko na jednym (np. inne itemy na każdym serwerze).
		String here = ItemTracker.server(this.minecraft);
		boolean inWorld = this.minecraft.level != null;
		if (entry.server.isEmpty()) {
			items.add(new ContextMenu.Entry("Tylko na tym serwerze", () -> {
				entry.server = here;
				Modules.ITEM_TRACKER.save();
			}, inWorld));
		} else {
			items.add(ContextMenu.Entry.of("Na wszystkich serwerach", () -> {
				entry.server = "";
				Modules.ITEM_TRACKER.save();
			}));
			if (inWorld && !entry.server.equals(here)) {
				items.add(ContextMenu.Entry.of("Przenieś na ten serwer", () -> {
					entry.server = here;
					Modules.ITEM_TRACKER.save();
				}));
				items.add(new ContextMenu.Entry("Duplikuj na ten serwer", () -> Modules.ITEM_TRACKER.duplicate(entry).server = here, room));
			}
		}

		items.add(new ContextMenu.Entry("Przesuń w górę", () -> this.move(entry, -1), index > 0));
		items.add(new ContextMenu.Entry("Przesuń w dół", () -> this.move(entry, 1), index >= 0 && index < entries.size() - 1));
		items.add(ContextMenu.Entry.of("Usuń", () -> Modules.ITEM_TRACKER.remove(entry)));
		this.menu = ContextMenu.open(this.font, mx, my, this.width, this.height, items);
	}

	private void move(ItemTracker.Entry entry, int by) {
		List<ItemTracker.Entry> entries = Modules.ITEM_TRACKER.entries();
		int from = entries.indexOf(entry);
		int to = from + by;
		if (from >= 0 && to >= 0 && to < entries.size()) {
			java.util.Collections.swap(entries, from, to);
			Modules.ITEM_TRACKER.save();
		}
	}

	/** Do testu: menu pod prawym przyciskiem dla pierwszego wpisu. */
	public boolean openEntryMenuForTest() {
		List<ItemTracker.Entry> entries = Modules.ITEM_TRACKER.entries();
		if (this.mode != MODE_LIST || entries.isEmpty()) {
			return false;
		}

		this.openEntryMenu(entries.get(0), this.left + 120, this.listTop + 20);
		return true;
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (this.menu != null) {
			this.menu = null;
			return true;
		}

		return super.keyPressed(event);
	}

	/** Kolor wpisu w zwykłym wyborze koloru moda; zapis po każdej zmianie (ColorScreen zapisuje config). */
	private void openColor(ItemTracker.Entry entry) {
		ColorScreen screen = new ColorScreen(Ui.host(this, this.parent), entry.color);
		//? if <26.2 {
		this.minecraft.setScreen(screen);
		//?} else {
		/*this.minecraft.gui.setScreen(screen);
		*///?}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		if (this.mode == MODE_LIST) {
			this.scroll -= (int) Math.signum(verticalAmount);
		} else {
			int max = Math.max(0, (this.mode == MODE_ITEMS ? this.picksHeight(inner, innerW) : this.enchantsHeight()) - (this.listBottom() - this.listTop));
			this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.signum(verticalAmount) * CELL * 2));
		}

		return true;
	}

	@Override
	public void onClose() {
		if (this.mode != MODE_LIST) {
			this.open(MODE_LIST, null);
			return;
		}

		ConfigManager.save();
		Ui.back(this, this.parent);
	}

	/** Do testu: strona wyboru itemu albo enchantu dla pierwszego wpisu. */
	public void openForTest(int mode) {
		if (mode == 3) {
			// Klik w diamentową siekierę w wyborze itemu: ma się od razu otworzyć wybór enchantu dla nowego wpisu.
			int before = Modules.ITEM_TRACKER.entries().size();
			ItemTracker.Entry added = Modules.ITEM_TRACKER.add("minecraft:diamond_axe", "", "", null);
			if (enchantable(added)) {
				this.open(MODE_ENCHANTS, added);
			}

			if (this.mode != MODE_ENCHANTS || Modules.ITEM_TRACKER.entries().size() != before + 1) {
				throw new AssertionError("Item Tracker: po wyborze siekiery nie otworzył się wybór enchantu");
			}

			return;
		}

		List<ItemTracker.Entry> entries = Modules.ITEM_TRACKER.entries();
		this.open(mode, entries.isEmpty() ? null : entries.get(0));
	}
}
