package com.mindcontroldog.item;

import com.mindcontroldog.entity.MindControlDogEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Mind Control Device ("脑控装置"):
 * - Holding it in main hand or offhand causes nearby Mind Control Dogs to automatically follow
 *   the nearest holding player.
 * - Right-clicking an entity (up close or via 48-block line-of-sight lock-on) or hitting an entity
 *   designates it as the focus-fire target for Mind Control Dogs in range.
 * - Sneak + Right-click cancels the current attack directive and returns dogs to following/idle mode.
 */
public class MindControlDeviceItem extends Item {
	public static final double TARGET_RAYCAST_RANGE = 48.0D;
	public static final double COMMAND_RADIUS = 64.0D;

	private static final DustParticleOptions BEAM_CYAN = new DustParticleOptions(0x00F5FF, 0.75F);
	private static final DustParticleOptions LOCK_RED = new DustParticleOptions(0xFF2848, 1.0F);
	private static final DustParticleOptions RELEASE_CYAN = new DustParticleOptions(0x66FFFF, 0.85F);

	public MindControlDeviceItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult interactLivingEntity(
		ItemStack stack,
		Player player,
		LivingEntity interactionTarget,
		InteractionHand hand
	) {
		if (player.level() instanceof ServerLevel serverLevel) {
			if (player.isShiftKeyDown()) {
				clearNearbyDogTargets(serverLevel, player);
			} else {
				commandDogsToAttack(serverLevel, player, interactionTarget);
			}
			player.getCooldowns().addCooldown(stack, 6);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		if (level instanceof ServerLevel serverLevel) {
			if (player.isShiftKeyDown()) {
				clearNearbyDogTargets(serverLevel, player);
				player.getCooldowns().addCooldown(stack, 6);
				return InteractionResult.SUCCESS;
			}

			LivingEntity target = raycastTarget(serverLevel, player, TARGET_RAYCAST_RANGE);
			if (target != null) {
				commandDogsToAttack(serverLevel, player, target);
				player.getCooldowns().addCooldown(stack, 6);
				return InteractionResult.SUCCESS;
			}

			serverLevel.playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.AMETHYST_BLOCK_CHIME,
				SoundSource.PLAYERS,
				0.5F,
				0.65F
			);
			player.sendOverlayMessage(
				Component.translatable("message.mindcontroldog.no_target").withStyle(ChatFormatting.GRAY)
			);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (attacker instanceof Player player && attacker.level() instanceof ServerLevel serverLevel) {
			commandDogsToAttack(serverLevel, player, target);
		}
	}

	@Override
	public void appendHoverText(
		ItemStack stack,
		TooltipContext context,
		TooltipDisplay tooltipDisplay,
		Consumer<Component> tooltipAdder,
		TooltipFlag flag
	) {
		tooltipAdder.accept(
			Component.translatable("tooltip.mindcontroldog.device.lock").withStyle(ChatFormatting.AQUA)
		);
		tooltipAdder.accept(
			Component.translatable("tooltip.mindcontroldog.device.follow").withStyle(ChatFormatting.GRAY)
		);
		tooltipAdder.accept(
			Component.translatable("tooltip.mindcontroldog.device.clear").withStyle(ChatFormatting.DARK_GRAY)
		);
	}

	@Nullable
	private static LivingEntity raycastTarget(ServerLevel level, Player player, double maxRange) {
		Vec3 eyePos = player.getEyePosition();
		Vec3 lookVec = player.getLookAngle();
		Vec3 endPos = eyePos.add(lookVec.scale(maxRange));

		BlockHitResult blockHit = level.clip(new ClipContext(
			eyePos,
			endPos,
			ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE,
			player
		));
		Vec3 clippedEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : endPos;
		AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(maxRange)).inflate(1.5D);

		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
			level,
			player,
			eyePos,
			clippedEnd,
			searchBox,
			entity -> entity instanceof LivingEntity living
				&& living != player
				&& living.isAlive()
				&& !living.isSpectator()
				&& living.isPickable(),
			0.35F
		);

