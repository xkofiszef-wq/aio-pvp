package pl.kerf.project;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
//? if <26.1.2 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
*///?}
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
//? if >=26.1.2 {
/*import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
*///?}
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
//? if <26.1.2 {
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
//?}
import pl.kerf.project.hud.LagDetectorHud;
import pl.kerf.project.module.FightTracker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import pl.kerf.project.media.MediaSession;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//? if <26.1.2 {
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
*///?}
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.gui.HudEditorScreen;
import pl.kerf.project.gui.ModuleKeys;
import pl.kerf.project.gui.Notifications;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.HitColorTexture;
import pl.kerf.project.render.WorldOverlays;

/** Menu moda: klawisz z Opcje -> Sterowanie (domyślnie prawy Shift, zmienialny też w menu moda) albo Mod Menu. */
public class AioPvp implements ClientModInitializer {
	public static final String MOD_ID = "aio_pvp";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static boolean presetShown;

	@Override
	public void onInitializeClient() {
		// Kerf Libs (GUI): tłumaczenia moda i okna, które w menu stają się kartą.
		pl.kerf.libs.KerfLibs.translator = Lang::t;
		pl.kerf.libs.theme.Draw.iconPainter = pl.kerf.project.gui.ModuleIcons::small;
		pl.kerf.libs.theme.Widgets.windowPainter = pl.kerf.project.gui.Ui::panel;
		ConfigManager.load();
		Modules.GUI_THEME.sync();
		ModuleKeys.register();
		pl.kerf.project.screen.ScreenExtras.register();

		//? if <26.4 {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), AioPvp::renderHud);
		//?} else {
		/*HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), context -> renderHud(context, context.deltaTracker()));
		*///?}

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Modules.ARMOR_HUD.tick(client);
			Modules.QUICK_MOVE.tick(client);
			HitColorTexture.sync(client);
			MediaSession.tick(client, Modules.MEDIA.on());
			ModuleKeys.tick(client);
			FightTracker.tick(client);
			Modules.ENEMY_INFO.tick(client);
			LagDetectorHud.tick(client);
			Modules.FREELOOK.tick(client);
			Modules.ZOOM.tick(client);
			Modules.HIDE_FOLIAGE.tick(client);
			Modules.CLEAR_GLASS.tick(client);
			Modules.LOCK_ITEMS.tick(client);
			Modules.DEATH_COUNTER.tick(client);
			Modules.BLOCK_CLICKER.tick(client);
			Modules.WAYPOINTS.tick(client);
			Modules.MARKERS.tick(client);
			Modules.ITEM_TRACKER.tick(client);
			Modules.PARTY.tick(client);
			Modules.OPTIMIZATION.tick(client);
			Modules.GUI_THEME.sync();
			if (FightTracker.consumeOpenRequest() && FightTracker.last() != null) {
				//? if <26.2 {
				client.setScreen(pl.kerf.project.gui.FightPage.open(null));
				//?} else {
				/*client.gui.setScreen(pl.kerf.project.gui.FightPage.open(null));
				*///?}
			}
		});
		// Fight Report: własne ataki (zdarzenie leci też po stronie serwera w singleplayerze, stąd isClient).
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (world.isClientSide()) {
				FightTracker.attack(Minecraft.getInstance(), entity);
				Modules.ENEMY_INFO.attacked(entity);
				pl.kerf.project.hud.ReachHud.attack(Minecraft.getInstance(), entity);
				Modules.INSTANT_HIT.onAttack(Minecraft.getInstance(), entity);
			}

			return InteractionResult.PASS;
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
			//? if <26.1.2 {
			ClientCommandManager.literal(FightTracker.COMMAND).executes(context -> {
			//?} else {
			/*ClientCommands.literal(FightTracker.COMMAND).executes(context -> {
			*///?}
				if (FightTracker.last() == null) {
					context.getSource().sendFeedback(Component.literal(Lang.t("Fight Report: jeszcze nie było żadnej walki.")));
					return 0;
				}

				FightTracker.requestOpen();
				return 1;
			})
		));
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Modules.WAYPOINTS.register(dispatcher));
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Modules.PARTY.register(dispatcher));
		// Wiadomości moda (zaproszenia do party, markery) idą zwykłą prywatną wiadomością i znikają z czatu odbiorcy.
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> !Modules.PARTY.receive(Minecraft.getInstance(), message.getString(), null));
		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) ->
			!Modules.PARTY.receive(Minecraft.getInstance(), message.getString(), sender == null ? null : sender.name()));
		// Fight Report: zapamiętuje ostatnie wiadomości, żeby poznać zabójstwo na serwerach bez statusu śmierci.
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> FightTracker.chat(message.getString()));
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> FightTracker.chat(message.getString()));
		// /calc 2+2*3: zwykły kalkulator na czacie (tylko u ciebie, nic nie idzie na serwer).
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
			//? if <26.1.2 {
			ClientCommandManager.literal("calc").then(ClientCommandManager.argument("wyrazenie", StringArgumentType.greedyString()).executes(context -> {
			//?} else {
			/*ClientCommands.literal("calc").then(ClientCommands.argument("wyrazenie", StringArgumentType.greedyString()).executes(context -> {
			*///?}
				String expression = StringArgumentType.getString(context, "wyrazenie");
				try {
					String result = MathExpr.format(MathExpr.eval(expression));
					context.getSource().sendFeedback(Component.literal(expression + " = ").withColor(0xC2C6D0).append(Component.literal(result).withColor(0x8C8CF0)));
					return 1;
				} catch (IllegalArgumentException e) {
					context.getSource().sendError(Component.literal(Lang.t("Kalkulator: ") + e.getMessage()));
					return 0;
				}
			}))
		));
		// Powiadomienia: w grze nad HUD-em, a w menu nad każdym ekranem.
		//? if <26.4 {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "notifications"), (context, tickCounter) -> {
		//?} else {
		/*HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "notifications"), context -> {
		*///?}
			// Przy otwartym ekranie rysuje je afterRender niżej; tu tylko w grze, żeby nie były podwójne.
			//? if <26.2 {
			if (Minecraft.getInstance().screen == null) {
			//?} else {
			/*if (Minecraft.getInstance().gui.screen() == null) {
			*///?}
				Notifications.render(context);
			}
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			// Pierwsze uruchomienie: na ekranie tytułowym wybór presetu (nie w teście automatycznym).
			if (ConfigManager.firstRun && !presetShown && screen instanceof net.minecraft.client.gui.screens.TitleScreen
				&& !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("aio_pvp_test")) {
				presetShown = true;
				//? if <26.2 {
				client.execute(() -> client.setScreen(new pl.kerf.project.gui.PresetScreen(screen)));
				//?} else {
				/*client.execute(() -> client.gui.setScreen(new pl.kerf.project.gui.PresetScreen(screen)));
				*///?}
			}
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
			//? if <26.1.2 {
			ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) -> Notifications.render(context)));
			//?} else if <26.4 {
			/*ScreenEvents.afterExtract(screen).register((current, context, mouseX, mouseY, delta) -> Notifications.render(context)));
			*///?} else {
			/*ScreenEvents.afterExtract(screen).register((current, context) -> Notifications.render(context)));
			*///?}
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> MediaSession.stop());
		UpdateCheck.start();

		// Odtwarzacz zostaje na ekranie przy czacie, ekwipunku i innych oknach w grze: rysuje się na wierzchu okna
		// (okno przyciemnia zwykły HUD) i ma klikalne przyciski, bo kursor jest wtedy wolny. Tylko nad oknami samej gry
		// i ekwipunkami: menu innych modów (Mod Menu, ustawienia Sodium) i własne okna moda go nie dostają,
		// bo zasłaniałby ich przyciski i zjadał kliknięcia.
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			boolean gameScreen = screen.getClass().getName().startsWith("net.minecraft.") || screen instanceof ChatScreen
				|| screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
			if (client.level == null || !gameScreen) {
				return;
			}

			//? if <26.1.2 {
			ScreenEvents.afterRender(screen).register((current, context, mouseX, mouseY, delta) -> {
			//?} else if <26.4 {
			/*ScreenEvents.afterExtract(screen).register((current, context, mouseX, mouseY, delta) -> {
			*///?} else {
			/*ScreenEvents.afterExtract(screen).register((current, context) -> {
				int mouseX = context.mouseX(), mouseY = context.mouseY(); float delta = context.partialTicks();
			*///?}
				if (client.player != null) {
					if (Modules.MEDIA.on()) {
						Modules.MEDIA.render(context, client, client.getDeltaTracker(), false);
					}

					Modules.PARTY.renderPopup(context, client);
				}
			});
			ScreenMouseEvents.allowMouseClick(screen).register((current, click) ->
				//? if <26.3 {
				!(click.button() == 0 && (Modules.PARTY.clickPopup(click.x(), click.y()) || Modules.MEDIA.on() && Modules.MEDIA.click(click.x(), click.y()))));
				//?} else {
				/*!(ModuleKeys.button(click.button()) == 0 && (Modules.PARTY.clickPopup(click.x(), click.y()) || Modules.MEDIA.on() && Modules.MEDIA.click(click.x(), click.y()))));
				*///?}
		});

		//? if <26.1.2 {
		WorldRenderEvents.END_EXTRACTION.register(context -> WorldOverlays.submit(Minecraft.getInstance()));
		//?} else {
		/*LevelRenderEvents.END_EXTRACTION.register(context -> WorldOverlays.submit(Minecraft.getInstance()));
		*///?}
		// Własne podświetlenie bloku zastępuje vanilla'owe, więc domyślne trzeba wyłączyć.
		//? if <26.1.2 {
		WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !Modules.BLOCK_OUTLINE.on());
		//?} else {
		/*LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !Modules.BLOCK_OUTLINE.on());
		*///?}

		LOGGER.info("Kerf Client: załadowano {} modułów", Modules.ALL.size());
	}

	private static void renderHud(GuiGraphics context, DeltaTracker tickCounter) {
		Minecraft client = Minecraft.getInstance();
		//? if <26.2 {
		if (client.player == null || client.level == null || client.options.hideGui) {
		//?} else {
		/*if (client.player == null || client.level == null || client.gui.hud.isHidden()) {
		*///?}
			return;
		}

		//? if <26.2 {
		boolean editing = client.screen instanceof HudEditorScreen;
		//?} else {
		/*boolean editing = client.gui.screen() instanceof HudEditorScreen;
		*///?}
		// HUD gry rysuje się też pod otwartym ekranem, ale bez przyciemnienia GUI, więc elementy moda biłyby
		// jasno nad ekwipunkiem/menu. Chowamy je, gdy ekran jest otwarty; wyjątek: czat (klikalny odtwarzacz)
		// i edytor HUD (tam elementy muszą być widoczne).
		//? if <26.2 {
		if (client.screen != null && !editing && !(client.screen instanceof ChatScreen)) {
		//?} else {
		/*if (client.gui.screen() != null && !editing && !(client.gui.screen() instanceof ChatScreen)) {
		*///?}
			return;
		}

		// Przy HUD Caching znaczniki i głowy rysują się osobno co klatkę (HudCache), nie w zapamiętanej teksturze.
		if (!pl.kerf.project.render.HudCache.capturing) {
			// HudCache rysuje znaczniki, waypointy i głowy sam, co klatkę; drugi raz z tego elementu HUD wychodziłby ich duplikat ze starej klatki.
			boolean cached = pl.kerf.project.render.HudCache.active(client);
			if (!cached) {
				Modules.MARKERS.render(context, client);
				Modules.WAYPOINTS.render(context, client);
			}

			Modules.BREEDING_TIMER.render(context, client);
			Modules.ENEMY_INFO.renderBlock(context, client);
			Modules.HOTBAR_GUARD.renderHud(context, client);
			if (Modules.LOCK_ITEMS.on()) {
				for (int i = 0; i < 9; i++) {
					if (Modules.LOCK_ITEMS.locked(i, client.player.getInventory().getItem(i))) {
						pl.kerf.libs.theme.Draw.outlineExact(context, context.guiWidth() / 2 - 90 + i * 20 + 1, context.guiHeight() - 20 - Modules.HUD_TWEAKER.hotbarLift(), 18, 18, 0, Modules.LOCK_ITEMS.color.argb());
					}
				}
			}

			if (!cached) {
				Modules.PARTY.renderHeads(context, client);
			}

			if (!editing) {
				pl.kerf.project.render.DamageTintOverlay.render(context, client);
			}
		}

		for (HudModule module : Modules.HUD) {
			if (module == Modules.PARTY_VOTE && !editing) {
				// Okienko głosowania rysuje się na końcu, na wierzchu wszystkich elementów (patrz niżej i hook ekranu).
				continue;
			}

			//? if <26.2 {
			if (module.on() && module == Modules.MEDIA && client.screen != null && !editing) {
			//?} else {
			/*if (module.on() && module == Modules.MEDIA && client.gui.screen() != null && !editing) {
			*///?}
				// Przy otwartym oknie odtwarzacz rysuje się na wierzchu okna (patrz AFTER_INIT wyżej).
				continue;
			}

			if (module.on()) {
				module.render(context, client, tickCounter, editing);
			} else {
				// Wyłączony element nie może zostawić starej ramki w edytorze.
				module.boundsW = 0.0F;
				module.boundsH = 0.0F;
			}
		}

		// Okienko głosowania na wierzchu wszystkich elementów HUD (przy otwartym oknie rysuje je hook ekranu).
		//? if <26.2 {
		if (client.screen == null) {
		//?} else {
		/*if (client.gui.screen() == null) {
		*///?}
			Modules.PARTY.renderPopup(context, client);
		}
	}
}
