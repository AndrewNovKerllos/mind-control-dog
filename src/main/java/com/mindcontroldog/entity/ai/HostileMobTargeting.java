package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.TanZhanEntity;
import com.mindcontroldog.entity.YiShuEntity;
import com.mindcontroldog.entity.ZhangChenyuEntity;
import com.mindcontroldog.mixin.MobAccessor;
import java.util.EnumSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Registers entity-load listeners so:
 * 1. Hostile mobs (Enemy, excluding NeutralMob and EnderDragon) actively attack Tan Zhan and Zhang Chenyu.
 * 2. ALL mobs (hostile, neutral, and passive — excluding Yi Shu itself and EnderDragon) actively target
 *    and attack Yi Shu ("异鼠"). Passive mobs lacking ATTACK_DAMAGE receive a safe melee-chase goal.
 */
public final class HostileMobTargeting {
	private HostileMobTargeting() {
	}

	public static void initialize() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (!(entity instanceof Mob mob) || mob instanceof EnderDragon) {
				return;
			}

			GoalSelector targetSelector = ((MobAccessor) mob).mindcontroldog$getTargetSelector();
			GoalSelector goalSelector = ((MobAccessor) mob).mindcontroldog$getGoalSelector();

			// 1. Hostile mobs actively target Tan Zhan and Zhang Chenyu.
			if (mob instanceof Enemy && !(mob instanceof NeutralMob)) {
				boolean hasModCharGoal = false;
				for (WrappedGoal wrapped : targetSelector.getAvailableGoals()) {
					if (wrapped.getGoal() instanceof HostileTargetModCharactersGoal) {
						hasModCharGoal = true;
						break;
					}
				}
				if (!hasModCharGoal) {
					targetSelector.addGoal(2, new HostileTargetModCharactersGoal(mob));
				}
			}

			// 2. ALL mobs (except Yi Shu itself) actively target and attack Yi Shu.
			if (!(mob instanceof YiShuEntity)) {
				boolean hasYiShuTargetGoal = false;
				for (WrappedGoal wrapped : targetSelector.getAvailableGoals()) {
					if (wrapped.getGoal() instanceof TargetYiShuGoal) {
						hasYiShuTargetGoal = true;
						break;
					}
				}
				if (!hasYiShuTargetGoal) {
					targetSelector.addGoal(2, new TargetYiShuGoal(mob));
				}

				// Passive mobs without ATTACK_DAMAGE need an explicit chase-and-hit goal to attack Yi Shu.
				if (mob instanceof PathfinderMob pathfinder && mob.getAttribute(Attributes.ATTACK_DAMAGE) == null) {
					boolean hasPassiveAttack = false;
					for (WrappedGoal wrapped : goalSelector.getAvailableGoals()) {
						if (wrapped.getGoal() instanceof PassiveAttackYiShuGoal) {
							hasPassiveAttack = true;
							break;
						}
					}
					if (!hasPassiveAttack) {
						goalSelector.addGoal(2, new PassiveAttackYiShuGoal(pathfinder));
					}
				}
			}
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

	private static final class TargetYiShuGoal extends NearestAttackableTargetGoal<YiShuEntity> {
		TargetYiShuGoal(Mob mob) {
			super(mob, YiShuEntity.class, 5, true, false, null);
		}
	}

	private static final class PassiveAttackYiShuGoal extends Goal {
		private final PathfinderMob mob;
		private int attackCooldown;
		private int repathTicks;

		PassiveAttackYiShuGoal(PathfinderMob mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			LivingEntity target = this.mob.getTarget();
			return target instanceof YiShuEntity && target.isAlive() && this.mob.distanceToSqr(target) <= 576.0D;
		}

		@Override
		public boolean canContinueToUse() {
			return this.canUse();
		}

		@Override
		public void start() {
			this.repathTicks = 0;
		}

		@Override
		public void stop() {
			this.mob.getNavigation().stop();
		}

		@Override
		public void tick() {
			LivingEntity target = this.mob.getTarget();
			if (!(target instanceof YiShuEntity) || !target.isAlive()) {
				return;
			}
			this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
			if (--this.repathTicks <= 0) {
				this.repathTicks = 6;
				this.mob.getNavigation().moveTo(target, 1.25D);
			}
			if (this.attackCooldown > 0) {
				this.attackCooldown--;
			}
			double reach = (this.mob.getBbWidth() + target.getBbWidth()) * 0.65D + 0.9D;
			if (this.attackCooldown <= 0 && this.mob.distanceToSqr(target) <= reach * reach) {
				this.attackCooldown = 20;
				this.mob.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
				if (this.mob.level() instanceof ServerLevel serverLevel) {
					target.hurtServer(serverLevel, this.mob.damageSources().mobAttack(this.mob), 2.0F);
				}
			}
		}
	}
}
