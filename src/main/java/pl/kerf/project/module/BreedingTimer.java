package pl.kerf.project.module;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.theme.Draw;

/**
 * Breeding Timer: nad zwierzęciem, które dostało serduszka (zdarzenie 18 od serwera), liczy w dół czas "miłości",
 * a potem odstęp przed kolejnym rozmnażaniem. Serwer nie wysyła tych liczników klientowi, więc to szacunek
 * liczony od chwili, gdy zobaczyłeś serduszka (30 s miłości i 5 min odstępu, jak w vanilla).
 */
public final class BreedingTimer extends Module {
	private static final int LOVE_TICKS = 600;
	private static final int COOLDOWN_TICKS = 6000;
	public final Setting.Bool cooldown = this.add(new Setting.Bool("cooldown", "Pokaż też odstęp po rozmnażaniu", true));
	public final Setting.Color loveColor = this.add(new Setting.Color("love_color", "Kolor miłości", 0xFFFF6FB5, false));
	public final Setting.Color cooldownColor = this.add(new Setting.Color("cooldown_color", "Kolor odstępu", 0xFF9AA0A6, false));
	public final Setting.Num distance = this.add(new Setting.Num("distance", "Maks. odległość", 24.0, 4.0, 64.0, 2.0, " m"));
	/** Id encji -> tick świata, w którym zaczęła się miłość. */
	private final Map<Integer, Long> started = new HashMap<>();

	BreedingTimer() {
		super("breeding_timer", "Breeding Timer", "Nad zwierzętami w trybie rozmnażania odlicza czas miłości i odstęp przed kolejnym razem.", Category.VISUALS, false);
		this.preview = false;
	}

	/** Serwer pokazał serduszka nad zwierzęciem (zdarzenie 18). */
	public void loveStarted(Entity entity) {
		if (this.on() && entity instanceof Animal && entity.level() != null) {
			this.started.put(entity.getId(), entity.level().getGameTime());
		}
	}

	public void render(GuiGraphics context, Minecraft client) {
		if (!this.on() || client.level == null || this.started.isEmpty()) {
			return;
		}

		long now = client.level.getGameTime();
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Iterator<Map.Entry<Integer, Long>> iterator = this.started.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<Integer, Long> entry = iterator.next();
			Entity entity = client.level.getEntity(entry.getKey());
			long elapsed = now - entry.getValue();
			boolean love = elapsed < LOVE_TICKS;
			if (entity == null || !entity.isAlive() || elapsed >= LOVE_TICKS + (this.cooldown.on() ? COOLDOWN_TICKS : 0)) {
				iterator.remove();
				continue;
			}

			if (client.player.distanceTo(entity) > this.distance.f()) {
				continue;
			}

			long left = love ? LOVE_TICKS - elapsed : LOVE_TICKS + COOLDOWN_TICKS - elapsed;
			int seconds = (int) Math.ceil(left / 20.0);
			String text = (love ? Lang.t("Miłość ") : Lang.t("Odstęp ")) + (seconds >= 60 ? seconds / 60 + ":" + String.format("%02d", seconds % 60) : seconds + "s");
			Vec3 at = entity.getPosition(partial).add(0.0, entity.getBbHeight() + 0.35, 0.0);
			double[] screen = Markers.project(context, client, at);
			if (screen == null) {
				continue;
			}

			int w = client.font.width(text) + 8;
			int x = (int) Math.round(screen[0]) - w / 2;
			int y = (int) Math.round(screen[1]) - 12;
			Draw.roundExact(context, x, y, w, 12, 3, 0x90000000);
			context.drawString(client.font, text, x + 4, y + 2, (love ? this.loveColor : this.cooldownColor).argb(), true);
		}
	}
}
