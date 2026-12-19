package pl.kerf.project.module;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;

/**
 * Optymalizacja: opcje poprawiające FPS. Każda opcja blokuje się sama, gdy inny zainstalowany mod już robi to samo
 * (dwa mody na tej samej funkcji tylko sobie przeszkadzają); w menu pod opcją stoi wtedy powód.
 * Opcje działają tylko przy włączonym module Optimization.
 */
public final class Optimization extends Module {
	/** Nie rysuje graczy, mobów i przedmiotów schowanych za pełnymi blokami. */
	public final Setting.Bool entityCulling = this.add(new Setting.Bool("entity_culling", "Entity Culling", false)
		.lockedBy(() -> loaded("entityculling")));
	/** Nie buduje i nie rysuje fragmentów świata, które są dalej niż koniec mgły (pod wodą, w lawie, w Netherze). */
	public final Setting.Bool fogOcclusion = this.add(new Setting.Bool("fog_occlusion", "Fog Occlusion", false)
		.lockedBy(() -> loaded("sodium")));
	/** Kontekst OpenGL bez sprawdzania błędów: odrobinę szybszy, ale utrudnia szukanie przyczyn crasha. Wymaga restartu gry. */
	public final Setting.Bool noErrorContext = this.add(new Setting.Bool("no_error_context", "No Error Context (restart)", false)
		.lockedBy(() -> loaded("sodium")));

	/**
	 * Animacje tekstur wysyłają się na GPU tylko dla tych, które widać w widocznych fragmentach świata (szczególnie
	 * ważne przy paczkach tekstur 128x i większych). Zmiana wymaga przebudowy świata, robi ją sam mod.
	 */
	public final Setting.Bool animateOnlyVisible = this.add(new Setting.Bool("animate_only_visible", "Animate Only Visible Textures (beta)", false)
		.lockedBy(() -> loaded("sodium") != null ? loaded("sodium") : brokenWith("vulkanmod")));
	private boolean animateWas;

	/** HUD odświeża się najwyżej 20 razy na sekundę: rysuje się do osobnej tekstury, a w pozostałych klatkach tylko ją wyświetla. Znaczniki i głowy party dalej rysują się co klatkę. */
	public final Setting.Bool hudCaching = this.add(new Setting.Bool("hud_caching", "HUD Caching", false)
		.lockedBy(() -> loaded("exordium")));

	private static final int[] TEXTURE_SIZES = {0, 1, 4, 8, 16, 32};
	/**
	 * Texture Downscaler: tekstury świata (bloki, przedmioty, cząsteczki, byty) większe niż wybrany rozmiar są zmniejszane przy
	 * wczytywaniu. Osobno oryginalne tekstury Minecrafta i osobno tekstury z paczek (także serwerowych). Zmiana przeładowuje tekstury.
	 */
	public final Setting.Mode vanillaTextureSize = this.add(new Setting.Mode("vanilla_texture_size", "Minecraft Texture Size (reloads textures)", 0, "Off", "1x1", "4x4", "8x8", "16x16", "32x32"));
	public final Setting.Mode packTextureSize = this.add(new Setting.Mode("pack_texture_size", "Pack Texture Size (resource and server packs, reloads textures)", 0, "Off", "1x1", "4x4", "8x8", "16x16", "32x32"));
	private boolean texturesInit;
	private int appliedVanilla;
	private int appliedPack;
	private int pendingVanilla;
	private int pendingPack;
	private long pendingSince;

	/** Rozmiar docelowy dla oryginalnych tekstur Minecrafta (0 = bez zmian). Czytane z wątków wczytywania tekstur. */
	public int vanillaSize() {
		return this.on() ? TEXTURE_SIZES[this.vanillaTextureSize.get()] : 0;
	}

	/** Rozmiar docelowy dla tekstur z paczek (0 = bez zmian). */
	public int packSize() {
		return this.on() ? TEXTURE_SIZES[this.packTextureSize.get()] : 0;
	}

	/** Po zmianie opcji rozmiaru tekstur czeka chwilę (klikanie przez kolejne wartości) i przeładowuje tekstury raz. */
	private void reloadTexturesIfNeeded(net.minecraft.client.Minecraft client) {
		int vanilla = this.vanillaSize();
		int pack = this.packSize();
		if (!this.texturesInit) {
			// Pierwsze wczytanie tekstur przy starcie gry już użyło zapisanych ustawień.
			this.texturesInit = true;
			this.appliedVanilla = vanilla;
			this.appliedPack = pack;
			return;
		}

		if (vanilla == this.appliedVanilla && pack == this.appliedPack) {
			this.pendingSince = 0L;
			return;
		}

		long now = System.currentTimeMillis();
		if (this.pendingSince == 0L || vanilla != this.pendingVanilla || pack != this.pendingPack) {
			this.pendingVanilla = vanilla;
			this.pendingPack = pack;
			this.pendingSince = now;
		} else if (now - this.pendingSince > 1500L) {
			this.appliedVanilla = vanilla;
			this.appliedPack = pack;
			this.pendingSince = 0L;
			client.reloadResourcePacks();
		}
	}

	/** Wołane co tick: po zmianie opcji "Animate Only Visible Textures" świat buduje się od nowa, żeby fragmenty miały zapisane tekstury. */
	public void tick(net.minecraft.client.Minecraft client) {
		this.reloadTexturesIfNeeded(client);
		boolean now = this.active(this.animateOnlyVisible);
		if (now != this.animateWas) {
			this.animateWas = now;
			if (client.levelRenderer != null && client.level != null) {
				//? if <26.2 {
				client.levelRenderer.allChanged();
				//?} else {
				/*client.levelExtractor.allChanged();
				*///?}
			}
		}
	}

	public Optimization() {
		super("optimization", "Optimization", "Opcje poprawiające FPS. Opcja, którą robi już inny mod (np. Sodium), jest zablokowana, a pod nią widać dlaczego.", Category.MISC, true);
		this.preview = false;
	}

	/** Powód blokady, gdy zainstalowany jest mod o podanym id, inaczej null. */
	public static String loaded(String modId) {
		return FabricLoader.getInstance().getModContainer(modId)
			.map(ModContainer::getMetadata)
			.map(meta -> Lang.t("Wyłączone: ") + meta.getName() + Lang.t(" już to robi."))
			.orElse(null);
	}

	/** Powód blokady, gdy zainstalowany jest mod, z którym opcja nie działa, inaczej null. */
	public static String brokenWith(String modId) {
		return FabricLoader.getInstance().getModContainer(modId)
			.map(ModContainer::getMetadata)
			.map(meta -> Lang.t("Wyłączone: nie działa z ") + meta.getName() + ".")
			.orElse(null);
	}

	/** Czy dana opcja jest realnie aktywna: moduł włączony i opcja włączona (i niezablokowana). */
	public boolean active(Setting.Bool option) {
		return this.on() && option.on();
	}

	/**
	 * Czy okno ma dostać kontekst bez błędów. Okno powstaje, zanim moduły wczytają ustawienia, więc czytamy plik
	 * konfiguracji bezpośrednio. Zmiana działa po restarcie gry.
	 */
	public static boolean noErrorContextRequested() {
		if (loaded("sodium") != null) {
			return false;
		}

		try {
			Path file = FabricLoader.getInstance().getConfigDir().resolve("aio_pvp.json");
			JsonObject module = JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonObject("optimization");
			return module != null && (!module.has("enabled") || module.get("enabled").getAsBoolean())
				&& module.has("no_error_context") && module.get("no_error_context").getAsBoolean();
		} catch (Exception e) {
			return false;
		}
	}
}
