package pl.kerf.project.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.mixin.BreakProgressAccessor;
import pl.kerf.project.mixin.BrewingStandAccessor;
import pl.kerf.project.mixin.FurnaceAccessor;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Modules;
import pl.kerf.project.render.Pipelines;

/**
 * WAILA (What Am I Looking At): a panel about what you are looking at (block or creature) with a light fade-in.
 * It shows what the client gets from the server; things only the server knows (brewing stand and furnace
 * contents and timers, villager reputation) are asked from the integrated server in singleplayer. On other
 * servers only what they send is left (e.g. the block state).
 */
public final class JadeHud extends HudModule {
	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier HEART_EMPTY = Identifier.withDefaultNamespace("hud/heart/container");
	private static final int PAD = 7;
	private static final int CUT = 6;
	/** Icon and the space after it. */
	private static final int ICON = 23;
	private static final int ROW = 10;
	/** A row with an item icon: 12x12 icon (16 px at 0.75 scale) plus spacing. */
	private static final int ICON_ROW = 13;
	private static final int BAR = 4;
	private static final long FADE_MS = 160L;
	private static final long PEEK_MS = 100L;
	private static final int WHITE = 0xFFFFFF;
	private static final int GRAY = 0xAAAAAA;
	private static final int MOD = 0x6C7BFF;
	private static final int RED = 0xFF6060;
	private static final int GREEN = 0x70E070;
	private static final int GOLD = 0xFFC040;

	public final Setting.Bool animation = this.add(new Setting.Bool("animation", "Animacja pojawiania się", true));
	public final Setting.Bool modName = this.add(new Setting.Bool("mod_name", "Nazwa moda pod nazwą", true));
	public final Setting.Num opacity = this.add(new Setting.Num("opacity", "Nieprzezroczystość tła", 90, 0, 100, 5, "%"));
	public final Setting.Bool blocks = this.add(new Setting.Bool("blocks", "Bloki (uprawy, stojak do warzenia, piec)", true));
	public final Setting.Bool animals = this.add(new Setting.Bool("animals", "Stworzenia (zdrowie, konie, wieśniacy)", true));

	public final Setting.Bool breaking = this.add(new Setting.Bool("breaking", "Pasek postępu kopania", true));

	/** One panel line: text, RGB color, optional icon before the text, optional progress bar (0..1, -1 = none), or a heart before the text. */
	private record Line(String text, int color, ItemStack icon, float progress, boolean heart) {
		Line(String text, int color, ItemStack icon, float progress) {
			this(text, color, icon, progress, false);
		}

		Line(String text, int color) {
			this(text, color, ItemStack.EMPTY, -1.0F);
		}

		Line(String text, int color, ItemStack icon) {
			this(text, color, icon, -1.0F);
		}

		Line(String text, int color, float progress) {
			this(text, color, ItemStack.EMPTY, progress);
		}

		/** Space before the text taken by the icon or heart. */
		int indent() {
			return this.heart ? 12 : this.icon.isEmpty() ? 0 : 15;
		}

		int rowHeight() {
			return (this.icon.isEmpty() ? ROW : ICON_ROW) + (this.progress >= 0.0F ? BAR : 0);
		}
	}

	/** Panel content; kept after the crosshair leaves so the panel can fade out. */
	private record Info(Object key, ItemStack icon, String name, String source, List<Line> lines) {
	}

	private Info info;
	private float fade;
	private long lastMs;
	private int width;
	private int height;
	/** Server thread answer for the current target (refreshed every PEEK_MS); the client thread only reads it. */
	private volatile List<Line> peeked = List.of();
	private volatile Object peekedKey;
	private long peekedAt;

