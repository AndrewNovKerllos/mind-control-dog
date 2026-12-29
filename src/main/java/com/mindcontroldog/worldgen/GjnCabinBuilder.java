package com.mindcontroldog.worldgen;

import com.mindcontroldog.block.GaokaoPaperBlock;
import com.mindcontroldog.block.GaokaoPaperBlockEntity;
import com.mindcontroldog.block.Pc4060Block;
import com.mindcontroldog.block.PcMonitorBlock;
import com.mindcontroldog.entity.GuoJianingEntity;
import com.mindcontroldog.registry.ModBlocks;
import com.mindcontroldog.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Shared procedural builder for "郭嘉宁的小屋" (Guo Jianing's shabby, cramped cram-school cabin).
 * Used identically by both natural Plains worldgen ({@link GjnCabinPiece}) and the quick-place
 * item ("郭嘉宁小屋", {@link com.mindcontroldog.item.GjnCabinItem}).
 *
 * Footprint: 7 (width) x 5 (height) x 7 (depth), local coords x,z in [0..6], y in [0..4].
 * Base orientation (Rotation.NONE): front door at (3, 1..2, 6) facing SOUTH, desk at z=1 facing SOUTH.
 */
public final class GjnCabinBuilder {
	public static final int WIDTH = 7;
	public static final int HEIGHT = 5;
	public static final int DEPTH = 7;

	private GjnCabinBuilder() {
	}

	public static Rotation rotationForEntrance(Direction entranceFacing) {
		return switch (entranceFacing) {
			case WEST -> Rotation.CLOCKWISE_90;
			case NORTH -> Rotation.CLOCKWISE_180;
			case EAST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE; // SOUTH
		};
	}

	public static BlockPos toWorldPos(BlockPos origin, Rotation rotation, int lx, int ly, int lz) {
		int rx;
		int rz;
		switch (rotation) {
			case CLOCKWISE_90 -> {
				rx = (DEPTH - 1) - lz;
				rz = lx;
			}
			case CLOCKWISE_180 -> {
				rx = (WIDTH - 1) - lx;
				rz = (DEPTH - 1) - lz;
			}
			case COUNTERCLOCKWISE_90 -> {
				rx = lz;
				rz = (WIDTH - 1) - lx;
			}
			default -> {
				rx = lx;
				rz = lz;
			}
		}
		return origin.offset(rx, ly, rz);
	}

	private static void setBlock(
		ServerLevelAccessor level,
		BlockPos origin,
		Rotation rotation,
		@Nullable BoundingBox clipBox,
		int lx,
		int ly,
		int lz,
		BlockState state
	) {
		BlockPos pos = toWorldPos(origin, rotation, lx, ly, lz);
		if (clipBox != null && !clipBox.isInside(pos)) {
			return;
		}
		BlockState rotated = state.rotate(rotation);
		level.setBlock(pos, rotated, Block.UPDATE_CLIENTS);
	}

	private static void fillColumnDown(
		ServerLevelAccessor level,
		BlockPos origin,
		Rotation rotation,
		@Nullable BoundingBox clipBox,
		int lx,
		int lz,
		RandomSource random
	) {
		BlockPos base = toWorldPos(origin, rotation, lx, -1, lz);
		if (clipBox != null && !clipBox.isInside(new BlockPos(base.getX(), origin.getY(), base.getZ()))) {
			return;
		}
		int minY = Math.max(level.getMinY(), origin.getY() - 12);
		for (int y = base.getY(); y >= minY; y--) {
			BlockPos p = new BlockPos(base.getX(), y, base.getZ());
			BlockState existing = level.getBlockState(p);
			if (existing.isSolidRender()) {
				break;
			}
			BlockState fill = random.nextInt(4) == 0
				? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
				: Blocks.COBBLESTONE.defaultBlockState();
			level.setBlock(p, fill, Block.UPDATE_CLIENTS);
		}
	}

	private static BlockState shabbyWall(int lx, int ly, int lz) {
		int hash = Math.abs(lx * 31 + ly * 17 + lz * 13);
		if (ly == 1) {
			return switch (hash % 5) {
				case 0 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
				case 1, 2 -> Blocks.COBBLESTONE.defaultBlockState();
				case 3 -> Blocks.SPRUCE_PLANKS.defaultBlockState();
				default -> Blocks.OAK_PLANKS.defaultBlockState();
			};
		}
		return switch (hash % 6) {
			case 0 -> Blocks.SPRUCE_PLANKS.defaultBlockState();
			case 1 -> Blocks.COBBLESTONE.defaultBlockState();
			case 2 -> Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
			default -> Blocks.OAK_PLANKS.defaultBlockState();
		};
	}

	private static BlockState shabbyFloor(int lx, int lz) {
		int hash = Math.abs(lx * 29 + lz * 19);
		return switch (hash % 5) {
			case 0 -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
			case 1 -> Blocks.COBBLESTONE.defaultBlockState();
			case 2 -> Blocks.SPRUCE_PLANKS.defaultBlockState();
			default -> Blocks.OAK_PLANKS.defaultBlockState();
		};
	}

	/**
	 * Places the cabin structure blocks. Returns {@code true} if Guo Jianing was spawned during this call.
	 */
	public static boolean placeCabin(
		ServerLevelAccessor level,
		BlockPos origin,
		Rotation rotation,
		RandomSource random,
		@Nullable BoundingBox clipBox,
		boolean shouldSpawnGjn,
		EntitySpawnReason spawnReason
	) {
		// 1. Floor (y = 0) + foundation columns downward + clear interior air (y = 1..4)
		for (int lx = 0; lx < WIDTH; lx++) {
			for (int lz = 0; lz < DEPTH; lz++) {
				setBlock(level, origin, rotation, clipBox, lx, 0, lz, shabbyFloor(lx, lz));
				fillColumnDown(level, origin, rotation, clipBox, lx, lz, random);
				for (int ly = 1; ly < HEIGHT; ly++) {
					setBlock(level, origin, rotation, clipBox, lx, ly, lz, Blocks.AIR.defaultBlockState());
				}
			}
		}

		// 2. Shabby perimeter walls (y = 1..3) with weathered stripped oak corner pillars
		for (int lx = 0; lx < WIDTH; lx++) {
			for (int lz = 0; lz < DEPTH; lz++) {
				boolean onXEdge = (lx == 0 || lx == WIDTH - 1);
				boolean onZEdge = (lz == 0 || lz == DEPTH - 1);
				if (!onXEdge && !onZEdge) {
					continue;
				}
				boolean isCorner = onXEdge && onZEdge;
				for (int ly = 1; ly <= 3; ly++) {
					// Leave doorway at (3, 1..2, 6)
					if (lx == 3 && lz == DEPTH - 1 && (ly == 1 || ly == 2)) {
						continue;
					}
					// Small depressing windows on west and east walls at y = 2, z = 3
					if (ly == 2 && lz == 3 && lx == 0) {
						setBlock(level, origin, rotation, clipBox, lx, ly, lz, Blocks.GLASS_PANE.defaultBlockState());
						continue;
					}
					if (ly == 2 && lz == 3 && lx == WIDTH - 1) {
						setBlock(level, origin, rotation, clipBox, lx, ly, lz, Blocks.IRON_BARS.defaultBlockState());
						continue;
					}
					BlockState wallBlock = isCorner
						? Blocks.STRIPPED_OAK_LOG.defaultBlockState()
						: shabbyWall(lx, ly, lz);
					setBlock(level, origin, rotation, clipBox, lx, ly, lz, wallBlock);
				}
			}
		}

		// 3. Uneven, dreary low roof (y = 4)
		for (int lx = 0; lx < WIDTH; lx++) {
			for (int lz = 0; lz < DEPTH; lz++) {
				boolean border = (lx == 0 || lx == WIDTH - 1 || lz == 0 || lz == DEPTH - 1);
				BlockState roofBlock;
				if (border) {
					roofBlock = ((lx + lz) % 3 == 0)
						? Blocks.COBBLESTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)
						: Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
				} else if (lx == 2 && lz == 4) {
					// Shabby patched mossy spot in ceiling
					roofBlock = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
				} else if ((lx + lz) % 2 == 0) {
					roofBlock = Blocks.SPRUCE_PLANKS.defaultBlockState();
				} else {
					roofBlock = Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
				}
				setBlock(level, origin, rotation, clipBox, lx, 4, lz, roofBlock);
			}
		}

		// 4. Crooked weathered oak entrance door at (3, 1..2, 6)
		BlockState doorBase = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		setBlock(level, origin, rotation, clipBox, 3, 1, 6, doorBase.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		setBlock(level, origin, rotation, clipBox, 3, 2, 6, doorBase.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

		// 5. Shabby gray bed in southwest corner: FOOT at (1, 1, 4), HEAD at (1, 1, 5)
		BlockState bedBase = Blocks.BED.gray().defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
		setBlock(level, origin, rotation, clipBox, 1, 1, 4, bedBase.setValue(BedBlock.PART, BedPart.FOOT));
		setBlock(level, origin, rotation, clipBox, 1, 1, 5, bedBase.setValue(BedBlock.PART, BedPart.HEAD));

		// 6. Study desk along north wall: (2, 1, 1), (3, 1, 1), (4, 1, 1) — upside-down oak stairs (flat solid tabletop!)
		BlockState deskBlock = Blocks.OAK_STAIRS.defaultBlockState()
			.setValue(StairBlock.FACING, Direction.NORTH)
			.setValue(StairBlock.HALF, Half.TOP);
		setBlock(level, origin, rotation, clipBox, 2, 1, 1, deskBlock);
		setBlock(level, origin, rotation, clipBox, 3, 1, 1, deskBlock);
		setBlock(level, origin, rotation, clipBox, 4, 1, 1, deskBlock);

		// 7. Desk items (y = 2, z = 1): Gaokao exam paper, PC monitor, and 4060 desktop PC!
		setBlock(
			level, origin, rotation, clipBox, 2, 2, 1,
			ModBlocks.GAOKAO_PAPER.defaultBlockState().setValue(GaokaoPaperBlock.FACING, Direction.SOUTH)
		);
		setBlock(
			level, origin, rotation, clipBox, 3, 2, 1,
			ModBlocks.PC_MONITOR.defaultBlockState()
				.setValue(PcMonitorBlock.FACING, Direction.SOUTH)
				.setValue(PcMonitorBlock.SCREEN_MODE, PcMonitorBlock.ScreenMode.DESKTOP)
		);
		setBlock(
			level, origin, rotation, clipBox, 4, 2, 1,
			ModBlocks.PC_4060.defaultBlockState()
				.setValue(Pc4060Block.FACING, Direction.SOUTH)
				.setValue(Pc4060Block.POWERED, true)
		);

		// 8. Chair in front of desk at (3, 1, 2) facing the desk
		setBlock(
			level, origin, rotation, clipBox, 3, 1, 2,
			Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(StairBlock.FACING, Direction.SOUTH)
				.setValue(StairBlock.HALF, Half.BOTTOM)
		);

		// 9. Depressing student clutter: barrel, bookshelf, potted dead bush, crafting table, cobwebs, lonely torch
		setBlock(
			level, origin, rotation, clipBox, 1, 1, 1,
			Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.SOUTH)
		);
		setBlock(level, origin, rotation, clipBox, 5, 1, 1, Blocks.BOOKSHELF.defaultBlockState());
		setBlock(level, origin, rotation, clipBox, 5, 2, 1, Blocks.POTTED_DEAD_BUSH.defaultBlockState());
		setBlock(level, origin, rotation, clipBox, 5, 1, 5, Blocks.CRAFTING_TABLE.defaultBlockState());
		setBlock(level, origin, rotation, clipBox, 1, 3, 5, Blocks.COBWEB.defaultBlockState());
		setBlock(level, origin, rotation, clipBox, 5, 3, 5, Blocks.COBWEB.defaultBlockState());
		setBlock(
			level, origin, rotation, clipBox, 1, 3, 3,
			Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST)
		);

		// 10. Spawn Guo Jianing inside the room and bind his desk station & exam paper
		if (shouldSpawnGjn) {
			BlockPos spawnPos = toWorldPos(origin, rotation, 3, 1, 3);
			if (clipBox == null || clipBox.isInside(spawnPos)) {
				BlockPos chairWorldPos = toWorldPos(origin, rotation, 3, 1, 2);
				BlockPos deskWorldPos = toWorldPos(origin, rotation, 3, 1, 1);
				BlockPos paperWorldPos = toWorldPos(origin, rotation, 2, 2, 1);
				BlockPos monitorWorldPos = toWorldPos(origin, rotation, 3, 2, 1);
				BlockPos pcWorldPos = toWorldPos(origin, rotation, 4, 2, 1);

				GuoJianingEntity gjn = ModEntities.GUO_JIANING.create(level.getLevel(), spawnReason);
				if (gjn != null) {
					gjn.setPersistenceRequired();
					gjn.snapTo(
						spawnPos.getX() + 0.5D,
						spawnPos.getY(),
						spawnPos.getZ() + 0.5D,
						0.0F,
						0.0F
					);
					gjn.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), spawnReason, null);
					gjn.bindCabinStation(chairWorldPos, deskWorldPos, monitorWorldPos, pcWorldPos, paperWorldPos);
					level.addFreshEntityWithPassengers(gjn);

					if ((clipBox == null || clipBox.isInside(paperWorldPos))
						&& level.getBlockEntity(paperWorldPos) instanceof GaokaoPaperBlockEntity paperBe) {
						paperBe.setOwnerGjnUuid(gjn.getUUID());
					}
					return true;
				}
			}
		}

		return false;
	}
}
