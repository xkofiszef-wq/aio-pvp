package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import pl.kerf.project.Lang;

/**
 * Screeny party. Obrazek nie zmieści się w wiadomościach czatu (setki wiadomości), więc po kliknięciu "Wyślij" mod wrzuca go
 * na catbox.moe (darmowy hosting bez konta), a do party idzie tylko krótki kod pliku: "ss abc123.png". Pozostali pobierają
 * obrazek dopiero, gdy otworzą go w menu party. Każdy, kto zna losowy link, może go zobaczyć, o czym ekran ostrzega przed wysłaniem.
 */
public final class PartyShots {
	private static final String UPLOAD_URL = "https://catbox.moe/user/api.php";
	private static final String FILES_URL = "https://files.catbox.moe/";
	private static final int MAX_SHOTS = 30;
	private static final int MAX_BYTES = 12 * 1024 * 1024;
	private static final int MAX_SIDE = 1920;
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();

	public record Shot(String from, String file, long time) {
	}

	/** Obrazek w pamięci: tekstura i jej rozmiar. */
	public record Image(Identifier texture, int width, int height) {
	}

	public enum Status { NONE, LOADING, READY, FAILED }

	private final Party party;
	private final List<Shot> shots = new ArrayList<>();
	private final Map<String, Image> images = new HashMap<>();
	private final Map<String, Status> status = new HashMap<>();
	/** Gotowe obrazki z wątku w tle, do zarejestrowania jako tekstury w wątku gry. */
	private final Map<String, NativeImage> ready = Collections.synchronizedMap(new HashMap<>());
	private final Map<String, Boolean> failed = Collections.synchronizedMap(new HashMap<>());
	private volatile String uploadState = "";
	private volatile boolean uploading;
	private volatile String uploaded;

	PartyShots(Party party) {
		this.party = party;
	}

	public List<Shot> all() {
		return Collections.unmodifiableList(this.shots);
	}

	public boolean uploading() {
		return this.uploading;
	}

	/** Ostatni komunikat wysyłania ("Wysyłanie...", błąd) albo pusty tekst. */
	public String uploadState() {
		return this.uploadState;
	}

	public Status status(String file) {
		return this.status.getOrDefault(file, Status.NONE);
	}

	public Image image(String file) {
		return this.images.get(file);
	}

	/** Wysyła plik z dysku: zmniejsza do 1920 px, zapisuje jako PNG i wrzuca na catbox.moe w tle. */
	public void upload(Path source) {
		if (this.uploading || !this.party.inParty()) {
			return;
		}

		this.uploading = true;
		this.uploadState = Lang.t("Wysyłanie screena...");
		CompletableFuture.runAsync(() -> {
			try {
				byte[] png = toPng(source);
				String file = post(png);
				// Własny screen od razu jest gotowy do oglądania, bez pobierania.
				this.ready.put(file, NativeImage.read(new ByteArrayInputStream(png)));
				this.uploaded = file;
				this.uploadState = "";
			} catch (IOException | InterruptedException | RuntimeException e) {
				this.uploadState = Lang.t("Nie udało się wysłać screena: ") + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
				pl.kerf.project.ModLog.log("shots", "upload failed: " + e);
			} finally {
				this.uploading = false;
			}
		});
	}

	/** Wysyła plik z dysku znajomemu: wrzuca na catbox.moe, a znajomy dostaje przez serwer tylko nazwę pliku. */
	public void uploadToFriend(Path source, String friendUuid) {
		if (this.uploading) {
			return;
		}

		this.uploading = true;
		this.uploadState = Lang.t("Wysyłanie screena...");
		CompletableFuture.runAsync(() -> {
			try {
				String file = post(toPng(source));
				this.party.friends().shot(friendUuid, file);
				this.uploadState = Lang.t("Screen wysłany");
			} catch (IOException | InterruptedException | RuntimeException e) {
				this.uploadState = Lang.t("Nie udało się wysłać screena: ") + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
				pl.kerf.project.ModLog.log("shots", "friend upload failed: " + e);
			} finally {
				this.uploading = false;
			}
		});
	}

