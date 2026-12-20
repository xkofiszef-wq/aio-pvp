package pl.kerf.project.hud;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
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
 * dźwięk przy wejściu i strzałka w stronę najbliższego wroga. Wrogiem jest każdy poza wyjątkami albo tylko ktoś z listy wrogów
 * (przełącznik trybu). Działa na graczach, których widzi klient, więc daleko poza zasięgiem renderowania nikogo nie zobaczy.
 */
public final class NickAlarmHud extends InfoHud {
	private static final int ARROW_RADIUS = 46;
	private static final int ARROW_COLOR = 0xFFE5453B;

	public final Setting.Mode mode = this.add(new Setting.Mode("mode", "Kto jest wrogiem", 0, "Wszyscy poza wyjątkami", "Tylko lista wrogów"));
	public final Setting.Str enemies = this.add(new Setting.Str("enemies", "Lista wrogów (nicki po przecinku)", ""));
	public final Setting.Str exceptions = this.add(new Setting.Str("exceptions", "Lista wyjątków (nicki po przecinku)", ""));
	public final Setting.Bool skipFriends = this.add(new Setting.Bool("skip_friends", "Pomijaj znajomych i party", true));
	public final Setting.Num range = this.add(new Setting.Num("range", "Zasięg alarmu", 48, 8, 128, 4, " m"));
	public final Setting.Bool sound = this.add(new Setting.Bool("sound", "Dźwięk przy wejściu w zasięg", true));
	public final Setting.Bool arrow = this.add(new Setting.Bool("arrow", "Strzałka w stronę wroga", true));
	/** Nicki wrogów w zasięgu z poprzedniego ticka: dźwięk tylko dla tych, którzy dopiero weszli. */
	private Set<String> present = new HashSet<>();
	private Player target;

	public NickAlarmHud() {
		super("nick_alarm", "Nick Alarm", "Czerwony alarm i strzałka, gdy wróg wejdzie w zasięg. Wrogiem są wszyscy poza wyjątkami albo tylko osoby z listy.",
			0.5F, 0.22F, 0.5F, 0.0F, 0.0F, 0.0F, (client, editing) -> null);
	}

	/** Czy ten nick jest na liście (nicki po przecinku albo spacji, bez rozróżniania wielkości liter). */
	private static boolean listed(String list, String name) {
		for (String entry : list.split("[,;\\s]+")) {
			if (!entry.isEmpty() && entry.equalsIgnoreCase(name)) {
				return true;
			}
		}

		return false;
	}

	private boolean enemy(String name) {
		if (this.mode.is(1)) {
			return listed(this.enemies.get(), name);
		}

		if (listed(this.exceptions.get(), name)) {
			return false;
		}

		if (this.skipFriends.on()) {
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

		float partial = tickCounter.getGameTimeDeltaPartialTick(true);
		double dx = this.target.getX() - client.player.getX();
		double dz = this.target.getZ() - client.player.getZ();
		float toTarget = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float relative = net.minecraft.util.Mth.wrapDegrees(toTarget - client.player.getViewYRot(partial));
		context.pose().pushMatrix();
		context.pose().translate(context.guiWidth() / 2.0F, context.guiHeight() / 2.0F);
		context.pose().rotate((float) Math.toRadians(relative));
		// Strzałka rysowana od czubka w dół (obrót wokół środka ekranu); ciemny obrys pod czerwonym wypełnieniem.
		for (int i = 0; i < 8; i++) {
			context.fill(-i - 1, -ARROW_RADIUS + i, i + 2, -ARROW_RADIUS + i + 1, 0xFF000000);
		}

		for (int i = 0; i < 7; i++) {
			context.fill(-i, -ARROW_RADIUS + i + 1, i + 1, -ARROW_RADIUS + i + 2, ARROW_COLOR);
		}

		context.pose().popMatrix();
	}
}
