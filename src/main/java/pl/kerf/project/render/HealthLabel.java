package pl.kerf.project.render;

import java.util.Locale;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;
import pl.kerf.project.module.Modules;

/**
 * Tekst wskaźnika zdrowia przy nicku. Serca to sprite'y z atlasu GUI (te same co na pasku zdrowia),
 * więc texture pack, który zmienia serca na pasku, zmienia je też nad głową.
 */
public final class HealthLabel {
	private static final Component FULL = sprite("hud/heart/full");
	private static final Component HALF = sprite("hud/heart/half");
	private static final Component EMPTY = sprite("hud/heart/container");
	private static final Component ABSORB_FULL = sprite("hud/heart/absorbing_full");
	private static final Component ABSORB_HALF = sprite("hud/heart/absorbing_half");
	private static final int RED = 0xFF5555;
	private static final int GOLD = 0xFFAA00;
	private static final int MAX_HEARTS = 10;
	/** Ustawiane na czas wysłania etykiety z sercami, żeby renderer etykiet pominął jej tło. */
	public static boolean submitting;
	/** Set while hearts without a name are submitted: drawn once, in full color, and hidden by blocks in front of them. */
	public static boolean solid;
	/**
	 * Gotowe etykiety: ten sam stan zdrowia daje zawsze ten sam tekst, więc nie składamy go co klatkę dla każdego gracza.
	 * Klucz zawiera styl i wszystkie liczby, od których zależy wygląd.
	 */
	private static final java.util.Map<Long, Component> CACHE = new java.util.HashMap<>();

	private HealthLabel() {
	}

	private static Component sprite(String path) {
		return Component.object(new AtlasSprite(AtlasIds.GUI, Identifier.withDefaultNamespace(path)));
	}

	public static Component build(float health, float maxHealth, float absorption) {
		// Tak jak pasek vanilla: zaokrąglenie w górę do pełnych punktów (pół serca).
		int points = Math.max(0, (int) Math.ceil(health));
		int absorptionPoints = Modules.HEALTH.absorption.on() ? Math.max(0, (int) Math.ceil(absorption)) : 0;
		int style = Modules.HEALTH.style.get();
		int max = Math.max(0, (int) Math.ceil(maxHealth));
		long key = (long) style << 60 | (long) Math.min(points, 0xFFFFF) << 40 | (long) Math.min(max, 0xFFFFF) << 20 | Math.min(absorptionPoints, 0xFFFFF);
		Component cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}

		if (CACHE.size() > 512) {
			// shortcut: czyścimy całość zamiast LRU; przy tylu różnych stanach zdrowia i tak budujemy od nowa.
			CACHE.clear();
		}

		Component text = compose(points, maxHealth, absorptionPoints);
		CACHE.put(key, text);
		return text;
	}

	/**
	 * Hearts of an entity without a visible name: a player whose name the server hides, and a mob or someone invisible when these options are on.
	 * Players with a visible name have their hearts next to it (PlayerEntityRendererMixin), so here they get null.
	 */
	public static Component extra(net.minecraft.world.entity.LivingEntity entity, boolean named) {
		Modules.Health module = Modules.HEALTH;
		var client = net.minecraft.client.Minecraft.getInstance();
		if (!module.on() || skipped(entity) || entity.distanceToSqr(client.player) > module.distance.get() * module.distance.get()) {
			return null;
		}

		boolean invisible = entity.isInvisible();
		boolean mob = entity instanceof net.minecraft.world.entity.Mob;
		boolean player = entity instanceof net.minecraft.world.entity.Avatar;
		// A visible mannequin without a name is a decoration, so only real players count there.
		boolean nameless = player && !named && (invisible || entity instanceof net.minecraft.world.entity.player.Player);
		if (invisible && (!module.invisible.on() || pl.kerf.project.module.ServerRules.blocking(pl.kerf.project.module.ServerRules.INVISIBLE_HEARTS) != null) || mob && !invisible && !module.mobs.on() || !mob && !nameless) {
			return null;
		}

		// Like Player Health Indicators Invisible Support: only someone whose armor is visible anyway.
		if (invisible && !armored(entity)) {
			return null;
		}

		return build(entity.getHealth(), entity.getMaxHealth(), entity.getAbsorptionAmount());
	}

	/** Never a label of ours over these: yourself, the dead, spectators, and everyone while the HUD is hidden (F1). */
	public static boolean skipped(net.minecraft.world.entity.LivingEntity entity) {
		var client = net.minecraft.client.Minecraft.getInstance();
		return client.player == null || entity == client.player || entity.isDeadOrDying() || entity.isSpectator()
			//? if <26.2 {
			|| client.options.hideGui;
			//?} else {
			/*|| client.gui.hud.isHidden();
			*///?}
	}

	private static boolean armored(net.minecraft.world.entity.LivingEntity entity) {
		for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
			if (slot.getType() == net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR && !entity.getItemBySlot(slot).isEmpty()) {
				return true;
			}
		}

		return false;
	}

	private static Component compose(int points, float maxHealth, int absorptionPoints) {
		MutableComponent text = Component.empty();
		if (Modules.HEALTH.style.is(0)) {
			// Jeden rząd jak na pasku: max 10 serc, nadmiar zdrowia (np. z atrybutów) ucinamy.
			int slots = Math.max(1, Math.min(MAX_HEARTS, (int) Math.ceil(maxHealth / 2.0F)));
			int full = Math.min(slots, points / 2);
			boolean half = full < slots && points % 2 == 1;
			int empty = slots - full - (half ? 1 : 0);
			repeat(text, FULL, full);
			if (half) {
				text.append(HALF);
			}

			repeat(text, EMPTY, empty);
			if (absorptionPoints > 0) {
				int absorbFull = Math.min(MAX_HEARTS, absorptionPoints / 2);
				repeat(text, ABSORB_FULL, absorbFull);
				if (absorbFull < MAX_HEARTS && absorptionPoints % 2 == 1) {
					text.append(ABSORB_HALF);
				}
			}
		} else {
			float fraction = maxHealth > 0.0F ? points / maxHealth : 1.0F;
			int color = fraction > 0.6F ? 0x55FF55 : fraction > 0.3F ? 0xFFFF55 : RED;
			text.append(Component.literal(hearts(points) + " ").withColor(color));
			text.append(FULL);
			if (absorptionPoints > 0) {
				text.append(Component.literal(" +" + hearts(absorptionPoints) + " ").withColor(GOLD));
				text.append(ABSORB_FULL);
			}
		}

		return text;
	}

	private static void repeat(MutableComponent text, Component part, int count) {
		for (int i = 0; i < count; i++) {
			text.append(part);
		}
	}

	/** Punkty zdrowia jako liczba serc: 10 -> "5", 11 -> "5.5". */
	private static String hearts(int points) {
		return points % 2 == 0 ? String.valueOf(points / 2) : String.format(Locale.ROOT, "%.1f", points / 2.0F);
	}
}
