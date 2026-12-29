package com.mindcontroldog.titan;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Stones {
	private static final ParticleOptions POWER = new DustColorTransitionOptions(16038655, 8067295, 1.4F);
	private static final ParticleOptions REALITY = new DustColorTransitionOptions(16739142, 12910631, 1.15F);
	private static final ParticleOptions RAY = new DustColorTransitionOptions(16775613, 16744725, 1.25F);
	private static final ParticleOptions SPACE = new DustColorTransitionOptions(10223615, 2511871, 1.15F);
	private static final ParticleOptions[] GEM = new ParticleOptions[] {
		null,
		POWER,
		REALITY,
		RAY,
		SPACE,
		RAY,
		new DustColorTransitionOptions(16767827, 16732416, 1.35F)
	};

	private Stones() {
	}

	static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	private static void dot(ServerLevel level, ParticleOptions particle, Vec3 pos) {
		level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
	}

	private static Vec3 center(LivingEntity entity) {
		return entity.position().add(0.0D, entity.getBbHeight() * 0.56D, 0.0D);
	}

	private static Vec3 palm(LivingEntity caster, LivingEntity target) {
		boolean isTitan = caster instanceof Titan;
		Vec3 eye = caster.getEyePosition().add(0.0D, isTitan ? -0.48D : -0.28D, 0.0D);
		Vec3 forward = center(target).subtract(eye).normalize();
		Vec3 right = new Vec3(-forward.z, 0.0D, forward.x).normalize();
		if (!isTitan && caster.getMainArm() == HumanoidArm.LEFT) {
			right = right.scale(-1.0D);
		}
		return eye.add(right.scale(0.3D)).add(forward.scale(isTitan ? 1.2D : 0.62D));
	}

	static void start(ServerLevel level, Titan titan, int action) {
		SoundEvent event = switch (action) {
			case 1 -> SoundEvents.MACE_SMASH_AIR;
			case 2 -> SoundEvents.ILLUSIONER_CAST_SPELL;
			case 3 -> SoundEvents.BEACON_POWER_SELECT;
			case 5 -> SoundEvents.EVOKER_PREPARE_WOLOLO;
			case 6 -> SoundEvents.EVOKER_CAST_SPELL;
			default -> SoundEvents.RESPAWN_ANCHOR_SET_SPAWN;
		};
		sound(level, center(titan), event, 0.68F, action == 3 ? 1.8F : 0.86F);
	}

	static void gather(ServerLevel level, Titan titan, LivingEntity target, int action, float progress) {
		Vec3 p = palm(titan, target);
		level.sendParticles(GEM[action], p.x, p.y, p.z, 4, 0.15D, 0.15D, 0.15D, 0.01D);
		double radius = 0.61D - 0.48D * progress;
		for (int i = 0; i < 3; i++) {
			double angle = i * Math.PI * 2.0D / 3.0D + progress * 6.0F;
			dot(
				level,
				GEM[action],
				p.add(Math.cos(angle) * radius, Math.sin(angle) * radius, Math.cos(angle * 2.0D) * radius)
			);
		}
	}

	static void launch(ServerLevel level, LivingEntity attacker, LivingEntity target) {
		Vec3 c = center(target);
		Vec3 dir = target.position().subtract(attacker.position()).horizontal().normalize();
		if (dir.lengthSqr() < 0.01D) {
			dir = attacker.getLookAngle().horizontal().normalize();
		}
		target.setDeltaMovement(dir.x * 1.65D, 0.82D, dir.z * 1.65D);
		target.syncVelocity = true;
		if (target instanceof ServerPlayer serverPlayer) {
			serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(target));
		}
		sound(level, c, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.94F, 0.72F);
		level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 25, 0.35D, 0.28D, 0.35D, 0.22D);
		level.sendParticles(ParticleTypes.ENCHANTED_HIT, c.x, c.y, c.z, 24, 0.2D, 0.25D, 0.2D, 0.22D);
		for (int i = 0; i < 24; i++) {
			double angle = i * Math.PI / 12.0D;
			double cos = Math.cos(angle) * 1.01D;
			dot(level, POWER, c.add(-dir.z * cos, Math.sin(angle) * 1.01D, dir.x * cos));
		}
	}

	static boolean beam(ServerLevel level, LivingEntity caster, LivingEntity target) {
		Vec3 from = palm(caster, target);
		Vec3 to = center(target);
		Vec3 dir = to.subtract(from).normalize();
		Vec3 side = new Vec3(-dir.z, 0.0D, dir.x).normalize();
		Vec3 up = dir.cross(side);
		int steps = Math.clamp((long) Math.ceil(from.distanceTo(to) * 3.6D), 6, 126);
		sound(level, from, SoundEvents.WARDEN_SONIC_BOOM, 0.6F, 1.72F);
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / (double) steps;
			Vec3 point = from.lerp(to, t);
			dot(level, RAY, point);
			if (i % 2 == 0) {
				double angle = i * 0.57D;
				dot(
					level,
					REALITY,
					point.add(side.scale(0.16D * Math.cos(angle))).add(up.scale(0.16D * Math.sin(angle)))
				);
			}
		}
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 26, 0.22D, 0.22D, 0.22D, 0.12D);
		level.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 10, 0.2D, 0.2D, 0.2D, 0.06D);
		if (caster instanceof Titan titan) {
			return Finisher.hit(level, titan, target, 10.0F, false);
		}
		boolean hurt = target.hurtServer(
			level,
			caster instanceof Player player
				? level.damageSources().playerAttack(player)
				: level.damageSources().mobAttack(caster),
			10.0F
		);
		if (hurt) {
			caster.setLastHurtMob(target);
		}
		return hurt;
	}

	static void gate(ServerLevel level, Vec3 pos, double height, boolean summon) {
		double radius = summon ? 1.6D : 1.03D;
		ParticleOptions ringParticle = summon ? RAY : SPACE;
		level.sendParticles(
			ParticleTypes.REVERSE_PORTAL,
			pos.x,
			pos.y + height * 0.5D,
			pos.z,
			65,
			0.48D,
			height * 0.4D,
			0.48D,
			0.08D
		);
		level.sendParticles(
			ParticleTypes.END_ROD,
			pos.x,
			pos.y + height * 0.5D,
			pos.z,
			18,
			0.32D,
			height * 0.35D,
			0.32D,
			0.06D
		);
		for (int i = 0; i < 32; i++) {
			double angle = i * Math.PI / 16.0D;
			dot(level, ringParticle, pos.add(radius * Math.sin(angle), 0.08D, radius * Math.cos(angle)));
			dot(
				level,
				ringParticle,
				pos.add(
					0.7D * radius * Math.sin(2.0D * angle),
					height * i / 32.0D,
					0.7D * radius * Math.cos(2.0D * angle)
				)
			);
		}
		sound(
			level,
			pos,
			summon ? SoundEvents.BEACON_ACTIVATE : SoundEvents.ENDERMAN_TELEPORT,
			1.0F,
			0.83F
		);
	}

	private static boolean hazard(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.MAGMA_BLOCK)
			|| state.is(Blocks.CACTUS)
			|| state.is(Blocks.FIRE)
			|| state.is(Blocks.SOUL_FIRE)
			|| state.is(Blocks.CAMPFIRE)
			|| state.is(Blocks.SOUL_CAMPFIRE)
			|| state.is(Blocks.POWDER_SNOW)
			|| state.is(Blocks.SWEET_BERRY_BUSH)
			|| state.is(Blocks.WITHER_ROSE)
			|| state.is(Blocks.POINTED_DRIPSTONE)
			|| state.is(Blocks.NETHER_PORTAL)
			|| state.is(Blocks.END_PORTAL);
	}

	static boolean safe(ServerLevel level, LivingEntity entity, Vec3 dest) {
		BlockPos pos = BlockPos.containing(dest);
		AABB box = entity.getBoundingBox().move(dest.subtract(entity.position())).deflate(0.001D);
		if (!level.isInWorldBounds(pos)
			|| !level.isInWorldBounds(BlockPos.containing(dest.add(0.0D, entity.getBbHeight(), 0.0D)))
			|| !level.getWorldBorder().isWithinBounds(box)
			|| !level.isLoaded(pos)
			|| !level.loadedAndEntityCanStandOn(pos.below(), entity)
			|| !level.noCollision(entity, box)
			|| level.containsAnyLiquid(box)) {
			return false;
		}
		for (BlockPos check : BlockPos.betweenClosed(
			BlockPos.containing(box.minX, box.minY - 1.0D, box.minZ),
			BlockPos.containing(box.maxX, box.maxY, box.maxZ)
		)) {
			if (hazard(level, check)) {
				return false;
			}
		}
		return level.getEntities(
			entity,
			box,
			other -> other instanceof LivingEntity && other.isAlive() && !other.isSpectator()
		).isEmpty();
	}

	static boolean blink(ServerLevel level, LivingEntity caster, LivingEntity target) {
		if (caster.isPassenger() || caster.isVehicle()) {
			return false;
		}
		double baseAngle = Math.atan2(caster.getZ() - target.getZ(), caster.getX() - target.getX());
		double radius = Math.max(1.75D, (caster.getBbWidth() + target.getBbWidth()) * 0.5D + 0.75D);
		for (int dy : new int[] { 0, 1, -1, 2, -2 }) {
			for (int step = 0; step < 12; step++) {
				double angle = baseAngle + ((step + 1) / 2) * (step % 2 == 0 ? -1 : 1) * Math.PI / 6.0D;
				Vec3 dest = new Vec3(
					target.getX() + radius * Math.cos(angle),
					target.blockPosition().getY() + dy,
					target.getZ() + radius * Math.sin(angle)
				);
				if (!safe(level, caster, dest)) {
					continue;
				}
				Vec3 look = center(target).subtract(dest.add(0.0D, caster.getEyeHeight(), 0.0D));
				float yRot = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
				float xRot = (float) (-Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
				Vec3 oldPos = caster.position();
				if (!caster.teleportTo(level, dest.x, dest.y, dest.z, Set.of(), yRot, xRot, false)) {
					return false;
				}
				caster.setDeltaMovement(Vec3.ZERO);
				caster.resetFallDistance();
				caster.syncVelocity = true;
				if (caster instanceof Mob mob) {
					mob.getNavigation().stop();
				}
				gate(level, oldPos, caster.getBbHeight(), false);
				gate(level, caster.position(), caster.getBbHeight(), false);
				return true;
			}
		}
		return false;
	}
}
