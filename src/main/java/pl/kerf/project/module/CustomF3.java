package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;

/**
 * Własny ekran F3: te same dane co w grze, ale podzielone na bloki (FPS, XYZ, pamięć...), które ustawiasz w edytorze
 * gdzie chcesz. Każdy blok ma własny rozmiar i kolory etykiety i wartości (domyślnie jak w BetterF3). Linie, dla których
 * nie ma bloku, nie są pokazywane. Linie rozpoznajemy po początku tekstu, więc działa to też na liniach z innych modów (grupa "Other").
 */
public final class CustomF3 extends Module {
	private static final int AXIS_X = 0xFF5555;
	private static final int AXIS_Y = 0x55FF55;
	private static final int AXIS_Z = 0x5555FF;
	/** Rozmiar ekranu (w pikselach GUI), względem którego liczony jest domyślny układ. */
	private static final int REF_H = 240;
	private static final int SEPARATOR = 0xAAAAAA;
	private static final String OTHER = "other";

	/** Jedna grupa linii: rozpoznawanie, domyślne kolory i przykładowe linie do edytora. */
	public record Group(String id, String label, Pattern match, int defLabel, int defValue, List<String> sample) {
	}

	/** Kawałek linii w jednym kolorze (RGB). */
	public record Segment(String text, int rgb) {
	}

	/** Linia do narysowania: kawałki w kolorach. */
	public record Line(List<Segment> segments) {
		public String text() {
			StringBuilder all = new StringBuilder();
			for (Segment segment : this.segments) {
				all.append(segment.text());
			}

			return all.toString();
		}
	}

	/**
	 * Blok na ekranie. Pozycja to ułamek wolnego miejsca (fx = 0 przy lewej ścianie, 1 przy prawej), więc blok przyklejony
	 * do ściany zostaje przy niej przy każdej wielkości okna. Każdy rodzaj tekstu w linii ma własny kolor.
	 */
	public static final class Block {
		public String group;
		public float fx;
		public float fy;
		public float scale = 1.0F;
		public final Setting.Color label = color("Kolor etykiety", 0);
		public final Setting.Color number = color("Kolor liczb", 0);
		public final Setting.Color text = color("Kolor tekstu", 0);
		public final Setting.Color separator = color("Kolor separatorów", SEPARATOR);
		public final Setting.Color axisX = color("Kolor osi X", AXIS_X);
		public final Setting.Color axisY = color("Kolor osi Y", AXIS_Y);
		public final Setting.Color axisZ = color("Kolor osi Z", AXIS_Z);

		public Block(String group, float fx, float fy, float scale) {
			this.group = group;
			this.fx = fx;
			this.fy = fy;
			this.scale = scale;
			this.resetColors();
		}

		private static Setting.Color color(String label, int rgb) {
			return new Setting.Color("c", label, 0xFF000000 | rgb, false);
		}

		/** Wszystkie kolory bloku w stałej kolejności (zapis w JSON-ie). */
		public Setting.Color[] colors() {
			return new Setting.Color[] {this.label, this.number, this.text, this.separator, this.axisX, this.axisY, this.axisZ};
		}

		/** Domyślne kolory grupy bloku. */
		public void resetColors() {
			Group def = group(this.group);
			boolean fps = def.id().equals("fps");
			this.label.set(0xFF000000 | def.defLabel());
			this.number.set(0xFF000000 | def.defValue());
			this.text.set(0xFF000000 | (fps ? def.defLabel() : def.defValue()));
			this.separator.set(0xFF000000 | SEPARATOR);
			this.axisX.set(0xFF000000 | AXIS_X);
			this.axisY.set(0xFF000000 | AXIS_Y);
			this.axisZ.set(0xFF000000 | AXIS_Z);
		}

		public Block copy() {
			Block copy = new Block(this.group, this.fx, this.fy, this.scale);
			for (int i = 0; i < this.colors().length; i++) {
				copy.colors()[i].set(this.colors()[i].get());
			}

			return copy;
		}
	}

