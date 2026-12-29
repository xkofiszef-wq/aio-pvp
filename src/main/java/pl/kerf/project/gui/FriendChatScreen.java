package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
//? if <26.1.2 {
import net.minecraft.client.gui.components.PlayerFaceRenderer;
//?} else {
/*import net.minecraft.client.gui.components.PlayerFaceExtractor;
*///?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.ScrollArea;
import pl.kerf.libs.gui.Size;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.gui.Text;
import pl.kerf.project.Lang;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.FriendsClient;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.PartyShots;

/**
 * Duże okno rozmowy ze znajomym (jak komunikator): nagłówek z głową i statusem, historia z suwakiem, który można przeciągać,
 * i pole wiadomości na dole. Otwiera się po kliknięciu znajomego na liście.
 */
public class FriendChatScreen extends Screen implements MenuScale.Scaled {
	private static final int ONLINE_GREEN = 0xFF4CAF50;
	private final Screen parent;
	private final String uuid;
	private EditBox field;
	private String text = "";
	private int panelX;
	private int panelW;
	private int top;
	private int panelH;
	private final SlabFrame frame = new SlabFrame();
	private int histTop;
	private int histBottom;
	/** Przewinięcie liczone od najnowszej wiadomości (0 = dół). */
	private final ScrollArea scroll = new ScrollArea(true);
	private int seenVersion = -1;
	private final List<int[]> shotHits = new ArrayList<>();
	private final List<String> shotHitFiles = new ArrayList<>();

	public FriendChatScreen(Screen parent, String uuid) {
		super(Component.literal(Lang.t("Rozmowa")));
		this.parent = parent;
		this.uuid = uuid;
	}

	private FriendsClient friends() {
		return Modules.PARTY.friends();
	}

	private FriendsClient.Entry entry() {
		return this.friends().friends().stream().filter(e -> e.uuid().equals(this.uuid)).findFirst().orElse(null);
	}

	@Override
	protected void init() {
		this.panelW = Size.atLeast(Math.min(this.width - 12, 460), 0);
		this.panelX = (this.width - this.panelW) / 2;
		this.frame.layout(this, false, 460, 340);
		this.top = Theme.slab ? this.frame.y : Ui.PAD;
		this.panelH = Theme.slab ? this.frame.h : this.height - 2 * Ui.PAD;
		this.friends().openChat = this.uuid;
		this.friends().markRead(this.uuid);
		FriendsClient.Entry e = this.entry();
		boolean online = e != null && e.online();
		FlatButton close = FlatButton.builder(Component.literal(Lang.t("Zamknij")), button -> this.onClose()).dimensions(0, 0, 56, 16).build();
		if (!Theme.slab) {
			this.addRenderableWidget(close);
		}

		boolean canInvite = online && Modules.PARTY.on() && Minecraft.getInstance().player != null && Modules.PARTY.canInvite(Minecraft.getInstance());
		FlatButton invite = FlatButton.builder(Component.literal(Lang.t("Zaproś do party")), button -> {
			Modules.PARTY.invite(e.name());
			this.rebuildWidgets();
		}).dimensions(0, 0, 84, 16).build();
		invite.active = canInvite;
		this.addRenderableWidget(invite);

		this.field = Fields.plain(this.font, "Wiadomość", online ? "Napisz wiadomość..." : "Znajomy jest offline", 200);
		this.field.setValue(this.text);
		this.field.setResponder(value -> this.text = value);
		this.field.active = online;
		this.addRenderableWidget(this.field);
		this.setFocused(this.field);
		FlatButton shot = FlatButton.builder(Component.literal(Lang.t("Screen")), button -> {
			//? if <26.2 {
			this.minecraft.setScreen(new ShotPickScreen(this, this.uuid));
			//?} else {
			/*this.minecraft.gui.setScreen(new ShotPickScreen(this, this.uuid));
			*///?}
		}).dimensions(0, 0, 64, 18).build();
		shot.active = online && !Modules.PARTY.shots.uploading();
		this.addRenderableWidget(shot);
		FlatButton send = FlatButton.builder(Component.literal(Lang.t("Wyślij")), button -> this.send()).dimensions(0, 0, 64, 18).style(FlatButton.Style.PRIMARY).build();
		send.active = online;
		this.addRenderableWidget(send);

		// Drzewo układu: nagłówek (przyciski przy prawej krawędzi), historia (reszta miejsca), rząd wpisywania.
		Node root = Stack.column(0,
			Stack.row(4, Leaf.widget(invite).w(84).h(16).margin(new Insets(0, 10, 0, 0)), (Theme.slab ? Leaf.spacer() : Leaf.widget(close)).w(Theme.slab ? 18 : 56).h(16).margin(new Insets(0, 10, 0, 0))).justify(Align.END).h(36),
			Leaf.of(r -> {
				this.histTop = r.y();
				this.histBottom = r.y() + r.h();
			}).min(0, 24).margin(new Insets(0, 6, 0, 8)),
			Stack.row(4,
				Fields.inFrame(this.field),
				Leaf.widget(shot).w(64), Leaf.widget(send).w(64)).h(18)
		).padding(new Insets(10, 0, 10, 10));
		root.layout(this.panelX, this.top, this.panelW, this.panelH);
		this.seenVersion = this.friends().version();
	}