		if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
			return living;
		}
		return null;
	}

	private static void commandDogsToAttack(ServerLevel level, Player player, LivingEntity target) {
		if (target instanceof MindControlDogEntity) {
			player.sendOverlayMessage(
				Component.translatable("message.mindcontroldog.cannot_target_dog").withStyle(ChatFormatting.YELLOW)
			);
			return;
		}
		if (target instanceof Player targetPlayer && (targetPlayer.isCreative() || targetPlayer.isSpectator())) {
			player.sendOverlayMessage(
				Component.translatable("message.mindcontroldog.invalid_target").withStyle(ChatFormatting.RED)
			);
			return;
		}
		if (!target.isAlive() || target.isRemoved()) {
			return;
		}

		AABB commandBox = player.getBoundingBox().inflate(COMMAND_RADIUS);
		List<MindControlDogEntity> dogs = level.getEntitiesOfClass(
			MindControlDogEntity.class,
			commandBox,
			MindControlDogEntity::isAlive
		);

		int commandedCount = 0;
		for (MindControlDogEntity dog : dogs) {
			if (dog.underOrders()) {
				continue;
			}
			if (dog.setMindControlTarget(target)) {
				commandedCount++;
				level.sendParticles(
					ParticleTypes.ELECTRIC_SPARK,
					dog.getX(),
					dog.getY() + 1.05D,
					dog.getZ(),
					8,
					0.25D,
					0.2D,
					0.25D,
					0.06D
				);
				level.sendParticles(
					BEAM_CYAN,
					dog.getX(),
					dog.getY() + 1.08D,
					dog.getZ(),
					6,
					0.2D,
					0.12D,
					0.2D,
					0.0D
				);
			}
		}

		spawnLockOnParticles(level, player, target);

		level.playSound(
			null,
			player.getX(),
			player.getY(),
			player.getZ(),
			SoundEvents.LODESTONE_COMPASS_LOCK,
			SoundSource.PLAYERS,
			0.85F,
			1.35F
		);

		if (commandedCount > 0) {
			player.sendOverlayMessage(
				Component.translatable(
					"message.mindcontroldog.target_locked",
					target.getDisplayName(),
					commandedCount
				).withStyle(ChatFormatting.AQUA)
			);
		} else {
			player.sendOverlayMessage(
				Component.translatable(
					"message.mindcontroldog.target_locked_no_dogs",
					target.getDisplayName()
				).withStyle(ChatFormatting.YELLOW)
			);
		}
	}

	private static void clearNearbyDogTargets(ServerLevel level, Player player) {
		AABB commandBox = player.getBoundingBox().inflate(COMMAND_RADIUS);
		List<MindControlDogEntity> dogs = level.getEntitiesOfClass(
			MindControlDogEntity.class,
			commandBox,
			MindControlDogEntity::isAlive
		);

		int clearedCount = 0;
		for (MindControlDogEntity dog : dogs) {
			if (dog.underOrders()) {
				continue;
			}
			if (dog.getDesignatedTargetUuid() != null || dog.getTarget() != null) {
				dog.clearMindControlTarget();
				clearedCount++;
				level.sendParticles(
					RELEASE_CYAN,
					dog.getX(),
					dog.getY() + 1.05D,
					dog.getZ(),
					10,
					0.25D,
					0.15D,
					0.25D,
					0.0D
				);
			}
		}

		level.playSound(
			null,
			player.getX(),
			player.getY(),
			player.getZ(),
			SoundEvents.BEACON_DEACTIVATE,
			SoundSource.PLAYERS,
			0.75F,
			1.45F
		);

		if (clearedCount > 0) {
			player.sendOverlayMessage(
				Component.translatable("message.mindcontroldog.target_cleared", clearedCount)
					.withStyle(ChatFormatting.GREEN)
			);
		} else {
			player.sendOverlayMessage(
				Component.translatable("message.mindcontroldog.nothing_to_clear")
					.withStyle(ChatFormatting.GRAY)
			);
		}
	}

	private static void spawnLockOnParticles(ServerLevel level, Player player, LivingEntity target) {
		Vec3 start = player.getEyePosition().add(player.getLookAngle().scale(0.6D)).subtract(0.0D, 0.15D, 0.0D);
		Vec3 end = target.getBoundingBox().getCenter();
		Vec3 delta = end.subtract(start);
		double dist = delta.length();
		int steps = Math.min(36, Math.max(6, (int) (dist * 2.0D)));

		for (int i = 1; i <= steps; i++) {
			double t = (double) i / (double) steps;
			Vec3 pos = start.add(delta.scale(t));
			level.sendParticles(BEAM_CYAN, pos.x, pos.y, pos.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
		}

		// Holographic targeting ring around the locked target.
		double radius = Math.max(0.55D, target.getBbWidth() * 0.75D);
		double ringY = target.getY() + target.getBbHeight() * 0.65D;
		for (int i = 0; i < 16; i++) {
			double angle = (Math.PI * 2.0D * i) / 16.0D;
			double rx = target.getX() + Math.cos(angle) * radius;
			double rz = target.getZ() + Math.sin(angle) * radius;
			level.sendParticles(LOCK_RED, rx, ringY, rz, 1, 0.02D, 0.02D, 0.02D, 0.0D);
		}
		level.sendParticles(
			ParticleTypes.ELECTRIC_SPARK,
			target.getX(),
			ringY,
			target.getZ(),
			10,
			0.3D,
			0.3D,
			0.3D,
			0.1D
		);
	}
}
