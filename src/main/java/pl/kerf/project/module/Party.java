package pl.kerf.project.module;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
//? if <26.1.2 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
//?} else {
/*import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
*///?}
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
//? if <26.1.2 {
import net.minecraft.client.KeyMapping;
//?}
import net.minecraft.client.Minecraft;
//? if >=26.1.2 {
/*import net.minecraft.world.phys.Vec3;
*///?}
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
//? if >=26.1.2 {
/*import net.minecraft.client.KeyMapping;
*///?}
import net.minecraft.network.chat.Component;
//? if <26.1.2 {
import net.minecraft.world.phys.Vec3;
//?}
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.Ui;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.Theme;

/**
 * Party po stronie klienta: serwer nie zna tego moda, więc komunikaty idą zwykłą prywatną wiadomością (domyślnie /msg)
 * tylko do członków party i są chowane w czacie odbiorcy.
 *
 * Role: Leader (jeden; zaprasza, wyrzuca, nadaje rangę Inviter, zarządza głosowaniami), Inviter (może zapraszać) i Member.
 * Stan party jest autorytatywny u leadera: po każdej zmianie wysyła pozostałym pełny opis ("state"), a członkowie
 * przyjmują go tylko od swojego leadera. Koordynaty członków włącza głosowanie: wszyscy muszą się zgodzić.
 */
public final class Party extends Module {
	public static KeyMapping menuKey;
	public static KeyMapping friendsKey;
	public static KeyMapping yesKey;
	public static KeyMapping noKey;
	/** Znacznik rozpoznawczy w wiadomościach moda; odbiorca z modem ukrywa każdą wiadomość z tym tekstem. */
	private static final String TOKEN = "[aio]";
	private static final long INVITE_VALID_MS = 60_000L;
	public static final long VOTE_MS = 60_000L;
	/** How long a message waits for its receiver to be on the relay; then it is dropped, never sent through the chat of the server. */
	private static final long OUTBOX_MS = 30_000L;

	public final Setting.Bool perServer = this.add(new Setting.Bool("per_server", "Osobne party na każdym serwerze", false));
	/** Zapisuje w logu gry surowe wiadomości party (do szukania błędów na konkretnym serwerze). */
	public final Setting.Bool memberHeads = this.add(new Setting.Bool("member_heads", "Głowy członków na ekranie", true));
	public final Setting.Num headFade = this.add(new Setting.Num("head_fade", "Głowa znika bliżej niż", 10.0, 0.0, 50.0, 1.0, " bl"));
	public final Setting.Num headSize = this.add(new Setting.Num("head_size", "Rozmiar głowy", 11.0, 6.0, 20.0, 1.0, " px")).hide();
	/* Okienko głosowania (Party Vote): jego wygląd i dźwięk ustawiasz tutaj, a położenie i skalę w edytorze HUD. */
	public final Setting.Bool voteSound = this.add(new Setting.Bool("vote_sound", "Dźwięk początku głosowania", true));
	public final Setting.Bool voteAnimation = this.add(new Setting.Bool("vote_animation", "Animacja okienka głosowania", true));
	public final Setting.Mode voteStyle = this.add(new Setting.Mode("vote_style", "Wygląd okienka głosowania", 0, "Zwykły", "Vanilla GUI", "Resourcepack GUI"));
	public final Setting.Color voteBackground = this.add(new Setting.Color("vote_background", "Kolor tła okienka głosowania", 0xE0101420, true));
	public final Setting.Color voteYes = this.add(new Setting.Color("vote_yes_color", "Kolor przycisku Tak", 0xFF2E8B57, false));
	public final Setting.Color voteNo = this.add(new Setting.Color("vote_no_color", "Kolor przycisku Nie", 0xFFB04040, false));
	public final Setting.Num voteRounding = this.add(new Setting.Num("vote_rounding", "Zaokrąglenie rogów okienka", 4, 0, 8, 1, " px"));
	public final Setting.Mode headName = this.add(new Setting.Mode("head_name", "Nick przy głowie", 1, "Nigdy", "Po najechaniu", "Zawsze")).hide();
	public final Setting.Mode headDistance = this.add(new Setting.Mode("head_distance", "Dystans przy głowie", 1, "Nigdy", "Po najechaniu", "Zawsze")).hide();
	public final Setting.Bool swapLabels = this.add(new Setting.Bool("swap_labels", "Zamień miejscami nick i dystans", false)).hide();
	public final pl.kerf.project.render.MarkerLook.Store looks = new pl.kerf.project.render.MarkerLook.Store(pl.kerf.project.render.MarkerLook.Kind.HEAD,
		this.add(new Setting.Str("looks", "Wygląd", "")).hide(), () -> List.of(this.defaultLook()));
	public final Setting.Str relayUrl = this.add(new Setting.Str("relay_url", "Serwer party (relay)", "https://aio-relay.kerfus.workers.dev"));
	public final Setting.Bool friendsServer = this.add(new Setting.Bool("friends_server", "Znajomi: pokazuj, na jakim serwerze grasz", false));
	public final Setting.Bool debug = this.add(new Setting.Bool("debug_log", "Log wiadomości party (diagnostyka)", false));

	public enum Role {
		LEADER("L", "Leader", 0xFFFFD25E),
		INVITER("I", "Inviter", 0xFF5EC8FF),
		MEMBER("M", "Member", 0xFFA0A4B0);

		public final String code;
		public final String label;
		public final int color;

		Role(String code, String label, int color) {
			this.code = code;
			this.label = label;
			this.color = color;
		}

		static Role of(String code) {
			for (Role role : values()) {
				if (role.code.equals(code)) {
					return role;
				}
			}

			return MEMBER;
		}
	}

	/** Trwające głosowanie (jedno naraz). answers trzyma tylko leader. */
	public static final class Vote {
		public final int id;
		public final String proposer;
		public final long expires;
		/** "coords" (koordynaty członków) albo "perm" (stałe party). */
		public final String kind;
		public Boolean myAnswer;
		final Map<String, Boolean> answers = new HashMap<>();

		Vote(int id, String proposer, long expires, String kind) {
			this.id = id;
			this.proposer = proposer;
			this.expires = expires;
			this.kind = kind;
		}

		public boolean permanent() {
			return this.kind.equals("perm");
		}
	}

	/** Ostatnio znana pozycja członka: x, y, z, czas (ms) i wymiar. */
	public record Position(double x, double y, double z, long time, String dim) {
	}

	/** Wszyscy członkowie razem z tobą; pusta mapa = nie jesteś w party. */
	private final Map<String, Role> roles = new LinkedHashMap<>();
	/** Somebody who asked to join: the leader answers. via = the member who passed the question on, null when the leader was asked directly. */
	public record Request(String name, String via, long expires) {
	}

	private final List<Request> requests = new ArrayList<>();
	/** Last answer to a request, for the popup that is leaving. */
	private boolean requestAnswer;
	/** Players the leader let in through a member (lower case): their "req" counts although the member cannot invite. */
	private final Set<String> approved = new HashSet<>();
	/** Friends whose question I passed on to the leader (lower case). */
	private final Set<String> forwarded = new HashSet<>();
	/** Friends I asked to let me into their party (lower case) and when. */
	private final Map<String, Long> asked = new HashMap<>();
	/** The friends server wants a room with every party message; questions and refusals have none. */
	private static final String NO_ROOM = "0".repeat(32);
	private boolean coords;
	/** Token pokoju na serwerze relay: tworzy go leader i rozsyła w opisie party; null = brak. */
	private String room;
	private final PartyRelay relay = new PartyRelay();
	private final FriendsClient friends = new FriendsClient();
	/** Pokoje zaproszeń przysłanych przez serwer (zapraszający -> token pokoju) i kiedy ostatnio ktoś coś przysłał przez serwer. */
	private final Map<String, String> inviteRooms = new HashMap<>();
	private final Map<String, Long> relayHeard = new HashMap<>();

	private static final long RELAY_HEARD_MS = 120_000L;

