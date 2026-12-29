package com.mindcontroldog.arsenal;

import com.mindcontroldog.registry.ModItems;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class BladeDog extends TamableAnimal {
	private int guardEnd;
	private int ready;

	public BladeDog(EntityType<? extends BladeDog> entityType, Level level) {
		super(entityType, level);
		this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Arsenal.SHIELD));
		this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
	}

	public static AttributeSupplier.Builder attributes() {
		return createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 30.0D)
			.add(Attributes.ATTACK_DAMAGE, 8.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.3F)
			.add(Attributes.FOLLOW_RANGE, 28.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new Guard());
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true) {
			@Override
			public boolean canUse() {
				return !BladeDog.this.guarding() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !BladeDog.this.guarding() && super.canContinueToUse();
			}

			@Override
			protected void checkAndPerformAttack(LivingEntity target) {
				if (!BladeDog.this.guarding()) {
					super.checkAndPerformAttack(target);
				}
			}
		});
		this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0D, 7.0F, 2.0F));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 9.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
		this.targetSelector.addGoal(3, new OwnerHurtTargetGoal(this));
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !this.isOrderedToSit()
			&& !this.isOwnedBy(target)
			&& !this.isAlliedTo(target)
			&& super.canAttack(target);
	}

	public boolean guarding() {
		return this.isUsingItem() && this.getUsedItemHand() == InteractionHand.OFF_HAND;
	}

	private void brace() {
		this.getNavigation().stop();
		this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
		this.setZza(0.0F);
		this.setXxa(0.0F);
		this.setJumping(false);
		LivingEntity target = this.getTarget();
		if (target != null) {
			float yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - this.getZ(), target.getX() - this.getX())) - 90.0F;
			this.setYRot(yaw);
			this.setYHeadRot(yaw);
			this.setYBodyRot(yaw);
			this.getLookControl().setLookAt(target, 90.0F, 40.0F);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive() && source.getEntity() instanceof LivingEntity attacker
			&& !this.isOwnedBy(attacker) && !this.isAlliedTo(attacker)) {
			this.setOrderedToSit(false);
			if (this.canAttack(attacker)) {
				this.setTarget(attacker);
				if (!this.guarding() && this.tickCount >= this.ready && !this.isInWater()) {
					this.startUsingItem(InteractionHand.OFF_HAND);
					this.guardEnd = this.tickCount + 24 + this.random.nextInt(9);
					this.ready = this.guardEnd + 30;
					this.brace();
				}
			}
		}
		return hurt;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (this.getTarget() != null && (!this.getTarget().isAlive() || !this.canAttack(this.getTarget()))) {
			this.setTarget(null);
		}
		if (this.guarding()) {
			if (this.tickCount >= this.guardEnd
				|| this.getTarget() == null
				|| this.isInWater()
				|| this.isOrderedToSit()) {
				this.stopUsingItem();
			} else {
				this.brace();
			}
		}
	}

	@Override
	public void travel(Vec3 travelVector) {
		if (this.guarding()) {
			this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
			super.travel(Vec3.ZERO);
		} else {
			super.travel(travelVector);
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		return !this.guarding() && !this.isOrderedToSit() && super.doHurtTarget(level, target);
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	@Nullable
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
		return null;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!this.isTame() && stack.getItem() == ModItems.RED_SAUSAGE) {
			if (!this.level().isClientSide()) {
				stack.consume(1, player);
				this.tame(player);
				this.setLastHurtByMob(null);
				this.setTarget(null);
				this.stopUsingItem();
				this.getNavigation().stop();
				this.level().broadcastEntityEvent(this, (byte) 7);
			}
			return InteractionResult.SUCCESS;
		}
		if (this.isOwnedBy(player) && stack.isEmpty()) {
			if (!this.level().isClientSide()) {
				this.setOrderedToSit(!this.isOrderedToSit());
				this.stopUsingItem();
				this.setTarget(null);
				this.getNavigation().stop();
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean causedByPlayer) {
		super.dropCustomDeathLoot(level, source, causedByPlayer);
		this.spawnAtLocation(level, new ItemStack(Arsenal.KNIFE));
		this.spawnAtLocation(level, new ItemStack(Arsenal.SHIELD));
	}

	private final class Guard extends Goal {
		Guard() {
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return BladeDog.this.guarding();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			BladeDog.this.brace();
		}
	}
}
