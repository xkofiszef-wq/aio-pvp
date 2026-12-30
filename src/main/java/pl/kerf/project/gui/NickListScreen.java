package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
//? if >=26.1.2 {
/*import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.client.gui.GuiGraphics;
//? if >=26.1.2 {
/*import net.minecraft.client.gui.screens.Screen;
*///?}
import net.minecraft.client.gui.components.EditBox;
//? if <26.1.2 {
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.RowScroll;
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
 * The names of Nick Alarm in one list: excluded players (green, no alarm) at the top, included ones (red, alarm) below, each
 * sorted by name. The field at the top filters the list and adds names: a typed one or a player of this server.
 */
public class NickListScreen extends Screen implements MenuScale.Scaled {
	private static final int ROW = 26;
	private static final int HEAD = 16;

	private enum State { ADD, EXCLUDED, INCLUDED }

	private record Row(String name, State state) {
	}

	private final Screen parent;
	private final Entrance entrance = new Entrance();
	private final Hovers<String> hovers = new Hovers<>();
	private final RowScroll scroll = new RowScroll();
	private final SlabFrame frame = new SlabFrame();
	private List<Row> rows = List.of();
	private EditBox field;
	private String query = "";
	private int left;
	private int panelW;
	private int listTop;
	private int top;
	private int bottom;

	public NickListScreen(Screen parent) {
		super(Component.literal(Lang.t("Lista nicków")));
		this.parent = parent;
	}

	/** Typed or pasted names: separated by commas or spaces. */
	private String[] typed() {
		String text = this.query.strip();
		return text.isEmpty() ? new String[0] : text.split("[,;\\s]+");
	}

	private void refresh() {
		String[] typed = this.typed();
		String q = typed.length == 1 ? typed[0].toLowerCase(Locale.ROOT) : "";
		List<Row> next = new ArrayList<>();
		if (typed.length > 0) {
			List<String> online = new ArrayList<>();
			if (!q.isEmpty() && this.minecraft.getConnection() != null) {
				for (PlayerInfo info : this.minecraft.getConnection().getOnlinePlayers()) {
					String name = info.getProfile().name();
					if (name.matches("[A-Za-z0-9_]{1,16}") && name.toLowerCase(Locale.ROOT).contains(q) && !Modules.NICK_ALARM.known(name) && !name.equals(this.minecraft.getUser().getName())) {
						online.add(name);
					}
				}
			}

			online.sort(String.CASE_INSENSITIVE_ORDER);
			for (String name : typed) {
				// The spelling of a player who is here wins over the typed one.
				if (!Modules.NICK_ALARM.known(name) && online.stream().noneMatch(name::equalsIgnoreCase)) {
					next.add(new Row(name, State.ADD));
				}
			}

			online.stream().sorted((a, b) -> Boolean.compare(b.equalsIgnoreCase(q), a.equalsIgnoreCase(q))).limit(5).forEach(name -> next.add(new Row(name, State.ADD)));
		}

		for (String name : Modules.NICK_ALARM.names(true)) {
			if (name.toLowerCase(Locale.ROOT).contains(q)) {
				next.add(new Row(name, State.EXCLUDED));
			}
		}

		for (String name : Modules.NICK_ALARM.names(false)) {
			if (name.toLowerCase(Locale.ROOT).contains(q)) {
				next.add(new Row(name, State.INCLUDED));
			}
		}

		this.rows = next;
	}

	/** Adds one name, or all typed ones when it is null, and clears the field for the next name. */
	private void add(String only) {
		// Everyone is an enemy: a new name is an exception. Only the list is: a new name is an enemy.
		boolean excluded = Modules.NICK_ALARM.mode.is(0);
		for (String name : only == null ? this.typed() : new String[] {only}) {
			if (!Modules.NICK_ALARM.known(name)) {
				Modules.NICK_ALARM.put(name, excluded);
			}
		}

		ConfigManager.save();
		this.scroll.reset();
		this.field.setValue("");
		this.setFocused(this.field);
	}

