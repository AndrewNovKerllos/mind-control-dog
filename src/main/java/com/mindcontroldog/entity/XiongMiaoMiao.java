package com.mindcontroldog.entity;

import com.mindcontroldog.PandaPack;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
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
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public final class XiongMiaoMiao extends TamableAnimal {
	public static final double NORMAL_ATTACK_DAMAGE = 8.0D;
	public static final double METAL_ATTACK_DAMAGE = 10.0D;
	public static final int NORMAL_ATTACK_INTERVAL = 20;
	public static final int METAL_ATTACK_INTERVAL = 31;
	public static final float BAMBOO_HEAL_AMOUNT = 4.0F;

	private static final EntityDataAccessor<Boolean> METAL =
		SynchedEntityData.defineId(XiongMiaoMiao.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> ACTION =
		SynchedEntityData.defineId(XiongMiaoMiao.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> START =
		SynchedEntityData.defineId(XiongMiaoMiao.class, EntityDataSerializers.LONG);
	private static final int[] LENGTH = new int[] { 0, 80, 70, 89, 100, 93 };

	private int nextShow = 120;
	private int lastShow;
	private boolean pendingKillShow;
	private boolean killShowActive;
	private int lastKillVictimId = -1;

	public XiongMiaoMiao(EntityType<? extends XiongMiaoMiao> entityType, Level level) {
		super(entityType, level);
		this.nextShow += this.random.nextInt(180);
	}

	public static AttributeSupplier.Builder attributes() {
		return createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 30.0D)
			.add(Attributes.ATTACK_DAMAGE, NORMAL_ATTACK_DAMAGE)
			.add(Attributes.MOVEMENT_SPEED, 0.29D)
			.add(Attributes.FOLLOW_RANGE, 28.0D);
	}

	public static boolean spawnHere(
		EntityType<XiongMiaoMiao> entityType,
		ServerLevelAccessor level,
		EntitySpawnReason reason,
		BlockPos pos,
		RandomSource random
	) {
		return checkAnimalSpawnRules(entityType, level, reason, pos, random)
			|| (level.getBlockState(pos.below()).is(Blocks.PODZOL)
				&& (EntitySpawnReason.ignoresLightRequirements(reason) || isBrightEnoughToSpawn(level, pos)));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(METAL, false);
		builder.define(ACTION, 0);
		builder.define(START, 0L);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new Show());
		this.goalSelector.addGoal(3, new PandaMeleeAttackGoal(1.26D, true, NORMAL_ATTACK_INTERVAL, false));
		this.goalSelector.addGoal(3, new PandaMeleeAttackGoal(1.26D, true, METAL_ATTACK_INTERVAL, true));
		this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.15D, 7.0F, 2.0F));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 9.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
		this.targetSelector.addGoal(3, new OwnerHurtTargetGoal(this));
		this.targetSelector.addGoal(
			4,
			new NearestAttackableTargetGoal<>(
				this,
				LivingEntity.class,
				5,
				true,
				false,
				(target, level) -> target instanceof ZhangChenyuEntity || target instanceof TanZhanEntity
			)
		);
	}

	public boolean metal() {
		return this.entityData.get(METAL);
	}

	public int show() {
		return this.entityData.get(ACTION);
	}

	public long showTime() {
		return this.level().getGameTime() - this.entityData.get(START);
	}

	public boolean armed() {
		return this.getMainHandItem().getItem() == Items.IRON_SWORD;
	}

	private boolean isDoingKillShow() {
		return this.pendingKillShow || (this.killShowActive && this.show() != 0);
	}

	private boolean shouldFollowOwnerNow() {
		return this.isTame()
			&& this.getOwner() instanceof LivingEntity owner
			&& owner.level() == this.level()
			&& this.distanceToSqr(owner) > 49.0D;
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
	public boolean canAttack(LivingEntity target) {
		return !this.isDoingKillShow() && !this.isOrderedToSit() && super.canAttack(target) && !this.isAlliedTo(target);
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource damageSource) {
		this.onKilledLiving(entity);
		return super.killedEntity(level, entity, damageSource);
	}

	@Override
	public void awardKillScore(Entity entity, DamageSource damageSource) {
		super.awardKillScore(entity, damageSource);
		if (!this.level().isClientSide() && entity instanceof LivingEntity living) {
			this.onKilledLiving(living);
		}
	}

	private void onKilledLiving(@Nullable LivingEntity victim) {
		if (victim == null
			|| victim == this
			|| !this.isAlive()
			|| this.isOrderedToSit()
			|| victim.getId() == this.lastKillVictimId) {
			return;
		}
		this.lastKillVictimId = victim.getId();
		this.pendingKillShow = true;
		this.killShowActive = true;
		this.nextShow = this.tickCount;
		super.setTarget(null);
		this.weapons(false);
		this.getNavigation().stop();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.isAlive() && !this.isDoingKillShow()) {
			Entity attacker = source.getEntity();
			if (attacker instanceof LivingEntity living
				&& !this.isOwnedBy(living)
				&& !this.isAlliedTo(living)) {
				this.setOrderedToSit(false);
				if (this.canAttack(living)) {
					this.setTarget(living);
				}
			}
		}
		return hurt;
	}

	@Override
	public void setTarget(@Nullable LivingEntity target) {
		if (target != null && (this.isDoingKillShow() || !this.canAttack(target))) {
			return;
		}
		super.setTarget(target);
		if (target != null) {
			this.endShow();
		}
		this.weapons(target != null);
	}

	private void weapons(boolean equip) {
		if (this.armed() == equip && (this.getOffhandItem().getItem() == Items.IRON_SWORD) == equip) {
			return;
		}
		for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND }) {
			ItemStack stack = equip ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY;
			if (equip) {
				stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			}
			this.setItemSlot(slot, stack);
			this.setDropChance(slot, 0.0F);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (this.killShowActive && !this.pendingKillShow && this.show() == 0) {
			this.killShowActive = false;
		}
		if (this.getTarget() != null && (!this.getTarget().isAlive() || !this.canAttack(this.getTarget()))) {
			this.setTarget(null);
		}
		this.weapons(this.getTarget() != null);
		if (this.metal() && this.tickCount % 20 == 0) {
			this.armorEffects();
		}
	}

	private void armorEffects() {
		this.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 1, true, false, true));
		this.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0, true, false, true));
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!this.isTame() && stack.getItem() == PandaPack.TREAT) {
			if (!this.level().isClientSide()) {
				stack.consume(1, player);
				this.tame(player);
				this.setLastHurtByMob(null);
				this.setTarget(null);
				this.endShow();
				this.getNavigation().stop();
				this.level().broadcastEntityEvent(this, (byte) 7);
			}
			return InteractionResult.SUCCESS;
		}

		if (this.isOwnedBy(player) && !this.metal() && stack.getItem() == Items.IRON_BLOCK) {
			if (!this.level().isClientSide()) {
				stack.consume(1, player);
				this.entityData.set(METAL, true);
				var attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
				if (attackAttr != null) {
					attackAttr.setBaseValue(METAL_ATTACK_DAMAGE);
				}
				this.armorEffects();
				this.playSound(SoundEvents.ANVIL_USE, 0.7F, 1.45F);
			}
			return InteractionResult.SUCCESS;
		}

		if (stack.is(Items.BAMBOO) && this.isAlive() && this.getHealth() < this.getMaxHealth()) {
			if (this.level() instanceof ServerLevel serverLevel) {
				stack.consume(1, player);
				this.heal(BAMBOO_HEAL_AMOUNT);
				this.playSound(SoundEvents.PANDA_EAT, 0.9F, 0.95F + this.random.nextFloat() * 0.2F);
				this.gameEvent(GameEvent.EAT, player);
				serverLevel.sendParticles(
					ParticleTypes.HAPPY_VILLAGER,
					this.getX(),
					this.getY() + this.getBbHeight() * 0.6D,
					this.getZ(),
					6,
					0.35D,
					0.3D,
					0.35D,
					0.02D
				);
				serverLevel.sendParticles(
					ParticleTypes.HEART,
					this.getX(),
					this.getY() + this.getBbHeight() * 0.85D,
					this.getZ(),
					2,
					0.25D,
					0.2D,
					0.25D,
					0.02D
				);
			}
			return InteractionResult.SUCCESS;
		}

		if (this.isOwnedBy(player) && stack.isEmpty()) {
			if (!this.level().isClientSide()) {
				this.setOrderedToSit(!this.isOrderedToSit());
				this.setTarget(null);
				this.endShow();
				this.getNavigation().stop();
			}
			return InteractionResult.SUCCESS;
		}

		return super.mobInteract(player, hand);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("IronMode", this.metal());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(METAL, input.getBooleanOr("IronMode", false));
		var attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attackAttr != null) {
			attackAttr.setBaseValue(this.metal() ? METAL_ATTACK_DAMAGE : NORMAL_ATTACK_DAMAGE);
		}
		this.weapons(false);
	}

	private void endShow() {
		this.pendingKillShow = false;
		this.killShowActive = false;
		if (this.show() == 0) {
			return;
		}
		this.entityData.set(ACTION, 0);
		this.nextShow = this.tickCount + 240 + this.random.nextInt(361);
	}

	private final class PandaMeleeAttackGoal extends MeleeAttackGoal {
		private final boolean metalOnly;

		PandaMeleeAttackGoal(double speed, boolean followEvenIfNotSeen, int attackInterval, boolean metalOnly) {
			super(XiongMiaoMiao.this, speed, followEvenIfNotSeen, attackInterval);
			this.metalOnly = metalOnly;
		}

		@Override
		public boolean canUse() {
			return XiongMiaoMiao.this.metal() == this.metalOnly && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return XiongMiaoMiao.this.metal() == this.metalOnly && super.canContinueToUse();
		}
	}

	private final class Show extends Goal {
		Show() {
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (XiongMiaoMiao.this.pendingKillShow) {
				return XiongMiaoMiao.this.isAlive() && !XiongMiaoMiao.this.isOrderedToSit();
			}
			return XiongMiaoMiao.this.tickCount >= XiongMiaoMiao.this.nextShow
				&& XiongMiaoMiao.this.getTarget() == null
				&& !XiongMiaoMiao.this.isOrderedToSit()
				&& XiongMiaoMiao.this.onGround()
				&& !XiongMiaoMiao.this.isInWater()
				&& !XiongMiaoMiao.this.shouldFollowOwnerNow();
		}

		@Override
		public boolean canContinueToUse() {
			int current = XiongMiaoMiao.this.show();
			if (current <= 0
				|| current >= LENGTH.length
				|| XiongMiaoMiao.this.showTime() >= LENGTH[current]
				|| !XiongMiaoMiao.this.isAlive()
				|| XiongMiaoMiao.this.isOrderedToSit()
				|| XiongMiaoMiao.this.pendingKillShow) {
				return false;
			}
			if (XiongMiaoMiao.this.killShowActive) {
				return true;
			}
			return XiongMiaoMiao.this.getTarget() == null
				&& XiongMiaoMiao.this.onGround()
				&& !XiongMiaoMiao.this.isInWater()
				&& !XiongMiaoMiao.this.shouldFollowOwnerNow();
		}

		@Override
		public void start() {
			XiongMiaoMiao.this.pendingKillShow = false;
			XiongMiaoMiao.this.getNavigation().stop();
			int pick;
			do {
				pick = 1 + XiongMiaoMiao.this.random.nextInt(5);
			} while (pick == XiongMiaoMiao.this.lastShow);
			XiongMiaoMiao.this.lastShow = pick;
			XiongMiaoMiao.this.entityData.set(START, XiongMiaoMiao.this.level().getGameTime());
			XiongMiaoMiao.this.entityData.set(ACTION, pick);
		}

		@Override
		public void stop() {
			XiongMiaoMiao.this.endShow();
		}
	}
}
