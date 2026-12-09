package pl.kerf.project.module;

import pl.kerf.project.Lang;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Fight Report: liczy przebieg walki z jednym przeciwnikiem wyłącznie z tego, co klient i tak widzi
 * (własne ataki, animacje trafienia, status totemu). Po walce zostawia raport i wiadomość na czacie.
 */
public final class FightTracker {
	public static final String COMMAND = "fightreport";
	/** Tyle ticków serwer ma na potwierdzenie ciosu animacją trafienia (z zapasem na ping). */
	private static final int HIT_WINDOW = 15;
	/** Walka kończy się po 10 s bez żadnego ciosu. */
	private static final int IDLE_END = 200;
	/** Atak na kogoś innego zaczyna nową walkę dopiero po 3 s ciszy w obecnej. */
	private static final int SWITCH_AFTER = 60;
	/** Obrażenia przyjęte do 3 s przed naszym pierwszym ciosem liczą się do walki (przeciwnik zaczął). */
	private static final int PRE_FIGHT = 60;

	public enum Outcome {
		WIN("Wygrana", 0x6CC98E), LOSS("Przegrana", 0xE5675F), ENDED("Nierozstrzygnięta", 0xE6B34E);

		public final String label;
		public final int color;

		Outcome(String label, int color) {
			this.label = label;
			this.color = color;
		}
	}

	/**
	 * damage: zadane obrażenia w punktach zdrowia (2 = jedno serce), ze spadków zdrowia i absorpcji przeciwnika.
	 * averageDistance w blokach, od oczu do hitboxa. opponentSkin: skin przeciwnika z gry (null, gdy niedostępny).
	 */
	public record Report(
		String opponent, Outcome outcome, int ticks, int attempts, int landed, int taken, float damage,
		int bestCombo, double averageDistance, int totems, int armorLost, PlayerSkin opponentSkin,
		int sprintHits, int crits, int fullCharge, int swapHits
	) {
		/** Raport bez statystyk treningowych (sprint, kryty, cooldown, swapy). */
		public Report(
			String opponent, Outcome outcome, int ticks, int attempts, int landed, int taken, float damage,
			int bestCombo, double averageDistance, int totems, int armorLost, PlayerSkin opponentSkin
		) {
			this(opponent, outcome, ticks, attempts, landed, taken, damage, bestCombo, averageDistance, totems, armorLost, opponentSkin, 0, 0, 0, 0);
		}

		public float damagePerHit() {
			return this.landed == 0 ? 0.0F : this.damage / this.landed;
		}
	}

	/** Historia walk z tej sesji gry, najnowsza pierwsza. */
	private static final int HISTORY_SIZE = 20;
	private static final List<Report> HISTORY = new ArrayList<>();

	private static int ticks;
	private static LivingEntity opponent;
	private static String opponentName;
	private static int startTick;
	private static int lastEvent;
	private static int attempts;
	private static int landed;
	private static int taken;
	private static int combo;
	/** Tick ostatniego trafienia w combo (Combo Counter chowa licznik po chwili bez trafień). */
	private static int comboTick;
	private static int bestCombo;
	private static int totems;
	private static double distanceSum;
	private static float damage;
	private static float opponentHp;
	private static PlayerSkin opponentSkin;
	private static int pendingTick = -1;
	private static double pendingDistance;
	/** Trener: czy oczekujący cios miał sprint knockback i czy był krytykiem (liczone dopiero, gdy wejdzie). */
	private static boolean pendingSprint;
	private static boolean pendingCrit;
	private static int sprintHits;
	private static int crits;
	/** Ciosy z naładowanym paskiem ataku (>= 90%) i ciosy zadane w tym samym ticku co zmiana slotu. */
	private static int fullCharge;
	private static int swapHits;
	/** Slot hotbara na koniec poprzedniego ticku: inny przy ataku = zmiana slotu w tym samym ticku. */
	private static int lastSlot = -1;
	private static int ownHurt;
	private static int armorStart;
	private static int armorLost;
	private static final ArrayDeque<Integer> RECENT_HURTS = new ArrayDeque<>();
	private static boolean openRequested;
	private static boolean opponentDied;
	/** Kiedy ostatnio uderzyliśmy przeciwnika (nasz atak, niezależnie od potwierdzenia przez serwer). */
	private static int lastAttackTick = -1000;
	/** Ostatnie wiadomości z czatu (tick, tekst małymi literami): z nich poznajemy zabójstwo na serwerach bez statusu śmierci. */
	private record Chat(int tick, String text) {
	}

