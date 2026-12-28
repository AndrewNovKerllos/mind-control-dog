package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.MindControlDogEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Makes a Mind Control Dog automatically follow the nearest player holding a Mind Control Device.
 * If multiple players hold the device simultaneously, each dog dynamically switches to whichever
 * device-holding player is closest to it. Yields immediately when an attack target is designated.
 */
public class FollowDeviceHolderGoal extends Goal {
	private final MindControlDogEntity dog;
	private final double trotSpeed;
	private final double sprintSpeed;
	private final float stopDistance;
	private final float resumeDistance;
	private final double detectRange;

	@Nullable
	private Player followedPlayer;
	private int recalcPathTicks;

	public FollowDeviceHolderGoal(
		MindControlDogEntity dog,
		double trotSpeed,
		double sprintSpeed,
		float stopDistance,
		float resumeDistance,
		double detectRange
	) {
		this.dog = dog;
		this.trotSpeed = trotSpeed;
		this.sprintSpeed = sprintSpeed;
		this.stopDistance = stopDistance;
		this.resumeDistance = resumeDistance;
		this.detectRange = detectRange;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.dog.hasActiveDesignatedTarget() || this.dog.getTarget() != null) {
			return false;
		}
		Player nearest = this.dog.findNearestDeviceHolder(this.detectRange);
		if (nearest == null) {
			return false;
		}
		this.followedPlayer = nearest;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.dog.hasActiveDesignatedTarget() || this.dog.getTarget() != null) {
			return false;
		}
		Player nearest = this.dog.findNearestDeviceHolder(this.detectRange);
		if (nearest == null) {
			return false;
		}
		if (this.followedPlayer == null
			|| !MindControlDogEntity.isHoldingMindControlDevice(this.followedPlayer)
			|| this.followedPlayer.level() != this.dog.level()) {
			this.followedPlayer = nearest;
			this.recalcPathTicks = 0;
		} else if (nearest != this.followedPlayer) {
			double currentDistSq = this.dog.distanceToSqr(this.followedPlayer);
			double nearestDistSq = this.dog.distanceToSqr(nearest);
			// Small deadband prevents rapid oscillation when two holders are equidistant.
			if (nearestDistSq + 0.25D < currentDistSq) {
				this.followedPlayer = nearest;
				this.recalcPathTicks = 0;
			}
		}
		return true;
	}

	@Override
	public void start() {
		this.recalcPathTicks = 0;
	}

	@Override
	public void stop() {
		this.followedPlayer = null;
		this.dog.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.followedPlayer == null) {
			return;
		}

		this.dog.getLookControl().setLookAt(this.followedPlayer, 12.0F, (float) this.dog.getMaxHeadXRot());

		double distSq = this.dog.distanceToSqr(this.followedPlayer);
		double stopDistSq = (double) this.stopDistance * (double) this.stopDistance;
		double resumeDistSq = (double) this.resumeDistance * (double) this.resumeDistance;

		if (distSq <= stopDistSq) {
			this.dog.getNavigation().stop();
			return;
		}

		if (--this.recalcPathTicks <= 0) {
			this.recalcPathTicks = 5;
			if (distSq >= resumeDistSq || !this.dog.getNavigation().isDone()) {
				double speed = distSq > 100.0D ? this.sprintSpeed : this.trotSpeed;
				this.dog.getNavigation().moveTo(this.followedPlayer, speed);
			}
		}
	}
}
