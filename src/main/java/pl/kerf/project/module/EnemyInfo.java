package pl.kerf.project.module;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.mixin.LivingEntityEffectsAccessor;

/**
 * Enemy Info: wyłącznie z tego, co klient i tak dostaje od serwera: model tarczy innych graczy w kolorze stanu
 * (zielona = gotowa, czerwona = zbita siekierą), a przy nicku opcjonalne odliczanie tarczy, timer zjedzonego złotego jabłka
 * (z animacji jedzenia) i efekty mikstur odczytane z kolorów cząsteczek, które vanilla rysuje wokół gracza.
 */
public final class EnemyInfo extends Module {
	public final Setting.Bool tint = this.add(new Setting.Bool("shield_tint", "Kolor tarczy wroga", true));
	public final Setting.Bool own = this.add(new Setting.Bool("shield_own", "Kolor własnej tarczy", true));
	public final Setting.Bool glow = this.add(new Setting.Bool("shield_glow", "Tarcza świeci (pełne światło)", true));
	public final Setting.Color ready = this.add(new Setting.Color("shield_ready", "Kolor gotowej", 0xFF00FF00, false));
	public final Setting.Color disabled = this.add(new Setting.Color("shield_disabled", "Kolor zbitej", 0xFFFF0000, false));
	public final Setting.Bool shield = this.add(new Setting.Bool("shield", "Odliczanie zbitej tarczy przy nicku", false));
	public final Setting.Bool gapple = this.add(new Setting.Bool("gapple", "Timer złotego jabłka", true));
	public final Setting.Bool buffs = this.add(new Setting.Bool("buffs", "Efekty z cząsteczek", true));
	public final Setting.Bool hidden = this.add(new Setting.Bool("hidden_effects", "Ukryte efekty (z atrybutów)", true));
	public final Setting.Bool armor = this.add(new Setting.Bool("armor_tint", "Kolor zbroi wroga wg wytrzymałości", true));
	/** Przedziały kolorów zbroi dla każdego setu (JSON); edytowane w ArmorColorsScreen. */
	private final Setting.Str bandsData = this.add(new Setting.Str("armor_bands", "Kolory zbroi", "")).hide();
	public final Setting.Bool armorGlow = this.add(new Setting.Bool("armor_glow", "Zbroja świeci (pełne światło)", false));
	public final Setting.Bool ping = this.add(new Setting.Bool("ping", "Ping przy nicku (ms)", true));
	public final Setting.Bool fights = this.add(new Setting.Bool("fights", "Kto z kim walczy", true));
	public final Setting.Bool blockHit = this.add(new Setting.Bool("block_hit", "BLOCK przy celowniku (cios w tarczę)", true));
	public final Setting.Color blockColor = this.add(new Setting.Color("block_color", "Kolor BLOCK", 0xFFFFAA00, false));
	public final Setting.Bool axeWarn = this.add(new Setting.Bool("axe_warn", "Ostrzeżenie o siekierze (własna tarcza)", true));
	public final Setting.Color axeColor = this.add(new Setting.Color("axe_color", "Kolor tarczy przy siekierze", 0xFFFF8800, false));
	public final Setting.Mode position = this.add(new Setting.Mode("position", "Pozycja", 0, "Nad nickiem", "Pod nickiem"));
	public final Setting.Num offset = this.add(new Setting.Num("offset", "Dodatkowe przesunięcie Y", 0, -40, 40, 1, " px"));
	public final Setting.Num distance = this.add(new Setting.Num("distance", "Maksymalna odległość", 32, 8, 64, 4, " m"));

	/** Siekiera w vanilla wyłącza tarczę na 5 s; tyle zakładamy, gdy nie wiemy, czym uderzono. */
	private static final int DEFAULT_DISABLE = 100;
	/** Zwykłe złote jabłko: regeneracja II na 5 s, absorpcja na 2 min. */
	private static final int GAPPLE_REGEN = 100;
	private static final int GAPPLE_ABSORPTION = 2400;
	/** Zaklęte złote jabłko: regeneracja II na 20 s, absorpcja IV na 2 min, odporność i ognioodporność na 5 min. */
	private static final int GOD_REGEN = 400;
	private static final int GOD_RESISTANCE = 6000;
	private static final int MAX_ICONS = 8;
	private static final int RED = 0xFF5555;
	private static final int GOLD = 0xFFAA00;
	private static final int PINK = 0xFF77CC;
	private static final int GOD = 0xFF55FF;

