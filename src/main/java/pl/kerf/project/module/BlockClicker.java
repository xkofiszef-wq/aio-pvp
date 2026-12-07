package pl.kerf.project.module;

import net.minecraft.client.Minecraft;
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
 */
public final class BlockClicker extends RiskyModule {
	public final Setting.Num cps = this.add(new Setting.Num("cps", "Kliknięcia na sekundę", 10.0, 1.0, 20.0, 1.0, ""));
	/** Przerwa po ostatnim użyciu z poprzedniego ticka: spadek z 4 oznacza, że gra właśnie postawiła blok. */
	private int lastDelay;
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
		if (holding && delay == 4 && this.lastDelay <= 0) {
			// Gra dopiero ustawiła swoją przerwę po postawieniu bloku: zamieniamy ją na przerwę z ustawienia.
			double wanted = 20.0 / this.cps.f() - 1.0 + this.carry;
			delay = Math.max(0, (int) Math.floor(wanted));
			this.carry = Math.min(1.0, wanted - delay);
			accessor.aio$setRightClickDelay(delay);
		}

		if (!holding) {
			this.carry = 0.0;
		}

		this.lastDelay = delay;
	}

	/** Tylko blok w ręce, na który patrzysz: w powietrze nic się nie stawia, więc nic nie przyspieszamy. */
	private boolean holdingBlock(Minecraft client) {
		ItemStack main = client.player.getMainHandItem();
		ItemStack off = client.player.getOffhandItem();
		return (main.getItem() instanceof BlockItem || main.isEmpty() && off.getItem() instanceof BlockItem)
			&& client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK;
	}
}
