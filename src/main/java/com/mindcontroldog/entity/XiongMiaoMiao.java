package com.mindcontroldog.entity;

import com.mindcontroldog.PandaPack;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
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
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public final class XiongMiaoMiao extends TamableAnimal {
	public static final int FORM_NORMAL = 0;
	public static final int FORM_METAL = 1;
	public static final int FORM_FLAME = 2;

	public static final double NORMAL_MAX_HEALTH = 30.0D;
	public static final double METAL_MAX_HEALTH = 40.0D;
	public static final double FLAME_MAX_HEALTH = 18.0D;

	public static final double NORMAL_ATTACK_DAMAGE = 8.0D;
	public static final double METAL_ATTACK_DAMAGE = 10.0D;
	public static final double FLAME_ATTACK_DAMAGE = 14.0D;

	public static final int NORMAL_ATTACK_INTERVAL = 20;
	public static final int METAL_ATTACK_INTERVAL = 31;
	public static final int FLAME_ATTACK_INTERVAL = 40; // 50% of normal attack speed

	public static final float BAMBOO_HEAL_AMOUNT = 4.0F;

	private static final EntityDataAccessor<Integer> FORM =
		SynchedEntityData.defineId(XiongMiaoMiao.class, EntityDataSerializers.INT);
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
	private boolean unlockedMetal;
	private boolean unlockedFlame;

	public XiongMiaoMiao(EntityType<? extends XiongMiaoMiao> entityType, Level level) {
		super(entityType, level);
		this.nextShow += this.random.nextInt(180);
	}

	public static AttributeSupplier.Builder attributes() {
		return createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, NORMAL_MAX_HEALTH)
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
		BlockState below = level.getBlockState(pos.below());
		boolean validGround = below.is(Blocks.GRASS_BLOCK)
			|| below.is(Blocks.PODZOL)
			|| below.is(Blocks.DIRT)
			|| below.is(Blocks.COARSE_DIRT)
			|| below.is(Blocks.MOSS_BLOCK);
		return checkAnimalSpawnRules(entityType, level, reason, pos, random)
			|| (validGround && level.getFluidState(pos).isEmpty()
				&& (EntitySpawnReason.ignoresLightRequirements(reason) || isBrightEnoughToSpawn(level, pos)));
	}

	@Override
	@Nullable
	public SpawnGroupData finalizeSpawn(
		ServerLevelAccessor level,
		DifficultyInstance difficulty,
		EntitySpawnReason spawnReason,
		@Nullable SpawnGroupData spawnData
	) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
		// Wild spawns randomly appear as either Normal form or Kill-Fool ("杀傻逼") form; both can be tamed.
		if (!this.isTame() && this.random.nextBoolean()) {
			this.unlockedFlame = true;
			this.setForm(FORM_FLAME, true);
		} else {
			this.setForm(FORM_NORMAL, true);
		}
		return data;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FORM, FORM_NORMAL);
		builder.define(ACTION, 0);
		builder.define(START, 0L);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new Show());
		this.goalSelector.addGoal(3, new PandaMeleeAttackGoal(1.26D, true, NORMAL_ATTACK_INTERVAL, FORM_NORMAL));
		this.goalSelector.addGoal(3, new PandaMeleeAttackGoal(1.26D, true, METAL_ATTACK_INTERVAL, FORM_METAL));
		this.goalSelector.addGoal(3, new PandaMeleeAttackGoal(1.26D, true, FLAME_ATTACK_INTERVAL, FORM_FLAME));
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

	public int form() {
		return this.entityData.get(FORM);
	}

	public boolean metal() {
		return this.form() == FORM_METAL;
	}

	public boolean flame() {
		return this.form() == FORM_FLAME;
	}

	public int show() {
		return this.entityData.get(ACTION);
	}

	public long showTime() {
		return this.level().getGameTime() - this.entityData.get(START);
	}

	public boolean armed() {
		return !this.flame() && this.getMainHandItem().getItem() == Items.IRON_SWORD;
	}

	private void setForm(int newForm, boolean adjustHealthToFullOrBonus) {
		int previousForm = this.form();
		this.entityData.set(FORM, newForm);
		if (newForm == FORM_METAL) {
			this.unlockedMetal = true;
		} else if (newForm == FORM_FLAME) {
			this.unlockedFlame = true;
		}

		double targetMaxHp = switch (newForm) {
			case FORM_METAL -> METAL_MAX_HEALTH;
			case FORM_FLAME -> FLAME_MAX_HEALTH;
			default -> NORMAL_MAX_HEALTH;
		};
		double targetDamage = switch (newForm) {
			case FORM_METAL -> METAL_ATTACK_DAMAGE;
			case FORM_FLAME -> FLAME_ATTACK_DAMAGE;
			default -> NORMAL_ATTACK_DAMAGE;
		};

		var hpAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (hpAttr != null) {
			hpAttr.setBaseValue(targetMaxHp);
		}
		var dmgAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (dmgAttr != null) {
			dmgAttr.setBaseValue(targetDamage);
		}

		if (adjustHealthToFullOrBonus) {
			if (newForm == FORM_METAL && previousForm != FORM_METAL && this.getHealth() > 0.0F) {
				this.setHealth(Math.min((float) targetMaxHp, this.getHealth() + 10.0F));
			} else {
				this.setHealth((float) targetMaxHp);
			}
		} else if (this.getHealth() > (float) targetMaxHp) {
			this.setHealth((float) targetMaxHp);
		}

		if (newForm == FORM_METAL) {
			this.armorEffects();
		} else if (previousForm == FORM_METAL) {
			this.removeEffect(MobEffects.RESISTANCE);
			this.removeEffect(MobEffects.SLOWNESS);
			this.removeEffect(MobEffects.REGENERATION);
		}

		this.weapons(this.getTarget() != null);
	}

	@Override
	public boolean fireImmune() {
		return this.flame() || super.fireImmune();
	}

	@Override
	public boolean isSensitiveToWater() {
		return this.flame();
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
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && this.flame()) {
			target.igniteForSeconds(6.0F);
			level.sendParticles(
				ParticleTypes.FLAME,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.5D,
				target.getZ(),
				20,
				0.4D,
				0.5D,
				0.4D,
				0.07D
			);
			level.sendParticles(
				ParticleTypes.SMALL_FLAME,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.5D,
				target.getZ(),
				12,
				0.35D,
				0.45D,
				0.35D,
				0.05D
			);
		}
		return hit;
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
		if (this.flame() && source.is(DamageTypeTags.IS_FIRE)) {
			return false;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt && this.flame() && source.is(DamageTypeTags.IS_DROWNING)) {
			level.sendParticles(
				ParticleTypes.SMOKE,
				this.getX(),
				this.getY() + this.getBbHeight() * 0.6D,
				this.getZ(),
				6,
				0.3D,
				0.3D,
				0.3D,
				0.03D
			);
		}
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

	private void weapons(boolean equipCombatBlades) {
		if (this.flame()) {
			if (this.getMainHandItem().getItem() != PandaPack.FLAME_GREATSWORD) {
				ItemStack greatsword = new ItemStack(PandaPack.FLAME_GREATSWORD);
				greatsword.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
				this.setItemSlot(EquipmentSlot.MAINHAND, greatsword);
				this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
			}
			if (!this.getOffhandItem().isEmpty()) {
				this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
				this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
			}
			return;
		}

		boolean mainMatches = equipCombatBlades
			? this.getMainHandItem().getItem() == Items.IRON_SWORD
			: this.getMainHandItem().isEmpty();
		boolean offMatches = equipCombatBlades
			? this.getOffhandItem().getItem() == Items.IRON_SWORD
			: this.getOffhandItem().isEmpty();
		if (mainMatches && offMatches) {
			return;
		}
		for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND }) {
			ItemStack stack = equipCombatBlades ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY;
			if (equipCombatBlades) {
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
		if (this.flame() && this.tickCount % 3 == 0) {
			double yawRad = Math.toRadians(this.yBodyRot);
			double sx = this.getX() - Math.cos(yawRad) * 0.45D;
			double sy = this.getY() + 0.95D;
			double sz = this.getZ() - Math.sin(yawRad) * 0.45D;
			level.sendParticles(ParticleTypes.FLAME, sx, sy, sz, 2, 0.25D, 0.35D, 0.25D, 0.02D);
			level.sendParticles(ParticleTypes.SMALL_FLAME, sx, sy + 0.2D, sz, 2, 0.3D, 0.35D, 0.3D, 0.025D);
		}
	}

	private void armorEffects() {
		this.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 1, true, false, true));
		this.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0, true, false, true));
		// Level 0 (Regeneration I) heals every 50 ticks on duration % 50 == 0; only top up when low so ticks always fire!
		MobEffectInstance currentRegen = this.getEffect(MobEffects.REGENERATION);
		if (currentRegen == null || currentRegen.getDuration() <= 25) {
			this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, true, false, true));
		}
	}

	private Component formDisplayName(int form) {
		return switch (form) {
			case FORM_METAL -> Component.translatable("message.mindcontroldog.panda.form.metal");
			case FORM_FLAME -> Component.translatable("message.mindcontroldog.panda.form.flame");
			default -> Component.translatable("message.mindcontroldog.panda.form.normal");
		};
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

		if (this.isOwnedBy(player) && stack.getItem() == Items.IRON_BLOCK && !this.metal()) {
			if (this.level() instanceof ServerLevel serverLevel) {
				stack.consume(1, player);
				this.setForm(FORM_METAL, true);
				this.playSound(SoundEvents.ANVIL_USE, 0.7F, 1.45F);
				serverLevel.sendParticles(
					ParticleTypes.CRIT,
					this.getX(),
					this.getY() + 0.8D,
					this.getZ(),
					14,
					0.4D,
					0.4D,
					0.4D,
					0.06D
				);
				player.sendOverlayMessage(
					Component.translatable("message.mindcontroldog.panda.switched", this.formDisplayName(FORM_METAL))
						.withStyle(ChatFormatting.GRAY)
				);
			}
			return InteractionResult.SUCCESS;
		}

		if (this.isOwnedBy(player) && stack.getItem() == Items.MAGMA_BLOCK && !this.flame()) {
			if (this.level() instanceof ServerLevel serverLevel) {
				stack.consume(1, player);
				this.setForm(FORM_FLAME, false);
				this.playSound(SoundEvents.FIRECHARGE_USE, 0.9F, 0.95F);
				serverLevel.sendParticles(
					ParticleTypes.FLAME,
					this.getX(),
					this.getY() + 0.9D,
					this.getZ(),
					28,
					0.45D,
					0.55D,
					0.45D,
					0.08D
				);
				player.sendOverlayMessage(
					Component.translatable("message.mindcontroldog.panda.switched", this.formDisplayName(FORM_FLAME))
						.withStyle(ChatFormatting.GOLD)
				);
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

		if (this.isOwnedBy(player) && stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
			if (this.level() instanceof ServerLevel serverLevel) {
				if (player.isShiftKeyDown()) {
					this.setOrderedToSit(!this.isOrderedToSit());
					this.setTarget(null);
					this.endShow();
					this.getNavigation().stop();
				} else {
					List<Integer> available = new ArrayList<>();
					available.add(FORM_NORMAL);
					if (this.unlockedMetal) {
						available.add(FORM_METAL);
					}
					if (this.unlockedFlame) {
						available.add(FORM_FLAME);
					}
					if (available.size() <= 1) {
						player.sendOverlayMessage(
							Component.translatable("message.mindcontroldog.panda.no_other_form")
								.withStyle(ChatFormatting.YELLOW)
						);
					} else {
						int idx = available.indexOf(this.form());
						int nextForm = available.get((idx + 1) % available.size());
						this.setForm(nextForm, false);
						if (nextForm == FORM_FLAME) {
							this.playSound(SoundEvents.FIRECHARGE_USE, 0.85F, 1.0F);
							serverLevel.sendParticles(
								ParticleTypes.FLAME,
								this.getX(),
								this.getY() + 0.9D,
								this.getZ(),
								20,
								0.4D,
								0.45D,
								0.4D,
								0.06D
							);
						} else if (nextForm == FORM_METAL) {
							this.playSound(SoundEvents.ANVIL_USE, 0.65F, 1.4F);
							serverLevel.sendParticles(
								ParticleTypes.CRIT,
								this.getX(),
								this.getY() + 0.8D,
								this.getZ(),
								12,
								0.35D,
								0.35D,
								0.35D,
								0.05D
							);
						} else {
							this.playSound(SoundEvents.PANDA_AMBIENT, 0.8F, 1.1F);
							serverLevel.sendParticles(
								ParticleTypes.HAPPY_VILLAGER,
								this.getX(),
								this.getY() + 0.8D,
								this.getZ(),
								8,
								0.35D,
								0.35D,
								0.35D,
								0.03D
							);
						}
						ChatFormatting color = nextForm == FORM_FLAME
							? ChatFormatting.GOLD
							: (nextForm == FORM_METAL ? ChatFormatting.GRAY : ChatFormatting.GREEN);
						player.sendOverlayMessage(
							Component.translatable("message.mindcontroldog.panda.switched", this.formDisplayName(nextForm))
								.withStyle(color)
						);
					}
				}
			}
			return InteractionResult.SUCCESS;
		}

		return super.mobInteract(player, hand);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean causedByPlayer) {
		super.dropCustomDeathLoot(level, source, causedByPlayer);
		if (this.flame()) {
			this.spawnAtLocation(level, new ItemStack(PandaPack.FLAME_GREATSWORD));
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Form", this.form());
		output.putBoolean("IronMode", this.metal());
		output.putBoolean("UnlockedMetal", this.unlockedMetal);
		output.putBoolean("UnlockedFlame", this.unlockedFlame);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		int savedForm = input.getIntOr("Form", -1);
		if (savedForm < 0) {
			savedForm = input.getBooleanOr("IronMode", false) ? FORM_METAL : FORM_NORMAL;
		}
		this.unlockedMetal = input.getBooleanOr("UnlockedMetal", savedForm == FORM_METAL);
		this.unlockedFlame = input.getBooleanOr("UnlockedFlame", savedForm == FORM_FLAME);
		this.setForm(savedForm, false);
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
		private final int requiredForm;

		PandaMeleeAttackGoal(double speed, boolean followEvenIfNotSeen, int attackInterval, int requiredForm) {
			super(XiongMiaoMiao.this, speed, followEvenIfNotSeen, attackInterval);
			this.requiredForm = requiredForm;
		}

		@Override
		public boolean canUse() {
			return XiongMiaoMiao.this.form() == this.requiredForm && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return XiongMiaoMiao.this.form() == this.requiredForm && super.canContinueToUse();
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
