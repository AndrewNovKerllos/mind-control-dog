package com.mindcontroldog.cloudspeaker.registry;

import com.mindcontroldog.cloudspeaker.CloudSpeakerPack;
import com.mindcontroldog.cloudspeaker.music.SpeakerState;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class SpeakerDataComponents {
	public static final DataComponentType<SpeakerState> SPEAKER_STATE = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		CloudSpeakerPack.id("speaker_state"),
		DataComponentType.<SpeakerState>builder()
			.persistent(SpeakerState.CODEC)
			.networkSynchronized(SpeakerState.STREAM_CODEC)
			.build()
	);

	private SpeakerDataComponents() {
	}

	public static void initialize() {
		// Triggers static registration
	}
}
