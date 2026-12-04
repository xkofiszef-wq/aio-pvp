package pl.kerf.project.module;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
//? if <26.1.2 {
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
//?} else {
/*import net.minecraft.world.level.block.Block;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.1.2 {
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.client.KeyMapping;
import net.minecraft.client.Camera;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if <26.1.2 {
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
//?} else {
/*import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
//? if >=26.1.2 {
/*import net.minecraft.core.BlockPos;
*///?}
import net.minecraft.world.phys.Vec3;
//? if >=26.1.2 {
/*import net.minecraft.world.phys.AABB;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
*///?}
import pl.kerf.project.config.Setting;

/**
 * Markery: środkowy przycisk myszy stawia znacznik w miejscu, na które patrzysz (z ikoną bloku, dystansem i
 * współrzędnymi); na mobie marker przyczepia się do niego i jedzie razem z nim. Znaczniki widzą też osoby z party
 * ({@link Party}), jeśli moduł Party jest włączony.
 */
public final class Markers extends Module {
	/** Klawisz stawiania markera (Opcje -> Sterowanie, domyślnie środkowy przycisk myszy). */
	public static KeyMapping key;
	/** Klawisz usuwania markera, na który patrzysz (domyślnie Delete): działa tylko u ciebie, także na markerach od party. */
	public static KeyMapping deleteKey;
	private static final int MAX_PER_OWNER = 3;

	public final Setting.Num scale = this.add(new Setting.Num("scale", "Skala", 1.0, 0.5, 4.0, 0.1, "x"));
	public final Setting.Num duration = this.add(new Setting.Num("duration", "Czas widoczności", 120.0, 10.0, 600.0, 10.0, " s"));
	public final Setting.Bool beacon = this.add(new Setting.Bool("beacon", "Beacon (słup światła)", false));
	public final Setting.Num beaconWidth = this.add(new Setting.Num("beacon_width", "Grubość beacona", 0.6, 0.1, 1.5, 0.1, " bl"));
	//? if <26.1.2 {
	public final Setting.Bool animate =this.add(new Setting.Bool("animate", "Animuj marker", true));
	//?} else {
	/*public final Setting.Bool animate = this.add(new Setting.Bool("animate", "Animuj marker", true));
	*///?}
	public final Setting.Bool edgePin = this.add(new Setting.Bool("edge_pin", "Przypinaj do krawędzi ekranu", true));
	public final Setting.Bool placeSound = this.add(new Setting.Bool("place_sound", "Dźwięk stawiania markera", true));
	public final Setting.Num soundVolume = this.add(new Setting.Num("sound_volume", "Głośność dźwięku markera", 0.8, 0.0, 1.0, 0.1, ""));
	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor markera", 0xFF5EC8FF, false));
	public final Setting.Bool showBlock = this.add(new Setting.Bool("show_block", "Pokaż blok obok markera", true));
	public final Setting.Mode showOwner = this.add(new Setting.Mode("show_owner", "Pokaż autora", 0, "Zawsze", "Po najechaniu", "Nigdy"));
	public final Setting.Mode showDescription = this.add(new Setting.Mode("show_description", "Pokaż nazwę bloku", 1, "Zawsze", "Po najechaniu", "Nigdy"));
	public final Setting.Mode showDistance = this.add(new Setting.Mode("show_distance", "Pokaż dystans", 1, "Zawsze", "Po najechaniu", "Nigdy"));
	public final Setting.Mode showCoordinates = this.add(new Setting.Mode("show_coordinates", "Pokaż współrzędne", 1, "Zawsze", "Po najechaniu", "Nigdy"));
	public final Setting.Str ownerSuffix = this.add(new Setting.Str("owner_suffix", "Dopisek autora", "'s Marker"));

