package pl.kerf.project.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;

/**
 * Look of the things that stand in the world: waypoints, pings and heads of party members. A look is a few layers (icon, name,
 * distance...), each with its own place, size, background and frame, and a rule when it is shown.
 */
public final class MarkerLook {
	public static final int NEVER = 0;
	public static final int AIM = 1;
	public static final int ALWAYS = 2;
	/** Side of the icon in pixels at the scale of 1. */
	public static final int ICON = 16;

	public enum Kind {
		WAYPOINT("icon", "name", "distance", "pointer"),
		MARKER("icon", "name", "distance", "block", "coords"),
		HEAD("icon", "name", "distance");

		private final String[] ids;

		Kind(String... ids) {
			this.ids = ids;
		}
	}

	/** x and y is the middle of the layer, counted from the marked place. */
	public static final class Layer {
		public final String id;
		public int show = NEVER;
		public float x;
		public float y;
		public float scale = 1.0F;
		public int padding = 2;
		public boolean fill = true;
		/** The background takes the color of the marker instead of {@link #color}. */
		public boolean ownFill;
		public boolean border;
		public int opacity = 45;
		public final Setting.Color color = new Setting.Color("c", "Kolor tła", 0xFF000000, false);
		public final Setting.Color text = new Setting.Color("t", "Kolor tekstu", 0xFFFFFFFF, false);

		private Layer(String id) {
			this.id = id;
		}

		public boolean icon() {
			return this.id.equals("icon");
		}

		public boolean pointer() {
			return this.id.equals("pointer");
		}

		private Layer at(int show, float x, float y) {
			this.show = show;
			this.x = x;
			this.y = y;
			return this;
		}

		private int contentW(Font font, String text) {
			return this.icon() ? ICON : this.pointer() ? 9 : font.width(text) + 1;
		}

		private int contentH() {
			return this.icon() ? ICON : this.pointer() ? 5 : 8;
		}

		/** Text needs a bit more room on its sides than above and below. */
		private int padX() {
			return this.icon() || this.pointer() || this.padding == 0 ? this.padding : this.padding + 1;
		}

		public float width(Font font, String text) {
			return (this.contentW(font, text) + 2 * this.padX()) * this.scale;
		}

		public float height() {
			return (this.contentH() + 2 * this.padding) * this.scale;
		}
	}

	/** Empty for the look that everything uses until it gets another one. */
	public final String id;
	public String name;
	/** Key that puts a waypoint with this look, in the codes of the mod; -1 = none. */
	public int key = -1;
	/** Icon of waypoints put with the key, see Waypoints.Point. */
	public String icon = "";
	public final Setting.Color color = new Setting.Color("m", "Kolor punktu", 0xFF55FFFF, false);
	public final List<Layer> layers = new ArrayList<>();

	private MarkerLook(Kind kind, String id, String name) {
		this.id = id;
		this.name = name;
		for (String layer : kind.ids) {
			this.layers.add(new Layer(layer));
		}

		this.resetLayers(kind);
	}

	/** Look with the default layers: a see-through icon in a frame and a short text under it, details only when they are switched on. */
	public static MarkerLook create(Kind kind, String id, String name) {
		return new MarkerLook(kind, id, name);
	}

	public void resetLayers(Kind kind) {
		this.layers.clear();
		for (String id : kind.ids) {
			this.layers.add(new Layer(id));
		}

		Layer icon = this.layer("icon").at(ALWAYS, 0.0F, 0.0F);
		Layer name = this.layer("name").at(AIM, 0.0F, 18.0F);
		Layer distance = this.layer("distance").at(AIM, 0.0F, 32.0F);
		if (kind == Kind.HEAD) {
			icon.opacity = 100;
			icon.padding = 1;
			this.headSize(11.0F);
			return;
		}

		icon.border = true;
		name.border = true;
		if (kind == Kind.WAYPOINT) {
			Layer pointer = this.layer("pointer").at(NEVER, 0.0F, 42.0F);
			pointer.fill = false;
			pointer.padding = 0;
		} else {
			this.layer("block").at(NEVER, 0.0F, 46.0F);
			this.layer("coords").at(NEVER, 0.0F, 60.0F);
		}
	}

