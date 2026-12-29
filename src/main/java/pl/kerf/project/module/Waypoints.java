package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
//? if <26.1.2 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
*///?}
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
//? if <26.1.2 {
import net.minecraft.client.KeyMapping;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
//? if >=26.1.2 {
/*import net.minecraft.client.KeyMapping;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
//? if >=26.1.2 {
/*import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
*///?}
import net.minecraft.gizmos.Gizmos;
//? if <26.1.2 {
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.PixelGrid;
import pl.kerf.project.config.Setting;
import pl.kerf.project.render.MarkerLook;

/**
 * Waypointy: punkt z nazwą, kolorem i (opcjonalnie) własną ikoną. Dodasz go w menu waypointów (klawisz albo przycisk
 * w ustawieniach), klawiszem "dodaj tutaj" albo komendą /waypoint. W świecie: pionowa wiązka, ramka, ikona, nazwa i dystans.
 * Zapis w configu (ukryte ustawienie "data"), osobno dla każdego serwera/świata i wymiaru.
 */
public final class Waypoints extends Module {
	/** Klawisze (Opcje -> Sterowanie, domyślnie nieprzypisane); ustawiane przy rejestracji klawiszy. */
	public static KeyMapping key;
	public static KeyMapping menuKey;
	private static final double BEAM_HEIGHT = 320.0;
	private static final float BEAM_ALPHA = 0.55F;
	/** Dalej niż tyle bloków (w poziomie) wiązka jest przysuwana do kamery; mniej niż najmniejsze dalekie cięcie (2 chunki x 16 x 4). */
	private static final double BEAM_MAX_DISTANCE = 96.0;

	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor punktów", 0xFF55FFFF, false));
	public final Setting.Num markerSize = this.add(new Setting.Num("marker_size", "Rozmiar znacznika", 1.0, 0.5, 2.0, 0.1, "x"));
	public final Setting.Num maxDistance = this.add(new Setting.Num("max_distance", "Maksymalny dystans (0 = bez limitu)", 0.0, 0.0, 2000.0, 50.0, " bl"));
	public final Setting.Bool edgePin = this.add(new Setting.Bool("edge_pin", "Przypinaj do krawędzi ekranu", true));
	public final Setting.Bool showBeam = this.add(new Setting.Bool("show_beam", "Wiązka (beacon)", true));
	public final Setting.Num beamWidth = this.add(new Setting.Num("beam_width", "Grubość wiązki", 0.0, 0.0, 1.5, 0.05, " bl"));
	public final Setting.Num opacity = this.add(new Setting.Num("opacity", "Przezroczystość waypointów", 100.0, 10.0, 100.0, 5.0, "%"));
	public final Setting.Bool alwaysNames = this.add(new Setting.Bool("always_names", "Zawsze pokazuj nazwy", false)).hide();
	public final Setting.Bool deathWaypoint = this.add(new Setting.Bool("death_waypoint", "Waypoint po śmierci", true));
	public final Setting.Bool deathTimer = this.add(new Setting.Bool("death_timer", "Punkt śmierci: odliczanie 5:00 i znika po dojściu", true));
	public final Setting.Bool deathShare = this.add(new Setting.Bool("death_share", "Punkt śmierci: udostępnij party", false));
	public final Setting.Bool labelBackground = this.add(new Setting.Bool("label_background", "Tło napisu", true)).hide();
	public final Setting.Color labelBackgroundColor = this.add(new Setting.Color("label_background_color", "Kolor tła napisu", 0x80000000, true)).hide();
	private final Setting.Str data = this.add(new Setting.Str("data", "Punkty", "[]")).hide();
	/** Twoje punkty udostępnione party ("świat|wymiar|x|y|z"): przycisk udostępniania cofa udostępnienie. */
	private final Setting.Str sharedData = this.add(new Setting.Str("shared", "Udostępnione party", "")).hide();
	/** Looks of the waypoints; the first one is used by all points without their own. Each can have a key that puts such a waypoint. */
	public final MarkerLook.Store looks = new MarkerLook.Store(MarkerLook.Kind.WAYPOINT, this.add(new Setting.Str("looks", "Wygląd", "")).hide(), this::defaultLooks);
	private java.util.Set<String> shared;
	/** Sparsowane {@link #data}; null = trzeba wczytać (start, reset). */
	private List<Point> points;

	/**
	 * icon = rysunek w formacie {@link PixelGrid}, id bloku albo itemu ("minecraft:chest") albo pusty tekst (bez ikony). hidden = wyłączony oczkiem na liście (nie rysuje się
	 * w świecie). sharedBy = nick osoby z party, która udostępniła punkt (pusty = twój własny).
	 * look = id of a look from {@link Waypoints#looks}, blocks = marked blocks counted from x, y, z (they move with the point).
	 */
	public record Point(String world, String dim, String name, int x, int y, int z, int color, String icon, boolean hidden, String sharedBy, String look, List<BlockPos> blocks) {
		public Point(String world, String dim, String name, int x, int y, int z, int color, String icon) {
			this(world, dim, name, x, y, z, color, icon, false, "");
		}

		public Point(String world, String dim, String name, int x, int y, int z, int color, String icon, boolean hidden, String sharedBy) {
			this(world, dim, name, x, y, z, color, icon, hidden, sharedBy, "", List.of());
		}

		public boolean fromParty() {
			return !this.sharedBy.isEmpty();
		}
	}

	public Waypoints() {
		super("waypoints", "Waypoints", "Zapisuje miejsca z nazwą, kolorem i ikoną: wiązka i dystans w świecie. Menu waypointów otwierasz klawiszem (Sterowanie) albo przyciskiem tutaj.", Category.MISC, false);
		this.preview = false;
	}

	@Override
	public void reset() {
		super.reset();
		this.held = null;
		this.marked.clear();
		this.points = null;
	}