	public static final List<Group> GROUPS = List.of(
		new Group("fps", "FPS", Pattern.compile("^\\d+ fps.*"), 0x55FFFF, 0x55FF55, List.of("144 fps T: inf vsync fancy-clouds")),
		new Group("xyz", "XYZ", Pattern.compile("^XYZ:.*"), 0xFFAA00, 0xFFFF55, List.of("XYZ: 124.500 / 64.00000 / -318.250")),
		new Group("block", "Block", Pattern.compile("^Block:.*"), 0xFF5555, 0xFFFF55, List.of("Block: 124 64 -319")),
		new Group("chunk", "Chunk", Pattern.compile("^(Chunk:|Section-relative:).*"), 0x55FF55, 0xFFFF55, List.of("Chunk: 12 0 15 [7 4 in r.0.-1.mca]", "Section-relative: 07 04 15")),
		new Group("facing", "Facing", Pattern.compile("^Facing:.*"), 0x55FFFF, 0xFFFF55, List.of("Facing: east (Towards positive X) (90.0 / 0.0)")),
		new Group("biome", "Biome", Pattern.compile("^Biome:.*"), 0x55FF55, 0xFFFFFF, List.of("Biome: minecraft:plains")),
		new Group("light", "Light", Pattern.compile("^(Client Light:|Server Light:|CH S|SH S|Local Difficulty:).*"), 0x55FFFF, 0xFFFF55,
			List.of("Client Light: 15 (15 sky, 0 block)", "Server Light: (15 sky, 0 block)", "Local Difficulty: 1.50 // 0.00 (Day 2)")),
		new Group("target", "Looking at", Pattern.compile("^(Targeted Block:|Targeted Fluid:|Targeted Entity).*"), 0x55AAFF, 0xFFFF55,
			List.of("Targeted Block: 124, 63, -319", "minecraft:grass_block", "#minecraft:dirt")),
		new Group("memory", "Memory", Pattern.compile("^(Mem:|Allocation rate:|Allocated:).*"), 0xFFAA00, 0xFFFF55,
			List.of("Mem: 41% 2514/6144MB", "Allocation rate: 120MB/s", "Allocated: 55% 3400MB")),
		new Group("system", "System", Pattern.compile("^(Java:|CPU:|Display:|GPU|OpenGL|Vulkan|NVIDIA|AMD|Intel|Mesa).*"), 0xFFAA00, 0xFFFF55,
			List.of("Java: 25.0.5 64bit", "CPU: 12x AMD Ryzen 5 PRO 4650G", "Display: 1920x1080 (NVIDIA)", "NVIDIA GeForce RTX 3050")),
		new Group("stats", "World stats", Pattern.compile("^(C:|E:|P:|T:|B:|Filtering:|Integrated server|Client Chunk Cache|Server Chunk Cache|minecraft:|Sounds:|Chunk generation).*"), 0x55FFFF, 0xFFFF55,
			List.of("Integrated server @ 1.4/50.0 ms", "C: 412/1200 (s) D: 12", "E: 42/220, SD: 12", "P: 31. T: 142")),
		new Group("help", "Help", Pattern.compile("^(Debug charts:|To edit:).*"), 0x55FFFF, 0xFF5555, List.of("Debug charts: [F3+1] Profiler hidden", "To edit: press [F3+F6]")),
		new Group("version", "Version", Pattern.compile("^Minecraft .*"), 0xAAAAAA, 0xFFFFFF, List.of("Minecraft 1.21.11 (1.21.11/vanilla)")),
		new Group(OTHER, "Other", Pattern.compile(".*"), 0x55FFFF, 0xFFFF55, List.of("[Fabric] Active renderer: Indigo"))
	);

	/** Układ zapisany jako JSON; pusty = układ domyślny. */
	private final Setting.Str layout = this.add(new Setting.Str("layout", "Układ", "")).hide();
	private final Setting.Bool background = this.add(new Setting.Bool("background", "Tło bloków", true));
	private final Setting.Color backgroundColor = this.add(new Setting.Color("background_color", "Kolor tła", 0x90505050, true));
	/** Ostatnie prawdziwe linie F3 (id grupy -> linie); edytor pokazuje je zamiast przykładów. */
	private java.util.Map<String, List<String>> live = java.util.Map.of();
	private List<Block> blocks;
	private String loadedFrom;

	CustomF3() {
		super("custom_f3", "Custom F3", "Własny ekran F3: ułóż bloki (FPS, XYZ, pamięć...) gdzie chcesz, zmieniaj ich rozmiar i kolory w osobnym edytorze.", Category.HUD, false);
		this.preview = false;
	}

	/** Zapamiętuje prawdziwe linie F3 z tej klatki (wołane przy każdym rysowaniu F3, także przy wyłączonym module). */
	public void capture(List<String> vanilla) {
		this.live = split(vanilla);
	}

	/** Linie grupy do pokazania w edytorze: prawdziwe, jeśli F3 był już otwarty i grupa coś ma, inaczej przykład. */
	public List<String> linesFor(String group) {
		List<String> real = this.live.get(group);
		return real == null || real.isEmpty() ? group(group).sample() : real;
	}

