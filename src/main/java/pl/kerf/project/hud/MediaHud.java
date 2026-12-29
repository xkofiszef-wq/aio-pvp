package pl.kerf.project.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.libs.theme.Draw;
import pl.kerf.project.media.MediaSession;
import pl.kerf.project.module.HudModule;

/**
 * What is playing now: the cover fills the left side of the card, the progress bar and the play button take their color from
 * the cover. The buttons and the bar react to clicks while a screen is open, because the cursor is free only then.
 */
public final class MediaHud extends HudModule {
	private static final int HEIGHT = 50;
	private static final int LINE = 16;
	/** Place of the progress bar in the clickable areas, after the three buttons. */
	private static final int BAR = 3;
	/** Space the three buttons of the one-line version take: tiles of 16 px, the icons stand 16 px apart. */
	private static final int BUTTONS = 48;

	public final Setting.Bool compact = this.add(new Setting.Bool("compact", "Mała wersja (jedna linia)", false));
	public final Setting.Num width = this.add(new Setting.Num("width", "Szerokość", 170, 120, 260, 10, " px"));
	public final Setting.Bool showArt = this.add(new Setting.Bool("show_art", "Okładka", true));
	public final Setting.Bool showControls = this.add(new Setting.Bool("show_controls", "Przyciski", true));
	public final Setting.Bool showTime = this.add(new Setting.Bool("show_time", "Czas utworu", true));
	public final Setting.Bool hideIdle = this.add(new Setting.Bool("hide_idle", "Ukryj, gdy nic nie gra", true));
	public final Setting.Bool backgroundEnabled = this.add(new Setting.Bool("background_enabled", "Tło", true));
	public final Setting.Color background = this.add(new Setting.Color("background", "Kolor tła", 0xD9101419, true));
	public final Setting.Bool border = this.add(new Setting.Bool("outline", "Obramowanie", false));
	public final Setting.Color borderColor = this.add(new Setting.Color("border_color", "Kolor obramowania", 0x30FFFFFF, true));
	public final Setting.Num rounding = this.add(new Setting.Num("rounding", "Zaokrąglenie rogów", 0, 0, 8, 1, " px"));
	public final Setting.Bool coverAccent = this.add(new Setting.Bool("cover_accent", "Kolor paska z okładki", true));
	public final Setting.Color accent = this.add(new Setting.Color("accent", "Kolor paska postępu", 0xFFE0506A, false));
	public final Setting.Color titleColor = this.add(new Setting.Color("title_color", "Kolor tytułu", 0xFFFFFFFF, false));
	public final Setting.Color artistColor = this.add(new Setting.Color("artist_color", "Kolor wykonawcy", 0xFFA3AAB4, false));
	public final Setting.Color buttonBackground = this.add(new Setting.Color("button_background", "Tło przycisków", 0x30FFFFFF, true));
	public final Setting.Color prevColor = this.add(new Setting.Color("prev_color", "Kolor przycisku Wstecz", 0xFFD0D0D8, false));
	public final Setting.Color playBackground = this.add(new Setting.Color("play_background", "Tło przycisku Play/Pauza", 0xFFE0506A, true));
	public final Setting.Color playColor = this.add(new Setting.Color("play_color", "Kolor ikony Play/Pauza", 0xFFFFFFFF, false));
	public final Setting.Color nextColor = this.add(new Setting.Color("next_color", "Kolor przycisku Dalej", 0xFFD0D0D8, false));

	/** Prostokąty przycisków na ekranie (do klikania przy otwartym czacie). */
	private final float[][] buttons = new float[4][4];

	public MediaHud() {
		super("media", "Media Player", "Co teraz gra (Spotify, przeglądarka...) z przyciskami. Tylko Windows.", false, 1.0F, 0.0F, 1.0F, 0.0F, -4.0F, 56.0F);
	}

	private boolean visible(boolean editing) {
		return editing || MediaSession.state().active() || !this.hideIdle.on();
	}

	/** What to show; the editor and the previews get a sample while nothing plays. */
	private static MediaSession.State shown(boolean editing) {
		MediaSession.State state = MediaSession.state();
		if (state.active()) {
			return state;
		}

		return editing ? new MediaSession.State(true, "Night Ferry", "Low Harbor", "", 92.0, 220.0, true, 0)
			: new MediaSession.State(false, Lang.t(MediaSession.supported() ? "Nic nie gra" : "Tylko Windows"), Lang.t("Włącz Spotify lub muzykę w przeglądarce"), "", 0.0, 0.0, false, 0);
	}

