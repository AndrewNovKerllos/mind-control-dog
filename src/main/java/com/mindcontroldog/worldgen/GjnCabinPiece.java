package com.mindcontroldog.worldgen;

import com.mindcontroldog.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.ScatteredFeaturePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Worldgen structure piece for "郭嘉宁的小屋" (naturally spawning in Plains biomes).
 */
public class GjnCabinPiece extends ScatteredFeaturePiece {
	private boolean spawnedGjn;

	public GjnCabinPiece(RandomSource random, int x, int z) {
		super(
			ModStructures.GJN_CABIN_PIECE,
			x,
			64,
			z,
			GjnCabinBuilder.WIDTH,
			GjnCabinBuilder.HEIGHT,
			GjnCabinBuilder.DEPTH,
			getRandomHorizontalDirection(random)
		);
	}

	public GjnCabinPiece(CompoundTag tag) {
		super(ModStructures.GJN_CABIN_PIECE, tag);
		this.spawnedGjn = tag.getBooleanOr("SpawnedGjn", false);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		super.addAdditionalSaveData(context, tag);
		tag.putBoolean("SpawnedGjn", this.spawnedGjn);
	}

	@Override
	public void postProcess(
		WorldGenLevel level,
		StructureManager structureManager,
		ChunkGenerator generator,
		RandomSource random,
		BoundingBox chunkBox,
		ChunkPos chunkPos,
		BlockPos pos
	) {
		if (!this.updateAverageGroundHeight(level, chunkBox, -1)) {
			return;
		}
		Direction orientation = this.getOrientation();
		Rotation rotation = GjnCabinBuilder.rotationForEntrance(orientation != null ? orientation : Direction.SOUTH);
		BlockPos origin = new BlockPos(
			this.boundingBox.minX(),
			this.boundingBox.minY(),
			this.boundingBox.minZ()
		);
		boolean didSpawn = GjnCabinBuilder.placeCabin(
			level,
			origin,
			rotation,
			random,
			chunkBox,
			!this.spawnedGjn,
			EntitySpawnReason.STRUCTURE
		);
		if (didSpawn) {
			this.spawnedGjn = true;
		}
	}
}
