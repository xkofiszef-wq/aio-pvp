package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Notatki party: każdy członek może dodać notatkę. Zmieniać ją może autor, leader i osoby, którym autor dał dostęp; usunąć
 * i rozdawać dostęp może autor i leader. Zadania ("- [ ] ...") odhacza każdy. Notatki idą zwykłymi wiadomościami party,
 * więc dłuższy tekst jest dzielony na kawałki po ok. 170 znaków.
 *
 * Wiadomości: "nt id czas nr ile dane" (kawałek notatki: "autor|osoby,z,dostępem" + "\n" + tekst w base64), "nd id"
 * (usunięcie) i "nc id linia 0|1" (odhaczenie zadania). Przypięcie notatki na ekran jest tylko twoje i nie idzie do party.
 */
public final class PartyNotes {
	public static final int MAX_CHARS = 600;
	private static final int CHUNK = 170;
	private static final int MAX_CHUNKS = 8;
	public static final String TASK_OPEN = "- [ ] ";
	public static final String TASK_DONE = "- [x] ";

	public static final class Note {
		public final String id;
		public final String author;
		public String text;
		public long updated;
		/** Osoby, którym autor dał prawo zmieniania notatki. */
		public final Set<String> editors = new LinkedHashSet<>();
		/** Notatka osobista (stworzona bez party): widzisz ją tylko ty, nie idzie do party i zostaje po wyjściu z gry. */
		public boolean local;

		Note(String id, String author, String text, long updated) {
			this.id = id;
			this.author = author;
			this.text = text;
			this.updated = updated;
		}

		/** Pierwsza niepusta linia bez znaczników formatowania i bez kratki zadania (tytuł na liście). */
		public String title() {
			for (String line : this.text.split("\n")) {
				String plain = plain(line).strip();
				if (!plain.isEmpty()) {
					return plain;
				}
			}

			return "";
		}

		/** Ile zadań jest odhaczonych i ile ich jest w ogóle: {zrobione, wszystkie}. */
		public int[] tasks() {
			int done = 0;
			int all = 0;
			for (String line : this.text.split("\n")) {
				if (line.startsWith(TASK_DONE)) {
					done++;
					all++;
				} else if (line.startsWith(TASK_OPEN)) {
					all++;
				}
			}

			return new int[] {done, all};
		}
	}

	/** Notatka tylko do podglądu (edytor HUD), poza party. */
	public static Note example(String text) {
		return new Note("000000", "Steve", text, 0L);
	}

	private final Party party;
	/** Najnowsza na górze. */
	private final List<Note> notes = new ArrayList<>();
	private final Set<String> pinned = new LinkedHashSet<>();
	/** Notatki usunięte przez ciebie (ostatnie 100): kto wróci po nieobecności, dostanie o nich informację. */
	private final Set<String> deleted = new LinkedHashSet<>();
	/** Kawałki notatek w drodze: "nadawca|id|czas" -> kawałki. */
	private final Map<String, String[]> incoming = new HashMap<>();

	PartyNotes(Party party) {
		this.party = party;
	}

	/** Tekst bez znaczników ** __ {#kolor} {/} i bez kratki zadania. */
	public static String plain(String line) {
		String text = line.startsWith(TASK_OPEN) || line.startsWith(TASK_DONE) ? line.substring(TASK_OPEN.length()) : line;
		return text.replace("**", "").replace("__", "").replaceAll("\\{#[0-9A-Fa-f]{6}}|\\{/}", "");
	}

	public List<Note> all() {
		this.loadLocal();
		return Collections.unmodifiableList(this.notes);
	}

	public Note get(String id) {
		this.loadLocal();
		for (Note note : this.notes) {
			if (note.id.equals(id)) {
				return note;
			}
		}

		return null;
	}

	/** Zmieniać treść: autor, leader i osoby z dostępem. */
	public boolean canEdit(Note note) {
		String me = this.party.meName();
		return this.canManage(note) || note.editors.stream().anyMatch(name -> name.equalsIgnoreCase(me));
	}

	/** Usuwać notatkę i rozdawać dostęp: autor i leader (osobistą zawsze ty). */
	public boolean canManage(Note note) {
		String me = this.party.meName();
		return note.local || note.author.equalsIgnoreCase(me) || this.party.isLeaderName(me);
	}

