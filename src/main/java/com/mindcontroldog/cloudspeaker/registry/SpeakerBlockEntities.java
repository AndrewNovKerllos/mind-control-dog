package com.mindcontroldog.cloudspeaker.registry;

import com.mindcontroldog.cloudspeaker.CloudSpeakerPack;
import com.mindcontroldog.cloudspeaker.block.CloudSpeakerBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SpeakerBlockEntities {
	public static final BlockEntityType<CloudSpeakerBlockEntity> CLOUD_SPEAKER = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		CloudSpeakerPack.id("cloud_speaker"),
		FabricBlockEntityTypeBuilder.create(CloudSpeakerBlockEntity::new, SpeakerBlocks.CLOUD_SPEAKER).build()
	);

	private SpeakerBlockEntities() {
	}

	public static void initialize() {
		// Triggers static registration
	}
}
