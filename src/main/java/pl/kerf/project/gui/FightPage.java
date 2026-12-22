package pl.kerf.project.gui;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.Lang;
import pl.kerf.project.module.FightTracker;

/**
 * Fight Report in the look of the new menu: the fights of the session on the list slab, the chosen one on the page slab.
 * It is a page of the menu or, after /fightreport, a window of its own made of the same two slabs. The classic menu has {@link FightReportScreen}.
 */
public final class FightPage extends Screen implements MenuScale.Scaled, KerfMenu.SlabPage {
	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
	private static final int HEAD = 34;
	private static final int DUEL = 42;
	private static final int ROW = 18;
	private static final int NOTE = 10;

	private final Screen parent;
	private final List<FightTracker.Report> history = List.copyOf(FightTracker.history());
	private FightTracker.Report report;
	private List<FightReportScreen.Row> rows;
	private long openedAt;
	/** The two slabs together; in the menu they are the whole child screen. */
	private int x;
	private int y;
	private int w;
	private int h;
	private int split;
	private boolean window;
	private int listScroll;
	private final Anim scroll = new Anim(0.0F, 18.0F);
	private double scrollTarget;

	private FightPage(Screen parent) {
		super(Component.literal(Lang.t("Fight Report")));
		this.parent = parent;
		this.show(FightTracker.last());
	}

	/** The report in the look of the menu that is in use; call only when there was a fight. */
	public static Screen open(Screen parent) {
		return Theme.slab ? new FightPage(parent) : new FightReportScreen(parent, FightTracker.last());
	}

	private void show(FightTracker.Report report) {
		this.report = report;
		this.rows = FightReportScreen.rows(report);
		this.openedAt = System.currentTimeMillis();
		this.scrollTarget = 0.0;
	}

	@Override
	protected void init() {
		this.split = Ui.split(this, this.parent);
		this.window = this.split == 0;
		this.w = this.window ? Math.min(this.width - 16, 500) : this.width;
		this.h = this.window ? Math.min(this.height - 12, HEAD + DUEL + 34 + this.contentH()) : this.height;
		this.x = (this.width - this.w) / 2;
		this.y = (this.height - this.h) / 2;
		if (this.window) {
			this.split = Math.min(180, this.w * 2 / 5);
		}
	}

	private int contentH() {
		int height = 0;
		for (FightReportScreen.Row row : this.rows) {
			height += ROW + (row.note() != null ? NOTE : 0);
		}

		return height;
	}

	private int pageX() {
		return this.x + Slab.pageX(this.split);
	}

	private int pageW() {
		return Math.min(420, Slab.pageW(this.w, this.split));
	}

	private int rowsTop() {
		return this.y + Slab.headY(this.split) + HEAD + DUEL;
	}

	private int rowsBottom() {
		return this.y + this.h - 10;
	}

	private int listTop() {
		return this.y + 30;
	}

	private int visible() {
		return Math.max(1, (this.y + this.h - 8 - this.listTop()) / Slab.ROW);
	}

	/** Index of the fight under the cursor or -1. */
	private int fightAt(double mx, double my) {
		int index = (int) Math.floor((my - this.listTop()) / Slab.ROW);
		return mx >= this.x + 6 && mx < this.x + this.split - 6 && index >= 0 && index < this.visible() && index + this.listScroll < this.history.size() ? index + this.listScroll : -1;
	}

	private boolean onClose(double mx, double my) {
		return this.window && Ui.inside(mx, my, this.x + this.w - 26, this.y + 10, 16, 16);
	}

	/** Progress 0..1 of one part of the opening animation. */
	private float phase(long delay, long duration) {
		float left = 1.0F - Math.max(0.0F, Math.min(1.0F, (System.currentTimeMillis() - this.openedAt - delay) / (float) duration));
		return 1.0F - left * left * left;
	}

	/** The colors of the game results are too light for a light theme, so the theme gives its own. */
	private static int color(FightTracker.Outcome outcome) {
		return outcome == FightTracker.Outcome.WIN ? Theme.SUCCESS : outcome == FightTracker.Outcome.LOSS ? Theme.DANGER : Theme.WARNING;
	}

	private void text(GuiGraphics context, String text, int x, int y, int color) {
		Draw.text(context, this.font, text, x, y, color);
	}

