package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CompletionStage;
import net.minecraft.client.Minecraft;

/**
 * Lista znajomych przez serwer relay (WebSocket /social). Tożsamość jak w {@link PartyRelay}: sprawdza ją Mojang.
 * Stan (znajomi, zaproszenia) trzyma serwer; tu jest tylko jego ostatnia kopia do pokazania w menu.
 */
public final class FriendsClient {
	private static final long RETRY_MS = 5_000L;
	private static final long RETRY_MAX_MS = 2 * 60_000L;
	private static final long PING_MS = 25_000L;

	/** Znajomy albo zaproszenie: server puste = nie wiadomo (lub ukryty). */
	public record Entry(String uuid, String name, boolean online, String server) {
	}

	private final HttpClient http = HttpClient.newHttpClient();
	private final SecureRandom random = new SecureRandom();
	private volatile WebSocket socket;
	private volatile boolean open;
	private volatile boolean connecting;
	private volatile int generation;
	private volatile int version;
	private volatile List<Entry> friends = List.of();
	private volatile List<Entry> incoming = List.of();
	private volatile List<Entry> outgoing = List.of();
	private volatile String note = "";
	private final java.util.concurrent.ConcurrentLinkedQueue<String[]> messages = new java.util.concurrent.ConcurrentLinkedQueue<>();
	private volatile boolean shown;
	private String key = "";
	private String sentServer;
	private boolean sentShow;
	private long retryAt;
	private long retryDelay = RETRY_MS;
	private long pingAt;

	public boolean connected() {
		return this.open;
	}

	/** Rośnie przy każdej zmianie stanu: ekran porównuje i się przebudowuje. */
	public int version() {
		return this.version;
	}

	public List<Entry> friends() {
		return this.friends;
	}

	public List<Entry> incoming() {
		return this.incoming;
	}

	public List<Entry> outgoing() {
		return this.outgoing;
	}

	/** Ostatni komunikat serwera (np. "Nie ma takiego gracza"), pusty po odczytaniu. */
	public String takeNote() {
		String n = this.note;
		this.note = "";
		return n;
	}

	/** Co tick: utrzymuje połączenie (puste url albo wyłączone = rozłącz) i przekazuje serwer, na którym jestem. */
	void tick(Minecraft client, String url, boolean enabled, boolean shareServer, String server) {
		String want = !enabled || url == null || url.isBlank() ? "" : url.strip();
		if (!want.equals(this.key)) {
			this.close();
			this.key = want;
			this.retryAt = 0L;
		}

		long now = System.currentTimeMillis();
		if (!want.isEmpty() && !this.open && !this.connecting && now >= this.retryAt) {
			this.retryAt = now + this.retryDelay;
			// Każda nieudana próba wydłuża przerwę (do 15 min), żeby awaria serwera nie zalewała sesji Mojanga.
			this.retryDelay = Math.min(RETRY_MAX_MS, this.retryDelay * 2);
			this.connect(client, want);
		}

		WebSocket ws = this.socket;
		if (!this.open || ws == null) {
			return;
		}

		if (this.sentServer == null || shareServer != this.sentShow) {
			this.sentShow = shareServer;
			this.send("{\"t\":\"show\",\"v\":" + shareServer + "}");
		}

		String wantServer = shareServer ? server : "";
		if (!wantServer.equals(this.sentServer)) {
			this.sentServer = wantServer;
			JsonObject o = new JsonObject();
			o.addProperty("t", "server");
			o.addProperty("s", wantServer);
			this.send(o.toString());
		}

		if (now >= this.pingAt) {
			this.pingAt = now + PING_MS;
			// Zwykły tekst "ping" odbiera Cloudflare bez budzenia obiektu i odpowiada "pong".
			this.send("ping");
		}
	}

	/** Następna wiadomość od znajomego: {nick, tekst} albo null. */
	public String[] pollMessage() {
		return this.messages.poll();
	}

	/** Wpis w rozmowie ze znajomym: moja albo jego wiadomość, albo screen (text = nazwa pliku). */
	public record Chat(boolean mine, String text, boolean shot, long time) {
	}

	private final java.util.Map<String, List<Chat>> chats = new java.util.concurrent.ConcurrentHashMap<>();
	private final java.util.Map<String, Integer> unread = new java.util.concurrent.ConcurrentHashMap<>();
	/** Rozmowa otwarta teraz w menu (uuid) albo null: wiadomości od niej nie dają powiadomienia ani licznika. */
	public volatile String openChat;

	public List<Chat> chat(String uuid) {
		return this.chats.getOrDefault(uuid, List.of());
	}

	public int unread(String uuid) {
		return this.unread.getOrDefault(uuid, 0);
	}

