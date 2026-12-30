package pl.kerf.project.hud;

//? if <26.1.2 {
import net.minecraft.client.DeltaTracker;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
//? if >=26.1.2 {
/*import net.minecraft.client.DeltaTracker;
*///?}
import pl.kerf.project.Lang;
import pl.kerf.project.gui.Ui;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Party;

/**
 * Okienko głosowania w party (jak głosowanie w CS2): "Leader chce włączyć koordynaty", przyciski Tak i Nie oraz czas.
 * Pokazuje się tylko, gdy czeka na ciebie głosowanie; w edytorze HUD widać przykład, który można przesunąć i skalować.
 * Przyciski klika się, gdy kursor jest wolny (czat, ekwipunek, menu party), albo klawiszami z Opcje -> Sterowanie.
 */
public final class PartyVoteHud extends HudModule {
	private static final int HEIGHT = 66;
	private static final int PAD = 8;
	private static final int FACE = 24;
	private static final int BUTTON_H = 16;
	private static final int GAP = 5;
	/** Czas wejścia (spadek z górą i jedno odbicie) i wyjścia okienka w milisekundach. */
	private static final long ENTER_MS = 700L;
	private static final long LEAVE_MS = 320L;

	/** Prostokąty przycisków na ekranie (Tak, Nie): x, y, szerokość, wysokość. */
	private final float[][] buttons = new float[2][4];
	private long enterAt;
	private long leaveAt;
	private boolean wasPending;
	private boolean wasRequest;
	/** Who asked and for what in the last vote, shown while the popup leaves; answer = the button that was used. */
	private String[] last;
	private Boolean answer;
	private int lastSeconds = 59;
	private float animY;

	public PartyVoteHud() {
		super("party_vote", "Party Vote", "Okienko głosowania w party (np. o koordynatach): przesuń je i zeskaluj w edytorze HUD.", true, 0.5F, 0.0F, 0.5F, 0.0F, 0.0F, 8.0F);
	}

	/** Tło okienka: własne (zaokrąglone) albo panel z gry (Vanilla GUI = oryginalna tekstura, Resourcepack GUI = z texturepacka); panel z gry skaluje się razem z elementem. */
	private void panel(GuiGraphics context, int w) {
		int style = Modules.PARTY.voteStyle.get();
		if (style == 0 && Theme.slab) {
			int cut = Modules.PARTY.voteRounding.i();
			int corners = Draw.TR | Draw.BL;
			if (Theme.depth) {
				Draw.cut(context, 0, 2, w, HEIGHT, cut, corners, Theme.alpha(0xFF000000, 0x70));
			}

			Draw.cut(context, 0, 0, w, HEIGHT, cut, corners, themed() ? Theme.alpha(Theme.PAGE, 0xF2) : Modules.PARTY.voteBackground.argb());
			return;
		}

		if (style == 0) {
			Draw.roundExact(context, 0, 0, w, HEIGHT, Modules.PARTY.voteRounding.i(), themed() ? Theme.POPUP : Modules.PARTY.voteBackground.argb());
			Draw.outlineExact(context, 0, 0, w, HEIGHT, Modules.PARTY.voteRounding.i(), Theme.BORDER_STRONG);
			return;
		}

		VanillaGui.effectPanel(context, 0, 0, w, HEIGHT, false, style == 2);
	}

	/** Przycisk Tak/Nie: własny kolorowy albo panel z gry z półprzezroczystym kolorem na wierzchu (zielony/czerwony). */
	private void button(GuiGraphics context, Font font, int x, int y, int w, int argb, String key, String label) {
		int style = Modules.PARTY.voteStyle.get();
		if (style != 0) {
			VanillaGui.effectPanel(context, x, y, w, BUTTON_H, true, style == 2);
			context.fill(x + 2, y + 2, x + w - 2, y + BUTTON_H - 2, Theme.alpha(argb, (argb >>> 24) * 0x90 / 255));
		} else if (Theme.slab) {
			Draw.raised(context, x, y, w, BUTTON_H, 3, argb);
		} else {
			Draw.roundExact(context, x, y, w, BUTTON_H, 3, argb);
		}

		// The key in a darker box, then the answer; a long name of a key (mouse button) is shortened.
		int text = Theme.alpha(0xFFFFFFFF, argb >>> 24);
		String shown = Draw.fit(font, key, w - font.width(label) - 22);
		int cap = font.width(shown) + 7;
		int left = x + (w - cap - 5 - font.width(label)) / 2;
		context.fill(left, y + 2, left + cap, y + BUTTON_H - 3, Theme.alpha(0xFF000000, (argb >>> 24) * 0x48 / 255));
		context.drawString(font, shown, left + 4, y + 4, text, false);
		context.drawString(font, label, left + cap + 5, y + 4, text, false);
	}