	private boolean buttonsShown(Minecraft client, boolean editing) {
		//? if <26.2 {
		return this.showControls.on() && !editing && client.screen != null;
		//?} else {
		/*return this.showControls.on() && !editing && client.gui.screen() != null;
		*///?}
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		if (!this.visible(editing)) {
			return 0;
		}

		if (!this.compact.on()) {
			return this.width.i();
		}

		MediaSession.State state = shown(editing);
		int text = client.font.width(state.title()) + (state.artist().isEmpty() ? 0 : 6 + client.font.width(state.artist()));
		return Math.min(this.width.i(), (this.showArt.on() ? LINE : 0) + 5 + Math.max(text, this.buttonsShown(client, editing) ? BUTTONS + 40 : 0) + 6);
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return !this.visible(editing) ? 0 : this.compact.on() ? LINE : HEIGHT;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		Font font = client.font;
		MediaSession.State state = shown(editing);
		int w = this.width(client, editing);
		int h = this.height(client, editing);
		int r = Math.min(this.rounding.i(), h / 2);
		boolean small = this.compact.on();
		if (this.backgroundEnabled.on()) {
			Draw.roundExact(context, 0, 0, w, h, r, this.background.argb());
		}

		boolean art = MediaSession.state().active() && MediaSession.hasArt();
		int left = 0;
		if (this.showArt.on()) {
			// A square cover would stick out of rounded corners, so it moves inside by as much as the curve takes.
			int inset = r == 0 ? 0 : 1 + r / 4;
			int size = h - 2 * inset;
			if (art) {
				context.pose().pushMatrix();
				context.pose().translate(inset, inset);
				context.pose().scale(size / 64.0F, size / 64.0F);
				context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, MediaSession.ART, 0, 0, 0.0F, 0.0F, 64, 64, 64, 64);
				context.pose().popMatrix();
			} else {
				context.fill(inset, inset, inset + size, inset + size, 0xFF262C33);
				noteIcon(context, h / 2, h / 2, small, 0xFF8A939E);
			}

			left = h;
		}

		int textX = left + (small || left == 0 ? 5 : 6);
		int right = w - (small ? 6 : 5);
		boolean controls = this.buttonsShown(client, editing);
		for (float[] button : this.buttons) {
			java.util.Arrays.fill(button, 0.0F);
		}

		if (small) {
			if (controls) {
				this.drawButtons(context, client, right - BUTTONS + 4, 8, state.playing());
				marquee(context, font, state.title(), textX, 4, right - BUTTONS - textX, this.titleColor.argb());
			} else {
				int titleW = Math.min(font.width(state.title()), right - textX);
				marquee(context, font, state.title(), textX, 4, titleW, this.titleColor.argb());
				int rest = right - textX - titleW - 6;
				if (rest > 20) {
					context.drawString(font, ellipsis(font, state.artist(), rest), textX + titleW + 6, 4, this.artistColor.argb(), false);
				}
			}
		} else {
			marquee(context, font, state.title(), textX, 6, right - textX, this.titleColor.argb());
			context.drawString(font, ellipsis(font, state.artist(), right - textX), textX, 17, this.artistColor.argb(), false);
			if (this.showControls.on()) {
				this.drawControls(context, client, textX + (right - textX) / 2, 26, state.playing(), art);
			}

			this.drawBar(context, font, state, textX, right, art);
		}

		if (small && state.duration() > 0.0) {
			int end = w - r;
			int start = left == 0 ? r : left;
			context.fill(start, h - 1, end, h, 0x24FFFFFF);
			context.fill(start, h - 1, start + (int) Math.round((end - start) * progress(state)), h, art && this.coverAccent.on() ? MediaSession.artColor() : this.accent.argb());
		}