	/** Daje albo zabiera osobie prawo zmieniania notatki (tylko autor i leader). */
	public void setEditor(Note note, String name, boolean allowed) {
		if (note.local || !this.canManage(note) || name.equalsIgnoreCase(note.author)) {
			return;
		}

		boolean changed = allowed ? note.editors.add(name) : note.editors.removeIf(editor -> editor.equalsIgnoreCase(name));
		if (changed) {
			note.updated = Math.max(System.currentTimeMillis(), note.updated + 1);
			this.send(note, null);
			this.party.changed();
		}
	}

	public boolean isPinned(Note note) {
		return this.pinned.contains(note.id);
	}

	/** Przypięte na ekran (element HUD "Notes"), w kolejności przypinania. */
	public List<Note> pinnedNotes() {
		List<Note> out = new ArrayList<>();
		for (String id : this.pinned) {
			Note note = this.get(id);
			if (note != null) {
				out.add(note);
			}
		}

		return out;
	}

	public void togglePin(Note note) {
		if (!this.pinned.remove(note.id)) {
			this.pinned.add(note.id);
		}

		this.changed(note);
	}

	/** Bez party powstaje notatka osobista, w party wspólna dla całego party. */
	public Note create(String text) {
		String clean = clamp(text);
		if (clean.isBlank()) {
			return null;
		}

		String id;
		do {
			id = Long.toString(ThreadLocalRandom.current().nextLong(36L * 36 * 36 * 36 * 36, 36L * 36 * 36 * 36 * 36 * 36), 36);
		} while (this.get(id) != null);

		Note note = new Note(id, this.party.meName(), clean, System.currentTimeMillis());
		note.local = !this.party.inParty();
		this.notes.addFirst(note);
		this.send(note, null);
		this.changed(note);
		return note;
	}

	public void edit(Note note, String text) {
		String clean = clamp(text);
		if (!this.canEdit(note) || clean.isBlank() || clean.equals(note.text)) {
			return;
		}

		note.text = clean;
		note.updated = Math.max(System.currentTimeMillis(), note.updated + 1);
		this.send(note, null);
		this.changed(note);
	}

	public void delete(Note note) {
		if (!this.canManage(note)) {
			return;
		}

		this.notes.remove(note);
		this.pinned.remove(note.id);
		if (!note.local) {
			this.remember(note.id);
			this.party.toOthers("nd " + note.id);
		}

		this.changed(note);
	}

	/** Odhacza albo odznacza zadanie w danej linii (każdy członek może). */
	public void toggleTask(Note note, int line) {
		Boolean done = this.setTask(note, line, null);
		if (done != null) {
			if (!note.local) {
				this.party.toOthers("nc " + note.id + " " + line + " " + (done ? "1" : "0"));
			}

			this.changed(note);
		}
	}

	/** Zmiana notatki: wspólna zapisuje się razem ze stałym party, osobista od razu do ustawień. */
	private void changed(Note note) {
		this.party.changed();
		if (note.local) {
			this.saveLocal();
		}
	}

	private boolean localLoaded;

	/** Notatki osobiste (i ich przypięcie) czytane raz z ustawień, przy pierwszym użyciu. */
	private void loadLocal() {
		if (this.localLoaded) {
			return;
		}

		this.localLoaded = true;
		String json = this.party.personalNotes();
		if (json.isBlank()) {
			return;
		}

		try {
			JsonObject root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
			for (JsonElement element : root.getAsJsonArray("list")) {
				JsonObject o = element.getAsJsonObject();
				Note note = new Note(o.get("id").getAsString(), o.get("a").getAsString(), clamp(o.get("t").getAsString()), o.get("u").getAsLong());
				note.local = true;
				this.notes.add(note);
			}

			if (root.has("pinned")) {
				root.getAsJsonArray("pinned").forEach(id -> this.pinned.add(id.getAsString()));
			}
		} catch (RuntimeException e) {
			// Zepsuty zapis: zaczynamy bez notatek osobistych (następny zapis go nadpisze).
		}
	}