	/** The popup takes the colors of the menu theme until the player picks a background color. */
	private static boolean themed() {
		return Modules.PARTY.voteStyle.get() == 0 && Modules.PARTY.voteBackground.isDefault();
	}

	/** Darker button that was not chosen while the popup leaves. */
	private int faded(int argb, boolean yes) {
		return this.answer != null && this.answer != yes ? Theme.alpha(argb, 0x50) : argb;
	}

	/** Czy okienko jeszcze znika po udzielonej odpowiedzi (animacja wyjścia). */
	private boolean leaving() {
		return Modules.PARTY.voteAnimation.on() && this.leaveAt != 0L && this.last != null && System.currentTimeMillis() - this.leaveAt < LEAVE_MS;
	}

	/** Przesunięcie w pionie (px, ujemne = wyżej): wejście spada z góry, odbija się raz i staje; wyjście wjeżdża w górę. */
	private float animationOffset(long now, boolean pending) {
		float drop = HEIGHT + 20.0F;
		if (pending) {
			float t = Math.min(1.0F, (now - this.enterAt) / (float) ENTER_MS);
			if (t < 0.6F) {
				float f = t / 0.6F;
				return -drop * (1.0F - f * f);
			}

			return -(float) Math.sin((t - 0.6F) / 0.4F * Math.PI) * 9.0F;
		}

		if (this.leaveAt != 0L) {
			float t = Math.min(1.0F, (now - this.leaveAt) / (float) LEAVE_MS);
			return -drop * t * t;
		}

		return 0.0F;
	}

