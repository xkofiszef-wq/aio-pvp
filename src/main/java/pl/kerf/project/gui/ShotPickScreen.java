package pl.kerf.project.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import pl.kerf.project.Lang;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Label;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.RowScroll;
import pl.kerf.libs.gui.Size;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.Modules;

/**
 * Wybór screena do wysłania party: lista PNG z folderu screenshots (najnowsze na górze) z podglądem, albo dowolny plik z dysku
 * przez systemowe okno wyboru (tam, gdzie gra ma bibliotekę tinyfd). Pod spodem stoi ostrzeżenie, że screen trafi na catbox.moe.
 */
public class ShotPickScreen extends Screen implements MenuScale.Scaled {
	private static final int ROW = 14;
	private static final String NOTE = "Screen trafi na catbox.moe (darmowy hosting bez konta), a party dostanie tylko kod pliku. Każdy, kto zna link, może go zobaczyć.";
	private int previewBottom;
	private static final Identifier PREVIEW = Identifier.fromNamespaceAndPath("aio_pvp", "party_shot_pick");
	private final Screen parent;
	private final List<Path> files = new ArrayList<>();
	private int selected = -1;
	private int previewW;
	private int previewH;
	private boolean previewReady;
	private final RowScroll scroll = new RowScroll();
	private int panelX;
	private int panelW;
	private final SlabFrame frame = new SlabFrame();
	private int listW;
	private int listTop;
	private int listBottom;
	private FlatButton send;
	private Node root;

	/** Uuid znajomego, któremu wysyłamy (null = party). */
	private final String friend;

	public ShotPickScreen(Screen parent) {
		this(parent, null);
	}

	public ShotPickScreen(Screen parent, String friend) {
		super(Component.literal(Lang.t("Wyślij screena")));
		this.parent = parent;
		this.friend = friend;
		Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
		if (Files.isDirectory(dir)) {
			try (Stream<Path> stream = Files.list(dir)) {
				stream.filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png"))
					.sorted(Comparator.comparingLong(ShotPickScreen::modified).reversed()).limit(300).forEach(this.files::add);
			} catch (IOException ignored) {
				// Brak dostępu do folderu: pusta lista, zostaje wybór z dysku.
			}
		}
	}

	private static long modified(Path path) {
		try {
			return Files.getLastModifiedTime(path).toMillis();
		} catch (IOException e) {
			return 0L;
		}
	}

	/** Systemowe okno wyboru pliku (LWJGL tinyfd) albo null, gdy tej wersji gry go brakuje. */
	private static java.lang.reflect.Method fileDialog() {
		try {
			Class<?> dialogs = Class.forName("org.lwjgl.util.tinyfd.TinyFileDialogs");
			return dialogs.getMethod("tinyfd_openFileDialog", CharSequence.class, CharSequence.class, Class.forName("org.lwjgl.PointerBuffer"), CharSequence.class, boolean.class);
		} catch (ReflectiveOperationException | LinkageError e) {
			return null;
		}
	}

