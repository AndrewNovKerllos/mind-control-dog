package com.mindcontroldog.worldgen;

import com.mindcontroldog.registry.ModStructures;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

/**
 * Natural surface structure: "郭嘉宁的小屋" (spawns in Plains biomes).
 */
public class GjnCabinStructure extends Structure {
	public static final MapCodec<GjnCabinStructure> CODEC = simpleCodec(GjnCabinStructure::new);

	public GjnCabinStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		return onTopOfChunkCenter(
			context,
			Heightmap.Types.WORLD_SURFACE_WG,
			builder -> generatePieces(builder, context)
		);
	}

	private static void generatePieces(StructurePiecesBuilder builder, GenerationContext context) {
		builder.addPiece(new GjnCabinPiece(
			context.random(),
			context.chunkPos().getMinBlockX(),
			context.chunkPos().getMinBlockZ()
		));
	}

	@Override
	public StructureType<?> type() {
		return ModStructures.GJN_CABIN;
	}
}
