package com.mindcontroldog.ice.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mindcontroldog.bistro.Bistro$2", remap = false)
public class IceSound {
	@Inject(method = "hurtEnemy", at = @At("TAIL"))
	private void mindcontroldog$iceImpact(ItemStack stack, LivingEntity target, LivingEntity attacker, CallbackInfo ci) {
		if (!(target.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 pos = target.position().add(0.0D, target.getBbHeight() * 0.53D, 0.0D);
		float basePitch = 0.96F + level.getRandom().nextFloat() * 0.08F;
		level.playSound(
			null,
			pos.x,
			pos.y,
			pos.z,
			SoundEvents.BRITTLE_ICE_CRACK,
			SoundSource.PLAYERS,
			0.95F,
			basePitch * 0.88F
		);
		level.playSound(
			null,
			pos.x,
			pos.y,
			pos.z,
			SoundEvents.ICE_BALL_BREAK,
			SoundSource.PLAYERS,
			0.68F,
			basePitch * 1.18F
		);
	}
}