	@Override
	protected void init() {
		if (Theme.slab) {
			this.initSlab();
			return;
		}

		this.frame.on = false;
		this.panelW = Size.atLeast(Math.min(this.width - 12, 440), 0);
		this.panelX = (this.width - this.panelW) / 2;
		this.listW = Math.min(170, this.panelW * 42 / 100);
		java.lang.reflect.Method dialog = fileDialog();
		Node pick = Leaf.spacer();
		if (dialog != null) {
			FlatButton file = FlatButton.builder(Component.literal(Lang.t("Plik z dysku...")), button -> this.pickFile(dialog)).dimensions(0, 0, 10, 20).build();
			this.addRenderableWidget(file);
			pick = Leaf.widget(file);
		}

		FlatButton cancel = FlatButton.builder(Component.literal(Lang.t("Anuluj")), button -> this.onClose()).dimensions(0, 0, 10, 20).build();
		this.addRenderableWidget(cancel);
		this.send = FlatButton.builder(Component.literal(Lang.t("Wyślij")), button -> this.upload(this.files.get(this.selected)))
			.dimensions(0, 0, 10, 20).style(FlatButton.Style.PRIMARY).build();
		this.send.active = this.selected >= 0;
		this.addRenderableWidget(this.send);
		// Tytuł, lista z podglądem (reszta miejsca), ostrzeżenie o catbox (3 wiersze), rząd trzech przycisków.
		this.root = Stack.column(0,
			Label.line(this.font, this.title.getString(), Theme.TEXT),
			Leaf.of(r -> {
				this.listTop = r.y();
				this.listBottom = r.y() + r.h();
			}).margin(new Insets(0, 7, 0, 6)),
			Label.paragraph(this.font, Lang.t(NOTE), Theme.TEXT_3).h(28),
			Stack.row(4, pick, Leaf.widget(cancel), Leaf.widget(this.send)).h(20)
		).padding(new Insets(8, 8, 8, 6));
		this.root.layout(this.panelX, Ui.PAD, this.panelW, this.height - 2 * Ui.PAD);
	}

