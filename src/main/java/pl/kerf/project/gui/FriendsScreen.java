package pl.kerf.project.gui;

import net.minecraft.client.gui.screens.Screen;

/** Friends with their own place in the menu: the friends page of {@link PartyScreen}, without the party tabs. */
public final class FriendsScreen extends PartyScreen {
	public FriendsScreen(Screen parent) {
		super(parent, "Znajomi");
	}

	@Override
	int tab() {
		return FRIENDS;
	}
}
