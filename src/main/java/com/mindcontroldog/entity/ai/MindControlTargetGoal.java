package com.mindcontroldog.entity.ai;

import com.mindcontroldog.entity.MindControlDogEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.jetbrains.annotations.Nullable;

/**
 * Enforces strict focus-fire on the LivingEntity explicitly designated by a Mind Control Device.
 * The dog will never acquire autonomous targets outside this designation.
 */
public class MindControlTargetGoal extends TargetGoal {
	private final MindControlDogEntity dog;
	@Nullable
	private LivingEntity lockedTarget;

	public MindControlTargetGoal(MindControlDogEntity dog) {
		super(dog, false, false);
		this.dog = dog;
		this.setFlags(EnumSet.of(Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		LivingEntity designated = this.dog.resolveDesignatedTarget();
		if (designated != null && this.dog.isValidAttackTarget(designated)) {
			this.lockedTarget = designated;
			return true;
		}
		return false;
	}

	@Override
	public void start() {
		this.dog.setTarget(this.lockedTarget);
		this.targetMob = this.lockedTarget;
		super.start();
	}

	@Override
	public boolean canContinueToUse() {
		LivingEntity designated = this.dog.resolveDesignatedTarget();
		if (designated == null || !this.dog.isValidAttackTarget(designated)) {
			return false;
		}
		if (this.lockedTarget != designated || this.dog.getTarget() != designated) {
			this.lockedTarget = designated;
			this.targetMob = designated;
			this.dog.setTarget(designated);
		}
		return true;
	}

	@Override
	public void stop() {
		this.lockedTarget = null;
		this.targetMob = null;
		this.dog.setTarget(null);
		super.stop();
	}
}