	public void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		//? if <26.1.2 {
		dispatcher.register(ClientCommandManager.literal("waypoint")
			.then(ClientCommandManager.literal("add").executes(c -> this.addHere(c.getSource(), null))
				.then(ClientCommandManager.argument("name", StringArgumentType.greedyString()).executes(c -> this.addHere(c.getSource(), StringArgumentType.getString(c, "name")))))
			.then(ClientCommandManager.literal("remove")
				.then(ClientCommandManager.argument("name", StringArgumentType.greedyString()).executes(c -> this.remove(c.getSource(), StringArgumentType.getString(c, "name")))))
			.then(ClientCommandManager.literal("list").executes(c -> this.list(c.getSource())))
			.then(ClientCommandManager.literal("menu").executes(c -> {
		//?} else {
		/*dispatcher.register(ClientCommands.literal("waypoint")
			.then(ClientCommands.literal("add").executes(c -> this.addHere(c.getSource(), null))
				.then(ClientCommands.argument("name", StringArgumentType.greedyString()).executes(c -> this.addHere(c.getSource(), StringArgumentType.getString(c, "name")))))
			.then(ClientCommands.literal("remove")
				.then(ClientCommands.argument("name", StringArgumentType.greedyString()).executes(c -> this.remove(c.getSource(), StringArgumentType.getString(c, "name")))))
			.then(ClientCommands.literal("list").executes(c -> this.list(c.getSource())))
			.then(ClientCommands.literal("menu").executes(c -> {
		*///?}
				// Czat po komendzie zamyka swój ekran, więc menu otwieramy dopiero w następnym kroku pętli klienta.
				Minecraft client = Minecraft.getInstance();
				//? if <26.1.2 {
				client.schedule(() -> client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_waypoints")));
				//?}
				//? if >=26.2 {
				/*client.execute(() -> client.gui.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_waypoints")));
				*///?}
				//? if =26.1.2 {
				/*client.execute(() -> client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_waypoints")));
				*///?}
				return 1;
			})));
	}

	/** The default look and a few examples, ready to get a key or to be removed. */
	private List<MarkerLook> defaultLooks() {
		MarkerLook def = MarkerLook.create(MarkerLook.Kind.WAYPOINT, "", "Default");
		def.layer("name").fill = this.labelBackground.on();
		def.layer("distance").fill = this.labelBackground.on();
		if (this.alwaysNames.on()) {
			def.layer("name").show = MarkerLook.ALWAYS;
		}

		return List.of(def, example("base", "Base", 0xFFFFC040, "minecraft:chest"), example("portal", "Portal", 0xFFC060FF, "minecraft:obsidian"),
			example("trap", "Trap", 0xFFFF5050, "minecraft:tnt"));
	}

	private static MarkerLook example(String id, String name, int color, String icon) {
		MarkerLook look = MarkerLook.create(MarkerLook.Kind.WAYPOINT, id, name);
		look.color.set(color);
		look.icon = icon;
		look.layer("icon").ownFill = true;
		look.layer("name").ownFill = true;
		look.layer("icon").opacity = 60;
		look.layer("name").opacity = 60;
		look.layer("name").show = MarkerLook.ALWAYS;
		return look;
	}

	/** The default look puts waypoints in the color from the settings of the module, the others in their own. */
	private int colorOf(MarkerLook look) {
		return look.id.isEmpty() ? this.color.argb() : look.color.argb();
	}

	// ---------- keys: a short press puts a waypoint where you stand, holding marks blocks ----------

	private static final int MAX_BLOCKS = 128;
	private static final double MARK_REACH = 24.0;
	private static final int HOLD_TICKS = 6;
	private static final double BLOCKS_DISTANCE = 128.0;
	private MarkerLook held;
	private int heldTicks;
	private final java.util.LinkedHashSet<BlockPos> marked = new java.util.LinkedHashSet<>();
	/** The block under the crosshair when the key went down. */
	private BlockPos firstTarget;

	private void placeKeys(Minecraft client, boolean playing, boolean tapped) {
		if (!playing) {
			this.held = null;
			this.marked.clear();
			return;
		}

		MarkerLook down = key != null && key.isDown() ? this.looks.all().get(0) : null;
		for (MarkerLook look : this.looks.all()) {
			if (down == null && look.key >= 0 && pl.kerf.project.gui.ModuleKeys.down(client, look.key)) {
				down = look;
			}
		}

		if (down != null) {
			BlockPos target = client.player.pick(MARK_REACH, 1.0F, false) instanceof net.minecraft.world.phys.BlockHitResult hit
				&& hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? hit.getBlockPos().immutable() : null;
			if (this.held != down) {
				this.held = down;
				this.heldTicks = 0;
				this.marked.clear();
				this.markedCopy = List.of();
				this.firstTarget = target;
			}

			if (++this.heldTicks > HOLD_TICKS) {
				this.mark(this.firstTarget);
				this.mark(target);
			}
		} else if (this.held != null) {
			MarkerLook look = this.held;
			this.held = null;
			if (this.marked.isEmpty()) {
				this.addHere(null, client, this.freeName(client, look), look);
			} else {
				this.addMarked(client, look);
			}
		} else if (tapped) {
			this.addHere(null, null);
		}
	}

	private List<BlockPos> markedCopy = List.of();

	private List<BlockPos> markedList() {
		if (this.markedCopy.size() != this.marked.size()) {
			this.markedCopy = List.copyOf(this.marked);
		}

		return this.markedCopy;
	}

	private void mark(BlockPos pos) {
		if (pos != null && this.marked.size() < MAX_BLOCKS) {
			this.marked.add(pos);
		}
	}

	/** One waypoint out of the marked blocks; it stands in their middle, on the highest one. */
	private void addMarked(Minecraft client, MarkerLook look) {
		int minX = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxZ = Integer.MIN_VALUE;
		int y = Integer.MIN_VALUE;
		for (BlockPos pos : this.marked) {
			minX = Math.min(minX, pos.getX());
			maxX = Math.max(maxX, pos.getX());
			minZ = Math.min(minZ, pos.getZ());
			maxZ = Math.max(maxZ, pos.getZ());
			y = Math.max(y, pos.getY());
		}

		BlockPos origin = new BlockPos(Math.floorDiv(minX + maxX, 2), y, Math.floorDiv(minZ + maxZ, 2));
		List<BlockPos> blocks = this.marked.stream().map(pos -> pos.subtract(origin)).toList();
		this.marked.clear();
		String error = this.create(client, this.freeName(client, look), origin.getX(), origin.getY(), origin.getZ(), this.colorOf(look), look.icon, look.id, blocks);
		this.say(null, error != null ? error : Lang.t("Dodano waypoint: ") + this.here(client).getLast().name() + " (" + Lang.t("bloki") + ": " + blocks.size() + ")");
	}

