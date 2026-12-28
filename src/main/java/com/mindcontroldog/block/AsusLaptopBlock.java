package com.mindcontroldog.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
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
 * Functional 3D block: "华硕天选壁垒7pro" (ASUS Tianxuan 7 white gaming laptop).
 *
 * Interactive states:
 * - CLOSED:  Folded white laptop lid showing the ASUS Tianxuan mecha logo.
 * - DESKTOP: Opened laptop showing the cyan-white Tianxuan desktop & RGB keyboard.
 * - YELLOW:  Opened laptop actively browsing the bright yellow screen ("浏览黄色的画面"),
 *            which can be detected and mind-control detonated by Tan Zhan within 14 blocks!
 */
public class AsusLaptopBlock extends HorizontalDirectionalBlock {
	public static final EnumProperty<ScreenMode> SCREEN_MODE =
		EnumProperty.create("screen_mode", ScreenMode.class);

	private static final DustParticleOptions YELLOW_SCREEN_GLOW = new DustParticleOptions(0xFFE824, 0.55F);

	// Precise directional hitboxes matching the 3D laptop geometry (base + tilted open display).
	private static final VoxelShape CLOSED_NORTH = Block.box(1.0D, 0.0D, 1.5D, 15.0D, 2.3D, 13.4D);
	private static final VoxelShape CLOSED_SOUTH = Block.box(1.0D, 0.0D, 2.6D, 15.0D, 2.3D, 14.5D);
	private static final VoxelShape CLOSED_WEST  = Block.box(1.5D, 0.0D, 1.0D, 13.4D, 2.3D, 15.0D);
	private static final VoxelShape CLOSED_EAST  = Block.box(2.6D, 0.0D, 1.0D, 14.5D, 2.3D, 15.0D);

	private static final VoxelShape OPEN_NORTH = Shapes.or(
		Block.box(1.0D, 0.0D, 1.5D, 15.0D, 1.8D, 13.4D),
		Block.box(1.0D, 1.8D, 11.4D, 15.0D, 10.6D, 15.7D)
	);
	private static final VoxelShape OPEN_SOUTH = Shapes.or(
		Block.box(1.0D, 0.0D, 2.6D, 15.0D, 1.8D, 14.5D),
		Block.box(1.0D, 1.8D, 0.3D, 15.0D, 10.6D, 4.6D)
	);
	private static final VoxelShape OPEN_WEST = Shapes.or(
		Block.box(1.5D, 0.0D, 1.0D, 13.4D, 1.8D, 15.0D),
		Block.box(11.4D, 1.8D, 1.0D, 15.7D, 10.6D, 15.0D)
	);
	private static final VoxelShape OPEN_EAST = Shapes.or(
		Block.box(2.6D, 0.0D, 1.0D, 14.5D, 1.8D, 15.0D),
		Block.box(0.3D, 1.8D, 1.0D, 4.6D, 10.6D, 15.0D)
	);

	public AsusLaptopBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(
			this.stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(SCREEN_MODE, ScreenMode.CLOSED)
		);
	}

	public static int getLightEmission(BlockState state) {
		return switch (state.getValue(SCREEN_MODE)) {
			case CLOSED -> 0;
			case DESKTOP -> 6;
			case YELLOW -> 12;
		};
	}

	public static boolean isBrowsingYellowScreen(BlockState state) {
		return state.getBlock() instanceof AsusLaptopBlock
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
			.setValue(SCREEN_MODE, ScreenMode.CLOSED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		boolean open = state.getValue(SCREEN_MODE) != ScreenMode.CLOSED;
		return switch (state.getValue(FACING)) {
			case SOUTH -> open ? OPEN_SOUTH : CLOSED_SOUTH;
			case WEST -> open ? OPEN_WEST : CLOSED_WEST;
			case EAST -> open ? OPEN_EAST : CLOSED_EAST;
			default -> open ? OPEN_NORTH : CLOSED_NORTH;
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
			ScreenMode next;
			if (player.isShiftKeyDown()) {
				next = current == ScreenMode.CLOSED ? ScreenMode.YELLOW : ScreenMode.CLOSED;
			} else {
				next = current.next();
			}

			level.setBlock(pos, state.setValue(SCREEN_MODE, next), Block.UPDATE_ALL);

			switch (next) {
				case CLOSED -> {
					level.playSound(
						null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.55F, 1.45F
					);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.laptop.closed")
							.withStyle(ChatFormatting.GRAY)
					);
				}
				case DESKTOP -> {
					level.playSound(
						null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.55F, 1.35F
					);
					level.playSound(
						null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.35F, 1.55F
					);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.laptop.desktop")
							.withStyle(ChatFormatting.AQUA)
					);
				}
				case YELLOW -> {
					level.playSound(
						null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.75F, 1.25F
					);
					player.sendOverlayMessage(
						Component.translatable("message.mindcontroldog.laptop.yellow")
							.withStyle(ChatFormatting.YELLOW)
					);
				}
			}
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(SCREEN_MODE) == ScreenMode.YELLOW && random.nextInt(4) == 0) {
			double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.45D;
			double y = pos.getY() + 0.42D + random.nextDouble() * 0.25D;
			double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.45D;
			level.addParticle(YELLOW_SCREEN_GLOW, x, y, z, 0.0D, 0.015D, 0.0D);
		}
	}

	public enum ScreenMode implements StringRepresentable {
		CLOSED("closed"),
		DESKTOP("desktop"),
		YELLOW("yellow");

		private final String serializedName;

		ScreenMode(String serializedName) {
			this.serializedName = serializedName;
		}

		@Override
		public String getSerializedName() {
			return this.serializedName;
		}

		public ScreenMode next() {
			return switch (this) {
				case CLOSED -> DESKTOP;
				case DESKTOP -> YELLOW;
				case YELLOW -> CLOSED;
			};
		}
	}
}