	/** Kolor tła pod blokami (ARGB); 0, gdy tło jest wyłączone. */
	public int backgroundArgb() {
		return this.background.on() ? this.backgroundColor.argb() : 0;
	}

	public static Group group(String id) {
		for (Group group : GROUPS) {
			if (group.id().equals(id)) {
				return group;
			}
		}

		return GROUPS.get(GROUPS.size() - 1);
	}

	/** Bloki ekranu F3 (zmieniane w edytorze, zapis przez {@link #save}). */
	public List<Block> blocks() {
		String json = this.layout.get();
		if (this.blocks == null || !json.equals(this.loadedFrom)) {
			this.blocks = json.isEmpty() ? defaultBlocks() : parse(json);
			this.loadedFrom = json;
		}

		return this.blocks;
	}

	public void save() {
		JsonArray array = new JsonArray();
		for (Block block : this.blocks) {
			JsonObject json = new JsonObject();
			json.addProperty("g", block.group);
			json.addProperty("x", block.fx);
			json.addProperty("y", block.fy);
			json.addProperty("s", block.scale);
			JsonArray colors = new JsonArray();
			for (Setting.Color color : block.colors()) {
				colors.add(color.argb());
			}

			json.add("c", colors);
			array.add(json);
		}

		this.layout.set(array.toString());
		this.loadedFrom = this.layout.get();
		ConfigManager.save();
	}

	/** Wraca układ domyślny (kolumny po lewej i prawej jak w grze). */
	public void resetLayout() {
		this.blocks = defaultBlocks();
		this.save();
	}

	private static List<Block> parse(String json) {
		List<Block> result = new ArrayList<>();
		try {
			for (JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
				JsonObject o = element.getAsJsonObject();
				Block block = new Block(o.get("g").getAsString(), o.get("x").getAsFloat(), o.get("y").getAsFloat(), o.get("s").getAsFloat());
				JsonArray colors = o.getAsJsonArray("c");
				for (int i = 0; i < block.colors().length && i < colors.size(); i++) {
					block.colors()[i].set(colors.get(i).getAsInt());
				}

				result.add(block);
			}
		} catch (RuntimeException e) {
			return defaultBlocks();
		}

		return result;
	}

	/** Układ jak w grze: wszystkie linie F3, lewa kolumna i prawa; zbędne bloki usuwasz w edytorze. */
	private static List<Block> defaultBlocks() {
		List<Block> result = new ArrayList<>();
		stack(result, 0.0F, "version", "fps", "stats", "xyz", "block", "chunk", "facing", "biome", "light", "help");
		stack(result, 1.0F, "system", "memory", "target", OTHER);
		return result;
	}

	private static void stack(List<Block> into, float fx, String... ids) {
		int y = 1;
		for (String id : ids) {
			int h = group(id).sample().size() * 9 + 2;
			into.add(new Block(id, fx, (float) y / (REF_H - h), 1.0F));
			y += h + 5;
		}
	}

	/** Grupa linii: indeks w {@link #GROUPS}; nieznane linie trafiają do "Other". */
	private static int groupOf(String line) {
		for (int i = 0; i < GROUPS.size() - 1; i++) {
			if (GROUPS.get(i).match().matcher(line).matches()) {
				return i;
			}
		}

		return GROUPS.size() - 1;
	}

	/** Linie z ekranu F3 podzielone na grupy (id grupy -> linie). Linie z # i wcięte należą do grupy poprzedniej linii; puste są pomijane. */
	public static java.util.Map<String, List<String>> split(List<String> vanilla) {
		java.util.Map<String, List<String>> result = new java.util.HashMap<>();
		int group = GROUPS.size() - 1;
		for (String line : vanilla) {
			if (line == null || line.isEmpty()) {
				continue;
			}

			if (!line.startsWith("#") && !line.startsWith(" ")) {
				group = groupOf(line);
			}

			result.computeIfAbsent(GROUPS.get(group).id(), key -> new ArrayList<>()).add(line);
		}

		return result;
	}

	/** Klasa znaku: 1 liczba, 2 separator, 0 zwykły tekst, -1 spacja (dziedziczy klasę poprzedniego znaku). */
	private static int kind(String s, int i) {
		char c = s.charAt(i);
		boolean digitAfter = i + 1 < s.length() && Character.isDigit(s.charAt(i + 1));
		boolean digitBefore = i > 0 && Character.isDigit(s.charAt(i - 1));
		if (Character.isDigit(c) || c == '.' && digitBefore && digitAfter) {
			return 1;
		}

		if (c == '-' && digitAfter && (i == 0 || !Character.isLetterOrDigit(s.charAt(i - 1)))) {
			return 1;
		}

		if ("/,()[]%@|:".indexOf(c) >= 0) {
			return 2;
		}

		return Character.isWhitespace(c) ? -1 : 0;
	}

