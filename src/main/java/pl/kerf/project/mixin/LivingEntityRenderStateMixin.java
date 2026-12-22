package pl.kerf.project.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pl.kerf.project.render.LivingStateExt;

/** Dokleja do stanu renderowania dane, których vanilla tam nie kopiuje (zdrowie, postęp efektu trafienia). */
@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements LivingStateExt {
	@Unique
	private float aio$hurtProgress;
	@Unique
	private float aio$health;
	@Unique
	private float aio$maxHealth;
	@Unique
	private float aio$absorption;
	@Unique
	private boolean aio$attackHit;
	@Unique
	private net.minecraft.network.chat.Component aio$enemyInfo;
	@Unique
	private net.minecraft.network.chat.Component aio$hearts;
	@Unique
	private int[] aio$partGlow;
	@Unique
	private int[] aio$armorTint;

	@Override
	public net.minecraft.network.chat.Component aio$hearts() {
		return this.aio$hearts;
	}

	@Override
	public void aio$setHearts(net.minecraft.network.chat.Component hearts) {
		this.aio$hearts = hearts;
	}

	@Override
	public int[] aio$armorTint() {
		return this.aio$armorTint;
	}

	@Override
	public void aio$setArmorTint(int[] tints) {
		this.aio$armorTint = tints;
	}

	@Override
	public int[] aio$partGlow() {
		return this.aio$partGlow;
	}

	@Override
	public void aio$setPartGlow(int[] colors) {
		this.aio$partGlow = colors;
	}

	@Override
	public net.minecraft.network.chat.Component aio$enemyInfo() {
		return this.aio$enemyInfo;
	}

	@Override
	public void aio$setEnemyInfo(net.minecraft.network.chat.Component info) {
		this.aio$enemyInfo = info;
	}

	@Override
	public float aio$hurtProgress() {
		return this.aio$hurtProgress;
	}

	@Override
	public float aio$health() {
		return this.aio$health;
	}

	@Override
	public float aio$maxHealth() {
		return this.aio$maxHealth;
	}

	@Override
	public float aio$absorption() {
		return this.aio$absorption;
	}

	@Override
	public boolean aio$attackHit() {
		return this.aio$attackHit;
	}

	@Override
	public void aio$setAttackHit(boolean attackHit) {
		this.aio$attackHit = attackHit;
	}

	@Override
	public void aio$set(float hurtProgress, float health, float maxHealth, float absorption) {
		this.aio$hurtProgress = hurtProgress;
		this.aio$health = health;
		this.aio$maxHealth = maxHealth;
		this.aio$absorption = absorption;
	}
}
