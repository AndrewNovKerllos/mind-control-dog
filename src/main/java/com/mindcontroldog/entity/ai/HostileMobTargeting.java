package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.TanZhanEntity;
import com.mindcontroldog.entity.ZhangChenyuEntity;
import com.mindcontroldog.mixin.MobAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Registers an entity-load listener so hostile mobs (Enemy, excluding neutral mobs like
 * Enderman or Zombified Piglin and the Ender Dragon) actively target and attack both
 * Tan Zhan ("谈战") and Zhang Chenyu ("张宸宇").
 */
public final class HostileMobTargeting {
	private HostileMobTargeting() {
	}

	public static void initialize() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (!(entity instanceof Mob mob)) {
				return;
			}
			if (!(mob instanceof Enemy) || mob instanceof NeutralMob || mob instanceof EnderDragon) {
				return;
			}

			GoalSelector targetSelector = ((MobAccessor) mob).mindcontroldog$getTargetSelector();
			for (WrappedGoal wrapped : targetSelector.getAvailableGoals()) {
				if (wrapped.getGoal() instanceof HostileTargetModCharactersGoal) {
					return;
				}
			}

			targetSelector.addGoal(2, new HostileTargetModCharactersGoal(mob));
		});
	}

	private static final class HostileTargetModCharactersGoal extends NearestAttackableTargetGoal<PathfinderMob> {
		HostileTargetModCharactersGoal(Mob mob) {
			super(
				mob,
				PathfinderMob.class,
				10,
				true,
				false,
				(target, level) -> target instanceof TanZhanEntity || target instanceof ZhangChenyuEntity
			);
		}
	}
}
