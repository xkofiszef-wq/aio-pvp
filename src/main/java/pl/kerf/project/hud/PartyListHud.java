package pl.kerf.project.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.Party;

/**
 * Lista party na ekranie: główka i nick każdego członka (bez ikon głosu). Leader ma złoty nick,
 * a osoby offline są przyciemnione. Bez party element znika; w edytorze HUD pokazuje przykładową listę.
 */
public final class PartyListHud extends HudModule {
	private static final int PAD = 3;
	private static final int ROW = 11;
	private static final int HEAD = 8;
	private static final List<String> SAMPLE = List.of("Party Member", "Party Member", "Party Member");

	public final Setting.Bool background = this.add(new Setting.Bool("background", "Tło", true));
	public final Setting.Color backgroundColor = this.add(new Setting.Color("background_color", "Kolor tła", 0x90101420, true));
	public final Setting.Bool leader = this.add(new Setting.Bool("leader", "Złoty nick leadera", true));

	private int partyVersion = -1;
	private List<String> names = List.of();

	public PartyListHud() {
		super("party_list", "Party List", "Członkowie party na ekranie: główka i nick, leader na złoto, offline przyciemnieni.",
			false, 0.0F, 0.0F, 0.0F, 0.0F, 4.0F, 4.0F);
	}

	/** Nicki odświeżane tylko po zmianie w party (ty pierwszy), nie co klatkę. */
	private List<String> shown(Minecraft client, boolean editing) {
		Party party = Modules.PARTY;
		if (party.version() != this.partyVersion) {
			this.partyVersion = party.version();
			List<String> list = new ArrayList<>();
			String me = client.player != null ? client.player.getName().getString() : "";
			for (Map.Entry<String, Party.Role> entry : party.roles().entrySet()) {
				if (entry.getKey().equalsIgnoreCase(me)) {
					list.addFirst(entry.getKey());
				} else {
					list.add(entry.getKey());
				}
			}

			this.names = List.copyOf(list);
		}

		if (!party.inParty()) {
			return editing ? SAMPLE : List.of();
		}

		return this.names;
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		List<String> names = this.shown(client, editing);
		int w = 0;
		for (String name : names) {
			w = Math.max(w, client.font.width(name));
		}

		return names.isEmpty() ? 0 : PAD + HEAD + 3 + w + PAD;
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		List<String> names = this.shown(client, editing);
		return names.isEmpty() ? 0 : PAD * 2 + names.size() * ROW - 2;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		List<String> names = this.shown(client, editing);
		if (names.isEmpty()) {
			return;
		}

		if (this.background.on()) {
			context.fill(0, 0, this.width(client, editing), this.height(client, editing), this.backgroundColor.argb());
		}

		Party party = Modules.PARTY;
		boolean sample = names == SAMPLE;
		for (int i = 0; i < names.size(); i++) {
			String name = names.get(i);
			int y = PAD + i * ROW;
			boolean online = sample || party.isOnline(name) || client.player != null && name.equalsIgnoreCase(client.player.getName().getString());
			PlayerInfo info = client.getConnection() != null ? client.getConnection().getPlayerInfo(name) : null;
			var skin = info != null ? pl.kerf.project.gui.SkinFaces.skin(info) : DefaultPlayerSkin.get(UUIDUtil.createOfflinePlayerUUID(name));
			int tint = online ? 0xFFFFFFFF : 0x80FFFFFF;
			if (info != null) {
				pl.kerf.project.gui.SkinFaces.remember(name, info);
			}

			if (info != null || !pl.kerf.project.gui.SkinFaces.draw(context, name, null, PAD, y, HEAD, tint)) {
				//? if <26.1.2 {
				net.minecraft.client.gui.components.PlayerFaceRenderer.draw(context, skin, PAD, y, HEAD, tint);
				//?} else {
				/*net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(context, skin, PAD, y, HEAD, tint);
				*///?}
			}
			int color = !online ? 0xFF8C92A0 : this.leader.on() && !sample && party.isLeaderName(name) ? 0xFFFFD25E : 0xFFF0F1F5;
			context.drawString(client.font, name, PAD + HEAD + 3, y, color, true);
		}
	}
}
