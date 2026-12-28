package com.mindcontroldog.registry;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.block.AsusLaptopBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
	public static final Identifier ASUS_TIANXUAN_LAPTOP_ID = MindControlDogMod.id("asus_tianxuan_laptop");
	public static final ResourceKey<Block> ASUS_TIANXUAN_LAPTOP_KEY =
		ResourceKey.create(Registries.BLOCK, ASUS_TIANXUAN_LAPTOP_ID);

	public static final Block ASUS_TIANXUAN_LAPTOP = Registry.register(
		BuiltInRegistries.BLOCK,
		ASUS_TIANXUAN_LAPTOP_ID,
		new AsusLaptopBlock(
			BlockBehaviour.Properties.of()
				.setId(ASUS_TIANXUAN_LAPTOP_KEY)
				.strength(1.5F, 3.0F)
				.sound(BlockSoundSets.METAL)
				.noOcclusion()
				.lightLevel(AsusLaptopBlock::getLightEmission)
		)
	);

	private ModBlocks() {
	}

	public static void initialize() {
		// Triggers static field registration.
	}
}
