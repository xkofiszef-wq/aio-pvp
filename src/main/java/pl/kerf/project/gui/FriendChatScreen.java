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
import pl.kerf.project.Lang;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.FlatButton;
import pl.kerf.project.gui.theme.Theme;
import pl.kerf.project.module.FriendsClient;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.PartyShots;

/**
 * Duże okno rozmowy ze znajomym (jak komunikator): nagłówek z głową i statusem, historia z suwakiem, który można przeciągać,
 * i pole wiadomości na dole. Otwiera się po kliknięciu znajomego na liście.
 */
public class FriendChatScreen extends Screen implements MenuScale.Scaled {
	private static final int ONLINE_GREEN = 0xFF4CAF50;
	private static final int BAR_W = 5;
	private final Screen parent;
	private final String uuid;
	private EditBox field;
	private String text = "";
	private int panelX;
	private int panelW;
	private int histTop;
	private int histBottom;
	/** Przewinięcie w pikselach od najnowszej wiadomości (0 = dół). */
	private int scroll;
	private int maxScroll;
	private boolean draggingBar;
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
		this.panelW = Math.min(this.width - 12, 460);
		this.panelX = (this.width - this.panelW) / 2;
		int inner = this.panelX + 10;
		int content = this.panelW - 20;
		this.friends().openChat = this.uuid;
		this.friends().markRead(this.uuid);
		FriendsClient.Entry e = this.entry();
		boolean online = e != null && e.online();
		int headerH = 36;
		this.histTop = Ui.PAD + headerH + 6;
		int inputY = this.height - Ui.PAD - 10 - 18;
		this.histBottom = Math.max(this.histTop + 24, inputY - 8);
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Zamknij")), button -> this.onClose())
			.dimensions(inner + content - 56, Ui.PAD + 10, 56, 16).build());
		boolean canInvite = online && Modules.PARTY.on() && Minecraft.getInstance().player != null && Modules.PARTY.canInvite(Minecraft.getInstance());
		FlatButton invite = FlatButton.builder(Component.literal(Lang.t("Zaproś do party")), button -> {
			Modules.PARTY.invite(e.name());
			this.rebuildWidgets();
		}).dimensions(inner + content - 56 - 4 - 84, Ui.PAD + 10, 84, 16).build();
		invite.active = canInvite;
		this.addRenderableWidget(invite);

		int shotW = 64;
		int sendW = 64;
		this.field = new EditBox(this.font, inner + 6, inputY + 5, content - shotW - sendW - 8 - 12, 10, Component.literal(Lang.t("Wiadomość")));
		this.field.setBordered(false);
		this.field.setMaxLength(200);
		this.field.setValue(this.text);
		this.field.setHint(Component.literal(Lang.t(online ? "Napisz wiadomość..." : "Znajomy jest offline")).withColor(Theme.TEXT_4 & 0xFFFFFF));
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
		}).dimensions(inner + content - shotW - sendW - 4, inputY, shotW, 18).build();
		shot.active = online && !Modules.PARTY.shots.uploading();
		this.addRenderableWidget(shot);
		FlatButton send = FlatButton.builder(Component.literal(Lang.t("Wyślij")), button -> this.send()).dimensions(inner + content - sendW, inputY, sendW, 18).style(FlatButton.Style.PRIMARY).build();
		send.active = online;
		this.addRenderableWidget(send);
		this.seenVersion = this.friends().version();
	}

	private void send() {
		FriendsClient.Entry e = this.entry();
		if (!this.text.isBlank() && e != null && e.online()) {
			this.friends().message(this.uuid, this.text.strip());
			this.text = "";
			this.scroll = 0;
			this.rebuildWidgets();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.friends().version() != this.seenVersion) {
			this.friends().markRead(this.uuid);
			this.rebuildWidgets();
		}
	}

	private void head(GuiGraphics context, Minecraft client, FriendsClient.Entry e, int x, int y, int size) {
		PlayerInfo info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(e.name());
		var skin = info != null ? info.getSkin() : net.minecraft.client.resources.DefaultPlayerSkin.get(java.util.UUID.fromString(e.uuid().replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5")));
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
	//?} else {
	/*public void extractBackground(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		super.extractBackground(context, mouseX, mouseY, deltaTicks);
	*///?}
		Ui.panel(context, this.panelX, Ui.PAD, this.panelW, this.height - 2 * Ui.PAD);
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?}
		Minecraft client = Minecraft.getInstance();
		int inner = this.panelX + 10;
		int content = this.panelW - 20;
		FriendsClient.Entry e = this.entry();
		if (e == null) {
			context.drawString(this.font, Lang.t("Ten znajomy nie jest już na liście."), inner, Ui.PAD + 14, Theme.TEXT_3, false);
		} else {
			int status = e.online() ? ONLINE_GREEN : Theme.TEXT_4;
			context.fill(inner, Ui.PAD + 8, inner + 26, Ui.PAD + 34, status);
			this.head(context, client, e, inner + 1, Ui.PAD + 9, 24);
			context.drawString(this.font, Ui.ellipsis(this.font, e.name(), content - 190), inner + 34, Ui.PAD + 11, Theme.TEXT, false);
			context.drawString(this.font, Lang.t(e.online() ? "Online" : "Offline"), inner + 34, Ui.PAD + 23, status, false);
		}

		context.fill(inner, Ui.PAD + 40, inner + content, Ui.PAD + 41, Theme.DIVIDER);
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
		//?} else {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?}
	}

	private void renderHistory(GuiGraphics context, int inner, int content, int mouseX, int mouseY) {
		var chat = List.copyOf(this.friends().chat(this.uuid));
		int viewW = content - BAR_W - 6;
		Ui.inset(context, inner, this.histTop, content, this.histBottom - this.histTop);
		int maxText = Math.max(60, viewW * 7 / 10);
		int total = 4;
		List<List<FormattedCharSequence>> wrapped = new ArrayList<>();
		for (var entry : chat) {
			List<FormattedCharSequence> lines = entry.shot() ? List.of() : this.font.split(Component.literal(entry.text()), maxText);
			wrapped.add(lines);
			total += (entry.shot() ? 30 : lines.size() * 9 + 8) + 4;
		}

		int view = this.histBottom - this.histTop;
		this.maxScroll = Math.max(0, total - view);
		this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll));
		this.shotHits.clear();
		this.shotHitFiles.clear();
		if (chat.isEmpty()) {
			context.drawString(this.font, Lang.t("Brak wiadomości. Napisz pierwszy."), inner + 8, this.histTop + 8, Theme.TEXT_4, false);
		}

		context.enableScissor(inner + 1, this.histTop + 1, inner + content - 1, this.histBottom - 1);
		int y = this.histBottom - 4 + this.scroll;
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

			int w = entry.shot() ? 110 : Math.min(maxText + 12, lines.stream().mapToInt(this.font::width).max().orElse(0) + 12);
			int x = entry.mine() ? inner + viewW - w - 2 : inner + 6;
			Draw.roundExact(context, x, y, w, h, 4, entry.mine() ? Theme.ACCENT : Theme.SURFACE_3);
			int textColor = entry.mine() ? 0xFF0C1020 : Theme.TEXT;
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

		context.disableScissor();
		if (this.maxScroll > 0) {
			int bx = inner + content - BAR_W - 3;
			int by = this.histTop + 3;
			int bh = view - 6;
			context.fill(bx, by, bx + BAR_W, by + bh, Theme.SURFACE_2);
			int thumb = Math.max(16, bh * view / total);
			int ty = by + Math.round((float) (this.maxScroll - this.scroll) / this.maxScroll * (bh - thumb));
			boolean hot = this.draggingBar || Ui.inside(mouseX, mouseY, bx - 2, by, BAR_W + 4, bh);
			context.fill(bx, ty, bx + BAR_W, ty + thumb, hot ? Theme.TEXT_3 : Theme.TEXT_4);
		}
	}

	/** Ustawia przewinięcie według położenia myszy na suwaku (góra suwaka = najstarsze wiadomości). */
	private void dragBar(double mouseY) {
		int view = this.histBottom - this.histTop;
		int bh = view - 6;
		int thumb = Math.max(16, bh * view / Math.max(1, this.maxScroll + view));
		double ratio = (mouseY - (this.histTop + 3) - thumb / 2.0) / Math.max(1, bh - thumb);
		this.scroll = (int) Math.round((1.0 - Math.max(0.0, Math.min(1.0, ratio))) * this.maxScroll);
	}

	private boolean onBar(double x, double y) {
		int inner = this.panelX + 10;
		int content = this.panelW - 20;
		return this.maxScroll > 0 && Ui.inside(x, y, inner + content - BAR_W - 6, this.histTop, BAR_W + 6, this.histBottom - this.histTop);
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if ((event.key() == 257 || event.key() == 335) && this.field != null && this.getFocused() == this.field) {
			this.send();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (super.mouseClicked(click, doubled)) {
			return true;
		}

		if (this.onBar(click.x(), click.y())) {
			this.draggingBar = true;
			this.dragBar(click.y());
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
		if (this.draggingBar) {
			this.dragBar(click.y());
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		this.draggingBar = false;
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll += (int) Math.signum(verticalAmount) * 18;
		this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll));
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