	/** Name for a waypoint put with a key: null (a number) for the default look, else the name of the look, with a number when it is taken. */
	private String freeName(Minecraft client, MarkerLook look) {
		if (look.id.isEmpty()) {
			return null;
		}

		String name = look.name;
		for (int i = 2; this.find(client, name) != null; i++) {
			name = look.name + " " + i;
		}

		return name;
	}

	/** For the test: marks blocks as if the key of the look was held over them. */
	public void markForTest(Minecraft client, String look, List<BlockPos> blocks) {
		this.marked.addAll(blocks);
		this.addMarked(client, this.looks.get(look));
	}

	private record Shape(List<Vec3[]> faces, List<Vec3[]> edges) {
	}

	private static final java.util.Map<List<BlockPos>, Shape> SHAPES = new java.util.IdentityHashMap<>();

	/** A see-through color on the outer walls of the blocks and lines on the edges of the whole shape, without a grid inside. */
	private static void outline(List<BlockPos> blocks, Vec3 at, int color, float opacity) {
		if (SHAPES.size() > 64) {
			SHAPES.clear();
		}

		Shape shape = SHAPES.computeIfAbsent(blocks, Waypoints::shape);
		GizmoStyle fill = GizmoStyle.fill(withAlpha(color, opacity * 0.28F));
		for (Vec3[] f : shape.faces()) {
			Gizmos.rect(f[0].add(at), f[1].add(at), f[2].add(at), f[3].add(at), fill);
		}

		int line = withAlpha(color, opacity * 0.9F);
		for (Vec3[] e : shape.edges()) {
			Gizmos.line(e[0].add(at), e[1].add(at), line, 2.0F);
		}
	}

	private static Shape shape(List<BlockPos> blocks) {
		java.util.Set<BlockPos> set = new java.util.HashSet<>(blocks);
		List<Vec3[]> faces = new ArrayList<>();
		java.util.Set<List<Integer>> seen = new java.util.HashSet<>();
		List<Vec3[]> edges = new ArrayList<>();
		for (BlockPos b : set) {
			for (int axis = 0; axis < 3; axis++) {
				int u = (axis + 1) % 3;
				int v = (axis + 2) % 3;
				for (int side = 0; side < 2; side++) {
					if (!set.contains(b.offset(unit(axis, side * 2 - 1)))) {
						// A hair above the block, so the color does not flicker with its texture.
						double level = side == 0 ? -0.004 : 1.004;
						Vec3 a0 = corner(b, axis, level, u, 0, v, 0);
						Vec3 a1 = corner(b, axis, level, u, 1, v, 0);
						Vec3 a2 = corner(b, axis, level, u, 1, v, 1);
						Vec3 a3 = corner(b, axis, level, u, 0, v, 1);
						faces.add(side == 1 ? new Vec3[] {a0, a1, a2, a3} : new Vec3[] {a3, a2, a1, a0});
					}
				}

				// The four edges along the axis: an edge is a part of the outline unless it lies inside a flat wall or inside the shape.
				for (int du = 0; du < 2; du++) {
					for (int dv = 0; dv < 2; dv++) {
						BlockPos start = b.offset(unit(u, du)).offset(unit(v, dv));
						if (!seen.add(List.of(axis, start.getX(), start.getY(), start.getZ()))) {
							continue;
						}

						boolean a = set.contains(start);
						boolean c = set.contains(start.offset(unit(u, -1)));
						boolean d = set.contains(start.offset(unit(v, -1)));
						boolean e = set.contains(start.offset(unit(u, -1)).offset(unit(v, -1)));
						int count = (a ? 1 : 0) + (c ? 1 : 0) + (d ? 1 : 0) + (e ? 1 : 0);
						if (count == 1 || count == 3 || count == 2 && a == e) {
							Vec3 from = new Vec3(start.getX(), start.getY(), start.getZ());
							BlockPos step = unit(axis, 1);
							edges.add(new Vec3[] {from, from.add(step.getX(), step.getY(), step.getZ())});
						}
					}
				}
			}
		}

		return new Shape(faces, edges);
	}

	private static BlockPos unit(int axis, int length) {
		return new BlockPos(axis == 0 ? length : 0, axis == 1 ? length : 0, axis == 2 ? length : 0);
	}

	private static Vec3 corner(BlockPos b, int axis, double level, int u, double du, int v, double dv) {
		double[] at = new double[3];
		at[axis] = level;
		at[u] = du;
		at[v] = dv;
		return new Vec3(b.getX() + at[0], b.getY() + at[1], b.getZ() + at[2]);
	}

	/** Klawisze; wołane co tick. */
	public void tick(Minecraft client) {
		this.trackDeath(client);
		if (this.on()) {
			this.expireDeaths(client);
		}

		boolean tapped = false;
		while (key != null && key.consumeClick()) {
			tapped = true;
		}

		//? if <26.2 {
		boolean playing = this.on() && client.player != null && client.level != null && client.screen == null;
		//?} else {
		/*boolean playing = this.on() && client.player != null && client.level != null && client.gui.screen() == null;
		*///?}
		this.placeKeys(client, playing, tapped);

		while (menuKey != null && menuKey.consumeClick()) {
			//? if <26.2 {
			if (this.on() && client.player != null && client.screen == null) {
				client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_waypoints"));
			//?} else {
			/*if (this.on() && client.player != null && client.gui.screen() == null) {
				client.gui.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_waypoints"));
			*///?}
			}
		}
	}

	/** Ostatnia pozycja żywego gracza i to, czy żył w poprzednim ticku: śmierć = przejście żywy -> martwy. */
	private net.minecraft.core.BlockPos lastAlivePos;
	private boolean wasAlive;

