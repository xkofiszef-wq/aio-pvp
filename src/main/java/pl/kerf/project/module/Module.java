package pl.kerf.project.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import pl.kerf.libs.theme.Theme;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.Notifications;

/** Funkcja moda z własnym przełącznikiem i listą ustawień. */
public class Module {
	public final String id;
	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting<?>> settings = new ArrayList<>();
	/** Liczba kolumn na ekranie ustawień modułu. */
	public int columns = 2;
	/** Czy ekran ustawień pokazuje panel podglądu na żywo. */
	public boolean preview = true;
	private final boolean defEnabled;
	private boolean enabled;

	public Module(String id, String name, String description, Category category, boolean defEnabled) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.defEnabled = defEnabled;
		this.enabled = defEnabled;
	}

	protected <S extends Setting<?>> S add(S setting) {
		this.settings.add(setting);
		return setting;
	}

	public boolean on() {
		return this.enabled && this.blockedOn() == null;
	}

	/** Your own choice, also while a server keeps the module off; this is what gets saved. */
	public boolean wanted() {
		return this.enabled;
	}

	/** Name of the server that keeps this module off now (see {@link ServerRules}) or null. */
	public String blockedOn() {
		return ServerRules.blocking(this.id);
	}

	/** Translated description, or the reason why the module is off on this server. */
	public String info() {
		String server = this.blockedOn();
		return server == null ? Lang.t(this.description) : Lang.t("Wyłączone na %s, grozi za to ban").formatted(server);
	}

	/** True (with a notification) when the server you are on keeps this module off. */
	protected boolean refused() {
		if (this.blockedOn() == null) {
			return false;
		}

		Notifications.push(this.name, this.info(), Theme.DANGER);
		return true;
	}

	/** Does nothing while a server keeps the module off, so your choice comes back unchanged. */
	public void setEnabled(boolean enabled) {
		if (this.blockedOn() == null) {
			this.enabled = enabled;
		}
	}

	public void toggle() {
		if (!this.refused()) {
			this.enabled = !this.enabled;
		}
	}

	public void reset() {
		this.enabled = this.defEnabled;
		for (Setting<?> setting : this.settings) {
			setting.reset();
		}
	}

	public JsonObject write() {
		JsonObject json = new JsonObject();
		json.addProperty("enabled", this.enabled);
		for (Setting<?> setting : this.settings) {
			json.add(setting.key, setting.write());
		}

		return json;
	}

	public void read(JsonObject json) {
		if (json.has("enabled")) {
			this.enabled = json.get("enabled").getAsBoolean();
		}

		for (Setting<?> setting : this.settings) {
			JsonElement element = json.get(setting.key);
			if (element != null) {
				try {
					setting.read(element);
				} catch (RuntimeException e) {
					setting.reset();
				}
			}
		}
	}

	public enum Category {
		HUD("HUD"),
		COMBAT("Combat"),
		VISUALS("Visuals"),
		ITEMS("Items"),
		MISC("Misc");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}
}
