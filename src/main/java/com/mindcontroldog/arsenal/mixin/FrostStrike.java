package com.mindcontroldog.arsenal.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.mindcontroldog.bistro.Actor")
abstract class FrostStrike {
	@Redirect(
		method = "doHurtTarget",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"
		)
	)
	private boolean freeze(LivingEntity target, MobEffectInstance original) {
		return target.addEffect(new MobEffectInstance(MobEffects.FREEZING, 100));
	}
}