	private void trackDeath(Minecraft client) {
		if (client.player == null || client.level == null) {
			this.wasAlive = false;
			return;
		}

		if (client.player.isAlive()) {
			this.lastAlivePos = client.player.blockPosition();
			this.wasAlive = true;
		} else if (this.wasAlive) {
			this.wasAlive = false;
			if (this.on() && this.deathWaypoint.on() && this.lastAlivePos != null) {
				String base = Lang.t("Śmierć") + " " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
				String name = base;
				for (int i = 2; this.find(client, name) != null; i++) {
					name = base + " (" + i + ")";
				}

				this.create(client, name, this.lastAlivePos.getX(), this.lastAlivePos.getY(), this.lastAlivePos.getZ(), 0xFFFF3030, "");
				Point point = this.find(client, name);
				if (point != null) {
					this.markDeath(point);
					if (this.deathShare.on() && Modules.PARTY.inParty()) {
						this.share(point);
					}
				}
				this.say(null, Lang.t("Dodano waypoint: ") + name);
			}
		}
	}

	/** Punkty śmierci z odliczaniem: klucz punktu -> kiedy (czas systemowy) itemy znikną. Tylko w pamięci, bo po restarcie gry itemów i tak już nie ma. */
	private final java.util.Map<String, Long> deathUntil = new java.util.HashMap<>();
	/** Itemy na ziemi znikają po 5 minutach. */
	public static final long DEATH_MILLIS = 5 * 60 * 1000L;

	public void markDeath(Point point) {
		if (this.deathTimer.on()) {
			this.deathUntil.put(key(point), System.currentTimeMillis() + DEATH_MILLIS);
		}
	}

	/** Ile ms zostało do zniknięcia itemów z tego punktu śmierci; -1 = to nie punkt z odliczaniem. */
	public long deathLeft(Point point) {
		Long until = this.deathUntil.get(key(point));
		return until == null ? -1 : Math.max(0, until - System.currentTimeMillis());
	}

	/** Usuwa punkt śmierci, gdy czas minął albo do niego doszedłeś (3 bloki). */
	private void expireDeaths(Minecraft client) {
		if (this.deathUntil.isEmpty() || client.player == null || !client.player.isAlive()) {
			return;
		}

		for (Point point : List.copyOf(this.here(client))) {
			long left = this.deathLeft(point);
			if (left < 0) {
				continue;
			}

			boolean reached = client.player.distanceToSqr(point.x() + 0.5, point.y(), point.z() + 0.5) < 9.0;
			if (left == 0 || reached) {
				this.deathUntil.remove(key(point));
				this.delete(point);
				this.say(null, Lang.t(reached ? "Doszedłeś do punktu śmierci: " : "Itemy już zniknęły: ") + point.name());
			}
		}
	}

	/** Waypointy bieżącego świata i wymiaru (kopia tylko do odczytu). */
	public List<Point> here(Minecraft client) {
		String world = world(client);
		String dim = dim(client);
		return this.points().stream().filter(point -> point.world().equals(world) && point.dim().equals(dim)).toList();
	}

	/** Dodaje punkt; zwraca tekst błędu albo null, gdy się udało. */
	public String create(Minecraft client, String name, int x, int y, int z, int argb, String icon) {
		return this.create(client, name, x, y, z, argb, icon, "", List.of());
	}

	public String create(Minecraft client, String name, int x, int y, int z, int argb, String icon, String look, List<BlockPos> blocks) {
		String label = name == null || name.isBlank() ? "Waypoint " + (this.here(client).size() + 1) : name.strip();
		if (this.find(client, label) != null) {
			return Lang.t("Waypoint o takiej nazwie już istnieje: ") + label;
		}

		this.points().add(new Point(world(client), dim(client), label, x, y, z, argb | 0xFF000000, icon, false, "", look, blocks));
		this.save();
		return null;
	}

	/** Zmienia istniejący punkt (nazwa, pozycja, kolor, ikona); zwraca tekst błędu albo null, gdy się udało. */
	public String update(Minecraft client, Point old, String name, int x, int y, int z, int argb, String icon) {
		return this.update(client, old, name, x, y, z, argb, icon, old.look());
	}

	public String update(Minecraft client, Point old, String name, int x, int y, int z, int argb, String icon, String look) {
		String label = name == null || name.isBlank() ? old.name() : name.strip();
		Point clash = this.find(client, label);
		if (clash != null && !clash.equals(old)) {
			return Lang.t("Waypoint o takiej nazwie już istnieje: ") + label;
		}

		int index = this.points().indexOf(old);
		if (index < 0) {
			return Lang.t("Nie ma takiego waypointa: ") + old.name();
		}

		Point updated = new Point(old.world(), old.dim(), label, x, y, z, argb | 0xFF000000, icon, old.hidden(), old.sharedBy(), look, old.blocks());
		this.points().set(index, updated);
		this.save();
		// Udostępniony punkt po zmianie: party dostaje nową wersję zamiast starej.
		if (this.isShared(old) && Modules.PARTY.inParty()) {
			this.unshare(old);
			this.share(updated);
		}
		return null;
	}

	/** Oczko na liście: wyłącza albo włącza rysowanie punktu w świecie. */
	public void toggleHidden(Point point) {
		int index = this.points().indexOf(point);
		if (index >= 0) {
			this.points().set(index, new Point(point.world(), point.dim(), point.name(), point.x(), point.y(), point.z(), point.color(), point.icon(), !point.hidden(), point.sharedBy(), point.look(), point.blocks()));
			this.save();
		}
	}

	/** Wysyła punkt całemu party; każdy dostaje go na tym serwerze, na którym go udostępniono. */
	private static String key(Point point) {
		return point.world() + "|" + point.dim() + "|" + point.x() + "|" + point.y() + "|" + point.z();
	}

	private java.util.Set<String> shared() {
		if (this.shared == null) {
			this.shared = new java.util.LinkedHashSet<>();
			for (String entry : this.sharedData.get().split("\n")) {
				if (!entry.isBlank()) {
					this.shared.add(entry);
				}
			}
		}

		return this.shared;
	}

