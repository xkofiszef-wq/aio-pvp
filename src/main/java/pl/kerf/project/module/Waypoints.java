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
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.PixelGrid;
import pl.kerf.project.config.Setting;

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
	/** Dalej niż tyle bloków (w poziomie) wiązka jest przysuwana do kamery; mniej niż najmniejsze dalekie cięcie (2 chunki x 16 x 4). */
	private static final double BEAM_MAX_DISTANCE = 96.0;

	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor punktów", 0xFF55FFFF, false));
	public final Setting.Num markerSize = this.add(new Setting.Num("marker_size", "Rozmiar znacznika", 1.0, 0.5, 2.0, 0.1, "x"));
	public final Setting.Num maxDistance = this.add(new Setting.Num("max_distance", "Maksymalny dystans (0 = bez limitu)", 0.0, 0.0, 2000.0, 50.0, " bl"));
	public final Setting.Bool edgePin = this.add(new Setting.Bool("edge_pin", "Przypinaj do krawędzi ekranu", true));
	public final Setting.Bool showBeam = this.add(new Setting.Bool("show_beam", "Wiązka (beacon)", true));
	public final Setting.Num beamWidth = this.add(new Setting.Num("beam_width", "Grubość wiązki", 0.0, 0.0, 1.5, 0.05, " bl"));
	public final Setting.Num opacity = this.add(new Setting.Num("opacity", "Przezroczystość waypointów", 100.0, 10.0, 100.0, 5.0, "%"));
	public final Setting.Bool alwaysNames = this.add(new Setting.Bool("always_names", "Zawsze pokazuj nazwy", false));
	public final Setting.Bool deathWaypoint = this.add(new Setting.Bool("death_waypoint", "Waypoint po śmierci", true));
	public final Setting.Bool deathTimer = this.add(new Setting.Bool("death_timer", "Punkt śmierci: odliczanie 5:00 i znika po dojściu", true));
	public final Setting.Bool deathShare = this.add(new Setting.Bool("death_share", "Punkt śmierci: udostępnij party", false));
	public final Setting.Bool labelBackground = this.add(new Setting.Bool("label_background", "Tło napisu", true));
	public final Setting.Color labelBackgroundColor = this.add(new Setting.Color("label_background_color", "Kolor tła napisu", 0x80000000, true));
	private final Setting.Str data = this.add(new Setting.Str("data", "Punkty", "[]")).hide();
	/** Twoje punkty udostępnione party ("świat|wymiar|x|y|z"): przycisk udostępniania cofa udostępnienie. */
	private final Setting.Str sharedData = this.add(new Setting.Str("shared", "Udostępnione party", "")).hide();
	private java.util.Set<String> shared;
	/** Sparsowane {@link #data}; null = trzeba wczytać (start, reset). */
	private List<Point> points;

	/**
	 * icon = rysunek w formacie {@link PixelGrid} albo pusty tekst (bez ikony). hidden = wyłączony oczkiem na liście (nie rysuje się
	 * w świecie). sharedBy = nick osoby z party, która udostępniła punkt (pusty = twój własny).
	 */
	public record Point(String world, String dim, String name, int x, int y, int z, int color, String icon, boolean hidden, String sharedBy) {
		public Point(String world, String dim, String name, int x, int y, int z, int color, String icon) {
			this(world, dim, name, x, y, z, color, icon, false, "");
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

	/** Klawisze; wołane co tick. */
	public void tick(Minecraft client) {
		this.trackDeath(client);
		if (this.on()) {
			this.expireDeaths(client);
		}
		while (key != null && key.consumeClick()) {
			//? if <26.2 {
			if (this.on() && client.player != null && client.screen == null) {
			//?} else {
			/*if (this.on() && client.player != null && client.gui.screen() == null) {
			*///?}
				this.addHere(null, null);
			}
		}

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
		String label = name == null || name.isBlank() ? "Waypoint " + (this.here(client).size() + 1) : name.strip();
		if (this.find(client, label) != null) {
			return Lang.t("Waypoint o takiej nazwie już istnieje: ") + label;
		}

		this.points().add(new Point(world(client), dim(client), label, x, y, z, argb | 0xFF000000, icon));
		this.save();
		return null;
	}

	/** Zmienia istniejący punkt (nazwa, pozycja, kolor, ikona); zwraca tekst błędu albo null, gdy się udało. */
	public String update(Minecraft client, Point old, String name, int x, int y, int z, int argb, String icon) {
		String label = name == null || name.isBlank() ? old.name() : name.strip();
		Point clash = this.find(client, label);
		if (clash != null && !clash.equals(old)) {
			return Lang.t("Waypoint o takiej nazwie już istnieje: ") + label;
		}

		int index = this.points().indexOf(old);
		if (index < 0) {
			return Lang.t("Nie ma takiego waypointa: ") + old.name();
		}

		Point updated = new Point(old.world(), old.dim(), label, x, y, z, argb | 0xFF000000, icon, old.hidden(), old.sharedBy());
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
			this.points().set(index, new Point(point.world(), point.dim(), point.name(), point.x(), point.y(), point.z(), point.color(), point.icon(), !point.hidden(), point.sharedBy()));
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

		String error = this.create(client, name, client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ(), this.color.argb(), "");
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
		if (!this.showBeam.on()) {
			return;
		}

		//? if <26.2 {
		net.minecraft.client.Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*net.minecraft.client.Camera camera = client.gameRenderer.mainCamera();
		*///?}
		Vec3 eye = camera.position();
		float opacity = this.opacity.f() / 100.0F;
		for (Point point : this.here(client)) {
			if (point.hidden() || this.tooFar(eye, point)) {
				continue;
			}

			Vec3 base = new Vec3(point.x() + 0.5, point.y(), point.z() + 0.5);
			this.beam(eye, base, base.add(0.0, BEAM_HEIGHT, 0.0), fade(point.color(), opacity));
		}
	}

	private boolean tooFar(Vec3 eye, Point point) {
		int max = this.maxDistance.i();
		return max > 0 && eye.distanceTo(new Vec3(point.x() + 0.5, point.y(), point.z() + 0.5)) > max;
	}

	// ---------- znaczniki na HUD-zie ----------

	private static final int MARKER = 16;
	private static final int PIN_MARGIN = 28;
	private static final int PIN_MARGIN_BOTTOM = 66;
	private static final int ARROW_FADE_PIXELS = 12;
	private static final int LABEL_NEAR_BLOCKS = 8;
	private static final int AIM_RADIUS = 14;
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

			Vec3 d = new Vec3(point.x() + 0.5, point.y() + 1.6, point.z() + 0.5).subtract(eye);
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

		// Dalekie najpierw, żeby bliski znacznik rysował się nad dalekim.
		shown.sort(java.util.Comparator.comparingDouble(Shown::distance).reversed());
		float opacity = this.opacity.f() / 100.0F;
		float fadeStep = client.getDeltaTracker().getRealtimeDeltaTicks() / 3.0F;
		java.util.Map<String, Float> fades = new java.util.HashMap<>();
		for (Shown s : shown) {
			Point point = s.point();
			float alpha = opacity * distanceFade(s.distance());
			double far = Math.max(0.0, Math.min(1.0, (s.distance() - 16.0) / 384.0));
			int size = Math.max(9, Math.round((float) (MARKER * this.markerSize.f() * (1.0 - 0.35 * far))));
			String id = point.world() + "|" + point.dim() + "|" + point.name();
			double half = size / 2.0;
			boolean aimed = s.arrow() <= 0.0F && (s.distance() <= LABEL_NEAR_BLOCKS
				|| Math.abs(s.x() - sw / 2.0) <= half + AIM_RADIUS && Math.abs(s.y() - sh / 2.0) <= half + AIM_RADIUS);
			float labelFade = this.labelFades.getOrDefault(id, 0.0F);
			boolean wanted = aimed || this.alwaysNames.on() && s.arrow() <= 0.0F;
			labelFade = wanted ? Math.min(1.0F, labelFade + fadeStep) : Math.max(0.0F, labelFade - fadeStep);
			if (labelFade > 0.0F) {
				fades.put(id, labelFade);
			}

			if (alpha <= 0.0F) {
				continue;
			}

			int x0 = (int) Math.round(s.x() - half);
			int y0 = (int) Math.round(s.y() - half);
			this.drawBadge(context, client.font, point, x0, y0, size, alpha);
			int meters = (int) Math.round(s.distance());
			if (s.arrow() > 0.0F) {
				drawArrow(context, s, size, alpha * s.arrow(), point.color());
				String text = meters + "m";
				int a = Math.round(255 * alpha * s.arrow());
				context.drawString(client.font, text, (int) Math.round(s.x() - client.font.width(text) / 2.0), (int) Math.round(s.y() + half + 3), a << 24 | 0xFFFFFF, true);
			}

			if (labelFade > 0.0F) {
				this.drawLabel(context, client.font, point, meters, s.x(), s.y() + half + 3, alpha * labelFade);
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

	private void drawBadge(net.minecraft.client.gui.GuiGraphics context, net.minecraft.client.gui.Font font, Point point, int x, int y, int size, float alpha) {
		int radius = Math.max(3, size / 4);
		pl.kerf.libs.theme.Draw.roundExact(context, x - 1, y - 1, size + 2, size + 2, radius + 1, withAlpha(0x000000, alpha * 0.55F));
		pl.kerf.libs.theme.Draw.roundExact(context, x, y, size, size, radius, withAlpha(point.color(), alpha * 0.95F));
		boolean light = luminance(point.color()) > 150.0;
		int glyph = withAlpha(light ? 0x101010 : 0xFFFFFF, alpha);
		if (!point.icon().isEmpty()) {
			int[] grid = PixelGrid.decode(point.icon());
			int n = PixelGrid.SIZE;
			float k = (size - 4.0F) / n;
			context.pose().pushMatrix();
			context.pose().translate(x + 2, y + 2);
			context.pose().scale(k, k);
			for (int i = 0; i < grid.length; i++) {
				if (grid[i] >>> 24 != 0) {
					context.fill(i % n, i / n, i % n + 1, i / n + 1, fade(grid[i], alpha));
				}
			}

			context.pose().popMatrix();
			return;
		}

		if (point.name().regionMatches(true, 0, "Death", 0, 5) || point.name().startsWith("Śmierć") || this.deathLeft(point) >= 0) {
			int pad = Math.max(3, size / 4);
			for (int i = 0; i < size - 2 * pad; i++) {
				context.fill(x + pad + i, y + pad + i, x + pad + i + 1, y + pad + i + 1, glyph);
				context.fill(x + size - pad - 1 - i, y + pad + i, x + size - pad - i, y + pad + i + 1, glyph);
			}

			return;
		}

		String initial = point.name().isBlank() ? "•" : point.name().substring(0, point.name().offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT);
		context.drawString(font, initial, x + (size - font.width(initial)) / 2 + 1, y + (size - 8) / 2 + 1, glyph, false);
	}

	private static void drawArrow(net.minecraft.client.gui.GuiGraphics context, Shown s, int size, float alpha, int color) {
		double offset = size / 2.0 + 7.0;
		context.pose().pushMatrix();
		context.pose().translate((float) (s.x() + s.dirX() * offset), (float) (s.y() + s.dirY() * offset));
		context.pose().rotate((float) Math.atan2(s.dirX(), -s.dirY()));
		int argb = withAlpha(color, alpha);
		for (int row = 0; row < 5; row++) {
			context.fill(-row, -4 + row, row + 1, -3 + row, argb);
		}

		context.pose().popMatrix();
	}

	private void drawLabel(net.minecraft.client.gui.GuiGraphics context, net.minecraft.client.gui.Font font, Point point, int meters, double cx, double top, float alpha) {
		String title = point.fromParty() ? point.name() + " (" + point.sharedBy() + ")" : point.name();
		long left = this.deathLeft(point);
		String lore = left < 0 ? meters + "m" : meters + "m  " + left / 60000 + ":" + String.format(java.util.Locale.ROOT, "%02d", left / 1000 % 60);
		int w = Math.max(font.width(title), font.width(lore)) + 10;
		int x = (int) Math.round(cx - w / 2.0);
		int y = (int) Math.round(top);
		if (this.labelBackground.on()) {
			pl.kerf.libs.theme.Draw.roundExact(context, x, y, w, 24, 4, fade(this.labelBackgroundColor.argb(), alpha));
		}

		int a = Math.round(255 * alpha);
		context.drawString(font, title, x + (w - font.width(title)) / 2, y + 3, a << 24 | 0xFFFFFF, false);
		context.drawString(font, lore, x + (w - font.width(lore)) / 2, y + 13, a << 24 | 0xBBBBBB, false);
	}

	private static int withAlpha(int rgb, float alpha) {
		return Math.max(0, Math.min(255, Math.round(alpha * 255))) << 24 | rgb & 0xFFFFFF;
	}

	private static double luminance(int rgb) {
		return 0.299 * (rgb >> 16 & 0xFF) + 0.587 * (rgb >> 8 & 0xFF) + 0.114 * (rgb & 0xFF);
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
						o.has("h") && o.get("h").getAsBoolean(), o.has("s") ? o.get("s").getAsString() : ""));
				}
			} catch (RuntimeException e) {
				// Uszkodzone dane to pusta lista, nie crash; następny zapis je nadpisze.
				this.points.clear();
			}
		}

		return this.points;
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

			array.add(o);
		}

		this.data.set(array.toString());
		ConfigManager.save();
	}
}
