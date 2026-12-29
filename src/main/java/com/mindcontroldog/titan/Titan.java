package com.mindcontroldog.titan;

import com.mindcontroldog.bistro.Bistro;
import com.mindcontroldog.registry.ModEntities;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class Titan extends PathfinderMob {
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.LONG);
    private static final int[] LENGTH = {1, 14, 24, 26, 16, 20, 24, 24, 14, 29};
    private static final int[] STRIKE = {0, 6, 11, 12, 7, 9, 11};
    private static final int PUNCH = 1;
    private static final int BIND = 2;
    private static final int LASER = 3;
    private static final int BLINK = 4;
    private static final int MIND = 5;
    private static final int SOUL = 6;

    private Finisher finisher;
    private int nextMind;
    private int nextSoul = 90;
    private int nextFinal;
    int landSafely;
    private Mob convert;
    private final ServerBossEvent bar = new ServerBossEvent(
            UUID.randomUUID(),
            this.getDisplayName(),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );
    private int impactAge;
    private int nextPunch;
    private int nextCage;
    private int nextLaser;
    private int nextBlink;
    private boolean followUp;
    private LivingEntity castingAt;

    public Titan(EntityType<? extends Titan> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    void pose(ServerLevel level, int action) {
        this.entityData.set(START, level.getGameTime());
        this.entityData.set(ACTION, action);
    }

    void interruptMagic() {
        if (this.finisher != null) {
            this.finisher.release();
            this.finisher = null;
        }
        this.endCast();
        this.followUp = false;
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource source) {
        if (this.landSafely > 0 || this.finisher != null) {
            return false;
        }
        return super.causeFallDamage(fallDistance, damageMultiplier, source);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("GemAerial", this.finisher != null);
        out.putInt("GemFinalCd", Math.max(0, this.nextFinal - this.tickCount));
        out.putInt("GemSoulCd", Math.max(0, this.nextSoul - this.tickCount));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        if (in.getBooleanOr("GemAerial", false)) {
            this.setNoGravity(false);
            this.landSafely = 80;
        }
        this.nextFinal = this.tickCount + in.getIntOr("GemFinalCd", 0);
        this.nextSoul = this.tickCount + in.getIntOr("GemSoulCd", 90);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.STEP_HEIGHT, 1.05D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, 0);
        builder.define(START, 0L);
    }

    public int action() {
        return this.entityData.get(ACTION);
    }

    public float actionProgress(float partialTicks) {
        int action = this.action();
        return action == 0
                ? 0.0F
                : Math.clamp(((float) (this.level().getGameTime() - this.entityData.get(START)) + partialTicks) / LENGTH[action], 0.0F, 1.0F);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bar.removePlayer(player);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Fight());
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.68D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this,
                LivingEntity.class,
                4,
                true,
                false,
                (entity, level) -> entity.getType() == ModEntities.TAN_ZHAN
                        || entity.getType() == ModEntities.ZHANG_CHENYU
                        || entity.getType() == Bistro.YANG
        ));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target != null
                && target.isAlive()
                && target != this
                && !(target instanceof Mob mob && Minds.loyal(mob, this))
                && !this.isAlliedTo(target)
                && !target.isSpectator()
                && !(target instanceof Player player && player.isCreative())
                && super.canAttack(target);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && this.isAlive() && this.finisher == null && source.getEntity() instanceof LivingEntity attacker && this.canAttack(attacker)) {
            this.setTarget(attacker);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.landSafely > 0) {
            this.landSafely--;
        }
        if (this.finisher != null && !this.finisher.tick(level)) {
            this.interruptMagic();
        }
        this.bar.setProgress(Math.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
        if (this.getTarget() != null && !this.canAttack(this.getTarget())) {
            this.setTarget(null);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity entity) {
        if (!(entity instanceof LivingEntity target) || !this.canAttack(target)) {
            return false;
        }
        if (!Finisher.hit(level, this, target, 15.0F, false)) {
            return false;
        }
        Stones.launch(level, this, target);
        return true;
    }

    private boolean inReach(LivingEntity target) {
        double reach = 2.65D + target.getBbWidth() * 0.5D;
        return this.distanceToSqr(target) <= reach * reach;
    }

    private void cast(ServerLevel level, LivingEntity target, int action) {
        this.getNavigation().stop();
        this.castingAt = target;
        this.impactAge = 0;
        this.entityData.set(START, level.getGameTime());
        this.entityData.set(ACTION, action);
        switch (action) {
            case MIND -> this.nextMind = this.tickCount + 300;
            case SOUL -> this.nextSoul = this.tickCount + 600;
            case PUNCH -> this.nextPunch = this.tickCount + 26;
            case BIND -> this.nextCage = this.tickCount + 240;
            case LASER -> {
                this.nextLaser = this.tickCount + 42;
                this.followUp = false;
            }
            case BLINK -> this.nextBlink = this.tickCount + 120;
            default -> {
            }
        }
        Stones.start(level, this, action);
    }

    private void endCast() {
        this.entityData.set(ACTION, 0);
        this.castingAt = null;
    }

    private void advance(ServerLevel level, LivingEntity target) {
        int action = this.action();
        this.impactAge++;
        if (this.impactAge < STRIKE[action]) {
            Stones.gather(level, this, target, action, (float) this.impactAge / STRIKE[action]);
        }
        if (this.impactAge == STRIKE[action] && this.hasLineOfSight(target) && this.distanceToSqr(target) <= 1600.0D) {
            switch (action) {
                case MIND -> {
                    if (target instanceof Player player
                            && this.convert != null
                            && this.convert.isAlive()
                            && this.convert.level() == level
                            && Minds.loyal(this.convert, player)
                            && this.distanceToSqr(this.convert) < 2304.0D) {
                        Minds.change(level, this, this.convert, player);
                    }
                    this.convert = null;
                }
                case SOUL -> GunMu.summon(level, this);
                case PUNCH -> {
                    if (this.inReach(target)) {
                        this.doHurtTarget(level, target);
                    }
                }
                case BIND -> {
                    RealityCage.bind(level, target);
                    this.followUp = true;
                }
                case LASER -> Stones.beam(level, this, target);
                case BLINK -> {
                    if (Stones.blink(level, this, target)) {
                        this.nextPunch = 0;
                    }
                }
                default -> {
                }
            }
        }
        if (this.impactAge >= LENGTH[action]) {
            this.endCast();
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean causedByPlayer) {
        super.dropCustomDeathLoot(level, source, causedByPlayer);
        this.spawnAtLocation(level, new ItemStack(TitanPack.GAUNTLET));
    }

    final class Fight extends Goal {
        Fight() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return Titan.this.finisher != null || Titan.this.canAttack(Titan.this.getTarget());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            if (Titan.this.finisher == null) {
                Titan.this.endCast();
            }
            Titan.this.followUp = false;
            Titan.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (Titan.this.finisher != null) {
                return;
            }
            LivingEntity target = Titan.this.getTarget();
            if (!Titan.this.canAttack(target) || !(Titan.this.level() instanceof ServerLevel level)) {
                return;
            }
            Titan.this.getLookControl().setLookAt(target, 90.0F, 90.0F);
            Titan.this.lookAt(target, 90.0F, 70.0F);
            Titan.this.setYBodyRot(Titan.this.getYRot());
            Titan.this.setYHeadRot(Titan.this.getYRot());

            double distSqr = Titan.this.distanceToSqr(target);
            if (distSqr <= 1600.0D
                    && Titan.this.tickCount >= Titan.this.nextFinal
                    && (Titan.this.getHealth() <= Titan.this.getMaxHealth() * 0.25F || target.isBlocking())
                    && Titan.this.hasLineOfSight(target)) {
                Titan.this.endCast();
                Titan.this.nextFinal = Titan.this.tickCount + 600;
                Titan.this.followUp = false;
                Titan.this.finisher = new Finisher(level, Titan.this, target);
                return;
            }

            if (Titan.this.action() != 0) {
                if (target == Titan.this.castingAt) {
                    Titan.this.advance(level, target);
                    return;
                }
                Titan.this.endCast();
                Titan.this.followUp = false;
            }

            if (distSqr <= 1600.0D && Titan.this.hasLineOfSight(target)) {
                if (target instanceof Player player && Titan.this.tickCount >= Titan.this.nextMind) {
                    Titan.this.convert = Minds.recruit(level, Titan.this, player);
                    if (Titan.this.convert != null) {
                        Titan.this.cast(level, target, MIND);
                        return;
                    }
                    Titan.this.nextMind = Titan.this.tickCount + 12;
                }
                if ((!Titan.this.followUp || distSqr < 16.0D) && Titan.this.tickCount >= Titan.this.nextSoul) {
                    Titan.this.cast(level, target, SOUL);
                    return;
                }
                if (Titan.this.inReach(target)) {
                    Titan.this.getNavigation().stop();
                    if (Titan.this.tickCount >= Titan.this.nextPunch) {
                        Titan.this.cast(level, target, PUNCH);
                    }
                    return;
                }
                if (distSqr >= 16.0D) {
                    if (Titan.this.followUp && Titan.this.tickCount >= Titan.this.nextLaser) {
                        Titan.this.cast(level, target, LASER);
                        return;
                    }
                    if (Titan.this.tickCount >= Titan.this.nextCage) {
                        Titan.this.cast(level, target, BIND);
                        return;
                    }
                    if (Titan.this.tickCount >= Titan.this.nextBlink) {
                        Titan.this.cast(level, target, BLINK);
                        return;
                    }
                    if (Titan.this.tickCount >= Titan.this.nextLaser) {
                        Titan.this.cast(level, target, LASER);
                        return;
                    }
                }
            }

            if (Titan.this.tickCount % 8 == 0 || Titan.this.getNavigation().isDone()) {
                Titan.this.getNavigation().moveTo(target, 1.13D);
            }
        }
    }
}
