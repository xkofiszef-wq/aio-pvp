package pl.kerf.project.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.kerf.project.config.Setting;
import pl.kerf.project.gui.theme.Anim;
import pl.kerf.project.gui.theme.Draw;
import pl.kerf.project.gui.theme.Theme;
import pl.kerf.project.module.HudModule;

/**
 * Keystrokes: W/A/S/D, lewy i prawy przycisk myszy (z CPS) i spacja. Wciśnięty klawisz płynnie przechodzi w kolor
 * "wciśnięty"; napisy to klawisze faktycznie przypisane w Sterowaniu (np. Z zamiast W na układzie AZERTY).
 */
public class KeystrokesHud extends HudModule {
	private static final int KEY = 22;
	private static final int GAP = 2;

	public final Setting.Bool mouse = this.add(new Setting.Bool("mouse", "Przyciski myszy", true));
	public final Setting.Bool cps = this.add(new Setting.Bool("cps", "CPS na przyciskach myszy", true));
	public final Setting.Bool space = this.add(new Setting.Bool("space", "Spacja", true));
	public final Setting.Color background = this.add(new Setting.Color("background", "Tło klawisza", 0x80101010, true));
	public final Setting.Color pressed = this.add(new Setting.Color("pressed", "Tło wciśniętego", 0xC8FFFFFF, true));
	public final Setting.Color text = this.add(new Setting.Color("text", "Tekst", 0xFFFFFFFF, false));
	public final Setting.Color pressedText = this.add(new Setting.Color("pressed_text", "Tekst wciśniętego", 0xFF101010, false));
	public final Setting.Num rounding = this.add(new Setting.Num("rounding", "Zaokrąglenie rogów", 2, 0, 6, 1, " px"));

	private final Anim[] fades = {new Anim(0.0F, 22.0F), new Anim(0.0F, 22.0F), new Anim(0.0F, 22.0F), new Anim(0.0F, 22.0F),
		new Anim(0.0F, 22.0F), new Anim(0.0F, 22.0F), new Anim(0.0F, 22.0F)};

	public KeystrokesHud() {
		super("keystrokes", "Keystrokes", "Klawisze ruchu, przyciski myszy z CPS i spacja: widać, co wciskasz (do nagrań i treningu).",
			false, 0.0F, 0.0F, 0.0F, 0.0F, 4.0F, 120.0F);
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		return 3 * KEY + 2 * GAP;
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		int h = 2 * KEY + GAP;
		if (this.mouse.on()) {
			h += GAP + KEY;
		}

		if (this.space.on()) {
			h += GAP + 10;
		}

		return h;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		var options = client.options;
		int row = KEY + GAP;
		this.key(context, client, 0, options.keyUp, KEY + GAP, 0, KEY, KEY, null);
		this.key(context, client, 1, options.keyLeft, 0, row, KEY, KEY, null);
		this.key(context, client, 2, options.keyDown, KEY + GAP, row, KEY, KEY, null);
		this.key(context, client, 3, options.keyRight, 2 * (KEY + GAP), row, KEY, KEY, null);
		int y = 2 * row;
		if (this.mouse.on()) {
			int half = (3 * KEY + GAP) / 2;
			this.key(context, client, 4, options.keyAttack, 0, y, half, KEY, this.cps.on() ? CpsTracker.left() + " CPS" : null);
			this.key(context, client, 5, options.keyUse, half + GAP, y, 3 * KEY + 2 * GAP - half - GAP, KEY, this.cps.on() ? CpsTracker.right() + " CPS" : null);
			y += row;
		}

		if (this.space.on()) {
			this.key(context, client, 6, options.keyJump, 0, y, 3 * KEY + 2 * GAP, 10, "");
		}
	}

	/** Jeden klawisz; sub = druga linia (CPS), "" = bez napisu (spacja: tylko pasek). */
	private void key(GuiGraphics context, Minecraft client, int index, KeyMapping mapping, int x, int y, int w, int h, String sub) {
		float t = this.fades[index].to(mapping.isDown());
		int bg = Theme.mix(this.background.argb(), this.pressed.argb(), t);
		if (this.rounding.i() > 0) {
			Draw.roundExact(context, x, y, w, h, this.rounding.i(), bg);
		} else {
			context.fill(x, y, x + w, y + h, bg);
		}

		int color = Theme.mix(this.text.argb() | 0xFF000000, this.pressedText.argb() | 0xFF000000, t);
		if (sub != null && sub.isEmpty()) {
			// Spacja: krótka kreska na środku zamiast napisu.
			context.fill(x + w / 2 - 8, y + h / 2, x + w / 2 + 8, y + h / 2 + 1, color);
			return;
		}

		String label = Draw.fit(client.font, mapping.getTranslatedKeyMessage().getString(), w - 4);
		if (sub == null) {
			context.drawString(client.font, label, x + (w - client.font.width(label)) / 2, y + (h - 8) / 2, color, false);
		} else {
			context.drawString(client.font, label, x + (w - client.font.width(label)) / 2, y + 3, color, false);
			context.pose().pushMatrix();
			context.pose().translate(x + w / 2.0F, y + 13);
			context.pose().scale(0.75F, 0.75F);
			context.drawString(client.font, sub, -client.font.width(sub) / 2, 0, color, false);
			context.pose().popMatrix();
		}
	}
}
