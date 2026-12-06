package pl.kerf.project.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;

/** Licznik twoich śmierci, osobny dla każdego świata (zapis jednoplayerowy) i serwera; zostaje po restarcie gry. */
public final class DeathCounterHud extends InfoHud {
	/** Zapis "świat=liczba;świat=liczba". Ukryty w ustawieniach, trafia do configu. */
	private final Setting.Str counts = this.add(new Setting.Str("counts", "Śmierci", "")).hide();
	private boolean wasDead;

	public DeathCounterHud() {
		super("death_counter", "Death Counter", "Ile razy zginąłeś w tym świecie albo na tym serwerze.", 0.0F, 0.0F, 0.0F, 0.0F, 4.0F, 150.0F, (client, editing) -> null);
	}

	/** Nazwa świata jednoplayerowego albo adres serwera; służy jako klucz zapisu. */
	private static String world(Minecraft client) {
		if (client.getSingleplayerServer() != null) {
			return "sp:" + client.getSingleplayerServer().getWorldData().getLevelName();
		}

		return client.getCurrentServer() != null ? client.getCurrentServer().ip : "unknown";
	}

	private int get(String world) {
		for (String entry : this.counts.get().split(";")) {
			int at = entry.lastIndexOf('=');
			if (at > 0 && entry.substring(0, at).equals(world)) {
				try {
					return Integer.parseInt(entry.substring(at + 1));
				} catch (NumberFormatException e) {
					return 0;
				}
			}
		}

		return 0;
	}

	private void set(String world, int value) {
		StringBuilder out = new StringBuilder();
		for (String entry : this.counts.get().split(";")) {
			int at = entry.lastIndexOf('=');
			if (at > 0 && !entry.substring(0, at).equals(world)) {
				out.append(entry).append(';');
			}
		}

		this.counts.set(out + world.replace(";", "").replace("=", "") + "=" + value);
	}

	/** Raz na tick: zlicza przejście z żywego do martwego (jedna śmierć = jeden punkt, także przy natychmiastowym respawnie). */
	public void tick(Minecraft client) {
		if (client.player == null) {
			this.wasDead = false;
			return;
		}

		boolean dead = client.player.isDeadOrDying();
		if (dead && !this.wasDead && this.on()) {
			String world = world(client);
			this.set(world, this.get(world) + 1);
			ConfigManager.save();
		}

		this.wasDead = dead;
	}

	@Override
	protected Component text(Minecraft client, boolean editing) {
		return Component.literal(Lang.t("Śmierci: ") + this.get(world(client)));
	}
}
