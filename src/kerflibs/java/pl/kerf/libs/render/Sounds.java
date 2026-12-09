package pl.kerf.libs.render;

//? if >=26.4 {
/*import net.minecraft.core.Holder;
*///?}
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/** Dźwięk interfejsu; 26.4 przyjmuje Holder zamiast samego zdarzenia. */
public final class Sounds {
	private Sounds() {
	}

	public static SimpleSoundInstance forUI(SoundEvent event, float pitch, float volume) {
		//? if >=26.4 {
		/*return SimpleSoundInstance.forUI(Holder.direct(event), pitch, volume);
		*///?} else {
		return SimpleSoundInstance.forUI(event, pitch, volume);
		//?}
	}
}
