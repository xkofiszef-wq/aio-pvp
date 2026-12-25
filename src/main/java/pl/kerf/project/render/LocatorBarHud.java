package pl.kerf.project.render;

import com.mojang.datafixers.util.Either;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.1.2 {
import net.minecraft.client.gui.components.PlayerFaceRenderer;
//?} else {
/*import net.minecraft.client.gui.components.PlayerFaceExtractor;
*///?}
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.WaypointStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.Level;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import org.joml.Matrix3x2f;
import pl.kerf.project.gui.SkinFaces;
import pl.kerf.project.module.Modules;

/**
 * Locator Bar: ikony waypointów na pasku lokalizacji. Rysunek vanilli (ikona stylu, strzałka wyżej/niżej) z opcjami:
 * głowy graczy z obwódką w kolorze waypointa, nicki, kierunek świata na środku paska i cień tekstu.
 */
public final class LocatorBarHud {
	private static final Identifier ARROW_UP = Identifier.withDefaultNamespace("hud/locator_bar_arrow_up");
	private static final Identifier ARROW_DOWN = Identifier.withDefaultNamespace("hud/locator_bar_arrow_down");
	private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	private static final Map<Object, Heading> HEADINGS = new HashMap<>();
	/** Pose of the bar in the captured HUD (null = the bar was not drawn there). */
	private static Matrix3x2f live;

	private LocatorBarHud() {
	}

	/** Kolor waypointa tak jak w vanilli: ustawiony w konfiguracji albo wyliczony z nadawcy. */
	private static int color(TrackedWaypoint waypoint) {
		//? if <26.1.2 {
		Waypoint.Icon config = waypoint.icon();
		return config.color.orElseGet(() -> waypoint.id().map(
		//?} else {
		/*Waypoint.Icon icon = waypoint.icon();
		return icon.color.orElseGet(() -> waypoint.id().map(
		*///?}
			uuid -> ARGB.setBrightness(ARGB.color(255, uuid.hashCode()), 0.9F),
			name -> ARGB.setBrightness(ARGB.color(255, name.hashCode()), 0.9F)
		)) | 0xFF000000;
	}

	/** Direction to one waypoint in the world, eased, because the server sends far players in steps. */
	private static final class Heading {
		private double yaw;
		private long seen;
	}

	private static double ease(Object id, double yaw) {
		long now = System.nanoTime();
		Heading heading = HEADINGS.computeIfAbsent(id, key -> new Heading());
		double seconds = (now - heading.seen) / 1.0e9;
		heading.yaw = heading.seen == 0L || seconds > 0.5 ? yaw : heading.yaw + Mth.wrapDegrees(yaw - heading.yaw) * (1.0 - Math.exp(-seconds * 14.0));
		heading.seen = now;
		return heading.yaw;
	}

	/** Called before the HUD is drawn to the texture of HUD Caching. */
	public static void beginCapture() {
		live = null;
	}

	/** Draws the bar over the cached HUD in every frame, in the place it had while the HUD was captured. */
	public static void drawLive(GuiGraphics graphics, Minecraft client) {
		if (live == null) {
			return;
		}

		graphics.pose().pushMatrix();
		graphics.pose().mul(live);
		draw(graphics, client.getDeltaTracker(), client);
		graphics.pose().popMatrix();
	}

	public static void draw(GuiGraphics graphics, DeltaTracker deltaTracker, Minecraft client) {
		if (HudCache.capturing) {
			live = new Matrix3x2f(graphics.pose());
			return;
		}

		Entity entity = client.getCameraEntity();
		if (entity == null || client.player == null) {
			return;
		}

		Modules.LocatorBarSettings settings = Modules.LOCATOR_BAR;
		Font font = client.font;
		int barY = graphics.guiHeight() - 24 - 5;
		int left = Mth.ceil((graphics.guiWidth() - 9) / 2.0F);
		float scale = (float) client.getWindow().getGuiScale();
		Level level = entity.level();
		TickRateManager tickRateManager = level.tickRateManager();
		PartialTickSupplier progress = e -> deltaTracker.getGameTimeDeltaPartialTick(!tickRateManager.isEntityFrozen(e));
		//? if <26.2 {
		Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*Camera camera = client.gameRenderer.mainCamera();
		*///?}
		boolean shadow = settings.textShadow.on();
		client.player.connection.getWaypointManager().forEachWaypoint(entity, waypoint -> {
			Either<UUID, String> source = waypoint.id();
			UUID uuid = source.left().orElse(null);
			if (entity.getUUID().equals(uuid)) {
				return;
			}

			// Only the direction in the world is eased: turning the camera moves the icons at once.
			double relative = Mth.wrapDegrees(ease(source, waypoint.yawAngleToCamera(level, camera, progress) + camera.yaw()) - camera.yaw());
			if (relative <= -60.0 || relative > 60.0) {
				return;
			}

			// Steps of one screen pixel, not of one GUI pixel: smooth and still sharp.
			float x = Math.round((left + relative * 173.0 / 2.0 / 60.0) * scale) / scale;
			int color = color(waypoint);
			PlayerInfo player = source.map(client.player.connection::getPlayerInfo, client.player.connection::getPlayerInfo);
			UUID owner = uuid != null || player == null ? uuid : player.getProfile().id();
			PlayerSkin skin = settings.heads.on() && owner != null ? SkinFaces.skin(player, owner) : null;

			graphics.pose().pushMatrix();
			graphics.pose().translate(x, barY);
			if (!settings.icons.on()) {
				graphics.fill(2, 0, 7, 5, color);
			} else if (skin != null) {
				// The face is 8x8 like in the skin file, so every pixel of it has the same size.
				graphics.fill(0, -3, 10, 7, color);
				//? if <26.1.2 {
				PlayerFaceRenderer.draw(graphics, skin, 1, -2, 8);
				//?} else {
				/*PlayerFaceExtractor.extractRenderState(graphics, skin, 1, -2, 8);
				*///?}
			} else {
				//? if <26.2 {
				WaypointStyle style = client.getWaypointStyles().get(waypoint.icon().style);
				//?} else {
				/*WaypointStyle style = client.gui.hud.getWaypointStyles().get(waypoint.icon().style);
				*///?}
				float distance = Mth.sqrt((float) waypoint.distanceSquared(entity));
				graphics.blitSprite(Pipelines.GUI_TEXTURED, style.sprite(distance), 0, -2, 9, 9, color);
			}

			TrackedWaypoint.PitchDirection pitch = waypoint.pitchDirectionToCamera(level, client.gameRenderer, progress);
			if (pitch != TrackedWaypoint.PitchDirection.NONE) {
				boolean down = pitch == TrackedWaypoint.PitchDirection.DOWN;
				graphics.blitSprite(Pipelines.GUI_TEXTURED, down ? ARROW_DOWN : ARROW_UP, 1, down ? 7 : -7, 7, 5);
			}

			boolean hover = Math.abs(relative) < 4.0;
			if (settings.names.is(2) || settings.names.is(1) && hover) {
				String name = source.map(id -> player == null ? null : player.getProfile().name(), text -> text);
				if (name != null && !name.isBlank()) {
					//? if <26.1.2 {
					graphics.drawString(font, name, 5 - font.width(name) / 2, -13, 0xFFFFFFFF, shadow);
					//?} else {
					/*graphics.text(font, name, 5 - font.width(name) / 2, -13, 0xFFFFFFFF, shadow);
					*///?}
				}
			}

			graphics.pose().popMatrix();
		});
		HEADINGS.values().removeIf(heading -> System.nanoTime() - heading.seen > 5_000_000_000L);
		if (settings.direction.on()) {
			int index = Math.floorMod(Math.round(Mth.wrapDegrees(camera.yRot()) / 45.0F), 8);
			String text = DIRECTIONS[index];
			// Pasek ma 5 px wysokości, więc litery są mniejsze i mieszczą się w nim.
			graphics.pose().pushMatrix();
			graphics.pose().translate(graphics.guiWidth() / 2.0F, barY + 2.5F);
			graphics.pose().scale(0.6F, 0.6F);
			//? if <26.1.2 {
			graphics.drawString(font, text, -font.width(text) / 2, -4, 0xFFFFFFFF, shadow);
			//?} else {
			/*graphics.text(font, text, -font.width(text) / 2, -4, 0xFFFFFFFF, shadow);
			*///?}
			graphics.pose().popMatrix();
		}
	}
}
