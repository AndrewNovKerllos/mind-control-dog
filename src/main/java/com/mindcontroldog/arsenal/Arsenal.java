package com.mindcontroldog.arsenal;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.registry.ModItems;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Arsenal implements ModInitializer {
	public static final EntityType<BladeDog> DOG = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		MindControlDogMod.id("blade_dog"),
		FabricEntityType.Builder.createMob(
				BladeDog::new,
				MobCategory.CREATURE,
				mob -> mob.defaultAttributes(BladeDog::attributes)
					.spawnPlacement(
						SpawnPlacementTypes.ON_GROUND,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
						(type, level, reason, pos, random) -> Wolf.checkWolfSpawnRules(
							EntityTypes.WOLF,
							level,
							reason,
							pos,
							random
						)
					)
			)
			.sized(0.94F, 1.22F)
			.eyeHeight(0.92F)
			.clientTrackingRange(10)
			.build(ResourceKey.create(Registries.ENTITY_TYPE, MindControlDogMod.id("blade_dog")))
	);

	public static final Item EGG = Registry.register(
		BuiltInRegistries.ITEM,
		MindControlDogMod.id("blade_dog_spawn_egg"),
		new SpawnEggItem(
			props("blade_dog_spawn_egg")
				.spawns(DOG)
				.dispensed(DispenseBehaviorIds.SPAWN_EGG)
		)
	);

	public static final Item KNIFE = Registry.register(
		BuiltInRegistries.ITEM,
		MindControlDogMod.id("dog_knife"),
		new Item(
			props("dog_knife")
				.sword(ToolMaterial.IRON, 5.0F, -2.4F)
		)
	);

	public static final Item SHIELD = Registry.register(
		BuiltInRegistries.ITEM,
		MindControlDogMod.id("dog_shield"),
		new ShieldItem(
			props("dog_shield")
				.durability(336)
				.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
				.component(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
				.equippableUnswappable(EquipmentSlot.OFFHAND)
				.dispensed(DispenseBehaviorIds.EQUIPMENT)
				.delayedComponent(
					DataComponents.BLOCKS_ATTACKS,
					registries -> new BlocksAttacks(
						0.25F,
						1.0F,
						List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
						new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
						Optional.of(registries.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
						Optional.of(SoundEvents.SHIELD_BLOCK),
						Optional.of(SoundEvents.SHIELD_BREAK)
					)
				)
				.component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
		)
	);

	static Item.Properties props(String name) {
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, MindControlDogMod.id(name)));
	}

	@Override
	public void onInitialize() {
		BiomeModifications.create(MindControlDogMod.id("blade_dog_spawn"))
			.add(
				ModificationPhase.ADDITIONS,
				BiomeSelectors.spawnsOneOf(EntityTypes.WOLF),
				context -> {
					var spawnSettings = context.getMobSpawnSettings();
					for (Weighted<MobSpawnSettings.SpawnerData> entry : List.copyOf(spawnSettings.getMobs(MobCategory.CREATURE))) {
						if (entry.value().type() == EntityTypes.WOLF) {
							spawnSettings.addSpawn(DOG, entry.weight(), entry.value().count());
						}
					}
				}
			);

		CreativeModeTabEvents.modifyOutputEvent(ModItems.MIND_CONTROL_DOG_TAB_KEY).register(output -> {
			output.accept(EGG);
			output.accept(KNIFE);
			output.accept(SHIELD);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.accept(EGG));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			output.accept(KNIFE);
			output.accept(SHIELD);
		});
	}
}
