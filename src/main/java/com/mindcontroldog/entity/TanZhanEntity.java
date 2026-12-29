package com.mindcontroldog.entity;

import com.mindcontroldog.block.AsusLaptopBlock;
import com.mindcontroldog.registry.ModBlocks;
import com.mindcontroldog.registry.ModEntities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Entity "谈战" (Tan Zhan):
 * - 20 max health (10 hearts), actively attacks players with an Iron Sword dealing 6 damage per hit
 *   at standard player melee reach (3.0 blocks from eye position to target hitbox).
 * - Drops a Mind Control Device ("脑控装置") upon death (via loot table).
 * - Upon spotting a player, automatically summons 3 Mind Control Dogs to assist in attacking that player,
 *   unless ANY player is currently holding a Mind Control Device.
 * - Mind-controls electronic devices: whenever an ASUS Tianxuan Barrier 7 Pro laptop within 14 blocks
 *   is browsing the yellow screen ("浏览黄色的画面"), detonates the laptop and every living entity within
 *   3 blocks of it (50 explosion damage, 6-block blast radius).
 * - Actively duels Zhang Chenyu whenever within 20 blocks of each other.
 * - Actively targeted by hostile mobs (configured via HostileMobTargeting).
 */
public class TanZhanEntity extends PathfinderMob {
	public static final double DETECT_RADIUS = 14.0D;
	public static final double CREATURE_TRIGGER_RADIUS = 3.0D;
	public static final double RIVAL_RANGE = 20.0D;
	public static final double GJN_SABOTAGE_RANGE = 30.0D;
	public static final float EXPLOSION_RADIUS = 6.0F;
	public static final float EXPLOSION_DAMAGE = 50.0F;
	public static final int SUMMON_DOG_COUNT = 3;
	public static final double PLAYER_MELEE_REACH = Player.DEFAULT_ENTITY_INTERACTION_RANGE; // 3.0 blocks

	private static final int SCAN_INTERVAL_TICKS = 10;
	private static final DustParticleOptions BEAM_CYAN = new DustParticleOptions(0x38F8FF, 0.85F);
	private static final DustParticleOptions BEAM_YELLOW = new DustParticleOptions(0xFFE824, 0.95F);
	private static final ExplosionDamageCalculator MIND_CONTROL_EXPLOSION = new MindControlExplosionCalculator();

	private boolean hasSummonedDogs;
	private int totalSummonedDogs;
	private boolean equipmentInitialized;
	private int gjnSabotageLeaveTicks;