		if (this.border.on()) {
			Draw.outlineExact(context, 0, 0, w, h, r, this.borderColor.argb());
		}
	}

	private static double position(MediaSession.State state) {
		return MediaSession.state().active() ? MediaSession.position() : state.position();
	}

	private static double progress(MediaSession.State state) {
		return state.duration() <= 0.0 ? 0.0 : Math.clamp(position(state) / state.duration(), 0.0, 1.0);
	}

	/** Three tiles of 16 x 14 px, 6 px apart; play has the color of the cover. The whole tile is clickable. */
	private void drawControls(GuiGraphics context, Minecraft client, int center, int y, boolean playing, boolean art) {
		for (int i = 0; i < 3; i++) {
			int x = center - 30 + i * 22;
			boolean cover = i == 1 && art && this.coverAccent.on();
			int tile = cover ? MediaSession.artColor() : i == 1 ? this.playBackground.argb() : this.buttonBackground.argb();
			Draw.roundExact(context, x, y, 16, 14, 3, tile);
			this.storeButton(i, x, y, 16, 14);
			if (this.hovered(client, i)) {
				Draw.roundExact(context, x, y, 16, 14, 3, 0x30FFFFFF);
			}

			int cx = x + 8;
			int cy = y + 7;
			if (i == 0) {
				prevIcon(context, cx, cy, this.prevColor.argb());
			} else if (i == 2) {
				nextIcon(context, cx, cy, this.nextColor.argb());
			} else {
				// The colors of covers are light, so the icon on them is dark.
				playIcon(context, cx, cy, playing, cover ? 0xFF14181D : this.playColor.argb());
			}
		}
	}

	/** Progress bar with the time played on its left and the length on its right; a click on it moves the song. */
	private void drawBar(GuiGraphics context, Font font, MediaSession.State state, int x1, int x2, boolean art) {
		float small = 0.75F;
		int y = HEIGHT - 7;
		if (this.showTime.on()) {
			String length = time(state.duration());
			int lengthW = Math.round(font.width(length) * small);
			String played = time(position(state));
			smallText(context, font, played, x1, y - 3, small, this.artistColor.argb());
			smallText(context, font, length, x2 - lengthW, y - 3, small, this.artistColor.argb());
			// As wide as the length, so that the bar does not move while the song plays.
			x1 += Math.max(lengthW, Math.round(font.width(played) * small)) + 4;
			x2 -= lengthW + 4;
		}

		if (x2 <= x1) {
			return;
		}

		context.fill(x1, y, x2, y + 2, 0x50FFFFFF);
		if (state.duration() > 0.0) {
			int filled = x1 + (int) Math.round((x2 - x1) * progress(state));
			context.fill(x1, y, filled, y + 2, art && this.coverAccent.on() ? MediaSession.artColor() : this.accent.argb());
			context.fill(filled - 1, y - 1, filled + 1, y + 3, 0xFFFFFFFF);
			this.storeButton(BAR, x1, y - 3, x2 - x1, 8);
		}
	}

	private boolean hovered(Minecraft client, int index) {
		//? if <26.2 {
		boolean cursor = client.screen != null;
		//?} else {
		/*boolean cursor = client.gui.screen() != null;
		*///?}
		return cursor && inside(this.buttons[index], client.mouseHandler.getScaledXPos(client.getWindow()), client.mouseHandler.getScaledYPos(client.getWindow()));
	}

	private static void smallText(GuiGraphics context, Font font, String text, int x, int y, float scale, int color) {
		context.pose().pushMatrix();
		context.pose().translate(x, y);
		context.pose().scale(scale, scale);
		context.drawString(font, text, 0, 0, color, false);
		context.pose().popMatrix();
	}

	/** The one-line version: previous, play or pause, next. x = left edge of the first icon, cy = middle of the icons; each one is clickable on 16 x 14 px. */
	private void drawButtons(GuiGraphics context, Minecraft client, int x, int cy, boolean playing) {
		for (int i = 0; i < 3; i++) {
			int cx = x + 3 + i * 16;
			this.storeButton(i, cx - 8, cy - 7, 16, 14);
			int color = this.hovered(client, i) ? 0xFFFFFFFF : i == 0 ? this.prevColor.argb() : i == 1 ? this.playColor.argb() : this.nextColor.argb();
			if (i == 0) {
				prevIcon(context, cx, cy, color);
			} else if (i == 2) {
				nextIcon(context, cx, cy, color);
			} else {
				playIcon(context, cx, cy, playing, color);
			}
		}
	}

	private static boolean inside(float[] b, double mx, double my) {
		return b[2] > 0 && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
	}

	private void storeButton(int index, int x, int y, int w, int h) {
		this.buttons[index] = new float[] {this.boundsX + x * this.scale, this.boundsY + y * this.scale, w * this.scale, h * this.scale};
	}

	/** Prostokąt przycisku (0 = poprzedni, 1 = odtwórz/pauza, 2 = następny, 3 = pasek postępu) na ekranie: x, y, szerokość, wysokość. */
	public float[] buttonRect(int index) {
		return this.buttons[index].clone();
	}

	/** Klik w przycisk odtwarzacza (przy otwartym czacie). Zwraca true, gdy kliknięcie zostało obsłużone. */
	public boolean click(double mx, double my) {
		if (!this.on()) {
			return false;
		}

		float[] bar = this.buttons[BAR];
		if (inside(bar, mx, my)) {
			MediaSession.seek((mx - bar[0]) / bar[2]);
			return true;
		}

		String[] commands = {"prev", "toggle", "next"};
		for (int i = 0; i < 3; i++) {
			if (inside(this.buttons[i], mx, my)) {
				MediaSession.command(commands[i]);
				return true;
			}
		}

		return false;
	}

	/** Tytuł przewijany w kółko, gdy nie mieści się w szerokości. */
	private static void marquee(GuiGraphics context, Font font, String text, int x, int y, int width, int color) {
		int textW = font.width(text);
		if (textW <= width) {
			context.drawString(font, text, x, y, color, false);
			return;
		}

		int gap = 30;
		int offset = (int) (System.currentTimeMillis() / 40L % (textW + gap));
		context.enableScissor(x, y - 1, x + width, y + 9);
		context.drawString(font, text, x - offset, y, color, false);
		context.drawString(font, text, x - offset + textW + gap, y, color, false);
		context.disableScissor();
	}

	private static String ellipsis(Font font, String text, int width) {
		if (font.width(text) <= width) {
			return text;
		}

		return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))).stripTrailing() + "...";
	}

	private static String time(double seconds) {
		int total = (int) Math.max(0.0, seconds);
		int rest = total % 60;
		return total / 60 + (rest < 10 ? ":0" : ":") + rest;
	}

	/** Trójkąt "w prawo" o połowie wysokości h, z lewym bokiem w x i środkiem w cy. */
	private static void triangleRight(GuiGraphics context, int x, int cy, int h, int color) {
		for (int i = 0; i <= h; i++) {
			context.fill(x + i, cy - (h - i), x + i + 1, cy + (h - i) + 1, color);
		}
	}

	private static void triangleLeft(GuiGraphics context, int x, int cy, int h, int color) {
		for (int i = 0; i <= h; i++) {
			context.fill(x - i, cy - (h - i), x - i + 1, cy + (h - i) + 1, color);
		}
	}

	private static void playIcon(GuiGraphics context, int cx, int cy, boolean playing, int color) {
		if (playing) {
			context.fill(cx - 3, cy - 3, cx - 1, cy + 4, color);
			context.fill(cx + 1, cy - 3, cx + 3, cy + 4, color);
		} else {
			triangleRight(context, cx - 1, cy, 3, color);
		}
	}

	private static void prevIcon(GuiGraphics context, int cx, int cy, int color) {
		context.fill(cx - 4, cy - 3, cx - 3, cy + 4, color);
		triangleLeft(context, cx + 3, cy, 3, color);
	}

	private static void nextIcon(GuiGraphics context, int cx, int cy, int color) {
		triangleRight(context, cx - 3, cy, 3, color);
		context.fill(cx + 3, cy - 3, cx + 4, cy + 4, color);
	}

	private static void noteIcon(GuiGraphics context, int cx, int cy, boolean small, int color) {
		if (small) {
			context.fill(cx, cy - 4, cx + 1, cy + 2, color);
			context.fill(cx + 1, cy - 4, cx + 3, cy - 3, color);
			context.fill(cx - 2, cy + 1, cx + 1, cy + 4, color);
			return;
		}

		context.fill(cx + 1, cy - 8, cx + 3, cy + 4, color);
		context.fill(cx + 3, cy - 8, cx + 7, cy - 6, color);
		context.fill(cx - 4, cy + 2, cx + 3, cy + 7, color);
	}
}