	/** Size of the head in pixels, together with its thin dark edge; the nick goes right above it and the distance right below. */
	public void headSize(float size) {
		Layer icon = this.layer("icon");
		icon.scale = Math.max(0.5F, size / (ICON + 2 * icon.padding));
		this.layer("name").y = -size / 2.0F - 9.0F;
		this.layer("distance").y = size / 2.0F + 9.0F;
	}

	public Layer layer(String id) {
		for (Layer layer : this.layers) {
			if (layer.id.equals(id)) {
				return layer;
			}
		}

		return this.layers.get(0);
	}

	/** Draws the picture of the icon layer in a square of {@link #ICON} pixels. */
	public interface Picture {
		void draw(GuiGraphics context, float alpha);
	}

	/**
	 * Draws the marker with its place at (x, y). grow = size of the icon (the text keeps its size, so it stays sharp, and moves with the
	 * edge of the icon), hover = 0..1 how far the texts shown on aim are visible, pinned = only the icon, for a marker on the edge of the screen.
	 */
	public void draw(GuiGraphics context, Font font, int color, Function<String, String> texts, Picture picture, double x, double y, float grow, float alpha, float hover, boolean pinned) {
		for (Layer layer : this.layers) {
			float a = alpha * (layer.show == ALWAYS ? 1.0F : layer.show == AIM ? hover : 0.0F);
			if (a < 0.04F || pinned && !layer.icon()) {
				continue;
			}

			this.drawLayer(context, font, layer, color, layer.icon() || layer.pointer() ? "" : texts.apply(layer.id), picture, x, y, grow, a);
		}
	}

	/** Left top corner and size of a layer for a marker at (0, 0). */
	public float[] box(Font font, Layer layer, String text, float grow) {
		float k = layer.icon() ? grow : 1.0F;
		float w = layer.width(font, text) * k;
		float h = layer.height() * k;
		float x = layer.x;
		float y = layer.y;
		if (!layer.icon()) {
			float push = this.layer("icon").height() / 2.0F * (grow - 1.0F);
			if (Math.abs(y) >= Math.abs(x)) {
				y += Math.signum(y) * push;
			} else {
				x += Math.signum(x) * push;
			}
		}

		return new float[] {x - w / 2.0F, y - h / 2.0F, w, h};
	}

	/** Rounds to a pixel of the screen, not of the GUI: a marker moves smoothly and stays sharp. */
	public static float snap(double value) {
		double scale = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
		return (float) (Math.round(value * scale) / scale);
	}

	public void drawLayer(GuiGraphics context, Font font, Layer layer, int color, String text, Picture picture, double x, double y, float grow, float alpha) {
		if (text == null || text.isEmpty() && !layer.icon() && !layer.pointer()) {
			return;
		}

		float[] box = this.box(font, layer, text, grow);
		float scale = layer.icon() ? layer.scale * grow : layer.scale;
		int padX = layer.padX();
		int w = layer.contentW(font, text) + 2 * padX;
		int h = layer.contentH() + 2 * layer.padding;
		context.pose().pushMatrix();
		context.pose().translate(snap(x) + snap(box[0]), snap(y) + snap(box[1]));
		context.pose().scale(scale, scale);
		int edge = layer.border ? 1 : 0;
		if (layer.fill) {
			context.fill(edge, edge, w - edge, h - edge, argb(layer.ownFill ? dark(color) : layer.color.rgb(), alpha * layer.opacity / 100.0F));
		}

		if (layer.border) {
			int frame = argb(color, alpha * 0.9F);
			context.fill(0, 0, w, 1, frame);
			context.fill(0, h - 1, w, h, frame);
			context.fill(0, 1, 1, h - 1, frame);
			context.fill(w - 1, 1, w, h - 1, frame);
		}

		if (layer.icon()) {
			context.pose().translate(padX, layer.padding);
			picture.draw(context, alpha);
		} else if (layer.pointer()) {
			for (int row = 0; row < 5; row++) {
				context.fill(padX + row, layer.padding + row, padX + 9 - row, layer.padding + row + 1, argb(color, alpha));
			}
		} else {
			context.drawString(font, text, padX + 1, layer.padding, argb(layer.text.rgb(), alpha), true);
		}

		context.pose().popMatrix();
	}

	/** Half of the light of the color: white text stays readable even on yellow. */
	private static int dark(int color) {
		return color >> 1 & 0x7F7F7F;
	}

