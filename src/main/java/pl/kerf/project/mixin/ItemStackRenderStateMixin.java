package pl.kerf.project.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.EnemyInfo;
import pl.kerf.project.render.ItemTintExt;

/** Enemy Info: kolor tarczy zapisany przy wyciąganiu przedmiotu z ręki, podawany ShieldSpecialRenderer na czas rysowania. */
@Mixin(ItemStackRenderState.class)
public class ItemStackRenderStateMixin implements ItemTintExt {
	@Unique
	private int aio$tint;

	@Override
	public int aio$tint() {
		return this.aio$tint;
	}

	@Override
	public void aio$setTint(int tint) {
		this.aio$tint = tint;
	}

	/** Każde przeliczenie stanu (też w GUI i na ziemi) zaczyna od clear(), więc kolor nie zostaje po innym przedmiocie. */
	@Inject(method = "clear", at = @At("HEAD"))
	private void aio$clearTint(CallbackInfo ci) {
		this.aio$tint = 0;
	}

	@Inject(method = "submit", at = @At("HEAD"))
	private void aio$startTint(CallbackInfo ci) {
		EnemyInfo.renderTint = this.aio$tint;
	}

	@Inject(method = "submit", at = @At("RETURN"))
	private void aio$endTint(CallbackInfo ci) {
		EnemyInfo.renderTint = 0;
	}
}
