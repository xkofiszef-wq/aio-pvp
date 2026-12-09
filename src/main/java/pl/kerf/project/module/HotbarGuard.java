package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.kerf.libs.theme.Draw;
import pl.kerf.project.Lang;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;

/**
 * Pilnowanie układu hotbara: zapisujesz obecny hotbar i drugą rękę, a sloty z innym itemem niż w zapisie dostają czerwoną
 * ramkę i blady obrazek itemu, który powinien tam być (na HUD-zie i w ekwipunku). Tylko pokazuje, niczego nie przekłada.
 */
public final class HotbarGuard extends Module {
	/** Indeks drugiej ręki w zapisanym układzie (0-8 to hotbar). */
	public static final int OFFHAND = 9;

	public final Setting.Bool perServer = this.add(new Setting.Bool("per_server", "Osobny układ dla każdego serwera", true));
	public final Setting.Bool hud = this.add(new Setting.Bool("hud", "Pokazuj na hotbarze", true));
	public final Setting.Bool inventory = this.add(new Setting.Bool("inventory", "Pokazuj w ekwipunku", true));
	public final Setting.Color color = this.add(new Setting.Color("color", "Kolor ramki", 0xFFFF4040, false));
	private final Setting.Str layouts = this.add(new Setting.Str("layouts", "Układy", "{}")).hide();

	HotbarGuard() {
		super("hotbar_guard", "Hotbar Layout", "Zapisz swój układ hotbara (i drugiej ręki): sloty, w których leży coś innego, mają czerwoną ramkę i blady obrazek właściwego itemu. Nic nie przekłada samo.", Category.ITEMS, false);
		this.preview = false;
	}

	/** Klucz układu: adres serwera (albo "local") przy osobnych układach, inaczej jeden wspólny. */
	public String key(Minecraft client) {
		if (!this.perServer.on()) {
			return "default";
		}

		return client.getCurrentServer() == null ? "local" : client.getCurrentServer().ip.toLowerCase(java.util.Locale.ROOT);
	}

	private JsonObject all() {
		try {
			return JsonParser.parseString(this.layouts.get()).getAsJsonObject();
		} catch (RuntimeException e) {
			return new JsonObject();
		}
	}

	/** Zapisuje obecny hotbar i drugą rękę jako układ tego serwera. */
	public void save(Minecraft client) {
		if (client.player == null) {
			return;
		}

		JsonArray slots = new JsonArray();
		for (int i = 0; i <= OFFHAND; i++) {
			ItemStack stack = i == OFFHAND ? client.player.getOffhandItem() : client.player.getInventory().getItem(i);
			slots.add(stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
		}

		JsonObject all = this.all();
		all.add(this.key(client), slots);
		this.layouts.set(all.toString());
		this.cache = null;
		ConfigManager.save();
		pl.kerf.project.gui.Notifications.push("Hotbar Layout", Lang.t("Zapisano układ: ") + this.key(client), pl.kerf.libs.theme.Theme.SUCCESS);
	}

	public void clear(Minecraft client) {
		JsonObject all = this.all();
		all.remove(this.key(client));
		this.layouts.set(all.toString());
		this.cache = null;
		ConfigManager.save();
	}

	private String cacheKey;
	private Item[] cache;

	/** Zapisany układ (10 itemów, AIR = slot dowolny) albo null, gdy nic nie zapisano. */
	public Item[] layout(Minecraft client) {
		String key = this.key(client);
		if (this.cache != null && key.equals(this.cacheKey)) {
			return this.cache;
		}

		JsonObject all = this.all();
		if (!all.has(key)) {
			return null;
		}

		JsonArray slots = all.getAsJsonArray(key);
		Item[] items = new Item[OFFHAND + 1];
		for (int i = 0; i <= OFFHAND; i++) {
			Identifier id = i < slots.size() ? Identifier.tryParse(slots.get(i).getAsString()) : null;
			items[i] = id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
		}

		this.cacheKey = key;
		this.cache = items;
		return items;
	}

	/** Item, który powinien leżeć w slocie (0-8 hotbar, 9 druga ręka), gdy leży tam coś innego; null = slot w porządku. */
	public Item wrong(Minecraft client, Player player, int index) {
		Item[] layout = this.on() ? this.layout(client) : null;
		if (layout == null || layout[index] == Items.AIR) {
			return null;
		}

		ItemStack stack = index == OFFHAND ? player.getOffhandItem() : player.getInventory().getItem(index);
		return stack.is(layout[index]) ? null : layout[index];
	}

	/** Czerwona ramka i blady obrazek właściwego itemu w slocie 16x16 (x, y = lewy górny róg itemu). */
	public void mark(GuiGraphics context, Item expected, int x, int y) {
		context.fill(x, y, x + 16, y + 16, 0x40000000 | this.color.rgb());
		// Właściwy item w lewym górnym rogu, w połowie rozmiaru, żeby nie zasłaniać tego, co leży w slocie.
		context.fill(x, y, x + 9, y + 9, 0xC0101010);
		context.pose().pushMatrix();
		context.pose().translate(x + 0.5F, y + 0.5F);
		context.pose().scale(0.5F, 0.5F);
		//? if <26.1.2 {
		context.renderItem(new ItemStack(expected), 0, 0);
		//?} else {
		/*context.item(new ItemStack(expected), 0, 0);
		*///?}
		context.pose().popMatrix();
		Draw.outlineExact(context, x - 1, y - 1, 18, 18, 0, this.color.argb());
	}

	/** Hotbar na HUD-zie (i druga ręka obok niego). */
	public void renderHud(GuiGraphics context, Minecraft client) {
		if (!this.on() || !this.hud.on() || client.player == null) {
			return;
		}

		int lift = Modules.HUD_TWEAKER.hotbarLift();
		int left = context.guiWidth() / 2 - 91;
		int top = context.guiHeight() - 22 - lift;
		for (int i = 0; i < 9; i++) {
			Item expected = this.wrong(client, client.player, i);
			if (expected != null) {
				this.mark(context, expected, left + 3 + i * 20, top + 3);
			}
		}

		Item expected = this.wrong(client, client.player, OFFHAND);
		if (expected != null) {
			boolean right = client.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
			this.mark(context, expected, right ? left + 182 + 10 : left - 26, top + 3);
		}
	}

	public String status(Minecraft client) {
		return this.layout(client) == null ? Lang.t("Brak zapisanego układu") : Lang.t("Układ zapisany dla: ") + this.key(client);
	}
}