	/** Stan jednego gracza; klucz to id encji, czyszczony przy zmianie świata. */
	private static final class State {
		int shieldUntil = -1;
		int disabledAt = -100;
		int eatingTicks;
		boolean eatingGod;
		int eatTotal;
		int gappleTick = -1;
		boolean god;
		int trackedTick = -100;
		/** Tarcza opuszczona od ostatniego zbicia (dopiero potem podniesiona znaczy: znowu działa). */
		boolean lowered = true;
		/** Ostatni tick, w którym bił się z innym graczem niż my (kto z kim walczy). */
		int fightTick = -1000;
	}

	private final Map<Integer, State> states = new HashMap<>();
	private Object level;
	private int ticks;
	/** Kolor cząsteczki (RGB) -> efekt; budowane raz z rejestru efektów. */
	private static Map<Integer, Holder<MobEffect>> byColor;

	EnemyInfo() {
		super(
			"enemy_info", "Enemy Info",
			"Tarcza (przeciwnika i własna) zielona albo czerwona po zbiciu siekierą, zbroja wroga w kolorze wytrzymałości, a przy nicku timer zjedzonego złotego jabłka i efekty mikstur (z cząsteczek i atrybutów, z poziomem), ping i znacznik walki z kimś innym. BLOCK po ciosie w tarczę i pomarańczowa tarcza, gdy ktoś celuje w ciebie siekierą.",
			Category.COMBAT, false
		);
	}

	private int attackedId = -1;
	private int attackedTick = -100;
	/** Ile sekund wyłączenia daje broń, którą uderzyliśmy (0 = nie wiadomo); zapisane w chwili ciosu, bo zaraz można zmienić slot. */
	private float attackedDisable;

	/** Nasz atak na encję (strona klienta): do ustalenia, czym zbiliśmy tarczę. */
	public void attacked(Entity entity) {
		this.attackedId = entity.getId();
		this.attackedTick = this.ticks;
		Minecraft client = Minecraft.getInstance();
		var weapon = client.player == null ? null : client.player.getMainHandItem().get(DataComponents.WEAPON);
		this.attackedDisable = weapon == null ? 0.0F : weapon.disableBlockingForSeconds();
	}

	/** Gracz zginął: jego jabłko i tarcza już nie obowiązują (po odrodzeniu ma zwykle to samo id). */
	public void forget(Entity entity) {
		if (entity != null) {
			this.states.remove(entity.getId());
		}
	}

	public int ticks() {
		return this.ticks;
	}

	private State state(Entity entity) {
		return this.states.computeIfAbsent(entity.getId(), id -> new State());
	}

	public void tick(Minecraft client) {
		this.ticks++;
		if (client.level == null || client.player == null) {
			this.states.clear();
			this.level = null;
			return;
		}

		if (this.level != client.level) {
			this.level = client.level;
			this.states.clear();
		}

		if (this.ticks % 200 == 0) {
			this.states.keySet().removeIf(id -> client.level.getEntity(id) == null);
		}

		if (!this.on()) {
			return;
		}

		double max = this.distance.get() * this.distance.get();
		for (var player : client.level.players()) {
			if (player.isDeadOrDying()) {
				this.forget(player);
				continue;
			}

			if (player == client.player || player.distanceToSqr(client.player) > max) {
				continue;
			}

			this.track(player);
		}
	}