	private static final ArrayDeque<Chat> CHAT = new ArrayDeque<>();
	/** Przeciwnik zniknął (usunięty) do tylu ticków po naszym ciosie: tak wygląda zabójstwo na serwerach, które od razu usuwają zabitego. */
	private static final int REMOVED_AFTER_HIT = 40;
	/** Komunikat o zabójstwie liczy się, gdy padł do 4 s po naszym ciosie. */
	private static final int KILL_MESSAGE_WINDOW = 80;
	private static final String[] KILL_WORDS = {
		"slain", "killed", "kill", "died", "defeated", "murdered", "eliminated", "destroyed", "shot", "fell", "knocked", "finished",
		"zabi", "zgin", "pokona", "wygra", "pokonan", "eliminac", "pad"
	};

	private FightTracker() {
	}

	public static Report last() {
		return HISTORY.isEmpty() ? null : HISTORY.get(0);
	}

	/** Bieżące combo (trafienia z rzędu bez otrzymania ciosu); 0 po 3 s bez trafienia. */
	public static int combo() {
		return ticks - comboTick > 60 ? 0 : combo;
	}

	public static List<Report> history() {
		return Collections.unmodifiableList(HISTORY);
	}

	public static void addToHistory(Report report) {
		HISTORY.add(0, report);
		if (HISTORY.size() > HISTORY_SIZE) {
			HISTORY.remove(HISTORY.size() - 1);
		}
	}

	/** Komenda prosi o kartę; ekran otwiera się w następnym ticku, bo czat po komendzie zamyka bieżący ekran. */
	public static void requestOpen() {
		openRequested = true;
	}

	public static boolean consumeOpenRequest() {
		boolean requested = openRequested;
		openRequested = false;
		return requested;
	}

	/** Tylko walki z graczami (i postaciami graczy, np. manekinami NPC); moby się nie liczą. */
	private static boolean eligible(LivingEntity entity) {
		return entity instanceof Avatar;
	}