	/** Zaczyna pobieranie screena (tylko pliki z catbox.moe o znanym kształcie nazwy). */
	public void load(String file) {
		if (this.status(file) != Status.NONE && this.status(file) != Status.FAILED || !validFile(file)) {
			return;
		}

		this.status.put(file, Status.LOADING);
		CompletableFuture.runAsync(() -> {
			try {
				HttpRequest request = HttpRequest.newBuilder(URI.create(FILES_URL + file)).timeout(Duration.ofSeconds(30))
					.header("User-Agent", "AIO-PvP-mod").GET().build();
				HttpResponse<InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
				if (response.statusCode() != 200) {
					throw new IOException("HTTP " + response.statusCode());
				}

				byte[] bytes;
				try (InputStream in = response.body()) {
					bytes = in.readNBytes(MAX_BYTES + 1);
				}

				if (bytes.length > MAX_BYTES) {
					throw new IOException("too big");
				}

				this.ready.put(file, NativeImage.read(new ByteArrayInputStream(bytes)));
			} catch (IOException | InterruptedException | RuntimeException e) {
				this.failed.put(file, true);
				pl.kerf.project.ModLog.log("shots", "download " + file + " failed: " + e);
			}
		});
	}

	/** Co tick: rejestruje pobrane obrazki jako tekstury i rozsyła kod świeżo wysłanego screena. */
	void tick(Minecraft client) {
		String file = this.uploaded;
		if (file != null) {
			this.uploaded = null;
			this.party.toOthers("ss " + file);
			this.add(new Shot(this.party.meName(), file, System.currentTimeMillis()));
		}

		synchronized (this.ready) {
			for (Map.Entry<String, NativeImage> entry : this.ready.entrySet()) {
				NativeImage image = entry.getValue();
				Identifier id = Identifier.fromNamespaceAndPath("aio_pvp", "party_shot/" + entry.getKey().replace('.', '_'));
				client.getTextureManager().register(id, new DynamicTexture(() -> "AIO PvP party screenshot", image));
				this.images.put(entry.getKey(), new Image(id, image.getWidth(), image.getHeight()));
				this.status.put(entry.getKey(), Status.READY);
			}

			this.ready.clear();
		}

		synchronized (this.failed) {
			for (String failedFile : this.failed.keySet()) {
				this.status.put(failedFile, Status.FAILED);
			}

			this.failed.clear();
		}
	}

	void receive(String from, String[] p) {
		if (p.length < 2 || !validFile(p[1])) {
			return;
		}

		if (p[0].equals("sd")) {
			// Usunięcie działa tylko od autora screena albo leadera.
			for (Shot shot : new ArrayList<>(this.shots)) {
				if (shot.file().equals(p[1]) && (shot.from().equalsIgnoreCase(from) || this.party.isLeaderName(from))) {
					this.drop(shot);
				}
			}

			return;
		}

		if (this.shots.stream().anyMatch(shot -> shot.file().equals(p[1]))) {
			return;
		}

		this.add(new Shot(from, p[1], System.currentTimeMillis()));
		this.party.inform(from + Lang.t(" wysłał screena (menu party, zakładka Screeny)."));
	}

	private void add(Shot shot) {
		this.shots.addFirst(shot);
		while (this.shots.size() > MAX_SHOTS) {
			Shot removed = this.shots.removeLast();
			this.release(removed.file());
		}

		this.party.changed();
	}

	/** Autor screena i leader usuwają go u całego party; pozostali tylko u siebie. */
	public boolean canDelete(Shot shot) {
		String me = this.party.meName();
		return shot.from().equalsIgnoreCase(me) || this.party.isLeaderName(me);
	}

	public void remove(Shot shot) {
		if (this.canDelete(shot) && this.party.inParty()) {
			this.party.toOthers("sd " + shot.file());
			pl.kerf.project.ModLog.log("shots", "delete for party " + shot.file());
		}

		this.drop(shot);
	}

