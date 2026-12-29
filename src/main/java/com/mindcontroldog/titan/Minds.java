package com.mindcontroldog.titan;

import com.mindcontroldog.bistro.Actor;
import com.mindcontroldog.entity.MindControlDogEntity;
import com.mindcontroldog.titan.mix.AllyAccess;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class Minds {
    private static final ParticleOptions YELLOW = new DustColorTransitionOptions(16777115, 16161545, 1.18F);
    private static final ParticleOptions RED = new DustColorTransitionOptions(16728662, 9307466, 1.18F);

    static Link link(Mob mob) {
        return ((Bond) mob).stones$link();
    }

    static boolean loyal(Mob mob, LivingEntity owner) {
        Link link = link(mob);
        if (link != null) {
            return owner.getUUID().equals(link.master);
        }
        if (mob instanceof GunMu ghost) {
            return ghost.serves(owner);
        }
        if (mob instanceof OwnableEntity ownable && ownable.getOwner() == owner) {
            return true;
        }
        if (mob instanceof Actor actor) {
            AllyAccess access = (AllyAccess) actor;
            if (owner.getUUID().equals(access.stones$owner()) || access.stones$patron() == owner) {
                return true;
            }
        }
        if (owner instanceof Player player && mob instanceof MindControlDogEntity dog) {
            if (dog.resolveSummoner() == null && dog.findNearestDeviceHolder(32.0D) == player) {
                return true;
            }
        }
        return mob.isAlliedTo(owner);
    }

    static Mob recruit(ServerLevel level, Titan titan, Player player) {
        Mob best = null;
        double bestDist = Double.MAX_VALUE;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(18.0D))) {
            if (mob == titan || !mob.isAlive() || mob.isNoAi() || !loyal(mob, player) || !titan.hasLineOfSight(mob)) {
                continue;
            }
            double d = mob.distanceToSqr(player);
            if (d < bestDist) {
                best = mob;
                bestDist = d;
            }
        }
        return best;
    }

    static void change(ServerLevel level, LivingEntity master, Mob mob, Player traitorTo) {
        Link existing = link(mob);
        boolean sitting = existing != null ? existing.sitting : (mob instanceof TamableAnimal tamable && tamable.isOrderedToSit());
        if (mob instanceof Titan titan) {
            titan.interruptMagic();
        }
        if (mob instanceof TamableAnimal tamable) {
            tamable.setOrderedToSit(false);
            tamable.setInSittingPose(false);
        }
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.getNavigation().stop();
        mob.stopUsingItem();
        ((Bond) mob).stones$set(new Link(
                master.getUUID(),
                traitorTo == null ? null : traitorTo.getUUID(),
                level.getGameTime() + (traitorTo == null ? 1200 : 240),
                sitting
        ));

        Vec3 from = master.getEyePosition();
        Vec3 to = mob.getEyePosition();
        for (int i = 0; i <= 32; i++) {
            double t = i / 32.0D;
            Vec3 p = from.lerp(to, t).add(0.0D, Math.sin(Math.PI * t) * 1.7D, 0.0D);
            level.sendParticles(YELLOW, p.x, p.y, p.z, 2, 0.03D, 0.03D, 0.03D, 0.005D);
        }
        level.sendParticles(ParticleTypes.ENCHANT, to.x, to.y, to.z, 48, 0.6D, 0.7D, 0.6D, 0.21D);
        Stones.sound(level, to, SoundEvents.ILLUSIONER_CAST_SPELL, 1.1F, 1.6F);
    }

    static boolean enemy(LivingEntity master, LivingEntity candidate) {
        if (candidate == null
                || !candidate.isAlive()
                || candidate == master
                || candidate.isSpectator()
                || candidate.level() != master.level()
                || candidate.distanceToSqr(master) > 2304.0D) {
            return false;
        }
        if (candidate instanceof Mob mob && loyal(mob, master)) {
            return false;
        }
        if (candidate instanceof Player player) {
            if (player.isCreative() || (master instanceof Player masterPlayer && !masterPlayer.canHarmPlayer(player))) {
                return false;
            }
        }
        return !master.isAlliedTo(candidate) || (candidate instanceof Mob mob && link(mob) != null);
    }

    static LivingEntity assist(ServerLevel level, LivingEntity master, LivingEntity self) {
        LivingEntity hurt = master.getLastHurtMob();
        LivingEntity hurtBy = master.getLastHurtByMob();
        int hurtTime = master.getLastHurtMobTimestamp();
        int hurtByTime = master.getLastHurtByMobTimestamp();
        boolean hurtValid = hurt != self && master.tickCount - hurtTime < 240 && enemy(master, hurt);
        if (hurtBy != self
                && master.tickCount - hurtByTime < 240
                && (!hurtValid || hurtByTime >= hurtTime)
                && enemy(master, hurtBy)) {
            return hurtBy;
        }
        if (hurtValid) {
            return hurt;
        }

        LivingEntity best = null;
        double bestDist = 324.0D;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(18.0D))) {
            if (mob != self && mob.getTarget() == master && enemy(master, mob) && mob.distanceToSqr(master) < bestDist) {
                best = mob;
                bestDist = mob.distanceToSqr(master);
            }
        }
        return best;
    }

    public static boolean drive(Mob mob, Link link) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        Entity masterEntity = level.getEntity(link.master);
        Entity victimEntity = link.traitorTo == null ? null : level.getEntity(link.traitorTo);
        if (level.getGameTime() >= link.until
                || !(masterEntity instanceof LivingEntity master)
                || !master.isAlive()
                || (link.traitorTo != null
                        && (!(victimEntity instanceof Player victim)
                                || !victim.isAlive()
                                || victim.isSpectator()
                                || victim.isCreative()))) {
            ((Bond) mob).stones$set(null);
            mob.setTarget(null);
            mob.getNavigation().stop();
            mob.setAggressive(false);
            if (mob instanceof TamableAnimal tamable) {
                tamable.setOrderedToSit(link.sitting);
                tamable.setInSittingPose(link.sitting);
            }
            mob.setLastHurtByMob(null);
            mob.setZza(0.0F);
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getEyeY(), mob.getZ(), 14, 0.4D, 0.35D, 0.4D, 0.05D);
            return false;
        }

        LivingEntity target = victimEntity instanceof Player victim ? victim : assist(level, master, mob);
        if (mob.getTarget() != target) {
            mob.setTarget(target);
        }
        LivingEntity anchor = target == null ? master : target;

        if (mob.tickCount % 4 == 0) {
            double angle = mob.tickCount * 0.23D;
            for (int i = 0; i < 3; i++, angle += 2.094D) {
                level.sendParticles(
                        victimEntity == null ? YELLOW : RED,
                        mob.getX() + 0.35D * Math.cos(angle),
                        mob.getEyeY() + 0.4D,
                        mob.getZ() + 0.35D * Math.sin(angle),
                        2,
                        0.03D,
                        0.04D,
                        0.03D,
                        0.01D
                );
            }
        }

        mob.setAggressive(target != null);
        double reach = target == null ? 2.7D : 1.15D + (anchor.getBbWidth() + mob.getBbWidth()) * 0.5D;
        mob.getLookControl().setLookAt(anchor, 60.0F, 60.0F);
        if (mob instanceof GunMu ghost) {
            ghost.fly(level, master, target);
            return true;
        }

        if (mob.distanceToSqr(anchor) > reach * reach || !mob.hasLineOfSight(anchor)) {
            if (mob.tickCount % 7 == 0 || mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(anchor, 1.22D);
            }
        } else {
            mob.getNavigation().stop();
            if (target != null && link.delay <= 0) {
                float damage = mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                        ? (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE)
                        : 3.0F;
                mob.swingForAttack(InteractionHand.MAIN_HAND);
                target.hurtServer(level, level.damageSources().mobAttack(mob), Math.max(2.0F, damage));
                link.delay = 20;
            }
        }

        if (link.delay > 0) {
            link.delay--;
        }
        mob.getNavigation().tick();
        mob.getMoveControl().tick();
        mob.getLookControl().tick();
        mob.getJumpControl().tick();
        return true;
    }

    public static final class Link {
        final UUID master;
        final UUID traitorTo;
        final long until;
        final boolean sitting;
        int delay;

        Link(UUID master, UUID traitorTo, long until, boolean sitting) {
            this.master = master;
            this.traitorTo = traitorTo;
            this.until = until;
            this.sitting = sitting;
        }

        public boolean forced(LivingEntity target) {
            return this.traitorTo != null
                    && target != null
                    && target.getUUID().equals(this.traitorTo)
                    && target.isAlive()
                    && !target.isSpectator();
        }

        public void save(ValueOutput out) {
            out.store("MCDGemMaster", UUIDUtil.CODEC, this.master);
            out.storeNullable("MCDGemVictim", UUIDUtil.CODEC, this.traitorTo);
            out.putLong("MCDGemUntil", this.until);
            out.putBoolean("MCDGemSit", this.sitting);
        }

        public static Link read(ValueInput in) {
            UUID master = in.read("MCDGemMaster", UUIDUtil.CODEC).orElse(null);
            return master == null
                    ? null
                    : new Link(
                            master,
                            in.read("MCDGemVictim", UUIDUtil.CODEC).orElse(null),
                            in.getLongOr("MCDGemUntil", 0L),
                            in.getBooleanOr("MCDGemSit", false)
                    );
        }
    }
}