	@Override
	protected void init() {
		boolean page = Ui.embedded(this, this.parent);
		this.frame.layout(this, page, 460, 320);
		this.top = this.frame.on ? this.frame.y + SlabFrame.HEAD - 4 : Theme.slab ? 0 : Ui.PAD;
		this.bottom = this.frame.on ? this.frame.bottom() - 6 : this.height - (Theme.slab ? 4 : Ui.PAD);
		this.panelW = this.frame.on ? this.frame.w - 12 : page ? this.width - (Theme.slab ? 12 : 4) : Math.min(this.width - 12, 460);
		this.left = (this.width - this.panelW) / 2;
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		this.field = Fields.plain(this.font, "Wpisz nick...", "Wpisz nick...", 200);
		this.field.setValue(this.query);
		this.field.setResponder(text -> {
			this.query = text;
			this.scroll.reset();
			this.refresh();
		});
		this.addRenderableWidget(this.field);
		Fields.place(this.field, inner + 18, this.top + 10, innerW - 22, 10);
		this.setInitialFocus(this.field);
		this.listTop = this.top + 42;
		if (!page && !this.frame.on) {
			FlatButton done = FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(0, 0, 10, 20).build();
			this.addRenderableWidget(done);
			Stack.row(0, Leaf.widget(done)).justify(Align.START).layout(inner, this.bottom - 26, innerW, 20);
		}

		this.refresh();
	}

