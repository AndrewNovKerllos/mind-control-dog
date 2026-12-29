package com.mindcontroldog.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes Mob#targetSelector so HostileMobTargeting can attach attack goals targeting
 * Tan Zhan and Zhang Chenyu to vanilla and modded hostile mobs.
 */
@Mixin(Mob.class)
public interface MobAccessor {
	@Accessor("targetSelector")
	GoalSelector mindcontroldog$getTargetSelector();

	@Accessor("goalSelector")
	GoalSelector mindcontroldog$getGoalSelector();
}
