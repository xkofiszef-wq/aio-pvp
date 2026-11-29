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
import net.minecraft.gizmos.TextGizmo;
//? if <26.1.2 {
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
//?}
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.PixelGrid;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.WaypointScreen;

/**
 * Waypointy: punkt z nazwą, kolorem i (opcjonalnie) własną ikoną. Dodasz go w menu waypointów (klawisz albo przycisk
 * w ustawieniach), klawiszem "dodaj tutaj" albo komendą /waypoint. W świecie: pionowa wiązka, ramka, ikona, nazwa i dystans.
 * Zapis w configu (ukryte ustawienie "data"), osobno dla każdego serwera/świata i wymiaru.
 */
public final class Waypoints extends Module {
	/** Klawisze (Opcje -> Sterowanie, domyślnie nieprzypisane); ustawiane przy rejestracji klawiszy. */
	public static KeyMapping key;
	public static KeyMapping menuKey;
	/** Napis dalej niż tyle bloków jest przesuwany na promień do punktu, żeby zawsze mieścił się w polu widzenia. */
	private static final double LABEL_MAX_DISTANCE = 24.0;
	private static final double BEAM_HEIGHT = 320.0;
	/** Dalej niż tyle bloków (w poziomie) wiązka jest przysuwana do kamery; mniej niż najmniejsze dalekie cięcie (2 chunki x 16 x 4). */
	private static final double BEAM_MAX_DISTANCE = 96.0;
	/** Szerokość ikony jako ułamek odległości od kamery: stały rozmiar na ekranie. */
	private static final double ICON_WIDTH_PER_BLOCK = 0.15;

	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor punktów", 0xFF55FFFF, false));
	public final Setting.Num labelSize = this.add(new Setting.Num("label_size", "Rozmiar napisu", 1.0, 0.5, 5.0, 0.1, "x"));
	public final Setting.Num beamWidth = this.add(new Setting.Num("beam_width", "Grubość wiązki", 0.0, 0.0, 1.5, 0.05, " bl"));
	public final Setting.Num opacity = this.add(new Setting.Num("opacity", "Przezroczystość waypointów", 100.0, 10.0, 100.0, 5.0, "%"));
	public final Setting.Bool alwaysNames = this.add(new Setting.Bool("always_names", "Zawsze pokazuj nazwy", false));
	public final Setting.Bool deathWaypoint = this.add(new Setting.Bool("death_waypoint", "Waypoint po śmierci", false));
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
				client.schedule(() -> client.setScreen(new WaypointScreen(null)));
				//?}
				//? if >=26.2 {
				/*client.execute(() -> client.gui.setScreen(new WaypointScreen(null)));
				*///?}
				//? if =26.1.2 {
				/*client.execute(() -> client.setScreen(new WaypointScreen(null)));
				*///?}
				return 1;
			})));
	}

	/** Klawisze; wołane co tick. */
	public void tick(Minecraft client) {
		this.trackDeath(client);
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
				client.setScreen(new WaypointScreen(null));
			//?} else {
			/*if (this.on() && client.player != null && client.gui.screen() == null) {
				client.gui.setScreen(new WaypointScreen(null));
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
				String name = "Death";
				for (int i = 2; this.find(client, name) != null; i++) {
					name = "Death " + i;
				}

				this.create(client, name, this.lastAlivePos.getX(), this.lastAlivePos.getY(), this.lastAlivePos.getZ(), 0xFFFF3030, "");
				this.say(null, Lang.t("Dodano waypoint: ") + name);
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
	 * Rysowane razem z podświetleniem bloku, w zakresie gizmo otwartym przez {@link pl.kerf.project.render.WorldOverlays}.
	 * Zawsze widać wiązkę (i ikonę, jeśli punkt ją ma); nazwa z dystansem pojawia się, gdy patrzysz na wiązkę.
	 */
	public void submit(Minecraft client) {
		//? if <26.2 {
		net.minecraft.client.Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*net.minecraft.client.Camera camera = client.gameRenderer.mainCamera();
		*///?}
		Vec3 eye = camera.position();
		Vec3 forward = new Vec3(camera.forwardVector());
		Vec3 right = new Vec3(camera.leftVector()).scale(-1.0);
		Vec3 up = new Vec3(camera.upVector());
		float opacity = this.opacity.f() / 100.0F;
		double lookFlat = Math.sqrt(forward.x * forward.x + forward.z * forward.z);
		for (Point point : this.here(client)) {
			if (point.hidden()) {
				continue;
			}

			int argb = fade(point.color(), opacity);
			Vec3 base = new Vec3(point.x() + 0.5, point.y(), point.z() + 0.5);
			Vec3 beamTop = base.add(0.0, BEAM_HEIGHT, 0.0);
			boolean hasIcon = !point.icon().isEmpty();
			double dx = base.x - eye.x;
			double dz = base.z - eye.z;
			double flat = Math.sqrt(dx * dx + dz * dz);
			// Patrzysz na wiązkę, gdy kierunek spojrzenia (w poziomie) mija ją o mniej niż ~2,5 stopnia albo o pół bloku z bliska.
			boolean hover = flat < 0.5 || lookFlat > 1.0E-4
				&& Math.acos(Math.max(-1.0, Math.min(1.0, (dx * forward.x + dz * forward.z) / (flat * lookFlat)))) < Math.max(Math.toRadians(2.5), Math.atan(0.5 / flat));
			if (!hasIcon && !hover && !this.alwaysNames.on()) {
				this.beam(eye, base, beamTop, argb);
				continue;
			}

			// Ikona wisi nad punktem; nazwa bez ikony pojawia się na wiązce dokładnie tam, gdzie patrzysz.
			Vec3 anchor = base.add(0.0, 1.5, 0.0);
			if (!hasIcon && lookFlat > 1.0E-4) {
				double lookY = eye.y + forward.y / lookFlat * flat;
				anchor = new Vec3(base.x, Math.max(base.y + 0.5, Math.min(base.y + BEAM_HEIGHT, lookY)), base.z);
			}

			double distance = eye.distanceTo(anchor);
			Vec3 at = distance > LABEL_MAX_DISTANCE ? eye.add(anchor.subtract(eye).scale(LABEL_MAX_DISTANCE / distance)) : anchor;
			double shown = Math.max(eye.distanceTo(at), 2.0);
			// Rozmiar rośnie z odległością od kamery, więc na ekranie zostaje taki sam.
			float scale = (float) (TextGizmo.Style.DEFAULT_SCALE * this.labelSize.f() * shown / 3.0);
			// Jednostka napisu: 1 piksel czcionki = scale / 16 bloku; tekst rysuje się od punktu w dół.
			double unit = scale / 16.0;
			double pad = 2.0 * unit;
			boolean labelShown = hover || this.alwaysNames.on();
			if (!hasIcon) {
				this.beam(eye, base, beamTop, argb);
			} else {
				// Wiązka przerywa się tam, gdzie wisi ikona (i napis pod nią), żeby nie przecinała rysunku.
				// Rozmiary ikony i napisu policzone w odległości napisu przeliczamy na odległość samego punktu.
				double iconW = ICON_WIDTH_PER_BLOCK * shown * this.labelSize.f();
				double back = Math.max(distance, 2.0) / shown;
				double low = anchor.y - ((labelShown ? 9.0 * unit + 3.0 * pad : pad)) * back;
				double high = anchor.y + (3.0 * pad + iconW + 0.04 * shown) * back;
				if (low > base.y) {
					this.beam(eye, base, new Vec3(base.x, low, base.z), argb);
				}

				if (high < beamTop.y) {
					this.beam(eye, new Vec3(base.x, high, base.z), beamTop, argb);
				}
			}

			if (labelShown) {
				String text = point.name() + " " + Math.round(eye.distanceTo(base)) + "m";
				double textW = client.font.width(text) * unit;
				double textH = 9.0 * unit;
				if (this.labelBackground.on()) {
					// Tło lekko za tekstem (dalej od kamery), żeby nie przykrywało liter. Kolejność wierzchołków decyduje o stronie, z której kwadrat widać.
					Vec3 c = at.add(forward.scale(0.02 * shown));
					Vec3 tl = c.add(right.scale(-textW / 2.0 - pad)).add(up.scale(pad));
					Vec3 tr = c.add(right.scale(textW / 2.0 + pad)).add(up.scale(pad));
					Vec3 br = tr.subtract(up.scale(textH + 2.0 * pad));
					Vec3 bl = tl.subtract(up.scale(textH + 2.0 * pad));
					Gizmos.rect(tl, bl, br, tr, GizmoStyle.fill(fade(this.labelBackgroundColor.argb(), opacity))).setAlwaysOnTop();
				}

				// Alfa 254 zamiast 255: tekst trafia do tej samej warstwy co półprzezroczyste tło i rysuje się po nim.
				int textColor = Math.min(argb >>> 24, 254) << 24 | argb & 0xFFFFFF;
				//? if <26.1.2 {
				Gizmos.billboardText(text, at, TextGizmo.Style.forColorAndCentered(textColor).withScale(scale)).setAlwaysOnTop();
				//?} else {
				/*Gizmos.billboardText(text, at, TextGizmo.Style.forColor(textColor).withScale(scale)).setAlwaysOnTop();
				*///?}
			}

			if (hasIcon) {
				double iconW = ICON_WIDTH_PER_BLOCK * shown * this.labelSize.f();
				Vec3 center = at.add(up.scale(pad * 2.0 + iconW / 2.0 + 0.02 * shown));
				drawIcon(PixelGrid.decode(point.icon()), center, right, up, iconW / PixelGrid.SIZE, opacity);
			}
		}
	}

	/** Mnoży kanał alfa koloru przez przezroczystość 0..1. */
	private static int fade(int argb, float opacity) {
		return Math.round((argb >>> 24) * opacity) << 24 | argb & 0xFFFFFF;
	}

	/** Ikona jako płaskie kolorowe kwadraty zwrócone do kamery; pusty piksel nic nie rysuje. */
	private static void drawIcon(int[] grid, Vec3 center, Vec3 right, Vec3 up, double cell, float opacity) {
		int n = PixelGrid.SIZE;
		for (int i = 0; i < grid.length; i++) {
			if (grid[i] >>> 24 == 0) {
				continue;
			}

			double x0 = (i % n - n / 2.0) * cell;
			double y0 = (n / 2.0 - i / n) * cell;
			Vec3 a = center.add(right.scale(x0)).add(up.scale(y0));
			Vec3 b = a.add(right.scale(cell));
			Vec3 c = b.subtract(up.scale(cell));
			Vec3 d = a.subtract(up.scale(cell));
			Gizmos.rect(a, d, c, b, GizmoStyle.fill(fade(grid[i], opacity))).setAlwaysOnTop();
		}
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