	public TanZhanEntity(EntityType<? extends TanZhanEntity> entityType, Level level) {
		super(entityType, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		// Base ATTACK_DAMAGE = 1.0 + Iron Sword (+5.0) = exact 6.0 damage per hit (matching a player with Iron Sword).
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 20.0D)
			.add(Attributes.MOVEMENT_SPEED, 0.30D)
			.add(Attributes.ATTACK_DAMAGE, 1.0D)
			.add(Attributes.FOLLOW_RANGE, 32.0D);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SabotageGjnComputerGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true, 16));
		this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 12.0F));
		this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new TanZhanRivalZhangTargetGoal(this));
		this.targetSelector.addGoal(2, new TanZhanRivalGjnTargetGoal(this));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
		this.targetSelector.addGoal(4, new HurtByTargetGoal(this, MindControlDogEntity.class));
	}

	@Override
	@Nullable
	public SpawnGroupData finalizeSpawn(
		ServerLevelAccessor level,
		DifficultyInstance difficulty,
		EntitySpawnReason spawnReason,
		@Nullable SpawnGroupData spawnData
	) {
		equipIronSword();
		return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
	}

	private void equipIronSword() {
		this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
		this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
		this.equipmentInitialized = true;
	}

	@Override
	public boolean isWithinMeleeAttackRange(LivingEntity target) {
		// Exact vanilla player melee reach: 3.0 blocks from eye position to target bounding box.
		return target.getBoundingBox().distanceToSqr(this.getEyePosition()) < PLAYER_MELEE_REACH * PLAYER_MELEE_REACH;
	}

	public static boolean anyPlayerHoldingMindControlDevice(ServerLevel level) {
		for (Player player : level.players()) {
			if (MindControlDogEntity.isHoldingMindControlDevice(player)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void die(DamageSource damageSource) {
		super.die(damageSource);
		if (this.isDeadOrDying() && this.level() instanceof ServerLevel serverLevel) {
			Summoners.get(serverLevel).mark(this.getUUID(), false);
		}
	}

	@Override
	public void onRemoval(Entity.RemovalReason reason) {
		super.onRemoval(reason);
		if (reason.shouldDestroy() && this.level() instanceof ServerLevel serverLevel) {
			Summoners.get(serverLevel).mark(this.getUUID(), false);
		}
	}

	public boolean hasSummonedDogs() {
		return this.hasSummonedDogs;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);

		if (this.gjnSabotageLeaveTicks > 0) {
			this.gjnSabotageLeaveTicks--;
		}

		if (!this.equipmentInitialized) {
			if (this.getMainHandItem().isEmpty()) {
				equipIronSword();
			} else {
				this.equipmentInitialized = true;
			}
		}

		LivingEntity target = this.getTarget();
		if (target != null && target.isAlive() && this.canAttack(target) && this.totalSummonedDogs < SUMMON_DOG_COUNT) {
			summonMindControlDogs(level, target);
		}

		if ((this.tickCount + this.getId()) % SCAN_INTERVAL_TICKS != 0) {
			return;
		}

		List<BlockPos> yellowLaptops = findYellowScreenLaptopsInRange(level, DETECT_RADIUS);
		if (yellowLaptops.isEmpty()) {
			return;
		}

		for (BlockPos laptopPos : yellowLaptops) {
			if (!AsusLaptopBlock.isBrowsingYellowScreen(level.getBlockState(laptopPos))) {
				continue;
			}
			detonateLaptopAndNearbyCreatures(level, laptopPos);
		}
	}

	public int summonMindControlDogs(ServerLevel level, LivingEntity target) {
		int remaining = SUMMON_DOG_COUNT - this.totalSummonedDogs;
		if (remaining <= 0 || !this.isAlive() || target == null || !target.isAlive()) {
			return 0;
		}
		int summoned = 0;

		for (int i = 0; i < remaining; i++) {
			MindControlDogEntity dog = ModEntities.MIND_CONTROL_DOG.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (dog == null) {
				continue;
			}

			double angle = (Math.PI * 2.0D * i) / remaining + this.getYRot() * Mth.DEG_TO_RAD;
			double sx = this.getX() + Math.cos(angle) * 1.8D;
			double sy = this.getY();
			double sz = this.getZ() + Math.sin(angle) * 1.8D;

			BlockPos spawnPos = BlockPos.containing(sx, sy, sz);
			if (!level.getBlockState(spawnPos).isAir() && level.getBlockState(spawnPos.above()).isAir()) {
				sy = spawnPos.getY() + 1.0D;
			}

			dog.setPos(sx, sy, sz);
			dog.setYRot(this.getYRot());
			dog.setXRot(0.0F);
			dog.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.MOB_SUMMONED, null);
			// Assign all 3 iconic coat variants across the 3-dog squad!
			dog.setCoatVariant((this.totalSummonedDogs + i) % MindControlDogEntity.VARIANT_COUNT);
			if (!level.noCollision(dog)) {
				dog.setPos(this.getX(), this.getY(), this.getZ());
			}
			dog.bindTo(this, target);

			if (level.addFreshEntity(dog)) {
				summoned++;
				this.totalSummonedDogs++;
				level.sendParticles(
					ParticleTypes.ELECTRIC_SPARK,
					sx, sy + 0.6D, sz,
					10, 0.3D, 0.3D, 0.3D, 0.08D
				);
				level.sendParticles(
					BEAM_CYAN,
					sx, sy + 0.9D, sz,
					8, 0.25D, 0.2D, 0.25D, 0.0D
				);
			}
		}

		if (summoned > 0) {
			this.hasSummonedDogs = this.totalSummonedDogs >= SUMMON_DOG_COUNT;
			Summoners.get(level).mark(this.getUUID(), true);
			this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			level.playSound(
				null,
				this.getX(),
				this.getY(),
				this.getZ(),
				SoundEvents.EVOKER_CAST_SPELL,
				SoundSource.HOSTILE,
				1.0F,
				1.2F
			);
			for (ServerPlayer player : level.players()) {
				if (player.distanceToSqr(this) <= 32.0D * 32.0D) {
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.tanzhan.summon_dogs", summoned)
							.withStyle(ChatFormatting.AQUA)
					);
				}
			}
		}

		return summoned;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("TotalSummonedDogs", this.totalSummonedDogs);
		output.putBoolean("BattleSummoned", this.hasSummonedDogs);
		output.putBoolean("EquipmentInitialized", this.equipmentInitialized);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		boolean legacySummoned = input.getBooleanOr("BattleSummoned", false)
			|| input.getBooleanOr("HasSummonedDogs", false);
		this.totalSummonedDogs = Math.clamp(
			input.getIntOr("TotalSummonedDogs", legacySummoned ? SUMMON_DOG_COUNT : 0),
			0,
			SUMMON_DOG_COUNT
		);
		this.hasSummonedDogs = this.totalSummonedDogs >= SUMMON_DOG_COUNT;
		this.equipmentInitialized = input.getBooleanOr("EquipmentInitialized", false);
	}

	private List<BlockPos> findYellowScreenLaptopsInRange(ServerLevel level, double radius) {
		List<BlockPos> found = new ArrayList<>();
		Vec3 selfPos = this.position();
		double radiusSq = radius * radius;
		int r = Mth.ceil(radius);

		int minX = Mth.floor(selfPos.x) - r;
		int maxX = Mth.floor(selfPos.x) + r;
		int minY = Math.max(level.getMinY(), Mth.floor(selfPos.y) - r);
		int maxY = Math.min(level.getMaxY() - 1, Mth.floor(selfPos.y) + r);
		int minZ = Mth.floor(selfPos.z) - r;
		int maxZ = Mth.floor(selfPos.z) + r;

		int minChunkX = SectionPos.blockToSectionCoord(minX);
		int maxChunkX = SectionPos.blockToSectionCoord(maxX);
		int minChunkZ = SectionPos.blockToSectionCoord(minZ);
		int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);
		int minSectionY = SectionPos.blockToSectionCoord(minY);
		int maxSectionY = SectionPos.blockToSectionCoord(maxY);

		for (int cx = minChunkX; cx <= maxChunkX; cx++) {
			for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				LevelChunkSection[] sections = chunk.getSections();
				int minSectionIndex = chunk.getMinSectionY();

				for (int sy = minSectionY; sy <= maxSectionY; sy++) {
					int idx = sy - minSectionIndex;
					if (idx < 0 || idx >= sections.length) {
						continue;
					}
					LevelChunkSection section = sections[idx];
					if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(ModBlocks.ASUS_TIANXUAN_LAPTOP))) {
						continue;
					}

					int baseX = SectionPos.sectionToBlockCoord(cx);
					int baseY = SectionPos.sectionToBlockCoord(sy);
					int baseZ = SectionPos.sectionToBlockCoord(cz);

					int lxStart = Math.max(0, minX - baseX);
					int lxEnd = Math.min(15, maxX - baseX);
					int lyStart = Math.max(0, minY - baseY);
					int lyEnd = Math.min(15, maxY - baseY);
					int lzStart = Math.max(0, minZ - baseZ);
					int lzEnd = Math.min(15, maxZ - baseZ);

					for (int ly = lyStart; ly <= lyEnd; ly++) {
						int wy = baseY + ly;
						for (int lz = lzStart; lz <= lzEnd; lz++) {
							int wz = baseZ + lz;
							for (int lx = lxStart; lx <= lxEnd; lx++) {
								BlockState state = section.getBlockState(lx, ly, lz);
								if (!AsusLaptopBlock.isBrowsingYellowScreen(state)) {
									continue;
								}
								int wx = baseX + lx;
								double dx = (wx + 0.5D) - selfPos.x;
								double dy = (wy + 0.5D) - selfPos.y;
								double dz = (wz + 0.5D) - selfPos.z;
								if (dx * dx + dy * dy + dz * dz <= radiusSq) {
									found.add(new BlockPos(wx, wy, wz));
								}
							}
						}
					}
				}
			}
		}

		return found;
	}

	private void detonateLaptopAndNearbyCreatures(ServerLevel level, BlockPos laptopPos) {
		Vec3 laptopCenter = Vec3.atCenterOf(laptopPos);
		this.getLookControl().setLookAt(laptopCenter.x, laptopCenter.y, laptopCenter.z);
		this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);

		double triggerRadiusSq = CREATURE_TRIGGER_RADIUS * CREATURE_TRIGGER_RADIUS;
		AABB creatureBox = new AABB(laptopCenter, laptopCenter).inflate(CREATURE_TRIGGER_RADIUS + 0.5D);
		List<LivingEntity> creaturesToExplode = level.getEntitiesOfClass(
			LivingEntity.class,
			creatureBox,
			entity -> entity.isAlive()
				&& entity != this
				&& !(entity instanceof TanZhanEntity)
				&& isWithinRadius(entity, laptopCenter, triggerRadiusSq)
		);
		List<Vec3> creatureExplosionCenters = new ArrayList<>(creaturesToExplode.size());
		for (LivingEntity creature : creaturesToExplode) {
			creatureExplosionCenters.add(creature.getBoundingBox().getCenter());
		}

		spawnMindControlBeam(level, this.getEyePosition(), laptopCenter);
		level.playSound(
			null,
			this.getX(),
			this.getY(),
			this.getZ(),
			SoundEvents.BEACON_ACTIVATE,
			SoundSource.HOSTILE,
			1.1F,
			1.6F
		);
		level.sendParticles(
			ParticleTypes.ELECTRIC_SPARK,
			laptopCenter.x,
			laptopCenter.y + 0.2D,
			laptopCenter.z,
			18,
			0.4D,
			0.35D,
			0.4D,
			0.14D
		);

		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(laptopCenter) <= 24.0D * 24.0D) {
				player.sendOverlayMessage(
					Component.translatable("message.mindcontroldog.tanzhan.detonate")
						.withStyle(ChatFormatting.RED)
				);
			}
		}

		level.removeBlock(laptopPos, false);
		DamageSource source = level.damageSources().explosion(this, this);
		triggerMindControlExplosion(level, source, laptopCenter);

		for (Vec3 victimCenter : creatureExplosionCenters) {
			level.sendParticles(
				ParticleTypes.ELECTRIC_SPARK,
				victimCenter.x,
				victimCenter.y,
				victimCenter.z,
				14,
				0.35D,
				0.4D,
				0.35D,
				0.12D
			);
			triggerMindControlExplosion(level, source, victimCenter);
		}
	}

	private void triggerMindControlExplosion(ServerLevel level, DamageSource source, Vec3 center) {
		level.explode(
			this,
			source,
			MIND_CONTROL_EXPLOSION,
			center.x,
			center.y,
			center.z,
			EXPLOSION_RADIUS,
			false,
			Level.ExplosionInteraction.TNT
		);
	}

	private static void spawnMindControlBeam(ServerLevel level, Vec3 start, Vec3 end) {
		Vec3 delta = end.subtract(start);
		int steps = Math.min(32, Math.max(8, (int) (delta.length() * 2.5D)));
		for (int i = 1; i <= steps; i++) {
			double t = (double) i / (double) steps;
			Vec3 p = start.add(delta.scale(t));
			level.sendParticles(
				(i % 2 == 0) ? BEAM_CYAN : BEAM_YELLOW,
				p.x, p.y, p.z, 1, 0.03D, 0.03D, 0.03D, 0.0D
			);
		}
	}

	private static boolean isWithinRadius(Entity entity, Vec3 center, double radiusSq) {
		double centerDistSq = entity.getBoundingBox().getCenter().distanceToSqr(center);
		double feetDistSq = entity.position().distanceToSqr(center);
		return Math.min(centerDistSq, feetDistSq) <= radiusSq;
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	private static final class MindControlExplosionCalculator extends ExplosionDamageCalculator {
		private static final double MAX_RADIUS_SQ = (double) EXPLOSION_RADIUS * (double) EXPLOSION_RADIUS;

		@Override
		public boolean shouldBlockExplode(
			Explosion explosion,
			BlockGetter reader,
			BlockPos pos,
			BlockState state,
			float power
		) {
			if (Vec3.atCenterOf(pos).distanceToSqr(explosion.center()) > MAX_RADIUS_SQ) {
				return false;
			}
			return super.shouldBlockExplode(explosion, reader, pos, state, power);
		}

		@Override
		public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
			if (entity instanceof TanZhanEntity) {
				return false;
			}
			return isWithinRadius(entity, explosion.center(), MAX_RADIUS_SQ);
		}

		@Override
		public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
			if (entity instanceof TanZhanEntity || exposure <= 0.0F) {
				return 0.0F;
			}
			return isWithinRadius(entity, explosion.center(), MAX_RADIUS_SQ) ? EXPLOSION_DAMAGE : 0.0F;
		}
	}

	private static final class TanZhanRivalZhangTargetGoal extends NearestAttackableTargetGoal<ZhangChenyuEntity> {
		TanZhanRivalZhangTargetGoal(TanZhanEntity tanZhan) {
			super(tanZhan, ZhangChenyuEntity.class, 5, true, false, null);
			this.targetConditions.range(RIVAL_RANGE);
		}

		@Override
		public boolean canContinueToUse() {
			return super.canContinueToUse()
				&& this.mob.getTarget() != null
				&& this.mob.distanceToSqr(this.mob.getTarget()) <= (RIVAL_RANGE + 8.0D) * (RIVAL_RANGE + 8.0D);
		}

		@Override
		protected double getFollowDistance() {
			return RIVAL_RANGE;
		}
	}

	/**
	 * When Tan Zhan is within 30 blocks of Guo Jianing at night while GJN is watching the yellow screen,
	 * Tan Zhan mind-controls GJN's PC to black screen and leaves the scene.
	 */
	private static final class SabotageGjnComputerGoal extends Goal {
		private final TanZhanEntity tanZhan;
		@Nullable
		private GuoJianingEntity victim;
		private int channelTicks;
		private boolean sabotaged;
		private int leaveTicks;
		private int repathTicks;

		SabotageGjnComputerGoal(TanZhanEntity tanZhan) {
			this.tanZhan = tanZhan;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (this.tanZhan.gjnSabotageLeaveTicks > 0) {
				return false;
			}
			if (!(this.tanZhan.level() instanceof ServerLevel level)) {
				return false;
			}
			if (!GuoJianingEntity.isNightTime(level)) {
				return false;
			}
			AABB box = this.tanZhan.getBoundingBox().inflate(GJN_SABOTAGE_RANGE);
			double maxDistSq = GJN_SABOTAGE_RANGE * GJN_SABOTAGE_RANGE;
			this.victim = level.getEntitiesOfClass(
					GuoJianingEntity.class,
					box,
					gjn -> gjn.isAlive()
						&& gjn.isWatchingNsfw()
						&& !gjn.isSabotagedTonight()
						&& this.tanZhan.distanceToSqr(gjn) <= maxDistSq
				)
				.stream()
				.min(Comparator.comparingDouble(this.tanZhan::distanceToSqr))
				.orElse(null);
			return this.victim != null;
		}

		@Override
		public boolean canContinueToUse() {
			if (this.victim == null || !this.victim.isAlive()) {
				return false;
			}
			if (!this.sabotaged) {
				return this.tanZhan.level() instanceof ServerLevel level
					&& GuoJianingEntity.isNightTime(level)
					&& this.victim.isWatchingNsfw()
					&& !this.victim.isSabotagedTonight()
					&& this.tanZhan.distanceToSqr(this.victim) <= (GJN_SABOTAGE_RANGE + 4.0D) * (GJN_SABOTAGE_RANGE + 4.0D);
			}
			return this.leaveTicks > 0
				&& this.tanZhan.distanceToSqr(this.victim) < (GJN_SABOTAGE_RANGE + 6.0D) * (GJN_SABOTAGE_RANGE + 6.0D);
		}

		@Override
		public void start() {
			this.channelTicks = 0;
			this.sabotaged = false;
			this.leaveTicks = 0;
			this.repathTicks = 0;
			if (this.tanZhan.getTarget() == this.victim) {
				this.tanZhan.setTarget(null);
			}
			this.tanZhan.getNavigation().stop();
		}

		@Override
		public void stop() {
			this.victim = null;
			this.sabotaged = false;
			this.leaveTicks = 0;
		}

		@Override
		public void tick() {
			if (!(this.tanZhan.level() instanceof ServerLevel level) || this.victim == null) {
				return;
			}
			if (this.tanZhan.getTarget() == this.victim) {
				this.tanZhan.setTarget(null);
			}

			if (!this.sabotaged) {
				BlockPos monPos = this.victim.getMonitorPos();
				Vec3 targetPoint = monPos != null
					? Vec3.atCenterOf(monPos)
					: this.victim.getBoundingBox().getCenter();
				this.tanZhan.getNavigation().stop();
				this.tanZhan.getLookControl().setLookAt(targetPoint.x, targetPoint.y, targetPoint.z);

				if (this.channelTicks == 0) {
					level.playSound(
						null,
						this.tanZhan.getX(),
						this.tanZhan.getY(),
						this.tanZhan.getZ(),
						SoundEvents.BEACON_ACTIVATE,
						SoundSource.HOSTILE,
						0.95F,
						1.5F
					);
				}
				if (this.channelTicks % 4 == 0) {
					spawnMindControlBeam(level, this.tanZhan.getEyePosition(), targetPoint);
				}

				this.channelTicks++;
				if (this.channelTicks >= 16) {
					this.tanZhan.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
					spawnMindControlBeam(level, this.tanZhan.getEyePosition(), targetPoint);
					level.sendParticles(
						ParticleTypes.ELECTRIC_SPARK,
						targetPoint.x,
						targetPoint.y + 0.15D,
						targetPoint.z,
						16,
						0.35D,
						0.35D,
						0.35D,
						0.12D
					);
					level.playSound(
						null,
						targetPoint.x,
						targetPoint.y,
						targetPoint.z,
						SoundEvents.BEACON_DEACTIVATE,
						SoundSource.HOSTILE,
						1.0F,
						0.75F
					);
					this.victim.onSabotagedByTanZhan(level, this.tanZhan);
					this.sabotaged = true;
					this.leaveTicks = 100;
					this.repathTicks = 0;
					this.tanZhan.gjnSabotageLeaveTicks = 160;
				}
			} else {
				this.leaveTicks--;
				if (--this.repathTicks <= 0 || this.tanZhan.getNavigation().isDone()) {
					this.repathTicks = 15;
					Vec3 away = DefaultRandomPos.getPosAway(this.tanZhan, 18, 7, this.victim.position());
					if (away != null) {
						this.tanZhan.getNavigation().moveTo(away.x, away.y, away.z, 1.25D);
					}
				}
			}
		}
	}

	private static final class TanZhanRivalGjnTargetGoal extends NearestAttackableTargetGoal<GuoJianingEntity> {
		private final TanZhanEntity tanZhan;

		TanZhanRivalGjnTargetGoal(TanZhanEntity tanZhan) {
			super(
				tanZhan,
				GuoJianingEntity.class,
				5,
				true,
				false,
				(target, level) -> !(GuoJianingEntity.isNightTime(level)
					&& target instanceof GuoJianingEntity gjn
					&& gjn.isWatchingNsfw()
					&& !gjn.isSabotagedTonight())
			);
			this.tanZhan = tanZhan;
		}

		@Override
		public boolean canUse() {
			return this.tanZhan.gjnSabotageLeaveTicks <= 0 && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return this.tanZhan.gjnSabotageLeaveTicks <= 0 && super.canContinueToUse();
		}
	}
}
