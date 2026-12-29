package pl.kerf.project.module;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.kerf.project.config.Setting;

/**
 * Zoom: przybliżenie na klawisz (przytrzymanie albo przełączanie), z kółkiem myszy do zmiany powiększenia,
 * płynnym przejściem, opcjonalną kamerą filmową i mniejszą czułością myszy. FOV zmienia ZoomMixin tylko dla widoku świata
 * (ręka w kadrze zostaje bez zmian).
 */
public final class Zoom extends Module {
	/** Klawisz zoomu (Opcje -> Sterowanie); ustawia go ModuleKeys. */
	public static KeyMapping key;
	private static final float MIN = 1.2F;
	private static final float MAX = 40.0F;
	/** Magnification of one notch of the wheel. */
	private static final double NOTCH = 1.3;
	public final Setting.Mode keyMode = this.add(new Setting.Mode("key_mode", "Działanie klawisza", 0, "Przytrzymaj", "Przełącz"));
	public final Setting.Num level = this.add(new Setting.Num("level", "Powiększenie na start", 4.0, MIN, 30.0, 0.5, "x"));
	public final Setting.Bool scroll = this.add(new Setting.Bool("scroll", "Kółko myszy zmienia powiększenie", true));
	public final Setting.Bool remember = this.add(new Setting.Bool("remember", "Zapamiętaj powiększenie z kółka", false));
	public final Setting.Bool smooth = this.add(new Setting.Bool("smooth", "Płynne przybliżanie", true));
	public final Setting.Bool soft = this.add(new Setting.Bool("soft", "Łagodny start i koniec", true));
	public final Setting.Num speed = this.add(new Setting.Num("speed", "Szybkość przejścia", 10.0, 2.0, 30.0, 1.0));
	public final Setting.Bool cinematic = this.add(new Setting.Bool("cinematic", "Kamera filmowa", false));
	public final Setting.Bool sensitivity = this.add(new Setting.Bool("sensitivity", "Mniejsza czułość myszy przy zoomie", true));
	private boolean active;
	private boolean toggled;
	/** Powiększenie z tej sesji zoomu (kółko myszy je zmienia). */
	private float runtime = 4.0F;
	/** Aktualne, wygładzone powiększenie (1 = brak). */
	private float current = 1.0F;
	/** Logarithm of the magnification and its speed: equal steps of it look equal, so zooming in and out feels the same. */
	private double position;
	private double velocity;
	private long last = System.nanoTime();
	private boolean savedSmoothCamera;

	Zoom() {
		super("zoom", "Zoom", "Przybliżenie na klawisz z kółkiem myszy, płynnym przejściem i kamerą filmową.", Category.VISUALS, false);
		this.preview = false;
	}

	public void tick(Minecraft client) {
		//? if <26.2 {
		boolean usable = this.on() && key != null && client.player != null && client.screen == null;
		//?} else {
		/*boolean usable = this.on() && key != null && client.player != null && client.gui.screen() == null;
		*///?}
		boolean want;
		if (this.keyMode.is(1)) {
			while (key != null && key.consumeClick()) {
				this.toggled = !this.toggled;
			}

			want = usable && this.toggled;
		} else {
			want = usable && key.isDown();
		}

		if (!usable) {
			this.toggled = false;
		}

		if (want && !this.active) {
			this.active = true;
			this.runtime = this.level.f();
			this.savedSmoothCamera = client.options.smoothCamera;
			if (this.cinematic.on()) {
				client.options.smoothCamera = true;
			}
		} else if (!want && this.active) {
			this.active = false;
			client.options.smoothCamera = this.savedSmoothCamera;
			if (this.remember.on()) {
				this.level.set((double) this.runtime);
			}
		}
	}

	/** Kółko myszy podczas zoomu zmienia powiększenie zamiast slotu w hotbarze; true = zdarzenie zużyte. */
	public boolean scroll(double amount) {
		if (!this.active || !this.scroll.on() || amount == 0.0) {
			return false;
		}

		this.runtime = Math.clamp(this.runtime * (float) Math.pow(NOTCH, amount), 1.0F, MAX);
		return true;
	}

	/** Magnification of this frame (>= 1). The key is read here too: once per tick would start the zoom up to 50 ms late. */
	public float factor() {
		this.tick(Minecraft.getInstance());
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		return this.step(this.on() && this.active ? this.runtime : 1.0F, dt);
	}

	/**
	 * Moves towards the target, the same at any frame rate and without overshooting. Soft: like a critically damped spring that
	 * starts and stops gently. Otherwise at full speed from the first frame.
	 */
	public float step(float target, float dt) {
		double goal = Math.log(target);
		double distance = this.position - goal;
		if (!this.smooth.on() || Math.abs(distance) < 1.0E-4 && Math.abs(this.velocity) < 1.0E-3) {
			this.position = goal;
			this.velocity = 0.0;
			this.current = target;
			return target;
		}

		if (!this.soft.on()) {
			this.current += (target - this.current) * (1.0F - (float) Math.exp(-this.speed.f() * dt));
			this.position = Math.log(this.current);
			this.velocity = 0.0;
			return this.current;
		}

		// 1.6: the zoom takes as long as it did for the same value of the setting before the spring.
		double stiffness = this.speed.f() * 1.6;
		double decay = Math.exp(-stiffness * dt);
		double push = (this.velocity + stiffness * distance) * dt;
		this.velocity = (this.velocity - stiffness * push) * decay;
		this.position = goal + (distance + push) * decay;
		this.current = (float) Math.exp(this.position);
		return this.current;
	}

	/** FOV po zoomie: powiększenie liczone na obrazie (tangens połowy kąta), tak jak robi to obiektyw. */
	public float apply(float fov) {
		float factor = this.factor();
		if (factor <= 1.001F) {
			return fov;
		}

		return (float) Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(fov) / 2.0) / factor));
	}

	/** Whether the hands and what they hold are left out of the picture now. */
	public boolean hidesHand() {
		return this.active;
	}

	/** Walking shakes the picture as many times more as it is magnified, so the zoom takes that much out of the bobbing. */
	public void applyBobbing(Matrix4f bobbing, PoseStack matrices) {
		float part = 1.0F / Math.max(1.0F, this.current);
		Vector3f move = bobbing.getTranslation(new Vector3f()).mul(part);
		Quaternionf turn = new Quaternionf().slerp(bobbing.getNormalizedRotation(new Quaternionf()), part);
		matrices.mulPose(new Matrix4f().translationRotate(move, turn));
	}

	public boolean zoomed() {
		return this.current > 1.001F;
	}

	/** Mnożnik ruchu myszy: im większe powiększenie, tym mniejszy (kamera filmowa ma własne wygładzanie vanilla). */
	public double turnFactor() {
		return this.sensitivity.on() && this.current > 1.001F ? 1.0 / this.current : 1.0;
	}
}
