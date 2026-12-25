package pl.kerf.project.test;

//? if <26.1.2 {
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import pl.kerf.project.hud.InfoHud;
import pl.kerf.project.mixin.ContainerScreenAccessor;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;
import pl.kerf.project.screen.ScreenExtras;

/** Every module on its own: the same scene without it and with it, played with real keys. All results are printed, then the tour fails if any is bad. */
final class ModuleTour {
	private interface Case {
		String run() throws Exception;
	}

	private static final String ONLY = System.getenv("AIO_ONLY");

	private final ClientGameTestContext context;
	private final Consumer<String> command;
	private final List<String> bad = new ArrayList<>();
	private int count;

	ModuleTour(ClientGameTestContext context, Consumer<String> command) {
		this.context = context;
		this.command = command;
	}

	/** Runs in the title screen: the countdown ends in a real connection attempt. */
	static void reconnect(ClientGameTestContext context) {
		context.runOnClient(client -> {
			Modules.AUTO_RECONNECT.setEnabled(true);
			Modules.AUTO_RECONNECT.delay.set(Modules.AUTO_RECONNECT.delay.min);
			try {
				var last = ScreenExtras.class.getDeclaredField("lastServer");
				last.setAccessible(true);
				last.set(null, new ServerData("test", "127.0.0.1:1", ServerData.Type.OTHER));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}

			client.setScreen(new net.minecraft.client.gui.screens.DisconnectedScreen(new net.minecraft.client.gui.screens.TitleScreen(), Component.literal("Kicked"), Component.literal("test")));
		});
		context.waitTicks(3);
		context.takeScreenshot("20_auto_reconnect");
		boolean connecting = false;
		for (int i = 0; i < 2400 && !connecting; i++) {
			context.waitTick();
			connecting = context.computeOnClient(client -> client.screen instanceof net.minecraft.client.gui.screens.ConnectScreen);
		}

		System.out.println("MODULE " + (connecting ? "ok   " : "FAIL ") + "auto_reconnect connects again: " + connecting);
		context.runOnClient(client -> Modules.AUTO_RECONNECT.setEnabled(false));
		context.waitTicks(20);
		context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
		if (!connecting) {
			throw new AssertionError("Auto Reconnect did not connect");
		}
	}

	// ---------- tools ----------

	private void test(Module module, Case run) {
		this.test(module.id, module, run);
	}

	/** The case returns null when the module works, else what is wrong. */
	private void test(String name, Module module, Case run) {
		// AIO_ONLY=health,crosshair runs only these modules.
		if (ONLY != null && !List.of(ONLY.split(",")).contains(module.id)) {
			return;
		}

		this.count++;
		String wrong;
		try {
			this.base();
			wrong = run.run();
		} catch (Throwable e) {
			wrong = "exception " + e;
			e.printStackTrace();
		}

		System.out.println("MODULE " + (wrong == null ? "ok   " : "FAIL ") + name + (wrong == null ? "" : ": " + wrong));
		if (wrong != null) {
			this.bad.add(name + ": " + wrong);
		}

		for (var key : new int[] {0, 1}) {
			this.context.getInput().releaseMouse(key);
		}

		this.context.getInput().releaseKey(o -> o.keyUp);
		this.context.getInput().releaseKey(o -> o.keyJump);
		this.context.getInput().releaseKey(o -> o.keyShift);
		this.context.getInput().releaseKey(o -> o.keyUse);
		this.context.getInput().releaseAlt();
	}

	private void cmd(String... commands) {
		for (String text : commands) {
			this.command.accept(text);
		}
	}

	private void ticks(int n) {
		this.context.waitTicks(n);
	}

	private void base() {
		this.context.setScreen(() -> null);
		this.context.runOnClient(client -> {
			Modules.ALL.forEach(module -> module.setEnabled(false));
			client.options.setCameraType(CameraType.FIRST_PERSON);
			client.player.setTicksFrozen(0);
			client.gui.getChat().clearMessages(true);
			client.particleEngine.clearParticles();
		});
		this.cmd("tick unfreeze", "ride @a[limit=1] dismount", "gamemode creative @a", "kill @e[type=!player]", "clear @a", "effect clear @a", "time set 6000",
			"fill -12 -60 -12 12 -48 16 air", "fill -12 -61 -12 12 -61 16 grass_block", "tp @a 0.5 -60 0.5 0 0");
		// Killed mobs fall over for a second and leave smoke and meat.
		this.ticks(24);
		this.cmd("kill @e[type=!player]");
		this.ticks(3);
		this.context.runOnClient(client -> {
			client.player.getInventory().setSelectedSlot(0);
			client.particleEngine.clearParticles();
			client.gui.getChat().clearMessages(true);
			client.getToastManager().clear();
		});
	}

	private void on(Module module) {
		this.context.runOnClient(client -> module.setEnabled(true));
	}

	private void off(Module module) {
		this.context.runOnClient(client -> module.setEnabled(false));
	}

	private BufferedImage shot(String name) throws java.io.IOException {
		return javax.imageio.ImageIO.read(this.context.takeScreenshot("20_" + name).toFile());
	}