	/** Slab look: the files on the list slab, the chosen picture and the buttons on the page. */
	private void initSlab() {
		this.frame.layout(this, false, 560, 330);
		this.frame.split = Math.min(180, this.frame.w * 2 / 5);
		this.panelX = this.frame.x;
		this.panelW = this.frame.w;
		this.listW = this.frame.split - 16;
		this.listTop = this.frame.y + SlabFrame.HEAD;
		int px = this.frame.x + this.frame.split + 14;
		int pw = this.frame.right() - 14 - px;
		int by = this.frame.bottom() - 30;
		java.lang.reflect.Method dialog = fileDialog();
		int count = dialog != null ? 3 : 2;
		int bw = (pw - (count - 1) * 4) / count;
		if (dialog != null) {
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Plik z dysku...")), button -> this.pickFile(dialog)).dimensions(px, by, bw, 20).build());
		}

		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Anuluj")), button -> this.onClose()).dimensions(px + (count - 2) * (bw + 4), by, bw, 20).build());
		this.send = this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Wyślij")), button -> this.upload(this.files.get(this.selected)))
			.dimensions(px + (count - 1) * (bw + 4), by, bw, 20).style(FlatButton.Style.PRIMARY).build());
		this.send.active = this.selected >= 0;
		int note = pl.kerf.libs.theme.Draw.wrap(this.font, Lang.t(NOTE), pw, 3).size() * 10;
		this.listBottom = this.frame.bottom() - 10;
		this.previewBottom = by - 8 - note;
		// The newest picture is the one people usually want to send.
		if (this.selected < 0 && !this.files.isEmpty()) {
			this.select(0);
		}
	}

	private void drawSlab(GuiGraphics context, int mouseX, int mouseY) {
		this.frame.draw(context, this.font, this.title.getString(), mouseX, mouseY);
		Draw.text(context, this.font, Draw.fit(this.font, Lang.t("Screeny") + " (" + this.files.size() + ")", this.frame.split - 24), this.frame.x + 14, this.frame.y + 14, Theme.TEXT_3);
		int lx = this.frame.x + 8;
		int px = this.frame.x + this.frame.split + 14;
		int pw = this.frame.right() - 14 - px;
		int top = this.frame.y + SlabFrame.HEAD + 4;
		int ph = this.previewBottom - 6 - top;
		int y = this.previewBottom;
		for (String line : Draw.wrap(this.font, Lang.t(NOTE), pw, 3)) {
			Draw.text(context, this.font, line, px, y, Theme.TEXT_3);
			y += 10;
		}

		if (this.files.isEmpty()) {
			EmptyState.render(context, this.font, px, top, pw, ph, Draw.Icon.IMAGE, Lang.t("Brak screenów"), "Brak screenów w folderze screenshots (F2 robi screena).");
			return;
		}

		this.scroll.clamp(this.files.size(), this.rows());
		this.scroll.frame();
		int first = this.scroll.first();
		int off = this.scroll.offset(ROW);
		int bottom = this.listTop + this.rows() * ROW;
		context.enableScissor(this.frame.x, this.listTop, this.frame.x + this.frame.split, bottom);
		for (int i = 0; i <= this.rows() && i + first < this.files.size(); i++) {
			int index = i + first;
			int ry = this.listTop + i * ROW - off;
			boolean chosen = index == this.selected;
			boolean hover = mouseY >= this.listTop && mouseY < bottom && Ui.inside(mouseX, mouseY, lx, ry, this.listW, ROW);
			if (chosen) {
				Draw.cut(context, lx, ry, this.frame.x + this.frame.split - lx, ROW, 4, Draw.TL | Draw.BL, Theme.PAGE);
			} else if (hover) {
				Draw.cut(context, lx, ry, this.listW, ROW, 4, Draw.TL | Draw.BR, Theme.SURFACE);
			}

			String name = this.files.get(index).getFileName().toString();
			Draw.text(context, this.font, Draw.fit(this.font, name.substring(0, name.length() - 4), this.listW - 10), lx + 6, ry + 3, chosen || hover ? Theme.TEXT : Theme.TEXT_2);
		}

		context.disableScissor();
		if (this.previewReady) {
			float scale = Math.min((float) pw / this.previewW, (float) ph / this.previewH);
			context.pose().pushMatrix();
			context.pose().translate(px + (pw - Math.round(this.previewW * scale)) / 2.0F, top + (ph - Math.round(this.previewH * scale)) / 2.0F);
			context.pose().scale(scale, scale);
			context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, PREVIEW, 0, 0, 0.0F, 0.0F, this.previewW, this.previewH, this.previewW, this.previewH);
			context.pose().popMatrix();
		} else {
			EmptyState.render(context, this.font, px, top, pw, ph, Draw.Icon.IMAGE, Lang.t("Nie da się wczytać podglądu"), "");
		}
	}

	private void pickFile(java.lang.reflect.Method dialog) {
		String start = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots").toAbsolutePath() + java.io.File.separator;
		// Okno systemu blokuje wątek, więc działa obok gry; wybór wraca do wątku gry.
		CompletableFuture.runAsync(() -> {
			try {
				Object result = dialog.invoke(null, Lang.t("Wybierz screena"), start, null, null, false);
				if (result instanceof String path && !path.isBlank()) {
					Minecraft.getInstance().execute(() -> this.upload(Path.of(path)));
				}
			} catch (ReflectiveOperationException | RuntimeException ignored) {
				// Okno się nie otworzyło: zostaje lista z folderu.
			}
		});
	}

	private void upload(Path path) {
		if (this.friend != null) {
			Modules.PARTY.shots.uploadToFriend(path, this.friend);
		} else {
			Modules.PARTY.shots.upload(path);
		}

		this.onClose();
	}

	private void select(int index) {
		this.selected = index;
		this.previewReady = false;
		try (InputStream in = Files.newInputStream(this.files.get(index))) {
			NativeImage image = NativeImage.read(in);
			this.previewW = image.getWidth();
			this.previewH = image.getHeight();
			pl.kerf.project.render.Textures.register(PREVIEW, () -> "Kerf Client screenshot preview", image);
			this.previewReady = true;
		} catch (IOException | RuntimeException e) {
			this.previewReady = false;
		}

		this.send.active = true;
	}

	private int rows() {
		return Math.max(1, (this.listBottom - this.listTop) / ROW);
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
		if (Theme.slab) {
			this.drawSlab(context, mouseX, mouseY);
			//? if <26.1.2 {
			super.render(context, mouseX, mouseY, deltaTicks);
			//?} else if <26.4 {
			/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
			*///?} else {
			/*super.extractRenderState(context);
			*///?}
			return;
		}

		int inner = this.panelX + 8;
		int content = this.panelW - 16;
		this.root.render(context);
		if (this.files.isEmpty()) {
			EmptyState.render(context, this.font, inner, this.listTop, content, this.rows() * ROW, Draw.Icon.IMAGE, "Brak screenów", "Brak screenów w folderze screenshots (F2 robi screena).");
		}

		this.scroll.clamp(this.files.size(), this.rows());
		this.scroll.frame();
		int first = this.scroll.first();
		int off = this.scroll.offset(ROW);
		int bottom = this.listTop + this.rows() * ROW;
		context.enableScissor(inner, this.listTop, inner + this.listW, bottom);
		for (int i = 0; i <= this.rows() && i + first < this.files.size(); i++) {
			int index = i + first;
			int ry = this.listTop + i * ROW - off;
			boolean hover = mouseY >= this.listTop && mouseY < bottom && Ui.inside(mouseX, mouseY, inner, ry, this.listW, ROW - 1);
			if (index == this.selected || hover) {
				context.fill(inner, ry, inner + this.listW, ry + ROW - 1, index == this.selected ? Theme.SURFACE_3 : Theme.SURFACE_2);
			}

			String name = this.files.get(index).getFileName().toString();
			context.drawString(this.font, Ui.ellipsis(this.font, name.substring(0, name.length() - 4), this.listW - 8), inner + 4, ry + 3, index == this.selected ? Theme.TEXT : Theme.TEXT_2, false);
		}

		context.disableScissor();

		int px = inner + this.listW + 8;
		int pw = inner + content - px;
		int ph = this.listBottom - this.listTop;
		if (!this.files.isEmpty()) {
			Ui.inset(context, px, this.listTop, pw, ph);
			if (this.previewReady) {
				float scale = Math.min((float) (pw - 4) / this.previewW, (float) (ph - 4) / this.previewH);
				int w = Math.round(this.previewW * scale);
				int h = Math.round(this.previewH * scale);
				context.pose().pushMatrix();
				context.pose().translate(px + (pw - w) / 2.0F, this.listTop + (ph - h) / 2.0F);
				context.pose().scale(scale, scale);
				context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, PREVIEW, 0, 0, 0.0F, 0.0F, this.previewW, this.previewH, this.previewW, this.previewH);
				context.pose().popMatrix();
			} else {
				String hint = Lang.t(this.selected < 0 ? "Wybierz screena z listy" : "Nie da się wczytać podglądu");
				Draw.icon(context, Draw.Icon.IMAGE, px + pw / 2 - 4, this.listTop + ph / 2 - 14, Theme.TEXT_4);
				context.drawString(this.font, hint, px + (pw - this.font.width(hint)) / 2, this.listTop + ph / 2, Theme.TEXT_3, false);
			}
		}

		//? if <26.1.2 {
		super.render(context, mouseX, mouseY, deltaTicks);
		//?} else if <26.4 {
		/*super.extractRenderState(context, mouseX, mouseY, deltaTicks);
		*///?} else {
		/*super.extractRenderState(context);
		*///?}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		if (this.frame.click(this, click.x(), click.y()) || super.mouseClicked(click, doubled)) {
			return true;
		}

		int inner = this.panelX + 8;
		int row = click.y() < this.listTop + this.rows() * ROW && click.x() >= inner && click.x() < inner + this.listW ? this.scroll.rowAt(click.y(), this.listTop, ROW) : -1;
		if (row >= 0 && row < this.files.size()) {
			if (doubled && row == this.selected) {
				this.upload(this.files.get(row));
			} else {
				this.select(row);
				Ui.click();
			}

			return true;
		}

		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		this.scroll.scrollBy(-(float) Math.signum(verticalAmount) * 3);
		return true;
	}

	@Override
	public void removed() {
		Minecraft.getInstance().getTextureManager().release(PREVIEW);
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
