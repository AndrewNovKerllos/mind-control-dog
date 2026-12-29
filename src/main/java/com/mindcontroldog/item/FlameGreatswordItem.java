package com.mindcontroldog.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Flame Greatsword ("火焰大剑"):
 * - Dropped by Kill-Fool form Xiong Miao Miao ("杀傻逼形态熊喵喵").
 * - 14 attack damage (ToolMaterial.DIAMOND + 10.0F bonus + 1.0F player base).
 * - Built-in Fire Aspect (ignites hit enemies for 8 seconds) and blazing flame particle effects
 *   both while wielded and on hit.
 */
public class FlameGreatswordItem extends Item {
	public FlameGreatswordItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if ((slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) && entity.tickCount % 3 == 0) {
			Vec3 look = entity.getLookAngle();
			double side = slot == EquipmentSlot.MAINHAND ? 0.36D : -0.36D;
			Vec3 pos = entity.getEyePosition()
				.add(look.scale(0.85D))
				.add(-look.z * side, -0.25D, look.x * side);
			level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 2, 0.16D, 0.28D, 0.16D, 0.015D);
			level.sendParticles(ParticleTypes.SMALL_FLAME, pos.x, pos.y + 0.15D, pos.z, 2, 0.22D, 0.32D, 0.22D, 0.02D);
		}
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		target.igniteForSeconds(8.0F);
		if (target.level() instanceof ServerLevel serverLevel) {
			serverLevel.sendParticles(
				ParticleTypes.FLAME,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.55D,
				target.getZ(),
				24,
				0.45D,
				0.6D,
				0.45D,
				0.08D
			);
			serverLevel.sendParticles(
				ParticleTypes.LAVA,
				target.getX(),
				target.getY() + target.getBbHeight() * 0.5D,
				target.getZ(),
				6,
				0.3D,
				0.4D,
				0.3D,
				0.04D
			);
			serverLevel.playSound(
				null,
				target.getX(),
				target.getY(),
				target.getZ(),
				SoundEvents.FIRECHARGE_USE,
				SoundSource.PLAYERS,
				0.65F,
				1.1F
			);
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
			Component.translatable("tooltip.mindcontroldog.flame_greatsword.desc").withStyle(ChatFormatting.GOLD)
		);
	}
}
