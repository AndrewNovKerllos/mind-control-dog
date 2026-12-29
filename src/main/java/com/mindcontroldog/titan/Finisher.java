package com.mindcontroldog.titan;

import com.mindcontroldog.MindControlDogMod;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Finisher {
    private static final ParticleOptions FIRE = new DustColorTransitionOptions(16775851, 16730627, 1.65F);
    private static final ParticleOptions VIOLET = new DustColorTransitionOptions(15190783, 7079420, 1.8F);
    private static final ParticleOptions CYAN = new DustColorTransitionOptions(13500415, 40447, 1.65F);
    private static final ResourceKey<DamageType> SPECIAL = ResourceKey.create(Registries.DAMAGE_TYPE, MindControlDogMod.id("titan_finale"));
    private static final ResourceKey<DamageType> NORMAL = ResourceKey.create(Registries.DAMAGE_TYPE, MindControlDogMod.id("gem_strike"));
    private static final ExplosionDamageCalculator TERRAIN = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return 0.0F;
        }
    };

    private final Titan boss;
    private final LivingEntity victim;
    private Vec3 point;
    private int time;
    private int step;
    private double lastY;
    private GoldenHammer hammer;
    private final boolean weightless;

    static DamageSource damage(ServerLevel level, LivingEntity attacker, boolean special) {
        return new DamageSource(
                level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(special ? SPECIAL : NORMAL),
                attacker
        );
    }

    static boolean hit(ServerLevel level, Titan boss, LivingEntity target, float amount, boolean special) {
        return target.hurtServer(
                level,
                damage(level, boss, special),
                amount * (level.getDifficulty() == Difficulty.HARD ? 1.5F : 1.0F)
        );
    }

    Finisher(ServerLevel level, Titan boss, LivingEntity victim) {
        this.boss = boss;
        this.victim = victim;
        this.point = victim.position();
        this.weightless = boss.isNoGravity();
        this.boss.pose(level, 7);
        this.boss.getNavigation().stop();
        Stones.sound(level, boss.position(), SoundEvents.WARDEN_ROAR, 0.92F, 1.6F);
    }

    private static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions particle, int count, double phase) {
        for (int i = 0; i < count; i++) {
            double angle = (i * 2) * Math.PI / count + phase;
            level.sendParticles(
                    particle,
                    center.x + radius * Math.cos(angle),
                    center.y,
                    center.z + radius * Math.sin(angle),
                    1,
                    0.0D,
                    0.0D,
                    0.0D,
                    0.0D
            );
        }
    }

    private void move(ServerLevel level, Vec3 dest, float xRot) {
        Vec3 diff = this.point.subtract(dest);
        float yRot = diff.horizontalDistance() > 0.001D
                ? (float) Math.toDegrees(Math.atan2(-diff.x, diff.z))
                : this.boss.getYRot();
        Vec3 prev = this.boss.position();
        if (!this.boss.teleportTo(level, dest.x, dest.y, dest.z, Set.of(), yRot, xRot, false)) {
            return;
        }
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.resetFallDistance();
        this.boss.setYBodyRot(yRot);
        this.boss.setYHeadRot(yRot);
        Stones.gate(level, prev, 2.8D, false);
        Stones.gate(level, dest, 2.8D, false);
    }

    private boolean behind(ServerLevel level) {
        double yaw = Math.toRadians(this.victim.getYRot());
        double dist = (this.boss.getBbWidth() + this.victim.getBbWidth()) * 0.5D + 0.64D;
        int[] dyOffsets = {0, 1, -1};
        double[] angleOffsets = {0.0D, 0.43D, -0.43D, 0.84D, -0.84D, 1.24D, -1.24D};
        for (int dy : dyOffsets) {
            for (double da : angleOffsets) {
                Vec3 pos = new Vec3(
                        this.point.x + dist * Math.sin(yaw + da),
                        Math.floor(this.point.y) + dy,
                        this.point.z - dist * Math.cos(yaw + da)
                );
                if (Stones.safe(level, this.boss, pos)) {
                    this.move(level, pos, 0.0F);
                    return true;
                }
            }
        }
        return Stones.blink(level, this.boss, this.victim);
    }

    private void ascend(ServerLevel level) {
        this.boss.pose(level, 8);
        this.step = 1;
        this.time = 0;
        this.boss.setNoGravity(true);
        for (double height = 6.0D; height >= 0.5D; height -= 0.5D) {
            Vec3 dest = this.point.add(0.0D, height, 0.0D);
            AABB box = this.boss.getBoundingBox().move(dest.subtract(this.boss.position()));
            if (level.isInWorldBounds(BlockPos.containing(dest.add(0.0D, 3.0D, 0.0D)))
                    && level.noCollision(this.boss, box)
                    && !level.containsAnyLiquid(box)) {
                this.move(level, dest, 89.0F);
                break;
            }
        }
        Stones.sound(level, this.boss.position(), SoundEvents.WARDEN_SONIC_BOOM, 1.6F, 0.65F);
        if (this.victim.isAlive()) {
            hit(level, this.boss, this.victim, 18.0F, true);
            velocity(this.victim, new Vec3(0.0D, -1.55D, 0.0D));
        }
        this.column(level);
    }

    private static void velocity(LivingEntity entity, Vec3 vec) {
        entity.setDeltaMovement(vec);
        entity.syncVelocity = true;
        if (entity instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(entity));
        }
    }

    private void column(ServerLevel level) {
        Vec3 from = this.boss.position().add(0.0D, 1.3D, 0.0D);
        Vec3 to = this.point.add(0.0D, 0.45D, 0.0D);
        int steps = Math.clamp((int) (from.distanceTo(to) * 2.0D), 10, 38);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double angle = t * 10.0D + this.time * 0.83D;
            Vec3 p = from.lerp(to, t);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 6, 0.24D, 0.2D, 0.24D, 0.012D);
            for (int side : new int[]{1, -1}) {
                level.sendParticles(
                        side == 1 ? CYAN : VIOLET,
                        p.x + Math.cos(angle) * 0.74D * side,
                        p.y,
                        p.z + Math.sin(angle) * 0.74D * side,
                        3,
                        0.16D,
                        0.22D,
                        0.16D,
                        0.0D
                );
            }
        }
        ring(level, to, 1.4D + this.time * 0.12D, VIOLET, 24, this.time * 0.1D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 32, 0.6D, 0.3D, 0.6D, 0.22D);
    }

    private Vec3 floor(ServerLevel level) {
        BlockHitResult hit = level.clip(new ClipContext(
                this.point.add(0.0D, 0.34D, 0.0D),
                this.point.add(0.0D, -26.0D, 0.0D),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                this.boss
        ));
        return hit.getType() == HitResult.Type.MISS ? this.point : hit.getLocation();
    }

    private void forge(ServerLevel level) {
        this.boss.pose(level, 9);
        this.step = 2;
        this.time = 0;
        this.hammer = TitanPack.HAMMER.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (this.hammer != null) {
            this.hammer.snapTo(this.floor(level));
            level.addFreshEntity(this.hammer);
        }
        Stones.sound(level, this.point, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.2F, 0.63F);
        Stones.sound(level, this.point, SoundEvents.ANVIL_LAND, 0.72F, 0.76F);
    }

    private void crash(ServerLevel level, Vec3 pos) {
        if (this.victim.isAlive()) {
            hit(level, this.boss, this.victim, 30.0F, true);
        }
        Stones.sound(level, pos, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6F, 0.6F);
        Stones.sound(level, pos, SoundEvents.TRIDENT_THUNDER.value(), 1.0F, 0.91F);
        for (int i = 1; i <= 3; i++) {
            ring(level, pos.add(0.0D, 0.25D * i, 0.0D), 2 * i, FIRE, 30 * i, i * 0.17D);
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.x, pos.y + 1.0D, pos.z, 160, 2.0D, 1.0D, 2.0D, 0.66D);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 0.4D, pos.z, 2, 0.6D, 0.3D, 0.6D, 0.08D);
        if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            level.explode(this.boss, damage(level, this.boss, true), TERRAIN, pos.add(0.0D, 0.12D, 0.0D), 8.0F, false, Level.ExplosionInteraction.MOB);
        }
    }

    boolean tick(ServerLevel level) {
        if (this.victim.level() != level || this.boss.distanceToSqr(this.victim) > 4096.0D || this.victim.isSpectator()) {
            return false;
        }
        if (this.victim.isAlive()) {
            this.point = this.victim.position();
        }
        this.time++;
        this.boss.getNavigation().stop();
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.resetFallDistance();

        if (this.step == 0) {
            if (this.time <= 4) {
                ring(level, this.point.add(0.0D, 0.1D, 0.0D), 2.8D - 0.28D * this.time, CYAN, 18, this.time);
            }
            if (this.time == 5) {
                if (!this.victim.isAlive() || !this.behind(level)) {
                    return false;
                }
            }
            if (this.time > 4 && this.time <= 10) {
                this.boss.lookAt(this.victim, 180.0F, 90.0F);
                level.sendParticles(VIOLET, this.point.x, this.point.y + 0.62D, this.point.z, 14, 0.5D, 0.28D, 0.5D, 0.0D);
            }
            if (this.time == 10) {
                if (!this.victim.isAlive() || this.boss.distanceToSqr(this.victim) > 25.0D || !this.boss.hasLineOfSight(this.victim)) {
                    return false;
                }
                this.victim.stopUsingItem();
                hit(level, this.boss, this.victim, 15.0F, true);
                velocity(this.victim, new Vec3(0.0D, 1.47D, 0.0D));
                this.lastY = this.point.y;
                Stones.sound(level, this.point, SoundEvents.MACE_SMASH_AIR, 1.2F, 0.56F);
                level.sendParticles(ParticleTypes.CRIT, this.point.x, this.point.y + 1.0D, this.point.z, 80, 0.36D, 0.45D, 0.36D, 0.37D);
            }
            if (this.time > 10) {
                ring(level, this.point, 0.62D, VIOLET, 9, this.time * 0.7D);
                boolean falling = this.point.y < this.lastY - 0.001D || this.victim.getDeltaMovement().y < -0.01D;
                if (!this.victim.isAlive() || (this.time > 11 && falling) || this.time >= 42) {
                    this.ascend(level);
                }
                this.lastY = this.point.y;
            }
        } else if (this.step == 1) {
            if (this.time % 2 == 0 && this.time <= 10) {
                this.column(level);
            }
            if (this.time == 13) {
                this.forge(level);
            }
        } else {
            Vec3 ground = this.floor(level);
            if (this.time <= 21) {
                if (this.hammer != null) {
                    this.hammer.setPos(ground);
                }
                ring(level, ground.add(0.0D, 0.09D, 0.0D), 5.3D - this.time * 0.145D, FIRE, 22, this.time * 0.32D);
                if (this.time % 3 == 0) {
                    ring(level, ground.add(0.0D, 4.9D, 0.0D), 2.95D, VIOLET, 18, this.time);
                }
            }
            if (this.time == 22) {
                this.crash(level, ground);
            }
            if (this.time >= 29) {
                return false;
            }
        }
        return true;
    }

    void release() {
        if (this.hammer != null) {
            this.hammer.discard();
        }
        this.boss.setNoGravity(this.weightless);
        this.boss.resetFallDistance();
        this.boss.landSafely = 80;
    }
}
