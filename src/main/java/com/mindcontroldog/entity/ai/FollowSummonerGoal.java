package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.MindControlDogEntity;
import com.mindcontroldog.entity.TanZhanEntity;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jetbrains.annotations.Nullable;

/**
 * Makes a Mind Control Dog summoned by Tan Zhan continuously follow its summoning Tan Zhan
 * until that Tan Zhan dies (or is destroyed). Teleports near the summoner if separated far away.
 */
public class FollowSummonerGoal extends Goal {
	private static final double TELEPORT_DISTANCE_SQ = 24.0D * 24.0D;

	private final MindControlDogEntity dog;
	private final double trotSpeed;
	private final double sprintSpeed;
	private final float stopDistance;
	private final float resumeDistance;

	@Nullable
	private TanZhanEntity summoner;
	private int recalcPathTicks;

	public FollowSummonerGoal(
		MindControlDogEntity dog,
		double trotSpeed,
		double sprintSpeed,
		float stopDistance,
		float resumeDistance
	) {
		this.dog = dog;
		this.trotSpeed = trotSpeed;
		this.sprintSpeed = sprintSpeed;
		this.stopDistance = stopDistance;
		this.resumeDistance = resumeDistance;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.dog.hasActiveDesignatedTarget() || this.dog.getTarget() != null || !this.dog.underOrders()) {
			return false;
		}
		TanZhanEntity owner = this.dog.resolveSummoner();
		if (owner == null) {
			return false;
		}
		this.summoner = owner;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.dog.hasActiveDesignatedTarget() || this.dog.getTarget() != null || !this.dog.underOrders()) {
			return false;
		}
		TanZhanEntity owner = this.dog.resolveSummoner();
		if (owner == null) {
			return false;
		}
		this.summoner = owner;
		return true;
	}

	@Override
	public void start() {
		this.recalcPathTicks = 0;
	}

	@Override
	public void stop() {
		this.summoner = null;
		this.dog.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.summoner == null) {
			return;
		}

		this.dog.getLookControl().setLookAt(this.summoner, 12.0F, (float) this.dog.getMaxHeadXRot());

		double distSq = this.dog.distanceToSqr(this.summoner);
		double stopDistSq = (double) this.stopDistance * (double) this.stopDistance;
		if (distSq <= stopDistSq) {
			this.dog.getNavigation().stop();
			return;
		}

		if (--this.recalcPathTicks <= 0) {
			this.recalcPathTicks = 5;
			if (distSq >= TELEPORT_DISTANCE_SQ && !this.dog.isLeashed() && !this.dog.isPassenger()) {
				if (tryTeleportNear(this.summoner)) {
					return;
				}
			}
			double resumeDistSq = (double) this.resumeDistance * (double) this.resumeDistance;
			if (distSq >= resumeDistSq || !this.dog.getNavigation().isDone()) {
				double speed = distSq > 100.0D ? this.sprintSpeed : this.trotSpeed;
				this.dog.getNavigation().moveTo(this.summoner, speed);
			}
		}
	}

	private boolean tryTeleportNear(TanZhanEntity owner) {
		Level level = this.dog.level();
		BlockPos origin = owner.blockPosition();
		BlockPos dogPos = this.dog.blockPosition();
		for (int attempt = 0; attempt < 10; attempt++) {
			int dx = this.dog.getRandom().nextIntBetweenInclusive(-3, 3);
			int dy = this.dog.getRandom().nextIntBetweenInclusive(-1, 1);
			int dz = this.dog.getRandom().nextIntBetweenInclusive(-3, 3);
			if (dx == 0 && dz == 0) {
				continue;
			}
			BlockPos pos = origin.offset(dx, dy, dz);
			if (WalkNodeEvaluator.getPathTypeStatic(this.dog, pos) != PathType.WALKABLE) {
				continue;
			}
			if (level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
				continue;
			}
			BlockPos delta = pos.subtract(dogPos);
			if (!level.noCollision(this.dog, this.dog.getBoundingBox().move(delta))) {
				continue;
			}
			this.dog.snapTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, this.dog.getYRot(), this.dog.getXRot());
			this.dog.getNavigation().stop();
			return true;
		}
		return false;
	}
}