	private void saveLocal() {
		JsonObject root = new JsonObject();
		JsonArray list = new JsonArray();
		JsonArray pins = new JsonArray();
		for (Note note : this.notes) {
			if (note.local) {
				JsonObject o = new JsonObject();
				o.addProperty("id", note.id);
				o.addProperty("a", note.author);
				o.addProperty("t", note.text);
				o.addProperty("u", note.updated);
				list.add(o);
				if (this.pinned.contains(note.id)) {
					pins.add(note.id);
				}
			}
		}

		root.add("list", list);
		root.add("pinned", pins);
		this.party.savePersonalNotes(list.isEmpty() ? "" : root.toString());
	}

	/** Ustawia stan zadania (null = odwróć); zwraca nowy stan albo null, gdy w tej linii nie ma zadania. */
	private Boolean setTask(Note note, int line, Boolean done) {
		String[] lines = note.text.split("\n", -1);
		if (line < 0 || line >= lines.length) {
			return null;
		}

		boolean isDone = lines[line].startsWith(TASK_DONE);
		if (!isDone && !lines[line].startsWith(TASK_OPEN)) {
			return null;
		}

		boolean next = done == null ? !isDone : done;
		lines[line] = (next ? TASK_DONE : TASK_OPEN) + lines[line].substring(TASK_OPEN.length());
		note.text = String.join("\n", lines);
		return next;
	}

	private static String clamp(String text) {
		String clean = text.replace("\r", "").replace("\t", " ");
		return clean.length() > MAX_CHARS ? clean.substring(0, MAX_CHARS) : clean;
	}

	private void remember(String id) {
		this.deleted.add(id);
		while (this.deleted.size() > 100) {
			this.deleted.remove(this.deleted.iterator().next());
		}
	}

	/** Wszystkie notatki do jednej osoby (nowy członek, powrót do stałego party) i usunięcia, które mogła przegapić. */
	void sendAll(String to) {
		for (Note note : this.notes) {
			this.send(note, to);
		}

		this.deleted.forEach(id -> this.party.sendTo(to, "nd " + id));
	}

	/** Ktoś wrócił po nieobecności: dostaje twoje notatki i twoje usunięcia (resztę dośle ich autor albo leader). */
	void syncTo(String to) {
		String me = this.party.meName();
		for (Note note : this.notes) {
			if (note.author.equalsIgnoreCase(me)) {
				this.send(note, to);
			}
		}

		this.deleted.forEach(id -> this.party.sendTo(to, "nd " + id));
	}

	/** Notatka w kawałkach do jednej osoby albo (to == null) do całego party. */
	private void send(Note note, String to) {
		if (note.local) {
			return;
		}

		String header = note.author + (note.editors.isEmpty() ? "" : "|" + String.join(",", note.editors));
		String data = Party.encode(header + "\n" + note.text);
		int total = Math.max(1, (data.length() + CHUNK - 1) / CHUNK);
		for (int i = 0; i < total; i++) {
			String chunk = data.substring(i * CHUNK, Math.min(data.length(), (i + 1) * CHUNK));
			String payload = "nt " + note.id + " " + note.updated + " " + i + " " + total + " " + chunk;
			if (to == null) {
				this.party.toOthers(payload);
			} else {
				this.party.sendTo(to, payload);
			}
		}
	}

	void receive(String from, String[] p) {
		try {
			switch (p[0]) {
				case "nt" -> this.receiveChunk(from, p);
				case "nd" -> {
					Note note = p.length > 1 ? this.get(p[1]) : null;
					if (note != null && !note.local && (note.author.equalsIgnoreCase(from) || this.party.isLeaderName(from))) {
						this.notes.remove(note);
						this.pinned.remove(note.id);
						this.remember(note.id);
						this.party.changed();
					}
				}
				case "nc" -> {
					Note note = p.length > 3 ? this.get(p[1]) : null;
					if (note != null && !note.local && this.setTask(note, Integer.parseInt(p[2]), p[3].equals("1")) != null) {
						this.party.changed();
					}
				}
				default -> { }
			}
		} catch (RuntimeException ignored) {
			// Zepsuta wiadomość: pomijamy.
		}
	}