	public JadeHud() {
		super("jade", "WAILA", "Panelka o tym, na co patrzysz: nazwa bloku albo stworzenia i jego mod, do tego uprawy, stojak do warzenia (jakie mikstury i ile sekund), piec (co się wytapia i ile jeszcze), zdrowie, szybkość i skok koni, poziom i reputacja wieśniaków.",
			false, 0.5F, 0.0F, 0.5F, 0.0F, 0.0F, 6.0F);
		this.scale = this.defScale = 0.75F;
	}

	@Override
	protected float avoid(float y) {
		var compass = Modules.COMPASS;
		boolean overlaps = compass.on() && this.boundsX < compass.boundsX + compass.boundsW && compass.boundsX < this.boundsX + this.boundsW
			&& y < compass.boundsY + compass.boundsH && compass.boundsY < y + this.boundsH;
		return overlaps ? compass.boundsY + compass.boundsH + 4.0F : y;
	}

	private static String modOf(Identifier id) {
		return FabricLoader.getInstance().getModContainer(id.getNamespace()).map(c -> c.getMetadata().getName()).orElse(id.getNamespace());
	}

	/**
	 * Lines only the server knows. Only the server thread may read its block entities, so the query is sent
	 * there and the last answer for the same target is returned here (null = no integrated server).
	 */
	private List<Line> peek(Minecraft client, Object key, Function<ServerLevel, List<Line>> reader) {
		var server = client.getSingleplayerServer();
		if (server == null || client.level == null) {
			return null;
		}

		long now = Util.getMillis();
		if (!key.equals(this.peekedKey) || now - this.peekedAt > PEEK_MS) {
			this.peekedAt = now;
			var level = server.getLevel(client.level.dimension());
			server.execute(() -> {
				List<Line> lines = level == null ? List.of() : reader.apply(level);
				this.peeked = lines;
				this.peekedKey = key;
			});
		}

		return key.equals(this.peekedKey) ? this.peeked : List.of();
	}

