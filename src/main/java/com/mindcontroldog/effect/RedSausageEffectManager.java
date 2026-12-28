package com.mindcontroldog.effect;

import com.mindcontroldog.item.RedSausageItem;
import com.mindcontroldog.registry.ModEffects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Coordinates Red Sausage status effect lifecycles on the server:
 * - Safely executes deferred status effect transitions at the end of the server tick (avoiding
 *   ConcurrentModificationException inside LivingEntity#tickEffects).
 * - Grants 5 minutes of Endurance ("忍耐") to any player carrying a Red Sausage who does not
 *   currently have Endurance, Edging, or Satisfied.
 */
public final class RedSausageEffectManager {
	private static final Queue<Runnable> END_OF_TICK_QUEUE = new ConcurrentLinkedQueue<>();

	private RedSausageEffectManager() {
	}

	public static void scheduleEndOfTick(Runnable action) {
		END_OF_TICK_QUEUE.add(action);
	}

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> END_OF_TICK_QUEUE.clear());

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Runnable pending;
			while ((pending = END_OF_TICK_QUEUE.poll()) != null) {
				pending.run();
			}

			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (!player.isAlive() || player.isSpectator()) {
					continue;
				}

				if (player.hasEffect(ModEffects.SATISFIED)) {
					if (player.hasEffect(ModEffects.EDGING)) {
						player.removeEffect(ModEffects.EDGING);
					}
					if (player.hasEffect(ModEffects.ENDURANCE)) {
						player.removeEffect(ModEffects.ENDURANCE);
					}
					continue;
				}

				if (RedSausageItem.hasRedSausage(player)
					&& !player.hasEffect(ModEffects.ENDURANCE)
					&& !player.hasEffect(ModEffects.EDGING)) {
					player.addEffect(new MobEffectInstance(
						ModEffects.ENDURANCE,
						RedSausageItem.ENDURANCE_DURATION_TICKS,
						0,
						false,
						true,
						true
					));
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.effect.endurance_started")
							.withStyle(ChatFormatting.YELLOW)
					);
				}
			}
		});
	}
}
