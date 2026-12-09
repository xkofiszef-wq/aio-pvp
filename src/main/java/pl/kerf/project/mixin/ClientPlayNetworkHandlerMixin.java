package pl.kerf.project.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kerf.project.module.FightTracker;
import pl.kerf.project.module.Modules;

@Mixin(ClientPacketListener.class)
public class ClientPlayNetworkHandlerMixin {
	/**
	 * Fight Report: zużyty totem przeciwnika (status 35). TAIL wykonuje się tylko w wątku gry: wywołanie z wątku
	 * sieci kończy się wcześniej wyjątkiem przerzucającym pakiet do wątku gry.
	 */
	@Inject(method = "handleEntityEvent", at = @At("TAIL"))
	private void aio$totemPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return;
		}

		if (packet.getEventId() == 18) {
			Modules.BREEDING_TIMER.loveStarted(packet.getEntity(client.level));
		} else if (packet.getEventId() == 35) {
			FightTracker.totemPop(packet.getEntity(client.level));
		} else if (packet.getEventId() == 30) {
			// Status 30 = tarcza wyłączona (siekierą); Enemy Info pokazuje ją na czerwono.
			if (Modules.ENEMY_INFO.on()) {
				Modules.ENEMY_INFO.shieldDisabled(packet.getEntity(client.level));
			}
		} else if (packet.getEventId() == 29) {
			// Status 29 = cios zablokowany tarczą (starsze serwery); nowsze grają tylko dźwięk, łapany niżej.
			Modules.ENEMY_INFO.blocked(packet.getEntity(client.level));
		} else if (packet.getEventId() == 3) {
			// Status 3 = śmierć (serwer wysyła go zawsze, nawet gdy nie podaje prawdziwego HP innych graczy).
			FightTracker.died(packet.getEntity(client.level));
			Modules.ENEMY_INFO.forget(packet.getEntity(client.level));
			pl.kerf.project.hud.ToolsStatsHud.died(packet.getEntity(client.level));
		}
	}

	/**
	 * Enemy Info: dźwięk zbicia tarczy przy graczu. Nowsze wersje grają go jako zwykły dźwięk w świecie zamiast statusu 30,
	 * więc łapiemy oba. Porównujemy po nazwie dźwięku, bo typ stałej różni się między wersjami.
	 */
	@Inject(method = "handleSoundEvent", at = @At("TAIL"))
	private void aio$shieldBreakSound(ClientboundSoundPacket packet, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.level != null && Modules.ENEMY_INFO.on()
			&& "item.shield.break".equals(packet.getSound().value().location().getPath())) {
			Modules.ENEMY_INFO.shieldSound(client, packet.getX(), packet.getY(), packet.getZ());
		} else if (client.level != null && "item.shield.block".equals(packet.getSound().value().location().getPath())) {
			Modules.ENEMY_INFO.blockSound(client, packet.getX(), packet.getY(), packet.getZ());
		}
	}

	/** Enemy Info: ten sam dźwięk, gdy serwer przypina go do encji (wtedy znamy gracza od razu). */
	@Inject(method = "handleSoundEntityEvent", at = @At("TAIL"))
	private void aio$shieldBreakEntitySound(ClientboundSoundEntityPacket packet, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.level != null && Modules.ENEMY_INFO.on()
			&& "item.shield.break".equals(packet.getSound().value().location().getPath())) {
			Modules.ENEMY_INFO.shieldDisabled(client.level.getEntity(packet.getId()));
		} else if (client.level != null && "item.shield.block".equals(packet.getSound().value().location().getPath())) {
			Modules.ENEMY_INFO.blocked(client.level.getEntity(packet.getId()));
		}
	}

	/** Fight Report: serwer potwierdził obrażenia encji, czyli cios naprawdę wszedł (TAIL = już w wątku gry). */
	@Inject(method = "handleDamageEvent", at = @At("TAIL"))
	private void aio$confirmedHit(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.level != null) {
			net.minecraft.world.entity.Entity target = client.level.getEntity(packet.entityId());
			FightTracker.damaged(target);
			Modules.ENEMY_INFO.damaged(target, client.level.getEntity(packet.sourceCauseId()));
			pl.kerf.project.hud.ReachHud.damaged(target);
			// Obrażenia ze sprawcą (gracz, mob, pocisk) to uderzenie; ogień, lawa i upadek nie mają sprawcy (id -1).
			if (target != null && (packet.sourceCauseId() >= 0 || packet.sourceDirectId() >= 0) && !aio$fireIgnored(target, packet)) {
				pl.kerf.project.render.HitTracker.mark(target);
			}
		}
	}

	/** Płonący gracz z odpornością na ogień nie dostaje obrażeń, więc palenie się nie jest uderzeniem (niektóre serwery przypisują je podpalającemu). */
	private static boolean aio$fireIgnored(net.minecraft.world.entity.Entity target, ClientboundDamageEventPacket packet) {
		if (!(target instanceof net.minecraft.world.entity.LivingEntity living) || !living.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)) {
			return false;
		}

		var type = packet.sourceType();
		return type.is(net.minecraft.world.damagesource.DamageTypes.IN_FIRE) || type.is(net.minecraft.world.damagesource.DamageTypes.ON_FIRE)
			|| type.is(net.minecraft.world.damagesource.DamageTypes.LAVA) || type.is(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR);
	}
}