	/** Czy adresata osiągniemy przez serwer: jest w moim pokoju albo niedawno napisał tą drogą. */
	private boolean viaRelay(String name) {
		return this.relay.hasMember(name) || this.relay.hasOldMember(name) || !this.relay.knowsRoom() && System.currentTimeMillis() - this.relayHeard.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), 0L) < RELAY_HEARD_MS && this.relay.connected();
	}

	/** Leader (albo zapraszający) ma pokój od razu: przez niego idą wiadomości party i pozycje. */
	private void ensureRoom() {
		if (this.room == null) {
			byte[] bytes = new byte[16];
			new java.security.SecureRandom().nextBytes(bytes);
			this.room = java.util.HexFormat.of().formatHex(bytes);
		}
	}

	public FriendsClient friends() {
		return this.friends;
	}
	private Vote vote;
	private int voteCounter;
	private final Map<String, Position> positions = new HashMap<>();
	private final Map<String, Long> invites = new HashMap<>();
	private final Set<String> invitedByMe = new LinkedHashSet<>();
	/** Ostatnio odebrane wiadomości (nadawca + treść -> czas), do wykrywania dubli. */
	private final Map<String, Long> recentMessages = new HashMap<>();
	/** Wersja protokołu wiadomości. Nowsze wersje moda tylko DOPISUJĄ pola na końcu wiadomości, a nieznane polecenia i pola są ignorowane, więc różne wersje dogadują się dalej. */
	private static final int PROTOCOL = 1;
	private static final String MOD_VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("aio_pvp")
		.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("?");
	/** Jak długo po rozłączeniu przyjmujemy powrót do party bez nowego zaproszenia. */
	private static final long REJOIN_MS = 30L * 60L * 1000L;
	/** Zaproszenia, które przyjęliśmy: od tych osób przyjmiemy pierwszy opis party. */
	private final Set<String> pendingJoin = new LinkedHashSet<>();
	private final Deque<Outgoing> outbox = new ArrayDeque<>();

	private record Outgoing(String to, String text, long at) {
	}

	/** Przyjęte zaproszenie, na które nie przyszedł jeszcze opis party: kiedy wysłaliśmy "acc" i ile razy. */
	private long acceptSentAt;
	private int acceptTries;
	/** Zmienia się przy każdej zmianie stanu, żeby ekran party wiedział, kiedy się odświeżyć. */
	private int version;
	/** Członkowie (małymi literami), których widzieliśmy na liście graczy serwera, i ci z nich, którzy z niej zniknęli (wyszli z serwera). */
	private final Set<String> seenOnline = new HashSet<>();
	private final Set<String> offline = new HashSet<>();
	private int presenceTimer;
	/** How many checks in a row a member was missing from the player list. */
	private final Map<String, Integer> missing = new HashMap<>();
	/** Servers hide other players for a while, for example during a mini-game: only a longer absence means that someone left. */
	private static final int MISSING_CHECKS = 30;
	/** Po rozłączeniu pamiętamy członków party: ich "state" przyjmiemy bez zaproszenia, gdy wrócimy na serwer. */
	private final Set<String> rejoinNames = new LinkedHashSet<>();
	private long rejoinAt;
	/** Pokój relaya z party sprzed rozłączenia: po powrocie łączymy się z nim, żeby odnaleźć członków na innych serwerach. */
	private String rejoinRoom;
	private int rejoinDelay;
	/** Stałe party: nie znika po rozłączeniu ani gdy wszyscy wyjdą; zapisane w configu u każdego członka. */
	private boolean permanent;
	private final Setting.Str saved = this.add(new Setting.Str("saved_party", "Zapisane stałe party", "")).hide();
	/** Notatki osobiste (stworzone bez party), zapisane niezależnie od party. */
	private final Setting.Str personal = this.add(new Setting.Str("personal_notes", "Notatki osobiste", "")).hide();
	private int savedVersion = -1;
	private long savedAt;
	private boolean restoreTried;
	/** Server this party belongs to, "" with one party for all servers (option off), null before the first world. */
	private String serverKey;
	/** Temporary parties left on other servers: we ask their members for the party again when we are back there. */
	private final Map<String, Parked> parked = new HashMap<>();
	/** A permanent party saved while the option was off; it settles on the first server where one of its members is online. */
	private boolean oldPartyWaiting;
	private int oldPartyCheck;
	private static final long PARKED_MS = 12L * 60L * 60L * 1000L;

	private record Parked(Set<String> names, String room, long time) {
	}
	/** Ile ticków po wejściu na serwer (albo po wczytaniu stałego party) czekamy, zanim przywitamy resztę party. */
	private int helloDelay;
	/** Notatki i screeny party. */
	public final PartyNotes notes = new PartyNotes(this);
	public final PartyShots shots = new PartyShots(this);
	/** Nazwa serwera w sieci (np. lobby Hypixela), na którym jesteś; pusta = nie wiadomo. */
	private String myServer = "";
	private String sentServer;
	/** Serwery pozostałych (nick małymi literami -> nazwa) i kiedy ostatnio coś od nich przyszło. */
	private final Map<String, String> servers = new HashMap<>();
	private final Map<String, Long> heard = new HashMap<>();
	/** Kiedy członek został uznany za offline (do sygnału "jestem tu" przez 10 minut). */
	private final Map<String, Long> offlineSince = new HashMap<>();
	private Object lastLevel;
	private int serverCheck;
	private long locrawAt;
	private int heartbeatTimer;

	public Party() {
		super("party", "Party (beta)", "Party po stronie klienta: leader, inviter i członkowie, markery wspólne dla party i opcjonalne koordynaty (za zgodą wszystkich). Menu party otwierasz klawiszem (Sterowanie) albo przyciskiem tutaj. Zaproszenia do party przyjmujesz tylko od znajomych. Okienko głosowania (Party Vote) ustawisz w Edytorze HUD, a jego wygląd i dźwięk poniżej.", Category.MISC, false);
		this.preview = false;
	}

	/** Tekst w wiadomości party: base64 (URL) z UTF-8, bez spacji, więc nie rozbija podziału wiadomości na pola. */
	public static String encode(String text) {
		return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	public static String decode(String b64) {
		return new String(java.util.Base64.getUrlDecoder().decode(b64), java.nio.charset.StandardCharsets.UTF_8);
	}

	// ---------- odczyt stanu (dla ekranu) ----------

	public boolean permanent() {
		return this.permanent;
	}

	/** Ktoś z party zmienił notatki albo screeny: ekran się odświeży, a stałe party zapisze. */
	String personalNotes() {
		return this.personal.get();
	}

	void savePersonalNotes(String json) {
		if (!json.equals(this.personal.get())) {
			this.personal.set(json);
			pl.kerf.project.config.ConfigManager.save();
		}
	}

	void changed() {
		this.version++;
	}

	String meName() {
		Minecraft client = Minecraft.getInstance();
		return client.player == null ? "" : this.me(client);
	}

	public boolean isLeaderName(String name) {
		String leader = this.leader();
		return leader != null && leader.equalsIgnoreCase(name);
	}

	/** Czy członek jest na innym serwerze tej samej sieci (np. inne lobby Hypixela): dostaje wiadomości, ale nie ma go na liście graczy. */
	public boolean isElsewhere(String name) {
		Minecraft client = Minecraft.getInstance();
		String key = name.toLowerCase(java.util.Locale.ROOT);
		return this.isOnline(name) && this.heard.containsKey(key) && !onlineNames(client).contains(key) && !name.equalsIgnoreCase(this.meName());
	}

	/** Nazwa serwera, na którym jest członek (pusta = nie wiadomo). */
	public String serverOf(String name) {
		return this.servers.getOrDefault(name.toLowerCase(java.util.Locale.ROOT), "");
	}

	public String myServer() {
		return this.myServer;
	}

	public int version() {
		return this.version;
	}

	public boolean inParty() {
		return !this.roles.isEmpty();
	}

	public Map<String, Role> roles() {
		return new LinkedHashMap<>(this.roles);
	}

	public Role myRole(Minecraft client) {
		return this.roles.get(this.me(client));
	}

	public boolean isLeader(Minecraft client) {
		return this.myRole(client) == Role.LEADER;
	}

	/** Zapraszać może leader i inviter; ktoś spoza party też (tworzy w ten sposób własne party jako leader). */
	public boolean canInvite(Minecraft client) {
		Role role = this.myRole(client);
		return role == null || role != Role.MEMBER;
	}

	public boolean coordsEnabled() {
		return this.coords;
	}

	public Vote vote() {
		return this.vote;
	}

	public Position positionOf(String name) {
		return this.positions.get(name);
	}

	public Map<String, Long> pendingInvites() {
		long now = System.currentTimeMillis();
		this.invites.values().removeIf(time -> now - time > INVITE_VALID_MS);
		return new HashMap<>(this.invites);
	}

	/** Pozostałe osoby z party (bez ciebie). */
	public Set<String> others(Minecraft client) {
		// Bez ciebie i bez dubli, bez względu na wielkość liter w nickach (inaczej jedna osoba dostawałaby tę samą wiadomość dwa razy).
		java.util.Map<String, String> unique = new java.util.LinkedHashMap<>();
		for (String name : this.roles.keySet()) {
			unique.putIfAbsent(name.toLowerCase(java.util.Locale.ROOT), name);
		}

		unique.remove(this.me(client).toLowerCase(java.util.Locale.ROOT));
		// Kto wyszedł z serwera, nie dostaje wiadomości i nie blokuje głosowania.
		unique.keySet().removeAll(this.offline);
		return new LinkedHashSet<>(unique.values());
	}

	/** Czy członek party jest na serwerze (dla ekranu party; nieznany = tak). */
	public boolean isOnline(String name) {
		return !this.offline.contains(name.toLowerCase(java.util.Locale.ROOT));
	}

	private String me(Minecraft client) {
		return client.player == null ? "" : client.player.getName().getString();
	}

	private String leader() {
		return this.roles.entrySet().stream().filter(e -> e.getValue() == Role.LEADER).map(Map.Entry::getKey).findFirst().orElse(null);
	}

	// ---------- akcje ----------

	public void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		//? if <26.1.2 {
		var name = ClientCommandManager.argument("name", StringArgumentType.word())
		//?} else {
		/*var name = ClientCommands.argument("name", StringArgumentType.word())
		*///?}
			.suggests((context, builder) -> {
				//? if <26.4 {
				context.getSource().getOnlinePlayerNames().forEach(builder::suggest);
				//?} else {
				/*context.getSource().onlinePlayerNames().forEach(builder::suggest);
				*///?}
				return builder.buildFuture();
			});
		//? if <26.1.2 {
		dispatcher.register(ClientCommandManager.literal("mparty")
			.then(ClientCommandManager.literal("invite").then(name.executes(c -> this.invite(StringArgumentType.getString(c, "name")) ? 1 : 0)))
			.then(ClientCommandManager.literal("accept").executes(c -> this.accept(null) ? 1 : 0)
				.then(ClientCommandManager.argument("from", StringArgumentType.word()).executes(c -> this.accept(StringArgumentType.getString(c, "from")) ? 1 : 0)))
			.then(ClientCommandManager.literal("kick").then(ClientCommandManager.argument("who", StringArgumentType.word()).executes(c -> this.kick(StringArgumentType.getString(c, "who")) ? 1 : 0)))
			.then(ClientCommandManager.literal("leave").executes(c -> this.leave() ? 1 : 0))
			.then(ClientCommandManager.literal("list").executes(c -> this.list()))
			.then(ClientCommandManager.literal("menu").executes(c -> {
		//?} else {
		/*dispatcher.register(ClientCommands.literal("mparty")
			.then(ClientCommands.literal("invite").then(name.executes(c -> this.invite(StringArgumentType.getString(c, "name")) ? 1 : 0)))
			.then(ClientCommands.literal("accept").executes(c -> this.accept(null) ? 1 : 0)
				.then(ClientCommands.argument("from", StringArgumentType.word()).executes(c -> this.accept(StringArgumentType.getString(c, "from")) ? 1 : 0)))
			.then(ClientCommands.literal("kick").then(ClientCommands.argument("who", StringArgumentType.word()).executes(c -> this.kick(StringArgumentType.getString(c, "who")) ? 1 : 0)))
			.then(ClientCommands.literal("leave").executes(c -> this.leave() ? 1 : 0))
			.then(ClientCommands.literal("list").executes(c -> this.list()))
			.then(ClientCommands.literal("menu").executes(c -> {
		*///?}
				// Czat po komendzie zamyka swój ekran, więc menu otwieramy dopiero w następnym kroku pętli klienta.
				Minecraft client = Minecraft.getInstance();
				//? if <26.1.2 {
				client.schedule(() -> client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_party")));
				//?}
				//? if >=26.2 {
				/*client.execute(() -> client.gui.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_party")));
				*///?}
				//? if =26.1.2 {
				/*client.execute(() -> client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_party")));
				*///?}
				return 1;
			})));
	}

	public boolean invite(String target) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || target.equalsIgnoreCase(this.me(client)) || !this.canInvite(client)) {
			if (this.on() && client.player != null && !this.canInvite(client)) {
				this.say(Lang.t("Zapraszać może tylko leader i inviter."));
			}

			return false;
		}

		FriendsClient.Entry friend = this.friends.onlineFriend(target);
		if (friend != null) {
			// Znajomy online: zaproszenie idzie przez serwer (działa na innym serwerze i bez wiadomości prywatnych), z tokenem mojego pokoju.
			this.ensureRoom();
			if (this.friends.partyInvite(friend.uuid(), this.room, "inv " + PROTOCOL + " " + MOD_VERSION + " ~" + this.me(client))) {
				this.invitedByMe.add(target);
				pl.kerf.project.ModLog.log("party", "invite via server " + target);
				this.say(Lang.t("Wysłano zaproszenie do party: ") + target);
				return true;
			}
		}

		this.say(target + Lang.t(": do party zaprosisz tylko znajomego, który jest teraz online. Dodaj go w zakładce Znajomi."));
		return false;
	}

	// ---------- asking to join ----------

	/** Asks a friend to let me into their party. A member passes the question on to the leader, who answers it. */
	public boolean askToJoin(String target) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || this.inParty() || this.waitsFor(target)) {
			return false;
		}

		if (!this.sendToFriend(target, NO_ROOM, "ask " + PROTOCOL)) {
			this.say(target + Lang.t(": zapytać możesz tylko znajomego, który jest teraz online."));
			return false;
		}

		this.asked.put(target.toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis());
		this.say(Lang.t("Wysłano prośbę o dołączenie do party: ") + target);
		this.version++;
		return true;
	}

	/** Whether I asked this friend and still wait for the answer. */
	public boolean waitsFor(String name) {
		return this.asked.containsKey(name.toLowerCase(java.util.Locale.ROOT));
	}

	private boolean sendToFriend(String name, String room, String text) {
		FriendsClient.Entry friend = this.friends.onlineFriend(name);
		return friend != null && this.friends.partyInvite(friend.uuid(), room, text);
	}

	/** A friend asks to join my party. */
	private void askedBy(Minecraft client, String name) {
		if (this.roles.keySet().stream().anyMatch(known -> known.equalsIgnoreCase(name))) {
			return;
		}

		String leader = this.leader();
		if (leader == null) {
			this.sendToFriend(name, NO_ROOM, "no none");
		} else if (this.isLeader(client)) {
			this.addRequest(client, name, null);
		} else if (!this.viaRelay(leader)) {
			this.sendToFriend(name, NO_ROOM, "no away");
		} else {
			this.forwarded.add(name.toLowerCase(java.util.Locale.ROOT));
			this.to(leader, "ask " + name);
			this.say(name + Lang.t(" chce dołączyć do party. Pytanie poszło do lidera: ") + leader);
		}
	}

	private void addRequest(Minecraft client, String name, String via) {
		if (this.requests.size() >= 5 || this.requests.stream().anyMatch(r -> r.name().equalsIgnoreCase(name))
			|| this.roles.keySet().stream().anyMatch(known -> known.equalsIgnoreCase(name))) {
			return;
		}

		this.requests.add(new Request(name, via, System.currentTimeMillis() + VOTE_MS));
		this.startVoteSound(client);
		this.say(name + Lang.t(" chce dołączyć do party. Y = przyjmij, N = odrzuć (albo menu party)."));
		this.version++;
	}

	/** Questions that wait for my answer, the oldest first; only the leader has them. */
	public List<Request> requests() {
		long now = System.currentTimeMillis();
		if (this.requests.removeIf(r -> now > r.expires())) {
			this.version++;
		}

		return this.isLeader(Minecraft.getInstance()) ? List.copyOf(this.requests) : List.of();
	}

	public boolean answerRequest(String name, boolean yes) {
		Request request = this.requests().stream().filter(r -> r.name().equalsIgnoreCase(name)).findFirst().orElse(null);
		if (request == null) {
			return false;
		}

		this.requests.remove(request);
		this.requestAnswer = yes;
		this.version++;
		if (request.via() != null) {
			if (yes) {
				this.approved.add(name.toLowerCase(java.util.Locale.ROOT));
			}

			this.to(request.via(), (yes ? "askok " : "askno ") + request.name());
		} else if (yes) {
			this.invite(request.name());
		} else {
			this.sendToFriend(request.name(), NO_ROOM, "no ref");
		}

		return true;
	}

	/** The leader answered a question I passed on: my friend gets the invite or the refusal. */
	private void passAnswer(String name, boolean yes) {
		if (!this.forwarded.remove(name.toLowerCase(java.util.Locale.ROOT))) {
			return;
		}

		if (!yes || this.room == null) {
			this.sendToFriend(name, NO_ROOM, "no ref");
		} else if (this.sendToFriend(name, this.room, "inv " + PROTOCOL + " " + MOD_VERSION + " ~" + this.meName())) {
			this.invitedByMe.add(name);
		}
	}

	private void refused(String name, String why) {
		if (this.asked.remove(name.toLowerCase(java.util.Locale.ROOT)) != null) {
			this.say(name + Lang.t(why.equals("none") ? " nie jest teraz w party." : why.equals("away") ? ": lider party jest teraz niedostępny." : ": lider nie zgodził się na dołączenie."));
			this.version++;
		}
	}

	/** Nobody answered: an older version of the mod does not know the question. */
	private void forgetAsked() {
		long now = System.currentTimeMillis();
		for (String name : List.copyOf(this.asked.keySet())) {
			if (now - this.asked.get(name) > VOTE_MS + 5000L) {
				this.asked.remove(name);
				this.say(name + Lang.t(": brak odpowiedzi na prośbę o dołączenie. Wszyscy potrzebują najnowszego Kerf Client."));
				this.version++;
			}
		}
	}

	public boolean accept(String from) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client)) {
			return false;
		}

		Map<String, Long> open = this.pendingInvites();
		String inviter = from != null ? from : open.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
		if (inviter == null || !open.containsKey(inviter)) {
			this.say(Lang.t("Nie masz oczekującego zaproszenia do party."));
			return false;
		}

		if (this.inParty()) {
			this.leave();
		}

		this.invites.remove(inviter);
		this.pendingJoin.add(inviter);
		String inviterRoom = this.inviteRooms.remove(inviter);
		if (inviterRoom != null) {
			// Zaproszenie przyszło przez serwer: wchodzimy do pokoju zapraszającego i odpowiadamy tam (czat mógłby nie dojść).
			this.room = inviterRoom;
		}

		this.to(inviter, "acc");
		this.acceptSentAt = System.currentTimeMillis();
		this.acceptTries = 1;
		pl.kerf.project.ModLog.log("party", "accept invite from " + inviter);
		this.version++;
		return true;
	}

	/** Odrzuca zaproszenie (od podanej osoby albo najnowsze) bez odpowiedzi do zapraszającego. */
	public boolean decline(String from) {
		Map<String, Long> open = this.pendingInvites();
		String inviter = from != null ? from : open.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
		if (inviter == null || !open.containsKey(inviter)) {
			return false;
		}

		this.invites.remove(inviter);
		this.inviteRooms.remove(inviter);
		this.say(Lang.t("Odrzucono zaproszenie do party od ") + inviter);
		this.version++;
		return true;
	}

	public boolean leave() {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || !this.inParty()) {
			return false;
		}

		String me = this.me(client);
		if (this.isLeader(client)) {
			// Leader odchodzi: pierwszy inviter (albo pierwszy członek) przejmuje party.
			List<String> rest = new ArrayList<>(this.roles.keySet());
			rest.remove(me);
			String successor = rest.stream().filter(n -> this.roles.get(n) == Role.INVITER).findFirst().orElse(rest.isEmpty() ? null : rest.get(0));
			if (successor != null) {
				this.roles.remove(me);
				this.roles.put(successor, Role.LEADER);
				this.broadcastState(me);
			}
		} else {
			this.to(this.leader(), "lea");
		}

		// Relay ogłasza wyjście całemu pokojowi: reszta nie zostaje z nieaktualną listą, nawet gdy wiadomość "lea" nie dojdzie.
		this.relay.sendLeave();
		this.clear();
		this.say(Lang.t("Opuszczono party."));
		return true;
	}

	public boolean kick(String who) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || !this.isLeader(client) || !this.roles.containsKey(who) || who.equals(this.me(client))) {
			return false;
		}

		this.to(who, "kick");
		// Nowy token pokoju dla reszty: wyrzucony nie zna już dostępu do relaya.
		this.room = null;
		this.roles.remove(who);
		this.positions.remove(who);
		this.previousPositions.remove(who);
		this.shownPositions.remove(who);
		this.broadcastState(null);
		this.say(who + Lang.t(" został wyrzucony z party."));
		return true;
	}

	/** Leader nadaje albo zabiera rangę Inviter (klik w głowę gracza w menu party). */
	public boolean toggleInviter(String who) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || !this.isLeader(client) || !this.roles.containsKey(who) || this.roles.get(who) == Role.LEADER) {
			return false;
		}

		this.roles.put(who, this.roles.get(who) == Role.INVITER ? Role.MEMBER : Role.INVITER);
		this.broadcastState(null);
		return true;
	}

	/** Leader: włączenie koordynat wymaga głosowania wszystkich, wyłączenie działa od razu. */
	public boolean setCoords(boolean enable) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || !this.isLeader(client)) {
			return false;
		}

		if (!enable) {
			this.coords = false;
			this.positions.clear();
			this.previousPositions.clear();
			this.shownPositions.clear();
			this.broadcastState(null);
			return true;
		}

		if (this.vote != null) {
			return false;
		}

		Set<String> others = this.others(client);
		if (others.isEmpty()) {
			this.coords = true;
			this.version++;
			return true;
		}

		this.startVote(client, others, "coords");
		this.say(Lang.t("Rozpoczęto głosowanie: koordynaty w party."));
		return true;
	}

	private void startVote(Minecraft client, Set<String> others, String kind) {
		this.vote = new Vote(++this.voteCounter, this.me(client), System.currentTimeMillis() + VOTE_MS, kind);
		this.vote.myAnswer = true;
		for (String name : others) {
			this.to(name, "vote " + this.vote.id + " " + kind);
		}

		this.version++;
	}

	/**
	 * Leader: stałe party włącza głosowanie (wszyscy muszą się zgodzić), wyłączenie działa od razu i party znów jest tymczasowe.
	 * Stałe party zapisuje się u każdego członka i nie znika, nawet gdy wszyscy wyjdą z gry.
	 */
	public boolean setPermanent(boolean enable) {
		Minecraft client = Minecraft.getInstance();
		if (!this.ready(client) || !this.isLeader(client)) {
			return false;
		}

		if (!enable) {
			this.permanent = false;
			this.broadcastState(null);
			this.say(Lang.t("Party jest znowu tymczasowe."));
			return true;
		}

		if (this.vote != null) {
			return false;
		}

		Set<String> others = this.others(client);
		if (others.isEmpty()) {
			this.permanent = true;
			this.broadcastState(null);
			return true;
		}

		this.startVote(client, others, "perm");
		this.say(Lang.t("Rozpoczęto głosowanie: stałe party."));
		return true;
	}

	/** Twoja odpowiedź w trwającym głosowaniu. */
	public boolean answer(boolean yes) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || this.vote == null || this.vote.myAnswer != null || this.vote.proposer.equals(this.me(client))) {
			return false;
		}

		this.vote.myAnswer = yes;
		this.to(this.vote.proposer, "ans " + this.vote.id + " " + (yes ? "y" : "n"));
		this.version++;
		return true;
	}

	private int list() {
		Minecraft client = Minecraft.getInstance();
		if (!this.inParty()) {
			this.say(Lang.t("Nie jesteś w party."));
			return 1;
		}

		StringBuilder out = new StringBuilder(Lang.t("Party: "));
		this.roles.forEach((name, role) -> out.append(name).append(" (").append(role.label).append(") "));
		this.say(out.toString().strip());
		return 1;
	}

	/** Czy poprzednie party miało włączone koordynaty (nowe party założone zaraz potem z tymi samymi osobami je dziedziczy). */
	private java.util.Set<String> lastCoordsMembers = java.util.Set.of();
	private long lastCoordsAt;

	private void clear() {
		if (this.coords) {
			this.lastCoordsMembers = this.roles.keySet().stream().map(n -> n.toLowerCase(java.util.Locale.ROOT)).collect(java.util.stream.Collectors.toSet());
			this.lastCoordsAt = System.currentTimeMillis();
		}

		this.permanent = false;
		this.room = null;
		this.notes.clear();
		this.shots.clear();
		this.servers.clear();
		this.heard.clear();
		this.roles.clear();
		this.positions.clear();
		this.previousPositions.clear();
		this.shownPositions.clear();
		this.coords = false;
		this.vote = null;
		this.requests.clear();
		this.approved.clear();
		this.forwarded.clear();
		this.asked.clear();
		this.invitedByMe.clear();
		this.pendingJoin.clear();
		this.seenOnline.clear();
		this.missing.clear();
		this.offline.clear();
		this.rejoinNames.clear();
		this.version++;
	}

	/** Rozłączenie z serwerem: party znika lokalnie, ale zapamiętujemy członków, żeby po powrocie do nich dołączyć. */
	private void resetAll() {
		this.relay.sendAway();
		this.relay.close();
		if (this.permanent && this.inParty()) {
			// Stałe party zostaje: po powrocie wszyscy są najpierw offline, a powitanie po wejściu odnowi kontakt.
			for (String name : this.roles.keySet()) {
				this.offline.add(name.toLowerCase(java.util.Locale.ROOT));
			}

			this.seenOnline.clear();
			this.missing.clear();
			this.servers.clear();
			this.heard.clear();
			this.vote = null;
			this.invites.clear();
			this.outbox.clear();
			this.helloDelay = 0;
			this.sentServer = null;
			this.lastLevel = null;
			return;
		}

		// Wołane co tick, dopóki nie ma świata, więc zapamiętane nazwy przenosimy przez clear().
		Set<String> keep = new LinkedHashSet<>(this.rejoinNames);
		if (this.inParty()) {
			this.rejoinRoom = this.room;
			keep.addAll(this.roles.keySet());
			this.rejoinAt = System.currentTimeMillis();
		}

		this.clear();
		this.invites.clear();
		this.outbox.clear();
		this.rejoinDelay = 0;
		this.rejoinNames.addAll(keep);
	}

	// ---------- wysyłanie ----------

	private void to(String name, String payload) {
		if (name != null) {
			// Na końcu stoi nick nadawcy ("~Nick"): odbiorca po nim rozpozna echo własnej wiadomości, które serwer odsyła klikającemu,
			// i nie przypisze go odbiorcy. Starsze wersje moda ignorują to dodatkowe pole.
			Minecraft client = Minecraft.getInstance();
			this.outbox.add(new Outgoing(name, TOKEN + payload + (client.player == null ? "" : " ~" + this.me(client)), System.currentTimeMillis()));
		}
	}

	/** Wiadomość do wszystkich innych członków party (np. marker). */
	public void broadcast(String payload) {
		Minecraft client = Minecraft.getInstance();
		if (!this.on() || client.player == null) {
			return;
		}

		for (String name : this.others(client)) {
			this.to(name, payload);
		}
	}

	/** Do wszystkich członków party oprócz ciebie, także tych uznanych za offline (powitanie po powrocie, stałe party). */
	void toAll(String payload) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) {
			return;
		}

		for (String name : this.roles.keySet()) {
			if (!name.equalsIgnoreCase(this.me(client))) {
				this.to(name, payload);
			}
		}
	}

	/**
	 * Notatki, screeny i waypointy: do wszystkich członków, także uznanych za offline. Wiadomość prywatna przechodzi przez całą sieć
	 * (inne lobby), a kto naprawdę wyszedł, dostanie zaległości przy powrocie (notes.syncTo).
	 */
	void toOthers(String payload) {
		this.toAll(payload);
	}

	void sendTo(String name, String payload) {
		this.to(name, payload);
	}

	/** Leader wysyła pełny opis party wszystkim członkom (i ewentualnie osobie, która właśnie odeszła, żeby też się zaktualizowała). */
	private void broadcastState(String extraRecipient) {
		Minecraft client = Minecraft.getInstance();
		for (String name : this.others(client)) {
			this.to(name, this.stateText());
		}

		this.version++;
	}

	private String stateText() {
		StringBuilder state = new StringBuilder("state ").append(this.coords ? "1" : "0");
		this.roles.forEach((name, role) -> state.append(' ').append(name).append(':').append(role.code));
		// Starsze wersje pomijają ten wpis (to nie jest poprawny nick), nowsze czytają z niego stałe party.
		if (this.permanent) {
			state.append(" +perm:1");
		}

		if (this.room == null && this.isLeader(Minecraft.getInstance())) {
			this.ensureRoom();
		}

		if (this.room != null) {
			state.append(" +room:").append(this.room);
		}

		return state.toString();
	}

	/** Komunikat moda w czacie (dla notatek i screenów). */
	public void inform(String message) {
		this.say(message);
	}

	private void say(String message) {
		//? if <26.1.2 {
		Minecraft.getInstance().gui.getChat().addMessage(Component.literal("[Kerf Client] ").withStyle(net.minecraft.ChatFormatting.AQUA).append(Component.literal(message)));
		//?}
		//? if >=26.2 {
		/*Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("[Kerf Client] ").withStyle(net.minecraft.ChatFormatting.AQUA).append(Component.literal(message)));
		*///?}
		//? if =26.1.2 {
		/*Minecraft.getInstance().gui.getChat().addClientSystemMessage(Component.literal("[Kerf Client] ").withStyle(net.minecraft.ChatFormatting.AQUA).append(Component.literal(message)));
		*///?}
	}

	private boolean ready(Minecraft client) {
		if (!this.on()) {
			this.say(Lang.t("Włącz moduł Party w menu moda."));
			return false;
		}

		return client.player != null && client.level != null;
	}

	// ---------- odbiór ----------

	/**
	 * Obsługa wiadomości z czatu. Zwraca true, gdy wiadomość należy do moda i ma zniknąć z czatu
	 * (dotyczy też naszego własnego echa "You whisper to ...").
	 */
	public boolean receive(Minecraft client, String text, String sender) {
		// Odpowiedź Hypixela na nasze /locraw: tylko gdy właśnie o nią prosiliśmy, i znika z czatu.
		if (sender == null && text.startsWith("{\"server\"") && System.currentTimeMillis() - this.locrawAt < 6000L) {
			this.locrawAt = 0L;
			this.setServer(hypixelLabel(text));
			return true;
		}

		int at = text.indexOf(TOKEN);
		if (at < 0) {
			return false;
		}

		if (client.player == null) {
			return true;
		}

		// Błąd komendy z serwera ("Unknown or incomplete command ... <--[HERE]"): zawiera naszą wiadomość, ale to nie zaproszenie od nikogo.
		if (text.contains("<--[HERE]")) {
			return true;
		}

		String from = sender != null ? sender : this.guessSender(client, text.substring(0, at));
		String me = this.me(client);
		// Serwery z własnym formatem wiadomości prywatnych (np. "kozlie napisał do Ciebie:") nie dają nadawcy w sposób, który znamy:
		// bierzemy go z pola "~Nick" na końcu wiadomości moda.
		if (from == null) {
			from = originOf(text.substring(at + TOKEN.length()));
		}

		if (from == null || from.equalsIgnoreCase(me)) {
			return true;
		}

		// Nadawcę sprowadzamy do pisowni z listy party, żeby marker i role zawsze miały jeden, ten sam nick autora.
		for (String known : this.roles.keySet()) {
			if (known.equalsIgnoreCase(from)) {
				from = known;
				break;
			}
		}

		String[] raw = text.substring(at + TOKEN.length()).strip().split("\\s+");
		String[] p = raw;
		String origin = null;
		for (int i = raw.length - 1; i >= 1; i--) {
			if (raw[i].startsWith("~") && this.validName(raw[i].substring(1))) {
				origin = raw[i].substring(1);
				p = java.util.Arrays.copyOf(raw, i);
				break;
			}
		}

		pl.kerf.project.ModLog.log("recv", "from=" + from + " sender=" + sender + " origin=" + origin + " raw=" + text);
		if (this.debug.on()) {
			pl.kerf.project.AioPvp.LOGGER.info("[party] raw='{}' sender='{}' resolved='{}' origin='{}'", text, sender, from, origin);
		}

		if (origin != null) {
			// To nasza własna wiadomość odesłana przez serwer (echo "You whisper to ..."): nic z niej nie robimy.
			if (origin.equalsIgnoreCase(me)) {
				return true;
			}

			// Serwer podał nadawcę (wiadomość czatu): jeśli deklaracja z wiadomości jest inna, to pomyłka albo podszywanie się.
			// Bez nadawcy od serwera (wiadomość systemowa) nick ze środka wiadomości jest pewniejszy niż zgadywanie z tekstu.
			if (sender != null && !origin.equalsIgnoreCase(from)) {
				return true;
			}

			if (sender == null) {
				from = origin;
				for (String known : this.roles.keySet()) {
					if (known.equalsIgnoreCase(from)) {
						from = known;
						break;
					}
				}
			}
		}

		if (!this.on()) {
			return true;
		}

		// Ta sama wiadomość od tego samego nadawcy w ciągu chwili (np. doszła czatem i jako wiadomość systemowa) liczy się raz.
		long receivedAt = System.currentTimeMillis();
		String dedupKey = from + "|" + text.substring(at);
		Long previous = this.recentMessages.put(dedupKey, receivedAt);
		this.recentMessages.values().removeIf(time -> receivedAt - time > 2000L);
		if (previous != null && receivedAt - previous < 700L) {
			return true;
		}

		Role fromRole = this.roles.get(from);
		if (fromRole != null) {
			// Każda wiadomość od członka to znak, że jest w sieci (np. w innym lobby), nawet jeśli nie ma go na liście graczy.
			String key = from.toLowerCase(java.util.Locale.ROOT);
			this.heard.put(key, System.currentTimeMillis());
			if (this.offline.remove(key)) {
				this.offlineSince.remove(key);
				this.notes.syncTo(from);
				this.version++;
			}
		}

		switch (p[0]) {
			case "inv" -> {
				// Zaproszenia do party tylko od znajomych: od obcych znikają.
				// Zaproszenie przez serwer (inviteRooms) przychodzi zawsze od znajomego, bo serwer przepuszcza je tylko między znajomymi.
				if (!this.inviteRooms.containsKey(from) && !this.friends.isFriend(from)) {
					pl.kerf.project.ModLog.log("party", "ignored invite from non-friend " + from);
					break;
				}

				this.invites.put(from, System.currentTimeMillis());
				if (this.asked.remove(from.toLowerCase(java.util.Locale.ROOT)) != null && !this.inParty()) {
					// I asked for it, so there is nothing to confirm.
					this.accept(from);
					break;
				}

				this.say(from + Lang.t(" zaprasza cię do party. Y = dołącz, N = odrzuć (albo menu party)."));
				pl.kerf.project.gui.Notifications.push(from, "Zaprasza cię do party (Y = dołącz, N = odrzuć)", pl.kerf.libs.theme.Theme.SUCCESS);
				this.version++;
			}
			case "acc" -> {
				if (fromRole != null && this.isLeader(client)) {
					// Powtórzone "acc" (poprzedni opis party nie doszedł): wysyłamy go jeszcze raz.
					pl.kerf.project.ModLog.log("party", "repeated acc from " + from + ", resending state");
					this.to(from, this.stateText());
					break;
				}

				final String accFrom = from;
				if (this.invitedByMe.removeIf(name -> name.equalsIgnoreCase(accFrom)) || this.accIgnored(accFrom)) {
					if (!this.inParty()) {
						// Pierwsza osoba, która przyjęła zaproszenie, zakłada party: zapraszający zostaje leaderem.
						this.roles.put(me, Role.LEADER);
						// Nowe party po rozwiązaniu poprzedniego z włączonymi koordynatami: nie każemy głosować od nowa.
						// Tylko dla osób z poprzedniego party i tylko przez 10 minut: obcy nie dostaje pozycji bez głosowania.
						this.coords = System.currentTimeMillis() - this.lastCoordsAt < 600_000L && this.lastCoordsMembers.contains(from.toLowerCase(java.util.Locale.ROOT));
						this.lastCoordsMembers = java.util.Set.of();
					}

					if (this.isLeader(client)) {
						this.addMember(from);
					} else if (this.leader() != null) {
						this.to(this.leader(), "req " + from);
					}
				}
			}
			case "req" -> {
				if (this.isLeader(client) && p.length > 1
					&& (fromRole == Role.INVITER || fromRole == Role.LEADER || fromRole != null && this.approved.contains(p[1].toLowerCase(java.util.Locale.ROOT)))) {
					this.approved.remove(p[1].toLowerCase(java.util.Locale.ROOT));
					this.addMember(p[1]);
				}
			}
			case "ask" -> {
				if (this.isLeader(client) && fromRole != null && p.length > 1 && this.validName(p[1])) {
					this.addRequest(client, p[1], from);
				}
			}
			case "askok", "askno" -> {
				if (fromRole == Role.LEADER && p.length > 1) {
					this.passAnswer(p[1], p[0].equals("askok"));
				}
			}
			case "state" -> this.applyState(client, from, p);
			case "rj" -> {
				// Członek party wrócił na serwer i nic nie pamięta: leader (albo, gdy to on wrócił, każdy z nas) odsyła mu opis party.
				if (fromRole != null && (this.isLeader(client) || from.equals(this.leader()))) {
					this.offline.remove(from.toLowerCase(java.util.Locale.ROOT));
					this.to(from, this.stateText());
					if (this.isLeader(client)) {
						this.notes.sendAll(from);
						this.shots.sendAll(from);
					}
				}

				if (fromRole != null) {
					this.to(from, "srv " + encode(this.myServer.isEmpty() ? "-" : this.myServer));
				}
			}
			case "kick" -> {
				if (fromRole == Role.LEADER) {
					this.clear();
					this.say(Lang.t("Wyrzucono cię z party."));
				}
			}
			case "lea" -> {
				if (this.isLeader(client) && fromRole != null) {
					this.room = null;
					this.roles.remove(from);
					this.positions.remove(from);
					this.previousPositions.remove(from);
					this.shownPositions.remove(from);
					this.broadcastState(null);
					this.say(from + Lang.t(" opuścił party."));
				}
			}
			case "vote" -> {
				if (fromRole == Role.LEADER && p.length > 2 && (p[2].equals("coords") || p[2].equals("perm"))) {
					try {
						this.vote = new Vote(Integer.parseInt(p[1]), from, System.currentTimeMillis() + VOTE_MS, p[2]);
						this.startVoteSound(client);
						this.say(Lang.t(p[2].equals("perm")
							? "Leader chce zrobić stałe party (nie zniknie, gdy wszyscy wyjdą). Y = tak, N = nie (albo menu party)."
							: "Leader chce włączyć koordynaty w party. Y = tak, N = nie (albo menu party)."));
						this.version++;
					} catch (NumberFormatException ignored) {
						// Zepsuty numer głosowania: pomijamy.
					}
				}
			}
			case "ans" -> {
				if (this.vote != null && this.isLeader(client) && fromRole != null && p.length > 2 && p[1].equals(String.valueOf(this.vote.id))) {
					this.vote.answers.put(from, p[2].equals("y"));
					this.tally(client);
				}
			}
			case "end" -> {
				if (fromRole == Role.LEADER && this.vote != null) {
					this.say(this.voteResult(this.vote.permanent(), p.length > 2 && p[2].equals("ok")));
					this.vote = null;
					this.version++;
				}
			}
			case "pos" -> {
				if (fromRole != null && this.coords && p.length >= 5) {
					try {
						Position old = this.positions.get(from);
						if (old != null) {
							this.previousPositions.put(from, old);
						}

						this.positions.put(from, new Position(Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), System.currentTimeMillis(), p[4]));
						this.version++;
					} catch (NumberFormatException ignored) {
						// Zepsuta pozycja: pomijamy.
					}
				}
			}
			case "m" -> {
				if (fromRole != null) {
					Modules.MARKERS.receive(from, p);
				}
			}
			case "wp" -> {
				if (fromRole != null) {
					Modules.WAYPOINTS.receive(from, p);
				}
			}
			case "wpd" -> {
				if (fromRole != null) {
					Modules.WAYPOINTS.receiveUnshare(from, p);
				}
			}
			case "nt", "nd", "nc" -> {
				if (fromRole != null) {
					this.notes.receive(from, p);
				}
			}
			case "ss", "sd" -> {
				if (fromRole != null) {
					this.shots.receive(from, p);
				}
			}
			case "srv" -> {
				if (fromRole != null && p.length > 1) {
					try {
						String label = unprintable(decode(p[1])).strip();
						if (label.isEmpty()) {
							label = "-";
						}

						this.servers.put(from.toLowerCase(java.util.Locale.ROOT), label.equals("-") ? "" : label.length() > 48 ? label.substring(0, 48) : label);
						this.version++;
					} catch (IllegalArgumentException ignored) {
						// Zepsuta nazwa serwera: pomijamy.
					}
				}
			}
			default -> { }
		}

		return true;
	}

	/** Komendy wiadomości prywatnych, które próbujemy po kolei, gdy serwer nie zna ustawionej (np. "Unknown or incomplete command"). */
	/** Nick z pola "~Nick" w tekście wiadomości moda albo null. */
	private static String originOf(String tail) {
		String[] words = tail.strip().split("\\s+");
		for (int i = words.length - 1; i >= 1; i--) {
			if (words[i].startsWith("~") && words[i].substring(1).matches("[A-Za-z0-9_]{1,16}")) {
				return words[i].substring(1);
			}
		}

		return null;
	}

	private void addMember(String name) {
		if (this.validName(name) && this.roles.keySet().stream().noneMatch(known -> known.equalsIgnoreCase(name))) {
			this.roles.put(name, Role.MEMBER);
			this.say(name + Lang.t(" dołączył do party."));
			this.requestPositions();
			this.broadcastState(null);
			this.notes.sendAll(name);
			this.shots.sendAll(name);
		}
	}

	private boolean validName(String name) {
		return name.matches("[A-Za-z0-9_]{1,16}");
	}

	/** Opis party od leadera (albo pierwszy opis od osoby, której zaproszenie przyjęliśmy). */
	private void applyState(Minecraft client, String from, String[] p) {
		boolean fromLeader = from.equals(this.leader());
		boolean firstState = this.roles.isEmpty() && (this.pendingJoin.stream().anyMatch(name -> name.equalsIgnoreCase(from))
			// Invited by a member: the leader answers. The room came with the invite and only the party knows it.
			|| !this.pendingJoin.isEmpty() && this.room != null && java.util.Arrays.asList(p).containsAll(List.of("+room:" + this.room, from + ":L"))
			|| this.rejoinNames.stream().anyMatch(name -> name.equalsIgnoreCase(from)) && System.currentTimeMillis() - this.rejoinAt < REJOIN_MS);
		if ((!fromLeader && !firstState) || p.length < 3) {
			pl.kerf.project.ModLog.log("party", "state from " + from + " ignored (leader=" + this.leader() + ", pendingJoin=" + this.pendingJoin + ")");
			return;
		}

		Map<String, Role> parsed = new LinkedHashMap<>();
		for (int i = 2; i < p.length; i++) {
			String[] entry = p[i].split(":");
			if (entry.length == 2 && this.validName(entry[0])) {
				parsed.put(entry[0], Role.of(entry[1]));
			}
		}

		if (!parsed.containsKey(this.me(client))) {
			this.clear();
			return;
		}

		boolean joining = this.roles.isEmpty();
		this.rejoinNames.clear();
		this.roles.clear();
		this.roles.putAll(parsed);
		this.coords = p[1].equals("1");
		this.permanent = java.util.Arrays.asList(p).contains("+perm:1");
		this.room = null;
		for (String entry : p) {
			if (entry.startsWith("+room:") && entry.substring(6).matches("[0-9a-f]{32}")) {
				this.room = entry.substring(6);
			}
		}

		this.positions.keySet().retainAll(parsed.keySet());
		this.pendingJoin.clear();
		if (joining) {
			this.say(Lang.t("Dołączono do party: ") + from);
		}

		this.requestPositions();
		this.version++;
	}

	/** Skład party się zmienił: za chwilę wyślij swoją pozycję i powtórz to kilka razy, żeby nowy członek ją dostał nawet, gdy stoisz w miejscu. */
	private void requestPositions() {
	}

	/** Leader liczy głosy: jedno "nie" kończy głosowanie porażką, komplet "tak" sukcesem. */
	private void tally(Minecraft client) {
		Set<String> others = this.others(client);
		boolean anyNo = this.vote.answers.containsValue(false);
		boolean allYes = this.vote.answers.keySet().containsAll(others) && !anyNo;
		if (anyNo || allYes) {
			this.finishVote(allYes);
		}
	}

	private void finishVote(boolean ok) {
		Minecraft client = Minecraft.getInstance();
		int id = this.vote.id;
		boolean perm = this.vote.permanent();
		this.vote = null;
		if (ok) {
			if (perm) {
				this.permanent = true;
			} else {
				this.coords = true;
			}
		}

		for (String name : this.others(client)) {
			this.to(name, "end " + id + " " + (ok ? "ok" : "fail"));
		}

		this.say(this.voteResult(perm, ok));
		this.broadcastState(null);
	}

	private String voteResult(boolean perm, boolean ok) {
		if (perm) {
			return Lang.t(ok ? "Głosowanie zakończone: party jest teraz stałe." : "Głosowanie zakończone: party zostaje tymczasowe.");
		}

		return Lang.t(ok ? "Głosowanie zakończone: koordynaty włączone." : "Głosowanie zakończone: koordynaty nie zostały włączone.");
	}

	/** Nadawca z tekstu wiadomości prywatnej, gdy serwer nie podał go osobno: pierwszy gracz z listy, którego nick tam stoi. */
	private String guessSender(Minecraft client, String prefix) {
		if (client.getConnection() == null) {
			return null;
		}

		String best = null;
		int bestAt = Integer.MAX_VALUE;
		for (PlayerInfo entry : client.getConnection().getOnlinePlayers()) {
			String name = entry.getProfile().name();
			int index = prefix.indexOf(name);
			if (index >= 0 && index < bestAt) {
				best = name;
				bestAt = index;
			}
		}

		return best;
	}

	// ---------- głowy członków na ekranie ----------

	/** Jak mocno (0..1) kursor najeżdża na głowę danego członka; służy do płynnego powiększania. */
	private final Map<String, Float> headHover = new HashMap<>();

	/** Poprzednia pozycja z koordynat party (do wyliczenia prędkości) i pozycja, w której głowa jest teraz rysowana. */
	private final Map<String, Position> previousPositions = new HashMap<>();
	private final Map<String, double[]> shownPositions = new HashMap<>();

	/**
	 * Pozycja głowy dalekiego członka: z dwóch ostatnich wiadomości liczymy prędkość i przesuwamy głowę dalej (najwyżej o 1,5 odstępu
	 * między wiadomościami), a rysowana pozycja płynnie dochodzi do wyliczonej, zamiast przeskakiwać przy każdej nowej wiadomości.
	 */
	private Vec3 smoothedPosition(String name, Position last) {
		double x = last.x();
		double y = last.y();
		double z = last.z();
		Position prev = this.previousPositions.get(name);
		if (prev != null && prev.dim().equals(last.dim())) {
			double dt = (last.time() - prev.time()) / 1000.0;
			if (dt > 0.2 && dt < 60.0) {
				double vx = (last.x() - prev.x()) / dt;
				double vy = (last.y() - prev.y()) / dt;
				double vz = (last.z() - prev.z()) / dt;
				double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
				if (speed > 40.0) {
					vx *= 40.0 / speed;
					vy *= 40.0 / speed;
					vz *= 40.0 / speed;
				}

				double ahead = Math.min((System.currentTimeMillis() - last.time()) / 1000.0, dt * 1.5);
				x += vx * ahead;
				y += vy * ahead;
				z += vz * ahead;
			}
		}

		double[] shown = this.shownPositions.get(name);
		if (shown == null || (shown[0] - x) * (shown[0] - x) + (shown[2] - z) * (shown[2] - z) > 128.0 * 128.0) {
			shown = new double[] {x, y, z, System.currentTimeMillis()};
			this.shownPositions.put(name, shown);
		} else {
			long now = System.currentTimeMillis();
			double k = 1.0 - Math.exp((shown[3] - now) / 150.0);
			shown[0] += (x - shown[0]) * k;
			shown[1] += (y - shown[1]) * k;
			shown[2] += (z - shown[2]) * k;
			shown[3] = now;
		}

		return new Vec3(shown[0], shown[1] + 2.3, shown[2]);
	}

	/** The look of the heads out of the settings from before the editor. */
	private pl.kerf.project.render.MarkerLook defaultLook() {
		var look = pl.kerf.project.render.MarkerLook.create(pl.kerf.project.render.MarkerLook.Kind.HEAD, "", "Default");
		var name = look.layer("name");
		var distance = look.layer("distance");
		look.headSize(this.headSize.f());
		name.show = this.headName.get();
		distance.show = this.headDistance.get();
		if (this.swapLabels.on()) {
			name.y = -name.y;
			distance.y = -distance.y;
		}

		return look;
	}

	/**
	 * Głowy członków party rysowane w miejscu, w którym są w świecie (jak waypointy): zawsze tej samej wielkości, niezależnie od odległości.
	 * Pod głową stoi odległość, po najechaniu głowa lekko rośnie i pojawia się nick. Bliżej niż "Głowa znika bliżej niż" głowa zanika.
	 * Pozycja pochodzi z postaci, gdy jest załadowana, a dalej z koordynat party (wymagają włączenia koordynat przez głosowanie).
	 */
	public void renderHeads(GuiGraphics context, Minecraft client) {
		if (!this.on() || !this.memberHeads.on() || !this.inParty() || client.player == null || client.level == null) {
			return;
		}

		String dim = client.level.dimension().identifier().getPath();
		float tickProgress = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float fade = this.headFade.f();
		Font font = client.font;
		for (String name : this.others(client)) {
			Vec3 pos = null;
			for (net.minecraft.world.entity.player.Player player : client.level.players()) {
				if (player.getName().getString().equalsIgnoreCase(name)) {
					pos = player.getPosition(tickProgress).add(0.0, player.getBbHeight() + 0.5, 0.0);
					break;
				}
			}

			if (pos != null) {
				this.shownPositions.remove(name);
			} else {
				// Inny serwer w sieci (np. inne lobby): jego koordynaty nie dotyczą twojego świata.
				if (this.isElsewhere(name)) {
					continue;
				}

				Position shared = this.positions.get(name);
				if (!this.coords || shared == null || !shared.dim().equals(dim)) {
					continue;
				}

				pos = this.smoothedPosition(name, shared);
			}

			double[] at = Markers.project(context, client, pos);
			if (at == null) {
				continue;
			}

			// Daleko w pełni widoczna, od 1,5 x "znika bliżej niż" zanika, a w tej odległości i bliżej znika całkiem.
			float alpha = fade <= 0.0F ? 1.0F : (float) Math.max(0.0, Math.min(1.0, (at[2] - fade) / (fade * 0.5)));
			if (alpha < 0.04F) {
				continue;
			}

			double aimX = at[0] - context.guiWidth() / 2.0;
			double aimY = at[1] - context.guiHeight() / 2.0;
			var look = this.looks.all().get(0);
			float half = look.layer("icon").height() / 2.0F;
			float target = pl.kerf.project.render.MarkerLook.aimed("head:" + name, aimX, aimY, half) ? 1.0F : 0.0F;
			float hover = this.headHover.getOrDefault(name, 0.0F);
			hover += (target - hover) * 0.3F;
			this.headHover.put(name, hover);
			PlayerInfo entry = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(name);
			var skin = entry != null ? pl.kerf.project.gui.SkinFaces.skin(entry) : net.minecraft.client.resources.DefaultPlayerSkin.get(net.minecraft.core.UUIDUtil.createOfflinePlayerUUID(name));
			if (entry != null) {
				pl.kerf.project.gui.SkinFaces.remember(name, entry);
			}

			look.draw(context, font, 0xFFFFFFFF, layer -> layer.equals("name") ? name : pl.kerf.project.render.MarkerLook.distance(at[2]), (graphics, a) -> {
				int size = pl.kerf.project.render.MarkerLook.ICON;
				int tint = Math.round(a * 255.0F) << 24 | 0xFFFFFF;
				if (entry != null || !pl.kerf.project.gui.SkinFaces.draw(graphics, name, null, 0, 0, size, tint)) {
					//? if <26.1.2 {
					net.minecraft.client.gui.components.PlayerFaceRenderer.draw(graphics, skin, 0, 0, size, tint);
					//?} else {
					/*net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(graphics, skin, 0, 0, size, tint);
					*///?}
				}
			}, at[0], at[1], 1.0F + 0.15F * hover, alpha, hover, false);
		}
	}

	/** Dźwięk początku głosowania: dwa krótkie tony jak odbiór doświadczenia albo handel z villagerem. */
	private int voteSoundTicks;

	private void playVoteSound(Minecraft client, float pitch) {
		client.getSoundManager().play(pl.kerf.project.render.Compat.forUI(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, pitch, 1.0F));
	}

	private void startVoteSound(Minecraft client) {
		if (this.voteSound.on()) {
			this.playVoteSound(client, 0.9F);
			this.voteSoundTicks = 5;
		}
	}

	// ---------- co tick ----------

	/** Kolejka wiadomości, wysyłanie pozycji, wygasanie głosowania i klawisze; wołane co tick. */
	public void tick(Minecraft client) {
		// Znajomi żyją też w menu (bez świata), żeby połączenie nie wygasało; komunikaty serwera idą na czat tylko w grze.
		net.minecraft.client.multiplayer.ServerData current = client.getCurrentServer();
		this.friends.tick(client, this.relayUrl.get(), true, this.friendsServer.on(), current == null ? "" : current.ip);
		String friendNote = client.player == null ? "" : this.friends.takeNote();
		if (!friendNote.isEmpty()) {
			this.say(Lang.t(friendNote));
		}

		for (String[] msg = this.friends.pollMessage(); msg != null; msg = this.friends.pollMessage()) {
			pl.kerf.project.gui.Notifications.pushMessage(msg[0], msg[1].equals("\u0001screen") ? Lang.t("wysłał ci screena") : msg[1]);
		}

		if (client.player != null && !this.on()) {
			// Screeny od znajomych działają też bez modułu Party: tekstury rejestrujemy tu.
			this.shots.tick(client);
		}

		if (client.level == null || client.player == null) {
			// Przejście między serwerami sieci (np. lobby -> gra na Hypixelu) na chwilę nie ma świata, ale połączenie trwa: party zostaje.
			if (client.getConnection() == null) {
				this.resetAll();
			}

			return;
		}

		this.switchServer(this.perServer.on() ? serverKey(client) : "");
		this.restore(client);
		this.offline.remove(this.me(client).toLowerCase(java.util.Locale.ROOT));
		this.trackServer(client);
		this.persist();

		while (friendsKey != null && friendsKey.consumeClick()) {
			//? if <26.2 {
			if (client.screen == null) {
				client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_friends"));
			//?} else {
			/*if (client.gui.screen() == null) {
				client.gui.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_friends"));
			*///?}
			}
		}

		while (menuKey != null && menuKey.consumeClick()) {
			//? if <26.2 {
			if (this.on() && client.screen == null) {
				client.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_party"));
			//?} else {
			/*if (this.on() && client.gui.screen() == null) {
				client.gui.setScreen(pl.kerf.project.gui.KerfMenu.tool("tool_party"));
			*///?}
			}
		}

		// Klawisze głosowania działają tylko, gdy czeka na ciebie głosowanie (poza tym Y i N nic nie robią).
		boolean pending = this.on() && this.vote != null && this.vote.myAnswer == null && !this.vote.proposer.equals(this.me(client));
		// Bez głosowania te same klawisze odpowiadają na zaproszenie: Y dołącza (tylko poza party, żeby nie wyjść z niego przypadkiem), N odrzuca.
		List<Request> waiting = this.on() && !pending ? this.requests() : List.of();
		boolean invited = this.on() && !pending && !this.pendingInvites().isEmpty();
		while (yesKey != null && yesKey.consumeClick()) {
			if (pending) {
				this.answer(true);
			} else if (!waiting.isEmpty()) {
				this.answerRequest(waiting.get(0).name(), true);
			} else if (invited && !this.inParty()) {
				this.accept(null);
			}
		}

		while (noKey != null && noKey.consumeClick()) {
			if (pending) {
				this.answer(false);
			} else if (!waiting.isEmpty()) {
				this.answerRequest(waiting.get(0).name(), false);
			} else if (invited && !this.inParty()) {
				this.decline(null);
			}
		}

		if (!this.on()) {
			return;
		}

		this.presence(client);
		this.rejoin(client);
		this.hello(client);
		this.retryAccept();
		this.forgetAsked();
		this.shots.tick(client);
		if (this.voteSoundTicks > 0 && --this.voteSoundTicks == 0) {
			this.playVoteSound(client, 1.35F);
		}

		long now = System.currentTimeMillis();
		if (this.vote != null && now > this.vote.expires) {
			if (this.isLeader(client)) {
				this.finishVote(false);
			} else {
				this.vote = null;
				this.version++;
			}
		}

		this.relayTick(client, now);
		this.relayInbox(client);
		this.drainViaRelay();
	}

	private static Set<String> onlineNames(Minecraft client) {
		Set<String> online = new HashSet<>();
		if (client.getConnection() != null) {
			for (PlayerInfo entry : client.getConnection().getOnlinePlayers()) {
				online.add(entry.getProfile().name().toLowerCase(java.util.Locale.ROOT));
			}
		}

		return online;
	}

	/** Co sekundę sprawdza listę graczy serwera: kto z party z niej zniknął, jest offline (nie dostaje wiadomości i nie blokuje głosowania). */
	private void presence(Minecraft client) {
		if (!this.inParty() || ++this.presenceTimer < 20) {
			return;
		}

		this.presenceTimer = 0;
		// A full-screen server UI holds the camera and may hide everyone: the list says nothing then.
		if (client.getCameraEntity() != null && !(client.getCameraEntity() instanceof net.minecraft.world.entity.player.Player)) {
			return;
		}

		this.checkPresence(client, onlineNames(client));
	}

	/** One check, once a second; public for the test. */
	public void checkPresence(Minecraft client, Set<String> online) {
		if (online.isEmpty()) {
			return;
		}

		String me = this.me(client).toLowerCase(java.util.Locale.ROOT);
		for (String name : new ArrayList<>(this.roles.keySet())) {
			String key = name.toLowerCase(java.util.Locale.ROOT);
			if (key.equals(me)) {
				continue;
			}

			if (online.contains(key)) {
				this.seenOnline.add(key);
				this.missing.remove(key);
				if (this.offline.remove(key)) {
					this.say(name + Lang.t(" wrócił na serwer."));
					this.offlineSince.remove(key);
					if (this.permanent && this.isLeader(client)) {
						// Stałe party: ktoś wrócił, więc dostaje aktualny opis party, notatki i screeny.
						this.to(name, this.stateText());
						this.notes.sendAll(name);
						this.shots.sendAll(name);
					} else {
						// Notatki dodane albo usunięte, gdy go nie było.
						this.notes.syncTo(name);
					}

					this.version++;
				}
			} else if (System.currentTimeMillis() - this.heard.getOrDefault(key, 0L) < ELSEWHERE_MS || this.relay.hasMember(name)) {
				// Nie ma go na liście, ale niedawno coś przysłał: jest w innym miejscu sieci (inne lobby), nie offline.
				this.offline.remove(key);
				this.missing.remove(key);
			} else if (this.seenOnline.contains(key) && this.missing.merge(key, 1, Integer::sum) >= MISSING_CHECKS && this.offline.add(key)) {
				this.offlineSince.put(key, System.currentTimeMillis());
				this.say(name + Lang.t(" wyszedł z serwera."));
				this.version++;
			}
		}

		// Co minutę dajemy znać członkom spoza listy graczy (inne lobby), że nadal jesteśmy, i gdzie.
		if (++this.heartbeatTimer >= 60) {
			this.heartbeatTimer = 0;
			long now = System.currentTimeMillis();
			for (String name : this.roles.keySet()) {
				String key = name.toLowerCase(java.util.Locale.ROOT);
				if (key.equals(me) || online.contains(key)) {
					continue;
				}

				// Do uznanych za offline też, przez 10 minut: mogą być w innym lobby i czekać na znak od nas.
				if (!this.offline.contains(key) || now - this.offlineSince.getOrDefault(key, now) < 600_000L) {
					this.to(name, "srv " + encode(this.myServer.isEmpty() ? "-" : this.myServer));
				}
			}
		}
	}

	/** Loguje "acc" od kogoś, kogo nie zapraszaliśmy; zawsze false. */
	private boolean accIgnored(String from) {
		pl.kerf.project.ModLog.log("party", "acc from " + from + " ignored: not invited by me " + this.invitedByMe);
		return false;
	}

	/**
	 * Przyjęte zaproszenie bez odpowiedzi: serwery z antyspamem potrafią zgubić "acc", więc po 6 s wysyłamy je jeszcze raz
	 * (najwyżej 3 razy), a potem mówimy, co się stało.
	 */
	private void retryAccept() {
		if (this.pendingJoin.isEmpty() || this.inParty()) {
			this.acceptTries = 0;
			return;
		}

		if (this.acceptTries == 0 || System.currentTimeMillis() - this.acceptSentAt < 6000L) {
			return;
		}

		String inviter = this.pendingJoin.iterator().next();
		if (this.acceptTries >= 3) {
			this.say(inviter + Lang.t(" nie potwierdził dołączenia. Obie osoby potrzebują najnowszego Kerf Client. Szczegóły: logs/kerf-client.log"));
			pl.kerf.project.ModLog.log("party", "no state from " + inviter + " after 3 acc, giving up");
			this.pendingJoin.clear();
			this.acceptTries = 0;
			this.version++;
			return;
		}

		this.acceptTries++;
		this.acceptSentAt = System.currentTimeMillis();
		pl.kerf.project.ModLog.log("party", "no state from " + inviter + ", acc again (" + this.acceptTries + "/3)");
		this.to(inviter, "acc");
	}

	/** Jak długo po ostatniej wiadomości członek spoza listy graczy liczy się jako "na innym serwerze sieci". */
	private static final long ELSEWHERE_MS = 150_000L;

	/** Po wejściu na serwer (i po wczytaniu stałego party) witamy członków: leader wysyła opis party, reszta prosi o niego. */
	private void hello(Minecraft client) {
		if (this.helloDelay <= 0 || --this.helloDelay > 0 || !this.inParty()) {
			return;
		}

		if (this.isLeader(client)) {
			this.toAll(this.stateText());
			for (String name : this.roles.keySet()) {
				if (!name.equalsIgnoreCase(this.me(client))) {
					this.notes.sendAll(name);
				}
			}
		} else {
			this.toAll("rj");
		}
	}

	/** Name under which the party of the current server is kept: the address without the default port. */
	private static String serverKey(Minecraft client) {
		net.minecraft.client.multiplayer.ServerData server = client.getCurrentServer();
		if (server == null || server.ip == null || server.ip.isBlank()) {
			return "singleplayer";
		}

		// The address of a Realm changes, its name does not.
		return server.isRealm() ? "realm:" + server.name : server.ip.strip().toLowerCase(java.util.Locale.ROOT).replaceFirst(":25565$", "").replaceFirst("\\.$", "");
	}

	/** Another server: its party replaces the current one, which waits until we are back. Nobody gets a "left the party" message. */
	private void switchServer(String key) {
		if (key.equals(this.serverKey)) {
			return;
		}

		if (this.serverKey != null && this.inParty() && (key.isEmpty() || this.serverKey.isEmpty())) {
			// The option was just switched: the party you are in stays, only its place in the config changes.
			com.google.gson.JsonObject parties = this.savedParties();
			parties.remove(this.serverKey);
			this.saved.set(parties.isEmpty() ? "" : parties.toString());
			this.serverKey = key;
			this.version++;
			return;
		}

		if (this.serverKey != null) {
			if (this.inParty()) {
				this.resetAll();
				this.savedAt = 0L;
				this.savedVersion = -1;
				this.persist();
			}

			if (!this.rejoinNames.isEmpty()) {
				this.parked.put(this.serverKey, new Parked(Set.copyOf(this.rejoinNames), this.rejoinRoom, this.rejoinAt));
			}

			this.clear();
			this.outbox.clear();
			this.sentServer = null;
			this.lastLevel = null;
			this.myServer = "";
			this.helloDelay = 0;
		}

		this.serverKey = key;
		this.restoreTried = false;
		this.rejoinRoom = null;
		this.rejoinDelay = 0;
		Parked back = this.parked.remove(key);
		if (back != null && System.currentTimeMillis() - back.time() < PARKED_MS) {
			this.rejoinNames.addAll(back.names());
			this.rejoinRoom = back.room();
			this.rejoinAt = System.currentTimeMillis();
		}
	}

	/** Permanent parties from the config: server -> party. The old format was a single party; it is read as the one for all servers (""). */
	private com.google.gson.JsonObject savedParties() {
		try {
			com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(this.saved.get()).getAsJsonObject();
			if (!root.has("roles")) {
				return root;
			}

			com.google.gson.JsonObject parties = new com.google.gson.JsonObject();
			parties.add("", root);
			return parties;
		} catch (RuntimeException e) {
			return new com.google.gson.JsonObject();
		}
	}

	private static Set<String> membersOf(com.google.gson.JsonObject party) {
		Set<String> names = new HashSet<>();
		if (party != null && party.has("roles")) {
			party.getAsJsonObject("roles").keySet().forEach(name -> names.add(name.toLowerCase(java.util.Locale.ROOT)));
		}

		return names;
	}

	/** Once after joining a server: its permanent party comes back from the config, if you are on its list. */
	private void restore(Minecraft client) {
		if (this.inParty()) {
			this.restoreTried = true;
			return;
		}

		if (!this.restoreTried) {
			this.restoreTried = true;
			com.google.gson.JsonObject parties = this.savedParties();
			this.oldPartyWaiting = !parties.has(this.serverKey) && parties.has("");
			if (parties.has(this.serverKey)) {
				this.load(client, parties.getAsJsonObject(this.serverKey));
			}
		} else if (this.oldPartyWaiting && ++this.oldPartyCheck >= 20) {
			this.oldPartyCheck = 0;
			com.google.gson.JsonObject parties = this.savedParties();
			com.google.gson.JsonObject old = parties.getAsJsonObject("");
			Set<String> online = onlineNames(client);
			online.remove(this.me(client).toLowerCase(java.util.Locale.ROOT));
			if (membersOf(old).stream().anyMatch(online::contains)) {
				this.oldPartyWaiting = false;
				parties.remove("");
				parties.add(this.serverKey, old);
				this.saved.set(parties.toString());
				pl.kerf.project.config.ConfigManager.save();
				this.load(client, old);
			}
		}
	}

	private void load(Minecraft client, com.google.gson.JsonObject root) {
		try {
			Map<String, Role> parsed = new LinkedHashMap<>();
			for (Map.Entry<String, com.google.gson.JsonElement> entry : root.getAsJsonObject("roles").entrySet()) {
				if (this.validName(entry.getKey())) {
					parsed.put(entry.getKey(), Role.of(entry.getValue().getAsString()));
				}
			}

			String me = this.me(client);
			if (parsed.keySet().stream().noneMatch(name -> name.equalsIgnoreCase(me))) {
				return;
			}

			this.roles.putAll(parsed);
			this.permanent = true;
			this.coords = root.has("coords") && root.get("coords").getAsBoolean();
			// Back in the relay room of this party, so its members on other servers can be reached too.
			String savedRoom = root.has("room") ? root.get("room").getAsString() : "";
			this.room = savedRoom.matches("[0-9a-f]{32}") ? savedRoom : null;
			if (root.has("notes")) {
				this.notes.load(root.getAsJsonObject("notes"));
			}

			if (root.has("shots")) {
				this.shots.load(root.getAsJsonArray("shots"));
			}

			for (String name : parsed.keySet()) {
				if (!name.equalsIgnoreCase(me)) {
					this.offline.add(name.toLowerCase(java.util.Locale.ROOT));
				}
			}

			this.helloDelay = 80;
			this.version++;
			this.savedVersion = this.version;
		} catch (RuntimeException e) {
			// Zepsuty zapis: zaczynamy bez party (następny zapis go nadpisze).
			this.roles.clear();
			this.permanent = false;
		}
	}

	/** Stałe party zapisuje się po każdej zmianie (najwyżej co 2 s), pod kluczem swojego serwera; tymczasowe czyści zapis tego serwera. */
	private void persist() {
		if (this.version == this.savedVersion || System.currentTimeMillis() - this.savedAt < 2000L) {
			return;
		}

		this.savedVersion = this.version;
		this.savedAt = System.currentTimeMillis();
		com.google.gson.JsonObject parties = this.savedParties();
		if (this.permanent && this.inParty()) {
			com.google.gson.JsonObject root = new com.google.gson.JsonObject();
			com.google.gson.JsonObject roles = new com.google.gson.JsonObject();
			this.roles.forEach((name, role) -> roles.addProperty(name, role.code));
			root.add("roles", roles);
			root.addProperty("coords", this.coords);
			if (this.room != null) {
				root.addProperty("room", this.room);
			}

			root.add("notes", this.notes.save());
			root.add("shots", this.shots.save());
			parties.add(this.serverKey, root);
		} else if (membersOf(parties.getAsJsonObject(this.serverKey)).contains(this.meName().toLowerCase(java.util.Locale.ROOT))) {
			// Only our own party: another account of this game may keep a different one here.
			parties.remove(this.serverKey);
		}

		String json = parties.isEmpty() ? "" : parties.toString();

		if (!json.equals(this.saved.get())) {
			this.saved.set(json);
			pl.kerf.project.config.ConfigManager.save();
		}
	}

	/**
	 * Po każdej zmianie świata (wejście, wymiar, inny serwer sieci) ustala nazwę serwera: na Hypixelu z /locraw (odpowiedź jest
	 * chowana z czatu), gdzie indziej z tytułu tabeli wyników. Nowa nazwa idzie do party, a pierwsze wejście wita resztę party.
	 */
	private void trackServer(Minecraft client) {
		if (client.level != this.lastLevel) {
			boolean firstWorld = this.lastLevel == null;
			this.lastLevel = client.level;
			this.serverCheck = 50;
			if (firstWorld && this.inParty() && this.helloDelay <= 0) {
				this.helloDelay = 80;
			}
		}

		if (this.serverCheck <= 0 || --this.serverCheck > 0) {
			return;
		}

		net.minecraft.client.multiplayer.ServerData server = client.getCurrentServer();
		if (this.on() && server != null && server.ip.toLowerCase(java.util.Locale.ROOT).contains("hypixel")) {
			this.locrawAt = System.currentTimeMillis();
			client.player.connection.sendCommand("locraw");
			return;
		}

		String title = sidebarTitle(client);
		this.setServer(title);
	}

	private void setServer(String label) {
		this.myServer = label == null ? "" : label.strip();
		if (this.inParty() && !this.myServer.equals(this.sentServer)) {
			this.sentServer = this.myServer;
			this.toAll("srv " + encode(this.myServer.isEmpty() ? "-" : this.myServer));
		}

		this.version++;
	}

	/** Usuwa znaki z prywatnego zakresu Unicode (czcionki serwerów, u nas rysowane jako puste kwadraty) i znaki sterujące. */
	public static String unprintable(String text) {
		return text.replaceAll("[\\uE000-\\uF8FF\\x{F0000}-\\x{10FFFF}\\p{Cc}]", "");
	}

	/** Tytuł tabeli wyników po prawej (bez kolorów) albo pusty tekst. */
	private static String sidebarTitle(Minecraft client) {
		net.minecraft.world.scores.Objective objective = client.level.getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR);
		if (objective == null) {
			return "";
		}

		String title = net.minecraft.ChatFormatting.stripFormatting(objective.getDisplayName().getString());
		return title == null ? "" : unprintable(title).strip();
	}

	/** Odpowiedź /locraw Hypixela, np. {"server":"mini12C","gametype":"BEDWARS","mode":"BEDWARS_EIGHT_ONE"} -> "Bedwars Eight One (mini12C)". */
	public static String hypixelLabel(String json) {
		try {
			com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
			String server = o.has("server") ? o.get("server").getAsString() : "";
			if (server.equalsIgnoreCase("limbo")) {
				return "Limbo";
			}

			String type = o.has("gametype") ? o.get("gametype").getAsString() : "";
			String place = o.has("lobbyname") ? Lang.t("lobby") : o.has("mode") ? pretty(o.get("mode").getAsString().replace(type, "")) : "";
			String label = (pretty(type) + " " + place).strip();
			return label.isEmpty() ? server : label + (server.isEmpty() ? "" : " (" + server + ")");
		} catch (RuntimeException e) {
			return "";
		}
	}

	/** "BEDWARS_EIGHT_ONE" -> "Bedwars Eight One". */
	private static String pretty(String raw) {
		StringBuilder out = new StringBuilder();
		for (String word : raw.toLowerCase(java.util.Locale.ROOT).split("_")) {
			if (!word.isEmpty()) {
				out.append(out.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
			}
		}

		return out.toString();
	}

	/** Po powrocie na serwer (kilka sekund po wejściu, gdy lista graczy jest już pełna) pyta członków party, czy party jeszcze istnieje. */
	private void rejoin(Minecraft client) {
		if (this.rejoinNames.isEmpty() || this.inParty()) {
			return;
		}

		if (System.currentTimeMillis() - this.rejoinAt > REJOIN_MS) {
			this.rejoinNames.clear();
			this.rejoinRoom = null;
			return;
		}

		if (this.room == null) {
			this.room = this.rejoinRoom;
		}

		if (++this.rejoinDelay != 80) {
			return;
		}

		Set<String> online = onlineNames(client);
		String me = this.me(client);
		boolean sent = false;
		for (String name : this.rejoinNames) {
			// Członek z innego serwera sieci jest osiągalny przez relay, do którego wróciłem tym samym pokojem.
			if (!name.equalsIgnoreCase(me) && (online.contains(name.toLowerCase(java.util.Locale.ROOT)) || this.relay.hasMember(name))) {
				this.to(name, "rj");
				sent = true;
			}
		}

		if (sent) {
			this.say(Lang.t("Wróciłeś na serwer: sprawdzam, czy twoje party nadal istnieje."));
		}
	}

	/** Relay ogłosił, że członek celowo opuścił party: usuwamy go jak po wiadomości "lea". Gdy odchodzi lider, party przejmuje następca. */
	private void relayLeft(Minecraft client, String name) {
		if (!this.inParty() || name.equalsIgnoreCase(this.me(client))) {
			return;
		}

		String member = this.roles.keySet().stream().filter(n -> n.equalsIgnoreCase(name)).findFirst().orElse(null);
		if (member == null) {
			return;
		}

		boolean wasLeader = this.roles.get(member) == Role.LEADER;
		this.roles.remove(member);
		this.positions.remove(member);
		this.previousPositions.remove(member);
		this.shownPositions.remove(member);
		if (wasLeader) {
			// Lider wyszedł bez przekazania (wyłączył grę): następca jak przy zwykłym wyjściu, każdy klient liczy to tak samo.
			List<String> rest = new ArrayList<>(this.roles.keySet());
			String successor = rest.stream().filter(n -> this.roles.get(n) == Role.INVITER).findFirst().orElse(rest.isEmpty() ? null : rest.get(0));
			if (successor != null) {
				this.roles.put(successor, Role.LEADER);
				if (successor.equalsIgnoreCase(this.me(client))) {
					this.room = null;
					this.broadcastState(null);
				}
			}
		} else if (this.isLeader(client)) {
			this.room = null;
			this.broadcastState(null);
		}

		this.say(member + Lang.t(" opuścił party."));
		this.version++;
	}

	/** Wiadomości party odebrane przez serwer i zaproszenia od znajomych: obsługiwane jak wiadomości z czatu. */
	private void relayInbox(Minecraft client) {
		for (String[] pm = this.relay.pollPm(); pm != null; pm = this.relay.pollPm()) {
			this.relayHeard.put(pm[0].toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis());
			this.receive(client, pm[1], pm[0]);
		}

		for (String left = this.relay.pollLeft(); left != null; left = this.relay.pollLeft()) {
			this.relayLeft(client, left);
		}

		if (this.relay.takeConflict() != null && this.on()) {
			this.say("The server says you are already in another party (maybe in a second game window). Leave it first.");
		}

		for (String[] inv = this.friends.pollPartyInvite(); inv != null; inv = this.friends.pollPartyInvite()) {
			String[] words = inv[2].split(" ");
			if (this.on() && words[0].equals("ask")) {
				this.askedBy(client, inv[0]);
			} else if (this.on() && words[0].equals("no") && words.length > 1) {
				this.refused(inv[0], words[1]);
			} else if (this.on() && inv[2].startsWith("inv ")) {
				this.inviteRooms.put(inv[0], inv[1]);
				this.relayHeard.put(inv[0].toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis());
				this.receive(client, TOKEN + inv[2], inv[0]);
			}
		}
	}

	/** Party messages go only through the relay, one per tick (it refuses faster ones). What nobody can receive is dropped, see OUTBOX_MS. */
	private void drainViaRelay() {
		long now = System.currentTimeMillis();
		this.outbox.removeIf(line -> now - line.at > OUTBOX_MS);
		for (java.util.Iterator<Outgoing> it = this.outbox.iterator(); it.hasNext();) {
			Outgoing line = it.next();
			if (this.viaRelay(line.to) && (this.relay.hasMember(line.to) || !this.relay.hasOldMember(line.to) ? this.relay.sendPm(line.to, line.text) : this.relay.sendPmOld(line.to, line.text))) {
				it.remove();
				pl.kerf.project.ModLog.log("send", "relay " + line.to + " " + line.text);
				break;
			}
		}
	}

	/** Relay: utrzymuje połączenie, wysyła moją pozycję i wpisuje odebrane pozycje członków (zamiast wiadomości "pos" z czatu). */
	private void relayTick(Minecraft client, long now) {
		boolean joining = !this.pendingJoin.isEmpty() || !this.invitedByMe.isEmpty() || !this.rejoinNames.isEmpty() && this.rejoinRoom != null;
		if (!this.inParty() && !joining) {
			this.room = null;
		}

		this.relay.tick(client, this.room != null ? this.relayUrl.get() : "", this.room);
		if (this.permanent && this.inParty()) {
			this.relay.stayOnExit();
		}

		if (!this.coords || !this.inParty()) {
			return;
		}

		this.relay.send(client.player.getX(), client.player.getY(), client.player.getZ(), client.level.dimension().identifier().getPath(), now);
		Map<String, Position> got = this.relay.poll();
		if (got == null) {
			return;
		}

		String me = this.me(client);
		for (Map.Entry<String, Position> entry : got.entrySet()) {
			String name = entry.getKey();
			Position fresh = entry.getValue();
			Position old = this.positions.get(name);
			if (name.equals(me) || !this.roles.containsKey(name) || old != null && old.time() >= fresh.time()) {
				continue;
			}

			boolean same = old != null && old.dim().equals(fresh.dim()) && old.x() == fresh.x() && old.y() == fresh.y() && old.z() == fresh.z();
			if (old != null && !same) {
				this.previousPositions.put(name, old);
			}

			this.positions.put(name, fresh);
			if (!same) {
				this.version++;
			}
		}
	}

	// ---------- okienko głosowania ----------

	/** Głosowanie, które czeka na twoją odpowiedź (null = brak). */
	public Vote pendingFor(Minecraft client) {
		return this.on() && client.player != null && this.vote != null && this.vote.myAnswer == null && !this.vote.proposer.equals(this.me(client)) ? this.vote : null;
	}

	/** The question for the popup when there is no vote: who wants to join (null = nobody). */
	public Request pendingRequest(Minecraft client) {
		return this.on() && client.player != null && this.pendingFor(client) == null ? this.requests().stream().findFirst().orElse(null) : null;
	}

	public boolean requestAnswer() {
		return this.requestAnswer;
	}

	/** Answer from the popup: to the vote, or to the player who wants to join. */
	public boolean answerPopup(boolean yes) {
		Request request = this.pendingRequest(Minecraft.getInstance());
		return request == null ? this.answer(yes) : this.answerRequest(request.name(), yes);
	}

	/** Okienko "leader chce włączyć koordynaty" (element HUD "Party Vote", który przesuwa się w edytorze HUD); rysuje się na wierzchu. */
	public void renderPopup(GuiGraphics context, Minecraft client) {
		if (Modules.PARTY_VOTE.on() && (this.pendingFor(client) != null || this.pendingRequest(client) != null)) {
			Modules.PARTY_VOTE.render(context, client, client.getDeltaTracker(), false);
		}
	}

	/** Klik w przycisk okienka głosowania; true, gdy kliknięcie zostało obsłużone. */
	public boolean clickPopup(double mx, double my) {
		return Modules.PARTY_VOTE.on() && Modules.PARTY_VOTE.click(mx, my);
	}
}
