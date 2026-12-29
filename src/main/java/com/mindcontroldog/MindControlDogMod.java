package com.mindcontroldog;

import com.mindcontroldog.effect.RedSausageEffectManager;
import com.mindcontroldog.entity.ai.HostileMobTargeting;
import com.mindcontroldog.registry.ModBlocks;
import com.mindcontroldog.registry.ModEffects;
import com.mindcontroldog.registry.ModEntities;
import com.mindcontroldog.registry.ModItems;
import com.mindcontroldog.registry.ModParticles;
import com.mindcontroldog.registry.ModSounds;
import com.mindcontroldog.registry.ModStructures;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MindControlDogMod implements ModInitializer {
	public static final String MOD_ID = "mindcontroldog";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.initialize();
		ModParticles.initialize();
		ModEffects.initialize();
		ModBlocks.initialize();
		ModEntities.initialize();
		ModItems.initialize();
		ModStructures.initialize();
		HostileMobTargeting.initialize();
		RedSausageEffectManager.initialize();
		LOGGER.info("Mind Control Dog mod initialized for Minecraft 26.4.1!");
	}
}
