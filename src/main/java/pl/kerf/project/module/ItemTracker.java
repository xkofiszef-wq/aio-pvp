package pl.kerf.project.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import pl.kerf.project.config.ConfigManager;
import pl.kerf.project.config.Setting;

/**
 * Item Tracker: lista itemów do wypatrywania (typ itemu, wymagane enchanty, opcjonalnie nazwa i model z paczki serwera).
 * Leżący na ziemi item pasujący do wpisu świeci obrysem w kolorze wpisu, a nad skupiskiem takich itemów stoi krótka wiązka
 * z obracającym się kryształem i wznoszącym się pierścieniem (inna niż wiązka waypointa). Tylko wygląd po stronie klienta:
 * nic nie podnosi ani nie klika.
 *
 * Ikony i nazwy custom itemów biorą się z paczki zasobów, którą serwer wysyła przy wejściu (gra pobiera ją sama i trzyma jako
 * zwykłą paczkę zasobów): moduł zapamiętuje pełny item (komponenty, model) i rysuje go tak, jak gra rysuje go w ekwipunku,
 * więc na serwerze widać jego teksturę z paczki serwera, a poza nim zwykłą teksturę z Minecrafta.
 */
public final class ItemTracker extends Module {
	/** Najwięcej zapamiętanych custom itemów z serwerów (najnowsze pierwsze). */
	public static final int SEEN_MAX = 64;
	public static final int ENTRIES_MAX = 64;
	/** Itemy bliżej niż tyle bloków od siebie tworzą jedno skupisko z jedną wiązką. */
	private static final double CLUSTER = 1.5;
	private static final double BEAM_HEIGHT = 7.0;

	public final Setting.Bool glow = this.add(new Setting.Bool("glow", "Obrys (świecenie)", true));
	public final Setting.Bool containers = this.add(new Setting.Bool("containers", "Ramka w skrzyniach i ekwipunku", true));
	public final Setting.Bool notify = this.add(new Setting.Bool("notify", "Powiadomienie, gdy item się pojawi", true));
	public final Setting.Bool held = this.add(new Setting.Bool("held", "Świeć graczy z itemem (ręka i zbroja)", true));
	/** Co świeci u gracza z itemem z listy: sam item (w ręce albo element zbroi) albo cała postać. */
	public final Setting.Mode heldMode = this.add(new Setting.Mode("held_mode", "Co świeci u gracza", 0, "Tylko przedmiot", "Cały gracz"));
	public final Setting.Bool beam = this.add(new Setting.Bool("beam", "Wiązka nad itemami", true));
	public final Setting.Bool labels = this.add(new Setting.Bool("labels", "Nazwa i liczba nad wiązką", true));
	public final Setting.Bool throughWalls = this.add(new Setting.Bool("through_walls", "Wiązka przez ściany", false));
	public final Setting.Num maxDistance = this.add(new Setting.Num("max_distance", "Zasięg", 48.0, 8.0, 128.0, 4.0, " bl"));
	/** Nowe wpisy od razu tylko dla serwera, na którym się je dodaje (zamiast dla wszystkich serwerów). */
	public final Setting.Bool perServer = this.add(new Setting.Bool("per_server", "Nowe itemy tylko dla tego serwera", false));
	public final Setting.Bool rememberCustom = this.add(new Setting.Bool("remember_custom", "Zapamiętuj custom itemy z serwera", true));
	private final Setting.Str data = this.add(new Setting.Str("data", "Itemy", "[]")).hide();
	private final Setting.Str seenData = this.add(new Setting.Str("seen", "Custom itemy", "[]")).hide();