	private void drop(Shot shot) {
		this.shots.remove(shot);
		this.release(shot.file());
		this.party.changed();
	}

	/** Wszystkie screeny do jednej osoby (nowy członek, powrót do stałego party); od najstarszego, żeby kolejność się zgadzała. */
	void sendAll(String to) {
		for (int i = Math.min(this.shots.size(), 10) - 1; i >= 0; i--) {
			this.party.sendTo(to, "ss " + this.shots.get(i).file());
		}
	}

	private void release(String file) {
		Image image = this.images.remove(file);
		this.status.remove(file);
		if (image != null) {
			Minecraft.getInstance().getTextureManager().release(image.texture());
		}
	}

	void clear() {
		for (String file : new ArrayList<>(this.images.keySet())) {
			this.release(file);
		}

		this.shots.clear();
		this.status.clear();
	}

	JsonArray save() {
		JsonArray array = new JsonArray();
		for (Shot shot : this.shots) {
			JsonObject o = new JsonObject();
			o.addProperty("f", shot.from());
			o.addProperty("n", shot.file());
			o.addProperty("t", shot.time());
			array.add(o);
		}

		return array;
	}

	void load(JsonArray array) {
		this.clear();
		for (JsonElement element : array) {
			JsonObject o = element.getAsJsonObject();
			String file = o.get("n").getAsString();
			if (validFile(file)) {
				this.shots.add(new Shot(o.get("f").getAsString(), file, o.get("t").getAsLong()));
			}
		}
	}

	/** Nazwa pliku z catbox.moe: 6 znaków i .png (mod zawsze wysyła PNG). Nic innego nie jest pobierane. */
	public static boolean validFile(String file) {
		return file.matches("[a-z0-9]{6}\\.png");
	}

	/** Dowolny obrazek (PNG, JPG) jako PNG, najwyżej 1920 px na dłuższym boku. */
	private static byte[] toPng(Path source) throws IOException {
		if (Files.size(source) > 40L * 1024 * 1024) {
			throw new IOException(Lang.t("plik jest za duży"));
		}

		BufferedImage image = ImageIO.read(source.toFile());
		if (image == null) {
			throw new IOException(Lang.t("to nie jest obrazek"));
		}

		int w = image.getWidth();
		int h = image.getHeight();
		double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(w, h));
		if (scale < 1.0 || image.getType() != BufferedImage.TYPE_INT_ARGB) {
			int nw = Math.max(1, (int) Math.round(w * scale));
			int nh = Math.max(1, (int) Math.round(h * scale));
			BufferedImage scaled = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
			java.awt.Graphics2D g = scaled.createGraphics();
			g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(image, 0, 0, nw, nh, null);
			g.dispose();
			image = scaled;
		}

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "png", out);
		if (out.size() > MAX_BYTES) {
			throw new IOException(Lang.t("plik jest za duży"));
		}

		return out.toByteArray();
	}

	/** Wysyła PNG na catbox.moe (formularz multipart) i zwraca nazwę pliku z odpowiedzi. */
	private static String post(byte[] png) throws IOException, InterruptedException {
		String boundary = "----aio" + Long.toHexString(ThreadLocalRandom.current().nextLong());
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"reqtype\"\r\n\r\nfileupload\r\n").getBytes(StandardCharsets.UTF_8));
		body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"fileToUpload\"; filename=\"screenshot.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		body.write(png);
		body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
		HttpRequest request = HttpRequest.newBuilder(URI.create(UPLOAD_URL)).timeout(Duration.ofSeconds(60))
			.header("User-Agent", "AIO-PvP-mod")
			.header("Content-Type", "multipart/form-data; boundary=" + boundary)
			.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build();
		HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
		String text = response.body().strip();
		if (response.statusCode() != 200 || !text.startsWith(FILES_URL)) {
			throw new IOException("catbox: " + (text.length() > 80 ? text.substring(0, 80) : text));
		}

		String file = text.substring(FILES_URL.length());
		if (!validFile(file)) {
			throw new IOException("catbox: " + file);
		}

		return file;
	}
}
