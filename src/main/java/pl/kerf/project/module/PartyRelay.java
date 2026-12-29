package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import net.minecraft.client.Minecraft;

/**
 * Pozycje party przez serwer relay (WebSocket) zamiast czatu: głowy widać z dowolnej odległości i ruszają się płynnie.
 * Tożsamość potwierdza Mojang: klient "dołącza" do losowego serverId, a relay sprawdza to w hasJoined. Gdy relay nie działa,
 * Party dalej wysyła pozycje czatem.
 */
final class PartyRelay {
	private static final long SEND_GAP_MS = 1000L;
	private static final long KEEPALIVE_MS = 15_000L;
	private static final long RETRY_MS = 30_000L;
	private static final long RETIRE_MS = 3000L;
	private static final double MIN_MOVE_SQ = 0.25 * 0.25;

	private final HttpClient http = HttpClient.newHttpClient();
	private final SerialSender sender = new SerialSender();
	private final SecureRandom random = new SecureRandom();
	private volatile WebSocket socket;
	/** The connection that already got the message from {@link #stayOnExit}. */
	private WebSocket staying;
	private volatile boolean open;
	private volatile boolean connecting;
	/** Numer próby: close() go zwiększa, więc spóźnione połączenie ze starego pokoju się zamyka zamiast przejąć nowy. */
	private volatile int generation;
	private volatile Map<String, Party.Position> inbox;
	/** Nicki, które relay ostatnio pokazał w pokoju (bez wielkości liter). */
	private volatile java.util.Set<String> inRoom = java.util.Set.of();
	/** Wszyscy połączeni z pokojem (także ci, którzy nie wysyłają pozycji). */
	private volatile java.util.Set<String> members = java.util.Set.of();
	/** Poprzedni pokój chwilę po zmianie: wiadomości o nowym pokoju (kick, nowy token) muszą jeszcze dojść starą drogą. */
	private volatile WebSocket oldSocket;
	private volatile java.util.Set<String> oldMembers = java.util.Set.of();
	private volatile long oldUntil;
	private final java.util.concurrent.ConcurrentLinkedQueue<String[]> pms = new java.util.concurrent.ConcurrentLinkedQueue<>();
	/** Nicki, które relay ogłosił jako celowo opuszczające party (wiadomość "left"). */
	private final java.util.concurrent.ConcurrentLinkedQueue<String> lefts = new java.util.concurrent.ConcurrentLinkedQueue<>();
	/** Pokój, w którym relay już widzi mnie żywo (odpowiedź 409 na wejście do drugiego party); null = brak konfliktu. */
	private volatile String conflict;
	private String key = "";
	private long retryAt;
	private long lastSent;
	private double[] lastPos;

	boolean connected() {
		return this.open;
	}

	/** Co tick: utrzymuje połączenie z pokojem (puste url albo brak pokoju = rozłącz). */
	void tick(Minecraft client, String url, String room) {
		String want = url == null || url.isBlank() || room == null ? "" : url.strip() + "|" + room;
		if (!want.equals(this.key)) {
			this.close();
			this.key = want;
			this.retryAt = 0L;
		}

		if (!want.isEmpty() && !this.open && !this.connecting && System.currentTimeMillis() >= this.retryAt) {
			this.retryAt = System.currentTimeMillis() + RETRY_MS;
			this.connect(client, url.strip(), room);
		}
	}

	/** Czy relay widzi już wszystkich z tej listy (wtedy czat nie musi nosić pozycji). */
	boolean covers(java.util.Collection<String> names) {
		java.util.Set<String> seen = this.inRoom;
		return names.stream().allMatch(name -> seen.contains(name.toLowerCase(Locale.ROOT)));
	}

	/** Czy relay już przysłał listę członków pokoju (wtedy hasMember jest wiarygodne). */
	boolean knowsRoom() {
		return this.open && !this.members.isEmpty();
	}

	/** Czy ten gracz jest teraz w moim pokoju (wtedy wiadomość party idzie przez serwer, nie przez czat). */
	boolean hasMember(String name) {
		return this.open && this.members.contains(name.toLowerCase(Locale.ROOT));
	}

	/** Czy ten gracz był w poprzednim pokoju, który jeszcze nie jest zamknięty. */
	boolean hasOldMember(String name) {
		return this.oldSocket != null && System.currentTimeMillis() < this.oldUntil && this.oldMembers.contains(name.toLowerCase(Locale.ROOT));
	}