	/** Unread messages and friend requests that wait for an answer. */
	public int waiting() {
		return this.incoming.size() + this.unread.values().stream().mapToInt(Integer::intValue).sum();
	}

	public void markRead(String uuid) {
		if (this.unread.remove(uuid) != null) {
			this.version++;
		}
	}

	private void record(String uuid, Chat entry) {
		List<Chat> list = this.chats.computeIfAbsent(uuid, k -> new java.util.concurrent.CopyOnWriteArrayList<>());
		list.add(entry);
		while (list.size() > 200) {
			list.remove(0);
		}

		this.version++;
	}

	/** Zaproszenia do party przez serwer: {nick, pokój, tekst}. */
	private final java.util.concurrent.ConcurrentLinkedQueue<String[]> partyInvites = new java.util.concurrent.ConcurrentLinkedQueue<>();

	String[] pollPartyInvite() {
		return this.partyInvites.poll();
	}

	/** Wysyła zaproszenie do party znajomemu (serwer, nie czat): działa też, gdy jest na innym serwerze. */
	boolean partyInvite(String uuid, String room, String text) {
		if (!this.open) {
			return false;
		}

		JsonObject o = new JsonObject();
		o.addProperty("t", "pinv");
		o.addProperty("u", uuid);
		o.addProperty("room", room);
		o.addProperty("m", text);
		this.send(o.toString());
		return true;
	}

	/** Znajomy o tym nicku, jeśli jest teraz online (null = nie jest znajomym albo offline). */
	/** Czy gracz jest na liście znajomych (online albo nie). */
	public boolean isFriend(String name) {
		for (Entry e : this.friends) {
			if (e.name().equalsIgnoreCase(name)) {
				return true;
			}
		}

		return false;
	}

	Entry onlineFriend(String name) {
		for (Entry e : this.friends) {
			if (e.online() && e.name().equalsIgnoreCase(name)) {
				return e;
			}
		}

		return null;
	}

	private final java.util.concurrent.CopyOnWriteArrayList<PartyShots.Shot> receivedShots = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Screeny od znajomych (najnowszy pierwszy, najwyżej 10). */
	public List<PartyShots.Shot> receivedShots() {
		return this.receivedShots;
	}

	public void shot(String uuid, String file) {
		this.record(uuid, new Chat(true, file, true, System.currentTimeMillis()));
		JsonObject o = new JsonObject();
		o.addProperty("t", "shot");
		o.addProperty("u", uuid);
		o.addProperty("f", file);
		this.send(o.toString());
	}

	public void message(String uuid, String text) {
		this.record(uuid, new Chat(true, text, false, System.currentTimeMillis()));
		JsonObject o = new JsonObject();
		o.addProperty("t", "msg");
		o.addProperty("u", uuid);
		o.addProperty("m", text);
		this.send(o.toString());
	}

	public void add(String name) {
		JsonObject o = new JsonObject();
		o.addProperty("t", "add");
		o.addProperty("name", name);
		this.send(o.toString());
	}

	public void accept(String uuid) {
		this.act("accept", uuid);
	}

	/** Usuwa znajomego, odrzuca zaproszenie albo cofa własne. */
	public void remove(String uuid) {
		this.act("remove", uuid);
	}

	private void act(String type, String uuid) {
		JsonObject o = new JsonObject();
		o.addProperty("t", type);
		o.addProperty("u", uuid);
		this.send(o.toString());
	}

	private final SerialSender sender = new SerialSender();

	private void send(String text) {
		WebSocket ws = this.socket;
		if (this.open && ws != null) {
			this.sender.send(ws, text);
		}
	}

	void close() {
		this.generation++;
		WebSocket old = this.socket;
		this.socket = null;
		this.open = false;
		this.key = "";
		this.sentServer = null;
		this.friends = List.of();
		this.incoming = List.of();
		this.outgoing = List.of();
		this.version++;
		if (old != null) {
			old.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
		}
	}

	private void connect(Minecraft client, String url) {
		String name = client.getUser().getName();
		java.util.UUID id = client.getUser().getProfileId();
		String token = client.getUser().getAccessToken();
		var sessions = client.services().sessionService();
		String base = url.replaceFirst("^http", "ws").replaceAll("/+$", "");
		String sid = HexFormat.of().formatHex(this.random.generateSeed(16));
		this.connecting = true;
		int attempt = this.generation;
		Thread worker = new Thread(() -> {
			try {
				// Konto offline nie ma sesji Mojanga: wyjątek = brak znajomych.
				sessions.joinServer(id, token, sid);
				if (attempt != this.generation) {
					this.connecting = false;
					return;
				}

				URI uri = URI.create(base + "/social?name=" + name + "&sid=" + sid);
				this.http.newWebSocketBuilder().buildAsync(uri, new Listener(attempt)).whenComplete((ws, error) -> {
					this.connecting = false;
					if (error != null) {
						this.open = false;
						pl.kerf.project.ModLog.log("friends", "connect failed: " + error);
					}
				});
			} catch (Exception e) {
				this.connecting = false;
				pl.kerf.project.ModLog.log("friends", "joinServer failed: " + e);
			}
		}, "aio-friends");
		worker.setDaemon(true);
		worker.start();
	}

