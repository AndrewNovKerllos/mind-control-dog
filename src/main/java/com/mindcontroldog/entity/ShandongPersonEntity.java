package com.mindcontroldog.entity;

import com.mindcontroldog.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Entity "山东人" (Shandong Person):
 * - Modeled after the uploaded white-haired elderly portrait with custom 256x256 HD texture and 3D hair bun.
 * - Actively attacks ALL living creatures (players and every mob).
 * - Plays the custom "78891剥皮老妈妈鸡嘎子" sound effect at authentic pitch (1.0) upon death.
 * - Drops 1 Scallion Wrap ("大葱卷饼") upon death via loot table.
 */
public class ShandongPersonEntity extends PathfinderMob {
	public ShandongPersonEntity(EntityType<? extends ShandongPersonEntity> entityType, Level level) {
		super(entityType, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 24.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.30D)
			.add(Attributes.ATTACK_DAMAGE, 6.0D)
			.add(Attributes.FOLLOW_RANGE, 32.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2D, true, 16));
		this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this, ShandongPersonEntity.class));
		this.targetSelector.addGoal(
			2,
			new NearestAttackableTargetGoal<>(
				this,
				LivingEntity.class,
				5,
				true,
				false,
				(target, level) -> !(target instanceof ShandongPersonEntity)
					&& target != this
					&& target.isAlive()
					&& !(target instanceof ArmorStand)
					&& !(target instanceof Player p && (p.isCreative() || p.isSpectator()))
			)
		);
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !(target instanceof ShandongPersonEntity) && super.canAttack(target);
	}

	@Override
	public void setTarget(@Nullable LivingEntity target) {
		if (!(target instanceof ShandongPersonEntity)) {
			super.setTarget(target);
		}
	}

	@Override
	@Nullable
	protected SoundEvent getDeathSound() {
		return ModSounds.BOPI_LAOMAMA_JIGAZI;
	}

	@Override
	public float getVoicePitch() {
		// Preserve exact authentic voice pitch for the custom death clip.
		return 1.0F;
	}

	@Override
	protected float getSoundVolume() {
		return 1.2F;
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}
}
