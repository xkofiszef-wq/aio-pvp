package pl.kerf.project.hud;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.Modules;

/**
 * Alarm, gdy wróg wejdzie w zasięg: czerwony wykrzyknik z nickiem i odległością (element HUD, który przesuwasz w edytorze),
 * dźwięk przy wejściu i strzałka w stronę najbliższego wroga. Wrogiem jest każdy poza wykluczonymi albo tylko ktoś uwzględniony
 * (przełącznik trybu). Działa na graczach, których widzi klient, więc daleko poza zasięgiem renderowania nikogo nie zobaczy.
 */
public final class NickAlarmHud extends InfoHud {
	private static final int ARROW_RADIUS = 46;
	private static final int ARROW_COLOR = 0xFFF0483C;
	private static final int ARROW_PIXELS = 64;
	private static final net.minecraft.resources.Identifier ARROW = net.minecraft.resources.Identifier.fromNamespaceAndPath("aio_pvp", "textures/gui/alarm_arrow.png");

	public final Setting.Mode mode = this.add(new Setting.Mode("mode", "Kto jest wrogiem", 0, "Wszyscy poza wykluczonymi", "Tylko uwzględnieni"));
	/** Both lists are edited as one in NickListScreen: included names (red) and excluded names (green). */
	public final Setting.Str enemies = this.add(new Setting.Str("enemies", "Lista wrogów (nicki po przecinku)", "")).hide();
	public final Setting.Str exceptions = this.add(new Setting.Str("exceptions", "Lista wyjątków (nicki po przecinku)", "")).hide();
	public final Setting.Bool skipFriends = this.add(new Setting.Bool("skip_friends", "Pomijaj znajomych i party", true));
	public final Setting.Num range = this.add(new Setting.Num("range", "Zasięg alarmu", 48, 8, 128, 4, " m"));
	public final Setting.Bool sound = this.add(new Setting.Bool("sound", "Dźwięk przy wejściu w zasięg", true));
	public final Setting.Bool arrow = this.add(new Setting.Bool("arrow", "Strzałka w stronę wroga", true));
	/** Nicki wrogów w zasięgu z poprzedniego ticka: dźwięk tylko dla tych, którzy dopiero weszli. */
	private Set<String> present = new HashSet<>();
	private Player target;

	public NickAlarmHud() {
		super("nick_alarm", "Nick Alarm", "Czerwony alarm i strzałka, gdy wróg wejdzie w zasięg. Wrogiem są wszyscy poza wykluczonymi albo tylko uwzględnieni z listy nicków.",
			0.5F, 0.22F, 0.5F, 0.0F, 0.0F, 0.0F, (client, editing) -> null);
	}

	/** A list of names (split by commas or spaces) sorted without the letter case; parsed again only after a change. */
	private static final class Names {
		private final Setting.Str setting;
		private String parsed;
		private TreeSet<String> names;

		private Names(Setting.Str setting) {
			this.setting = setting;
		}

		private TreeSet<String> get() {
			if (!this.setting.get().equals(this.parsed)) {
				this.parsed = this.setting.get();
				this.names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
				for (String entry : this.parsed.split("[,;\\s]+")) {
					if (!entry.isEmpty()) {
						this.names.add(entry);
					}
				}
			}

			return this.names;
		}
	}

	private final Names included = new Names(this.enemies);
	private final Names excluded = new Names(this.exceptions);

	/** Names of one color, sorted. A name on both old lists counts where the chosen mode used it. */
	public List<String> names(boolean green) {
		boolean greenWins = this.mode.is(0);
		TreeSet<String> own = new TreeSet<>(green ? this.excluded.get() : this.included.get());
		if (green != greenWins) {
			own.removeAll(green ? this.included.get() : this.excluded.get());
		}

		return List.copyOf(own);
	}

	public boolean known(String name) {
		return this.included.get().contains(name) || this.excluded.get().contains(name);
	}

	/** Adds the name to the green (excluded) or red (included) ones, or moves it there. */
	public void put(String name, boolean green) {
		this.remove(name);
		Setting.Str list = green ? this.exceptions : this.enemies;
		list.set(list.get().isBlank() ? name : list.get() + "," + name);
	}