	private void receiveChunk(String from, String[] p) {
		if (p.length < 6 || !p[1].matches("[a-z0-9]{6}")) {
			return;
		}

		long updated = Long.parseLong(p[2]);
		int index = Integer.parseInt(p[3]);
		int total = Integer.parseInt(p[4]);
		if (total < 1 || total > MAX_CHUNKS || index < 0 || index >= total || p[5].length() > CHUNK) {
			return;
		}

		String key = from.toLowerCase(java.util.Locale.ROOT) + "|" + p[1] + "|" + updated;
		String[] parts = this.incoming.computeIfAbsent(key, k -> new String[total]);
		if (parts.length != total) {
			return;
		}

		parts[index] = p[5];
		for (String part : parts) {
			if (part == null) {
				return;
			}
		}

		this.incoming.remove(key);
		String decoded = Party.decode(String.join("", parts));
		int split = decoded.indexOf('\n');
		if (split <= 0) {
			return;
		}

		String header = decoded.substring(0, split);
		int bar = header.indexOf('|');
		String author = bar < 0 ? header : header.substring(0, bar);
		List<String> editors = new ArrayList<>();
		if (bar >= 0) {
			for (String name : header.substring(bar + 1).split(",")) {
				if (name.matches("[A-Za-z0-9_]{1,16}")) {
					editors.add(name);
				}
			}
		}

		String text = clamp(decoded.substring(split + 1));
		boolean fromLeader = this.party.isLeaderName(from);
		if (this.deleted.contains(p[1])) {
			// Usunięta notatka nie wraca od kogoś, kto nie dostał jeszcze informacji o usunięciu.
			return;
		}

		Note existing = this.get(p[1]);
		if (existing != null && existing.local) {
			return;
		}

		if (existing == null) {
			// Nową notatkę przyjmujemy od jej autora albo od leadera (który przesyła notatki nowym członkom).
			if (!author.equalsIgnoreCase(from) && !fromLeader || !author.matches("[A-Za-z0-9_]{1,16}")) {
				return;
			}

			Note note = new Note(p[1], author, text, updated);
			note.editors.addAll(editors);
			this.notes.add(note);
			this.notes.sort((a, b) -> Long.compare(b.updated, a.updated));
		} else {
			boolean manager = existing.author.equalsIgnoreCase(from) || fromLeader;
			boolean editor = existing.editors.stream().anyMatch(name -> name.equalsIgnoreCase(from));
			if (!manager && !editor || updated <= existing.updated) {
				return;
			}

			existing.text = text;
			existing.updated = updated;
			// Listę osób z dostępem zmienia tylko autor i leader.
			if (manager) {
				existing.editors.clear();
				existing.editors.addAll(editors);
			}
		}

		this.party.changed();
	}

	/** Koniec party: znikają notatki party, osobiste (i ich przypięcie) zostają. */
	void clear() {
		this.loadLocal();
		this.notes.removeIf(note -> !note.local);
		this.pinned.removeIf(id -> this.notes.stream().noneMatch(note -> note.id.equals(id)));
		this.incoming.clear();
		this.deleted.clear();
	}

	JsonObject save() {
		JsonObject root = new JsonObject();
		JsonArray list = new JsonArray();
		for (Note note : this.notes) {
			if (note.local) {
				continue;
			}

			JsonObject o = new JsonObject();
			o.addProperty("id", note.id);
			o.addProperty("a", note.author);
			o.addProperty("t", note.text);
			o.addProperty("u", note.updated);
			JsonArray editors = new JsonArray();
			note.editors.forEach(editors::add);
			o.add("e", editors);
			list.add(o);
		}

		JsonArray pins = new JsonArray();
		this.pinned.forEach(pins::add);
		JsonArray gone = new JsonArray();
		this.deleted.forEach(gone::add);
		root.add("list", list);
		root.add("pinned", pins);
		root.add("deleted", gone);
		return root;
	}

	void load(JsonObject root) {
		this.clear();
		if (root.has("list")) {
			for (JsonElement element : root.getAsJsonArray("list")) {
				JsonObject o = element.getAsJsonObject();
				Note note = new Note(o.get("id").getAsString(), o.get("a").getAsString(), clamp(o.get("t").getAsString()), o.get("u").getAsLong());
				if (o.has("e")) {
					o.getAsJsonArray("e").forEach(name -> note.editors.add(name.getAsString()));
				}

				this.notes.add(note);
			}
		}

		if (root.has("deleted")) {
			root.getAsJsonArray("deleted").forEach(id -> this.deleted.add(id.getAsString()));
		}

		if (root.has("pinned")) {
			for (JsonElement element : root.getAsJsonArray("pinned")) {
				this.pinned.add(element.getAsString());
			}
		}
	}
}
