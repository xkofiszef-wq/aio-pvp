package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Whence;
//? if <26.1.2 {
import net.minecraft.client.gui.components.PlayerFaceRenderer;
//?} else {
/*import net.minecraft.client.gui.components.PlayerFaceExtractor;
*///?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import pl.kerf.project.Lang;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Label;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.gui.Tabs;
import pl.kerf.libs.gui.TabIndicator;
import pl.kerf.libs.gui.Animation;
import pl.kerf.libs.gui.Easing;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.mixin.MultiLineEditBoxAccessor;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Party;
import pl.kerf.project.module.PartyNotes;
import pl.kerf.project.module.PartyShots;

/**
 * Menu party w trzech zakładkach.
 * Członkowie: lista z głowami, rangą i koordynatami (albo nazwą serwera, gdy ktoś jest w innym miejscu sieci), a po prawej
 * zapraszanie, koordynaty, stałe party (oba przez głosowanie) i wyjście.
 * Notatki: wspólne notatki party z formatowaniem i zadaniami do odhaczania; notatkę można przypiąć na ekran.
 * Screeny: screeny wysłane przez party (hosting catbox.moe) z podglądem; swój wysyłasz przyciskiem na dole.
 */
public class PartyScreen extends Screen implements MenuScale.Scaled, KerfMenu.SlabPage {
	private static final int ROW = 40;
	private static final int HEAD = 28;
	private static final int NOTE_ROW = 30;
	private static final int SHOT_ROW = 22;
	private static final int TAB_H = 18;
	/** Ostatnio otwarta zakładka: 0 członkowie, 1 notatki, 2 screeny (zostaje po zamknięciu menu). */
	private static int tab;
	/** Tab number of the friends page; it has its own entry in the menu, see {@link FriendsScreen}. */
	static final int FRIENDS = 3;
	private static String selectedNote;
	private static String selectedShot;
	private final Screen parent;
	private int seenVersion = -1;
	private int seenFriends = -1;
	private String friendName = "";
	private EditBox friendField;
	private String inviteName = "";
	private int scroll;
	/** Przyciski zakładek (do paska pod wybraną) i przejście treści po zmianie zakładki. */
	private final List<FlatButton> tabButtons = new ArrayList<>();
	private final TabIndicator tabIndicator = new TabIndicator();
	private Animation tabFade = Animation.of(180, Easing.OUT_CUBIC).jump(1.0F);
	private int bodyScroll;
	/** Menu pod prawym przyciskiem na członku party. */
	private ContextMenu menu;
	/** Wiersze członków wjeżdżają kaskadą po otwarciu, hover przechodzi płynnie. */
	private final Entrance entrance = new Entrance();
	private final Hovers<String> hovers = new Hovers<>();
	private int leftX;
	private int leftW;
	private int rightX;
	private int rightW;
	private int top;
	private int listTop;
	/** Width of the list slab in the new menu, 0 = classic look. */
	private int split;
	/** Top of the right part; the same as top in the classic look. */
	private int pageTop;
	/** Member chosen in the new menu: their name, place and actions stand above the party settings. */
	private static String selectedMember;
	/** Edytor notatki: null = podgląd, "" = nowa notatka, inaczej id edytowanej. */
	private String editingId;
	/** Lista "kto może zmieniać notatkę" zamiast jej treści. */
	private boolean accessMode;
	private String draft = "";
	private MultiLineEditBox editor;
	private int toolbarY;
	private int swatchX;

	public PartyScreen(Screen parent) {
		this(parent, "Party");
	}

	PartyScreen(Screen parent, String title) {
		super(Component.literal(Lang.t(title)));
		this.parent = parent;
	}

	int tab() {
		return tab;
	}

	private boolean friendsPage() {
		return this.tab() == FRIENDS;
	}

	/** Notatki od razu z listą "kto może zmieniać" wybranej notatki (do testów i zrzutów). */
	public PartyScreen access() {
		this.accessMode = true;
		return this;
	}

	/** Menu otwarte od razu na danej zakładce (0 członkowie, 1 notatki, 2 screeny); newNote = od razu edytor nowej notatki. */
	public PartyScreen(Screen parent, int openTab, boolean newNote) {
		this(parent);
		tab = openTab;
		if (newNote && openTab == 1) {
			this.editingId = "";
			this.draft = "**Plan** 120 64 -300\n- [ ] ";
		}
	}

	private Party party() {
		return Modules.PARTY;
	}

	/** Ekran, do którego wracają okna potomne: gdy ta strona siedzi w menu, jest to menu, nie ona sama. */
	private Screen host() {
		return Ui.embedded(this, this.parent) ? this.parent : this;
	}

	@Override
	protected void init() {
		this.inviteField = null;
		this.friendField = null;
		this.messageField = null;
		this.seenFriends = this.party().friends().version();
		this.seenVersion = this.party().version();
		// Jako strona menu: cała szerokość strony, bez "Gotowe" (wstecz jest w górnym pasku menu).
		boolean page = Ui.embedded(this, this.parent);
		int total = page ? this.width - 20 : Math.min(this.width - 12, 460);
		int x0 = (this.width - total) / 2;
		this.split = Ui.split(this, this.parent);
		this.top = Ui.PAD + TAB_H + 6;
		this.leftW = total * (this.tab() == 0 || this.tab() == 3 ? 56 : 46) / 100;
		this.leftX = x0;
		this.rightX = x0 + this.leftW + 6;
		this.rightW = total - this.leftW - 6;
		if (this.split > 0) {
			// New menu: list on the left slab, everything else is the page.
			this.top = this.friendsPage() ? 6 : Slab.tabsBottom(this.font, tabNames(), this.split, 14) - 2;
			this.leftX = 6;
			this.leftW = this.split - 12;
			this.rightX = Slab.pageX(this.split) - 8;
			this.rightW = Slab.pageW(this.width, this.split) + 16;
		}

		this.pageTop = this.split == 0 ? this.top : this.tab() == 3 && this.chatOpen() ? 4 : this.tab() == 1 && this.editingId == null ? 28 : 18;
		this.listTop = this.top + 20;
		this.editor = null;
		String[] names = tabNames();
		// Nagłówek: zakładki z lewej, "Logi" i "Gotowe" przy prawej krawędzi.
		this.tabButtons.clear();
		if (this.split > 0) {
			this.initTab();
			return;
		}

		List<Node> header = new ArrayList<>(this.friendsPage() ? List.of() : Tabs.create(this.font, names, this.tab(), TAB_H, this::switchTab, button -> {
			this.addRenderableWidget(button);
			this.tabButtons.add(button);
		}));
		header.add(Leaf.spacer());
		FlatButton logs = FlatButton.builder(Component.literal(Lang.t("Logi")), button -> pl.kerf.project.ModLog.openFolder())
			.dimensions(0, 0, 10, TAB_H).tooltip(tip("Otwiera folder z plikiem kerf-client.log. Wyślij go, gdy coś w party nie działa.")).build();
		this.addRenderableWidget(logs);
		header.add(Leaf.widget(logs).w(this.font.width(Lang.t("Logi")) + 16));
		if (!page) {
			FlatButton done = FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(0, 0, 60, TAB_H).build();
			this.addRenderableWidget(done);
			header.add(Leaf.widget(done).w(60));
		}

		Stack.row(4, header.toArray(new Node[0])).layout(x0, Ui.PAD, total, TAB_H);
		this.initTab();
	}

	private static String[] tabNames() {
		return new String[] {Lang.t("Członkowie"), Lang.t("Notatki"), Lang.t("Screeny")};
	}

	/** Color of a text on the accent color. */
	private static int onAccent() {
		return Theme.slab ? Theme.ON_ACCENT : 0xFF0C1020;
	}

	/** Heading of the right part: big at the top of the page in the new menu, a line of text in the classic one. */
	private void heading(GuiGraphics context, String text, int color) {
		if (this.split > 0) {
			Slab.title(context, this.font, text, this.rightX + 8, Slab.headY(this.split) + 5, this.rightW - 16 - Slab.CLOSE);
		} else {
			context.drawString(this.font, text, this.rightX + 8, this.pageTop + 8, color, false);
		}
	}

	/** Background of a row: a card in the classic look; in the new menu only the chosen row stands out, as a part of the page slab. */
	private void rowBack(GuiGraphics context, int x, int y, int w, int h, boolean selected, int classic) {
		if (this.split == 0) {
			Draw.roundExact(context, x, y, w, h, 4, classic);
		} else if (selected) {
			this.choseRow = true;
			Slab.choose(this.parent, y, h, 0, this.height);
		}
	}

	private boolean choseRow;

	/** Box of a text field without a border, drawn under it. */
	private void fieldBox(GuiGraphics context, EditBox field) {
		if (this.split > 0) {
			Slab.field(context, field.getX() - 5, field.getY() - 5, field.getWidth() + 10, 18, this.getFocused() == field);
		} else {
			Ui.field(context, field.getX() - 5, field.getY() - 5, field.getWidth() + 10, 18, this.getFocused() == field, false);
		}
	}

	private void initTab() {
		if (Minecraft.getInstance().player == null) {
			// Menu otwarte z menu głównego (Mod Menu): bez świata nie ma party.
			return;
		}

		switch (this.tab()) {
			case 1 -> this.initNotes();
			case 2 -> this.initShots();
			case 3 -> this.initFriends();
			default -> this.initMembers();
		}
	}

	private void switchTab(int index) {
		if (this.tab() != index) {
			tab = index;
			// Nowa zakładka: treść paneli wyłania się z tła okna (pasek pod zakładką przejeżdża sam).
			this.tabFade = Animation.of(180, Easing.OUT_CUBIC).forwards();
			this.tabFade = this.split > 0 ? this.tabFade.jump(1.0F) : this.tabFade;
			this.scroll = 0;
			this.bodyScroll = 0;
			this.editingId = null;
			this.accessMode = false;
			this.rebuildWidgets();
		}
	}

	private static Tooltip tip(String polish) {
		return Tooltip.create(Component.literal(Lang.t(polish)));
	}

	// ---------- znajomi ----------

	private static final int FRIEND_ROW = 30;
	private static final int ONLINE_GREEN = 0xFF4CAF50;
	/** Wybrany znajomy (do wiadomości) i tekst wiadomości; zostają po zamknięciu menu. */
	private static String selectedFriend = "";
	private String messageText = "";
	private EditBox messageField;

	/** Wiersz listy znajomych: kind 0 = znajomy, 1 = zaproszenie do mnie, 2 = moje wysłane zaproszenie. */
	private record FriendRow(int kind, pl.kerf.project.module.FriendsClient.Entry entry) {
	}

	private List<FriendRow> friendRows() {
		var f = this.party().friends();
		List<FriendRow> rows = new ArrayList<>();
		f.incoming().forEach(e -> rows.add(new FriendRow(1, e)));
		f.friends().forEach(e -> rows.add(new FriendRow(0, e)));
		f.outgoing().forEach(e -> rows.add(new FriendRow(2, e)));
		return rows;
	}

	private int friendRowsShown() {
		return Math.max(1, (this.height - Ui.PAD - 8 - this.listTop) / FRIEND_ROW);
	}