	/** Nasz atak na encję (strona klienta). Czy cios "wszedł", okaże się po animacji trafienia przeciwnika. */
	public static void attack(Minecraft client, Entity entity) {
		LocalPlayer player = client.player;
		if (!Modules.FIGHT_REPORT.on() && !Modules.COMBO.on() || player == null || player.isSpectator() || entity == player
			|| !(entity instanceof LivingEntity living) || !eligible(living)) {
			return;
		}

		if (opponent != null && living != opponent) {
			if (ticks - lastEvent < SWITCH_AFTER) {
				return;
			}

			finish(client, Outcome.ENDED);
		}

		if (opponent == null) {
			start(player, living);
		}

		attempts++;
		// Pasek ataku jeszcze nie jest zresetowany (zdarzenie leci przed atakiem), więc widać, z jaką siłą idzie cios.
		boolean charged = player.getAttackStrengthScale(0.5F) > 0.9F;
		if (charged) {
			fullCharge++;
		}

		if (lastSlot >= 0 && player.getInventory().getSelectedSlot() != lastSlot) {
			swapHits++;
		}

		// Warunki vanilla: sprint knockback przy pełnym ciosie w sprincie, krytyk przy spadaniu bez sprintu.
		pendingSprint = charged && player.isSprinting();
		pendingCrit = charged && player.fallDistance > 0 && !player.onGround() && !player.onClimbable() && !player.isInWater()
			&& !player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) && !player.isPassenger() && !player.isSprinting();
		lastAttackTick = ticks;
		pendingTick = ticks;
		pendingDistance = Math.sqrt(living.getBoundingBox().distanceToSqr(player.getEyePosition()));
		lastEvent = ticks;
	}

	/**
	 * Serwer potwierdził obrażenia encji (pakiet EntityDamageS2C). Cios liczy się jako trafiony dopiero tu, a nie po
	 * animacji trafienia: animację potrafi pokazać sam klient (Instant Hit), pakietu już nie.
	 */
	public static void damaged(Entity entity) {
		if (entity == null || entity != opponent || pendingTick < 0 || ticks - pendingTick > HIT_WINDOW) {
			return;
		}

		landed++;
		if (pendingSprint) {
			sprintHits++;
		}

		if (pendingCrit) {
			crits++;
		}

		combo++;
		comboTick = ticks;
		bestCombo = Math.max(bestCombo, combo);
		distanceSum += pendingDistance;
		pendingTick = -1;
		lastEvent = ticks;
	}

	/**
	 * Przeciwnik zginął (status 3 z serwera). Na serwerach, które nie wysyłają HP innych graczy i od razu usuwają
	 * zabitego, samo zdrowie nie pokazałoby śmierci i walka kończyłaby się jako nierozstrzygnięta.
	 */
	public static void died(Entity entity) {
		if (entity != null && entity == opponent) {
			opponentDied = true;
		}
	}

	/** Każda wiadomość z czatu trafia do krótkiej pamięci; wołane z odbioru wiadomości, niczego nie zmienia ani nie ukrywa. */
	public static void chat(String text) {
		CHAT.addLast(new Chat(ticks, text.toLowerCase(java.util.Locale.ROOT)));
		while (CHAT.size() > 30 || !CHAT.isEmpty() && ticks - CHAT.peekFirst().tick() > 400) {
			CHAT.removeFirst();
		}
	}

	/**
	 * Czy na czacie padł komunikat o zabójstwie przeciwnika po naszym ciosie: wiadomość z jego nickiem i naszym nickiem
	 * albo ze słowem o śmierci. Dla serwerów (praktyki, minigry), które nie wysyłają statusu śmierci ani zdrowia.
	 */
	private static boolean killMessage(Minecraft client) {
		if (attempts == 0 || ticks - lastAttackTick > KILL_MESSAGE_WINDOW) {
			return false;
		}

		String name = opponentName.toLowerCase(java.util.Locale.ROOT);
		String me = client.player.getName().getString().toLowerCase(java.util.Locale.ROOT);
		for (Chat chat : CHAT) {
			if (chat.tick() < startTick || !chat.text().contains(name)) {
				continue;
			}

			if (chat.text().contains(me)) {
				return true;
			}

			for (String word : KILL_WORDS) {
				if (chat.text().contains(word)) {
					return true;
				}
			}
		}

		return false;
	}

	/** Zużyty totem (status 35 z serwera). */
	public static void totemPop(Entity entity) {
		if (entity != null && entity == opponent) {
			totems++;
			lastEvent = ticks;
		}
	}

	private static void start(LocalPlayer player, LivingEntity living) {
		opponent = living;
		opponentDied = false;
		opponentName = living.getName().getString();
		startTick = ticks;
		attempts = 0;
		landed = 0;
		taken = 0;
		combo = 0;
		bestCombo = 0;
		totems = 0;
		sprintHits = 0;
		crits = 0;
		fullCharge = 0;
		swapHits = 0;
		distanceSum = 0.0;
		damage = 0.0F;
		opponentHp = hp(living);
		// Skin bierzemy z gry (ten sam, który widać na graczu), więc nie trzeba niczego pobierać z internetu.
		opponentSkin = living instanceof ClientAvatarEntity avatar ? avatar.getSkin() : null;
		pendingTick = -1;
		armorStart = armorDamage(player);
		armorLost = 0;
		for (int hurt : RECENT_HURTS) {
			if (ticks - hurt <= PRE_FIGHT) {
				taken++;
			}
		}
	}

	private static float hp(LivingEntity entity) {
		return Math.max(0.0F, entity.getHealth()) + entity.getAbsorptionAmount();
	}

	private static int armorDamage(LocalPlayer player) {
		int damage = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			damage += player.getItemBySlot(slot).getDamageValue();
		}

		return damage;
	}

	public static void tick(Minecraft client) {
		ticks++;
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			// Wyjście ze świata: niedokończona walka przepada.
			opponent = null;
			RECENT_HURTS.clear();
			ownHurt = 0;
			lastSlot = -1;
			return;
		}

		lastSlot = player.getInventory().getSelectedSlot();

		// hurtTime skacze w górę przy każdych przyjętych obrażeniach (potem maleje co tick).
		boolean gotHit = player.hurtTime > ownHurt;
		ownHurt = player.hurtTime;
		if (gotHit) {
			RECENT_HURTS.add(ticks);
			if (RECENT_HURTS.size() > 8) {
				RECENT_HURTS.removeFirst();
			}
		}

		if (opponent == null) {
			return;
		}

		if (gotHit) {
			taken++;
			combo = 0;
			lastEvent = ticks;
		}

		// Zadane obrażenia = każdy spadek zdrowia + absorpcji przeciwnika w trakcie walki (leczenie pomijamy).
		float hp = hp(opponent);
		if (hp < opponentHp) {
			damage += opponentHp - hp;
		}

		opponentHp = hp;
		if (!player.isDeadOrDying()) {
			// Po śmierci ekwipunek znika, więc zużycie zbroi liczymy na bieżąco, póki żyjemy.
			armorLost = Math.max(armorLost, armorDamage(player) - armorStart);
		}

		if (player.isDeadOrDying()) {
			finish(client, Outcome.LOSS);
		} else if (opponent.isDeadOrDying() || opponentDied || killMessage(client)) {
			finish(client, Outcome.WIN);
		} else if (opponent.isRemoved()) {
			// Serwery praktyk i minigier po zabójstwie od razu usuwają przeciwnika albo przenoszą go do lobby, a zdrowia ani statusu
			// śmierci nie wysyłają: zniknięcie zaraz po naszym ciosie liczymy jako wygraną, późniejsze jako niezakończoną walkę.
			finish(client, attempts > 0 && ticks - lastAttackTick <= REMOVED_AFTER_HIT ? Outcome.WIN : Outcome.ENDED);
		} else if (ticks - lastEvent > IDLE_END) {
			finish(client, Outcome.ENDED);
		}
	}

	private static void finish(Minecraft client, Outcome outcome) {
		opponent = null;
		// Tracker działa też dla samego Combo Countera: raport i wiadomość tylko z włączonym Fight Reportem.
		if (!Modules.FIGHT_REPORT.on()) {
			return;
		}

		// Pojedyncze przypadkowe kliknięcie w kogoś to jeszcze nie walka.
		if (outcome == Outcome.ENDED && landed + taken < 2) {
			return;
		}

		addToHistory(new Report(
			opponentName, outcome, ticks - startTick, attempts, landed, taken, damage, bestCombo,
			landed == 0 ? 0.0 : distanceSum / landed, totems, armorLost, opponentSkin, sprintHits, crits, fullCharge, swapHits
		));
		// Raport zawsze trafia do historii (/fightreport); wiadomość na czacie da się wyłączyć.
		if (Modules.FIGHT_REPORT.chat.on()) {
			sendChatMessage(client, outcome);
		}

		if (Modules.FIGHT_REPORT.sound.on()) {
			client.getSoundManager().play(pl.kerf.project.render.Compat.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
		}

		if (outcome == Outcome.WIN) {
			sendGg(client, opponentName);
		}
	}

	/** Ostatnie auto gg (czas systemowy), żeby seria szybkich wygranych nie spamowała czatu. */
	private static long lastGg;
	/** Ostatnio wysłane gg (do testu). */
	public static String lastGgText;

	/** Auto gg: wiadomość z listy na czat albo na /msg do rywala; najwyżej raz na przerwę z ustawień. */
	public static void sendGg(Minecraft client, String name) {
		var report = Modules.FIGHT_REPORT;
		long now = System.currentTimeMillis();
		if (!report.gg.on() || client.player == null || now - lastGg < report.ggCooldown.get() * 1000.0) {
			return;
		}

		java.util.List<String> messages = java.util.Arrays.stream(report.ggMessages.get().split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList();
		if (messages.isEmpty()) {
			return;
		}

		String text = report.ggPick.is(1) ? messages.getFirst() : messages.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(messages.size()));
		lastGg = now;
		lastGgText = text;
		// Nick tylko z liter, cyfr i _, żeby nic nie dopisało się do komendy.
		if (report.ggWhisper.on()) {
			if (name != null && name.matches("[A-Za-z0-9_]{1,16}")) {
				client.player.connection.sendCommand("msg " + name + " " + text);
			}
		} else {
			client.player.connection.sendChat(text);
		}
	}

	private static void sendChatMessage(Minecraft client, Outcome outcome) {
		String command = "/" + COMMAND;
		//? if <26.1.2 {
		client.gui.getChat().addMessage(
		//?}
		//? if >=26.2 {
		/*client.gui.hud.getChat().addClientSystemMessage(
		*///?}
		//? if =26.1.2 {
		/*client.gui.getChat().addClientSystemMessage(
		*///?}
			Component.literal(Lang.t("[Kerf Client] ")).withColor(0x8C8CF0)
				.append(Component.literal(Lang.t("Walka z ") + opponentName + ": ").withColor(0xC2C6D0))
				.append(Component.literal(Lang.t(outcome.label)).withColor(outcome.color))
				.append(Component.literal(Lang.t(". Raport: ")).withColor(0xC2C6D0))
				.append(Component.literal(command).withStyle(style -> style.withColor(0xFFFFFF).withUnderlined(true)
					.withClickEvent(new ClickEvent.RunCommand(command))
					.withHoverEvent(new HoverEvent.ShowText(Component.literal(Lang.t("Kliknij albo wpisz, żeby otworzyć kartę walki"))))))
		);
	}
}
