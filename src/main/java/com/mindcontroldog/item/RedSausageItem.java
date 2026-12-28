package com.mindcontroldog.item;

import com.mindcontroldog.registry.ModEffects;
import com.mindcontroldog.registry.ModItems;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Red Sausage ("红肠"):
 * - Holding right-click shakes the Red Sausage up and down (animated via client mixin).
 * - Continuously shaking for 10 seconds (200 ticks) produces Milk (Milk Bucket), spawns water
 *   droplet particles around the player, clears Edging/Endurance, and grants 2 minutes of
 *   Satisfied ("满足") healing 1 HP every 3 seconds.
 * - Carrying a Red Sausage grants 5 minutes of Endurance ("忍耐"); failing to use it before
 *   Endurance expires transitions into Edging ("寸止").
 */
public class RedSausageItem extends Item {
	public static final int USE_DURATION_TICKS = 20 * 10; // 10 seconds
	public static final int SATISFIED_DURATION_TICKS = 20 * 60 * 2; // 2 minutes
	public static final int ENDURANCE_DURATION_TICKS = 20 * 60 * 5; // 5 minutes

	public RedSausageItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return ItemUtils.startUsingInstantly(level, player, hand);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION_TICKS;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE;
	}

	@Override
	public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		int elapsed = USE_DURATION_TICKS - remainingUseDuration;
		if (elapsed > 0 && elapsed % 10 == 0) {
			float progress = Math.clamp((float) elapsed / (float) USE_DURATION_TICKS, 0.0F, 1.0F);
			serverLevel.playSound(
				null,
				livingEntity.getX(),
				livingEntity.getY(),
				livingEntity.getZ(),
				SoundEvents.HONEY_BLOCK_SLIDE,
				SoundSource.PLAYERS,
				0.28F,
				0.85F + progress * 0.55F
			);
			if (livingEntity instanceof ServerPlayer sp) {
				String seconds = String.format(Locale.ROOT, "%.1f", elapsed / 20.0F);
				sp.sendOverlayMessage(
					Component.translatable("message.mindcontroldog.red_sausage.shaking", seconds)
						.withStyle(ChatFormatting.GOLD)
				);
			}
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
		if (level instanceof ServerLevel serverLevel) {
			completeShake(serverLevel, livingEntity);
		}
		return stack;
	}

	public static void completeShake(ServerLevel level, LivingEntity entity) {
		// 1. Produce Milk (Milk Bucket) into inventory or drop at feet if full.
		ItemStack milk = new ItemStack(Items.MILK_BUCKET);
		if (entity instanceof Player player) {
			if (!player.getInventory().add(milk)) {
				player.spawnAtLocation(level, milk);
			}
			player.inventoryMenu.broadcastChanges();
		} else {
			entity.spawnAtLocation(level, milk);
		}

		// 2. Spawn water droplet particles all around the player.
		spawnWaterDropletBurst(level, entity);
		level.playSound(
			null,
			entity.getX(),
			entity.getY(),
			entity.getZ(),
			SoundEvents.COW_MILK,
			SoundSource.PLAYERS,
			1.0F,
			1.05F
		);
		level.playSound(
			null,
			entity.getX(),
			entity.getY(),
			entity.getZ(),
			SoundEvents.PLAYER_SPLASH,
			SoundSource.PLAYERS,
			0.75F,
			1.25F
		);

		// 3. Cancel Edging & Endurance and grant 2 minutes of Satisfied ("满足").
		entity.removeEffect(ModEffects.EDGING);
		entity.removeEffect(ModEffects.ENDURANCE);
		entity.addEffect(new MobEffectInstance(
			ModEffects.SATISFIED,
			SATISFIED_DURATION_TICKS,
			0,
			false,
			true,
			true
		));

		if (entity instanceof ServerPlayer sp) {
			sp.sendOverlayMessage(
				Component.translatable("message.mindcontroldog.red_sausage.complete")
					.withStyle(ChatFormatting.AQUA)
			);
		}
	}

	private static void spawnWaterDropletBurst(ServerLevel level, LivingEntity entity) {
		double cx = entity.getX();
		double cy = entity.getY() + entity.getBbHeight() * 0.6D;
		double cz = entity.getZ();

		level.sendParticles(ParticleTypes.SPLASH, cx, cy, cz, 36, 0.7D, 0.55D, 0.7D, 0.18D);
		level.sendParticles(ParticleTypes.FALLING_WATER, cx, cy + 0.35D, cz, 28, 0.65D, 0.45D, 0.65D, 0.08D);
		level.sendParticles(ParticleTypes.DRIPPING_WATER, cx, cy + 0.45D, cz, 16, 0.55D, 0.35D, 0.55D, 0.02D);

		for (int i = 0; i < 16; i++) {
			double angle = (Math.PI * 2.0D * i) / 16.0D;
			double rx = cx + Math.cos(angle) * 0.95D;
			double rz = cz + Math.sin(angle) * 0.95D;
			level.sendParticles(ParticleTypes.SPLASH, rx, cy, rz, 2, 0.08D, 0.18D, 0.08D, 0.06D);
		}
	}

	public static boolean hasRedSausage(Player player) {
		if (player.getMainHandItem().is(ModItems.RED_SAUSAGE)
			|| player.getOffhandItem().is(ModItems.RED_SAUSAGE)
			|| player.containerMenu.getCarried().is(ModItems.RED_SAUSAGE)) {
			return true;
		}
		Inventory inv = player.getInventory();
		int size = inv.getContainerSize();
		for (int i = 0; i < size; i++) {
			if (inv.getItem(i).is(ModItems.RED_SAUSAGE)) {
				return true;
			}
		}
		return false;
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
			Component.translatable("tooltip.mindcontroldog.red_sausage.use").withStyle(ChatFormatting.GOLD)
		);
		tooltipAdder.accept(
			Component.translatable("tooltip.mindcontroldog.red_sausage.hold").withStyle(ChatFormatting.RED)
		);
	}
}
