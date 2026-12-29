package com.mindcontroldog.titan;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GoldenHammer extends Entity {
	private static final EntityDataAccessor<Long> START =
		SynchedEntityData.defineId(GoldenHammer.class, EntityDataSerializers.LONG);

	public GoldenHammer(EntityType<? extends GoldenHammer> entityType, Level level) {
		super(entityType, level);
		this.noPhysics = true;
		this.setNoGravity(true);
		this.entityData.set(START, level.getGameTime());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(START, 0L);
	}

	public float age(float partialTick) {
		return (float) (this.level().getGameTime() - this.entityData.get(START)) + partialTick;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide() && this.age(0.0F) > 29.0F) {
			this.discard();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
