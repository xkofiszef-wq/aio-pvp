package pl.kerf.project.module;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import pl.kerf.project.Lang;

/**
 * Stół do enchantowania: zamiast jednej podpowiedzi przy każdym slocie pokazuje pełną listę enchantów, którą dostaniesz.
 * Gra losuje je z seeda stołu (serwer wysyła go do klienta, żeby okno mogło narysować podpowiedzi), więc wynik da się policzyć
 * tym samym algorytmem co w menu. Nic nie jest wysyłane ani zmieniane.
 */
public final class EnchantPreview extends Module {
	private static final net.minecraft.resources.Identifier TOOLTIP_BACKGROUND = net.minecraft.resources.Identifier.withDefaultNamespace("tooltip/background");
	private static final net.minecraft.resources.Identifier TOOLTIP_FRAME = net.minecraft.resources.Identifier.withDefaultNamespace("tooltip/frame");
	private static final Result EMPTY = new Result(List.of(List.of(), List.of(), List.of()), new boolean[3]);
	private volatile Key key;
	private volatile Result result = EMPTY;

	/** Wszystko, co wpływa na wynik; porównywane bez budowania tekstu w każdej klatce. */
	private record Key(int seed, int c0, int c1, int c2, int e0, int e1, int e2, int l0, int l1, int l2, Object item, Object enchantable) {
	}

	private record Result(List<List<EnchantmentInstance>> lists, boolean[] exact) {
	}

	EnchantPreview() {
		super("enchant_preview", "Enchant Preview", "Przy stole do enchantowania pokazuje pełną listę enchantów dla każdego z trzech slotów, nie tylko pierwszą podpowiedź.", Category.ITEMS, true);
		this.preview = false;
	}

	/**
	 * Enchanty ze slotu (0 do 2) albo pusta lista, dopóki trwa liczenie. Serwer wysyła seed stołu w 16-bitowym polu (pakiet danych okna ma wartości typu short),
	 * więc klient zna tylko jego dolne 16 bitów. Górne odtwarzamy w tle: sprawdzamy wszystkie 65536 możliwości i zostawiamy te, z których wychodzą
	 * dokładnie te koszty i te podpowiedzi, które serwer pokazał w oknie. Zwykle zostaje jedna, a lista jest wtedy identyczna jak w grze.
	 */
	public List<EnchantmentInstance> roll(Minecraft client, EnchantmentMenu menu, int slot) {
		this.solve(client, menu);
		return this.result.lists().get(slot);
	}

	/** Czy lista slotu jest pewna (wszystkie pasujące seedy dają to samo). */
	public boolean exact(int slot) {
		return this.result.exact()[slot];
	}

	private void solve(Minecraft client, EnchantmentMenu menu) {
		ItemStack stack = menu.getSlot(0).getItem();
		int[] costs = menu.costs.clone();
		int[] clue = menu.enchantClue.clone();
		int[] level = menu.levelClue.clone();
		Key now = new Key(menu.getEnchantmentSeed(), costs[0], costs[1], costs[2], clue[0], clue[1], clue[2], level[0], level[1], level[2],
			stack.getItem(), stack.get(net.minecraft.core.component.DataComponents.ENCHANTABLE));
		if (now.equals(this.key)) {
			return;
		}

		this.key = now;
		this.result = EMPTY;
		if (client.level == null || stack.isEmpty() || costs[0] <= 0 && costs[1] <= 0 && costs[2] <= 0) {
			return;
		}

		var registry = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		var tag = registry.get(EnchantmentTags.IN_ENCHANTING_TABLE);
		if (tag.isEmpty()) {
			return;
		}

		ItemStack copy = stack.copy();
		int low = menu.getEnchantmentSeed() & 0xFFFF;
		// 65536 prób to kilkaset tysięcy losowań: w tle, żeby klatka z otwarciem stołu nie szarpnęła.
		java.util.concurrent.CompletableFuture.runAsync(() -> {
			Result found = search(registry, tag.get(), copy, low, costs, clue, level);
			if (now.equals(this.key)) {
				this.result = found;
			}
		});
	}