	/** Jedzenie i tarcza jednego gracza, raz na tick. */
	private void track(LivingEntity entity) {
		State state = this.state(entity);
		// Przerwa w śledzeniu (poza zasięgiem, moduł wyłączony): stare liczenie jedzenia nie może się potem skończyć "zjedzeniem".
		if (state.trackedTick != this.ticks - 1) {
			state.eatingTicks = 0;
		}

		state.trackedTick = this.ticks;
		ItemStack use = entity.isUsingItem() ? entity.getUseItem() : ItemStack.EMPTY;
		boolean apple = use.is(Items.GOLDEN_APPLE) || use.is(Items.ENCHANTED_GOLDEN_APPLE);
		if (apple) {
			if (state.eatingTicks == 0) {
				var consumable = use.get(DataComponents.CONSUMABLE);
				state.eatTotal = consumable != null ? consumable.consumeTicks() : 32;
				state.eatingGod = use.is(Items.ENCHANTED_GOLDEN_APPLE);
			}

			state.eatingTicks++;
		} else if (state.eatingTicks > 0) {
			// Jedzenie skończyło się samo (pełny czas, z zapasem na ping), a nie zostało przerwane: jabłko zjedzone.
			if (state.eatingTicks >= state.eatTotal - 4) {
				this.ate(entity, state.eatingGod);
			}

			state.eatingTicks = 0;
		}

		// Gracz znowu blokuje tarczą: wyłączenie już minęło (np. serwer ma krótszy czas niż 5 s). Liczy się dopiero nowe
		// podniesienie tarczy po zbiciu: zaraz po dźwięku dane encji mogą jeszcze mówić, że blokuje.
		boolean blocking = entity.isUsingItem() && use.has(DataComponents.BLOCKS_ATTACKS);
		if (!blocking) {
			state.lowered = true;
		} else if (state.lowered && state.shieldUntil > this.ticks) {
			state.shieldUntil = -1;
		}
	}

	/** Zjedzone złote jabłko (wywoływane też przez testy). */
	public void ate(Entity entity, boolean god) {
		State state = this.state(entity);
		state.gappleTick = this.ticks;
		state.god = god;
	}

	/**
	 * Tarcza gracza została wyłączona: dźwięk zbicia tarczy przy nim albo status 30 z serwera. Czas bierzemy z broni,
	 * którą właśnie go uderzyliśmy (komponent weapon), razy mnożnik jego tarczy; bez tego vanilla 5 s.
	 */
	public void shieldDisabled(Entity entity) {
		if (!this.on() || !(entity instanceof LivingEntity living) || !(entity instanceof Avatar)) {
			return;
		}

		State state = this.state(entity);
		// Ten sam moment może przyjść dwa razy (status i dźwięk): drugi nie przesuwa odliczania.
		if (this.ticks - state.disabledAt < 5) {
			return;
		}

		state.disabledAt = this.ticks;
		state.shieldUntil = this.ticks + this.disableTicks(living);
		state.lowered = false;
	}

	private int disableTicks(LivingEntity target) {
		float seconds = DEFAULT_DISABLE / 20.0F;
		// Broń znamy tylko, gdy to my przed chwilą uderzyliśmy tego gracza (inaczej uderzył ktoś inny, czymś innym).
		if (this.recentlyAttacked(target) && this.attackedDisable > 0.0F) {
			seconds = this.attackedDisable;
		}

		BlocksAttacks blocks = shieldOf(target).get(DataComponents.BLOCKS_ATTACKS);
		if (blocks != null) {
			seconds *= blocks.disableCooldownScale();
		}

		return Math.max(1, Math.round(seconds * 20.0F));
	}

	/** Dźwięk zbicia tarczy w punkcie (x, y, z): należy do najbliższego gracza w promieniu 2 bloków. */
	public void shieldSound(Minecraft client, double x, double y, double z) {
		if (client.level == null) {
			return;
		}

		Entity best = null;
		double bestDistance = 4.0;
		for (var player : client.level.players()) {
			if (player == client.player) {
				continue;
			}

			// Gracz, którego właśnie uderzyliśmy, ma pierwszeństwo przed kimś, kto stoi obok (walka w grupie).
			if (this.recentlyAttacked(player) && player.distanceToSqr(x, y, z) < 4.0) {
				best = player;
				break;
			}

			double distance = player.distanceToSqr(x, y, z);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = player;
			}
		}