	private int visibleRows() {
		int reserve = Theme.slab || Ui.embedded(this, this.parent) ? 16 : 42;
		return Math.max(1, (this.bottom - reserve - this.listTop) / ROW);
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
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		this.frame.draw(context, this.font, this.title.getString(), mouseX, mouseY);
		int inner = this.left + 8;
		int innerW = this.panelW - 16;
		Ui.field(context, inner, this.top + 6, innerW, 16, this.getFocused() == this.field, true);
		// The game hides the hint of a focused field, and this one has the focus from the start.
		if (this.query.isEmpty() && this.getFocused() == this.field) {
			context.drawString(this.font, Lang.t("Wpisz nick..."), this.field.getX() + 8, this.field.getY(), Theme.TEXT_3, false);
		}

		String green = Lang.t("Wykluczeni") + " " + Modules.NICK_ALARM.names(true).size();
		context.drawString(this.font, green, inner, this.top + 28, Theme.SUCCESS, false);
		context.drawString(this.font, Lang.t("Uwzględnieni") + " " + Modules.NICK_ALARM.names(false).size(), inner + this.font.width(green) + 12, this.top + 28, Theme.DANGER, false);

		int shown = this.visibleRows();
		this.scroll.clamp(this.rows.size(), shown);
		this.scroll.frame();
		if (this.rows.isEmpty()) {
			EmptyState.render(context, this.font, inner, this.listTop, innerW, shown * ROW, Draw.Icon.PROFILE, "Lista jest pusta", "Wpisz nick u góry i naciśnij Enter.");
		}

		int hovered = this.rowAt(mouseX, mouseY);
		int first = this.scroll.first();
		int off = this.scroll.offset(ROW);
		context.enableScissor(inner - 2, this.listTop, inner + innerW + 2, this.listTop + shown * ROW);
		for (int i = 0; i <= shown && i + first < this.rows.size(); i++) {
			this.renderRow(context, this.rows.get(i + first), inner, this.listTop + i * ROW - off + this.entrance.offset(i, 8), innerW, hovered == i + first, mouseX, mouseY);
		}

		context.disableScissor();
		String hint = Lang.t(Modules.NICK_ALARM.mode.is(0) ? "Gracze spoza listy też włączają alarm." : "Gracze spoza listy nie włączają alarmu.");
		context.drawString(this.font, Ui.ellipsis(this.font, hint, innerW), inner, this.listTop + shown * ROW + 3, Theme.TEXT_3, false);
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

	private void renderRow(GuiGraphics context, Row row, int x, int y, int w, boolean hover, int mouseX, int mouseY) {
		int h = ROW - 4;
		Ui.card(context, x, y, w, h, this.hovers.get(row.name, hover));
		int color = row.state == State.EXCLUDED ? Theme.SUCCESS : row.state == State.INCLUDED ? Theme.DANGER : Theme.TEXT_4;
		Draw.roundExact(context, x + 1, y + 3, 2, h - 6, 1, color);
		// A name that is still being typed gets no head: every letter would ask Mojang for another player.
		boolean here = this.minecraft.getConnection() != null && this.minecraft.getConnection().getPlayerInfo(row.name) != null;
		if (row.state == State.ADD && !here) {
			Draw.icon(context, Draw.Icon.PLUS, x + 11, y + 7, Theme.TEXT_2);
		} else {
			PartyScreen.memberHead(context, this.minecraft, row.name, x + 7, y + 3, HEAD);
		}

		int bx = this.buttonX(row);
		context.drawString(this.font, Ui.ellipsis(this.font, row.name, bx - x - 36), x + 29, y + 7, Theme.TEXT, false);
		boolean over = hover && mouseX >= bx && mouseX < bx + this.buttonW(row);
		String label = Lang.t(label(row.state));
		Draw.roundExact(context, bx, y + 4, this.buttonW(row), 14, 3, row.state == State.ADD ? over ? Theme.SURFACE_3 : Theme.SURFACE_2 : Theme.alpha(color, over ? 0xA0 : 0x70));
		context.drawString(this.font, label, bx + (this.buttonW(row) - this.font.width(label)) / 2, y + 7, Theme.TEXT, false);
		if (row.state == State.ADD) {
			return;
		}

		if (over) {
			Tip.offer(row.state == State.EXCLUDED ? "Bez alarmu dla tego gracza. Kliknij, żeby zmienić." : "Alarm, gdy ten gracz wejdzie w zasięg. Kliknij, żeby zmienić.");
		}

		boolean trash = hover && mouseX >= x + w - 20;
		if (trash) {
			Draw.round(context, x + w - 20, y + 3, 16, 16, 3, Theme.alpha(Theme.DANGER, 0x40));
			Tip.offer("Usuń z listy");
		}

		Draw.icon(context, Draw.Icon.TRASH, x + w - 16, y + 7, trash ? Theme.DANGER : Theme.TEXT_3);
	}

	private static String label(State state) {
		return state == State.ADD ? "Dodaj" : state == State.EXCLUDED ? "Wykluczony" : "Uwzględniony";
	}

	/** Both states share one width, so the button does not move when it is switched. */
	private int buttonW(Row row) {
		return 14 + (row.state == State.ADD ? this.font.width(Lang.t("Dodaj")) : Math.max(this.font.width(Lang.t("Wykluczony")), this.font.width(Lang.t("Uwzględniony"))));
	}

	private int buttonX(Row row) {
		return this.left + this.panelW - 8 - (row.state == State.ADD ? 4 : 26) - this.buttonW(row);
	}

	private int rowAt(double mx, double my) {
		if (mx < this.left + 8 || mx >= this.left + this.panelW - 8 || my < this.listTop || my >= this.listTop + this.visibleRows() * ROW) {
			return -1;
		}

		int row = this.scroll.rowAt(my, this.listTop, ROW);
		return row >= 0 && row < this.rows.size() ? row : -1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.frame.click(this, click.x(), click.y())) {
			return true;
		}

		int at = this.rowAt(click.x(), click.y());
		if (at < 0 || SettingsScreen.button(click) != 0) {
			return super.mouseClicked(click, doubled);
		}

		Row row = this.rows.get(at);
		int bx = this.buttonX(row);
		if (row.state == State.ADD) {
			Ui.click();
			this.add(row.name);
		} else if (click.x() >= this.left + this.panelW - 28) {
			Ui.click();
			Modules.NICK_ALARM.remove(row.name);
			ConfigManager.save();
			this.refresh();
		} else if (click.x() >= bx && click.x() < bx + this.buttonW(row)) {
			Ui.click();
			Modules.NICK_ALARM.put(row.name, row.state == State.INCLUDED);
			ConfigManager.save();
			this.refresh();
		}

		return true;
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if ((event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) && this.getFocused() == this.field) {
			this.add(null);
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll.scrollBy(-(float) Math.signum(verticalAmount) * 3);
		return true;
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}

	/** Tests: types into the field. */
	public void typeForTest(String text) {
		this.field.setValue(text);
	}

	/** Tests: the rows as "+name" (can be added), "g:name" (excluded) and "r:name" (included). */
	public List<String> rowsForTest() {
		return this.rows.stream().map(row -> (row.state == State.ADD ? "+" : row.state == State.EXCLUDED ? "g:" : "r:") + row.name).toList();
	}

	/** Tests: the middle of the button (or the bin) of a row. */
	public double[] spotForTest(int row, boolean bin) {
		Row at = this.rows.get(row);
		return new double[] {bin ? this.left + this.panelW - 20 : this.buttonX(at) + this.buttonW(at) / 2.0, this.listTop + row * ROW + 11};
	}
}
