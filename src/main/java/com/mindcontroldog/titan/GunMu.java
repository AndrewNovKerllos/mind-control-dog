package com.mindcontroldog.titan;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class GunMu extends PathfinderMob {
    private UUID master;
    private int slot;
    private int ready;
    private long end;

    public GunMu(EntityType<? extends GunMu> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D);
    }

    static void summon(ServerLevel level, LivingEntity master) {
        for (int i = 0; i < 3; i++) {
            GunMu ghost = TitanPack.GHOST.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (ghost == null) {
                continue;
            }
            double angle = (i * 2) * Math.PI / 3.0D;
            ghost.snapTo(master.position().add(1.55D * Math.cos(angle), master.getEyeHeight() + 0.35D, 1.55D * Math.sin(angle)));
            ghost.master = master.getUUID();
            ghost.slot = i;
            ghost.ready = i * 11 + 6;
            ghost.end = level.getGameTime() + 600L;
            ghost.setPersistenceRequired();
            level.addFreshEntity(ghost);
            level.sendParticles(ParticleTypes.SOUL, ghost.getX(), ghost.getY(), ghost.getZ(), 18, 0.3D, 0.32D, 0.3D, 0.045D);
        }
        Stones.sound(level, master.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 0.9F, 1.42F);
    }

    boolean serves(LivingEntity entity) {
        return entity.getUUID().equals(this.master);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource source) {
        return false;
    }

    @Override
    public void tick() {
        this.noPhysics = true;
        super.tick();
        this.noPhysics = false;
        if (this.level() instanceof ServerLevel serverLevel && this.isAlive()) {
            if (this.end > 0L && this.end <= serverLevel.getGameTime()) {
                serverLevel.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY(), this.getZ(), 14, 0.22D, 0.2D, 0.22D, 0.05D);
                this.discard();
            } else if (this.tickCount % 3 == 0) {
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.08D, this.getZ(), 1, 0.12D, 0.05D, 0.12D, 0.003D);
            }
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.master == null) {
            return;
        }
        Entity ownerEntity = level.getEntity(this.master);
        if (!(ownerEntity instanceof LivingEntity owner) || !owner.isAlive()) {
            this.discard();
            return;
        }
        LivingEntity target = owner instanceof Titan titan ? titan.getTarget() : Minds.assist(level, owner, this);
        if (!Minds.enemy(owner, target) || target == this) {
            target = null;
        }
        this.setTarget(target);
        this.fly(level, owner, target);
    }

    void fly(ServerLevel level, LivingEntity owner, LivingEntity target) {
        double angle = (this.slot * 2) * Math.PI / 3.0D + this.tickCount * 0.065D;
        boolean charging = target != null && this.tickCount >= this.ready - 9;
        LivingEntity anchor = target == null ? owner : target;
        Vec3 goal = charging
                ? target.position().add(0.0D, target.getBbHeight() * 0.53D, 0.0D)
                : anchor.position().add(
                        Math.cos(angle) * 1.85D,
                        anchor.getEyeHeight() + 0.42D + Math.sin(this.tickCount * 0.2D) * 0.24D,
                        Math.sin(angle) * 1.85D
                );

        Vec3 delta = goal.subtract(this.position());
        if (delta.lengthSqr() > 2500.0D) {
            this.teleportTo(goal.x, goal.y, goal.z);
            return;
        }

        double speed = Math.min(delta.length() * 0.36D, charging ? 0.68D : 0.4D);
        this.setDeltaMovement(this.getDeltaMovement().scale(0.3D).add(delta.normalize().scale(speed * 0.78D)));
        this.lookAt(anchor, 60.0F, 45.0F);
        this.setYBodyRot(this.getYRot());
        this.setYHeadRot(this.getYRot());
        this.setAggressive(charging);

        if (target != null && this.tickCount >= this.ready && delta.length() < 1.45D) {
            this.swingForAttack(InteractionHand.MAIN_HAND);
            target.hurtServer(level, Finisher.damage(level, this, false), 5.0F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.3D, this.getZ(), 10, 0.18D, 0.25D, 0.18D, 0.08D);
            this.playSound(SoundEvents.VEX_CHARGE, 0.45F, 1.4F);
            this.ready = this.tickCount + 34;
        }
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.storeNullable("SpiritMaster", UUIDUtil.CODEC, this.master);
        out.putInt("RingIndex", this.slot);
        out.putLong("SoulExpiry", this.end);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        this.master = in.read("SpiritMaster", UUIDUtil.CODEC).orElse(null);
        this.slot = in.getIntOr("RingIndex", 0);
        this.end = in.getLongOr("SoulExpiry", 0L);
        this.ready = this.slot * 11 + 6;
    }
}