	/** One big letter instead of a picture. */
	public static void letter(GuiGraphics context, Font font, String letter, float alpha) {
		context.pose().pushMatrix();
		context.pose().translate((ICON - (font.width(letter) - 1) * 1.5F) / 2.0F, 3.0F);
		context.pose().scale(1.5F, 1.5F);
		context.drawString(font, letter, 0, 0, argb(0xFFFFFF, alpha), true);
		context.pose().popMatrix();
	}

	/** Arrow and distance of a marker pinned to the edge of the screen; half = half of the icon. */
	public static void pin(GuiGraphics context, Font font, double x, double y, double dirX, double dirY, float half, float alpha, int color, String text) {
		double offset = half + 6.0;
		context.pose().pushMatrix();
		context.pose().translate((float) (x + dirX * offset), (float) (y + dirY * offset));
		context.pose().rotate((float) Math.atan2(dirX, -dirY));
		for (int row = 0; row < 5; row++) {
			context.fill(-row, -4 + row, row + 1, -3 + row, argb(color, alpha));
		}

		context.pose().popMatrix();
		if (alpha >= 0.04F) {
			context.pose().pushMatrix();
			context.pose().translate(snap(x) - font.width(text) / 2, snap(y + half + 3.0));
			context.drawString(font, text, 0, 0, argb(0xFFFFFF, alpha), true);
			context.pose().popMatrix();
		}
	}

	public static int argb(int rgb, float alpha) {
		return Math.max(0, Math.min(255, Math.round(alpha * 255.0F))) << 24 | rgb & 0xFFFFFF;
	}

	public static String distance(double blocks) {
		return blocks >= 1000.0 ? String.format(Locale.ROOT, "%.1fkm", blocks / 1000.0) : Math.round(blocks) + "m";
	}

	/** Icons get a bit smaller far away, but stay readable. */
	public static float farScale(double distance) {
		return (float) (1.0 - 0.25 * Math.max(0.0, Math.min(1.0, (distance - 16.0) / 384.0)));
	}

	// ---------- aiming ----------

	private static final int AIM_RADIUS = 14;
	private static Object aimed;
	private static Object nearest;
	private static double nearestDistance;

	/** Starts a frame: what was the closest to the crosshair in the last one is the only marker that shows its details. */
	public static void frame() {
		aimed = nearest;
		nearest = null;
		nearestDistance = Double.MAX_VALUE;
		PINNED.clear();
	}

	public static final int PIN_MARGIN = 28;
	public static final int PIN_MARGIN_BOTTOM = 66;
	private static final int PIN_STEP = 36;
	/** Places on the edge of the screen taken in this frame, by pings and waypoints together. */
	private static final List<double[]> PINNED = new ArrayList<>();

