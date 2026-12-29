package pl.kerf.project.gui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.Module;
import pl.kerf.project.module.Modules;

/**
 * Cofnij / ponów dla zmian w menu (Ctrl+Z, Ctrl+Y albo Ctrl+Shift+Z). Menu nie musi zgłaszać każdej zmiany: po każdym
 * kliknięciu, puszczeniu myszy, klawiszu i scrollu porównuje wartości widocznych ustawień (i przełączniki modułów) z ostatnim
 * stanem, a różnice zapisuje jako jeden krok. Szybkie kolejne zmiany tej samej opcji (pisanie, kółko myszy) łączą się w jeden krok.
 */
public final class SettingsHistory {
	/** Zmiany tej samej opcji w takim odstępie łączą się w jeden krok. */
	private static final long MERGE_MS = 1200L;
	private static final int LIMIT = 100;

	/** Jedna wartość: ustawienie albo przełącznik modułu (setting == null). */
	private record Change(Module module, Setting<?> setting, Object before, Object after) {
		Object key() {
			return this.setting != null ? this.setting : this.module;
		}
	}

	private record Step(List<Change> changes, long time) {
	}

	private final Deque<Step> undo = new ArrayDeque<>();
	private final Deque<Step> redo = new ArrayDeque<>();
	private final Map<Object, Object> baseline = new IdentityHashMap<>();
	private final Map<Object, Module> owners = new IdentityHashMap<>();

	public SettingsHistory() {
		this.rebase();
	}

	/** Bieżące wartości jako punkt odniesienia (bez zapisywania kroku). */
	public void rebase() {
		this.baseline.clear();
		this.owners.clear();
		for (Module module : Modules.ALL) {
			this.baseline.put(module, module.wanted());
			this.owners.put(module, module);
			for (Setting<?> setting : module.settings) {
				// Ukryte ustawienia (dane list, edytory z własnym stanem) mają własne ekrany: ich nie cofamy.
				if (!setting.hidden) {
					this.baseline.put(setting, setting.get());
					this.owners.put(setting, module);
				}
			}
		}
	}

	private static Object current(Object key) {
		return key instanceof Setting<?> setting ? setting.get() : ((Module) key).wanted();
	}

	/** Porównuje z ostatnim stanem i zapisuje różnice jako krok; true, gdy coś się zmieniło. */
	public boolean capture() {
		List<Change> changes = new ArrayList<>();
		for (Map.Entry<Object, Object> entry : this.baseline.entrySet()) {
			Object now = current(entry.getKey());
			if (!Objects.equals(now, entry.getValue())) {
				Object key = entry.getKey();
				changes.add(new Change(this.owners.get(key), key instanceof Setting<?> s ? s : null, entry.getValue(), now));
				entry.setValue(now);
			}
		}

		if (changes.isEmpty()) {
			return false;
		}

		long now = System.currentTimeMillis();
		Step last = this.undo.peek();
		if (last != null && changes.size() == 1 && last.changes.size() == 1 && last.changes.getFirst().key() == changes.getFirst().key() && last.time != 0L && now - last.time < MERGE_MS) {
			// Ta sama opcja chwilę po poprzedniej zmianie: jeden krok od pierwszej wartości do ostatniej.
			Change first = last.changes.getFirst();
			this.undo.pop();
			if (!Objects.equals(first.before, changes.getFirst().after)) {
				this.undo.push(new Step(List.of(new Change(first.module, first.setting, first.before, changes.getFirst().after)), now));
			}
		} else {
			this.undo.push(new Step(changes, now));
			while (this.undo.size() > LIMIT) {
				this.undo.removeLast();
			}
		}

		this.redo.clear();
		return true;
	}

	/** Zamyka ostatni krok: następna zmiana tej samej opcji będzie osobnym krokiem. */
	public void seal() {
		Step last = this.undo.poll();
		if (last != null) {
			this.undo.push(new Step(last.changes, 0L));
		}
	}

	public boolean canUndo() {
		return !this.undo.isEmpty();
	}

	public boolean canRedo() {
		return !this.redo.isEmpty();
	}

	/** Cofa ostatni krok; zwraca nazwę zmienionej opcji (do powiadomienia) albo null, gdy nie było czego cofać. */
	public String undo() {
		this.capture();
		Step step = this.undo.poll();
		if (step == null) {
			return null;
		}

		this.apply(step, true);
		this.redo.push(new Step(step.changes, 0L));
		return describe(step);
	}

	/** Ponawia cofnięty krok; zwraca nazwę opcji albo null. */
	public String redo() {
		this.capture();
		Step step = this.redo.poll();
		if (step == null) {
			return null;
		}

		this.apply(step, false);
		// Czas 0: ponowiony krok nie łączy się z następną zmianą.
		this.undo.push(new Step(step.changes, 0L));
		return describe(step);
	}

	@SuppressWarnings("unchecked")
	private void apply(Step step, boolean back) {
		for (Change change : step.changes) {
			Object value = back ? change.before : change.after;
			if (change.setting != null) {
				((Setting<Object>) change.setting).set(value);
			} else {
				change.module.setEnabled((Boolean) value);
			}

			this.baseline.put(change.key(), current(change.key()));
		}
	}

	private static String describe(Step step) {
		Change change = step.changes.getFirst();
		String what = change.setting != null ? pl.kerf.project.Lang.t(change.setting.label) : pl.kerf.project.Lang.t(change.module.name);
		return step.changes.size() == 1 ? what : what + " (+" + (step.changes.size() - 1) + ")";
	}

	/** Ctrl+Z (cofnij), Ctrl+Y albo Ctrl+Shift+Z (ponów); na macOS też Cmd. 0 = nie ten skrót. */
	public static int shortcut(int key, int modifiers) {
		boolean ctrl = (modifiers & (com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL | com.mojang.blaze3d.platform.InputConstants.MOD_SUPER)) != 0;
		boolean shift = (modifiers & com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT) != 0;
		if (!ctrl) {
			return 0;
		}

		if (key == com.mojang.blaze3d.platform.InputConstants.KEY_Z) {
			return shift ? 2 : 1;
		}

		return key == com.mojang.blaze3d.platform.InputConstants.KEY_Y ? 2 : 0;
	}
}
