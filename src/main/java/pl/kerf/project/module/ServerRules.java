package pl.kerf.project.module;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.Lang;
import pl.kerf.project.gui.Notifications;

/**
 * Modules that can get you banned on a server stay off for as long as you play there. Your own settings are kept and come back
 * when you leave. Taken from the published rules of the servers, read on 2026-12-29.
 */
public final class ServerRules {
	/** A name with a dot is a domain with its subdomains; without one it is any part of the address (play.hypixel.net). */
	public record Server(String name, List<String> hosts, Set<String> off) {
		private boolean matches(String host) {
			List<String> labels = List.of(host.split("\\."));
			return this.hosts.stream().anyMatch(h -> h.contains(".") ? host.equals(h) || host.endsWith("." + h) : labels.contains(h));
		}
	}

	/** Not a module: the hearts over invisible players, an option of Player Health Indicators. */
	public static final String INVISIBLE_HEARTS = "health/invisible";

	// shortcut: a server joined by a bare IP address is not recognized, add its address here if someone needs it.
	public static final List<Server> SERVERS = List.of(
		new Server("CubeClash", List.of("cubeclash"), Set.of("freelook", "health", "waypoints", "markers", "auto_clicker", "hitboxes", "quick_move", "instant_hit")),
		new Server("DonutSMP", List.of("donutsmp"), Set.of("health", "auto_clicker", "quick_move", "instant_hit", "no_jump_delay")),
		new Server("Hoplite", List.of("hoplite.gg"), Set.of("freelook", "health", "auto_clicker", "enemy_info", "quick_move", "instant_hit", "no_jump_delay")),
		new Server("Hypixel", List.of("hypixel"), Set.of("freelook", "health", "enemy_info", "auto_clicker", "reach_display", "waypoints", "markers", "instant_hit", "no_jump_delay")),
		new Server("MCC Island", List.of("mccisland"), Set.of("freelook", "enemy_info", "auto_clicker", "instant_hit", "no_jump_delay")),
		new Server("PvP Land", List.of("pvp.land", "pvpland"), Set.of("health", "enemy_info", "auto_clicker", "fast_xp", "quick_move", "instant_hit", "no_jump_delay")),
		new Server("PikaNetwork", List.of("pika-network", "pikanetwork", "pika.host"), Set.of("auto_clicker", "clear_glass", "instant_hit", "no_jump_delay")),
		new Server("ManaCube", List.of("manacube"), Set.of("health", "enemy_info", "auto_clicker", "quick_move", "instant_hit", "no_jump_delay")),
		new Server("Revex.pl", List.of("revex.pl"), Set.of("freelook", "enemy_info", "auto_clicker", "fast_xp", "quick_move", "shulker_glow", "instant_hit", "no_jump_delay", INVISIBLE_HEARTS)),
		new Server("McWariaty.pl", List.of("mcwariaty"), Set.of("enemy_info", "auto_clicker", "fast_xp", "instant_hit", "no_jump_delay")),
		new Server("Anarchia.gg", List.of("anarchia.gg"), Set.of("enemy_info", "auto_clicker", "instant_hit", "no_jump_delay")),
		new Server("PykMC.pl", List.of("pykmc"), Set.of("auto_clicker", "instant_hit", "no_jump_delay")),
		new Server("RealCraft", List.of("realcraft.pl"), Set.of("auto_clicker", "auto_reconnect", "block_outline", "clear_view", "instant_hit", "no_jump_delay")),
		new Server("Crafted.pl", List.of("crafted.pl"), Set.of("health", "enemy_info", "quick_move", "instant_hit", "no_jump_delay"))
	);

	/** Also read by the threads that build chunks. */
	private static volatile Server current;
	private static String address;
	/** Server networks hide the address for a moment on every switch of a game mode, so the notification comes once per server. */
	private static Server announced;

	private ServerRules() {
	}

	/** The listed server with this address (a port and capital letters do not matter) or null. */
	public static Server find(String ip) {
		if (ip == null) {
			return null;
		}

		String host = ip.strip().toLowerCase(Locale.ROOT).replaceFirst(":\\d*$", "").replaceFirst("\\.$", "");
		return SERVERS.stream().filter(server -> server.matches(host)).findFirst().orElse(null);
	}

	/** Name of the server that keeps this module off right now or null. */
	public static String blocking(String id) {
		Server server = current;
		return server != null && server.off.contains(id) ? server.name : null;
	}

	public static void tick(Minecraft client) {
		ServerData server = client.getCurrentServer();
		String ip = server == null ? null : server.ip;
		if (!Objects.equals(ip, address)) {
			address = ip;
			enter(ip);
		}
	}

	public static void enter(String ip) {
		current = null;
		Server next = find(ip);
		if (next == null) {
			return;
		}

		long off = Modules.ALL.stream().filter(module -> next.off.contains(module.id) && module.on()).count();
		current = next;
		pl.kerf.project.ModLog.log("rules", next.name + " keeps off " + next.off);
		if (off > 0 && next != announced) {
			announced = next;
			Notifications.push(next.name, Lang.t("Moduły wyłączone na tym serwerze: ") + off, Theme.DANGER);
		}
	}
}
