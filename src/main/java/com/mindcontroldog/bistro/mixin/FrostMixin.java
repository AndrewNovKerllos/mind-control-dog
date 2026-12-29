package com.mindcontroldog.bistro.mixin;

import com.mindcontroldog.bistro.Bistro;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MeleeAttackGoal.class)
abstract class FrostMixin {
	@Shadow
	@Final
	protected PathfinderMob mob;

	@Shadow
	private int ticksUntilNextAttack;

	@Unique
	private int bistroCycle;

	@Inject(method = "resetAttackCooldown", at = @At("TAIL"))
	private void delay(CallbackInfo ci) {
		if (this.mob.getType() == Bistro.BOSS && ++this.bistroCycle % 3 == 0) {
			this.ticksUntilNextAttack++;
		}
		if (this.mob.hasEffect(Bistro.FROST)) {
			this.ticksUntilNextAttack = Math.round(this.ticksUntilNextAttack * 1.25F);
		}
	}
}
