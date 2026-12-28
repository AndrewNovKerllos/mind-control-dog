package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.ZhangChenyuEntity;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Pickpocket & escape goal for Zhang Chenyu:
 * 1. When a player is strictly within 30 blocks and holds at least one stealable inventory item,
 *    approaches the player, randomly steals 1 item from their inventory, and enters flee mode.
 * 2. Runs away from the victim player until at least 30 blocks away.
 * 3. Immediately yields if attacked (so MeleeAttackGoal counterattacks) or if HP drops below 4.
 */
public class StealAndFleeGoal extends Goal {
	private static final double STEAL_REACH_SQ = 2.3D * 2.3D;

	private final ZhangChenyuEntity zhang;
	private final double approachSpeed;
	private final double fleeSpeed;
	@Nullable
	private Player approachTarget;
	private int recalcPathTicks;

	public StealAndFleeGoal(ZhangChenyuEntity zhang, double approachSpeed, double fleeSpeed) {
		this.zhang = zhang;
		this.approachSpeed = approachSpeed;
		this.fleeSpeed = fleeSpeed;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.zhang.isLowHealthPanic() || this.zhang.getTarget() != null) {
			return false;
		}
		Player fleePlayer = this.zhang.getFleeFromPlayer();
		if (fleePlayer != null) {
			if (isValidFleeTarget(fleePlayer)) {
				return true;
			}
			this.zhang.clearFleeFromPlayer();
		}

		if (this.zhang.hasStolenItem() || this.zhang.getStealCooldownTicks() > 0) {
			return false;
		}

		Player victim = findNearestStealablePlayer();
		if (victim == null) {
			return false;
		}
		this.approachTarget = victim;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.zhang.isLowHealthPanic() || this.zhang.getTarget() != null) {
			return false;
		}

		Player fleePlayer = this.zhang.getFleeFromPlayer();
		if (fleePlayer != null) {
			if (isValidFleeTarget(fleePlayer)) {
				return true;
			}
			this.zhang.clearFleeFromPlayer();
			this.zhang.setStealCooldownTicks(100);
			return false;
		}

		return this.approachTarget != null
			&& isStealablePlayerInRange(this.approachTarget);
	}

	@Override
	public void start() {
		this.recalcPathTicks = 0;
	}

	@Override
	public void stop() {
		this.approachTarget = null;
		this.zhang.getNavigation().stop();
	}

	@Override
	public void tick() {
		Player fleePlayer = this.zhang.getFleeFromPlayer();
		if (fleePlayer != null) {
			tickFlee(fleePlayer);
			return;
		}
		if (this.approachTarget != null) {
			tickApproachAndSteal(this.approachTarget);
		}
	}

	private void tickApproachAndSteal(Player player) {
		this.zhang.getLookControl().setLookAt(player, 20.0F, (float) this.zhang.getMaxHeadXRot());

		double distSq = this.zhang.distanceToSqr(player);
		if (distSq <= STEAL_REACH_SQ) {
			this.zhang.getNavigation().stop();
			if (this.zhang.level() instanceof ServerLevel serverLevel
				&& this.zhang.stealRandomItemFrom(serverLevel, player)) {
				this.zhang.setFleeFromPlayer(player);
				this.approachTarget = null;
				this.recalcPathTicks = 0;
			} else {
				this.approachTarget = null;
				this.zhang.setStealCooldownTicks(40);
			}
			return;
		}

		if (--this.recalcPathTicks <= 0) {
			this.recalcPathTicks = 6;
			this.zhang.getNavigation().moveTo(player, this.approachSpeed);
		}
	}

	private void tickFlee(Player fleePlayer) {
		if (!isValidFleeTarget(fleePlayer)) {
			this.zhang.clearFleeFromPlayer();
			this.zhang.setStealCooldownTicks(100);
			this.zhang.getNavigation().stop();
			return;
		}

		if (--this.recalcPathTicks <= 0 || this.zhang.getNavigation().isDone()) {
			this.recalcPathTicks = 8;
			Vec3 awayPos = DefaultRandomPos.getPosAway(this.zhang, 18, 7, fleePlayer.position());
			if (awayPos == null) {
				awayPos = DefaultRandomPos.getPosAway(this.zhang, 12, 5, fleePlayer.position());
			}
			if (awayPos == null) {
				awayPos = DefaultRandomPos.getPosAway(this.zhang, 7, 4, fleePlayer.position());
			}
			if (awayPos != null) {
				this.zhang.getNavigation().moveTo(awayPos.x, awayPos.y, awayPos.z, this.fleeSpeed);
			}
		}
	}

	private boolean isValidFleeTarget(Player player) {
		double safeDistSq = ZhangChenyuEntity.FLEE_SAFE_DISTANCE * ZhangChenyuEntity.FLEE_SAFE_DISTANCE;
		return player.isAlive()
			&& !player.isSpectator()
			&& player.level() == this.zhang.level()
			&& this.zhang.distanceToSqr(player) < safeDistSq;
	}

	private boolean isStealablePlayerInRange(Player player) {
		double rangeSq = ZhangChenyuEntity.STEAL_RANGE * ZhangChenyuEntity.STEAL_RANGE;
		return player.isAlive()
			&& !player.isCreative()
			&& !player.isSpectator()
			&& player.level() == this.zhang.level()
			&& this.zhang.distanceToSqr(player) < rangeSq
			&& ZhangChenyuEntity.hasStealableItem(player);
	}

	@Nullable
	private Player findNearestStealablePlayer() {
		double bestDistSq = ZhangChenyuEntity.STEAL_RANGE * ZhangChenyuEntity.STEAL_RANGE;
		Player best = null;
		for (Player player : this.zhang.level().players()) {
			if (!isStealablePlayerInRange(player)) {
				continue;
			}
			double d = this.zhang.distanceToSqr(player);
			if (d < bestDistSq) {
				bestDistSq = d;
				best = player;
			}
		}
		return best;
	}
}
