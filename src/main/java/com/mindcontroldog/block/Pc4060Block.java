package com.mindcontroldog.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 3D block: "4060低配台式主机" (Budget RTX 4060 mid-tower desktop PC).
 * Modeled after a real budget desktop chassis with front mesh intake, top I/O panel,
 * tempered-glass left side window showing motherboard + dual-fan RTX 4060 GPU, and power LED.
 */
public class Pc4060Block extends HorizontalDirectionalBlock {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private static final DustParticleOptions GPU_GREEN_LED = new DustParticleOptions(0x76FF4D, 0.45F);

	private static final VoxelShape SHAPE_NS = Block.box(3.5D, 0.0D, 1.5D, 12.5D, 13.5D, 14.5D);
	private static final VoxelShape SHAPE_EW = Block.box(1.5D, 0.0D, 3.5D, 14.5D, 13.5D, 12.5D);

	public Pc4060Block(Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(POWERED, true)
		);
	}

	public static int getLightEmission(BlockState state) {
		return state.getValue(POWERED) ? 4 : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, POWERED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(POWERED, true);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case EAST, WEST -> SHAPE_EW;
			default -> SHAPE_NS;
		};
	}

	@Override
	protected InteractionResult useWithoutItem(
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		BlockHitResult hitResult
	) {
		if (!level.isClientSide()) {
			boolean nextPowered = !state.getValue(POWERED);
			level.setBlock(pos, state.setValue(POWERED, nextPowered), Block.UPDATE_ALL);
			level.playSound(
				null,
				pos,
				nextPowered ? SoundEvents.LEVER_CLICK : SoundEvents.STONE_BUTTON_CLICK_OFF,
				SoundSource.BLOCKS,
				0.55F,
				nextPowered ? 1.35F : 0.85F
			);
			player.sendOverlayMessage(
				Component.translatable(
					nextPowered ? "message.mindcontroldog.pc_4060.on" : "message.mindcontroldog.pc_4060.off"
				).withStyle(nextPowered ? ChatFormatting.GREEN : ChatFormatting.GRAY)
			);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(POWERED) && random.nextInt(7) == 0) {
			double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.35D;
			double y = pos.getY() + 0.35D + random.nextDouble() * 0.35D;
			double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.35D;
			level.addParticle(GPU_GREEN_LED, x, y, z, 0.0D, 0.008D, 0.0D);
		}
	}
}
