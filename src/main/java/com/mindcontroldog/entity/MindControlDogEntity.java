package com.mindcontroldog.entity;

import com.mindcontroldog.entity.ai.FollowDeviceHolderGoal;
import com.mindcontroldog.entity.ai.FollowSummonerGoal;
import com.mindcontroldog.entity.ai.MindControlTargetGoal;
import com.mindcontroldog.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariant;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The Mind Control Dog ("脑控狗"):
 * - Focus-fires any living entity designated by a Mind Control Device.
 * - Automatically follows the nearest player holding a Mind Control Device when not attacking.
 * - Wanders idly otherwise without attacking unprovoked targets.
 */
public class MindControlDogEntity extends PathfinderMob {
	public static final byte STATE_IDLE = 0;
	public static final byte STATE_FOLLOWING = 1;
	public static final byte STATE_ATTACKING = 2;

	public static final int VARIANT_COUNT = 3;
	public static final double FOLLOW_RANGE = 64.0D;

	private static final DustParticleOptions CYAN_SIGNAL_DUST = new DustParticleOptions(0x2EF2FF, 0.55F);
	private static final DustParticleOptions ALERT_SIGNAL_DUST = new DustParticleOptions(0xFF2848, 0.65F);

	private static final EntityDataAccessor<Integer> DATA_VARIANT =
		SynchedEntityData.defineId(MindControlDogEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> DATA_CONTROL_STATE =
		SynchedEntityData.defineId(MindControlDogEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> DATA_BITE_TICKS =
		SynchedEntityData.defineId(MindControlDogEntity.class, EntityDataSerializers.INT);

	@Nullable
	private UUID summoner;
	@Nullable
	private UUID designatedTargetUuid;
	private int missingTargetTicks;
	private boolean variantInitialized;

	void bindTo(TanZhanEntity owner, LivingEntity target) {
		this.summoner = owner.getUUID();
		this.assignTarget(target);
	}

	public boolean underOrders() {
		if (this.summoner == null) {
			return false;
		}
		if (this.level() instanceof ServerLevel serverLevel
			&& !Summoners.get(serverLevel).active.contains(this.summoner)) {
			this.summoner = null;
			this.clearMindControlTarget();
			return false;
		}
		return true;
	}

	@Nullable
	public TanZhanEntity resolveSummoner() {
		if (!this.underOrders() || this.summoner == null) {
			return null;
		}
		if (this.level() instanceof ServerLevel serverLevel
			&& serverLevel.getEntity(this.summoner) instanceof TanZhanEntity owner
			&& owner.isAlive()
			&& !owner.isDeadOrDying()) {
			return owner;
		}
		return null;
	}

	public MindControlDogEntity(EntityType<? extends MindControlDogEntity> entityType, Level level) {
		super(entityType, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 26.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.34D)
			.add(Attributes.ATTACK_DAMAGE, 6.0D)
			.add(Attributes.ARMOR, 2.0D)
			.add(Attributes.FOLLOW_RANGE, FOLLOW_RANGE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_VARIANT, 0);
		builder.define(DATA_CONTROL_STATE, STATE_IDLE);
		builder.define(DATA_BITE_TICKS, 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.42F));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.32D, true));
		this.goalSelector.addGoal(3, new FollowSummonerGoal(this, 1.18D, 1.38D, 2.8F, 3.8F));
		this.goalSelector.addGoal(4, new FollowDeviceHolderGoal(this, 1.15D, 1.36D, 3.0F, 4.0F, FOLLOW_RANGE));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new MindControlTargetGoal(this));
	}

	@Override
	@Nullable
	public SpawnGroupData finalizeSpawn(
		ServerLevelAccessor level,
		DifficultyInstance difficulty,
		EntitySpawnReason spawnReason,
		@Nullable SpawnGroupData spawnData
	) {
		this.setCoatVariant(this.random.nextInt(VARIANT_COUNT));
		this.variantInitialized = true;
		return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
	}

	public int getCoatVariant() {
		return Math.clamp(this.entityData.get(DATA_VARIANT), 0, VARIANT_COUNT - 1);
	}

	public void setCoatVariant(int variant) {
		this.entityData.set(DATA_VARIANT, Math.clamp(variant, 0, VARIANT_COUNT - 1));
	}

	public byte getControlState() {
		return this.entityData.get(DATA_CONTROL_STATE);
	}

	public boolean isAttackingState() {
		return this.getControlState() == STATE_ATTACKING;
	}

	public boolean isFollowingState() {
		return this.getControlState() == STATE_FOLLOWING;
	}

	public int getBiteTicks() {
		return this.entityData.get(DATA_BITE_TICKS);
	}

	public static boolean isHoldingMindControlDevice(@Nullable Player player) {
		return player != null
			&& player.isAlive()
			&& !player.isSpectator()
			&& (player.getMainHandItem().is(ModItems.MIND_CONTROL_DEVICE)
				|| player.getOffhandItem().is(ModItems.MIND_CONTROL_DEVICE));
	}

	@Nullable
	public Player findNearestDeviceHolder(double maxRange) {
		if (this.underOrders()) {
			return null;
		}
		double maxDistSq = maxRange * maxRange;
		Player nearest = null;
		double bestDistSq = maxDistSq;

		for (Player player : this.level().players()) {
			if (!isHoldingMindControlDevice(player)) {
				continue;
			}
			double distSq = this.distanceToSqr(player);
			if (distSq <= bestDistSq) {
				bestDistSq = distSq;
				nearest = player;
			}
		}
		return nearest;
	}

	public boolean isValidAttackTarget(@Nullable LivingEntity entity) {
		if (entity == null || entity == this || !entity.isAlive() || entity.isRemoved()) {
			return false;
		}
		if (entity.level() != this.level()) {
			return false;
		}
		if (entity instanceof MindControlDogEntity) {
			return false;
		}
		if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
			return false;
		}
		return true;
	}

	public boolean setMindControlTarget(@Nullable LivingEntity target) {
		return !this.underOrders() && this.assignTarget(target);
	}

	private boolean assignTarget(@Nullable LivingEntity target) {
		if (target == null) {
			this.clearMindControlTarget();
			return true;
		}
		if (!this.isValidAttackTarget(target)) {
			return false;
		}
		this.designatedTargetUuid = target.getUUID();
		this.missingTargetTicks = 0;
		this.setTarget(target);
		this.entityData.set(DATA_CONTROL_STATE, STATE_ATTACKING);
		return true;
	}

	public void clearMindControlTarget() {
		this.designatedTargetUuid = null;
		this.missingTargetTicks = 0;
		this.setTarget(null);
	}

	@Nullable
	public UUID getDesignatedTargetUuid() {
		return this.designatedTargetUuid;
	}

	public boolean hasActiveDesignatedTarget() {
		return this.designatedTargetUuid != null && this.resolveDesignatedTarget() != null;
	}

	@Nullable
	public LivingEntity resolveDesignatedTarget() {
		if (this.designatedTargetUuid == null) {
			return null;
		}
		if (this.level() instanceof ServerLevel serverLevel) {
			Entity entity = serverLevel.getEntity(this.designatedTargetUuid);
			if (entity instanceof LivingEntity living && this.isValidAttackTarget(living)) {
				this.missingTargetTicks = 0;
				return living;
			}
			if (entity != null) {
				// Target exists in this dimension but is dead/invalid/creative -> release lock immediately.
				this.clearMindControlTarget();
				return null;
			}
			// Target is missing (dead or left dimension/unloaded) -> allow brief grace period then release.
			if (++this.missingTargetTicks > 40) {
				this.clearMindControlTarget();
			}
		}
		return null;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);

		TanZhanEntity owner = this.resolveSummoner();
		if (owner != null) {
			LivingEntity ownerTarget = owner.getTarget();
			if (this.isValidAttackTarget(ownerTarget)) {
				if (!ownerTarget.getUUID().equals(this.designatedTargetUuid)) {
					this.assignTarget(ownerTarget);
				}
			} else if (ownerTarget == null && this.designatedTargetUuid != null && this.distanceToSqr(owner) > 32.0D * 32.0D) {
				this.clearMindControlTarget();
			}
		}

		if (!this.variantInitialized) {
			this.variantInitialized = true;
		}

		int bite = this.entityData.get(DATA_BITE_TICKS);
		if (bite > 0) {
			this.entityData.set(DATA_BITE_TICKS, bite - 1);
		}

		LivingEntity designated = this.resolveDesignatedTarget();
		if (designated != null) {
			if (this.getTarget() != designated) {
				this.setTarget(designated);
			}
			this.entityData.set(DATA_CONTROL_STATE, STATE_ATTACKING);
		} else {
			if (this.getTarget() != null) {
				this.setTarget(null);
			}
			boolean following = this.resolveSummoner() != null || this.findNearestDeviceHolder(FOLLOW_RANGE) != null;
			this.entityData.set(DATA_CONTROL_STATE, following ? STATE_FOLLOWING : STATE_IDLE);
		}

		// Subtle holographic headgear signal particles.
		byte state = this.getControlState();
		if (state == STATE_ATTACKING && this.tickCount % 4 == 0) {
			double px = this.getX() + (this.random.nextDouble() - 0.5D) * 0.35D;
			double py = this.getY() + 1.02D;
			double pz = this.getZ() + (this.random.nextDouble() - 0.5D) * 0.35D;
			level.sendParticles(
				this.random.nextBoolean() ? CYAN_SIGNAL_DUST : ALERT_SIGNAL_DUST,
				px, py, pz, 1, 0.04D, 0.04D, 0.04D, 0.0D
			);
		} else if (state == STATE_FOLLOWING && this.tickCount % 10 == 0) {
			double px = this.getX() + (this.random.nextDouble() - 0.5D) * 0.3D;
			double py = this.getY() + 1.02D;
			double pz = this.getZ() + (this.random.nextDouble() - 0.5D) * 0.3D;
			level.sendParticles(CYAN_SIGNAL_DUST, px, py, pz, 1, 0.03D, 0.03D, 0.03D, 0.0D);
		}
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		this.entityData.set(DATA_BITE_TICKS, 8);
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			level.sendParticles(
				ParticleTypes.ELECTRIC_SPARK,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.55D,
				target.getZ(),
				6,
				0.22D,
				0.22D,
				0.22D,
				0.08D
			);
		}
		return hit;
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("TanZhanOwner", UUIDUtil.CODEC, this.summoner);
		output.putInt("CoatVariant", this.getCoatVariant());
		output.storeNullable("DesignatedTarget", UUIDUtil.CODEC, this.designatedTargetUuid);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.summoner = input.read("TanZhanOwner", UUIDUtil.CODEC).orElse(null);
		this.setCoatVariant(input.getIntOr("CoatVariant", 0));
		this.variantInitialized = true;
		this.designatedTargetUuid = input.read("DesignatedTarget", UUIDUtil.CODEC).orElse(null);
	}

	private WolfSoundVariant.WolfSoundSet getWolfSoundSet() {
		WolfSoundVariant variant = SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.CLASSIC);
		return variant.adultSounds();
	}

	@Override
	@Nullable
	protected SoundEvent getAmbientSound() {
		WolfSoundVariant.WolfSoundSet sounds = this.getWolfSoundSet();
		if (this.isAttackingState()) {
			return sounds.growlSound().map(Holder::value).orElse(null);
		}
		if (this.random.nextInt(3) == 0) {
			return sounds.pantSound().map(Holder::value).orElse(null);
		}
		return sounds.ambientSound().map(Holder::value).orElse(null);
	}

	@Override
	@Nullable
	protected SoundEvent getHurtSound(DamageSource damageSource) {
		return this.getWolfSoundSet().hurtSound().map(Holder::value).orElse(null);
	}

	@Override
	@Nullable
	protected SoundEvent getDeathSound() {
		return this.getWolfSoundSet().deathSound().map(Holder::value).orElse(null);
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(SoundEvents.WOLF_STEP.value(), 0.15F, 1.0F);
	}

	@Override
	protected float getSoundVolume() {
		return 0.65F;
	}
}