	private void saveShared() {
		this.sharedData.set(String.join("\n", this.shared()));
		ConfigManager.save();
	}

	public boolean isShared(Point point) {
		return this.shared().contains(key(point));
	}

	/**
	 * Udostępnia punkt całemu party albo, gdy już jest udostępniony, cofa to: wtedy znika u wszystkich, którzy go dostali.
	 * Zwraca true, gdy punkt jest teraz udostępniony.
	 */
	public boolean share(Point point) {
		if (!Modules.PARTY.inParty()) {
			return false;
		}

		if (this.isShared(point)) {
			this.unshare(point);
			return false;
		}

		String icon = point.icon().length() <= 120 ? point.icon() : "";
		Modules.PARTY.toAll(String.format(java.util.Locale.ROOT, "wp %s %d %d %d %d %s %s", Party.encode(point.name()), point.x(), point.y(), point.z(),
			point.color(), point.dim(), icon.isEmpty() ? "-" : icon));
		this.shared().add(key(point));
		this.saveShared();
		return true;
	}

	/** Cofa udostępnienie: pozostali usuwają punkt, który dostali od ciebie ("wpd x y z wymiar"). */
	private void unshare(Point point) {
		if (this.shared().remove(key(point))) {
			Modules.PARTY.toAll(String.format(java.util.Locale.ROOT, "wpd %d %d %d %s", point.x(), point.y(), point.z(), point.dim()));
			this.saveShared();
		}
	}

	/** Ktoś z party cofnął udostępnienie: usuwamy punkt, który dostaliśmy od niego w tym miejscu. */
	public void receiveUnshare(String from, String[] p) {
		Minecraft client = Minecraft.getInstance();
		if (p.length < 5 || client.player == null) {
			return;
		}

		try {
			int x = Integer.parseInt(p[1]);
			int y = Integer.parseInt(p[2]);
			int z = Integer.parseInt(p[3]);
			String world = world(client);
			List<Point> gone = this.points().stream().filter(point -> from.equals(point.sharedBy()) && point.world().equals(world)
				&& point.dim().equals(p[4]) && point.x() == x && point.y() == y && point.z() == z).toList();
			if (!gone.isEmpty()) {
				this.points().removeAll(gone);
				this.save();
				this.say(null, from + Lang.t(" cofnął udostępnienie waypointa: ") + gone.getFirst().name());
			}
		} catch (NumberFormatException ignored) {
			// Zepsuta wiadomość: pomijamy.
		}
	}

	/** Waypoint udostępniony przez kogoś z party ("wp nazwa x y z kolor wymiar ikona"); dubel tego samego miejsca od tej samej osoby jest pomijany. */
	public void receive(String from, String[] p) {
		Minecraft client = Minecraft.getInstance();
		if (p.length < 7 || client.player == null) {
			return;
		}

		try {
			String name = Party.decode(p[1]);
			int x = Integer.parseInt(p[2]);
			int y = Integer.parseInt(p[3]);
			int z = Integer.parseInt(p[4]);
			int color = Integer.parseInt(p[5]) | 0xFF000000;
			String dim = p[6];
			String icon = p.length > 7 && !p[7].equals("-") && p[7].length() <= 120 ? p[7] : "";
			if (name.isBlank() || name.length() > 32 || !dim.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
				return;
			}

			String world = world(client);
			for (Point point : this.points()) {
				if (point.world().equals(world) && point.dim().equals(dim) && point.x() == x && point.y() == y && point.z() == z && from.equals(point.sharedBy())) {
					return;
				}
			}

			String label = name;
			for (int i = 2; this.nameTaken(world, dim, label); i++) {
				label = name + " " + i;
			}

			this.points().add(new Point(world, dim, label, x, y, z, color, icon, false, from));
			this.save();
			this.say(null, from + Lang.t(" udostępnił waypoint: ") + label);
		} catch (RuntimeException ignored) {
			// Zepsuta wiadomość: pomijamy.
		}
	}

	private boolean nameTaken(String world, String dim, String name) {
		return this.points().stream().anyMatch(point -> point.world().equals(world) && point.dim().equals(dim) && point.name().equalsIgnoreCase(name));
	}

	public void delete(Point point) {
		if (this.isShared(point) && Modules.PARTY.inParty()) {
			this.unshare(point);
		}

		this.points().remove(point);
		this.save();
	}