	private List<Entry> entries;
	private List<Seen> seen;
	/** Id encji (item na ziemi albo trzymający item z listy) -> kolor obrysu (RGB), przeliczane co tick. */
	private final Map<Integer, Integer> glowing = new HashMap<>();
	/** Tryb "tylko przedmiot": id encji -> kolory części (RGB, 0 = nie świeci), indeksy PART_*. */
	private final Map<Integer, int[]> parts = new HashMap<>();
	/** Serwer, na którym jest gracz (przeliczany co tick), do wpisów przypisanych do serwera. */
	private String currentServer = "";
	public static final int PART_RIGHT_HAND = 0;
	public static final int PART_LEFT_HAND = 1;
	public static final int PART_HEAD = 2;
	public static final int PART_CHEST = 3;
	public static final int PART_LEGS = 4;
	public static final int PART_FEET = 5;
	private final List<Cluster> clusters = new ArrayList<>();
	private int scanTick;
	/** Itemy na ziemi, o których już było powiadomienie (żeby nie powtarzać co tick). */
	private final java.util.Set<Integer> announced = new java.util.HashSet<>();

	/**
	 * Wpis na liście. item = id itemu; name/model puste = dowolne; stack = pełny item (JSON z kodeka gry) do ikony, może być null;
	 * enchants = id enchantu -> najniższy wymagany poziom.
	 */
	public static final class Entry {
		public String item;
		public String name;
		public String model;
		public JsonElement stack;
		public final Map<String, Integer> enchants = new LinkedHashMap<>();
		public final Setting.Color color;
		public boolean enabled = true;
		/** Serwer (adres jak na liście serwerów), na którym wpis działa; pusty = wszystkie serwery. */
		public String server = "";
		/** Rozkodowany {@link #stack} (albo zbudowany z pól), trzymany do zmiany świata. */
		private ItemStack icon;
		private Object iconWorld;
		private Item type;
		private String typeOf;

		public Entry(String item, String name, String model, JsonElement stack, int color) {
			this.item = item;
			this.name = name == null ? "" : name;
			this.model = model == null ? "" : model;
			this.stack = stack;
			this.color = new Setting.Color("color", "Kolor podświetlenia", color, false);
		}

		public Item itemType() {
			// Zapamiętany typ: matches() woła to dla każdego slotu w każdej klatce, więc bez parsowania id za każdym razem.
			if (this.type == null || this.typeOf != this.item) {
				Identifier id = Identifier.tryParse(this.item);
				this.type = id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
				this.typeOf = this.item;
			}

			return this.type;
		}

		/** Ikona: zapamiętany item z serwera (z jego modelem z paczki serwera) albo zwykły item z modelem i blaskiem enchantu. */
		public ItemStack icon() {
			Minecraft client = Minecraft.getInstance();
			Object world = client.level;
			if (this.icon != null && this.iconWorld == world) {
				return this.icon;
			}

			ItemStack built = stackOf(this.item, this.name, this.model, this.stack);
			if (!this.enchants.isEmpty()) {
				built.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			}

			this.icon = built;
			this.iconWorld = world;
			return built;
		}

		/** Nazwa do listy: własna nazwa z serwera albo nazwa itemu w języku gry. */
		public String displayName() {
			return this.name.isEmpty() ? new ItemStack(this.itemType()).getHoverName().getString() : this.name;
		}

		void dropIcon() {
			this.icon = null;
		}
	}

	/** Custom item zobaczony na serwerze (w ekwipunku, skrzyni albo na ziemi). */
	public record Seen(String server, String item, String name, String model, JsonElement stack) {
		public String key() {
			return this.item + "|" + this.model + "|" + this.name;
		}
	}

	private record Cluster(Vec3 pos, Entity first, Entry entry, int count) {
	}

	public ItemTracker() {
		super("item_tracker", "Item Tracker", "Lista itemów do wypatrywania (także custom itemy z paczki serwera): pasujące itemy na ziemi świecą i mają wiązkę w wybranym kolorze.", Category.ITEMS, false);
		this.preview = false;
	}

	// ---------- lista ----------

	public List<Entry> entries() {
		if (this.entries == null) {
			this.entries = new ArrayList<>();
			try {
				for (JsonElement element : JsonParser.parseString(this.data.get()).getAsJsonArray()) {
					JsonObject o = element.getAsJsonObject();
					Entry entry = new Entry(o.get("item").getAsString(), str(o, "name"), str(o, "model"), o.get("stack"), o.has("color") ? o.get("color").getAsInt() : 0xFFFFD040);
					entry.enabled = !o.has("on") || o.get("on").getAsBoolean();
					entry.server = str(o, "server");
					if (o.has("ench") && o.get("ench").isJsonObject()) {
						for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("ench").entrySet()) {
							entry.enchants.put(e.getKey(), Math.max(1, e.getValue().getAsInt()));
						}
					}

					this.entries.add(entry);
				}
			} catch (RuntimeException e) {
				// Uszkodzone dane: pusta lista zamiast crasha; następny zapis je nadpisze.
				this.entries.clear();
			}
		}