	private static int diff(BufferedImage a, BufferedImage b) {
		int changed = 0;
		for (int y = 0; y < a.getHeight(); y++) {
			for (int x = 0; x < a.getWidth(); x++) {
				int p = a.getRGB(x, y);
				int q = b.getRGB(x, y);
				if (Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255)) > 36) {
					changed++;
				}
			}
		}

		return changed;
	}

	private static int pixels(BufferedImage image, IntPredicate wanted) {
		int found = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (wanted.test(image.getRGB(x, y))) {
					found++;
				}
			}
		}

		return found;
	}

	private static boolean rgb(int p, int r, int g, int b, int off) {
		return Math.abs((p >> 16 & 255) - r) <= off && Math.abs((p >> 8 & 255) - g) <= off && Math.abs((p & 255) - b) <= off;
	}

	/** The picture has to change with the module, more than it changes by itself. */
	private String look(Module module, int wait) throws Exception {
		return this.look(module.id, module, wait);
	}

	private String look(String name, Module module, int wait) throws Exception {
		this.context.runOnClient(client -> client.particleEngine.clearParticles());
		BufferedImage first = this.shot(name + "_a");
		this.ticks(wait);
		this.context.runOnClient(client -> client.particleEngine.clearParticles());
		BufferedImage before = this.shot(name + "_a");
		this.on(module);
		this.ticks(wait);
		this.context.runOnClient(client -> client.particleEngine.clearParticles());
		BufferedImage after = this.shot(name + "_b");
		int noise = diff(first, before);
		int changed = diff(before, after);
		return changed > noise * 2 + 25 ? null : "picture does not change: " + changed + " px, without the module " + noise;
	}

	/** Text of a one-line HUD module, read after a tick, as the HUD draws it. */
	private String text(InfoHud hud) {
		return this.context.computeOnClient(client -> {
			try {
				hud.width(client, false);
				var field = InfoHud.class.getDeclaredField("current");
				field.setAccessible(true);
				Component text = (Component) field.get(hud);
				return text == null ? "null" : text.getString();
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	private void hud(InfoHud hud, String pattern, Case scene) {
		this.test(hud, () -> {
			String wrong = scene.run();
			if (wrong != null) {
				return wrong;
			}

			this.on(hud);
			this.ticks(2);
			String text = this.text(hud);
			System.out.println("MODULE      " + hud.id + " shows \"" + text + "\"");
			BufferedImage with = this.shot(hud.id + "_b");
			this.off(hud);
			this.ticks(2);
			BufferedImage without = this.shot(hud.id + "_a");
			return !text.matches(pattern) ? "text \"" + text + "\"" : diff(with, without) < 25 ? "text is not on the screen" : null;
		});
	}

	private void use() {
		this.context.getInput().pressKey(o -> o.keyUse);
		this.ticks(6);
	}

	private void attack() {
		this.context.getInput().pressKey(o -> o.keyAttack);
	}

	private String block(int x, int y, int z) {
		return this.context.computeOnClient(client -> client.level.getBlockState(new BlockPos(x, y, z)).getBlock().toString());
	}

	private int particle(ParticleOptions kind, double dz) {
		return this.context.computeOnClient(client -> {
			client.particleEngine.clearParticles();
			for (int i = 0; i < 5; i++) {
				client.level.addAlwaysVisibleParticle(kind, client.player.getX(), client.player.getY() + 1, client.player.getZ() + dz, 0, 0, 0);
			}

			client.particleEngine.tick();
			return Integer.parseInt(client.particleEngine.countParticles().trim());
		});
	}

	private String particles(Module module, ParticleOptions kind, double dz, boolean hidden) {
		int before = this.particle(kind, dz);
		this.on(module);
		int after = this.particle(kind, dz);
		return before > 0 && (after == 0) == hidden ? null : "particles " + before + " -> " + after;
	}

	/** Mouse over a slot of the open window. */
	private void hover(int slot) {
		double[] at = this.context.computeOnClient(client -> {
			var screen = (AbstractContainerScreen<?>) client.screen;
			var box = (ContainerScreenAccessor) screen;
			var place = screen.getMenu().slots.get(slot);
			double scale = client.getWindow().getGuiScale();
			return new double[] {(box.aio$left() + place.x + 8) * scale, (box.aio$top() + place.y + 8) * scale};
		});
		this.context.getInput().setCursorPos(at[0], at[1]);
		this.ticks(2);
	}

	private void inventory() {
		this.context.getInput().pressKey(o -> o.keyInventory);
		this.ticks(4);
	}

	private String tooltip(ItemStack stack) {
		return this.context.computeOnClient(client -> net.minecraft.client.gui.screens.Screen.getTooltipFromItem(client, stack).stream().map(Component::getString).toList().toString());
	}

	private RemotePlayer bot() {
		return this.context.computeOnClient(client -> {
			var bot = new RemotePlayer(client.level, new com.mojang.authlib.GameProfile(UUIDUtil.createOfflinePlayerUUID("Enemy_"), "Enemy_"));
			bot.setId(987654);
			bot.setPos(0.5, -60, 3.5);
			client.level.addEntity(bot);
			return bot;
		});
	}

	// ---------- the tour ----------

	void run() {
		this.cmd("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "weather clear", "gamerule natural_health_regeneration false", "gamerule random_tick_speed 0");
		this.context.runOnClient(client -> {
			client.options.particles().set(net.minecraft.server.level.ParticleStatus.ALL);
			client.options.bobView().set(true);
		});
		this.hudTexts();
		this.behaviour();
		this.world();
		this.screens();
		this.base();
		System.out.println("MODULE SUM " + this.count + " checks, bad " + this.bad.size());
		if (!this.bad.isEmpty()) {
			throw new AssertionError("modules: " + this.bad);
		}
	}

	private void hudTexts() {
		this.hud(Modules.CLOCK, ".*\\d+:\\d\\d.*", () -> null);
		this.hud(Modules.PING, ".*\\d+ ms.*", () -> null);
		this.hud(Modules.FPS, ".*\\d+.*", () -> null);
		this.hud(Modules.SERVER_ADDRESS, "Singleplayer", () -> null);
		this.hud(Modules.DAY, "Day: 3", () -> {
			this.cmd("time set 78000");
			this.ticks(25);
			return null;
		});
		this.hud(Modules.SLEEP_TIMER, ".*\\d:\\d\\d.*", () -> null);
		this.hud(Modules.CPS, "CPS: [34] \\| [12]", () -> {
			for (int i = 0; i < 4; i++) {
				this.context.getInput().pressMouse(0);
			}

			this.context.getInput().pressMouse(1);
			this.context.getInput().pressMouse(1);
			return null;
		});
		this.hud(Modules.SPEEDOMETER, "[45]\\.\\d\\d m/s", () -> {
			this.context.getInput().holdKey(o -> o.keyUp);
			this.ticks(20);
			return null;
		});
		this.hud(Modules.SPRINT_STATUS, ".*Sneak.*", () -> {
			this.context.getInput().holdKey(o -> o.keyShift);
			this.ticks(5);
			return null;
		});
		this.scene(Modules.BOW_PITCH, 3, "item replace entity @a hotbar.0 with bow", "tp @a 0.5 -60 0.5 0 30");
		this.test(Modules.ELYTRA_PITCH, () -> {
			this.cmd("gamemode survival @a", "item replace entity @a armor.chest with elytra", "tp @a 0.5 200 0.5 0 0");
			this.ticks(10);
			this.context.getInput().holdKeyFor(o -> o.keyJump, 3);
			this.ticks(6);
			if (!this.context.computeOnClient(client -> client.player.isFallFlying())) {
				return "scene: not flying";
			}

			String wrong = this.look(Modules.ELYTRA_PITCH, 2);
			this.cmd("gamemode creative @a");
			return wrong;
		});
		for (InfoHud hud : new InfoHud[] {Modules.REACH, Modules.COMBO}) {
			this.hud(hud, hud == Modules.REACH ? "Reach: [12]\\.\\d\\d" : "3 Combo", () -> {
				this.cmd("gamemode survival @a", "summon mannequin 0.5 -60 3.0 {immovable:1b}");
				this.on(hud);
				this.ticks(25);
				for (int i = 0; i < 3; i++) {
					this.attack();
					this.ticks(14);
				}

				return null;
			});
		}
	}

	private void behaviour() {
		for (boolean enabled : new boolean[] {false, true}) {
			String mode = enabled ? " on" : " off";
			this.test("anti_amethyst" + mode, Modules.ANTI_AMETHYST, () -> {
				this.cmd("setblock 0 -59 2 budding_amethyst");
				this.context.runOnClient(client -> Modules.ANTI_AMETHYST.setEnabled(enabled));
				this.ticks(5);
				this.attack();
				this.ticks(8);
				String block = this.block(0, -59, 2);
				return block.contains("amethyst") == enabled ? null : block;
			});
			this.test("anti_strip" + mode, Modules.ANTI_STRIP, () -> {
				this.cmd("setblock 0 -59 2 oak_log", "item replace entity @a hotbar.0 with iron_axe");
				this.context.runOnClient(client -> Modules.ANTI_STRIP.setEnabled(enabled));
				this.ticks(5);
				this.use();
				String block = this.block(0, -59, 2);
				if (block.contains("stripped") == enabled) {
					return block;
				}

				this.context.getInput().holdKey(o -> o.keyShift);
				this.ticks(3);
				this.use();
				block = this.block(0, -59, 2);
				return block.contains("stripped") ? null : "with Shift: " + block;
			});
			this.test("no_sign_gui" + mode, Modules.NO_SIGN_GUI, () -> {
				this.cmd("setblock 0 -59 2 stone", "item replace entity @a hotbar.0 with oak_sign");
				this.context.runOnClient(client -> Modules.NO_SIGN_GUI.setEnabled(enabled));
				this.ticks(5);
				this.use();
				String screen = this.context.computeOnClient(client -> client.screen == null ? "none" : client.screen.getClass().getSimpleName());
				boolean placed = this.block(0, -59, 1).contains("sign");
				return placed && screen.equals("none") == enabled ? null : "sign placed " + placed + ", window " + screen;
			});
			this.test("cooldown_fix" + mode, Modules.COOLDOWN_FIX, () -> {
				this.cmd("item replace entity @a hotbar.0 with diamond_axe");
				this.context.runOnClient(client -> Modules.COOLDOWN_FIX.setEnabled(enabled));
				this.ticks(40);
				float charge = this.context.computeOnClient(client -> {
					client.player.swing(InteractionHand.MAIN_HAND);
					return client.player.getAttackStrengthScale(0.0F);
				});
				return charge < 0.5F == enabled ? null : "charge " + charge;
			});
			this.test("unfocused_fps" + mode, Modules.UNFOCUSED_FPS, () -> {
				int limit = this.context.computeOnClient(client -> {
					Modules.UNFOCUSED_FPS.setEnabled(enabled);
					boolean active = client.isWindowActive();
					client.setWindowActive(false);
					int result = client.getFramerateLimitTracker().getFramerateLimit();
					client.setWindowActive(active);
					return result;
				});
				return limit == Modules.UNFOCUSED_FPS.limit.i() == enabled ? null : "limit " + limit;
			});
			this.test("chat_history" + mode, Modules.CHAT_HISTORY, () -> {
				int kept = this.context.computeOnClient(client -> {
					Modules.CHAT_HISTORY.setEnabled(enabled);
					for (int i = 0; i < 300; i++) {
						client.gui.getChat().addMessage(Component.literal("line " + i));
					}

					var field = net.minecraft.client.gui.components.ChatComponent.class.getDeclaredField("allMessages");
					field.setAccessible(true);
					return ((List<?>) field.get(client.gui.getChat())).size();
				});
				return kept == (enabled ? 300 : 100) ? null : "kept " + kept;
			});
		}

		this.test(Modules.NO_JUMP_DELAY, () -> {
			this.cmd("gamemode survival @a", "fill -2 -58 -2 2 -58 2 stone");
			this.ticks(5);
			int[] jumps = new int[2];
			for (int turn = 0; turn < 2; turn++) {
				boolean enabled = turn == 1;
				this.context.runOnClient(client -> Modules.NO_JUMP_DELAY.setEnabled(enabled));
				this.context.getInput().holdKey(o -> o.keyJump);
				boolean ground = true;
				for (int i = 0; i < 60; i++) {
					this.ticks(1);
					boolean now = this.context.computeOnClient(client -> client.player.onGround());
					jumps[turn] += ground && !now ? 1 : 0;
					ground = now;
				}

				this.context.getInput().releaseKey(o -> o.keyJump);
				this.ticks(15);
			}

			return jumps[1] > jumps[0] ? null : "jumps in 3 s: " + jumps[0] + " -> " + jumps[1];
		});
		this.test(Modules.FAST_XP, () -> {
			this.cmd("gamemode survival @a", "tp @a 0.5 -60 0.5 0 60");
			int[] thrown = new int[2];
			for (int turn = 0; turn < 2; turn++) {
				boolean enabled = turn == 1;
				this.cmd("item replace entity @a hotbar.0 with experience_bottle 64");
				this.context.runOnClient(client -> Modules.FAST_XP.setEnabled(enabled));
				this.ticks(5);
				this.context.getInput().holdKeyFor(o -> o.keyUse, 20);
				this.ticks(5);
				thrown[turn] = 64 - this.context.computeOnClient(client -> client.player.getMainHandItem().getCount());
			}

			return thrown[1] >= thrown[0] * 2 ? null : "bottles in 1 s: " + thrown[0] + " -> " + thrown[1];
		});
		this.test(Modules.ELDER_GUARDIAN, () -> this.particles(Modules.ELDER_GUARDIAN, ParticleTypes.ELDER_GUARDIAN, 0, true));
		this.test(Modules.NO_EXPLOSION_PARTICLES, () -> this.particles(Modules.NO_EXPLOSION_PARTICLES, ParticleTypes.EXPLOSION, 3, true));
		var bubble = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF00FF00);
		this.test(Modules.NO_POTION_PARTICLES, () -> this.particles(Modules.NO_POTION_PARTICLES, bubble, 0, true));
		this.test("no_potion_particles of others", Modules.NO_POTION_PARTICLES, () -> this.particles(Modules.NO_POTION_PARTICLES, bubble, 4, false));
		this.test("hide lava", Modules.HIDE, () -> this.particles(Modules.HIDE, ParticleTypes.LAVA, 3, true));
	}

	private void world() {
		this.test(Modules.FULLBRIGHT, () -> {
			this.cmd("time set midnight");
			this.ticks(25);
			return this.look(Modules.FULLBRIGHT, 5);
		});
		this.test(Modules.FOG, () -> {
			this.ticks(20);
			return this.look(Modules.FOG, 5);
		});
		this.test(Modules.LOW_FIRE, () -> {
			this.cmd("gamemode survival @a", "effect give @a fire_resistance 100 0 true", "setblock 0 -61 0 netherrack", "setblock 0 -60 0 fire");
			this.ticks(10);
			this.cmd("tick freeze");
			this.ticks(5);
			IntPredicate flame = p -> (p >> 16 & 255) > (p & 255) + 110 && (p >> 16 & 255) > (p >> 8 & 255) + 50;
			int before = pixels(this.shot("low_fire_a"), flame);
			this.on(Modules.LOW_FIRE);
			this.ticks(5);
			int after = pixels(this.shot("low_fire_b"), flame);
			return before > 5000 && after < before * 0.7 ? null : "flame " + before + " -> " + after;
		});
		this.test(Modules.DAMAGE_TINT, () -> {
			this.cmd("gamemode survival @a", "effect give @a instant_health 1 4 true");
			this.ticks(30);
			this.cmd("damage @a[limit=1] 15");
			this.ticks(40);
			BufferedImage before = this.shot("damage_tint_a");
			this.on(Modules.DAMAGE_TINT);
			this.ticks(40);
			BufferedImage after = this.shot("damage_tint_b");
			int y = before.getHeight() / 3;
			int was = before.getRGB(3, y);
			int now = after.getRGB(3, y);
			this.cmd("effect give @a instant_health 1 4 true");
			this.ticks(5);
			return (now >> 8 & 255) < (was >> 8 & 255) - 30 ? null : "edge " + Integer.toHexString(was) + " -> " + Integer.toHexString(now);
		});
		this.test(Modules.TOTEM, () -> {
			int[] size = new int[2];
			for (int turn = 0; turn < 2; turn++) {
				boolean enabled = turn == 1;
				this.context.runOnClient(client -> {
					Modules.TOTEM.setEnabled(enabled);
					client.gameRenderer.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING));
				});
				this.ticks(20);
				size[turn] = pixels(this.shot("totem_" + (enabled ? "b" : "a")), p -> (p >> 16 & 255) > (p & 255) + 45 && (p >> 8 & 255) < 180);
				this.ticks(30);
			}

			return size[1] > 0 && size[1] < size[0] * 0.6 ? null : "totem size " + size[0] + " -> " + size[1];
		});
		this.test(Modules.OWN_NAME, () -> {
			this.context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			this.ticks(5);
			return this.look(Modules.OWN_NAME, 3);
		});
		this.test(Modules.NO_CAMERA_SHAKE, () -> {
			int[] range = new int[2];
			for (int turn = 0; turn < 2; turn++) {
				boolean enabled = turn == 1;
				this.context.runOnClient(client -> Modules.NO_CAMERA_SHAKE.setEnabled(enabled));
				this.context.getInput().holdKey(o -> o.keyUp);
				this.ticks(20);
				int low = Integer.MAX_VALUE;
				int high = 0;
				for (int i = 0; i < 12; i++) {
					this.ticks(1);
					BufferedImage image = this.shot("no_camera_shake_" + (enabled ? "b" : "a"));
					int row = 0;
					while (row < image.getHeight() - 1 && (image.getRGB(60, row) & 255) >= (image.getRGB(60, row) >> 8 & 255)) {
						row++;
					}

					low = Math.min(low, row);
					high = Math.max(high, row);
				}

				range[turn] = high - low;
				this.context.getInput().releaseKey(o -> o.keyUp);
			}

			return range[0] >= 2 && range[1] < range[0] ? null : "horizon moves " + range[0] + " -> " + range[1] + " px";
		});
		this.test(Modules.FISHING_LINE, () -> {
			this.cmd("item replace entity @a hotbar.0 with fishing_rod", "tp @a 0.5 -60 0.5 0 -10");
			this.ticks(10);
			this.use();
			this.ticks(20);
			IntPredicate red = p -> (p >> 16 & 255) > 170 && (p >> 8 & 255) < 60 && (p & 255) < 60;
			int before = pixels(this.shot("fishing_line_a"), red);
			this.on(Modules.FISHING_LINE);
			this.ticks(3);
			int after = pixels(this.shot("fishing_line_b"), red);
			return after > before + 20 ? null : "red line " + before + " -> " + after;
		});
		this.test(Modules.SHULKER_GLOW, () -> {
			this.cmd("tick freeze", "summon shulker_bullet 0.5 -58.6 4.5");
			this.ticks(10);
			IntPredicate pink = p -> rgb(p, 255, 85, 255, 40);
			int before = pixels(this.shot("shulker_glow_a"), pink);
			this.on(Modules.SHULKER_GLOW);
			this.ticks(3);
			int after = pixels(this.shot("shulker_glow_b"), pink);
			return after > before + 10 ? null : "outline " + before + " -> " + after;
		});
		this.test(Modules.INVISIBLE_HAND, () -> {
			this.cmd("effect give @a invisibility 100 0 true");
			this.ticks(20);
			return this.look(Modules.INVISIBLE_HAND, 10);
		});
		this.test(Modules.BOAT_VIEW, () -> {
			this.cmd("item replace entity @a hotbar.0 with lime_concrete", "summon oak_boat 0.5 -60 0.5");
			this.ticks(5);
			this.cmd("ride @a[limit=1] mount @e[type=oak_boat,limit=1]");
			this.ticks(5);
			this.context.getInput().holdKey(o -> o.keyUp);
			this.ticks(20);
			IntPredicate lime = p -> (p >> 8 & 255) > (p >> 16 & 255) + 40 && (p >> 8 & 255) > 110 && (p & 255) < 60;
			int before = pixels(this.shot("boat_view_a"), lime);
			this.on(Modules.BOAT_VIEW);
			this.ticks(20);
			int after = pixels(this.shot("boat_view_b"), lime);
			return after > before + 500 ? null : "item in hand " + before + " -> " + after;
		});
		this.test(Modules.BREEDING_TIMER, () -> {
			this.on(Modules.BREEDING_TIMER);
			this.cmd("gamemode survival @a", "summon cow 0.5 -60 3.0 {NoAI:1b,Silent:1b}", "item replace entity @a hotbar.0 with wheat 8", "tp @a 0.5 -60 0.5 0 15");
			this.ticks(10);
			this.use();
			this.ticks(80);
			this.context.runOnClient(client -> client.particleEngine.clearParticles());
			BufferedImage with = this.shot("breeding_timer_b");
			this.off(Modules.BREEDING_TIMER);
			BufferedImage without = this.shot("breeding_timer_a");
			int left = this.context.computeOnClient(client -> client.player.getMainHandItem().getCount());
			return left == 7 && diff(with, without) > 25 ? null : "wheat left " + left + ", timer pixels " + diff(with, without);
		});
		this.test(Modules.ENTITY_DISTANCE, () -> {
			this.context.runOnClient(client -> Modules.ENTITY_DISTANCE.passive.set(8.0));
			this.cmd("summon pig 0.5 -60 12.5 {NoAI:1b}");
			this.ticks(10);
			String wrong = this.look(Modules.ENTITY_DISTANCE, 3);
			this.context.runOnClient(client -> Modules.ENTITY_DISTANCE.reset());
			return wrong;
		});
		this.test("hide ground arrows", Modules.HIDE, () -> {
			this.cmd("summon arrow 0.5 -59 3.5", "summon arrow 1.0 -59 3.5");
			this.ticks(20);
			return this.look("hide_ground", Modules.HIDE, 3);
		});
		this.test("hide stuck arrows", Modules.HIDE, () -> {
			RemotePlayer bot = this.bot();
			this.context.runOnClient(client -> {
				bot.setArrowCount(60);
				Modules.HIDE.groundArrows.set(false);
			});
			this.ticks(5);
			String wrong = this.look("hide_stuck", Modules.HIDE, 3);
			this.context.runOnClient(client -> {
				client.level.removeEntity(bot.getId(), Entity.RemovalReason.DISCARDED);
				Modules.HIDE.reset();
			});
			return wrong;
		});
		this.test("hide frost", Modules.HIDE, () -> {
			this.cmd("gamemode survival @a");
			this.ticks(5);
			BufferedImage[] shots = new BufferedImage[2];
			for (int turn = 0; turn < 2; turn++) {
				boolean enabled = turn == 1;
				this.context.runOnClient(client -> Modules.HIDE.setEnabled(enabled));
				this.cmd("setblock 0 -60 0 powder_snow", "setblock 0 -59 0 powder_snow");
				this.ticks(160);
				this.cmd("fill 0 -60 0 0 -59 0 air");
				this.ticks(3);
				shots[turn] = this.shot("hide_frost_" + (enabled ? "b" : "a"));
				this.ticks(80);
			}

			IntPredicate ice = p -> (p & 255) > 215 && (p >> 8 & 255) > (p >> 16 & 255) + 50;
			int before = pixels(shots[0], ice);
			int after = pixels(shots[1], ice);
			this.cmd("effect give @a instant_health 1 4 true");
			return before > after * 3 + 1000 ? null : "frost " + before + " -> " + after;
		});
		this.test("hide entity fire", Modules.HIDE, () -> {
			this.context.runOnClient(client -> Modules.HIDE.entityFire.set(true));
			this.cmd("summon pig 0.5 -60 3.5 {NoAI:1b,HasVisualFire:1b}");
			this.ticks(10);
			this.cmd("tick freeze");
			this.ticks(5);
			String wrong = this.look("hide_fire", Modules.HIDE, 3);
			this.context.runOnClient(client -> Modules.HIDE.reset());
			return wrong;
		});
		this.test("hide spawner", Modules.HIDE, () -> {
			this.context.runOnClient(client -> Modules.HIDE.spawner.set(true));
			this.cmd("setblock 0 -59 2 spawner{SpawnData:{entity:{id:\"minecraft:pig\"}},RequiredPlayerRange:0s}");
			this.ticks(10);
			String wrong = this.look("hide_spawner", Modules.HIDE, 3);
			this.context.runOnClient(client -> Modules.HIDE.reset());
			return wrong;
		});
		this.test("hide frame maps", Modules.HIDE, () -> {
			this.context.runOnClient(client -> Modules.HIDE.frameMaps.set(true));
			this.cmd("setblock 0 -59 3 stone", "item replace entity @a hotbar.0 with map");
			this.ticks(5);
			this.use();
			this.cmd("summon item_frame 0 -59 2 {Facing:2b,Item:{id:\"minecraft:filled_map\",count:1,components:{\"minecraft:map_id\":0}}}", "clear @a");
			this.ticks(20);
			String wrong = this.look("hide_map", Modules.HIDE, 3);
			this.context.runOnClient(client -> Modules.HIDE.reset());
			return wrong;
		});

		String pig = "summon pig 0.5 -60 3.5 {NoAI:1b,CustomName:'Piggy',CustomNameVisible:1b}";
		this.context.runOnClient(client -> client.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON));
		this.scene(Modules.HITBOXES, 3, pig);
		this.context.runOnClient(client -> client.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.NEVER));
		this.bot(Modules.HEALTH);
		this.scene(Modules.NAMETAGS, 3, pig);
		this.test(Modules.CROSSHAIR, () -> {
			RemotePlayer bot = this.bot();
			this.on(Modules.CROSSHAIR);
			this.ticks(20);
			BufferedImage image = this.shot("crosshair_b");
			this.context.runOnClient(client -> client.level.removeEntity(bot.getId(), Entity.RemovalReason.DISCARDED));
			int color = image.getRGB(image.getWidth() / 2 - 4, image.getHeight() / 2 - 1);
			return rgb(color, 255, 48, 48, 12) ? null : "crosshair on a player: " + Integer.toHexString(color);
		});
		this.key(Modules.ZOOM, pl.kerf.project.module.Zoom.key);
		this.key(Modules.FREELOOK, pl.kerf.project.module.Freelook.key);
		this.test(Modules.STOPWATCH, () -> {
			this.bind(pl.kerf.project.hud.Stopwatch.startKey);
			this.context.getInput().pressKey(pl.kerf.project.hud.Stopwatch.startKey);
			this.ticks(5);
			boolean runs = this.context.computeOnClient(client -> pl.kerf.project.hud.Stopwatch.running());
			this.context.getInput().pressKey(pl.kerf.project.hud.Stopwatch.startKey);
			this.ticks(5);
			boolean stopped = !this.context.computeOnClient(client -> pl.kerf.project.hud.Stopwatch.running());
			return runs && stopped ? this.look(Modules.STOPWATCH, 3) : "key: runs " + runs + ", stops " + stopped;
		});
		this.context.runOnClient(client -> Modules.VIEW_MODEL.main.scale.set(0.4));
		this.scene(Modules.VIEW_MODEL, 3, "item replace entity @a hotbar.0 with diamond_sword");
		this.context.runOnClient(client -> Modules.VIEW_MODEL.reset());
		this.scene(Modules.SATURATION, 3, "gamemode survival @a", "effect give @a saturation 1 10 true");
		this.scene(Modules.COORDINATES, 3);
		this.scene(Modules.COMPASS, 3);
		this.scene(Modules.KEY_OVERLAY, 3);
		this.scene(Modules.INVENTORY_VIEWER, 3, "item replace entity @a inventory.4 with diamond 7");
		this.scene(Modules.ARMOR_HUD, 3, "item replace entity @a armor.head with diamond_helmet");
		this.scene(Modules.POTION_STATUS, 3, "effect give @a speed 100 1");
		this.scene(Modules.ITEM_PREVIEW, 3, "item replace entity @a hotbar.0 with ender_pearl 5");
		this.scene(Modules.TOOLS_STATS, 3, "item replace entity @a hotbar.0 with diamond_pickaxe");
		this.scene(Modules.DEATH_COUNTER, 3);
		this.scene(Modules.BLOCK_OUTLINE, 3, "setblock 0 -59 2 stone");
		this.scene(Modules.JADE, 8, "setblock 0 -59 2 stone");
		this.scene(Modules.TNT_TIMER, 3, "summon tnt 0.5 -60 3.5 {fuse:400}", "tick freeze");
		this.scene(Modules.LIGHT_OVERLAY, 25, "time set midnight", "tp @a 0.5 -60 0.5 0 40");
		this.scene(Modules.HIDE_FOLIAGE, 25, "fill -3 -60 2 3 -60 6 short_grass");
		this.scene(Modules.CLEAR_GLASS, 25, "fill -2 -60 3 2 -57 3 glass");
		this.scene(Modules.WORLD_COLOR, 5);
		this.context.runOnClient(client -> Modules.TIME_WEATHER.hour.set(22.0));
		this.scene(Modules.TIME_WEATHER, 5);
		this.context.runOnClient(client -> Modules.TIME_WEATHER.reset());
		this.scene(Modules.CUSTOM_HEALTH, 3, "gamemode survival @a");
		this.scene(Modules.CUSTOM_HUNGER, 3, "gamemode survival @a");
		this.scene(Modules.CUSTOM_XP, 3, "gamemode survival @a", "xp set @a 5 levels", "xp set @a 10 points");
	}

	private void scene(Module module, int wait, String... commands) {
		this.test(module, () -> {
			this.cmd(commands);
			this.ticks(50);
			this.context.runOnClient(client -> client.gui.getChat().clearMessages(true));
			return this.look(module, wait);
		});
	}

	private void bind(net.minecraft.client.KeyMapping key) {
		this.context.runOnClient(client -> {
			if (key.isUnbound()) {
				key.setKey(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.keypad.7"));
				net.minecraft.client.KeyMapping.resetMapping();
			}
		});
	}

	/** Modules that work only on players. */
	private void bot(Module module) {
		this.test(module, () -> {
			RemotePlayer bot = this.bot();
			this.ticks(20);
			String wrong = this.look(module, 5);
			this.context.runOnClient(client -> client.level.removeEntity(bot.getId(), Entity.RemovalReason.DISCARDED));
			return wrong;
		});
	}

	/** Modules that work while their key is held (a key without a default gets one for the test). */
	private void key(Module module, net.minecraft.client.KeyMapping key) {
		this.test(module, () -> {
			this.cmd("setblock 0 -59 6 stone");
			this.bind(key);
			this.on(module);
			this.ticks(10);
			BufferedImage before = this.shot(module.id + "_a");
			this.context.getInput().holdKey(key);
			this.ticks(2);
			this.context.getInput().moveCursor(150, 0);
			this.ticks(15);
			BufferedImage held = this.shot(module.id + "_b");
			float yaw = this.context.computeOnClient(client -> client.player.getYRot());
			this.context.getInput().releaseKey(key);
			this.ticks(15);
			if (module == Modules.FREELOOK && Math.abs(yaw) > 0.1F) {
				return "the head turned too: " + yaw;
			}

			return diff(before, held) > 1000 ? null : "picture does not change: " + diff(before, held);
		});
	}

	private void screens() {
		this.test(Modules.TOOLTIPS, () -> {
			ItemStack beef = new ItemStack(Items.COOKED_BEEF);
			String before = this.tooltip(beef);
			this.on(Modules.TOOLTIPS);
			String after = this.tooltip(beef);
			return after.length() > before.length() ? null : before + " -> " + after;
		});
		this.test(Modules.SHULKER_PREVIEW, () -> {
			this.on(Modules.SHULKER_PREVIEW);
			this.cmd("gamemode survival @a", "item replace entity @a hotbar.0 with shulker_box[container=[{slot:0,item:{id:\"minecraft:diamond\",count:5}}]]");
			this.ticks(8);
			this.inventory();
			this.hover(36);
			String lines = this.tooltip(this.context.computeOnClient(client -> client.player.getInventory().getItem(0)));
			BufferedImage before = this.shot("shulker_preview_a");
			this.context.getInput().holdAlt();
			this.ticks(3);
			BufferedImage after = this.shot("shulker_preview_b");
			this.context.getInput().releaseAlt();
			return lines.contains("Hold Alt") && diff(before, after) > 1000 ? null : lines + ", preview " + diff(before, after) + " px";
		});
		this.test(Modules.INVENTORY_SEARCH, () -> {
			this.on(Modules.INVENTORY_SEARCH);
			this.cmd("gamemode survival @a", "item replace entity @a inventory.0 with apple", "item replace entity @a inventory.1 with stone");
			this.ticks(8);
			this.inventory();
			BufferedImage before = this.shot("inventory_search_a");
			double[] at = this.context.computeOnClient(client -> {
				var box = (ContainerScreenAccessor) client.screen;
				double scale = client.getWindow().getGuiScale();
				return new double[] {(box.aio$left() + box.aio$width() / 2.0) * scale, (Math.max(4, box.aio$top() - 24) + 8) * scale};
			});
			this.context.getInput().setCursorPos(at[0], at[1]);
			this.context.getInput().pressMouse(0);
			this.context.getInput().typeChars("apple");
			this.ticks(3);
			BufferedImage after = this.shot("inventory_search_b");
			IntPredicate gold = p -> rgb(p, 255, 210, 94, 6);
			int marked = pixels(after, gold) - pixels(before, gold);
			boolean open = this.context.computeOnClient(client -> client.screen != null);
			this.context.runOnClient(client -> {
				try {
					var query = ScreenExtras.class.getDeclaredField("query");
					query.setAccessible(true);
					query.set(null, "");
				} catch (ReflectiveOperationException e) {
					throw new AssertionError(e);
				}
			});
			return open && marked > 50 ? null : "window open " + open + ", marked " + marked + " px";
		});
		this.test(Modules.INVENTORY_BLUR, () -> {
			this.cmd("gamemode survival @a", "fill -6 -60 6 6 -54 6 bookshelf");
			this.ticks(20);
			this.inventory();
			return this.look(Modules.INVENTORY_BLUR, 3);
		});
	}
}
//?}
