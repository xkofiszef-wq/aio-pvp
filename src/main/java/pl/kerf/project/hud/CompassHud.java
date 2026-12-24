package pl.kerf.project.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import pl.kerf.project.config.Setting;
import pl.kerf.project.module.HudModule;

/** Compass strip: the directions slide under a small pointer as the player turns and fade out at both ends. */
public final class CompassHud extends HudModule {
	private static final String[] NAMES = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
	private static final int HEIGHT = 20;
	private static final int DEGREES_HEIGHT = 11;
	/** Distance from the end of the strip over which letters and ticks fade out. */
	private static final float FADE = 26.0F;

	public final Setting.Num width = this.add(new Setting.Num("width", "Szerokość", 140, 80, 240, 10, " px"));
	public final Setting.Num span = this.add(new Setting.Num("span", "Widoczny kąt", 120, 60, 240, 10, "°"));
	public final Setting.Bool backgroundEnabled = this.add(new Setting.Bool("background_enabled", "Tło", true));
	public final Setting.Color background = this.add(new Setting.Color("background", "Kolor tła", 0xC0101014, true));
	public final Setting.Num rounding = this.add(new Setting.Num("rounding", "Zaokrąglenie rogów", 0, 0, 8, 1, " px"));
	public final Setting.Color marker = this.add(new Setting.Color("marker", "Kolor środka", 0xFFFF4040, false));

	public final Setting.Bool degrees = this.add(new Setting.Bool("degrees", "Pokaż stopnie", true));

	private int shownDegrees = -1;
	private String degreesText = "";

	public CompassHud() {
		super("compass", "Direction", "Kompas z kierunkami świata.", false, 0.5F, 0.0F, 0.5F, 0.0F, 0.0F, 22.0F);
	}

	@Override
	public int width(Minecraft client, boolean editing) {
		return this.width.i();
	}

	@Override
	public int height(Minecraft client, boolean editing) {
		return this.degrees.on() ? HEIGHT + DEGREES_HEIGHT : HEIGHT;
	}

	@Override
	protected void draw(GuiGraphics context, Minecraft client, DeltaTracker tickCounter, boolean editing) {
		int w = this.width.i();
		float span = this.span.f();
		// Yaw w grze: 0 = południe, 180 = północ. Kompas: 0 = północ, rośnie zgodnie z ruchem wskazówek zegara.
		float heading = Mth.wrapDegrees(client.player.getViewYRot(tickCounter.getGameTimeDeltaPartialTick(true)) + 180.0F);
		if (this.backgroundEnabled.on()) {
			if (this.rounding.i() > 0) {
				pl.kerf.libs.theme.Draw.roundExact(context, 0, 0, w, HEIGHT, this.rounding.i(), this.background.argb());
			} else {
				context.fill(0, 0, w, HEIGHT, this.background.argb());
			}
		}
		context.enableScissor(0, 0, w, HEIGHT);
		for (int angle = 0; angle < 360; angle += 15) {
			float offset = Mth.wrapDegrees(angle - heading) * w / span;
			float alpha = Math.min(1.0F, (w / 2.0F - Math.abs(offset)) / FADE);
			if (alpha < 0.05F) {
				continue;
			}

			// Moved by the matrix, not by whole pixels, so a slow turn glides instead of jumping.
			context.pose().pushMatrix();
			context.pose().translate(w / 2 + offset, 0.0F);
			if (angle % 45 == 0) {
				String name = NAMES[angle / 45];
				int color = angle == 0 ? 0xFF6060 : angle % 90 == 0 ? 0xFFFFFF : 0xA8B0B8;
				context.drawString(client.font, name, -(client.font.width(name) - 1) / 2, 5, fade(color, alpha), true);
				context.fill(0, HEIGHT - 6, 1, HEIGHT - 1, fade(0xD0D0D0, alpha));
			} else {
				context.fill(0, HEIGHT - 4, 1, HEIGHT - 1, fade(0x808080, alpha));
			}

			context.pose().popMatrix();
		}

		context.disableScissor();
		// The pointer sits above the letters, so it never crosses the direction being read.
		int middle = w / 2;
		for (int row = 0; row < 3; row++) {
			context.fill(middle - 2 + row, 1 + row, middle + 3 - row, 2 + row, this.marker.argb());
		}

		if (this.degrees.on()) {
			int value = Math.floorMod(Math.round(heading), 360);
			if (value != this.shownDegrees) {
				this.shownDegrees = value;
				this.degreesText = value + "°";
			}

			// Centered by the digits: the degree sign hangs to the right.
			int digits = client.font.width(this.degreesText) - client.font.width("°");
			context.drawString(client.font, this.degreesText, middle - (digits - 1) / 2, HEIGHT + 3, 0xFFFFFFFF, true);
		}
	}

	private static int fade(int rgb, float alpha) {
		return Math.round(alpha * 255.0F) << 24 | rgb;
	}
}
