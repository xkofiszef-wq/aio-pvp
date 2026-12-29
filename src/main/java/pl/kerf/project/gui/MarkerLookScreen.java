package pl.kerf.project.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.gui.Fields;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Tip;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Waypoints;
import pl.kerf.project.render.MarkerLook;
import pl.kerf.project.render.MarkerLook.Kind;
import pl.kerf.project.render.MarkerLook.Layer;

/**
 * Editor of the look of waypoints, pings and heads of party members: layers on the left, the marker over the world in the middle (drag a
 * layer, the wheel changes its size), the chosen layer on the right. Waypoints can have many looks, each with its own key.
 */
public class MarkerLookScreen extends Screen implements MenuScale.Scaled {
	private static final int ROW = 14;
	private static final int CONTROL = 17;
	private static final int SNAP = 2;
	private static final String[] KIND_NAMES = {"Waypointy", "Markery", "Głowy"};
	private static final String[] SHOW_NAMES = {"Nigdy", "Po najechaniu", "Zawsze"};

	private final Screen parent;
	private final SlabFrame frame = new SlabFrame();
	private Kind kind;
	private MarkerLook look;
	private Layer layer;
	private EditBox name;
	private int firstLook;
	private boolean waitingForKey;
	private Layer dragging;
	private float grabX;
	private float grabY;
	private MarkerLook draggedLook;
	private Control sliding;

	private int leftX;
	private int leftW;
	private int rightX;
	private int rightW;
	private int canvasX;
	private int canvasY;
	private int canvasW;
	private int canvasH;
	private int listY;
	private int layersY;
	private int shownLooks = 4;
	private final List<Control> controls = new ArrayList<>();

	/** One row on the right: a slider, a switch, a color or a choice. */
	private static final class Control {
		private final String label;
		private int y;
		private float min;
		private float max;
		private float step;
		private Supplier<Float> value;
		private java.util.function.Consumer<Float> change;
		private Supplier<String> text;
		private BooleanSupplier on;
		private IntSupplier color;
		private Runnable click;

		private Control(String label) {
			this.label = label;
		}
	}

	public MarkerLookScreen(Screen parent, Kind kind, String look) {
		super(Component.literal(Lang.t("Edytor wyglądu")));
		this.parent = parent;
		this.open(kind, look);
	}

	private static MarkerLook.Store store(Kind kind) {
		return kind == Kind.WAYPOINT ? Modules.WAYPOINTS.looks : kind == Kind.MARKER ? Modules.MARKERS.looks : Modules.PARTY.looks;
	}

	private MarkerLook.Store store() {
		return store(this.kind);
	}

	private void open(Kind kind, String look) {
		this.kind = kind;
		this.look = this.store().get(look);
		this.layer = this.look.layer("icon");
		this.waitingForKey = false;
	}

	private void show(Screen screen) {
		//? if <26.2 {
		this.minecraft.setScreen(screen);
		//?} else {
		/*this.minecraft.gui.setScreen(screen);
		*///?}
	}

