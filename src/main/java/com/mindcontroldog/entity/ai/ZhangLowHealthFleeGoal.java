package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.ZhangChenyuEntity;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * High-priority flee goal for Zhang Chenyu when his health drops to 8.0 or below:
 * abandons all combat and actively runs away from nearby players, Tan Zhan, and hostile mobs.
 */
public class ZhangLowHealthFleeGoal extends Goal {
	private static final double THREAT_DETECT_RADIUS = 24.0D;

	private final ZhangChenyuEntity zhang;
	private final double fleeSpeed;
	@Nullable
	private LivingEntity nearestThreat;
	private int recalcPathTicks;

	public ZhangLowHealthFleeGoal(ZhangChenyuEntity zhang, double fleeSpeed) {
		this.zhang = zhang;
		this.fleeSpeed = fleeSpeed;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (!this.zhang.isLowHealthPanic()) {
			return false;
		}
		this.nearestThreat = findNearestThreat();
		return this.nearestThreat != null;
	}

	@Override
	public boolean canContinueToUse() {
		if (!this.zhang.isLowHealthPanic()) {
			return false;
		}
		this.nearestThreat = findNearestThreat();
		return this.nearestThreat != null;
	}

	@Override
	public void start() {
		this.zhang.setTarget(null);
		this.zhang.clearFleeFromPlayer();
		this.recalcPathTicks = 0;
	}

	@Override
	public void stop() {
		this.nearestThreat = null;
		this.zhang.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.nearestThreat == null) {
			return;
		}
		if (this.zhang.getTarget() != null) {
			this.zhang.setTarget(null);
		}

		if (--this.recalcPathTicks <= 0 || this.zhang.getNavigation().isDone()) {
			this.recalcPathTicks = 8;
			Vec3 awayPos = findEscapePoint(this.nearestThreat.position());
			if (awayPos != null) {
				this.zhang.getNavigation().moveTo(awayPos.x, awayPos.y, awayPos.z, this.fleeSpeed);
			}
		}
	}

	@Nullable
	private Vec3 findEscapePoint(Vec3 threatPos) {
		Vec3 pos = DefaultRandomPos.getPosAway(this.zhang, 16, 7, threatPos);
		if (pos != null) {
			return pos;
		}
		pos = DefaultRandomPos.getPosAway(this.zhang, 10, 5, threatPos);
		if (pos != null) {
			return pos;
		}
		return DefaultRandomPos.getPosAway(this.zhang, 6, 4, threatPos);
	}

	@Nullable
	private LivingEntity findNearestThreat() {
		double bestDistSq = THREAT_DETECT_RADIUS * THREAT_DETECT_RADIUS;
		LivingEntity best = null;

		for (Player player : this.zhang.level().players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			double d = this.zhang.distanceToSqr(player);
			if (d <= bestDistSq) {
				bestDistSq = d;
				best = player;
			}
		}

		AABB box = this.zhang.getBoundingBox().inflate(THREAT_DETECT_RADIUS);
		List<Mob> hostiles = this.zhang.level().getEntitiesOfClass(
			Mob.class,
			box,
			mob -> mob.isAlive()
				&& mob != this.zhang
				&& (mob instanceof Enemy || mob instanceof com.mindcontroldog.entity.TanZhanEntity || mob.getTarget() == this.zhang)
		);
		for (Mob hostile : hostiles) {
			double d = this.zhang.distanceToSqr(hostile);
			if (d <= bestDistSq) {
				bestDistSq = d;
				best = hostile;
			}
		}

		return best;
	}
}