		if (best != null) {
			this.shieldDisabled(best);
		}
	}

	private boolean recentlyAttacked(Entity entity) {
		return this.attackedId == entity.getId() && this.ticks - this.attackedTick <= 20;
	}

	private static ItemStack shieldOf(LivingEntity entity) {
		ItemStack off = entity.getOffhandItem();
		if (off.has(DataComponents.BLOCKS_ATTACKS)) {
			return off;
		}

		ItemStack main = entity.getMainHandItem();
		return main.has(DataComponents.BLOCKS_ATTACKS) ? main : ItemStack.EMPTY;
	}

	/** Kolor tarczy z ItemStackRenderState na czas jej rysowania (0 = bez zmiany); ustawiany przez mixiny. */
	public static int renderTint;

	/** Kolor (ARGB) modelu tarczy trzymanej przez tego gracza: gotowa albo zbita; 0 = bez barwienia. Własna tarcza z dokładnego cooldownu. */
	public int shieldTint(LivingEntity entity, ItemStack stack) {
		if (!this.on() || !(entity instanceof Avatar)) {
			return 0;
		}

		if (entity instanceof Player player && player == Minecraft.getInstance().player) {
			return !this.own.on() ? 0 : player.getCooldowns().isOnCooldown(stack) ? this.disabled.argb()
				: player.isBlocking() && this.axeWarn.on() && axeThreat(player) ? this.axeColor.argb() : this.ready.argb();
		}

		return !this.tint.on() ? 0 : this.shieldLeft(entity) > 0 ? this.disabled.argb() : this.ready.argb();
	}

	/** Ile ticków zostało do końca wyłączenia tarczy (0 = gotowa). */
	public int shieldLeft(Entity entity) {
		State state = this.states.get(entity.getId());
		return state == null ? 0 : Math.max(0, state.shieldUntil - this.ticks);
	}

	/** Ile ticków zostało do końca absorpcji (zwykłe) albo odporności (zaklęte) z ostatniego jabłka; 0 = brak. */
	public int gappleLeft(Entity entity) {
		State state = this.states.get(entity.getId());
		if (state == null || state.gappleTick < 0) {
			return 0;
		}

		int length = state.god ? GOD_RESISTANCE : GAPPLE_ABSORPTION;
		return Math.max(0, state.gappleTick + length - this.ticks);
	}

	private int regenLeft(State state) {
		return Math.max(0, state.gappleTick + (state.god ? GOD_REGEN : GAPPLE_REGEN) - this.ticks);
	}

	/** Efekty gracza z cząsteczek (te, które serwer pokazuje; efekty bez cząsteczek są niewidoczne i dla vanilla). */
	public static List<Holder<MobEffect>> effects(LivingEntity entity) {
		List<Holder<MobEffect>> effects = new ArrayList<>();
		List<ParticleOptions> particles = entity.getEntityData().get(LivingEntityEffectsAccessor.aio$effectParticles());
		for (ParticleOptions particle : particles) {
			if (!(particle instanceof ColorParticleOption color) || particle.getType() != ParticleTypes.ENTITY_EFFECT) {
				continue;
			}

			int rgb = Math.round(color.getRed() * 255.0F) << 16 | Math.round(color.getGreen() * 255.0F) << 8 | Math.round(color.getBlue() * 255.0F);
			Holder<MobEffect> effect = effectForColor(rgb);
			if (effect != null && !effects.contains(effect)) {
				effects.add(effect);
			}
		}

		return effects;
	}

	public static final List<Holder<MobEffect>> PVP_EFFECTS = List.of(
		MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.REGENERATION, MobEffects.RESISTANCE, MobEffects.FIRE_RESISTANCE,
		MobEffects.INVISIBILITY, MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.POISON
	);

	/** Efekt o tym kolorze cząsteczek (RGB), albo null. */
	public static Holder<MobEffect> effectForColor(int rgb) {
		if (byColor == null) {
			Map<Integer, Holder<MobEffect>> map = new HashMap<>();
			// Przy wspólnym kolorze wygrywa efekt ważny w PvP (te idą pierwsze), potem kolejność rejestru.
			for (Holder<MobEffect> holder : PVP_EFFECTS) {
				map.putIfAbsent(holder.value().getColor() & 0xFFFFFF, holder);
			}

			BuiltInRegistries.MOB_EFFECT.listElements().forEach(holder -> map.putIfAbsent(holder.value().getColor() & 0xFFFFFF, holder));
			byColor = map;
		}

		return byColor.get(rgb & 0xFFFFFF);
	}

	/** Cały wiersz przy nicku albo null, gdy nie ma czego pokazać. */
	public Component label(LivingEntity entity) {
		if (!this.on() || !(entity instanceof Avatar) || entity == Minecraft.getInstance().player) {
			return null;
		}

		MutableComponent text = Component.empty();
		boolean any = false;
		State state = this.states.get(entity.getId());
		if (this.ping.on()) {
			var connection = Minecraft.getInstance().getConnection();
			var info = connection == null ? null : connection.getPlayerInfo(entity.getUUID());
			if (info != null) {
				text.append(Component.literal(info.getLatency() + "ms").withColor(pingColor(info.getLatency())));
				any = true;
			}
		}

		if (this.fights.on() && state != null && this.ticks - state.fightTick < FIGHT_TICKS) {
			if (any) {
				text.append(" ");
			}

			text.append(Component.literal("⚔").withColor(RED));
			any = true;
		}

		if (this.shield.on()) {
			int left = this.shieldLeft(entity);
			if (left > 0) {
				if (any) {
					text.append(" ");
				}

				text.append(Component.literal(Lang.t("Tarcza ") + seconds(left)).withColor(RED));
				any = true;
			}
		}

		if (this.gapple.on() && state != null) {
			int left = this.gappleLeft(entity);
			if (left > 0) {
				if (any) {
					text.append(" ");
				}

				// Ikona jabłka zamiast napisu; zaklęte różni się kolorem czasu (tekstura ta sama, połysk to shader).
				text.append(Component.object(new AtlasSprite(AtlasIds.ITEMS, Identifier.withDefaultNamespace("item/golden_apple"))));
				text.append(Component.literal(clock(left)).withColor(state.god ? GOD : GOLD));
				int regen = this.regenLeft(state);
				if (regen > 0) {
					text.append(" ");
					text.append(Component.object(new AtlasSprite(AtlasIds.GUI, sprite(net.minecraft.world.effect.MobEffects.REGENERATION))));
					text.append(Component.literal(seconds(regen)).withColor(PINK));
				}

				any = true;
			}
		}

		// Efekty z cząsteczek (bez poziomu) i z atrybutów (z poziomem, także te z ukrytymi cząsteczkami); 0 = poziom nieznany.
		Map<Holder<MobEffect>, Integer> levels = new LinkedHashMap<>();
		if (this.buffs.on()) {
			for (Holder<MobEffect> effect : effects(entity)) {
				levels.put(effect, 0);
			}
		}

		if (this.hidden.on()) {
			levels.putAll(attributeEffects(entity));
		}

		int shown = 0;
		for (Map.Entry<Holder<MobEffect>, Integer> entry : levels.entrySet()) {
			if (shown++ >= MAX_ICONS) {
				break;
			}

			if (any) {
				text.append(" ");
			}

			int level = entry.getValue();
			if (entry.getKey().equals(MobEffects.HEALTH_BOOST) && level > 0) {
				// Health Boost to dodatkowe serca: +2 na poziom.
				text.append(Component.object(new AtlasSprite(AtlasIds.GUI, HEART)));
				text.append(Component.literal("+" + level * 2).withColor(RED));
			} else {
				text.append(Component.object(new AtlasSprite(AtlasIds.GUI, sprite(entry.getKey()))));
				if (level >= 2) {
					text.append(Component.literal(roman(level)));
				}
			}

			any = true;
		}

		return any ? text : null;
	}

	/** Ile ticków po ostatnim ciosie między dwoma innymi graczami trzyma się znacznik walki. */
	public static final int FIGHT_TICKS = 100;

	/** Kolor pingu: zielony do 80 ms, żółty do 150 ms, dalej czerwony. */
	public static int pingColor(int ms) {
		return ms < 80 ? 0x55FF55 : ms < 150 ? 0xFFFF55 : RED;
	}

	/** Obrażenia od sprawcy (pakiet damage event): jeśli obaj to inni gracze niż my, obaj właśnie walczą. */
	public void damaged(Entity target, Entity source) {
		Entity self = Minecraft.getInstance().player;
		if (target instanceof Avatar && source instanceof Avatar && target != source && target != self && source != self) {
			this.state(target).fightTick = this.ticks;
			this.state(source).fightTick = this.ticks;
		}
	}

	/** Do kiedy (tick) pokazywać BLOCK przy celowniku. */
	private int blockUntil = -1;

	/** Encja zablokowała cios tarczą; jeśli to nasz cel sprzed chwili, pokazujemy BLOCK. */
	public void blocked(Entity entity) {
		if (entity != null && this.on() && this.blockHit.on() && entity.getId() == this.attackedId && this.ticks - this.attackedTick <= 10) {
			this.blockUntil = this.ticks + 20;
		}
	}

	/** Dźwięk bloku tarczą w świecie: przypisujemy go naszemu ostatniemu celowi, gdy stoi blisko miejsca dźwięku. */
	public void blockSound(Minecraft client, double x, double y, double z) {
		Entity target = client.level == null ? null : client.level.getEntity(this.attackedId);
		if (target != null && target.distanceToSqr(x, y, z) < 9.0) {
			this.blocked(target);
		}
	}

	public boolean blockShown() {
		return this.blockUntil > this.ticks;
	}

	/** Napis BLOCK pod celownikiem, gdy nasz cios właśnie wszedł w tarczę. */
	public void renderBlock(net.minecraft.client.gui.GuiGraphics context, Minecraft client) {
		if (!this.blockShown()) {
			return;
		}

		String text = Lang.t("BLOCK");
		int x = context.guiWidth() / 2 - client.font.width(text) / 2;
		context.drawString(client.font, text, x, context.guiHeight() / 2 + 8, this.blockColor.argb(), true);
	}

	/** Ktoś inny w promieniu 6 bloków patrzy mniej więcej na nas i trzyma broń, która zbija tarczę (siekierę). */
	public static boolean axeThreat(Player self) {
		for (Avatar other : self.level().getEntitiesOfClass(Avatar.class, self.getBoundingBox().inflate(6.0))) {
			if (other == self || other.isSpectator() || other.distanceToSqr(self) > 36.0) {
				continue;
			}

			ItemStack main = other.getMainHandItem();
			var weapon = main.get(DataComponents.WEAPON);
			if (!(weapon != null && weapon.disableBlockingForSeconds() > 0 || main.is(net.minecraft.tags.ItemTags.AXES))) {
				continue;
			}

			var toUs = self.getEyePosition().subtract(other.getEyePosition()).normalize();
			if (other.getViewVector(1.0F).dot(toUs) > 0.7) {
				return true;
			}
		}

		return false;
	}

	private static final Identifier HEART =Identifier.withDefaultNamespace("hud/heart/full");

	/** Wzór modyfikatora atrybutu, który daje efekt na poziomie I (id modyfikatora jest stałe, kwota rośnie z poziomem). */
	private record Template(Holder<MobEffect> effect, Holder<Attribute> attribute, Identifier id, double base) {
	}

	private static List<Template> templates;

	/**
	 * Efekty odczytane z modyfikatorów atrybutów: serwer wysyła wszystkim graczom w zasięgu atrybuty synchronizowane
	 * (prędkość, prędkość ataku, max zdrowie, max absorpcja itd.), a efekt dodaje do nich modyfikator o swoim id
	 * i kwocie bazowa * poziom. Działa też dla efektów z ukrytymi cząsteczkami. Siły i osłabienia tak nie widać
	 * (obrażenia ataku nie są synchronizowane).
	 */
	public static Map<Holder<MobEffect>, Integer> attributeEffects(LivingEntity entity) {
		if (templates == null) {
			List<Template> list = new ArrayList<>();
			BuiltInRegistries.MOB_EFFECT.listElements().forEach(holder -> holder.value().createModifiers(0,
				(attribute, modifier) -> list.add(new Template(holder, attribute, modifier.id(), modifier.amount()))));
			templates = list;
		}

		Map<Holder<MobEffect>, Integer> out = new LinkedHashMap<>();
		for (Template template : templates) {
			AttributeInstance instance = entity.getAttributes().getInstance(template.attribute);
			AttributeModifier modifier = instance == null || template.base == 0.0 ? null : instance.getModifier(template.id);
			if (modifier != null) {
				out.merge(template.effect, Math.max(1, (int) Math.round(modifier.amount() / template.base)), Math::max);
			}
		}

		return out;
	}

	private static String roman(int level) {
		String[] numerals = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return level <= numerals.length ? numerals[level - 1] : String.valueOf(level);
	}

	/** Kolor (ARGB) zbroi na czas rysowania jednego elementu (0 = bez zmiany); ustawiany przez mixin warstwy zbroi. */
	public static int armorRenderTint;

	/** Kolory elementów zbroi tego gracza (głowa, tułów, nogi, stopy) wg wytrzymałości; null = bez barwienia. */
	public int[] armorTints(LivingEntity entity) {
		if (!this.on() || !this.armor.on() || !(entity instanceof Avatar) || entity == Minecraft.getInstance().player) {
			return null;
		}

		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		int[] tints = new int[4];
		boolean any = false;
		for (int i = 0; i < 4; i++) {
			tints[i] = this.armorTint(entity.getItemBySlot(slots[i]));
			any |= tints[i] != 0;
		}

		return any ? tints : null;
	}

	/** Kolor jednego elementu z przedziałów jego setu; 0 = bez wytrzymałości (albo serwer jej nie wysyła) albo przedział bez koloru. */
	public int armorTint(ItemStack stack) {
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			return 0;
		}

		int max = stack.getMaxDamage();
		int percent = (int) Math.floor(100.0 * (max - stack.getDamageValue()) / max);
		for (Band band : this.bands(armorSet(stack))) {
			if (percent <= band.from && percent >= band.to) {
				int argb = band.color.argb();
				return argb >>> 24 == 0 ? 0 : argb | 0xFF000000;
			}
		}

		return 0;
	}

	// ---------- przedziały kolorów zbroi ----------

	/** Sety zbroi z osobnymi przedziałami; "other" = reszta, w tym custom itemy z serwera. */
	public static final String[] SETS = {"leather", "chainmail", "iron", "golden", "diamond", "netherite", "turtle", "other"};
	public static final String[] SET_NAMES = {"Skórzana", "Kolczuga", "Żelazna", "Złota", "Diamentowa", "Netherytowa", "Żółwia", "Inne i custom"};

	/** Przedział: od from% do to% włącznie (from >= to); kolor z alfą 0 = bez barwienia. */
	public static final class Band {
		public int from;
		public int to;
		public final Setting.Color color;

		public Band(int from, int to, int argb) {
			this.from = from;
			this.to = to;
			this.color = new Setting.Color("band", "Kolor przedziału", argb, true);
			this.color.set(argb);
		}
	}

	private Map<String, List<Band>> bands;

	/** Domyślne przedziały, takie same dla każdego setu: cała bez koloru, potem jasnozielona, żółta, pomarańczowa, czerwona. */
	public static List<Band> defaultBands() {
		List<Band> list = new ArrayList<>();
		list.add(new Band(100, 100, 0x00FFFFFF));
		list.add(new Band(99, 70, 0xFF88FF88));
		list.add(new Band(69, 40, 0xFFFFFF55));
		list.add(new Band(39, 20, 0xFFFFAA00));
		list.add(new Band(19, 0, 0xFFFF5555));
		return list;
	}

	/** Set elementu po id itemu (diamond_chestplate -> diamond); item z modelem spoza Minecrafta albo nieznany -> "other". */
	public static String armorSet(ItemStack stack) {
		Identifier model = stack.get(DataComponents.ITEM_MODEL);
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (!"minecraft".equals(id.getNamespace()) || model != null && !"minecraft".equals(model.getNamespace())) {
			return "other";
		}

		for (String set : SETS) {
			if (id.getPath().startsWith(set + "_")) {
				return set;
			}
		}

		return "other";
	}

	/** Przedziały jednego setu (lista do edycji; po zmianie wołaj saveBands). */
	public List<Band> bands(String set) {
		if (this.bands == null) {
			this.bands = new LinkedHashMap<>();
			com.google.gson.JsonObject json = null;
			try {
				json = this.bandsData.get().isEmpty() ? null : com.google.gson.JsonParser.parseString(this.bandsData.get()).getAsJsonObject();
			} catch (RuntimeException ignored) {
				// Zepsuty zapis: domyślne przedziały.
			}

			for (String name : SETS) {
				List<Band> list = new ArrayList<>();
				if (json != null && json.has(name)) {
					for (com.google.gson.JsonElement element : json.getAsJsonArray(name)) {
						com.google.gson.JsonArray band = element.getAsJsonArray();
						list.add(new Band(band.get(0).getAsInt(), band.get(1).getAsInt(), band.get(2).getAsInt()));
					}
				} else {
					list = defaultBands();
				}

				this.bands.put(name, list);
			}
		}

		return this.bands.getOrDefault(set, List.of());
	}

	/** Kopiuje przedziały jednego setu do wszystkich pozostałych. */
	public void copyBandsToAll(String from) {
		List<Band> source = this.bands(from);
		for (String set : SETS) {
			if (!set.equals(from)) {
				List<Band> copy = this.bands(set);
				copy.clear();
				for (Band band : source) {
					copy.add(new Band(band.from, band.to, band.color.argb()));
				}
			}
		}

		this.saveBands();
	}

	public void resetBands(String set) {
		List<Band> list = this.bands(set);
		list.clear();
		list.addAll(defaultBands());
		this.saveBands();
	}

	public void saveBands() {
		this.syncBands();
		pl.kerf.project.config.ConfigManager.save();
	}

	private void syncBands() {
		com.google.gson.JsonObject json = new com.google.gson.JsonObject();
		for (String set : SETS) {
			com.google.gson.JsonArray list = new com.google.gson.JsonArray();
			for (Band band : this.bands(set)) {
				com.google.gson.JsonArray entry = new com.google.gson.JsonArray();
				entry.add(band.from);
				entry.add(band.to);
				entry.add(band.color.argb());
				list.add(entry);
			}

			json.add(set, list);
		}

		this.bandsData.set(json.toString());
	}

	@Override
	public com.google.gson.JsonObject write() {
		// Kolor przedziału zmienia ColorScreen bezpośrednio w obiekcie, więc przedziały trafiają do ukrytego pola przy każdym zapisie.
		if (this.bands != null) {
			this.syncBands();
		}

		return super.write();
	}

	@Override
	public void read(com.google.gson.JsonObject json) {
		super.read(json);
		this.bands = null;
	}

	@Override
	public void reset() {
		super.reset();
		this.bands = null;
	}

	public static int armorSlot(EquipmentSlot slot) {
		return switch (slot) {
			case HEAD -> 0;
			case CHEST -> 1;
			case LEGS -> 2;
			default -> 3;
		};
	}

	private static Identifier sprite(Holder<MobEffect> effect) {
		//? if <26.2 {
		return net.minecraft.client.gui.Gui.getMobEffectSprite(effect);
		//?} else {
		/*return net.minecraft.client.gui.Hud.getMobEffectSprite(effect);
		*///?}
	}

	/** 3.2s */
	private static String seconds(int ticks) {
		return String.format(Locale.ROOT, "%.1fs", ticks / 20.0F);
	}

	/** 1:58 */
	private static String clock(int ticks) {
		int seconds = (ticks + 19) / 20;
		return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
	}
}