	public void remove(String name) {
		for (Names list : List.of(this.included, this.excluded)) {
			if (list.get().contains(name)) {
				TreeSet<String> rest = new TreeSet<>(list.get());
				rest.remove(name);
				list.setting.set(String.join(",", rest));
			}
		}
	}

	public boolean enemy(String name) {
		boolean red = this.included.get().contains(name);
		if (this.mode.is(1)) {
			return red;
		}

		if (this.excluded.get().contains(name)) {
			return false;
		}

		if (!red && this.skipFriends.on()) {
			if (Modules.PARTY.friends().isFriend(name)) {
				return false;
			}

			for (String member : Modules.PARTY.roles().keySet()) {
				if (member.equalsIgnoreCase(name)) {
					return false;
				}
			}
		}

		return true;
	}

	@Override
	protected Component text(Minecraft client, boolean editing) {
		this.target = null;
		if (editing) {
			return line("Steve", 23);
		}

		if (client.level == null || client.player == null) {
			this.present = new HashSet<>();
			return null;
		}

		double best = Math.pow(this.range.get(), 2);
		Set<String> now = new HashSet<>();
		boolean entered = false;
		for (Player other : client.level.players()) {
			// Spektatorzy i "gracze" bez wpisu na liście Tab (NPC serwerów) nie są prawdziwymi przeciwnikami.
			if (other == client.player || other.isSpectator() || client.getConnection() == null || client.getConnection().getPlayerInfo(other.getUUID()) == null) {
				continue;
			}

			String name = other.getName().getString();
			double distance = client.player.distanceToSqr(other);
			if (distance > Math.pow(this.range.get(), 2) || !this.enemy(name)) {
				continue;
			}

			String key = name.toLowerCase(Locale.ROOT);
			now.add(key);
			entered |= !this.present.contains(key);
			if (distance < best) {
				best = distance;
				this.target = other;
			}
		}

		this.present = now;
		if (entered && this.sound.on() && this.target != null) {
			client.getSoundManager().play(pl.kerf.project.render.Compat.forUI(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), 0.8F, 0.6F));
		}

		return this.target == null ? null : line(this.target.getName().getString(), (int) Math.round(Math.sqrt(best)));
	}

	private static Component line(String name, int distance) {
		return Component.literal("! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
			.append(Component.literal(name + " ").withStyle(ChatFormatting.WHITE))
			.append(Component.literal(distance + " " + Lang.t("m")).withStyle(ChatFormatting.GRAY));
	}

	@Override
	public void render(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		super.render(context, client, tickCounter, editing);
		if (editing || !this.arrow.on() || this.target == null || client.player == null) {
			return;
		}

		// The camera, not the head: with Freelook or in third person the arrow has to match what is on the screen.
		//? if <26.2 {
		net.minecraft.client.Camera camera = client.gameRenderer.getMainCamera();
		//?} else {
		/*net.minecraft.client.Camera camera = client.gameRenderer.mainCamera();
		*///?}
		var from = client.player.getPosition(tickCounter.getGameTimeDeltaPartialTick(true));
		var to = this.target.getPosition(tickCounter.getGameTimeDeltaPartialTick(false));
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		// Closer is bigger: 12 px at the edge of the range, 18 px next to the player.
		float near = 1.0F - Math.clamp((float) (Math.sqrt(dx * dx + dz * dz) / this.range.get()), 0.0F, 1.0F);
		float scale = (12.0F + 6.0F * near) / ARROW_PIXELS;
		context.pose().pushMatrix();
		context.pose().translate(context.guiWidth() / 2.0F, context.guiHeight() / 2.0F);
		context.pose().rotate((float) Math.toRadians(angle(dx, dz, camera.yRot())));
		context.pose().translate(0.0F, -ARROW_RADIUS);
		context.pose().scale(scale, scale);
		context.blit(pl.kerf.project.render.Pipelines.GUI_TEXTURED, ARROW, -ARROW_PIXELS / 2, -ARROW_PIXELS / 2, 0.0F, 0.0F, ARROW_PIXELS, ARROW_PIXELS, ARROW_PIXELS, ARROW_PIXELS, ARROW_COLOR);
		context.pose().popMatrix();
	}

	/** Turn of the arrow in degrees: 0 = straight ahead, 90 = to the right, 180 = behind. */
	public static float angle(double dx, double dz, float cameraYaw) {
		return net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - cameraYaw);
	}
}
