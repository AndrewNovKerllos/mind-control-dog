package com.mindcontroldog.registry;

import com.mindcontroldog.MindControlDogMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
	public static final Identifier BOPI_LAOMAMA_JIGAZI_ID = MindControlDogMod.id("bopi_laomama_jigazi");

	public static final SoundEvent BOPI_LAOMAMA_JIGAZI = Registry.register(
		BuiltInRegistries.SOUND_EVENT,
		BOPI_LAOMAMA_JIGAZI_ID,
		SoundEvent.createVariableRangeEvent(BOPI_LAOMAMA_JIGAZI_ID)
	);

	public static final Identifier YI_SHU_LAUGH_ID = MindControlDogMod.id("yi_shu_laugh");

	public static final SoundEvent YI_SHU_LAUGH = Registry.register(
		BuiltInRegistries.SOUND_EVENT,
		YI_SHU_LAUGH_ID,
		SoundEvent.createVariableRangeEvent(YI_SHU_LAUGH_ID)
	);

	private ModSounds() {
	}

	public static void initialize() {
		// Triggers static registration of custom SoundEvents.
	}
}