	/**
	 * Marker w świecie. kind = id bloku albo (gdy uuid != null) id typu encji. Marker na encji jedzie za nią:
	 * znika, gdy encja przestaje istnieć (zginęła, wybuchła, zniknęła) po tym, jak już ją widzieliśmy.
	 */
	private static final class Marker {
		final String owner;
		final String dim;
		final String kind;
		final UUID uuid;
		final long born;
		Vec3 pos;
		Entity entity;
		boolean seen;

		Marker(String owner, Vec3 pos, String dim, String kind, UUID uuid, long born) {
			this.owner = owner;
			this.pos = pos;
			this.dim = dim;
			this.kind = kind;
			this.uuid = uuid;
			this.born = born;
		}
	}

	private final List<Marker> markers = new ArrayList<>();
	private long lastPing;

	public Markers() {
		super("markers", "Markers", "Środkowy przycisk myszy stawia marker w miejscu (albo na mobie), na które patrzysz; widzą go też osoby z party (moduł Party). Wszystko po stronie klienta.", Category.MISC, false);
		this.preview = false;
	}

	public int markerCount() {
		return this.markers.size();
	}

	/** Marker od członka party (wiadomość {@code m x y z wymiar rodzaj [uuid]}); zwraca false, gdy wiadomość jest zepsuta. */
	public boolean receive(String owner, String[] p) {
		if (p.length < 6) {
			return false;
		}

		try {
			Vec3 pos = new Vec3(Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]));
			// Siódme pole (opcjonalne) to UUID encji, do której marker jest przyczepiony.
			UUID uuid = p.length > 6 && !p[6].equals("-") ? UUID.fromString(p[6]) : null;
			this.addMarker(new Marker(owner, pos, p[4], p[5], uuid, System.currentTimeMillis()));
			this.ding(Minecraft.getInstance(), pos, p[4], false);
			return true;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	private void addMarker(Marker marker) {
		// Ten sam marker tego samego autora (ten sam cel albo punkt prawie w tym samym miejscu) odświeża poprzedni zamiast dublować się,
		// np. gdy ta sama wiadomość dojdzie dwiema drogami.
		// Nick porównujemy bez względu na wielkość liter; ten sam cel w promieniu 2 bloków to ten sam marker. Marker na tym samym mobie
		// od tego samego autora zawsze zastępuje poprzedni (mob się rusza). Dubel od innej osoby w ciągu 5 s też się scala.
		this.markers.removeIf(m -> {
			boolean sameOwner = m.owner.equalsIgnoreCase(marker.owner);
			if (sameOwner && marker.uuid != null && marker.uuid.equals(m.uuid)) {
				return true;
			}

			boolean near = m.kind.equals(marker.kind) && java.util.Objects.equals(m.uuid, marker.uuid) && m.pos.distanceToSqr(marker.pos) < 4.0;
			return near && (sameOwner || marker.born - m.born < 5000L);
		});
		List<Marker> mine = this.markers.stream().filter(m -> m.owner.equalsIgnoreCase(marker.owner)).toList();
		if (mine.size() >= MAX_PER_OWNER) {
			this.markers.remove(mine.get(0));
		}

		this.markers.add(marker);
	}

	// ---------- stawianie markera ----------

