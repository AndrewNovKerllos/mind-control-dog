package com.mindcontroldog.effect;

import com.mindcontroldog.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Edging ("寸止") status effect:
 * - Deals 0.5 armor-bypassing damage every 1 second (20 ticks) until death.
 * - Continuously emits red heart particles (ParticleTypes.HEART) around the afflicted entity.
 * - Immediately cancelled whenever Satisfied ("满足") is active.
 */
public class EdgingMobEffect extends MobEffect {
	public static final int DAMAGE_INTERVAL_TICKS = 20; // 1 second
	public static final float DAMAGE_PER_SECOND = 0.5F;
	private static final int HEART_PARTICLE_INTERVAL_TICKS = 8;

	public EdgingMobEffect() {
		super(MobEffectCategory.HARMFUL, 0xE62244, ParticleTypes.HEART);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
		if (entity.hasEffect(ModEffects.SATISFIED)) {
			// Returning false instructs LivingEntity#tickEffects to safely remove this effect via iterator.remove().
			return false;
		}

		int tick = entity.tickCount;
		if (tick % HEART_PARTICLE_INTERVAL_TICKS == 0) {
			level.sendParticles(
				ParticleTypes.HEART,
				entity.getX(),
				entity.getY() + entity.getBbHeight() * 0.75D,
				entity.getZ(),
				2,
				0.35D,
				0.35D,
				0.35D,
				0.02D
			);
		}

		if (tick % DAMAGE_INTERVAL_TICKS == 0) {
			entity.hurtServer(level, level.damageSources().generic(), DAMAGE_PER_SECOND);
		}

		return true;
	}
}
