package com.mindcontroldog.registry;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.worldgen.GjnCabinPiece;
import com.mindcontroldog.worldgen.GjnCabinStructure;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class ModStructures {
	public static final StructurePieceType GJN_CABIN_PIECE = Registry.register(
		BuiltInRegistries.STRUCTURE_PIECE,
		MindControlDogMod.id("gjn_cabin_piece"),
		(StructurePieceType.ContextlessType) GjnCabinPiece::new
	);

	public static final StructureType<GjnCabinStructure> GJN_CABIN = Registry.register(
		BuiltInRegistries.STRUCTURE_TYPE,
		MindControlDogMod.id("gjn_cabin"),
		() -> GjnCabinStructure.CODEC
	);

	private ModStructures() {
	}

	public static void initialize() {
		// Triggers static registration.
	}
}
