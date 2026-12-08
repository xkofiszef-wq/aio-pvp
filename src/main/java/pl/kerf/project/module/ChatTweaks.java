package pl.kerf.project.module;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
//? if <26.1.2 {
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
//?} else {
/*import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvents;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;

/**
 * Usprawnienia czatu: godzina przed wiadomością, łączenie powtórzonych wiadomości w jedną z licznikiem (x2, x3...)
 * i wyróżnienie wiadomości z twoim nickiem (pasek w kolorze przy wiadomości i dźwięk). Wszystko po stronie klienta.
 */
public final class ChatTweaks extends Module {
	private static final DateTimeFormatter[] FORMATS = {
		DateTimeFormatter.ofPattern("HH:mm"), DateTimeFormatter.ofPattern("HH:mm:ss"), DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
	};
	/** Znaki, które po nicku oznaczają, że to nadawca wiadomości (np. "<Nick> hej", "Nick: hej", "[VIP] Nick » hej"). */
	private static final Pattern SENDER_TAIL = Pattern.compile("^[\\]>)]*\\s*[:>»|→]");

	public final Setting.Bool timestamps = this.add(new Setting.Bool("timestamps", "Godzina przy wiadomości", true));
	public final Setting.Mode timeFormat = this.add(new Setting.Mode("time_format", "Format godziny", 0, "14:05", "14:05:09", "2:05 PM"));
	public final Setting.Color timeColor = this.add(new Setting.Color("time_color", "Kolor godziny", 0xFF808080, false));
	public final Setting.Bool stack = this.add(new Setting.Bool("stack", "Łącz powtórzone wiadomości", true));
	public final Setting.Bool mentions = this.add(new Setting.Bool("mentions", "Wyróżniaj wzmianki", true));
	public final Setting.Str keywords = this.add(new Setting.Str("keywords", "Dodatkowe słowa (po przecinku)", ""));
	public final Setting.Color mentionColor = this.add(new Setting.Color("mention_color", "Kolor wzmianki", 0xFFFFAA00, false));
	public final Setting.Mode mentionSound = this.add(new Setting.Mode("mention_sound", "Dźwięk wzmianki", 1, "Wyłączony", "Ding", "Pling"));

	/** Tekst ostatniej wiadomości (bez godziny i licznika) i ile razy z rzędu przyszła. */
	private String lastKey;
	private int count;
	/** Wpis w historii czatu, który pokazuje ostatnią wiadomość; tylko jego wolno podmienić przy powtórce. */
	private GuiMessage lastEntry;
	private String patternSource;
	private Pattern pattern;

	ChatTweaks() {
		super("chat_tweaks", "Chat Tweaks", "Godzina przy wiadomościach, łączenie powtórek (x2) i wyróżnianie wiadomości z twoim nickiem.", Category.MISC, false);
	}

	/** Wynik przeróbki wiadomości: co pokazać, z jakim tagiem i czy najpierw usunąć poprzedni wpis (powtórka). */
	public record Result(Component message, GuiMessageTag tag, boolean replaceLast) {
	}

	/**
	 * Wołane przed dodaniem wiadomości do czatu. {@code newest} to najnowszy wpis w historii (albo null).
	 * Zawsze zwraca wynik, nawet bez zmian: wpis musi przejść przez {@link #added}, żeby następna powtórka go znalazła.
	 */
	public Result process(Component message, GuiMessageTag tag, GuiMessage newest) {
		String key = message.getString();
		boolean repeat = this.stack.on() && newest != null && newest == this.lastEntry && key.equals(this.lastKey);
		this.count = repeat ? this.count + 1 : 1;
		this.lastKey = key;

		boolean mention = this.mentions.on() && this.isMention(key);
		if (mention && !repeat) {
			this.playSound();
		}

		MutableComponent out = Component.empty();
		if (this.timestamps.on()) {
			out.append(Component.literal("[" + LocalTime.now().format(FORMATS[Math.min(this.timeFormat.get(), FORMATS.length - 1)]) + "] ")
				.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(this.timeColor.rgb()))));
		}

		out.append(message);
		if (this.count > 1) {
			out.append(Component.literal(" (x" + this.count + ")").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xAAAAAA))));
		}

		GuiMessageTag outTag = mention ? new GuiMessageTag(this.mentionColor.rgb(), null, Component.literal(Lang.t("Wzmianka")), "Mention") : tag;
		return new Result(out, outTag, repeat);
	}

	/** Zapamiętuje wpis, który właśnie trafił do historii, żeby następna powtórka mogła go podmienić. */
	public void added(GuiMessage entry) {
		this.lastEntry = entry;
	}

	/** Usuwa najnowszą wiadomość z listy linii czatu (linie najnowszej wiadomości są na początku listy). */
	public static void removeNewestLines(List<GuiMessage.Line> lines) {
		if (lines.isEmpty()) {
			return;
		}

		lines.remove(0);
		while (!lines.isEmpty() && !lines.get(0).endOfEntry()) {
			lines.remove(0);
		}
	}

	boolean isMention(String text) {
		Pattern words = this.pattern();
		if (words == null) {
			return false;
		}

		Matcher matcher = words.matcher(text);
		int found = 0;
		boolean sender = false;
		while (matcher.find()) {
			if (found++ == 0) {
				sender = SENDER_TAIL.matcher(text.substring(matcher.end())).find();
			}
		}

		// Jedyne wystąpienie nicku to nadawca: to twoja własna wiadomość, nie wzmianka.
		return found > 1 || found == 1 && !sender;
	}

	private Pattern pattern() {
		Minecraft client = Minecraft.getInstance();
		String name = client.getUser() == null ? "" : client.getUser().getName();
		String source = name + "," + this.keywords.get();
		if (!source.equals(this.patternSource)) {
			this.patternSource = source;
			List<String> parts = new ArrayList<>();
			for (String word : source.split(",")) {
				String trimmed = word.trim();
				if (!trimmed.isEmpty()) {
					parts.add(Pattern.quote(trimmed));
				}
			}

			this.pattern = parts.isEmpty() ? null
				: Pattern.compile("(?<![A-Za-z0-9_])(?:" + String.join("|", parts) + ")(?![A-Za-z0-9_])", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
		}

		return this.pattern;
	}

	private void playSound() {
		Minecraft client = Minecraft.getInstance();
		if (this.mentionSound.is(1)) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F));
		} else if (this.mentionSound.is(2)) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5F));
		}
	}
}