	/** Węzeł, który ustawia prostokąt widżetu (rozmiar z drzewa, nie z konstruktora). */
	private void send() {
		FriendsClient.Entry e = this.entry();
		if (!this.text.isBlank() && e != null && e.online()) {
			this.friends().message(this.uuid, this.text.strip());
			this.text = "";
			this.scroll.jumpToAnchor();
			this.rebuildWidgets();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.friends().version() != this.seenVersion) {
			this.friends().markRead(this.uuid);
			Ui.keepTyping(this, this::rebuildWidgets);
		}
	}

	private void head(GuiGraphics context, Minecraft client, FriendsClient.Entry e, int x, int y, int size) {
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
		if (!Theme.slab) {
			Ui.panel(context, this.panelX, Ui.PAD, this.panelW, this.height - 2 * Ui.PAD);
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
		Minecraft client = Minecraft.getInstance();
		this.frame.draw(context, this.font, "", mouseX, mouseY);
		int inner = this.panelX + 10;
		int content = this.panelW - 20;
		FriendsClient.Entry e = this.entry();
		if (e == null) {
			context.drawString(this.font, Lang.t("Ten znajomy nie jest już na liście."), inner, this.top + 14, Theme.TEXT_3, false);
		} else {
			int status = Theme.slab ? e.online() ? Theme.SUCCESS : Theme.TEXT_3 : e.online() ? ONLINE_GREEN : Theme.TEXT_4;
			if (!Theme.slab) {
				context.fill(inner, Ui.PAD + 8, inner + 26, Ui.PAD + 34, status);
			}

			this.head(context, client, e, inner + 1, this.top + 9, 24);
			context.drawString(this.font, Ui.ellipsis(this.font, e.name(), content - 190), inner + 34, this.top + 11, Theme.TEXT, false);
			context.drawString(this.font, Lang.t(e.online() ? "Online" : "Offline"), inner + 34, this.top + 23, status, false);
		}

		context.fill(inner, this.top + 40, inner + content, this.top + 41, Theme.DIVIDER);
		if (this.field != null) {
			Ui.field(context, this.field.getX() - 6, this.field.getY() - 5, this.field.getWidth() + 12, 18, this.getFocused() == this.field, false);
		}

		this.renderHistory(context, inner, content, mouseX, mouseY);
		String upload = Modules.PARTY.shots.uploadState();
		if (!upload.isEmpty()) {
			context.drawString(this.font, Ui.ellipsis(this.font, upload, content), inner, this.histBottom + 1, Theme.TEXT_3, false);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
	}

	private void renderHistory(GuiGraphics context, int inner, int content, int mouseX, int mouseY) {
		var chat = List.copyOf(this.friends().chat(this.uuid));
		int viewW = content - ScrollArea.BAR_W - 6;
		Ui.inset(context, inner, this.histTop, content, this.histBottom - this.histTop);
		int maxText = Math.max(60, viewW * 7 / 10);
		int total = 4;
		List<List<FormattedCharSequence>> wrapped = new ArrayList<>();
		for (var entry : chat) {
			List<FormattedCharSequence> lines = entry.shot() ? List.of() : Text.wrap(this.font, entry.text(), maxText);
			wrapped.add(lines);
			total += (entry.shot() ? 30 : lines.size() * 9 + 8) + 4;
		}

		int view = this.histBottom - this.histTop;
		this.scroll.layout(inner, this.histTop, content, view, total);
		this.shotHits.clear();
		this.shotHitFiles.clear();
		if (chat.isEmpty()) {
			context.drawString(this.font, Lang.t("Brak wiadomości. Napisz pierwszy."), inner + 8, this.histTop + 8, Theme.TEXT_4, false);
		}

		this.scroll.begin(context);
		int y = this.scroll.contentTop() + total - 4;
		for (int i = chat.size() - 1; i >= 0; i--) {
			var entry = chat.get(i);
			var lines = wrapped.get(i);
			int h = entry.shot() ? 30 : lines.size() * 9 + 8;
			y -= h + 4;
			if (y + h < this.histTop) {
				break;
			}

			if (y > this.histBottom) {
				continue;
			}

			int w = entry.shot() ? 110 : Math.min(maxText + 12, Text.widest(this.font, lines) + 12);
			int x = entry.mine() ? inner + viewW - w - 2 : inner + 6;
			Draw.roundExact(context, x, y, w, h, 4, entry.mine() ? Theme.ACCENT : Theme.slab ? Theme.CTL : Theme.SURFACE_3);
			int textColor = entry.mine() ? Theme.slab ? Theme.ON_ACCENT : 0xFF0C1020 : Theme.TEXT;
			if (entry.shot()) {
				var status = Modules.PARTY.shots.status(entry.text());
				String label = Lang.t(status == PartyShots.Status.READY ? "Otwórz screena" : status == PartyShots.Status.LOADING ? "Pobieranie..." : entry.mine() ? "Wysłany screen" : "Pobierz screena");
				context.drawString(this.font, Ui.ellipsis(this.font, label, w - 12), x + 6, y + 11, textColor, false);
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

		this.scroll.end(context);
		this.scroll.bar(context, mouseX, mouseY);
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if ((event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) && this.field != null && this.getFocused() == this.field) {
			this.send();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.frame.click(this, click.x(), click.y()) || super.mouseClicked(click, doubled)) {
			return true;
		}

		if (this.scroll.mouseClicked(click.x(), click.y())) {
			return true;
		}

		for (int i = 0; i < this.shotHits.size(); i++) {
			int[] r = this.shotHits.get(i);
			if (Ui.inside(click.x(), click.y(), r[0], r[1], r[2], r[3]) && click.y() >= this.histTop && click.y() <= this.histBottom) {
				String file = this.shotHitFiles.get(i);
				if (Modules.PARTY.shots.status(file) == PartyShots.Status.READY) {
					//? if <26.2 {
					this.minecraft.setScreen(new ShotViewScreen(this, new PartyShots.Shot(this.entry() == null ? this.uuid : this.entry().name(), file, System.currentTimeMillis())));
					//?} else {
					/*this.minecraft.gui.setScreen(new ShotViewScreen(this, new PartyShots.Shot(this.entry() == null ? this.uuid : this.entry().name(), file, System.currentTimeMillis())));
					*///?}
				} else {
					Modules.PARTY.shots.load(file);
				}

				Ui.click();
				return true;
			}
		}

		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.scroll.mouseDragged(click.y())) {
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		this.scroll.mouseReleased();
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll.mouseScrolled(verticalAmount);
		return true;
	}

	@Override
	public void removed() {
		this.friends().openChat = null;
		super.removed();
	}

	@Override
	public void onClose() {
		//? if <26.2 {
		this.minecraft.setScreen(this.parent);
		//?} else {
		/*this.minecraft.gui.setScreen(this.parent);
		*///?}
	}
}
