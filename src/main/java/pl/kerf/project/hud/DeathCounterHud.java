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

	private static final int MAX_WORLDS = 50;
	/** Rozparsowany zapis (najnowszy wpis na końcu); odświeża się tylko, gdy zmieni się tekst w configu. */
	private final java.util.LinkedHashMap<String, Integer> cache = new java.util.LinkedHashMap<>();
	private String cacheSource;

	private java.util.Map<String, Integer> map() {
		String text = this.counts.get();
		if (!text.equals(this.cacheSource)) {
			this.cache.clear();
			for (String entry : text.split(";")) {
				int at = entry.lastIndexOf('=');
				if (at > 0) {
					try {
						this.cache.put(entry.substring(0, at), Integer.parseInt(entry.substring(at + 1)));
					} catch (NumberFormatException e) {
						// uszkodzony wpis pomijamy
					}
				}
			}

			this.cacheSource = text;
		}

		return this.cache;
	}

	private int get(String world) {
		return this.map().getOrDefault(world.replace(";", "").replace("=", ""), 0);
	}

	private void set(String world, int value) {
		java.util.Map<String, Integer> map = this.map();
		String key = world.replace(";", "").replace("=", "");
		map.remove(key);
		map.put(key, value);
		// Najstarsze światy wypadają, żeby zapis nie rósł bez końca.
		while (map.size() > MAX_WORLDS) {
			map.remove(map.keySet().iterator().next());
		}

		StringBuilder out = new StringBuilder();
		for (java.util.Map.Entry<String, Integer> entry : map.entrySet()) {
			out.append(entry.getKey()).append('=').append(entry.getValue()).append(';');
		}

		this.cacheSource = out.toString();
		this.counts.set(this.cacheSource);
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