	/** Wiadomość do członka poprzedniego pokoju (przed jego zamknięciem). */
	boolean sendPmOld(String to, String text) {
		WebSocket ws = this.oldSocket;
		if (ws == null || System.currentTimeMillis() >= this.oldUntil) {
			return false;
		}

		JsonObject o = new JsonObject();
		o.addProperty("t", "pm");
		o.addProperty("to", to);
		o.addProperty("m", text);
		return this.sender.send(ws, o.toString());
	}

	/** Wysyła wiadomość party do jednego członka; false = nie poszła (brak połączenia). */
	boolean sendPm(String to, String text) {
		WebSocket ws = this.socket;
		if (!this.open || ws == null) {
			return false;
		}

		JsonObject o = new JsonObject();
		o.addProperty("t", "pm");
		o.addProperty("to", to);
		o.addProperty("m", text);
		return this.sender.send(ws, o.toString());
	}

	/** Celowe wyjście z party: pokój od razu ogłasza to reszcie. Zwykłe rozłączenie (close) nie jest ogłaszane. */
	void sendLeave() {
		WebSocket ws = this.socket;
		if (this.open && ws != null) {
			this.sender.send(ws, "{\"t\":\"leave\"}");
		}
	}

	/** Wyjście z serwera przy działającej grze: relay nie ogłasza rozłączenia (party zostaje na czas powrotu). */
	void sendAway() {
		WebSocket ws = this.socket;
		if (this.open && ws != null) {
			this.sender.send(ws, "{\"t\":\"away\"}");
		}
	}

	/**
	 * A permanent party survives a closed game, a crash and a lost connection. None of these leaves time for a message,
	 * so the relay hears once per connection, in advance, that its end does not mean leaving the party.
	 */
	void stayOnExit() {
		WebSocket ws = this.socket;
		if (this.open && ws != null && ws != this.staying) {
			this.staying = ws;
			this.sendAway();
		}
	}

	/** Następny nick, który relay ogłosił jako wychodzący z party, albo null. */
	String pollLeft() {
		return this.lefts.poll();
	}

	/** Pokój, w którym relay już widzi mnie żywo (odrzucił drugie party), albo null; czyta się raz. */
	String takeConflict() {
		String room = this.conflict;
		this.conflict = null;
		return room;
	}

	/** Następna wiadomość party od członka: {nick, tekst} albo null. */
	String[] pollPm() {
		return this.pms.poll();
	}

	void close() {
		this.generation++;
		WebSocket old = this.socket;
		if (this.open && old != null) {
			// Stary pokój żyje jeszcze chwilę tylko do wysyłania; odbioru z niego już nie czytamy (patrz Listener).
			this.oldSocket = old;
			this.oldMembers = this.members;
			this.oldUntil = System.currentTimeMillis() + RETIRE_MS;
			// Relay przestaje liczyć ten socket jako obecność (nowy pokój nie dostanie 409) i nie ogłasza wyjścia.
			this.sender.send(old, "{\"t\":\"bye\"}");
		}

		this.socket = null;
		this.open = false;
		this.key = "";
		this.inbox = null;
		this.inRoom = java.util.Set.of();
		this.members = java.util.Set.of();
		this.pms.clear();
		this.lastPos = null;
		if (old != null) {
			java.util.concurrent.CompletableFuture.delayedExecutor(RETIRE_MS, java.util.concurrent.TimeUnit.MILLISECONDS).execute(() -> {
				try {
					old.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
				} catch (RuntimeException ignored) {
					// już zamknięte
				}

				if (this.oldSocket == old) {
					this.oldSocket = null;
				}
			});
		}
	}

	/** Nowa paczka pozycji od relaya (albo null, gdy nic się nie zmieniło od ostatniego odczytu). */
	Map<String, Party.Position> poll() {
		Map<String, Party.Position> got = this.inbox;
		this.inbox = null;
		return got;
	}

	/** Wysyła moją pozycję najwyżej raz na sekundę, po ruchu albo co 15 s jako sygnał życia. */
	void send(double x, double y, double z, String dim, long now) {
		WebSocket ws = this.socket;
		if (!this.open || ws == null || now - this.lastSent < SEND_GAP_MS) {
			return;
		}

		double[] last = this.lastPos;
		boolean moved = last == null || (x - last[0]) * (x - last[0]) + (y - last[1]) * (y - last[1]) + (z - last[2]) * (z - last[2]) >= MIN_MOVE_SQ;
		if (!moved && now - this.lastSent < KEEPALIVE_MS) {
			return;
		}

		if (this.lastPos == null) {
			pl.kerf.project.ModLog.log("relay", "first position sent");
		}

		this.lastSent = now;
		this.lastPos = new double[] {x, y, z};
		this.sender.send(ws, String.format(Locale.ROOT, "{\"t\":\"pos\",\"x\":%.2f,\"y\":%.2f,\"z\":%.2f,\"d\":\"%s\"}", x, y, z, dim.replaceAll("[^a-z0-9_]", "")));
	}