	private int addHere(FabricClientCommandSource source, String name) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client, source)) {
			return 0;
		}

		return this.addHere(source, client, name, this.looks.all().get(0));
	}

	private int addHere(FabricClientCommandSource source, Minecraft client, String name, MarkerLook look) {
		String error = this.create(client, name, client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ(), this.colorOf(look), look.icon, look.id, List.of());
		this.say(source, error != null ? error : Lang.t("Dodano waypoint: ") + this.here(client).getLast().name());
		return error == null ? 1 : 0;
	}

	private int remove(FabricClientCommandSource source, String name) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client, source)) {
			return 0;
		}

		Point found = this.find(client, name.strip());
		if (found == null) {
			this.say(source, Lang.t("Nie ma takiego waypointa: ") + name);
			return 0;
		}

		this.delete(found);
		this.say(source, Lang.t("Usunięto waypoint: ") + found.name());
		return 1;
	}

	private int list(FabricClientCommandSource source) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client, source)) {
			return 0;
		}

		List<Point> here = this.here(client);
		if (here.isEmpty()) {
			this.say(source, Lang.t("Brak waypointów w tym świecie."));
			return 1;
		}

		for (Point point : here) {
			this.say(source, point.name() + ": " + point.x() + " " + point.y() + " " + point.z());
		}

		return 1;
	}

	/**
	 * Wiązka: cienka linia (grubość 0) albo półprzezroczysty słup o podanej szerokości, jak beacon w Markers; widać ją przez ściany.
	 * Daleka wiązka wypadłaby za dalekie cięcie kamery (render distance x 4) i znikała, więc przysuwamy ją wzdłuż linii wzroku:
	 * przeskalowana względem oka wygląda na ekranie tak samo.
	 */
	private void beam(Vec3 eye, Vec3 from, Vec3 to, int argb) {
		float width = this.beamWidth.f();
		double flat = Math.hypot(from.x - eye.x, from.z - eye.z);
		if (flat > BEAM_MAX_DISTANCE) {
			double k = BEAM_MAX_DISTANCE / flat;
			from = eye.add(from.subtract(eye).scale(k));
			to = eye.add(to.subtract(eye).scale(k));
			width *= (float) k;
		}

		if (width < 0.05F && this.beamWidth.f() < 0.05F) {
			Gizmos.line(from, to, argb, 3.0F).setAlwaysOnTop();
			return;
		}

		double half = width / 2.0;
		int fill = Math.min(argb >>> 24, 110) << 24 | argb & 0xFFFFFF;
		Gizmos.cuboid(new net.minecraft.world.phys.AABB(from.x - half, from.y, from.z - half, to.x + half, to.y, to.z + half), GizmoStyle.strokeAndFill(argb, 1.5F, fill)).setAlwaysOnTop();
	}

	/**
	 * Wiązki w świecie, rysowane razem z podświetleniem bloku w zakresie gizmo otwartym przez
	 * {@link pl.kerf.project.render.WorldOverlays}. Znacznik, ikona i napis rysują się na HUD-zie ({@link #render}).
	 */
	public void submit(Minecraft client) {
		//? if <26.2 {
		net.minecraft.client.Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*net.minecraft.client.Camera camera = client.gameRenderer.mainCamera();
		*///?}
		Vec3 eye = camera.position();
		if (this.held != null && !this.marked.isEmpty()) {
			outline(this.markedList(), Vec3.ZERO, this.colorOf(this.held), 1.0F);
		}

		float opacity = this.opacity.f() / 100.0F;
		for (Point point : this.here(client)) {
			if (point.hidden() || this.tooFar(eye, point)) {
				continue;
			}

			Vec3 base = new Vec3(point.x() + 0.5, point.y(), point.z() + 0.5);
			if (!point.blocks().isEmpty() && eye.distanceTo(base) < BLOCKS_DISTANCE) {
				outline(point.blocks(), new Vec3(point.x(), point.y(), point.z()), point.color(), opacity);
			}

			if (!this.showBeam.on()) {
				continue;
			}

			this.beam(eye, base, base.add(0.0, BEAM_HEIGHT, 0.0), fade(point.color(), opacity * BEAM_ALPHA));
		}
	}

	private boolean tooFar(Vec3 eye, Point point) {
		int max = this.maxDistance.i();
		return max > 0 && eye.distanceTo(new Vec3(point.x() + 0.5, point.y(), point.z() + 0.5)) > max;
	}

	// ---------- znaczniki na HUD-zie ----------

	private static final int MARKER = 16;
	private static final int PIN_MARGIN = MarkerLook.PIN_MARGIN;
	private static final int PIN_MARGIN_BOTTOM = MarkerLook.PIN_MARGIN_BOTTOM;
	private static final int ARROW_FADE_PIXELS = 12;
	/** Płynność pojawiania się nazwy, osobno dla każdego punktu. */
	private final java.util.Map<String, Float> labelFades = new java.util.HashMap<>();

	private record Shown(Point point, double distance, double x, double y, double dirX, double dirY, float arrow) {
	}

	/**
	 * Znacznik jak w EMUtils: kolorowa plakietka z pierwszą literą nazwy (albo własną ikoną), która maleje i blednie z dystansem.
	 * Punkt poza ekranem albo za plecami przypina się do krawędzi ze strzałką i dystansem; nazwa i dystans pokazują się płynnie,
	 * gdy jesteś blisko albo celujesz w znacznik.
	 */
	public void render(net.minecraft.client.gui.GuiGraphics context, Minecraft client) {
		if (!this.on() || client.player == null || client.level == null) {
			this.labelFades.clear();
			return;
		}

		//? if <26.2 {
		net.minecraft.client.Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*net.minecraft.client.Camera camera = client.gameRenderer.mainCamera();
		*///?}
		Vec3 eye = camera.position();
		Vec3 forward = new Vec3(camera.forwardVector());
		Vec3 right = new Vec3(camera.leftVector()).scale(-1.0);
		Vec3 up = new Vec3(camera.upVector());
		int sw = context.guiWidth();
		int sh = context.guiHeight();
		//? if <26.1.2 {
		double fov = ((pl.kerf.project.mixin.GameRendererInvoker) client.gameRenderer).aio$getFov(camera, client.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);
		//?} else {
		/*double fov = camera.getFov();
		*///?}
		double tanY = Math.tan(Math.toRadians(fov) / 2.0);
		double tanX = tanY * sw / sh;
		boolean pin = this.edgePin.on();
		List<Shown> shown = new ArrayList<>();
		for (Point point : this.here(client)) {
			if (point.hidden() || this.tooFar(eye, point)) {
				continue;
			}

			Vec3 d = new Vec3(point.x() + 0.5, point.y() + (point.blocks().isEmpty() ? 1.6 : 2.2), point.z() + 0.5).subtract(eye);
			double z = d.dot(forward);
			double dx = d.dot(right);
			double dy = d.dot(up);
			double x = z > 0.05 ? sw / 2.0 + dx / z / tanX * sw / 2.0 : Double.NaN;
			double y = z > 0.05 ? sh / 2.0 - dy / z / tanY * sh / 2.0 : Double.NaN;
			int margin = pin ? PIN_MARGIN : 10;
			int marginBottom = pin ? PIN_MARGIN_BOTTOM : 10;
			boolean inside = z > 0.05 && x >= margin && x <= sw - margin && y >= margin && y <= sh - marginBottom;
			if (inside) {
				shown.add(new Shown(point, d.length(), x, y, 0.0, 0.0, 0.0F));
			} else if (pin) {
				// Kierunek do punktu na ekranie liczy się z bocznych składowych, więc działa też, gdy punkt jest za plecami.
				double ex = dx;
				double ey = -dy;
				double len = Math.hypot(ex, ey);
				if (len < 1.0E-6) {
					ex = 0.0;
					ey = 1.0;
					len = 1.0;
				}

				ex /= len;
				ey /= len;
				double halfW = sw / 2.0 - PIN_MARGIN;
				double halfH = sh / 2.0 - (ey > 0.0 ? PIN_MARGIN_BOTTOM : PIN_MARGIN);
				double reachX = Math.abs(ex) < 1.0E-6 ? Double.MAX_VALUE : halfW / Math.abs(ex);
				double reachY = Math.abs(ey) < 1.0E-6 ? Double.MAX_VALUE : halfH / Math.abs(ey);
				double reach = Math.min(reachX, reachY);
				double px = sw / 2.0 + ex * reach;
				double py = sh / 2.0 + ey * reach;
				float past = z > 0.05 ? (float) Math.hypot(x - px, y - py) : ARROW_FADE_PIXELS;
				shown.add(new Shown(point, d.length(), px, py, ex, ey, Math.max(0.0F, Math.min(1.0F, past / ARROW_FADE_PIXELS))));
			}
		}

		spread(shown, sw, sh);

		// Dalekie najpierw, żeby bliski znacznik rysował się nad dalekim.
		shown.sort(java.util.Comparator.comparingDouble(Shown::distance).reversed());
		float opacity = this.opacity.f() / 100.0F;
		float fadeStep = client.getDeltaTracker().getRealtimeDeltaTicks() / 3.0F;
		java.util.Map<String, Float> fades = new java.util.HashMap<>();
		for (Shown s : shown) {
			Point point = s.point();
			float alpha = opacity * distanceFade(s.distance());
			MarkerLook look = this.looks.get(point.look());
			float grow = this.markerSize.f() * MarkerLook.farScale(s.distance());
			float half = look.layer("icon").height() * grow / 2.0F;
			String id = point.world() + "|" + point.dim() + "|" + point.name();
			boolean aimed = s.arrow() <= 0.0F && MarkerLook.aimed(id, s.x() - sw / 2.0, s.y() - sh / 2.0, half);
			float labelFade = this.labelFades.getOrDefault(id, 0.0F);
			labelFade = aimed ? Math.min(1.0F, labelFade + fadeStep) : Math.max(0.0F, labelFade - fadeStep);
			if (labelFade > 0.0F) {
				fades.put(id, labelFade);
			}

			if (alpha <= 0.0F) {
				continue;
			}

			look.draw(context, client.font, point.color(), layer -> this.text(point, layer, s.distance()), (graphics, a) -> this.drawPicture(graphics, client.font, point, a),
				s.x(), s.y(), grow, alpha, labelFade, s.arrow() > 0.0F);
			if (s.arrow() > 0.0F) {
				MarkerLook.pin(context, client.font, s.x(), s.y(), s.dirX(), s.dirY(), half, alpha * s.arrow(), point.color(), MarkerLook.distance(s.distance()));
			}
		}

		this.labelFades.clear();
		this.labelFades.putAll(fades);
	}

	/** Blisko siebie znacznik słabnie (nie zasłania tego, co robisz), a przy limicie dystansu znika. */
	private float distanceFade(double distance) {
		float fade = distance < 5.0 ? Math.max(0.25F, (float) distance / 5.0F) : 1.0F;
		int max = this.maxDistance.i();
		if (max > 0) {
			double start = max * 0.8;
			if (distance > start) {
				fade *= (float) Math.max(0.0, (max - distance) / (max - start));
			}
		}

		return fade;
	}

	/** Markers pinned to the edge in the same place move apart along it; the closest waypoint keeps its place. */
	private static void spread(List<Shown> shown, int sw, int sh) {
		for (Shown s : shown.stream().filter(s -> s.arrow() > 0.0F).sorted(java.util.Comparator.comparingDouble(Shown::distance)).toList()) {
			double[] at = MarkerLook.pinPlace(s.x(), s.y(), s.arrow(), sw, sh);
			shown.set(shown.indexOf(s), new Shown(s.point(), s.distance(), at[0], at[1], s.dirX(), s.dirY(), s.arrow()));
		}
	}

	/** The icon if this version of the game can draw it, else empty: then the first letter stands in for it. */
	public static String known(String icon) {
		return icon.indexOf(':') >= 0 && item(icon).isEmpty() ? "" : icon;
	}

	/** Text of a layer of the look. */
	private String text(Point point, String layer, double distance) {
		if (layer.equals("name")) {
			return point.fromParty() ? point.name() + " (" + point.sharedBy() + ")" : point.name();
		}

		long left = this.deathLeft(point);
		return MarkerLook.distance(distance) + (left < 0 ? "" : "  " + left / 60000 + ":" + String.format(java.util.Locale.ROOT, "%02d", left / 1000 % 60));
	}

	/** What stands in the icon: a block or item, a drawing, a cross on a place of death or the first letter of the name. */
	private void drawPicture(net.minecraft.client.gui.GuiGraphics context, net.minecraft.client.gui.Font font, Point point, float alpha) {
		boolean death = point.name().regionMatches(true, 0, "Death", 0, 5) || point.name().startsWith("Śmierć") || this.deathLeft(point) >= 0;
		if (point.icon().isEmpty() && death) {
			for (int i = 3; i < MarkerLook.ICON - 3; i++) {
				context.fill(i, i, i + 2, i + 1, withAlpha(0xFFFFFF, alpha));
				context.fill(MarkerLook.ICON - 2 - i, i, MarkerLook.ICON - i, i + 1, withAlpha(0xFFFFFF, alpha));
			}

			return;
		}

		drawIcon(context, font, point.icon(), point.name(), alpha);
	}

	/** An icon of a point without the box, in a square of {@link MarkerLook#ICON} pixels; without an icon the first letter of the name. */
	public static void drawIcon(net.minecraft.client.gui.GuiGraphics context, net.minecraft.client.gui.Font font, String icon, String name, float alpha) {
		ItemStack item = item(icon);
		if (!item.isEmpty()) {
			// shortcut: the game draws items without transparency, so up close the item goes off at once instead of fading.
			if (alpha >= 0.3F) {
				drawItem(context, item, 0.0F, 0.0F, MarkerLook.ICON);
			}

			return;
		}

		int[] grid = icon.isEmpty() ? new int[0] : PixelGrid.decode(icon);
		boolean drawn = false;
		for (int i = 0; i < grid.length; i++) {
			if (grid[i] >>> 24 != 0) {
				drawn = true;
				int x = i % PixelGrid.SIZE;
				int y = i / PixelGrid.SIZE;
				context.fill(x, y, x + 1, y + 1, fade(grid[i], alpha));
			}
		}

		if (!drawn) {
			// Also the icon of an item that this version of the game does not have.
			MarkerLook.letter(context, font, name.isBlank() ? "•" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT), alpha);
		}
	}

	private static int withAlpha(int rgb, float alpha) {
		return Math.max(0, Math.min(255, Math.round(alpha * 255))) << 24 | rgb & 0xFFFFFF;
	}

	/** Stacks of the icons in use; the marker asks for them every frame. */
	private static final java.util.Map<String, ItemStack> ITEMS = new java.util.HashMap<>();

	/** The block or item chosen as an icon (its id, like "minecraft:chest"); empty for a drawing, no icon or an id this game does not know. */
	public static ItemStack item(String icon) {
		if (icon.indexOf(':') < 0) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = ITEMS.get(icon);
		if (stack == null) {
			Identifier id = Identifier.tryParse(icon);
			stack = id == null || !BuiltInRegistries.ITEM.containsKey(id) ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(id));
			ITEMS.put(icon, stack);
		}

		return stack;
	}

	/** Draws an item in a square of the given size. */
	public static void drawItem(net.minecraft.client.gui.GuiGraphics context, ItemStack stack, float x, float y, float size) {
		context.pose().pushMatrix();
		context.pose().translate(x, y);
		context.pose().scale(size / 16.0F, size / 16.0F);
		//? if <26.1.2 {
		context.renderItem(stack, 0, 0);
		//?} else {
		/*context.item(stack, 0, 0);
		*///?}
		context.pose().popMatrix();
	}

	/** Mnoży kanał alfa koloru przez przezroczystość 0..1. */
	private static int fade(int argb, float opacity) {
		return Math.round((argb >>> 24) * opacity) << 24 | argb & 0xFFFFFF;
	}
	private boolean ready(Minecraft client, FabricClientCommandSource source) {
		if (!this.on()) {
			this.say(source, Lang.t("Włącz moduł Waypoints w menu moda."));
			return false;
		}

		return client.player != null && client.level != null;
	}

	/** Z klawisza nie ma źródła komendy, więc odpowiedź idzie przez czat gry. */
	private void say(FabricClientCommandSource source, String message) {
		if (source != null) {
			source.sendFeedback(Component.literal(message));
		} else {
			//? if <26.1.2 {
			Minecraft.getInstance().gui.getChat().addMessage(Component.literal(message));
			//?}
			//? if >=26.2 {
			/*Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal(message));
			*///?}
			//? if =26.1.2 {
			/*Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.literal(message));
			*///?}
		}
	}

	private Point find(Minecraft client, String name) {
		return this.here(client).stream().filter(point -> point.name().equalsIgnoreCase(name)).findFirst().orElse(null);
	}

	private static String world(Minecraft client) {
		ServerData server = client.getCurrentServer();
		if (server != null) {
			return server.ip;
		}

		return client.getSingleplayerServer() != null ? "sp:" + client.getSingleplayerServer().getWorldData().getLevelName() : "?";
	}

	private static String dim(Minecraft client) {
		return client.level.dimension().identifier().toString();
	}

	private List<Point> points() {
		if (this.points == null) {
			this.points = new ArrayList<>();
			try {
				for (JsonElement element : JsonParser.parseString(this.data.get()).getAsJsonArray()) {
					JsonObject o = element.getAsJsonObject();
					// Punkty z 1.0.31 nie mają koloru ani ikony: dostają domyślny kolor, bez ikony.
					this.points.add(new Point(o.get("w").getAsString(), o.get("d").getAsString(), o.get("n").getAsString(),
						o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt(),
						o.has("c") ? o.get("c").getAsInt() : 0xFF55FFFF, o.has("i") ? o.get("i").getAsString() : "",
						o.has("h") && o.get("h").getAsBoolean(), o.has("s") ? o.get("s").getAsString() : "",
						o.has("t") ? o.get("t").getAsString() : "", o.has("b") ? readBlocks(o.getAsJsonArray("b")) : List.of()));
				}
			} catch (RuntimeException e) {
				// Uszkodzone dane to pusta lista, nie crash; następny zapis je nadpisze.
				this.points.clear();
			}
		}

		return this.points;
	}

	private static List<BlockPos> readBlocks(JsonArray array) {
		List<BlockPos> blocks = new ArrayList<>();
		for (JsonElement element : array) {
			if (blocks.size() < MAX_BLOCKS) {
				blocks.add(BlockPos.of(element.getAsLong()));
			}
		}

		return List.copyOf(blocks);
	}

	private void save() {
		JsonArray array = new JsonArray();
		for (Point point : this.points) {
			JsonObject o = new JsonObject();
			o.addProperty("w", point.world());
			o.addProperty("d", point.dim());
			o.addProperty("n", point.name());
			o.addProperty("x", point.x());
			o.addProperty("y", point.y());
			o.addProperty("z", point.z());
			o.addProperty("c", point.color());
			o.addProperty("i", point.icon());
			if (point.hidden()) {
				o.addProperty("h", true);
			}

			if (point.fromParty()) {
				o.addProperty("s", point.sharedBy());
			}

			if (!point.look().isEmpty()) {
				o.addProperty("t", point.look());
			}

			if (!point.blocks().isEmpty()) {
				JsonArray blocks = new JsonArray();
				point.blocks().forEach(block -> blocks.add(block.asLong()));
				o.add("b", blocks);
			}

			array.add(o);
		}

		this.data.set(array.toString());
		ConfigManager.save();
	}
}
