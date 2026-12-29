package com.mindcontroldog.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 3D block: "显示器" (Desktop PC Monitor).
 * Supports four display states:
 * - OFF:          Standby/off matte black display.
 * - DESKTOP:      Standard study/desktop screen.
 * - YELLOW:       Playing the bright yellow screen ("黄色画面") used by Guo Jianing at night.
 * - BLACK_SCREEN: Mind-controlled black screen ("黑屏") triggered by Tan Zhan.
 */
public class PcMonitorBlock extends HorizontalDirectionalBlock {
	public static final EnumProperty<ScreenMode> SCREEN_MODE =
		EnumProperty.create("screen_mode", ScreenMode.class);

	private static final DustParticleOptions YELLOW_GLOW = new DustParticleOptions(0xFFE824, 0.55F);
	private static final DustParticleOptions HACKED_RED = new DustParticleOptions(0xFF2828, 0.55F);

	private static final VoxelShape SHAPE_NORTH = Shapes.or(
		Block.box(4.5D, 0.0D, 6.0D, 11.5D, 1.0D, 11.0D),
		Block.box(7.0D, 1.0D, 8.2D, 9.0D, 7.5D, 9.8D),
		Block.box(0.5D, 3.5D, 6.8D, 15.5D, 13.0D, 8.6D)
	);
	private static final VoxelShape SHAPE_SOUTH = Shapes.or(
		Block.box(4.5D, 0.0D, 5.0D, 11.5D, 1.0D, 10.0D),
		Block.box(7.0D, 1.0D, 6.2D, 9.0D, 7.5D, 7.8D),
		Block.box(0.5D, 3.5D, 7.4D, 15.5D, 13.0D, 9.2D)
	);
	private static final VoxelShape SHAPE_WEST = Shapes.or(
		Block.box(6.0D, 0.0D, 4.5D, 11.0D, 1.0D, 11.5D),
		Block.box(8.2D, 1.0D, 7.0D, 9.8D, 7.5D, 9.0D),
		Block.box(6.8D, 3.5D, 0.5D, 8.6D, 13.0D, 15.5D)
	);
	private static final VoxelShape SHAPE_EAST = Shapes.or(
		Block.box(5.0D, 0.0D, 4.5D, 10.0D, 1.0D, 11.5D),
		Block.box(6.2D, 1.0D, 7.0D, 7.8D, 7.5D, 9.0D),
		Block.box(7.4D, 3.5D, 0.5D, 9.2D, 13.0D, 15.5D)
	);

	public PcMonitorBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(SCREEN_MODE, ScreenMode.DESKTOP)
		);
	}

	public static int getLightEmission(BlockState state) {
		return switch (state.getValue(SCREEN_MODE)) {
			case OFF -> 0;
			case DESKTOP -> 6;
			case YELLOW -> 12;
			case BLACK_SCREEN -> 2;
		};
	}

	public static void setScreenMode(Level level, BlockPos pos, ScreenMode mode) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof PcMonitorBlock && state.getValue(SCREEN_MODE) != mode) {
			level.setBlock(pos, state.setValue(SCREEN_MODE, mode), Block.UPDATE_ALL);
		}
	}

	public static boolean isShowingYellowScreen(BlockState state) {
		return state.getBlock() instanceof PcMonitorBlock
			&& state.getValue(SCREEN_MODE) == ScreenMode.YELLOW;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, SCREEN_MODE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState()
			.setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(SCREEN_MODE, ScreenMode.DESKTOP);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case SOUTH -> SHAPE_SOUTH;
			case WEST -> SHAPE_WEST;
			case EAST -> SHAPE_EAST;
			default -> SHAPE_NORTH;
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
			ScreenMode current = state.getValue(SCREEN_MODE);
			ScreenMode next = player.isShiftKeyDown() ? ScreenMode.OFF : current.nextForPlayer();
			level.setBlock(pos, state.setValue(SCREEN_MODE, next), Block.UPDATE_ALL);
			switch (next) {
				case OFF -> {
					level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.5F, 0.9F);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.pc_monitor.off").withStyle(ChatFormatting.GRAY)
					);
				}
				case DESKTOP -> {
					level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5F, 1.3F);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.pc_monitor.desktop").withStyle(ChatFormatting.AQUA)
					);
				}
				case YELLOW -> {
					level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.25F);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.pc_monitor.yellow").withStyle(ChatFormatting.YELLOW)
					);
				}
				case BLACK_SCREEN -> {
					level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.5F, 0.7F);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.pc_monitor.black_screen").withStyle(ChatFormatting.RED)
					);
				}
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		ScreenMode mode = state.getValue(SCREEN_MODE);
		if (mode == ScreenMode.YELLOW && random.nextInt(4) == 0) {
			double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D;
			double y = pos.getY() + 0.48D + random.nextDouble() * 0.25D;
			double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D;
			level.addParticle(YELLOW_GLOW, x, y, z, 0.0D, 0.015D, 0.0D);
		} else if (mode == ScreenMode.BLACK_SCREEN && random.nextInt(5) == 0) {
			double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.45D;
			double y = pos.getY() + 0.52D + random.nextDouble() * 0.2D;
			double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.45D;
			level.addParticle(HACKED_RED, x, y, z, 0.0D, 0.018D, 0.0D);
			if (random.nextInt(3) == 0) {
				level.addParticle(ParticleTypes.SMOKE, x, y + 0.1D, z, 0.0D, 0.02D, 0.0D);
			}
		}
	}

	public enum ScreenMode implements StringRepresentable {
		OFF("off"),
		DESKTOP("desktop"),
		YELLOW("yellow"),
		BLACK_SCREEN("black_screen");

		private final String serializedName;

		ScreenMode(String serializedName) {
			this.serializedName = serializedName;
		}

		@Override
		public String getSerializedName() {
			return this.serializedName;
		}

		public ScreenMode nextForPlayer() {
			return switch (this) {
				case OFF, BLACK_SCREEN -> DESKTOP;
				case DESKTOP -> YELLOW;
				case YELLOW -> OFF;
			};
		}
	}
}
