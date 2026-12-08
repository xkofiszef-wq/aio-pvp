package pl.kerf.project.gui.lib;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import pl.kerf.project.gui.theme.FlatButton;

/** Zakładki jako przyciski w rzędzie: wybrana jest PRIMARY, reszta SECONDARY; szerokość wg etykiety + 20 px. */
public final class Tabs {
	private Tabs() {
	}

	/** Tworzy przyciski zakładek (rejestruje je przez register) i zwraca ich węzły do wstawienia w Stack.row. */
	public static List<Node> create(Font font, String[] names, int selected, int height, IntConsumer onSelect, Consumer<FlatButton> register) {
		List<Node> nodes = new ArrayList<>();
		for (int i = 0; i < names.length; i++) {
			int index = i;
			FlatButton button = FlatButton.builder(Component.literal(names[i]), b -> onSelect.accept(index))
				.dimensions(0, 0, 10, height).style(selected == i ? FlatButton.Style.PRIMARY : FlatButton.Style.SECONDARY).build();
			register.accept(button);
			nodes.add(Leaf.widget(button).w(font.width(names[i]) + 20));
		}

		return nodes;
	}
}
