package com.mindcontroldog.registry;

import com.mindcontroldog.MindControlDogMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
	public static final SimpleParticleType WHITE_WATER_DROPLET = Registry.register(
		BuiltInRegistries.PARTICLE_TYPE,
		MindControlDogMod.id("white_water_droplet"),
		FabricParticleTypes.simple()
	);

	private ModParticles() {
	}

	public static void initialize() {
		// Triggers static registration.
	}
}