		return this.entries;
	}

	public List<Seen> seen() {
		if (this.seen == null) {
			this.seen = new ArrayList<>();
			try {
				for (JsonElement element : JsonParser.parseString(this.seenData.get()).getAsJsonArray()) {
					JsonObject o = element.getAsJsonObject();
					this.seen.add(new Seen(str(o, "server"), o.get("item").getAsString(), str(o, "name"), str(o, "model"), o.get("stack")));
				}
			} catch (RuntimeException e) {
				this.seen.clear();
			}
		}

		return this.seen;
	}

	private static String str(JsonObject o, String key) {
		return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
	}

	/** Nowy wpis z itemu (z ręki, z listy zapamiętanych albo z listy itemów gry). */
	public Entry add(String item, String name, String model, JsonElement stack) {
		Entry entry = new Entry(item, name, model, stack, nextColor(this.entries().size()));
		if (this.perServer.on()) {
			entry.server = server(Minecraft.getInstance());
		}

		this.entries().add(entry);
		this.save();
		return entry;
	}

	/** Wpis z trzymanego itemu: typ, nazwa, model i enchanty dokładnie jak na itemie. */
	public Entry addFrom(ItemStack stack) {
		Entry entry = this.add(id(stack), customName(stack), customModel(stack), encode(stack));
		for (Object2IntMap.Entry<Holder<Enchantment>> e : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
			entry.enchants.put(e.getKey().getRegisteredName(), e.getIntValue());
		}

		this.save();
		return entry;
	}

	/** Kopia wpisu (ten sam item, enchanty, kolor i serwer) zaraz pod oryginałem. */
	public Entry duplicate(Entry entry) {
		Entry copy = new Entry(entry.item, entry.name, entry.model, entry.stack, entry.color.get());
		copy.enchants.putAll(entry.enchants);
		copy.enabled = entry.enabled;
		copy.server = entry.server;
		List<Entry> list = this.entries();
		int index = list.indexOf(entry);
		list.add(index < 0 ? list.size() : index + 1, copy);
		this.save();
		return copy;
	}

	/** Czy wpis działa na serwerze, na którym jest gracz. */
	public boolean activeHere(Entry entry) {
		return entry.server.isEmpty() || entry.server.equals(this.currentServer);
	}

	public void remove(Entry entry) {
		this.entries().remove(entry);
		this.save();
	}

	private static int nextColor(int index) {
		int[] colors = {0xFFFFD040, 0xFF40E0FF, 0xFFFF50C0, 0xFF60FF60, 0xFFFF7030, 0xFFB070FF};
		return colors[index % colors.length];
	}

	public void save() {
		this.sync();
		ConfigManager.save();
	}

	@Override
	public JsonObject write() {
		// Kolor wpisu zmienia ColorScreen bezpośrednio w obiekcie ustawienia, więc lista trafia do ukrytego pola przy każdym zapisie.
		if (this.entries != null) {
			this.sync();
		}

		return super.write();
	}

	private void sync() {
		JsonArray array = new JsonArray();
		for (Entry entry : this.entries()) {
			JsonObject o = new JsonObject();
			o.addProperty("item", entry.item);
			if (!entry.name.isEmpty()) {
				o.addProperty("name", entry.name);
			}

			if (!entry.model.isEmpty()) {
				o.addProperty("model", entry.model);
			}

			if (entry.stack != null) {
				o.add("stack", entry.stack);
			}

			JsonObject ench = new JsonObject();
			entry.enchants.forEach(ench::addProperty);
			o.add("ench", ench);
			o.addProperty("color", entry.color.argb());
			if (!entry.enabled) {
				o.addProperty("on", false);
			}

			if (!entry.server.isEmpty()) {
				o.addProperty("server", entry.server);
			}

			entry.dropIcon();
			array.add(o);
		}

		this.data.set(array.toString());
		JsonArray seenArray = new JsonArray();
		for (Seen s : this.seen()) {
			JsonObject o = new JsonObject();
			o.addProperty("server", s.server());
			o.addProperty("item", s.item());
			o.addProperty("name", s.name());
			o.addProperty("model", s.model());
			if (s.stack() != null) {
				o.add("stack", s.stack());
			}

			seenArray.add(o);
		}

		this.seenData.set(seenArray.toString());
	}

	@Override
	public void reset() {
		super.reset();
		this.entries = null;
		this.seen = null;
		this.glowing.clear();
		this.parts.clear();
		this.clusters.clear();
	}

	@Override
	public void read(JsonObject json) {
		super.read(json);
		this.entries = null;
		this.seen = null;
	}

	// ---------- itemy ----------

	/** Item do narysowania: pełny item z JSON-a (gdy jest świat i rejestry), inaczej typ z nazwą i modelem. */
	public static ItemStack stackOf(String item, String name, String model, JsonElement json) {
		Minecraft client = Minecraft.getInstance();
		if (json != null && client.level != null) {
			try {
				ItemStack parsed = ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, client.level.registryAccess()), json).result().orElse(null);
				if (parsed != null && !parsed.isEmpty()) {
					return parsed;
				}
			} catch (RuntimeException ignored) {
				// Item z innej wersji gry albo z nieznanym komponentem: rysujemy sam typ.
			}
		}

		Identifier id = Identifier.tryParse(item);
		ItemStack built = new ItemStack(id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id));
		Identifier modelId = model == null || model.isEmpty() ? null : Identifier.tryParse(model);
		if (modelId != null) {
			built.set(DataComponents.ITEM_MODEL, modelId);
		}

		if (name != null && !name.isEmpty()) {
			built.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		}

		return built;
	}

	public static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** Własna nazwa z serwera (bez kolorów) albo pusty tekst. */
	public static String customName(ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (name == null) {
			name = stack.has(DataComponents.ITEM_NAME) && !stack.getItem().components().has(DataComponents.ITEM_NAME) ? stack.get(DataComponents.ITEM_NAME) : null;
		}

		return name == null ? "" : name.getString().strip();
	}

	/** Model z paczki serwera (komponent item_model inny niż domyślny) albo pusty tekst. */
	public static String customModel(ItemStack stack) {
		Identifier model = stack.get(DataComponents.ITEM_MODEL);
		Identifier base = stack.getItem().components().get(DataComponents.ITEM_MODEL);
		return model == null || model.equals(base) ? "" : model.toString();
	}

	/** Item z serwera: własna nazwa, własny model albo custom_model_data (paczka serwera podmienia wtedy teksturę). */
	public static boolean isCustom(ItemStack stack) {
		return !stack.isEmpty() && (!customName(stack).isEmpty() || !customModel(stack).isEmpty() || stack.has(DataComponents.CUSTOM_MODEL_DATA));
	}

	/** Pełny item jako JSON (kodek gry), żeby po restarcie narysować go z tym samym modelem; null, gdy się nie da. */
	public static JsonElement encode(ItemStack stack) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || stack.isEmpty()) {
			return null;
		}

		try {
			return ItemStack.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, client.level.registryAccess()), stack.copyWithCount(1)).result().orElse(null);
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** Poziom enchantu na itemie (0 = brak); księgi liczą zapisane enchanty. */
	public static int level(ItemStack stack, String enchant) {
		for (Object2IntMap.Entry<Holder<Enchantment>> e : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
			if (e.getKey().getRegisteredName().equals(enchant)) {
				return e.getIntValue();
			}
		}

		return 0;
	}

	public static boolean matches(Entry entry, ItemStack stack) {
		if (!entry.enabled || stack.isEmpty() || stack.getItem() != entry.itemType()) {
			return false;
		}

		if (!entry.model.isEmpty() && !entry.model.equals(customModel(stack))) {
			return false;
		}

		// Starsze paczki serwerów rozróżniają itemy tylko przez custom_model_data: wpis z takiego itemu wymaga tej samej wartości.
		Object cmd = entry.stack == null ? null : entry.icon().get(DataComponents.CUSTOM_MODEL_DATA);
		if (cmd != null && !cmd.equals(stack.get(DataComponents.CUSTOM_MODEL_DATA))) {
			return false;
		}

		if (!entry.name.isEmpty() && !entry.name.equalsIgnoreCase(customName(stack))) {
			return false;
		}

		for (Map.Entry<String, Integer> e : entry.enchants.entrySet()) {
			if (level(stack, e.getKey()) < e.getValue()) {
				return false;
			}
		}

		return true;
	}

	/** Pierwszy pasujący wpis albo null. */
	public Entry match(ItemStack stack) {
		for (Entry entry : this.entries()) {
			if (this.activeHere(entry) && matches(entry, stack)) {
				return entry;
			}
		}

		return null;
	}

	/** Kolor obrysu itemu na ziemi (RGB) albo -1, gdy nie świeci. Wołane z mixinu świecenia. */
	public int glowColor(Entity entity) {
		if (!this.on() || !this.glow.on()) {
			return -1;
		}

		Integer color = this.glowing.get(entity.getId());
		return color == null ? -1 : color;
	}

	/**
	 * Tryb "tylko przedmiot": kolory części encji (indeksy PART_*, 0 = nie świeci) albo null, gdy encja nie ma itemu z listy.
	 * Wołane przy wyciąganiu stanu renderowania; warstwy ręki i zbroi podają kolor jako obrys tylko swojej części.
	 */
	public int[] partGlow(Entity entity) {
		if (!this.on() || !this.glow.on()) {
			return null;
		}

		return this.parts.get(entity.getId());
	}

	private static int color(Entry entry) {
		return entry == null ? 0 : 0xFF000000 | entry.color.rgb();
	}

	// ---------- co tick ----------

	public void tick(Minecraft client) {
		this.glowing.clear();
		this.parts.clear();
		this.clusters.clear();
		this.currentServer = client.level == null ? "" : server(client);
		if (!this.on() || client.level == null || client.player == null) {
			// Id encji zaczynają się od nowa w nowym świecie: stare "już powiadomione" zablokowałyby nowe itemy.
			this.announced.clear();
			return;
		}

		if (this.rememberCustom.on() && ++this.scanTick >= 20) {
			this.scanTick = 0;
			this.remember(client);
		}

		if (this.entries().isEmpty()) {
			return;
		}

		double max = this.maxDistance.f();
		double maxSq = max * max;
		List<ItemEntity> found = new ArrayList<>();
		List<Entry> foundEntries = new ArrayList<>();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof ItemEntity item && entity.distanceToSqr(client.player) <= maxSq) {
				Entry entry = this.match(item.getItem());
				if (entry != null) {
					this.glowing.put(entity.getId(), entry.color.rgb());
					found.add(item);
					foundEntries.add(entry);
				}
			} else if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame && entity.distanceToSqr(client.player) <= maxSq) {
				// Item w ramce (np. sklep na serwerze) świeci razem z ramką.
				Entry entry = this.match(frame.getItem());
				if (entry != null) {
					this.glowing.put(entity.getId(), entry.color.rgb());
				}
			} else if (this.held.on() && entity instanceof LivingEntity living && entity != client.player && entity.distanceToSqr(client.player) <= maxSq) {
				// Serwer wysyła klientowi przedmioty w rękach i zbroję innych (z enchantami), więc świeci ten, kto ma item z listy:
				// w trybie "tylko przedmiot" sam ten item (ręka albo element zbroi), w trybie "cały gracz" cała postać.
				Entry main = this.match(living.getMainHandItem());
				Entry off = this.match(living.getOffhandItem());
				Entry head = this.match(living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
				Entry chest = this.match(living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
				Entry legs = this.match(living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS));
				Entry feet = this.match(living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET));
				Entry any = main != null ? main : off != null ? off : head != null ? head : chest != null ? chest : legs != null ? legs : feet;
				if (any == null) {
					continue;
				}

				if (this.heldMode.is(1)) {
					this.glowing.put(entity.getId(), any.color.rgb());
				} else {
					boolean rightMain = living.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
					int[] part = new int[6];
					part[PART_RIGHT_HAND] = color(rightMain ? main : off);
					part[PART_LEFT_HAND] = color(rightMain ? off : main);
					part[PART_HEAD] = color(head);
					part[PART_CHEST] = color(chest);
					part[PART_LEGS] = color(legs);
					part[PART_FEET] = color(feet);
					this.parts.put(entity.getId(), part);
				}
			}
		}

		// Skupiska: item dołącza do pierwszego skupiska tego samego wpisu w promieniu CLUSTER.
		List<double[]> sums = new ArrayList<>();
		List<Cluster> raw = new ArrayList<>();
		for (int i = 0; i < found.size(); i++) {
			ItemEntity item = found.get(i);
			Entry entry = foundEntries.get(i);
			int count = item.getItem().getCount();
			boolean joined = false;
			for (int c = 0; c < raw.size(); c++) {
				Cluster cluster = raw.get(c);
				if (cluster.entry() == entry && cluster.first().position().distanceTo(item.position()) <= CLUSTER) {
					double[] sum = sums.get(c);
					sum[0] += item.getX();
					sum[1] = Math.max(sum[1], item.getY());
					sum[2] += item.getZ();
					sum[3] += 1.0;
					raw.set(c, new Cluster(cluster.pos(), cluster.first(), entry, cluster.count() + count));
					joined = true;
					break;
				}
			}

			if (!joined) {
				raw.add(new Cluster(item.position(), item, entry, count));
				sums.add(new double[] {item.getX(), item.getY(), item.getZ(), 1.0});
			}
		}

		java.util.Set<Integer> now = new java.util.HashSet<>();
		for (ItemEntity item : found) {
			now.add(item.getId());
		}

		for (Cluster cluster : raw) {
			if (this.notify.on() && !this.announced.contains(cluster.first().getId())) {
				int distance = (int) Math.round(cluster.first().distanceTo(client.player));
				pl.kerf.project.gui.Notifications.push("Item Tracker", cluster.entry().displayName() + (cluster.count() > 1 ? " x" + cluster.count() : "") + " (" + distance + " bl)",
					0xFF000000 | cluster.entry().color.rgb());
			}
		}

		this.announced.retainAll(now);
		this.announced.addAll(now);
		for (int c = 0; c < raw.size(); c++) {
			double[] sum = sums.get(c);
			Cluster cluster = raw.get(c);
			this.clusters.add(new Cluster(new Vec3(sum[0] / sum[3], sum[1], sum[2] / sum[3]), cluster.first(), cluster.entry(), cluster.count()));
		}
	}

	/** Zapamiętuje custom itemy z ekwipunku, otwartej skrzyni i z ziemi (nazwa, model, pełny item do ikony). */
	private void remember(Minecraft client) {
		String server = server(client);
		boolean changed = false;
		for (Slot slot : client.player.containerMenu.slots) {
			changed |= this.remember(server, slot.getItem());
		}

		for (ItemStack stack : client.player.getInventory().getNonEquipmentItems()) {
			changed |= this.remember(server, stack);
		}

		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof ItemEntity item && entity.distanceToSqr(client.player) < 32.0 * 32.0) {
				changed |= this.remember(server, item.getItem());
			}
		}

		if (changed) {
			this.save();
		}
	}

	private boolean remember(String server, ItemStack stack) {
		if (!isCustom(stack)) {
			return false;
		}

		Seen seen = new Seen(server, id(stack), customName(stack), customModel(stack), null);
		List<Seen> list = this.seen();
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i).key().equals(seen.key())) {
				return false;
			}
		}

		list.add(0, new Seen(server, seen.item(), seen.name(), seen.model(), encode(stack)));
		while (list.size() > SEEN_MAX) {
			list.remove(list.size() - 1);
		}

		return true;
	}

	public static String server(Minecraft client) {
		ServerData server = client.getCurrentServer();
		if (server != null) {
			return server.ip;
		}

		return client.getSingleplayerServer() != null ? "Singleplayer" : "?";
	}

	// ---------- wiązka ----------

	/**
	 * Wiązka nad skupiskiem: cienka pionowa linia, na górze obracający się kryształ (ośmiościan z linii), wzdłuż wiązki
	 * wznoszący się, obracający pierścień, a przy ziemi ramka wokół itemów. Rysowane w zakresie gizmo z WorldOverlays.
	 */
	public void submit(Minecraft client) {
		if (!this.beam.on() || this.clusters.isEmpty()) {
			return;
		}

		boolean top = this.throughWalls.on();
		double time = (System.currentTimeMillis() % 100000L) / 1000.0;
		for (Cluster cluster : this.clusters) {
			int argb = 0xFF000000 | cluster.entry().color.rgb();
			int soft = 0x90000000 | cluster.entry().color.rgb();
			Vec3 base = cluster.pos();
			Vec3 tip = base.add(0.0, BEAM_HEIGHT, 0.0);
			line(base.add(0.0, 0.25, 0.0), tip.add(0.0, -0.45, 0.0), soft, 2.0F, top);

			// Kryształ na szczycie.
			double spin = time * 1.6;
			double bob = Math.sin(time * 2.0) * 0.12;
			Vec3 center = tip.add(0.0, bob, 0.0);
			Vec3 up = center.add(0.0, 0.45, 0.0);
			Vec3 down = center.add(0.0, -0.45, 0.0);
			Vec3[] ring = new Vec3[4];
			for (int i = 0; i < 4; i++) {
				double a = spin + i * Math.PI / 2.0;
				ring[i] = center.add(Math.cos(a) * 0.3, 0.0, Math.sin(a) * 0.3);
			}

			for (int i = 0; i < 4; i++) {
				line(up, ring[i], argb, 2.5F, top);
				line(down, ring[i], argb, 2.5F, top);
				line(ring[i], ring[(i + 1) % 4], argb, 2.5F, top);
			}

			// Pierścień jadący w górę wiązki i bledniejący.
			double phase = time * 0.6 % 1.0;
			double ry = base.y + 0.2 + phase * (BEAM_HEIGHT - 0.8);
			double rr = 0.55 - phase * 0.3;
			int fade = (int) (0xC0 * (1.0 - phase)) << 24 | cluster.entry().color.rgb();
			Vec3 prev = null;
			for (int i = 0; i <= 8; i++) {
				double a = -spin + i * Math.PI / 4.0;
				Vec3 point = new Vec3(base.x + Math.cos(a) * rr, ry, base.z + Math.sin(a) * rr);
				if (prev != null) {
					line(prev, point, fade, 2.0F, top);
				}

				prev = point;
			}

			// Ramka przy ziemi wokół itemu.
			AABB box = new AABB(base.x - 0.35, base.y, base.z - 0.35, base.x + 0.35, base.y + 0.5, base.z + 0.35);
			var frame = Gizmos.cuboid(box, GizmoStyle.strokeAndFill(argb, 1.5F, 0x28000000 | cluster.entry().color.rgb()));
			if (top) {
				frame.setAlwaysOnTop();
			}

			if (this.labels.on()) {
				String label = cluster.entry().displayName() + (cluster.count() > 1 ? " x" + cluster.count() : "");
				Gizmos.billboardTextOverMob(cluster.first(), 0, label, argb, 0.4F);
			}
		}
	}

	private static void line(Vec3 from, Vec3 to, int argb, float width, boolean top) {
		var line = Gizmos.line(from, to, argb, width);
		if (top) {
			line.setAlwaysOnTop();
		}
	}

	/** Do testu i do HUD-u: ile skupisk jest teraz podświetlonych. */
	public int clusterCount() {
		return this.clusters.size();
	}

	/** Nazwa enchantu w języku gry z poziomem rzymskim, np. "Ostrość V". */
	public static String enchantName(String id, int level) {
		Identifier key = Identifier.tryParse(id);
		String base = key == null ? id : Component.translatable("enchantment." + key.getNamespace() + "." + key.getPath()).getString();
		return base + " " + Component.translatable("enchantment.level." + level).getString();
	}

	public static String lower(String text) {
		return text.toLowerCase(Locale.ROOT);
	}
}
