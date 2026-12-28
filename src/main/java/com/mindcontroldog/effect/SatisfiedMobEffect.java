package com.mindcontroldog.effect;

import com.mindcontroldog.item.RedSausageItem;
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
 * Satisfied ("满足") status effect:
 * - Heals 1.0 HP every 3 seconds (60 ticks).
 * - Cancels Edging ("寸止") and Endurance ("忍耐") while active.
 * - Upon expiring naturally, automatically grants a fresh 5-minute Endurance ("忍耐") status.
 */
public class SatisfiedMobEffect extends MobEffect {
	public static final int HEAL_INTERVAL_TICKS = 60; // 3 seconds
	public static final float HEAL_AMOUNT = 1.0F;

	public SatisfiedMobEffect() {
		super(MobEffectCategory.BENEFICIAL, 0xFFE484);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
		if (entity.hasEffect(ModEffects.EDGING) || entity.hasEffect(ModEffects.ENDURANCE)) {
			RedSausageEffectManager.scheduleEndOfTick(() -> {
				if (entity.isAlive() && entity.hasEffect(ModEffects.SATISFIED)) {
					entity.removeEffect(ModEffects.EDGING);
					entity.removeEffect(ModEffects.ENDURANCE);
				}
			});
		}

		MobEffectInstance inst = entity.getEffect(ModEffects.SATISFIED);
		int tickSample = (inst != null && !inst.isInfiniteDuration()) ? inst.getDuration() : entity.tickCount;
		if (tickSample % HEAL_INTERVAL_TICKS == 0 && entity.getHealth() < entity.getMaxHealth()) {
			entity.heal(HEAL_AMOUNT);
		}

		if (inst != null && !inst.isInfiniteDuration() && inst.getDuration() == 1) {
			RedSausageEffectManager.scheduleEndOfTick(() -> {
				if (entity.isAlive()
					&& !entity.hasEffect(ModEffects.SATISFIED)
					&& !entity.hasEffect(ModEffects.ENDURANCE)
					&& !entity.hasEffect(ModEffects.EDGING)) {
					entity.addEffect(new MobEffectInstance(
						ModEffects.ENDURANCE,
						RedSausageItem.ENDURANCE_DURATION_TICKS,
						0,
						false,
						true,
						true
					));
					if (entity instanceof ServerPlayer sp) {
						sp.sendOverlayMessage(
							Component.translatable("message.mindcontroldog.effect.endurance_restarted")
								.withStyle(ChatFormatting.YELLOW)
						);
					}
				}
			});
		}

		return true;
	}
}