	/** Klawisz i wygasanie; wołane co tick. */
	public void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			this.markers.clear();
			return;
		}

		while (key != null && key.consumeClick()) {
			//? if <26.2 {
			if (this.on() && client.screen == null) {
			//?} else {
			/*if (this.on() && client.gui.screen() == null) {
			*///?}
				this.ping(client);
			}
		}

		while (deleteKey != null && deleteKey.consumeClick()) {
			//? if <26.2 {
			if (this.on() && client.screen == null) {
			//?} else {
			/*if (this.on() && client.gui.screen() == null) {
			*///?}
				this.removeAimed(client);
			}
		}

		long now = System.currentTimeMillis();
		this.markers.removeIf(marker -> now - marker.born > this.duration.i() * 1000L);
	}

	/** Usuwa marker najbliżej środka ekranu (w stożku ok. 7 stopni); tylko lokalnie, nic nie idzie do party. */
	private void removeAimed(Minecraft client) {
		String dim = client.level.dimension().identifier().getPath();
		float tickProgress = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 eye = client.player.getEyePosition(tickProgress);
		Vec3 look = client.player.getViewVector(tickProgress);
		Marker best = null;
		double bestCos = Math.cos(Math.toRadians(7.0));
		for (Marker marker : this.markers) {
			Vec3 to = marker.pos.subtract(eye);
			if (marker.dim.equals(dim) && to.lengthSqr() > 1.0E-6) {
				double cos = to.normalize().dot(look);
				if (cos > bestCos) {
					bestCos = cos;
					best = marker;
				}
			}
		}

		if (best != null) {
			this.markers.remove(best);
			this.playSound(client, client.player.getEyePosition(), 0.7F);
		}
	}

	/** Dźwięk stawiania: własny marker brzmi zwyczajnie, cudzy dochodzi ze strony markera (najwyżej 6 bloków od ciebie, żeby było go słychać). */
	private void ding(Minecraft client, Vec3 pos, String dim, boolean own) {
		if (!this.placeSound.on() || client.level == null || client.player == null || !client.level.dimension().identifier().getPath().equals(dim)) {
			return;
		}

		float volume = this.soundVolume.f();
		var sound = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value();
		if (own) {
			client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, 1.4F, volume));
			return;
		}

		Vec3 eye = client.player.getEyePosition();
		Vec3 dir = pos.subtract(eye);
		double dist = dir.length();
		Vec3 at = dist < 1.0E-3 ? eye : eye.add(dir.scale(Math.min(dist, 6.0) / dist));
		client.level.playLocalSound(at.x, at.y, at.z, sound, net.minecraft.sounds.SoundSource.PLAYERS, volume, 1.4F, false);
	}

	private void playSound(Minecraft client, Vec3 pos, float volume) {
		var sound = net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value();
		client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, 0.7F, volume * this.soundVolume.f()));
	}

	private void ping(Minecraft client) {
		long now = System.currentTimeMillis();
		if (now - this.lastPing < 500L) {
			return;
		}

		float tickProgress = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		HitResult hit = client.player.pick(256.0, tickProgress, false);
		// Encja na linii wzroku (bliżej niż trafiony blok) wygrywa: marker przyczepia się do niej i jedzie razem z nią.
		Vec3 start = client.player.getEyePosition(tickProgress);
		Vec3 look = client.player.getViewVector(tickProgress);
		Vec3 end = start.add(look.scale(256.0));
		double blockDistance = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().distanceToSqr(start) : 256.0 * 256.0;
		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(client.player, start, end, client.player.getBoundingBox().expandTowards(look.scale(256.0)).inflate(1.0),
			entity -> !entity.isSpectator() && entity.isPickable(), blockDistance);
		String dim = client.level.dimension().identifier().getPath();
		String me = client.player.getName().getString();
		if (entityHit != null) {
			Entity target = entityHit.getEntity();
			this.lastPing = now;
			String type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
			Vec3 pos = target.getPosition(tickProgress).add(0.0, target.getBbHeight() + 0.6, 0.0);
			Marker marker = new Marker(me, pos, dim, type, target.getUUID(), now);
			marker.entity = target;
			marker.seen = true;
			this.addMarker(marker);
			this.ding(client, pos, dim, true);
			Modules.PARTY.broadcast(String.format(Locale.ROOT, "m %.1f %.1f %.1f %s %s %s", pos.x, pos.y, pos.z, dim, type, target.getUUID()));
			return;
		}

		if (hit.getType() != HitResult.Type.BLOCK) {
			return;
		}

		this.lastPing = now;
		BlockHitResult blockHit = (BlockHitResult) hit;
		BlockPos blockPos = blockHit.getBlockPos();
		Block block = client.level.getBlockState(blockPos).getBlock();
		String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
		// Znacznik tuż nad trafioną ścianą, żeby nie wchodził w blok.
		Vec3 pos = blockHit.getLocation().add(Vec3.atLowerCornerOf(blockHit.getDirection().getUnitVec3i()).scale(0.3));
		this.addMarker(new Marker(me, pos, dim, blockId, null, now));
		this.ding(client, pos, dim, true);
		Modules.PARTY.broadcast(String.format(Locale.ROOT, "m %.1f %.1f %.1f %s %s -", pos.x, pos.y, pos.z, dim, blockId));
	}

	/** Ustawia pozycję markera z encji; false = encja zniknęła i marker ma zniknąć. */
	private static boolean follow(Minecraft client, Marker marker, float tickProgress) {
		if (marker.uuid == null) {
			return true;
		}

		if (marker.entity == null || marker.entity.isRemoved()) {
			Entity found = null;
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity.getUUID().equals(marker.uuid)) {
					found = entity;
					break;
				}
			}

			if (found == null) {
				// Jeszcze jej nie widzieliśmy (poza zasięgiem): marker stoi na miejscu z wiadomości; po zniknięciu widzianej encji znika.
				return !marker.seen;
			}

			marker.entity = found;
			marker.seen = true;
		}

		if (!marker.entity.isAlive()) {
			return false;
		}

		marker.pos = marker.entity.getPosition(tickProgress).add(0.0, marker.entity.getBbHeight() + 0.6, 0.0);
		return true;
	}

	// ---------- rysowanie ----------

	/** Wysokość słupa światła nad markerem. */
	private static final double BEACON_HEIGHT = 96.0;

	/**
	 * Beacon: półprzezroczysty słup w kolorze markera, domyślnie tak gruby jak hitbox gracza (0,6 bloku); widać go przez ściany.
	 * Wołane w zakresie gizmo otwartym przez {@link pl.kerf.project.render.WorldOverlays}.
	 */
	public void submit(Minecraft client) {
		String dim = client.level.dimension().identifier().getPath();
		double half = this.beaconWidth.f() / 2.0;
		int argb = this.color.argb();
		int fill = Math.min(argb >>> 24, 110) << 24 | argb & 0xFFFFFF;
		//? if <26.2 {
		Vec3 eye = client.gameRenderer.getMainCamera().position();
		//?} else {
		/*Vec3 eye = client.gameRenderer.mainCamera().position();
		*///?}
		for (Marker marker : this.markers) {
			if (marker.dim.equals(dim)) {
				// Daleki beacon wypadłby za dalekie cięcie kamery: przysuwamy go wzdłuż linii wzroku (na ekranie wygląda tak samo).
				Vec3 bottom = marker.pos.add(0.0, -0.3, 0.0);
				Vec3 top = marker.pos.add(0.0, BEACON_HEIGHT, 0.0);
				double w = half;
				double flat = Math.hypot(bottom.x - eye.x, bottom.z - eye.z);
				if (flat > 96.0) {
					double k = 96.0 / flat;
					bottom = eye.add(bottom.subtract(eye).scale(k));
					top = eye.add(top.subtract(eye).scale(k));
					w *= k;
				}

				AABB box = new AABB(bottom.x - w, bottom.y, bottom.z - w, top.x + w, top.y, top.z + w);
				Gizmos.cuboid(box, GizmoStyle.strokeAndFill(argb, 1.5F, fill)).setAlwaysOnTop();
			}
		}
	}

	/** Rzutuje punkt świata na ekran HUD-u: {x, y, odległość od kamery} albo null, gdy punkt jest za kamerą. */
	public static double[] project(GuiGraphics context, Minecraft client, Vec3 point) {
		//? if <26.2 {
		Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*Camera camera = client.gameRenderer.mainCamera();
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
		Vec3 d = point.subtract(eye);
		double z = d.dot(forward);
		if (z < 0.05) {
			return null;
		}

		return new double[] {sw / 2.0 + d.dot(right) / z / tanX * sw / 2.0, sh / 2.0 - d.dot(up) / z / tanY * sh / 2.0, d.length()};
	}

	/** Jak ping w grach: ile ticków trwa płynne pojawianie się napisu. */
	private final java.util.Map<Marker, Float> labelFades = new java.util.IdentityHashMap<>();

	private record Shown(Marker marker, double distance, double x, double y, double dirX, double dirY, float arrow) {
	}

	/**
	 * Marker w stylu waypointów: kolorowa plakietka z ikoną bloku (albo literą celu), która maleje i blednie z dystansem.
	 * Poza ekranem albo za plecami przypina się do krawędzi ze strzałką i dystansem; napisy (autor, blok, dystans,
	 * współrzędne) pokazują się płynnie według ustawień, gdy celujesz w marker.
	 */
	public void render(GuiGraphics context, Minecraft client) {
		if (!this.on() || client.player == null || client.level == null || this.markers.isEmpty()) {
			this.labelFades.clear();
			return;
		}

		//? if <26.2 {
		Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*Camera camera = client.gameRenderer.mainCamera();
		*///?}
		Vec3 eye = camera.position();
		Vec3 forward = new Vec3(camera.forwardVector());
		Vec3 right = new Vec3(camera.leftVector()).scale(-1.0);
		Vec3 up = new Vec3(camera.upVector());
		int sw = context.guiWidth();
		int sh = context.guiHeight();
		// Prawdziwy kąt widzenia z tej klatki (z zoomem z innych modów i efektami sprintu), nie sam suwak FOV z opcji.
		//? if <26.1.2 {
		double fov = ((pl.kerf.project.mixin.GameRendererInvoker) client.gameRenderer).aio$getFov(camera, client.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);
		//?} else {
		/*double fov = camera.getFov();
		*///?}
		double tanY = Math.tan(Math.toRadians(fov) / 2.0);
		double tanX = tanY * sw / sh;
		String dim = client.level.dimension().identifier().getPath();
		float tickProgress = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		this.markers.removeIf(marker -> !follow(client, marker, tickProgress));
		boolean pin = this.edgePin.on();
		List<Shown> shown = new ArrayList<>();
		for (Marker marker : this.markers) {
			if (!marker.dim.equals(dim)) {
				continue;
			}

			Vec3 d = marker.pos.subtract(eye);
			double z = d.dot(forward);
			double dx = d.dot(right);
			double dy = d.dot(up);
			double x = z > 0.05 ? sw / 2.0 + dx / z / tanX * sw / 2.0 : Double.NaN;
			double y = z > 0.05 ? sh / 2.0 - dy / z / tanY * sh / 2.0 : Double.NaN;
			int margin = pin ? 28 : 10;
			int marginBottom = pin ? 66 : 10;
			boolean inside = z > 0.05 && x >= margin && x <= sw - margin && y >= margin && y <= sh - marginBottom;
			if (inside) {
				shown.add(new Shown(marker, d.length(), x, y, 0.0, 0.0, 0.0F));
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
				double halfW = sw / 2.0 - 28;
				double halfH = sh / 2.0 - (ey > 0.0 ? 66 : 28);
				double reachX = Math.abs(ex) < 1.0E-6 ? Double.MAX_VALUE : halfW / Math.abs(ex);
				double reachY = Math.abs(ey) < 1.0E-6 ? Double.MAX_VALUE : halfH / Math.abs(ey);
				double reach = Math.min(reachX, reachY);
				double px = sw / 2.0 + ex * reach;
				double py = sh / 2.0 + ey * reach;
				float past = z > 0.05 ? (float) Math.hypot(x - px, y - py) : 12.0F;
				shown.add(new Shown(marker, d.length(), px, py, ex, ey, Math.max(0.0F, Math.min(1.0F, past / 12.0F))));
			}
		}

		shown.sort(java.util.Comparator.comparingDouble(Shown::distance).reversed());
		float fadeStep = client.getDeltaTracker().getRealtimeDeltaTicks() / 3.0F;
		java.util.Map<Marker, Float> fades = new java.util.IdentityHashMap<>();
		for (Shown s : shown) {
			double far = Math.max(0.0, Math.min(1.0, (s.distance() - 16.0) / 384.0));
			int size = Math.max(9, Math.round((float) (16.0 * this.scale.f() * (1.0 - 0.35 * far))));
			double half = size / 2.0;
			float alpha = s.distance() < 5.0 ? Math.max(0.25F, (float) s.distance() / 5.0F) : 1.0F;
			// Napis dopiero po najechaniu celownikiem na plakietkę, nie od razu z bliska.
			boolean aimed = s.arrow() <= 0.0F && Math.abs(s.x() - sw / 2.0) <= half + 14 && Math.abs(s.y() - sh / 2.0) <= half + 14;
			float labelFade = this.labelFades.getOrDefault(s.marker(), 0.0F);
			labelFade = aimed ? Math.min(1.0F, labelFade + fadeStep) : Math.max(0.0F, labelFade - fadeStep);
			if (labelFade > 0.0F) {
				fades.put(s.marker(), labelFade);
			}

			int bob = this.animate.on() && s.arrow() <= 0.0F ? (int) Math.round(Math.sin(System.currentTimeMillis() / 250.0) * 2.0) : 0;
			int x0 = (int) Math.round(s.x() - half);
			int y0 = (int) Math.round(s.y() - half) + bob;
			this.drawBadge(context, client, s.marker(), x0, y0, size, alpha);
			if (s.arrow() > 0.0F) {
				drawArrow(context, s, size, alpha * s.arrow(), this.color.argb());
				String text = Math.round(s.distance()) + "m";
				int a = Math.round(255 * alpha * s.arrow());
				context.drawString(client.font, text, (int) Math.round(s.x() - client.font.width(text) / 2.0), (int) Math.round(s.y() + half + 3), a << 24 | 0xFFFFFF, true);
			}

			if (labelFade > 0.0F) {
				this.drawLabel(context, client, s.marker(), s.distance(), s.x(), s.y() + half + 3 + bob, alpha * labelFade);
			}
		}

		this.labelFades.clear();
		this.labelFades.putAll(fades);
	}

	private static boolean shown(Setting.Mode mode, boolean hover) {
		return mode.is(0) || mode.is(1) && hover;
	}

	/** Ikona bloku (albo jajko spawnu encji) i nazwa celu markera. */
	private static ItemStack stackOf(Marker marker) {
		if (marker.uuid != null) {
			Identifier typeId = Identifier.tryParse(marker.kind);
			return typeId == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(typeId.getNamespace(), typeId.getPath() + "_spawn_egg")));
		}

		Identifier blockId = Identifier.tryParse(marker.kind);
		return new ItemStack(blockId == null ? net.minecraft.world.level.block.Blocks.AIR : BuiltInRegistries.BLOCK.getValue(blockId));
	}

	private static String descriptionOf(Marker marker) {
		Identifier id = Identifier.tryParse(marker.kind);
		if (id == null) {
			return "";
		}

		return marker.uuid != null ? BuiltInRegistries.ENTITY_TYPE.getValue(id).getDescription().getString() : BuiltInRegistries.BLOCK.getValue(id).getName().getString();
	}

	private void drawBadge(GuiGraphics context, Minecraft client, Marker marker, int x, int y, int size, float alpha) {
		int radius = Math.max(3, size / 4);
		int argb = this.color.argb();
		pl.kerf.project.gui.theme.Draw.roundExact(context, x - 1, y - 1, size + 2, size + 2, radius + 1, Math.round(alpha * 140) << 24);
		pl.kerf.project.gui.theme.Draw.roundExact(context, x, y, size, size, radius, Math.round(alpha * 242) << 24 | argb & 0xFFFFFF);
		ItemStack stack = stackOf(marker);
		//? if <26.1.2 {
		boolean icon = this.showBlock.on() && !stack.isEmpty() && !stack.is(Items.AIR);
		//?} else {
		/*boolean icon = this.showBlock.on() && !stack.isEmpty();
		*///?}
		if (icon) {
			float k = (size - 3.0F) / 16.0F;
			context.pose().pushMatrix();
			context.pose().translate(x + 1.5F, y + 1.5F);
			context.pose().scale(k, k);
			//? if <26.1.2 {
			context.renderItem(stack, 0, 0);
			//?} else {
			/*context.item(stack, 0, 0);
			*///?}
			context.pose().popMatrix();
			return;
		}

		String letter = descriptionOf(marker).isBlank() ? "!" : descriptionOf(marker).substring(0, 1).toUpperCase(Locale.ROOT);
		boolean light = 0.299 * (argb >> 16 & 0xFF) + 0.587 * (argb >> 8 & 0xFF) + 0.114 * (argb & 0xFF) > 150.0;
		context.drawString(client.font, letter, x + (size - client.font.width(letter)) / 2 + 1, y + (size - 8) / 2 + 1, (Math.round(alpha * 255) << 24) | (light ? 0x101010 : 0xFFFFFF), false);
	}

	private static void drawArrow(GuiGraphics context, Shown s, int size, float alpha, int color) {
		double offset = size / 2.0 + 7.0;
		context.pose().pushMatrix();
		context.pose().translate((float) (s.x() + s.dirX() * offset), (float) (s.y() + s.dirY() * offset));
		context.pose().rotate((float) Math.atan2(s.dirX(), -s.dirY()));
		int argb = Math.round(alpha * 255) << 24 | color & 0xFFFFFF;
		for (int row = 0; row < 5; row++) {
			context.fill(-row, -4 + row, row + 1, -3 + row, argb);
		}

		context.pose().popMatrix();
	}

	/** Panel pod plakietką: autor, nazwa bloku z dystansem i współrzędne, każde według swojego ustawienia. */
	private void drawLabel(GuiGraphics context, Minecraft client, Marker marker, double distance, double cx, double top, float alpha) {
		Font font = client.font;
		List<String> lines = new ArrayList<>();
		if (shown(this.showOwner, true)) {
			lines.add(marker.owner + this.ownerSuffix.get());
		}

		String info = (shown(this.showDescription, true) ? descriptionOf(marker) + " " : "") + (shown(this.showDistance, true) ? String.format(Locale.ROOT, "(%.1fm)", distance) : "");
		if (!info.isBlank()) {
			lines.add(info.strip());
		}

		if (shown(this.showCoordinates, true)) {
			lines.add(String.format(Locale.ROOT, "(%.1f, %.1f, %.1f)", marker.pos.x, marker.pos.y, marker.pos.z));
		}

		if (lines.isEmpty()) {
			return;
		}

		int w = 10;
		for (String line : lines) {
			w = Math.max(w, font.width(line) + 10);
		}

		int h = 6 + lines.size() * 10;
		int x = (int) Math.round(cx - w / 2.0);
		int y = (int) Math.round(top);
		pl.kerf.project.gui.theme.Draw.roundExact(context, x, y, w, h, 4, Math.round(alpha * 150) << 24);
		int a = Math.round(255 * alpha);
		for (int i = 0; i < lines.size(); i++) {
			context.drawString(font, lines.get(i), x + (w - font.width(lines.get(i))) / 2, y + 3 + i * 10, a << 24 | (i == 0 ? 0xFFFFFF : 0xBBBBBB), false);
		}
	}
}