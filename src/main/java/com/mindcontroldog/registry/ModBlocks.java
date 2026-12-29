package com.mindcontroldog.registry;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.block.AsusLaptopBlock;
import com.mindcontroldog.block.GaokaoPaperBlock;
import com.mindcontroldog.block.GaokaoPaperBlockEntity;
import com.mindcontroldog.block.Pc4060Block;
import com.mindcontroldog.block.PcMonitorBlock;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
	public static final Identifier ASUS_TIANXUAN_LAPTOP_ID = MindControlDogMod.id("asus_tianxuan_laptop");
	public static final ResourceKey<Block> ASUS_TIANXUAN_LAPTOP_KEY =
		ResourceKey.create(Registries.BLOCK, ASUS_TIANXUAN_LAPTOP_ID);

	public static final Identifier PC_4060_ID = MindControlDogMod.id("pc_4060");
	public static final ResourceKey<Block> PC_4060_KEY =
		ResourceKey.create(Registries.BLOCK, PC_4060_ID);

	public static final Identifier PC_MONITOR_ID = MindControlDogMod.id("pc_monitor");
	public static final ResourceKey<Block> PC_MONITOR_KEY =
		ResourceKey.create(Registries.BLOCK, PC_MONITOR_ID);

	public static final Identifier GAOKAO_PAPER_ID = MindControlDogMod.id("gaokao_paper");
	public static final ResourceKey<Block> GAOKAO_PAPER_KEY =
		ResourceKey.create(Registries.BLOCK, GAOKAO_PAPER_ID);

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

	public static final Block PC_4060 = Registry.register(
		BuiltInRegistries.BLOCK,
		PC_4060_ID,
		new Pc4060Block(
			BlockBehaviour.Properties.of()
				.setId(PC_4060_KEY)
				.strength(1.8F, 3.5F)
				.sound(BlockSoundSets.METAL)
				.noOcclusion()
				.lightLevel(Pc4060Block::getLightEmission)
		)
	);

	public static final Block PC_MONITOR = Registry.register(
		BuiltInRegistries.BLOCK,
		PC_MONITOR_ID,
		new PcMonitorBlock(
			BlockBehaviour.Properties.of()
				.setId(PC_MONITOR_KEY)
				.strength(1.2F, 2.5F)
				.sound(BlockSoundSets.METAL)
				.noOcclusion()
				.lightLevel(PcMonitorBlock::getLightEmission)
		)
	);

	public static final Block GAOKAO_PAPER = Registry.register(
		BuiltInRegistries.BLOCK,
		GAOKAO_PAPER_ID,
		new GaokaoPaperBlock(
			BlockBehaviour.Properties.of()
				.setId(GAOKAO_PAPER_KEY)
				.strength(0.2F, 0.5F)
				.sound(BlockSoundSets.WOOL)
				.noOcclusion()
				.noCollision()
		)
	);

	public static final BlockEntityType<GaokaoPaperBlockEntity> GAOKAO_PAPER_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		GAOKAO_PAPER_ID,
		FabricBlockEntityTypeBuilder.create(GaokaoPaperBlockEntity::new, GAOKAO_PAPER).build()
	);

	private ModBlocks() {
	}

	public static void initialize() {
		// Triggers static field registration.
	}
}