	private void head(GuiGraphics context, PlayerSkin skin, String name, int x, int y, int size) {
		if (skin != null) {
			//? if <26.1.2 {
			net.minecraft.client.gui.components.PlayerFaceRenderer.draw(context, skin, x, y, size);
			//?} else {
			/*net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(context, skin, x, y, size);
			*///?}
			return;
		}

		Draw.cut(context, x, y, size, size, 3, Draw.TL | Draw.BR, Theme.CTL);
		String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
		this.text(context, letter, x + (size - this.font.width(letter) + 1) / 2, y + (size - 8) / 2, Theme.TEXT);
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
		if (this.window) {
			if (Theme.depth) {
				Draw.cut(context, this.x, this.y + 3, this.w, this.h, 10, Draw.TR | Draw.BL, 0x60000000);
			}

			this.drawListSlab(context);
			Draw.cut(context, this.x + this.split, this.y, this.w - this.split, this.h, 10, Draw.TR, Theme.PAGE);
			context.fill(this.x + this.split - 2, this.y, this.x + this.split, this.y + this.h, Theme.EDGE);
		}

		this.drawFights(context, mouseX, mouseY);
		this.drawReport(context);
		if (this.window) {
			ModuleIcons.drawSized(context, ModuleIcons.texture("tool_close"), this.x + this.w - 24, this.y + 12, 12, this.onClose(mouseX, mouseY) ? Theme.TEXT : Theme.TEXT_3);
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
	}

	/** On a see-through menu the list has a hole for the chosen fight: drawn on top of the list it would look like a solid patch. */
	private void drawListSlab(GuiGraphics context) {
		int index = this.history.indexOf(this.report) - this.listScroll;
		if (Theme.PAGE >>> 24 == 255 || index < 0 || index >= this.visible()) {
			Draw.cut(context, this.x, this.y, this.split, this.h, 10, Draw.BL, Theme.LIST);
			return;
		}

		int top = this.listTop() + index * Slab.ROW;
		int bottom = top + Slab.ROW;
		context.fill(this.x, this.y, this.x + this.split, top, Theme.LIST);
		context.fill(this.x, top, this.x + 7, bottom, Theme.LIST);
		context.fill(this.x + 7, top, this.x + this.split, bottom, Theme.PAGE);
		Draw.cut(context, this.x, bottom, this.split, this.y + this.h - bottom, 10, Draw.BL, Theme.LIST);
	}

	private void drawFights(GuiGraphics context, int mouseX, int mouseY) {
		this.text(context, Lang.t("Historia") + " (" + this.history.size() + ")", this.x + 14, this.y + 14, Theme.TEXT_3);
		int over = this.fightAt(mouseX, mouseY);
		this.listScroll = Math.max(0, Math.min(this.listScroll, this.history.size() - this.visible()));
		int chosenY = -1;
		for (int i = 0; i < this.visible() && i + this.listScroll < this.history.size(); i++) {
			FightTracker.Report entry = this.history.get(i + this.listScroll);
			int ry = this.listTop() + i * Slab.ROW;
			if (entry == this.report) {
				chosenY = ry;
				if (this.window && Theme.PAGE >>> 24 == 255) {
					// The chosen fight is a part of the page.
					Draw.cut(context, this.x + 7, ry, this.split - 7, Slab.ROW, 5, Draw.TL | Draw.BL, Theme.PAGE);
				}
			} else if (i + this.listScroll == over) {
				Draw.cut(context, this.x + 8, ry + 1, this.split - 16, Slab.ROW - 2, 4, Draw.TL | Draw.BR, Theme.SURFACE);
			}

			this.head(context, entry.opponentSkin(), entry.opponent(), this.x + 14, ry + 6, 18);
			int room = this.split - 48;
			this.text(context, Draw.fit(this.font, entry.opponent(), room), this.x + 39, ry + 6, entry == this.report ? Theme.TEXT : Theme.TEXT_2);
			context.drawString(this.font, MenuFont.small(Lang.t(entry.outcome().label)), this.x + 39, ry + 17, color(entry.outcome()), false);
		}

		if (!this.window) {
			Slab.choose(this.parent, chosenY, Slab.ROW, this.listTop(), this.y + this.h);
		}
	}

	private void drawReport(GuiGraphics context) {
		int px = this.pageX();
		int pw = this.pageW();
		int py = this.y + Slab.headY(this.split);
		int seconds = this.report.ticks() / 20;
		String time = seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
		this.head(context, this.report.opponentSkin(), this.report.opponent(), px, py, 26);
		context.drawString(this.font, MenuFont.title(Lang.t(this.report.outcome().label)), px + 35, py + 2, color(this.report.outcome()), false);
		this.text(context, Draw.fit(this.font, Lang.t("z ") + this.report.opponent() + ", " + time, pw - 60), px + 35, py + 17, Theme.TEXT_3);

		// Your hits against the hits you took; the numbers count up and the bar grows from both ends.
		float count = this.phase(120, 700);
		int dy = py + HEAD + 6;
		String self = this.minecraft.player != null ? this.minecraft.player.getName().getString() : this.minecraft.getUser().getName();
		int half = pw / 2 - 40;
		String dealt = String.valueOf(Math.round(this.report.landed() * count));
		String taken = String.valueOf(Math.round(this.report.taken() * count));
		int dealtW = this.font.width(MenuFont.title(dealt));
		int takenW = this.font.width(MenuFont.title(taken));
		context.drawString(this.font, MenuFont.title(dealt), px, dy + 2, Theme.SUCCESS, false);
		this.text(context, Draw.fit(this.font, self, half), px + dealtW + 6, dy + 2, Theme.TEXT_2);
		context.drawString(this.font, MenuFont.title(taken), px + pw - takenW, dy + 2, Theme.DANGER, false);
		String rival = Draw.fit(this.font, this.report.opponent(), half);
		this.text(context, rival, px + pw - takenW - 6 - this.font.width(rival), dy + 2, Theme.TEXT_2);
		int total = this.report.landed() + this.report.taken();
		int by = dy + 18;
		context.fill(px, by, px + pw, by + 5, Theme.INSET);
		if (total > 0) {
			int ours = Math.round(pw * (float) this.report.landed() / total);
			int gap = ours > 0 && ours < pw ? 1 : 0;
			context.fill(px, by, px + Math.round((ours - gap) * count), by + 5, Theme.SUCCESS);
			context.fill(px + pw - Math.round((pw - ours - gap) * count), by, px + pw, by + 5, Theme.DANGER);
		}

		int top = this.rowsTop();
		int bottom = this.rowsBottom();
		this.scrollTarget = Math.max(0.0, Math.min(this.scrollTarget, this.contentH() - (bottom - top)));
		int ry = top - Math.round(this.scroll.to((float) this.scrollTarget));
		context.enableScissor(px - 2, top, px + pw + 6, bottom);
		for (int i = 0; i < this.rows.size(); i++) {
			FightReportScreen.Row row = this.rows.get(i);
			float p = this.phase(200 + i * 40L, 500);
			String note = row.note() == null ? null : row.note().apply(p);
			this.text(context, Lang.t(row.label()), px, ry + 5, Theme.TEXT_2);
			int right = px + pw;
			if (row.hearts()) {
				context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, HEART, right - 9, ry + 4, 9, 9);
				right -= 12;
			}

			String value = row.value().apply(p);
			this.text(context, value, right - this.font.width(value), ry + 5, Theme.TEXT);
			if (note != null) {
				Component small = MenuFont.small(note);
				context.drawString(this.font, small, px + pw - this.font.width(small), ry + 16, Theme.TEXT_3, false);
			}

			ry += ROW + (row.note() != null ? NOTE : 0);
			if (i < this.rows.size() - 1) {
				context.fill(px, ry - 1, px + pw, ry, Theme.DIVIDER);
			}
		}

		context.disableScissor();
		int content = this.contentH();
		if (content > bottom - top) {
			int track = bottom - top;
			int bar = Math.max(12, track * track / content);
			int at = top + Math.round((track - bar) * this.scroll.get() / (content - track));
			context.fill(px + pw + 4, at, px + pw + 6, at + bar, Theme.CTL_2);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.onClose(click.x(), click.y())) {
			Ui.click();
			this.onClose();
			return true;
		}

		int index = this.fightAt(click.x(), click.y());
		if (index >= 0) {
			if (this.history.get(index) != this.report) {
				Ui.click();
				this.show(this.history.get(index));
			}

			return true;
		}

		// Any other click shows the final numbers at once.
		this.openedAt = 0L;
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (mouseX < this.x + this.split) {
			this.listScroll -= (int) Math.signum(verticalAmount);
		} else {
			this.scrollTarget -= verticalAmount * 24.0;
		}

		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		this.openedAt = 0L;
		return super.keyPressed(input);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}
}