	private Info sample() {
		ItemStack potion = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.SWIFTNESS);
		return new Info("sample", new ItemStack(Items.BREWING_STAND), Lang.t("Stojak do warzenia"), "Minecraft", List.of(
			new Line(Lang.t("Warzenie") + ": 12.0 s", GOLD, 0.4F),
			new Line(Lang.t("Mikstura szybkości") + " x3", WHITE, potion),
			new Line(Lang.t("Paliwo") + ": 15 / 20", GRAY)));
	}

	private Info scan(Minecraft client) {
		HitResult hit = client.hitResult;
		if (hit == null || client.level == null) {
			return null;
		}

		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			return this.blocks.on() ? this.block(client, block.getBlockPos()) : null;
		}

		if (hit instanceof EntityHitResult entity && hit.getType() == HitResult.Type.ENTITY) {
			return this.animals.on() ? this.entity(client, entity.getEntity()) : null;
		}

		return null;
	}

	private Info block(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		Block block = state.getBlock();
		ItemStack icon = block.asItem() == Items.AIR ? ItemStack.EMPTY : new ItemStack(block);
		List<Line> lines = new ArrayList<>();
		if (block instanceof CropBlock || block instanceof NetherWartBlock || block instanceof SweetBerryBushBlock || block instanceof CocoaBlock) {
			for (Property<?> property : state.getProperties()) {
				if (property instanceof IntegerProperty age && age.getName().equals("age")) {
					int max = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(1);
					int now = state.getValue(age);
					lines.add(now >= max ? new Line(Lang.t("Dojrzałe"), GREEN) : new Line(Lang.t("Wzrost") + ": " + Math.round(100.0F * now / max) + "%", GOLD, (float) now / max));
				}
			}
		}

		Object key = pos.asLong() + ":" + state;
		if (block instanceof BrewingStandBlock) {
			List<Line> real = this.peek(client, key, level -> level.getBlockEntity(pos) instanceof BrewingStandBlockEntity stand ? brewing(level, stand) : List.of());
			if (real == null) {
				// Other servers do not send stand contents, so only the bottle count is known.
				int bottles = 0;
				for (var property : BrewingStandBlock.HAS_BOTTLE) {
					bottles += state.getValue(property) ? 1 : 0;
				}

				lines.add(new Line(Lang.t("Butelki") + ": " + bottles + " / 3", GRAY));
			} else {
				lines.addAll(real);
			}
		} else if (block instanceof AbstractFurnaceBlock) {
			List<Line> real = this.peek(client, key, level -> level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace ? furnace(level, furnace) : List.of());
			if (real == null) {
				lines.add(new Line(state.getValue(AbstractFurnaceBlock.LIT) ? Lang.t("Pali się") : Lang.t("Nie pali się"), state.getValue(AbstractFurnaceBlock.LIT) ? GOLD : GRAY));
			} else {
				lines.addAll(real);
			}
		}

		return new Info(key, icon, block.getName().getString(), modOf(BuiltInRegistries.BLOCK.getKey(block)), lines);
	}

	/** Runs on the server thread. */
	private static List<Line> brewing(ServerLevel level, BrewingStandBlockEntity stand) {
		List<Line> lines = new ArrayList<>();
		BrewingStandAccessor data = (BrewingStandAccessor) stand;
		int time = data.aio$brewTime();
		//? if <26.3 {
		int total = 400;
		//?} else {
		/*int total = Math.max(1, data.aio$totalBrewTime());
		*///?}
		ItemStack ingredient = stand.getItem(3);
		if (time > 0) {
			lines.add(new Line(Lang.t("Warzenie") + ": " + oneDecimal(time / 20.0) + " s", GOLD, 1.0F - (float) time / total));
		} else if (!ingredient.isEmpty()) {
			lines.add(new Line(Lang.t("Czeka na paliwo albo butelki"), GRAY));
		}

		if (!ingredient.isEmpty()) {
			lines.add(new Line(named(ingredient), GRAY, ingredient));
		}

		// Potion icon on the left, name on the right (while brewing: what it will become); the same potions share a line.
		List<ItemStack> potions = new ArrayList<>();
		for (int slot = 0; slot < 3; slot++) {
			ItemStack bottle = stand.getItem(slot);
			if (bottle.isEmpty()) {
				continue;
			}

			ItemStack shown = bottle;
			//? if <26.3 {
			if (!ingredient.isEmpty() && time > 0) {
				ItemStack result = level.potionBrewing().mix(ingredient, bottle);
				shown = result.isEmpty() ? bottle : result;
			}
			//?}
			ItemStack potion = shown;
			ItemStack same = potions.stream().filter(other -> ItemStack.isSameItemSameComponents(other, potion)).findFirst().orElse(null);
			if (same == null) {
				potions.add(potion.copyWithCount(1));
			} else {
				same.grow(1);
			}
		}

		for (ItemStack potion : potions) {
			lines.add(new Line(named(potion), WHITE, potion.copyWithCount(1)));
		}

		lines.add(new Line(Lang.t("Paliwo") + ": " + data.aio$fuel() + " / 20", GRAY));
		return lines;
	}

	/** Name of an item and, for more than one, how many: "Coal x3". Every list in the window writes items this way. */
	private static String named(ItemStack stack) {
		String name = stack.getHoverName().getString();
		return stack.getCount() > 1 ? name + " x" + stack.getCount() : name;
	}

	/** Runs on the server thread. */
	private static List<Line> furnace(ServerLevel level, AbstractFurnaceBlockEntity furnace) {
		List<Line> lines = new ArrayList<>();
		FurnaceAccessor data = (FurnaceAccessor) furnace;
		ItemStack input = furnace.getItem(0);
		ItemStack fuel = furnace.getItem(1);
		ItemStack output = furnace.getItem(2);
		int total = data.aio$cookTotal();
		int done = data.aio$cookTime();
		if (!input.isEmpty()) {
			lines.add(new Line(named(input), WHITE, input));
			if (total > 0 && data.aio$litTime() > 0) {
				lines.add(new Line(Lang.t("Wytapianie") + ": " + oneDecimal((total - done) / 20.0) + " s", GOLD, (float) done / total));
			}

			// What it will become, from the furnace recipe (like the brewing stand).
			SingleRecipeInput single = new SingleRecipeInput(input);
			var recipe = data.aio$recipes().getRecipeFor(single, level);
			if (recipe.isPresent() && output.isEmpty()) {
				//? if <26.1.2 {
				ItemStack result = recipe.get().value().assemble(single, level.registryAccess());
				//?} else {
				/*ItemStack result = recipe.get().value().assemble(single);
				*///?}
				lines.add(new Line("→ " + result.getHoverName().getString(), GREEN, result));
			}
		}

		if (!output.isEmpty()) {
			lines.add(new Line("→ " + named(output), GREEN, output));
		}

		if (data.aio$litTime() > 0) {
			lines.add(new Line(Lang.t("Pali się") + ": " + oneDecimal(data.aio$litTime() / 20.0) + " s", GRAY, fuel, Math.min(1.0F, (float) data.aio$litTime() / Math.max(1, data.aio$litTotal()))));
		} else if (!fuel.isEmpty()) {
			lines.add(new Line(named(fuel), GRAY, fuel));
		} else if (!input.isEmpty()) {
			lines.add(new Line(Lang.t("Brak paliwa"), RED));
		}

		return lines;
	}

	private Info entity(Minecraft client, Entity entity) {
		List<Line> lines = new ArrayList<>();
		if (entity instanceof LivingEntity living) {
			String now = hearts(living.getHealth());
			String max = hearts(living.getMaxHealth());
			lines.add(new Line(now.equals(max) ? now : now + " / " + max, WHITE, ItemStack.EMPTY, -1.0F, true));
			if (living.isBaby()) {
				lines.add(new Line(Lang.t("Dziecko"), GRAY));
			}
		}

		if (entity instanceof AbstractHorse horse) {
			// 43.17 = blocks per second for speed 1.0; the jump formula is a polynomial fit to in-game values.
			double speed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * 43.17;
			double jump = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
			double height = -0.1817584952 * jump * jump * jump + 3.689713992 * jump * jump + 2.128599134 * jump - 0.343930367;
			lines.add(new Line(Lang.t("Prędkość") + ": " + oneDecimal(speed) + " b/s", WHITE));
			lines.add(new Line(Lang.t("Skok") + ": " + oneDecimal(height) + " " + Lang.t("bloku"), WHITE));
			lines.add(new Line(horse.isTamed() ? Lang.t("Oswojony") : Lang.t("Dziki"), horse.isTamed() ? GREEN : GRAY));
		}

		if (entity instanceof OwnableEntity pet && pet.getOwner() != null) {
			lines.add(new Line(Lang.t("Właściciel") + ": " + pet.getOwner().getName().getString(), GRAY));
		}

		if (entity instanceof Villager villager) {
			lines.add(new Line(Lang.t("Poziom") + ": " + villager.getVillagerData().level(), WHITE));
			int id = villager.getId();
			var player = client.player;
			List<Line> real = this.peek(client, "v" + id, level -> {
				if (level.getEntity(id) instanceof Villager server) {
					int reputation = server.getPlayerReputation(player);
					return List.of(new Line(Lang.t("Reputacja") + ": " + (reputation > 0 ? "+" : "") + reputation, reputation < 0 ? RED : GREEN));
				}

				return List.of();
			});
			if (real != null) {
				lines.addAll(real);
			}
		}

		// The icon is the spawn egg (or whatever middle click would give).
		ItemStack egg = entity.getPickResult();
		return new Info(entity.getId(), egg == null ? ItemStack.EMPTY : egg, entity.getDisplayName().getString(), modOf(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())), lines);
	}

	/** Health points as hearts, rounded up to a half like the vanilla bar: 20 -> "10", 13 -> "6.5". */
	private static String hearts(float health) {
		int halves = (int) Math.ceil(health);
		return halves / 2 + (halves % 2 == 0 ? "" : ".5");
	}

	private static String oneDecimal(double value) {
		return String.format(Locale.ROOT, "%.1f", value);
	}

	/** Updates the state for this frame; called from width() because HudModule asks for it first. */
	private void update(Minecraft client, boolean editing) {
		long now = Util.getMillis();
		float step = this.lastMs == 0L ? 1.0F : Math.min(1.0F, (now - this.lastMs) / (float) FADE_MS);
		this.lastMs = now;
		Info seen = editing ? this.sample() : this.scan(client);
		if (seen != null) {
			this.info = seen;
		}

		float target = seen == null ? 0.0F : 1.0F;
		this.fade = !this.animation.on() ? target : this.fade + Math.signum(target - this.fade) * Math.min(step, Math.abs(target - this.fade));
		if (this.info == null || this.fade <= 0.0F) {
			this.width = 0;
			this.height = 0;
			return;
		}

		var font = client.font;
		int head = font.width(this.info.name);
		int text = 0;
		boolean mod = this.modName.on();
		if (mod) {
			head = Math.max(head, font.width(this.info.source));
		}

		int rowsHeight = 0;
		for (Line line : this.info.lines) {
			text = Math.max(text, font.width(line.text) + line.indent());
			rowsHeight += line.rowHeight();
		}

		this.width = PAD * 2 + Math.max(84, Math.max(text, head + (this.info.icon.isEmpty() ? 0 : ICON)));
		this.height = this.header() + (rowsHeight == 0 ? 0 : rowsHeight + 2 * PAD - 3);
	}

	/** Height of the part with the icon, the name and the mod. */
	private int header() {
		return PAD * 2 - 1 + Math.max(this.info.icon.isEmpty() ? 0 : 16, this.modName.on() ? 2 * ROW - 1 : ROW - 1);
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		this.update(client, editing);
		return this.width;
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return this.height;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		int alpha = Math.round(255.0F * this.fade);
		if (this.info == null || alpha < 4) {
			return;
		}

		float slide = this.animation.on() ? (1.0F - this.fade) * -5.0F : 0.0F;
		context.pose().pushMatrix();
		context.pose().translate(0.0F, slide);
		boolean icon = !this.info.icon.isEmpty();
		int header = this.header();
		this.panel(context, header, Math.round(this.opacity.f() / 100.0F * alpha));
		float broken = this.breaking.on() ? editing ? 0.6F : breakProgress(client, tickCounter) : 0.0F;
		if (broken > 0.0F) {
			// On the bottom edge of the window, so the window keeps its size when you start to dig.
			int from = Theme.slab ? CUT : 3;
			int bar = this.width - from - (Theme.slab ? 0 : 3);
			context.fill(from, this.height - 2, from + bar, this.height, Theme.alpha(Theme.TEXT, Math.round(0.18F * alpha)));
			context.fill(from, this.height - 2, from + Math.round(bar * broken), this.height, Theme.alpha(Theme.ACCENT, alpha));
		}

		if (icon) {
			this.item(context, this.info.icon, PAD, PAD, 1.0F);
		}

		int x = PAD + (icon ? ICON : 0);
		int y = this.modName.on() || !icon ? PAD : PAD + 4;
		context.drawString(client.font, this.info.name, x, y, tint(WHITE, alpha), false);
		y += ROW;
		if (this.modName.on()) {
			context.drawString(client.font, this.info.source, x, y, tint(MOD, alpha), false);
		}

		x = PAD;
		y = header + PAD - 1;

		for (Line line : this.info.lines) {
			int textX = x + line.indent();
			int textY = y;
			if (!line.icon.isEmpty()) {
				this.item(context, line.icon, x, y - 1, 0.75F);
				textY += 2;
			}

			if (line.heart) {
				context.blitSprite(Pipelines.GUI_TEXTURED, HEART_EMPTY, x, y - 1, 9, 9, alpha << 24 | WHITE);
				context.blitSprite(Pipelines.GUI_TEXTURED, HEART, x, y - 1, 9, 9, alpha << 24 | WHITE);
			}

			context.drawString(client.font, line.text, textX, textY, tint(line.color, alpha), false);
			y += line.icon.isEmpty() ? ROW : ICON_ROW;
			if (line.progress >= 0.0F) {
				int barW = this.width - PAD - x;
				context.fill(x, y, x + barW, y + 2, Theme.alpha(Theme.TEXT, Math.round(0.18F * alpha)));
				context.fill(x, y, x + Math.round(barW * Math.min(1.0F, line.progress)), y + 2, Theme.alpha(Theme.ACCENT, alpha));
				y += BAR;
			}
		}

		context.pose().popMatrix();
	}

	/** How much of the block under the crosshair is already dug (0..1, 0 = not digging it), smooth between ticks. */
	private static float breakProgress(Minecraft client, DeltaTracker delta) {
		if (client.gameMode == null || !client.gameMode.isDestroying() || !(client.hitResult instanceof BlockHitResult hit)) {
			return 0.0F;
		}

		BreakProgressAccessor mode = (BreakProgressAccessor) client.gameMode;
		BlockPos pos = hit.getBlockPos();
		if (!pos.equals(mode.aio$destroyPos()) || mode.aio$destroyProgress() <= 0.0F) {
			return 0.0F;
		}

		float perTick = client.level.getBlockState(pos).getDestroyProgress(client.player, client.level, pos);
		return Math.min(1.0F, mode.aio$destroyProgress() + perTick * delta.getGameTimeDeltaPartialTick(false));
	}

	/** Window in the colors of the menu theme: the header lies on the list color, the lines on the page color. */
	private void panel(GuiGraphics context, int header, int back) {
		boolean lines = !this.info.lines.isEmpty();
		if (!Theme.slab) {
			Draw.roundExact(context, 0, 0, this.width, this.height, 4, Theme.alpha(Theme.POPUP, back));
			if (lines) {
				context.fill(PAD, header, this.width - PAD, header + 1, Theme.alpha(Theme.TEXT, back / 7));
			}

			return;
		}

		if (Theme.depth) {
			// Only the part that sticks out below, so it does not darken a see-through window.
			context.fill(CUT, this.height, this.width, this.height + 2, back / 2 << 24);
		}

		int top = lines ? header : this.height;
		Draw.cut(context, 0, 0, this.width, top, CUT, lines ? Draw.TR : Draw.TR | Draw.BL, Theme.alpha(Theme.LIST, back));
		if (lines) {
			Draw.cut(context, 0, top, this.width, this.height - top, CUT, Draw.BL, Theme.alpha(Theme.PAGE, back));
		}
	}

	/** Color of the current theme for each meaning, readable on light and dark themes. */
	private static int tint(int color, int alpha) {
		int themed = switch (color) {
			case WHITE -> Theme.TEXT;
			case GRAY -> Theme.TEXT_2;
			case MOD -> Theme.slab ? Theme.ACCENT_TEXT : Theme.TEXT_3;
			case RED -> Theme.DANGER;
			case GREEN -> Theme.SUCCESS;
			case GOLD -> Theme.WARNING;
			default -> 0xFF000000 | color;
		};
		return Theme.alpha(themed, alpha);
	}

	private void item(GuiGraphics context, ItemStack stack, int x, int y, float scale) {
		context.pose().pushMatrix();
		context.pose().translate(x, y);
		context.pose().scale(scale, scale);
		//? if <26.1.2 {
		context.renderItem(stack, 0, 0);
		//?} else {
		/*context.item(stack, 0, 0);
		*///?}
		context.pose().popMatrix();
	}
}
