package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import pl.kerf.project.config.Setting;

/**
 * Survival: drobne ułatwienia do gry w trybie przetrwania. Wszystko po stronie klienta (nic nie zmienia tego, co widzi serwer):
 * zabezpieczenia przed przypadkowym zepsuciem narzędzia, zdarciem kory albo rozbiciem rosnącego ametystu.
 * Warunki są w osobnych metodach, żeby dało się je sprawdzić testem.
 */
public final class Survival extends Module {
	public final Setting.Bool antiBreak = this.add(new Setting.Bool("anti_break", "Chroń narzędzie przed zepsuciem", true));
	public final Setting.Num breakLimit = this.add(new Setting.Num("break_limit", "Zostaw narzędziu minimum wytrzymałości", 2, 1, 50, 1, ""));
	public final Setting.Bool antiStrip = this.add(new Setting.Bool("anti_strip", "Nie zdzieraj kory siekierą", true));
	public final Setting.Bool antiAmethyst = this.add(new Setting.Bool("anti_amethyst", "Nie niszcz rosnącego ametystu", true));

	/** Liczniki śmierci per świat: "klucz=liczba|klucz=liczba" (ukryte, zapisuje się razem z konfiguracją). */
	private final Setting.Str deaths = this.add(new Setting.Str("deaths", "Liczniki śmierci", "")).hide();
	private boolean wasDead;

	Survival() {
		super("survival", "Survival", "Ułatwienia do przetrwania: chroni narzędzia przed zepsuciem, nie zdziera kory ani rosnącego ametystu.", Category.MISC, false);
	}

	public boolean active(Setting.Bool option) {
		return this.on() && option.on();
	}

	// --- warunki (czyste, testowalne) ---

	/** Czy narzędzie jest na limicie wytrzymałości. Celowo blokuje każde kopanie i uderzenie, także to, które nic by nie zużyło: prościej i bezpieczniej niż zgadywać, co zużywa. */
	public boolean protectsTool(ItemStack stack) {
		return this.active(this.antiBreak) && stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= this.breakLimit.i();
	}

	/** Czy ten przedmiot to siekiera, a blok to jeszcze nieobrany pień lub drewno. */
	public boolean protectsLog(ItemStack stack, BlockState state) {
		if (!this.active(this.antiStrip) || !stack.is(ItemTags.AXES) || !state.is(BlockTags.LOGS)) {
			return false;
		}

		return !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("stripped_");
	}

	public boolean protectsAmethyst(BlockState state) {
		return this.active(this.antiAmethyst) && state.is(Blocks.BUDDING_AMETHYST);
	}

	// --- licznik śmierci ---

	private static String worldKey(Minecraft client) {
		String key;
		if (client.getSingleplayerServer() != null) {
			key = "sp:" + client.getSingleplayerServer().getWorldData().getLevelName();
		} else if (client.getCurrentServer() != null) {
			key = "mp:" + client.getCurrentServer().ip;
		} else {
			key = "?";
		}

		return key.replace("|", "/").replace("=", "-");
	}

	private int read(String key) {
		for (String part : this.deaths.get().split("\\|")) {
			int eq = part.lastIndexOf('=');
			if (eq > 0 && part.substring(0, eq).equals(key)) {
				try {
					return Integer.parseInt(part.substring(eq + 1));
				} catch (NumberFormatException e) {
					return 0;
				}
			}
		}

		return 0;
	}

	private void write(String key, int value) {
		StringBuilder out = new StringBuilder();
		for (String part : this.deaths.get().split("\\|")) {
			int eq = part.lastIndexOf('=');
			if (eq > 0 && !part.substring(0, eq).equals(key)) {
				out.append(out.length() > 0 ? "|" : "").append(part);
			}
		}

		if (value > 0) {
			out.append(out.length() > 0 ? "|" : "").append(key).append('=').append(value);
		}

		this.deaths.set(out.toString());
	}

	/** Liczba śmierci w tym świecie (singleplayer: nazwa zapisu, serwer: adres). */
	public int deathsHere(Minecraft client) {
		return this.read(worldKey(client));
	}

	public void resetDeaths(Minecraft client) {
		this.write(worldKey(client), 0);
		pl.kerf.project.config.ConfigManager.save();
	}

	/** Co tick: zbocznie "żyje -> martwy" liczy jedną śmierć. Liczymy tylko, gdy licznik jest włączony w HUD. */
	public void tickDeaths(Minecraft client) {
		if (client.player == null || !Modules.DEATH_COUNTER.on()) {
			this.wasDead = false;
			return;
		}

		boolean dead = client.player.isDeadOrDying();
		if (dead && !this.wasDead) {
			String key = worldKey(client);
			this.write(key, this.read(key) + 1);
			pl.kerf.project.config.ConfigManager.save();
		}

		this.wasDead = dead;
	}
}
