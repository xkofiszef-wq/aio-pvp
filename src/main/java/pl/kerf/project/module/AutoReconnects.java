package pl.kerf.project.module;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import pl.kerf.project.Lang;

/** Auto Reconnect: zapamiętuje ostatni serwer i na ekranie rozłączenia daje przycisk z odliczaniem. */
public final class AutoReconnects {
	private static ServerData last;

	private AutoReconnects() {
	}

	/** Co tick: póki jesteśmy na serwerze, pamiętamy go (po rozłączeniu getCurrentServer() jest już null). */
	public static void tick(Minecraft client) {
		if (client.getCurrentServer() != null) {
			last = client.getCurrentServer();
		}
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof DisconnectedScreen) || !Modules.AUTO_RECONNECT.on() || last == null) {
				return;
			}

			ServerData server = last;
			int[] ticks = {Modules.AUTO_RECONNECT.delay.i() * 20};
			Button button = Button.builder(label(ticks[0]), b -> connect(client, server)).bounds(width / 2 - 100, height - 28, 200, 20).build();
			//? if <26.1.2 {
			Screens.getButtons(screen).add(button);
			//?} else {
			/*Screens.getWidgets(screen).add(button);
			*///?}
			ScreenEvents.afterTick(screen).register(current -> {
				if (ticks[0] > 0 && --ticks[0] == 0) {
					connect(client, server);
				} else if (ticks[0] > 0) {
					button.setMessage(label(ticks[0]));
				}
			});
		});
	}

	private static Component label(int ticks) {
		return Component.literal(Lang.t("Połącz ponownie") + " (" + (ticks + 19) / 20 + ")");
	}

	private static void connect(Minecraft client, ServerData server) {
		ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), client, ServerAddress.parseString(server.ip), server, false, null);
	}
}