	/** Głosowanie czekające na ciebie albo null; w edytorze zawsze pokazujemy przykład. */
	private String[] title(Minecraft client, boolean editing) {
		Party.Vote vote = Modules.PARTY.pendingFor(client);
		if (vote != null) {
			return new String[] {vote.proposer, Lang.t(vote.permanent() ? " chce zrobić stałe party" : " chce włączyć koordynaty w party").trim()};
		}

		Party.Request request = Modules.PARTY.pendingRequest(client);
		if (request != null) {
			return new String[] {request.name(), request.via() == null ? Lang.t("chce dołączyć do party") : Lang.t("chce dołączyć do party, pyta przez: ") + request.via()};
		}

		if (editing) {
			return new String[] {"Leader", Lang.t(" chce włączyć koordynaty w party").trim()};
		}

		return this.leaving() ? this.last : null;
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		String[] title = this.title(client, editing);
		return title == null ? 0 : Math.max(190, 2 * PAD + FACE + 7 + Math.max(client.font.width(title[1]), client.font.width(title[0]) + 30));
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return this.title(client, editing) == null ? 0 : HEIGHT;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		String[] title = this.title(client, editing);
		Party.Vote vote = Modules.PARTY.pendingFor(client);
		Party.Request request = Modules.PARTY.pendingRequest(client);
		boolean pending = vote != null || request != null;
		long now = System.currentTimeMillis();
		if (pending && !this.wasPending) {
			this.enterAt = now;
			this.leaveAt = 0L;
			this.answer = null;
		}

		if (!pending && this.wasPending) {
			this.leaveAt = now;
			this.answer = this.wasRequest ? (Boolean) Modules.PARTY.requestAnswer() : Modules.PARTY.vote() == null ? null : Modules.PARTY.vote().myAnswer;
		}

		this.wasPending = pending;
		this.wasRequest = pending ? request != null : this.wasRequest;
		if (pending && title != null) {
			this.last = title;
		}

		this.animY = editing || !Modules.PARTY.voteAnimation.on() ? 0.0F : this.animationOffset(now, pending);
		this.buttons[0][2] = 0;
		this.buttons[1][2] = 0;
		if (title == null) {
			return;
		}

		Font font = client.font;
		long expires = vote != null ? vote.expires : request != null ? request.expires() : 0L;
		int seconds = !pending ? this.lastSeconds : (int) Math.max(0, (expires - System.currentTimeMillis()) / 1000L);
		if (pending) {
			this.lastSeconds = seconds;
		}

		int w = this.width(client, editing);
		context.pose().pushMatrix();
		context.pose().translate(0.0F, this.animY);
		this.panel(context, w);
		boolean themed = themed();
		int main = themed ? Theme.TEXT : 0xFFFFFFFF;
		int side = themed ? Theme.TEXT_2 : 0xFFC4C8D2;
		boolean shadow = !themed;
		this.face(context, client, title[0]);
		int tx = PAD + FACE + 7;
		String left = seconds + "s";
		context.drawString(font, title[0], tx, PAD + 3, main, shadow);
		context.drawString(font, title[1], tx, PAD + 14, side, shadow);
		context.drawString(font, left, w - PAD - font.width(left), PAD + 3, seconds <= 10 ? themed ? Theme.DANGER : 0xFFFF7070 : side, shadow);
		int by = PAD + FACE + 6;
		int bw = (w - 2 * PAD - GAP) / 2;
		int nx = w - PAD - bw;
		this.button(context, font, PAD, by, bw, this.faded(Modules.PARTY.voteYes.argb(), true), Party.yesKey.getTranslatedKeyMessage().getString(), Lang.t("Tak"));
		this.button(context, font, nx, by, bw, this.faded(Modules.PARTY.voteNo.argb(), false), Party.noKey.getTranslatedKeyMessage().getString(), Lang.t("Nie"));
		// Time left as a bar that gets shorter.
		float part = !pending ? seconds / 60.0F : Math.max(0.0F, Math.min(1.0F, (expires - now) / (float) Party.VOTE_MS));
		context.fill(PAD, HEIGHT - 8, w - PAD, HEIGHT - 6, Theme.alpha(main, 0x28));
		context.fill(PAD, HEIGHT - 8, PAD + Math.round((w - 2 * PAD) * part), HEIGHT - 6, seconds <= 10 ? Theme.DANGER : themed ? Theme.ACCENT : 0xD0FFFFFF);
		context.pose().popMatrix();
		this.store(0, PAD, Math.round(by + this.animY), bw);
		this.store(1, nx, Math.round(by + this.animY), bw);
	}

	/** Face of the player who asks; the icon of the module when the skin is not known (also the example in the editor). */
	private void face(GuiGraphics context, Minecraft client, String name) {
		var info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(name);
		if (info != null) {
			pl.kerf.project.gui.SkinFaces.remember(name, info);
			//? if <26.1.2 {
			net.minecraft.client.gui.components.PlayerFaceRenderer.draw(context, pl.kerf.project.gui.SkinFaces.skin(info), PAD, PAD, FACE);
			//?} else {
			/*net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(context, pl.kerf.project.gui.SkinFaces.skin(info), PAD, PAD, FACE);
			*///?}
			return;
		}

		if (!pl.kerf.project.gui.SkinFaces.draw(context, name, null, PAD, PAD, FACE, 0xFFFFFFFF)) {
			pl.kerf.project.gui.ModuleIcons.styledAt(context, "party_vote", PAD + FACE / 2, PAD + FACE / 2, FACE, FACE, 1.0F);
		}
	}

	private void store(int index, int x, int y, int w) {
		this.buttons[index] = new float[] {this.boundsX + x * this.scale, this.boundsY + y * this.scale, w * this.scale, BUTTON_H * this.scale};
	}

	/** Klik w Tak albo Nie (współrzędne GUI); true, gdy kliknięcie zostało obsłużone. */
	public boolean click(double mx, double my) {
		for (int i = 0; i < 2; i++) {
			float[] b = this.buttons[i];
			if (b[2] > 0 && Ui.inside(mx, my, (int) b[0], (int) b[1], (int) b[2], (int) b[3])) {
				return Modules.PARTY.answerPopup(i == 0);
			}
		}

		return false;
	}
}