	private void connect(Minecraft client, String url, String room) {
		String name = client.getUser().getName();
		UUID id = client.getUser().getProfileId();
		String token = client.getUser().getAccessToken();
		var sessions = client.services().sessionService();
		String base = url.replaceFirst("^http", "ws").replaceAll("/+$", "");
		String sid = HexFormat.of().formatHex(this.random.generateSeed(16));
		this.connecting = true;
		int attempt = this.generation;
		Thread worker = new Thread(() -> {
			try {
				// Konto bez sesji Mojanga (tryb offline) rzuci tu wyjątek: zostaje czat.
				sessions.joinServer(id, token, sid);
				if (attempt != this.generation) {
					this.connecting = false;
					return;
				}

				URI uri = URI.create(base + "/ws?room=" + room + "&name=" + name + "&sid=" + sid);
				this.http.newWebSocketBuilder().buildAsync(uri, new Listener(attempt)).whenComplete((ws, error) -> {
					this.connecting = false;
					if (error != null) {
						this.open = false;
						Throwable cause = error.getCause() != null ? error.getCause() : error;
						if (cause instanceof java.net.http.WebSocketHandshakeException refused && refused.getResponse().statusCode() == 409) {
							this.conflict = refused.getResponse().headers().firstValue("X-Party-Room").orElse("?");
						}

						pl.kerf.project.ModLog.log("relay", "connect failed: " + error);
					}
				});
			} catch (Exception e) {
				this.connecting = false;
				pl.kerf.project.ModLog.log("relay", "joinServer failed: " + e);
			}
		}, "aio-party-relay");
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
			if (this.attempt != PartyRelay.this.generation) {
				ws.sendClose(WebSocket.NORMAL_CLOSURE, "stale");
				return;
			}

			PartyRelay.this.socket = ws;
			PartyRelay.this.open = true;
			pl.kerf.project.ModLog.log("relay", "room open");
			PartyRelay.this.sender.send(ws, "{\"t\":\"hello\"}");
			ws.request(1);
		}

		@Override
		public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
			this.text.append(data);
			if (last) {
				String full = this.text.toString();
				this.text.setLength(0);
				if (this.attempt == PartyRelay.this.generation) {
					PartyRelay.this.parse(full);
				}
			}

			ws.request(1);
			return null;
		}

		@Override
		public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
			this.gone(ws);
			return null;
		}

		@Override
		public void onError(WebSocket ws, Throwable error) {
			this.gone(ws);
		}

		private void gone(WebSocket ws) {
			if (PartyRelay.this.socket == ws) {
				PartyRelay.this.socket = null;
				PartyRelay.this.open = false;
				pl.kerf.project.ModLog.log("relay", "room closed");
			}
		}
	}

	private void parse(String json) {
		try {
			JsonObject root = JsonParser.parseString(json).getAsJsonObject();
			if (root.has("t") && root.get("t").getAsString().equals("pm")) {
				if (this.pms.size() < 200) {
					this.pms.add(new String[] {root.get("from").getAsString(), root.get("m").getAsString()});
				}

				return;
			}

			if (root.has("t") && root.get("t").getAsString().equals("left")) {
				if (this.lefts.size() < 64) {
					this.lefts.add(root.get("name").getAsString());
				}

				return;
			}

			if (root.has("m")) {
				java.util.Set<String> names = new java.util.HashSet<>();
				for (JsonElement e : root.getAsJsonArray("m")) {
					names.add(e.getAsString().toLowerCase(Locale.ROOT));
				}

				if (!names.equals(this.members)) {
					pl.kerf.project.ModLog.log("relay", "members: " + names);
				}

				this.members = names;
			}

			JsonObject players = root.getAsJsonObject("p");
			if (players == null) {
				return;
			}

			long now = System.currentTimeMillis();
			Map<String, Party.Position> got = new HashMap<>();
			java.util.Set<String> seen = new java.util.HashSet<>();
			for (Map.Entry<String, JsonElement> entry : players.entrySet()) {
				JsonArray a = entry.getValue().getAsJsonArray();
				seen.add(entry.getKey().toLowerCase(Locale.ROOT));
				got.put(entry.getKey(), new Party.Position(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), now - a.get(4).getAsLong(), a.get(3).getAsString()));
			}

			if (!seen.equals(this.inRoom)) {
				pl.kerf.project.ModLog.log("relay", "sending positions: " + seen);
			}

			this.inRoom = seen;
			this.inbox = got;
		} catch (RuntimeException ignored) {
			// Zepsuta paczka: pomijamy.
		}
	}
}
