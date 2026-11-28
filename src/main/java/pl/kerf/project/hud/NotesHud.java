package pl.kerf.project.hud;

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import pl.kerf.project.Lang;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.NoteFormat;
import pl.kerf.project.module.HudModule;
import pl.kerf.project.module.Modules;
import pl.kerf.project.module.PartyNotes;

/**
 * Notatki party przypięte na ekran: nagłówek "Notes", a pod nim treść przypiętych notatek z kratkami zadań (odhaczone są
 * przekreślone). Notatkę przypinasz w menu party (zakładka Notatki). Bez przypiętych notatek element znika.
 */
public final class NotesHud extends HudModule {
	private static final int PAD = 4;
	private static final int GAP = 5;
	private static final String EXAMPLE = "**Baza** 120 64 -300\n- [x] Zebrać żelazo\n- [ ] Enchant miecza";

	public final Setting.Num maxWidth = this.add(new Setting.Num("max_width", "Szerokość", 150, 90, 300, 5, " px"));
	public final Setting.Bool author = this.add(new Setting.Bool("author", "Autor notatki", true));
	public final Setting.Bool background = this.add(new Setting.Bool("background", "Tło", true));
	public final Setting.Color backgroundColor = this.add(new Setting.Color("background_color", "Kolor tła", 0x90101420, true));

	private static final PartyNotes.Note SAMPLE = PartyNotes.example(EXAMPLE);
	private int partyVersion = -1;
	private List<String> names = List.of();
	private List<PartyNotes.Note> pinned = List.of();

	public NotesHud() {
		super("party_notes", "Notes", "Notatki party przypięte na ekran (przypinasz je w menu party, zakładka Notatki), z zadaniami do odhaczania.",
			false, 0.0F, 0.45F, 0.0F, 0.0F, 4.0F, 0.0F);
	}

	/** Nicki i przypięte notatki odświeżane tylko po zmianie w party, nie co klatkę. */
	private void refresh() {
		if (Modules.PARTY.version() != this.partyVersion) {
			this.partyVersion = Modules.PARTY.version();
			this.names = List.copyOf(Modules.PARTY.roles().keySet());
			this.pinned = Modules.PARTY.notes.pinnedNotes();
		}
	}

	private List<String> names() {
		this.refresh();
		return this.names;
	}

	/** Przypięte notatki albo (w edytorze HUD, gdy nic nie jest przypięte) przykładowa. */
	private List<PartyNotes.Note> shown(boolean editing) {
		this.refresh();
		if (this.pinned.isEmpty()) {
			return editing ? List.of(SAMPLE) : List.of();
		}

		return this.pinned;
	}

	private int textWidth() {
		return this.maxWidth.i() - 2 * PAD;
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		return this.shown(editing).isEmpty() ? 0 : this.maxWidth.i();
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		List<PartyNotes.Note> notes = this.shown(editing);
		if (notes.isEmpty()) {
			return 0;
		}

		int h = PAD + 10;
		for (PartyNotes.Note note : notes) {
			h += GAP;
			if (this.author.on()) {
				h += 9;
			}

			h += NoteFormat.layout(client.font, note.text, this.names(), this.textWidth(), 0xFFF0F1F5).size() * 10;
		}

		return h + PAD - 1;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		List<PartyNotes.Note> notes = this.shown(editing);
		if (notes.isEmpty()) {
			return;
		}

		int w = this.width(client, editing);
		int h = this.height(client, editing);
		if (this.background.on()) {
			context.fill(0, 0, w, h, this.backgroundColor.argb());
		}

		context.drawString(client.font, Component.literal("Notes").withStyle(Style.EMPTY.withBold(true)), PAD, PAD, 0xFFF0F1F5, true);
		int y = PAD + 10;
		for (PartyNotes.Note note : notes) {
			y += GAP;
			if (this.author.on()) {
				context.drawString(client.font, Lang.t("od ") + note.author, PAD, y, NoteFormat.NAME, true);
				y += 9;
			}

			for (NoteFormat.Line line : NoteFormat.layout(client.font, note.text, this.names(), this.textWidth(), 0xFFF0F1F5)) {
				int x = PAD;
				if (line.task()) {
					if (line.first()) {
						NoteFormat.checkbox(context, x, y + 1, line.done(), 0xFFC2C6D0, 0xFF6CC98E);
					}

					x += NoteFormat.TASK_INDENT;
				}

				context.drawString(client.font, line.text(), x, y, 0xFFF0F1F5, true);
				y += 10;
			}
		}
	}
}