	/** Dzieli tekst na kawałki liczb, separatorów i zwykłego tekstu; w XYZ kolejne liczby dostają kolory osi. */
	private static void tokenize(Block block, String text, boolean axes, List<Segment> into) {
		StringBuilder current = new StringBuilder();
		int kind = 0;
		int numbers = 0;
		for (int i = 0; i < text.length(); i++) {
			int k = kind(text, i);
			if (k == -1) {
				k = current.length() == 0 ? 0 : kind;
			}

			if (k != kind && current.length() > 0) {
				into.add(new Segment(current.toString(), pick(block, kind, axes, numbers - 1)));
				current.setLength(0);
			}

			if (k == 1 && (current.length() == 0 && kind != 1 || k != kind)) {
				numbers++;
			}

			kind = k;
			current.append(text.charAt(i));
		}

		if (current.length() > 0) {
			into.add(new Segment(current.toString(), pick(block, kind, axes, numbers - 1)));
		}
	}

	private static int pick(Block block, int kind, boolean axes, int numberIndex) {
		if (kind == 1) {
			if (axes && numberIndex >= 0 && numberIndex < 3) {
				return new Setting.Color[] {block.axisX, block.axisY, block.axisZ}[numberIndex].rgb();
			}

			return block.number.rgb();
		}

		return kind == 2 ? block.separator.rgb() : block.text.rgb();
	}

	/** Koloruje linie bloku: etykieta (do pierwszego ": "), liczby, separatory i tekst osobno; FPS nie ma etykiety. */
	public static List<Line> colorize(Block block, List<String> lines) {
		boolean fps = block.group.equals("fps");
		boolean xyz = block.group.equals("xyz");
		List<Line> result = new ArrayList<>();
		for (String line : lines) {
			List<Segment> segments = new ArrayList<>();
			int colon = fps ? -1 : line.indexOf(": ");
			if (colon >= 0) {
				segments.add(new Segment(line.substring(0, colon + 1), block.label.rgb()));
				tokenize(block, line.substring(colon + 1), xyz, segments);
			} else {
				tokenize(block, line, false, segments);
			}

			result.add(new Line(segments));
		}

		return result;
	}

	/** Szerokość bloku w pikselach GUI (z ramką po 1 px i skalą bloku). */
	public static int width(Font font, List<Line> lines, float scale) {
		int widest = 0;
		for (Line line : lines) {
			widest = Math.max(widest, font.width(line.text()));
		}

		return Math.round((widest + 2) * scale);
	}

	public static int height(List<Line> lines, float scale) {
		return Math.round((lines.size() * 9 + 2) * scale);
	}

	/** Rysuje blok z lewym górnym rogiem w (x, y): półprzezroczyste tło jak w grze i kolorowe kawałki tekstu. */
	public static void draw(GuiGraphics context, Font font, List<Line> lines, float scale, int x, int y, int background) {
		context.pose().pushMatrix();
		context.pose().translate((float) x, (float) y);
		context.pose().scale(scale, scale);
		int w = Math.round(width(font, lines, scale) / scale);
		if (background != 0) {
			context.fill(0, 0, w, lines.size() * 9 + 2, background);
		}

		int row = 1;
		for (Line line : lines) {
			int at = 1;
			for (Segment segment : line.segments()) {
				context.drawString(font, segment.text(), at, row, 0xFF000000 | segment.rgb(), true);
				at += font.width(segment.text());
			}

			row += 9;
		}

		context.pose().popMatrix();
	}

	/** Pozycja bloku w pikselach GUI przy danym rozmiarze ekranu. */
	public static int[] position(Block block, int screenW, int screenH, int w, int h) {
		return new int[] {Math.round(block.fx * Math.max(0, screenW - w)), Math.round(block.fy * Math.max(0, screenH - h))};
	}

	/** Rysuje wszystkie bloki z linii ekranu F3 (po jednej liście vanilla). */
	public void render(GuiGraphics context, Font font, List<String> vanilla) {
		java.util.Map<String, List<String>> groups = split(vanilla);
		int sw = context.guiWidth();
		int sh = context.guiHeight();
		for (Block block : this.blocks()) {
			List<String> text = groups.get(block.group);
			if (text == null) {
				continue;
			}

			List<Line> lines = colorize(block, text);
			int w = width(font, lines, block.scale);
			int h = height(lines, block.scale);
			int[] at = position(block, sw, sh, w, h);
			draw(context, font, lines, block.scale, at[0], at[1], this.backgroundArgb());
		}
	}
}
