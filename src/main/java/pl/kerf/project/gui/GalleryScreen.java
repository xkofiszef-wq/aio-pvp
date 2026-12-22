package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
import pl.kerf.project.AioPvp;
import pl.kerf.project.Lang;
import pl.kerf.libs.theme.Anim;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;

/**
 * Galeria zrzutów ekranu: siatka miniatur z folderu screenshots (najnowsze pierwsze), podgląd pełnego zrzutu ze
 * strzałkami, usuwanie (z potwierdzeniem) i otwarcie folderu. Miniatury dekodują się w tle (po jednej naraz) i trafiają na
 * teksturę w wątku gry, więc otwarcie galerii z setkami zrzutów nie zacina gry. Strona w oknie menu.
 */
public class GalleryScreen extends Screen implements MenuScale.Scaled, KerfMenu.SlabPage {
	private static final int PAD = 10;
	private static final int THUMB_W = 120;
	private static final int THUMB_H = 68;
	private static final int GAP = 8;
	private static final int MAX_SHOTS = 300;

	/** Miniatura gotowa do zarejestrowania jako tekstura (powstaje poza wątkiem gry). */
	private record Loaded(Path path, NativeImage image) {
	}

	private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "aio-gallery");
		thread.setDaemon(true);
		return thread;
	});

	private final Screen parent;
	/** Width of the list slab in the new menu, 0 = classic look. */
	private int split;
	private final List<Path> shots = new ArrayList<>();
	private final Map<Path, Identifier> thumbs = new HashMap<>();
	private final java.util.Set<Path> requested = new java.util.HashSet<>();
	private final ConcurrentLinkedQueue<Loaded> ready = new ConcurrentLinkedQueue<>();
	private final Map<Path, Anim> hoverAnim = new HashMap<>();
	private final Anim scroll = new Anim(0.0F, 18.0F);
	private double scrollTarget;
	private int mouseX;
	private int mouseY;
	/** Podgląd pełnego zrzutu: indeks na liście albo -1. */
	private int viewing = -1;
	/** Podgląd prawie na cały ekran (z krzyżykiem w prawym górnym rogu do zmniejszenia). */
	private boolean maximized;
	private Identifier fullTexture;
	private int fullW;
	private int fullH;
	private boolean confirmDelete;
	private String status = "";
	private int statusColor = Theme.TEXT_3;

	public GalleryScreen(Screen parent) {
		super(Component.literal(Lang.t("Galeria zrzutów")));
		this.parent = parent;
	}

	private Path folder() {
		return this.minecraft.gameDirectory.toPath().resolve("screenshots");
	}

	@Override
	protected void init() {
		this.shots.clear();
		try (Stream<Path> stream = Files.isDirectory(this.folder()) ? Files.list(this.folder()) : Stream.<Path>empty()) {
			stream.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
				.sorted(Comparator.comparingLong((Path path) -> path.toFile().lastModified()).reversed())
				.limit(MAX_SHOTS).forEach(this.shots::add);
		} catch (IOException e) {
			this.say(Lang.t("Nie udało się wczytać folderu zrzutów."), Theme.DANGER);
		}

		this.split = Ui.split(this, this.parent);
		if (this.split > 0 && !this.shots.isEmpty()) {
			this.openFull(Math.max(0, Math.min(this.viewing, this.shots.size() - 1)));
		}
	}

	private void say(String text, int color) {
		this.status = text;
		this.statusColor = color;
	}

	// --- geometria ---

	private int gridTop() {
		return this.split > 0 ? 30 : 32;
	}

	private int gridBottom() {
		return this.height - (this.split > 0 ? 32 : 34);
	}

	private int columns() {
		return this.split > 0 ? Slab.small(this.split) ? 1 : 2 : Math.max(1, (this.width - 2 * PAD + GAP) / (THUMB_W + GAP));
	}

	/** Size of a miniature: two in a row on the list slab, fixed in the classic look. */
	private int thumbW() {
		return this.split > 0 ? (this.split - 28 - (this.columns() - 1) * GAP) / this.columns() : THUMB_W;
	}

	private int thumbH() {
		return this.split > 0 ? this.thumbW() * 9 / 16 : THUMB_H;
	}

	private int cellH() {
		return this.thumbH() + 14 + GAP;
	}

	private int cellX(int index) {
		int cols = this.columns();
		int used = cols * this.thumbW() + (cols - 1) * GAP;
		return (this.split > 0 ? 14 : (this.width - used) / 2) + index % cols * (this.thumbW() + GAP);
	}

	private int cellY(int index) {
		return this.gridTop() - Math.round(this.scroll.get()) + index / this.columns() * this.cellH();
	}

	private static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// --- miniatury ---

	private void request(Path path) {
		if (!this.requested.add(path)) {
			return;
		}

		LOADER.execute(() -> {
			try (InputStream in = Files.newInputStream(path); NativeImage source = NativeImage.read(in)) {
				int step = Math.max(1, source.getWidth() / (THUMB_W * 2));
				int w = Math.max(1, source.getWidth() / step);
				int h = Math.max(1, source.getHeight() / step);
				NativeImage thumb = new NativeImage(w, h, false);
				for (int y = 0; y < h; y++) {
					for (int x = 0; x < w; x++) {
						thumb.setPixel(x, y, average(source, x * step, y * step, step));
					}
				}

				this.ready.add(new Loaded(path, thumb));
			} catch (IOException | RuntimeException e) {
				AioPvp.LOGGER.debug("Miniatura {} pominięta", path, e);
			}
		});
	}

	/** Średnia z bloku step x step, osobno dla każdego bajtu koloru (działa dla każdego układu kanałów). */
	private static int average(NativeImage source, int x0, int y0, int step) {
		long[] sum = new long[4];
		for (int y = 0; y < step; y++) {
			for (int x = 0; x < step; x++) {
				int pixel = source.getPixel(Math.min(source.getWidth() - 1, x0 + x), Math.min(source.getHeight() - 1, y0 + y));
				for (int channel = 0; channel < 4; channel++) {
					sum[channel] += pixel >>> (channel * 8) & 0xFF;
				}
			}
		}

		int out = 0;
		for (int channel = 0; channel < 4; channel++) {
			out |= (int) (sum[channel] / (step * step)) << (channel * 8);
		}

		return out;
	}

	private void registerReady() {
		for (int i = 0; i < 2; i++) {
			Loaded loaded = this.ready.poll();
			if (loaded == null) {
				return;
			}

			Identifier id = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "gallery/" + Integer.toHexString(loaded.path().toString().hashCode()) + "_" + System.nanoTime());
			pl.kerf.project.render.Textures.register(id, () -> "Kerf Client gallery", loaded.image());
			this.thumbs.put(loaded.path(), id);
		}
	}

	private void openFull(int index) {
		this.releaseFull();
		Path path = this.shots.get(index);
		try (InputStream in = Files.newInputStream(path)) {
			NativeImage image = NativeImage.read(in);
			this.fullW = image.getWidth();
			this.fullH = image.getHeight();
			this.fullTexture = Identifier.fromNamespaceAndPath(AioPvp.MOD_ID, "gallery/full_" + System.nanoTime());
			pl.kerf.project.render.Textures.register(this.fullTexture, () -> "Kerf Client gallery full", image);
			this.viewing = index;
			this.confirmDelete = false;
		} catch (IOException | RuntimeException e) {
			this.say(Lang.t("Nie udało się otworzyć zrzutu."), Theme.DANGER);
		}
	}

	private void releaseFull() {
		if (this.fullTexture != null) {
			this.minecraft.getTextureManager().release(this.fullTexture);
			this.fullTexture = null;
		}

		this.viewing = -1;
	}

	// --- rysowanie ---

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY(); float deltaTicks = context.partialTicks();
	*///?}
		Anim.frame();
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.scroll.to((float) this.scrollTarget);
		this.registerReady();
		if (this.split > 0) {
			this.renderSlab(context);
		} else if (this.viewing >= 0) {
			this.renderViewer(context);
		} else {
			this.renderGrid(context);
		}

		Tip.render(context, mouseX, mouseY);
	}

	private void renderGrid(GuiGraphics context) {
		boolean slab = this.split > 0;
		Draw.text(context, this.font, Lang.t("Zrzuty ekranu") + " (" + this.shots.size() + ")", slab ? 14 : PAD, slab ? 14 : 12, slab ? Theme.TEXT_3 : Theme.TEXT);
		if (this.shots.isEmpty()) {
			int ty = 40;
			for (String line : Draw.wrap(this.font, Lang.t("Brak zrzutów. Zrób zrzut klawiszem F2."), (slab ? this.split : this.width) - 28, 3)) {
				Draw.text(context, this.font, line, slab ? 14 : PAD, ty, Theme.TEXT_3);
				ty += 10;
			}
		}

		int thumbW = this.thumbW();
		int thumbH = this.thumbH();
		context.enableScissor(0, this.gridTop(), slab ? this.split : this.width, this.gridBottom());
		for (int i = 0; i < this.shots.size(); i++) {
			int x = this.cellX(i);
			int y = this.cellY(i);
			if (y + thumbH + 14 < this.gridTop() || y > this.gridBottom()) {
				continue;
			}

			Path path = this.shots.get(i);
			this.request(path);
			boolean hover = inside(this.mouseX, this.mouseY, x, y, thumbW, thumbH + 14) && this.mouseY >= this.gridTop() && this.mouseY < this.gridBottom();
			float t = this.hoverAnim.computeIfAbsent(path, p -> new Anim(0.0F, 16.0F)).to(hover);
			boolean current = slab && i == this.viewing;
			Draw.roundExact(context, x, y, thumbW, thumbH, slab ? 2 : 5, Theme.INSET);
			Identifier thumb = this.thumbs.get(path);
			if (thumb != null) {
				context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, thumb, x + 1, y + 1, 0.0F, 0.0F, thumbW - 2, thumbH - 2, 1, 1, 1, 1);
			}

			Draw.outlineExact(context, x, y, thumbW, thumbH, slab ? 2 : 5, Theme.mix(Theme.BORDER, Theme.ACCENT, current ? 1.0F : t));
			Draw.text(context, this.font, Draw.fit(this.font, path.getFileName().toString().replace(".png", ""), thumbW), x, y + thumbH + 3, Theme.mix(Theme.TEXT_3, Theme.TEXT, current ? 1.0F : t));
		}

		context.disableScissor();
		if (!slab) {
			this.renderFooter(context);
		}
	}

	private void renderFooter(GuiGraphics context) {
		int by = this.height - 26;
		context.fill(PAD, by - 6, this.width - PAD, by - 5, Theme.DIVIDER);
		String open = Lang.t("Otwórz folder");
		int w = this.font.width(open) + 16;
		boolean hover = inside(this.mouseX, this.mouseY, PAD, by, w, 18);
		Draw.roundExact(context, PAD, by, w, 18, 4, hover ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
		Draw.text(context, this.font, open, PAD + 8, by + 5, Theme.TEXT_2);
		if (!this.status.isEmpty()) {
			Draw.text(context, this.font, Draw.fit(this.font, this.status, this.width - 2 * PAD - w - 10), PAD + w + 10, by + 5, this.statusColor);
		}
	}

	private int closeX() {
		// In the new menu the close button of the whole menu lies in the corner.
		return this.width - 6 - 20 - 4 - (this.split > 0 ? 26 : 0);
	}

	// --- new menu: miniatures on the list slab, the chosen screenshot on the page ---

	private record Button(int x, int y, int w, Runnable action) {
	}

	private final List<Button> buttons = new ArrayList<>();

	private int slabButton(GuiGraphics context, String label, int x, int y, int w, boolean enabled, Runnable action) {
		boolean hover = enabled && inside(this.mouseX, this.mouseY, x, y, w, 17);
		Draw.raised(context, x, y, w, 17, 4, !enabled ? Theme.alpha(Theme.CTL, 0x70) : hover ? Theme.CTL_2 : Theme.CTL);
		Draw.text(context, this.font, Draw.fit(this.font, label, w - 6), x + Math.max(3, (w - this.font.width(label)) / 2), y + 5, enabled ? Theme.TEXT : Theme.TEXT_4);
		if (enabled) {
			this.buttons.add(new Button(x, y, w, action));
		}

		return x + w + 5;
	}

	private void renderSlab(GuiGraphics context) {
		this.buttons.clear();
		((KerfMenu) this.parent).childTab(-1, 0);
		if (this.maximized && this.viewing >= 0) {
			context.fill(0, 0, this.width, this.height, Theme.PAGE);
			this.renderMaximized(context);
			return;
		}

		this.renderGrid(context);
		this.slabButton(context, Lang.t("Otwórz folder"), 8, this.height - 25, this.split - 16, true, this::openFolder);
		if (this.viewing < 0) {
			return;
		}

		int x = Slab.pageX(this.split);
		int w = Slab.pageW(this.width, this.split);
		Path path = this.shots.get(this.viewing);
		ModuleIcons.styledAt(context, "tool_gallery", x + 13, Slab.headY(this.split) + 10, 26, 26, 1.0F);
		String info = this.status.isEmpty() ? Lang.t("%s z %s").formatted(this.viewing + 1, this.shots.size()) + ",  " + this.fullW + " x " + this.fullH : this.status;
		int y = Slab.head(context, this.font, this.split, this.width, path.getFileName().toString().replace(".png", ""), info, 0);
		// Two rows of buttons when they do not fit in one.
		String[] labels = {Lang.t("Poprzedni"), Lang.t("Następny"), Lang.t("Kopiuj ścieżkę"), Lang.t("Pełny ekran"), Lang.t(this.confirmDelete ? "Na pewno usunąć?" : "Usuń")};
		Runnable[] actions = {() -> this.openFull(this.viewing - 1), () -> this.openFull(this.viewing + 1), this::copyPath, () -> this.maximized = true, this::askDelete};
		boolean[] enabled = {this.viewing > 0, this.viewing < this.shots.size() - 1, true, true, true};
		int total = -5;
		for (String label : labels) {
			total += this.font.width(label) + 21;
		}

		boolean twoRows = total > w;
		int by = this.height - 29;
		int areaH = by - (twoRows ? 22 : 0) - 8 - y;
		if (this.fullTexture != null && areaH > 10) {
			float k = Math.min((float) w / this.fullW, (float) areaH / this.fullH);
			int iw = Math.max(1, Math.round(this.fullW * k));
			int ih = Math.max(1, Math.round(this.fullH * k));
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, this.fullTexture, x, y, 0.0F, 0.0F, iw, ih, this.fullW, this.fullH, this.fullW, this.fullH);
			this.buttons.add(new Button(x, y, -iw, () -> this.maximized = true));
			this.imageH = ih;
		}

		int bx = x;
		for (int i = 0; i < labels.length; i++) {
			int bw = this.font.width(labels[i]) + 16;
			if (i == labels.length - 1) {
				bx = x + w - bw;
			}

			boolean upper = twoRows && i < 2;
			this.slabButton(context, labels[i], bx, upper ? by - 22 : by, bw, enabled[i], actions[i]);
			bx = twoRows && i == 1 ? x : bx + bw + 5;
		}
	}

	private int imageH;

	private void copyPath() {
		this.minecraft.keyboardHandler.setClipboard(this.shots.get(this.viewing).toAbsolutePath().toString());
		this.say(Lang.t("Ścieżka skopiowana."), Theme.SUCCESS);
	}

	/** The first click asks, the second one deletes. */
	private void askDelete() {
		if (!this.confirmDelete) {
			this.confirmDelete = true;
			return;
		}

		int at = this.viewing;
		this.deleteCurrent();
		if (this.split > 0 && !this.shots.isEmpty()) {
			this.openFull(Math.min(at, this.shots.size() - 1));
		}
	}

	private boolean clickSlab(double mx, double my) {
		if (this.maximized && this.viewing >= 0) {
			return this.clickViewer(mx, my);
		}

		boolean asked = this.confirmDelete;
		for (Button button : List.copyOf(this.buttons)) {
			// A negative width marks the picture itself.
			if (inside(mx, my, button.x, button.y, Math.abs(button.w), button.w < 0 ? this.imageH : 17)) {
				Ui.click();
				button.action.run();
				this.confirmDelete = this.confirmDelete && !asked;
				return true;
			}
		}

		this.confirmDelete = false;
		if (mx < this.split && my >= this.gridTop() && my < this.gridBottom()) {
			for (int i = 0; i < this.shots.size(); i++) {
				if (inside(mx, my, this.cellX(i), this.cellY(i), this.thumbW(), this.thumbH() + 14)) {
					Ui.click();
					this.status = "";
					this.openFull(i);
					return true;
				}
			}
		}

		return false;
	}

	private void renderMaximized(GuiGraphics context) {
		if (this.fullTexture != null) {
			int areaW = this.width - 12;
			int areaH = this.height - 12;
			float k = Math.min((float) areaW / this.fullW, (float) areaH / this.fullH);
			int w = Math.max(1, Math.round(this.fullW * k));
			int h = Math.max(1, Math.round(this.fullH * k));
			int x = 6 + (areaW - w) / 2;
			int y = 6 + (areaH - h) / 2;
			Draw.roundExact(context, x - 1, y - 1, w + 2, h + 2, 4, Theme.BORDER);
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, this.fullTexture, x, y, 0.0F, 0.0F, w, h, this.fullW, this.fullH, this.fullW, this.fullH);
		}

		int cx = this.closeX();
		boolean hover = inside(this.mouseX, this.mouseY, cx, 10, 20, 20);
		Draw.roundExact(context, cx, 10, 20, 20, 5, hover ? Theme.SURFACE_HOVER : Theme.alpha(Theme.SURFACE_2, 0xE0));
		Draw.icon(context, Draw.Icon.CLOSE, cx + 6, 16, hover ? Theme.TEXT : Theme.TEXT_2);
	}

	private void renderViewer(GuiGraphics context) {
		if (this.maximized) {
			this.renderMaximized(context);
			return;
		}

		Path path = this.shots.get(this.viewing);
		Draw.text(context, this.font, Draw.fit(this.font, path.getFileName().toString(), this.width - 2 * PAD - 120), PAD + 22, 12, Theme.TEXT);
		boolean backHover = inside(this.mouseX, this.mouseY, PAD, 8, 16, 16);
		Draw.roundExact(context, PAD, 8, 16, 16, 4, backHover ? Theme.SURFACE_HOVER : 0);
		Draw.icon(context, Draw.Icon.BACK, PAD + 3, 11, backHover ? Theme.TEXT : Theme.TEXT_3);
		int areaW = this.width - 2 * PAD;
		int areaH = this.height - 32 - 34;
		if (this.fullTexture != null) {
			float k = Math.min((float) areaW / this.fullW, (float) areaH / this.fullH);
			int w = Math.max(1, Math.round(this.fullW * k));
			int h = Math.max(1, Math.round(this.fullH * k));
			int x = PAD + (areaW - w) / 2;
			int y = 32 + (areaH - h) / 2;
			Draw.roundExact(context, x - 1, y - 1, w + 2, h + 2, 4, Theme.BORDER);
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, this.fullTexture, x, y, 0.0F, 0.0F, w, h, this.fullW, this.fullH, this.fullW, this.fullH);
		}

		int by = this.height - 26;
		context.fill(PAD, by - 6, this.width - PAD, by - 5, Theme.DIVIDER);
		this.button(context, PAD, by, Lang.t("Poprzedni"), false, this.viewing > 0);
		int x = PAD + this.font.width(Lang.t("Poprzedni")) + 22;
		this.button(context, x, by, Lang.t("Następny"), false, this.viewing < this.shots.size() - 1);
		x += this.font.width(Lang.t("Następny")) + 22;
		this.button(context, x, by, Lang.t("Kopiuj ścieżkę"), false, true);
		x += this.font.width(Lang.t("Kopiuj ścieżkę")) + 22;
		this.button(context, x, by, Lang.t("Pełny ekran"), false, true);
		String delete = Lang.t(this.confirmDelete ? "Na pewno usunąć?" : "Usuń");
		int dw = this.font.width(delete) + 16;
		boolean dh = inside(this.mouseX, this.mouseY, this.width - PAD - dw, by, dw, 18);
		Draw.roundExact(context, this.width - PAD - dw, by, dw, 18, 4, this.confirmDelete ? Theme.DANGER : dh ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
		Draw.text(context, this.font, delete, this.width - PAD - dw + 8, by + 5, this.confirmDelete ? 0xFFFFFFFF : Theme.TEXT_2);
	}

	private void button(GuiGraphics context, int x, int y, String label, boolean primary, boolean enabled) {
		int w = this.font.width(label) + 16;
		boolean hover = enabled && inside(this.mouseX, this.mouseY, x, y, w, 18);
		Draw.roundExact(context, x, y, w, 18, 4, hover ? Theme.SURFACE_HOVER : Theme.SURFACE_2);
		Draw.text(context, this.font, label, x + 8, y + 5, enabled ? Theme.TEXT_2 : Theme.TEXT_4);
	}

	// --- wejście ---

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		if (this.split > 0) {
			return this.clickSlab(mx, my);
		}

		if (this.viewing >= 0) {
			return this.clickViewer(mx, my);
		}

		int by = this.height - 26;
		if (inside(mx, my, PAD, by, this.font.width(Lang.t("Otwórz folder")) + 16, 18)) {
			Ui.click();
			this.openFolder();
			return true;
		}

		if (my >= this.gridTop() && my < this.gridBottom()) {
			for (int i = 0; i < this.shots.size(); i++) {
				if (inside(mx, my, this.cellX(i), this.cellY(i), THUMB_W, THUMB_H)) {
					Ui.click();
					this.openFull(i);
					return true;
				}
			}
		}

		return super.mouseClicked(click, doubled);
	}

	private boolean clickViewer(double mx, double my) {
		if (this.maximized) {
			if (inside(mx, my, this.closeX(), 10, 20, 20)) {
				Ui.click();
				this.maximized = false;
			}

			return true;
		}

		int by = this.height - 26;
		if (inside(mx, my, PAD, 8, 16, 16)) {
			Ui.click();
			this.maximized = false;
			this.releaseFull();
			return true;
		}

		int prevW = this.font.width(Lang.t("Poprzedni")) + 16;
		if (inside(mx, my, PAD, by, prevW, 18) && this.viewing > 0) {
			Ui.click();
			this.openFull(this.viewing - 1);
			return true;
		}

		int nextX = PAD + this.font.width(Lang.t("Poprzedni")) + 22;
		int nextW = this.font.width(Lang.t("Następny")) + 16;
		if (inside(mx, my, nextX, by, nextW, 18) && this.viewing < this.shots.size() - 1) {
			Ui.click();
			this.openFull(this.viewing + 1);
			return true;
		}

		int copyX = nextX + this.font.width(Lang.t("Następny")) + 22;
		if (inside(mx, my, copyX, by, this.font.width(Lang.t("Kopiuj ścieżkę")) + 16, 18)) {
			Ui.click();
			this.copyPath();
			return true;
		}

		int fullX = copyX + this.font.width(Lang.t("Kopiuj ścieżkę")) + 22;
		boolean onImage = this.fullTexture != null && my >= 32 && my < this.height - 34 && mx >= PAD && mx < this.width - PAD;
		int delW = this.font.width(Lang.t(this.confirmDelete ? "Na pewno usunąć?" : "Usuń")) + 16;
		if (!inside(mx, my, this.width - PAD - delW, by, delW, 18) && (inside(mx, my, fullX, by, this.font.width(Lang.t("Pełny ekran")) + 16, 18) || onImage)) {
			Ui.click();
			this.maximized = true;
			return true;
		}

		String delete = Lang.t(this.confirmDelete ? "Na pewno usunąć?" : "Usuń");
		int dw = this.font.width(delete) + 16;
		if (inside(mx, my, this.width - PAD - dw, by, dw, 18)) {
			Ui.click();
			this.askDelete();
			return true;
		}

		this.confirmDelete = false;
		return true;
	}

	private void deleteCurrent() {
		Path path = this.shots.get(this.viewing);
		try {
			Files.deleteIfExists(path);
			this.shots.remove(this.viewing);
			Identifier thumb = this.thumbs.remove(path);
			if (thumb != null) {
				this.minecraft.getTextureManager().release(thumb);
			}

			this.releaseFull();
			this.say(Lang.t("Usunięto zrzut."), Theme.WARNING);
		} catch (IOException e) {
			this.say(Lang.t("Nie udało się usunąć pliku."), Theme.DANGER);
		}
	}

	private void openFolder() {
		try {
			pl.kerf.project.packs.FolderOpener.open(this.folder());
		} catch (IOException e) {
			this.say(Lang.t("Nie udało się otworzyć folderu."), Theme.DANGER);
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (this.viewing >= 0 && (this.split == 0 || this.maximized || mouseX >= this.split)) {
			return true;
		}

		int rows = (this.shots.size() + this.columns() - 1) / this.columns();
		int max = Math.max(0, rows * this.cellH() - (this.gridBottom() - this.gridTop()));
		this.scrollTarget = Math.max(0.0, Math.min(max, this.scrollTarget - verticalAmount * this.cellH() / 2.0));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		//? if <26.3 {
		boolean left = input.key() == GLFW.GLFW_KEY_LEFT;
		boolean right = input.key() == GLFW.GLFW_KEY_RIGHT;
		//?} else {
		/*boolean left = input.key() == InputConstants.KEY_LEFT;
		boolean right = input.key() == InputConstants.KEY_RIGHT;
		*///?}
		if (this.viewing >= 0 && (left || right)) {
			int next = this.viewing + (left ? -1 : 1);
			if (next >= 0 && next < this.shots.size()) {
				this.openFull(next);
			}

			return true;
		}

		return super.keyPressed(input);
	}

	@Override
	public void removed() {
		this.releaseFull();
		this.thumbs.values().forEach(id -> this.minecraft.getTextureManager().release(id));
		this.thumbs.clear();
		Loaded loaded;
		while ((loaded = this.ready.poll()) != null) {
			loaded.image().close();
		}

		super.removed();
	}

	@Override
	public void onClose() {
		if (this.maximized) {
			this.maximized = false;
			return;
		}

		if (this.viewing >= 0 && this.split == 0) {
			this.releaseFull();
			return;
		}

		Ui.back(this, this.parent);
	}
}
