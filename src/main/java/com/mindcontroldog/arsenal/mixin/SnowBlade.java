package com.mindcontroldog.arsenal.mixin;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mindcontroldog.bistro.Bistro$2")
abstract class SnowBlade {
	@Inject(method = "hurtEnemy", at = @At("TAIL"))
	private void blizzard(ItemStack stack, LivingEntity target, LivingEntity attacker, CallbackInfo ci) {
		if (!(target.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		target.addEffect(new MobEffectInstance(MobEffects.FREEZING, 100));
		Vec3 dir = target.position().subtract(attacker.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
		Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.53D, 0.0D);
		double radius = Math.max(0.85D, target.getBbWidth() * 0.8D);
		for (int i = -10; i <= 10; i++) {
			double angle = i * 0.154D;
			double sin = radius * Math.sin(angle);
			Vec3 point = center
				.subtract(dir.scale(radius * 0.65D * Math.cos(angle)))
				.add(-dir.z * sin, sin * 0.64D, dir.x * sin);
			serverLevel.sendParticles(
				ParticleTypes.SNOWFLAKE,
				point.x,
				point.y,
				point.z,
				2,
				0.04D,
				0.045D,
				0.04D,
				0.018D
			);
		}
	}
}
