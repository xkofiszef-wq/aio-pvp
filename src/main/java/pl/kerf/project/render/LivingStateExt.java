package pl.kerf.project.render;

/** Dodatkowe dane doklejane mixinem do LivingEntityRenderState. */
public interface LivingStateExt {
	/** 1 = świeże trafienie, 0 = brak efektu. */
	float aio$hurtProgress();

	float aio$health();

	float aio$maxHealth();

	float aio$absorption();

	void aio$set(float hurtProgress, float health, float maxHealth, float absorption);

	/** Czy encja dostała niedawno cios od innej encji (a nie np. obrażenia od ognia). */
	boolean aio$attackHit();

	void aio$setAttackHit(boolean attackHit);

	/** Enemy Info: gotowy wiersz przy nicku (tarcza, jabłko, efekty) albo null. */
	net.minecraft.network.chat.Component aio$enemyInfo();

	void aio$setEnemyInfo(net.minecraft.network.chat.Component info);

	/** Hearts of a mob or of someone invisible (no name to put them next to), or null. */
	net.minecraft.network.chat.Component aio$hearts();

	void aio$setHearts(net.minecraft.network.chat.Component hearts);

	/** Item Tracker, tryb "tylko przedmiot": kolory części (ItemTracker.PART_*) albo null. */
	int[] aio$partGlow();

	void aio$setPartGlow(int[] colors);

	/** Enemy Info: kolory elementów zbroi wg wytrzymałości (EnemyInfo.armorSlot) albo null. */
	int[] aio$armorTint();

	void aio$setArmorTint(int[] tints);
}
