package com.mindcontroldog.effect;

import com.mindcontroldog.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Endurance ("忍耐") status effect:
 * - Granted for 5 minutes when holding a Red Sausage (or after Satisfied wears off).
 * - If Endurance finishes its full countdown without the player using the Red Sausage to gain
 *   Satisfied ("满足"), transitions the entity into Edging ("寸止").
 */
public class EnduranceMobEffect extends MobEffect {
	public EnduranceMobEffect() {
		super(MobEffectCategory.NEUTRAL, 0xE8AE30);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return duration == 1;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
		MobEffectInstance inst = entity.getEffect(ModEffects.ENDURANCE);
		if (inst != null && !inst.isInfiniteDuration() && inst.getDuration() == 1
			&& !entity.hasEffect(ModEffects.SATISFIED)) {
			RedSausageEffectManager.scheduleEndOfTick(() -> {
				if (entity.isAlive()
					&& !entity.hasEffect(ModEffects.SATISFIED)
					&& !entity.hasEffect(ModEffects.ENDURANCE)) {
					entity.addEffect(new MobEffectInstance(
						ModEffects.EDGING,
						MobEffectInstance.INFINITE_DURATION,
						0,
						false,
						true,
						true
					));
					if (entity instanceof ServerPlayer sp) {
						sp.sendOverlayMessage(
							Component.translatable("message.mindcontroldog.effect.edging_started")
								.withStyle(ChatFormatting.RED)
						);
					}
				}
			});
		}
		return true;
	}
}
