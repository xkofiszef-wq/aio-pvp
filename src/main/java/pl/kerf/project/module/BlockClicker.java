package pl.kerf.project.module;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import pl.kerf.project.config.Setting;
import pl.kerf.project.mixin.MinecraftDelayAccessor;

/**
 * Auto Clicker (tylko bloki): z trzymanym prawym przyciskiem myszy stawia bloki z wybraną liczbą kliknięć na sekundę.
 * Nie wysyła nic ponad zwykłe użycie przedmiotu: skraca (albo wydłuża) przerwę, którą gra robi między kolejnymi
 * postawieniami przy trzymanym przycisku (4 ticki, czyli 5 bloków na sekundę). Zabroniony na części serwerów, więc działa
 * jak każdy {@link RiskyModule} (ostrzeżenie, blokada do restartu).
 *
 * Exclude lista: bloki, których auto clicker nie przyspiesza (stawiają się w zwykłym tempie gry), domyślnie bloki do PvP jak
 * pajęczyna, TNT czy respawn anchor. Wiadra z wodą i lawą nie są blokami, więc i tak nigdy nie są przyspieszane.
 */
public final class BlockClicker extends RiskyModule {
	public final Setting.Num cps = this.add(new Setting.Num("cps", "Kliknięcia na sekundę", 10.0, 1.0, 20.0, 1.0, ""));
	public final Setting.Bool useExclude = this.add(new Setting.Bool("exclude_on", "Exclude lista (nie przyspieszaj tych bloków)", true));
	/** Domyślna exclude lista: bloki do PvP, których nie chcesz stawiać seriami. */
	public static final String DEFAULT_EXCLUDE = String.join(",", "minecraft:cobweb", "minecraft:tnt", "minecraft:respawn_anchor", "minecraft:glowstone",
		"minecraft:powder_snow_bucket", "minecraft:scaffolding", "minecraft:ladder");
	/** Id itemów bloków po przecinku (edytor: {@link pl.kerf.project.gui.BlockExcludeScreen}). */
	public final Setting.Str exclude = this.add(new Setting.Str("exclude", "Exclude lista", DEFAULT_EXCLUDE)).hide();
	private Set<String> excluded;
	private String excludedOf;
	/** Ułamek ticka, którego przerwa nie mogła oddać: dodajemy go do następnej, żeby średnia liczba kliknięć na sekundę była równa ustawieniu. */
	private double carry;

	public BlockClicker() {
		super("auto_clicker", "Block Auto Clicker", "Trzymany prawy przycisk stawia bloki z wybraną liczbą kliknięć na sekundę. Na części serwerów zabronione: blokuje się do restartu gry.",
			Category.COMBAT, "Ten moduł automatycznie stawia bloki szybciej (albo wolniej) niż gra, gdy trzymasz prawy przycisk myszy.");
		this.preview = false;
	}

	public void tick(Minecraft client) {
		if (client.player == null || client.level == null) {
			return;
		}

		MinecraftDelayAccessor accessor = (MinecraftDelayAccessor) client;
		int delay = accessor.aio$rightClickDelay();
		boolean holding = this.on() && client.options.keyUse.isDown() && !client.player.isUsingItem() && this.holdingBlock(client);
		//? if <26.2 {
		holding &= client.screen == null;
		//?} else {
		/*holding &= client.gui.screen() == null;
		*///?}
		if (holding && delay == 4) {
			// Gra dopiero ustawiła swoją przerwę po postawieniu bloku (potem tylko maleje, więc 4 widać raz): zamieniamy ją na przerwę z ustawienia.
			// Przerwa d daje odstęp max(1, d) ticków, bo gra zmniejsza ją przed użyciem w tym samym ticku.
			double wanted = 20.0 / this.cps.f() + this.carry;
			delay = Math.max(1, (int) Math.floor(wanted));
			this.carry = Math.min(1.0, wanted - delay);
			accessor.aio$setRightClickDelay(delay);
		}

		if (!holding) {
			this.carry = 0.0;
		}
	}

	/**
	 * Tylko blok w ręce, na który patrzysz: w powietrze nic się nie stawia, więc nic nie przyspieszamy. Blok z exclude listy
	 * stawia się w zwykłym tempie gry.
	 */
	private boolean holdingBlock(Minecraft client) {
		ItemStack main = client.player.getMainHandItem();
		ItemStack off = client.player.getOffhandItem();
		ItemStack placed = main.getItem() instanceof BlockItem ? main : main.isEmpty() && off.getItem() instanceof BlockItem ? off : ItemStack.EMPTY;
		return !placed.isEmpty() && !(this.useExclude.get() && this.isExcluded(placed.getItem()))
			&& client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK;
	}

	/** Id z exclude listy w kolejności dodania (przeliczane, gdy zmieni się zapisany tekst, np. po wczytaniu profilu). */
	public Set<String> excluded() {
		String raw = this.exclude.get();
		if (this.excluded == null || !raw.equals(this.excludedOf)) {
			Set<String> ids = new LinkedHashSet<>();
			for (String id : raw.split(",")) {
				if (!id.isBlank()) {
					ids.add(id.strip());
				}
			}

			this.excluded = ids;
			this.excludedOf = raw;
		}

		return this.excluded;
	}

	public boolean isExcluded(Item item) {
		return this.excluded().contains(BuiltInRegistries.ITEM.getKey(item).toString());
	}

	/** Dodaje blok do exclude listy albo go z niej usuwa. */
	public void toggleExcluded(Item item) {
		Set<String> ids = new LinkedHashSet<>(this.excluded());
		String id = BuiltInRegistries.ITEM.getKey(item).toString();
		if (!ids.remove(id)) {
			ids.add(id);
		}

		this.exclude.set(String.join(",", ids));
	}
}