	private int histTop;
	private int histBottom;
	private int msgScroll;
	/** Klikalne screeny w rozmowie (wypełniane przy rysowaniu): {x, y, w, h}. */
	private final List<int[]> shotHits = new ArrayList<>();
	private final List<String> shotHitFiles = new ArrayList<>();

	private boolean chatOpen() {
		return !selectedFriend.isEmpty() && this.party().friends().friends().stream().anyMatch(e -> e.uuid().equals(selectedFriend));
	}

	/** Prawy panel znajomych: bez wybranego znajomego dodawanie i ustawienia, z wybranym cała rozmowa jak w komunikatorze. */
	private void initFriends() {
		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		this.party().friends().openChat = this.chatOpen() ? selectedFriend : null;
		if (this.chatOpen()) {
			this.party().friends().markRead(selectedFriend);
			this.initChat(inner, content);
			return;
		}

		int y = this.pageTop + 22;
		EditBox field = Fields.plain(this.font, "Nick gracza", "Nick gracza", 16);
		field.setTextColor(Theme.TEXT);
		field.setValue(this.friendName);
		Fields.place(field, inner + 5, y + 5, content - 10, 10);
		field.setResponder(text -> this.friendName = text);
		this.friendField = field;
		this.addRenderableWidget(field);
		FlatButton add = FlatButton.builder(Component.literal(Lang.t("Dodaj znajomego")), button -> {
			if (!this.friendName.isBlank()) {
				this.party().friends().add(this.friendName.strip());
				this.friendName = "";
				this.rebuildWidgets();
			}
		}).dimensions(inner, y + 22, content, 18).style(FlatButton.Style.PRIMARY).build();
		add.active = this.party().friends().connected();
		this.addRenderableWidget(add);
		y += 52;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Pokazuj mój serwer: ") + Lang.t(this.party().friendsServer.on() ? "tak" : "nie")), button -> {
			this.party().friendsServer.set(!this.party().friendsServer.on());
			this.rebuildWidgets();
		}).dimensions(inner, y, content, 18).tooltip(tip("Znajomi zobaczą adres serwera, na którym grasz. Domyślnie ukryty.")).build());
	}

	private void initChat(int inner, int content) {
		int row2 = this.height - Ui.PAD - 4 - 18;
		int fieldY = row2 - 22;
		this.histTop = this.pageTop + 36;
		this.histBottom = fieldY - 6;
		boolean online = this.friendOnline(selectedFriend);
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Ustawienia")), button -> {
			selectedFriend = "";
			this.msgScroll = 0;
			this.rebuildWidgets();
		}).dimensions(inner + content - 60 - (this.split > 0 ? Slab.CLOSE : 0), this.pageTop + 8, 60, 16).tooltip(tip("Wróć do dodawania znajomych i ustawień.")).build());
		EditBox message = Fields.plain(this.font, "Wiadomość", online ? "Napisz wiadomość..." : "Znajomy jest offline", 200);
		message.setTextColor(Theme.TEXT);
		message.setValue(this.messageText);
		Fields.place(message, inner + 5, fieldY + 5, content - 10, 10);
		message.setResponder(text -> this.messageText = text);
		this.messageField = message;
		message.active = online;
		this.addRenderableWidget(message);
		this.setFocused(message);
		int half = (content - 4) / 2;
		FlatButton send = FlatButton.builder(Component.literal(Lang.t("Wyślij")), button -> this.sendMessage()).dimensions(inner, row2, half, 18).style(FlatButton.Style.PRIMARY).build();
		send.active = online;
		this.addRenderableWidget(send);
		FlatButton shot = FlatButton.builder(Component.literal(Lang.t("Screen")), button -> {
			//? if <26.2 {
			this.minecraft.setScreen(new ShotPickScreen(this.host(), selectedFriend));
			//?} else {
			/*this.minecraft.gui.setScreen(new ShotPickScreen(this.host(), selectedFriend));
			*///?}
		}).dimensions(inner + half + 4, row2, half, 18).tooltip(tip("Wysyła znajomemu screena (hosting catbox.moe, link zna tylko on).")).build();
		shot.active = online && !this.shots().uploading();
		this.addRenderableWidget(shot);
	}

	private boolean friendOnline(String uuid) {
		return this.party().friends().friends().stream().anyMatch(e -> e.uuid().equals(uuid) && e.online());
	}

	private void sendMessage() {
		if (!this.messageText.isBlank() && this.friendOnline(selectedFriend)) {
			this.party().friends().message(selectedFriend, this.messageText.strip());
			this.messageText = "";
			this.msgScroll = 0;
			this.rebuildWidgets();
		}
	}

	/** Głowa znajomego: z listy graczy serwera, a poza nim domyślny skin (prawdziwy skin zna tylko gra, która jest na tym samym serwerze). */
	private void friendHead(GuiGraphics context, Minecraft client, pl.kerf.project.module.FriendsClient.Entry e, int x, int y, int size) {
		PlayerInfo info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(e.name());
		if (info != null) {
			SkinFaces.remember(e.name(), info);
		} else if (SkinFaces.draw(context, e.name(), e.uuid(), x, y, size, 0xFFFFFFFF)) {
			return;
		}

		var skin = info != null ? SkinFaces.skin(info) : net.minecraft.client.resources.DefaultPlayerSkin.get(java.util.UUID.fromString(e.uuid().replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5")));
		//? if <26.1.2 {
		PlayerFaceRenderer.draw(context, skin, x, y, size);
		//?} else {
		/*PlayerFaceExtractor.extractRenderState(context, skin, x, y, size);
		*///?}
	}

	private void renderFriends(GuiGraphics context, Minecraft client, int mouseX, int mouseY) {
		var f = this.party().friends();
		List<FriendRow> rows = this.friendRows();
		long online = f.friends().stream().filter(e -> e.online()).count();
		context.drawString(this.font, Lang.t("Znajomi") + " (" + online + "/" + f.friends().size() + ")", this.leftX + 8, this.top + 8, this.split > 0 ? Theme.TEXT_3 : Theme.TEXT, false);
		if (rows.isEmpty()) {
			this.empty(context, Draw.Icon.PROFILE, f.connected() ? "Brak znajomych" : "Łączenie...", f.connected() ? "Nikogo tu jeszcze nie ma. Dodaj kogoś po nicku." : "Łączenie z serwerem relay...");
		}

		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, rows.size() - this.friendRowsShown())));
		String mine = client.getCurrentServer() == null ? "" : client.getCurrentServer().ip;
		for (int i = 0; i < this.friendRowsShown() && i + this.scroll < rows.size(); i++) {
			FriendRow row = rows.get(i + this.scroll);
			var e = row.entry();
			int rx = this.leftX + 6;
			int ry = this.listTop + i * FRIEND_ROW;
			int rw = this.leftW - 12;
			this.rowBack(context, rx, ry, rw, FRIEND_ROW - 2, e.uuid().equals(selectedFriend) && this.chatOpen(), e.uuid().equals(selectedFriend) ? Theme.SURFACE_HOVER : Theme.SURFACE);
			boolean on = row.kind() == 0 && e.online();
			int frame = row.kind() == 0 ? (on ? ONLINE_GREEN : Theme.TEXT_4) : Theme.WARNING;
			// Głowa w ramce: zielonej, gdy znajomy jest online, szarej, gdy offline.
			context.fill(rx + 3, ry + 3, rx + 3 + 22, ry + 3 + 22, frame);
			this.friendHead(context, client, e, rx + 4, ry + 4, 20);
			int btnW = row.kind() == 1 ? 54 : row.kind() == 0 && (this.friendInvitedMe(e.name()) || this.showInvite(client, e)) ? 48 : 0;
			int askW = this.showAsk(client, row) ? ASK_W : 0;
			int unreadCount = row.kind() == 0 ? f.unread(e.uuid()) : 0;
			String badge = unreadCount > 9 ? "9+" : String.valueOf(unreadCount);
			int badgeW = unreadCount > 0 ? this.font.width(badge) + 8 : 0;
			int buttonsW = btnW + (askW > 0 ? askW + 4 : 0);
			context.drawString(this.font, Ui.ellipsis(this.font, e.name(), rw - 34 - badgeW), rx + 30, ry + 2, on || row.kind() != 0 ? Theme.TEXT : Theme.TEXT_3, false);
			String line = switch (row.kind()) {
				case 1 -> Lang.t("Zaprasza cię");
				case 2 -> Lang.t("Wysłano zaproszenie");
				default -> !e.online() ? Lang.t("Offline") : e.server().isEmpty() ? Lang.t("Online") : Lang.t("Online") + ", " + e.server();
			};
			int lineW = rw - 56 - buttonsW;
			boolean cut = this.font.width(line) > lineW;
			if (cut && Ui.inside(mouseX, mouseY, rx, ry, 30 + lineW, FRIEND_ROW - 2)) {
				this.hint(context, line, mouseX, mouseY);
			}

			// No room for the server next to two buttons: it is in the tooltip.
			context.drawString(this.font, Ui.ellipsis(this.font, cut && row.kind() == 0 ? Lang.t("Online") : line, lineW), rx + 30, ry + 15, row.kind() == 0 ? (e.online() ? ONLINE_GREEN : Theme.TEXT_4) : Theme.WARNING, false);
			if (badgeW > 0) {
				Draw.roundExact(context, rx + rw - 4 - badgeW, ry + 1, badgeW, 10, 5, Theme.ACCENT);
				context.drawString(this.font, badge, rx + rw - badgeW, ry + 2, onAccent(), false);
			}

			int bx = rx + rw - 18;
			boolean hover = Ui.inside(mouseX, mouseY, bx, ry + ROW_BUTTONS, 14, 14);
			context.fill(bx, ry + ROW_BUTTONS, bx + 14, ry + ROW_BUTTONS + 14, hover ? Theme.DANGER : Theme.SURFACE_3);
			Draw.icon(context, Draw.Icon.CLOSE, bx + 3, ry + ROW_BUTTONS + 3, Theme.TEXT);
			if (btnW > 0) {
				int ax = bx - 4 - btnW;
				boolean over = Ui.inside(mouseX, mouseY, ax, ry + ROW_BUTTONS, btnW, 14);
				boolean denied = row.kind() == 0 && !this.friendInvitedMe(e.name()) && !this.party().canInvite(client);
				context.fill(ax, ry + ROW_BUTTONS, ax + btnW, ry + ROW_BUTTONS + 14, over || denied ? Theme.SURFACE_3 : Theme.ACCENT);
				String label = Lang.t(row.kind() == 1 ? "Przyjmij" : this.friendInvitedMe(e.name()) ? "Dołącz" : "Zaproś");
				context.drawString(this.font, label, ax + (btnW - this.font.width(label)) / 2, ry + ROW_BUTTONS + 3, denied ? Theme.TEXT_4 : onAccent(), false);
				if (over && denied) {
					this.hint(context, "Zapraszać może tylko leader i inviter.", mouseX, mouseY);
				}
			}

			if (askW > 0) {
				int ax = bx - 4 - buttonsW;
				boolean over = Ui.inside(mouseX, mouseY, ax, ry + ROW_BUTTONS, askW, 14);
				boolean waits = this.party().waitsFor(e.name());
				boolean denied = waits || this.party().inParty();
				context.fill(ax, ry + ROW_BUTTONS, ax + askW, ry + ROW_BUTTONS + 14, over && !denied ? Theme.SURFACE_HOVER : Theme.SURFACE_3);
				String label = Ui.ellipsis(this.font, Lang.t(waits ? "Czeka" : "Poproś"), askW - 4);
				context.drawString(this.font, label, ax + (askW - this.font.width(label)) / 2, ry + ROW_BUTTONS + 3, denied ? Theme.TEXT_4 : Theme.TEXT, false);
				if (over) {
					this.hint(context, waits ? "Prośba wysłana. Czekasz na odpowiedź lidera." : denied ? "Najpierw wyjdź ze swojego party." : "Poproś o dołączenie do party tego gracza. Zdecyduje lider.", mouseX, mouseY);
				}
			}
		}

		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		var chosen = this.chatOpen() ? f.friends().stream().filter(x -> x.uuid().equals(selectedFriend)).findFirst().orElse(null) : null;
		if (chosen == null) {
			String state = f.connected() ? Lang.t("Połączono") : Lang.t("Łączenie...");
			this.heading(context, this.split > 0 ? Lang.t("Dodaj znajomego") : Lang.t("Dodaj znajomego") + "  ·  " + state, f.connected() ? Theme.TEXT : Theme.TEXT_3);
			int infoY = this.pageTop + 22 + 52 + 22 + 8;
			this.wrapped(context, Lang.t(this.split > 0 ? "Kliknij znajomego, żeby otworzyć rozmowę. Zaproszenie do party idzie przez serwer: znajomy dostaje je na dowolnym serwerze." : "Kliknij znajomego, żeby otworzyć duże okno rozmowy. Zaproszenie do party idzie przez serwer: znajomy dostaje je na dowolnym serwerze."), inner, infoY, content, Theme.TEXT_4);
		} else {
			this.renderChat(context, client, chosen, mouseX, mouseY, inner, content);
		}
	}

	private void renderChat(GuiGraphics context, Minecraft client, pl.kerf.project.module.FriendsClient.Entry chosen, int mouseX, int mouseY, int inner, int content) {
		var f = this.party().friends();
		int online = chosen.online() ? ONLINE_GREEN : Theme.TEXT_4;
		context.fill(inner, this.pageTop + 7, inner + 22, this.pageTop + 29, online);
		this.friendHead(context, client, chosen, inner + 1, this.pageTop + 8, 20);
		context.drawString(this.font, Ui.ellipsis(this.font, chosen.name(), content - 92 - (this.split > 0 ? Slab.CLOSE : 0)), inner + 28, this.pageTop + 9, Theme.TEXT, false);
		context.drawString(this.font, Lang.t(chosen.online() ? "Online" : "Offline"), inner + 28, this.pageTop + 19, online, false);
		if (this.messageField != null) {
			this.fieldBox(context, this.messageField);
		}

		Ui.inset(context, inner - 2, this.histTop - 2, content + 4, this.histBottom - this.histTop + 4);
		var chat = f.chat(selectedFriend);
		int maxText = content - 40;
		int total = 0;
		List<List<FormattedCharSequence>> wrapped = new ArrayList<>();
		for (var entry : chat) {
			List<FormattedCharSequence> lines = entry.shot() ? List.of() : this.font.split(Component.literal(entry.text()), maxText);
			wrapped.add(lines);
			total += (entry.shot() ? 28 : lines.size() * 9 + 8) + 4;
		}

		int view = this.histBottom - this.histTop;
		this.msgScroll = Math.max(0, Math.min(this.msgScroll, Math.max(0, total - view)));
		this.shotHits.clear();
		this.shotHitFiles.clear();
		if (chat.isEmpty()) {
			this.wrapped(context, Lang.t("Brak wiadomości. Napisz pierwszy."), inner + 6, this.histTop + 6, content - 12, Theme.TEXT_4);
		}

		int y = this.histBottom - 4 + this.msgScroll;
		for (int i = chat.size() - 1; i >= 0; i--) {
			var entry = chat.get(i);
			var lines = wrapped.get(i);
			int h = entry.shot() ? 28 : lines.size() * 9 + 8;
			y -= h + 4;
			if (y < this.histTop || y + h > this.histBottom) {
				continue;
			}

			int w = entry.shot() ? 96 : Math.min(maxText + 12, lines.stream().mapToInt(this.font::width).max().orElse(0) + 12);
			int x = entry.mine() ? inner + content - w - 4 : inner + 4;
			Draw.roundExact(context, x, y, w, h, 4, entry.mine() ? Theme.ACCENT : Theme.SURFACE_3);
			int textColor = entry.mine() ? onAccent() : Theme.TEXT;
			if (entry.shot()) {
				var status = this.shots().status(entry.text());
				String label = Lang.t(status == PartyShots.Status.READY ? "Otwórz screena" : status == PartyShots.Status.LOADING ? "Pobieranie..." : entry.mine() ? "Wysłany screen" : "Pobierz screena");
				context.drawString(this.font, Ui.ellipsis(this.font, label, w - 12), x + 6, y + 10, textColor, false);
				if (!entry.mine() || status == PartyShots.Status.READY) {
					this.shotHits.add(new int[] {x, y, w, h});
					this.shotHitFiles.add(entry.text());
				}
			} else {
				for (int l = 0; l < lines.size(); l++) {
					context.drawString(this.font, lines.get(l), x + 6, y + 4 + 9 * l, textColor, false);
				}
			}
		}

		String upload = this.shots().uploadState();
		if (!upload.isEmpty()) {
			context.drawString(this.font, Ui.ellipsis(this.font, upload, content), inner, this.histBottom + 1, Theme.TEXT_3, false);
		}
	}

	private void hint(GuiGraphics context, String text, int mouseX, int mouseY) {
		Component why = Component.literal(Lang.t(text));
		// A tooltip is drawn later, without the offset of this page in the menu.
		var spot = context.pose().transformPosition(mouseX, mouseY, new org.joml.Vector2f());
		//? if <26.4 {
		context.setTooltipForNextFrame(this.font, why, (int) spot.x, (int) spot.y);
		//?} else {
		/*context.setTooltipForNextFrame(why, (int) spot.x, (int) spot.y);
		*///?}
	}

	private static final int ASK_W = 48;
	/** The name has the first line of a row for itself; the buttons stand in the second one. */
	private static final int ROW_BUTTONS = 12;

	/** Asking to join stands next to inviting; gray in a party and while the question waits. */
	private boolean showAsk(Minecraft client, FriendRow row) {
		return row.kind() == 0 && !this.friendInvitedMe(row.entry().name()) && this.showInvite(client, row.entry());
	}

	/** The button is there for every online friend; without the right to invite it is gray and says why. */
	private boolean showInvite(Minecraft client, pl.kerf.project.module.FriendsClient.Entry e) {
		return e.online() && this.party().on() && client.player != null && !e.name().equalsIgnoreCase(client.player.getName().getString());
	}

	/** Czy ten znajomy właśnie zaprosił mnie do party (wtedy przycisk Dołącz zamiast Zaproś). */
	private boolean friendInvitedMe(String name) {
		return this.party().pendingInvites().keySet().stream().anyMatch(n -> n.equalsIgnoreCase(name));
	}

	private boolean clickFriends(MouseButtonEvent click) {
		Minecraft client = Minecraft.getInstance();
		for (int i = 0; i < this.shotHits.size(); i++) {
			int[] r = this.shotHits.get(i);
			if (Ui.inside(click.x(), click.y(), r[0], r[1], r[2], r[3])) {
				String file = this.shotHitFiles.get(i);
				var status = this.shots().status(file);
				if (status == PartyShots.Status.READY) {
					this.openShot(new PartyShots.Shot(selectedFriend, file, System.currentTimeMillis()));
				} else {
					this.shots().load(file);
				}

				Ui.click();
				return true;
			}
		}

		List<FriendRow> rows = this.friendRows();
		for (int i = 0; i < this.friendRowsShown() && i + this.scroll < rows.size(); i++) {
			FriendRow row = rows.get(i + this.scroll);
			var e = row.entry();
			int rx = this.leftX + 6;
			int ry = this.listTop + i * FRIEND_ROW;
			int bx = rx + this.leftW - 12 - 18;
			if (Ui.inside(click.x(), click.y(), bx, ry + ROW_BUTTONS, 14, 14)) {
				this.party().friends().remove(e.uuid());
				Ui.click();
				return true;
			}

			int btnW = row.kind() == 1 ? 54 : row.kind() == 0 && (this.friendInvitedMe(e.name()) || this.showInvite(client, e)) ? 48 : 0;
			if (btnW > 0 && Ui.inside(click.x(), click.y(), bx - 4 - btnW, ry + ROW_BUTTONS, btnW, 14)) {
				if (row.kind() == 1) {
					this.party().friends().accept(e.uuid());
				} else if (this.friendInvitedMe(e.name())) {
					this.party().accept(e.name());
				} else if (!this.party().invite(e.name())) {
					return true;
				}

				Ui.click();
				return true;
			}

			if (this.showAsk(client, row) && Ui.inside(click.x(), click.y(), bx - 4 - btnW - 4 - ASK_W, ry + ROW_BUTTONS, ASK_W, 14)) {
				if (this.party().askToJoin(e.name())) {
					Ui.click();
				}

				return true;
			}

			if (row.kind() == 0 && Ui.inside(click.x(), click.y(), rx, ry, this.leftW - 12, FRIEND_ROW - 4)) {
				Ui.click();
				if (this.split > 0) {
					// The page is big enough for the whole conversation.
					selectedFriend = e.uuid();
					this.msgScroll = 0;
					this.rebuildWidgets();
					return true;
				}

				//? if <26.2 {
				this.minecraft.setScreen(new FriendChatScreen(this.host(), e.uuid()));
				//?} else {
				/*this.minecraft.gui.setScreen(new FriendChatScreen(this.host(), e.uuid()));
				*///?}
				return true;
			}
		}

		return false;
	}

	// ---------- członkowie ----------

	/** Pole nicku do zaproszenia (tło rysuje render(), bo pole jest bez ramki). */
	private EditBox inviteField;

	/** Drzewo prawego panelu członków (budowane w initMembers, rysowane w renderMembersRight) i jego etykiety zależne od stanu. */
	private Node membersRoot;
	private Label coordsLabel;
	private Label permLabel;
	private Label voteLabel;
	/** Co ostatnio wpisano do etykiet (null = jeszcze nic), żeby napisy budować tylko przy zmianie. */
	private Boolean coordsShown;
	private Boolean permShown;
	private Party.Vote voteShown;
	private long voteSeconds;

	/** Height of the block with the chosen member above the party settings. */
	private static final int MEMBER_H = 78;

	/** Name of the chosen member when the page has room for the block about them, otherwise null. */
	private String shownMember() {
		return this.split > 0 && this.height >= 380 && selectedMember != null && this.party().roles().containsKey(selectedMember) ? selectedMember : null;
	}

	private void initMemberBlock(Minecraft client, String name, int inner) {
		boolean canManage = this.party().isLeader(client) && !name.equals(client.player.getName().getString()) && this.party().roles().get(name) != Party.Role.LEADER;
		int x = inner;
		for (ContextMenu.Entry entry : this.memberActions(name)) {
			FlatButton button = FlatButton.builder(Component.literal(Lang.t(entry.label())), b -> {
				entry.action().run();
				this.rebuildWidgets();
			}).dimensions(x, 46, this.font.width(Lang.t(entry.label())) + 14, 17).build();
			button.active = entry.enabled();
			this.addRenderableWidget(button);
			x += button.getWidth() + 5;
		}

		this.pageTop = MEMBER_H - (canManage ? 0 : 4);
	}

	private void renderMemberBlock(GuiGraphics context, Minecraft client, String name) {
		int x = this.rightX + 8;
		int y = Slab.headY(this.split);
		String me = client.player.getName().getString();
		this.memberHead(context, client, name, x, y - 3, 26);
		Slab.title(context, this.font, name, x + 35, y, this.rightW - 16 - 35 - Slab.CLOSE);
		Party.Role role = this.party().roles().get(name);
		String where = !(this.party().isOnline(name) || name.equals(me)) ? Lang.t("Offline (poza serwerem)")
			: this.party().isElsewhere(name) ? Lang.t("Inny serwer w sieci") : this.coordsText(client, name, me);
		Draw.text(context, this.font, role.label, x + 35, y + 15, role.color);
		Draw.text(context, this.font, Draw.fit(this.font, where, this.rightW - 60 - this.font.width(role.label)), x + 41 + this.font.width(role.label), y + 15, Theme.TEXT_3);
	}

	private void memberHead(GuiGraphics context, Minecraft client, String name, int x, int y, int size) {
		PlayerInfo entry = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(name);
		if (entry != null) {
			SkinFaces.remember(name, entry);
			//? if <26.1.2 {
			PlayerFaceRenderer.draw(context, SkinFaces.skin(entry), x, y, size);
			//?} else {
			/*PlayerFaceExtractor.extractRenderState(context, SkinFaces.skin(entry), x, y, size);
			*///?}
		} else if (!SkinFaces.draw(context, name, null, x, y, size, 0xFFFFFFFF)) {
			context.fill(x, y, x + size, y + size, Theme.SURFACE_3);
			context.drawString(this.font, "?", x + size / 2 - 3, y + size / 2 - 4, Theme.TEXT, false);
		}
	}

	private void initMembers() {
		Minecraft client = Minecraft.getInstance();
		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		String chosen = this.shownMember();
		if (chosen != null) {
			this.initMemberBlock(client, chosen, inner);
		}

		if (this.split > 0) {
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Logi")), button -> pl.kerf.project.ModLog.openFolder())
				.dimensions(8, this.height - 25, this.split - 16, 17).tooltip(tip("Otwiera folder z plikiem kerf-client.log. Wyślij go, gdy coś w party nie działa.")).build());
			content = Math.min(content, 330);
		}

		List<Node> column = new ArrayList<>();
		this.voteLabel = null;
		this.coordsShown = null;
		this.permShown = null;
		this.voteShown = null;
		if (this.party().canInvite(client)) {
			// Pole bez vanillowej ramki: tło w stylu menu rysuje render().
			EditBox field = Fields.plain(this.font, "Nick gracza", "Nick gracza", 16);
			field.setTextColor(Theme.TEXT);
			field.setValue(this.inviteName);
			this.inviteField = field;
			field.setResponder(text -> this.inviteName = text);
			this.addRenderableWidget(field);
			FlatButton invite = FlatButton.builder(Component.literal(Lang.t("Zaproś")), button -> {
				if (!this.inviteName.isBlank() && this.party().invite(this.inviteName.strip())) {
					this.inviteName = "";
					this.rebuildWidgets();
				}
			}).dimensions(0, 0, 10, 18).style(FlatButton.Style.PRIMARY).build();
			this.addRenderableWidget(invite);
			column.add(Stack.column(4, Fields.inFrame(field, 5).h(18), Leaf.widget(invite).h(18)).h(46));
		} else {
			column.add(Stack.column(0, Label.line(this.font, "Zapraszać może leader i inviter.", Theme.TEXT_3).margin(new Insets(0, 4, 0, 0))).h(46));
		}

		boolean leader = this.party().isLeader(client);
		this.coordsLabel = Label.line(this.font, "", Theme.TEXT);
		this.coordsLabel.w(Node.FILL);
		Node coordsButton = Leaf.spacer().h(18);
		if (leader) {
			String label = this.party().coordsEnabled() ? Lang.t("Wyłącz koordynaty") : Lang.t("Włącz koordynaty (głosowanie)");
			FlatButton coords = FlatButton.builder(Component.literal(label), button -> {
				this.party().setCoords(!this.party().coordsEnabled());
				this.rebuildWidgets();
			}).dimensions(0, 0, 10, 18).build();
			coords.active = this.party().vote() == null;
			this.addRenderableWidget(coords);
			coordsButton = Leaf.widget(coords).h(18);
		}

		column.add(Stack.column(0, this.coordsLabel.margin(new Insets(0, 2, 0, 1)), coordsButton).h(36));
		this.permLabel = Label.line(this.font, "", Theme.TEXT);
		this.permLabel.w(Node.FILL);
		Node permButton = Leaf.spacer().h(18);
		if (leader) {
			String label = this.party().permanent() ? Lang.t("Zrób party tymczasowe") : Lang.t("Zrób stałe party (głosowanie)");
			FlatButton perm = FlatButton.builder(Component.literal(label), button -> {
				this.party().setPermanent(!this.party().permanent());
				this.rebuildWidgets();
			}).dimensions(0, 0, 10, 18).tooltip(tip(PERM_INFO)).build();
			perm.active = this.party().vote() == null && this.party().inParty();
			this.addRenderableWidget(perm);
			permButton = Leaf.widget(perm).h(18);
		}

		column.add(Stack.column(0, this.permLabel.margin(new Insets(0, 2, 0, 1)), permButton).h(34));
		// Opis stałego party: tyle wierszy, ile się mieści nad przyciskiem wyjścia (cały opis jest też w podpowiedzi przycisku).
		column.add(Label.paragraph(this.font, Lang.t(PERM_INFO), Theme.TEXT_3).h(9 * this.permLines().size()).margin(new Insets(0, 0, 0, 4)));
		Party.Vote vote = this.party().vote();
		if (vote != null) {
			this.voteLabel = Label.line(this.font, "", Theme.WARNING);
			this.voteLabel.w(Node.FILL);
			Node answer = Leaf.spacer().h(16);
			if (!vote.proposer.equals(client.player.getName().getString()) && vote.myAnswer == null) {
				int half = (content - 4) / 2;
				FlatButton yes = FlatButton.builder(Component.literal(Lang.t("Tak")), button -> this.party().answer(true)).dimensions(0, 0, half, 16).style(FlatButton.Style.PRIMARY).build();
				FlatButton no = FlatButton.builder(Component.literal(Lang.t("Nie")), button -> this.party().answer(false)).dimensions(0, 0, half, 16).build();
				this.addRenderableWidget(yes);
				this.addRenderableWidget(no);
				answer = Stack.row(4, Leaf.widget(yes).w(half), Leaf.widget(no).w(half)).h(16);
			}

			column.add(Stack.column(0, this.voteLabel.margin(new Insets(0, 1, 0, 2)), answer).h(34));
		}

		int shown = 0;
		for (Party.Request request : this.party().requests()) {
			if (shown++ >= 2) {
				break;
			}

			FlatButton yes = FlatButton.builder(Component.literal(Lang.t("Tak")), button -> this.party().answerRequest(request.name(), true)).dimensions(0, 0, 36, 16).style(FlatButton.Style.PRIMARY).build();
			FlatButton no = FlatButton.builder(Component.literal(Lang.t("Nie")), button -> this.party().answerRequest(request.name(), false)).dimensions(0, 0, 36, 16).build();
			this.addRenderableWidget(yes);
			this.addRenderableWidget(no);
			column.add(Stack.row(4, Label.line(this.font, request.name() + " " + Lang.t("chce dołączyć"), Theme.TEXT).w(Node.FILL).margin(new Insets(0, 4, 0, 0)), Leaf.widget(yes).w(36).h(16), Leaf.widget(no).w(36).h(16)).h(20));
		}

		for (Map.Entry<String, Long> invite : this.party().pendingInvites().entrySet()) {
			if (shown++ >= 2) {
				break;
			}

			String from = invite.getKey();
			FlatButton join = FlatButton.builder(Component.literal(Lang.t("Dołącz")), button -> {
				this.party().accept(from);
				this.rebuildWidgets();
			}).dimensions(0, 0, 56, 16).style(FlatButton.Style.PRIMARY).build();
			this.addRenderableWidget(join);
			column.add(Stack.row(0, Label.line(this.font, from + Lang.t(" zaprasza"), Theme.TEXT).w(Node.FILL).margin(new Insets(0, 4, 4, 0)), Leaf.widget(join).w(56).h(16)).h(20));
		}

		this.membersRoot = Stack.column(0, column.toArray(new Node[0]));
		this.membersRoot.layout(inner, this.pageTop + 20, content, Math.max(0, this.height - Ui.PAD - 30 - (this.pageTop + 20)));

		FlatButton leave = FlatButton.builder(Component.literal(Lang.t("Opuść party")), button -> {
			this.party().leave();
			this.rebuildWidgets();
		}).dimensions(0, 0, 10, 20).build();
		leave.active = this.party().inParty();
		this.addRenderableWidget(leave);
		Stack.row(0, Leaf.widget(leave)).layout(inner, this.height - Ui.PAD - 26, content, 20);
	}

	private static final String PERM_INFO = "Stałe party nie znika, gdy wszyscy wyjdą z gry: zostaje zapisane u każdego razem z notatkami i wraca samo, gdy znów spotkacie się na serwerze. Tymczasowe znika 30 minut po rozłączeniu.";

	/** Opis stałego party w prawym panelu: tyle linii, ile zmieści się nad przyciskiem wyjścia (całość jest też w podpowiedzi przycisku). */
	private List<FormattedCharSequence> permLines() {
		List<FormattedCharSequence> lines = this.font.split(Component.literal(Lang.t(PERM_INFO)), this.split > 0 ? Math.min(330, this.rightW - 16) : this.rightW - 16);
		int start = this.pageTop + 20 + 46 + 36 + 34;
		int room = Math.max(0, (this.height - Ui.PAD - 30 - start) / 9);
		return lines.size() <= room ? lines : lines.subList(0, Math.max(0, room));
	}

	/** Pusta lista w lewym panelu: ikona, tytuł i podpowiedź na środku pola listy. */
	private void empty(GuiGraphics context, Draw.Icon icon, String title, String hint) {
		int bottom = this.height - Ui.PAD - 24;
		EmptyState.render(context, this.font, this.leftX + 8, this.listTop, this.leftW - 16, bottom - this.listTop, icon, title, hint);
	}

	private int memberRows() {
		return Math.max(1, (this.height - Ui.PAD - (this.split > 0 ? 40 : 24) - this.listTop - 4) / ROW);
	}

	private void renderMembers(GuiGraphics context, Minecraft client, int mouseX, int mouseY) {
		String me = client.player.getName().getString();
		List<Map.Entry<String, Party.Role>> members = new ArrayList<>(this.party().roles().entrySet());
		String kind = this.party().inParty() ? Lang.t(this.party().permanent() ? "stałe" : "tymczasowe") : "";
		context.drawString(this.font, Lang.t("Party") + " (" + members.size() + ")" + (kind.isEmpty() ? "" : ", " + kind), this.leftX + 8, this.top + 8, this.split > 0 ? Theme.TEXT_3 : Theme.TEXT, false);
		if (members.isEmpty()) {
			this.empty(context, Draw.Icon.PROFILE, "Nie jesteś w party", "Nie jesteś w party. Zaproś kogoś po prawej.");
		}

		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, members.size() - this.memberRows())));
		boolean leader = this.party().isLeader(client);
		for (int i = 0; i < this.memberRows() && i + this.scroll < members.size(); i++) {
			Map.Entry<String, Party.Role> member = members.get(i + this.scroll);
			String name = member.getKey();
			Party.Role role = member.getValue();
			int rx = this.leftX + 6;
			int ry = this.listTop + i * ROW + this.entrance.offset(i, 8);
			int rw = this.leftW - 12;
			float hv = this.hovers.get(name, this.menu == null && Ui.inside(mouseX, mouseY, rx, ry, rw, ROW - 4));
			this.rowBack(context, rx, ry, rw, ROW - 4, name.equals(this.shownMember()), Theme.mix(Theme.SURFACE, Theme.SURFACE_HOVER, hv * 0.6F));
			int hx = rx + 4;
			int hy = ry + 4;
			this.memberHead(context, client, name, hx, hy, HEAD);

			if (leader && role != Party.Role.LEADER && Ui.inside(mouseX, mouseY, hx, hy, HEAD, HEAD)) {
				//? if <26.1.2 {
				context.renderOutline(hx - 1, hy - 1, HEAD + 2, HEAD + 2, Theme.TEXT);
				//?} else {
				/*context.outline(hx - 1, hy - 1, HEAD + 2, HEAD + 2, Theme.TEXT);
				*///?}
			}

			int tx = hx + HEAD + 8;
			boolean online = this.party().isOnline(name) || name.equals(me);
			context.drawString(this.font, Ui.ellipsis(this.font, name, rw - HEAD - 40), tx, ry + 5, online ? Theme.TEXT : Theme.TEXT_3, false);
			String where;
			int whereColor;
			if (!online) {
				where = Lang.t("Offline (poza serwerem)");
				whereColor = Theme.DANGER;
			} else if (this.party().isElsewhere(name)) {
				String server = this.party().serverOf(name);
				where = server.isEmpty() ? Lang.t("Inny serwer w sieci") : Lang.t("Serwer: ") + server;
				whereColor = Theme.WARNING;
			} else {
				where = this.coordsText(client, name, me);
				whereColor = NoteFormat.COORDS;
			}

			context.drawString(this.font, Ui.ellipsis(this.font, where, rw - HEAD - 16), tx, ry + 15, whereColor, false);
			context.drawString(this.font, role.label, tx, ry + 25, role.color, false);
			// Kto wyszedł z serwera, zostawia ostatnie znane koordynaty (obok rangi).
			String last = online && !this.party().isElsewhere(name) ? null : this.lastSeen(name);
			if (last != null) {
				int lx = tx + this.font.width(role.label) + 10;
				context.drawString(this.font, Ui.ellipsis(this.font, last, rw - HEAD - 16 - (lx - tx)), lx, ry + 25, NoteFormat.COORDS, false);
			}

			if (leader && !name.equals(me)) {
				int kx = rx + rw - 18;
				boolean hover = Ui.inside(mouseX, mouseY, kx, ry + 4, 14, 14);
				context.fill(kx, ry + 4, kx + 14, ry + 18, hover ? Theme.DANGER : Theme.SURFACE_HOVER);
				Draw.icon(context, Draw.Icon.CLOSE, kx + 3, ry + 7, Theme.TEXT);
			}
		}

		if (leader) {
			context.drawString(this.font, Lang.t("Klik w głowę: ranga Inviter"), this.leftX + 8, this.height - Ui.PAD - (this.split > 0 ? 34 : 12), Theme.TEXT_3, false);
		}

		this.renderMembersRight(context, client);
	}

	/** Ostatnie koordynaty członka, który nie jest już na twoim serwerze (null = brak danych albo koordynaty wyłączone). */
	private String lastSeen(String name) {
		Party.Position position = this.party().coordsEnabled() ? this.party().positionOf(name) : null;
		if (position == null) {
			return null;
		}

		String dim = switch (position.dim()) {
			case "overworld" -> "Overworld";
			case "the_nether" -> "Nether";
			case "the_end" -> "End";
			default -> position.dim();
		};
		return Lang.t("Ostatnio: ") + String.format("%d, %d, %d (%s)", Math.round(position.x()), Math.round(position.y()), Math.round(position.z()), dim);
	}

	private String coordsText(Minecraft client, String name, String me) {
		if (!this.party().coordsEnabled()) {
			return Lang.t("Koordynaty wyłączone");
		}

		if (name.equals(me)) {
			return String.format("%d, %d, %d", client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ());
		}

		Party.Position position = this.party().positionOf(name);
		return position == null ? Lang.t("Brak danych") : String.format("%d, %d, %d", Math.round(position.x()), Math.round(position.y()), Math.round(position.z()));
	}

	private void renderMembersRight(GuiGraphics context, Minecraft client) {
		String chosen = this.shownMember();
		if (chosen != null) {
			this.renderMemberBlock(context, client, chosen);
			context.drawString(this.font, Lang.t("Ustawienia party"), this.rightX + 8, this.pageTop + 6, Theme.TEXT_3, false);
		} else {
			this.heading(context, Lang.t("Ustawienia party"), Theme.TEXT);
		}

		// Teksty zależne od stanu; Label ustawia się tylko przy zmianie.
		boolean coords = this.party().coordsEnabled();
		if (this.coordsShown == null || this.coordsShown != coords) {
			this.coordsShown = coords;
			this.coordsLabel.set(Lang.t("Koordynaty członków: ") + Lang.t(coords ? "Wł." : "Wył."), Theme.TEXT);
		}

		boolean permanent = this.party().permanent();
		if (this.permShown == null || this.permShown != permanent) {
			this.permShown = permanent;
			this.permLabel.set(Lang.t("Rodzaj party: ") + Lang.t(permanent ? "stałe" : "tymczasowe"), Theme.TEXT);
		}

		Party.Vote vote = this.party().vote();
		if (vote != null && this.voteLabel != null) {
			long seconds = Math.max(0, (vote.expires - System.currentTimeMillis()) / 1000L);
			if (this.voteShown != vote || this.voteSeconds != seconds) {
				this.voteShown = vote;
				this.voteSeconds = seconds;
				String what = Lang.t(vote.permanent() ? " chce zrobić stałe party " : " chce włączyć koordynaty ");
				this.voteLabel.set(vote.proposer.equals(client.player.getName().getString()) ? Lang.t("Czekanie na głosy... ") + seconds + "s" : vote.proposer + what + seconds + "s", Theme.WARNING);
			}
		}

		this.membersRoot.render(context);
	}

	/** Nick członka w wierszu pod kursorem albo null. */
	private String memberAt(double mx, double my) {
		List<Map.Entry<String, Party.Role>> members = new ArrayList<>(this.party().roles().entrySet());
		for (int i = 0; i < this.memberRows() && i + this.scroll < members.size(); i++) {
			if (Ui.inside(mx, my, this.leftX + 6, this.listTop + i * ROW, this.leftW - 12, ROW - 4)) {
				return members.get(i + this.scroll).getKey();
			}
		}

		return null;
	}

	/** Menu członka: kopiowanie nicku i koordynatów, a dla lidera ranga Inviter i wyrzucenie. */
	private void openMemberMenu(String name, int mx, int my) {
		this.menu = ContextMenu.open(this.font, mx, my, this.width, this.height, this.memberActions(name));
	}

	private List<ContextMenu.Entry> memberActions(String name) {
		Minecraft client = Minecraft.getInstance();
		String me = client.player.getName().getString();
		boolean leader = this.party().isLeader(client);
		Party.Role role = this.party().roles().get(name);
		List<ContextMenu.Entry> entries = new ArrayList<>();
		entries.add(ContextMenu.Entry.of("Kopiuj nick", () -> client.keyboardHandler.setClipboard(name)));
		String coords = this.coordsText(client, name, me);
		boolean hasCoords = this.party().coordsEnabled() && (name.equals(me) || this.party().positionOf(name) != null);
		entries.add(new ContextMenu.Entry("Kopiuj koordynaty", () -> client.keyboardHandler.setClipboard(coords.replace(",", "")), hasCoords));
		if (leader && !name.equals(me) && role != Party.Role.LEADER) {
			entries.add(ContextMenu.Entry.of(role == Party.Role.INVITER ? "Odbierz rangę Inviter" : "Nadaj rangę Inviter", () -> this.party().toggleInviter(name)));
			entries.add(ContextMenu.Entry.of("Wyrzuć z party", () -> this.party().kick(name)));
		}

		return entries;
	}

	/** Clicks the first row of the open list that is not the player themself. */
	public static void clickRowForTest(KerfMenu menu) {
		PartyScreen screen = (PartyScreen) menu.childForTest();
		int row = screen.tab() == 0 ? ROW : 0;
		//? if <26.3 {
		int left = 0;
		//?} else {
		/*int left = 1;
		*///?}
		screen.mouseClicked(new MouseButtonEvent(100, screen.listTop + row + 14, new net.minecraft.client.input.MouseButtonInfo(left, 0)), false);
	}

	public static void tabForTest(KerfMenu menu, int index) {
		((PartyScreen) menu.childForTest()).switchTab(index);
	}

	/** Do testu: menu pod prawym przyciskiem dla pierwszego członka party. */
	public boolean openMemberMenuForTest() {
		if (this.party().roles().isEmpty()) {
			return false;
		}

		this.switchTab(0);
		this.tabFade.jump(1.0F);
		this.openMemberMenu(this.party().roles().keySet().iterator().next(), this.leftX + 60, this.listTop + 14);
		return true;
	}

	private boolean clickMembers(MouseButtonEvent click) {
		Minecraft client = Minecraft.getInstance();
		if (SettingsScreen.button(click) == 1) {
			String name = this.memberAt(click.x(), click.y());
			if (name != null) {
				this.openMemberMenu(name, (int) click.x(), (int) click.y());
				Ui.click();
				return true;
			}

			return false;
		}

		if (!this.party().isLeader(client)) {
			return this.chooseMember(click);
		}

		List<Map.Entry<String, Party.Role>> members = new ArrayList<>(this.party().roles().entrySet());
		String me = client.player.getName().getString();
		for (int i = 0; i < this.memberRows() && i + this.scroll < members.size(); i++) {
			String name = members.get(i + this.scroll).getKey();
			int rx = this.leftX + 6;
			int ry = this.listTop + i * ROW;
			int rw = this.leftW - 12;
			if (name.equals(me)) {
				continue;
			}

			if (Ui.inside(click.x(), click.y(), rx + rw - 18, ry + 4, 14, 14)) {
				this.party().kick(name);
				Ui.click();
				return true;
			}

			if (Ui.inside(click.x(), click.y(), rx + 4, ry + 4, HEAD, HEAD)) {
				this.party().toggleInviter(name);
				Ui.click();
				return true;
			}
		}

		return this.chooseMember(click);
	}

	/** New menu: a click in a row shows the member on the page, a second one goes back to the party settings alone. */
	private boolean chooseMember(MouseButtonEvent click) {
		String name = this.split > 0 ? this.memberAt(click.x(), click.y()) : null;
		if (name == null) {
			return false;
		}

		selectedMember = name.equals(selectedMember) ? null : name;
		Ui.click();
		this.rebuildWidgets();
		return true;
	}

	// ---------- notatki ----------

	private PartyNotes notes() {
		return this.party().notes;
	}

	private PartyNotes.Note selected() {
		PartyNotes.Note note = selectedNote == null ? null : this.notes().get(selectedNote);
		if (note == null && !this.notes().all().isEmpty()) {
			note = this.notes().all().getFirst();
			selectedNote = note.id;
		}

		return note;
	}

	private void pin(PartyNotes.Note note) {
		this.notes().togglePin(note);
		// Przypięcie bez włączonego elementu HUD nic by nie pokazało, więc włączamy go przy pierwszym przypięciu.
		if (this.notes().isPinned(note) && !Modules.NOTES.on()) {
			Modules.NOTES.toggle();
		}
	}

	private void initNotes() {
		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		int bottom = this.height - Ui.PAD - 26;
		FlatButton create = FlatButton.builder(Component.literal(Lang.t("Nowa notatka")), button -> {
			this.editingId = "";
			this.draft = "";
			this.rebuildWidgets();
		}).dimensions(this.split > 0 ? 8 : this.leftX + 8, this.split > 0 ? this.height - 25 : bottom, this.split > 0 ? this.split - 16 : this.leftW - 16, this.split > 0 ? 17 : 20).style(FlatButton.Style.PRIMARY).build();
		create.active = this.editingId == null;
		this.addRenderableWidget(create);
		if (this.editingId != null) {
			this.initEditor(inner, content, bottom);
			return;
		}

		PartyNotes.Note note = this.selected();
		if (note == null) {
			return;
		}

		boolean canEdit = this.notes().canEdit(note);
		boolean canManage = this.notes().canManage(note);
		if (this.accessMode && canManage) {
			this.addRenderableWidget(FlatButton.builder(CommonComponents.GUI_DONE, button -> {
				this.accessMode = false;
				this.rebuildWidgets();
			}).dimensions(inner, bottom, content, 20).style(FlatButton.Style.PRIMARY).build());
			return;
		}

		this.accessMode = false;
		if (canManage && !note.local) {
			int accessW = this.font.width(Lang.t("Dostęp")) + 12;
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Dostęp")), button -> {
				this.accessMode = true;
				this.rebuildWidgets();
			}).dimensions(inner + content - accessW, this.pageTop + 5, accessW, 14).tooltip(tip("Kto oprócz ciebie i leadera może zmieniać tę notatkę")).build());
		}

		int third = (content - 8) / 3;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t(this.notes().isPinned(note) ? "Odepnij" : "Przypnij")), button -> {
			this.pin(note);
			this.rebuildWidgets();
		}).dimensions(inner, bottom, third, 20).tooltip(tip("Pokazuje notatkę na ekranie (element HUD Notes).")).build());
		FlatButton edit = FlatButton.builder(Component.literal(Lang.t("Edytuj")), button -> {
			this.editingId = note.id;
			this.draft = note.text;
			this.rebuildWidgets();
		}).dimensions(inner + third + 4, bottom, third, 20).tooltip(tip(canEdit ? "Zmień treść notatki" : "Zmienić może autor notatki, leader i osoby z dostępem")).build();
		edit.active = canEdit;
		this.addRenderableWidget(edit);
		FlatButton delete = FlatButton.builder(Component.literal(Lang.t("Usuń")), button -> {
			this.notes().delete(note);
			selectedNote = null;
			this.rebuildWidgets();
		}).dimensions(inner + 2 * (third + 4), bottom, content - 2 * (third + 4), 20).tooltip(tip(canManage ? "Usuwa notatkę u całego party" : "Usunąć może autor notatki i leader")).build();
		delete.active = canManage;
		this.addRenderableWidget(delete);
	}

	private void initEditor(int inner, int content, int bottom) {
		this.toolbarY = this.pageTop + 20;
		int ty = this.toolbarY;
		this.addRenderableWidget(FlatButton.builder(Component.literal("B").withStyle(Style.EMPTY.withBold(true)), button -> this.wrap("**", "**"))
			.dimensions(inner, ty, 18, 16).tooltip(tip("Pogrubienie zaznaczonego tekstu")).build());
		this.addRenderableWidget(FlatButton.builder(Component.literal("U").withStyle(Style.EMPTY.withUnderlined(true)), button -> this.wrap("__", "__"))
			.dimensions(inner + 20, ty, 18, 16).tooltip(tip("Podkreślenie zaznaczonego tekstu")).build());
		int taskW = this.font.width(Lang.t("Zadanie")) + 12;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Zadanie")), button -> this.toggleTaskLine())
			.dimensions(inner + 40, ty, taskW, 16).tooltip(tip("Linia z kratką do odhaczania")).build());
		this.swatchX = inner + 40 + taskW + 6;
		int editorTop = ty + 22;
		this.editor = MultiLineEditBox.builder().setX(inner).setY(editorTop).setPlaceholder(Component.literal(Lang.t("Treść notatki. Linia od \"- [ ] \" to zadanie.")))
			.build(this.font, content, Math.max(40, bottom - 16 - editorTop), Component.literal(Lang.t("Notatka")));
		this.editor.setCharacterLimit(PartyNotes.MAX_CHARS);
		this.editor.setValue(this.draft);
		this.editor.setValueListener(text -> this.draft = text);
		this.addRenderableWidget(this.editor);
		this.setInitialFocus(this.editor);
		int half = (content - 4) / 2;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Zapisz")), button -> this.saveNote())
			.dimensions(inner, bottom, half, 20).style(FlatButton.Style.PRIMARY).build());
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Anuluj")), button -> {
			this.editingId = null;
			this.rebuildWidgets();
		}).dimensions(inner + half + 4, bottom, content - half - 4, 20).build());
	}

	private void saveNote() {
		if (this.draft.isBlank()) {
			return;
		}

		if (this.editingId.isEmpty()) {
			PartyNotes.Note created = this.notes().create(this.draft);
			if (created != null) {
				selectedNote = created.id;
			}
		} else {
			PartyNotes.Note note = this.notes().get(this.editingId);
			if (note != null) {
				this.notes().edit(note, this.draft);
			}
		}

		this.editingId = null;
		this.rebuildWidgets();
	}

	private MultilineTextField field() {
		return ((MultiLineEditBoxAccessor) this.editor).aio$textField();
	}

	/** Otacza zaznaczenie znacznikami (bez zaznaczenia wstawia parę i stawia kursor w środku). */
	private void wrap(String open, String close) {
		if (this.editor == null) {
			return;
		}

		MultilineTextField field = this.field();
		String value = this.editor.getValue();
		int a = field.cursor();
		int b = field.hasSelection() ? ((pl.kerf.project.mixin.MultilineTextFieldAccessor) field).aio$selectCursor() : a;
		int begin = Math.min(Math.min(a, b), value.length());
		int end = Math.min(Math.max(a, b), value.length());
		String next = value.substring(0, begin) + open + value.substring(begin, end) + close + value.substring(end);
		if (next.length() > PartyNotes.MAX_CHARS) {
			return;
		}

		this.editor.setValue(next);
		field.seekCursor(Whence.ABSOLUTE, begin == end ? begin + open.length() : end + open.length() + close.length());
		this.setFocused(this.editor);
	}

	/** Zamienia linię z kursorem w zadanie albo z powrotem w zwykły tekst. */
	private void toggleTaskLine() {
		if (this.editor == null) {
			return;
		}

		MultilineTextField field = this.field();
		String value = this.editor.getValue();
		int cursor = Math.min(field.cursor(), value.length());
		int start = cursor == 0 ? 0 : value.lastIndexOf('\n', cursor - 1) + 1;
		String rest = value.substring(start);
		String next;
		int shift;
		if (rest.startsWith(PartyNotes.TASK_OPEN) || rest.startsWith(PartyNotes.TASK_DONE)) {
			next = value.substring(0, start) + rest.substring(PartyNotes.TASK_OPEN.length());
			shift = -PartyNotes.TASK_OPEN.length();
		} else {
			next = value.substring(0, start) + PartyNotes.TASK_OPEN + rest;
			shift = PartyNotes.TASK_OPEN.length();
		}

		if (next.length() > PartyNotes.MAX_CHARS) {
			return;
		}

		this.editor.setValue(next);
		field.seekCursor(Whence.ABSOLUTE, Math.max(start, cursor + shift));
		this.setFocused(this.editor);
	}

	private int noteRows() {
		return Math.max(1, (this.height - Ui.PAD - 30 - this.listTop) / NOTE_ROW);
	}

	private void renderNotes(GuiGraphics context, int mouseX, int mouseY) {
		List<PartyNotes.Note> list = this.notes().all();
		context.drawString(this.font, Lang.t("Notatki") + " (" + list.size() + ")", this.leftX + 8, this.top + 8, this.split > 0 ? Theme.TEXT_3 : Theme.TEXT, false);
		if (!this.party().inParty() && list.isEmpty()) {
			this.empty(context, Draw.Icon.PIN, "Brak notatek", "Bez party notatki widzisz tylko ty. W party nowe notatki są wspólne.");
		} else if (list.isEmpty()) {
			this.empty(context, Draw.Icon.PIN, "Brak notatek", "Brak notatek. Dodaj pierwszą przyciskiem na dole.");
		}

		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, list.size() - this.noteRows())));
		PartyNotes.Note current = this.editingId == null ? this.selected() : null;
		long now = System.currentTimeMillis();
		for (int i = 0; i < this.noteRows() && i + this.scroll < list.size(); i++) {
			PartyNotes.Note note = list.get(i + this.scroll);
			int rx = this.leftX + 6;
			int ry = this.listTop + i * NOTE_ROW;
			int rw = this.leftW - 12;
			boolean hover = Ui.inside(mouseX, mouseY, rx, ry, rw, NOTE_ROW - 2);
			this.rowBack(context, rx, ry, rw, NOTE_ROW - 2, note == current, note == current ? Theme.SURFACE_3 : hover ? Theme.SURFACE_2 : Theme.SURFACE);
			String title = note.title().isEmpty() ? Lang.t("(pusta)") : note.title();
			context.drawString(this.font, Ui.ellipsis(this.font, title, rw - 26), rx + 6, ry + 5, Theme.TEXT, false);
			int[] tasks = note.tasks();
			String author = Ui.ellipsis(this.font, note.local ? Lang.t("tylko ty") : note.author, rw / 2);
			context.drawString(this.font, author, rx + 6, ry + 16, NoteFormat.NAME, false);
			String meta = "  " + ago(now - note.updated) + (tasks[1] > 0 ? "  " + tasks[0] + "/" + tasks[1] : "");
			context.drawString(this.font, Ui.ellipsis(this.font, meta, rw - 26 - this.font.width(author)), rx + 6 + this.font.width(author), ry + 16, Theme.TEXT_3, false);
			boolean pinHover = Ui.inside(mouseX, mouseY, rx + rw - 20, ry, 20, NOTE_ROW - 2);
			Draw.icon(context, Draw.Icon.PIN, rx + rw - 15, ry + 9, this.notes().isPinned(note) ? Theme.ACCENT : pinHover ? Theme.TEXT_2 : Theme.TEXT_4);
		}

		this.renderNoteRight(context, mouseX, mouseY, current);
	}

	private void renderNoteRight(GuiGraphics context, int mouseX, int mouseY, PartyNotes.Note note) {
		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		if (this.editingId != null) {
			String heading = this.editingId.isEmpty() ? (this.party().inParty() ? "Nowa notatka" : "Nowa notatka (tylko ty)") : "Edycja notatki";
			this.heading(context, Lang.t(heading), Theme.TEXT);
			// Kolory: klik otacza zaznaczenie znacznikiem koloru.
			for (int i = 0; i < NoteFormat.PALETTE.length; i++) {
				int sx = this.swatchX + i * 14;
				if (sx + 12 > inner + content) {
					break;
				}

				boolean hover = Ui.inside(mouseX, mouseY, sx, this.toolbarY + 2, 12, 12);
				context.fill(sx, this.toolbarY + 2, sx + 12, this.toolbarY + 14, hover ? Theme.TEXT : Theme.BORDER_STRONG);
				context.fill(sx + 1, this.toolbarY + 3, sx + 11, this.toolbarY + 13, NoteFormat.PALETTE[i]);
			}

			return;
		}

		if (note == null) {
			this.heading(context, Lang.t("Notatka"), Theme.TEXT);
			return;
		}

		if (this.split > 0) {
			this.heading(context, note.title().isEmpty() ? Lang.t("(pusta)") : note.title(), Theme.TEXT);
		}

		String by = note.local ? Lang.t("Notatka osobista (tylko ty)") : Lang.t("od ") + note.author;
		context.drawString(this.font, by, inner, this.pageTop + 8, NoteFormat.NAME, false);
		context.drawString(this.font, "  " + ago(System.currentTimeMillis() - note.updated), inner + this.font.width(by), this.pageTop + 8, Theme.TEXT_3, false);
		int bodyTop = this.pageTop + 22;
		if (this.accessMode) {
			this.renderAccess(context, mouseX, mouseY, note, inner, bodyTop);
			return;
		}

		int bodyBottom = this.height - Ui.PAD - 32;
		List<NoteFormat.Line> lines = NoteFormat.layout(this.font, note.text, this.party().roles().keySet(), content, Theme.TEXT);
		int maxScroll = Math.max(0, lines.size() * 10 - (bodyBottom - bodyTop));
		this.bodyScroll = Math.max(0, Math.min(this.bodyScroll, maxScroll));
		context.enableScissor(inner, bodyTop, inner + content, bodyBottom);
		try {
			int y = bodyTop - this.bodyScroll;
			for (NoteFormat.Line line : lines) {
				int x = inner;
				if (line.task()) {
					if (line.first()) {
						boolean hover = Ui.inside(mouseX, mouseY, x - 2, y - 1, 11, 11);
						NoteFormat.checkbox(context, x, y + 1, line.done(), hover ? Theme.TEXT : Theme.TEXT_2, Theme.SUCCESS);
					}

					x += NoteFormat.TASK_INDENT;
				}

				context.drawString(this.font, line.text(), x, y, Theme.TEXT, false);
				y += 10;
			}
		} finally {
			context.disableScissor();
		}
	}

	/** Członkowie party (bez autora) z kratką "może zmieniać"; leader może zawsze. */
	private List<String> accessRows(PartyNotes.Note note) {
		List<String> rows = new ArrayList<>();
		for (String name : this.party().roles().keySet()) {
			if (!name.equalsIgnoreCase(note.author)) {
				rows.add(name);
			}
		}

		return rows;
	}

	private void renderAccess(GuiGraphics context, int mouseX, int mouseY, PartyNotes.Note note, int inner, int bodyTop) {
		int content = this.rightW - 16;
		context.drawString(this.font, Ui.ellipsis(this.font, Lang.t("Kto może zmieniać tę notatkę:"), content), inner, bodyTop, Theme.TEXT, false);
		List<String> rows = this.accessRows(note);
		if (rows.isEmpty()) {
			context.drawString(this.font, Ui.ellipsis(this.font, Lang.t("Nikogo poza tobą nie ma w party."), content), inner, bodyTop + 14, Theme.TEXT_3, false);
		}

		for (int i = 0; i < rows.size(); i++) {
			String name = rows.get(i);
			int ry = bodyTop + 14 + i * 14;
			boolean leader = this.party().isLeaderName(name);
			boolean allowed = leader || note.editors.stream().anyMatch(editor -> editor.equalsIgnoreCase(name));
			boolean hover = !leader && Ui.inside(mouseX, mouseY, inner, ry - 2, content, 13);
			if (hover) {
				context.fill(inner - 2, ry - 2, inner + content, ry + 11, Theme.SURFACE_2);
			}

			NoteFormat.checkbox(context, inner, ry + 1, allowed, hover ? Theme.TEXT : leader ? Theme.TEXT_4 : Theme.TEXT_2, leader ? Theme.TEXT_3 : Theme.SUCCESS);
			String label = leader ? name + "  " + Lang.t("(leader, zawsze)") : name;
			context.drawString(this.font, Ui.ellipsis(this.font, label, content - 14), inner + 12, ry, leader ? Theme.TEXT_3 : Theme.TEXT, false);
		}
	}

	private boolean clickNotes(MouseButtonEvent click) {
		List<PartyNotes.Note> list = this.notes().all();
		for (int i = 0; i < this.noteRows() && i + this.scroll < list.size(); i++) {
			PartyNotes.Note note = list.get(i + this.scroll);
			int rx = this.leftX + 6;
			int ry = this.listTop + i * NOTE_ROW;
			int rw = this.leftW - 12;
			if (Ui.inside(click.x(), click.y(), rx + rw - 20, ry, 20, NOTE_ROW - 2)) {
				this.pin(note);
				Ui.click();
				if (this.editingId == null) {
					this.rebuildWidgets();
				}

				return true;
			}

			if (Ui.inside(click.x(), click.y(), rx, ry, rw, NOTE_ROW - 2)) {
				if (this.editingId != null) {
					return true;
				}

				selectedNote = note.id;
				this.bodyScroll = 0;
				this.accessMode = false;
				Ui.click();
				this.rebuildWidgets();
				return true;
			}
		}

		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		if (this.editingId != null) {
			for (int i = 0; i < NoteFormat.PALETTE.length; i++) {
				int sx = this.swatchX + i * 14;
				if (sx + 12 <= inner + content && Ui.inside(click.x(), click.y(), sx, this.toolbarY + 2, 12, 12)) {
					this.wrap(String.format("{#%06X}", NoteFormat.PALETTE[i] & 0xFFFFFF), "{/}");
					Ui.click();
					return true;
				}
			}

			return false;
		}

		PartyNotes.Note note = this.selected();
		int bodyTop = this.pageTop + 22;
		int bodyBottom = this.height - Ui.PAD - 32;
		if (note == null || click.y() < bodyTop || click.y() >= bodyBottom) {
			return false;
		}

		if (this.accessMode) {
			List<String> rows = this.accessRows(note);
			for (int i = 0; i < rows.size(); i++) {
				String name = rows.get(i);
				if (!this.party().isLeaderName(name) && Ui.inside(click.x(), click.y(), inner, bodyTop + 12 + i * 14, content, 13)) {
					boolean allowed = note.editors.stream().anyMatch(editor -> editor.equalsIgnoreCase(name));
					this.notes().setEditor(note, name, !allowed);
					Ui.click();
					return true;
				}
			}

			return false;
		}

		// Klik w kratkę zadania odhacza je u całego party.
		int y = bodyTop - this.bodyScroll;
		for (NoteFormat.Line line : NoteFormat.layout(this.font, note.text, this.party().roles().keySet(), content, Theme.TEXT)) {
			if (line.task() && line.first() && Ui.inside(click.x(), click.y(), inner - 2, y - 1, 11, 11)) {
				this.notes().toggleTask(note, line.source());
				Ui.click();
				return true;
			}

			y += 10;
		}

		return false;
	}

	// ---------- screeny ----------

	private PartyShots shots() {
		return this.party().shots;
	}

	private PartyShots.Shot selectedShot() {
		for (PartyShots.Shot shot : this.shots().all()) {
			if (shot.file().equals(selectedShot)) {
				return shot;
			}
		}

		if (!this.shots().all().isEmpty()) {
			PartyShots.Shot first = this.shots().all().getFirst();
			selectedShot = first.file();
			return first;
		}

		return null;
	}

	private void initShots() {
		int bottom = this.height - Ui.PAD - 26;
		FlatButton send = FlatButton.builder(Component.literal(Lang.t("Wyślij screena")), button -> {
			//? if <26.2 {
			this.minecraft.setScreen(new ShotPickScreen(this.host()));
			//?} else {
			/*this.minecraft.gui.setScreen(new ShotPickScreen(this.host()));
			*///?}
		}).dimensions(this.split > 0 ? 8 : this.leftX + 8, this.split > 0 ? this.height - 25 : bottom, this.split > 0 ? this.split - 16 : this.leftW - 16, this.split > 0 ? 17 : 20).style(FlatButton.Style.PRIMARY).build();
		send.active = this.party().inParty() && !this.shots().uploading();
		this.addRenderableWidget(send);
		PartyShots.Shot shot = this.selectedShot();
		if (shot == null) {
			return;
		}

		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		int half = (content - 4) / 2;
		FlatButton open = FlatButton.builder(Component.literal(Lang.t("Otwórz")), button -> this.openShot(shot))
			.dimensions(inner, bottom, half, 20).style(FlatButton.Style.PRIMARY).build();
		open.active = this.shots().status(shot.file()) == PartyShots.Status.READY;
		this.addRenderableWidget(open);
		boolean forAll = this.shots().canDelete(shot);
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t(forAll ? "Usuń" : "Ukryj u siebie")), button -> {
			this.shots().remove(shot);
			selectedShot = null;
			this.rebuildWidgets();
		}).dimensions(inner + half + 4, bottom, content - half - 4, 20)
			.tooltip(tip(forAll ? "Usuwa screena u całego party" : "Usunąć u wszystkich może autor screena i leader; ten przycisk chowa go tylko u ciebie")).build());
	}

	private void openShot(PartyShots.Shot shot) {
		if (this.shots().status(shot.file()) == PartyShots.Status.READY) {
			//? if <26.2 {
			this.minecraft.setScreen(new ShotViewScreen(this.host(), shot));
			//?} else {
			/*this.minecraft.gui.setScreen(new ShotViewScreen(this.host(), shot));
			*///?}
		}
	}

	private int shotRows() {
		return Math.max(1, (this.height - Ui.PAD - 44 - this.listTop) / SHOT_ROW);
	}

	private void renderShots(GuiGraphics context, int mouseX, int mouseY) {
		List<PartyShots.Shot> list = this.shots().all();
		context.drawString(this.font, Lang.t("Screeny party") + " (" + list.size() + ")", this.leftX + 8, this.top + 8, this.split > 0 ? Theme.TEXT_3 : Theme.TEXT, false);
		if (list.isEmpty()) {
			this.empty(context, Draw.Icon.IMAGE, "Brak screenów", this.party().inParty() ? "Nikt jeszcze nie wysłał screena." : "Dołącz do party, żeby wysyłać screeny.");
		}

		this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, list.size() - this.shotRows())));
		PartyShots.Shot current = this.selectedShot();
		long now = System.currentTimeMillis();
		for (int i = 0; i < this.shotRows() && i + this.scroll < list.size(); i++) {
			PartyShots.Shot shot = list.get(i + this.scroll);
			int rx = this.leftX + 6;
			int ry = this.listTop + i * SHOT_ROW;
			int rw = this.leftW - 12;
			boolean hover = Ui.inside(mouseX, mouseY, rx, ry, rw, SHOT_ROW - 2);
			this.rowBack(context, rx, ry, rw, SHOT_ROW - 2, shot == current, shot == current ? Theme.SURFACE_3 : hover ? Theme.SURFACE_2 : Theme.SURFACE);
			Draw.icon(context, Draw.Icon.IMAGE, rx + 6, ry + 6, Theme.TEXT_3);
			context.drawString(this.font, Ui.ellipsis(this.font, shot.from(), rw - 70), rx + 20, ry + 6, NoteFormat.NAME, false);
			String when = ago(now - shot.time());
			context.drawString(this.font, when, rx + rw - 6 - this.font.width(when), ry + 6, Theme.TEXT_3, false);
		}

		String state = this.shots().uploadState();
		if (!state.isEmpty()) {
			this.wrapped(context, state, this.leftX + 8, this.height - Ui.PAD - 48, this.leftW - 16, this.shots().uploading() ? Theme.TEXT_2 : Theme.DANGER);
		}

		this.renderShotRight(context, current);
	}

	private void renderShotRight(GuiGraphics context, PartyShots.Shot shot) {
		int inner = this.rightX + 8;
		int content = this.rightW - 16;
		if (shot == null) {
			this.heading(context, Lang.t("Podgląd"), Theme.TEXT);
			return;
		}

		this.heading(context, Lang.t("od ") + shot.from(), NoteFormat.NAME);
		int boxTop = this.pageTop + 22;
		int boxH = this.height - Ui.PAD - 32 - boxTop;
		PartyShots.Status status = this.shots().status(shot.file());
		if (status == PartyShots.Status.NONE) {
			this.shots().load(shot.file());
		}

		Ui.inset(context, inner, boxTop, content, boxH);
		PartyShots.Image image = this.shots().image(shot.file());
		if (status == PartyShots.Status.READY && image != null) {
			float scale = Math.min((float) (content - 4) / image.width(), (float) (boxH - 4) / image.height());
			int w = Math.round(image.width() * scale);
			int h = Math.round(image.height() * scale);
			context.pose().pushMatrix();
			context.pose().translate(inner + (content - w) / 2.0F, boxTop + (boxH - h) / 2.0F);
			context.pose().scale(scale, scale);
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, image.texture(), 0, 0, 0.0F, 0.0F, image.width(), image.height(), image.width(), image.height());
			context.pose().popMatrix();
		} else {
			String text = Lang.t(status == PartyShots.Status.FAILED ? "Nie udało się pobrać screena." : "Pobieranie...");
			context.drawString(this.font, text, inner + (content - this.font.width(text)) / 2, boxTop + boxH / 2 - 4, status == PartyShots.Status.FAILED ? Theme.DANGER : Theme.TEXT_3, false);
		}
	}

	private boolean clickShots(MouseButtonEvent click) {
		List<PartyShots.Shot> list = this.shots().all();
		for (int i = 0; i < this.shotRows() && i + this.scroll < list.size(); i++) {
			if (Ui.inside(click.x(), click.y(), this.leftX + 6, this.listTop + i * SHOT_ROW, this.leftW - 12, SHOT_ROW - 2)) {
				PartyShots.Shot shot = list.get(i + this.scroll);
				selectedShot = shot.file();
				if (this.shots().status(shot.file()) == PartyShots.Status.FAILED) {
					this.shots().load(shot.file());
				}

				Ui.click();
				this.rebuildWidgets();
				return true;
			}
		}

		PartyShots.Shot shot = this.selectedShot();
		int boxTop = this.pageTop + 22;
		if (shot != null && Ui.inside(click.x(), click.y(), this.rightX + 8, boxTop, this.rightW - 16, this.height - Ui.PAD - 32 - boxTop)) {
			this.openShot(shot);
			return true;
		}

		return false;
	}

	// ---------- wspólne ----------

	/** "teraz", "5 min", "3 h", "2 d". */
	static String ago(long ms) {
		long minutes = ms / 60_000L;
		if (minutes < 1) {
			return Lang.t("teraz");
		}

		if (minutes < 60) {
			return minutes + " min";
		}

		return minutes < 60 * 24 ? minutes / 60 + " h" : minutes / (60 * 24) + " d";
	}

	private void wrapped(GuiGraphics context, String text, int x, int y, int width, int color) {
		// Nic poniżej dolnej krawędzi panelu (przy dużej skali GUI i niskim oknie tekst by z niego wyłaził).
		int limit = this.height - Ui.PAD - 4;
		for (FormattedCharSequence line : this.font.split(Component.literal(text), width)) {
			if (y + 9 > limit) {
				break;
			}

			context.drawString(this.font, line, x, y, color, false);
			y += 9;
		}
	}

	@Override
	public void tick() {
		// Przy edycji notatki okno się nie przebudowuje (zgubiłby się kursor); zmiany z party pokażą się po zapisaniu.
		if ((this.party().version() != this.seenVersion || this.party().friends().version() != this.seenFriends) && this.editingId == null) {
			Ui.keepTyping(this, this::rebuildWidgets);
		}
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
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
		super.extractBackground(context);
	*///?}
		if (this.split > 0) {
			return;
		}

		int h = this.height - this.top - Ui.PAD;
		Ui.panel(context, this.leftX, this.top, this.leftW, h);
		Ui.panel(context, this.rightX, this.top, this.rightW, h);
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
		Minecraft client = Minecraft.getInstance();
		this.choseRow = false;
		if (this.split > 0 && !this.friendsPage()) {
			Slab.drawTabs(context, this.font, tabNames(), this.split, 14, this.tab(), mouseX, mouseY);
		}

		if (this.friendField != null && this.tab() == 3) {
			this.fieldBox(context, this.friendField);
		}

		if (this.inviteField != null && this.tab() == 0) {
			this.fieldBox(context, this.inviteField);
		}

		if (client.player == null) {
			context.drawString(this.font, Lang.t(this.friendsPage() ? "Wejdź na serwer albo do świata, żeby zobaczyć znajomych." : "Wejdź na serwer albo do świata, żeby używać party."), this.leftX + 8, this.top + 8, Theme.TEXT_3, false);
		} else switch (this.tab()) {
			case 1 -> this.renderNotes(context, mouseX, mouseY);
			case 2 -> this.renderShots(context, mouseX, mouseY);
			case 3 -> this.renderFriends(context, client, mouseX, mouseY);
			default -> this.renderMembers(context, client, mouseX, mouseY);
		}

		if (this.split > 0 && !this.choseRow) {
			((KerfMenu) this.parent).childTab(-1, 0);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
		if (this.tab() < this.tabButtons.size()) {
			FlatButton selected = this.tabButtons.get(this.tab());
			this.tabIndicator.render(context, selected.getX(), selected.getWidth(), selected.getY() + selected.getHeight() + 2);
		}

		float t = this.tabFade.value();
		if (t < 1.0F) {
			int h = this.height - this.top - Ui.PAD;
			int veil = Theme.alpha(Theme.GLASS_STRONG, Math.round((Theme.GLASS_STRONG >>> 24) * (1.0F - t)));
			Draw.roundExact(context, this.leftX + 1, this.top + 1, this.leftW - 2, h - 2, Ui.PANEL_R - 1, veil);
			Draw.roundExact(context, this.rightX + 1, this.top + 1, this.rightW - 2, h - 2, Ui.PANEL_R - 1, veil);
		}

		if (this.menu != null) {
			this.menu.render(context, this.font, mouseX, mouseY);
		}
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (this.menu != null) {
			this.menu = null;
			return true;
		}

		// Enter w polu wiadomości wysyła ją, w polu nicku dodaje znajomego.
		if (this.tab() == 3 && (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER)) {
			if (this.messageField != null && this.getFocused() == this.messageField) {
				this.sendMessage();
				return true;
			}

			if (this.friendField != null && this.getFocused() == this.friendField && !this.friendName.isBlank() && this.party().friends().connected()) {
				this.party().friends().add(this.friendName.strip());
				this.friendName = "";
				this.rebuildWidgets();
				return true;
			}
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.menu != null) {
			// Pierwszy klik należy do menu: wybiera pozycję albo tylko je zamyka.
			this.menu.click(click.x(), click.y());
			this.menu = null;
			return true;
		}

		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		int over = this.split > 0 && !this.friendsPage() ? Slab.tabAt(this.font, tabNames(), this.split, 14, click.x(), click.y()) : -1;
		if (over >= 0) {
			Ui.click();
			this.switchTab(over);
			return true;
		}

		if (Minecraft.getInstance().player == null) {
			return false;
		}

		return switch (this.tab()) {
			case 1 -> this.clickNotes(click);
			case 2 -> this.clickShots(click);
			case 3 -> this.clickFriends(click);
			default -> this.clickMembers(click);
		};
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.editor != null && this.editor.isMouseOver(mouseX, mouseY)) {
			return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
		}

		if (this.tab() == 1 && mouseX >= this.rightX) {
			this.bodyScroll -= (int) Math.signum(verticalAmount) * 10;
		} else if (this.tab() == 3 && mouseX >= this.rightX) {
			this.msgScroll += (int) Math.signum(verticalAmount) * 18;
		} else {
			this.scroll -= (int) Math.signum(verticalAmount);
		}

		return true;
	}

	@Override
	public void removed() {
		this.party().friends().openChat = null;
		super.removed();
	}

	@Override
	public void onClose() {
		// Osadzony w menu (strona okna SettingsScreen) zamyka tylko stronę, inaczej wraca do poprzedniego ekranu.
		Ui.back(this, this.parent);
	}
}
