package com.mindcontroldog.item;

import com.mindcontroldog.worldgen.GjnCabinBuilder;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;

/**
 * Quick-placement structure item: "郭嘉宁小屋".
 * Right-clicking on the ground instantly builds Guo Jianing's complete shabby cabin facing the player,
 * furnished with bed, desk, exam paper, 4060 desktop PC, monitor, and Guo Jianing inside.
 */
public class GjnCabinItem extends Item {
	public GjnCabinItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();
		if (level instanceof ServerLevel serverLevel) {
			// Door faces back toward the player who placed it!
			Direction entranceFacing = context.getHorizontalDirection().getOpposite();
			Rotation rotation = GjnCabinBuilder.rotationForEntrance(entranceFacing);

			// Place the front-center doorstep 1 block ahead of the clicked surface (away from the player)
			// so the player isn't trapped inside the wall.
			BlockPos clicked = context.getClickedPos();
			Direction forward = context.getHorizontalDirection();
			BlockPos centerFloor = clicked.relative(forward, 4);
			BlockPos origin = centerFloor.offset(-(GjnCabinBuilder.WIDTH / 2), 0, -(GjnCabinBuilder.DEPTH / 2));

			GjnCabinBuilder.placeCabin(
				serverLevel,
				origin,
				rotation,
				serverLevel.getRandom(),
				null,
				true,
				EntitySpawnReason.SPAWN_ITEM_USE
			);

			serverLevel.playSound(
				null,
				centerFloor,
				SoundEvents.ARMOR_STAND_PLACE,
				SoundSource.BLOCKS,
				1.2F,
				0.9F
			);
			serverLevel.sendParticles(
				ParticleTypes.CLOUD,
				centerFloor.getX() + 0.5D,
				centerFloor.getY() + 2.0D,
				centerFloor.getZ() + 0.5D,
				24,
				2.5D,
				1.2D,
				2.5D,
				0.03D
			);

			if (player != null) {
				if (!player.getAbilities().instabuild) {
					context.getItemInHand().shrink(1);
				}
				player.sendOverlayMessage(
					Component.translatable("message.mindcontroldog.gjn_cabin.placed")
						.withStyle(ChatFormatting.YELLOW)
				);
			}
		}
		return InteractionResult.SUCCESS;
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
			Component.translatable("tooltip.mindcontroldog.gjn_cabin.use")
				.withStyle(ChatFormatting.GRAY)
		);
	}
}