	private final class Listener implements WebSocket.Listener {
		private final StringBuilder text = new StringBuilder();
		private final int attempt;

		Listener(int attempt) {
			this.attempt = attempt;
		}

		@Override
		public void onOpen(WebSocket ws) {
			if (this.attempt != FriendsClient.this.generation) {
				ws.sendClose(WebSocket.NORMAL_CLOSURE, "stale");
				return;
			}

			FriendsClient.this.socket = ws;
			FriendsClient.this.open = true;
			FriendsClient.this.retryDelay = RETRY_MS;
			ws.request(1);
		}

		@Override
		public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
			this.text.append(data);
			if (last) {
				String full = this.text.toString();
				this.text.setLength(0);
				FriendsClient.this.parse(full);
			}

			ws.request(1);
			return null;
		}

		@Override
		public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
			pl.kerf.project.ModLog.log("friends", "closed " + code + " " + reason);
			this.gone(ws);
			return null;
		}

		@Override
		public void onError(WebSocket ws, Throwable error) {
			pl.kerf.project.ModLog.log("friends", "socket error: " + error);
			this.gone(ws);
		}

		private void gone(WebSocket ws) {
			if (FriendsClient.this.socket == ws) {
				FriendsClient.this.socket = null;
				FriendsClient.this.open = false;
				FriendsClient.this.sentServer = null;
			}
		}
	}

	private void parse(String json) {
		if (json.equals("pong")) {
			return;
		}

		try {
			JsonObject o = JsonParser.parseString(json).getAsJsonObject();
			String type = o.get("t").getAsString();
			if (type.equals("note")) {
				this.note = o.get("m").getAsString();
				this.version++;
			} else if (type.equals("msg")) {
				String from = o.has("u") ? o.get("u").getAsString() : "";
				this.record(from, new Chat(false, o.get("m").getAsString(), false, System.currentTimeMillis()));
				if (!from.equals(this.openChat)) {
					this.unread.merge(from, 1, Integer::sum);
					if (this.messages.size() < 20) {
						this.messages.add(new String[] {o.get("n").getAsString(), o.get("m").getAsString()});
					}
				}
			} else if (type.equals("pinv")) {
				if (this.partyInvites.size() < 10) {
					this.partyInvites.add(new String[] {o.get("n").getAsString(), o.get("room").getAsString(), o.get("m").getAsString()});
				}
			} else if (type.equals("shot")) {
				String file = o.get("f").getAsString();
				if (PartyShots.validFile(file)) {
					String from = o.has("u") ? o.get("u").getAsString() : "";
					this.receivedShots.add(0, new PartyShots.Shot(o.get("n").getAsString(), file, System.currentTimeMillis()));
					while (this.receivedShots.size() > 10) {
						this.receivedShots.remove(this.receivedShots.size() - 1);
					}

					this.record(from, new Chat(false, file, true, System.currentTimeMillis()));
					if (!from.equals(this.openChat)) {
						this.unread.merge(from, 1, Integer::sum);
						this.messages.add(new String[] {o.get("n").getAsString(), "\u0001screen"});
					}
				}
			} else if (type.equals("state")) {
				this.friends = list(o.getAsJsonArray("friends"));
				this.incoming = list(o.getAsJsonArray("in"));
				this.outgoing = list(o.getAsJsonArray("out"));
				this.version++;
			}
		} catch (RuntimeException ignored) {
			// Zepsuta wiadomość: pomijamy.
		}
	}

	private static List<Entry> list(JsonArray array) {
		List<Entry> out = new ArrayList<>();
		for (JsonElement e : array) {
			JsonObject f = e.getAsJsonObject();
			boolean on = f.has("on") && f.get("on").getAsBoolean();
			out.add(new Entry(f.get("u").getAsString(), f.get("n").getAsString(), on, f.has("s") ? f.get("s").getAsString() : ""));
		}

		out.sort((a, b) -> a.online() != b.online() ? (a.online() ? -1 : 1) : a.name().compareToIgnoreCase(b.name()));
		return out;
	}
}