	private static Result search(net.minecraft.core.Registry<Enchantment> registry, net.minecraft.core.HolderSet<Enchantment> tag, ItemStack stack, int low, int[] costs, int[] clue, int[] level) {
		RandomSource random = RandomSource.create();
		var ids = registry.asHolderIdMap();
		List<List<List<EnchantmentInstance>>> found = new ArrayList<>();
		for (int high = 0; high < 65536; high++) {
			int seed = high << 16 | low;
			if (!costsMatch(random, costs, stack, seed)) {
				continue;
			}

			List<List<EnchantmentInstance>> rolled = new ArrayList<>();
			boolean ok = true;
			for (int slot = 0; slot < 3 && ok; slot++) {
				List<EnchantmentInstance> list = List.of();
				if (costs[slot] > 0) {
					// Ta sama kolejność losowań co w EnchantmentMenu: lista ze slotu, potem z tego samego generatora wybór podpowiedzi.
					random.setSeed((long) (seed + slot));
					list = new ArrayList<>(EnchantmentHelper.selectEnchantment(random, stack, costs[slot], tag.stream()));
					if (stack.is(Items.BOOK) && list.size() > 1) {
						list.remove(random.nextInt(list.size()));
					}

					if (list.isEmpty()) {
						ok = clue[slot] == -1;
					} else {
						EnchantmentInstance picked = list.get(random.nextInt(list.size()));
						ok = ids.getId(picked.enchantment()) == clue[slot] && picked.level() == level[slot];
					}
				}

				rolled.add(list);
			}

			if (ok) {
				found.add(rolled);
			}
		}

		if (found.isEmpty()) {
			return EMPTY;
		}

		List<List<EnchantmentInstance>> lists = new ArrayList<>();
		boolean[] exact = new boolean[3];
		for (int slot = 0; slot < 3; slot++) {
			final int at = slot;
			List<EnchantmentInstance> first = found.get(0).get(slot);
			boolean same = found.stream().allMatch(candidate -> candidate.get(at).equals(first));
			// Gdy kilka seedów daje różne listy (niski koszt, mało danych), pokazujemy tylko to, co jest we wszystkich, z dopiskiem, że może być więcej.
			lists.add(same ? first : first.stream().filter(e -> found.stream().allMatch(candidate -> candidate.get(at).contains(e))).toList());
			exact[slot] = same;
		}

		return new Result(lists, exact);
	}

	/** Czy z tego seeda wychodzą dokładnie te koszty, które widać w oknie (liczba półek jest nieznana, więc próbujemy każdą z 0 do 15). */
	private static boolean costsMatch(RandomSource random, int[] costs, ItemStack stack, int seed) {
		for (int power = 0; power <= 15; power++) {
			random.setSeed((long) seed);
			boolean match = true;
			for (int slot = 0; slot < 3 && match; slot++) {
				int cost = EnchantmentHelper.getEnchantmentCost(random, slot, power, stack);
				match = (cost < slot + 1 ? 0 : cost) == costs[slot];
			}

			if (match) {
				return true;
			}
		}

		return false;
	}

	/** Panel z prawej strony okna (z lewej, gdy brakuje miejsca). */
	public void render(Minecraft client, GuiGraphics context, EnchantmentMenu menu, int left, int top, int width) {
		List<List<String>> rows = new ArrayList<>();
		int textWidth = 0;
		for (int slot = 0; slot < 3; slot++) {
			List<String> lines = new ArrayList<>();
			var list = this.roll(client, menu, slot);
			if (list.isEmpty()) {
				lines.add(Lang.t("Slot ") + (slot + 1) + (menu.costs[slot] > 0 ? " (" + menu.costs[slot] + " " + Lang.t("poz.") + "): ?" : ": -"));
			} else {
				lines.add(Lang.t("Slot ") + (slot + 1) + " (" + menu.costs[slot] + " " + Lang.t("poz.") + ")");
				for (EnchantmentInstance instance : list) {
					lines.add("  " + Enchantment.getFullname(instance.enchantment(), instance.level()).getString());
				}

				if (!this.exact(slot)) {
					lines.add("  + more possible");
				}
			}

			for (String line : lines) {
				textWidth = Math.max(textWidth, client.font.width(line));
			}

			rows.add(lines);
		}

		// Geometria jak w vanilla tooltipie: tekst w prostokącie, tło o 3 px większe, a sprite ma jeszcze 9 px przezroczystego marginesu.
		int lineHeight = 10;
		int total = rows.stream().mapToInt(List::size).sum();
		int textHeight = total * lineHeight + (rows.size() - 1) * 4 - 1;
		int w = textWidth + 6;
		int h = textHeight + 6;
		int x = left + width + 6;
		if (x + w > context.guiWidth() - 2) {
			x = Math.max(2, left - w - 6);
		}

		int y = top;
		context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, TOOLTIP_BACKGROUND, x - 9, y - 9, w + 18, h + 18);
		context.blitSprite(pl.kerf.project.render.Pipelines.GUI_TEXTURED, TOOLTIP_FRAME, x - 9, y - 9, w + 18, h + 18);
		int ty = y + 3;
		for (List<String> lines : rows) {
			for (int i = 0; i < lines.size(); i++) {
				context.drawString(client.font, lines.get(i), x + 3, ty, i == 0 ? 0xFFFFFFFF : 0xFFAAAAAA, true);
				ty += lineHeight;
			}

			ty += 4;
		}
	}
}
