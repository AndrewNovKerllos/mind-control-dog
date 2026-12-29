package com.mindcontroldog.mixin;

import com.mindcontroldog.entity.XiongMiaoMiao;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.PotionTags;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures Kill-Fool form Xiong Miao Miao takes water/splash damage from ANY thrown splash potion,
 * not only water bottles handled by vanilla PotionTags.HURTS_WATER_SENSITIVE_ENTITIES.
 */
@Mixin(AbstractThrownPotion.class)
public abstract class SplashPotionFlamePandaMixin {
	@Inject(method = "onHit", at = @At("TAIL"))
	private void mindcontroldog$hurtFlamePandaOnSplash(HitResult hitResult, CallbackInfo ci) {
		AbstractThrownPotion self = (AbstractThrownPotion) (Object) this;
		if (!(self.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		PotionContents contents = self.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		boolean alreadyHurtByVanillaWater = contents.is(PotionTags.HURTS_WATER_SENSITIVE_ENTITIES);

		AABB box = self.getBoundingBox().inflate(4.0D, 2.0D, 4.0D);
		for (XiongMiaoMiao panda : serverLevel.getEntitiesOfClass(XiongMiaoMiao.class, box)) {
			if (!panda.isAlive() || !panda.flame() || self.distanceToSqr(panda) >= 16.0D) {
				continue;
			}
			if (!alreadyHurtByVanillaWater) {
				panda.hurtServer(
					serverLevel,
					self.damageSources().indirectMagic(self, self.getOwner()),
					2.0F
				);
			}
			serverLevel.sendParticles(
				ParticleTypes.SMOKE,
				panda.getX(),
				panda.getY() + panda.getBbHeight() * 0.6D,
				panda.getZ(),
				10,
				0.35D,
				0.35D,
				0.35D,
				0.04D
			);
			serverLevel.playSound(
				null,
				panda.getX(),
				panda.getY(),
				panda.getZ(),
				SoundEvents.FIRE_EXTINGUISH,
				SoundSource.NEUTRAL,
				0.7F,
				1.3F
			);
		}
	}
}
