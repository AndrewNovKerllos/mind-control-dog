package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.ZhangChenyuEntity;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Allows Zhang Chenyu to actively spot, walk toward, and pick up dropped items on the ground.
 * Yields immediately to low-health panic, active combat, or post-steal escape.
 */
public class PickupDroppedItemGoal extends Goal {
	private static final double DETECT_RADIUS = 16.0D;
	private static final double PICKUP_REACH_SQ = 1.85D * 1.85D;

	private final ZhangChenyuEntity zhang;
	private final double moveSpeed;
	@Nullable
	private ItemEntity targetItem;
	private int recalcPathTicks;

	public PickupDroppedItemGoal(ZhangChenyuEntity zhang, double moveSpeed) {
		this.zhang = zhang;
		this.moveSpeed = moveSpeed;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.zhang.freeSlots() == 0
			|| this.zhang.isLowHealthPanic()
			|| this.zhang.getTarget() != null
			|| this.zhang.getFleeFromPlayer() != null) {
			return false;
		}
		ItemEntity nearest = findNearestItem();
		if (nearest == null) {
			return false;
		}
		this.targetItem = nearest;
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (this.zhang.freeSlots() == 0
			|| this.zhang.isLowHealthPanic()
			|| this.zhang.getTarget() != null
			|| this.zhang.getFleeFromPlayer() != null) {
			return false;
		}
		return this.targetItem != null
			&& isValidTarget(this.targetItem)
			&& this.zhang.distanceToSqr(this.targetItem) <= (DETECT_RADIUS + 4.0D) * (DETECT_RADIUS + 4.0D);
	}

	@Override
	public void start() {
		this.recalcPathTicks = 0;
	}

	@Override
	public void stop() {
		this.targetItem = null;
		this.zhang.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (this.targetItem == null || !isValidTarget(this.targetItem)) {
			this.targetItem = null;
			return;
		}

		this.zhang.getLookControl().setLookAt(this.targetItem, 20.0F, (float) this.zhang.getMaxHeadXRot());

		if (this.zhang.distanceToSqr(this.targetItem) <= PICKUP_REACH_SQ) {
			if (!this.targetItem.hasPickUpDelay() && this.zhang.level() instanceof ServerLevel serverLevel) {
				this.zhang.pickUpGroundItem(serverLevel, this.targetItem);
				this.targetItem = null;
				this.zhang.getNavigation().stop();
			}
			return;
		}

		if (--this.recalcPathTicks <= 0) {
			this.recalcPathTicks = 8;
			this.zhang.getNavigation().moveTo(this.targetItem, this.moveSpeed);
		}
	}

	private boolean isValidTarget(ItemEntity item) {
		return item.isAlive()
			&& !item.isRemoved()
			&& !item.getItem().isEmpty()
			&& item.level() == this.zhang.level();
	}

	@Nullable
	private ItemEntity findNearestItem() {
		AABB box = this.zhang.getBoundingBox().inflate(DETECT_RADIUS, 6.0D, DETECT_RADIUS);
		List<ItemEntity> items = this.zhang.level().getEntitiesOfClass(
			ItemEntity.class,
			box,
			this::isValidTarget
		);
		ItemEntity best = null;
		double bestDistSq = DETECT_RADIUS * DETECT_RADIUS;
		for (ItemEntity item : items) {
			double d = this.zhang.distanceToSqr(item);
			if (d < bestDistSq) {
				bestDistSq = d;
				best = item;
			}
		}
		return best;
	}
}
