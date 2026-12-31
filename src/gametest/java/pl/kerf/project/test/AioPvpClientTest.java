package pl.kerf.project.test;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?} else {
/*import com.mojang.blaze3d.platform.InputConstants;
*///?}
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.AioPvp;
import pl.kerf.project.gui.ColorScreen;
import pl.kerf.project.gui.HudEditorScreen;
import pl.kerf.project.gui.CustomF3EditorScreen;
import pl.kerf.project.gui.SettingsScreen;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/**
 * Test dymny: włącza wszystkie moduły, wchodzi do świata i robi zrzuty ekranu każdej grupy funkcji.
 * Sam fakt dojścia do końca potwierdza, że mixiny się nałożyły i render nie wywala gry.
 */
public class AioPvpClientTest implements FabricClientGameTest {
	/** The part of the tests to run alone, null = all of them. */
	private static String mode = System.getenv("AIO_MENU");

	/** Otwiera ekran przy skali GUI 2, 4 i 6 i robi zrzut każdej; na końcu wraca do skali 2. */
	private static void scaleShots(ClientGameTestContext context, String name, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		for (int scale : new int[] {2, 4, 6}) {
			context.runOnClient(client -> {
				client.options.guiScale().set(scale);
				//? if <26.1.2 {
				client.resizeDisplay();
				//?} else {
				/*client.resizeGui();
				*///?}
			});
			context.setScreen(screen::get);
			context.waitTicks(3);
			context.takeScreenshot("01h_" + name + "_s" + scale);
		}

		context.runOnClient(client -> {
			client.options.guiScale().set(2);
			//? if <26.1.2 {
			client.resizeDisplay();
			//?} else {
			/*client.resizeGui();
			*///?}
		});
	}

	/** Układ nigdy nie daje ujemnych rozmiarów, a tekst nigdy nie wychodzi z własnego pudełka (losowe wejścia, także absurdalnie małe). */
	private static void libChecks() {
		var rnd = new java.util.Random(7);
		// Selection: klik, Shift+klik, usuwanie głównego.
		var sel = new pl.kerf.libs.gui.Selection<String>();
		sel.click("a");
		sel.shiftClick("b");
		sel.shiftClick("c");
		check(sel.size() == 3 && "c".equals(sel.primary()), "Selection shift add");
		sel.click("a");
		check(sel.size() == 3 && "a".equals(sel.primary()), "Selection click on member keeps the group");
		sel.shiftClick("a");
		check(sel.size() == 2 && !sel.has("a") && sel.primary() != null, "Selection shift remove primary");
		sel.click("z");
		check(sel.size() == 1 && "z".equals(sel.primary()), "Selection click on outsider replaces the group");
		sel.click(null);
		check(sel.size() == 0 && sel.primary() == null, "Selection click on empty clears");
		check(pl.kerf.libs.gui.ScalePreview.guiSize(854, 4) == 214 && pl.kerf.libs.gui.ScalePreview.guiSize(1920, 6) == 320, "guiSize rounds up like Minecraft");
		var font = net.minecraft.client.Minecraft.getInstance().font;
		newLibChecks(rnd);
		guiPolishChecks();
		for (int i = 0; i < 2000; i++) {
			int total = rnd.nextInt(300) - 20;
			int[] sizes = new int[1 + rnd.nextInt(6)];
			for (int k = 0; k < sizes.length; k++) {
				sizes[k] = rnd.nextInt(4) == 0 ? pl.kerf.libs.gui.Flow.FILL : rnd.nextInt(120) - 10;
			}

			for (var rect : pl.kerf.libs.gui.Flow.row(0, 0, total, total, rnd.nextInt(8), sizes)) {
				check(rect.w() >= 0 && rect.h() >= 0, "Flow.row negative size " + rect);
			}

			for (var rect : pl.kerf.libs.gui.Flow.column(0, 0, total, total, rnd.nextInt(8), sizes)) {
				check(rect.w() >= 0 && rect.h() >= 0, "Flow.column negative size " + rect);
			}

			var line = pl.kerf.libs.gui.Label.line(font, "Dłuższa wiadomość numer " + i + " z polskimi znakami żółć", 0xFFFFFFFF);
			var para = pl.kerf.libs.gui.Label.paragraph(font, "Dłuższa wiadomość numer " + i + ", która musi się zawinąć w kilku liniach", 0xFFFFFFFF);
			var tree = pl.kerf.libs.gui.Stack.column(rnd.nextInt(5), line, para.h(rnd.nextInt(60))).padding(pl.kerf.libs.gui.Insets.all(rnd.nextInt(12)));
			tree.layout(rnd.nextInt(50), rnd.nextInt(50), rnd.nextInt(300) - 10, rnd.nextInt(200) - 10);
			check(line.box().w() >= 0 && line.box().h() >= 0 && para.box().w() >= 0 && para.box().h() >= 0, "Stack negative box");
			check(line.fits(), "line label outside its box, box " + line.box());
			// Węższe niż jeden znak się nie zawinie: wtedy chroni dopiero scissor w renderze.
			check(para.box().w() < 12 || para.fits(), "paragraph label outside its box, box " + para.box());
		}
	}

	private static pl.kerf.project.gui.KerfMenu kerfMenu(net.minecraft.client.Minecraft client) {
		//? if <26.2 {
		return (pl.kerf.project.gui.KerfMenu) client.screen;
		//?} else {
		/*return (pl.kerf.project.gui.KerfMenu) client.gui.screen();
		*///?}
	}

	//? if <26.4 {
	private static CustomF3EditorScreen f3Editor(net.minecraft.client.Minecraft client) {
		//? if <26.2 {
		return (CustomF3EditorScreen) client.screen;
		//?} else {
		/*return (CustomF3EditorScreen) client.gui.screen();
		*///?}
	}
	//?}

	private static void window(ClientGameTestContext context, int w, int h, int scale) {
		context.getInput().resizeWindow(w, h);
		context.runOnClient(client -> {
			client.options.guiScale().set(scale);
			//? if <26.1.2 {
			client.resizeDisplay();
			//?} else {
			/*client.resizeGui();
			*///?}
		});
		context.waitTicks(3);
	}

	/** Clicks the named place of the new menu (see KerfMenu.spotForTest) through the real mouse handlers of the screen. */
	private static void menuClick(ClientGameTestContext context, String spot, int button) {
		context.runOnClient(client -> {
			double[] at = kerfMenu(client).spotForTest(spot);
			menuPress(kerfMenu(client), at[0], at[1], button);
		});
		context.waitTicks(3);
	}

	//? if <26.3 {
	private static final int LEFT = 0;
	//?} else {
	/*private static final int LEFT = 1;
	*///?}

	private static void menuPress(net.minecraft.client.gui.screens.Screen screen, double x, double y, int button) {
		//? if >=26.3 {
		/*button = button == 0 ? 1 : button == 1 ? 3 : 2;
		*///?}
		var event = new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(button, 0));
		screen.mouseClicked(event, false);
		screen.mouseReleased(event);
	}

	private static void classicMenu() {
		Modules.GUI_THEME.menu.set(1);
		Modules.GUI_THEME.sync();
	}

	/** HUD editor of the new menu: bar, chip of the chosen element, list, undo and the way to the settings of a module. */
	private static void menuHudEditor(ClientGameTestContext context) {
		// Opened from the rail like a player does; Done goes back to the menu.
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(4);
		menuClick(context, "nav:tool_hud_editor", 0);
		context.runOnClient(client -> {
			double[] at = hudEditor(client).spotForTest("done");
			menuPress(hudEditor(client), at[0], at[1], 0);
			expect(kerfMenu(client) != null, "HUD editor: Done goes back to the menu");
		});
		context.waitTicks(4);
		menuClick(context, "nav:tool_hud_editor", 0);
		context.runOnClient(client -> {
			double[] grid = hudEditor(client).spotForTest("grid");
			var event = new net.minecraft.client.input.MouseButtonEvent(grid[0] - 40, grid[1], new net.minecraft.client.input.MouseButtonInfo(LEFT, 0));
			hudEditor(client).mouseClicked(event, false);
			hudEditor(client).mouseDragged(event, 0.0, 60.0);
			hudEditor(client).mouseReleased(event);
		});
		context.waitTicks(3);
		context.runOnClient(client -> {
			expect(hudEditor(client).spotForTest("grid")[1] > 70, "HUD editor: the bar can be moved");
			double[] grid = hudEditor(client).spotForTest("grid");
			var event = new net.minecraft.client.input.MouseButtonEvent(grid[0] - 40, grid[1], new net.minecraft.client.input.MouseButtonInfo(LEFT, 0));
			hudEditor(client).mouseClicked(event, false);
			hudEditor(client).mouseDragged(event, 0.0, -60.0);
			hudEditor(client).mouseReleased(event);
			hudEditor(client).pickForTest(Modules.ARMOR_HUD);
		});
		context.waitTicks(4);
		context.takeScreenshot("02_hud_editor");
		float before = context.computeOnClient(client -> Modules.ARMOR_HUD.scale);
		for (String spot : new String[] {"plus", "plus", "undo", "undo"}) {
			context.runOnClient(client -> {
				double[] at = hudEditor(client).spotForTest(spot);
				menuPress(hudEditor(client), at[0], at[1], 0);
			});
			context.waitTicks(2);
			if (spot.equals("plus")) {
				context.runOnClient(client -> expect(Modules.ARMOR_HUD.scale > before, "HUD editor: plus"));
			}
		}

		context.runOnClient(client -> {
			expect(Math.abs(Modules.ARMOR_HUD.scale - before) < 0.001F, "HUD editor: undo");
			double[] at = hudEditor(client).spotForTest("settings");
			menuPress(hudEditor(client), at[0], at[1], 0);
		});
		context.waitTicks(4);
		context.runOnClient(client -> expect(kerfMenu(client).shownForTest() == Modules.ARMOR_HUD, "HUD editor: Settings opens the page of the element"));
		window(context, 854, 480, 2);
		context.setScreen(() -> new HudEditorScreen(null));
		context.waitTicks(4);
		context.runOnClient(client -> hudEditor(client).pickForTest(Modules.ARMOR_HUD));
		context.waitTicks(4);
		context.takeScreenshot("02_small_hud_editor");
		window(context, 1920, 1080, 2);
	}

	private static HudEditorScreen hudEditor(net.minecraft.client.Minecraft client) {
		//? if <26.2 {
		return (HudEditorScreen) client.screen;
		//?} else {
		/*return (HudEditorScreen) client.gui.screen();
		*///?}
	}

	private static void menuClicks(ClientGameTestContext context) {
		context.runOnClient(client -> SettingsScreen.select(Modules.ARMOR_HUD));
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(5);
		boolean before = context.computeOnClient(client -> Modules.ITEM_PREVIEW.on());
		menuClick(context, "toggle:" + Modules.ITEM_PREVIEW.id, 0);
		context.runOnClient(client -> expect(Modules.ITEM_PREVIEW.on() != before, "new menu: a click on the switch of a row"));
		menuClick(context, "row:" + Modules.ITEM_PREVIEW.id, 1);
		context.runOnClient(client -> expect(Modules.ITEM_PREVIEW.on() == before, "new menu: a right click on a row"));
		menuClick(context, "row:" + Modules.ITEM_PREVIEW.id, 0);
		context.runOnClient(client -> expect(kerfMenu(client).shownForTest() == Modules.ITEM_PREVIEW, "new menu: a click on a row opens its page"));
		menuClick(context, "star:" + Modules.ITEM_PREVIEW.id, 0);
		context.runOnClient(client -> {
			expect(Modules.GUI_THEME.isFavorite(Modules.ITEM_PREVIEW), "new menu: a click on the star");
			Modules.GUI_THEME.toggleFavorite(Modules.ITEM_PREVIEW);
		});
		menuClick(context, "row:" + Modules.ARMOR_HUD.id, 0);
		context.takeScreenshot("02_keys_armor");
		context.runOnClient(client -> {
			try {
				kerfMenu(client).spotForTest("key");
				throw new AssertionError("new menu: Armor HUD still has a key");
			} catch (IllegalArgumentException expected) {
				kerfMenu(client).openForTest(Modules.FREELOOK);
			}
		});
		context.waitTicks(6);
		// The key of a module is set by a click and a key press, then the menu closes and opens with its own key.
		menuClick(context, "key", 0);
		//? if <26.3 {
		context.getInput().pressKey(GLFW.GLFW_KEY_K);
		//?} else {
		/*context.getInput().pressKey(InputConstants.KEY_K);
		*///?}
		context.waitTick();
		context.runOnClient(client -> {
			var key = pl.kerf.project.module.Freelook.key;
			expect(key.saveString().equals("key.keyboard.k"), "new menu: key of Freelook, got " + key.saveString());
			key.setKey(key.getDefaultKey());
			net.minecraft.client.KeyMapping.resetMapping();
			for (var module : Modules.ALL) {
				for (var action : pl.kerf.project.gui.ModuleKeys.actions(module)) {
					expect(action.key() != null, module.id + " has a key that is not registered: " + action.label());
				}
			}
		});
		for (var module : new pl.kerf.project.module.Module[] {Modules.FREELOOK, Modules.ZOOM, Modules.STOPWATCH, Modules.MARKERS, Modules.PARTY}) {
			context.runOnClient(client -> kerfMenu(client).openForTest(module));
			context.waitTicks(6);
			context.takeScreenshot("02_keys_" + module.id);
		}

		context.runOnClient(client -> kerfMenu(client).openForTest(Modules.ARMOR_HUD));

		context.setScreen(() -> null);
		context.waitTicks(2);
		//? if <26.3 {
		context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
		//?} else {
		/*context.getInput().pressKey(InputConstants.KEY_RSHIFT);
		*///?}
		context.waitTicks(4);
		context.runOnClient(client -> expect(kerfMenu(client).shownForTest() == Modules.ARMOR_HUD, "new menu: opened by its key"));
		// A change on the page and Ctrl+Z, then the page of every module.
		context.runOnClient(client -> {
			var threshold = Modules.ARMOR_HUD.settings.stream().filter(setting -> setting instanceof pl.kerf.project.config.Setting.Bool).map(setting -> (pl.kerf.project.config.Setting.Bool) setting).findFirst().get();
			boolean was = threshold.on();
			kerfMenu(client).historyForTest(0);
			threshold.set(!was);
			kerfMenu(client).historyForTest(0);
			kerfMenu(client).historyForTest(1);
			expect(threshold.on() == was, "new menu: undo");
		});
		context.runOnClient(client -> {
			for (Module module : Modules.ALL) {
				if (module == Modules.GUI_THEME) {
					continue;
				}

				SettingsScreen.select(module);
				kerfMenu(client).openForTest(module);
				expect(kerfMenu(client).shownForTest() == module, "new menu: page of " + module.id);
			}

			kerfMenu(client).openForTest(Modules.ARMOR_HUD);
		});
		context.waitTicks(3);
		context.runOnClient(client -> {
			float[] a = Modules.ARMOR_HUD.boundsAt(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
			double[] at = kerfMenu(client).spotForTest("map");
			menuPress(kerfMenu(client), at[0], at[1], 0);
			float[] b = Modules.ARMOR_HUD.boundsAt(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
			expect(a[0] != b[0] || a[1] != b[1], "new menu: the position map moves the element");
			Modules.ARMOR_HUD.resetPosition();
			kerfMenu(client).searchForTest("opacity");
		});
		context.waitTicks(4);
		context.takeScreenshot("02_search");
		context.runOnClient(client -> {
			expect(kerfMenu(client).rowsForTest() > 0, "new menu: search finds settings");
			kerfMenu(client).searchForTest("");
			for (int set = 0; set < 3; set++) {
				for (Module module : Modules.ALL) {
					expect(module == Modules.GUI_THEME || module == Modules.PARTY_VOTE || pl.kerf.project.gui.ModuleIcons.hasStyled(module.id, set), "icon of " + module.id + " in style " + set);
				}
			}

			// New -> Classic -> New from the settings.
			kerfMenu(client).sectionForTest(0);
			Modules.GUI_THEME.menu.set(1);
		});
		context.waitTicks(6);
		context.takeScreenshot("02_classic");
		context.runOnClient(client -> {
			//? if <26.2 {
			var screen = client.screen;
			//?} else {
			/*var screen = client.gui.screen();
			*///?}
			expect(!(screen instanceof pl.kerf.project.gui.KerfMenu) && !Theme.slab, "Classic brings the old menu back");
			Modules.GUI_THEME.menu.set(0);
		});
		context.waitTicks(6);
		context.runOnClient(client -> expect(kerfMenu(client) != null && Theme.slab, "New brings the new menu back"));
	}

	/** Tools of the new menu with some content, clicked through the menu. */
	private static void menuTools(ClientGameTestContext context) {
		context.runOnClient(client -> {
			String[][] points = {{"Base", "10", "-60", "-1"}, {"Treasure", "4", "-60", "5"}, {"Nether portal", "-212", "71", "340"}};
			int[] colors = {0xFF43C9F0, 0xFFFFB02E, 0xFFB05CE6};
			for (int i = 0; i < points.length; i++) {
				Modules.WAYPOINTS.create(client, points[i][0], Integer.parseInt(points[i][1]), Integer.parseInt(points[i][2]), Integer.parseInt(points[i][3]), colors[i], "");
			}

			Modules.PARTY.notes.create("**Shopping list**\n- [x] 12 golden apples\n- [ ] 2 totems");
			kerfMenu(client).openTool("tool_waypoints");
		});
		context.waitTicks(4);
		context.runOnClient(client -> {
			// Second row of the list: 53 px header, rows of 30 px.
			double[] at = kerfMenu(client).embedForTest(60, 53 + 45);
			menuPress(kerfMenu(client), at[0], at[1], 0);
		});
		context.waitTicks(10);
		context.takeScreenshot("02_waypoint_chosen");
		context.runOnClient(client -> kerfMenu(client).openTool("tool_party"));
		for (int tab = 1; tab < 4; tab++) {
			int open = tab;
			context.runOnClient(client -> partyPage(client, open));
			context.waitTicks(8);
			context.takeScreenshot("02_party_tab_" + tab);
		}

		// A party with content: Bob joins, sends a note and a screenshot; a friend with a long conversation.
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			party.setEnabled(true);
			invited("Bob");
			party.receive(client, "Bob whispers to you: [aio]acc ~Bob", "Bob");
			expect(party.inParty(), "new menu: Bob joined");
			party.receive(client, "[aio]nt abc123 1000 0 1 " + pl.kerf.project.module.Party.encode("Bob\n**Base plan** 120 64 -300\n- [x] Collect iron\n- [ ] {#E5675F}Enchant{/} the sword\n- [ ] Build a farm") + " ~Bob", "Bob");
			party.receive(client, "[aio]ss zz9abc.png ~Bob", "Bob");
			fakeFriends("Alice", "Bob");
			seedChat(java.util.UUID.nameUUIDFromBytes("Alice".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(), true);
			kerfMenu(client).openTool("tool_waypoints");
		});
		context.waitTicks(6);
		context.takeScreenshot("02_party_waypoints");
		friendsButton(context);
		for (int size = 0; size < 2; size++) {
			String name = size == 0 ? "02_party_" : "02_small_party_";
			if (size == 1) {
				window(context, 854, 480, 2);
			}

			for (int tab = 0; tab < 4; tab++) {
				int open = tab;
				context.runOnClient(client -> {
					kerfMenu(client).openTool("tool_party");
					partyPage(client, open);
				});
				context.waitTicks(4);
				context.runOnClient(client -> pl.kerf.project.gui.PartyScreen.clickRowForTest(kerfMenu(client)));
				context.waitTicks(8);
				context.takeScreenshot(name + new String[] {"member", "note", "shot", "chat"}[tab]);
			}
		}

		window(context, 1920, 1080, 2);
		context.runOnClient(client -> {
			fakeFriends();
			Modules.PARTY.leave();
			kerfMenu(client).openTool("tool_packs");
		});
		for (int tab = 1; tab < 3; tab++) {
			int open = tab;
			context.runOnClient(client -> ((pl.kerf.project.gui.PackManagerScreen) kerfMenu(client).childForTest()).tabForTest(open));
			context.waitTicks(tab == 2 ? 60 : 8);
			context.takeScreenshot("02_packs_tab_" + tab);
		}

		context.runOnClient(client -> {
			kerfMenu(client).openTool("tool_profiles");
			((pl.kerf.project.gui.ProfilesScreen) kerfMenu(client).childForTest()).importForTest();
		});
		context.waitTicks(8);
		context.takeScreenshot("02_profiles_import");
		// Opened by the Party key: a new window size keeps it, Esc closes the whole menu, after a click on the rail it is a normal menu.
		context.setScreen(() -> pl.kerf.project.gui.KerfMenu.tool("tool_party"));
		context.waitTicks(4);
		window(context, 1280, 720, 2);
		context.runOnClient(client -> {
			expect(kerfMenu(client).childForTest() instanceof pl.kerf.project.gui.PartyScreen, "new menu: Party stays open after a resize");
			kerfMenu(client).childForTest().onClose();
			//? if <26.2 {
			expect(client.screen == null, "new menu: Esc in Party opened by its key closes the menu");
			//?} else {
			/*expect(client.gui.screen() == null, "new menu: Esc in Party opened by its key closes the menu");
			*///?}
		});
		window(context, 1920, 1080, 2);
		// Popup of a vote in each style, then an answer with a click.
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			fakeFriends("Alice");
			Modules.PARTY.receive(client, "Alice whispers to you: [aio]inv", "Alice");
			client.player.connection.sendCommand("mparty accept Alice");
			fakeFriends();
		});
		context.waitTicks(3);
		context.runOnClient(client -> {
			Modules.PARTY.receive(client, "[aio]state 0 Alice:L " + client.player.getName().getString() + ":M Bob:I", "Alice");
			Modules.PARTY.receive(client, "[aio]vote 1 coords", "Alice");
			expect(Modules.PARTY.pendingFor(client) != null, "vote popup: a vote waits");
			//? if <26.2 {
			client.gui.getChat().clearMessages(true);
			//?} else {
			/*client.gui.hud.getChat().clearMessages(true);
			*///?}
		});
		for (int style = 0; style < 5; style++) {
			int chosen = style;
			context.runOnClient(client -> {
				Modules.GUI_THEME.menu.set(chosen == 4 ? 1 : 0);
				Modules.GUI_THEME.palette.set(chosen == 3 ? 2 : 0);
				Modules.PARTY.voteStyle.set(chosen < 3 ? chosen : 0);
			});
			context.waitTicks(style == 0 ? 25 : 5);
			context.takeScreenshot("02_vote_style_" + style);
		}

		context.runOnClient(client -> {
			Modules.PARTY.voteStyle.set(0);
			Modules.GUI_THEME.palette.set(0);
			Modules.GUI_THEME.menu.set(0);
			float x = Modules.PARTY_VOTE.boundsX;
			float y = Modules.PARTY_VOTE.boundsY;
			expect(!Modules.PARTY.clickPopup(x + 40, y + 12), "vote popup: a click next to the buttons does nothing");
			expect(Modules.PARTY.clickPopup(x + 40, y + 46), "vote popup: a click on Yes");
			expect(Boolean.TRUE.equals(Modules.PARTY.vote().myAnswer), "vote popup: the answer is yes");
			Modules.PARTY.receive(client, "[aio]end 1 ok", "Alice");
			Modules.PARTY.leave();
		});
		context.waitTicks(10);
		// From the theme with a menu of its own (Panel) back to the new menu.
		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.set(pl.kerf.project.gui.PanelScreen.THEME);
			classicMenu();
		});
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(4);
		context.runOnClient(client -> Modules.GUI_THEME.menu.set(0));
		context.waitTicks(4);
		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.reset();
			expect(kerfMenu(client) != null, "new menu after the Panel theme");
		});
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(4);
		context.runOnClient(client -> Modules.GUI_THEME.palette.set(2));
		context.waitTicks(2);
		for (String tool : new String[] {"tool_waypoints", "tool_packs", "tool_party"}) {
			context.runOnClient(client -> kerfMenu(client).openTool(tool));
			context.waitTicks(8);
			context.takeScreenshot("02_cream_" + tool);
		}

		context.runOnClient(client -> Modules.GUI_THEME.palette.set(0));
		context.waitTicks(2);
		window(context, 854, 480, 2);
		for (String tool : new String[] {"tool_party", "tool_friends", "tool_waypoints", "tool_profiles", "tool_packs", "tool_gallery"}) {
			context.runOnClient(client -> kerfMenu(client).openTool(tool));
			context.waitTicks(8);
			context.takeScreenshot("02_small_" + tool);
		}

		window(context, 1920, 1080, 2);
	}

	/** The new menu: look of every page and what clicks, search, undo and switching to the classic menu do. */
	/** A private number of a screen, so the tests click where the layout really is. */
	private static int num(Object screen, String field) {
		try {
			var found = screen.getClass().getDeclaredField(field);
			found.setAccessible(true);
			return found.getInt(screen);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Result of a private method without parameters. */
	private static Object call(Object screen, String method) {
		try {
			var found = screen.getClass().getDeclaredMethod(method);
			found.setAccessible(true);
			return found.invoke(screen);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void pressButton(net.minecraft.client.gui.screens.Screen screen, String label) {
		for (var child : screen.children()) {
			if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getMessage().getString().equals(label)) {
				menuPress(screen, widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0, 0);
				return;
			}
		}

		throw new AssertionError("No button: " + label);
	}

	//? if <26.1.2 {
	/** Clicks through the redesigned screens and checks what the clicks changed. */
	private static void screenClicks(ClientGameTestContext context, String friend) {
		int color = Modules.CROSSHAIR.brush.get();
		context.setScreen(() -> new ColorScreen(null, Modules.CROSSHAIR.brush, Modules.CROSSHAIR));
		context.runOnClient(client -> {
			var screen = client.screen;
			int size = num(screen, "svSize");
			menuPress(screen, num(screen, "svX") + num(screen, "svW") - 3, num(screen, "svY") + size / 2.0, 0);
			expect(Modules.CROSSHAIR.brush.get() != color, "color: the field did not change the color");
			menuPress(screen, num(screen, "svX") + 6, num(screen, "svY") + size + 16, 0);
			expect(Modules.CROSSHAIR.brush.get() == color, "color: the old sample did not restore the color");
		});

		context.setScreen(() -> new pl.kerf.project.gui.CrosshairEditorScreen(null));
		context.runOnClient(client -> {
			var screen = client.screen;
			int[] before = Modules.CROSSHAIR.normalGrid.get().clone();
			double toolX = num(screen, "toolsX") + num(screen, "toolsW") / 2.0;
			int mirror = (int) call(screen, "mirrorY0");
			double px = num(screen, "canvasX") + num(screen, "cell") * 1.5;
			double py = num(screen, "canvasY") + num(screen, "cell") * 1.5;
			menuPress(screen, toolX, mirror + 6, 0);
			menuPress(screen, toolX, mirror + 22, 0);
			menuPress(screen, px, py, 0);
			int changed = 0;
			int[] painted = Modules.CROSSHAIR.normalGrid.get().clone();
			for (int i = 0; i < before.length; i++) {
				changed += before[i] != painted[i] ? 1 : 0;
			}

			expect(changed == 1, "crosshair: one pixel without the mirror changed " + changed);
			pressButton(screen, pl.kerf.project.Lang.t("Cofnij"));
			expect(java.util.Arrays.equals(before, Modules.CROSSHAIR.normalGrid.get()), "crosshair: undo did not bring the drawing back");
			menuPress(screen, toolX, mirror + 6, 0);
			menuPress(screen, toolX, mirror + 22, 0);
			menuPress(screen, px, py, 0);
			changed = 0;
			painted = Modules.CROSSHAIR.normalGrid.get().clone();
			for (int i = 0; i < before.length; i++) {
				changed += before[i] != painted[i] ? 1 : 0;
			}

			expect(changed == 4, "crosshair: the mirror should paint 4 pixels, painted " + changed);
			int pattern = num(screen, "previewX") + ((num(screen, "previewW") - 8) / 3 + 4) + 8;
			menuPress(screen, pattern, (int) call(screen, "patternsY") + 12, 0);
			expect(!java.util.Arrays.equals(painted, Modules.CROSSHAIR.normalGrid.get()), "crosshair: the pattern was not used");
			pressButton(screen, pl.kerf.project.Lang.t("Cofnij"));
			pressButton(screen, pl.kerf.project.Lang.t("Cofnij"));
		});

		context.setScreen(() -> new pl.kerf.project.gui.SoundsScreen(null));
		context.runOnClient(client -> {
			var screen = client.screen;
			var font = client.font;
			int x = num(screen, "left") + 8 + font.width(((String[]) call(screen, "tabs"))[0]) + 12;
			menuPress(screen, x + 8, num(screen, "top") + 14, 0);
			int before = Modules.SOUNDS.customized();
			menuPress(screen, (int) call(screen, "sliderX") - 12, num(screen, "listTop") + 11, 0);
			expect(before == 2 && Modules.SOUNDS.percent("minecraft:ambient.cave") == 100 && Modules.SOUNDS.customized() == 1, "sounds: Changed tab and the reset icon");
			Modules.SOUNDS.set("minecraft:ambient.cave", 40);
		});

		context.setScreen(() -> new pl.kerf.project.gui.ArmorColorsScreen(null));
		context.runOnClient(client -> {
			var screen = client.screen;
			var bands = Modules.ENEMY_INFO.bands(pl.kerf.project.module.EnemyInfo.SETS[4]);
			int before = bands.size();
			pressButton(screen, pl.kerf.project.Lang.t("+ Przedział"));
			pressButton(screen, pl.kerf.project.Lang.t("+ Przedział"));
			expect(bands.size() == before + 2, "armor: + Range did not add ranges");
		});
		window(context, 854, 480, 2);
		context.setScreen(() -> new pl.kerf.project.gui.ArmorColorsScreen(null));
		context.waitTicks(4);
		context.takeScreenshot("03_armor_many");
		context.runOnClient(client -> {
			var screen = client.screen;
			var bands = Modules.ENEMY_INFO.bands(pl.kerf.project.module.EnemyInfo.SETS[4]);
			int rows = (int) call(screen, "rows");
			expect(num(screen, "listTop") + rows * num(screen, "row") <= num(screen, "bottom") - 24, "armor: the ranges run under the buttons");
			for (int i = 0; i < 9; i++) {
				screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, 0.0, -1.0);
			}

			int before = bands.size();
			var last = bands.get(before - 1);
			menuPress(screen, num(screen, "left") + num(screen, "panelW") - 20, num(screen, "listTop") + (rows - 1) * num(screen, "row") + 11, 0);
			expect(bands.size() == before - 1 && !bands.contains(last), "armor: the bin of the last range after scrolling");
			Modules.ENEMY_INFO.resetBands(pl.kerf.project.module.EnemyInfo.SETS[4]);
		});
		window(context, 1920, 1080, 2);

		String[] icon = {""};
		context.setScreen(() -> new pl.kerf.project.gui.WaypointIconScreen(null, "", value -> icon[0] = value));
		context.runOnClient(client -> {
			var screen = client.screen;
			int cell = num(screen, "cell");
			menuPress(screen, num(screen, "canvasX") + cell * 2.5, num(screen, "canvasY") + cell * 2.5, 0);
			menuPress(screen, num(screen, "canvasX") + cell * 4.5, num(screen, "canvasY") + cell * 2.5, 0);
			screen.keyPressed(new net.minecraft.client.input.KeyEvent(GLFW.GLFW_KEY_Z, 0, GLFW.GLFW_MOD_CONTROL));
			pressButton(screen, net.minecraft.network.chat.CommonComponents.GUI_DONE.getString());
			int drawn = 0;
			for (int pixel : pl.kerf.project.config.PixelGrid.decode(icon[0])) {
				drawn += pixel >>> 24 != 0 ? 1 : 0;
			}

			expect(drawn == 1, "waypoint icon: two pixels and one undo left " + drawn);
		});

		context.setScreen(() -> new pl.kerf.project.gui.ShotPickScreen(null, friend));
		context.runOnClient(client -> {
			var screen = client.screen;
			expect(num(screen, "selected") == 0, "screenshots: the newest one is not chosen");
			menuPress(screen, num(screen, "panelX") + 20, num(screen, "listTop") + 14 + 7, 0);
			expect(num(screen, "selected") == 1, "screenshots: the second one was not chosen");
		});

		// The arrow of the menu: one step back in a picker, then out of the page.
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.runOnClient(client -> {
			var menu = kerfMenu(client);
			java.util.List<java.util.function.Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen>> pages = java.util.List.of(
				parent -> new ColorScreen(parent, Modules.CROSSHAIR.brush, Modules.CROSSHAIR), pl.kerf.project.gui.CrosshairEditorScreen::new,
				pl.kerf.project.gui.SoundsScreen::new, pl.kerf.project.gui.BlockExcludeScreen::new, pl.kerf.project.gui.ArmorColorsScreen::new, pl.kerf.project.gui.NickListScreen::new, pl.kerf.project.gui.ItemTrackerScreen::new);
			for (var page : pages) {
				menu.openPageForTest(page);
				var child = menu.childForTest();
				double[] arrow = menu.spotForTest("back");
				if (child instanceof pl.kerf.project.gui.ItemTrackerScreen tracker) {
					tracker.openForTest(1);
					menuPress(menu, arrow[0], arrow[1], 0);
					expect(menu.childForTest() == child, "menu arrow: the item picker left the whole page");
				}

				menuPress(menu, arrow[0], arrow[1], 0);
				expect(client.screen == menu && menu.childForTest() == null, "menu arrow did not close " + child.getClass().getSimpleName());
			}
		});

		// The bot of a preview stands under the crosshair at a big GUI scale too.
		window(context, 1920, 1080, 4);
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.runOnClient(client -> kerfMenu(client).openPageForTest(parent -> new ColorScreen(parent, Modules.CROSSHAIR.brush, Modules.CROSSHAIR)));
		context.waitTicks(4);
		context.takeScreenshot("03_page_color_scale4");
		window(context, 1920, 1080, 2);
	}
	//?}

	/** Editors and small windows in the look of the new menu: as pages of the menu and as windows of their own. */
	/** Pictures in frames: a pack with its own icon, projects from Modrinth and the gallery. */
	/** A server from the list keeps its modules off whatever you try, and your own choice comes back when you leave. */
	private static void serverTour(ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (String ip : java.util.List.of("mc.hypixel.net", "HYPIXEL.net:25565", "play.cubeclash.net", "revex.pl", "gra.revex.pl.", "eu.hoplite.gg", "play.pvp.land")) {
				expect(pl.kerf.project.module.ServerRules.find(ip) != null, "rules: not recognized " + ip);
			}

			for (String ip : java.util.List.of("localhost", "nothypixel.net", "revex.pl.example.com", "127.0.0.1:25565", "")) {
				expect(pl.kerf.project.module.ServerRules.find(ip) == null, "rules: wrongly recognized " + ip);
			}

			var ids = new java.util.HashSet<String>();
			Modules.ALL.forEach(module -> ids.add(module.id));
			for (var server : pl.kerf.project.module.ServerRules.SERVERS) {
				for (String id : server.off()) {
					expect(ids.contains(id) || id.equals(pl.kerf.project.module.ServerRules.INVISIBLE_HEARTS), "rules: no module " + id + " for " + server.name());
				}
			}

			boolean remember = Modules.GUI_THEME.rememberRisky.on();
			Modules.GUI_THEME.rememberRisky.set(true);
			Modules.FREELOOK.setEnabled(true);
			Modules.HEALTH.setEnabled(true);
			Modules.INSTANT_HIT.setEnabled(false);
			pl.kerf.project.module.ServerRules.enter("mc.hypixel.net");
			expect(!Modules.FREELOOK.on() && !Modules.HEALTH.on(), "rules: still on after joining");
			Modules.FREELOOK.toggle();
			Modules.FREELOOK.setEnabled(true);
			Modules.INSTANT_HIT.toggle();
			Modules.INSTANT_HIT.setEnabled(true);
			expect(Modules.FREELOOK.write().get("enabled").getAsBoolean(), "rules: the saved choice is lost");
			Modules.HEALTH.read(Modules.HEALTH.write());
			expect(!Modules.FREELOOK.on() && !Modules.HEALTH.on() && !Modules.INSTANT_HIT.on(), "rules: went around the lock");
			expect(Modules.ZOOM.blockedOn() == null, "rules: Zoom is allowed");
			pl.kerf.project.module.ServerRules.enter(null);
			expect(Modules.FREELOOK.on() && Modules.HEALTH.on() && !Modules.INSTANT_HIT.on(), "rules: the choice did not come back");
			pl.kerf.project.module.ServerRules.enter("mc.hypixel.net");
			Modules.GUI_THEME.rememberRisky.set(remember);
		});
		window(context, 1920, 1080, 2);
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(10);
		context.runOnClient(client -> kerfMenu(client).openForTest(Modules.FREELOOK));
		context.waitTicks(10);
		context.takeScreenshot("r1_rules_menu");
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(10);
		context.runOnClient(client -> classic(client).searchForTest("freelook"));
		context.waitTicks(10);
		context.takeScreenshot("r2_rules_classic");
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			pl.kerf.project.module.ServerRules.enter(null);
			Modules.FREELOOK.setEnabled(false);
			Modules.HEALTH.setEnabled(false);
		});
	}

	private static void packTour(ClientGameTestContext context) {
		java.nio.file.Path pack = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("resourcepacks/kerf-test");
		try (var image = new com.mojang.blaze3d.platform.NativeImage(32, 32, false)) {
			java.nio.file.Files.createDirectories(pack);
			java.nio.file.Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":75,\"min_format\":1,\"max_format\":999,\"description\":\"Test\"}}");
			for (int i = 0; i < 1024; i++) {
				boolean edge = i % 32 == 0 || i % 32 == 31 || i < 32 || i >= 992;
				image.setPixel(i % 32, i / 32, edge ? 0xFFFFD060 : 0xFF2080C0);
			}

			image.writeToFile(pack.resolve("pack.png"));
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}

		window(context, 1920, 1080, 2);
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(10);
		context.runOnClient(client -> {
			client.getResourcePackRepository().reload();
			kerfMenu(client).openTool("tool_packs");
		});
		context.waitTicks(5);
		context.runOnClient(client -> expect(((pl.kerf.project.gui.PackManagerScreen) kerfMenu(client).childForTest()).chooseForTest("file/kerf-test"), "packs: no test pack with an icon"));
		context.waitTicks(8);
		context.takeScreenshot("p1_pack");
		context.runOnClient(client -> ((pl.kerf.project.gui.PackManagerScreen) kerfMenu(client).childForTest()).tabForTest(2));
		context.waitTicks(60);
		context.takeScreenshot("p2_modrinth");
		context.runOnClient(client -> kerfMenu(client).openTool("tool_gallery"));
		context.waitTicks(30);
		context.takeScreenshot("p3_gallery");
		context.setScreen(() -> null);
	}

	private static void screenTour(ClientGameTestContext context) {
		String friend = "00000000000000000000000000000000";
		context.runOnClient(client -> {
			Modules.CROSSHAIR.scale.set(2.0);
			Modules.SOUNDS.set("minecraft:ambient.cave", 40);
			Modules.SOUNDS.set("minecraft:block.anvil.land", 0);
			Modules.BLOCK_CLICKER.toggleExcluded(net.minecraft.world.item.Items.OBSIDIAN);
			var tracker = Modules.ITEM_TRACKER;
			var sword = tracker.add("minecraft:diamond_sword", "", "", null);
			sword.enchants.put("minecraft:sharpness", 5);
			sword.enchants.put("minecraft:fire_aspect", 2);
			tracker.add("minecraft:netherite_chestplate", "Zbroja klanu", "", null).server = "mc.example.net";
			seedChat(friend, true);
			try {
				var images = pl.kerf.project.module.PartyShots.class.getDeclaredField("images");
				images.setAccessible(true);
				@SuppressWarnings("unchecked")
				var map = (java.util.Map<String, pl.kerf.project.module.PartyShots.Image>) images.get(Modules.PARTY.shots);
				var friends = pl.kerf.project.module.FriendsClient.class.getDeclaredField("friends");
				friends.setAccessible(true);
				friends.set(Modules.PARTY.friends(), java.util.List.of(new pl.kerf.project.module.FriendsClient.Entry(friend, "Steve_PvP", true, "")));
				map.put("tour.png", new pl.kerf.project.module.PartyShots.Image(net.minecraft.resources.Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png"), 1024, 576));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});

		// Wait for the picture of the world used by the previews.
		context.runOnClient(client -> SettingsScreen.select(Modules.CROSSHAIR));
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(8);

		java.util.Map<String, java.util.function.Function<net.minecraft.client.gui.screens.Screen, net.minecraft.client.gui.screens.Screen>> pages = new java.util.LinkedHashMap<>();
		pages.put("color", parent -> new ColorScreen(parent, Modules.CROSSHAIR.brush, Modules.CROSSHAIR));
		pages.put("crosshair", pl.kerf.project.gui.CrosshairEditorScreen::new);
		pages.put("sounds", pl.kerf.project.gui.SoundsScreen::new);
		pages.put("blocks", pl.kerf.project.gui.BlockExcludeScreen::new);
		pages.put("armor", pl.kerf.project.gui.ArmorColorsScreen::new);
		pages.put("items", pl.kerf.project.gui.ItemTrackerScreen::new);
		java.util.Map<String, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen>> windows = new java.util.LinkedHashMap<>();
		pages.forEach((name, page) -> windows.put(name, () -> page.apply(null)));
		windows.put("color_alone", () -> new ColorScreen(null, Modules.HITBOXES.playerColor));
		windows.put("f3", () -> new CustomF3EditorScreen(null));
		windows.put("setup", () -> new pl.kerf.project.gui.SetupScreen(null));
		windows.put("choice", () -> new pl.kerf.project.gui.ChoiceScreen(null, "Delete the profile?", "The profile and its module settings will be deleted. This cannot be undone.", java.util.List.of(
			new pl.kerf.project.gui.ChoiceScreen.Choice("Delete", () -> { }, true), new pl.kerf.project.gui.ChoiceScreen.Choice("Keep", () -> { }, false))));
		windows.put("wpicon", () -> new pl.kerf.project.gui.WaypointIconScreen(null, Modules.CROSSHAIR.pixels.get(), value -> { }));
		windows.put("chat", () -> new pl.kerf.project.gui.FriendChatScreen(null, friend));
		windows.put("shotpick", () -> new pl.kerf.project.gui.ShotPickScreen(null, friend));
		windows.put("shotview", () -> new pl.kerf.project.gui.ShotViewScreen(null, new pl.kerf.project.module.PartyShots.Shot("Steve_PvP", "tour.png", System.currentTimeMillis())));
		for (int size = 0; size < 2; size++) {
			String suffix = size == 0 ? "" : "_small";
			if (size == 1) {
				window(context, 854, 480, 2);
			}

			for (var page : pages.entrySet()) {
				context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
				context.runOnClient(client -> kerfMenu(client).openPageForTest(page.getValue()));
				context.waitTicks(4);
				context.takeScreenshot("03_page_" + page.getKey() + suffix);
			}

			for (var entry : windows.entrySet()) {
				context.setScreen(entry.getValue()::get);
				context.waitTicks(4);
				context.takeScreenshot("03_win_" + entry.getKey() + suffix);
			}
		}

		window(context, 1920, 1080, 2);
		//? if <26.1.2 {
		context.setScreen(() -> new CustomF3EditorScreen(null));
		context.runOnClient(client -> f3Editor(client).blockMenuForTest(2));
		context.waitTicks(4);
		context.takeScreenshot("03_f3_menu");
		context.setScreen(() -> new pl.kerf.project.gui.ItemTrackerScreen(null));
		context.runOnClient(client -> ((pl.kerf.project.gui.ItemTrackerScreen) client.screen).openForTest(1));
		context.waitTicks(4);
		context.takeScreenshot("03_items_pick");
		context.runOnClient(client -> ((pl.kerf.project.gui.ItemTrackerScreen) client.screen).openForTest(2));
		context.waitTicks(4);
		context.takeScreenshot("03_items_enchant");

		// A color opened from a page of the menu comes back to that page in the menu.
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.runOnClient(client -> {
			var menu = kerfMenu(client);
			menu.openPageForTest(pl.kerf.project.gui.CrosshairEditorScreen::new);
			var child = (pl.kerf.project.gui.CrosshairEditorScreen) menu.childForTest();
			double[] brush = child.brushForTest();
			menuPress(child, brush[0], brush[1], 0);
			expect(client.screen instanceof ColorScreen, "crosshair page: the brush did not open the color");
			client.screen.onClose();
			expect(client.screen == menu && menu.childForTest() == child, "crosshair page: closing the color left the menu");
		});
		//?}

		//? if <26.1.2 {
		screenClicks(context, friend);
		//?}

		// The other themes, own colors and a see-through menu.
		context.runOnClient(client -> Modules.GUI_THEME.palette.set(2));
		context.waitTicks(3);
		for (String name : new String[] {"color", "crosshair", "sounds", "armor", "items", "setup", "chat", "shotpick"}) {
			context.setScreen(windows.get(name)::get);
			context.waitTicks(4);
			context.takeScreenshot("03_cream_" + name);
		}

		context.runOnClient(client -> {
			Modules.GUI_THEME.palette.set(0);
			Modules.GUI_THEME.customAccent.set(true);
			Modules.GUI_THEME.accent.set(0xFFE05A3C);
			Modules.GUI_THEME.slabOpacity.set(60.0);
		});
		context.waitTicks(3);
		for (String name : new String[] {"crosshair", "setup", "wpicon", "items"}) {
			context.setScreen(windows.get(name)::get);
			context.waitTicks(4);
			context.takeScreenshot("03_glass_" + name);
		}

		context.runOnClient(client -> {
			Modules.GUI_THEME.slabOpacity.reset();
			Modules.GUI_THEME.customAccent.reset();
			Modules.GUI_THEME.accent.reset();
			Modules.CROSSHAIR.scale.reset();
			Modules.SOUNDS.reset();
			Modules.BLOCK_CLICKER.reset();
			Modules.ITEM_TRACKER.reset();
			seedChat(friend, false);
			try {
				var friends = pl.kerf.project.module.FriendsClient.class.getDeclaredField("friends");
				friends.setAccessible(true);
				friends.set(Modules.PARTY.friends(), java.util.List.of());
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	/** Previews with a character when the menu has another scale than the game (GUI scale 3, menu 2). */
	private static void scaleTour(ClientGameTestContext context) {
		context.setScreen(() -> null);
		int[] was = new int[2];
		context.runOnClient(client -> {
			was[0] = Modules.GUI_THEME.menu.get();
			was[1] = Modules.GUI_THEME.menuScale.get();
			Modules.GUI_THEME.menu.set(0);
			// Whole numbers are what configs from before the half steps hold; each keeps its size.
			for (int old = 0; old <= 6; old++) {
				Modules.GUI_THEME.menuScale.read(new com.google.gson.JsonPrimitive(old));
				expect(Modules.GUI_THEME.menuScale.scale() == old, "old menu scale " + old);
			}

			Modules.GUI_THEME.menuScale.set(2);
			expect(Modules.GUI_THEME.menuScale.write().getAsFloat() == 1.5F, "second step is 150%");
			Modules.GUI_THEME.menuScale.read(Modules.GUI_THEME.menuScale.write());
			expect(Modules.GUI_THEME.menuScale.get() == 2, "menu scale survives a save");
			Modules.GUI_THEME.sync();
		});
		for (int gui : new int[] {2, 3}) {
			window(context, 1740, 971, gui);
			context.runOnClient(client -> SettingsScreen.select(Modules.GUI_THEME));
			for (int step = 1; step <= 5; step++) {
				int chosen = step;
				context.runOnClient(client -> Modules.GUI_THEME.menuScale.set(chosen));
				context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
				context.waitTicks(8);
				context.runOnClient(client -> {
					float pixels = pl.kerf.project.gui.MenuScale.factor(kerfMenu(client)) * gui;
					expect(Math.abs(pixels - (chosen + 1) / 2.0F) < 0.001F, "menu scale step " + chosen + ": " + pixels);
				});
				context.takeScreenshot("05_step_" + gui + "_" + (chosen + 1) * 50);
			}
		}

		// The long list of scales stays inside a low window.
		context.setScreen(() -> null);
		context.runOnClient(client -> Modules.GUI_THEME.menuScale.setScale(3.0F));
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(3);
		context.runOnClient(client -> kerfMenu(client).sectionForTest(1));
		context.waitTicks(5);
		menuClick(context, "scale", 0);
		context.waitTicks(8);
		context.takeScreenshot("05_scale_list");
		context.runOnClient(client -> kerfMenu(client).sectionForTest(0));
		context.setScreen(() -> null);
		context.runOnClient(client -> Modules.GUI_THEME.menuScale.setScale(2.0F));
		window(context, 1920, 1080, 3);
		for (var module : new pl.kerf.project.module.Module[] {Modules.HIT_COLOR, Modules.HITBOXES, Modules.CROSSHAIR, Modules.HEALTH, Modules.NAMETAGS, Modules.DAMAGE_CALC}) {
			context.runOnClient(client -> {
				SettingsScreen.select(module);
			});
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(8);
			context.takeScreenshot("05_scaled_" + module.id);
		}

		context.runOnClient(client -> {
			Modules.GUI_THEME.menu.set(was[0]);
			Modules.GUI_THEME.menuScale.set(was[1]);
			Modules.GUI_THEME.sync();
		});
		window(context, 1920, 1080, 2);
	}

	/** HUD editor: the chip next to an element, still and while the element is being moved. */
	private static void chipTour(ClientGameTestContext context) {
		int menu = context.computeOnClient(client -> {
			int before = Modules.GUI_THEME.menu.get();
			Modules.GUI_THEME.menu.set(0);
			Modules.GUI_THEME.sync();
			return before;
		});
		context.setScreen(() -> new HudEditorScreen(null));
		context.waitTicks(4);
		context.runOnClient(client -> hudEditor(client).pickForTest(Modules.ARMOR_HUD));
		context.waitTicks(4);
		context.takeScreenshot("06_chip_still");
		float[] start = context.computeOnClient(client -> hudEditor(client).middleForTest(Modules.ARMOR_HUD));
		context.runOnClient(client -> {
			var info = new net.minecraft.client.input.MouseButtonInfo(LEFT, 0);
			hudEditor(client).mouseClicked(new net.minecraft.client.input.MouseButtonEvent(start[0], start[1], info), false);
			hudEditor(client).mouseDragged(new net.minecraft.client.input.MouseButtonEvent(start[0] + 60, start[1] - 40, info), 60.0, -40.0);
		});
		context.waitTicks(10);
		context.takeScreenshot("06_chip_moving");
		context.runOnClient(client -> {
			float[] now = hudEditor(client).middleForTest(Modules.ARMOR_HUD);
			expect(Math.abs(now[0] - start[0]) > 20, "HUD editor: the element moves");
			hudEditor(client).mouseReleased(new net.minecraft.client.input.MouseButtonEvent(now[0], now[1], new net.minecraft.client.input.MouseButtonInfo(LEFT, 0)));
		});
		context.waitTicks(3);
		context.runOnClient(client -> {
			double[] undo = hudEditor(client).spotForTest("undo");
			menuPress(hudEditor(client), undo[0], undo[1], 0);
		});
		context.waitTicks(3);
		context.runOnClient(client -> expect(Math.abs(hudEditor(client).middleForTest(Modules.ARMOR_HUD)[0] - start[0]) < 1, "HUD editor: undo of a move"));
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			Modules.GUI_THEME.menu.set(menu);
			Modules.GUI_THEME.sync();
		});
		context.waitTicks(2);
	}

	/** Clear View: our own particles are gone, those of another player stay; with the option off ours are back. */
	private static void particleTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		//? if <26.1.2 {
		context.setScreen(() -> null);
		boolean was = context.computeOnClient(client -> Modules.CLEAR_VIEW.on());
		var bot = context.computeOnClient(client -> {
			client.options.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
			var made = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(net.minecraft.core.UUIDUtil.createOfflinePlayerUUID("Enemy_"), "Enemy_"));
			made.setPos(client.player.getX() + 2, client.player.getY(), client.player.getZ() + 2);
			return made;
		});
		command.accept("gamemode survival @a");
		// Mobs left by the other tours have effects of their own, so their bubbles would be counted too.
		command.accept("gamerule spawn_mobs false");
		command.accept("kill @e[type=!player]");
		context.waitTicks(25);
		for (boolean hide : new boolean[] {false, true}) {
			String name = hide ? "hidden" : "shown";
			context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(hide));
			var steak = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF);
			clearParticles(context);
			int[] food = context.computeOnClient(client -> {
				client.player.spawnItemParticles(steak, 16);
				client.particleEngine.tick();
				int mine = particles(client);
				bot.spawnItemParticles(steak, 16);
				client.particleEngine.tick();
				return new int[] {mine, particles(client) - mine};
			});
			context.takeScreenshot("07_food_" + name);
			expect(hide ? food[0] == 0 : food[0] > 0, "own food particles " + name + ": " + food[0]);
			expect(food[1] > 0, "food particles of the enemy stay: " + food[1]);

			clearParticles(context);
			int[] totem = context.computeOnClient(client -> {
				client.particleEngine.createTrackingEmitter(client.player, net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, 30);
				client.particleEngine.tick();
				client.particleEngine.tick();
				int mine = particles(client);
				client.particleEngine.createTrackingEmitter(bot, net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, 30);
				client.particleEngine.tick();
				client.particleEngine.tick();
				return new int[] {mine, particles(client) - mine};
			});
			expect(hide ? totem[0] == 0 : totem[0] > 0, "own totem particles " + name + ": " + totem[0]);
			expect(totem[1] > 0, "totem particles of the enemy stay: " + totem[1]);

			// A real effect from the server.
			command.accept("effect give @a speed 30 1");
			context.waitTicks(10);
			clearParticles(context);
			context.waitTicks(40);
			// Only the bubbles count: another tour can leave something that still smokes or drips.
			java.util.List<String> kinds = context.computeOnClient(AioPvpClientTest::particleKinds);
			long effect = kinds.stream().filter(kind -> kind.startsWith("SpellParticle")).count();
			System.out.println("PARTICLES " + name + " " + kinds);
			expect(hide ? effect == 0 : effect > 0, "own effect particles " + name + ": " + kinds);
			command.accept("effect clear @a");
			context.waitTicks(5);

			// A real bottle thrown at our feet through the server, then one of nobody in the same place.
			command.accept("item replace entity @a weapon.mainhand with splash_potion[potion_contents={potion:'minecraft:strong_healing'}]");
			context.waitTicks(5);
			clearParticles(context);
			context.runOnClient(client -> {
				client.player.setXRot(80.0F);
				client.gameMode.useItem(client.player, net.minecraft.world.InteractionHand.MAIN_HAND);
			});
			int own = mostParticles(context);
			context.takeScreenshot("07_splash_" + name);
			// A splash is about a hundred particles; one or two are drops left by another tour.
			System.out.println("SPLASH " + name + " " + own + " " + context.computeOnClient(AioPvpClientTest::particleKinds));
			expect(hide ? own < 5 : own > 30, "own splash " + name + ": " + own);
			clearParticles(context);
			command.accept("execute at @p run summon splash_potion ~ ~2 ~2 {Item:{id:'minecraft:splash_potion',count:1,components:{'minecraft:potion_contents':{potion:'minecraft:strong_healing'}}}}");
			int foreign = mostParticles(context);
			expect(foreign > 0, "splash of others stays: " + foreign);
		}

		command.accept("gamemode creative @a");
		context.runOnClient(client -> {
			client.player.setXRot(0.0F);
			Modules.CLEAR_VIEW.setEnabled(was);
		});
		clearParticles(context);
		//?}
	}

	//? if <26.1.2 {
	private static int particles(net.minecraft.client.Minecraft client) {
		return Integer.parseInt(client.particleEngine.countParticles().trim());
	}

	/** Class and place of every particle in the world. */
	private static java.util.List<String> particleKinds(net.minecraft.client.Minecraft client) {
		java.util.List<String> kinds = new java.util.ArrayList<>();
		try {
			var field = net.minecraft.client.particle.ParticleEngine.class.getDeclaredField("particles");
			field.setAccessible(true);
			for (Object group : ((java.util.Map<?, ?>) field.get(client.particleEngine)).values()) {
				for (Object particle : ((net.minecraft.client.particle.ParticleGroup<?>) group).getAll()) {
					var box = ((net.minecraft.client.particle.Particle) particle).getBoundingBox();
					kinds.add(particle.getClass().getSimpleName() + " " + box.getCenter().subtract(client.player.position()));
				}
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}

		return kinds;
	}

	private static void clearParticles(ClientGameTestContext context) {
		context.runOnClient(client -> client.particleEngine.clearParticles());
	}

	/** The highest number of particles within 25 ticks (a bottle needs a moment to fall). */
	private static int mostParticles(ClientGameTestContext context) {
		int most = 0;
		for (int i = 0; i < 25; i++) {
			context.waitTick();
			most = Math.max(most, context.computeOnClient(AioPvpClientTest::particles));
		}

		return most;
	}
	//?}

	/** The names of Nick Alarm as one list: adding, switching with one button, order, removing and what the alarm does with it. */
	private static void nickListTour(ClientGameTestContext context) {
		context.setScreen(() -> null);
		String[] was = new String[2];
		int[] mode = new int[1];
		context.runOnClient(client -> {
			var alarm = Modules.NICK_ALARM;
			was[0] = alarm.enemies.get();
			was[1] = alarm.exceptions.get();
			mode[0] = alarm.mode.get();
			alarm.mode.set(0);
			// An old skin filled with black outside the face: the hat layer is not a hat.
			var skin = new java.awt.image.BufferedImage(64, 32, java.awt.image.BufferedImage.TYPE_INT_ARGB);
			for (int i = 0; i < 64 * 32; i++) {
				skin.setRGB(i % 64, i / 64, i % 64 < 16 ? 0xFFAA7755 : 0xFF000000);
			}

			expect(pl.kerf.project.gui.SkinFaces.face(skin)[0] == 0xFFAA7755, "faces: an old skin has a black face");
			skin.setRGB(63, 0, 0);
			expect(pl.kerf.project.gui.SkinFaces.face(skin)[0] == 0xFF000000, "faces: a real hat is missing");
			// The two lists of older versions, with one name on both.
			alarm.enemies.set("jeb_, Both");
			alarm.exceptions.set("Notch both");
			expect(alarm.names(true).equals(List.of("both", "Notch")) && alarm.names(false).equals(List.of("jeb_")), "nicks: old lists, everyone " + alarm.names(true) + alarm.names(false));
			alarm.mode.set(1);
			expect(alarm.names(true).equals(List.of("Notch")) && alarm.names(false).equals(List.of("Both", "jeb_")), "nicks: old lists, only the list");
			expect(alarm.enemy("BOTH") && alarm.enemy("Jeb_") && !alarm.enemy("Notch") && !alarm.enemy("Stranger"), "nicks: only included are enemies");
			alarm.mode.set(0);
			expect(!alarm.enemy("both") && !alarm.enemy("NOTCH") && alarm.enemy("jeb_") && alarm.enemy("Stranger"), "nicks: everyone except excluded");
			alarm.remove("BOTH");
			expect(!alarm.known("both"), "nicks: removed from both lists");
		});
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.runOnClient(client -> {
			kerfMenu(client).openPageForTest(pl.kerf.project.gui.NickListScreen::new);
			var list = (pl.kerf.project.gui.NickListScreen) kerfMenu(client).childForTest();
			var enter = keyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN);
			// A pasted row of names, then one typed name.
			list.typeForTest("Dinnerbone, Grumm");
			expect(list.rowsForTest().subList(0, 2).equals(List.of("+Dinnerbone", "+Grumm")), "nicks: typed names " + list.rowsForTest());
			list.keyPressed(enter);
			list.typeForTest("Searge");
			list.keyPressed(enter);
			expect(list.rowsForTest().equals(List.of("g:Dinnerbone", "g:Grumm", "g:Notch", "g:Searge", "r:jeb_")), "nicks: added " + list.rowsForTest());
			// One button switches the state and moves the row.
			double[] at = list.spotForTest(1, false);
			menuPress(list, at[0], at[1], 0);
			expect(list.rowsForTest().equals(List.of("g:Dinnerbone", "g:Notch", "g:Searge", "r:Grumm", "r:jeb_")), "nicks: switched " + list.rowsForTest());
			expect(Modules.NICK_ALARM.enemy("Grumm") && !Modules.NICK_ALARM.enemy("Notch"), "nicks: the alarm follows the button");
			at = list.spotForTest(2, true);
			menuPress(list, at[0], at[1], 0);
			expect(!Modules.NICK_ALARM.known("Searge"), "nicks: the bin");
			// The field also searches, and a known name cannot be added twice.
			list.typeForTest("notch");
			expect(list.rowsForTest().equals(List.of("g:Notch")), "nicks: search " + list.rowsForTest());
			list.typeForTest("");
		});
		// The heads come from Mojang.
		context.waitTicks(100);
		context.takeScreenshot("04_nicks_menu");
		context.runOnClient(client -> ((pl.kerf.project.gui.NickListScreen) kerfMenu(client).childForTest()).typeForTest("Not"));
		context.waitTicks(4);
		context.takeScreenshot("04_nicks_typing");
		window(context, 854, 480, 2);
		context.setScreen(() -> new pl.kerf.project.gui.NickListScreen(null));
		context.waitTicks(4);
		context.takeScreenshot("04_nicks_small");
		window(context, 1920, 1080, 2);
		context.runOnClient(client -> classicMenu());
		context.setScreen(() -> new pl.kerf.project.gui.NickListScreen(null));
		context.waitTicks(4);
		context.takeScreenshot("04_nicks_classic");
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			Modules.GUI_THEME.menu.set(0);
			Modules.GUI_THEME.sync();
			Modules.NICK_ALARM.enemies.set(was[0]);
			Modules.NICK_ALARM.exceptions.set(was[1]);
			Modules.NICK_ALARM.mode.set(mode[0]);
		});
	}

	/** Nick Alarm: the arrow points at a player around us, also when the camera looks another way than the head. */
	private static void alarmTour(ClientGameTestContext context) {
		expect(Math.abs(pl.kerf.project.hud.NickAlarmHud.angle(0, 5, 0)) < 0.01F, "alarm arrow: ahead");
		expect(Math.abs(pl.kerf.project.hud.NickAlarmHud.angle(-5, 0, 0) - 90) < 0.01F, "alarm arrow: right");
		expect(Math.abs(pl.kerf.project.hud.NickAlarmHud.angle(5, 0, 0) + 90) < 0.01F, "alarm arrow: left");
		expect(Math.abs(pl.kerf.project.hud.NickAlarmHud.angle(5, 0, -90)) < 0.01F, "alarm arrow: ahead after a turn");
		expect(Math.abs(Math.abs(pl.kerf.project.hud.NickAlarmHud.angle(0, -5, 0)) - 180) < 0.01F, "alarm arrow: behind");
		//? if <26.1.2 {
		context.setScreen(() -> null);
		var profile = new com.mojang.authlib.GameProfile(net.minecraft.core.UUIDUtil.createOfflinePlayerUUID("Enemy_"), "Enemy_");
		boolean[] was = new boolean[1];
		var bot = context.computeOnClient(client -> {
			was[0] = Modules.NICK_ALARM.on();
			Modules.NICK_ALARM.setEnabled(true);
			tabList(client).put(profile.id(), new net.minecraft.client.multiplayer.PlayerInfo(profile, false));
			var made = new net.minecraft.client.player.RemotePlayer(client.level, profile);
			made.setId(-7001);
			client.level.addEntity(made);
			return made;
		});
		// Name, turn from the camera and distance in blocks.
		Object[][] places = {{"ahead", 0, 6}, {"right_front", 35, 14}, {"right", 90, 30}, {"behind", 180, 4}, {"left_back", -140, 44}};
		for (Object[] place : places) {
			context.runOnClient(client -> {
				double yaw = Math.toRadians(client.player.getYRot() + (int) place[1]);
				int far = (int) place[2];
				bot.setPos(client.player.getX() - Math.sin(yaw) * far, client.player.getY(), client.player.getZ() + Math.cos(yaw) * far);
				bot.setOldPosAndRot();
			});
			context.waitTicks(12);
			context.takeScreenshot("04_alarm_" + place[0]);
		}

		// Third person from the front: the enemy behind the player's back is ahead of the camera.
		context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(12);
		context.takeScreenshot("04_alarm_front_view");
		context.runOnClient(client -> {
			client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			client.level.removeEntity(bot.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			tabList(client).remove(profile.id());
			Modules.NICK_ALARM.setEnabled(was[0]);
		});
		//?}
	}

	//? if <26.1.2 {
	@SuppressWarnings("unchecked")
	private static java.util.Map<java.util.UUID, net.minecraft.client.multiplayer.PlayerInfo> tabList(net.minecraft.client.Minecraft client) {
		try {
			var field = net.minecraft.client.multiplayer.ClientPacketListener.class.getDeclaredField("playerInfoMap");
			field.setAccessible(true);
			return (java.util.Map<java.util.UUID, net.minecraft.client.multiplayer.PlayerInfo>) field.get(client.getConnection());
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
	//?}

	/** The breaking bar of WAILA, and item counts in a chest after the menu measured the same numbers in its own font (-Pperf with Polydium). */
	private static void digTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		window(context, 1280, 720, 3);
		command.accept("gamemode survival @a");
		command.accept("execute as @a at @s run fill ~-3 ~ ~2 ~3 ~3 ~2 oak_planks");
		context.runOnClient(client -> {
			Modules.JADE.reset();
			Modules.JADE.setEnabled(true);
			Modules.JADE.scale = 1.5F;
			client.player.setYRot(0.0F);
			client.player.setXRot(10.0F);
		});
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyAttack);
		context.waitTicks(25);
		context.takeScreenshot("09_dig_25");
		context.waitTicks(20);
		context.takeScreenshot("09_dig_45");
		context.getInput().releaseKey(options -> options.keyAttack);
		context.waitTicks(4);
		context.takeScreenshot("09_dig_off");
		context.runOnClient(client -> Modules.JADE.setEnabled(false));

		int[] width = new int[2];
		context.runOnClient(client -> width[0] = client.font.width(net.minecraft.network.chat.Component.literal("64"))); // not cached by Polydium
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(5);
		context.runOnClient(client -> width[1] = client.font.width("64"));
		context.setScreen(() -> null);
		context.waitTicks(3);
		context.setScreen(() -> {
			var player = net.minecraft.client.Minecraft.getInstance().player;
			var box = new net.minecraft.world.SimpleContainer(27);
			for (int slot = 0; slot < 27; slot++) {
				box.setItem(slot, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT, slot % 2 == 0 ? 64 : 1 + slot));
			}

			return new net.minecraft.client.gui.screens.inventory.ContainerScreen(
				net.minecraft.world.inventory.ChestMenu.threeRows(0, player.getInventory(), box), player.getInventory(), net.minecraft.network.chat.Component.literal("Chest"));
		});
		context.waitTicks(5);
		context.takeScreenshot("09_chest_counts");
		context.runOnClient(client -> {
			expect(width[1] != width[0], "the menu measures in its own font: " + width[1]);
			expect(client.font.width("64") == width[0], "item count width after the menu: " + client.font.width("64") + ", expected " + width[0]);
		});
		context.setScreen(() -> null);
	}

	/** Moves the real cursor over the slot of the open window that holds this part of the player inventory. */
	private static double[] hover(ClientGameTestContext context, int inventoryIndex) {
		double[] at = new double[2];
		context.runOnClient(client -> {
			//? if <26.2 {
			var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.screen;
			//?} else {
			/*var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.gui.screen();
			*///?}
			var accessor = (pl.kerf.project.mixin.ContainerScreenAccessor) screen;
			for (var slot : screen.getMenu().slots) {
				int index = slot instanceof pl.kerf.project.mixin.SlotWrapperAccessor wrapper ? wrapper.aio$target().getContainerSlot() : slot.getContainerSlot();
				if (slot.container == client.player.getInventory() && index == inventoryIndex) {
					at[0] = (accessor.aio$left() + slot.x + 8) * client.getWindow().getScreenWidth() / (double) client.getWindow().getGuiScaledWidth();
					at[1] = (accessor.aio$top() + slot.y + 8) * client.getWindow().getScreenHeight() / (double) client.getWindow().getGuiScaledHeight();
				}
			}
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(3);
		return at;
	}

	private static void click(ClientGameTestContext context) {
		//? if <26.3 {
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		//?} else {
		/*context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		*///?}
		context.waitTicks(4);
	}

	private static void expectSword(ClientGameTestContext context, boolean there, String what) {
		context.waitTicks(4);
		context.runOnClient(client -> expect(client.player.getInventory().getItem(0).is(net.minecraft.world.item.Items.DIAMOND_SWORD) == there
			&& client.player.containerMenu.getCarried().isEmpty(), "lock: " + what));
	}

	/** Lock Items with real keys and clicks, recolored hearts, food and XP bar, and one party per server. */
	/** Real skins (needs the internet): a player missing in the tab list, and one whose textures came without a signature. */
	private static void realHeads(ClientGameTestContext context) {
		java.util.UUID known = java.util.UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
		var listed = context.computeOnClient(client -> {
			var full = client.services().profileResolver().fetchById(known).orElseThrow();
			var textures = full.properties().get("textures").iterator().next();
			var bare = new com.mojang.authlib.properties.PropertyMap(com.google.common.collect.ImmutableMultimap.of("textures",
				new com.mojang.authlib.properties.Property("textures", textures.value(), "")));
			return new net.minecraft.client.multiplayer.PlayerInfo(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Unsigned", bare), false);
		});
		String[] skins = new String[3];
		for (int i = 0; i < 400; i++) {
			context.runOnClient(client -> {
				skins[0] = pl.kerf.project.gui.SkinFaces.skin(null, known).body().texturePath().toString();
				skins[1] = pl.kerf.project.gui.SkinFaces.skin(listed).body().texturePath().toString();
				skins[2] = listed.getSkin().body().texturePath().toString();
			});
			if (skins[0].contains("skins/") && skins[1].contains("skins/")) {
				break;
			}

			context.waitTick();
		}

		System.out.println("HEADS " + java.util.Arrays.toString(skins));
		expect(skins[0].contains("skins/"), "real skin of a player missing in the tab list: " + skins[0]);
		expect(skins[1].contains("skins/"), "real skin without a signature: " + skins[1]);
		expect(!skins[2].contains("skins/"), "the game itself shows the default skin there: " + skins[2]);
		context.runOnClient(client -> {
			var icon = new net.minecraft.world.waypoints.Waypoint.Icon();
			icon.color = java.util.Optional.of(0xFFAA00);
			client.player.connection.getWaypointManager().trackWaypoint(net.minecraft.world.waypoints.TrackedWaypoint.setAzimuth(
				known, icon, (float) Math.toRadians(client.player.getYRot() - 15.0F)));
		});
		context.waitTicks(10);
		context.takeScreenshot("13_real_head");
		context.runOnClient(client -> client.player.connection.getWaypointManager().untrackWaypoint(net.minecraft.world.waypoints.TrackedWaypoint.empty(known)));
	}

	/** Locator Bar with HUD Caching: the head follows every small turn, in steps smaller than one GUI pixel (3 screen pixels). */
	private static void locatorTour(ClientGameTestContext context) {
		boolean caching = Modules.OPTIMIZATION.hudCaching.on();
		boolean optimization = Modules.OPTIMIZATION.on();
		context.runOnClient(client -> {
			var icon = new net.minecraft.world.waypoints.Waypoint.Icon();
			icon.color = java.util.Optional.of(0x55FF55);
			client.player.setYRot(0.0F);
			client.player.setXRot(-60.0F);
			client.player.connection.getWaypointManager().trackWaypoint(net.minecraft.world.waypoints.TrackedWaypoint.setAzimuth(
				java.util.UUID.nameUUIDFromBytes("aio-test".getBytes()), icon, (float) Math.toRadians(30.0F)));
			Modules.LOCATOR_BAR.setEnabled(true);
			Modules.LOCATOR_BAR.direction.set(true);
			Modules.LOCATOR_BAR.xpBar.set(true);
			Modules.OPTIMIZATION.setEnabled(true);
			Modules.OPTIMIZATION.hudCaching.set(true);
		});
		context.waitTicks(20);
		java.util.List<Integer> places = new java.util.ArrayList<>();
		for (int i = 0; i < 8; i++) {
			context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 0.45F));
			context.waitTicks(2);
			try {
				var image = javax.imageio.ImageIO.read(context.takeScreenshot("13_locator_" + i).toFile());
				int row = image.getHeight() - 29 * 3 - 8;
				int x = 0;
				while (x < image.getWidth() - 1 && (image.getRGB(x, row) & 0xFFFFFF) != 0x55FF55) {
					x++;
				}

				places.add(x);
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
		}

		if (mode != null) {
			realHeads(context);
		}

		System.out.println("LOCATOR " + places);
		for (int i = 1; i < places.size(); i++) {
			int step = places.get(i - 1) - places.get(i);
			expect(step >= 1 && step <= 3, "locator: smooth steps " + places);
		}

		context.runOnClient(client -> {
			Modules.LOCATOR_BAR.xpBar.set(false);
			Modules.LOCATOR_BAR.setEnabled(false);
			Modules.OPTIMIZATION.hudCaching.set(caching);
			Modules.OPTIMIZATION.setEnabled(optimization);
			client.player.setXRot(0.0F);
		});
	}

	private static void lockTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		window(context, 1280, 720, 3);
		locatorTour(context);
		context.runOnClient(client -> Modules.LOCK_ITEMS.setEnabled(true));
		for (String mode : new String[] {"survival", "creative"}) {
			command.accept("gamemode " + mode + " @a");
			command.accept("clear @a");
			command.accept("item replace entity @a hotbar.0 with diamond_sword");
			command.accept("item replace entity @a hotbar.3 with golden_apple 5");
			context.waitTicks(10);
			for (int kind = 0; kind < 2; kind++) {
				int chosen = kind;
				String name = mode + " " + kind + ": ";
				context.runOnClient(client -> {
					Modules.LOCK_ITEMS.mode.set(chosen);
					client.player.getInventory().setSelectedSlot(0);
				});
				context.getInput().pressKey(options -> options.keyInventory);
				context.waitTicks(6);
				if (mode.equals("creative")) {
					context.runOnClient(client -> {
						//? if <26.2 {
						Object screen = client.screen;
						//?} else {
						/*Object screen = client.gui.screen();
						*///?}
						try {
							var select = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
							select.setAccessible(true);
							select.invoke(screen, net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(net.minecraft.world.item.CreativeModeTabs.INVENTORY));
						} catch (ReflectiveOperationException e) {
							throw new AssertionError(e);
						}
					});
					context.waitTicks(3);
				}

				double[] sword = hover(context, 0);
				context.getInput().pressKey(options -> pl.kerf.project.module.LockItems.key);
				context.waitTicks(3);
				context.runOnClient(client -> expect(Modules.LOCK_ITEMS.locked(0, client.player.getInventory().getItem(0)), "lock: " + name + "the key locks"));
				click(context);
				expectSword(context, true, name + "click");
				context.getInput().pressKey(options -> options.keyDrop);
				expectSword(context, true, name + "Q in the window");
				hover(context, 20);
				context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
				expectSword(context, true, name + "number key from another slot");
				try {
					// The frame starts 9 GUI pixels (3 screen pixels each) up and left of the slot center.
					int pixel = javax.imageio.ImageIO.read(context.takeScreenshot("10_lock_" + mode + "_" + kind).toFile()).getRGB((int) sword[0] - 26, (int) sword[1]);
					expect(pixel == Modules.LOCK_ITEMS.color.argb(), "lock: " + name + "no frame on the locked slot, pixel " + Integer.toHexString(pixel));
				} catch (java.io.IOException e) {
					throw new AssertionError(e);
				}

				context.setScreen(() -> null);
				context.waitTicks(3);
				context.getInput().pressKey(options -> options.keyDrop);
				expectSword(context, true, name + "Q in the world");
				context.takeScreenshot("10_lock_world_" + mode + "_" + kind);
				context.runOnClient(client -> client.player.getInventory().setSelectedSlot(3));
				context.getInput().pressKey(options -> options.keyDrop);
				context.waitTicks(4);
				int left = 4 - kind;
				context.runOnClient(client -> expect(client.player.getInventory().getItem(3).getCount() == left, "lock: " + name + "an unlocked item still drops"));
				// Unlock in the hand: the lock key alone, then Q works again.
				context.runOnClient(client -> {
					client.player.getInventory().setSelectedSlot(0);
					client.options.keyAdvancements.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
					net.minecraft.client.KeyMapping.resetMapping();
				});
				context.getInput().pressKey(options -> pl.kerf.project.module.LockItems.key);
				context.waitTicks(3);
				context.runOnClient(client -> expect(!Modules.LOCK_ITEMS.locked(0, client.player.getInventory().getItem(0)), "lock: " + name + "the key unlocks in the hand"));
			}

			context.getInput().pressKey(options -> options.keyDrop);
			expectSword(context, false, mode + ": Q after unlocking");
		}

		context.runOnClient(client -> Modules.LOCK_ITEMS.setEnabled(false));
		hudColorTour(context, command);
		context.runOnClient(AioPvpClientTest::partyPerServer);
		for (Module module : new Module[] {Modules.LOCK_ITEMS, Modules.PARTY}) {
			context.runOnClient(client -> SettingsScreen.select(module));
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(8);
			context.takeScreenshot("12_settings_" + module.id);
			context.setScreen(() -> null);
			context.waitTicks(3);
		}
	}

	private static void hudColorTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		command.accept("gamemode survival @a");
		command.accept("xp set @a 30 levels");
		command.accept("xp set @a 60 points");
		command.accept("damage @p 7");
		command.accept("effect give @a hunger 6 120 true");
		context.waitTicks(160);
		context.runOnClient(client -> {
			// Red meat takes the color, white bone stays, a gray icon takes it whole.
			int[] meat = {0xFFFF0000, 0xFF800000, 0xFFFFFFF0, 0};
			int[] blue = pl.kerf.project.render.HudColors.recolor(meat, meat, 0x3070FF, true);
			expect(blue[0] == 0xFF3070FF && blue[1] == 0xFF183880 && blue[2] == 0xFFFFFFF0 && blue[3] == 0, "recolor: " + java.util.Arrays.stream(blue).mapToObj(Integer::toHexString).toList());
			int[] gray = {0xFFFFFFFF, 0xFF808080};
			expect(pl.kerf.project.render.HudColors.recolor(gray, gray, 0x3070FF, true)[0] == 0xFF3070FF, "recolor: gray icon");
		});
		context.takeScreenshot("11_hud_pack");
		int[][] colors = {{0xFF3070FF, 0xFFB040FF, 0xFFFF4080}, {0xFF28C85A, 0xFFD9822B, 0xFF30C8FF}};
		for (int i = 0; i < colors.length; i++) {
			int[] set = colors[i];
			context.runOnClient(client -> {
				Modules.CUSTOM_HEALTH.setEnabled(true);
				Modules.CUSTOM_HEALTH.color.set(set[0]);
				Modules.CUSTOM_HUNGER.setEnabled(true);
				Modules.CUSTOM_HUNGER.color.set(set[1]);
				Modules.CUSTOM_XP.setEnabled(true);
				Modules.CUSTOM_XP.color.set(set[2]);
			});
			context.waitTicks(3);
			context.takeScreenshot("11_hud_colors_" + i);
		}

		context.runOnClient(client -> {
			Modules.CUSTOM_HEALTH.reset();
			Modules.CUSTOM_HUNGER.reset();
			Modules.CUSTOM_XP.reset();
			Modules.CUSTOM_HEALTH.setEnabled(false);
			Modules.CUSTOM_HUNGER.setEnabled(false);
			Modules.CUSTOM_XP.setEnabled(false);
		});
	}

	/** Two servers, two permanent parties: each comes back on its own server, and with the option off there is one for all. */
	private static void partyPerServer(net.minecraft.client.Minecraft client) {
		var party = Modules.PARTY;
		String me = client.player.getName().getString();
		party.setEnabled(true);
		try {
			var go = party.getClass().getDeclaredMethod("switchServer", String.class);
			var restore = party.getClass().getDeclaredMethod("restore", net.minecraft.client.Minecraft.class);
			var pending = party.getClass().getDeclaredField("pendingJoin");
			var rejoin = party.getClass().getDeclaredField("rejoinNames");
			var room = party.getClass().getDeclaredField("room");
			room.setAccessible(true);
			go.setAccessible(true);
			restore.setAccessible(true);
			pending.setAccessible(true);
			rejoin.setAccessible(true);
			java.util.function.BiConsumer<String, String> join = (leader, options) -> {
				try {
					((java.util.Set<String>) pending.get(party)).add(leader);
				} catch (IllegalAccessException e) {
					throw new AssertionError(e);
				}

				party.receive(client, "[aio]state 0 " + leader + ":L " + me + ":M" + options, leader);
				expect(party.roles().containsKey(leader), "party: joined " + leader);
			};
			java.util.function.Consumer<String> server = key -> {
				try {
					go.invoke(party, key);
					restore.invoke(party, client);
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}
			};
			server.accept("one.example");
			join.accept("Alice", " +perm:1 +room:" + "a1".repeat(16));
			server.accept("two.example");
			expect(!party.inParty(), "party: the second server starts without one");
			join.accept("Carl", " +perm:1");
			server.accept("one.example");
			expect(party.roles().containsKey("Alice") && !party.roles().containsKey("Carl"), "party: back on the first server " + party.roles());
			expect("a1".repeat(16).equals(room.get(party)), "party: back in its relay room");
			server.accept("two.example");
			expect(party.roles().containsKey("Carl") && !party.roles().containsKey("Alice"), "party: back on the second server " + party.roles());
			server.accept("three.example");
			join.accept("Dave", "");
			server.accept("two.example");
			expect(party.roles().containsKey("Carl") && ((java.util.Set<String>) rejoin.get(party)).isEmpty(), "party: a temporary one waits on its server");
			server.accept("three.example");
			expect(!party.inParty() && ((java.util.Set<String>) rejoin.get(party)).contains("Dave"), "party: a temporary one is asked for again");
			server.accept("two.example");
			server.accept("");
			expect(party.roles().containsKey("Carl"), "party: switching the option off keeps the current party");
			// Closing the game must not take you out of a permanent party: the relay hears it once per connection, for a temporary one never.
			var relayField = party.getClass().getDeclaredField("relay");
			relayField.setAccessible(true);
			Object relay = relayField.get(party);
			var tick = party.getClass().getDeclaredMethod("relayTick", net.minecraft.client.Minecraft.class, long.class);
			tick.setAccessible(true);
			var permanent = party.getClass().getDeclaredField("permanent");
			permanent.setAccessible(true);
			List<String> sent = new java.util.ArrayList<>();
			var socket = (java.net.http.WebSocket) java.lang.reflect.Proxy.newProxyInstance(AioPvpClientTest.class.getClassLoader(), new Class<?>[] {java.net.http.WebSocket.class}, (proxy, method, args) -> {
				if (method.getName().equals("sendText")) {
					sent.add(args[0].toString());
				}

				return method.getName().equals("equals") ? (Object) (proxy == args[0]) : method.getReturnType() == java.util.concurrent.CompletableFuture.class ? java.util.concurrent.CompletableFuture.completedFuture(proxy) : null;
			});
			field(relay, "socket", socket);
			field(relay, "open", true);
			permanent.set(party, false);
			tick.invoke(party, client, 0L);
			expect(sent.isEmpty(), "party: a temporary one is left when the game closes " + sent);
			permanent.set(party, true);
			tick.invoke(party, client, 0L);
			tick.invoke(party, client, 0L);
			expect(sent.equals(List.of("{\"t\":\"away\"}")), "party: a permanent one stays when the game closes " + sent);
			var socketField = relay.getClass().getDeclaredField("socket");
			socketField.setAccessible(true);
			socketField.set(relay, null);
			field(relay, "open", false);
			party.leave();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		} finally {
			party.setEnabled(false);
		}
	}

	private static void menuTour(ClientGameTestContext context) {
		context.runOnClient(client -> {
			Modules.ALL.forEach(Module::reset);
			// This tour clicks the side list; gridTour checks the grid, which is the default.
			Modules.GUI_THEME.moduleList.set(0);
			for (Module module : new Module[] {Modules.ARMOR_HUD, Modules.ZOOM, Modules.FPS}) {
				if (!Modules.GUI_THEME.isFavorite(module)) {
					Modules.GUI_THEME.toggleFavorite(module);
				}
			}

			SettingsScreen.select(Modules.ARMOR_HUD);
		});
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			window(context, 1920, 1080, 2);
			if ("dig".equals(mode)) {
				digTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("lock".equals(mode)) {
				lockTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("particles".equals(mode)) {
				particleTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("alarm".equals(mode)) {
				nickListTour(context);
				alarmTour(context);
				scaleTour(context);
				chipTour(context);
				return;
			}

			if ("crosshair".equals(mode)) {
				crosshairTour(context, singleplayer.getServer()::runCommand);
				blendingTour(context);
				return;
			}

			if ("setup".equals(mode)) {
				mediaTour(context);
				zoomWheel(context);
				setupTour(context);
				return;
			}

			if ("party".equals(mode)) {
				presenceTour(context);
				context.runOnClient(AioPvpClientTest::partyPerServer);
				context.runOnClient(client -> Modules.PARTY.setEnabled(true));
				context.runOnClient(client -> configSurvives());
				typingTour(context, "tool_friends", "friendField", "friendName");
				typingTour(context, "tool_party", "inviteField", "inviteName");
				inviteTour(context);
				askTour(context);
				heartsTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("look".equals(mode)) {
				lookTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("hearts".equals(mode)) {
				heartsTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("blur".equals(mode)) {
				blurTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("grid".equals(mode)) {
				gridTour(context);
				heartsTour(context, singleplayer.getServer()::runCommand);
				return;
			}

			if ("classic".equals(mode)) {
				classicTour(context);
				return;
			}

			if ("rules".equals(mode)) {
				serverTour(context);
				return;
			}

			if ("packs".equals(mode)) {
				packTour(context);
				return;
			}

			if ("screens".equals(mode)) {
				screenTour(context);
				context.setScreen(() -> null);
				return;
			}

			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(10);
			context.takeScreenshot("02_menu");
			for (int palette = 1; palette < 4; palette++) {
				int chosen = palette;
				context.runOnClient(client -> Modules.GUI_THEME.palette.set(chosen));
				context.waitTicks(3);
				context.takeScreenshot("02_palette_" + palette);
			}

			context.runOnClient(client -> Modules.GUI_THEME.palette.set(0));
			for (int icons = 0; icons < 3; icons++) {
				int chosen = icons;
				context.runOnClient(client -> Modules.GUI_THEME.icons.set(chosen));
				context.waitTicks(3);
				context.takeScreenshot("02_icons_" + icons);
			}

			context.runOnClient(client -> Modules.GUI_THEME.icons.set(1));
			for (int section = 0; section < 3; section++) {
				int chosen = section;
				context.runOnClient(client -> kerfMenu(client).sectionForTest(chosen));
				context.waitTicks(10);
				context.takeScreenshot("02_settings_" + section);
			}

			menuClicks(context);
			menuTools(context);
			gridTour(context);
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(3);
			for (String tool : new String[] {"tool_party", "tool_friends", "tool_waypoints", "tool_profiles", "tool_packs", "tool_gallery"}) {
				context.runOnClient(client -> kerfMenu(client).openTool(tool));
				context.waitTicks(15);
				context.takeScreenshot("02_" + tool);
			}

			// Previews on a screenshot of this world, with a bot where a player is needed.
			context.setScreen(() -> null);
			for (String command : new String[] {"fill -9 -60 14 9 -56 14 spruce_log", "fill -8 -59 14 8 -57 14 stone_bricks", "setblock -3 -60 10 lantern", "setblock 4 -60 9 hay_block", "setblock 5 -60 9 barrel", "fill -14 -60 6 -14 -55 6 oak_log", "fill -16 -55 4 -12 -53 8 oak_leaves", "tp @p 0.5 -60 0.5 0 4"}) {
				singleplayer.getServer().runCommand(command);
			}

			context.waitTicks(20);
			for (Module module : new Module[] {Modules.HIT_COLOR, Modules.HITBOXES, Modules.CROSSHAIR, Modules.BLOCK_OUTLINE, Modules.HEALTH, Modules.DAMAGE_CALC, Modules.NAMETAGS, Modules.ARMOR_HUD}) {
				context.runOnClient(client -> SettingsScreen.select(module));
				context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
				context.waitTicks(8);
				context.runOnClient(client -> expect(pl.kerf.project.gui.WorldShot.readyForTest(), "preview: no picture of the game"));
				context.takeScreenshot("02_preview_" + module.id);
			}

			// Fight Report as its own window and as a page of the menu.
			context.runOnClient(client -> {
				String[] names = {"Rywal_", "Steve_PvP", "Kerfuss_"};
				for (int i = 0; i < names.length; i++) {
					pl.kerf.project.module.FightTracker.addToHistory(new pl.kerf.project.module.FightTracker.Report(names[i], pl.kerf.project.module.FightTracker.Outcome.values()[(i + 2) % 3],
						20 * (12 + 35 * i), 15, 12 - 3 * i, 5 + 2 * i, 31.0F, 5, 2.74, i, 37, i == 0 ? null : client.player.getSkin(), 4, 3, 6, 1));
				}
			});
			for (int size = 0; size < 2; size++) {
				if (size == 1) {
					window(context, 854, 480, 2);
				}

				context.setScreen(() -> pl.kerf.project.gui.FightPage.open(null));
				context.waitTicks(30);
				context.takeScreenshot(size == 0 ? "02_fight" : "02_small_fight");
			}

			window(context, 1920, 1080, 2);
			context.runOnClient(client -> Modules.GUI_THEME.palette.set(2));
			context.setScreen(() -> pl.kerf.project.gui.FightPage.open(null));
			context.waitTicks(30);
			context.takeScreenshot("02_fight_cream");
			context.runOnClient(client -> {
				Modules.GUI_THEME.palette.set(0);
				SettingsScreen.select(Modules.FIGHT_REPORT);
			});
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(4);
			context.runOnClient(client -> kerfMenu(client).fightForTest());
			context.waitTicks(30);
			context.takeScreenshot("02_fight_menu");
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			context.waitTicks(3);
			context.runOnClient(client -> expect(kerfMenu(client) != null, "Esc on the Fight Report goes back to the menu"));
			context.setScreen(() -> null);
			// Hearts over a mob, an invisible mob and an invisible player; the options are off by default.
			for (String command : new String[] {"summon cow -2.5 -60 7 {NoAI:1b,Rotation:[180f,0f]}", "summon zombie 0.5 -60 7 {NoAI:1b,Silent:1b,Rotation:[180f,0f],Health:7f}", "summon mannequin 3.5 -60 7",
				"effect give @e[type=zombie] invisibility infinite", "effect give @e[type=mannequin] invisibility infinite", "item replace entity @e[type=zombie] armor.chest with diamond_chestplate", "item replace entity @e[type=mannequin] armor.head with diamond_helmet", "gamemode creative @p"}) {
				singleplayer.getServer().runCommand(command);
			}

			context.waitTicks(20);
			context.runOnClient(client -> {
				var health = Modules.HEALTH;
				health.setEnabled(true);
				int[] shown = new int[3];
				for (int step = 0; step < 3; step++) {
					health.mobs.set(step == 1);
					health.invisible.set(step == 2);
					for (var entity : client.level.entitiesForRendering()) {
						if (entity instanceof net.minecraft.world.entity.LivingEntity living && pl.kerf.project.render.HealthLabel.extra(living, false) != null) {
							shown[step]++;
						}
					}
				}

				expect(shown[0] == 0 && shown[1] == 1 && shown[2] == 2, "hearts of mobs and invisible: " + java.util.Arrays.toString(shown));
				health.mobs.set(true);
				health.style.set(0);
			});
			context.waitTicks(4);
			context.takeScreenshot("02_hearts_extra");
			context.runOnClient(client -> Modules.HEALTH.reset());
			singleplayer.getServer().runCommand("kill @e[type=!player]");
			heartsTour(context, singleplayer.getServer()::runCommand);
			singleplayer.getServer().runCommand("setblock 0 -59 3 furnace[facing=north]");
			singleplayer.getServer().runCommand("item replace block 0 -59 3 container.0 with porkchop 5");
			singleplayer.getServer().runCommand("item replace block 0 -59 3 container.1 with coal 3");
			context.runOnClient(client -> {
				Modules.JADE.setEnabled(true);
				Modules.JADE.scale = 1.5F;
			});
			for (int look = 0; look < 4; look++) {
				int chosen = look;
				context.runOnClient(client -> {
					Modules.GUI_THEME.menu.set(chosen == 3 ? 1 : 0);
					Modules.GUI_THEME.palette.set(chosen < 3 ? chosen : 0);
				});
				context.waitTicks(look == 0 ? 60 : 5);
				context.takeScreenshot("02_waila_" + look);
				context.runOnClient(client -> expect(chosen == 3 == pl.kerf.project.gui.FightPage.open(null) instanceof pl.kerf.project.gui.FightReportScreen, "Fight Report follows the menu look"));
			}

			context.runOnClient(client -> {
				Modules.GUI_THEME.menu.set(0);
				Modules.GUI_THEME.palette.set(0);
				Modules.JADE.reset();
			});
			// A color of the player's own and a see-through menu; the same potions of a brewing stand share a line.
			String potion = "count:1,components:{\"minecraft:potion_contents\":{potion:\"minecraft:";
			singleplayer.getServer().runCommand("setblock 0 -59 3 brewing_stand{Fuel:9b,Items:[{Slot:0b,id:\"minecraft:potion\"," + potion + "swiftness\"}}},{Slot:1b,id:\"minecraft:potion\"," + potion + "healing\"}}},{Slot:2b,id:\"minecraft:potion\"," + potion + "swiftness\"}}}]}");
			context.runOnClient(client -> {
				Modules.JADE.setEnabled(true);
				Modules.JADE.scale = 1.5F;
				Modules.GUI_THEME.customAccent.set(true);
				Modules.GUI_THEME.accent.set(0xFFFF4FA3);
			});
			context.waitTicks(30);
			context.takeScreenshot("02_waila_own_color");
			context.runOnClient(client -> Modules.GUI_THEME.slabOpacity.set(60.0));
			context.setScreen(() -> pl.kerf.project.gui.FightPage.open(null));
			context.waitTicks(30);
			context.takeScreenshot("02_fight_opacity");
			context.setScreen(() -> null);
			context.runOnClient(client -> {
				Modules.GUI_THEME.slabOpacity.reset();
				Modules.GUI_THEME.customAccent.reset();
				Modules.GUI_THEME.accent.reset();
				Modules.JADE.reset();
			});
			singleplayer.getServer().runCommand("setblock 0 -59 3 air");
			context.runOnClient(client -> SettingsScreen.select(Modules.HIT_COLOR));
			context.setScreen(() -> new pl.kerf.project.gui.ColorScreen(pl.kerf.project.gui.PanelScreen.open(null), Modules.HIT_COLOR.color, Modules.HIT_COLOR));
			context.waitTicks(8);
			context.takeScreenshot("02_preview_color");
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			window(context, 854, 480, 2);
			context.waitTicks(5);
			context.takeScreenshot("02_small");
			window(context, 1920, 1080, 2);
			menuHudEditor(context);
			screenTour(context);
			nickListTour(context);
			alarmTour(context);
			scaleTour(context);
			chipTour(context);
			context.setScreen(() -> null);
			particleTour(context, singleplayer.getServer()::runCommand);
		}

		// Without a world the previews stand on the panorama of the title screen.
		context.runOnClient(client -> SettingsScreen.select(Modules.CROSSHAIR));
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(10);
		context.takeScreenshot("02_preview_title");
		context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
	}

	/** Przycisk przywracania i menu pod prawym przyciskiem na stronie modułu (reset, kopiuj, wklej). */
	private static void settingRowTools(ClientGameTestContext context) {
		pl.kerf.project.config.Setting.Num[] found = new pl.kerf.project.config.Setting.Num[2];
		pl.kerf.project.module.Module[] owner = new pl.kerf.project.module.Module[1];
		context.runOnClient(client -> {
			for (pl.kerf.project.module.Module module : Modules.ALL) {
				if (module == Modules.GUI_THEME || module == Modules.COMMAND_KEYS) {
					continue;
				}

				int n = 0;
				for (var setting : module.settings) {
					if (setting instanceof pl.kerf.project.config.Setting.Num num && !num.hidden && n < 2) {
						found[n++] = num;
					}
				}

				if (n == 2) {
					owner[0] = module;
					break;
				}
			}

			expect(owner[0] != null, "settings: no module with two number settings");
			found[0].reset();
			found[1].reset();
			found[0].set(found[0].min + (found[0].max - found[0].min) / 3.0);
			expect(!found[0].isDefault() && found[1].isDefault(), "settings: isDefault after change");
			SettingsScreen.select(owner[0]);
		});
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(3);
		context.runOnClient(client -> {
			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			menu.scrollToSettingForTest(found[0]);
		});
		context.waitTicks(3);
		context.takeScreenshot("01k_setting_reset_button");
		context.runOnClient(client -> {
			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			expect(menu.settingMenuForTest(found[0]), "settings: row for the changed setting not found");
		});
		context.waitTicks(4);
		context.takeScreenshot("01k_setting_context_menu");
		context.runOnClient(client -> {
			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			double changed = found[0].get();
			menu.settingMenuClickForTest(1);
			menu.settingMenuForTest(found[1]);
			menu.settingMenuClickForTest(2);
			expect(!found[1].isDefault() || found[1].write().equals(found[0].write()), "settings: paste copied value " + changed + ", got " + found[1].get());
			menu.settingMenuForTest(found[0]);
			menu.settingMenuClickForTest(0);
			expect(found[0].isDefault(), "settings: reset from the context menu");
			found[1].reset();

			// Cofnij / ponów: zmiana zapisana jako krok, Ctrl+Z wraca do poprzedniej wartości, Ctrl+Y przywraca nową.
			menu.historyForTest(0);
			double before = found[0].get();
			found[0].set(found[0].max);
			double after = found[0].get();
			expect(after != before, "settings: history test needs a different value");
			menu.historyForTest(0);
			menu.historyForTest(1);
			expect(found[0].get() == before, "settings: undo gave " + found[0].get() + ", expected " + before);
			menu.historyForTest(2);
			expect(found[0].get() == after, "settings: redo gave " + found[0].get() + ", expected " + after);
			menu.historyForTest(1);
			expect(found[0].get() == before, "settings: second undo gave " + found[0].get());
			found[0].reset();
		});
		context.setScreen(() -> null);
		context.runOnClient(client -> SettingsScreen.select(null));
	}

	/** Kontrola pól (koordynaty, hex), Enter w oknie wyboru, kaskada wierszy i płynny hover. */
	private static void guiPolishChecks() {
		check(pl.kerf.project.gui.WaypointScreen.coordError("X", "120") == null && pl.kerf.project.gui.WaypointScreen.coordError("Y", "-64") == null, "coordError: good values");
		check(pl.kerf.project.gui.WaypointScreen.coordError("X", "") != null && pl.kerf.project.gui.WaypointScreen.coordError("Z", "-") != null, "coordError: empty or minus alone");
		check(pl.kerf.project.gui.WaypointScreen.coordError("X", "99999999") != null && pl.kerf.project.gui.WaypointScreen.coordError("X", "29999984") == null, "coordError: world border");
		check(pl.kerf.project.gui.ColorPicker.hexError("#3060ff", false) == null && pl.kerf.project.gui.ColorPicker.hexError("3060FF", false) == null, "hexError: good RGB");
		check(pl.kerf.project.gui.ColorPicker.hexError("#80306", false) != null && pl.kerf.project.gui.ColorPicker.hexError("#zz0000", false) != null, "hexError: short or non-hex");
		check(pl.kerf.project.gui.ColorPicker.hexError("#803060FF", true) == null && pl.kerf.project.gui.ColorPicker.hexError("#803060FF", false) != null, "hexError: alpha only when allowed");

		var plain = new pl.kerf.project.gui.ChoiceScreen.Choice("Zachowaj", () -> { }, false);
		var primary = new pl.kerf.project.gui.ChoiceScreen.Choice("Usuń", () -> { }, true);
		check(new pl.kerf.project.gui.ChoiceScreen(null, "t", "m", java.util.List.of(plain, primary)).enterChoice() == primary, "ChoiceScreen: Enter picks the primary choice");
		check(new pl.kerf.project.gui.ChoiceScreen(null, "t", "m", java.util.List.of(plain)).enterChoice() == plain, "ChoiceScreen: Enter picks the only choice");
		check(new pl.kerf.project.gui.ChoiceScreen(null, "t", "m", java.util.List.of(plain, plain)).enterChoice() == null, "ChoiceScreen: Enter does nothing without a primary choice");

		boolean was = pl.kerf.libs.gui.Intro.enabled;
		pl.kerf.libs.gui.Intro.enabled = true;
		var entrance = new pl.kerf.libs.gui.Entrance(30, 200, 10);
		long t0 = System.nanoTime();
		check(entrance.at(0, t0 - 1_000_000_000L) == 0.0F || entrance.at(0, t0) < 0.2F, "Entrance: row 0 starts hidden");
		check(entrance.at(3, t0 + 150_000_000L) < entrance.at(0, t0 + 150_000_000L), "Entrance: later rows lag behind");
		check(entrance.at(50, t0 + 2_000_000_000L) == 1.0F, "Entrance: rows past the cascade limit settle too");
		pl.kerf.libs.gui.Intro.enabled = false;
		check(entrance.at(5, t0) == 1.0F && entrance.offset(5, 10) == 0, "Entrance: off when Intro is disabled");
		pl.kerf.libs.gui.Intro.enabled = was;

		var hovers = new pl.kerf.libs.gui.Hovers<String>(18.0F);
		check(hovers.get("a", false) == 0.0F, "Hovers: untouched key is 0");
		float first = hovers.get("a", true);
		check(first >= 0.0F && first <= 1.0F, "Hovers: value in 0..1");
	}

	/** Rzeczy dodane na wzór owo-ui: wagi wypełnień, wyrównanie, Grid, Wrap, Panel, krzywe i animacje w czasie. */
	private static void newLibChecks(java.util.Random rnd) {
		var fill = pl.kerf.libs.gui.Flow.FILL;
		var weighted = pl.kerf.libs.gui.Flow.row(0, 0, 300, 10, 0, new int[] {fill, fill}, new int[2], new int[] {1, 2});
		check(weighted[0].w() == 100 && weighted[1].w() == 200, "Flow weights 1:2 gave " + weighted[0].w() + "/" + weighted[1].w());
		var even = pl.kerf.libs.gui.Flow.row(0, 0, 101, 10, 0, fill, fill);
		check(even[0].w() == 50 && even[1].w() == 51, "Flow equal fill remainder goes to the last one");

		var a = pl.kerf.libs.gui.Leaf.spacer().w(20).h(10);
		pl.kerf.libs.gui.Stack.row(0, a).justify(pl.kerf.libs.gui.Align.END).align(pl.kerf.libs.gui.Align.CENTER).layout(0, 0, 100, 20);
		check(a.box().x() == 80 && a.box().y() == 5, "Stack justify END / align CENTER gave " + a.box());
		var b = pl.kerf.libs.gui.Leaf.spacer().w(20).h(10);
		pl.kerf.libs.gui.Stack.row(0, b).justify(pl.kerf.libs.gui.Align.CENTER).layout(0, 0, 100, 20);
		check(b.box().x() == 40 && b.box().y() == 0, "Stack justify CENTER gave " + b.box());
		var c = pl.kerf.libs.gui.Leaf.spacer().h(10);
		var d = pl.kerf.libs.gui.Leaf.spacer().h(10).grow(3);
		pl.kerf.libs.gui.Stack.row(0, c, d).justify(pl.kerf.libs.gui.Align.END).layout(0, 0, 100, 10);
		check(c.box().x() == 0 && c.box().w() == 25 && d.box().w() == 75, "Stack grow 1:3 with justify (fills take everything) gave " + c.box() + " " + d.box());

		var cells = new pl.kerf.libs.gui.Node[7];
		for (int k = 0; k < cells.length; k++) {
			cells[k] = pl.kerf.libs.gui.Leaf.spacer().h(12);
		}

		var grid = pl.kerf.libs.gui.Grid.of(3, 5, cells);
		check(grid.heightFor(100) == 3 * 12 + 2 * 5, "Grid height " + grid.heightFor(100));
		grid.layout(0, 0, 100, 100);
		check(cells[4].box().x() == 35 && cells[4].box().y() == 17 && cells[4].box().w() == 30, "Grid cell 4 at " + cells[4].box());

		var chips = new pl.kerf.libs.gui.Node[5];
		for (int k = 0; k < chips.length; k++) {
			chips[k] = pl.kerf.libs.gui.Leaf.spacer().w(30).h(10);
		}

		var wrap = pl.kerf.libs.gui.Wrap.of(5, chips);
		check(wrap.heightFor(100) == 25, "Wrap height " + wrap.heightFor(100));
		wrap.layout(0, 0, 100, 25);
		check(chips[2].box().x() == 70 && chips[2].box().y() == 0 && chips[3].box().x() == 0 && chips[3].box().y() == 15, "Wrap lines " + chips[2].box() + " " + chips[3].box());
		var centered = pl.kerf.libs.gui.Wrap.of(5, chips).justify(pl.kerf.libs.gui.Align.CENTER);
		centered.layout(0, 0, 100, 25);
		check(chips[3].box().x() == 17, "Wrap CENTER last line " + chips[3].box());

		var inner = pl.kerf.libs.gui.Leaf.spacer().h(10);
		var panel = pl.kerf.libs.gui.Panel.of(pl.kerf.libs.gui.Surface.NONE, inner).padding(pl.kerf.libs.gui.Insets.all(6));
		check(panel.heightFor(80) == 22, "Panel height " + panel.heightFor(80));
		panel.layout(10, 10, 80, 22);
		check(inner.box().x() == 16 && inner.box().y() == 16 && inner.box().w() == 68 && inner.box().h() == 10, "Panel child " + inner.box());

		// Losowe drzewa z nowymi kontenerami: nigdy ujemne pudełka, Wrap nie wychodzi poza szerokość.
		for (int i = 0; i < 500; i++) {
			var kids = new pl.kerf.libs.gui.Node[1 + rnd.nextInt(9)];
			for (int k = 0; k < kids.length; k++) {
				kids[k] = pl.kerf.libs.gui.Leaf.spacer().w(rnd.nextInt(3) == 0 ? pl.kerf.libs.gui.Node.FILL : rnd.nextInt(80)).h(rnd.nextInt(30)).grow(1 + rnd.nextInt(3));
			}

			int w = rnd.nextInt(200) - 10;
			pl.kerf.libs.gui.Node tree = switch (i % 3) {
				case 0 -> pl.kerf.libs.gui.Grid.of(1 + rnd.nextInt(4), rnd.nextInt(6), kids);
				case 1 -> pl.kerf.libs.gui.Wrap.of(rnd.nextInt(6), kids).justify(pl.kerf.libs.gui.Align.values()[rnd.nextInt(3)]);
				default -> pl.kerf.libs.gui.Stack.row(rnd.nextInt(6), kids).justify(pl.kerf.libs.gui.Align.values()[rnd.nextInt(3)]).align(pl.kerf.libs.gui.Align.values()[rnd.nextInt(3)]);
			};
			tree.layout(0, 0, w, rnd.nextInt(120) - 10);
			for (var kid : kids) {
				check(kid.box().w() >= 0 && kid.box().h() >= 0, "negative box " + kid.box() + " in " + tree.describe());
				check(i % 3 != 1 || w <= 0 || kid.box().x() + kid.box().w() <= w, "Wrap child outside width " + w + ": " + kid.box());
			}
		}

		pl.kerf.libs.gui.Easing[] curves = {pl.kerf.libs.gui.Easing.LINEAR, pl.kerf.libs.gui.Easing.SINE, pl.kerf.libs.gui.Easing.OUT_QUAD,
			pl.kerf.libs.gui.Easing.OUT_CUBIC, pl.kerf.libs.gui.Easing.OUT_QUART, pl.kerf.libs.gui.Easing.OUT_EXPO, pl.kerf.libs.gui.Easing.IN_OUT_CUBIC,
			pl.kerf.libs.gui.Easing.OUT_BACK, pl.kerf.libs.gui.Easing.OUT_BOUNCE};
		for (var curve : curves) {
			check(Math.abs(curve.at(0.0F)) < 1.0E-4F && Math.abs(curve.at(1.0F) - 1.0F) < 1.0E-4F && Math.abs(curve.at(5.0F) - 1.0F) < 1.0E-4F, "Easing endpoints");
		}

		var anim = pl.kerf.libs.gui.Animation.of(100, pl.kerf.libs.gui.Easing.LINEAR).forwards();
		long t0 = 1_000_000_000L;
		check(anim.value(t0) == 0.0F, "Animation starts at 0");
		check(Math.abs(anim.value(t0 + 50_000_000L) - 0.5F) < 1.0E-3F, "Animation halfway after 50 ms");
		anim.backwards();
		check(Math.abs(anim.value(t0 + 75_000_000L) - 0.25F) < 1.0E-3F, "Animation reverses from where it is");
		check(anim.value(t0 + 10_000_000_000L) == 0.0F && !anim.running(), "Animation long pause clamps and ends at 0");
		var menuFont = net.minecraft.client.Minecraft.getInstance().font;
		var entries = java.util.List.of(pl.kerf.libs.gui.ContextMenu.Entry.of("A", () -> { }), pl.kerf.libs.gui.ContextMenu.Entry.of("B", () -> { }),
			new pl.kerf.libs.gui.ContextMenu.Entry("C", () -> { }, false));
		var corner = pl.kerf.libs.gui.ContextMenu.open(menuFont, 300, 200, 320, 240, entries);
		var cb = corner.box();
		check(cb.x() + cb.w() <= 320 && cb.y() + cb.h() <= 240 && cb.x() >= 0 && cb.y() >= 0, "ContextMenu outside the screen " + cb);
		check(corner.entryAt(cb.x() + 5, cb.y() + 3 + pl.kerf.libs.gui.ContextMenu.ROW_H + 1) == 1 && corner.entryAt(cb.x() - 1, cb.y() + 5) == -1, "ContextMenu entryAt");
		var free = pl.kerf.libs.gui.ContextMenu.open(menuFont, 10, 10, 320, 240, entries);
		check(free.box().x() == 10 && free.box().y() == 10, "ContextMenu opens at the cursor");
		check(pl.kerf.libs.gui.Intro.scale(0.0F) == 0.94F && pl.kerf.libs.gui.Intro.scale(1.0F) == 1.0F, "Intro scale range");
	}

	/** Kolor, jaki mixin daje tarczy w lewej ręce gracza w pierwszej osobie (ta sama metoda, którą woła renderer ręki). */
	private static int ownShieldTint(net.minecraft.client.Minecraft client) {
		var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
		client.getItemModelResolver().updateForTopItem(state, client.player.getOffhandItem(), net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND, client.level, client.player, 0);
		return ((pl.kerf.project.render.ItemTintExt) state).aio$tint();
	}

	/** Tekst wiersza z ikonami (obiektami) zamienionymi na "o". */
	private static String labelShape(net.minecraft.network.chat.Component component) {
		StringBuilder out = new StringBuilder();
		if (component.getContents() instanceof net.minecraft.network.chat.contents.ObjectContents) {
			out.append('o');
		} else if (component.getContents() instanceof net.minecraft.network.chat.contents.PlainTextContents plain) {
			out.append(plain.text());
		}

		for (net.minecraft.network.chat.Component sibling : component.getSiblings()) {
			out.append(labelShape(sibling));
		}

		return out.toString();
	}

	/** Miecz Sharpness V z ręki huska do testu Item Trackera (pusty, gdy go nie ma). */
	private static net.minecraft.world.item.ItemStack living5(net.minecraft.client.Minecraft client) {
		for (var entity : client.level.entitiesForRendering()) {
			if (entity instanceof net.minecraft.world.entity.LivingEntity living && pl.kerf.project.module.ItemTracker.level(living.getMainHandItem(), "minecraft:sharpness") == 5) {
				return living.getMainHandItem();
			}
		}

		return net.minecraft.world.item.ItemStack.EMPTY;
	}

	private static void expect(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	/** Podmienia listę znajomych (bez serwera): zaproszenia do party przechodzą tylko od znajomych. */
	/** Pages of Party by number; 3 = Friends, which is a page of its own. */
	private static void partyPage(net.minecraft.client.Minecraft client, int index) {
		if (index == 3) {
			kerfMenu(client).openTool("tool_friends");
		} else {
			pl.kerf.project.gui.PartyScreen.tabForTest(kerfMenu(client), index);
		}
	}

	private static void aliceWrites(ClientGameTestContext context) {
		String alice = java.util.UUID.nameUUIDFromBytes("Alice".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
		context.runOnClient(client -> {
			var friends = Modules.PARTY.friends();
			try {
				var parse = friends.getClass().getDeclaredMethod("parse", String.class);
				parse.setAccessible(true);
				for (int i = 0; i < 3; i++) {
					parse.invoke(friends, "{\"t\":\"msg\",\"u\":\"" + alice + "\",\"n\":\"Alice\",\"m\":\"hi\"}");
				}
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static SettingsScreen classic(net.minecraft.client.Minecraft client) {
		//? if <26.2 {
		return (SettingsScreen) client.screen;
		//?} else {
		/*return (SettingsScreen) client.gui.screen();
		*///?}
	}

	/** The grid view of the new menu: tiles in the whole window, a click opens the page in their place, the arrow and Esc go back. */
	private static void gridTour(ClientGameTestContext context) {
		context.runOnClient(client -> {
			Modules.GUI_THEME.moduleList.reset();
			SettingsScreen.select(null);
		});
		int number = 0;
		for (int[] size : new int[][] {{1920, 1080}, {854, 480}}) {
			window(context, size[0], size[1], 2);
			String name = "02_grid_" + number++;
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(12);
			context.runOnClient(client -> expect(kerfMenu(client).tilesForTest() && kerfMenu(client).rowsForTest() > 90, "grid: the menu opens on all the tiles"));
			context.takeScreenshot(name + "_all");
			menuClick(context, "nav:cat_combat", 0);
			context.waitTicks(8);
			context.takeScreenshot(name + "_combat");
			boolean on = context.computeOnClient(client -> Modules.HIT_COLOR.on());
			menuClick(context, "toggle:hit_color", 0);
			context.runOnClient(client -> expect(Modules.HIT_COLOR.on() != on && kerfMenu(client).tilesForTest(), "grid: the switch of a tile"));
			menuClick(context, "toggle:hit_color", 0);
			menuClick(context, "row:hit_color", 0);
			context.waitTicks(10);
			context.runOnClient(client -> expect(!kerfMenu(client).tilesForTest() && kerfMenu(client).shownForTest() == Modules.HIT_COLOR, "grid: a tile opens its page"));
			context.takeScreenshot(name + "_page");
			menuClick(context, "tiles", 0);
			context.runOnClient(client -> {
				expect(kerfMenu(client).tilesForTest(), "grid: the arrow goes back to the tiles");
				kerfMenu(client).openPageForTest(parent -> new ColorScreen(parent, Modules.HIT_COLOR.color, Modules.HIT_COLOR));
			});
			context.waitTicks(5);
			context.takeScreenshot(name + "_color");
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			context.waitTicks(3);
			context.runOnClient(client -> expect(!kerfMenu(client).tilesForTest(), "grid: Esc in the picker goes to the page"));
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			context.waitTicks(3);
			context.runOnClient(client -> {
				expect(kerfMenu(client) != null && kerfMenu(client).tilesForTest(), "grid: Esc on a page goes to the tiles");
				kerfMenu(client).openTool("tool_friends");
			});
			context.waitTicks(5);
			context.takeScreenshot(name + "_friends");
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			context.waitTicks(3);
			context.runOnClient(client -> {
				expect(kerfMenu(client).tilesForTest(), "grid: Friends closes to the tiles");
				kerfMenu(client).searchForTest("wa");
			});
			context.waitTicks(3);
			context.takeScreenshot(name + "_search");
			context.runOnClient(client -> {
				kerfMenu(client).searchForTest("");
				kerfMenu(client).sectionForTest(0);
			});
			context.waitTicks(5);
			context.takeScreenshot(name + "_settings");
			menuClick(context, "nav:cat_all", 0);
			context.runOnClient(client -> expect(kerfMenu(client).tilesForTest() && kerfMenu(client).rowsForTest() > 90, "grid: back from the menu settings"));
			context.setScreen(() -> null);
			context.runOnClient(client -> SettingsScreen.select(Modules.ARMOR_HUD));
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(10);
			context.runOnClient(client -> expect(!kerfMenu(client).tilesForTest() && kerfMenu(client).shownForTest() == Modules.ARMOR_HUD, "grid: opened on a chosen module"));
			context.takeScreenshot(name + "_armor");
			context.setScreen(() -> null);
			context.runOnClient(client -> SettingsScreen.select(null));
		}

		context.runOnClient(client -> Modules.GUI_THEME.moduleList.set(0));
		window(context, 1920, 1080, 2);
	}

	/** Hearts over a real other player who is invisible: with armor only, through the whole renderer. */
	private static void heartsTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		command.accept("kill @e[type=!player]");
		command.accept("fill -5 -60 8 5 -54 8 stone");
		command.accept("tp @p 0.5 -60 0.5 0 0");
		context.setScreen(() -> null);
		var bot = context.computeOnClient(client -> {
			var player = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Rywal_"));
			player.setId(987654);
			player.snapTo(0.5, -60.0, 4.5, 180.0F, 0.0F);
			client.level.addEntity(player);
			player.setInvisible(true);
			Modules.HEALTH.setEnabled(true);
			Modules.HEALTH.style.set(0);
			return player;
		});
		int[] red = new int[6];
		for (int step = 0; step < 6; step++) {
			int now = step;
			// Step 3: behind glass. Step 4: a visible player whose name the server hides. Step 5: the same one behind a wall.
			if (now == 3) {
				command.accept("fill -5 -60 2 5 -54 2 glass");
			} else if (now == 4) {
				command.accept("fill -5 -60 2 5 -54 2 air");
				command.accept("team add hidden");
				command.accept("team modify hidden nametagVisibility never");
				command.accept("team join hidden Rywal_");
			} else if (now == 5) {
				command.accept("fill -5 -60 2 5 -54 2 stone");
			}

			context.runOnClient(client -> {
				Modules.HEALTH.invisible.set(now > 0);
				bot.setInvisible(now < 4);
				if (now == 2) {
					bot.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
				}
			});
			context.waitTicks(15);
			try {
				var image = javax.imageio.ImageIO.read(context.takeScreenshot("02_hearts_invisible_" + step).toFile());
				for (int y = 0; y < image.getHeight() / 2; y++) {
					for (int x = image.getWidth() / 3; x < image.getWidth() * 2 / 3; x++) {
						int c = image.getRGB(x, y);
						red[step] += (c >> 16 & 255) > 130 && (c >> 8 & 255) < 60 && (c & 255) < 60 ? 1 : 0;
					}
				}
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
		}

		System.out.println("HEARTS " + java.util.Arrays.toString(red));
		// Enemy Info of the player without a name: with hearts, without them, never for an invisible one or through a wall.
		int[] info = new int[4];
		for (int step = 0; step < 4; step++) {
			int now = step;
			command.accept("fill -5 -60 2 5 -54 2 " + (now == 3 ? "stone" : "air"));
			context.runOnClient(client -> {
				Modules.HEALTH.setEnabled(now != 1);
				Modules.ENEMY_INFO.setEnabled(true);
				Modules.ENEMY_INFO.shield.set(true);
				Modules.ENEMY_INFO.shieldDisabled(bot);
				bot.setInvisible(now == 2);
			});
			context.waitTicks(15);
			try {
				var image = javax.imageio.ImageIO.read(context.takeScreenshot("02_info_nameless_" + step).toFile());
				for (int y = 0; y < image.getHeight() / 2; y++) {
					for (int x = image.getWidth() / 3; x < image.getWidth() * 2 / 3; x++) {
						int c = image.getRGB(x, y);
						int r = c >> 16 & 255;
						// The red of the shield timer in any light: a third of green and of blue, the hearts have far less.
						info[step] += r > 120 && Math.abs((c >> 8 & 255) - r / 3) < 12 && Math.abs((c & 255) - r * 0.42) < 12 ? 1 : 0;
					}
				}
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
		}

		System.out.println("INFO " + java.util.Arrays.toString(info));
		context.runOnClient(client -> {
			client.level.removeEntity(bot.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			Modules.HEALTH.reset();
			Modules.ENEMY_INFO.forget(bot);
			Modules.ENEMY_INFO.reset();
		});
		command.accept("fill -5 -60 8 5 -54 8 air");
		command.accept("fill -5 -60 2 5 -54 2 air");
		command.accept("team remove hidden");
		expect(red[0] == 0 && red[1] == 0 && red[2] > 100 && red[3] > 100 && red[4] > 100 && red[5] == 0, "hearts of a player without a name: " + java.util.Arrays.toString(red));
		expect(info[0] > 50 && info[1] > 50 && info[2] == 0 && info[3] == 0, "Enemy Info of a player without a name: " + java.util.Arrays.toString(info));
	}

	/** The blending switch of the crosshair editor: the previews show what the game does. */
	private static void blendingTour(ClientGameTestContext context) {
		boolean was = context.computeOnClient(client -> Modules.CROSSHAIR.blending.on());
		String pixels = context.computeOnClient(client -> Modules.CROSSHAIR.pixels.get());
		context.runOnClient(client -> {
			Modules.CROSSHAIR.blending.set(false);
			Modules.CROSSHAIR.custom.set(true);
			Modules.CROSSHAIR.pixels.set(pl.kerf.project.config.PixelGrid.plus(0xFFFFFFFF));
		});
		for (String look : new String[] {"slab", "classic", "small"}) {
			if (look.equals("small")) {
				window(context, 854, 480, 2);
			}

			context.runOnClient(client -> {
				if (look.equals("classic")) {
					classicMenu();
				} else {
					Modules.GUI_THEME.menu.set(0);
					Modules.GUI_THEME.sync();
				}
			});
			// The menu takes the picture of the world for the previews.
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(10);
			context.setScreen(() -> new pl.kerf.project.gui.CrosshairEditorScreen(null));
			int[] white = new int[2];
			for (int on = 0; on < 2; on++) {
				boolean blend = on == 1;
				context.waitTicks(4);
				double[] area = context.computeOnClient(client -> {
					var screen = screen(client);
					expect(Modules.CROSSHAIR.blending.on() == blend, "crosshair editor: the blending switch");
					return new double[] {num(screen, "previewX") / (double) screen.width, (num(screen, "previewX") + num(screen, "previewW")) / (double) screen.width,
						(int) call(screen, "patternsY") / (double) screen.height};
				});
				try {
					var image = javax.imageio.ImageIO.read(context.takeScreenshot("05_blend_" + look + (blend ? "_on" : "_off")).toFile());
					for (int y = 0; y < image.getHeight() / 2; y++) {
						for (int x = (int) (area[0] * image.getWidth()); x < (int) (area[1] * image.getWidth()); x++) {
							white[on] += (image.getRGB(x, y) & 0xFFFFFF) == 0xFFFFFF ? 1 : 0;
						}
					}
				} catch (java.io.IOException e) {
					throw new AssertionError(e);
				}

				context.runOnClient(client -> {
					var editor = (pl.kerf.project.gui.CrosshairEditorScreen) screen(client);
					double[] at = editor.blendForTest();
					expect(at[1] + 7 <= num(editor, "bottom"), "crosshair editor: the switch is outside in " + look);
					menuPress(editor, at[0], at[1], 0);
				});
			}

			System.out.println("BLEND " + look + " white pixels off " + white[0] + ", on " + white[1]);
			expect(white[0] > white[1] + 15, "crosshair editor: the preview does not blend in " + look + ": " + white[0] + ", " + white[1]);
		}

		window(context, 1920, 1080, 2);
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.runOnClient(client -> {
			Modules.CROSSHAIR.blending.set(true);
			kerfMenu(client).openPageForTest(pl.kerf.project.gui.CrosshairEditorScreen::new);
		});
		context.waitTicks(4);
		context.takeScreenshot("05_blend_page");
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.runOnClient(client -> kerfMenu(client).openForTest(Modules.CROSSHAIR));
		context.waitTicks(10);
		context.takeScreenshot("05_blend_menu");
		context.runOnClient(client -> {
			Modules.CROSSHAIR.blending.set(was);
			Modules.CROSSHAIR.custom.reset();
			Modules.CROSSHAIR.pixels.set(pixels);
		});
		context.setScreen(() -> null);
	}

	/** HUD Caching must not change the crosshair: same pixels with it and without, also when the window does not divide by the GUI scale. */
	private static void crosshairTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		boolean caching = context.computeOnClient(client -> Modules.OPTIMIZATION.hudCaching.on());
		boolean custom = context.computeOnClient(client -> Modules.CROSSHAIR.on());
		context.setScreen(() -> null);
		command.accept("fill -8 -60 6 8 -48 6 snow_block");
		command.accept("fill -8 -60 6 -1 -48 6 red_concrete");
		command.accept("tp @p 0.5 -60 2.5 0 0");
		context.waitTicks(20);
		for (int[] size : new int[][] {{1280, 721}, {1279, 722}, {1280, 720}}) {
			window(context, size[0], size[1], 3);
			for (boolean own : new boolean[] {false, true}) {
				java.awt.image.BufferedImage[] images = new java.awt.image.BufferedImage[2];
				for (int cached = 0; cached < 2; cached++) {
					boolean on = cached == 1;
					context.runOnClient(client -> {
						Modules.CROSSHAIR.setEnabled(own);
						Modules.CROSSHAIR.custom.set(true);
						Modules.OPTIMIZATION.setEnabled(true);
						Modules.OPTIMIZATION.hudCaching.set(on);
					});
					context.waitTicks(8);
					try {
						images[cached] = javax.imageio.ImageIO.read(context.takeScreenshot("cross_" + size[0] + "x" + size[1] + (own ? "_custom" : "_vanilla") + (on ? "_cached" : "_live")).toFile());
					} catch (java.io.IOException e) {
						throw new AssertionError(e);
					}
				}

				int different = 0;
				int cx = images[0].getWidth() / 2;
				int cy = images[0].getHeight() / 2;
				for (int y = cy - 30; y < cy + 30; y++) {
					for (int x = cx - 30; x < cx + 30; x++) {
						int one = images[0].getRGB(x, y);
						int two = images[1].getRGB(x, y);
						int gap = Math.max(Math.abs((one >> 16 & 255) - (two >> 16 & 255)), Math.max(Math.abs((one >> 8 & 255) - (two >> 8 & 255)), Math.abs((one & 255) - (two & 255))));
						different += gap > 16 ? 1 : 0;
					}
				}

				System.out.println("CROSSHAIR " + images[0].getWidth() + "x" + images[0].getHeight() + (own ? " custom" : " vanilla") + " different pixels: " + different);
				expect(System.getenv("AIO_REPORT") != null || different == 0, "crosshair changed by HUD Caching: " + different + " pixels");
			}
		}

		context.runOnClient(client -> {
			Modules.CROSSHAIR.setEnabled(custom);
			Modules.CROSSHAIR.custom.reset();
			Modules.OPTIMIZATION.hudCaching.set(caching);
		});
		window(context, 1920, 1080, 2);
	}

	/** A member hidden by the server for a moment stays online; one missing for 30 checks in a row has left. */
	private static void presenceTour(ClientGameTestContext context) {
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			party.setEnabled(true);
			invited("Yan");
			party.receive(client, "[aio]acc", "Yan");
			expect(party.roles().containsKey("Yan"), "presence: Yan joined");
			var all = java.util.Set.of("me", "yan");
			var hidden = java.util.Set.of("me");
			party.checkPresence(client, all);
			for (int round = 0; round < 3; round++) {
				for (int i = 0; i < 29; i++) {
					party.checkPresence(client, hidden);
				}

				expect(party.isOnline("Yan"), "presence: hidden for a moment counts as gone");
				party.checkPresence(client, all);
			}

			for (int i = 0; i < 30; i++) {
				party.checkPresence(client, hidden);
			}

			expect(!party.isOnline("Yan"), "presence: a long absence is not noticed");
			party.checkPresence(client, all);
			expect(party.isOnline("Yan"), "presence: the return is not noticed");
			party.leave();
			System.out.println("PRESENCE ok");
		});
		context.waitTicks(3);
	}

	private static net.minecraft.client.gui.screens.Screen screen(net.minecraft.client.Minecraft client) {
		//? if <26.2 {
		return client.screen;
		//?} else {
		/*return client.gui.screen();
		*///?}
	}

	/** Clicks a button of a screen by its text. */
	private static void pressLabel(net.minecraft.client.gui.screens.Screen screen, String text) {
		for (var child : List.copyOf(screen.children())) {
			if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getMessage().getString().startsWith(text)) {
				menuPress(screen, widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0, 0);
				return;
			}
		}

		throw new AssertionError("no button " + text + " in " + screen.getClass().getSimpleName());
	}

	/** Reads a field of the object or of a class it extends; a value other than null is written first. */
	private static Object field(Object object, String name, Object value) {
		for (Class<?> type = object.getClass(); type != null; type = type.getSuperclass()) {
			try {
				var field = type.getDeclaredField(name);
				field.setAccessible(true);
				if (value != null) {
					field.set(object, value);
				}

				return field.get(object);
			} catch (NoSuchFieldException e) {
				// Declared higher up.
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		}

		throw new AssertionError("no field " + name);
	}

	private static void call(Object object, String name, Class<?> type, Object value) {
		try {
			var method = type == null ? object.getClass().getDeclaredMethod(name) : object.getClass().getDeclaredMethod(name, type);
			method.setAccessible(true);
			if (type == null) {
				method.invoke(object);
			} else {
				method.invoke(object, value);
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static net.minecraft.client.input.KeyEvent keyEvent(int key) {
		//? if <26.4 {
		return new net.minecraft.client.input.KeyEvent(key, 0, 0);
		//?} else {
		/*return new net.minecraft.client.input.KeyEvent(key, 0, 0, false);
		*///?}
	}

	/** The look editor as a page of the menu, the way players open it: pickers come back to it, everything is saved, the waypoint form keeps the look. */
	private static void lookMenuTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		int shot = 0;
		for (int[] size : new int[][] {{1920, 1080}, {854, 480}}) {
			window(context, size[0], size[1], 2);
			for (var kind : pl.kerf.project.render.MarkerLook.Kind.values()) {
				context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
				context.waitTicks(6);
				context.runOnClient(client -> kerfMenu(client).openPageForTest(parent -> new pl.kerf.project.gui.MarkerLookScreen(parent, kind, kind.ordinal() == 0 ? "base" : "")));
				context.waitTicks(8);
				context.takeScreenshot("06zz_page_" + shot + "_" + kind.name().toLowerCase(java.util.Locale.ROOT));
			}

			shot++;
		}

		window(context, 1920, 1080, 2);
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(4);
		context.runOnClient(client -> kerfMenu(client).openPageForTest(parent -> new pl.kerf.project.gui.MarkerLookScreen(parent, pl.kerf.project.render.MarkerLook.Kind.WAYPOINT, "base")));
		context.waitTicks(3);
		for (String button : new String[] {"Color", "Icon"}) {
			context.runOnClient(client -> pressLabel(kerfMenu(client).childForTest(), button));
			context.waitTicks(3);
			context.runOnClient(client -> {
				var picker = screen(client);
				expect(picker instanceof ColorScreen || picker instanceof pl.kerf.project.gui.WaypointItemScreen, "look page: " + button + " opened " + picker);
				if (picker instanceof pl.kerf.project.gui.WaypointItemScreen) {
					@SuppressWarnings("unchecked")
					var pick = (java.util.function.Consumer<String>) field(picker, "onPick", null);
					pick.accept("minecraft:diamond");
				}

				picker.onClose();
			});
			context.waitTicks(3);
			context.runOnClient(client -> expect(screen(client) instanceof pl.kerf.project.gui.KerfMenu menu && menu.childForTest() instanceof pl.kerf.project.gui.MarkerLookScreen,
				"look page: " + button + " does not come back to the page, " + screen(client)));
		}

		context.runOnClient(client -> expect(Modules.WAYPOINTS.looks.get("base").icon.equals("minecraft:diamond"), "look page: the picked icon is lost"));
		context.takeScreenshot("06zz_page_back");
		context.runOnClient(client -> {
			var menu = kerfMenu(client);
			var page = menu.childForTest();
			pressLabel(page, "Key");
			menu.keyPressed(keyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_K));
			expect(Modules.WAYPOINTS.looks.get("base").key == com.mojang.blaze3d.platform.InputConstants.KEY_K, "look page: the key was not set");
			pressLabel(page, "Key");
			menu.keyPressed(keyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE));
			expect(Modules.WAYPOINTS.looks.get("base").key == -1 && menu.childForTest() == page, "look page: Esc does not clear the key");
			((net.minecraft.client.gui.components.EditBox) field(page, "name", null)).setValue("Castle");
			menu.openPageForTest(pl.kerf.project.gui.SoundsScreen::new);
			Modules.WAYPOINTS.looks.forget();
			expect(Modules.WAYPOINTS.looks.get("base").name.equals("Castle"), "look page: the name is lost when another page opens");
			// The form: a new point with a look, then an edit of a point with marked blocks.
			menu.openPageForTest(pl.kerf.project.gui.WaypointScreen::new);
			var form = menu.childForTest();
			field(form, "name", "Form");
			field(form, "look", "trap");
			call(form, "add", null, null);
			var made = Modules.WAYPOINTS.here(client).getLast();
			expect(made.name().equals("Form") && made.look().equals("trap"), "look form: the look is lost, " + made);
			var trap = Modules.WAYPOINTS.here(client).stream().filter(p -> p.name().equals("Trap")).findFirst().orElseThrow();
			call(form, "startEdit", pl.kerf.project.module.Waypoints.Point.class, trap);
			field(form, "name", "Trap B");
			call(form, "add", null, null);
			var edited = Modules.WAYPOINTS.here(client).stream().filter(p -> p.name().equals("Trap B")).findFirst().orElseThrow();
			expect(edited.look().equals("trap") && edited.icon().equals(trap.icon()) && edited.color() == trap.color() && edited.blocks().equals(trap.blocks()), "look form: an edit loses something, " + edited);
		});
		// Every palette at the default opacity over a bright and a dark world.
		for (String time : new String[] {"noon", "midnight"}) {
			context.setScreen(() -> null);
			command.accept("time set " + time);
			context.waitTicks(15);
			for (int palette = 0; palette < 4; palette++) {
				int chosen = palette;
				context.runOnClient(client -> {
					Modules.GUI_THEME.palette.set(chosen);
					Modules.GUI_THEME.sync();
				});
				context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
				context.waitTicks(8);
				context.takeScreenshot("06zy_" + time + "_" + palette);
			}
		}

		context.runOnClient(client -> {
			Modules.GUI_THEME.palette.reset();
			Modules.GUI_THEME.sync();
		});
	}

	/** Waypoints, pings and heads with the shared look, marking blocks, keys of the looks and the editor. */
	private static void lookTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		context.setScreen(() -> null);
		command.accept("time set noon");
		command.accept("gamerule advance_time false");
		command.accept("tp @p 0.5 -60 0.5 0 0");
		command.accept("fill 7 -60 9 10 -58 9 stone_bricks");
		command.accept("setblock -4 -60 8 chest");
		context.waitTicks(20);
		var Waypoint = pl.kerf.project.module.Waypoints.class;
		context.runOnClient(client -> {
			var wp = Modules.WAYPOINTS;
			wp.setEnabled(true);
			wp.beamWidth.reset();
			List.copyOf(wp.here(client)).forEach(wp::delete);
			var looks = wp.looks;
			expect(looks.all().size() == 4 && looks.get("nope").id.isEmpty(), "look: the default looks");
			expect(wp.create(client, "Home", 0, -60, 14, 0xFF55FFFF, "") == null, "look: a point with a letter");
			expect(wp.create(client, "Stash", -4, -60, 8, 0xFFFFC040, "minecraft:chest", "base", List.of()) == null, "look: a point with an item");
			expect(wp.create(client, "Nether", 4, -60, 14, 0xFFC060FF, "minecraft:flint_and_steel") == null, "look: a point with an item");
			expect(wp.create(client, "Broken", -9, -60, 16, 0xFF55FF55, "minecraft:not_an_item") == null, "look: an unknown item");
			List<net.minecraft.core.BlockPos> blocks = new java.util.ArrayList<>();
			for (int x = 7; x <= 10; x++) {
				for (int y = -60; y <= -58; y++) {
					if (x != 10 || y != -58) {
						blocks.add(new net.minecraft.core.BlockPos(x, y, 9));
					}
				}
			}

			wp.markForTest(client, "trap", blocks);
			var trap = wp.here(client).getLast();
			expect(trap.name().equals("Trap") && trap.blocks().size() == 11 && trap.x() == 8 && trap.y() == -58, "look: marked blocks " + trap);
			// Everything has to come back from the config the same.
			var before = List.copyOf(wp.here(client));
			try {
				var points = Waypoint.getDeclaredField("points");
				points.setAccessible(true);
				points.set(wp, null);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}

			expect(before.equals(wp.here(client)), "look: points change after reading");
			Modules.MARKERS.setEnabled(true);
			Modules.MARKERS.receive("Steve", new String[] {"m", "-1.5", "-59.0", "20.5", "overworld", "minecraft:diamond_ore", "-"});
			Modules.PARTY.setEnabled(true);
			try {
				var names = pl.kerf.project.module.Party.class.getDeclaredField("rejoinNames");
				var at = pl.kerf.project.module.Party.class.getDeclaredField("rejoinAt");
				names.setAccessible(true);
				at.setAccessible(true);
				((java.util.Set<String>) names.get(Modules.PARTY)).add("Alice");
				at.setLong(Modules.PARTY, System.currentTimeMillis());
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}

			Modules.PARTY.receive(client, "[aio]state 1 Alice:L " + client.getUser().getName() + ":M Bob:M", "Alice");
			try {
				var coords = pl.kerf.project.module.Party.class.getDeclaredField("coords");
				coords.setAccessible(true);
				coords.setBoolean(Modules.PARTY, true);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}

			Modules.PARTY.receive(client, "[aio]pos -6.0 -59.0 24.0 overworld", "Bob");
			Modules.PARTY.receive(client, "[aio]pos 9.0 -59.0 40.0 overworld", "Alice");
			try {
				// They are not on the player list, which means another server and no heads; without a word from them it is not known.
				var heard = pl.kerf.project.module.Party.class.getDeclaredField("heard");
				heard.setAccessible(true);
				((java.util.Map<?, ?>) heard.get(Modules.PARTY)).clear();
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		context.waitTicks(12);
		// A marker has to move by one pixel of the screen; rounded to the GUI it jumps by the whole GUI scale.
		context.runOnClient(client -> {
			double pixel = 1.0 / client.getWindow().getGuiScale();
			for (int i = 0; i < 50; i++) {
				float step = pl.kerf.project.render.MarkerLook.snap(100.0 + (i + 1) * pixel) - pl.kerf.project.render.MarkerLook.snap(100.0 + i * pixel);
				expect(Math.abs(step - pixel) < 0.001, "look: a marker jumps by " + step);
			}

			float head = Modules.PARTY.looks.all().get(0).layer("icon").height();
			expect(Math.abs(head - Modules.PARTY.headSize.f()) < 0.01F, "look: a head of " + head + " px instead of " + Modules.PARTY.headSize.f());
		});
		context.takeScreenshot("06y_look_world");
		context.runOnClient(client -> {
			client.player.setYRot(15.5F);
			client.player.setXRot(-4.0F);
		});
		context.waitTicks(12);
		context.takeScreenshot("06y1_look_head");
		context.runOnClient(client -> {
			client.player.setYRot(0.0F);
			client.player.setXRot(0.0F);
		});
		// The key of a look: a short press puts the point, the name gets a number the second time.
		context.runOnClient(client -> Modules.WAYPOINTS.looks.get("portal").key = com.mojang.blaze3d.platform.InputConstants.KEY_G);
		int count = context.computeOnClient(client -> Modules.WAYPOINTS.here(client).size());
		for (int i = 0; i < 2; i++) {
			context.getInput().holdKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
			context.waitTicks(2);
			context.getInput().releaseKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
			context.waitTicks(3);
		}

		context.runOnClient(client -> {
			var here = Modules.WAYPOINTS.here(client);
			expect(here.size() == count + 2 && here.getLast().name().equals("Portal 2") && here.getLast().look().equals("portal"), "look: the key puts a waypoint, " + here.getLast());
			Modules.WAYPOINTS.delete(here.getLast());
			Modules.WAYPOINTS.delete(Modules.WAYPOINTS.here(client).getLast());
			client.player.setYRot(-40.0F);
			client.player.setXRot(4.0F);
		});
		context.waitTicks(5);
		// Holding it over blocks marks them.
		context.getInput().holdKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
		for (int i = 0; i < 12; i++) {
			int step = i;
			context.runOnClient(client -> client.player.setYRot(-40.0F - step));
			context.waitTicks(2);
		}

		context.takeScreenshot("06y2_look_marking");
		context.getInput().releaseKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
		context.waitTicks(3);
		context.runOnClient(client -> {
			var last = Modules.WAYPOINTS.here(client).getLast();
			expect(last.name().equals("Portal") && last.blocks().size() >= 2, "look: holding the key marks blocks, " + last);
			Modules.WAYPOINTS.delete(last);
			client.player.setYRot(0.0F);
			client.player.setXRot(-3.0F);
		});
		context.waitTicks(12);
		context.takeScreenshot("06y3_look_aimed");
		context.runOnClient(client -> client.player.setYRot(-41.0F));
		context.waitTicks(12);
		context.takeScreenshot("06y4_look_blocks");
		int shot = 0;
		for (int[] size : new int[][] {{1920, 1080}, {854, 480}}) {
			window(context, size[0], size[1], 2);
			// The menu takes the picture of the world for the preview.
			context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
			context.waitTicks(15);
			String name = "06z_editor_" + shot++;
			for (var kind : pl.kerf.project.render.MarkerLook.Kind.values()) {
				context.setScreen(() -> new pl.kerf.project.gui.MarkerLookScreen(null, kind, kind.ordinal() == 0 ? "base" : ""));
				context.waitTicks(15);
				context.takeScreenshot(name + "_" + kind.name().toLowerCase(java.util.Locale.ROOT));
			}

			context.setScreen(() -> new pl.kerf.project.gui.MarkerLookScreen(null, pl.kerf.project.render.MarkerLook.Kind.WAYPOINT, ""));
			context.runOnClient(client -> {
				var editor = (pl.kerf.project.gui.MarkerLookScreen) screen(client);
				var layer = Modules.WAYPOINTS.looks.all().get(0).layer("name");
				float x = layer.x;
				double[] at = editor.layerForTest("name");
				//? if <26.3 {
				var press = new net.minecraft.client.input.MouseButtonInfo(0, 0);
				//?} else {
				/*var press = new net.minecraft.client.input.MouseButtonInfo(1, 0);
				*///?}
				editor.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(at[0], at[1], press), false);
				double to = at[0] + 10 * editor.zoomForTest();
				editor.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(to, at[1], press), 10, 0);
				editor.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(to, at[1], press));
				expect(Math.abs(layer.x - x - 10) < 1.1F, "look: dragging moves a layer, " + x + " -> " + layer.x);
				layer.x = 0;
			});
			context.setScreen(() -> new pl.kerf.project.gui.WaypointItemScreen(null, "minecraft:chest", id -> { }));
			context.waitTicks(6);
			context.takeScreenshot(name + "_items");
			context.setScreen(() -> pl.kerf.project.gui.KerfMenu.tool("tool_waypoints"));
			context.waitTicks(10);
			context.takeScreenshot(name + "_page");
		}

		context.runOnClient(client -> {
			Modules.GUI_THEME.menu.set(1);
			Modules.GUI_THEME.menuOpacity.set(100.0);
			Modules.GUI_THEME.sync();
			int full = pl.kerf.libs.theme.Theme.BASE >>> 24;
			Modules.GUI_THEME.menuOpacity.set(50.0);
			Modules.GUI_THEME.sync();
			expect((pl.kerf.libs.theme.Theme.BASE >>> 24) == Math.round(full * 0.5F), "classic menu: the opacity does nothing");
			Modules.GUI_THEME.menuOpacity.reset();
			Modules.GUI_THEME.sync();
		});
		window(context, 1920, 1080, 2);
		context.setScreen(() -> new pl.kerf.project.gui.MarkerLookScreen(null, pl.kerf.project.render.MarkerLook.Kind.WAYPOINT, "base"));
		context.waitTicks(6);
		context.takeScreenshot("06z_editor_classic");
		context.setScreen(() -> new pl.kerf.project.gui.WaypointScreen(null));
		context.waitTicks(6);
		context.takeScreenshot("06z_editor_classic_page");
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			Modules.GUI_THEME.menu.reset();
			Modules.GUI_THEME.sync();
		});
		lookMenuTour(context, command);
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			Modules.WAYPOINTS.reset();
			Modules.MARKERS.reset();
			Modules.PARTY.leave();
			System.out.println("LOOK ok");
		});
		context.waitTicks(3);
	}

	/** Motion Blur leaves server UI alone: text glued to the near plane stays sharp, and a camera held by the server gets no blur at all. */
	private static void blurTour(ClientGameTestContext context, java.util.function.Consumer<String> command) {
		context.setScreen(() -> null);
		command.accept("time set noon");
		command.accept("tp @p 0.5 -60 0.5 0 0");
		for (int i = -6; i <= 6; i++) {
			command.accept("fill " + i * 2 + " -60 9 " + i * 2 + " -52 9 " + (i % 2 == 0 ? "black_concrete" : "yellow_concrete"));
		}

		// The same place and depth as the UI of a resource pack shader: just behind the near plane, in front of everything.
		command.accept("summon text_display 0.5 -58.38 0.5 {Tags:[\"aio_ui\"],billboard:\"center\",brightness:{sky:15,block:15},background:-65536,text:\"KERF UI\","
			+ "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,-0.052f],scale:[0.02f,0.02f,0.02f]}}");
		context.waitTicks(20);
		var stand = context.computeOnClient(client -> {
			client.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
			//? if <26.2 {
			client.options.hideGui = true;
			//?} else {
			/*client.gui.hud.toggle();
			*///?}
			Modules.MOTION_BLUR.strength.set(100.0);
			var entity = new net.minecraft.world.entity.decoration.ArmorStand(client.level, 0.5, -60.0, 0.5);
			entity.setId(987655);
			client.level.addEntity(entity);
			return entity;
		});
		int[][] shots = new int[4][];
		int width = 0;
		for (int shot = 0; shot < 5; shot++) {
			boolean held = shot >= 2;
			boolean blur = shot % 2 == 1;
			boolean gray = shot == 4;
			context.runOnClient(client -> {
				client.setCameraEntity(held ? stand : client.player);
				stand.setInvisible(true);
				Modules.MOTION_BLUR.setEnabled(blur || gray);
				Modules.WORLD_COLOR.setEnabled(gray);
				Modules.WORLD_COLOR.saturation.set(0.0);
			});
			// The eye height glides to the one of the new camera.
			context.waitTicks(20);
			for (int i = 0; i < 6; i++) {
				float yaw = -20.0F + i * 5.0F;
				context.runOnClient(client -> {
					var eye = held ? stand : client.player;
					eye.setYRot(yaw);
					eye.setYHeadRot(yaw);
					// The screenshot of this version draws the camera of the frame before.
					//? if =26.1.2 {
					/*client.gameRenderer.update(client.getDeltaTracker(), true);
					*///?}
				});
				if (i < 5) {
					context.waitTick();
				}
			}

			try {
				var image = javax.imageio.ImageIO.read(context.takeScreenshot("06y_ui_" + (held ? "held_" : "player_") + (gray ? "gray" : blur ? "blur" : "sharp")).toFile());
				width = image.getWidth();
				int[] pixels = image.getRGB(0, 0, width, image.getHeight(), null, 0, width);
				if (gray) {
					int colored = 0;
					for (int c : pixels) {
						colored += Math.abs((c >> 16 & 255) - (c & 255)) > 16 ? 1 : 0;
					}

					System.out.println("BLUR colored pixels with World Color: " + colored);
					expect(colored < 50, "World Color stopped with a held camera: " + colored);
				} else {
					shots[shot] = pixels;
				}
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
		}

		// {pixels of the UI, changed pixels of the UI, changed pixels of the world, changed pixels with a held camera}
		int[] result = new int[4];
		for (int i = 0; i < shots[0].length; i++) {
			int c = shots[0][i];
			boolean ui = (c >> 16 & 255) > 180 && (c >> 8 & 255) < 40 && (c & 255) < 40;
			result[0] += ui ? 1 : 0;
			result[ui ? 1 : 2] += differs(c, shots[1][i]) ? 1 : 0;
			result[3] += differs(shots[2][i], shots[3][i]) ? 1 : 0;
		}

		System.out.println("BLUR " + java.util.Arrays.toString(result) + " of " + shots[0].length);
		context.runOnClient(client -> {
			client.setCameraEntity(client.player);
			client.level.removeEntity(stand.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			//? if <26.2 {
			client.options.hideGui = false;
			//?} else {
			/*client.gui.hud.toggle();
			*///?}
			Modules.MOTION_BLUR.reset();
			Modules.WORLD_COLOR.reset();
		});
		expect(result[0] > 5000 && result[1] < result[0] / 100, "UI in the world is blurred: " + java.util.Arrays.toString(result));
		expect(result[2] > 20000, "the world is not blurred: " + java.util.Arrays.toString(result));
		expect(result[3] < 50, "blur with a held camera: " + java.util.Arrays.toString(result));
	}

	private static boolean differs(int one, int two) {
		return Math.max(Math.abs((one >> 16 & 255) - (two >> 16 & 255)), Math.max(Math.abs((one >> 8 & 255) - (two >> 8 & 255)), Math.abs((one & 255) - (two & 255)))) > 16;
	}

	/** The top bar of the classic menu: icons, a title that fits, pages in the search and the number of waiting messages. */
	private static void classicTour(ClientGameTestContext context) {
		int menu = context.computeOnClient(client -> Modules.GUI_THEME.menu.get());
		context.runOnClient(client -> {
			classicMenu();
			fakeFriends("Alice", "Bob");
			SettingsScreen.select(null);
		});
		aliceWrites(context);
		for (int size = 0; size < 2; size++) {
			String name = size == 0 ? "02_classic_" : "02_classic_big_";
			window(context, size == 0 ? 854 : 1920, size == 0 ? 480 : 1080, 2);
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTicks(10);
			context.takeScreenshot(name + "list");
			for (String text : new String[] {"p", "frie"}) {
				context.runOnClient(client -> classic(client).searchForTest(text));
				context.waitTicks(8);
				context.takeScreenshot(name + "search_" + text);
			}

			context.runOnClient(client -> {
				double[] at = classic(client).foundForTest();
				menuPress(classic(client), at[0], at[1], 0);
				expect(classic(client).childForTest() instanceof pl.kerf.project.gui.FriendsScreen, "classic menu: Friends found by the search");
			});
			context.waitTicks(8);
			context.takeScreenshot(name + "friends");
			context.runOnClient(client -> {
				classic(client).childForTest().onClose();
				classic(client).searchForTest("");
			});
			for (var module : new pl.kerf.project.module.Module[] {Modules.GUI_THEME, Modules.HEALTH}) {
				context.runOnClient(client -> SettingsScreen.select(module));
				context.setScreen(() -> new SettingsScreen(null));
				context.waitTicks(8);
				context.takeScreenshot(name + "page_" + module.id);
			}

			context.runOnClient(client -> SettingsScreen.select(null));
		}

		context.setScreen(() -> null);
		context.runOnClient(client -> {
			Modules.GUI_THEME.menu.set(menu);
			Modules.GUI_THEME.sync();
		});
	}

	/** Friends in the rail: click, number of what waits, found by the search, opened by its key. */
	private static void friendsButton(ClientGameTestContext context) {
		aliceWrites(context);
		context.runOnClient(client -> {
			var friends = Modules.PARTY.friends();
			expect(friends.waiting() == 3, "friends: three messages wait, not " + friends.waiting());
			kerfMenu(client).childForTest().onClose();
		});
		context.waitTicks(8);
		context.takeScreenshot("02_friends_badge");
		context.runOnClient(client -> {
			double[] at = kerfMenu(client).spotForTest("nav:tool_friends");
			menuPress(kerfMenu(client), at[0], at[1], 0);
			expect(kerfMenu(client).childForTest() instanceof pl.kerf.project.gui.FriendsScreen, "friends: the button opens the page");
		});
		context.waitTicks(8);
		context.takeScreenshot("02_friends_page");
		context.runOnClient(client -> {
			pl.kerf.project.gui.PartyScreen.clickRowForTest(kerfMenu(client));
			expect(Modules.PARTY.friends().waiting() == 0, "friends: an open conversation is read");
			kerfMenu(client).childForTest().onClose();
			kerfMenu(client).searchForTest("frie");
		});
		context.waitTicks(8);
		context.takeScreenshot("02_friends_search");
		context.runOnClient(client -> {
			double[] at = kerfMenu(client).spotForTest("found:tool_friends");
			menuPress(kerfMenu(client), at[0], at[1], 0);
			expect(kerfMenu(client).childForTest() instanceof pl.kerf.project.gui.FriendsScreen, "friends: found by the search");
			kerfMenu(client).childForTest().onClose();
			kerfMenu(client).searchForTest("");
			pl.kerf.project.module.Party.friendsKey.setKey(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.keypad.8"));
			net.minecraft.client.KeyMapping.resetMapping();
		});
		context.setScreen(() -> null);
		context.waitTicks(2);
		context.getInput().pressKey(pl.kerf.project.module.Party.friendsKey);
		context.waitTicks(4);
		context.runOnClient(client -> {
			expect(kerfMenu(client) != null && kerfMenu(client).childForTest() instanceof pl.kerf.project.gui.FriendsScreen, "friends: the key opens the page");
			pl.kerf.project.module.Party.friendsKey.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
			net.minecraft.client.KeyMapping.resetMapping();
		});
	}

	/** Settings survive an older version, one broken module and a broken file. */
	private static void configSurvives() {
		var path = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("aio_pvp.json");
		double before = Modules.ENEMY_INFO.distance.get();
		try {
			Modules.ENEMY_INFO.distance.set(48.0);
			pl.kerf.project.config.ConfigManager.save();
			var root = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(path)).getAsJsonObject();
			root.getAsJsonObject("enemy_info").addProperty("from_newer", 7);
			root.add("newer_module", new com.google.gson.JsonObject());
			// The first module is unreadable, the ones after it have to load anyway.
			root.getAsJsonObject(Modules.ALL.getFirst().id).add("enabled", new com.google.gson.JsonObject());
			java.nio.file.Files.writeString(path, root.toString());
			Modules.ENEMY_INFO.distance.set(20.0);
			pl.kerf.project.config.ConfigManager.load();
			expect(Modules.ENEMY_INFO.distance.get() == 48.0, "config: a broken module took the others with it");
			pl.kerf.project.config.ConfigManager.save();
			root = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(path)).getAsJsonObject();
			expect(root.has("newer_module") && root.getAsJsonObject("enemy_info").has("from_newer"), "config: settings of a newer version were dropped");
			java.nio.file.Files.writeString(path, "{\"enemy_info\": {");
			Modules.ENEMY_INFO.distance.set(20.0);
			pl.kerf.project.config.ConfigManager.load();
			expect(Modules.ENEMY_INFO.distance.get() == 48.0, "config: a broken file was not replaced by the last copy");
			System.out.println("CONFIG ok");
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		} finally {
			Modules.ENEMY_INFO.distance.set(before);
			pl.kerf.project.config.ConfigManager.save();
		}
	}

	/** News from the party or friends in the middle of a word: the field keeps the focus and the cursor. */
	private static Object staticField(Class<?> type, String name, Object value) {
		try {
			var field = type.getDeclaredField(name);
			field.setAccessible(true);
			if (value != null) {
				field.set(null, value);
			}

			return field.get(null);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void setupClick(ClientGameTestContext context, String id) {
		context.runOnClient(client -> {
			var screen = (pl.kerf.project.gui.SetupScreen) currentScreen(client);
			double[] at = screen.hitForTest(id);
			menuPress(screen, at[0], at[1], 0);
		});
		context.waitTicks(8);
	}

	private static net.minecraft.client.gui.screens.Screen currentScreen(net.minecraft.client.Minecraft client) {
		//? if <26.2 {
		return client.screen;
		//?} else {
		/*return client.gui.screen();
		*///?}
	}

	/** First start: all four pages, every choice works at once, and the last button leads to the menu. */
	private static void setupTour(ClientGameTestContext context) {
		window(context, 1920, 1080, 2);
		java.util.Map<pl.kerf.project.module.Module, Boolean> state = new java.util.HashMap<>();
		context.runOnClient(client -> {
			Modules.ALL.forEach(module -> state.put(module, module.on()));
			Modules.MEDIA.setEnabled(false);
			pl.kerf.project.config.ConfigManager.firstRun = true;
		});
		context.runOnClient(client -> zoomCurve());
		context.setScreen(() -> new pl.kerf.project.gui.SetupScreen(null));
		context.waitTicks(10);
		context.takeScreenshot("s1_language");
		for (int language = 11; language >= 0; language--) {
			int index = language;
			setupClick(context, "language" + language);
			context.runOnClient(client -> expect(Modules.GUI_THEME.language.is(index), "setup: language " + index));
			context.takeScreenshot("s1_language_" + language);
		}

		setupClick(context, "next");
		context.takeScreenshot("s2_look");
		setupClick(context, "palette2");
		setupClick(context, "icons1");
		setupClick(context, "list2");
		context.takeScreenshot("s2_look_cream");
		context.runOnClient(client -> expect(Modules.GUI_THEME.palette.is(2) && Modules.GUI_THEME.icons.is(1) && !Modules.GUI_THEME.classic(), "setup: look"));
		setupClick(context, "palette0");
		setupClick(context, "icons0");
		setupClick(context, "list1");
		setupClick(context, "next");
		context.takeScreenshot("s3_features");
		context.runOnClient(client -> expect(Modules.FPS.on() && Modules.ZOOM.on() && !Modules.MEDIA.on(), "setup: suggested features"));
		setupClick(context, "media");
		setupClick(context, "compass");
		context.takeScreenshot("s3_features_more");
		context.runOnClient(client -> expect(Modules.MEDIA.on() && Modules.COMPASS.on(), "setup: switches"));
		setupClick(context, "next");
		context.takeScreenshot("s4_keys");
		setupClick(context, "key1");
		context.runOnClient(client -> currentScreen(client).keyPressed(keyEvent(client.options.keyInventory.getDefaultKey().getValue())));
		context.waitTicks(3);
		context.takeScreenshot("s4_keys_taken");
		context.runOnClient(client -> {
			expect(pl.kerf.project.module.Zoom.key.same(client.options.keyInventory), "setup: the key was not assigned");
			pl.kerf.project.module.Zoom.key.setKey(pl.kerf.project.module.Zoom.key.getDefaultKey());
			net.minecraft.client.KeyMapping.resetMapping();
			client.options.save();
		});
		int[][] sizes = {{1280, 720, 2}, {854, 480, 2}, {1920, 1080, 4}};
		for (int[] size : sizes) {
			window(context, size[0], size[1], size[2]);
			for (int step = 0; step < 4; step++) {
				int at = step;
				context.runOnClient(client -> ((pl.kerf.project.gui.SetupScreen) currentScreen(client)).stepForTest(at));
				context.waitTicks(3);
				context.takeScreenshot("s5_" + size[0] + "_" + size[2] + "_step" + step);
			}
		}

		window(context, 1920, 1080, 2);
		setupClick(context, "next");
		context.runOnClient(client -> {
			expect(currentScreen(client) instanceof pl.kerf.project.gui.KerfMenu, "setup: the menu did not open");
			expect(!pl.kerf.project.config.ConfigManager.firstRun, "setup: it would show again");
			state.forEach((module, on) -> {
				if (module.on() != on) {
					module.setEnabled(on);
				}
			});
		});
		// Every language in the real menu, to see texts that do not fit.
		for (int language = 2; language < 12; language++) {
			int index = language;
			context.runOnClient(client -> Modules.GUI_THEME.language.set(index));
			context.waitTicks(4);
			context.runOnClient(client -> kerfMenu(client).openForTest(Modules.MEDIA));
			context.waitTicks(6);
			context.takeScreenshot("s6_menu_" + language);
		}

		context.runOnClient(client -> Modules.GUI_THEME.language.set(0));
		context.setScreen(() -> null);
	}

	/** Media Player with a made up track, so the test does not depend on what plays on this computer. */
	/** The zoom starts softly, does not overshoot, takes the same time at 30 and 240 FPS and ends exactly at the target. */
	private static void zoomCurve() {
		float[] middle = new float[2];
		for (int run = 0; run < 2; run++) {
			int fps = run == 0 ? 30 : 240;
			float before = 1.0F;
			for (int frame = 1; frame <= fps * 2; frame++) {
				float now = Modules.ZOOM.step(4.0F, 1.0F / fps);
				expect(now >= before && now <= 4.0F, "zoom: moves back or overshoots at " + fps + " FPS: " + before + " -> " + now);
				if (fps == 240 && frame == 1) {
					expect(now < 1.01F, "zoom: jumps in the first frame: " + now);
				}

				middle[run] = frame == fps / 10 ? now : middle[run];
				before = now;
			}

			expect(before == 4.0F, "zoom: does not reach the target: " + before);
			for (int frame = 0; frame < fps * 2; frame++) {
				before = Modules.ZOOM.step(1.0F, 1.0F / fps);
			}

			expect(before == 1.0F, "zoom: does not end: " + before);
		}

		expect(Math.abs(middle[0] - middle[1]) < 0.01F, "zoom: depends on FPS: " + middle[0] + ", " + middle[1]);
		Modules.ZOOM.soft.set(false);
		expect(Modules.ZOOM.step(4.0F, 1.0F / 60.0F) > 1.3F, "zoom: without the soft start it has to move at once");
		for (int frame = 0; frame < 240; frame++) {
			Modules.ZOOM.step(1.0F, 1.0F / 60.0F);
		}

		Modules.ZOOM.soft.set(true);
		expect(Modules.ZOOM.step(1.0F, 1.0F / 60.0F) == 1.0F, "zoom: does not end without the soft start");
	}

	/** The wheel zooms in and all the way out while the key is held, and the selected slot stays. */
	private static void zoomWheel(ClientGameTestContext context) {
		context.setScreen(() -> null);
		boolean was = context.computeOnClient(client -> Modules.ZOOM.on());
		context.runOnClient(client -> {
			Modules.ZOOM.setEnabled(true);
			client.player.getInventory().setSelectedSlot(4);
			client.player.getInventory().setItem(4, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
			client.player.getInventory().setItem(40, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
			expect(!Modules.ZOOM.hidesHand(), "zoom: hides the hand without the key");
		});
		context.waitTicks(20);
		context.takeScreenshot("z0_hands");
		context.getInput().holdKey(pl.kerf.project.module.Zoom.key);
		context.waitTicks(30);
		context.runOnClient(client -> {
			expect(Modules.ZOOM.hidesHand(), "zoom: does not hide the hand");
			// At 4x a quarter of the bobbing is left.
			var matrices = new com.mojang.blaze3d.vertex.PoseStack();
			Modules.ZOOM.applyBobbing(new org.joml.Matrix4f().translation(0.1F, -0.2F, 0.0F).rotateX(0.08F), matrices);
			var left = matrices.last().pose();
			float angle = left.getNormalizedRotation(new org.joml.Quaternionf()).angle();
			expect(Math.abs(left.m30() - 0.025F) < 0.001F && Math.abs(left.m31() + 0.05F) < 0.001F && Math.abs(angle - 0.02F) < 0.001F, "zoom: bobbing " + left + ", angle " + angle);
		});
		// Walking with the zoom runs the hook of the camera itself.
		context.getInput().holdKeyFor(options -> options.keyUp, 20);
		context.waitTicks(3);
		float start = context.computeOnClient(client -> Modules.ZOOM.factor());
		context.takeScreenshot("z1_zoom");
		context.getInput().scroll(1.0);
		context.getInput().scroll(1.0);
		context.waitTicks(30);
		float in = context.computeOnClient(client -> Modules.ZOOM.factor());
		context.takeScreenshot("z2_zoom_in");
		for (int i = 0; i < 12; i++) {
			context.getInput().scroll(-1.0);
		}

		context.waitTicks(40);
		float out = context.computeOnClient(client -> Modules.ZOOM.factor());
		context.takeScreenshot("z3_zoom_out");
		int slot = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
		context.getInput().releaseKey(pl.kerf.project.module.Zoom.key);
		context.waitTicks(30);
		System.out.println("ZOOM wheel " + start + " " + in + " " + out + " slot " + slot);
		expect(Math.abs(start - 4.0F) < 0.05F && Math.abs(in - 4.0F * 1.69F) < 0.1F && out < 1.01F && slot == 4, "zoom: the wheel, " + start + " " + in + " " + out + " slot " + slot);
		context.runOnClient(client -> Modules.ZOOM.setEnabled(was));
	}

	private static void mediaTour(ClientGameTestContext context) {
		window(context, 1280, 720, 3);
		Class<?> media = pl.kerf.project.media.MediaSession.class;
		int[][] covers = {{0xFF20375E, 0xFFE98A5B, 0xFFF6D58A}, {0xFF4D2436, 0xFFD9607A, 0xFFF4C7A1}, {0xFF777777, 0xFF333333, 0xFFBBBBBB}};
		boolean was = context.computeOnClient(client -> Modules.MEDIA.on());
		context.runOnClient(client -> {
			staticField(media, "failed", true);
			pl.kerf.project.media.MediaSession.stop();
			Modules.MEDIA.setEnabled(true);
		});
		for (int i = 0; i < covers.length; i++) {
			int[] cover = covers[i];
			int art = 9000 + i;
			context.runOnClient(client -> {
				try (var image = new com.mojang.blaze3d.platform.NativeImage(64, 64, false)) {
					for (int p = 0; p < 4096; p++) {
						int x = p % 64;
						int y = p / 64;
						image.setPixel(x, y, y > 36 && y < 48 ? cover[1] : x > 22 && x < 44 && y > 14 && y < 36 ? cover[2] : cover[0]);
					}

					java.nio.file.Files.createDirectories((java.nio.file.Path) staticField(media, "DIR", null));
					image.writeToFile(((java.nio.file.Path) staticField(media, "DIR", null)).resolve("art.png"));
				} catch (java.io.IOException e) {
					throw new AssertionError(e);
				}

				staticField(media, "state", new pl.kerf.project.media.MediaSession.State(true, art == 9001 ? "Paper Moon and a title that is too long" : "Night Ferry", "Low Harbor", "", 92.0, 220.0, true, art));
				staticField(media, "stateTime", System.currentTimeMillis());
			});
			context.waitTicks(3);
			context.takeScreenshot("m" + i + "_card");
			System.out.println("MEDIA color " + Integer.toHexString(pl.kerf.project.media.MediaSession.artColor()));
			context.getInput().pressKey(options -> options.keyChat);
			context.waitTicks(4);
			context.takeScreenshot("m" + i + "_card_chat");
			context.runOnClient(client -> {
				float[] b = Modules.MEDIA.buttonRect(2);
				pl.kerf.project.media.MediaSession.lastCommand = null;
				expect(Modules.MEDIA.click(b[0] + b[2] / 2, b[1] + b[3] / 2) && "next".equals(pl.kerf.project.media.MediaSession.lastCommand), "media: the next button");
				float[] bar = Modules.MEDIA.buttonRect(3);
				expect(Modules.MEDIA.click(bar[0] + bar[2] / 2, bar[1] + bar[3] / 2) && "seek 110.0".equals(pl.kerf.project.media.MediaSession.lastCommand), "media: seek " + pl.kerf.project.media.MediaSession.lastCommand);
				expect(Math.abs(pl.kerf.project.media.MediaSession.position() - 110.0) < 1.0, "media: the bar did not move");
				Modules.MEDIA.compact.set(true);
			});
			context.waitTicks(2);
			context.takeScreenshot("m" + i + "_line_chat");
			context.setScreen(() -> null);
			context.waitTicks(2);
			context.takeScreenshot("m" + i + "_line");
			context.runOnClient(client -> {
				expect(!Modules.MEDIA.click(Modules.MEDIA.boundsX + Modules.MEDIA.boundsW - 10, Modules.MEDIA.boundsY + 8), "media: a hidden button took a click");
				Modules.MEDIA.compact.set(false);
				Modules.MEDIA.rounding.set(6.0);
				Modules.MEDIA.border.set(true);
			});
			context.waitTicks(2);
			context.takeScreenshot("m" + i + "_round");
			context.runOnClient(client -> {
				Modules.MEDIA.reset();
				Modules.MEDIA.setEnabled(true);
			});
		}

		context.runOnClient(client -> {
			expect(pl.kerf.project.media.MediaSession.artColor() == 0xFFD8DCE2, "media: a gray cover has no color of its own");
			pl.kerf.project.media.MediaSession.stop();
			staticField(media, "failed", false);
			Modules.MEDIA.setEnabled(was);
		});
	}

	private static void typingTour(ClientGameTestContext context, String tool, String fieldName, String textName) {
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(3);
		context.runOnClient(client -> kerfMenu(client).openTool(tool));
		context.waitTicks(5);
		context.runOnClient(client -> {
			var box = (net.minecraft.client.gui.components.EditBox) field(kerfMenu(client).childForTest(), fieldName, null);
			double[] at = kerfMenu(client).embedForTest(box.getX() + 4, box.getY() + 4);
			menuPress(kerfMenu(client), at[0], at[1], 0);
		});
		for (String letter : new String[] {"a", "b", "c"}) {
			context.getInput().typeChars(letter);
			context.runOnClient(client -> {
				field(Modules.PARTY, "version", Modules.PARTY.version() + 1);
				field(Modules.PARTY.friends(), "version", Modules.PARTY.friends().version() + 1);
			});
			context.waitTicks(3);
		}

		context.runOnClient(client -> {
			var box = (net.minecraft.client.gui.components.EditBox) field(kerfMenu(client).childForTest(), fieldName, null);
			box.setCursorPosition(1);
			box.setHighlightPos(2);
			field(Modules.PARTY, "version", Modules.PARTY.version() + 1);
		});
		context.waitTicks(3);
		context.getInput().typeChars("X");
		context.waitTicks(2);
		context.runOnClient(client -> {
			Object text = field(kerfMenu(client).childForTest(), textName, null);
			System.out.println("TYPING " + tool + " " + text);
			expect("aXc".equals(text), "typing in " + tool + " was interrupted: " + text);
		});
		context.setScreen(() -> null);
	}

	/** Friends: a plain member sees the Invite button gray with the reason, and a click on it invites nobody. */
	private static void inviteTour(ClientGameTestContext context) {
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			party.setEnabled(true);
			((java.util.Set<String>) field(party, "pendingJoin", null)).add("Alice");
			party.receive(client, "[aio]state 0 Alice:L " + client.player.getName().getString() + ":M", "Alice");
			expect(party.roles().size() == 2 && !party.canInvite(client), "invite: a plain member");
			field(party.friends(), "friends", List.of(new pl.kerf.project.module.FriendsClient.Entry(java.util.UUID.nameUUIDFromBytes(new byte[] {7}).toString(), "Zoe", true, "")));
		});
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(3);
		context.runOnClient(client -> kerfMenu(client).openTool("tool_friends"));
		context.waitTicks(5);
		double[] at = context.computeOnClient(client -> {
			var page = (pl.kerf.project.gui.PartyScreen) kerfMenu(client).childForTest();
			return kerfMenu(client).embedForTest((int) field(page, "leftX", null) + (int) field(page, "leftW", null) - 6 - 18 - 4 - 24, (int) field(page, "listTop", null) + 19);
		});
		// The menu has a scale of its own, so its units are turned into pixels here.
		double pixels = context.computeOnClient(client -> client.getWindow().getScreenWidth() / (double) kerfMenu(client).width);
		context.getInput().setCursorPos(at[0] * pixels, at[1] * pixels);
		context.waitTicks(3);
		context.takeScreenshot("03_invite_member");
		context.runOnClient(client -> menuPress(kerfMenu(client), at[0], at[1], 0));
		context.waitTicks(2);
		context.runOnClient(client -> {
			expect(((java.util.Set<?>) field(Modules.PARTY, "invitedByMe", null)).isEmpty(), "invite: a member invited somebody");
			Modules.PARTY.leave();
		});
		context.waitTicks(3);
		context.takeScreenshot("03_invite_free");
		context.runOnClient(client -> {
			// Invites go only through the friends server, which the test does not have.
			Object open = field(Modules.PARTY.friends(), "open", null);
			field(Modules.PARTY.friends(), "open", true);
			menuPress(kerfMenu(client), at[0], at[1], 0);
			field(Modules.PARTY.friends(), "open", open);
		});
		context.waitTicks(2);
		context.runOnClient(client -> {
			expect(((java.util.Set<?>) field(Modules.PARTY, "invitedByMe", null)).contains("Zoe"), "invite: the button of someone without a party");
			Modules.PARTY.leave();
			Modules.PARTY.setEnabled(false);
			fakeFriends();
		});
		context.setScreen(() -> null);
	}

	/** What the friends server would bring from Zoe, handled at once. */
	@SuppressWarnings("unchecked")
	private static void fromZoe(net.minecraft.client.Minecraft client, String room, String text) {
		((java.util.Queue<String[]>) field(Modules.PARTY.friends(), "partyInvites", null)).add(new String[] {"Zoe", room, text});
		try {
			var inbox = pl.kerf.project.module.Party.class.getDeclaredMethod("relayInbox", net.minecraft.client.Minecraft.class);
			inbox.setAccessible(true);
			inbox.invoke(Modules.PARTY, client);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static boolean partySent(String to, String text) {
		return ((java.util.Collection<?>) field(Modules.PARTY, "outbox", null)).stream().anyMatch(line -> line.toString().startsWith("Outgoing[to=" + to + ", text=[aio]" + text));
	}

	/** Asking a friend to join: as the one who asks, as the member who passes it on, and as the leader who answers. */
	@SuppressWarnings("unchecked")
	private static void askTour(ClientGameTestContext context) {
		String room = "ab".repeat(16);
		String none = "0".repeat(32);
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			party.setEnabled(true);
			party.leave();
			((java.util.Map<?, ?>) field(party, "invites", null)).clear();
			field(party.friends(), "friends", List.of(new pl.kerf.project.module.FriendsClient.Entry(java.util.UUID.nameUUIDFromBytes(new byte[] {7}).toString(), "Zoe", true, ""),
				new pl.kerf.project.module.FriendsClient.Entry(java.util.UUID.nameUUIDFromBytes(new byte[] {8}).toString(), "ZoeWithLongName1", true, "play.example.net")));
			((java.util.Map<String, Integer>) field(party.friends(), "unread", null)).put(java.util.UUID.nameUUIDFromBytes(new byte[] {8}).toString(), 3);
		});
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(3);
		context.runOnClient(client -> kerfMenu(client).openTool("tool_friends"));
		context.waitTicks(5);
		double[] at = context.computeOnClient(client -> {
			var page = (pl.kerf.project.gui.PartyScreen) kerfMenu(client).childForTest();
			return kerfMenu(client).embedForTest((int) field(page, "leftX", null) + (int) field(page, "leftW", null) - 6 - 18 - 4 - 48 - 4 - 24, (int) field(page, "listTop", null) + 19);
		});
		double pixels = context.computeOnClient(client -> client.getWindow().getScreenWidth() / (double) kerfMenu(client).width);
		context.getInput().setCursorPos(at[0] * pixels, at[1] * pixels);
		context.waitTicks(3);
		context.takeScreenshot("03_ask_button");
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			field(party.friends(), "open", true);
			menuPress(kerfMenu(client), at[0], at[1], 0);
			expect(party.waitsFor("Zoe") && !party.askToJoin("Zoe"), "ask: the button did not ask once");
		});
		context.waitTicks(3);
		context.takeScreenshot("03_ask_waiting");
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			String me = client.player.getName().getString();
			field(party.friends(), "open", true);
			// The one who asks: a refusal, then an invite that needs no second yes, and the party from a leader who is a stranger.
			fromZoe(client, none, "no ref");
			expect(!party.waitsFor("Zoe"), "ask: a refusal does not end the waiting");
			expect(party.askToJoin("Zoe"), "ask: again after a refusal");
			fromZoe(client, room, "inv 1 test ~Zoe");
			expect(party.pendingInvites().isEmpty() && ((java.util.Set<?>) field(party, "pendingJoin", null)).contains("Zoe") && room.equals(field(party, "room", null)), "ask: the invite was not accepted by itself");
			party.receive(client, "[aio]state 0 Boss:L Zoe:M " + me + ":M +room:" + "cd".repeat(16), "Boss");
			expect(!party.inParty(), "ask: a party from another room was accepted");
			party.receive(client, "[aio]state 0 Zoe:L Boss:M " + me + ":M +room:" + room, "Boss");
			expect(!party.inParty(), "ask: a party from somebody who is not its leader was accepted");
			party.receive(client, "[aio]state 0 Boss:L Zoe:M " + me + ":M +room:" + room, "Boss");
			expect(party.roles().size() == 3 && !party.askToJoin("Zoe"), "ask: did not join the party of the leader");
			// The member in the middle.
			party.leave();
			field(party.friends(), "open", true);
			((java.util.Set<String>) field(party, "pendingJoin", null)).add("Boss");
			party.receive(client, "[aio]state 0 Boss:L " + me + ":M Alice:M +room:" + room, "Boss");
			field(field(party, "relay", null), "open", true);
			field(field(party, "relay", null), "members", java.util.Set.of("boss", "alice"));
			fromZoe(client, none, "ask 1");
			expect(partySent("Boss", "ask Zoe") && party.requests().isEmpty(), "ask: the question did not go to the leader");
			party.receive(client, "[aio]askok Zoe", "Alice");
			expect(((java.util.Set<?>) field(party, "invitedByMe", null)).isEmpty(), "ask: a member answered for the leader");
			party.receive(client, "[aio]askok Zoe", "Boss");
			expect(((java.util.Set<?>) field(party, "invitedByMe", null)).contains("Zoe"), "ask: the leader agreed and nobody was invited");
			party.receive(client, "[aio]acc", "Zoe");
			expect(partySent("Boss", "req Zoe"), "ask: the leader does not know about the new member");
			field(field(party, "relay", null), "open", false);
			field(field(party, "relay", null), "members", java.util.Set.of());
			// The leader.
			party.leave();
			((java.util.Map<String, pl.kerf.project.module.Party.Role>) field(party, "roles", null)).put(me, pl.kerf.project.module.Party.Role.LEADER);
			((java.util.Map<String, pl.kerf.project.module.Party.Role>) field(party, "roles", null)).put("Alice", pl.kerf.project.module.Party.Role.MEMBER);
			party.receive(client, "[aio]ask Newbie", "Stranger");
			expect(party.requests().isEmpty(), "ask: a stranger asked for somebody");
			party.receive(client, "[aio]ask Newbie", "Alice");
			fromZoe(client, none, "ask 1");
			expect(party.requests().size() == 2, "ask: the leader got " + party.requests());
		});
		context.waitTicks(25);
		context.takeScreenshot("03_ask_popup");
		context.setScreen(() -> pl.kerf.project.gui.PanelScreen.open(null));
		context.waitTicks(3);
		context.runOnClient(client -> kerfMenu(client).openTool("tool_party"));
		context.waitTicks(15);
		context.takeScreenshot("03_ask_leader_page");
		context.setScreen(() -> null);
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			field(party.friends(), "open", true);
			party.receive(client, "[aio]req Newbie early", "Stranger");
			expect(!party.roles().containsKey("Newbie"), "ask: a stranger let somebody in");
			party.receive(client, "[aio]req Guest", "Alice");
			expect(party.roles().containsKey("Guest"), "invite: the leader did not let in the guest of a plain member");
			expect(party.roles().get("Alice") == pl.kerf.project.module.Party.Role.INVITER && partySent("Alice", "state 0 " + client.player.getName().getString() + ":L Alice:I Guest:I"), "invite: the members do not know that they may invite " + field(party, "outbox", null));
			party.receive(client, "[aio]kick", "Alice");
			expect(party.isLeader(client), "invite: a member kicked the leader");
			expect(party.answerPopup(true) && partySent("Alice", "askok Newbie"), "ask: the answer did not go back");
			party.receive(client, "[aio]req Newbie", "Alice");
			expect(party.roles().containsKey("Newbie"), "ask: the leader agreed, but the player is not in the party");
			expect(party.answerPopup(true) && ((java.util.Set<?>) field(party, "invitedByMe", null)).contains("Zoe") && party.requests().isEmpty(), "ask: a friend who asked the leader was not invited");
			((java.util.Map<?, ?>) field(party.friends(), "unread", null)).clear();
			field(party.friends(), "open", false);
			party.leave();
			party.setEnabled(false);
			fakeFriends();
		});
	}

	/** Every command with a party message that went to the Minecraft server; must stay empty. */
	private static final java.util.List<String> PARTY_COMMANDS = new java.util.concurrent.CopyOnWriteArrayList<>();

	static {
		net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.COMMAND.register(command -> {
			if (command.contains("[aio]")) {
				PARTY_COMMANDS.add(command);
			}
		});
	}

	/** As if the invite went out through the friends server, which the test does not have. */
	@SuppressWarnings("unchecked")
	private static void invited(String name) {
		try {
			var field = pl.kerf.project.module.Party.class.getDeclaredField("invitedByMe");
			field.setAccessible(true);
			((java.util.Set<String>) field.get(Modules.PARTY)).add(name);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void fakeFriends(String... names) {
		try {
			var field = pl.kerf.project.module.FriendsClient.class.getDeclaredField("friends");
			field.setAccessible(true);
			java.util.List<pl.kerf.project.module.FriendsClient.Entry> list = new java.util.ArrayList<>();
			for (String name : names) {
				list.add(new pl.kerf.project.module.FriendsClient.Entry(java.util.UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(), name, false, ""));
			}

			field.set(Modules.PARTY.friends(), java.util.List.copyOf(list));
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError("gui/lib: " + message);
		}
	}

	/** Wkłada do rozmowy kilka długich wiadomości i screena, żeby okno miało co zawijać i przewijać. */
	private static void seedChat(String uuid, boolean on) {
		try {
			var field = pl.kerf.project.module.FriendsClient.class.getDeclaredField("chats");
			field.setAccessible(true);
			@SuppressWarnings("unchecked")
			var map = (java.util.Map<String, java.util.List<pl.kerf.project.module.FriendsClient.Chat>>) field.get(Modules.PARTY.friends());
			if (!on) {
				map.remove(uuid);
				return;
			}

			var list = new java.util.concurrent.CopyOnWriteArrayList<pl.kerf.project.module.FriendsClient.Chat>();
			for (int i = 0; i < 14; i++) {
				boolean shot = i == 5;
				String text = shot ? "x.png" : i % 2 == 0 ? "Krótka wiadomość " + i : "Dłuższa wiadomość numer " + i + ", która musi się zawinąć w kilku liniach niezależnie od skali GUI";
				list.add(new pl.kerf.project.module.FriendsClient.Chat(i % 3 == 0, text, shot, 0L));
			}

			map.put(uuid, list);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/**
	 * Pomiar wydajności (tylko z AIO_PROFILE w środowisku): gracz stoi w miejscu bez limitu FPS. 20 s ze wszystkimi
	 * modułami (FPS + próbki CPU z JFR do build/run/clientGameTest/aio_profile.jfr), potem 20 s z wyłączonymi modułami.
	 */
	private static void profile(ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.options.framerateLimit().set(260);
			client.options.enableVsync().set(false);
			// Vanilla po 60 s bez ruchu myszą/klawiaturą tnie FPS do 30 (opcja "Inactivity FPS Limit: AFK").
			client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
			//? if <26.2 {
			client.getToastManager().clear();
			//?} else {
			/*client.gui.toastManager().clear();
			*///?}
		});
		context.waitTicks(40);
		jdk.jfr.Recording recording = new jdk.jfr.Recording();
		recording.enable("jdk.ExecutionSample").withPeriod(java.time.Duration.ofMillis(5));
		recording.start();
		double on = averageFps(context, 20);
		recording.stop();
		try {
			recording.dump(java.nio.file.Path.of("aio_profile.jfr"));
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		} finally {
			recording.close();
		}

		// FPS w oknie testu pływa między minutami, więc porównanie na przemian: 3x10 s z modułami i 3x10 s bez.
		java.util.List<pl.kerf.project.module.Module> enabled = context.computeOnClient(client -> Modules.ALL.stream().filter(pl.kerf.project.module.Module::on).toList());
		double sumOn = 0.0;
		double sumOff = 0.0;
		for (int round = 0; round < 3; round++) {
			context.runOnClient(client -> enabled.forEach(module -> module.setEnabled(false)));
			context.waitTicks(20);
			sumOff += averageFps(context, 10);
			context.runOnClient(client -> enabled.forEach(module -> module.setEnabled(true)));
			context.waitTicks(20);
			sumOn += averageFps(context, 10);
		}

		AioPvp.LOGGER.info("[profile] FPS (pierwsze 20 s z modułami: {}) na przemian: z modułami {}, bez modułów {}",
			Math.round(on), Math.round(sumOn / 3), Math.round(sumOff / 3));
	}

	//? if <26.1.2 {
	/**
	 * Pomiar FPS opcji Optimization (tylko z -Daio.bench=true): stała scena, każda opcja osobno i wszystkie razem, 3 rundy na przemian.
	 * Czasy klatek pochodzą z logu wykresu F3 (zapisuje każdą klatkę). Wynik trafia do aio_bench.md w katalogu gry testowej.
	 */
	private static void bench(ClientGameTestContext context) {
		// Opcje przed stworzeniem świata: serwer w grze bierze zasięg widzenia z opcji przy starcie i później go nie zmienia.
		context.runOnClient(client -> {
			client.options.framerateLimit().set(260);
			client.options.enableVsync().set(false);
			client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
			client.options.renderDistance().set(12);
			// Okno testu ma domyślnie 854x480; pomiar w Full HD jest bliżej prawdziwej gry (faktyczny rozmiar trafia do wyniku).
			client.getWindow().setWindowed(1920, 1080);
		});
		// Zwykły świat (nie płaski świat testowy) ze stałym seedem, żeby scena była za każdym razem ta sama.
		try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(creator -> {
			creator.setSeed("aio-pvp-bench");
			creator.setAllowCommands(true);
			creator.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
		}).create()) {
			// Sprawdzenie "wszystkie fragmenty pobrane" bierze pełny kwadrat zasięgu, a serwer przy 12 nie wysyła rogów, więc najpierw stały czas na pobranie.
			context.waitTicks(200);
			singleplayer.getClientWorld().waitForChunksRender(false, 2400);
			benchScene(context, singleplayer);
		}
	}

	/** Stół z 15 regałami (koszty 10 do 30) i nowym losowym seedem gracza, otwarty przez serwer jak w prawdziwej grze. */
	private static void openTable(net.minecraft.server.MinecraftServer srv) {
		var player = srv.getPlayerList().getPlayers().get(0);
		player.closeContainer();
		var level = player.level();
		var pos = player.blockPosition().offset(2, 0, 0);
		level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE.defaultBlockState());
		for (net.minecraft.core.BlockPos offset : net.minecraft.world.level.block.EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			level.setBlockAndUpdate(pos.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(pos.offset(offset), net.minecraft.world.level.block.Blocks.BOOKSHELF.defaultBlockState());
		}

		player.onEnchantmentPerformed(net.minecraft.world.item.ItemStack.EMPTY, 0);
		final var tablePos = pos;
		player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, p) -> {
			var menu = new net.minecraft.world.inventory.EnchantmentMenu(id, inv, net.minecraft.world.inventory.ContainerLevelAccess.create(level, tablePos));
			menu.getSlot(0).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
			menu.slotsChanged(menu.getSlot(0).container);
			return menu;
		}, net.minecraft.network.chat.Component.literal("Enchant")));
	}

	private static String names(java.util.List<net.minecraft.world.item.enchantment.EnchantmentInstance> list) {
		StringBuilder sb = new StringBuilder();
		for (var e : list) {
			sb.append(e.enchantment().unwrapKey().get().identifier().getPath()).append(" ").append(e.level()).append(", ");
		}
		return sb.toString();
	}

	/** Listy, które naprawdę wylosuje serwer (prywatna metoda menu), po jednej na slot. */
	private static String[] serverLists(net.minecraft.server.MinecraftServer srv) {
		var player = srv.getPlayerList().getPlayers().get(0);
		var menu = (net.minecraft.world.inventory.EnchantmentMenu) player.containerMenu;
		String[] out = new String[3];
		try {
			var method = net.minecraft.world.inventory.EnchantmentMenu.class.getDeclaredMethod("getEnchantmentList", net.minecraft.core.RegistryAccess.class, net.minecraft.world.item.ItemStack.class, int.class, int.class);
			method.setAccessible(true);
			for (int slot = 0; slot < 3; slot++) {
				out[slot] = menu.costs[slot] <= 0 ? "" : names(castList(method.invoke(menu, player.level().registryAccess(), menu.getSlot(0).getItem(), slot, menu.costs[slot])));
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}

		return out;
	}

	@SuppressWarnings("unchecked")
	private static java.util.List<net.minecraft.world.item.enchantment.EnchantmentInstance> castList(Object list) {
		return (java.util.List<net.minecraft.world.item.enchantment.EnchantmentInstance>) list;
	}

	/** Enchant Preview: lista z odtworzonego seeda zgadza się z tym, co losuje serwer (klient zna tylko 16 bitów seeda). */
	private static void enchantPreviewTest(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		for (int round = 0; round < 6; round++) {
			singleplayer.getServer().runOnServer(srv -> openTable(srv));
			context.waitTicks(15);
			String[] real = singleplayer.getServer().computeOnServer(srv -> serverLists(srv));
			// Szukanie seeda idzie w tle: pierwsze wywołanie je zaczyna, po chwili jest wynik.
			context.runOnClient(client -> Modules.ENCHANT_PREVIEW.roll(client, (net.minecraft.world.inventory.EnchantmentMenu) client.player.containerMenu, 0));
			context.waitTicks(40);
			String[] mine = context.computeOnClient(client -> {
				var menu = (net.minecraft.world.inventory.EnchantmentMenu) client.player.containerMenu;
				String[] out = new String[3];
				for (int slot = 0; slot < 3; slot++) {
					out[slot] = (Modules.ENCHANT_PREVIEW.exact(slot) ? "=" : "~") + names(Modules.ENCHANT_PREVIEW.roll(client, menu, slot));
				}

				return out;
			});
			System.out.println("[Kerf Client test] Enchant Preview round " + round + ": server " + java.util.Arrays.toString(real) + " client " + java.util.Arrays.toString(mine));
			for (int slot = 0; slot < 3; slot++) {
				String shown = mine[slot].substring(1);
				boolean same = mine[slot].startsWith("=") ? shown.equals(real[slot]) : java.util.Arrays.stream(shown.split(", ")).filter(name -> !name.isEmpty()).allMatch(real[slot]::contains);
				check(real[slot].isEmpty() ? shown.isEmpty() : same, "Enchant Preview: slot " + (slot + 1) + " zgadza się z serwerem: " + real[slot] + " / " + mine[slot]);
			}
		}
	}

	private static void benchScene(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		TestServerContext server = singleplayer.getServer();
		for (String command : new String[] {
			"gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "time set noon", "weather clear",
			"gamemode creative @p",
			// Ukryta jaskinia pod graczem: lawa i magma (animowane tekstury poza wzrokiem) i 120 mobów za blokami.
			"execute at @p run fill ~-10 ~-26 ~-10 ~10 ~-14 ~10 air", "execute at @p run fill ~-10 ~-27 ~-10 ~10 ~-27 ~10 lava",
			"execute at @p run fill ~-10 ~-26 ~-10 ~10 ~-26 ~10 magma_block"
		}) {
			server.runCommand(command);
		}

		for (int i = 0; i < 120; i++) {
			server.runCommand(String.format(java.util.Locale.ROOT, "execute at @p run summon zombie ~%d ~-25 ~%d {NoAI:1b,PersistenceRequired:1b}", i % 11 * 2 - 10, i / 11 * 2 - 10));
		}

		for (int i = 0; i < 12; i++) {
			server.runCommand(String.format(java.util.Locale.ROOT, "execute at @p run summon pig ^%d ^ ^8 {NoAI:1b,PersistenceRequired:1b}", i - 6));
		}

		context.runOnClient(client -> {
			client.getToastManager().clear();
			// Lot w kreatywnym trzyma gracza w miejscu (także w wodzie), więc widok jest taki sam w każdej rundzie.
			client.player.getAbilities().flying = true;
			client.player.setYRot(30.0F);
			client.player.setXRot(5.0F);
			// HUD jak u gracza PvP: elementy moda włączone (to one są w zapamiętanej teksturze przy HUD Caching).
			for (pl.kerf.project.module.Module module : Modules.HUD) {
				if (module != Modules.MEDIA && module != Modules.PARTY_VOTE) {
					module.setEnabled(true);
				}
			}

			Modules.OPTIMIZATION.setEnabled(true);
		});
		context.waitTicks(60);
		singleplayer.getClientWorld().waitForChunksRender(false, 2400);

		String[] names = {"All options off", "Entity Culling", "Fog Occlusion", "Animate Only Visible Textures", "HUD Caching", "All options on"};
		StringBuilder out = new StringBuilder();
		String gpu = context.computeOnClient(client -> com.mojang.blaze3d.systems.RenderSystem.getDevice().getRenderer());
		String mods = net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata().getId())
			.filter(id -> id.equals("sodium") || id.equals("lithium") || id.equals("ferritecore") || id.equals("immediatelyfast") || id.equals("iris"))
			.sorted().collect(java.util.stream.Collectors.joining(", "));
		int[] size = context.computeOnClient(client -> new int[] {client.getWindow().getWidth(), client.getWindow().getHeight()});
		out.append("GPU: ").append(gpu).append("\nOther mods: ").append(mods.isEmpty() ? "none" : mods).append("\nWindow: ").append(size[0]).append('x').append(size[1])
			.append(", render distance 12, VSync off, FPS limit off\n");
		for (String scene : new String[] {"surface", "underwater"}) {
			if (scene.equals("underwater")) {
				server.runCommand("execute at @p run fill ~-12 ~-1 ~-12 ~12 ~6 ~12 water");
				server.runCommand("execute at @p run tp @p ~ ~2 ~");
				context.waitTicks(40);
				singleplayer.getClientWorld().waitForChunksRender(false, 2400);
			}

			// Runda -1 to rozgrzewka (każda konfiguracja raz, bez zapisu). Potem 6 rund, a kolejność przesuwa się o jeden w każdej,
			// więc każda opcja jest raz na każdym miejscu. Wynik to mediana rund: jedna zakłócona runda go nie przesuwa.
			double[][] roundFps = new double[names.length][names.length];
			double[][] roundLow = new double[names.length][names.length];
			long[] frameCount = new long[names.length];
			for (int round = -1; round < names.length; round++) {
				for (int k = 0; k < names.length; k++) {
					int c = (k + Math.max(round, 0)) % names.length;
					int config = c;
					context.runOnClient(client -> {
						boolean all = config == 5;
						Modules.OPTIMIZATION.entityCulling.set(all || config == 1);
						Modules.OPTIMIZATION.fogOcclusion.set(all || config == 2);
						Modules.OPTIMIZATION.animateOnlyVisible.set(all || config == 3);
						Modules.OPTIMIZATION.hudCaching.set(all || config == 4);
					});
					// Zmiana "Animate Only Visible" przebudowuje świat (robi to Optimization.tick), więc czekamy na gotowe fragmenty.
					context.waitTicks(10);
					singleplayer.getClientWorld().waitForChunksRender(false, 2400);
					context.runOnClient(client -> System.gc());
					context.waitTicks(60);
					if (round < 0) {
						continue;
					}

					context.runOnClient(client -> frameLog(client).reset());
					java.util.List<Long> measured = new java.util.ArrayList<>();
					for (int tick = 0; tick < 120; tick++) {
						context.waitTick();
						measured.addAll(context.computeOnClient(client -> {
							net.minecraft.util.debugchart.LocalSampleLogger log = frameLog(client);
							java.util.List<Long> part = new java.util.ArrayList<>(log.size());
							for (int i = 0; i < log.size(); i++) {
								part.add(log.get(i));
							}

							log.reset();
							return part;
						}));
					}

					long[] sorted = measured.stream().mapToLong(Long::longValue).sorted().toArray();
					long p99 = sorted[Math.min(sorted.length - 1, (int) Math.ceil(sorted.length * 0.99) - 1)];
					roundFps[c][round] = sorted.length * 1e9 / java.util.Arrays.stream(sorted).sum();
					roundLow[c][round] = 1e9 / p99;
					frameCount[c] += sorted.length;
				}
			}

			out.append("\n| ").append(scene).append(" | Average FPS | 1% low FPS | Rounds (min-max FPS) | Frames |\n|---|---|---|---|---|\n");
			for (int c = 0; c < names.length; c++) {
				out.append(String.format(java.util.Locale.ROOT, "| %s | %.0f | %.0f | %.0f-%.0f | %d |\n", names[c], median(roundFps[c]), median(roundLow[c]),
					java.util.Arrays.stream(roundFps[c]).min().orElse(0), java.util.Arrays.stream(roundFps[c]).max().orElse(0), frameCount[c]));
			}
		}

		context.runOnClient(client -> {
			Modules.OPTIMIZATION.entityCulling.set(false);
			Modules.OPTIMIZATION.fogOcclusion.set(false);
			Modules.OPTIMIZATION.animateOnlyVisible.set(false);
			Modules.OPTIMIZATION.hudCaching.set(false);
		});
		AioPvp.LOGGER.info("[bench]\n{}", out);
		try {
			java.nio.file.Files.writeString(java.nio.file.Path.of("aio_bench.md"), out.toString());
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static double median(double[] values) {
		double[] sorted = values.clone();
		java.util.Arrays.sort(sorted);
		return sorted.length % 2 == 1 ? sorted[sorted.length / 2] : (sorted[sorted.length / 2 - 1] + sorted[sorted.length / 2]) / 2.0;
	}

	/** Log czasów klatek z wykresu F3 (DebugScreenOverlay.frameTimeLogger, bez publicznego gettera). */
	private static net.minecraft.util.debugchart.LocalSampleLogger frameLog(net.minecraft.client.Minecraft client) {
		try {
			java.lang.reflect.Field field = net.minecraft.client.gui.components.DebugScreenOverlay.class.getDeclaredField("frameTimeLogger");
			field.setAccessible(true);
			return (net.minecraft.util.debugchart.LocalSampleLogger) field.get(client.getDebugOverlay());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	//?}
	/** Dwa ciosy (z przerwą na pełne naładowanie) w encje spełniające warunek, w świecie klienta. */
	private static void attackTwice(ClientGameTestContext context, java.util.function.Predicate<net.minecraft.world.entity.Entity> target) {
		for (int hit = 0; hit < 2; hit++) {
			context.runOnClient(client -> {
				for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
					if (target.test(entity)) {
						client.gameMode.attack(client.player, entity);
					}
				}
			});
			context.waitTicks(15);
		}
	}

	/** Średnie FPS z odczytów co sekundę (licznik gry). */
	private static double averageFps(ClientGameTestContext context, int seconds) {
		double sum = 0.0;
		for (int i = 0; i < seconds; i++) {
			context.waitTicks(20);
			sum += context.computeOnClient(client -> client.getFps());
		}

		return sum / seconds;
	}

	//? if <26.1.2 {
	/** Tylko z AIO_MAKE_SAVE: tworzy świat "AIO Test" (creative, cheaty, ekwipunek i cele do ręcznego testowania) i kończy. */
	private static void makeSave(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().adjustSettings(creator -> {
			creator.setName("AIO Test");
			creator.setAllowCommands(true);
			creator.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
		}).create()) {
			singleplayer.getClientWorld().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			String[] commands = {
				"gamerule advance_time false", "gamerule advance_weather false", "time set noon", "weather clear",
				"item replace entity @p armor.head with diamond_helmet", "item replace entity @p armor.chest with diamond_chestplate",
				"item replace entity @p armor.legs with diamond_leggings", "item replace entity @p armor.feet with netherite_boots",
				"item replace entity @p weapon.offhand with shield",
				"give @p diamond_sword", "give @p netherite_axe", "give @p mace", "give @p bow", "give @p crossbow", "give @p arrow 64",
				"give @p elytra", "give @p firework_rocket 64", "give @p spyglass", "give @p totem_of_undying 5", "give @p ender_pearl 16",
				"give @p golden_apple 32", "give @p cooked_beef 64", "give @p experience_bottle 64", "give @p cobweb 64",
				"give @p end_crystal 16", "give @p obsidian 64", "give @p oak_boat", "give @p oak_sign 8", "give @p water_bucket", "give @p lava_bucket",
				"give @p potion[potion_contents={potion:\"minecraft:strong_swiftness\"}] 3",
				"give @p splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}] 5",
				"give @p tnt 16", "give @p flint_and_steel", "give @p compass", "give @p clock",
				"effect give @p strength 3600 1", "effect give @p speed 3600 1",
				"execute at @p run summon husk ^ ^ ^4 {NoAI:1b}", "execute at @p run summon husk ^3 ^ ^4 {NoAI:1b}",
				"execute at @p run summon pig ^-3 ^ ^4", "execute at @p run summon mannequin ^ ^ ^8 {CustomName:\"Cel_PvP\",CustomNameVisible:1b}",
				"execute at @p run summon mannequin ^5 ^ ^8 {CustomName:\"Cel_2\",CustomNameVisible:1b}",
				"execute at @p run summon armor_stand ^-5 ^ ^6"
			};
			for (String command : commands) {
				server.runCommand(command);
			}

			context.waitTicks(40);
		}
	}

	//?}
	@Override
	public void runTest(ClientGameTestContext context) {
		SettingsScreen.instantOpen = true;
		// Zrzuty robione zaraz po otwarciu ekranu: bez animacji otwarcia okien (sprawdzana osobno przy ChoiceScreen).
		pl.kerf.libs.gui.Intro.enabled = false;
		// Każdy moduł ma swoją ikonę w menu (brak pliku = wyjątek przy każdej klatce siatki modułów w 1.0.80).
		context.runOnClient(client -> {
			for (pl.kerf.project.module.Module module : Modules.ALL) {
				check(client.getResourceManager().getResource(pl.kerf.project.gui.ModuleIcons.texture(module.id)).isPresent(), "brak ikony modułu " + module.id);
			}
		});
		//? if <26.1.2 {
		if (System.getenv("AIO_MAKE_SAVE") != null) {
			makeSave(context);
			return;
		}

		if (Boolean.getBoolean("aio.bench")) {
			bench(context);
			return;
		}

		//?}
		//? if <26.1.2 {
		if ("modules".equals(mode)) {
			ModuleTour.reconnect(context);
			try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
				window(context, 854, 480, 2);
				new ModuleTour(context, singleplayer.getServer()::runCommand).run();
			}

			return;
		}

		//?}
		if (mode != null) {
			// Several parts in one start of the game: AIO_MENU=rules,look,party
			for (String part : mode.split(",")) {
				mode = part;
				long start = System.currentTimeMillis();
				menuTour(context);
				System.out.println("PART " + part + " ok, " + (System.currentTimeMillis() - start) / 1000 + " s");
			}

			return;
		}

		// The checks below click through the old menu; the new one has its own tour at the end.
		context.runOnClient(client -> {
			expect(!Modules.GUI_THEME.classic(), "the new menu is the default one");
			classicMenu();
		});

		// Zapis i odczyt configu: wartości wracają po load(), a nie domyślne.
		context.runOnClient(client -> {
			Modules.HIT_COLOR.color.set(0xFF123456);
			Modules.FAST_XP.setEnabled(false);
			Modules.CROSSHAIR.pixels.set("7,7,FFFF0000");
			pl.kerf.project.config.ConfigManager.save();
			Modules.ALL.forEach(pl.kerf.project.module.Module::reset);
			pl.kerf.project.config.ConfigManager.load();
			if (Modules.HIT_COLOR.color.get() != 0xFF123456 || Modules.FAST_XP.on() || !"7,7,FFFF0000".equals(Modules.CROSSHAIR.pixels.get())) {
				throw new AssertionError("Config nie przetrwal zapisu i odczytu");
			}
		});

		// Migracja: stare trzy moduły tarczy ("shield", "shield_anim_fix", "shield_delay") łączą się w jeden "shield".
		context.runOnClient(client -> {
			java.nio.file.Path path = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(AioPvp.MOD_ID + ".json");
			try {
				java.nio.file.Files.writeString(path, """
					{"shield": {"enabled": true, "y": -0.3},
					 "shield_anim_fix": {"enabled": false},
					 "shield_delay": {"enabled": true}}
					""");
			} catch (java.io.IOException e) {
				throw new java.io.UncheckedIOException(e);
			}

			Modules.ALL.forEach(pl.kerf.project.module.Module::reset);
			pl.kerf.project.config.ConfigManager.load();
			Modules.Shield shield = Modules.SHIELD;
			if (!shield.on() || !shield.position.on() || shield.animFix.on() || !shield.delayFix.on() || Math.abs(shield.transform.y.get() + 0.3) > 1e-6) {
				throw new AssertionError("Migracja modulow tarczy nie przeniosla ustawien");
			}

			pl.kerf.project.config.ConfigManager.save();
		});

		context.runOnClient(client -> {
			Modules.ALL.forEach(pl.kerf.project.module.Module::reset);
			Modules.ALL.forEach(module -> module.setEnabled(true));
			Modules.HEALTH.style.set(0);
			Modules.HITBOXES.mobColor.set(0xFF55FF55);
			Modules.CROSSHAIR.targets.set(1);
			Modules.HIT_COLOR.color.set(0xFF2060FF);
			Modules.HIT_COLOR.opacity.set(60.0);
			Modules.BLOCK_OUTLINE.mode.set(Modules.BlockOutline.MODE_FACE);
			Modules.BLOCK_OUTLINE.color.set(0xFF00FFFF);
			Modules.BLOCK_OUTLINE.fill.set(0x6000FFFF);
			Modules.KEY_OVERLAY.background.set(2);
			// Tweaker i view model zostają na wartościach neutralnych poza tymi, które mają być widać na zrzutach.
			Modules.HUD_TWEAKER.setEnabled(false);
			Modules.VIEW_MODEL.main.scale.set(0.4);
			Modules.SHIELD.position.set(true);
			Modules.SHIELD.transform.y.set(-0.1);
			Modules.SHIELD.transform.scale.set(0.8);
		});

		context.setScreen(() -> new SettingsScreen(null));
		context.takeScreenshot("01_menu_hud");
		context.setScreen(() -> new pl.kerf.project.gui.SetupScreen(null));
		context.waitTicks(3);
		context.takeScreenshot("01n_setup");
		// Duże okno (1920x1080) ze skalą GUI 2: skala menu Auto powiększa menu do 3, lista i strona modułu.
		int guiScaleBefore = context.computeOnClient(client -> client.options.guiScale().get());
		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(client -> {
			client.options.guiScale().set(2);
			//? if <26.1.2 {
			client.resizeDisplay();
			//?} else {
			/*client.resizeGui();
			*///?}
		});
		context.waitTicks(3);
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(3);
		context.takeScreenshot("01h_menu_big");
		//? if <26.3 {
		// Card under the cursor, then held down with the right button (toggles the module) and released.
		context.getInput().setCursorPos(790, 475);
		context.waitTicks(6);
		context.takeScreenshot("01h2_card_hover");
		boolean stopwatch = context.computeOnClient(client -> Modules.STOPWATCH.on());
		context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		context.waitTicks(6);
		context.takeScreenshot("01h3_card_held");
		context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		context.waitTicks(8);
		context.takeScreenshot("01h4_card_released");
		context.runOnClient(client -> {
			expect(Modules.STOPWATCH.on() != stopwatch, "Right click on a card did not toggle the module");
			Modules.STOPWATCH.setEnabled(stopwatch);
		});
		context.getInput().setCursorPos(5, 5);
		//?}
		context.runOnClient(client -> libChecks());
		// Znajomi i okno rozmowy przy różnych skalach GUI (tekst i przyciski nie mogą wychodzić poza panel).
		for (int scale : new int[] {2, 4, 6}) {
			context.runOnClient(client -> {
				client.options.guiScale().set(scale);
				//? if <26.1.2 {
				client.resizeDisplay();
				//?} else {
				/*client.resizeGui();
				*///?}
			});
			context.waitTicks(3);
			context.setScreen(() -> new pl.kerf.project.gui.FriendsScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("01f_party_friends_s" + scale);
			context.setScreen(() -> new pl.kerf.project.gui.FriendChatScreen(null, "00000000000000000000000000000000"));
			context.waitTicks(3);
			context.takeScreenshot("01f_friend_chat_s" + scale);
			// Ta sama rozmowa z długą historią: zawijanie, suwak i dymki przy każdej skali.
			context.runOnClient(client -> seedChat("00000000000000000000000000000000", true));
			context.setScreen(() -> new pl.kerf.project.gui.FriendChatScreen(null, "00000000000000000000000000000000"));
			context.waitTicks(3);
			context.takeScreenshot("01f_friend_chat_msgs_s" + scale);
			context.runOnClient(client -> seedChat("00000000000000000000000000000000", false));
			// Małe ekrany przeniesione na gui/lib: te same zrzuty przed i po porcie.
			context.setScreen(() -> new pl.kerf.project.gui.ShotPickScreen(null, "00000000000000000000000000000000"));
			context.waitTicks(3);
			context.takeScreenshot("01f_shot_pick_s" + scale);
			context.setScreen(() -> new pl.kerf.project.gui.ShotViewScreen(null, new pl.kerf.project.module.PartyShots.Shot("Gracz", "x.png", System.currentTimeMillis())));
			context.waitTicks(3);
			context.takeScreenshot("01f_shot_view_s" + scale);
			context.setScreen(() -> new ColorScreen(null, Modules.HIT_COLOR.color, Modules.HIT_COLOR));
			context.waitTicks(3);
			context.takeScreenshot("01f_color_s" + scale);
			context.setScreen(() -> new pl.kerf.project.gui.ChoiceScreen(null, "Usunąć profil?", "Profil zostanie usunięty razem z ustawieniami modułów. Tej operacji nie da się cofnąć.", java.util.List.of(
				new pl.kerf.project.gui.ChoiceScreen.Choice("Usuń", () -> { }, true), new pl.kerf.project.gui.ChoiceScreen.Choice("Zachowaj", () -> { }, false))));
			context.waitTicks(3);
			context.takeScreenshot("01f_choice_s" + scale);
			if (scale == 2) {
				// gui/lib: animacja otwarcia (zrzut w trakcie i po), potem podgląd układu (Inspector) na tym samym oknie.
				context.runOnClient(client -> pl.kerf.libs.gui.Intro.enabled = true);
				context.setScreen(() -> new pl.kerf.project.gui.ChoiceScreen(null, "Usunąć profil?", "Profil zostanie usunięty razem z ustawieniami modułów. Tej operacji nie da się cofnąć.", java.util.List.of(
					new pl.kerf.project.gui.ChoiceScreen.Choice("Usuń", () -> { }, true), new pl.kerf.project.gui.ChoiceScreen.Choice("Zachowaj", () -> { }, false))));
				context.takeScreenshot("01f_choice_intro_start");
				context.waitTicks(10);
				context.takeScreenshot("01f_choice_intro_end");
				context.runOnClient(client -> {
					pl.kerf.libs.gui.Intro.enabled = false;
					//? if <26.2 {
					var shown = client.screen;
					//?} else {
					/*var shown = client.gui.screen();
					*///?}
					check(pl.kerf.libs.gui.Inspector.roots(shown) >= 1, "Inspector did not track the ChoiceScreen tree");
					pl.kerf.libs.gui.Inspector.forced = true;
				});
				context.waitTicks(2);
				context.takeScreenshot("01f_choice_inspector");
				context.runOnClient(client -> pl.kerf.libs.gui.Inspector.forced = false);
			}
			// Ekrany średniej wielkości przeniesione na gui/lib w fazie 3.
			context.runOnClient(client -> pl.kerf.project.module.FightTracker.addToHistory(new pl.kerf.project.module.FightTracker.Report(
				"Kerfuss_", pl.kerf.project.module.FightTracker.Outcome.LOSS, 20 * 47, 15, 12, 9, 31.0F, 5, 2.74, 2, 37, null)));
			java.util.Map<String, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen>> mid = new java.util.LinkedHashMap<>();
			mid.put("packs", () -> new pl.kerf.project.gui.PackManagerScreen(null));
			mid.put("setup", () -> new pl.kerf.project.gui.SetupScreen(null));
			mid.put("profiles", () -> new pl.kerf.project.gui.ProfilesScreen(null));
			mid.put("sounds", () -> new pl.kerf.project.gui.SoundsScreen(null));
			mid.put("blockexclude", () -> new pl.kerf.project.gui.BlockExcludeScreen(null));
			mid.put("wpicon", () -> new pl.kerf.project.gui.WaypointIconScreen(null, "", value -> { }));
			mid.put("gallery", () -> new pl.kerf.project.gui.GalleryScreen(null));
			mid.put("fightreport", () -> new pl.kerf.project.gui.FightReportScreen(null, pl.kerf.project.module.FightTracker.last()));
			for (var entry : mid.entrySet()) {
				context.setScreen(entry.getValue()::get);
				context.waitTicks(entry.getKey().equals("fightreport") ? 70 : 3);
				context.takeScreenshot("01g_" + entry.getKey() + "_s" + scale);
			}
			context.runOnClient(client -> {
				try {
					var history = pl.kerf.project.module.FightTracker.class.getDeclaredField("HISTORY");
					history.setAccessible(true);
					((java.util.List<?>) history.get(null)).clear();
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
		}

		context.runOnClient(client -> {
			client.options.guiScale().set(2);
			//? if <26.1.2 {
			client.resizeDisplay();
			//?} else {
			/*client.resizeGui();
			*///?}
		});
		// Motyw "Panel": własny ekran menu (siatka kafelków, strona funkcji z suwakami i wyborem trybu).
		int themeBefore = context.computeOnClient(client -> Modules.GUI_THEME.theme.get());
		context.runOnClient(client -> Modules.GUI_THEME.theme.set(pl.kerf.project.gui.PanelScreen.THEME));
		context.setScreen(() -> new pl.kerf.project.gui.PanelScreen(null));
		context.waitTicks(3);
		context.takeScreenshot("01p_panel_grid");
		// Panel z akrylem: szklane okno i karty nad rozmytym światem.
		context.runOnClient(client -> {
			Modules.GUI_THEME.panelAcrylic.set(true);
			Modules.GUI_THEME.sync();
		});
		context.waitTicks(2);
		context.takeScreenshot("01p2_panel_acrylic");
		context.runOnClient(client -> {
			Modules.GUI_THEME.panelAcrylic.set(false);
			Modules.GUI_THEME.sync();
		});
		// Widok Lista w Panelu (ustawienie "Widok modułów").
		context.runOnClient(client -> Modules.GUI_THEME.cardStyle.set(1));
		context.setScreen(() -> new pl.kerf.project.gui.PanelScreen(null));
		context.waitTicks(25);
		context.takeScreenshot("01p3_panel_list");
		context.runOnClient(client -> Modules.GUI_THEME.cardStyle.set(0));
		// Gładka czcionka wyłączona i włączona, potem przewijanie: napisy nie mogą migać między czcionkami.
		context.setScreen(() -> new pl.kerf.project.gui.PanelScreen(null));
		context.waitTicks(25);
		context.runOnClient(client -> Modules.GUI_THEME.smoothFont.set(false));
		context.waitTicks(4);
		context.takeScreenshot("01p4_panel_pixel_font");
		context.runOnClient(client -> Modules.GUI_THEME.smoothFont.set(true));
		for (int i = 0; i < 4; i++) {
			context.runOnClient(client -> {
				//? if <26.2 {
				client.screen.mouseScrolled(0.0, 0.0, 0.0, -1.0);
				//?} else {
				/*client.gui.screen().mouseScrolled(0.0, 0.0, 0.0, -1.0);
				*///?}
			});
			context.waitTick();
			context.takeScreenshot("01p5_panel_scroll_" + i);
		}

		context.waitTicks(20);
		context.takeScreenshot("01p6_panel_scroll_settled");
		context.setScreen(() -> {
			pl.kerf.project.gui.PanelScreen.pending = Modules.MOTION_BLUR;
			return new pl.kerf.project.gui.PanelScreen(null);
		});
		context.waitTicks(3);
		context.takeScreenshot("01q_panel_page");
		context.setScreen(() -> {
			pl.kerf.project.gui.PanelScreen.pending = Modules.HIT_COLOR;
			return new pl.kerf.project.gui.PanelScreen(null);
		});
		context.waitTicks(3);
		context.takeScreenshot("01r_panel_page_modes");
		context.runOnClient(client -> Modules.GUI_THEME.theme.set(themeBefore));
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(3);
		context.runOnClient(client -> Modules.GUI_THEME.cardStyle.set(1));
		context.waitTicks(2);
		context.takeScreenshot("01i_menu_big_list");
		context.runOnClient(client -> Modules.GUI_THEME.cardStyle.set(0));
		context.setScreen(() -> {
			SettingsScreen.select(Modules.ARMOR_HUD);
			return new SettingsScreen(null);
		});
		context.waitTicks(3);
		context.takeScreenshot("01j_menu_big_module");
		// Pasek szybkiego wyboru po lewej: trzy moduły, jeden z nich otwarty.
		context.runOnClient(client -> {
			Modules.GUI_THEME.toggleQuick(Modules.ARMOR_HUD);
			Modules.GUI_THEME.toggleQuick(Modules.HIT_COLOR);
			Modules.GUI_THEME.toggleQuick(Modules.CROSSHAIR);
		});
		context.setScreen(() -> {
			SettingsScreen.select(Modules.ARMOR_HUD);
			return new SettingsScreen(null);
		});
		context.waitTicks(3);
		context.takeScreenshot("01j2_menu_quick_bar");
		context.runOnClient(client -> {
			Modules.GUI_THEME.toggleQuick(Modules.ARMOR_HUD);
			Modules.GUI_THEME.toggleQuick(Modules.HIT_COLOR);
			Modules.GUI_THEME.toggleQuick(Modules.CROSSHAIR);
		});
		// Inne ekrany (tu dźwięki) otwierają się jako strona w tym samym oknie, a nie osobne okno.
		context.setScreen(() -> {
			SettingsScreen.select(null);
			SettingsScreen menu = new SettingsScreen(null);
			return menu;
		});
		context.waitTicks(2);
		context.runOnClient(client -> {
			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			menu.openPageForTest(pl.kerf.project.gui.SoundsScreen::new);
		});
		context.waitTicks(3);
		context.takeScreenshot("01k_menu_big_page");
		// Exclude lista auto clickera: domyślnie pajęczyna wykluczona, klik w siatce dodaje i usuwa blok.
		context.runOnClient(client -> {
			var clicker = Modules.BLOCK_CLICKER;
			if (!clicker.isExcluded(net.minecraft.world.item.Items.COBWEB) || clicker.isExcluded(net.minecraft.world.item.Items.STONE)) {
				throw new AssertionError("Zła domyślna exclude lista: " + clicker.exclude.get());
			}

			clicker.toggleExcluded(net.minecraft.world.item.Items.STONE);
			if (!clicker.isExcluded(net.minecraft.world.item.Items.STONE) || !clicker.excluded().contains("minecraft:cobweb")) {
				throw new AssertionError("Dodanie do exclude listy nie działa: " + clicker.exclude.get());
			}

			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			menu.openPageForTest(pl.kerf.project.gui.BlockExcludeScreen::new);
		});
		context.waitTicks(3);
		context.takeScreenshot("01k2_block_exclude_page");
		context.runOnClient(client -> {
			Modules.BLOCK_CLICKER.toggleExcluded(net.minecraft.world.item.Items.STONE);
			if (Modules.BLOCK_CLICKER.isExcluded(net.minecraft.world.item.Items.STONE) || !Modules.BLOCK_CLICKER.exclude.isDefault()) {
				throw new AssertionError("Usunięcie z exclude listy nie działa: " + Modules.BLOCK_CLICKER.exclude.get());
			}

			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			menu.openPageForTest(pl.kerf.project.gui.SoundsScreen::new);
		});
		context.waitTicks(3);
		settingRowTools(context);
		// Motyw Akryl (domyślny): półprzezroczyste okno nad rozmytym światem.
		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.set(9);
			Modules.GUI_THEME.sync();
		});
		context.setScreen(() -> {
			SettingsScreen.select(null);
			return new SettingsScreen(null);
		});
		context.waitTicks(3);
		context.takeScreenshot("01l_menu_big_acrylic");
		// Profile: nowy profil pamięta swoje ustawienia, przełączanie je podmienia, kod przenosi profil do innej osoby.
		context.runOnClient(client -> {
			var start = pl.kerf.project.config.Profiles.active();
			boolean fpsBefore = Modules.FPS.on();
			var test = pl.kerf.project.config.Profiles.create("Test");
			pl.kerf.project.config.Profiles.switchTo(test);
			Modules.FPS.setEnabled(!fpsBefore);
			pl.kerf.project.config.ConfigManager.save();
			pl.kerf.project.config.Profiles.switchTo(start);
			if (Modules.FPS.on() != fpsBefore) {
				throw new AssertionError("Profile: powrot do pierwszego profilu nie przywrocil ustawien");
			}

			String code = pl.kerf.project.config.Profiles.export(test);
			if (!code.startsWith("AIO2-") || code.length() > 2000) {
				throw new AssertionError("Profile: kod ma zly format albo jest za dlugi (" + code.length() + ")");
			}

			var imported = pl.kerf.project.config.Profiles.importCode(code);
			pl.kerf.project.config.Profiles.switchTo(imported);
			if (Modules.FPS.on() == fpsBefore || !imported.name.startsWith("Test")) {
				throw new AssertionError("Profile: profil z kodu nie ma ustawien nadawcy");
			}

			pl.kerf.project.config.Profiles.switchTo(start);
			try {
				pl.kerf.project.config.Profiles.importCode("AIO1-zepsuty");
				throw new AssertionError("Profile: zly kod powinien zostac odrzucony");
			} catch (IllegalArgumentException expected) {
				// Dobrze: zły kod nie dodaje profilu.
			}
			try {
				pl.kerf.project.config.Profiles.importCode("AIO2-zepsuty");
				throw new AssertionError("Profile: zly kod AIO2 powinien zostac odrzucony");
			} catch (IllegalArgumentException expected) {
				// Dobrze.
			}
			System.out.println("PRESET-CODE-LENGTH " + code.length());

			pl.kerf.project.config.Profiles.delete(imported);
		});
		context.setScreen(() -> {
			SettingsScreen.select(null);
			return new SettingsScreen(null);
		});
		context.waitTicks(2);
		context.runOnClient(client -> {
			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			menu.openPageForTest(pl.kerf.project.gui.ProfilesScreen::new);
		});
		context.waitTicks(3);
		context.takeScreenshot("01m_menu_big_profiles");
		context.runOnClient(client -> {
			for (var profile : java.util.List.copyOf(pl.kerf.project.config.Profiles.all())) {
				if (profile.name.startsWith("Test")) {
					pl.kerf.project.config.Profiles.delete(profile);
				}
			}
		});
		context.getInput().resizeWindow(854, 480);
		context.runOnClient(client -> {
			client.options.guiScale().set(guiScaleBefore);
			//? if <26.1.2 {
			client.resizeDisplay();
			//?} else {
			/*client.resizeGui();
			*///?}
		});
		context.waitTicks(3);
		context.setScreen(() -> {
			SettingsScreen.select(null);
			return new SettingsScreen(null);
		});
		// Styl "Kafelki" i motyw Redstone: dwa rowne przyciski na kazdym kafelku.
		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.set(7);
			Modules.GUI_THEME.cardStyle.set(1);
		});
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(10);
		context.takeScreenshot("01c_menu_tiles_redstone");
		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.set(0);
			Modules.GUI_THEME.cardStyle.set(0);
		});
		context.setScreen(() -> new SettingsScreen(null));
		// Przezroczystosc menu i motyw Szron: mniejsza wartosc musi realnie obnizyc krycie paneli.
		int[] baseAlpha = new int[2];
		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.set(8);
			Modules.GUI_THEME.slabOpacity.set(100.0);
			Modules.GUI_THEME.sync();
			baseAlpha[0] = pl.kerf.libs.theme.Theme.BASE >>> 24;
		});
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(10);
		context.takeScreenshot("01d_menu_frost_100");
		context.runOnClient(client -> {
			Modules.GUI_THEME.slabOpacity.set(50.0);
			Modules.GUI_THEME.sync();
			baseAlpha[1] = pl.kerf.libs.theme.Theme.BASE >>> 24;
		});
		context.waitTicks(5);
		context.takeScreenshot("01e_menu_frost_50");
		if (baseAlpha[1] >= baseAlpha[0] || baseAlpha[1] != Math.round(baseAlpha[0] * 0.5F)) {
			throw new AssertionError("Przezroczystosc menu: 50% powinno obnizyc krycie panelu do polowy: " + baseAlpha[0] + " -> " + baseAlpha[1]);
		}

		context.runOnClient(client -> {
			Modules.GUI_THEME.theme.set(0);
			Modules.GUI_THEME.slabOpacity.reset();
			Modules.GUI_THEME.sync();
		});
		context.setScreen(() -> new SettingsScreen(null));
		// Caly uklad menu z kafelkami (uklad pływajacy), motyw Szron.
		context.runOnClient(client -> {
			Modules.GUI_THEME.layout.set(1);
			Modules.GUI_THEME.cardStyle.set(1);
			Modules.GUI_THEME.theme.set(8);
		});
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(10);
		context.takeScreenshot("01f_menu_floating_tiles");
		context.runOnClient(client -> {
			Modules.GUI_THEME.layout.set(0);
			Modules.GUI_THEME.cardStyle.set(0);
			Modules.GUI_THEME.theme.set(0);
		});
		context.setScreen(() -> new SettingsScreen(null));
		// Ulubione: gwiazdka na module, ulubiony stoi na poczatku listy, zapis w ustawieniach.
		context.runOnClient(client -> {
			Modules.GUI_THEME.toggleFavorite(Modules.HIT_COLOR);
			if (!Modules.GUI_THEME.isFavorite(Modules.HIT_COLOR) || Modules.GUI_THEME.isFavorite(Modules.CROSSHAIR)) {
				throw new AssertionError("Ulubione: Hit Color powinien byc ulubiony, a Crosshair nie");
			}
		});
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(5);
		context.takeScreenshot("01g_menu_favorites");
		context.runOnClient(client -> {
			Modules.GUI_THEME.toggleFavorite(Modules.HIT_COLOR);
			if (Modules.GUI_THEME.isFavorite(Modules.HIT_COLOR)) {
				throw new AssertionError("Ulubione: ponowne klikniecie gwiazdki powinno zdjac ulubiony");
			}
		});
		context.setScreen(() -> new SettingsScreen(null));
		// Pasek przewijania bez kółka myszy: chwyć uchwyt u góry, przeciągnij na dół toru, lista ma się przewinąć do końca.
		double[] bar = context.computeOnClient(client -> {
			//? if <26.2 {
			double[] b = ((SettingsScreen) client.screen).cardScrollbarForTest();
			//?} else {
			/*double[] b = ((SettingsScreen) client.gui.screen()).cardScrollbarForTest();
			*///?}
			double scale = client.getWindow().getGuiScale();
			return new double[] {(b[0] + 1) * scale, (b[1] + 4) * scale, (b[2] - 1) * scale};
		});
		context.getInput().setCursorPos(bar[0], bar[1]);
		//? if <26.3 {
		context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		//?} else {
		/*context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		*///?}
		context.waitTick();
		context.getInput().setCursorPos(bar[0], bar[2]);
		context.waitTicks(3);
		context.takeScreenshot("01b_menu_scrollbar_dragged");
		//? if <26.3 {
		context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		//?}
		//? if <26.2 {
		double scrolled = context.computeOnClient(client -> ((SettingsScreen) client.screen).cardScrollbarForTest()[3]);
		//?}
		//? if >=26.3 {
		/*context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		*///?}
		//? if >=26.2 {
		/*double scrolled = context.computeOnClient(client -> ((SettingsScreen) client.gui.screen()).cardScrollbarForTest()[3]);
		*///?}
		if (scrolled <= 0.0) {
			throw new AssertionError("Pasek przewijania: przeciągnięcie nie przewinęło listy (" + scrolled + ")");
		}
		SettingsScreen.select(Modules.ARMOR_HUD);
		context.setScreen(() -> new SettingsScreen(null));
		context.takeScreenshot("02_module_armor");
		SettingsScreen.select(Modules.ITEM_PREVIEW);
		context.setScreen(() -> new SettingsScreen(null));
		context.takeScreenshot("03_module_items");
		SettingsScreen.select(Modules.HUD_TWEAKER);
		context.setScreen(() -> new SettingsScreen(null));
		context.takeScreenshot("04_module_tweaker");
		context.setScreen(() -> new ColorScreen(null, Modules.HITBOXES.playerColor));
		context.takeScreenshot("05_color");
		context.setScreen(() -> {
			SettingsScreen.select(null);
			return new SettingsScreen(null);
		});
		context.waitTicks(2);
		context.runOnClient(client -> {
			//? if <26.2 {
			SettingsScreen menu = (SettingsScreen) client.screen;
			//?} else {
			/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
			*///?}
			menu.openPageForTest(pl.kerf.project.gui.CrosshairEditorScreen::new);
		});
		context.waitTicks(3);
		context.takeScreenshot("05e_crosshair_page");
		context.setScreen(() -> new ColorScreen(null, Modules.HIT_COLOR.color));
		context.takeScreenshot("05b_hit_color_picker");

		// Wejście przez Mod Menu: przycisk "Mods" na ekranie tytułowym.
		context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
		context.clickScreenButton("modmenu.title");
		context.waitTicks(2);
		context.takeScreenshot("05c_modmenu");
		context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());

		// Nowsza wersja na GitHubie: na dole po lewej wysuwa się powiadomienie (po angielsku).
		if (!pl.kerf.project.UpdateCheck.newer("1.0.10", "1.0.9") || pl.kerf.project.UpdateCheck.newer("1.0.55", "1.0.55") || pl.kerf.project.UpdateCheck.newer("1.0.9", "1.1")) {
			throw new AssertionError("UpdateCheck: zle porownanie wersji");
		}

		context.runOnClient(client -> pl.kerf.project.UpdateCheck.found("1.0.56"));
		context.waitTicks(10);
		context.takeScreenshot("05d_update_notice");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			//? if <26.1.2 {
			enchantPreviewTest(context, singleplayer);
			singleplayer.getClientWorld().waitForChunksRender();
			//?}
			//? if >=26.2 {
			/*singleplayer.getConnection().waitForChunksRender();
			*///?}
			//? if =26.1.2 {
			/*singleplayer.getClientLevel().waitForChunksRender();
			*///?}
			// Tryb "smoke" (-Daio.smoke=true): tylko start gry z innymi modami, wszystkie moduly wlaczone, krotki zrzut.
			if (Boolean.getBoolean("aio.smoke")) {
				context.runOnClient(client -> {
					//? if <26.1.2 {
					for (pl.kerf.project.module.Module module : Modules.ALL) {
					//?} else {
					/*for (Module module : Modules.ALL) {
					*///?}
						module.setEnabled(true);
					}

					Modules.OPTIMIZATION.entityCulling.set(true);
					Modules.OPTIMIZATION.fogOcclusion.set(true);
					Modules.OPTIMIZATION.animateOnlyVisible.set(true);
					Modules.OPTIMIZATION.hudCaching.set(true);
				});
				context.waitTicks(120);
				context.takeScreenshot("smoke");
				return;
			}

			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @p");
			server.runCommand("time set noon");
			server.runCommand("item replace entity @p armor.head with diamond_helmet");
			server.runCommand("item replace entity @p armor.chest with diamond_chestplate[damage=500]");
			server.runCommand("item replace entity @p armor.legs with iron_leggings[damage=100]");
			server.runCommand("item replace entity @p armor.feet with netherite_boots");
			server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
			server.runCommand("item replace entity @p weapon.offhand with shield");
			server.runCommand("give @p totem_of_undying 3");
			server.runCommand("give @p ender_pearl 16");
			server.runCommand("give @p experience_bottle 64");
			server.runCommand("give @p golden_apple 20");
			server.runCommand("give @p cobweb 70");
			server.runCommand("effect give @p strength 60 1");
			server.runCommand("effect give @p speed 8 0");
			server.runCommand("effect give @p fire_resistance 600 0");
			server.runCommand("execute at @p run summon husk ^ ^ ^2.5 {NoAI:1b}");
			server.runCommand("execute at @p run summon pig ^-2 ^ ^4 {NoAI:1b}");
			server.runCommand("execute at @p run summon mannequin ^2 ^ ^4 {CustomName:\"Kerfuss_\",CustomNameVisible:1b}");
			context.waitTicks(30);
			// Toasty zasłaniają prawy górny róg, a tam mają NIE być ikony efektów vanilla (Potion Status je zastępuje).
			//? if <26.2 {
			context.runOnClient(client -> client.getToastManager().clear());
			//?} else {
			/*context.runOnClient(client -> client.gui.toastManager().clear());
			*///?}
			context.waitTick();
			context.takeScreenshot("06_world_hud_combat");
			if (System.getenv("AIO_PROFILE") != null) {
				// Jak na serwerze: tłum graczy z nickami i sercami w polu widzenia.
				for (int i = 0; i < 60; i++) {
					double angle = i * 0.35;
					double radius = 5.0 + i % 6;
					server.runCommand(String.format(java.util.Locale.ROOT, "execute at @p run summon mannequin ~%.2f ~ ~%.2f {CustomName:\"Gracz_%d\",CustomNameVisible:1b}",
						Math.sin(angle) * radius, -Math.abs(Math.cos(angle)) * radius - 2.0, i));
				}

				context.waitTicks(20);
				profile(context);
				server.runCommand("kill @e[type=mannequin,name=!Kerfuss_]");
				context.waitTicks(5);
			}

			// Serca "Pod nickiem" u manekina z podpisem "NPC" pod nickiem: mają zejść pod podpis, nie nachodzić na niego.
			context.runOnClient(client -> Modules.HEALTH.position.set(1));
			context.waitTick();
			context.takeScreenshot("06f_health_below_label");
			context.runOnClient(client -> Modules.HEALTH.position.set(0));
			// Paczka 2: noc z Time & Weather, czarno-biały świat, krzyżyki Light Overlay, timer nad TNT i powiększony item.
			context.runOnClient(client -> {
				Modules.TIME_WEATHER.setEnabled(true);
				Modules.TIME_WEATHER.hour.set(22.0);
				Modules.WORLD_COLOR.setEnabled(true);
				Modules.WORLD_COLOR.saturation.set(0.0);
				Modules.LIGHT_OVERLAY.setEnabled(true);
				Modules.TNT_TIMER.setEnabled(true);
				Modules.ITEM_PHYSICS.setEnabled(true);
				Modules.ITEM_PHYSICS.size.set(180.0);
				client.player.setXRot(18.0F);
			});
			server.runCommand("execute at @p run summon tnt ^1 ^ ^3 {fuse:200,NoGravity:1b}");
			// Itemy tuż przed graczem i bez opóźnienia podniesienia (gracz w kreatywnym i tak je zbierał albo stały poza kadrem).
			server.runCommand("execute at @p run summon item ^-0.9 ^-0.3 ^2.4 {NoGravity:1b,Item:{id:\"minecraft:diamond_sword\",count:1},PickupDelay:32767s,Age:-32768s}");
			server.runCommand("execute at @p run summon item ^0.9 ^-0.3 ^2.4 {NoGravity:1b,Item:{id:\"minecraft:oak_log\",count:3},PickupDelay:32767s,Age:-32768s}");
			context.waitTicks(15);
			context.takeScreenshot("06h_batch2_world");
			context.runOnClient(client -> Modules.ITEM_PHYSICS.mode.set(pl.kerf.project.module.PvpLook.ItemPhysics.MODE_FLAT_2D));
			context.waitTicks(3);
			context.takeScreenshot("06h1_item_flat_2d");
			context.runOnClient(client -> Modules.ITEM_PHYSICS.mode.set(pl.kerf.project.module.PvpLook.ItemPhysics.MODE_PHYSICS));
			context.runOnClient(client -> {
				Modules.WORLD_COLOR.saturation.set(140.0);
				Modules.TIME_WEATHER.hour.set(12.0);
			});
			context.waitTick();
			context.takeScreenshot("06h2_batch2_vivid_noon");
			context.runOnClient(client -> {
				Modules.TIME_WEATHER.setEnabled(false);
				Modules.WORLD_COLOR.setEnabled(false);
				Modules.LIGHT_OVERLAY.setEnabled(false);
				Modules.TNT_TIMER.setEnabled(false);
				Modules.ITEM_PHYSICS.setEnabled(false);
				Modules.ITEM_PHYSICS.size.set(100.0);
				client.player.setXRot(5.0F);
			});
			server.runCommand("kill @e[type=tnt]");
			server.runCommand("kill @e[type=item]");
			// Waypoint: dodany komendą, potem odejście na bok - wiązka, nazwa i dystans mają być widoczne.
			context.runOnClient(client -> client.player.connection.sendCommand("waypoint add Baza"));
			context.waitTick();
			server.runCommand("execute at @p run tp @p ~9 ~ ~9");
			server.runCommand("execute at @p run tp @p ~ ~ ~ facing ~-9 ~ ~-9");
			context.waitTicks(20);
			context.takeScreenshot("06g_waypoint");
			String plus = pl.kerf.project.config.PixelGrid.plus(0xFFFFE030);
			context.runOnClient(client -> { var baza = Modules.WAYPOINTS.here(client).get(0); Modules.WAYPOINTS.create(client, "Skarbiec", baza.x() - 6, baza.y(), baza.z() + 6, 0xFFFF3030, plus); });
			context.waitTicks(5);
			context.takeScreenshot("06g2_waypoint_icon");
			// Edycja waypointa i Hit Color tylko po uderzeniu.
			context.runOnClient(client -> {
				var wp = Modules.WAYPOINTS;
				var first = wp.here(client).get(0);
				String err = wp.update(client, first, "Baza2", first.x(), first.y(), first.z(), 0xFFFF40FF, "");
				if (err != null || wp.here(client).stream().noneMatch(p -> p.name().equals("Baza2") && p.color() == 0xFFFF40FF)) {
					throw new AssertionError("Edycja waypointa nie zadzialala: " + err);
				}

				wp.update(client, wp.here(client).stream().filter(p -> p.name().equals("Baza2")).findFirst().get(), "Baza", first.x(), first.y(), first.z(), first.color(), "");
				var hurt = client.player;
				if (pl.kerf.project.render.HitTracker.recent(hurt)) {
					throw new AssertionError("Hit Color: bez ciosu nie powinno byc uderzenia");
				}

				pl.kerf.project.render.HitTracker.mark(hurt);
				if (!pl.kerf.project.render.HitTracker.recent(hurt)) {
					throw new AssertionError("Hit Color: po ciosie powinno byc uderzenie");
				}
			});
			context.setScreen(() -> new pl.kerf.project.gui.WaypointScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06g3_waypoint_menu");
			context.setScreen(() -> {
				SettingsScreen.select(null);
				return new SettingsScreen(null);
			});
			context.waitTicks(2);
			context.runOnClient(client -> {
				//? if <26.2 {
				SettingsScreen menu = (SettingsScreen) client.screen;
				//?} else {
				/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
				*///?}
				menu.openPageForTest(pl.kerf.project.gui.WaypointScreen::new);
			});
			context.waitTicks(3);
			context.takeScreenshot("06g3b_waypoint_page");
			context.setScreen(() -> new pl.kerf.project.gui.WaypointIconScreen(null, plus, value -> {}));
			context.waitTicks(3);
			context.takeScreenshot("06g4_waypoint_icon_editor");
			context.setScreen(() -> null);
			// Daleki waypoint: wiązka 300 bloków dalej musi być widoczna (wcześniej wypadała za dalekie cięcie kamery).
			server.runCommand("execute at @p run tp @p ~300 ~ ~300 facing ~-300 ~ ~-300");
			context.waitTicks(40);
			context.takeScreenshot("06g5_waypoint_far");
			server.runCommand("execute at @p run tp @p ~-300 ~ ~-300");
			context.waitTicks(20);
			// Item Tracker: diamentowy miecz z Sharpness V i custom item z serwera (nazwa + model). Pasujące itemy na ziemi świecą
			// i mają wiązkę z kryształem; miecz z Sharpness III nie pasuje i nie świeci.
			context.runOnClient(client -> {
				var tracker = Modules.ITEM_TRACKER;
				tracker.setEnabled(true);
				tracker.throughWalls.set(true);
				tracker.entries().clear();
				var sword = tracker.add("minecraft:diamond_sword", "", "", null);
				sword.enchants.put("minecraft:sharpness", 5);
				var key = tracker.add("minecraft:paper", "Klucz do skrzyni", "minecraft:tripwire_hook", null);
				key.color.set(0xFFFF40C0);
				var chestplate = tracker.add("minecraft:diamond_chestplate", "", "", null);
				chestplate.color.set(0xFF40E0FF);
				tracker.heldMode.set(0);
				tracker.save();
				client.player.setXRot(20.0F);
			});
			String sharp5 = "{PickupDelay:32767s,Age:-32768s,Item:{id:\"minecraft:diamond_sword\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:sharpness\":5}}}}";
			server.runCommand("execute at @p run summon item ^-1.2 ^ ^4 " + sharp5);
			server.runCommand("execute at @p run summon item ^-1.5 ^ ^4.3 " + sharp5);
			server.runCommand("execute at @p run summon item ^1.5 ^ ^4 {PickupDelay:32767s,Age:-32768s,Item:{id:\"minecraft:diamond_sword\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:sharpness\":3}}}}");
			server.runCommand("execute at @p run summon item ^0 ^ ^6 {PickupDelay:32767s,Age:-32768s,Item:{id:\"minecraft:paper\",count:3,components:{\"minecraft:custom_name\":\"Klucz do skrzyni\",\"minecraft:item_model\":\"minecraft:tripwire_hook\"}}}");
			// Trzymane itemy: husk z mieczem Sharpness V w ręce świeci w kolorze wpisu, husk z Sharpness III nie.
			server.runCommand("execute at @p run summon husk ^3 ^ ^7 {NoAI:1b,Silent:1b,Tags:[\"aio_held\"],equipment:{mainhand:{id:\"minecraft:diamond_sword\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:sharpness\":5}}}}}");
			server.runCommand("execute at @p run summon husk ^-3 ^ ^7 {NoAI:1b,Silent:1b,Tags:[\"aio_held\"],equipment:{mainhand:{id:\"minecraft:diamond_sword\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:sharpness\":3}}}}}");
			// Husk w diamentowym napierśniku z listy: w trybie "tylko przedmiot" świeci sam napierśnik.
			server.runCommand("execute at @p run summon husk ^0 ^ ^8 {NoAI:1b,Silent:1b,Tags:[\"aio_held\"],equipment:{chest:{id:\"minecraft:diamond_chestplate\",count:1}}}");
			context.waitTicks(30);
			context.runOnClient(client -> {
				var tracker = Modules.ITEM_TRACKER;
				int swordParts = 0;
				int chestParts = 0;
				int wrong = 0;
				for (var entity : client.level.entitiesForRendering()) {
					if (entity instanceof net.minecraft.world.entity.LivingEntity living && living != client.player) {
						int[] parts = tracker.partGlow(living);
						boolean sharp5held = pl.kerf.project.module.ItemTracker.level(living.getMainHandItem(), "minecraft:sharpness") == 5;
						boolean chest = living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);
						expect(!living.isCurrentlyGlowing(), "Item Tracker (tylko przedmiot): cala postac nie powinna swiecic");
						if (sharp5held && parts != null && parts[pl.kerf.project.module.ItemTracker.PART_RIGHT_HAND] != 0 && parts[pl.kerf.project.module.ItemTracker.PART_CHEST] == 0) {
							swordParts++;
						} else if (chest && parts != null && parts[pl.kerf.project.module.ItemTracker.PART_CHEST] != 0 && parts[pl.kerf.project.module.ItemTracker.PART_RIGHT_HAND] == 0) {
							chestParts++;
						} else if (parts != null) {
							wrong++;
						}
					}
				}

				expect(swordParts == 1, "Item Tracker (tylko przedmiot): miecz Sharpness V w rece ma swiecic sam, swieci u " + swordParts);
				expect(chestParts == 1, "Item Tracker (tylko przedmiot): napiersnik z listy ma swiecic sam, swieci u " + chestParts);
				expect(wrong == 0, "Item Tracker (tylko przedmiot): swieci ktos bez itemu z listy");
				// Wpis przypisany do innego serwera nie działa tutaj, przypisany do tego serwera tak.
				var sword = tracker.entries().get(0);
				sword.server = "inny.serwer.example";
				expect(tracker.match(living5(client)) == null, "Item Tracker: wpis z innego serwera nie powinien pasowac");
				sword.server = pl.kerf.project.module.ItemTracker.server(client);
				expect(tracker.match(living5(client)) == sword, "Item Tracker: wpis z tego serwera powinien pasowac");
				sword.server = "";
				var copy = tracker.duplicate(sword);
				expect(tracker.entries().indexOf(copy) == 1 && copy.enchants.equals(sword.enchants), "Item Tracker: duplikat ma byc zaraz pod oryginalem, z enchantami");
				tracker.remove(copy);
			});
			context.takeScreenshot("06t8_item_tracker_part_glow");
			context.runOnClient(client -> Modules.ITEM_TRACKER.heldMode.set(1));
			context.waitTicks(2);
			context.takeScreenshot("06t9_item_tracker_whole_glow");
			context.runOnClient(client -> {
				var tracker = Modules.ITEM_TRACKER;
				int heldLit = 0;
				int heldWrong = 0;
				for (var entity : client.level.entitiesForRendering()) {
					if (entity instanceof net.minecraft.world.entity.LivingEntity living && living != client.player) {
						boolean sharp5held = pl.kerf.project.module.ItemTracker.level(living.getMainHandItem(), "minecraft:sharpness") == 5;
						boolean lit = tracker.glowColor(living) >= 0 && living.isCurrentlyGlowing();
						if (sharp5held && lit) {
							heldLit++;
						} else if (lit && !living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE)) {
							heldWrong++;
						}
					}
				}

				expect(heldLit == 1, "Item Tracker: zombie z mieczem Sharpness V w rece ma swiecic, swieci " + heldLit);
				expect(heldWrong == 0, "Item Tracker: swieci ktos bez itemu z listy (zombie z Sharpness III?)");
				tracker.heldMode.set(0);
			});
			context.runOnClient(client -> {
				var tracker = Modules.ITEM_TRACKER;
				int glowing = 0;
				int sharp3 = 0;
				for (var entity : client.level.entitiesForRendering()) {
					if (entity instanceof net.minecraft.world.entity.item.ItemEntity item) {
						boolean lit = tracker.glowColor(item) >= 0;
						if (lit) {
							glowing++;
						}

						if (pl.kerf.project.module.ItemTracker.level(item.getItem(), "minecraft:sharpness") == 3 && lit) {
							sharp3++;
						}
					}
				}

				expect(glowing == 3, "Item Tracker: maja swiecic 3 itemy (2 miecze Sharpness V i klucz), swieci " + glowing);
				expect(sharp3 == 0, "Item Tracker: miecz z Sharpness III nie powinien swiecic");
				expect(tracker.clusterCount() == 2, "Item Tracker: maja byc 2 skupiska (miecze razem, klucz osobno), jest " + tracker.clusterCount());
				expect(tracker.seen().stream().anyMatch(seen -> seen.name().equals("Klucz do skrzyni") && seen.model().equals("minecraft:tripwire_hook")),
					"Item Tracker: custom item z serwera nie zostal zapamietany");
			});
			context.takeScreenshot("06t_item_tracker_world");
			context.setScreen(() -> new pl.kerf.project.gui.ItemTrackerScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06t2_item_tracker_list");
			context.runOnClient(client -> {
				//? if <26.2 {
				var screen = (pl.kerf.project.gui.ItemTrackerScreen) client.screen;
				//?} else {
				/*var screen = (pl.kerf.project.gui.ItemTrackerScreen) client.gui.screen();
				*///?}
				expect(screen.openEntryMenuForTest(), "Item Tracker: menu pod prawym przyciskiem sie nie otworzylo");
			});
			context.waitTicks(4);
			context.takeScreenshot("06t7_item_tracker_menu");
			// Exclude lista auto clickera w świecie (w 26.x ikony są dopiero tutaj).
			context.setScreen(() -> new pl.kerf.project.gui.BlockExcludeScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06t8_block_exclude_world");
			context.setScreen(() -> new pl.kerf.project.gui.ItemTrackerScreen(null));
			context.waitTicks(2);
			for (int pickMode = 1; pickMode <= 2; pickMode++) {
				int shown = pickMode;
				context.runOnClient(client -> {
					//? if <26.2 {
					var screen = (pl.kerf.project.gui.ItemTrackerScreen) client.screen;
					//?} else {
					/*var screen = (pl.kerf.project.gui.ItemTrackerScreen) client.gui.screen();
					*///?}
					screen.openForTest(shown);
				});
				context.waitTicks(3);
				context.takeScreenshot(shown == 1 ? "06t3_item_tracker_pick_item" : "06t4_item_tracker_pick_enchant");
			}

			context.runOnClient(client -> {
				//? if <26.2 {
				var screen = (pl.kerf.project.gui.ItemTrackerScreen) client.screen;
				//?} else {
				/*var screen = (pl.kerf.project.gui.ItemTrackerScreen) client.gui.screen();
				*///?}
				screen.openForTest(3);
			});
			context.waitTicks(3);
			context.takeScreenshot("06t5_item_tracker_axe_enchants");
			// Ramka w ekwipunku na mieczu z listy i item w ramce na ścianie (np. sklep na serwerze) świecący jak item na ziemi.
			server.runCommand("give @p diamond_sword[enchantments={sharpness:5}]");
			server.runCommand("execute at @p run summon item_frame ^ ^1 ^3 {Fixed:1b,Facing:2b,Item:{id:\"minecraft:diamond_sword\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:sharpness\":5}}}}");
			context.waitTicks(5);
			context.runOnClient(client -> {
				boolean frameLit = false;
				for (var entity : client.level.entitiesForRendering()) {
					if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame && Modules.ITEM_TRACKER.glowColor(frame) >= 0) {
						frameLit = true;
					}
				}

				expect(frameLit, "Item Tracker: ramka z mieczem Sharpness V powinna swiecic");
			});
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(3);
			context.takeScreenshot("06t6_item_tracker_inventory");
			server.runCommand("kill @e[type=item_frame]");
			server.runCommand("clear @p diamond_sword[enchantments={sharpness:5}]");

			context.setScreen(() -> null);
			server.runCommand("kill @e[type=item]");
			server.runCommand("kill @e[tag=aio_held]");
			context.runOnClient(client -> {
				Modules.ITEM_TRACKER.setEnabled(false);
				client.player.setXRot(5.0F);
			});
			context.waitTicks(2);
			// Notatki bez party: notatka osobista powstaje, nie idzie do nikogo i od razu zapisuje się w ustawieniach.
			context.runOnClient(client -> {
				var party = Modules.PARTY;
				party.setEnabled(true);
				if (party.inParty()) {
					throw new AssertionError("Notatki osobiste: test zaczyna sie bez party");
				}

				var own = party.notes.create("Lista zakupow\n- [ ] Diamenty 64\n- [x] Perly");
				if (own == null || !own.local || !party.notes.canEdit(own)) {
					throw new AssertionError("Notatki osobiste: bez party nie da sie stworzyc notatki");
				}

				party.notes.togglePin(own);
				var saved = party.settings.stream().filter(s -> s.key.equals("personal_notes")).findFirst().get();
				if (!String.valueOf(saved.get()).contains(own.id) || !String.valueOf(saved.get()).contains("Lista zakupow")) {
					throw new AssertionError("Notatki osobiste: notatka nie zapisala sie w ustawieniach");
				}
			});
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null, 1, false));
			context.waitTicks(3);
			context.takeScreenshot("06p_notes_personal");
			context.setScreen(() -> null);
			// Party: Bob (symulowany) przyjmuje zaproszenie, udostępnia waypoint, przysyła notatkę w dwóch kawałkach
			// i nazwę serwera z innego lobby. Wiadomości idą tą samą drogą co z czatu.
			context.runOnClient(client -> {
				var party = Modules.PARTY;
				party.setEnabled(true);
				invited("Bob");
				party.receive(client, "Bob whispers to you: [aio]acc ~Bob", "Bob");
				if (!party.inParty() || !party.isLeader(client)) {
					throw new AssertionError("Party: Bob nie dolaczyl");
				}

				var baza = Modules.WAYPOINTS.here(client).get(0);
				party.receive(client, "[aio]wp " + pl.kerf.project.module.Party.encode("Kopalnia Boba") + " " + (baza.x() + 4) + " " + baza.y() + " " + (baza.z() - 5)
					+ " " + 0xFF55FF55 + " " + baza.dim() + " - ~Bob", "Bob");
				if (Modules.WAYPOINTS.here(client).stream().noneMatch(p -> p.name().equals("Kopalnia Boba") && "Bob".equals(p.sharedBy()))) {
					throw new AssertionError("Party: waypoint od Boba nie dotarl");
				}

				String data = pl.kerf.project.module.Party.encode("Bob\n**Plan** na baze 120 64 -300\n- [x] Zebrac zelazo\n- [ ] {#E5675F}Enchant{/} miecza\n- [ ] Kerfuss_ robi farme");
				int half = data.length() / 2;
				party.receive(client, "[aio]nt abc123 1000 0 2 " + data.substring(0, half) + " ~Bob", "Bob");
				party.receive(client, "[aio]nt abc123 1000 1 2 " + data.substring(half) + " ~Bob", "Bob");
				var note = party.notes.get("abc123");
				if (note == null || !note.author.equals("Bob") || note.tasks()[0] != 1 || note.tasks()[1] != 3) {
					throw new AssertionError("Party: notatka od Boba nie zlozyla sie z kawalkow");
				}

				// Bob nie może zmienić cudzej notatki (nie jest jej autorem ani leaderem).
				var mine = party.notes.create("Moja notatka\n- [ ] test");
				String fake = pl.kerf.project.module.Party.encode(client.player.getName().getString() + "\nPodmiana");
				party.receive(client, "[aio]nt " + mine.id + " " + (mine.updated + 5) + " 0 1 " + fake + " ~Bob", "Bob");
				if (!mine.text.startsWith("Moja notatka")) {
					throw new AssertionError("Party: Bob podmienil cudza notatke");
				}

				String label = pl.kerf.project.module.Party.hypixelLabel("{\"server\":\"mini12C\",\"gametype\":\"BEDWARS\",\"mode\":\"BEDWARS_EIGHT_ONE\",\"map\":\"Lighthouse\"}");
				if (!label.equals("Bedwars Eight One (mini12C)")) {
					throw new AssertionError("Party: zla nazwa serwera z /locraw: " + label);
				}

				party.receive(client, "[aio]srv " + pl.kerf.project.module.Party.encode(label) + " ~Bob", "Bob");
				if (!party.isElsewhere("Bob") || !party.serverOf("Bob").equals(label)) {
					throw new AssertionError("Party: Bob powinien byc na innym serwerze sieci");
				}

				party.notes.togglePin(note);
				Modules.NOTES.setEnabled(true);
				var skarbiec = Modules.WAYPOINTS.here(client).stream().filter(p -> p.name().equals("Skarbiec")).findFirst().get();
				Modules.WAYPOINTS.toggleHidden(skarbiec);
			});
			context.waitTicks(3);
			context.takeScreenshot("06p0_notes_hud");
			context.setScreen(() -> new pl.kerf.project.gui.WaypointScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06p1_waypoints_party_eye");
			// Party List na HUD: główki i nicki członków party (ty i Bob).
			context.runOnClient(client -> Modules.PARTY_LIST.setEnabled(true));
			context.setScreen(() -> null);
			context.waitTicks(3);
			context.takeScreenshot("06p1b_party_list_hud");
			context.runOnClient(client -> Modules.PARTY_LIST.setEnabled(false));
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null, 0, false));
			context.waitTicks(3);
			context.takeScreenshot("06p2_party_members");
			context.setScreen(() -> {
				SettingsScreen.select(null);
				return new SettingsScreen(null);
			});
			context.waitTicks(2);
			context.runOnClient(client -> {
				//? if <26.2 {
				SettingsScreen menu = (SettingsScreen) client.screen;
				//?} else {
				/*SettingsScreen menu = (SettingsScreen) client.gui.screen();
				*///?}
				menu.openPageForTest(pl.kerf.project.gui.PartyScreen::new);
			});
			context.waitTicks(3);
			context.takeScreenshot("06p2b_party_page");
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null, 1, false));
			context.waitTicks(3);
			context.takeScreenshot("06p3_party_notes");
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null, 1, true));
			context.waitTicks(3);
			context.takeScreenshot("06p4_party_note_editor");
			// Dostęp: autor daje Bobowi prawo zmieniania swojej notatki; lista pokazuje Boba z kratką.
			context.runOnClient(client -> {
				var notes = Modules.PARTY.notes;
				var mine = notes.all().stream().filter(n -> n.author.equals(client.player.getName().getString())).findFirst().get();
				notes.setEditor(mine, "Bob", true);
				if (!mine.editors.contains("Bob") || !notes.canManage(mine)) {
					throw new AssertionError("Party: dostep do notatki nie zadzialal");
				}

				// Bob z dostępem może już zmienić treść.
				String edit = pl.kerf.project.module.Party.encode(mine.author + "|Bob\nZmiana od Boba");
				Modules.PARTY.receive(client, "[aio]nt " + mine.id + " " + (mine.updated + 5) + " 0 1 " + edit + " ~Bob", "Bob");
				if (!mine.text.equals("Zmiana od Boba")) {
					throw new AssertionError("Party: Bob z dostepem nie mogl zmienic notatki");
				}
			});
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null, 1, false).access());
			context.waitTicks(3);
			context.takeScreenshot("06p4b_party_note_access");
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null, 2, false));
			context.waitTicks(3);
			context.takeScreenshot("06p5_party_shots");
			context.setScreen(() -> new pl.kerf.project.gui.ShotPickScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06p6_shot_pick");
			context.setScreen(() -> null);
			// Screen od Boba: Bob go usuwa, więc znika też u nas (bez pobierania obrazka, bez sieci).
			context.runOnClient(client -> {
				var shots = Modules.PARTY.shots;
				Modules.PARTY.receive(client, "[aio]ss zz9abc.png ~Bob", "Bob");
				if (shots.all().stream().noneMatch(s -> s.file().equals("zz9abc.png") && s.from().equals("Bob"))) {
					throw new AssertionError("Party: screen od Boba nie dotarl");
				}

				Modules.PARTY.receive(client, "[aio]sd zz9abc.png ~Bob", "Bob");
				if (shots.all().stream().anyMatch(s -> s.file().equals("zz9abc.png"))) {
					throw new AssertionError("Party: usuniecie screena przez autora nie dotarlo");
				}
			});
			context.runOnClient(client -> {
				// Cofnięcie udostępnienia: Bob cofa swój waypoint, a nasz udostępniony przełącza się z powrotem.
				var kopalnia = Modules.WAYPOINTS.here(client).stream().filter(p -> p.name().equals("Kopalnia Boba")).findFirst().get();
				Modules.PARTY.receive(client, "[aio]wpd " + kopalnia.x() + " " + kopalnia.y() + " " + kopalnia.z() + " " + kopalnia.dim() + " ~Bob", "Bob");
				if (Modules.WAYPOINTS.here(client).stream().anyMatch(p -> p.name().equals("Kopalnia Boba"))) {
					throw new AssertionError("Party: cofniecie udostepnienia przez Boba nie dotarlo");
				}

				var baza = Modules.WAYPOINTS.here(client).get(0);
				if (!Modules.WAYPOINTS.share(baza) || !Modules.WAYPOINTS.isShared(baza) || Modules.WAYPOINTS.share(baza) || Modules.WAYPOINTS.isShared(baza)) {
					throw new AssertionError("Party: udostepnij / cofnij nie przelacza sie");
				}

				var skarbiec = Modules.WAYPOINTS.here(client).stream().filter(p -> p.name().equals("Skarbiec")).findFirst().get();
				Modules.WAYPOINTS.toggleHidden(skarbiec);
				Modules.WAYPOINTS.here(client).stream().filter(p -> p.fromParty()).toList().forEach(Modules.WAYPOINTS::delete);
				Modules.PARTY.leave();
				Modules.NOTES.setEnabled(false);
			});
			// Układy HUD: koordynaty pionowo, efekty mikstur poziomo.
			context.runOnClient(client -> {
				Modules.COORDINATES.layout.set(1);
				Modules.POTION_STATUS.layout.set(1);
				Modules.CLOCK_12H.set(1);
			});
			context.waitTick();
			context.takeScreenshot("06h_hud_layouts");
			// Hotbar 2 px wyżej; Armor HUD i Item Preview (przyklejone do dołu) jadą razem z nim.
			context.runOnClient(client -> {
				Modules.HUD_TWEAKER.setEnabled(true);
				Modules.HUD_TWEAKER.lift.set(2.0);
			});
			context.waitTick();
			context.takeScreenshot("06i_hotbar_lift");
			// Styl HUD (zaokrąglone rogi, nawiasy) i klikanie przycisków odtwarzacza przy otwartym czacie.
			context.runOnClient(client -> {
				Modules.FPS.rounding.set(4.0);
				Modules.FPS.brackets.set(true);
				Modules.MEDIA.hideIdle.set(false);
				pl.kerf.project.media.MediaSession.lastCommand = null;
			});
			context.waitTick();
			context.takeScreenshot("06j_hud_style");
			context.getInput().pressKey(options -> options.keyChat);
			context.waitTicks(5);
			for (int i = 0; i < 3; i++) {
				int index = i;
				double[] at = context.computeOnClient(client -> {
					float[] b = Modules.MEDIA.buttonRect(index);
					double scale = client.getWindow().getGuiScale();
					return new double[] {(b[0] + b[2] / 2.0) * scale, (b[1] + b[3] / 2.0) * scale};
				});
				context.getInput().setCursorPos(at[0], at[1]);
				//? if <26.3 {
				context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
				//?} else {
				/*context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
				*///?}
				context.waitTicks(2);
				String sent = pl.kerf.project.media.MediaSession.lastCommand;
				String expected = new String[] {"prev", "toggle", "next"}[index];
				if (!expected.equals(sent)) {
					throw new AssertionError("Przycisk odtwarzacza " + expected + " nie zadzialal po kliknieciu, ostatnie polecenie: " + sent);
				}
			}

			context.takeScreenshot("06k_media_buttons");
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			//?} else {
			/*context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			*///?}
			// Ten sam odtwarzacz ma zostać widoczny i klikalny w ekwipunku.
			context.runOnClient(client -> pl.kerf.project.media.MediaSession.lastCommand = null);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);
			context.takeScreenshot("06l_media_in_inventory");
			double[] play = context.computeOnClient(client -> {
				float[] b = Modules.MEDIA.buttonRect(1);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(b[0] + b[2] / 2.0) * scale, (b[1] + b[3] / 2.0) * scale};
			});
			context.getInput().setCursorPos(play[0], play[1]);
			//? if <26.3 {
			context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			//?} else {
			/*context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			*///?}
			context.waitTicks(2);
			if (!"toggle".equals(pl.kerf.project.media.MediaSession.lastCommand)) {
				throw new AssertionError("Odtwarzacz nie reaguje na klik w ekwipunku");
			}

			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			//?} else {
			/*context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			*///?}
			// Marker: środkowy przycisk myszy w ziemię przed sobą; ma się pojawić (i wysłać się do party, której tu nie ma).
			server.runCommand("execute at @p run tp @p ~ ~ ~ ~ 25");
			context.waitTicks(5);
			//? if <26.3 {
			context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
			//?} else {
			/*context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE);
			*///?}
			context.waitTicks(10);
			context.takeScreenshot("06m_marker");
			// Sounds: głośność jednego dźwięku po nazwie i ekran z listą.
			context.runOnClient(client -> {
				Modules.SOUNDS.set("minecraft:entity.player.hurt", 50);
				if (Math.abs(Modules.SOUNDS.multiplier(net.minecraft.resources.Identifier.parse("minecraft:entity.player.hurt")) - 0.5F) > 1e-6) {
					throw new AssertionError("Sounds: mnoznik glosnosci nie dziala");
				}
			});
			context.setScreen(() -> new pl.kerf.project.gui.SoundsScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06n_sounds");
			context.runOnClient(client -> Modules.SOUNDS.set("minecraft:entity.player.hurt", 100));
			// Survival: ekwipunek i statystyki narzędzia na ekranie, blokada slotu, zoom bez klawisza nie rusza FOV.
			context.setScreen(() -> null);
			context.runOnClient(client -> {
				Modules.INVENTORY_VIEWER.setEnabled(true);
				Modules.TOOLS_STATS.setEnabled(true);
				Modules.DEATH_COUNTER.setEnabled(true);
				Modules.LOCK_ITEMS.setEnabled(true);
				net.minecraft.world.entity.player.Inventory inventory = client.player.getInventory();
				inventory.setItem(10, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 5));
				inventory.setItem(11, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 3));
				net.minecraft.world.item.ItemStack pick = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
				pick.setDamageValue(300);
				inventory.setItem(0, pick);
				inventory.setSelectedSlot(0);
				for (net.minecraft.world.inventory.Slot slot : client.player.inventoryMenu.slots) {
					if (slot.container == inventory && slot.getContainerSlot() == 10) {
						Modules.LOCK_ITEMS.toggle(slot);
						if (!Modules.LOCK_ITEMS.guardClick(client.player, slot.index, 0, "THROW")) {
							throw new AssertionError("Lock Items: zablokowany slot da sie wyrzucic");
						}
					}
				}

				if (Modules.ZOOM.apply(70.0F) != 70.0F) {
					throw new AssertionError("Zoom: FOV zmienia sie bez zoomu");
				}

				zoomCurve();

				// Hooki świata: ukrywanie roślin i szkła oraz ochrona narzędzia przy małej wytrzymałości.
				Modules.HIDE_FOLIAGE.setEnabled(true);
				Modules.CLEAR_GLASS.setEnabled(true);
				Modules.ANTI_BREAK.setEnabled(true);
				net.minecraft.world.level.block.state.BlockState grass = net.minecraft.world.level.block.Blocks.SHORT_GRASS.defaultBlockState();
				net.minecraft.world.level.block.state.BlockState glass = net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState();
				net.minecraft.world.level.block.state.BlockState stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
				if (grass.getRenderShape() != net.minecraft.world.level.block.RenderShape.INVISIBLE || glass.getRenderShape() != net.minecraft.world.level.block.RenderShape.INVISIBLE
					|| stone.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) {
					throw new AssertionError("Hide Foliage / Clear Glass: zly render shape");
				}

				net.minecraft.world.item.ItemStack worn = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
				if (Modules.ANTI_BREAK.protects(worn)) {
					throw new AssertionError("Anti Break: chroni nowe narzedzie");
				}

				worn.setDamageValue(worn.getMaxDamage() - 1);
				if (!Modules.ANTI_BREAK.protects(worn)) {
					throw new AssertionError("Anti Break: nie chroni narzedzia z 1 uzyciem");
				}

				Modules.HIDE_FOLIAGE.setEnabled(false);
				Modules.CLEAR_GLASS.setEnabled(false);
				Modules.ANTI_BREAK.setEnabled(false);
			});
			context.waitTicks(5);
			context.takeScreenshot("06v_survival_hud");
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitTicks(5);
			context.takeScreenshot("06v2_lock_items_inventory");
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			//?} else {
			/*context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			*///?}
			context.runOnClient(client -> {
				Modules.CUSTOM_HEALTH.setEnabled(true);
				Modules.CUSTOM_HEALTH.color.set(0xFF3070FF);
				Modules.CUSTOM_HUNGER.setEnabled(true);
				Modules.CUSTOM_HUNGER.color.set(0xFFB040FF);
				Modules.CUSTOM_XP.setEnabled(true);
				Modules.CUSTOM_XP.color.set(0xFFFF4080);
			});
			context.waitTicks(3);
			context.takeScreenshot("06w_hud_colors");
			context.runOnClient(client -> {
				Modules.CUSTOM_HEALTH.setEnabled(false);
				Modules.CUSTOM_HUNGER.setEnabled(false);
				Modules.CUSTOM_XP.setEnabled(false);
				Modules.INVENTORY_VIEWER.setEnabled(false);
				Modules.TOOLS_STATS.setEnabled(false);
				Modules.DEATH_COUNTER.setEnabled(false);
				Modules.LOCK_ITEMS.setEnabled(false);
			});
			// Na własne ryzyko: Freelook zapisuje stan włączenia tylko przy ustawieniu "Zapamiętuj ryzykowne moduły".
			context.runOnClient(client -> {
				Modules.GUI_THEME.rememberRisky.set(false);
				Modules.FREELOOK.setEnabled(true);
				if (Modules.FREELOOK.write().get("enabled").getAsBoolean()) {
					throw new AssertionError("Freelook nie powinien zapisywac wlaczenia bez zgody na ryzyko");
				}

				Modules.GUI_THEME.rememberRisky.set(true);
				if (!Modules.FREELOOK.write().get("enabled").getAsBoolean()) {
					throw new AssertionError("Freelook powinien zapisac wlaczenie po zgodzie na ryzyko");
				}

				com.google.gson.JsonObject saved = Modules.FREELOOK.write();
				Modules.FREELOOK.setEnabled(false);
				Modules.FREELOOK.read(saved);
				Modules.FREELOOK.applyRemembered();
				if (!Modules.FREELOOK.on()) {
					throw new AssertionError("Freelook powinien wrocic wlaczony po restarcie");
				}

				Modules.FREELOOK.setEnabled(false);
				Modules.GUI_THEME.rememberRisky.set(false);
			});
			context.setScreen(() -> null);
			// Party client-side: zaproszenie, rola, głosowanie o koordynatach, menu i marker od członka.
			context.runOnClient(client -> {
				// Zaproszenie od obcego (nie ma go w znajomych) znika z czatu i nie trafia do zaproszeń.
				fakeFriends("Alice", "kozlie");
				if (!Modules.PARTY.receive(client, "Mallory whispers to you: [aio]inv 1 1.0.82 Kerf Client mod: party invite (install the Kerf Client mod to accept)", "Mallory")) {
					throw new AssertionError("Zaproszenie od obcego powinno byc ukryte w czacie");
				}

				if (Modules.PARTY.pendingInvites().containsKey("Mallory")) {
					throw new AssertionError("Party: zaproszenie od kogos spoza znajomych nie powinno przejsc");
				}

				fakeFriends("Alice", "kozlie");
				if (!Modules.PARTY.receive(client, "Alice whispers to you: [aio]inv", "Alice")) {
					throw new AssertionError("Wiadomosc moda powinna byc ukryta w czacie");
				}

				client.player.connection.sendCommand("mparty accept Alice");
				fakeFriends();
			});
			context.waitTicks(3);
			context.runOnClient(client -> {
				// Alice (leader) przysyła opis party: ona, ja i Bob z rangą Inviter.
				Modules.PARTY.receive(client, "[aio]state 0 Alice:L Player0:M Bob:I", "Alice");
				if (!Modules.PARTY.inParty() || Modules.PARTY.myRole(client) != pl.kerf.project.module.Party.Role.MEMBER) {
					throw new AssertionError("Party: po state od leadera powinienem byc czlonkiem");
				}

				// Obcy nie zmieni stanu party.
				Modules.PARTY.receive(client, "[aio]state 0 Mallory:L Player0:L", "Mallory");
				if (Modules.PARTY.myRole(client) != pl.kerf.project.module.Party.Role.MEMBER) {
					throw new AssertionError("Party: state od obcego nie powinien dzialac");
				}

				Modules.PARTY.receive(client, "[aio]vote 1 coords", "Alice");
				if (Modules.PARTY.vote() == null) {
					throw new AssertionError("Party: powinno trwac glosowanie");
				}
			});
			context.waitTicks(3);
			context.takeScreenshot("06p_party_vote_popup");
			// Okienko glosowania w stylu z gry (oryginalna tekstura i z texturepacka), skaluje sie razem z elementem.
			context.runOnClient(client -> Modules.PARTY.voteStyle.set(1));
			context.waitTicks(3);
			context.takeScreenshot("06p2_vote_vanilla_gui");
			context.runOnClient(client -> Modules.PARTY.voteStyle.set(2));
			context.waitTicks(3);
			context.takeScreenshot("06p3_vote_resourcepack_gui");
			context.runOnClient(client -> Modules.PARTY.voteStyle.set(0));
			context.runOnClient(client -> {
				Modules.PARTY.answer(true);
				if (Modules.PARTY.vote().myAnswer == null || !Modules.PARTY.vote().myAnswer) {
					throw new AssertionError("Party: moja odpowiedz tak nie zostala zapisana");
				}

				Modules.PARTY.receive(client, "[aio]end 1 ok", "Alice");
				Modules.PARTY.receive(client, "[aio]state 1 Alice:L Player0:M Bob:I", "Alice");
				Modules.PARTY.receive(client, "[aio]pos 10.0 64.0 -5.0 overworld", "Bob");
				if (!Modules.PARTY.coordsEnabled() || Modules.PARTY.positionOf("Bob") == null || Modules.PARTY.vote() != null) {
					throw new AssertionError("Party: koordynaty powinny byc wlaczone po glosowaniu");
				}
			});
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06q_party_menu");
			context.runOnClient(client -> {
				//? if <26.2 {
				var screen = (pl.kerf.project.gui.PartyScreen) client.screen;
				//?} else {
				/*var screen = (pl.kerf.project.gui.PartyScreen) client.gui.screen();
				*///?}
				expect(screen.openMemberMenuForTest(), "Party: menu czlonka sie nie otworzylo");
			});
			context.waitTicks(4);
			context.takeScreenshot("06q4_party_member_menu");
			// Ekrany z treścią zależną od świata (party, waypointy, celownik) przy skali GUI 2/4/6: baza do porównań przy portach na gui/lib.
			for (int tabIndex = 0; tabIndex < 4; tabIndex++) {
				int tabValue = tabIndex;
				scaleShots(context, "party_tab" + tabIndex, () -> {
					if (tabValue == 3) {
						return new pl.kerf.project.gui.FriendsScreen(null);
					}

					try {
						var tab = pl.kerf.project.gui.PartyScreen.class.getDeclaredField("tab");
						tab.setAccessible(true);
						tab.setInt(null, tabValue);
					} catch (ReflectiveOperationException e) {
						throw new IllegalStateException(e);
					}

					return new pl.kerf.project.gui.PartyScreen(null);
				});
			}

			scaleShots(context, "waypoints", () -> new pl.kerf.project.gui.WaypointScreen(null));
			// Menu pod prawym przyciskiem na waypoincie (edytuj, kordy, ukryj, udostępnij, usuń).
			context.setScreen(() -> new pl.kerf.project.gui.WaypointScreen(null));
			context.waitTicks(3);
			context.runOnClient(client -> {
				//? if <26.2 {
				var shown = client.screen;
				//?} else {
				/*var shown = client.gui.screen();
				*///?}
				if (shown instanceof pl.kerf.project.gui.WaypointScreen waypoints) {
					waypoints.openMenuForTest();
				}
			});
			context.waitTicks(4);
			context.takeScreenshot("06r_waypoint_menu");
			context.setScreen(() -> new pl.kerf.project.gui.WaypointScreen(null));
			context.waitTicks(3);
			context.runOnClient(client -> {
				//? if <26.2 {
				var shown = client.screen;
				//?} else {
				/*var shown = client.gui.screen();
				*///?}
				((pl.kerf.project.gui.WaypointScreen) shown).invalidForTest();
			});
			context.waitTicks(3);
			context.takeScreenshot("06r2_waypoint_invalid");
			scaleShots(context, "crosshair", () -> new pl.kerf.project.gui.CrosshairEditorScreen(null));
			// Motyw "Ocean": ekrany party i waypointów mają brać kolory z ustawień motywu.
			context.runOnClient(client -> {
				Modules.GUI_THEME.theme.set(5);
				Modules.GUI_THEME.sync();
			});
			context.setScreen(() -> new pl.kerf.project.gui.PartyScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06q2_party_menu_ocean");
			context.setScreen(() -> new pl.kerf.project.gui.WaypointScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("06q3_waypoint_menu_ocean");
			context.runOnClient(client -> {
				Modules.GUI_THEME.theme.set(0);
				Modules.GUI_THEME.sync();
			});
			context.setScreen(() -> null);
			context.runOnClient(client -> {
				// Obcy gracz nie moze stawiac markerow u nas, czlonek party moze.
				int before = Modules.MARKERS.markerCount();
				Modules.PARTY.receive(client, "[aio]m 1.0 -60.0 1.0 overworld minecraft:stone -", "Mallory");
				if (Modules.MARKERS.markerCount() != before) {
					throw new AssertionError("Marker od obcego gracza nie powinien sie pojawic");
				}

				Modules.PARTY.receive(client, "[aio]m 1.0 -60.0 1.0 overworld minecraft:stone -", "Alice");
				if (Modules.MARKERS.markerCount() != before + 1) {
					throw new AssertionError("Marker od czlonka party powinien sie pojawic");
				}

				// Echo wlasnej wiadomosci (serwer odsyla ja klikajacemu, a nadawca z serwera wskazuje odbiorce) nie moze dac markera.
				int afterAlice = Modules.MARKERS.markerCount();
				Modules.PARTY.receive(client, "You whisper to Alice: [aio]m 30.0 -60.0 30.0 overworld minecraft:dirt - ~Player0", "Alice");
				Modules.PARTY.receive(client, "[aio]m 40.0 -60.0 40.0 overworld minecraft:dirt - ~Bob", "Alice");
				if (Modules.MARKERS.markerCount() != afterAlice) {
					throw new AssertionError("Party: echo wlasnej wiadomosci albo wiadomosc z cudzym nickiem nie moze dac markera");
				}

				Modules.PARTY.receive(client, "[aio]m 50.0 -60.0 50.0 overworld minecraft:dirt - ~Alice", "Alice");
				if (Modules.MARKERS.markerCount() != afterAlice + 1) {
					throw new AssertionError("Party: wiadomosc z poprawnym nickiem nadawcy powinna dac marker");
				}
			});
			double[] ahead = context.computeOnClient(client -> {
				net.minecraft.world.phys.Vec3 p = client.player.position().add(client.player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0).normalize().scale(6.0));
				return new double[] {p.x, p.y, p.z};
			});
			server.runCommand(String.format(java.util.Locale.ROOT, "summon pig %.1f %.1f %.1f {NoAI:1b,Tags:[\"aio_target\"]}", ahead[0], ahead[1], ahead[2]));
			context.waitTicks(10);
			// Klient nie zna tagów komend, więc świnię (tę przy punkcie ahead) szukamy po typie i odległości.
			java.util.UUID pigId = context.computeOnClient(client -> {
				net.minecraft.world.entity.Entity best = null;
				double bestDistance = Double.MAX_VALUE;
				for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
					double distance = entity.distanceToSqr(ahead[0], ahead[1], ahead[2]);
					//? if <26.2 {
					if (entity.getType() == net.minecraft.world.entity.EntityType.PIG && distance < bestDistance) {
					//?} else {
					/*if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals("pig") && distance < bestDistance) {
					*///?}
						best = entity;
						bestDistance = distance;
					}
				}

				return best.getUUID();
			});
			context.runOnClient(client -> Modules.PARTY.receive(client, "[aio]m 0.0 -59.0 0.0 overworld minecraft:pig " + pigId, "Alice"));
			context.waitTicks(5);
			context.takeScreenshot("06o_entity_marker");
			int withPig = context.computeOnClient(client -> Modules.MARKERS.markerCount());
			server.runCommand("kill " + pigId);
			context.waitTicks(10);
			int afterKill = context.computeOnClient(client -> Modules.MARKERS.markerCount());
			if (afterKill != withPig - 1) {
				throw new AssertionError("Marker na mobie powinien zniknac razem z mobem: " + withPig + " -> " + afterKill);
			}

			context.runOnClient(client -> client.player.connection.sendCommand("mparty leave"));
			context.waitTicks(3);
			context.runOnClient(client -> {
				var party = Modules.PARTY;
				if (party.inParty()) {
					throw new AssertionError("Party: po leave nie powinienem byc w party");
				}

				// Teraz ja prowadze: zapraszam Zed, on akceptuje, nadaje mu range, glosowanie, kick.
				invited("Zed");
				party.receive(client, "[aio]acc", "Zed");
				if (!party.isLeader(client) || !party.roles().containsKey("Zed")) {
					throw new AssertionError("Party: po acc powinienem byc leaderem z Zed w party");
				}

				if (party.roles().get("Zed") != pl.kerf.project.module.Party.Role.INVITER) {
					throw new AssertionError("Party: a new member may invite");
				}

				party.setCoords(true);
				if (party.vote() == null) {
					throw new AssertionError("Party: leader powinien rozpoczac glosowanie");
				}

				party.receive(client, "[aio]ans " + party.vote().id + " y", "Zed");
				if (!party.coordsEnabled()) {
					throw new AssertionError("Party: komplet glosow tak powinien wlaczyc koordynaty");
				}

				party.kick("Zed");
				if (party.roles().containsKey("Zed")) {
					throw new AssertionError("Party: Zed powinien byc wyrzucony");
				}

				party.leave();
			});
			context.waitTicks(3);
			presenceTour(context);
			serverTour(context);
			// The party never writes to the chat of the server: a player who is not a friend online cannot be invited, positions and messages wait for the relay.
			context.runOnClient(client -> {
				var party = Modules.PARTY;
				expect(!party.invite("Qux"), "party: only a friend who is online can be invited");
				// Not Zed: the same message twice within 0.7 s counts once.
				invited("Wes");
				party.receive(client, "[aio]acc", "Wes");
				party.receive(client, "[aio]zzz 1 2 3", "Wes");
				expect(party.roles().containsKey("Wes"), "party: Wes joined");
				party.setCoords(true);
				party.receive(client, "[aio]ans " + party.vote().id + " y", "Wes");
				expect(party.coordsEnabled(), "party: coordinates on");
			});
			context.waitTicks(260);
			context.runOnClient(client -> {
				Modules.PARTY.leave();
				expect(PARTY_COMMANDS.isEmpty(), "party: sent through the chat of the server " + PARTY_COMMANDS);
				client.player.connection.sendCommand("msg Qux [aio]check");
				expect(PARTY_COMMANDS.size() == 1, "party: the check above does not see commands");
				PARTY_COMMANDS.clear();
			});
			// Jak wyglada czat: widok osoby BEZ moda (surowa wiadomosc) oraz komunikaty moda u zapraszajacego i zaproszonego.
			context.runOnClient(client -> {
				//? if <26.2 {
				var chat = client.gui.getChat();
				//?} else {
				/*var chat = client.gui.hud.getChat();
				*///?}
				chat.clearMessages(false);
				fakeFriends("Alice", "kozlie");
				Modules.PARTY.receive(client, "Alice whispers to you: [aio]inv 1 1.0.31 Kerf Client mod: party invite (install the Kerf Client mod to accept)", "Alice");
				fakeFriends();
			});
			context.waitTicks(3);
			context.takeScreenshot("06r_party_chat_messages");
		// Formaty wiadomosci prywatnych z prawdziwych serwerow (strefa.gg): nadawca tylko w polu ~Nick, dopiski serwera po wiadomosci.
		context.runOnClient(client -> {
			var party = Modules.PARTY;
			party.setEnabled(true);
			fakeFriends("Alice", "kozlie");
			party.receive(client, "\n WIADOMOŚĆ PRYWATNA\n kozlie napisał do Ciebie:\n [aio]inv 1 1.0.45+1.21.11 Kerf Client mod: party invite (install the Kerf Client mod to accept) ~kozlie\n [ ✉ KLIKNIJ ] albo /r <wiadomosc>\n", null);
			if (!party.pendingInvites().containsKey("kozlie")) {
				throw new AssertionError("Party: zaproszenie od kozlie (format strefa.gg) powinno byc rozpoznane po polu ~Nick");
			}

			// Blad komendy z serwera nie moze byc uznany za zaproszenie.
			int count = party.pendingInvites().size();
			party.receive(client, "Unknown or incomplete command. See below for error\n/msg kozlie [aio]inv 1 1.0.45+1.21.11 Kerf Client mod: party invite (install the Kerf Client mod to accept) ~Kerfuss_<--[HERE]", null);
			if (party.pendingInvites().size() != count) {
				throw new AssertionError("Party: blad komendy z serwera nie jest zaproszeniem");
			}

			fakeFriends();
		});
			//? if <26.1.2 {
			// Marker ma stac na bloku przy kazdym FOV (np. zoomie): zloty blok i marker na jego srodku, zrzut przy FOV 70 i 30.
			double[] gold = context.computeOnClient(client -> {
				net.minecraft.world.phys.Vec3 f = client.player.getViewVector(1.0F);
				double fl = Math.sqrt(f.x * f.x + f.z * f.z);
				double fx = f.x / fl;
				double fz = f.z / fl;
				return new double[] {Math.floor(client.player.getX() + fx * 8 - fz * 1.5), Math.floor(client.player.getY()), Math.floor(client.player.getZ() + fz * 8 + fx * 1.5)};
			//?} else {
			/*context.runOnClient(client -> {
				Modules.FPS.rounding.set(0.0);
				Modules.FPS.brackets.set(false);
			*///?}
			});
			//? if <26.1.2 {
			server.runCommand(String.format(java.util.Locale.ROOT, "setblock %d %d %d gold_block", (int) gold[0], (int) gold[1], (int) gold[2]));
			context.waitTicks(10);
			context.runOnClient(client -> {
				client.player.setXRot(5.0F);
				Modules.MARKERS.receive("Tester", new String[] {"m", String.valueOf(gold[0] + 0.5), String.valueOf(gold[1] + 0.5), String.valueOf(gold[2] + 0.5), "overworld", "minecraft:gold_block", "-"});
			});
			context.waitTicks(5);
			context.takeScreenshot("06s_marker_fov70");
			context.runOnClient(client -> client.options.fov().set(30));
			context.waitTicks(5);
			context.takeScreenshot("06s2_marker_fov30");
			context.runOnClient(client -> client.options.fov().set(70));
			//?}
			// Glowy czlonkow party na ekranie: Bob 30 blokow przed graczem (z koordynat party), glowa i odleglosc pod nia.
			context.runOnClient(client -> {
				net.minecraft.world.phys.Vec3 f = client.player.getViewVector(1.0F);
				double fl = Math.sqrt(f.x * f.x + f.z * f.z);
				try {
					var names = pl.kerf.project.module.Party.class.getDeclaredField("rejoinNames");
					var at = pl.kerf.project.module.Party.class.getDeclaredField("rejoinAt");
					names.setAccessible(true);
					at.setAccessible(true);
					((java.util.Set<String>) names.get(Modules.PARTY)).add("Alice");
					at.setLong(Modules.PARTY, System.currentTimeMillis());
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}

				Modules.PARTY.receive(client, "[aio]state 1 Alice:L Player0:M Bob:I", "Alice");
				Modules.PARTY.receive(client, String.format(java.util.Locale.ROOT, "[aio]pos %.1f %.1f %.1f overworld",
					client.player.getX() + f.x / fl * 30, client.player.getY(), client.player.getZ() + f.z / fl * 30), "Bob");
				client.player.setXRot(0.0F);
			});
			context.waitTicks(10);
			context.takeScreenshot("06u_party_head");
			// HUD Caching w swiecie (bez otwartego ekranu): kilka klatek pod rzad, HUD ma byc caly w kazdej.
			context.runOnClient(client -> {
				Modules.OPTIMIZATION.setEnabled(true);
				Modules.OPTIMIZATION.hudCaching.set(true);
			});
			context.waitTicks(10);
			context.takeScreenshot("06x_hud_cache_world_1");
			context.waitTicks(1);
			context.takeScreenshot("06x_hud_cache_world_2");
			context.waitTicks(3);
			context.takeScreenshot("06x_hud_cache_world_3");
			context.runOnClient(client -> Modules.OPTIMIZATION.hudCaching.set(false));
			context.waitTicks(3);
			//? if >=26.1.2 {
			/*context.takeScreenshot("06x_hud_cache_off");
			*///?}
			context.runOnClient(client -> Modules.PARTY.leave());
			//? if <26.1.2 {
			// HUD Caching: HUD ma wygladac tak samo (zrzut), a gra nie moze sie wywrocic.
			context.runOnClient(client -> Modules.OPTIMIZATION.hudCaching.set(true));
			context.waitTicks(20);
			context.takeScreenshot("06w_hud_cache_on");
			context.runOnClient(client -> Modules.OPTIMIZATION.hudCaching.set(false));
			context.waitTicks(5);
			context.takeScreenshot("06w2_hud_cache_off");
			//?}
			// Locator Bar: waypoint przed graczem, kierunek na srodku, nick, w obu trybach (pasek lokalizacji i na pasku XP).
			context.runOnClient(client -> {
				//? if <26.1.2 {
				var config = new net.minecraft.world.waypoints.Waypoint.Icon();
				config.color = java.util.Optional.of(0x55FF55);
				//?} else {
				/*var icon = new net.minecraft.world.waypoints.Waypoint.Icon();
				icon.color = java.util.Optional.of(0x55FF55);
				*///?}
				float yaw = client.player.getYRot();
				client.player.connection.getWaypointManager().trackWaypoint(
					//? if <26.1.2 {
					net.minecraft.world.waypoints.TrackedWaypoint.setAzimuth(java.util.UUID.nameUUIDFromBytes("aio-test".getBytes()), config, (float) Math.toRadians(yaw + 20.0F)));
					//?} else {
					/*net.minecraft.world.waypoints.TrackedWaypoint.setAzimuth(java.util.UUID.nameUUIDFromBytes("aio-test".getBytes()), icon, (float) Math.toRadians(yaw + 20.0F)));
					*///?}
				Modules.LOCATOR_BAR.setEnabled(true);
				Modules.LOCATOR_BAR.direction.set(true);
				Modules.LOCATOR_BAR.names.set(2);
			});
			context.waitTicks(5);
			context.takeScreenshot("06t_locator_bar");
			context.runOnClient(client -> Modules.LOCATOR_BAR.xpBar.set(true));
			context.waitTicks(5);
			context.takeScreenshot("06t2_locator_on_xp");
			context.runOnClient(client -> {
				Modules.LOCATOR_BAR.xpBar.set(false);
				Modules.LOCATOR_BAR.setEnabled(false);
			});
			// Beacon na markerze: slup swiatla o grubosci hitboxa gracza, widoczny z bliska i z daleka.
			context.runOnClient(client -> {
				Modules.MARKERS.beacon.set(true);
				client.player.setXRot(-10.0F);
			});
			context.waitTicks(5);
			context.takeScreenshot("06s3_marker_beacon");
			context.runOnClient(client -> Modules.MARKERS.beacon.set(false));
			// Motion Blur: kamera obraca się co tick, więc klatka zrzutu ma ruch niezależnie od tego, czy wersja gry
			// bierze obrót z tej, czy z poprzedniej klatki; ręka (rysowana później) zostaje ostra.
			context.runOnClient(client -> Modules.MOTION_BLUR.setEnabled(true));
			for (int i = 0; i < 3; i++) {
				context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 6.0F));
				context.waitTick();
			}

			context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 6.0F));
			context.takeScreenshot("06y_motion_blur");
			context.runOnClient(client -> Modules.MOTION_BLUR.setEnabled(false));
			for (int i = 0; i < 3; i++) {
				context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 6.0F));
				context.waitTick();
			}

			context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 6.0F));
			context.takeScreenshot("06y2_motion_blur_off");
			// HUD Tweaker -> Tab List: lista przesunięta w dół i powiększona. W singlu z jednym graczem lista się nie pokazuje,
			// chyba że scoreboard ma cel na liście, więc dodajemy go na chwilę.
			server.runCommand("scoreboard objectives add aio_tab dummy");
			server.runCommand("scoreboard objectives setdisplay list aio_tab");
			boolean[] tweakerWas = new boolean[1];
			context.runOnClient(client -> {
				tweakerWas[0] = Modules.HUD_TWEAKER.on();
				Modules.HUD_TWEAKER.setEnabled(true);
				Modules.HUD_TWEAKER.tablist.y.set(60.0);
				Modules.HUD_TWEAKER.tablist.scale.set(1.5);
				client.options.keyPlayerList.setDown(true);
			});
			context.waitTicks(3);
			context.takeScreenshot("06z_tab_list_tweaked");
			context.runOnClient(client -> {
				client.options.keyPlayerList.setDown(false);
				Modules.HUD_TWEAKER.tablist.y.reset();
				Modules.HUD_TWEAKER.tablist.scale.reset();
				Modules.HUD_TWEAKER.setEnabled(tweakerWas[0]);
			});
			server.runCommand("scoreboard objectives remove aio_tab");
			// Powrot do party po rozlaczeniu: pamietany czlonek moze przyslac opis party bez zaproszenia, obcy nie.
			context.runOnClient(client -> {
				try {
					var party = Modules.PARTY;
					var names = pl.kerf.project.module.Party.class.getDeclaredField("rejoinNames");
					var at = pl.kerf.project.module.Party.class.getDeclaredField("rejoinAt");
					names.setAccessible(true);
					at.setAccessible(true);
					@SuppressWarnings("unchecked")
					java.util.Set<String> remembered = (java.util.Set<String>) names.get(party);
					remembered.add("Alice");
					at.setLong(party, System.currentTimeMillis());
					party.receive(client, "[aio]state 0 Mallory:L Player0:M", "Mallory");
					if (party.inParty()) {
						throw new AssertionError("Party: obcy nie moze dolaczyc nas do party po rozlaczeniu");
					}

					party.receive(client, "[aio]state 0 Alice:L Player0:M", "Alice");
					if (!party.inParty() || !party.isOnline("Alice")) {
						throw new AssertionError("Party: po powrocie opis party od pamietanego czlonka powinien zostac przyjety");
					}

					party.leave();
					// Po wyjściu z party notatki party znikają, a osobista zostaje (razem z przypięciem).
					var personal = party.notes.all().stream().filter(n -> n.local).findFirst().orElse(null);
					if (personal == null || !party.notes.isPinned(personal) || party.notes.all().stream().anyMatch(n -> !n.local)) {
						throw new AssertionError("Notatki osobiste: po wyjsciu z party osobista powinna zostac, a party zniknac");
					}

					party.notes.delete(personal);
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}
			});
			// Animate Only Visible Textures: animowana tekstura (magma) jest "widoczna" tylko, gdy patrzysz na jej blok.
			// Z VulkanMod opcja jest zablokowana (inny renderer fragmentów), wtedy nie sprawdzamy jej działania.
			// Texture Downscaler: sprite bloku z oryginalnych tekstur ma po wczytaniu rozmiar z ustawienia (mixin + wybór paczki).
			context.runOnClient(client -> {
				Modules.OPTIMIZATION.vanillaTextureSize.set(3);
				com.mojang.blaze3d.platform.NativeImage image = new com.mojang.blaze3d.platform.NativeImage(16, 16, false);
				for (int y = 0; y < 16; y++) {
					for (int x = 0; x < 16; x++) {
						image.setPixel(x, y, 0xFF336699);
					}
				}

				var contents = new net.minecraft.client.renderer.texture.SpriteContents(net.minecraft.resources.Identifier.withDefaultNamespace("block/stone"),
					new net.minecraft.client.resources.metadata.animation.FrameSize(16, 16), image);
				int w = contents.width();
				int h = contents.height();
				contents.close();
				// Zanim tick zdąży przeładować tekstury, wracamy do wartości wyjściowej.
				Modules.OPTIMIZATION.vanillaTextureSize.set(0);
				if (w != 8 || h != 8) {
					throw new AssertionError("Texture Downscaler: sprite 16x16 przy ustawieniu 8x8 ma " + w + "x" + h);
				}
			});

			boolean animateLocked = Modules.OPTIMIZATION.animateOnlyVisible.lockReason() != null;
			context.runOnClient(client -> Modules.OPTIMIZATION.animateOnlyVisible.set(true));
			double[] magma = context.computeOnClient(client -> {
				net.minecraft.world.phys.Vec3 f = client.player.getViewVector(1.0F);
				double fl = Math.sqrt(f.x * f.x + f.z * f.z);
				return new double[] {Math.floor(client.player.getX() + f.x / fl * 70), Math.floor(client.player.getY()), Math.floor(client.player.getZ() + f.z / fl * 70)};
			});
			server.runCommand(String.format(java.util.Locale.ROOT, "setblock %d %d %d magma_block", (int) magma[0], (int) magma[1], (int) magma[2]));
			// Opcja wlaczona w tym tescie przebudowuje swiat; czekamy, az fragmenty beda gotowe.
			context.waitTicks(80);
			//? if <26.1.2 {
			singleplayer.getClientWorld().waitForChunksRender();
			//?}
			//? if >=26.2 {
			/*singleplayer.getConnection().waitForChunksRender();
			*///?}
			//? if =26.1.2 {
			/*singleplayer.getClientLevel().waitForChunksRender();
			*///?}
			java.util.Set<String> inView = context.computeOnClient(client -> pl.kerf.project.render.AnimatedSprites.visiblePaths());
			if (!animateLocked && (inView == null || !inView.contains("block/magma"))) {
				//? if =1.21.11 || =26.1.2 || =26.3 {
				throw new AssertionError("Animate Only Visible: magma przed graczem powinno byc widoczne: " + inView);
				//?} else {
				/*throw new 
				AssertionError("Animate Only Visible: magma przed graczem powinno byc widoczne: " + inView);
				*///?}
			}

			context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 180.0F));
			context.waitTicks(30);
			int skippedBefore = pl.kerf.project.render.AnimatedSprites.skipped;
			context.waitTicks(40);
			java.util.Set<String> behind = context.computeOnClient(client -> pl.kerf.project.render.AnimatedSprites.visiblePaths());
			if (!animateLocked && (behind == null || behind.contains("block/magma"))) {
				throw new AssertionError("Animate Only Visible: magma za plecami nie powinno byc widoczne: " + behind);
			}

			if (!animateLocked && pl.kerf.project.render.AnimatedSprites.skipped <= skippedBefore) {
				throw new AssertionError("Animate Only Visible: wysylka niewidocznej animacji powinna byc pomijana");
			}

			context.runOnClient(client -> {
				client.player.setYRot(client.player.getYRot() + 180.0F);
				Modules.OPTIMIZATION.animateOnlyVisible.set(false);
			});
			context.waitTicks(20);
			context.runOnClient(client -> {
				//? if <26.1.2 {
				Modules.FPS.rounding.set(0.0);
				Modules.FPS.brackets.set(false);
			});
			context.runOnClient(client -> {
				//?}
				Modules.HUD_TWEAKER.lift.set(0.0);
				Modules.HUD_TWEAKER.setEnabled(false);
			});
			context.runOnClient(client -> {
				Modules.COORDINATES.layout.set(0);
				Modules.POTION_STATUS.layout.set(0);
				Modules.CLOCK_12H.set(0);
			});
			// Sprint/Sneak Status z włączonym Toggle Sprint.
			context.runOnClient(client -> client.options.toggleSprint().set(true));
			context.getInput().pressKey(options -> options.keySprint);
			context.waitTicks(2);
			context.takeScreenshot("06g_sprint_status");
			context.getInput().pressKey(options -> options.keySprint);
			context.runOnClient(client -> client.options.toggleSprint().set(false));

			// HUD moda nie może świecić nad otwartym ekranem (ekwipunek) - powinien zniknąć.
			//? if <26.2 {
			context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
			//?} else {
			/*context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
			*///?}
			context.waitTicks(2);
			context.takeScreenshot("06a_inventory_no_mod_hud");
			//? if <26.2 {
			context.runOnClient(client -> client.setScreen(null));
			//?} else {
			/*context.runOnClient(client -> client.gui.setScreen(null));
			*///?}

			// Drugi styl: zbroja i liczniki zwykłe, mikstury w panelach z ekwipunku.
			context.runOnClient(client -> {
				Modules.ARMOR_HUD.style.set(0);
				Modules.ITEM_PREVIEW.style.set(0);
				Modules.POTION_STATUS.style.set(1);
			});
			context.waitTick();
			context.takeScreenshot("06b_style_swap");
			// Trzeci styl: Resourcepack GUI (tekstury z atlasu, czyli z texture packa); bez packa wygląda jak oryginał.
			context.runOnClient(client -> {
				Modules.ARMOR_HUD.style.set(2);
				Modules.ITEM_PREVIEW.style.set(2);
				Modules.POTION_STATUS.style.set(2);
			});
			context.waitTick();
			context.takeScreenshot("06c_style_resourcepack");
			context.runOnClient(client -> {
				Modules.ARMOR_HUD.style.set(1);
				Modules.ITEM_PREVIEW.style.set(1);
				Modules.POTION_STATUS.style.set(0);
			});

			// HUD moda skaluje się razem z GUI Scale gry.
			for (int scale : new int[] {1, 3}) {
				context.runOnClient(client -> {
					client.options.guiScale().set(scale);
					//? if <26.1.2 {
					client.resizeDisplay();
					//?} else {
					/*client.resizeGui();
					*///?}
				});
				context.waitTick();
				context.takeScreenshot("06c_gui_scale_" + scale);
				if (scale == 1) {
					// Duża rozdzielczość GUI: menu z prawym panelem podglądu (najpierw kafelki, potem otwarte ustawienia).
					context.runOnClient(client -> SettingsScreen.select(Modules.ARMOR_HUD));
					context.setScreen(() -> new SettingsScreen(null));
					context.waitTick();
					context.takeScreenshot("06d_menu_large_settings");
					// Po zamknięciu panelu (Esc) i bez najechania prawy panel ma pokazać podpowiedź, nie ostatni moduł.
					context.getInput().setCursorPos(0, 0);
					//? if <26.3 {
					context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
					//?} else {
					/*context.getInput().pressKey(InputConstants.KEY_ESCAPE);
					*///?}
					context.waitTicks(2);
					context.takeScreenshot("06e_menu_large_no_hover");
					//? if <26.2 {
					context.runOnClient(client -> client.setScreen(null));
					//?} else {
					/*context.runOnClient(client -> client.gui.setScreen(null));
					*///?}
				}
			}

			context.runOnClient(client -> {
				client.options.guiScale().set(0);
				//? if <26.1.2 {
				client.resizeDisplay();
				//?} else {
				/*client.resizeGui();
				*///?}
			});

			server.runCommand("damage @e[type=husk,limit=1] 1");
			context.waitTicks(3);
			context.takeScreenshot("07_hit_color");
			// Hit Color z bliska: osobny mob tuż przed kamerą, kolor na 100%, żeby było widać, że tekstura overlay się podmieniła.
			float[] pitchWas = new float[1];
			context.runOnClient(client -> {
				pitchWas[0] = client.player.getXRot();
				Modules.HIT_COLOR.setEnabled(true);
				Modules.HIT_COLOR.color.set(0xFF2060FF);
				Modules.HIT_COLOR.opacity.set(100.0);
				Modules.HIT_COLOR.behavior.set(0);
				client.player.setXRot(10.0F);
			});
			server.runCommand("execute at @p run summon zombie ^ ^ ^3 {NoAI:1b,PersistenceRequired:1b,Tags:[\"aio_hit\"],Rotation:[180f,0f]}");
			context.waitTicks(3);
			server.runCommand("damage @e[tag=aio_hit,limit=1] 1 minecraft:player_attack by @p");
			context.waitTicks(2);
			context.takeScreenshot("07h_hit_color_close");
			server.runCommand("kill @e[tag=aio_hit]");
			context.runOnClient(client -> {
				Modules.HIT_COLOR.opacity.set(60.0);
				client.player.setXRot(pitchWas[0]);
			});

			// Fight Report liczy tylko graczy: walka z mobem (golem za plecami, husk z przodu zostaje do zrzutów hitboxów)
			// nie może dać raportu.
			server.runCommand("execute at @p run summon iron_golem ^ ^ ^-2 {NoAI:1b,DeathLootTable:\"minecraft:empty\"}");
			context.waitTicks(10);
			attackTwice(context, entity -> entity instanceof net.minecraft.world.entity.animal.golem.IronGolem);
			// Reach Display: golem stoi 2 bloki za graczem (szerokość 1.4), więc od oczu do hitboxa wychodzi ok. 1.3 bloku.
			double reach = context.computeOnClient(client -> pl.kerf.project.hud.ReachHud.lastDistance());
			if (!(reach > 0.8 && reach < 2.0)) {
				throw new AssertionError("Reach Display: zla odleglosc trafienia " + reach);
			}
			server.runCommand("kill @e[type=iron_golem]");
			context.waitTicks(10);
			if (context.computeOnClient(client -> pl.kerf.project.module.FightTracker.last()) != null) {
				throw new AssertionError("Fight Report: walka z mobem dala raport");
			}
			// Fight Report: zabojstwo bez statusu smierci i bez zdrowia (serwery praktyk) rozpoznane z komunikatu na czacie.
			int fightsBefore = context.computeOnClient(client -> pl.kerf.project.module.FightTracker.history().size());
			context.runOnClient(client -> {
				for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
					if (entity.getName().getString().equals("Kerfuss_") && entity instanceof net.minecraft.world.entity.LivingEntity) {
						pl.kerf.project.module.FightTracker.attack(client, entity);
						break;
					}
				}

				pl.kerf.project.module.FightTracker.chat("Kerfuss_ was slain by Player0");
			});
			context.waitTicks(3);
			context.runOnClient(client -> {
				var history = pl.kerf.project.module.FightTracker.history();
				if (history.size() != fightsBefore + 1 || history.get(0).outcome() != pl.kerf.project.module.FightTracker.Outcome.WIN) {
					throw new AssertionError("Fight Report: komunikat o zabojstwie powinien dac wygrana, a jest: " + (history.isEmpty() ? "brak" : history.get(0).outcome()));
				}
			});

			// Walka z postacią gracza (manekin): dwa ciosy, manekin ginie = wygrana, raport 2 z 2.
			server.runCommand("execute at @p run summon mannequin ^ ^ ^-2 {CustomName:\"Rywal_\"}");
			context.waitTicks(10);
			attackTwice(context, entity -> "Rywal_".equals(entity.getName().getString()));
			server.runCommand("kill @e[type=mannequin,name=Rywal_]");
			context.waitTicks(10);
			pl.kerf.project.module.FightTracker.Report report = context.computeOnClient(client -> pl.kerf.project.module.FightTracker.last());
			if (report == null || report.outcome() != pl.kerf.project.module.FightTracker.Outcome.WIN
				|| report.attempts() != 2 || report.landed() != 2 || report.damage() <= 0.0F || report.bestCombo() != 2) {
				throw new AssertionError("Fight Report: zly raport po walce: " + report);
			}

			// Serwer bez prawdziwego HP przeciwnika: sam sygnał śmierci (status 3) też ma dać wygraną, nie "Undecided".
			server.runCommand("execute at @p run summon mannequin ^ ^ ^-2 {CustomName:\"Rywal2_\"}");
			context.waitTicks(10);
			attackTwice(context, entity -> "Rywal2_".equals(entity.getName().getString()));
			context.runOnClient(client -> {
				for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
					if ("Rywal2_".equals(entity.getName().getString())) {
						pl.kerf.project.module.FightTracker.died(entity);
					}
				}
			});
			context.waitTicks(2);
			pl.kerf.project.module.FightTracker.Report statusWin = context.computeOnClient(client -> pl.kerf.project.module.FightTracker.last());
			server.runCommand("kill @e[type=mannequin,name=Rywal2_]");
			context.waitTicks(5);
			if (statusWin == null || !"Rywal2_".equals(statusWin.opponent()) || statusWin.outcome() != pl.kerf.project.module.FightTracker.Outcome.WIN) {
				throw new AssertionError("Fight Report: smierc ze statusu 3 nie dala wygranej: " + statusWin);
			}

			// Fight Report trener: ciosy bez sprintu i bez spadania nie liczą się jako sprint ani kryt.
			if (report.sprintHits() != 0 || report.crits() != 0 || report.fullCharge() < 1 || report.fullCharge() > report.attempts()) {
				throw new AssertionError("Fight Report: zle statystyki trenera: " + report);
			}

			// Enemy Info: manekin z tarczą i siłą przed graczem. Efekt z cząsteczek, zielona tarcza, potem zbita i zjedzone jabłko.
			// Zbroja w różnym stanie: hełm cały (bez koloru), napierśnik ~81%, spodnie ~30%, buty ~11%.
			server.runCommand("execute at @p run summon mannequin ^ ^ ^4 {CustomName:\"Rywal3_\",CustomNameVisible:1b,equipment:{offhand:{id:\"minecraft:shield\",count:1},"
				+ "head:{id:\"minecraft:diamond_helmet\",count:1},chest:{id:\"minecraft:diamond_chestplate\",count:1,components:{\"minecraft:damage\":100}},"
				+ "legs:{id:\"minecraft:diamond_leggings\",count:1,components:{\"minecraft:damage\":347}},feet:{id:\"minecraft:diamond_boots\",count:1,components:{\"minecraft:damage\":382}}}}");
			server.runCommand("effect give @e[type=mannequin,name=Rywal3_] strength 60 0");
			// Przodem do gracza, żeby tarcza w lewej ręce była widoczna na zrzucie.
			server.runCommand("execute as @e[type=mannequin,name=Rywal3_] at @s run tp @s ~ ~ ~ facing entity @p");
			// Kamera prosto na manekina i ukryty czat, żeby nie zasłaniał tarczy (F1 chowa też nicki, więc nie on).
			float[] enemyPitch = new float[1];
			var chatWas = new net.minecraft.world.entity.player.ChatVisiblity[1];
			boolean[] markersWas = new boolean[1];
			context.runOnClient(client -> {
				enemyPitch[0] = client.player.getXRot();
				client.player.setXRot(0.0F);
				chatWas[0] = client.options.chatVisibility().get();
				client.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
				markersWas[0] = Modules.MARKERS.on();
				Modules.MARKERS.setEnabled(false);
			});
			context.waitTicks(15);
			int rivalId = context.computeOnClient(client -> {
				Modules.ENEMY_INFO.setEnabled(true);
				net.minecraft.world.entity.LivingEntity rival = null;
				for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
					if ("Rywal3_".equals(entity.getName().getString()) && entity instanceof net.minecraft.world.entity.LivingEntity living) {
						rival = living;
					}
				}

				if (rival == null) {
					throw new AssertionError("Enemy Info: brak manekina Rywal3_");
				}

				var effects = pl.kerf.project.module.EnemyInfo.effects(rival);
				if (!effects.contains(net.minecraft.world.effect.MobEffects.STRENGTH)) {
					throw new AssertionError("Enemy Info: nie wykryto siły z cząsteczek: " + effects);
				}

				// Gotowa tarcza: zielony model i nic przy nicku (bez efektów i jabłka wiersz jest pusty).
				Modules.ENEMY_INFO.buffs.set(false);
				if (Modules.ENEMY_INFO.shieldTint(rival, rival.getOffhandItem()) != Modules.ENEMY_INFO.ready.argb()) {
					throw new AssertionError("Enemy Info: gotowa tarcza nie jest zielona: " + Integer.toHexString(Modules.ENEMY_INFO.shieldTint(rival, rival.getOffhandItem())));
				}

				if (Modules.ENEMY_INFO.label(rival) != null) {
					throw new AssertionError("Enemy Info: wiersz przy nicku bez jabłka i efektów: " + Modules.ENEMY_INFO.label(rival).getString());
				}

				Modules.ENEMY_INFO.buffs.set(true);
				return rival.getId();
			});
			context.waitTicks(5);
			context.takeScreenshot("07n_enemy_shield_ready");
			context.runOnClient(client -> {
				var rival = (net.minecraft.world.entity.LivingEntity) client.level.getEntity(rivalId);
				Modules.ENEMY_INFO.buffs.set(false);
				Modules.ENEMY_INFO.shieldDisabled(rival);
				Modules.ENEMY_INFO.ate(rival, false);
				if (Modules.ENEMY_INFO.shieldLeft(rival) < 90 || Modules.ENEMY_INFO.gappleLeft(rival) < 2300) {
					throw new AssertionError("Enemy Info: brak odliczania tarczy albo jabłka");
				}

				if (Modules.ENEMY_INFO.shieldTint(rival, rival.getOffhandItem()) != Modules.ENEMY_INFO.disabled.argb()) {
					throw new AssertionError("Enemy Info: zbita tarcza nie jest czerwona: " + Integer.toHexString(Modules.ENEMY_INFO.shieldTint(rival, rival.getOffhandItem())));
				}

				// Jabłko i regeneracja to ikony (o = obiekt), za nimi czas.
				String text = labelShape(Modules.ENEMY_INFO.label(rival));
				if (!text.equals("o2:00 o5.0s")) {
					throw new AssertionError("Enemy Info: zla etykieta po zbiciu tarczy i jabłku: " + text);
				}

				// Odliczanie tarczy przy nicku jest opcjonalne (domyślnie wyłączone).
				Modules.ENEMY_INFO.shield.set(true);
				text = labelShape(Modules.ENEMY_INFO.label(rival));
				Modules.ENEMY_INFO.shield.set(false);
				if (!text.equals(pl.kerf.project.Lang.t("Tarcza ") + "5.0s o2:00 o5.0s")) {
					throw new AssertionError("Enemy Info: zle odliczanie tarczy przy nicku: " + text);
				}

				// Wyłączony moduł nie zbiera stanu (status 30 i dźwięk), a śmierć kasuje jabłko i tarczę.
				Modules.ENEMY_INFO.setEnabled(false);
				Modules.ENEMY_INFO.forget(rival);
				Modules.ENEMY_INFO.shieldDisabled(rival);
				Modules.ENEMY_INFO.setEnabled(true);
				if (Modules.ENEMY_INFO.shieldLeft(rival) != 0) {
					throw new AssertionError("Enemy Info: wyłączony moduł zapisał zbitą tarczę");
				}

				Modules.ENEMY_INFO.shieldDisabled(rival);
				Modules.ENEMY_INFO.ate(rival, true);
				Modules.ENEMY_INFO.forget(rival);
				if (Modules.ENEMY_INFO.shieldLeft(rival) != 0 || Modules.ENEMY_INFO.gappleLeft(rival) != 0) {
					throw new AssertionError("Enemy Info: stan został po śmierci gracza");
				}

				// Na nowo jak przed sprawdzeniem, żeby zrzut 07m pokazał czerwoną tarczę i wiersz.
				Modules.ENEMY_INFO.shieldDisabled(rival);
				Modules.ENEMY_INFO.ate(rival, false);

				// Kolory cząsteczek: wspólne kolory w rejestrze nie mogą zabrać efektów ważnych w PvP.
				java.util.Map<Integer, java.util.List<String>> colors = new java.util.HashMap<>();
				net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.listElements().forEach(holder -> colors
					.computeIfAbsent(holder.value().getColor() & 0xFFFFFF, c -> new java.util.ArrayList<>()).add(holder.getRegisteredName()));
				colors.forEach((color, names) -> {
					if (names.size() > 1) {
						System.out.println("[Kerf Client test] Enemy Info: wspólny kolor " + Integer.toHexString(color) + ": " + names);
					}
				});
				for (var effect : pl.kerf.project.module.EnemyInfo.PVP_EFFECTS) {
					if (pl.kerf.project.module.EnemyInfo.effectForColor(effect.value().getColor()) != effect) {
						throw new AssertionError("Enemy Info: kolor efektu PvP wskazuje inny efekt: " + effect.getRegisteredName());
					}
				}

				Modules.ENEMY_INFO.buffs.set(true);
			});
			context.waitTicks(5);
			context.takeScreenshot("07m_enemy_info");
			// Ukryte efekty (bez cząsteczek) z atrybutów: Speed II i Health Boost II; kolory zbroi wg wytrzymałości.
			server.runCommand("effect give @e[type=mannequin,name=Rywal3_] speed 60 1 true");
			server.runCommand("effect give @e[type=mannequin,name=Rywal3_] health_boost 60 1 true");
			context.waitTicks(5);
			context.runOnClient(client -> {
				var rival = (net.minecraft.world.entity.LivingEntity) client.level.getEntity(rivalId);
				var synced = new java.util.ArrayList<String>();
				net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.listElements()
					.filter(holder -> holder.value().isClientSyncable()).forEach(holder -> synced.add(holder.getRegisteredName()));
				System.out.println("[AIO PvP test] Enemy Info: atrybuty synchronizowane: " + synced);
				var hiddenFx = pl.kerf.project.module.EnemyInfo.attributeEffects(rival);
				System.out.println("[AIO PvP test] Enemy Info: efekty z atrybutów: " + hiddenFx);
				if (!Integer.valueOf(2).equals(hiddenFx.get(net.minecraft.world.effect.MobEffects.SPEED))
					|| !Integer.valueOf(2).equals(hiddenFx.get(net.minecraft.world.effect.MobEffects.HEALTH_BOOST))) {
					throw new AssertionError("Enemy Info: ukryte efekty z atrybutów: " + hiddenFx);
				}

				int[] tints = Modules.ENEMY_INFO.armorTints(rival);
				var info = Modules.ENEMY_INFO;
				int[] expected = {0, 0xFF88FF88, 0xFFFFAA00, 0xFFFF5555};
				if (tints == null || !java.util.Arrays.equals(tints, expected)) {
					throw new AssertionError("Enemy Info: kolory zbroi: " + java.util.Arrays.toString(tints));
				}

				var half = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS);
				half.setDamageValue(half.getMaxDamage() / 2);
				// Osobne przedziały setu: żelazo na czerwono od 60%, potem "to samo dla wszystkich" z diamentu i powrót.
				if (info.armorTint(half) != 0xFFFFFF55 || !"iron".equals(pl.kerf.project.module.EnemyInfo.armorSet(half))) {
					throw new AssertionError("Enemy Info: domyślny przedział żelaza: " + Integer.toHexString(info.armorTint(half)));
				}

				info.bands("iron").get(2).color.set(0xFFFF0000);
				int ironTint = info.armorTint(half);
				info.copyBandsToAll("diamond");
				int copiedTint = info.armorTint(half);
				info.resetBands("iron");
				if (ironTint != 0xFFFF0000 || copiedTint != 0xFFFFFF55) {
					throw new AssertionError("Enemy Info: przedziały setu: " + Integer.toHexString(ironTint) + " / " + Integer.toHexString(copiedTint));
				}

				if ( info.armorTint(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA)) != 0
					|| info.armorTints(client.player) != null) {
					throw new AssertionError("Enemy Info: próg 2, elytra albo własna zbroja");
				}
			});
			context.takeScreenshot("07s_enemy_armor_hidden_effects");
			// Kto z kim walczy (cios od innego gracza), BLOCK po ciosie w tarczę i siekiera wymierzona w nas.
			server.runCommand("execute at @p run summon mannequin ^2 ^ ^3 {CustomName:\"Topor_\",CustomNameVisible:1b,equipment:{mainhand:{id:\"minecraft:diamond_axe\",count:1}}}");
			server.runCommand("execute as @e[type=mannequin,name=Topor_] at @s run tp @s ~ ~ ~ facing entity @p eyes");
			context.waitTicks(5);
			context.runOnClient(client -> {
				var info = Modules.ENEMY_INFO;
				var rival = (net.minecraft.world.entity.LivingEntity) client.level.getEntity(rivalId);
				net.minecraft.world.entity.Entity axeman = null;
				for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
					if (entity.getCustomName() != null && "Topor_".equals(entity.getCustomName().getString())) {
						axeman = entity;
					}
				}

				info.damaged(rival, axeman);
				var shape = labelShape(info.label(rival));
				if (!shape.startsWith("⚔")) {
					throw new AssertionError("Enemy Info: brak znacznika walki: " + shape);
				}

				info.attacked(rival);
				info.blocked(rival);
				if (!info.blockShown() || !pl.kerf.project.module.EnemyInfo.axeThreat(client.player)) {
					throw new AssertionError("Enemy Info: BLOCK albo ostrzeżenie o siekierze");
				}

				// Siekiera odwrócona od nas nie jest zagrożeniem.
				axeman.setYRot(axeman.getYRot() + 180.0F);
				((net.minecraft.world.entity.LivingEntity) axeman).setYHeadRot(axeman.getYRot());
				if (pl.kerf.project.module.EnemyInfo.axeThreat(client.player)) {
					throw new AssertionError("Enemy Info: siekiera odwrócona od nas");
				}

				System.out.println("[AIO PvP test] Enemy Info: walka " + shape + ", BLOCK i siekiera ok");
			});
			context.takeScreenshot("07t_enemy_fight_block");
			server.runCommand("kill @e[type=mannequin,name=Topor_]");
			context.setScreen(() -> new pl.kerf.project.gui.ArmorColorsScreen(null));
			context.waitTicks(5);
			context.takeScreenshot("07u_armor_colors_editor");
			context.setScreen(() -> null);
			// Tab: ping liczbą zamiast kresek (HUD Tweaker).
			boolean tabTweakerWas = context.computeOnClient(client -> Modules.HUD_TWEAKER.on());
			context.runOnClient(client -> Modules.HUD_TWEAKER.setEnabled(true));
			// W singleplayerze z jednym graczem Tab pokazuje się tylko z celem na liście.
			server.runCommand("scoreboard objectives add aio_tab dummy");
			server.runCommand("scoreboard objectives setdisplay list aio_tab");
			context.runOnClient(client -> client.options.keyPlayerList.setDown(true));
			context.waitTicks(3);
			context.takeScreenshot("07v_tab_ping");
			context.runOnClient(client -> client.options.keyPlayerList.setDown(false));
			server.runCommand("scoreboard objectives remove aio_tab");
			context.runOnClient(client -> Modules.HUD_TWEAKER.setEnabled(tabTweakerWas));
			// Własna tarcza w lewej ręce: zielona gotowa, czerwona na cooldownie; sprawdzone na tej samej ścieżce, co rysowanie w 1. osobie.
			// Bez manekina (jego czerwona tarcza myliłaby zrzut zielonej własnej).
			server.runCommand("kill @e[type=mannequin,name=Rywal3_]");
			// Tarcza w lewej ręce jest od wcześniejszych testów. Animacja śmierci manekina i dym po niej znikają po około 3 s.
			context.waitTicks(60);
			context.runOnClient(client -> {
				int tint = ownShieldTint(client);
				if (tint != Modules.ENEMY_INFO.ready.argb()) {
					throw new AssertionError("Enemy Info: własna gotowa tarcza nie jest zielona: " + Integer.toHexString(tint));
				}
			});
			context.takeScreenshot("07q_own_shield_ready");
			context.runOnClient(client -> {
				client.player.getCooldowns().addCooldown(client.player.getOffhandItem(), 100);
				int tint = ownShieldTint(client);
				if (tint != Modules.ENEMY_INFO.disabled.argb()) {
					throw new AssertionError("Enemy Info: własna tarcza na cooldownie nie jest czerwona: " + Integer.toHexString(tint));
				}

				// Trzecia osoba (F5) idzie przez updateForLiving.
				var third = new net.minecraft.client.renderer.item.ItemStackRenderState();
				client.getItemModelResolver().updateForLiving(third, client.player.getOffhandItem(), net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND, client.player);
				if (((pl.kerf.project.render.ItemTintExt) third).aio$tint() != Modules.ENEMY_INFO.disabled.argb()) {
					throw new AssertionError("Enemy Info: własna tarcza w trzeciej osobie bez koloru");
				}

				Modules.ENEMY_INFO.own.set(false);
				tint = ownShieldTint(client);
				Modules.ENEMY_INFO.own.set(true);
				if (tint != 0) {
					throw new AssertionError("Enemy Info: własna tarcza barwiona mimo wyłączonej opcji: " + Integer.toHexString(tint));
				}
			});
			context.waitTicks(2);
			context.takeScreenshot("07r_own_shield_disabled");
			// Cooldown z powrotem prawie do zera, żeby kolejne zrzuty miały zwykłą tarczę.
			context.runOnClient(client -> client.player.getCooldowns().addCooldown(client.player.getOffhandItem(), 1));
			context.waitTicks(2);
			context.runOnClient(client -> {
				client.player.setXRot(enemyPitch[0]);
				client.options.chatVisibility().set(chatWas[0]);
				Modules.MARKERS.setEnabled(markersWas[0]);
			});
			// Ustawienia Enemy Info (przewinięte pod podgląd) i ikona na liście modułów walki.
			context.setScreen(() -> {
				SettingsScreen.select(Modules.ENEMY_INFO);
				return new SettingsScreen(null);
			});
			context.waitTicks(2);
			int[] enemyWin = context.computeOnClient(client -> new int[] {client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()});
			context.getInput().setCursorPos(enemyWin[0] * 0.6, enemyWin[1] * 0.6);
			context.getInput().scroll(-3);
			context.waitTicks(10);
			context.takeScreenshot("07o_enemy_info_settings");
			context.setScreen(() -> {
				SettingsScreen.selectCategory(pl.kerf.project.module.Module.Category.COMBAT);
				return new SettingsScreen(null);
			});
			context.waitTicks(3);
			context.takeScreenshot("07p_combat_module_list");
			context.setScreen(() -> {
				SettingsScreen.select(null);
				return null;
			});
			context.waitTicks(2);
			context.runOnClient(client -> Modules.ENEMY_INFO.setEnabled(false));
			context.waitTicks(5);

			context.takeScreenshot("07h_fight_report_chat");
			context.runOnClient(client -> client.player.connection.sendCommand(pl.kerf.project.module.FightTracker.COMMAND));
			context.waitTicks(3);
			//? if <26.2 {
			if (!context.computeOnClient(client -> Theme.slab ? client.screen instanceof pl.kerf.project.gui.FightPage : client.screen instanceof pl.kerf.project.gui.FightReportScreen)) {
			//?} else {
			/*if (!context.computeOnClient(client -> Theme.slab ? client.gui.screen() instanceof pl.kerf.project.gui.FightPage : client.gui.screen() instanceof pl.kerf.project.gui.FightReportScreen)) {
			*///?}
				throw new AssertionError("Fight Report: komenda /fightreport nie otworzyla karty");
			}

			context.takeScreenshot("07i_fight_report_card_opening");
			context.waitTicks(40);
			context.takeScreenshot("07j_fight_report_card");
			// Karta z pełniejszymi danymi (przegrana, totemy, zużycie zbroi): w trakcie animacji i po niej.
			// Dwie przykładowe walki w historii (gracz bez wczytanego skina i gracz ze skinem), karta pokazuje ostatnią.
			context.runOnClient(client -> {
				pl.kerf.project.module.FightTracker.addToHistory(new pl.kerf.project.module.FightTracker.Report(
					"Steve_PvP", pl.kerf.project.module.FightTracker.Outcome.ENDED, 20 * 12, 6, 4, 2, 9.0F, 3, 2.1, 0, 4, null
				));
				pl.kerf.project.module.FightTracker.addToHistory(new pl.kerf.project.module.FightTracker.Report(
					"Kerfuss_", pl.kerf.project.module.FightTracker.Outcome.LOSS, 20 * 47, 15, 12, 9, 31.0F, 5, 2.74, 2, 37,
					client.player.getSkin()
				));
			});
			context.setScreen(() -> new pl.kerf.project.gui.FightReportScreen(null, pl.kerf.project.module.FightTracker.last()));
			context.waitTicks(8);
			context.takeScreenshot("07k_fight_report_loss_animating");
			context.waitTicks(40);
			context.takeScreenshot("07l_fight_report_loss");
			context.setScreen(() -> null);

			// Lag Detector: pakiety z serwera docierają do licznika (cisza krótka), a tekst pojawia się dopiero po progu.
			String lag = context.computeOnClient(client -> pl.kerf.project.hud.LagDetectorHud.gapSeconds() < 1.5
				? Modules.LAG_DETECTOR.message(0.4) + " | " + (Modules.LAG_DETECTOR.message(3.2) == null ? null : Modules.LAG_DETECTOR.message(3.2).getString())
				: "cisza " + pl.kerf.project.hud.LagDetectorHud.gapSeconds());
			if (!"null | Server not responding: 3.2 s".equals(lag)) {
				throw new AssertionError("Lag Detector: " + lag);
			}

			// Nowe menu w świecie: podgląd elementu HUD i podgląd koloru trafienia.
			context.runOnClient(client -> {
				//? if <26.2 {
				client.getToastManager().clear();
				//?} else {
				/*client.gui.toastManager().clear();
				*///?}
				SettingsScreen.select(Modules.ARMOR_HUD);
			});
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTick();
			context.takeScreenshot("07b_menu_preview_armor");
			context.runOnClient(client -> SettingsScreen.select(Modules.HIT_COLOR));
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTick();
			context.takeScreenshot("07c_menu_preview_hit_color");
			context.runOnClient(client -> SettingsScreen.select(Modules.POTION_STATUS));
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTick();
			context.takeScreenshot("07d_menu_preview_potions");

			// Ekrany ustawień z podglądem na żywo.
			context.setScreen(() -> new pl.kerf.project.gui.CrosshairEditorScreen(null));
			context.waitTick();
			context.takeScreenshot("07g_crosshair_editor");

			for (pl.kerf.project.module.Module module : new pl.kerf.project.module.Module[] {
				Modules.HIT_COLOR, Modules.CROSSHAIR, Modules.HITBOXES, Modules.HEALTH, Modules.ARMOR_HUD,
				Modules.BLOCK_OUTLINE, Modules.KEY_OVERLAY, Modules.VIEW_MODEL, Modules.SHIELD, Modules.COORDINATES, Modules.MEDIA
			}) {
				SettingsScreen.select(module);
				context.setScreen(() -> new SettingsScreen(null));
				context.waitTick();
				context.takeScreenshot("07e_module_" + module.id);
			}

			context.setScreen(() -> new ColorScreen(null, Modules.HIT_COLOR.color, Modules.HIT_COLOR));
			context.waitTick();
			context.takeScreenshot("07f_color_picker_live");

			context.setScreen(() -> new HudEditorScreen(null));
			context.waitTicks(2);
			context.takeScreenshot("08_hud_editor");
			// Nick Alarm w edytorze HUD pokazuje przykład (czerwony wykrzyknik, nick, odległość).
			boolean alarmWas = Modules.NICK_ALARM.on();
			Modules.NICK_ALARM.setEnabled(true);
			context.waitTicks(2);
			context.takeScreenshot("08n_nick_alarm");
			Modules.NICK_ALARM.setEnabled(alarmWas);
			// Zaznaczony element (Title na środku): cienkie narożniki zamiast kwadratów, bez podpisu, gdy nic się nie dzieje.
			int[] window = context.computeOnClient(client -> new int[] {client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()});
			context.getInput().setCursorPos(window[0] / 2.0, window[1] / 2.0);
			//? if <26.3 {
			context.getInput().pressMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
			//?} else {
			/*context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			*///?}
			context.getInput().setCursorPos(window[0] * 0.8, window[1] * 0.62);
			context.waitTicks(2);
			context.takeScreenshot("08d_hud_selected");
			HudEditorScreen.setPickerOpen(true);
			context.setScreen(() -> new HudEditorScreen(null));
			context.waitTicks(2);
			context.takeScreenshot("08a_hud_picker");
			HudEditorScreen.setPickerOpen(false);
			// Podgląd układu przy skalach GUI (klawisz P): miniatury 1-6 z ostrzeżeniami.
			context.setScreen(() -> new HudEditorScreen(null));
			context.waitTicks(2);
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_P);
			//?} else {
			/*context.getInput().pressKey(InputConstants.KEY_P);
			*///?}
			context.waitTicks(2);
			context.takeScreenshot("08e_hud_scale_preview");
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_P);
			//?} else {
			/*context.getInput().pressKey(InputConstants.KEY_P);
			*///?}
			context.waitTicks(2);
			context.setScreen(() -> null);

			// Hitboxy F3+B: zastąpione własnymi, husk na celowniku ma kolor celu.
			context.runOnClient(client -> client.debugEntries.toggleStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES));
			context.waitTicks(2);
			context.takeScreenshot("08b_hitboxes_f3b");
			context.runOnClient(client -> Modules.HITBOXES.setEnabled(false));
			context.waitTicks(2);
			context.takeScreenshot("08c_hitboxes_vanilla");
			context.runOnClient(client -> Modules.HITBOXES.setEnabled(true));
			context.runOnClient(client -> client.debugEntries.toggleStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES));

			// Jade: a brewing stand mid-brew, a smelting furnace and a tamed horse under the crosshair.
			boolean compassWas = context.computeOnClient(client -> Modules.COMPASS.on());
			context.runOnClient(client -> {
				Modules.COMPASS.setEnabled(true);
				Modules.JADE.setEnabled(true);
				Modules.JADE.animation.set(false);
				client.player.setXRot(12.0F);
			});
			context.waitTicks(5);
			String jadeAt = context.computeOnClient(client -> {
				var pos = net.minecraft.core.BlockPos.containing(client.player.getEyePosition().add(client.player.getViewVector(1.0F).scale(3.0)));
				return pos.getX() + " " + pos.getY() + " " + pos.getZ();
			});
			singleplayer.getServer().runCommand("setblock " + jadeAt + " brewing_stand");
			singleplayer.getServer().runCommand("data merge block " + jadeAt + " {Items:[{Slot:0b,id:\"minecraft:potion\",count:1,components:{\"minecraft:potion_contents\":{potion:\"minecraft:awkward\"}}},{Slot:1b,id:\"minecraft:potion\",count:1,components:{\"minecraft:potion_contents\":{potion:\"minecraft:awkward\"}}},{Slot:2b,id:\"minecraft:potion\",count:1,components:{\"minecraft:potion_contents\":{potion:\"minecraft:awkward\"}}},{Slot:3b,id:\"minecraft:sugar\",count:1},{Slot:4b,id:\"minecraft:blaze_powder\",count:1}]}");
			context.runOnClient(client -> client.player.setXRot(16.0F));
			context.waitTicks(80);
			context.takeScreenshot("08jade_brewing");
			context.runOnClient(client -> client.player.setXRot(12.0F));
			singleplayer.getServer().runCommand("setblock " + jadeAt + " air");
			singleplayer.getServer().runCommand("setblock " + jadeAt + " furnace");
			singleplayer.getServer().runCommand("item replace block " + jadeAt + " container.0 with porkchop 5");
			singleplayer.getServer().runCommand("item replace block " + jadeAt + " container.1 with coal 3");
			context.waitTicks(260);
			context.takeScreenshot("08jade_furnace");
			singleplayer.getServer().runCommand("setblock " + jadeAt + " air");
			String horseAt = context.computeOnClient(client -> {
				String[] at = jadeAt.split(" ");
				return at[0] + ".5 " + client.player.getY() + " " + at[2] + ".5";
			});
			singleplayer.getServer().runCommand("summon horse " + horseAt + " {Tame:1b,NoAI:1b,Health:13f}");
			context.waitTicks(10);
			context.takeScreenshot("08jade_horse");
			singleplayer.getServer().runCommand("kill @e[type=horse]");
			context.runOnClient(client -> {
				Modules.JADE.setEnabled(false);
				Modules.COMPASS.setEnabled(compassWas);
				client.player.setXRot(5.0F);
			});

			//? if <26.4 {
			// Custom F3: ten sam ekran F3 z ukrytymi liniami systemowymi i kolorami grup (XYZ żółte, FPS zielone), potem wyłączony moduł (vanilla).
			context.runOnClient(client -> {
				Modules.CUSTOM_F3.setEnabled(true);
				client.debugEntries.setOverlayVisible(true);
			});
			context.waitTicks(4);
			context.takeScreenshot("08d_custom_f3");
			context.runOnClient(client -> Modules.CUSTOM_F3.setEnabled(false));
			context.waitTicks(2);
			context.takeScreenshot("08e_custom_f3_off");
			context.runOnClient(client -> {
				client.debugEntries.setOverlayVisible(false);
				Modules.CUSTOM_F3.setEnabled(true);
				SettingsScreen.select(Modules.CUSTOM_F3);
			});
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTicks(4);
			context.takeScreenshot("08d2_custom_f3_settings");
			context.setScreen(() -> new CustomF3EditorScreen(null));
			context.waitTicks(4);
			context.takeScreenshot("08d3_custom_f3_editor");
			context.runOnClient(client -> f3Editor(client).blockMenuForTest(2));
			context.waitTicks(3);
			context.takeScreenshot("08d4_editor_block_menu");
			context.runOnClient(client -> f3Editor(client).menuClickForTest(2));
			context.waitTicks(3);
			context.takeScreenshot("08d5_editor_replace_list");
			context.runOnClient(client -> f3Editor(client).menuClickForTest(1));
			context.waitTicks(3);
			context.takeScreenshot("08d6_editor_after_replace");
			context.runOnClient(client -> f3Editor(client).blockMenuForTest(0));
			context.waitTicks(3);
			context.takeScreenshot("08d7_editor_menu_fps");
			context.runOnClient(client -> f3Editor(client).menuClickForTest(1));
			context.waitTicks(3);
			context.takeScreenshot("08d8_editor_duplicated");
			context.runOnClient(client -> f3Editor(client).emptyMenuForTest());
			context.waitTicks(3);
			context.takeScreenshot("08d9_editor_empty_menu");
			context.runOnClient(client -> f3Editor(client).menuClickForTest(0));
			context.waitTicks(3);
			context.takeScreenshot("08d10_editor_add_list");
			context.runOnClient(client -> f3Editor(client).blockMenuForTest(1));
			context.waitTicks(3);
			context.takeScreenshot("08d11_editor_block_menu_small");
			context.runOnClient(client -> f3Editor(client).menuClickForTest(5));
			context.waitTicks(3);
			context.takeScreenshot("08d12_editor_colors_menu");
			context.setScreen(() -> null);
			context.runOnClient(client -> Modules.CUSTOM_F3.setEnabled(false));
			context.waitTicks(2);
			//?}

			//? if <26.3 {
			context.runOnClient(client -> client.gameRenderer.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING)));
			//?} else {
			/*context.runOnClient(client -> client.player.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING)));
			*///?}
			context.waitTicks(12);
			context.takeScreenshot("09_totem");
			context.waitTicks(40);

			server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 60");
			context.waitTicks(5);
			context.takeScreenshot("10_block_outline_face");
			context.runOnClient(client -> Modules.BLOCK_OUTLINE.mode.set(Modules.BlockOutline.MODE_FULL));
			context.waitTicks(2);
			context.takeScreenshot("11_block_outline_full");

			server.runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 0");
			server.runCommand("execute at @p run setblock ~ ~ ~ fire");
			context.waitTicks(20);
			context.takeScreenshot("12_low_fire");
			server.runCommand("execute at @p run fill ~-1 ~ ~-1 ~1 ~1 ~1 air replace fire");

			// Fast XP: 20 ticków trzymania użycia. Vanilla rzuca co 4 ticki (5 butelek), z rzutem co 2 ticki powinno wyjść ok. 10.
			server.runCommand("item replace entity @p weapon.mainhand with experience_bottle 64");
			server.runCommand("clear @p shield");
			context.waitTicks(5);
			int before = context.computeOnClient(client -> client.player.getMainHandItem().getCount());
			context.getInput().holdKeyFor(options -> options.keyUse, 20);
			context.waitTicks(5);
			int after = context.computeOnClient(client -> client.player.getMainHandItem().getCount());
			AioPvp.LOGGER.info("[test] Fast XP: rzucono {} butelek w 20 tickow", before - after);
			if (before - after <= 6) {
				throw new AssertionError("Fast XP nie przyspieszylo rzucania: " + (before - after) + " butelek w 20 tickow");
			}

			context.takeScreenshot("13_after_xp");

			// Cooldown Fix: machnięcie ręką zeruje ładowanie ataku po stronie klienta, tak jak robi to serwer.
			server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
			context.waitTicks(30);
			float cooldown = context.computeOnClient(client -> {
				//? if <26.3 {
				client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
				//?} else {
				/*client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
				*///?}
				return client.player.getAttackStrengthScale(0.0F);
			});
			if (cooldown >= 1.0F) {
				throw new AssertionError("Cooldown Fix nie wyzerowal ladowania ataku po machnieciu: " + cooldown);
			}

			// No Sign GUI: okno edycji tabliczki się nie otwiera.
			server.runCommand("execute at @p run setblock ~2 ~ ~ oak_sign");
			context.waitTicks(5);
			boolean signScreen = context.computeOnClient(client -> {
				net.minecraft.core.BlockPos pos = client.player.blockPosition().offset(2, 0, 0);
				if (!(client.level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign)) {
					throw new AssertionError("Brak tabliczki do testu No Sign GUI");
				}

				//? if <26.3 {
				client.player.openTextEdit(sign, true);
				//?}
				//? if <26.2 {
				return client.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
				//?}
				//? if >=26.3 {
				/*client.player.openTextEdit(sign, net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
				*///?}
				//? if >=26.2 {
				/*return client.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
				*///?}
			});
			if (signScreen) {
				throw new AssertionError("No Sign GUI nie zablokowalo okna tabliczki");
			}

			// 1.7 Animations: miecz + tarcza, PPM = blok tarczą. Z modułem miecz w pozie bloku i bez tarczy, bez modułu vanilla.
			server.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
			server.runCommand("item replace entity @p weapon.offhand with shield");
			context.runOnClient(client -> {
				Modules.VIEW_MODEL.setEnabled(false);
				Modules.OLD_ANIMATIONS.setEnabled(true);
			});
			context.waitTicks(10);
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(10);
			context.takeScreenshot("13b_old_animations_sword_block");
			context.runOnClient(client -> Modules.OLD_ANIMATIONS.setEnabled(false));
			context.waitTicks(2);
			context.takeScreenshot("13c_vanilla_shield_block");
			context.getInput().releaseKey(options -> options.keyUse);
			// Bez opadania po ciosie: zrzut tuż po machnięciu (vanilla: miecz opada, z modułem zostaje w miejscu).
			context.runOnClient(client -> Modules.OLD_ANIMATIONS.setEnabled(true));
			context.waitTicks(10);
			//? if <26.3 {
			context.runOnClient(client -> client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND));
			//?} else {
			/*context.runOnClient(client -> client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false));
			*///?}
			context.runOnClient(client -> client.player.resetAttackStrengthTicker());
			context.waitTicks(3);
			context.takeScreenshot("13d_old_animations_no_dip");
			context.runOnClient(client -> {
				Modules.OLD_ANIMATIONS.setEnabled(false);
				Modules.VIEW_MODEL.setEnabled(true);
			});
			context.waitTicks(15);
			context.runOnClient(client -> {
				//? if <26.3 {
				client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
				//?} else {
				/*client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
				*///?}
				client.player.resetAttackStrengthTicker();
			});
			context.waitTicks(3);
			context.takeScreenshot("13e_vanilla_attack_dip");
			server.runCommand("item replace entity @p weapon.offhand with air");

			// Invisible Hand: przezroczysta ręka przy niewidzialności.
			server.runCommand("item replace entity @p weapon.mainhand with air");
			server.runCommand("effect give @p invisibility 60 0 true");
			context.waitTicks(10);
			context.takeScreenshot("14_invisible_hand");

			// Name in 3rd Person: własny nick nad głową.
			context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			server.runCommand("effect clear @p invisibility");
			context.waitTicks(10);
			context.takeScreenshot("15_own_name_third_person");
			context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));

			// Clear View: nakładka dyni na głowie znika (z modułem), a wraca po wyłączeniu.
			server.runCommand("item replace entity @p armor.head with carved_pumpkin");
			context.waitTicks(3);
			context.takeScreenshot("16_pumpkin_cleared");
			context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(false));
			context.waitTicks(3);
			context.takeScreenshot("16b_pumpkin_overlay");
			context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(true));

			// Clear View: głowa w kamieniu, bez ciemnej nakładki bloku (z modułem) i z nią (bez modułu).
			server.runCommand("item replace entity @p armor.head with air");
			// Cały gracz w kamieniu (pojedynczy blok przy głowie gra wypycha na bok).
			server.runCommand("execute at @p run fill ~-1 ~ ~-1 ~1 ~1 ~1 stone");
			context.waitTicks(3);
			context.takeScreenshot("16c_in_wall_cleared");
			context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(false));
			context.waitTicks(2);
			context.takeScreenshot("16d_in_wall_overlay");
			context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(true));
			server.runCommand("execute at @p run fill ~-1 ~ ~-1 ~1 ~1 ~1 air");

			// Clear View: bez mgły w wodzie i lawie (z modułem), potem vanilla dla porównania.
			server.runCommand("effect give @p fire_resistance 60 0 true");
			for (String liquid : new String[] {"water", "lava"}) {
				server.runCommand("execute at @p run fill ~-8 ~ ~-8 ~8 ~3 ~8 " + liquid + " replace air");
				context.waitTicks(10);
				context.takeScreenshot("16e_" + liquid + "_no_fog");
				context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(false));
				context.waitTicks(3);
				context.takeScreenshot("16f_" + liquid + "_fog");
				context.runOnClient(client -> Modules.CLEAR_VIEW.setEnabled(true));
				server.runCommand("execute at @p run fill ~-8 ~ ~-8 ~8 ~3 ~8 air replace " + liquid);
			}
			server.runCommand("effect clear @p fire_resistance");

			// Gładkie rogi GUI: koło r=4 px. Róg poza kołem pusty, środek pełny, piksel na łuku częściowy, pierścień pusty w środku.
			int corner = pl.kerf.libs.theme.Draw.coverage(4, 0, 0, 0);
			int center = pl.kerf.libs.theme.Draw.coverage(4, 0, 3, 3);
			int arc = pl.kerf.libs.theme.Draw.coverage(4, 0, 0, 2);
			int ringHole = pl.kerf.libs.theme.Draw.coverage(4, 1, 3, 3);
			int ringEdge = pl.kerf.libs.theme.Draw.coverage(4, 1, 0, 3);
			if (corner != 0 || center != 255 || arc <= 0 || arc >= 255 || ringHole != 0 || ringEdge == 0) {
				throw new AssertionError("Gładkie rogi: zły piksel koła " + corner + " " + center + " " + arc + " " + ringHole + " " + ringEdge);
			}

			// Saturation: rozpoznanie obwódki na ikonkach 3x3 (B = czarny, R = czerwony, 0 = przezroczysty).
			int b = 0xFF000000;
			int r = 0xFFD42A2A;
			var none = new pl.kerf.project.render.SaturationOutline.Icon(3, 3, new int[9]);
			var ring = pl.kerf.project.render.SaturationOutline.outline(
				new pl.kerf.project.render.SaturationOutline.Icon(3, 3, new int[] {b, b, b, b, b, b, b, b, b}),
				new pl.kerf.project.render.SaturationOutline.Icon(3, 3, new int[] {0, 0, 0, 0, r, 0, 0, 0, 0}), 3, 3);
			var drawnIn = pl.kerf.project.render.SaturationOutline.outline(none,
				new pl.kerf.project.render.SaturationOutline.Icon(3, 3, new int[] {b, b, b, b, r, b, b, b, b}), 3, 3);
			var added = pl.kerf.project.render.SaturationOutline.outline(none,
				new pl.kerf.project.render.SaturationOutline.Icon(3, 3, new int[] {0, 0, 0, 0, r, 0, 0, 0, 0}), 3, 3);
			// Maska ma zapas 1 piksela: [x + 1][y + 1].
			if (!ring[1][1] || ring[2][2] || ring[0][0] || !drawnIn[3][3] || drawnIn[2][2]
				|| !added[1][2] || !added[2][1] || added[2][2] || added[1][1] || added[0][2]) {
				throw new AssertionError("Saturation: zła obwódka (pusta ikonka / wrysowana / dorysowana)");
			}

			// Saturation: 7 punktów = 3 pełne złote obwódki + połówka na pasku głodu (od prawej).
			server.runOnServer(s -> {
				net.minecraft.world.food.FoodData hunger = s.getPlayerList().getPlayers().get(0).getFoodData();
				hunger.setFoodLevel(20);
				hunger.setSaturation(7.0F);
			});
			context.runOnClient(client -> Modules.SATURATION.setEnabled(true));
			context.waitTicks(5);
			context.takeScreenshot("16g_saturation");
			// Podgląd jedzenia: złota marchewka (6 głodu, 14,4 saturacji) przy głodzie 10 i saturacji 2 mruga do 16 i 16.
			server.runOnServer(s -> {
				net.minecraft.world.food.FoodData hunger = s.getPlayerList().getPlayers().get(0).getFoodData();
				hunger.setFoodLevel(10);
				hunger.setSaturation(2.0F);
			});
			server.runCommand("item replace entity @p weapon.mainhand with golden_carrot");
			context.waitTicks(5);
			context.takeScreenshot("16h_saturation_food_preview");
			server.runCommand("item replace entity @p weapon.mainhand with air");
			context.runOnClient(client -> Modules.SATURATION.setEnabled(false));
			server.runCommand("execute at @p run kill @e[type=item,distance=..16]");

			// Instant Hit: włączenie tylko przez okno ostrzeżenia, potem blokada do restartu gry, stan nie zapisuje się.
			context.runOnClient(client -> {
				Modules.INSTANT_HIT.setEnabled(false);
				Modules.INSTANT_HIT.toggle();
			});
			context.waitTicks(2);
			//? if <26.2 {
			if (Modules.INSTANT_HIT.on() || !context.computeOnClient(client -> client.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen)) {
			//?} else {
			/*if (Modules.INSTANT_HIT.on() || !context.computeOnClient(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen)) {
			*///?}
				throw new AssertionError("Instant Hit: wlaczyl sie bez okna ostrzezenia");
			}

			context.takeScreenshot("19_instant_hit_warning");
			double[] confirm = context.computeOnClient(client -> {
				double scale = client.getWindow().getGuiScale();
				//? if <26.2 {
				for (net.minecraft.client.gui.components.events.GuiEventListener element : client.screen.children()) {
				//?} else {
				/*for (net.minecraft.client.gui.components.events.GuiEventListener element : client.gui.screen().children()) {
				*///?}
					if (element instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getMessage().getString().startsWith("Enable for this session")) {
						return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
					}
				}

				throw new AssertionError("Instant Hit: brak przycisku potwierdzenia");
			});
			context.getInput().setCursorPos(confirm[0], confirm[1]);
			//? if <26.3 {
			context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			//?} else {
			/*context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			*///?}
			context.waitTicks(2);
			String locked = context.computeOnClient(client -> {
				boolean afterConfirm = Modules.INSTANT_HIT.on() && Modules.INSTANT_HIT.locked();
				Modules.INSTANT_HIT.toggle();
				Modules.INSTANT_HIT.setEnabled(false);
				Modules.INSTANT_HIT.reset();
				return afterConfirm + "/" + Modules.INSTANT_HIT.on() + "/" + Modules.INSTANT_HIT.write().get("enabled").getAsBoolean();
			});
			if (!"true/true/false".equals(locked)) {
				throw new AssertionError("Instant Hit: blokada nie dziala (po potwierdzeniu/po probach wylaczenia/zapis): " + locked);
			}

			// Damage Calculator: wzory policzone ręcznie. Miecz diamentowy (7) + Ostrość V (0.5*5+0.5 = 3) bez zbroi = 10;
			// bez ostrości w pełnym netherycie (20 pkt, 12 wytrz.): 7 * (1 - (20 - 7/5) / 25) = 1.792; 10 HP na cios = 2 ciosy.
			float plain = pl.kerf.project.module.DamageCalc.hit(5, 5, 0, false, 0, 0, 0);
			float netherite = pl.kerf.project.module.DamageCalc.hit(5, 0, 0, false, 6, 0, 0);
			// Ciosy po 10 HP co 12.5 ticku: bez saturacji 2 ciosy; z pełną saturacją przeciwnik w 10 ticków leczy 1 HP,
			// więc po drugim ciosie ma 1 HP i trzeba trzeciego.
			int twoHits = pl.kerf.project.module.DamageCalc.hitsToKill(10.0F, 0.0F, 12.5F, false);
			int threeHits = pl.kerf.project.module.DamageCalc.hitsToKill(10.0F, 0.0F, 12.5F, true);
			if (Math.abs(plain - 10.0F) > 1e-4 || Math.abs(netherite - 1.792F) > 1e-3 || twoHits != 2 || threeHits != 3) {
				throw new AssertionError("Damage Calculator: zle wyniki " + plain + " / " + netherite + " / " + twoHits + " / " + threeHits);
			}

			context.runOnClient(client -> SettingsScreen.select(Modules.DAMAGE_CALC));
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTicks(2);
			context.takeScreenshot("20_damage_calc");
			context.setScreen(() -> null);

			// Freelook (jak Perspective Mod): trzymany klawisz + ruch myszy obraca kamerę, a postać nie; po puszczeniu widok wraca.
			context.runOnClient(client -> Modules.FREELOOK.setEnabled(true));
			float yawBefore = context.computeOnClient(client -> client.player.getYRot());
			context.getInput().holdKey(options -> pl.kerf.project.module.Freelook.key);
			context.waitTicks(2);
			// Prawdziwy ruch myszy: okno testu nie ma fokusu, więc dajemy mu go i łapiemy kursor jak w grze.
			context.runOnClient(client -> {
				//? if <26.1.2 {
				client.setWindowActive(true);
				//?} else {
				/*try {
				*///?}
					//? if >=26.1.2 <26.3 {
					/*java.lang.reflect.Method focus = com.mojang.blaze3d.platform.Window.class.getDeclaredMethod("onFocus", long.class, boolean.class);
					*///?}
					//? if >=26.3 {
					/*java.lang.reflect.Method focus = com.mojang.blaze3d.platform.Window.class.getDeclaredMethod("onFocus", boolean.class);
					*///?}
					//? if >=26.1.2 {
					/*focus.setAccessible(true);
					*///?}
					//? if >=26.1.2 <26.3 {
					/*focus.invoke(client.getWindow(), client.getWindow().handle(), true);
					*///?}
					//? if >=26.3 {
					/*focus.invoke(client.getWindow(), true);
					*///?}
				//? if >=26.1.2 {
				/*} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
				*///?}
				client.mouseHandler.grabMouse();
			});
			context.waitTick();
			//? if <26.4 {
			double[] cursor = context.computeOnClient(client -> new double[] {client.mouseHandler.xpos(), client.mouseHandler.ypos()});
			//?} else {
			/*double[] cursor = context.computeOnClient(client -> new double[] {client.getWindow().getWidth() / 2.0, client.getWindow().getHeight() / 2.0});
			*///?}
			for (int step = 1; step <= 10; step++) {
				context.getInput().setCursorPos(cursor[0] + step * 40.0, cursor[1]);
				context.waitTick();
			}

			context.waitTicks(3);
			context.takeScreenshot("21_freelook");
			// Kółko myszy oddala kamerę (w dół = dalej), a slot w hotbarze się nie zmienia.
			double[] zoom = context.computeOnClient(client -> new double[] {
				//? if <26.2 {
				client.gameRenderer.getMainCamera().position().distanceTo(client.player.getEyePosition()), client.player.getInventory().getSelectedSlot()
				//?} else {
				/*client.gameRenderer.mainCamera().position().distanceTo(client.player.getEyePosition()), client.player.getInventory().getSelectedSlot()
				*///?}
			});
			for (int notch = 0; notch < 6; notch++) {
				context.getInput().scroll(-1.0);
			}

			context.waitTicks(3);
			context.takeScreenshot("21b_freelook_zoom_out");
			double[] zoomed = context.computeOnClient(client -> new double[] {
				//? if <26.2 {
				client.gameRenderer.getMainCamera().position().distanceTo(client.player.getEyePosition()), client.player.getInventory().getSelectedSlot()
				//?} else {
				/*client.gameRenderer.mainCamera().position().distanceTo(client.player.getEyePosition()), client.player.getInventory().getSelectedSlot()
				*///?}
			});
			if (zoomed[0] < zoom[0] + 2.0 || zoomed[1] != zoom[1]) {
				throw new AssertionError("Freelook: kolko nie oddala kamery (odleglosc " + zoom[0] + " -> " + zoomed[0] + ", slot " + zoom[1] + " -> " + zoomed[1] + ")");
			}
			String look = context.computeOnClient(client -> Modules.FREELOOK.active() + "/"
				//? if <26.2 {
				+ (Math.abs(client.player.getYRot() - yawBefore) < 0.01F) + "/" + (Math.abs(client.gameRenderer.getMainCamera().yRot() - yawBefore) > 5.0F));
				//?} else {
				/*+ (Math.abs(client.player.getYRot() - yawBefore) < 0.01F) + "/" + (Math.abs(client.gameRenderer.mainCamera().yRot() - yawBefore) > 5.0F));
				*///?}
			context.getInput().releaseKey(options -> pl.kerf.project.module.Freelook.key);
			context.waitTicks(2);
			boolean restored = context.computeOnClient(client -> !Modules.FREELOOK.active() && client.options.getCameraType().isFirstPerson());
			context.runOnClient(client -> Modules.FREELOOK.setEnabled(false));
			if (!"true/true/true".equals(look) || !restored) {
				throw new AssertionError("Freelook: (aktywny/postac stoi/kamera obrocona) = " + look + ", widok wrocil = " + restored);
			}

			// /calc: kolejność działań, nawiasy, przecinek, potęga; złe wyrażenie daje błąd zamiast wyniku.
			String calc = pl.kerf.project.MathExpr.format(pl.kerf.project.MathExpr.eval("2+2*3")) + " "
				+ pl.kerf.project.MathExpr.format(pl.kerf.project.MathExpr.eval("(1+2)^2")) + " "
				+ pl.kerf.project.MathExpr.format(pl.kerf.project.MathExpr.eval("2,5*2")) + " "
				+ pl.kerf.project.MathExpr.format(pl.kerf.project.MathExpr.eval("sqrt(16)-10/4"));
			boolean rejected;
			try {
				pl.kerf.project.MathExpr.eval("2+");
				rejected = false;
			} catch (IllegalArgumentException e) {
				rejected = true;
			}

			if (!"8 9 5 1.5".equals(calc) || !rejected) {
				throw new AssertionError("/calc: " + calc + ", odrzuca bledne = " + rejected);
			}

			context.runOnClient(client -> client.player.connection.sendCommand("calc 2+2*3"));
			context.waitTicks(3);
			context.takeScreenshot("22_calc_chat");

			// Chat Tweaks: trzy takie same wiadomości dają jeden wpis "(x3)" z godziną, wiadomość z nickiem gracza
			// dostaje pasek wzmianki, a własna wiadomość (nick jako nadawca) nie.
			context.runOnClient(client -> {
				//? if <26.2 {
				var chat = client.gui.getChat();
				//?} else {
				/*var chat = client.gui.hud.getChat();
				*///?}
				String name = client.getUser().getName();
				var tweaks = Modules.CHAT_TWEAKS;
				tweaks.setEnabled(true);
				chat.clearMessages(false);
				for (String text : new String[] {"Spam", "Spam", "Spam", "<Alice> hej " + name + ", chodz tu", "<" + name + "> moja wiadomosc"}) {
					//? if <26.1.2 {
					chat.addMessage(net.minecraft.network.chat.Component.literal(text));
					//?} else {
					/*chat.addClientSystemMessage(net.minecraft.network.chat.Component.literal(text));
					*///?}
				}

				try {
					var field = net.minecraft.client.gui.components.ChatComponent.class.getDeclaredField("allMessages");
					field.setAccessible(true);
					//? if <26.1.2 {
					@SuppressWarnings("unchecked")
					var all = (java.util.List<net.minecraft.client.GuiMessage>) field.get(chat);
					//?} else {
					/*@SuppressWarnings("unchecked")
					var all = (java.util.List<net.minecraft.client.multiplayer.chat.GuiMessage>) field.get(chat);
					*///?}
					String spam = all.size() == 3 ? all.get(2).content().getString() : "";
					boolean mention = all.size() == 3 && all.get(1).tag() != null && "Mention".equals(all.get(1).tag().logTag());
					boolean own = all.size() == 3 && (all.get(0).tag() == null || !"Mention".equals(all.get(0).tag().logTag()));
					if (all.size() != 3 || !spam.startsWith("[") || !spam.endsWith("Spam (x3)") || !mention || !own) {
						throw new AssertionError("Chat Tweaks: wpisow = " + all.size() + ", powtorka = '" + spam + "', wzmianka = " + mention + ", wlasna bez wzmianki = " + own);
					}
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
			context.waitTicks(3);
			context.takeScreenshot("22b_chat_tweaks");
			context.runOnClient(client -> Modules.CHAT_TWEAKS.setEnabled(false));

			// GUI Theme: menu w motywie "Las", potem z własnym (pomarańczowym) akcentem; na koniec domyślny.
			context.runOnClient(client -> SettingsScreen.select(Modules.GUI_THEME));
			context.setScreen(() -> new SettingsScreen(null));
			for (int i = 0; i < Theme.THEME_NAMES.length; i++) {
				int theme = i;
				context.runOnClient(client -> Modules.GUI_THEME.theme.set(theme));
				context.waitTicks(3);
				context.takeScreenshot("23_theme_" + theme);
			}

			// Układy menu: pływający (wyszukiwarka nad panelami) i jego lustro; ekran przebudowuje się sam po zmianie.
			context.runOnClient(client -> Modules.GUI_THEME.theme.set(0));
			// Escape zamyka panel ustawień GUI Theme, żeby było widać listę modułów i wyszukiwarkę.
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			//?} else {
			/*context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			*///?}
			context.waitTicks(10);
			for (int layout = 1; layout <= 2; layout++) {
				int value = layout;
				context.runOnClient(client -> Modules.GUI_THEME.layout.set(value));
				context.waitTicks(3);
				context.takeScreenshot("23c_layout_" + layout);
			}

			context.runOnClient(client -> SettingsScreen.select(Modules.ARMOR_HUD));
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTicks(10);
			context.takeScreenshot("23d_layout_2_module");
			context.runOnClient(client -> Modules.GUI_THEME.layout.set(0));

			// Język: każdy opis, etykieta i opcja ustawień ma tłumaczenie (oprócz nazw, które już są po angielsku).
			java.util.Set<String> sameInEnglish = java.util.Set.of("Ocean");
			java.util.List<String> missing = new java.util.ArrayList<>();
			for (pl.kerf.project.module.Module module : Modules.ALL) {
				java.util.List<String> texts = new java.util.ArrayList<>(java.util.List.of(module.description));
				for (pl.kerf.project.config.Setting<?> setting : module.settings) {
					if (setting.hidden) {
						continue;
					}

					boolean axis = setting instanceof pl.kerf.project.config.Setting.Num num && num.axis != 0;
					if (!axis) {
						texts.add(setting.label);
					}

					// Languages are listed under their own names.
					if (setting instanceof pl.kerf.project.config.Setting.Mode mode && mode != Modules.GUI_THEME.language) {
						texts.addAll(java.util.List.of(mode.options));
					}
				}

				for (String text : texts) {
					if (!pl.kerf.project.Lang.has(text) && !sameInEnglish.contains(text) && !text.matches("\\d+%")) {
						missing.add(module.id + ": " + text);
					}
				}
			}

			if (!missing.isEmpty()) {
				throw new AssertionError("Brak tłumaczeń: " + missing);
			}

			// Panel Settings po angielsku (domyślnie) i całe menu po polsku po zmianie języka.
			context.runOnClient(client -> {
				// This screen exists in the game only with the classic look.
				classicMenu();
				SettingsScreen.select(Modules.GUI_THEME);
			});
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTicks(10);
			context.takeScreenshot("23e_settings_panel_en");
			context.runOnClient(client -> Modules.GUI_THEME.language.set(1));
			context.waitTicks(3);
			context.takeScreenshot("23f_settings_panel_pl");
			context.runOnClient(client -> Modules.GUI_THEME.language.set(0));
			context.runOnClient(client -> {
				Modules.GUI_THEME.theme.set(2);
				Modules.GUI_THEME.customAccent.set(true);
				Modules.GUI_THEME.accent.set(0xFFFF8A00);
			});
			context.waitTicks(2);
			context.takeScreenshot("23b_theme_polnoc_custom_accent");
			context.runOnClient(client -> {
				Modules.GUI_THEME.reset();
				classicMenu();
			});
			context.setScreen(() -> null);

			// MC-263293 (wbudowane): Toggle Sprint i Toggle Sneak zostają włączone po śmierci i respawnie.
			context.runOnClient(client -> {
				client.options.toggleSprint().set(true);
				client.options.toggleCrouch().set(true);
			});
			context.getInput().pressKey(options -> options.keySprint);
			context.getInput().pressKey(options -> options.keyShift);
			context.waitTick();
			server.runCommand("kill @p");
			context.waitTicks(30);
			context.clickScreenButton("deathScreen.respawn");
			context.waitTicks(20);
			String toggles = context.computeOnClient(client -> client.options.keySprint.isDown() + "/" + client.options.keyShift.isDown());
			// To samo bez ekranu śmierci (natychmiastowy respawn, częsty na serwerach PvP): tu vanilla zawsze gubiła toggle.
			server.runCommand("gamerule immediate_respawn true");
			server.runCommand("kill @p");
			context.waitTicks(30);
			toggles += " | " + context.computeOnClient(client -> client.options.keySprint.isDown() + "/" + client.options.keyShift.isDown());
			server.runCommand("gamerule immediate_respawn false");
			context.runOnClient(client -> {
				client.options.toggleSprint().set(false);
				client.options.toggleCrouch().set(false);
			});
			if (!"true/true | true/true".equals(toggles)) {
				throw new AssertionError("Toggle sprint/sneak po respawnie (sprint/sneak): " + toggles);
			}

			// Klawisz menu: domyślnie prawy Shift otwiera menu moda.
			context.waitTicks(5);
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_RIGHT_SHIFT);
			//?} else {
			/*context.getInput().pressKey(InputConstants.KEY_RSHIFT);
			*///?}
			context.waitTicks(2);
			//? if <26.2 {
			if (!context.computeOnClient(client -> client.screen instanceof SettingsScreen)) {
			//?} else {
			/*if (!context.computeOnClient(client -> client.gui.screen() instanceof SettingsScreen)) {
			*///?}
				throw new AssertionError("Prawy Shift nie otworzyl menu moda");
			}

			// Zmiana klawisza w samym menu: klik w "Menu: ...", potem K. Ten sam klawisz ma być w Sterowaniu.
			double[] button = context.computeOnClient(client -> {
				//? if <26.2 {
				var screen = client.screen;
				//?} else {
				/*var screen = client.gui.screen();
				*///?}
				if (!(screen instanceof SettingsScreen settings)) {
					throw new AssertionError("Brak przycisku klawisza menu w menu moda");
				}

				// Wiersz w stopce paska bocznego, w pikselach okna (skala GUI razy skala menu).
				double scale = client.getWindow().getGuiScale() * pl.kerf.project.gui.MenuScale.factor(screen);
				double[] row = settings.menuKeyRowForTest();
				return new double[] {row[0] * scale, row[1] * scale};
			});
			context.getInput().setCursorPos(button[0], button[1]);
			//? if <26.3 {
			context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			//?} else {
			/*context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			*///?}
			context.waitTick();
			context.takeScreenshot("17_menu_key_capture");
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_K);
			//?} else {
			/*context.getInput().pressKey(InputConstants.KEY_K);
			*///?}
			context.waitTick();
			context.takeScreenshot("17b_menu_key_set");
			String bound = context.computeOnClient(client -> {
				for (net.minecraft.client.KeyMapping key : client.options.keyMappings) {
					if (key.getName().equals("key.aio_pvp.open_menu")) {
						return key.saveString();
					}
				}

				return "brak";
			});
			context.setScreen(() -> null);
			//? if <26.3 {
			context.getInput().pressKey(GLFW.GLFW_KEY_K);
			//?} else {
			/*context.getInput().pressKey(InputConstants.KEY_K);
			*///?}
			context.waitTicks(2);
			//? if <26.2 {
			boolean opened = context.computeOnClient(client -> client.screen instanceof SettingsScreen);
			//?} else {
			/*boolean opened = context.computeOnClient(client -> client.gui.screen() instanceof SettingsScreen);
			*///?}
			context.setScreen(() -> null);
			//? if <26.3 {
			context.runOnClient(client -> pl.kerf.project.gui.ModuleKeys.setMenuKey(GLFW.GLFW_KEY_RIGHT_SHIFT));
			//?} else {
			/*context.runOnClient(client -> pl.kerf.project.gui.ModuleKeys.setMenuKey(InputConstants.KEY_RSHIFT));
			*///?}
			if (!"key.keyboard.k".equals(bound) || !opened) {
				throw new AssertionError("Zmiana klawisza menu nie zadzialala: " + bound + ", otwarte=" + opened);
			}

			// Command Keys: bind J -> /trigger (komenda bez uprawnień, świat testowy nie ma cheatów). Panel z bindem na zrzucie, potem J w grze.
			server.runCommand("scoreboard objectives add aio_bind trigger");
			server.runCommand("scoreboard players enable @a aio_bind");
			context.runOnClient(client -> {
				Modules.COMMAND_KEYS.setEnabled(true);
				Modules.COMMAND_KEYS.binds.clear();
				//? if <26.3 {
				Modules.COMMAND_KEYS.binds.add(new Modules.CommandKeys.Bind(GLFW.GLFW_KEY_J, "/trigger aio_bind set 7"));
				//?} else {
				/*Modules.COMMAND_KEYS.binds.add(new Modules.CommandKeys.Bind(InputConstants.KEY_J, "/trigger aio_bind set 7"));
				*///?}
				Modules.COMMAND_KEYS.binds.add(new Modules.CommandKeys.Bind(-1, "gg"));
				SettingsScreen.select(Modules.COMMAND_KEYS);
			});
			context.setScreen(() -> new SettingsScreen(null));
			context.waitTicks(2);
			// Przewinięcie panelu w dół, żeby na zrzucie były wiersze bindów (nad nimi jest duży podgląd).
			int[] win = context.computeOnClient(client -> new int[] {client.getWindow().getScreenWidth(), client.getWindow().getScreenHeight()});
			context.getInput().setCursorPos(win[0] * 0.6, win[1] * 0.6);
			context.getInput().scroll(-10);
			context.waitTicks(10);
			context.takeScreenshot("18_command_keys");
			context.setScreen(() -> null);
			context.waitTicks(5);
			//? if <26.3 {
			context.getInput().holdKeyFor(GLFW.GLFW_KEY_J, 3);
			//?} else {
			/*context.getInput().holdKeyFor(InputConstants.KEY_J, 3);
			*///?}
			context.waitTicks(10);
			int score = server.computeOnServer(s -> {
				net.minecraft.world.scores.Scoreboard scoreboard = s.getScoreboard();
				net.minecraft.world.scores.ReadOnlyScoreInfo value = scoreboard.getPlayerScoreInfo(
					s.getPlayerList().getPlayers().get(0), scoreboard.getObjective("aio_bind")
				);
				return value == null ? 0 : value.value();
			});
			if (score != 7) {
				throw new AssertionError("Command Keys: J nie wyslal /trigger (wynik " + score + ")");
			}

			// Bind na bocznym przycisku myszy (Mouse 4), krótkie kliknięcie (wciśnięcie i puszczenie w jednym ticku).
			server.runCommand("scoreboard players enable @a aio_bind");
			context.runOnClient(client -> Modules.COMMAND_KEYS.binds.add(
				//? if <26.3 {
				new Modules.CommandKeys.Bind(pl.kerf.project.gui.ModuleKeys.MOUSE + GLFW.GLFW_MOUSE_BUTTON_4, "/trigger aio_bind set 9")
				//?} else {
				/*new Modules.CommandKeys.Bind(pl.kerf.project.gui.ModuleKeys.MOUSE + pl.kerf.project.gui.ModuleKeys.button(InputConstants.MOUSE_BUTTON_4), "/trigger aio_bind set 9")
				*///?}
			));
			//? if <26.3 {
			context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_4);
			//?} else {
			/*context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_4);
			*///?}
			context.waitTicks(10);
			int mouseScore = server.computeOnServer(s -> {
				net.minecraft.world.scores.Scoreboard scoreboard = s.getScoreboard();
				net.minecraft.world.scores.ReadOnlyScoreInfo value = scoreboard.getPlayerScoreInfo(
					s.getPlayerList().getPlayers().get(0), scoreboard.getObjective("aio_bind")
				);
				return value == null ? 0 : value.value();
			});
			context.runOnClient(client -> Modules.COMMAND_KEYS.binds.clear());
			if (mouseScore != 9) {
				throw new AssertionError("Command Keys: Mouse 4 nie wyslal /trigger (wynik " + mouseScore + ")");
			}

			// ---------- QoL: Better Tooltips, Hotbar Layout, punkt śmierci, Chest Quick Move, auto gg ----------
			boolean mediaWas = context.computeOnClient(client -> Modules.MEDIA.on());
			context.runOnClient(client -> Modules.MEDIA.setEnabled(false));
			context.runOnClient(client -> {
				var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
				sword.setDamageValue(50);
				sword.enchant(client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
					.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS), 3);
				sword.set(net.minecraft.core.component.DataComponents.REPAIR_COST, 5);
				String text = String.join("\n", sword.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(client.level), client.player,
					net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList());
				String food = String.join("\n", new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_CARROT).getTooltipLines(
					net.minecraft.world.item.Item.TooltipContext.of(client.level), client.player, net.minecraft.world.item.TooltipFlag.NORMAL)
					.stream().map(net.minecraft.network.chat.Component::getString).toList());
				System.out.println("[AIO PvP test] Better Tooltips:\n" + text + "\n" + food);
				expect(text.contains("200 / 250") && text.contains(" / V") && text.contains(pl.kerf.project.Lang.t("Kara kowadła: ") + "5")
					&& food.contains("+6"), "Better Tooltips: " + text + " | " + food);
			});

			// Hotbar Layout: zapis układu, potem zamienione sloty muszą być oznaczone.
			for (int i = 0; i < 27; i++) {
				server.runCommand("item replace entity @p inventory." + i + " with air");
			}

			server.runCommand("item replace entity @p hotbar.0 with diamond_sword");
			server.runCommand("item replace entity @p hotbar.1 with ender_pearl 16");
			server.runCommand("item replace entity @p hotbar.2 with golden_apple 8");
			server.runCommand("item replace entity @p weapon.offhand with totem_of_undying");
			server.runCommand("item replace entity @p inventory.0 with iron_sword[damage=50,enchantments={sharpness:3},repair_cost=5]");
			context.waitTicks(3);
			context.runOnClient(client -> {
				Modules.HOTBAR_GUARD.setEnabled(true);
				Modules.HOTBAR_GUARD.save(client);
			});
			server.runCommand("item replace entity @p hotbar.0 with ender_pearl 16");
			server.runCommand("item replace entity @p hotbar.1 with diamond_sword");
			server.runCommand("item replace entity @p weapon.offhand with shield");
			context.waitTicks(3);
			context.runOnClient(client -> {
				var guard = Modules.HOTBAR_GUARD;
				expect(guard.wrong(client, client.player, 0) == net.minecraft.world.item.Items.DIAMOND_SWORD
					&& guard.wrong(client, client.player, 1) == net.minecraft.world.item.Items.ENDER_PEARL
					&& guard.wrong(client, client.player, pl.kerf.project.module.HotbarGuard.OFFHAND) == net.minecraft.world.item.Items.TOTEM_OF_UNDYING
					&& guard.wrong(client, client.player, 2) == null, "Hotbar Layout: zamienione sloty");
			});
			context.takeScreenshot("08a_hotbar_layout_hud");
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(3);
			// Kursor na mieczu w ekwipunku: lepszy tooltip na zrzucie.
			double[] swordAt = context.computeOnClient(client -> {
				//? if <26.2 {
				var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.screen;
				//?} else {
				/*var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.gui.screen();
				*///?}
				var accessor = (pl.kerf.project.mixin.ContainerScreenAccessor) screen;
				var slot = screen.getMenu().getSlot(9);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(accessor.aio$left() + slot.x + 8) * scale, (accessor.aio$top() + slot.y + 8) * scale};
			});
			context.getInput().setCursorPos(swordAt[0], swordAt[1]);
			context.waitTicks(3);
			context.takeScreenshot("08b_hotbar_layout_inventory_tooltip");
			context.runOnClient(client -> client.player.getInventory().setItem(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_PORKCHOP)));
			context.waitTicks(3);
			context.takeScreenshot("08b2_food_tooltip");
			context.setScreen(() -> null);
			context.runOnClient(client -> {
				Modules.HOTBAR_GUARD.clear(client);
				Modules.HOTBAR_GUARD.setEnabled(false);
			});

			// The respawn place is random, and a chest put between the blocks of the arena would not open.
			server.runCommand("tp @p 60.5 -60 60.5 0 10");
			context.waitTicks(20);

			// Punkt śmierci: odliczanie 5:00, znika po dojściu.
			context.runOnClient(client -> {
				Modules.WAYPOINTS.setEnabled(true);
				var pos = client.player.blockPosition();
				Modules.WAYPOINTS.create(client, "Śmierć 12:00", pos.getX(), pos.getY(), pos.getZ() + 8, 0xFFFF3030, "");
				var point = Modules.WAYPOINTS.here(client).stream().filter(p -> p.name().equals("Śmierć 12:00")).findFirst().orElseThrow();
				Modules.WAYPOINTS.markDeath(point);
				Modules.WAYPOINTS.looks.all().get(0).layer("name").show = pl.kerf.project.render.MarkerLook.ALWAYS;
				long left = Modules.WAYPOINTS.deathLeft(point);
				expect(left > 290_000 && left <= 300_000, "Punkt śmierci: odliczanie " + left);
				client.player.setYRot(0.0F);
				client.player.setXRot(10.0F);
			});
			context.waitTicks(3);
			context.takeScreenshot("08c_death_point");
			server.runCommand("execute as @p at @s run tp @s ~ ~ ~8");
			context.waitTicks(10);
			context.runOnClient(client -> {
				expect(Modules.WAYPOINTS.here(client).stream().noneMatch(p -> p.name().equals("Śmierć 12:00")), "Punkt śmierci: nie zniknął po dojściu");
				Modules.WAYPOINTS.setEnabled(false);
				Modules.WAYPOINTS.looks.all().get(0).layer("name").show = pl.kerf.project.render.MarkerLook.AIM;
			});

			// Chest Quick Move: klik w ikonkę "zabierz wszystko", potem "włóż wszystko".
			server.runCommand("execute at @p run setblock ~ ~ ~2 chest{Items:[{Slot:0b,id:\"minecraft:cobblestone\",count:32},{Slot:5b,id:\"minecraft:arrow\",count:20}]}");
			context.waitTicks(5);
			context.runOnClient(client -> {
				var pos = client.player.blockPosition().offset(0, 0, 2);
				client.gameMode.useItemOn(client.player, net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
			});
			context.waitTicks(20);
			double[] takeAt = context.computeOnClient(client -> {
				//? if <26.2 {
				var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.screen;
				//?} else {
				/*var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.gui.screen();
				*///?}
				expect(screen != null && pl.kerf.project.module.QuickMove.supported(screen), "Chest Quick Move: skrzynia się nie otworzyła");
				var accessor = (pl.kerf.project.mixin.ContainerScreenAccessor) screen;
				int[] at = pl.kerf.project.module.QuickMove.button(accessor.aio$left(), accessor.aio$top(), accessor.aio$width(), pl.kerf.project.module.QuickMove.TAKE);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(at[0] + 9) * scale, (at[1] + 9) * scale};
			});
			context.getInput().setCursorPos(takeAt[0], takeAt[1]);
			context.waitTicks(15);
			context.takeScreenshot("08d_chest_quick_move");
			//? if <26.3 {
			context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			//?} else {
			/*context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			*///?}
			context.waitTicks(10);
			context.runOnClient(client -> {
				//? if <26.2 {
				var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.screen;
				//?} else {
				/*var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.gui.screen();
				*///?}
				var menu = screen.getMenu();
				expect(pl.kerf.project.module.QuickMove.slots(menu, pl.kerf.project.module.QuickMove.TAKE).isEmpty()
					&& client.player.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE) == 32, "Chest Quick Move: zabierz wszystko");
				Modules.QUICK_MOVE.start(screen, pl.kerf.project.module.QuickMove.MATCH);
			});
			context.waitTicks(10);
			context.runOnClient(client -> expect(client.player.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE) == 32,
				"Chest Quick Move: pusta skrzynia nie ma pasujących, nic nie powinno wrócić"));
			context.runOnClient(client -> {
				//? if <26.2 {
				var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.screen;
				//?} else {
				/*var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) client.gui.screen();
				*///?}
				Modules.QUICK_MOVE.start(screen, pl.kerf.project.module.QuickMove.PUT);
			});
			context.waitTicks(20);
			context.runOnClient(client -> expect(java.util.stream.IntStream.range(9, 36).allMatch(i -> client.player.getInventory().getItem(i).isEmpty())
				&& client.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_SWORD) == 0
				&& client.player.getInventory().getItem(1).is(net.minecraft.world.item.Items.DIAMOND_SWORD),
				"Chest Quick Move: włóż wszystko (hotbar zostaje): cobble " + client.player.getInventory().countItem(net.minecraft.world.item.Items.COBBLESTONE)
				+ " sword " + client.player.getInventory().countItem(net.minecraft.world.item.Items.IRON_SWORD) + " slot1 " + client.player.getInventory().getItem(1)
				+ " busy " + Modules.QUICK_MOVE.busy()));
			context.setScreen(() -> null);
			server.runCommand("execute at @p run setblock ~ ~ ~2 air");

			// Auto gg: pierwsza wiadomość z listy, a drugi raz zaraz po nim blokuje przerwa.
			context.runOnClient(client -> {
				var fightReport = Modules.FIGHT_REPORT;
				fightReport.gg.set(true);
				fightReport.ggMessages.set("gg, wp");
				fightReport.ggPick.set(1);
				pl.kerf.project.module.FightTracker.lastGgText = null;
				pl.kerf.project.module.FightTracker.sendGg(client, "Rywal_");
				String first = pl.kerf.project.module.FightTracker.lastGgText;
				pl.kerf.project.module.FightTracker.lastGgText = null;
				pl.kerf.project.module.FightTracker.sendGg(client, "Rywal_");
				expect("gg".equals(first) && pl.kerf.project.module.FightTracker.lastGgText == null, "Auto gg: " + first);
				fightReport.gg.reset();
				fightReport.ggMessages.reset();
				fightReport.ggPick.reset();
			});
			context.waitTicks(5);
			context.takeScreenshot("08e_auto_gg_chat");
			context.runOnClient(client -> Modules.MEDIA.setEnabled(mediaWas));
		}

		menuTour(context);
	}
}
