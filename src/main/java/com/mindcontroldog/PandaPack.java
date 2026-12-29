package com.mindcontroldog;

import com.mindcontroldog.entity.XiongMiaoMiao;
import com.mindcontroldog.item.FlameGreatswordItem;
import com.mindcontroldog.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

public final class PandaPack implements ModInitializer {
	public static final EntityType<XiongMiaoMiao> CAT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		MindControlDogMod.id("xiong_miao_miao"),
		FabricEntityType.Builder.createMob(
				XiongMiaoMiao::new,
				MobCategory.CREATURE,
				mob -> mob
					.defaultAttributes(XiongMiaoMiao::attributes)
					.spawnPlacement(
						SpawnPlacementTypes.ON_GROUND,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
						XiongMiaoMiao::spawnHere
					)
			)
			.sized(0.84F, 1.25F)
			.eyeHeight(0.93F)
			.clientTrackingRange(9)
			.build(ResourceKey.create(Registries.ENTITY_TYPE, MindControlDogMod.id("xiong_miao_miao")))
	);

	public static final Item TREAT = Registry.register(
		BuiltInRegistries.ITEM,
		MindControlDogMod.id("shi_ba_ma"),
		new Item(
			new Item.Properties()
				.setId(ResourceKey.create(Registries.ITEM, MindControlDogMod.id("shi_ba_ma")))
				.rarity(Rarity.UNCOMMON)
		)
	);

	public static final Item FLAME_GREATSWORD = Registry.register(
		BuiltInRegistries.ITEM,
		MindControlDogMod.id("flame_greatsword"),
		new FlameGreatswordItem(
			new Item.Properties()
				.setId(ResourceKey.create(Registries.ITEM, MindControlDogMod.id("flame_greatsword")))
				// 1.0 base + 3.0 (DIAMOND) + 10.0 = 14.0 exact attack damage
				.sword(ToolMaterial.DIAMOND, 10.0F, -2.4F)
				.rarity(Rarity.EPIC)
		)
	);

	public static final Item EGG = Registry.register(
		BuiltInRegistries.ITEM,
		MindControlDogMod.id("xiong_miao_miao_spawn_egg"),
		new SpawnEggItem(
			new Item.Properties()
				.setId(ResourceKey.create(Registries.ITEM, MindControlDogMod.id("xiong_miao_miao_spawn_egg")))
				.spawns(CAT)
				.dispensed(DispenseBehaviorIds.SPAWN_EGG)
		)
	);

	@Override
	public void onInitialize() {
		BiomeModifications.addSpawn(
			BiomeSelectors.includeByKey(Biomes.BAMBOO_JUNGLE),
			MobCategory.CREATURE,
			CAT,
			80,
			1,
			3
		);

		CreativeModeTabEvents.modifyOutputEvent(ModItems.MIND_CONTROL_DOG_TAB_KEY).register(output -> {
			output.accept(TREAT);
			output.accept(FLAME_GREATSWORD);
			output.accept(EGG);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> output.accept(FLAME_GREATSWORD));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(EGG));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> output.accept(TREAT));

		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (EntityTypes.HORSE.getDefaultLootTable().filter(key::equals).isPresent()) {
				tableBuilder.withPool(
					LootPool.lootPool()
						.when(LootItemRandomChanceCondition.randomChance(0.25F))
						.add(LootItem.lootTableItem(TREAT))
				);
			}
		});
	}
}
