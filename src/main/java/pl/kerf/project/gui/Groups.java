package pl.kerf.project.gui;

import java.util.List;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/** Grupy pokrewnych funkcji pokazywane w menu jako rozwijane karty. Pozostałe funkcje zostają osobno. */
public final class Groups {
	public static final GroupModule PARTY = new GroupModule("group_party", "Party",
		"Party, lista party i głosowania", List.of(Modules.PARTY, Modules.PARTY_LIST, Modules.PARTY_VOTE));
	public static final GroupModule INFO = new GroupModule("group_info", "Info",
		"Liczniki i wskaźniki na ekranie: FPS, ping, CPS, zegar i inne",
		List.of(Modules.FPS, Modules.PING, Modules.CPS, Modules.DAY, Modules.CLOCK, Modules.LAG_DETECTOR, Modules.COMPASS));
	public static final GroupModule STATUS = new GroupModule("group_status", "Player Status",
		"Stan twojej postaci: zbroja, przedmioty, mikstury, bieg i sytuacja jedzenia",
		List.of(Modules.ARMOR_HUD, Modules.ITEM_PREVIEW, Modules.POTION_STATUS, Modules.SPRINT_STATUS, Modules.SATURATION));
	public static final GroupModule HAND = new GroupModule("group_hand", "View and Hand",
		"Wygląd ręki, totemu, animacji i widoku łódki",
		List.of(Modules.VIEW_MODEL, Modules.TOTEM, Modules.INVISIBLE_HAND, Modules.OLD_ANIMATIONS, Modules.BOAT_VIEW));
	public static final GroupModule CLEAN = new GroupModule("group_clean", "Clean View",
		"Czystszy obraz: jasność, brak przeszkadzających efektów i nakładek",
		List.of(Modules.FULLBRIGHT, Modules.CLEAR_VIEW, Modules.NO_CAMERA_SHAKE, Modules.LOW_FIRE, Modules.NO_POTION_PARTICLES,
			Modules.NO_EXPLOSION_PARTICLES, Modules.OWN_NAME, Modules.SHIELD));
	public static final GroupModule PITCH = new GroupModule("group_pitch", "Pitch",
		"Kąt lotu elytrą i naciągu łuku",
		List.of(Modules.ELYTRA_PITCH, Modules.BOW_PITCH));

	public static final GroupModule SURVIVAL = new GroupModule("group_survival", "Survival",
		"Przydatne w survivalu: blokada przedmiotów, ochrona narzędzi i bloków, liczniki i ekwipunek na ekranie",
		List.of(Modules.LOCK_ITEMS, Modules.ANTI_BREAK, Modules.SHULKER_GLOW, Modules.ANTI_AMETHYST, Modules.ELDER_GUARDIAN,
			Modules.ANTI_STRIP, Modules.DEATH_COUNTER, Modules.TOOLS_STATS, Modules.BREEDING_TIMER, Modules.INVENTORY_VIEWER, Modules.SLEEP_TIMER));

	public static final GroupModule TEXTURE = new GroupModule("group_texture", "Texture",
		"Wygląd świata i interfejsu: ukrywanie roślin i szkła, żyłka wędki, kolory serc, głodu i XP",
		List.of(Modules.HIDE_FOLIAGE, Modules.CLEAR_GLASS, Modules.FISHING_LINE, Modules.CUSTOM_HEALTH, Modules.CUSTOM_HUNGER, Modules.CUSTOM_XP));

	public static final List<GroupModule> ALL = List.of(PARTY, INFO, STATUS, HAND, CLEAN, PITCH, SURVIVAL, TEXTURE);

	private Groups() {
	}

	/** Grupa, do której należy funkcja, albo null. */
	public static GroupModule of(Module module) {
		for (GroupModule group : ALL) {
			if (group.members.contains(module)) {
				return group;
			}
		}

		return null;
	}
}
