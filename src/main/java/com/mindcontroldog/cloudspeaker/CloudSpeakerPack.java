package com.mindcontroldog.cloudspeaker;

import com.mindcontroldog.MindControlDogMod;
import com.mindcontroldog.cloudspeaker.item.PortableSpeakerManager;
import com.mindcontroldog.cloudspeaker.music.SpeakerConfig;
import com.mindcontroldog.cloudspeaker.network.SpeakerPayloads;
import com.mindcontroldog.cloudspeaker.network.SpeakerServerNetworking;
import com.mindcontroldog.cloudspeaker.registry.SpeakerBlockEntities;
import com.mindcontroldog.cloudspeaker.registry.SpeakerBlocks;
import com.mindcontroldog.cloudspeaker.registry.SpeakerDataComponents;
import com.mindcontroldog.cloudspeaker.registry.SpeakerItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CloudSpeakerPack implements ModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("mindcontroldog-cloudspeaker");

	public static Identifier id(String path) {
		return MindControlDogMod.id(path);
	}

	@Override
	public void onInitialize() {
		SpeakerConfig.load(FabricLoader.getInstance().getConfigDir().resolve("cloudspeaker.json"));
		SpeakerDataComponents.initialize();
		SpeakerBlocks.initialize();
		SpeakerBlockEntities.initialize();
		SpeakerItems.initialize();
		SpeakerPayloads.registerPayloadTypes();
		SpeakerServerNetworking.registerReceivers();

		ServerTickEvents.END_SERVER_TICK.register(PortableSpeakerManager::onServerTick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			PortableSpeakerManager.onPlayerDisconnect(handler.player)
		);

		LOGGER.info("Cloud Speaker module initialized inside Mind Control Dog (Minecraft 26.4.1)!");
	}
}
