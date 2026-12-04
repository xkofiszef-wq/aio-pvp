package pl.kerf.project.gui;

import java.util.List;
import pl.kerf.project.module.Module;

/**
 * Karta grupy w menu: łączy kilka pokrewnych funkcji (np. Party i Party List). Nie jest zapisywana w configu ani
 * nie trafia do {@code Modules.ALL}: tylko menu pokazuje ją jako rozwijaną kartę, a jej przełącznik włącza/wyłącza
 * wszystkich członków naraz.
 */
public final class GroupModule extends Module {
	public final List<Module> members;

	GroupModule(String id, String name, String description, List<Module> members) {
		super(id, name, description, members.get(0).category, false);
		this.members = members;
	}

	@Override
	public boolean on() {
		for (Module member : this.members) {
			if (member.on()) {
				return true;
			}
		}

		return false;
	}

	@Override
	public void toggle() {
		boolean target = !this.on();
		for (Module member : this.members) {
			if (member.on() != target) {
				member.toggle();
			}
		}
	}

	public int enabledCount() {
		int count = 0;
		for (Module member : this.members) {
			count += member.on() ? 1 : 0;
		}

		return count;
	}
}
