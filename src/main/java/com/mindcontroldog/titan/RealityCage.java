package com.mindcontroldog.titan;

import com.mindcontroldog.MindControlDogMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RealityCage extends SavedData {
	private static final double HALF = 1.5D;
	private static final int TICKS = 200;
	private static final DustColorTransitionOptions RUBY = new DustColorTransitionOptions(16722743, 9371695, 1.04F);
	private static final DustColorTransitionOptions GOLD = new DustColorTransitionOptions(16773009, 16734232, 1.18F);

	private final Map<UUID, Seal> active = new HashMap<>();

	private static final SavedDataType<RealityCage> TYPE = new SavedDataType<>(
		MindControlDogMod.id("reality_cages"),
		RealityCage::new,
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Seal.CODEC).xmap(
			map -> {
				RealityCage cage = new RealityCage();
				cage.active.putAll(map);
				return cage;
			},
			cage -> cage.active
		),
		null
	);

	private RealityCage() {
	}

	public static void bind(ServerLevel level, LivingEntity target) {
		if (target.level() != level || !target.isAlive() || target.isSpectator()) {
			return;
		}
		RealityCage data = level.getDataStorage().computeIfAbsent(TYPE);
		Vec3 pos = target.position();
		data.active.put(target.getUUID(), new Seal(pos, level.getGameTime() + TICKS));
		data.setDirty();
		burst(level, pos, true);
	}

	public static void tick(ServerLevel level) {
		RealityCage data = level.getDataStorage().computeIfAbsent(TYPE);
		if (data.active.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		Iterator<Map.Entry<UUID, Seal>> iterator = data.active.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<UUID, Seal> entry = iterator.next();
			Seal seal = entry.getValue();
			Entity entity = level.getEntity(entry.getKey());
			if (now >= seal.end) {
				if (entity != null && level.isLoaded(BlockPos.containing(seal.origin))) {
					burst(level, seal.origin, false);
				}
				iterator.remove();
				data.setDirty();
				continue;
			}
			if (entity == null) {
				for (ServerLevel other : level.getServer().getAllLevels()) {
					if (other != level && other.getEntity(entry.getKey()) != null) {
						iterator.remove();
						data.setDirty();
						break;
					}
				}
				continue;
			}
			if (!(entity instanceof LivingEntity living)
				|| !living.isAlive()
				|| living.isSpectator()
				|| living.level() != level) {
				iterator.remove();
				data.setDirty();
				continue;
			}
			confine(level, living, seal);
			int elapsed = (int) (now - seal.end + TICKS);
			if (elapsed > 0 && (elapsed & 1) == 0) {
				frame(level, seal.origin, elapsed);
			}
		}
	}

	private static boolean clear(ServerLevel level, LivingEntity entity, Vec3 dest) {
		BlockPos pos = BlockPos.containing(dest);
		AABB box = entity.getBoundingBox().move(dest.subtract(entity.position()));
		return level.isInWorldBounds(pos)
			&& level.isLoaded(pos)
			&& level.getWorldBorder().isWithinBounds(box)
			&& level.noCollision(entity, box);
	}

	private static void confine(ServerLevel level, LivingEntity entity, Seal seal) {
		Vec3 origin = seal.origin;
		double limit = Math.max(0.0D, HALF - entity.getBbWidth() * 0.5D);
		double dx = entity.getX() - origin.x;
		double dz = entity.getZ() - origin.z;
		boolean outX = Math.abs(dx) > limit + 1.0E-6D;
		boolean outZ = Math.abs(dz) > limit + 1.0E-6D;
		if (!outX && !outZ) {
			seal.previous = entity.position();
			return;
		}
		if (entity.isPassenger()) {
			entity.stopRiding();
		}
		double inner = Math.max(0.0D, limit - 0.18D);
		Vec3 target = new Vec3(
			origin.x + (outX ? Math.copySign(inner, dx) : dx),
			entity.getY(),
			origin.z + (outZ ? Math.copySign(inner, dz) : dz)
		);
		if (!clear(level, entity, target)) {
			if (clear(level, entity, seal.previous)) {
				target = seal.previous;
			} else if (clear(level, entity, origin)) {
				target = origin;
			} else {
				Vec3 fallback = null;
				for (int ox = -1; ox <= 1 && fallback == null; ox++) {
					for (int oz = -1; oz <= 1; oz++) {
						Vec3 candidate = origin.add(ox * inner, 0.0D, oz * inner);
						if (clear(level, entity, candidate)) {
							fallback = candidate;
							break;
						}
					}
				}
				if (fallback == null) {
					return;
				}
				target = fallback;
			}
		}
		Vec3 vel = entity.getDeltaMovement();
		entity.teleportTo(target.x, target.y, target.z);
		entity.setDeltaMovement(outX ? 0.0D : vel.x, vel.y, outZ ? 0.0D : vel.z);
		entity.needsSync = true;
		seal.previous = target;
	}

	private static void burst(ServerLevel level, Vec3 origin, boolean start) {
		level.playSound(
			null,
			origin.x,
			origin.y + 1.0D,
			origin.z,
			start ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.AMETHYST_BLOCK_CHIME,
			SoundSource.HOSTILE,
			0.86F,
			start ? 1.6F : 0.78F
		);
		level.sendParticles(
			start ? RUBY : GOLD,
			origin.x,
			origin.y + 1.0D,
			origin.z,
			24,
			0.59D,
			0.65D,
			0.59D,
			0.025D
		);
		for (int i = 0; i < 4; i++) {
			double cx = origin.x + (i < 2 ? HALF : -HALF);
			double cz = origin.z + ((i & 1) == 0 ? HALF : -HALF);
			level.sendParticles(
				ParticleTypes.END_ROD,
				cx,
				origin.y + 1.0D,
				cz,
				6,
				0.025D,
				0.73D,
				0.025D,
				start ? 0.015D : 0.105D
			);
		}
		if (start) {
			frame(level, origin, 0);
		}
	}

	private static void frame(ServerLevel level, Vec3 origin, int elapsed) {
		boolean flash = elapsed >= 180 && elapsed % 8 < 4;
		double slide = (elapsed % 24) / 8.0D;
		double top = 2.15D + 0.11D * Math.sin(elapsed * 0.15D);
		for (int i = 0; i < 4; i++) {
			double cx = origin.x + (i == 0 || i == 3 ? -HALF : HALF);
			double cz = origin.z + (i < 2 ? -HALF : HALF);
			int dx = i == 0 ? 1 : (i == 2 ? -1 : 0);
			int dz = i == 1 ? 1 : (i == 3 ? -1 : 0);
			level.sendParticles(
				flash ? GOLD : RUBY,
				cx + slide * dx,
				origin.y + 0.16D,
				cz + slide * dz,
				2,
				0.028D,
				0.036D,
				0.028D,
				0.0D
			);
			level.sendParticles(
				flash ? RUBY : GOLD,
				cx + (3.0D - slide) * dx,
				origin.y + top,
				cz + (3.0D - slide) * dz,
				1,
				0.02D,
				0.02D,
				0.02D,
				0.0D
			);
			if (elapsed % 6 == 0) {
				level.sendParticles(
					RUBY,
					cx,
					origin.y + 1.14D,
					cz,
					9,
					0.028D,
					0.55D,
					0.028D,
					0.002D
				);
				level.sendParticles(
					RUBY,
					cx + HALF * dx,
					origin.y + 0.16D,
					cz + HALF * dz,
					8,
					0.72D * Math.abs(dx),
					0.016D,
					0.72D * Math.abs(dz),
					0.0D
				);
				level.sendParticles(
					RUBY,
					cx + HALF * dx,
					origin.y + top,
					cz + HALF * dz,
					7,
					0.72D * Math.abs(dx),
					0.016D,
					0.72D * Math.abs(dz),
					0.0D
				);
			}
		}
	}

	private static final class Seal {
		static final Codec<Seal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Vec3.CODEC.fieldOf("origin").forGetter(seal -> seal.origin),
			Codec.LONG.fieldOf("end").forGetter(seal -> seal.end)
		).apply(instance, Seal::new));

		final Vec3 origin;
		final long end;
		Vec3 previous;

		Seal(Vec3 origin, long end) {
			this.origin = this.previous = origin;
			this.end = end;
		}
	}
}