	/** The closest free place along the edge for a marker pinned at (x, y). It slides there while the arrow fades in, so nothing jumps. */
	public static double[] pinPlace(double x, double y, float arrow, int sw, int sh) {
		boolean side = x <= PIN_MARGIN + 1 || x >= sw - PIN_MARGIN - 1;
		double[] at = {x, y};
		for (int i = 1; i < 24 && PINNED.stream().anyMatch(t -> Math.abs(t[0] - at[0]) < PIN_STEP - 1 && Math.abs(t[1] - at[1]) < PIN_STEP - 1); i++) {
			int step = (i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * PIN_STEP;
			at[0] = side ? x : Math.max(PIN_MARGIN, Math.min(sw - PIN_MARGIN, x + step));
			at[1] = side ? Math.max(PIN_MARGIN, Math.min(sh - PIN_MARGIN_BOTTOM, y + step)) : y;
		}

		PINNED.add(at);
		return new double[] {x + (at[0] - x) * arrow, y + (at[1] - y) * arrow};
	}

	/** dx, dy = distance from the crosshair on the screen. */
	public static boolean aimed(Object marker, double dx, double dy, float half) {
		double distance = dx * dx + dy * dy;
		if (Math.max(Math.abs(dx), Math.abs(dy)) <= half + AIM_RADIUS && distance < nearestDistance) {
			nearest = marker;
			nearestDistance = distance;
		}

		return marker.equals(aimed);
	}

	// ---------- saving ----------

	/** Looks of one kind, kept as JSON in a hidden setting; an empty setting means the defaults. The first look is always the default one. */
	public static final class Store {
		public final Kind kind;
		private final Setting.Str data;
		private final Supplier<List<MarkerLook>> defaults;
		private List<MarkerLook> looks;
		private String from;

		public Store(Kind kind, Setting.Str data, Supplier<List<MarkerLook>> defaults) {
			this.kind = kind;
			this.data = data;
			this.defaults = defaults;
		}

		public List<MarkerLook> all() {
			String source = this.data.get();
			if (this.looks == null || !source.equals(this.from)) {
				this.looks = source.isEmpty() ? new ArrayList<>(this.defaults.get()) : this.parse(source);
				this.from = source;
			}

			return this.looks;
		}

		/** Another profile: the defaults come from its own old settings. */
		public void forget() {
			this.looks = null;
		}

		public MarkerLook get(String id) {
			for (MarkerLook look : this.all()) {
				if (look.id.equals(id)) {
					return look;
				}
			}

			return this.all().get(0);
		}

		public MarkerLook add(String name) {
			int number = this.all().size();
			while (this.has("s" + number)) {
				number++;
			}

			MarkerLook look = new MarkerLook(this.kind, "s" + number, name);
			this.all().add(look);
			return look;
		}

		private boolean has(String id) {
			return this.all().stream().anyMatch(look -> look.id.equals(id));
		}

		public void save() {
			JsonArray array = new JsonArray();
			for (MarkerLook look : this.all()) {
				array.add(look.write());
			}

			this.data.set(array.toString());
			this.from = this.data.get();
			ConfigManager.save();
		}

		private List<MarkerLook> parse(String source) {
			List<MarkerLook> list = new ArrayList<>();
			try {
				for (JsonElement element : JsonParser.parseString(source).getAsJsonArray()) {
					list.add(read(this.kind, element.getAsJsonObject()));
				}
			} catch (RuntimeException e) {
				list.clear();
			}

			return list.isEmpty() || !list.get(0).id.isEmpty() ? new ArrayList<>(this.defaults.get()) : list;
		}
	}

	private JsonObject write() {
		JsonObject o = new JsonObject();
		o.addProperty("i", this.id);
		o.addProperty("n", this.name);
		o.addProperty("k", this.key);
		o.addProperty("p", this.icon);
		o.addProperty("c", this.color.argb());
		JsonArray array = new JsonArray();
		for (Layer layer : this.layers) {
			JsonObject l = new JsonObject();
			l.addProperty("i", layer.id);
			l.addProperty("s", layer.show);
			l.addProperty("x", layer.x);
			l.addProperty("y", layer.y);
			l.addProperty("z", layer.scale);
			l.addProperty("d", layer.padding);
			l.addProperty("f", layer.fill);
			l.addProperty("w", layer.ownFill);
			l.addProperty("b", layer.border);
			l.addProperty("a", layer.opacity);
			l.addProperty("c", layer.color.argb());
			l.addProperty("t", layer.text.argb());
			array.add(l);
		}

		o.add("l", array);
		return o;
	}

	private static MarkerLook read(Kind kind, JsonObject o) {
		MarkerLook look = new MarkerLook(kind, o.get("i").getAsString(), o.get("n").getAsString());
		look.key = o.get("k").getAsInt();
		look.icon = o.get("p").getAsString();
		look.color.set(o.get("c").getAsInt());
		for (JsonElement element : o.getAsJsonArray("l")) {
			JsonObject l = element.getAsJsonObject();
			Layer layer = look.layer(l.get("i").getAsString());
			if (!layer.id.equals(l.get("i").getAsString())) {
				continue;
			}

			layer.show = Math.max(NEVER, Math.min(ALWAYS, l.get("s").getAsInt()));
			layer.x = l.get("x").getAsFloat();
			layer.y = l.get("y").getAsFloat();
			layer.scale = Math.max(0.5F, Math.min(3.0F, l.get("z").getAsFloat()));
			layer.padding = Math.max(0, Math.min(8, l.get("d").getAsInt()));
			layer.fill = l.get("f").getAsBoolean();
			layer.ownFill = l.get("w").getAsBoolean();
			layer.border = l.get("b").getAsBoolean();
			layer.opacity = Math.max(0, Math.min(100, l.get("a").getAsInt()));
			layer.color.set(l.get("c").getAsInt());
			layer.text.set(l.get("t").getAsInt());
		}

		return look;
	}
}