	@Override
	protected void init() {
		// Back from the color or icon picker: the change is in the look already.
		this.store().save();
		boolean page = Ui.embedded(this, this.parent);
		this.frame.layout(this, page, 660, 340);
		int left = this.frame.on ? this.frame.x : page ? 0 : Ui.PAD;
		int right = this.frame.on ? this.frame.right() : page ? this.width : this.width - Ui.PAD;
		int top = this.frame.on ? this.frame.y + SlabFrame.HEAD : page ? 8 : Ui.PAD + 22;
		int bottom = this.frame.on ? this.frame.bottom() - 8 : page ? this.height - 6 : this.height - Ui.PAD - 6;
		int w = right - left;
		this.leftX = left + 10;
		this.leftW = Math.max(92, Math.min(140, w / 4));
		this.rightW = Math.max(122, Math.min(170, w * 3 / 10));
		this.rightX = right - 10 - this.rightW;
		this.canvasX = this.leftX + this.leftW + 8;
		this.canvasW = this.rightX - 8 - this.canvasX;
		this.canvasY = top + 20;
		this.canvasH = bottom - this.canvasY - 24;
		int tabX = this.canvasX;
		int spare = this.canvasW - 4;
		for (String text : KIND_NAMES) {
			spare -= this.font.width(Lang.t(text));
		}

		for (int i = 0; i < 3; i++) {
			Kind target = Kind.values()[i];
			// Room next to the text is the same in every tab, so a long name is not cut.
			int tabW = i == 2 ? this.canvasX + this.canvasW - tabX : this.font.width(Lang.t(KIND_NAMES[i])) + spare / 3;
			this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t(KIND_NAMES[i])), button -> {
				this.open(target, "");
				this.rebuildWidgets();
			}).dimensions(tabX, top, tabW, 16).style(target == this.kind ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY).build());
			tabX += tabW + 2;
		}

		int half = (this.canvasW - 4) / 2;
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Przywróć domyślny")), button -> {
			this.look.resetLayers(this.kind);
			this.layer = this.look.layer(this.layer.id);
			this.changed();
		}).dimensions(this.canvasX, bottom - 18, half, 18).build());
		this.addRenderableWidget(FlatButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).dimensions(this.canvasX + half + 4, bottom - 18, half, 18).style(FlatButton.Style.PRIMARY).build());
		this.name = null;
		this.listY = top + 11;
		this.layersY = top + 11;
		if (this.kind == Kind.WAYPOINT) {
			// Fewer rows in a low window, so all layers fit under the list.
			this.shownLooks = Math.max(2, Math.min(4, (bottom - this.listY - 87 - this.look.layers.size() * ROW) / ROW));
			this.initLooks();
		}

		this.initControls(top);
	}

	private int shownLooks() {
		return this.shownLooks;
	}

	/** Under the list of looks: its name, key, icon and color, and the buttons that add and remove a look. */
	private void initLooks() {
		int y = this.listY + this.shownLooks() * ROW + 3;
		int half = (this.leftW - 4) / 2;
		boolean own = !this.look.id.isEmpty();
		this.firstLook = Math.max(0, Math.min(this.firstLook, this.store().all().size() - this.shownLooks()));
		this.name = Fields.plain(this.font, "Nazwa", "Nazwa", 24);
		this.name.setValue(own ? this.look.name : Lang.t("Domyślny"));
		this.name.setEditable(own);
		this.name.setResponder(text -> {
			if (own && !text.isBlank()) {
				this.look.name = text.strip();
			}
		});
		Fields.place(this.name, this.leftX + 5, y + 4, this.leftW - 10, 10);
		this.addRenderableWidget(this.name);
		FlatButton key = FlatButton.builder(Component.literal(this.keyText()), button -> {
			this.waitingForKey = !this.waitingForKey;
			this.rebuildWidgets();
		}).dimensions(this.leftX, y + 18, this.leftW, 16)
			.tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(Lang.t("Krótkie naciśnięcie stawia waypoint tam, gdzie stoisz. Przytrzymaj i przejedź celownikiem po blokach, żeby je zaznaczyć.")))).build();
		this.addRenderableWidget(key);
		FlatButton icon = FlatButton.builder(Component.literal(Lang.t("Ikona")), button -> this.show(new WaypointItemScreen(Ui.host(this, this.parent), this.look.icon, id -> this.look.icon = id))).dimensions(this.leftX, y + 36, half, 16).build();
		FlatButton color = FlatButton.builder(Component.literal(Lang.t("Kolor")), button -> this.show(new ColorScreen(Ui.host(this, this.parent), this.look.color))).dimensions(this.leftX + half + 4, y + 36, half, 16).build();
		icon.active = own;
		color.active = own;
		this.addRenderableWidget(icon);
		this.addRenderableWidget(color);
		this.addRenderableWidget(FlatButton.builder(Component.literal(Lang.t("Nowy")), button -> {
			MarkerLook added = this.store().add(Lang.t("Styl") + " " + this.store().all().size());
			this.firstLook = this.store().all().size();
			this.open(Kind.WAYPOINT, added.id);
			this.rebuildWidgets();
		}).dimensions(this.leftX, y + 54, half, 16).build());
		FlatButton delete = FlatButton.builder(Component.literal(Lang.t("Usuń")), button -> {
			this.store().all().remove(this.look);
			this.open(Kind.WAYPOINT, "");
			this.rebuildWidgets();
		}).dimensions(this.leftX + half + 4, y + 54, half, 16).build();
		delete.active = own;
		this.addRenderableWidget(delete);
		this.layersY = y + 54 + 16 + 14;
	}

	private String keyText() {
		if (this.waitingForKey) {
			return Lang.t("Naciśnij klawisz...");
		}

		// The default look has the key from Controls.
		String key = this.look.id.isEmpty() && Waypoints.key != null ? ModuleKeys.name(Waypoints.key) : ModuleKeys.name(this.look.key);
		return Lang.t("Klawisz") + ": " + key;
	}

	private void setKey(int code) {
		this.waitingForKey = false;
		if (this.look.id.isEmpty()) {
			ModuleKeys.setBinding(Waypoints.key, code);
		} else {
			this.look.key = code;
		}

		this.rebuildWidgets();
	}

	private Control slider(String label, float min, float max, float step, Supplier<Float> value, java.util.function.Consumer<Float> change, Supplier<String> text) {
		Control control = new Control(label);
		control.min = min;
		control.max = max;
		control.step = step;
		control.value = value;
		control.change = change;
		control.text = text;
		return control;
	}

	private Control toggle(String label, BooleanSupplier on, Runnable click) {
		Control control = new Control(label);
		control.on = on;
		control.click = click;
		return control;
	}

	private Control color(String label, Setting.Color color) {
		Control control = new Control(label);
		control.color = color::argb;
		control.click = () -> this.show(new ColorScreen(Ui.host(this, this.parent), color));
		return control;
	}

	private void initControls(int top) {
		Layer l = this.layer;
		this.controls.clear();
		Control show = new Control("Pokaż");
		show.text = () -> Lang.t(SHOW_NAMES[l.show]);
		show.click = () -> l.show = (l.show + 1) % SHOW_NAMES.length;
		this.controls.add(show);
		this.controls.add(this.slider("Skala", 0.5F, 3.0F, 0.05F, () -> l.scale, v -> l.scale = v, () -> String.format(Locale.ROOT, "%.2fx", l.scale)));
		this.controls.add(this.slider("Odstęp od brzegu", 0.0F, 8.0F, 1.0F, () -> (float) l.padding, v -> l.padding = Math.round(v), () -> l.padding + " px"));
		this.controls.add(this.toggle("Tło", () -> l.fill, () -> l.fill = !l.fill));
		this.controls.add(this.slider("Krycie tła", 0.0F, 100.0F, 5.0F, () -> (float) l.opacity, v -> l.opacity = Math.round(v), () -> l.opacity + "%"));
		if (this.kind != Kind.HEAD) {
			this.controls.add(this.toggle("Tło w kolorze punktu", () -> l.ownFill, () -> l.ownFill = !l.ownFill));
		}

		this.controls.add(this.color("Kolor tła", l.color));
		this.controls.add(this.toggle("Obramówka", () -> l.border, () -> l.border = !l.border));
		if (!l.icon() && !l.pointer()) {
			this.controls.add(this.color("Kolor tekstu", l.text));
		}

		for (int i = 0; i < this.controls.size(); i++) {
			this.controls.get(i).y = top + 13 + i * CONTROL;
		}
	}

	private void changed() {
		this.store().save();
		this.rebuildWidgets();
	}

	// --- the marker in the middle ---

	private float zoom() {
		return this.canvasW >= 230 && this.canvasH >= 170 ? 3.0F : 2.0F;
	}

	private float centerX() {
		return this.canvasX + this.canvasW / 2.0F;
	}

	/** The default layers of a waypoint hang under the icon, so it stands a bit above the middle. */
	private float centerY() {
		return this.canvasY + this.canvasH * (this.kind == Kind.HEAD ? 0.5F : 0.32F);
	}

	private int sampleColor() {
		return this.kind == Kind.MARKER ? Modules.MARKERS.color.argb() : this.kind == Kind.HEAD ? 0xFFFFFFFF : this.look.id.isEmpty() ? Modules.WAYPOINTS.color.argb() : this.look.color.argb();
	}

	private String sample(Layer l) {
		return switch (l.id) {
			case "name" -> this.kind == Kind.WAYPOINT ? this.look.id.isEmpty() ? Lang.t("Dom") : this.look.name : this.kind == Kind.HEAD ? "Alex" : "Steve";
			case "distance" -> "128m";
			case "block" -> net.minecraft.world.level.block.Blocks.CHEST.getName().getString();
			case "coords" -> "124 64 -318";
			default -> "";
		};
	}

	private void picture(GuiGraphics context, float alpha) {
		if (this.kind == Kind.WAYPOINT) {
			Waypoints.drawIcon(context, this.font, this.look.icon, this.sample(this.look.layer("name")), alpha);
		} else if (this.kind == Kind.MARKER) {
			Waypoints.drawIcon(context, this.font, "minecraft:chest", "C", alpha);
		} else {
			var skin = net.minecraft.client.resources.DefaultPlayerSkin.get(new java.util.UUID(0L, 0L));
			//? if <26.1.2 {
			net.minecraft.client.gui.components.PlayerFaceRenderer.draw(context, skin, 0, 0, MarkerLook.ICON, MarkerLook.argb(0xFFFFFF, alpha));
			//?} else {
			/*net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(context, skin, 0, 0, MarkerLook.ICON, MarkerLook.argb(0xFFFFFF, alpha));
			*///?}
		}
	}

	/** Place of a layer on the screen: x, y, width, height. */
	private float[] placed(Layer l) {
		// Markers in the world use the font of the game, not the one of the menu.
		MenuFont.suspended++;
		float[] box = this.look.box(this.font, l, this.sample(l), 1.0F);
		MenuFont.suspended--;
		float zoom = this.zoom();
		return new float[] {this.centerX() + box[0] * zoom, this.centerY() + box[1] * zoom, box[2] * zoom, box[3] * zoom};
	}

	private Layer layerAt(double mx, double my) {
		if (!Ui.inside(mx, my, this.canvasX, this.canvasY, this.canvasW, this.canvasH)) {
			return null;
		}

		for (int i = this.look.layers.size() - 1; i >= 0; i--) {
			Layer l = this.look.layers.get(i);
			float[] box = this.placed(l);
			if ((l.show != MarkerLook.NEVER || l == this.layer) && mx >= box[0] && mx < box[0] + box[2] && my >= box[1] && my < box[1] + box[3]) {
				return l;
			}
		}

		return null;
	}

	/** Keeps the layer within reach of the marker and pulls it to the middle line. */
	private void move(Layer l, float x, float y) {
		float limitX = this.canvasW / 2.0F / this.zoom();
		l.x = Math.max(-limitX, Math.min(limitX, Math.abs(x) <= SNAP ? 0.0F : Math.round(x)));
		float top = (this.canvasY - this.centerY()) / this.zoom();
		l.y = Math.max(top, Math.min(top + this.canvasH / this.zoom(), Math.abs(y) <= SNAP ? 0.0F : Math.round(y)));
	}

	private static String layerName(Layer l) {
		return Lang.t(switch (l.id) {
			case "icon" -> "Ikona";
			case "name" -> "Nazwa";
			case "distance" -> "Dystans";
			case "pointer" -> "Strzałka";
			case "block" -> "Blok";
			default -> "Współrzędne";
		});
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
		if (!this.frame.on && !Ui.embedded(this, this.parent)) {
			Ui.panel(context, Ui.PAD, Ui.PAD, this.width - 2 * Ui.PAD, this.height - 2 * Ui.PAD);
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
		if (!this.frame.on && !Ui.embedded(this, this.parent)) {
			context.drawString(this.font, this.title, this.leftX, Ui.PAD + 8, Theme.TEXT, false);
		}

		if (this.kind == Kind.WAYPOINT) {
			this.drawLooks(context, mouseX, mouseY);
		}

		this.drawLayers(context, mouseX, mouseY);
		this.drawControls(context, mouseX, mouseY);
		this.drawMarker(context, mouseX, mouseY);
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

	private void header(GuiGraphics context, String text, int x, int y) {
		context.drawString(this.font, Lang.t(text), x, y, Theme.TEXT_3, false);
	}

	private void row(GuiGraphics context, int x, int y, int w, boolean chosen, boolean hover) {
		if (chosen || hover) {
			Draw.roundExact(context, x, y, w, ROW - 1, 2, chosen ? Theme.alpha(Theme.ACCENT, 0x50) : Theme.SURFACE_2);
		}
	}

	private void drawLooks(GuiGraphics context, int mouseX, int mouseY) {
		this.header(context, "Style", this.leftX, this.listY - 10);
		List<MarkerLook> looks = this.store().all();
		for (int i = 0; i < this.shownLooks() && i + this.firstLook < looks.size(); i++) {
			MarkerLook entry = looks.get(i + this.firstLook);
			int y = this.listY + i * ROW;
			this.row(context, this.leftX, y, this.leftW, entry == this.look, Ui.inside(mouseX, mouseY, this.leftX, y, this.leftW, ROW));
			int color = entry.id.isEmpty() ? Modules.WAYPOINTS.color.argb() : entry.color.argb();
			context.fill(this.leftX + 3, y + 3, this.leftX + 10, y + 10, color);
			String key = entry.id.isEmpty() ? "" : entry.key < 0 ? "" : ModuleKeys.name(entry.key);
			int keyW = key.isEmpty() ? 0 : this.font.width(key) + 6;
			context.drawString(this.font, Ui.ellipsis(this.font, entry.id.isEmpty() ? Lang.t("Domyślny") : entry.name, this.leftW - 20 - keyW), this.leftX + 14, y + 3, Theme.TEXT, false);
			if (keyW > 0) {
				context.drawString(this.font, key, this.leftX + this.leftW - keyW + 2, y + 3, Theme.TEXT_3, false);
			}
		}

		// A bar only when there is more than fits.
		if (looks.size() > this.shownLooks()) {
			int h = this.shownLooks() * ROW;
			int bar = Math.max(8, h * this.shownLooks() / looks.size());
			int y = this.listY + (h - bar) * this.firstLook / Math.max(1, looks.size() - this.shownLooks());
			context.fill(this.leftX + this.leftW, y, this.leftX + this.leftW + 1, y + bar, Theme.TEXT_3);
		}

		Ui.field(context, this.leftX, this.name.getY() - 4, this.leftW, 16, this.getFocused() == this.name, false);
	}

	private void drawLayers(GuiGraphics context, int mouseX, int mouseY) {
		this.header(context, "Warstwy", this.leftX, this.layersY - 10);
		for (int i = 0; i < this.look.layers.size(); i++) {
			Layer l = this.look.layers.get(i);
			int y = this.layersY + i * ROW;
			this.row(context, this.leftX, y, this.leftW, l == this.layer, Ui.inside(mouseX, mouseY, this.leftX, y, this.leftW, ROW));
			context.drawString(this.font, Ui.ellipsis(this.font, layerName(l), this.leftW - 24), this.leftX + 4, y + 3, l.show == MarkerLook.NEVER ? Theme.TEXT_3 : Theme.TEXT, false);
			ModuleIcons.drawSized(context, ModuleIcons.texture(l.show == MarkerLook.NEVER ? "tool_eye_off" : "tool_eye"), this.leftX + this.leftW - 14, y + 1, 11,
				l.show == MarkerLook.ALWAYS ? Theme.TEXT : Theme.TEXT_3);
			if (Ui.inside(mouseX, mouseY, this.leftX + this.leftW - 16, y, 16, ROW)) {
				Tip.offer(Lang.t(SHOW_NAMES[l.show]));
			}
		}
	}

	private int sliderX() {
		return this.rightX + this.rightW - 54;
	}

	private void drawControls(GuiGraphics context, int mouseX, int mouseY) {
		this.header(context, layerName(this.layer), this.rightX, this.controls.get(0).y - 12);
		for (Control control : this.controls) {
			int y = control.y;
			boolean hover = Ui.inside(mouseX, mouseY, this.rightX, y, this.rightW, CONTROL - 1);
			int right = this.rightX + this.rightW;
			int room = this.rightW - 4;
			if (control.value != null) {
				Ui.slider(context, this.sliderX(), y + 6, 50, (control.value.get() - control.min) / (control.max - control.min), Theme.ACCENT);
				room = this.sliderX() - 6 - this.rightX;
			} else if (control.on != null) {
				Draw.toggle(context, right - 22, y + 3, control.on.getAsBoolean() ? 1.0F : 0.0F);
				room -= 26;
			} else if (control.color != null) {
				context.fill(right - 22, y + 3, right - 2, y + 13, Theme.BORDER_STRONG | 0xFF000000);
				context.fill(right - 21, y + 4, right - 3, y + 12, control.color.getAsInt());
				room -= 26;
			} else {
				String text = control.text.get();
				int w = this.font.width(text) + 10;
				Draw.roundExact(context, right - w, y + 1, w, 14, 3, hover ? Theme.SURFACE_HOVER : Theme.SURFACE_3);
				context.drawString(this.font, text, right - w + 5, y + 4, Theme.TEXT, false);
				room -= w + 4;
			}

			String label = Lang.t(control.label);
			if (control.value != null) {
				String value = control.text.get();
				// The value matters more than the end of the label.
				label = Ui.ellipsis(this.font, label, room - this.font.width(value) - 4);
				context.drawString(this.font, value, this.rightX + room - this.font.width(value), y + 4, Theme.TEXT_3, false);
			}

			context.drawString(this.font, Ui.ellipsis(this.font, label, room), this.rightX, y + 4, hover ? Theme.TEXT : Theme.TEXT_2, false);
			if (hover && this.font.width(Lang.t(control.label)) > room - (control.value != null ? this.font.width(control.text.get()) + 4 : 0)) {
				Tip.offer(Lang.t(control.label));
			}
		}
	}

	private void drawMarker(GuiGraphics context, int mouseX, int mouseY) {
		context.enableScissor(this.canvasX, this.canvasY, this.canvasX + this.canvasW, this.canvasY + this.canvasH);
		WorldShot.scene(context, this.canvasX, this.canvasY, this.canvasW, this.canvasH);
		float zoom = this.zoom();
		context.pose().pushMatrix();
		context.pose().translate(this.centerX(), this.centerY());
		context.pose().scale(zoom, zoom);
		int color = this.sampleColor();
		MenuFont.suspended++;
		for (Layer l : this.look.layers) {
			// A hidden layer shows up faintly while it is chosen, so it can be placed before it is switched on.
			if (l.show != MarkerLook.NEVER || l == this.layer) {
				this.look.drawLayer(context, this.font, l, color, this.sample(l), this::picture, 0.0, 0.0, 1.0F, l.show == MarkerLook.NEVER ? 0.35F : 1.0F);
			}
		}

		MenuFont.suspended--;
		context.pose().popMatrix();
		Layer hovered = this.dragging != null ? this.dragging : this.layerAt(mouseX, mouseY);
		for (Layer l : new Layer[] {hovered == this.layer ? null : hovered, this.layer}) {
			if (l != null) {
				float[] box = this.placed(l);
				Draw.outlineExact(context, Math.round(box[0]) - 2, Math.round(box[1]) - 2, Math.round(box[2]) + 4, Math.round(box[3]) + 4, 0, l == this.layer ? Theme.ACCENT : 0x80FFFFFF);
			}
		}

		String hint = Lang.t("Przeciągnij warstwę  ·  kółko: rozmiar  ·  strzałki: 1 px");
		if (this.font.width(hint) > this.canvasW - 12) {
			hint = Ui.ellipsis(this.font, hint.substring(0, hint.lastIndexOf('·')).strip(), this.canvasW - 12);
		}

		int w = this.font.width(hint) + 8;
		context.fill(this.canvasX + (this.canvasW - w) / 2, this.canvasY + this.canvasH - 14, this.canvasX + (this.canvasW + w) / 2, this.canvasY + this.canvasH - 2, 0x90000000);
		context.drawString(this.font, hint, this.canvasX + (this.canvasW - w) / 2 + 4, this.canvasY + this.canvasH - 12, 0xFFFFFFFF, false);
		context.disableScissor();
	}

	// --- input ---

	private void slide(double mx) {
		Control c = this.sliding;
		float at = (float) Math.max(0.0, Math.min(1.0, (mx - this.sliderX()) / 50.0));
		c.change.accept(Math.round((c.min + at * (c.max - c.min)) / c.step) * c.step);
	}

	private void choose(Layer l) {
		if (this.layer != l) {
			this.layer = l;
			this.rebuildWidgets();
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		int button = SettingsScreen.button(click);
		if (this.waitingForKey && button > 1) {
			this.setKey(ModuleKeys.MOUSE + button);
			return true;
		}

		if (this.frame.click(this, mx, my)) {
			return true;
		}

		if (button != 0) {
			return super.mouseClicked(click, doubled);
		}

		List<MarkerLook> looks = this.store().all();
		for (int i = 0; this.kind == Kind.WAYPOINT && i < this.shownLooks() && i + this.firstLook < looks.size(); i++) {
			if (Ui.inside(mx, my, this.leftX, this.listY + i * ROW, this.leftW, ROW)) {
				Ui.click();
				String layerId = this.layer.id;
				this.open(Kind.WAYPOINT, looks.get(i + this.firstLook).id);
				this.layer = this.look.layer(layerId);
				this.draggedLook = this.look.id.isEmpty() ? null : this.look;
				this.rebuildWidgets();
				return true;
			}
		}

		for (int i = 0; i < this.look.layers.size(); i++) {
			if (Ui.inside(mx, my, this.leftX, this.layersY + i * ROW, this.leftW, ROW)) {
				Ui.click();
				Layer l = this.look.layers.get(i);
				if (mx >= this.leftX + this.leftW - 16) {
					l.show = (l.show + 1) % SHOW_NAMES.length;
				}

				this.layer = l;
				this.changed();
				return true;
			}
		}

		for (Control control : this.controls) {
			if (Ui.inside(mx, my, this.rightX, control.y, this.rightW, CONTROL - 1)) {
				if (control.value != null) {
					if (mx >= this.sliderX() - 4) {
						this.sliding = control;
						this.slide(mx);
					}
				} else {
					Ui.click();
					control.click.run();
					this.store().save();
				}

				return true;
			}
		}

		Layer hit = this.layerAt(mx, my);
		if (hit != null) {
			this.choose(hit);
			this.dragging = hit;
			this.grabX = (float) mx / this.zoom() - hit.x;
			this.grabY = (float) my / this.zoom() - hit.y;
			return true;
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
		if (this.sliding != null) {
			this.slide(click.x());
			return true;
		}

		if (this.dragging != null) {
			this.move(this.dragging, (float) click.x() / this.zoom() - this.grabX, (float) click.y() / this.zoom() - this.grabY);
			return true;
		}

		if (this.draggedLook != null) {
			// The default look stays first.
			List<MarkerLook> looks = this.store().all();
			int to = Math.max(1, Math.min(looks.size() - 1, this.firstLook + (int) Math.floor((click.y() - this.listY) / ROW)));
			if (looks.indexOf(this.draggedLook) != to) {
				looks.remove(this.draggedLook);
				looks.add(to, this.draggedLook);
			}

			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent click) {
		if (this.sliding != null || this.dragging != null || this.draggedLook != null) {
			this.sliding = null;
			this.dragging = null;
			this.draggedLook = null;
			this.store().save();
		}

		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		float step = (float) Math.signum(verticalAmount);
		if (this.kind == Kind.WAYPOINT && Ui.inside(mouseX, mouseY, this.leftX, this.listY, this.leftW, this.shownLooks() * ROW)) {
			this.firstLook = Math.max(0, Math.min(this.store().all().size() - this.shownLooks(), this.firstLook - (int) step));
			return true;
		}

		Layer hit = this.layerAt(mouseX, mouseY);
		if (hit != null) {
			this.choose(hit);
			hit.scale = Math.max(0.5F, Math.min(3.0F, Math.round((hit.scale + step * 0.1F) * 20.0F) / 20.0F));
			this.store().save();
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		int key = input.key();
		if (this.waitingForKey) {
			// Escape clears the key, like everywhere in the menu.
			this.setKey(key == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE ? -1 : key);
			return true;
		}

		int dx = key == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT ? 1 : key == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT ? -1 : 0;
		int dy = key == com.mojang.blaze3d.platform.InputConstants.KEY_DOWN ? 1 : key == com.mojang.blaze3d.platform.InputConstants.KEY_UP ? -1 : 0;
		if ((dx != 0 || dy != 0) && !(this.getFocused() instanceof EditBox)) {
			this.layer.x += dx;
			this.layer.y += dy;
			this.store().save();
			return true;
		}

		return super.keyPressed(input);
	}

	/** Also when another page of the menu takes the place of this one. */
	@Override
	public void removed() {
		this.store().save();
		super.removed();
	}

	@Override
	public void onClose() {
		Ui.back(this, this.parent);
	}

	/** For the test: the middle of a layer on the screen. */
	public double[] layerForTest(String id) {
		float[] box = this.placed(this.look.layer(id));
		return new double[] {box[0] + box[2] / 2.0F, box[1] + box[3] / 2.0F};
	}

	public float zoomForTest() {
		return this.zoom();
	}
}
